"""Arquero ciego: elfo de la luz con capa verde, venda negra y arco largo de madera viva.
Uso: python3 tools/geo/arquero.py <carpeta> [--gif]"""
import os
import sys

sys.path.insert(0, 'tools')
sys.path.insert(0, 'tools/geo')
from geckokit import Mat, Model  # noqa: E402
from hechizos import art, C  # noqa: E402


def cel(split):
    return lambda x, y, w, h, f: -1.4 if x + y * 0.8 > (w + h * 0.8) * split else (0.8 if x + y < 2 else 0)


def mat(cols, seed, split=0.58, noise=0.06, bevel=0.5):
    return Mat([C(c)[:3] for c in cols], seed=seed, noise=noise, bevel=bevel, pat=cel(split))


SKIN = mat(['8c5c50', 'b47c64', 'd8a484', 'f0c8a4', 'fce4c8'], 21)
HAIR = mat(['5a1c18', '8c3420', 'b85428', 'dc8038', 'f4b058'], 22)          # cobrizo
MOSS = mat(['10281c', '1c4028', '2c5c34', '447c40', '6ca050'], 23, noise=0.1)
SAGE = mat(['2c4434', '46644a', '688a62', '90ae80', 'bcd4a4'], 24)
IVORY = mat(['7c7460', 'aca488', 'd4ccac', 'f0e8cc', 'fffce8'], 25)
BARK = mat(['20140c', '382414', '54381c', '745028', '98703c'], 26)
BRONZE = mat(['54340c', '845814', 'b88424', 'e4b444', 'fce488'], 27, noise=0.04, bevel=0.8)
BAND = mat(['060608', '0e0e12', '18181e', '26262e', '3c3c48'], 28, noise=0.03)


def face(img, glow, r, face_):
    if face_ != 'north':
        return
    x, y, w, h = r
    px = lambda i, j, c: (img.putpixel((x + i, y + j), c), glow.putpixel((x + i, y + j), (0, 0, 0, 0)))
    for i in range(w):
        for j in (3, 4, 5):
            px(i, j, C('26262e') if j == 3 else C('121216'))      # venda
    px(1, 3, C('3c3c48'))
    px(2, 3, C('3c3c48'))
    px(5, 4, C('26262e'))
    for i in (3, 4):
        px(i, 8, C('8c4c48'))                                      # boca serena
    px(3, 6, C('d8a484'))
    px(6, 6, C('b47c64'))                                          # cicatriz bajo la venda
    px(6, 7, C('b47c64'))


def band_side(img, glow, r, face_):
    if face_ in ('up', 'down'):
        return
    x, y, w, h = r
    for i in range(w):
        for j in (3, 4, 5):
            img.putpixel((x + i, y + j), C('121216') if j != 3 else C('26262e'))


def emblem(img, glow, r, face_):
    """Sol de bronce en el pecho: la marca de la luz."""
    if face_ != 'north':
        return
    x, y, w, h = r
    for i, j in ((3, 0), (4, 0), (1, 1), (6, 1), (3, 2), (4, 2), (2, 2), (5, 2), (3, 3), (4, 3), (0, 3), (7, 3), (3, 1), (4, 1), (3, 5), (4, 5), (1, 4), (6, 4)):
        c = C('fffce8') if i in (3, 4) and j in (1, 2) else C('e4b444')
        img.putpixel((x + i, y + j), c)
        if i in (3, 4) and j in (1, 2, 3):
            glow.putpixel((x + i, y + j), c)


def cloak_art(length_teeth):
    """Capa cortada en hojas."""
    def fn(d, w, h):
        base = h - 6
        d.rectangle([0, 0, w - 1, base], fill=C('2c5c34'))
        for x in (w * .25, w * .6):
            d.line([(x, 1), (x - 1, base - 4)], fill=C('1c4028'))
        d.line([(0, 0), (w - 1, 0)], fill=C('6ca050'))
        step = w / length_teeth
        # Dos hileras de hojas anchas que se solapan.
        for row, (y, col) in enumerate(((base - 3, '447c40'), (base, '2c5c34'))):
            for k in range(length_teeth + 1 - row):
                cx = step * (k + .5 * row) - (0 if row else .5) + .5
                leaf = [(cx - step * .6, y - 1), (cx - step * .35, y - 3), (cx + step * .35, y - 3), (cx + step * .6, y - 1),
                        (cx + step * .3, y + 3), (cx, y + 5), (cx - step * .3, y + 3)]
                d.polygon(leaf, fill=C(col), outline=C('1c4028'))
                d.line([(cx, y), (cx, y + 1)], fill=C('6ca050'))
    return fn


