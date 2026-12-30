"""Abadón, el ángel del abismo: rey acorazado de las langostas, con la llave del pozo como arma,
corona, halo roto, cuatro alas y cola de escorpión. Uso: python3 tools/geo/abadon.py <carpeta> [--gif]"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402

C = lambda h, a=255: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)
S, I, O = 'easeInOutSine', 'easeInQuad', 'easeOutQuad'


def mat(cols, seed, noise=0.14, bevel=0.8, pat=None):
    return Mat([C(c)[:3] for c in cols], seed=seed, noise=noise, bevel=bevel, pat=pat)


def plate(x, y, w, h, f):
    """Placa forjada: brillo diagonal, golpes de martillo y sombra abajo."""
    s = 1.3 if (x + y) % 11 == 3 and h > 3 else 0
    if random.Random(x * 7 + y * 13 + w).random() < 0.07:
        s -= 1.1
    if f not in ('up', 'down') and h > 4:
        s += 0.7 - 1.5 * y / h
    return s


def cloth_folds(x, y, w, h, f):
    if f in ('up', 'down'):
        return 0
    return (-1.2, 0, 0.8, 0)[(x + (y // 7)) % 4] - (0.8 if y > h - 4 else 0)


IRON = mat(['08080e', '12121c', '1e1e2c', '2e2e42', '44445c', '62627c', '8a8aa4'], 1, pat=plate)
IRON_D = mat(['05050a', '0c0c14', '16161f', '22222e', '303040'], 2, pat=plate)
GOLD = mat(['2c1c0a', '4e3412', '785420', 'a87c30', 'd0a648', 'ecd078', 'fff0b0'], 3, 0.18, 1.2)
SKIN = mat(['34303c', '504a5a', '6e687a', '908a9a', 'b4aebb', 'd2ccd6'], 4, 0.16, 0.8)
CLOTH = mat(['0e0614', '1a0c24', '2a1438', '3e1e50', '562c6a'], 5, 0.14, 0.4, cloth_folds)
CHITIN = mat(['100a10', '1e141c', '32222c', '4a3440', '664a54', '88686c'], 6, 0.15, 1.0,
             lambda x, y, w, h, f: -1.3 if y % 3 == 2 else (0.6 if y % 3 == 0 else 0))
BONE = mat(['3c3428', '62563f', '8a7c5c', 'b4a680', 'd8cca6', 'f0e8c8'], 7, 0.14, 0.9)
VOID = mat(['040208', '0a0614'], 8, 0.1, 0)
GLOW = mat(['4a28a0', '7a50e0', 'a888ff', 'd4c4ff', 'fbf8ff'], 9, 0.25, 0.2)


def stamp(img, glow, x, y, rows, pal, lit=''):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != '.' and 0 <= x + i < img.width and 0 <= y + j < img.height:
                img.putpixel((x + i, y + j), C(pal[ch]))
                if ch in lit:
                    glow.putpixel((x + i, y + j), C(pal[ch]))


PAL = {'o': '785420', 'g': 'd0a648', 'h': 'fff0b0', 'k': '040208', 'v': 'a888ff', 'w': 'fbf8ff', 'p': '7a50e0',
       'd': '1e1e2c', 's': '8a8aa4'}


def front(rows, lit='', dx=None, dy=1):
    def deco(img, glow, r, face):
        x, y, w, h = r
        if face == 'north':
            stamp(img, glow, x + ((w - len(rows[0])) // 2 if dx is None else dx), y + dy, rows, PAL, lit)
    return deco


def mask(img, glow, r, face):
    """Cara sin rasgos: una sola ranura en cruz por donde se ve el pozo."""
    x, y, w, h = r
    if face != 'north':
        return
    stamp(img, glow, x, y, [
        'gggggggggg',
        'o...gg...o',
        '....kk....',
        '.kkkvvkkk.',
        '.kvvwwvvk.',
        '....vv....',
        '....vw....',
        'd...pv...d',
        'd...kp...d',
        'dd..kk..dd',
        'ddd....ddd'], PAL, 'vwp')


def breast(img, glow, r, face):
    """Peto: costillas de hierro alrededor de la cerradura del pozo."""
    x, y, w, h = r
    if face != 'north':
        return
    stamp(img, glow, x, y, [
        'gggggggggggggggg',
        'o..............o',
        '..sd........ds..',
        '...sd.gggg.ds...',
        '.sd..goppog..ds.',
        '..sd.gpvvpg.ds..',
        '.....gpwwpg.....',
        '.sdd.goppog.dds.',
        '..ssd.gvvg.dss..',
        '......gvvg......',
        '.sdd.gpvvpg.dds.',
        '..ssdggggggdss..',
        '................',
        'oggggggggggggggo'], PAL, 'vwp')


def trim(img, glow, r, face):
    x, y, w, h = r
    if face in ('up', 'down') or h < 3:
        return
    for i in range(w):
        img.putpixel((x + i, y), C('d0a648' if i % 4 else 'fff0b0'))
        img.putpixel((x + i, y + h - 1), C('785420'))


def tatters(seed, gold=True):
    def deco(img, glow, r, face):
        x, y, w, h = r
        if face not in ('north', 'south'):
            return
        rnd = random.Random(seed)
        if gold:
            d = ImageDraw.Draw(img)
            d.line([(x, y), (x, y + h - 1)], fill=C('a87c30'))
            d.line([(x + w - 1, y), (x + w - 1, y + h - 1)], fill=C('785420'))
            for yy in range(y + 3, y + h - 7, 7):
                stamp(img, glow, x + w // 2 - 2, yy, ['.g...', 'g.o..', '.ogo.', '..o.g', '...g.'], PAL)
        cut = 0
        for i in range(w):
            if i % 2 == 0:
                cut = rnd.randrange(0, 6)
            for k in range(cut + (i % 2)):
                img.putpixel((x + i, y + h - 1 - k), (0, 0, 0, 0))
        for _ in range(w // 4):
            hx, hy = rnd.randrange(w - 1), rnd.randrange(h // 2, h - 4)
            for a, b in ((0, 0), (1, 0), (0, 1)):
                img.putpixel((x + hx + a, y + hy + b), (0, 0, 0, 0))
    return deco


def feather(img, glow, r, face):
    """Pluma negra que se apaga en violeta, con el cañón claro y el borde roído."""
    x, y, w, h = r
    if face not in ('north', 'south'):
        return
    rnd = random.Random(w * 100 + h)
    cx = (w - 1) / 2
    nicks = [(rnd.randrange(h // 3, max(h // 3 + 1, h - 5)), rnd.choice((0, w - 1))) for _ in range(3)]
    for j in range(h):
        half = w / 2
        if j > h - w:
            half = max(0.6, (h - j) / w * w / 2 + 0.2)
        if j < 4:
            half = min(half, 1.2 + j)
        t = j / h
        for i in range(w):
            off = abs(i - cx)
            if off > half or any(0 <= j - ny < 3 and abs(i - nx) <= 2 - (j - ny) for ny, nx in nicks):
                img.putpixel((x + i, y + j), (0, 0, 0, 0))
                continue
            k = max(0, t - 0.5) * 2 + (rnd.random() - 0.5) * 0.12
            col = ['100e1a', '141022', '1c1430', '2a1c4a', '40286e', '5c3e9a'][max(0, min(5, int(k * 5.2)))]
            if (j - int(off)) % 4 == 0:
                col = '0a0912' if t < 0.8 else '2a1c4a'
            if off > half - 1:
                col = '07060c'
            if off > half - 2 and i < cx and off <= half - 1:
                col = '2c2840' if t < 0.75 else '7a58c0'
            if off < 0.6 and i <= cx:
                col = '343048' if t < 0.7 else '6a4cac'
            img.putpixel((x + i, y + j), C(col))
            if j > h - 4 and off < 1.2 and w % 2 == 0:
                img.putpixel((x + i, y + j), C('a888ff'))
                glow.putpixel((x + i, y + j), C('a888ff'))


def build():
    m = Model('abaddon', 256)
    m.bone('root')
    body = m.bone('body', 'root', (0, 30, 0))
    body.cube((-7, 30, -4), (14, 6, 8), IRON)
    body.cube((-8, 33, -5), (16, 3, 10), GOLD)
    body.cube((-3, 29, -6), (6, 7, 2), GOLD, deco=front(['.gg.', 'gkkg', 'gkkg', '.gg.', '.kk.'], dy=1))

    # piernas acorazadas, con garras
    for side, s in ((1, 'r'), (-1, 'l')):
        leg = m.bone('leg_' + s, 'body', (4 * side, 31, 0))
        leg.cube((4 * side - 3, 17, -3), (6, 14, 6), IRON_D)
        leg.cube((4 * side - 3.5, 22, -4), (7, 8, 2), IRON, deco=trim)
        shin = m.bone('shin_' + s, 'leg_' + s, (4 * side, 17, 0))
        shin.cube((4 * side - 2.5, 3, -2.5), (5, 14, 5), IRON)
        shin.cube((4 * side - 3, 13, -5), (6, 6, 3), GOLD, deco=front(['..hh..', '.hkkh.', '..kk..'], dy=1))
        shin.cube((4 * side - 3, 0, -5), (6, 4, 9), IRON)
        for dx in (-3, -0.5, 2):
            shin.cube((4 * side + dx, 0, -8), (1, 2, 3), BONE)

    # faldón partido: delante, detrás y a los costados
    for name, x0, w, z, seed, gold in (('flap_f', -5, 10, -5.6, 3, True), ('flap_b', -8, 16, 5.0, 9, False)):
        f = m.bone(name, 'body', (0, 32, z))
        f.cube((x0, 8, z), (w, 25, 0), CLOTH, deco=tatters(seed, gold))
    for side, s in ((1, 'r'), (-1, 'l')):
        f = m.bone('flap_' + s, 'body', (7 * side, 33, 0), (0, 0, 9 * side))
        f.cube((7 * side - (0 if side > 0 else 1), 14, -4), (1, 19, 9), CLOTH)
        f.cube((8 * side - (0 if side > 0 else 2), 24, -3), (2, 10, 7), IRON, deco=trim)

    torso = m.bone('torso', 'body', (0, 36, 0))
    torso.cube((-5, 36, -3), (10, 6, 6), IRON_D, deco=front(['gddddddg', '.gddddg.', '..gddg..', '...gg...'], dy=1))
    torso.cube((-8, 42, -5), (16, 14, 10), IRON, deco=breast)
    torso.cube((-6, 55, -4), (12, 3, 8), GOLD)
    torso.cube((-4, 57, -3), (8, 3, 6), SKIN)
    for k, y in enumerate((38, 43, 48, 53)):                       # espinazo
        torso.cube((-1.5, y, 4.5), (3, 3, 3 + (k % 2)), BONE)

    # cabeza
    head = m.bone('head', 'torso', (0, 59, 0))
    head.cube((-5, 59, -5), (10, 11, 10), IRON, deco=mask)
    head.cube((-6, 68, -6), (12, 3, 12), GOLD, deco=front(['h.o.pp.o.h', 'o.g.vv.g.o'], 'pv', dy=0))
    for x, z, h in ((-6, -6, 6), (-2.5, -6.5, 4), (-1, -6.8, 8), (1.5, -6.5, 4), (5, -6, 6), (-6.5, -1, 5), (5.5, -1, 5),
                    (-6, 4, 7), (-1, 4.5, 9), (5, 4, 7)):
        head.cube((x, 70, z), (1 if h != 8 else 2, h, 1), GOLD)
    for side, s in ((1, 'r'), (-1, 'l')):
        head.cube((5 * side - (0 if side > 0 else 1), 59, -5), (1, 8, 6), IRON_D)
        mand = m.bone('mandible_' + s, 'head', (4 * side, 60, -5), (0, 0, -18 * side))
        mand.cube((4 * side - 1, 54, -6), (2, 6, 2), BONE)
        mand.cube((4 * side - 1 - side, 52, -6), (2, 3, 2), BONE)
        horn = m.bone('horn_' + s, 'head', (5 * side, 66, 1), (25, 0, -52 * side))
        horn.cube((5 * side - 1.5, 66, -0.5), (3, 9, 3), CHITIN)
        tip = m.bone('horntip_' + s, 'horn_' + s, (5 * side, 75, 1), (18, 0, 36 * side))
        tip.cube((5 * side - 1, 74, 0), (2, 8, 2), CHITIN)

    halo = m.bone('halo', 'head', (0, 70, 8))
    for k in range(14):
        if k in (2, 3, 9):                                          # el halo está roto
            continue
        seg = m.bone('halo%d' % k, 'halo', (0, 70, 8), (0, 0, k * 360 / 14))
        seg.cube((-3.5, 84, 7.5), (7, 2, 1), GOLD, deco=lambda img, g, r, f: f == 'north' and ImageDraw.Draw(g).rectangle(
            [r[0], r[1], r[0] + r[2] - 1, r[1] + r[3] - 1], fill=C('d0a648')))
        if k % 2 == 0:
            seg.cube((-0.5, 86, 7.5), (1, 4, 1), GOLD)

    # hombreras con forma de cabeza de langosta, brazos y manos
    for side, s in ((1, 'r'), (-1, 'l')):
        X = lambda x0, w: x0 if side > 0 else -x0 - w
        arm = m.bone('arm_' + s, 'torso', (10 * side, 53, 0), (0, 0, 9 * side))
        arm.cube((X(8, 9), 50, -6), (9, 9, 12), IRON, deco=front(['gggggggg.', '.vv....vv', '.wv....vw', '.........',
                                                                  '.kkkkkkk.', '.k.k.k.k.'], 'vw', dx=0, dy=1))
        arm.cube((X(9, 10), 58, -5), (10, 3, 10), GOLD)
        for dz, h in ((-4, 6), (0, 8), (4, 5)):
            arm.cube((X(14, 2), 61, dz - 1), (2, h, 2), BONE)
        arm.cube((X(8.5, 5), 41, -2.5), (5, 10, 5), IRON_D)
        fore = m.bone('fore_' + s, 'arm_' + s, (11 * side, 41, 0))
        fore.cube((X(8, 6), 29, -3), (6, 12, 6), IRON, deco=trim)
        fore.cube((X(12, 4), 34, -1), (4, 8, 2), CHITIN)
        fore.cube((X(8.5, 5), 25, -2.5), (5, 4, 5), SKIN)
        for dx in (8.5, 10.5, 12.5):
            fore.cube((X(dx, 1), 22, -3), (1, 4, 1), BONE)
        # grilletes con su cadena
        fore.cube((X(7.5, 7), 29, -3.5), (7, 2, 7), GOLD)
        ch = m.bone('chain_' + s, 'fore_' + s, (14 * side, 29, 0))
        for k in range(6):
            if k % 2:
                ch.cube((X(13.5, 1), 26 - k * 3, -1), (1, 4, 2), IRON)
            else:
                ch.cube((X(13, 2), 26 - k * 3, -0.5), (2, 4, 1), IRON)

    # la llave del pozo
    key = m.bone('key', 'fore_r', (11, 26, -3), (0, 0, -20))
    key.cube((10, 4, -4), (2, 62, 2), IRON)
    for y in (10, 22, 32, 56):
        key.cube((9.5, y, -4.5), (3, 2, 3), GOLD)
    key.cube((7, 66, -4), (8, 3, 2), GOLD)                         # el ojo de la llave: un aro
    key.cube((5, 69, -4), (3, 9, 2), GOLD)
    key.cube((14, 69, -4), (3, 9, 2), GOLD)
    key.cube((7, 78, -4), (8, 3, 2), GOLD)
    key.cube((9.5, 71.5, -4.5), (3, 4, 3), GLOW)
    key.cube((10, 81, -4), (2, 5, 2), BONE)
    for y, w, h in ((4, 10, 4), (11, 6, 3), (16, 9, 4)):            # los dientes, que cortan
        key.cube((12, y, -3.5), (w, h, 1), GOLD)
        key.cube((12 + w, y - 2, -3.5), (2, h, 1), BONE)
    key.cube((10, -1, -4), (2, 5, 2), BONE)

    # cola de escorpión
    parent, base = 'body', (0, 33, 4)
    px, py, pz = base
    for i, (ln, th, turn) in enumerate(((11, 5, 128), (11, 5, -24), (10, 4, -32), (10, 4, -38), (9, 3, -34))):
        b = m.bone('tail%d' % i, parent, (px, py, pz), (turn, 0, 0))
        b.cube((-th / 2, py, pz - th / 2), (th, ln, th), CHITIN)
        b.cube((-th / 2 - 0.5, py + ln - 3, pz - th / 2 - 0.5), (th + 1, 2, th + 1), IRON)
        if i % 2 == 0:
            b.cube((-0.5, py + 3, pz + th / 2), (1, 3, 2), BONE)
        parent, py = b.name, py + ln
    sting = m.bone('sting', parent, (0, py, pz), (-28, 0, 0))
    sting.cube((-2.5, py, pz - 2.5), (5, 5, 5), CHITIN)
    sting.cube((-1.5, py + 1, pz - 3), (3, 3, 1), GLOW)
    sting.cube((-1, py + 5, pz - 1), (2, 5, 2), BONE)
    sting.cube((-0.5, py + 9, pz - 2), (1, 4, 1), GLOW)

    # alas: par grande arriba, par roído abajo; "tip" es la parte que se rompe al caer
    def spine(bone_name, parent_name, a, elev, length, th, side):
        b = m.bone(bone_name, parent_name, a, (0, 0, -side * (90 - elev)))
        b.cube((a[0] - th / 2, a[1], a[2] - th / 2), (th, length, th), IRON)
        b.cube((a[0] - th / 2 - 0.5, a[1] + length - 3, a[2] - th / 2 - 0.5), (th + 1, 4, th + 1), GOLD)
        return (a[0] + side * length * math.cos(math.radians(elev)), a[1] + length * math.sin(math.radians(elev)), a[2])

    def plume(name, parent_name, at, turn, length, width, side, z):
        f = m.bone(name, parent_name, (at[0], at[1], z), (0, 0, side * turn))
        f.cube((at[0] - width / 2, at[1] - length, z), (width, length, 0), CLOTH, deco=feather)

    for side, s in ((1, 'r'), (-1, 'l')):
        for prefix, start, e1, l1, e2, l2, sizes, z in (
                ('wing', (5 * side, 52, 6), 48, 24, 14, 30, (1.0, 11), 7.0),
                ('lwing', (4 * side, 45, 6), -8, 18, -34, 20, (0.68, 9), 8.5)):
            k_len, width = sizes
            w = prefix + '_' + s
            m.bone(w, 'torso', start)
            elbow = spine(w + '_bone', w, start, e1, l1, 4 if prefix == 'wing' else 3, side)
            tip = w + 'tip'
            m.bone(prefix + 'tip_' + s, w, elbow)
            tip = prefix + 'tip_' + s
            end = spine(tip + '_bone', tip, elbow, e2, l2, 3, side)
            for k in range(6):                                     # plumas interiores (quedan de muñón)
                t = k / 5
                at = (start[0] + (elbow[0] - start[0]) * t, start[1] + (elbow[1] - start[1]) * t)
                plume('%s_in%d' % (w, k), w, at, 2 + 30 * t, int((18 + 12 * t) * k_len), width, side, z + k * 0.12)
                if k % 2 == 0:
                    plume('%s_cov%d' % (w, k), w, at, 6 + 30 * t, int((11 + 4 * t) * k_len), width - 1, side, z - 0.7)
            for k in range(10):
                t = k / 9
                at = (elbow[0] + (end[0] - elbow[0]) * t, elbow[1] + (end[1] - elbow[1]) * t)
                plume('%s_out%d' % (w, k), tip, at, 34 + 86 * t ** 1.5, int((34 + 14 * math.sin(t * 2.6)) * k_len), width,
                      side, z + 0.75 + k * 0.1)
                if k % 2 == 1:
                    plume('%s_ocov%d' % (w, k), tip, at, 40 + 70 * t, int(17 * k_len), width - 1, side, z - 0.5)

    animations(m)
    return m


def rot(*keys):
    return {'rot': list(keys)}


def pos(*keys):
    return {'pos': list(keys)}


def wings(keys, lower=0.7, tipk=0.6, fold=None):
    """keys = [(t, alzado, plegado hacia atrás)] para las cuatro alas."""
    out = {}
    for side, s in ((1, 'r'), (-1, 'l')):
        for prefix, k in (('wing', 1.0), ('lwing', lower)):
            out['%s_%s' % (prefix, s)] = {'rot': [(t, (0, -side * f * k, side * up * k)) + tuple(e) for t, up, f, *e in keys]}
            out['%stip_%s' % (prefix, s)] = {'rot': [(t, (0, -side * f * k * 0.5, side * up * tipk)) + tuple(e)
                                                     for t, up, f, *e in keys]}
    return out


def tail(length, sway, curl=0.0, phase=0.0):
    out = {}
    for i in range(5):
        keys = []
        for n in range(9):
            t = length * n / 8
            a = math.sin(n / 8 * math.pi * 2 - i * 0.7 + phase)
            keys.append((round(t, 3), (curl + sway * 0.5 * math.cos(n / 8 * math.pi * 2 - i * 0.7), 0, sway * a)))
        out['tail%d' % i] = {'rot': keys}
    return out


def tail_keys(*keys):
    """keys = [(t, enrosque por tramo, easing)]: positivo estira hacia atrás, negativo la dispara por arriba."""
    return {'tail%d' % i: {'rot': [(t, (c, 0, 0)) + tuple(e) for t, c, *e in keys]} for i in range(5)}


def flaps(*keys):
    """Faldón: (t, grados) hacia atrás."""
    return dict(flap_f=rot(*[(t, (-a * 0.4, 0, 0)) + tuple(e) for t, a, *e in keys]),
                flap_b=rot(*[(t, (a, 0, 0)) + tuple(e) for t, a, *e in keys]))


def animations(m):
    def anim(name, length, loop, *groups, **bones):
        for g in groups:
            bones.update(g)
        m.anim(name, length, loop, **bones)

    hover_legs = dict(leg_r=rot((0, (14, 0, 0))), shin_r=rot((0, (-34, 0, 0))), leg_l=rot((0, (-4, 0, 0))), shin_l=rot((0, (-16, 0, 0))))
    hang_r = dict(arm_r=rot((0, (12, 0, 6))), fore_r=rot((0, (30, 0, 0))), key=rot((0, (-40, 0, 0))))

    # en el aire: aleteo pesado, el cuerpo sube con cada golpe de ala
    anim('idle', 2.4, True, wings([(0, -10, 8), (0.9, 34, 0, S), (1.5, -26, 18, I), (2.4, -10, 8, S)]), tail(2.4, 8),
         flaps((0, 6), (1.2, 16, S), (2.4, 6, S)), hover_legs, hang_r,
         body=pos((0, (0, 0, 0)), (0.9, (0, -2, 0), S), (1.5, (0, 3, 0), O), (2.4, (0, 0, 0), S)),
         arm_l=rot((0, (10, 0, -14)), (1.2, (18, 0, -22), S), (2.4, (10, 0, -14), S)),
         fore_l=rot((0, (28, 0, 0))), halo=rot((0, (0, 0, 0)), (2.4, (0, 0, 25.7))),
         head=rot((0, (-4, 0, 0)), (1.2, (-8, 0, 0), S), (2.4, (-4, 0, 0), S)))

    anim('intro', 4.0, False,
         wings([(0, -55, 70), (1.6, -55, 70), (2.8, 40, -6, O), (3.2, 46, -8), (3.6, -20, 14, I), (4.0, -8, 8, S)]),
         flaps((0, 0), (2.6, 2), (3.0, 34, O), (4.0, 8, S)), hover_legs,
         body=pos((0, (0, -8, 0)), (2.6, (0, 0, 0), S), (3.0, (0, 6, 0), O), (4.0, (0, 0, 0), S)),
         torso=rot((0, (-26, 0, 0)), (1.8, (-24, 0, 0)), (2.9, (10, 0, 0), O), (4.0, (0, 0, 0), S)),
         head=rot((0, (-34, 0, 0)), (2.0, (-32, 0, 0)), (3.0, (18, 0, 0), O), (4.0, (-4, 0, 0), S)),
         arm_r=rot((0, (50, 0, -16)), (2.0, (50, 0, -16)), (2.9, (30, 0, 70), O), (4.0, (12, 0, 6), S)),
         arm_l=rot((0, (50, 0, 16)), (2.0, (50, 0, 16)), (2.9, (30, 0, -96), O), (4.0, (10, 0, -14), S)),
         fore_r=rot((0, (70, 0, 0)), (2.9, (20, 0, 0), O), (4.0, (30, 0, 0), S)),
         fore_l=rot((0, (70, 0, 0)), (2.9, (10, 0, 0), O), (4.0, (28, 0, 0), S)),
         key=rot((0, (-60, 0, 0)), (4.0, (-40, 0, 0), S)),
         halo={'scale': [(0, (0.01, 0.01, 0.01)), (2.6, (0.01, 0.01, 0.01)), (3.1, (1.25, 1.25, 1), O), (3.5, (1, 1, 1), S)]},
         **tail(4.0, 5))

    anim('sweep', 0.7, False,
         wings([(0, -10, 8), (0.45, 8, 55, O), (0.7, -6, -50, I)], lower=0.9),
         flaps((0, 6), (0.7, 26)), hover_legs, hang_r,
         body=rot((0, (0, 0, 0)), (0.45, (0, -30, 0), O), (0.7, (0, 40, 0), I)),
         torso=rot((0, (0, 0, 0)), (0.45, (8, -16, 0), O), (0.7, (-14, 20, 0), I)),
         arm_l=rot((0, (10, 0, -14)), (0.45, (60, 0, -60), O), (0.7, (80, 40, -20), I)),
         **tail_keys((0, 0), (0.45, 6), (0.7, -8, I)))

    # baja y clava la llave: la ventana para pegarle
    anim('perch', 3.0, False,
         wings([(0, 30, 0), (0.25, -34, 30, I), (2.4, -30, 34), (3.0, 36, 0, O)]),
         flaps((0, 30), (0.3, 0, O), (3.0, 8)),
         body=pos((0, (0, 0, 0)), (0.25, (0, -9, 0), I), (2.4, (0, -8, 0)), (3.0, (0, 0, 0), O)),
         torso=rot((0, (0, 0, 0)), (0.25, (-28, 0, 0), I), (1.3, (-22, 0, 0), S), (2.4, (-28, 0, 0), S), (3.0, (0, 0, 0), O)),
         head=rot((0, (0, 0, 0)), (0.3, (-16, 0, 0)), (1.3, (-4, 8, 0), S), (2.4, (-16, -6, 0), S), (3.0, (0, 0, 0))),
         leg_r=rot((0, (30, 0, 0)), (0.25, (78, 0, 0), I), (2.4, (78, 0, 0)), (3.0, (14, 0, 0), S)),
         shin_r=rot((0, (-40, 0, 0)), (0.25, (-92, 0, 0), I), (2.4, (-92, 0, 0)), (3.0, (-34, 0, 0), S)),
         leg_l=rot((0, (10, 0, 0)), (0.25, (6, 0, 0), I), (2.4, (6, 0, 0)), (3.0, (-4, 0, 0), S)),
         shin_l=rot((0, (-20, 0, 0)), (0.25, (-96, 0, 0), I), (2.4, (-96, 0, 0)), (3.0, (-16, 0, 0), S)),
         arm_r=rot((0, (90, 0, 10)), (0.25, (52, 0, 4), I), (2.4, (52, 0, 4)), (3.0, (12, 0, 6), S)),
         fore_r=rot((0, (10, 0, 0)), (0.25, (44, 0, 0), I), (2.4, (44, 0, 0)), (3.0, (30, 0, 0), S)),
         key=rot((0, (-90, 0, 0)), (0.25, (-70, 0, 0), I), (2.4, (-70, 0, 0)), (3.0, (-40, 0, 0), S)),
         arm_l=rot((0, (20, 0, -30)), (0.25, (40, 0, -12), I), (2.4, (40, 0, -12)), (3.0, (10, 0, -14), S)),
         **tail_keys((0, 0), (0.3, 7), (2.4, 7), (3.0, 0)))

    anim('dive_wind', 1.1, False,
         wings([(0, -10, 8), (0.8, 52, -14, O), (1.1, 58, -18)]), flaps((0, 6), (1.1, 2)), hover_legs,
         body=pos((0, (0, 0, 0)), (0.9, (0, 4, 3), O)),
         torso=rot((0, (0, 0, 0)), (0.8, (16, 0, 0), O)),
         head=rot((0, (0, 0, 0)), (0.8, (-22, 0, 0), O)),
         arm_r=rot((0, (12, 0, 6)), (0.8, (160, 0, 20), O), (1.1, (168, 0, 20))),
         fore_r=rot((0, (30, 0, 0)), (0.8, (20, 0, 0), O)),
         key=rot((0, (-40, 0, 0)), (0.8, (-10, 0, 0), O)),
         arm_l=rot((0, (10, 0, -14)), (0.8, (100, 0, -20), O)),
         **tail_keys((0, 0), (0.9, -5, O)))

    anim('dive', 1.1, False,
         wings([(0, 58, -18), (0.2, 24, 62, I), (1.1, 20, 66)]), flaps((0, 2), (0.2, 62, O), (1.1, 58)),
         body=rot((0, (0, 0, 0)), (0.18, (-48, 0, 0), I), (1.1, (-48, 0, 0))),
         head=rot((0, (-22, 0, 0)), (0.18, (34, 0, 0), I), (1.1, (34, 0, 0))),
         arm_r=rot((0, (168, 0, 20)), (0.2, (84, 0, 4), I), (1.1, (84, 0, 4))),
         fore_r=rot((0, (20, 0, 0)), (0.2, (4, 0, 0), I)),
         key=rot((0, (-10, 0, 0)), (0.2, (-176, 0, 0), I), (1.1, (-176, 0, 0))),
         arm_l=rot((0, (100, 0, -20)), (0.2, (-40, 0, -34), I), (1.1, (-40, 0, -34))),
         leg_r=rot((0, (-24, 0, 0))), shin_r=rot((0, (-22, 0, 0))), leg_l=rot((0, (-40, 0, 0))), shin_l=rot((0, (-10, 0, 0))),
         **tail_keys((0, -5), (0.2, 9, O), (1.1, 9)))

    # langostas: abre el peto y las suelta (0,8 s)
    anim('locust', 1.8, False,
         wings([(0, -10, 8), (0.6, 40, -10, O), (0.85, -14, -24, I), (1.8, -10, 8, S)]), flaps((0, 6), (0.85, 24), (1.8, 6, S)),
         hover_legs, hang_r,
         torso=rot((0, (0, 0, 0)), (0.65, (-18, 0, 0), O), (0.85, (20, 0, 0), I), (1.35, (18, 0, 0)), (1.8, (0, 0, 0), S)),
         head=rot((0, (0, 0, 0)), (0.65, (-20, 0, 0), O), (0.85, (30, 0, 0), I), (1.35, (28, 0, 0)), (1.8, (0, 0, 0), S)),
         mandible_r=rot((0, (0, 0, 0)), (0.85, (0, 0, 34), O), (1.35, (0, 0, 30)), (1.8, (0, 0, 0), S)),
         mandible_l=rot((0, (0, 0, 0)), (0.85, (0, 0, -34), O), (1.35, (0, 0, -30)), (1.8, (0, 0, 0), S)),
         arm_l=rot((0, (10, 0, -14)), (0.65, (70, 30, -10), O), (0.85, (30, -20, -100), I), (1.35, (30, -20, -96)), (1.8, (10, 0, -14), S)),
         fore_l=rot((0, (28, 0, 0)), (0.65, (90, 0, 0), O), (0.85, (10, 0, 0), I), (1.8, (28, 0, 0), S)),
         **tail(1.8, 14))

    # pozos: levanta la llave y la gira como abriendo una cerradura (0,6 s)
    anim('pits', 1.4, False,
         wings([(0, -10, 8), (0.55, 36, 0, O), (0.7, -22, 14, I), (1.4, -10, 8, S)]), flaps((0, 6), (0.7, 20), (1.4, 6, S)),
         hover_legs,
         torso=rot((0, (0, 0, 0)), (0.55, (12, -14, 0), O), (0.7, (-20, 12, 0), I), (1.4, (0, 0, 0), S)),
         head=rot((0, (0, 0, 0)), (0.7, (-18, 0, 0), I), (1.4, (0, 0, 0), S)),
         arm_r=rot((0, (12, 0, 6)), (0.55, (140, 0, 16), O), (0.7, (58, 0, 0), I), (1.1, (58, 0, 0)), (1.4, (12, 0, 6), S)),
         fore_r=rot((0, (30, 0, 0)), (0.55, (40, 0, 0), O), (0.7, (8, 0, 0), I), (1.4, (30, 0, 0), S)),
         key=rot((0, (-40, 0, 0)), (0.55, (-20, 0, 0), O), (0.7, (-160, 0, 0), I), (0.95, (-160, 90, 0), S), (1.4, (-40, 0, 0), S)),
         arm_l=rot((0, (10, 0, -14)), (0.55, (70, 0, -50), O), (1.4, (10, 0, -14), S)),
         **tail(1.4, 10))

    anim('dark', 1.7, False,
         wings([(0, -10, 8), (0.75, -30, -55, S), (0.9, 56, -4, I), (1.35, 52, -4), (1.7, -10, 8, S)], lower=0.8),
         flaps((0, 6), (0.9, 40, O), (1.7, 6, S)), hover_legs, hang_r,
         body=pos((0, (0, 0, 0)), (0.75, (0, -3, 0), S), (0.9, (0, 6, 0), O), (1.7, (0, 0, 0), S)),
         torso=rot((0, (0, 0, 0)), (0.75, (-24, 0, 0), S), (0.9, (16, 0, 0), I), (1.35, (14, 0, 0)), (1.7, (0, 0, 0), S)),
         head=rot((0, (0, 0, 0)), (0.75, (-30, 0, 0), S), (0.9, (26, 0, 0), I), (1.7, (0, 0, 0), S)),
         arm_l=rot((0, (10, 0, -14)), (0.75, (60, 30, 6), S), (0.9, (20, 0, -118), I), (1.35, (20, 0, -112)), (1.7, (10, 0, -14), S)),
         halo={'rot': [(0, (0, 0, 0)), (0.9, (0, 0, -50), I), (1.7, (0, 0, -360), O)],
               'scale': [(0, (1, 1, 1)), (0.9, (1.5, 1.5, 1), O), (1.7, (1, 1, 1), S)]},
         **tail(1.7, 6))

    # ------------------------------------------------ caído
    stance = dict(leg_r=rot((0, (-6, 0, 5))), leg_l=rot((0, (10, 0, -5))))
    anim('ground_idle', 3.0, True, wings([(0, -26, 26), (1.5, -20, 22, S), (3.0, -26, 26, S)]), tail(3.0, 9), stance, flaps((0, 2)),
         torso=rot((0, (-8, 0, 0)), (1.5, (-4, 0, 0), S), (3.0, (-8, 0, 0), S)),
         head=rot((0, (2, 0, 0)), (1.5, (6, 4, 0), S), (3.0, (2, 0, 0), S)),
         arm_r=rot((0, (20, 0, 8))), fore_r=rot((0, (24, 0, 0))), key=rot((0, (-44, 0, 0))),
         arm_l=rot((0, (6, 0, -12)), (1.5, (10, 0, -16), S), (3.0, (6, 0, -12), S)), fore_l=rot((0, (20, 0, 0))))

    anim('walk', 1.2, True, wings([(0, -26, 28), (0.6, -18, 24, S), (1.2, -26, 28, S)]), tail(1.2, 12),
         flaps((0, 10), (0.3, 22, S), (0.6, 10, S), (0.9, 22, S), (1.2, 10, S)),
         body=pos((0, (0, 0, 0)), (0.3, (0, 1.6, 0), O), (0.6, (0, 0, 0), I), (0.9, (0, 1.6, 0), O), (1.2, (0, 0, 0), I)),
         torso=rot((0, (-16, 5, 0)), (0.6, (-16, -5, 0), S), (1.2, (-16, 5, 0), S)),
         head=rot((0, (10, -4, 0)), (0.6, (10, 4, 0), S), (1.2, (10, -4, 0), S)),
         leg_r=rot((0, (32, 0, 0)), (0.6, (-30, 0, 0), S), (1.2, (32, 0, 0), S)),
         leg_l=rot((0, (-30, 0, 0)), (0.6, (32, 0, 0), S), (1.2, (-30, 0, 0), S)),
         shin_r=rot((0, (-8, 0, 0)), (0.6, (-10, 0, 0)), (0.9, (-56, 0, 0), S), (1.2, (-8, 0, 0), S)),
         shin_l=rot((0, (-10, 0, 0)), (0.3, (-56, 0, 0), S), (0.6, (-8, 0, 0), S), (1.2, (-10, 0, 0))),
         arm_r=rot((0, (4, 0, 10)), (0.6, (30, 0, 10), S), (1.2, (4, 0, 10), S)), fore_r=rot((0, (24, 0, 0))),
         key=rot((0, (-70, 0, 0))),
         arm_l=rot((0, (34, 0, -12)), (0.6, (-24, 0, -12), S), (1.2, (34, 0, -12), S)), fore_l=rot((0, (30, 0, 0))))

    anim('attack', 0.55, False,
         torso=rot((0, (0, 0, 0)), (0.18, (8, -36, 0), O), (0.32, (-16, 34, 0), I), (0.55, (0, 0, 0), S)),
         arm_r=rot((0, (20, 0, 8)), (0.18, (110, -30, 60), O), (0.32, (70, 50, -8), I), (0.55, (20, 0, 8), S)),
         fore_r=rot((0, (24, 0, 0)), (0.18, (60, 0, 0), O), (0.32, (8, 0, 0), I), (0.55, (24, 0, 0), S)),
         key=rot((0, (-44, 0, 0)), (0.18, (-90, 0, 0), O), (0.32, (-120, 0, 0), I), (0.55, (-44, 0, 0), S)))

    anim('slam_wind', 1.4, False, wings([(0, -26, 26), (1.1, 44, -10, O), (1.4, 50, -14)]), flaps((0, 2), (1.4, 8)),
         body=pos((0, (0, 0, 0)), (0.6, (0, -4, 0), O), (1.1, (0, 4, 0), S), (1.4, (0, 7, 0), O)),
         torso=rot((0, (-8, 0, 0)), (1.1, (18, 0, 0), O), (1.4, (24, 0, 0))),
         head=rot((0, (0, 0, 0)), (1.2, (-24, 0, 0), O)),
         leg_r=rot((0, (0, 0, 0)), (0.6, (36, 0, 0), O), (1.4, (30, 0, 0), S)),
         shin_r=rot((0, (0, 0, 0)), (0.6, (-62, 0, 0), O), (1.4, (-50, 0, 0), S)),
         leg_l=rot((0, (0, 0, 0)), (0.6, (30, 0, 0), O), (1.4, (-6, 0, 0), S)),
         shin_l=rot((0, (0, 0, 0)), (0.6, (-60, 0, 0), O), (1.4, (-30, 0, 0), S)),
         arm_r=rot((0, (20, 0, 8)), (1.1, (170, 0, 6), O), (1.4, (188, 0, 6))),
         arm_l=rot((0, (6, 0, -12)), (1.1, (160, 0, -6), O), (1.4, (176, 0, -6))),
         fore_r=rot((0, (24, 0, 0)), (1.2, (40, 0, 0), O)), fore_l=rot((0, (20, 0, 0)), (1.2, (40, 0, 0), O)),
         key=rot((0, (-44, 0, 0)), (1.1, (-30, 0, 0), O)),
         **tail_keys((0, 0), (1.2, -6, O)))

    anim('slam', 0.6, False, wings([(0, 50, -14), (0.12, -40, 30, I), (0.6, -30, 26, S)]), flaps((0, 30), (0.2, 0), (0.6, 2)),
         body=pos((0, (0, 7, 0)), (0.1, (0, -10, 0), I), (0.4, (0, -9, 0)), (0.6, (0, -3, 0), S)),
         torso=rot((0, (24, 0, 0)), (0.1, (-40, 0, 0), I), (0.4, (-36, 0, 0)), (0.6, (-14, 0, 0), S)),
         leg_r=rot((0, (30, 0, 0)), (0.1, (70, 0, 0), I), (0.6, (30, 0, 0), S)),
         shin_r=rot((0, (-50, 0, 0)), (0.1, (-90, 0, 0), I), (0.6, (-40, 0, 0), S)),
         leg_l=rot((0, (-6, 0, 0)), (0.1, (4, 0, 0), I)), shin_l=rot((0, (-30, 0, 0)), (0.1, (-90, 0, 0), I), (0.6, (-30, 0, 0), S)),
         arm_r=rot((0, (188, 0, 6)), (0.1, (44, 0, 2), I), (0.6, (36, 0, 6), S)),
         arm_l=rot((0, (176, 0, -6)), (0.1, (44, 0, -2), I), (0.6, (20, 0, -10), S)),
         fore_r=rot((0, (40, 0, 0)), (0.1, (6, 0, 0), I)), fore_l=rot((0, (40, 0, 0)), (0.1, (6, 0, 0), I)),
         key=rot((0, (-30, 0, 0)), (0.1, (-110, 0, 0), I), (0.6, (-80, 0, 0), S)),
         **tail_keys((0, -6), (0.12, 8, I), (0.6, 0, S)))

    anim('charge_wind', 1.2, False, wings([(0, -26, 26), (0.9, 24, -16, O)]), flaps((0, 2), (1.2, 4)),
         body=pos((0, (0, 0, 0)), (0.9, (0, -5, 3), O)),
         torso=rot((0, (-8, 0, 0)), (0.9, (-34, 0, 0), O)),
         head=rot((0, (0, 0, 0)), (0.9, (28, 0, 0), O)),
         leg_r=rot((0, (0, 0, 0)), (0.9, (48, 0, 0), O)), shin_r=rot((0, (0, 0, 0)), (0.9, (-64, 0, 0), O)),
         leg_l=rot((0, (0, 0, 0)), (0.9, (-24, 0, 0), O)), shin_l=rot((0, (0, 0, 0)), (0.9, (-30, 0, 0), O)),
         arm_r=rot((0, (20, 0, 8)), (0.9, (-30, 0, 24), O)), fore_r=rot((0, (24, 0, 0)), (0.9, (70, 0, 0), O)),
         key=rot((0, (-44, 0, 0)), (0.9, (-100, 0, 0), O)),
         arm_l=rot((0, (6, 0, -12)), (0.9, (60, 0, -30), O)),
         **tail_keys((0, 0), (1.0, -7, O)))

    run = lambda a, b: rot((0, (a, 0, 0)), (0.25, (b, 0, 0), S), (0.5, (a, 0, 0), S), (0.75, (b, 0, 0), S), (1.0, (a, 0, 0), S))
    anim('charge', 1.0, False, wings([(0, 24, -16), (0.2, -8, 58, I), (1.0, -8, 60)]), flaps((0, 4), (0.2, 52, O), (1.0, 50)),
         torso=rot((0, (-40, 0, 0))), head=rot((0, (32, 0, 0))),
         leg_r=run(46, -40), leg_l=run(-40, 46), shin_r=run(-20, -70), shin_l=run(-70, -20),
         arm_r=rot((0, (78, 0, 8))), fore_r=rot((0, (20, 0, 0))), key=rot((0, (-170, 0, 0))),
         arm_l=rot((0, (-44, 0, -28))),
         **tail_keys((0, 8), (1.0, 8)))

    anim('fall', 1.0, True, wings([(0, 30, -10), (0.25, -30, 20, S), (0.5, 24, 6, S), (0.75, -22, -10, S), (1.0, 30, -10, S)]),
         tail(1.0, 26), flaps((0, -20), (0.5, -34, S), (1.0, -20, S)),
         body=rot((0, (26, 0, -12)), (0.5, (34, 0, 14), S), (1.0, (26, 0, -12), S)),
         head=rot((0, (-20, 0, 0)), (0.5, (-4, 14, 0), S), (1.0, (-20, 0, 0), S)),
         arm_r=rot((0, (120, 0, 50)), (0.5, (60, 0, 90), S), (1.0, (120, 0, 50), S)),
         arm_l=rot((0, (50, 0, -100)), (0.5, (130, 0, -50), S), (1.0, (50, 0, -100), S)),
         leg_r=rot((0, (50, 0, 0)), (0.5, (0, 0, 0), S), (1.0, (50, 0, 0), S)),
         leg_l=rot((0, (0, 0, 0)), (0.5, (50, 0, 0), S), (1.0, (0, 0, 0), S)),
         shin_r=rot((0, (-60, 0, 0))), shin_l=rot((0, (-30, 0, 0))))

    anim('stun', 2.0, True, wings([(0, -44, 30), (1.0, -40, 34, S), (2.0, -44, 30, S)]), tail(2.0, 4, 4), flaps((0, 0)),
         body=pos((0, (0, -10, 0)), (1.0, (0, -9, 0), S), (2.0, (0, -10, 0), S)),
         torso=rot((0, (-30, 4, 0)), (1.0, (-24, -4, 0), S), (2.0, (-30, 4, 0), S)),
         head=rot((0, (-28, -12, 0)), (1.0, (-20, 12, 6), S), (2.0, (-28, -12, 0), S)),
         leg_r=rot((0, (80, 0, 0))), shin_r=rot((0, (-92, 0, 0))), leg_l=rot((0, (8, 0, 0))), shin_l=rot((0, (-96, 0, 0))),
         arm_r=rot((0, (44, 0, 8))), fore_r=rot((0, (40, 0, 0))), key=rot((0, (-70, 0, 0))),
         arm_l=rot((0, (50, 0, -8))), fore_l=rot((0, (20, 0, 0))))

    anim('death', 1.0, False, wings([(0, -26, 26), (0.3, 30, 0, O), (1.0, -56, 40, I)]), flaps((0, 0), (1.0, -10)),
         body=pos((0, (0, 0, 0)), (0.35, (0, 2, 0), O), (1.0, (0, -18, 0), I)),
         torso=rot((0, (0, 0, 0)), (0.35, (22, 0, 0), O), (1.0, (-52, 0, 0), I)),
         head=rot((0, (0, 0, 0)), (0.35, (30, 0, 0), O), (1.0, (-38, 0, 10), I)),
         leg_r=rot((0, (0, 0, 0)), (1.0, (84, 0, 0), I)), shin_r=rot((0, (0, 0, 0)), (1.0, (-100, 0, 0), I)),
         leg_l=rot((0, (0, 0, 0)), (1.0, (10, 0, 0), I)), shin_l=rot((0, (0, 0, 0)), (1.0, (-100, 0, 0), I)),
         arm_r=rot((0, (20, 0, 8)), (1.0, (10, 0, 30), I)), arm_l=rot((0, (6, 0, -12)), (1.0, (10, 0, -30), I)),
         key=rot((0, (-44, 0, 0)), (1.0, (-4, 0, 30), I)),
         halo={'scale': [(0, (1, 1, 1)), (0.35, (1.3, 1.3, 1), O), (1.0, (0.01, 0.01, 0.01), I)]},
         **tail_keys((0, 0), (0.4, -6), (1.0, 10, I)))


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    m = build()
    img, glow = m.export(glow_mats=(GLOW,))
    print(img.size, len(m.bones), sum(len(b.cubes) for b in m.bones))
    kw = dict(size=(640, 560), scale=4.3, focus=(0, 46, 0))
    m.sheet(img, glow, os.path.join(out, 'a.png'), views=(('idle', 0.0, 0.0), ('idle', 0.9, 0.75), ('idle', 0.0, 3.14)), **kw)
    m.sheet(img, glow, os.path.join(out, 'b.png'), views=(('ground_idle', 0.0, 0.5), ('slam_wind', 1.3, 0.8), ('dive', 0.6, 1.3)), **kw)
    if '--gif' in sys.argv:
        m.gif(img, glow, os.path.join(out, 'abadon.gif'), ['intro', 'idle', 'pits', 'dive_wind', 'dive', 'ground_idle', 'walk', 'slam_wind', 'slam'],
              size=(340, 340), scale=2.6, focus=(0, 44, 0))
