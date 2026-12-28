"""Piezas 3D de los Visitantes: cuernos, orejas, pelo, trenza, capas... colgadas del modelo de jugador.

Genera client/model/VisitorParts.java y agrega la textura de las piezas en la mitad derecha de cada skin (128x64).
Correr después de skin_vampire.py y skin_visitors.py.  Uso: python3 tools/visitor_models.py
"""
import math
from PIL import Image, ImageDraw

TEX = 'src/main/resources/assets/heavenhell/textures/entity/visitor/'
JAVA = 'src/main/java/com/heavenhell/client/model/VisitorParts.java'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/'


def ramp(*h):
    return [tuple(int(x[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for x in h]


M = {  # nombre: (rampa de oscuro a claro, patrón)
    'ash': (ramp('6e6668', '8f8788', 'aaa29e', 'cfc9c2', 'e4ded6'), 'hair'),
    'blond': (ramp('5a3c18', '7a5220', '96692c', 'c99a4a', 'e2bb6c'), 'hair'),
    'skin_v': (ramp('8a747a', 'ac9296', 'd2bcb8', 'ecdcd6', 'f4e8e2'), 'flat'),
    'skin_m': (ramp('3a1620', '4a1c28', '6c2d36', '8a3f44', 'a4555a'), 'flat'),
    'wine': (ramp('2e0a16', '461021', '6a1a2c', '8c2636', 'a83a48'), 'cloth'),
    'gold': (ramp('6a4c18', '8a6a28', 'a57c32', 'e6bd5c', 'ffe49a'), 'metal'),
    'steel': (ramp('4c5466', '6c768a', 'a9b2c0', 'dfe4ea', 'f6f8fa'), 'metal'),
    'blue': (ramp('101e44', '152956', '1f3b7c', '2e56a8', '4474c8'), 'cloth'),
    'bone': (ramp('5a4a3c', '7a6a56', 'b6a586', 'e8dcc0', 'f8f0dc'), 'horn'),
    'purple': (ramp('180a22', '230f30', '361b48', '4c2a62', '64407c'), 'cloth'),
    'leather': (ramp('2e1e14', '4a301f', '5c3c28', '6e4a30', '8a6042'), 'cloth'),
    'white': (ramp('9a9cac', 'aeb0bc', 'd8d6d4', 'f6f4ee', 'ffffff'), 'cloth'),
    'sky': (ramp('3c6a92', '5f98c8', '7cb6e0', '9fd0ee', 'c4e6fa'), 'cloth'),
    'paper': (ramp('8a7a58', 'b0a078', 'd8c89a', 'eee0b8', 'faf0d0'), 'flat'),
    'black': (ramp('0a070a', '0e0a0e', '1a1218', '2a202a', '3c2e3c'), 'cloth'),
    'ember': (ramp('4a180c', '6a2412', '9a3a1c', 'c8562a', 'e8783c'), 'hair'),
    'silver': (ramp('5c6880', '6c768a', '828ea4', 'aeb8c8', 'd4dce8'), 'hair'),
    'night': (ramp('0a0e24', '121838', '1c2450', '283470', '3c4c94'), 'hair'),
    'teal': (ramp('103c42', '1a5258', '277a76', '3aa89a', '5cc8b4'), 'cloth'),
    'rose': (ramp('6c2432', 'a83c3c', 'c8506a', 'e8849c', 'f4aab8'), 'cloth'),
    'plum': (ramp('200820', '320c2c', '4e1842', '6c2458', '8c3870'), 'cloth'),
    'moss': (ramp('12280f', '1a3c24', '265c34', '3c8a4c', '56a860'), 'cloth'),
    'bronze': (ramp('4a2c14', '5a3818', '7a4e24', 'b0783c', 'd49c58'), 'metal'),
    'slate': (ramp('2a3040', '3a4456', '526072', '6c7c8c', '8a9aa8'), 'flat'),
}


class P:
    def __init__(self, name, parent, pivot, origin, size, mat, rot=(0, 0, 0), kids=()):
        self.name, self.parent, self.pivot, self.origin, self.size = name, parent, pivot, origin, size
        self.mat, self.rot, self.kids = mat, rot, list(kids)
        self.uv = None


def node(name, parent, pivot, rot=(0, 0, 0), kids=()):
    return P(name, parent, pivot, (0, 0, 0), None, None, rot, kids)


def box(name, origin, size, mat, pivot=(0, 0, 0), rot=(0, 0, 0), parent=None, kids=()):
    return P(name, parent, pivot, origin, size, mat, rot, kids)


def pair(fn):
    return [fn(1, 'l'), fn(-1, 'r')]


def side_box(sx, x0, w, rest_y, rest_z, h, d):
    """origen espejado: la caja va de x0 a x0+w hacia afuera (sx=+1) o su reflejo."""
    return (x0 if sx > 0 else -x0 - w, rest_y, rest_z), (w, h, d)


def vespera():
    out = []
    for sx, s in ((1, 'l'), (-1, 'r')):
        o, z = side_box(sx, 0, 3, -1, -0.5, 2, 1)
        o2, z2 = side_box(sx, 3, 2, -1.6, -0.5, 1, 1)
        out.append(box('ear_' + s, o, z, 'skin_v', pivot=(sx * 3.8, -3.2, -0.6), rot=(0, -sx * 0.45, -sx * 0.35), parent='head',
                       kids=[box('tip', o2, z2, 'skin_v')]))
        o, z = side_box(sx, 0, 1, 0, 0, 6, 2)
        out.append(box('lock_' + s, o, z, 'ash', pivot=(sx * 3.9, -7.6, -4.4), rot=(0, 0, -sx * 0.08), parent='head',
                       kids=[box('tip', (0 if sx > 0 else -1, 0, 0), (1, 2, 1), 'ash', pivot=(sx * 0.4, 5.6, 0), rot=(0, 0, -sx * 0.45))]))
        out.append(box('flick_' + s, (-1, 0, -0.5), (2, 3, 1), 'ash', pivot=(sx * 3.6, -3.4, 4.0), rot=(0.6, 0, -sx * 0.6), parent='head'))
    out += [
        box('crown', (-4, -1, -3.5), (8, 1, 7), 'ash', pivot=(0, -8, 0), parent='head'),
        box('bang_big', (0, 0, 0), (5, 2, 1), 'ash', pivot=(-4.4, -9.0, -4.8), rot=(0, 0, 0.10), parent='head'),
        box('bang_small', (-4, 0, 0), (4, 2, 1), 'ash', pivot=(4.4, -8.8, -4.7), rot=(0, 0, -0.16), parent='head'),
        box('bang_tip', (-0.5, 0, -0.5), (1, 3, 1), 'ash', pivot=(1.4, -7.6, -4.4), rot=(0, 0, -0.35), parent='head'),
        box('nape', (-4.5, 0, 0), (9, 6, 1), 'ash', pivot=(0, -8.2, 4.0), rot=(0.10, 0, 0), parent='head'),
        node('braid', 'body', (0, 0.5, 2.6), rot=(0.10, 0, 0), kids=[
            box('a', (-1.5, 0, 0), (3, 3, 2), 'ash'),
            box('b', (-1, 3, 0), (2, 3, 2), 'ash', rot=(0, 0.6, 0)),
            box('c', (-1.5, 6, 0), (3, 3, 2), 'ash'),
            box('d', (-1, 9, 0), (2, 3, 2), 'ash', rot=(0, -0.6, 0)),
            box('tie', (-1.5, 12, -0.2), (3, 1, 2), 'gold'),
            box('tuft', (-1, 13, 0), (2, 3, 1), 'ash'),
        ]),
        box('collar_back', (-4, -3, 0), (8, 3, 1), 'wine', pivot=(0, 0.6, 2.0), rot=(-0.22, 0, 0), parent='body'),
        box('collar_l', (0, -4, 0), (1, 4, 3), 'wine', pivot=(3.6, 0.8, -0.6), rot=(0, 0, 0.35), parent='body',
            kids=[box('rim', (0, -5, 0), (1, 1, 3), 'gold')]),
        box('collar_r', (-1, -4, 0), (1, 4, 3), 'wine', pivot=(-3.6, 0.8, -0.6), rot=(0, 0, -0.35), parent='body',
            kids=[box('rim', (-1, -5, 0), (1, 1, 3), 'gold')]),
        box('brooch', (-1, 0, 0), (2, 1, 1), 'gold', pivot=(0, 2.0, -2.8), parent='body',
            kids=[box('glass', (-0.5, 1, 0), (1, 1, 1), 'wine'), box('foot', (-1, 2, 0), (2, 1, 1), 'gold')]),
        box('tails', (-4.5, 0, 0), (9, 9, 1), 'wine', pivot=(0, 11.5, 2.1), rot=(0.12, 0, 0), parent='body',
            kids=[box('hem', (-4.5, 9, 0), (9, 1, 1), 'gold')]),
    ]
    return out


def malakar():
    out = []
    for sx, s in ((1, 'l'), (-1, 'r')):
        out.append(box('horn_' + s, (-1, -2, -1), (2, 3, 2), 'bone', pivot=(sx * 3.2, -7.6, -1.5), rot=(0.15, 0, sx * 0.75), parent='head', kids=[
            box('mid', (-1, -3, -1), (2, 3, 2), 'bone', pivot=(0, -1.8, 0), rot=(0.25, 0, -sx * 0.55), kids=[
                box('tip', (-0.5, -3, -0.5), (1, 3, 1), 'bone', pivot=(0, -2.8, 0), rot=(0.45, 0, -sx * 0.6))])]))
        o, z = side_box(sx, 0, 3, -1, -0.5, 1, 1)
        out.append(box('ear_' + s, o, z, 'skin_m', pivot=(sx * 3.8, -3.2, -0.4), rot=(0, -sx * 0.4, -sx * 0.45), parent='head'))
        out.append(box('brow_' + s, (-1.5, 0, 0), (3, 1, 1), 'skin_m', pivot=(sx * 2.2, -5.3, -4.6), rot=(0, 0, -sx * 0.3), parent='head'))
        out.append(box('shoulder_' + s, (-1.5 if sx > 0 else -3.5, -3, -2.5), (5, 2, 5), 'purple', parent=('left_arm' if sx > 0 else 'right_arm'),
                       kids=[box('rim', (-1.5 if sx > 0 else -3.5, -1, -2.5), (5, 1, 5), 'gold')]))
    out += [
        box('beard', (-1.5, 0, 0), (3, 2, 1), 'black', pivot=(0, -0.4, -4.6), parent='head'),
        box('beard_tip', (-0.5, 2, 0), (1, 2, 1), 'black', pivot=(0, -0.4, -4.6), parent='head'),
        box('satchel', (-2, 0, -1.5), (4, 4, 3), 'leather', pivot=(5.2, 9.5, 0), rot=(0, 0, -0.08), parent='body',
            kids=[box('flap', (-2, 0, -2), (4, 2, 4), 'leather'), box('clasp', (-0.5, 1, -2.4), (1, 2, 1), 'gold')]),
        box('scroll', (-3.5, -1, -1), (7, 2, 2), 'paper', pivot=(-1.0, 11.0, 3.0), rot=(0, 0, 0.25), parent='body',
            kids=[box('band', (-0.5, -1.2, -1.2), (1, 2, 2), 'wine')]),
        box('tail', (-1, -1, 0), (2, 2, 5), 'skin_m', pivot=(0, 11.0, 2.0), rot=(-0.75, 0, 0), parent='body', kids=[
            box('b', (-0.5, -0.5, 0), (1, 1, 5), 'skin_m', pivot=(0, 0, 4.6), rot=(0.55, 0, 0), kids=[
                box('c', (-0.5, -0.5, 0), (1, 1, 4), 'skin_m', pivot=(0, 0, 4.6), rot=(0.75, 0, 0), kids=[
                    box('spade', (-1.5, -0.5, 0), (3, 1, 2), 'black', pivot=(0, 0, 3.6)),
                    box('point', (-0.5, -0.5, 2), (1, 1, 2), 'black', pivot=(0, 0, 3.6))])])]),
        box('coat_back', (-4.5, 0, 0), (9, 10, 1), 'purple', pivot=(0, 11.5, 2.0), rot=(0.08, 0, 0), parent='body',
            kids=[box('hem', (-4.5, 10, 0), (9, 1, 1), 'gold')]),
    ]
    return out


def aurelio():
    out = []
    for sx, s in ((1, 'l'), (-1, 'r')):
        x = -1.5 if sx > 0 else -3.5
        out.append(box('pauldron_' + s, (x, -3.2, -2.5), (5, 3, 5), 'steel', parent=('left_arm' if sx > 0 else 'right_arm'), kids=[
            box('rim', (x, -0.4, -2.5), (5, 1, 5), 'gold'),
            box('crest', (x + 1.5, -4.4, -2), (2, 2, 4), 'gold')]))
        out.append(box('tuft_' + s, (-1, 0, -1), (2, 4, 2), 'blond', pivot=(sx * 3.8, -7.8, -2.6), rot=(0, 0, -sx * 0.25), parent='head'))
    out += [
        box('crown', (-4, -1, -3), (8, 1, 7), 'blond', pivot=(0, -8, 0), parent='head'),
        box('fringe', (-3, 0, 0), (6, 2, 1), 'blond', pivot=(-0.8, -9.0, -4.8), rot=(0, 0, 0.14), parent='head'),
        box('spike', (-1, -2, -1), (2, 2, 2), 'blond', pivot=(1.8, -8.4, -3.0), rot=(-0.3, 0, 0.5), parent='head'),
        box('nape', (-4.5, 0, 0), (9, 5, 1), 'blond', pivot=(0, -8.0, 4.0), rot=(0.12, 0, 0), parent='head'),
        box('gorget', (-4.5, 0, -2.5), (9, 2, 5), 'steel', pivot=(0, -0.4, 0), parent='body',
            kids=[box('pin', (-1, 0.4, -3), (2, 2, 1), 'gold')]),
        box('cape', (-5, 0, 0), (10, 17, 1), 'blue', pivot=(0, 0.6, 2.8), rot=(0.10, 0, 0), parent='body',
            kids=[box('hem', (-5, 17, 0), (10, 1, 1), 'gold')]),
        box('scabbard', (-0.5, 0, -1), (1, 10, 2), 'leather', pivot=(4.8, 9.0, -0.5), rot=(0.45, 0, -0.10), parent='body', kids=[
            box('chape', (-0.6, 10, -1), (1, 1, 2), 'gold'),
            box('guard', (-0.5, -1, -2.5), (1, 1, 5), 'gold'),
            box('grip', (-0.5, -4, -0.5), (1, 3, 1), 'leather'),
            box('pommel', (-0.5, -5, -1), (1, 1, 2), 'gold')]),
        box('tasset', (-2, 0, 0), (4, 6, 1), 'blue', pivot=(0, 11.6, -3.0), rot=(-0.06, 0, 0), parent='body',
            kids=[box('tip', (-1, 6, 0), (2, 1, 1), 'gold')]),
    ]
    return out


def ilse():
    halo = []
    for i in range(12):
        a = i * math.pi / 6
        halo.append(box('h%d' % i, (-1.5, -0.5, -0.5), (3, 1, 1), 'gold', pivot=(round(math.sin(a) * 6.4, 2), round(-math.cos(a) * 6.4, 2), 0), rot=(0, 0, round(a, 4))))
    for i, a in enumerate((0, math.pi * 2 / 3, -math.pi * 2 / 3)):
        halo.append(box('ray%d' % i, (-0.5, -2, -0.5), (1, 2, 1), 'gold', pivot=(round(math.sin(a) * 7, 2), round(-math.cos(a) * 7, 2), 0), rot=(0, 0, round(a, 4))))
    out = [
        node('halo', 'head', (0, -6.0, 6.2), kids=halo),
        box('hood_top', (-5, -1, -4.5), (10, 1, 10), 'white', pivot=(0, -8.4, 0), parent='head'),
        box('hood_lip', (-5, 0, 0), (10, 1, 1), 'sky', pivot=(0, -9.2, -5.4), parent='head'),
        box('hood_back', (-5, 0, 0), (10, 9, 1), 'white', pivot=(0, -8.6, 4.4), parent='head'),
        box('hood_peak', (-2, 0, 0), (4, 3, 2), 'white', pivot=(0, -8.0, 5.0), rot=(-0.5, 0, 0), parent='head'),
        box('veil', (-3.5, 0, 0), (7, 9, 1), 'white', pivot=(0, 0.2, 2.4), rot=(0.12, 0, 0), parent='body',
            kids=[box('end', (-2, 9, 0), (4, 3, 1), 'sky')]),
        box('stole', (-1.5, 0, 0), (3, 17, 1), 'sky', pivot=(0, 1.5, -3.0), rot=(-0.04, 0, 0), parent='body',
            kids=[box('end', (-2, 17, 0), (4, 1, 1), 'gold')]),
        box('clasp', (-1, 0, 0), (2, 2, 1), 'gold', pivot=(0, 1.0, -3.4), parent='body'),
    ]
    for sx, s in ((1, 'l'), (-1, 'r')):
        out.append(box('hood_' + s, (0 if sx > 0 else -1, 0, -4), (1, 9, 8), 'white', pivot=(sx * 4.2, -8.6, 0.4), rot=(0, 0, -sx * 0.06), parent='head'))
        x = -1.5 if sx > 0 else -3.5
        out.append(box('sleeve_' + s, (x, 5, -2.5), (5, 4, 5), 'white', parent=('left_arm' if sx > 0 else 'right_arm'),
                       kids=[box('cuff', (x, 9, -2.5), (5, 1, 5), 'gold')]))
    return out


def brunilda():
    out = [
        box('crown', (-4, -1, -3.5), (8, 1, 7), 'ember', pivot=(0, -8, 0), parent='head'),
        box('bun', (-2, -2, -2), (4, 4, 4), 'ember', pivot=(0, -8.6, 3.4), rot=(-0.3, 0, 0), parent='head',
            kids=[box('pin', (-3.5, -0.5, -0.5), (7, 1, 1), 'gold', rot=(0, 0, 0.3))]),
        box('goggle_l', (0.6, 0, 0), (3, 2, 1), 'gold', pivot=(0, -6.2, -5.0), parent='head'),
        box('goggle_r', (-3.6, 0, 0), (3, 2, 1), 'gold', pivot=(0, -6.2, -5.0), parent='head'),
        box('braid', (-1, 0, 0), (2, 8, 2), 'ember', pivot=(0, 0.5, 2.4), rot=(0.12, 0, 0), parent='body',
            kids=[box('tie', (-1.5, 8, -0.5), (3, 1, 3), 'gold')]),
        box('apron', (-3.5, 0, 0), (7, 9, 1), 'leather', pivot=(0, 11.4, -3.2), rot=(-0.05, 0, 0), parent='body'),
        box('hammer', (-0.5, 0, -0.5), (1, 8, 1), 'leather', pivot=(4.9, 9.5, 0), rot=(0.25, 0, -0.1), parent='body',
            kids=[box('head_', (-1.5, 8, -2), (3, 3, 4), 'steel')]),
    ]
    for sx, s in ((1, 'l'), (-1, 'r')):
        x = -1.5 if sx > 0 else -3.5
        out.append(box('glove_' + s, (x, 6.5, -2.5), (5, 4, 5), 'leather', parent=('left_arm' if sx > 0 else 'right_arm'),
                       kids=[box('cuff', (x, 6, -2.5), (5, 1, 5), 'gold')]))
    return out


def teodoro():
    out = [
        box('brim', (-7, 0, -7), (14, 1, 14), 'teal', pivot=(0, -8.8, 0), rot=(-0.08, 0, 0.06), parent='head', kids=[
            box('cup', (-4, -4, -4), (8, 4, 8), 'teal', kids=[box('band', (-4.5, -1.6, -4.5), (9, 1, 9), 'gold')]),
            box('feather', (-0.5, -6, -0.5), (1, 6, 2), 'rose', pivot=(4.2, -1, 2), rot=(-0.6, 0, 0.35))]),
        box('beard', (-2.5, 0, 0), (5, 4, 1), 'silver', pivot=(0, -1.2, -4.8), parent='head',
            kids=[box('tip', (-1, 4, 0), (2, 3, 1), 'silver')]),
        box('pack', (-4.5, 0, 0), (9, 10, 4), 'leather', pivot=(0, 0.5, 2.2), parent='body', kids=[
            box('lid', (-5, -2, -0.5), (10, 2, 5), 'rose'),
            box('roll', (-6, -4, 1), (12, 2, 2), 'paper'),
            box('lamp', (-1, 0, -1), (2, 3, 2), 'gold', pivot=(5.4, 6, 3), rot=(0, 0, -0.1)),
            box('pot', (-1.5, 0, -1.5), (3, 3, 3), 'steel', pivot=(-5.4, 6, 2))]),
        box('tail', (-4.5, 0, 0), (9, 8, 1), 'teal', pivot=(0, 11.5, 2.0), rot=(0.1, 0, 0), parent='body',
            kids=[box('hem', (-4.5, 8, 0), (9, 1, 1), 'gold')]),
    ]
    out[2].name = 'satchel'
    out[3].name = 'coat_back'
    return out


def oriel():
    out = [
        box('crown', (-4, -1, -3), (8, 1, 7), 'silver', pivot=(0, -8, 0), parent='head'),
        box('crest', (-0.5, -4, -3), (1, 4, 7), 'rose', pivot=(0, -8.6, 0), rot=(-0.15, 0, 0), parent='head',
            kids=[box('back', (-0.5, -2, 4), (1, 6, 2), 'rose')]),
        box('circlet', (-4.5, 0, -0.5), (9, 1, 1), 'gold', pivot=(0, -6.6, -4.4), parent='head'),
        box('cape', (-5, 0, 0), (10, 16, 1), 'rose', pivot=(0, 0.6, 2.8), rot=(0.10, 0, 0), parent='body',
            kids=[box('hem', (-5, 16, 0), (10, 1, 1), 'gold')]),
        box('gorget', (-4.5, 0, -2.5), (9, 2, 5), 'white', pivot=(0, -0.4, 0), parent='body',
            kids=[box('gem', (-1, 0.4, -3), (2, 2, 1), 'sky')]),
        # una sola ala, sobre el hombro izquierdo
        box('wing', (0, -1, -0.5), (3, 7, 1), 'white', pivot=(3.5, 1, 3.6), rot=(0, -0.35, -0.55), parent='body', kids=[
            box('mid', (2.5, -3, -0.5), (3, 8, 1), 'white', rot=(0, 0, -0.25)),
            box('tip', (5, -6, -0.5), (2, 9, 1), 'sky', rot=(0, 0, -0.45))]),
    ]
    for sx, s in ((1, 'l'), (-1, 'r')):
        x = -1.5 if sx > 0 else -3.5
        out.append(box('pauldron_' + s, (x, -3, -2.5), (5, 3, 5), 'white', parent=('left_arm' if sx > 0 else 'right_arm'),
                       kids=[box('rim', (x, -0.2, -2.5), (5, 1, 5), 'gold')]))
    return out


def grom():
    out = []
    for i, z in enumerate((-3, -1, 1, 3)):
        out.append(box('mohawk%d' % i, (-1, -3 + abs(i - 1) // 1, -1), (2, 3 - abs(i - 1) // 2, 2), 'black', pivot=(0, -8, z), rot=(-0.15, 0, 0), parent='head'))
    for sx, s in ((1, 'l'), (-1, 'r')):
        out.append(box('tusk_' + s, (-0.5, -3, -0.5), (1, 3, 1), 'bone', pivot=(sx * 2.2, -0.8, -4.6), rot=(-0.2, 0, sx * 0.2), parent='head'))
        o, z = side_box(sx, 0, 3, -1, -0.5, 2, 1)
        out.append(box('ear_' + s, o, z, 'slate', pivot=(sx * 3.8, -3.6, -0.4), rot=(0, -sx * 0.4, -sx * 0.3), parent='head'))
    out += [
        box('horn_broken', (-1, -2, -1), (2, 3, 2), 'bone', pivot=(3.2, -7.6, -1.5), rot=(0.1, 0, 0.8), parent='head'),
        box('horn', (-1, -3, -1), (2, 4, 2), 'bone', pivot=(-3.2, -7.6, -1.5), rot=(0.15, 0, -0.75), parent='head',
            kids=[box('tip', (-0.5, -6, -0.5), (1, 3, 1), 'bone', rot=(0.2, 0, 0.3))]),
        box('hump', (-5, -2, 0), (10, 6, 3), 'slate', pivot=(0, 1.5, 1.2), rot=(0.25, 0, 0), parent='body'),
        box('apron', (-4, 0, 0), (8, 11, 1), 'leather', pivot=(0, 10.8, -3.2), rot=(-0.05, 0, 0), parent='body',
            kids=[box('plate', (-2, 3, -0.6), (4, 3, 1), 'steel')]),
    ]
    out.append(box('bracer_r', (-3.5, 3, -2.5), (5, 6, 5), 'steel', parent='right_arm', kids=[box('spike', (-4.5, 4, -0.5), (1, 2, 1), 'bone')]))
    out.append(box('shoulder_l', (-1.5, -3.5, -3), (6, 4, 6), 'leather', parent='left_arm', kids=[box('stud', (1, -5, -0.5), (1, 2, 1), 'bone')]))
    return out


def nyssa():
    out = []
    for sx, s in ((1, 'l'), (-1, 'r')):
        out.append(box('horn_' + s, (-1, -4, -1), (2, 4, 2), 'black', pivot=(sx * 3.0, -7.8, 0), rot=(-0.1, 0, sx * 0.5), parent='head', kids=[
            box('mid', (-0.5, -5, -0.5), (1, 5, 1), 'black', pivot=(0, -3.6, 0), rot=(0, 0, -sx * 0.8), kids=[
                box('tip', (-0.5, -4, -0.5), (1, 4, 1), 'gold', pivot=(0, -4.6, 0), rot=(0, 0, -sx * 0.7))])]))
        out.append(box('ring_' + s, (-0.5, 0, -0.5), (1, 3, 1), 'gold', pivot=(sx * 4.5, -3.0, -0.5), parent='head'))
        out.append(box('lock_' + s, (0 if sx > 0 else -1, 0, 0), (1, 10, 2), 'night', pivot=(sx * 3.9, -7.0, -4.6), rot=(0, 0, -sx * 0.05), parent='head'))
    out += [
        box('veil', (-4.5, 0, 0), (9, 14, 1), 'night', pivot=(0, -7.8, 4.1), rot=(0.08, 0, 0), parent='head'),
        box('third_eye', (-0.5, 0, 0), (1, 2, 1), 'sky', pivot=(0, -6.8, -4.7), parent='head'),
        box('collar', (-5, -1, -3), (10, 2, 6), 'plum', pivot=(0, 0.4, 0), parent='body',
            kids=[box('coins', (-3, 1, -3.6), (6, 2, 1), 'gold')]),
        box('scale_beam', (-4, 0, -0.5), (8, 1, 1), 'gold', pivot=(-5.5, 10, -3.5), parent='body', kids=[
            box('cord_a', (-4, 1, -0.5), (1, 3, 1), 'gold'), box('cord_b', (3, 1, -0.5), (1, 2, 1), 'gold'),
            box('pan_a', (-5, 4, -1.5), (3, 1, 3), 'gold'), box('pan_b', (2, 3, -1.5), (3, 1, 3), 'gold'),
            box('soul', (-4.5, 2, -1), (2, 2, 2), 'sky')]),
        box('tails', (-5, 0, 0), (10, 10, 1), 'plum', pivot=(0, 11.5, 2.2), rot=(0.12, 0, 0), parent='body',
            kids=[box('hem', (-5, 10, 0), (10, 1, 1), 'gold')]),
    ]
    return out


def vorak():
    out = [
        box('mask', (-3.5, 0, 0), (7, 5, 1), 'bone', pivot=(0, -5.6, -5.0), parent='head',
            kids=[box('beak', (-1, 3, -1.6), (2, 3, 2), 'bone', rot=(0.2, 0, 0))]),
        box('hood', (-4.5, 0, -4.5), (9, 1, 9), 'moss', pivot=(0, -8.9, 0), parent='head'),
        box('hood_back', (-4.5, 0, 0), (9, 9, 1), 'moss', pivot=(0, -8.6, 4.2), parent='head'),
    ]
    for sx, s in ((1, 'l'), (-1, 'r')):
        out.append(box('antler_' + s, (-0.5, -5, -0.5), (1, 5, 1), 'bone', pivot=(sx * 3.4, -8.4, -1), rot=(-0.2, 0, sx * 0.6), parent='head', kids=[
            box('a', (-0.5, -3, -0.5), (1, 3, 1), 'bone', pivot=(0, -3, 0), rot=(0, 0, -sx * 1.1)),
            box('b', (-0.5, -4, -0.5), (1, 4, 1), 'bone', pivot=(0, -4.6, 0), rot=(0.3, 0, -sx * 0.5))]))
        x = -1.5 if sx > 0 else -3.5
        out.append(box('pauldron_' + s, (x, -3, -2.5), (5, 3, 5), 'leather', parent=('left_arm' if sx > 0 else 'right_arm'), kids=[
            box('spike', (x + 2, -5.5, -0.5), (1, 3, 1), 'bone'), box('rim', (x, -0.2, -2.5), (5, 1, 5), 'bronze')]))
    out += [
        box('cape', (-5.5, 0, 0), (11, 15, 1), 'moss', pivot=(0, 0.6, 2.8), rot=(0.10, 0, 0), parent='body',
            kids=[box('rag_a', (-4.5, 15, 0), (3, 3, 1), 'moss'), box('rag_b', (1.5, 15, 0), (2, 4, 1), 'moss')]),
        box('trophy', (-1.5, 0, -1), (3, 3, 2), 'bone', pivot=(-3, 11.5, -3.0), parent='body'),
        box('glaive', (-0.5, -12, -0.5), (1, 24, 1), 'leather', pivot=(0, 6, 4.5), rot=(0, 0, 0.6), parent='body',
            kids=[box('blade', (-1.5, -19, -0.5), (3, 7, 1), 'steel'), box('guard', (-2.5, -12, -0.5), (5, 1, 1), 'bronze')]),
    ]
    return out


KINDS = {'vespera': vespera, 'malakar': malakar, 'aurelio': aurelio, 'ilse': ilse,
         'light_smith': brunilda, 'light_merchant': teodoro, 'light_captain': oriel,
         'dark_smith': grom, 'dark_merchant': nyssa, 'dark_captain': vorak}


def walk(parts):
    for p in parts:
        yield p
        yield from walk(p.kids)


def pack(parts):
    """Ubica cada pieza en la mitad derecha (x 64..127); las iguales comparten lugar."""
    seen, items = {}, []
    for p in walk(parts):
        if p.size:
            seen.setdefault((p.size, p.mat), []).append(p)
    x, y, shelf = 64, 0, 0
    for (size, mat), ps in sorted(seen.items(), key=lambda kv: (-(kv[0][0][1] + kv[0][0][2]), -(kv[0][0][0]))):
        w, h, d = size
        fw, fh = 2 * w + 2 * d, h + d
        if x + fw > 128:
            x, y, shelf = 64, y + shelf, 0
        assert y + fh <= 64, ('no entra', y + fh)
        for p in ps:
            p.uv = (x, y)
        items.append((x, y, size, mat))
        x += fw
        shelf = max(shelf, fh)
    return items


def paint(im, u, v, size, mat):
    w, h, d = size
    cols, pat = M[mat]
    faces = {'up': (u + d, v, w, d, 3), 'down': (u + d + w, v, w, d, 0), 'west': (u, v + d, d, h, 1),
             'north': (u + d, v + d, w, h, 2), 'east': (u + d + w, v + d, d, h, 1), 'south': (u + 2 * d + w, v + d, w, h, 2)}
    for name, (fx, fy, fw, fh, base) in faces.items():
        for y in range(fh):
            for x in range(fw):
                k = base
                side = name not in ('up', 'down')
                if pat == 'hair':
                    k += (1 if x % 3 == 0 else -1 if x % 3 == 2 and (y + x) % 4 else 0)
                    if side and y == 0:
                        k += 1
                elif pat == 'metal':
                    if y == 0 or x == 0:
                        k += 1
                    if fh > 2 and fw > 2 and (y == fh - 1 or x == fw - 1):
                        k -= 1
                elif pat == 'horn':
                    if side and y % 2:
                        k -= 1
                elif pat == 'cloth':
                    if side and fw > 4 and x % 4 == 2 and y > 1:
                        k -= 1
                    if side and fh > 4 and y >= fh - 2:
                        k -= 1
                    if side and y == 0:
                        k += 1
                im.putpixel((fx + x, fy + y), cols[max(0, min(4, k))])


# -------------------------------------------------------------- vista previa

def rmat(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    Y = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    Z = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]
    mul = lambda a, b: [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
    return mul(mul(Z, Y), X)


def apply(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def quads(origin, size, uv, grow, tf):
    x0, y0, z0 = (o - grow for o in origin)
    w, h, d = size
    W, H, D = w + 2 * grow, h + 2 * grow, d + 2 * grow
    u, v = uv
    faces = (  # (esquina, eje u, eje v, rect de textura, luz)
        ((x0, y0, z0), (W, 0, 0), (0, H, 0), (u + d, v + d, w, h), 1.0),
        ((x0 + W, y0, z0 + D), (-W, 0, 0), (0, H, 0), (u + 2 * d + w, v + d, w, h), 0.8),
        ((x0, y0, z0 + D), (0, 0, -D), (0, H, 0), (u, v + d, d, h), 0.72),
        ((x0 + W, y0, z0), (0, 0, D), (0, H, 0), (u + d + w, v + d, d, h), 0.72),
        ((x0, y0, z0 + D), (W, 0, 0), (0, 0, -D), (u + d, v, w, d), 1.1),
        ((x0, y0 + H, z0), (W, 0, 0), (0, 0, D), (u + d + w, v, w, d), 0.55))
    for corner, au, av, (tu, tv, tw, th), light in faces:
        for i in range(tw):
            for j in range(th):
                pts = [tf([corner[k] + au[k] * a / tw + av[k] * b / th for k in range(3)])
                       for a, b in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                yield pts, (tu + i, tv + j), light


BODY = {  # parte: (pivote, origen, tamaño, uv, uv de la capa exterior)
    'head': ((0, 0, 0), (-4, -8, -4), (8, 8, 8), (0, 0), (32, 0), 0.5),
    'body': ((0, 0, 0), (-4, 0, -2), (8, 12, 4), (16, 16), (16, 32), 0.25),
    'right_arm': ((-5, 2, 0), (-3, -2, -2), (4, 12, 4), (40, 16), (40, 32), 0.25),
    'left_arm': ((5, 2, 0), (-1, -2, -2), (4, 12, 4), (32, 48), (48, 48), 0.25),
    'right_leg': ((-1.9, 12, 0), (-2, 0, -2), (4, 12, 4), (0, 16), (0, 32), 0.25),
    'left_leg': ((1.9, 12, 0), (-2, 0, -2), (4, 12, 4), (16, 48), (0, 48), 0.25),
}


def render(im, parts, yaw, pitch=0.22, scale=9, size=(270, 400)):
    polys = []
    R = rmat(0, yaw, 0)
    P_ = rmat(pitch, 0, 0)

    def world(v):
        return apply(P_, apply(R, v))

    def emit(origin, sz, uv, grow, tf):
        for pts, tex, light in quads(origin, sz, uv, grow, tf):
            col = im.getpixel(tex)
            if col[3] < 10:
                continue
            w = [world(p) for p in pts]
            polys.append((sum(p[2] for p in w) / 4, [(size[0] / 2 + p[0] * scale, 130 + p[1] * scale) for p in w],
                          tuple(min(255, int(c * light)) for c in col[:3]) + (255,)))

    def part(p, tf):
        m = rmat(*p.rot)

        def here(v, m=m, p=p, tf=tf):
            r = apply(m, v)
            return tf([r[i] + p.pivot[i] for i in range(3)])
        if p.size:
            emit(p.origin, p.size, p.uv, 0, here)
        for k in p.kids:
            part(k, here)

    for name, (pivot, origin, sz, uv, uv2, grow) in BODY.items():
        tf = lambda v, pivot=pivot: [v[i] + pivot[i] for i in range(3)]
        emit(origin, sz, uv, 0, tf)
        emit(origin, sz, uv2, grow, tf)
        for p in parts:
            if p.parent == name:
                part(p, tf)
    out = Image.new('RGBA', size, (58, 74, 52, 255))
    d = ImageDraw.Draw(out)
    for _, pts, col in sorted(polys, key=lambda t: -t[0]):  # -z es el frente: lo lejano primero
        d.polygon(pts, fill=col)
    return out


# -------------------------------------------------------------- Java

def f(v):
    return '%.4fF' % v


def java_part(p, parent, n, lines):
    var = 'p%d' % n[0]
    n[0] += 1
    cube = 'CubeListBuilder.create()'
    if p.size:
        cube += '.texOffs(%d, %d).addBox(%s)' % (p.uv[0], p.uv[1], ', '.join(f(v) for v in (*p.origin, *p.size)))
    pose = 'PartPose.offsetAndRotation(%s)' % ', '.join(f(v) for v in (*p.pivot, *p.rot))
    decl = 'PartDefinition %s = ' % var if p.kids else ''
    lines.append('        %s%s.addOrReplaceChild("%s", %s, %s);' % (decl, parent, p.name, cube, pose))
    for k in p.kids:
        java_part(k, var, n, lines)


def java(all_parts):
    out = ['package com.heavenhell.client.model;', '', '// GENERADO por tools/visitor_models.py: editar allí.', '',
           'import net.minecraft.client.model.PlayerModel;', 'import net.minecraft.client.model.geom.PartPose;',
           'import net.minecraft.client.model.geom.builders.CubeDeformation;', 'import net.minecraft.client.model.geom.builders.CubeListBuilder;',
           'import net.minecraft.client.model.geom.builders.LayerDefinition;', 'import net.minecraft.client.model.geom.builders.MeshDefinition;',
           'import net.minecraft.client.model.geom.builders.PartDefinition;', '',
           '/** Modelo de jugador más las piezas 3D de cada Visitante. */', 'public final class VisitorParts {', '',
           '    private VisitorParts() {', '    }', '']
    for kind, parts in all_parts.items():
        lines = []
        n = [0]
        parents = sorted({p.parent for p in parts})
        for name in parents:
            lines.append('        PartDefinition %s = root.getChild("%s");' % (name.replace('_a', 'A'), name))
        for p in parts:
            java_part(p, p.parent.replace('_a', 'A'), n, lines)
        out += ['    public static LayerDefinition %s() {' % kind,
                '        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);',
                '        PartDefinition root = mesh.getRoot();'] + lines + ['        return LayerDefinition.create(mesh, 128, 64);', '    }', '']
    out[-1] = '}'
    open(JAVA, 'w').write('\n'.join(out) + '\n')


if __name__ == '__main__':
    all_parts = {}
    sheet = Image.new('RGBA', (270 * 5, 400 * 4))
    for i, (kind, fn) in enumerate(KINDS.items()):
        parts = fn()
        im = Image.new('RGBA', (128, 64), (0, 0, 0, 0))
        im.paste(Image.open(TEX + kind + '.png').convert('RGBA').crop((0, 0, 64, 64)), (0, 0))
        for u, v, size, mat in pack(parts):
            paint(im, u, v, size, mat)
        im.save(TEX + kind + '.png')
        all_parts[kind] = parts
        sheet.paste(render(im, parts, 0.55), (270 * (i % 5), 800 * (i // 5)))
        sheet.paste(render(im, parts, math.pi - 0.65), (270 * (i % 5), 800 * (i // 5) + 400))
    java(all_parts)
    sheet.save(SCR + 'visitors_3d.png')
    print('ok')