def ribbon(d, w, h):
    d.polygon([(0, 0), (2, 0), (w - 1, h - 1), (w - 3, h - 1)], fill=C('121216'))
    d.line([(0, 0), (w - 3, h - 1)], fill=C('26262e'))


def bow_art(drawn):
    """Arco recurvo visto de costado; el frente queda a la derecha del dibujo."""
    def fn(d, w, h):
        cx, cy = w - 6, h // 2
        limb = [(cx - 4, 0), (cx - 6, 3), (cx - 1, 9), (cx + 2, cy - 6), (cx + 2, cy + 5), (cx - 1, h - 10), (cx - 6, h - 4), (cx - 4, h - 1)]
        string = [(cx - 4, 0), (1, cy), (cx - 4, h - 1)] if drawn else [(cx - 4, 0), (cx - 4, h - 1)]
        d.line(string, fill=C('fffce8'))
        d.line(limb, fill=C('54381c'), width=3, joint='curve')
        d.line(limb, fill=C('98703c'), width=1)
        d.rectangle([cx, cy - 3, cx + 3, cy + 2], fill=C('b88424'))
        d.line([(cx + 1, cy - 2), (cx + 1, cy + 1)], fill=C('fce488'))
        for x, y in ((cx - 2, 7), (cx + 3, cy - 9), (cx + 3, cy + 8), (cx - 2, h - 8)):
            d.polygon([(x, y), (x + 3, y - 2), (x + 2, y + 1)], fill=C('6ca050'))
    return fn


def arrow_art(d, w, h):
    c = h // 2
    d.line([(3, c), (w - 4, c)], fill=C('e4b444'))
    d.polygon([(w - 1, c), (w - 6, c - 2), (w - 4, c), (w - 6, c + 2)], fill=C('fffce8'))
    d.polygon([(0, 0), (4, c - 1), (7, c - 1), (3, 0)], fill=C('bcd4a4'))
    d.polygon([(0, h - 1), (4, c + 1), (7, c + 1), (3, h - 1)], fill=C('bcd4a4'))


def build():
    m = Model('blind_archer', 128)
    m.bone('root', pivot=(0, 0, 0))
    body = m.bone('body', 'root', (0, 19, 0))
    body.cube((-3.5, 17, -2), (7, 4, 4), IVORY).cube((-4, 19, -2.5), (8, 2, 5), BARK).cube((-1, 19, -3), (2, 2, 1), BRONZE)
    body.cube((2, 15, -3), (2, 4, 1), BARK)
    for name, z, rx in (('tunic_front', -2.3, 6), ('tunic_back', 2.3, -6)):
        t = m.bone(name, 'body', (0, 19, z), (rx, 0, 0))
        t.cube((-3.5, 9, z), (7, 10, 0), IVORY, deco=art(lambda d, w, h: (
            d.polygon([(0, 0), (w - 1, 0), (w - 1, h - 4), (w // 2, h - 1), (0, h - 4)], fill=C('f0e8cc')),
            d.line([(0, h - 5), (w // 2, h - 2), (w - 1, h - 5)], fill=C('b88424')),
            d.rectangle([w // 2 - 1, 0, w // 2, h - 3], fill=C('447c40'))), ('north', 'south')))

    torso = m.bone('torso', 'body', (0, 21, 0))
    torso.cube((-3, 21, -2), (6, 4, 4), SAGE).cube((-4, 25, -2.5), (8, 6, 5), IVORY, deco=emblem)
    torso.cube((-4.5, 30, -3), (9, 2, 6), MOSS).cube((-5.5, 29, -2), (3, 2, 5), MOSS).cube((2.5, 29, -2), (3, 2, 5), MOSS)
    torso.cube((1.5, 29, -3.5), (2, 2, 1), BRONZE)

    cloak = m.bone('cloak', 'torso', (0, 30, 3), (-7, 0, 0))
    cloak.cube((-6, 17, 3.2), (12, 13, 0), MOSS, deco=art(lambda d, w, h: (
        d.rectangle([0, 0, w - 1, h - 1], fill=C('2c5c34')), d.line([(3, 1), (2, h - 1)], fill=C('1c4028')),
        d.line([(8, 1), (9, h - 1)], fill=C('1c4028')), d.line([(0, 0), (w - 1, 0)], fill=C('6ca050'))), ('north', 'south')))
    tip = m.bone('cloak_tip', 'cloak', (0, 17, 3.2), (-6, 0, 0))
    tip.cube((-7, 2, 3.2), (14, 15, 0), MOSS, deco=art(cloak_art(4), ('north', 'south')))
    for s, side in (('r', 1), ('l', -1)):
        drape = m.bone('drape_' + s, 'torso', (5 * side, 30, 1), (-4, 0, 9 * side))
        drape.cube((5.5 * side, 16, -1), (0, 14, 5), MOSS, deco=art(cloak_art(2), ('east', 'west')))

    quiver = m.bone('quiver', 'torso', (2, 26, 4), (0, 0, -28))
    quiver.cube((0.5, 20, 3.6), (3, 11, 3), BARK).cube((0.3, 29, 3.4), (4, 1, 4), BRONZE).cube((0.3, 22, 3.4), (4, 1, 4), BRONZE)
    for dx, h in ((0.8, 4), (1.9, 5), (2.6, 3)):
        quiver.cube((dx, 31, 4.6), (0, h, 2), IVORY, deco=art(lambda d, w, hh: (
            d.rectangle([0, 0, w - 1, hh - 2], fill=C('bcd4a4')), d.line([(0, 0), (0, hh - 1)], fill=C('e4b444'))), ('east', 'west')))

    head = m.bone('head', 'torso', (0, 32, 0))
    head.cube((-4, 32, -4), (8, 10, 8), SKIN, deco=lambda i, g, r, f: (band_side(i, g, r, f), face(i, g, r, f)))
    head.cube((-4.5, 40, -4.5), (9, 3, 9), HAIR)
    head.cube((-4.5, 33, 2), (9, 7, 3), HAIR).cube((-4.6, 37.5, -2), (1, 3, 4), HAIR).cube((3.6, 37.5, -2), (1, 3, 4), HAIR)
    head.cube((-4.5, 38.5, -4.7), (4, 2, 1), HAIR).cube((-4.7, 36, -4.7), (2, 3, 1), HAIR)
    head.cube((1, 39.5, -4.7), (3, 1, 1), HAIR).cube((3, 33, -4.6), (1, 6, 1), HAIR)
    for i, (x, y) in enumerate(((-4, 41.5), (-1, 42.5), (2, 41.8))):
        leaf = m.bone('leaf%d' % i, 'head', (x, y, -4.8), (0, 0, 24 - i * 24))
        leaf.cube((x - 1, y - 1, -5), (3, 2, 1), BRONZE)
    braid = m.bone('braid', 'head', (3, 34, 3), (-10, 0, -6))
    braid.cube((2, 29, 3), (3, 5, 3), HAIR)
    braid2 = m.bone('braid_2', 'braid', (3.5, 29, 4), (6, 0, 0))
    braid2.cube((2.5, 24, 3.2), (2, 5, 2), HAIR).cube((2.2, 23, 3), (3, 1, 3), BRONZE).cube((3, 20, 3.5), (1, 3, 1), HAIR)
    for i, (x, rz) in enumerate(((-1.5, -12), (0.5, 10))):
        tail = m.bone('ribbon%d' % i, 'head', (x, 37.5, 5.1), (-20 - i * 10, 0, rz))
        tail.cube((x - 1.5, 28, 5.2), (3, 10, 0), BAND, deco=art(ribbon, ('north', 'south'), ('north',) if i else ()))
    head.cube((-1.5, 36.5, 4.5), (3, 2, 1), BAND)
    for s, side in (('r', 1), ('l', -1)):
        ear = m.bone('ear_' + s, 'head', (4 * side, 36, 0), (0, -30 * side, 0))
        x0 = 4 if side > 0 else -11
        ear.cube((x0, 34, 0), (7, 6, 0), SKIN, deco=art(lambda d, w, h: (
            d.polygon([(0, h - 4), (w - 1, 0), (w * .55, h - 2), (0, h - 1)], fill=C('f0c8a4')),
            d.line([(1, h - 3), (w - 3, 2)], fill=C('b47c64')), d.point((3, h - 1), fill=C('fce488'))),
            ('north', 'south'), ('north',) if side < 0 else ('south',)))

    for s, side in (('r', 1), ('l', -1)):
        arm = m.bone('arm_' + s, 'torso', (5 * side, 30, 0), (0, 0, 8 * side))
        arm.cube((5 * side - 1.5, 23, -1.5), (3, 8, 3), IVORY).cube((5 * side - 2, 29, -2), (4, 3, 4), SAGE)
        fore = m.bone('fore_' + s, 'arm_' + s, (5.5 * side, 23, 0))
        fore.cube((5.5 * side - 2, 16, -2), (4, 7, 4), BARK).cube((5.5 * side - 2.5, 21, -2.5), (5, 1, 5), BRONZE)
        fore.cube((5.5 * side - 1.5, 13, -1.5), (3, 3, 3), SKIN)

    bow = m.bone('bow', 'fore_l', (-5.5, 14.5, 0))
    for name, drawn in (('bow_rest', False), ('bow_drawn', True)):
        b = m.bone(name, 'bow', (-5.5, 14.5, 0))
        b.cube((-5.5, -2.5, -5), (0, 34, 20), BARK, deco=art(bow_art(drawn), ('east', 'west'), ('west',)))
    nock = m.bone('nock', 'bow', (-5.5, 14.5, 0))
    nock.cube((-5.5, 12, -8), (0, 5, 20), IVORY, deco=art(arrow_art, ('east', 'west'), ('west',)))

    for s, side in (('r', 1), ('l', -1)):
        leg = m.bone('leg_' + s, 'body', (2 * side, 18, 0), (0, 0, 2 * side))
        leg.cube((2 * side - 1.5, 10, -1.5), (3, 8, 3), SAGE)
        shin = m.bone('shin_' + s, 'leg_' + s, (2 * side, 10, 0))
        shin.cube((2 * side - 2, 0, -2), (4, 10, 4), BARK).cube((2 * side - 2.5, 8, -2.5), (5, 2, 5), MOSS)
        shin.cube((2 * side - 2, 0, -3.5), (4, 2, 2), BARK).cube((2 * side - 2.3, 3, -2.3), (4, 1, 4), BRONZE, inflate=0.2)
    animations(m)
    return m


def rot(*keys):
    return {'rot': list(keys)}


S, O, I = 'easeInOutSine', 'easeOutQuad', 'easeInQuad'
Z = (0, 0, 0)


def flag(*keys):
    """Muestra u oculta un hueso (escala 0/1) sin interpolar."""
    out = []
    for t, on in keys:
        v = (1, 1, 1) if on else (0, 0, 0)
        if out:
            out.append((t - 0.01, out[-1][1]))
        out.append((t, v))
    return {'scale': out}


def bow_state(length, start=None, release=None):
    if start is None:
        return dict(bow_rest=flag((0, True)), bow_drawn=flag((0, False)), nock=flag((0, False)))
    return dict(bow_rest=flag((0, True), (start, False), (release, True)),
                bow_drawn=flag((0, False), (start, True), (release, False)),
                nock=flag((0, False), (0.25, True), (release, False)))


def animations(m):
    hold_l, hold_r = (14, 0, -10), (6, 0, 8)
    base_bow = (-14, 0, 8)
    m.anim('idle', 4.0, True,
           body={'pos': [(0, Z), (2.0, (0, -0.5, 0), S), (4.0, Z, S)]},
           head=rot((0, (2, 0, 0)), (0.9, (2, 0, 0)), (1.3, (4, 22, 12), O), (2.2, (4, 22, 12)), (2.7, (0, -14, -8), S), (3.4, (0, -14, -8)), (4.0, (2, 0, 0), S)),
           arm_l=rot((0, hold_l)), arm_r=rot((0, hold_r), (2.0, (10, 0, 11), S), (4.0, hold_r, S)), bow=rot((0, base_bow)),
           cloak=rot((0, Z), (2.0, (-4, 0, 0), S), (4.0, Z, S)), cloak_tip=rot((0, Z), (2.4, (-8, 0, 0), S), (4.0, Z, S)),
           braid=rot((0, Z), (2.0, (0, 0, 4), S), (4.0, Z, S)), **bow_state(4.0))
    step = lambda a, b: rot((0, (a, 0, 0)), (0.45, (b, 0, 0), S), (0.9, (a, 0, 0), S))
    m.anim('walk', 0.9, True,
           torso=rot((0, (-8, 6, 0)), (0.45, (-8, -6, 0), S), (0.9, (-8, 6, 0), S)),
           head=rot((0, (6, -6, 0)), (0.45, (6, 6, 0), S), (0.9, (6, -6, 0), S)),
           leg_r=step(28, -28), leg_l=step(-28, 28),
           shin_r=rot((0, Z), (0.22, (-44, 0, 0), S), (0.45, Z, S), (0.9, Z)),
           shin_l=rot((0, Z), (0.45, Z), (0.67, (-44, 0, 0), S), (0.9, Z, S)),
           arm_r=step(-18, 22), arm_l=rot((0, (28, 0, -16))), bow=rot((0, (-20, 0, 20))),
           cloak=rot((0, (-20, 0, 0)), (0.45, (-28, 0, 0), S), (0.9, (-20, 0, 0), S)),
           cloak_tip=rot((0, (-14, 0, 0)), (0.45, (-24, 0, 0), S), (0.9, (-14, 0, 0), S)),
           braid=rot((0, (-18, 0, -8)), (0.45, (-22, 0, 8), S), (0.9, (-18, 0, -8), S)), **bow_state(0.9))

    aim = dict(torso=(0, -42, 0), head=(0, 40, 0), arm_l=(90, 42, 0), arm_r=(84, -6, 58), fore_r=(128, 0, 0), bow=(-90, 0, 0))

    def draw(length, start, release, pitch=0, extra_body=None):
        """Tensa y suelta. pitch: cuanto apunta hacia arriba (+) o abajo (-)."""
        def key(part, v):
            lift = (pitch, 0, 0) if part in ('arm_l', 'arm_r') else (0, 0, 0)
            return tuple(a + b for a, b in zip(v, lift))
        rest = dict(torso=Z, head=Z, arm_l=hold_l, arm_r=hold_r, fore_r=Z, bow=base_bow)
        out = {}
        for part, v in aim.items():
            v = key(part, v)
            keys = [(0, rest[part]), (start, v, O), (release, v)]
            if part == 'arm_r':
                keys.append((release + 0.12, (v[0], v[1] - 6, v[2] + 26), O))
            if part == 'fore_r':
                keys.append((release + 0.12, (70, 0, 0), O))
            if part == 'arm_l':
                keys.append((release + 0.12, (v[0] - 12, v[1], v[2]), O))
            keys.append((length, rest[part], S))
            out[part] = rot(*keys)
        out['leg_l'] = rot((0, Z), (start, (24, 0, 0), O), (release, (24, 0, 0)), (length, Z, S))
        out['leg_r'] = rot((0, Z), (start, (-18, 0, 4), O), (release, (-18, 0, 4)), (length, Z, S))
        out['cloak'] = rot((0, Z), (release, Z), (release + 0.15, (-30, 0, 0), O), (length, Z, S))
        out.update(bow_state(length, start, release))
        out.update(extra_body or {})
        return out

    m.anim('shoot', 1.5, False, **draw(1.5, 0.55, 1.0))
    m.anim('volley', 1.8, False, **draw(1.8, 0.7, 1.1, pitch=58, extra_body={'body': {'pos': [(0, Z), (0.7, (0, -2, 0), O), (1.1, (0, -2, 0)), (1.8, Z, S)]}}))
    m.anim('roots', 1.4, False, **draw(1.4, 0.45, 0.8, pitch=-38, extra_body={'body': {'pos': [(0, Z), (0.45, (0, -3, 0), O), (0.8, (0, -3, 0)), (1.4, Z, S)]}}))
    # Escucha: se arrodilla, apoya la mano en la tierra y ladea la cabeza. Si oye algo, dispara (1.6 s).
    m.anim('listen', 2.2, False,
           body={'pos': [(0, Z), (0.4, (0, -8, 0), O), (1.35, (0, -8, 0)), (1.55, (0, -1, 0), O), (2.2, Z, S)]},
           torso=rot((0, Z), (0.4, (-20, 12, 0), O), (1.35, (-20, 12, 0)), (1.55, (0, -42, 0), O), (1.7, (0, -42, 0)), (2.2, Z, S)),
           head=rot((0, Z), (0.4, (6, 0, 0), O), (0.75, (4, 34, 20), S), (1.1, (4, -30, -20), S), (1.35, (8, -20, -12), S), (1.55, (0, 40, 0), O), (2.2, Z, S)),
           arm_r=rot((0, hold_r), (0.4, (46, 0, 14), O), (1.35, (46, 0, 14)), (1.55, (84, -6, 58), O), (1.62, (84, -6, 58)), (1.75, (84, -12, 84), O), (2.2, hold_r, S)),
           fore_r=rot((0, Z), (0.4, (6, 0, 0), O), (1.35, (6, 0, 0)), (1.55, (128, 0, 0), O), (1.62, (128, 0, 0)), (1.75, (70, 0, 0), O), (2.2, Z, S)),
           arm_l=rot((0, hold_l), (0.4, (30, 0, -34), O), (1.35, (30, 0, -34)), (1.55, (90, 42, 0), O), (1.75, (78, 42, 0), O), (2.2, hold_l, S)),
           bow=rot((0, base_bow), (0.4, (-24, 0, 34), O), (1.35, (-24, 0, 34)), (1.55, (-90, 0, 0), O), (1.75, (-84, 0, 0)), (2.2, base_bow, S)),
           leg_r=rot((0, Z), (0.4, (-4, 0, 6), O), (1.35, (-4, 0, 6)), (1.55, Z, O)),
           shin_r=rot((0, Z), (0.4, (-96, 0, 0), O), (1.35, (-96, 0, 0)), (1.55, Z, O)),
           leg_l=rot((0, Z), (0.4, (82, 0, -6), O), (1.35, (82, 0, -6)), (1.55, (20, 0, 0), O), (2.2, Z, S)),
           shin_l=rot((0, Z), (0.4, (-84, 0, 0), O), (1.35, (-84, 0, 0)), (1.55, Z, O)),
           cloak=rot((0, Z), (0.4, (-22, 0, 0), O), (1.35, (-18, 0, 0)), (1.75, (-32, 0, 0), O), (2.2, Z, S)),
           cloak_tip=rot((0, Z), (0.4, (-6, 0, 0), O), (1.35, (-4, 0, 0)), (2.2, Z, S)),
           bow_rest=flag((0, True), (1.55, False), (1.62, True)), bow_drawn=flag((0, False), (1.55, True), (1.62, False)),
           nock=flag((0, False), (1.45, True), (1.62, False)))
    # Salto mortal hacia atras cuando lo acorralan.
    m.anim('leap', 0.8, False,
           root={'rot': [(0, Z), (0.1, Z), (0.6, (360, 0, 0), S), (0.8, (360, 0, 0))],
                 'pos': [(0, Z), (0.35, (0, 16, 0), O), (0.65, Z, I)]},
           leg_r=rot((0, Z), (0.3, (84, 0, 0), O), (0.65, Z, S)), leg_l=rot((0, Z), (0.3, (64, 0, 0), O), (0.65, Z, S)),
           shin_r=rot((0, Z), (0.3, (-104, 0, 0), O), (0.65, Z, S)), shin_l=rot((0, Z), (0.3, (-84, 0, 0), O), (0.65, Z, S)),
           arm_l=rot((0, hold_l), (0.3, (60, 0, -30), O), (0.8, hold_l, S)), arm_r=rot((0, hold_r), (0.3, (60, 0, 30), O), (0.8, hold_r, S)),
           bow=rot((0, base_bow)), cloak=rot((0, Z), (0.3, (-50, 0, 0), O), (0.8, Z, S)), **bow_state(0.8))


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    m = build()
    img, glow = m.export(glow_mats=())
    m.sheet(img, glow, os.path.join(out, 'arquero.png'),
            views=(('idle', 0.0, 0.0), ('idle', 0.0, 0.7), ('idle', 0.0, 3.14), ('shoot', 0.8, 0.0), ('shoot', 0.8, 1.2), ('listen', 0.9, 0.6)),
            scale=7.4, focus=(0, 21, 0), size=(330, 420))
    if '--gif' in sys.argv:
        m.gif(img, glow, os.path.join(out, 'arquero.gif'), ['idle', 'walk', 'shoot', 'volley', 'listen', 'roots', 'leap'],
              scale=5.8, focus=(0, 23, -1), size=(340, 360))
    print(m.width, m.height)
