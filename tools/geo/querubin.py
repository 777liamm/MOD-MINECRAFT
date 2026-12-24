"""Querubin: bestia guardiana de marmol blanco sobre cuatro patas, mascara de porcelana, aureola de cuchillas de cobre
y cuatro alas de pavo real llenas de ojos. Marmol, verdin, rosa y violeta. Uso: python3 tools/geo/querubin.py <carpeta> [--gif]"""
import math
import os
import random
import sys

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402

MARBLE = Mat([(150, 140, 156), (188, 178, 188), (216, 208, 210), (236, 230, 226), (250, 247, 240)], seed=81, noise=0.2)
VERDIGRIS = Mat([(16, 58, 56), (28, 94, 84), (48, 134, 112), (86, 174, 140), (148, 212, 170)], seed=83, noise=0.45)
COPPER = Mat([(78, 34, 30), (130, 62, 46), (180, 98, 66), (218, 140, 94), (246, 190, 136)], seed=85, noise=0.35)
PLUME = Mat([(20, 30, 62), (26, 68, 86), (34, 112, 102), (66, 154, 116), (130, 192, 130)], seed=87, noise=0.3,
            pat=lambda x, y, w, h, f: -0.9 if x % 3 == 2 else 0)
ROSE = Mat([(110, 34, 82), (164, 56, 108), (212, 90, 136), (240, 138, 164), (255, 196, 204)], seed=89, noise=0.25)
GLOW = Mat([(150, 60, 190), (196, 100, 226), (228, 150, 250), (246, 200, 255), (255, 238, 255)], seed=91, noise=0.1, bevel=0.2)

S, O, I = 'easeInOutSine', 'easeOutQuad', 'easeInQuad'


def put(img, glow, x, y, col, lit=False):
    img.putpixel((x, y), col + (255,))
    if lit:
        glow.putpixel((x, y), col + (255,))


def cracks(seed, n=2):
    """Vetas de marmol y alguna grieta reparada con cobre."""
    def deco(img, glow, r, face):
        x, y, w, h = r
        if w < 4 or h < 3:
            return
        rng = random.Random(seed * 17 + len(face) * 5 + w * 3 + h)
        for k in range(n):
            px, py = rng.randrange(w), rng.randrange(max(1, h // 2))
            col = (180, 98, 66) if k == 0 and seed % 3 == 0 else (168, 154, 176)
            for _ in range(rng.randrange(4, 10)):
                if 0 <= px < w and 0 <= py < h:
                    put(img, glow, x + px, y + py, col)
                px += 1 if seed % 2 else -1
                py += rng.choice((0, 1, 1))
    return deco


def filigree(img, glow, r, face):
    """Armadura con verdin: ribete de cobre y una voluta con una piedra violeta."""
    x, y, w, h = r
    if face == 'down' or w < 4 or h < 4:
        return
    for i in range(w):
        put(img, glow, x + i, y, (218, 140, 94))
        put(img, glow, x + i, y + h - 1, (130, 62, 46))
        if i % 2 == 0:
            put(img, glow, x + i, y + h - 2, (180, 98, 66))
    cx, cy = x + w // 2, y + h // 2
    for dx, dy in ((-2, 0), (-1, -1), (0, -2), (1, -1), (2, 0), (1, 1), (0, 2), (-1, 1)):
        if 0 <= cx + dx - x < w and 0 < cy + dy - y < h - 1:
            put(img, glow, cx + dx, cy + dy, (246, 190, 136))
    put(img, glow, cx, cy, (246, 200, 255), True)
    put(img, glow, cx, cy + 1, (196, 100, 226), True)


def mask(img, glow, r, face):
    """Cara sin boca: dos ojos cerrados que lloran oro rosa, y un tercer ojo abierto en la frente."""
    x, y, w, h = r
    if face != 'north':
        return
    for side in (1, w - 4):
        for i in range(3):
            put(img, glow, x + side + i, y + 5, (110, 92, 120))
        put(img, glow, x + side + (0 if side == 1 else 2), y + 4, (168, 154, 176))
        col = x + side + 1
        for j in range(6, h - 1):
            put(img, glow, col, y + j, (180, 98, 66) if j % 2 else (218, 140, 94))
    cx = x + w // 2
    for i, c in zip(range(-2, 2), ((110, 52, 128), (246, 200, 255), (60, 8, 80), (110, 52, 128))):
        put(img, glow, cx + i, y + 2, c, i in (-1,))
    for i in (-1, 0):
        put(img, glow, cx + i, y + 1, (196, 100, 226), True)
        put(img, glow, cx + i, y + 3, (196, 100, 226), True)
    put(img, glow, cx - 1, y + h - 2, (164, 56, 108))
    put(img, glow, cx, y + h - 2, (164, 56, 108))


def ocellus(img, glow, r, face):
    """El ojo de la pluma de pavo real, que en realidad mira."""
    x, y, w, h = r
    if face not in ('north', 'south') or w < 4 or h < 5:
        return
    cx, cy = (w - 1) / 2, h - 3.5
    for i in range(w):
        for j in range(h):
            d = math.hypot((i - cx) / 2.3, (j - cy) / 2.8)
            if d <= 0.34:
                put(img, glow, x + i, y + j, (40, 6, 60))
            elif d <= 0.68:
                put(img, glow, x + i, y + j, (228, 150, 250), True)
            elif d <= 0.98:
                put(img, glow, x + i, y + j, (34, 112, 102))
            elif d <= 1.3:
                put(img, glow, x + i, y + j, (218, 140, 94))
    for j in range(max(0, h - 7)):
        put(img, glow, x + int(cx), y + j, (246, 190, 136))


def rot(*keys):
    return {'rot': list(keys)}


def build():
    m = Model('cherub', 128)
    m.bone('root', pivot=(0, 0, 0))
    body = m.bone('body', 'root', (0, 15, 0))
    body.cube((-6, 11, -5), (12, 11, 9), MARBLE, deco=cracks(3))
    body.cube((-5, 12, 4), (10, 9, 10), MARBLE, deco=cracks(4))
    body.cube((-6, 21, -5), (12, 2, 9), VERDIGRIS, inflate=0.25, deco=filigree)
    body.cube((-6.5, 14, -5.5), (13, 7, 3), VERDIGRIS, inflate=0.05, deco=filigree)
    for z in (6, 9, 12):
        body.cube((-1, 21, z), (2, 2, 2), COPPER, inflate=-0.1)
    chest = m.bone('heart', 'body', (0, 17, -6))
    chest.cube((-2, 15, -7), (4, 4, 2), GLOW)
    for dx, dy, w, h in ((-3, 16, 1, 2), (2, 16, 1, 2), (-1, 19, 2, 1), (-1, 14, 2, 1)):
        chest.cube((dx, dy, -6.6), (w, h, 1), COPPER)

    # Cuello erguido, melena de plumas y mascara.
    neck = m.bone('neck', 'body', (0, 21, -3), (-10, 0, 0))
    neck.cube((-3, 20, -6), (6, 9, 5), MARBLE, deco=cracks(5))
    for k, (y, w) in enumerate(((21, 10), (24, 9), (27, 8))):
        neck.cube((-w / 2, y, -6.5), (w, 2, 6), VERDIGRIS if k % 2 else PLUME, inflate=0.1 * k)
    head = m.bone('head', 'neck', (0, 29, -4), (10, 0, 0))
    head.cube((-4, 28, -9), (8, 11, 6), MARBLE)
    face = m.bone('mask', 'head', (0, 34, -9))
    face.cube((-5, 28, -10), (10, 12, 1), MARBLE, deco=mask)
    face.cube((-6, 37, -10), (2, 5, 1), COPPER)
    face.cube((4, 37, -10), (2, 5, 1), COPPER)
    face.cube((-1, 40, -10), (2, 4, 1), COPPER)
    face.cube((-1, 27, -10.2), (2, 2, 1), ROSE)
    halo = m.bone('halo', 'head', (0, 35, -3))
    for i in range(12):
        ray = m.bone('ray_%d' % i, 'halo', (0, 35, -3), (0, 0, i * 30))
        long = 7 if i % 2 == 0 else 4
        ray.cube((-0.5, 43, -3.5), (1, long, 1), COPPER)
        ray.cube((-1.5 if i % 2 == 0 else -1, 43 + long, -3.5), (3 if i % 2 == 0 else 2, 2, 1),
                 GLOW if i % 2 == 0 else ROSE, inflate=-0.1)
        ray.cube((-3, 42, -3.2), (6, 1, 1), VERDIGRIS, inflate=0.05 * (i % 2))

    # Cuatro patas de leon con garras de cobre.
    for name, x, z in (('fr', 5, -3), ('fl', -5, -3), ('br', 4, 11), ('bl', -4, 11)):
        front = name[0] == 'f'
        side = 1 if x > 0 else -1
        leg = m.bone('leg_' + name, 'body', (x, 14, z), (6 if front else 22, 0, 4 * side))
        leg.cube((x - 2.5, 7, z - 2.5), (5, 9, 5), MARBLE, deco=cracks(7 + x + z))
        leg.cube((x - 2.5, 13, z - 2.5), (5, 3, 5), VERDIGRIS, inflate=0.35, deco=filigree)
        low = m.bone('shin_' + name, 'leg_' + name, (x, 8, z), (-6 if front else -44, 0, 0))
        low.cube((x - 1.5, 1, z - 1.5), (3, 8, 3), MARBLE, inflate=0.15, deco=cracks(9 + x))
        paw = m.bone('paw_' + name, 'shin_' + name, (x, 1.5, z), (0 if front else 22, 0, -4 * side))
        paw.cube((x - 2.5, -0.5, z - 3.5), (5, 3, 6), MARBLE, deco=cracks(11))
        paw.cube((x - 2.5, 2, z - 1.5), (5, 1, 4), COPPER, inflate=0.2)
        for t in (-2.5, -0.5, 1.5):
            paw.cube((x + t, -0.5, z - 5), (1, 2, 2), COPPER)

    # Alas: dos grandes arriba y dos chicas abajo, en abanico de plumas con ojo.
    for side, s in ((1, 'r'), (-1, 'l')):
        for tag, y, z, angles, longs in (('up', 21, 0, (70, 48, 26, 4), (15, 18, 17, 14)),
                                         ('lo', 18, 4, (104, 128), (12, 9))):
            wing = m.bone('wing_%s_%s' % (tag, s), 'body', (5 * side, y, z), (0, -24 * side, 0))
            wing.cube((5 * side - 2, y - 2, z - 1), (4, 4, 2), VERDIGRIS, inflate=0.2)
            for k, (angle, long) in enumerate(zip(angles, longs)):
                f = m.bone('feather_%s_%s%d' % (tag, s, k), wing.name, (5 * side, y, z), (0, 0, -angle * side))
                zz = z + 0.35 * k
                f.cube((5 * side - 1, y, zz - 0.5), (2, long - 7, 1), COPPER, inflate=-0.1)
                f.cube((5 * side - 2.5, y + 3, zz), (5, long - 6, 1), PLUME, inflate=-0.15)
                f.cube((5 * side - 3, y + long - 5, zz - 0.2), (6, 8, 1), PLUME, deco=ocellus)
                f.cube((5 * side - 2, y + long + 3, zz - 0.2), (4, 2, 1), ROSE, inflate=-0.1)

    # Cola con brasero violeta.
    prev, z = 'body', 14
    for i, (bend, size) in enumerate(((34, 3), (22, 2), (-24, 2))):
        t = m.bone('tail_%d' % i, prev, (0, 19, z), (-bend, 0, 0))
        t.cube((-size / 2, 19 - size / 2, z), (size, size, 7), MARBLE if i < 2 else VERDIGRIS)
        prev, z = t.name, z + 7
    m.bone('flame', prev, (0, 19, z)).cube((-2, 17, z - 1), (4, 4, 4), GLOW).cube((-1, 21, z), (2, 3, 2), ROSE)
    animations(m)
    return m


def wings(*keys):
    """(t, abrir, adelantar[, easing]): abre el abanico de las cuatro alas."""
    out = {}
    for side, s in ((1, 'r'), (-1, 'l')):
        for tag, k in (('up', 1.0), ('lo', -0.6)):
            out['wing_%s_%s' % (tag, s)] = rot(*[(t, (0, fw * side, -a * side * k), *e) for t, a, fw, *e in keys])
    return out


def animations(m):
    breathe = {'pos': [(0, (0, 0, 0)), (1.6, (0, 0.7, 0), S), (3.2, (0, 0, 0), S)]}
    m.anim('idle', 3.2, True,
           body=breathe,
           halo=rot((0, (0, 0, 0)), (3.2, (0, 0, 30))),
           head=rot((0, (0, -6, 0)), (1.6, (0, 6, 6), S), (3.2, (0, -6, 0), S)),
           tail_0=rot((0, (0, -12, 0)), (1.6, (0, 12, 0), S), (3.2, (0, -12, 0), S)),
           tail_1=rot((0, (0, -10, 0)), (1.6, (0, 16, 0), S), (3.2, (0, -10, 0), S)),
           flame={'rot': [(0, (0, 0, 0)), (3.2, (0, 360, 0))]},
           **wings((0, 0, 0), (1.6, 7, 6, S), (3.2, 0, 0, S)))
    step = lambda a, b: rot((0, (a, 0, 0)), (0.5, (b, 0, 0), S), (1.0, (a, 0, 0), S))
    m.anim('walk', 1.0, True,
           body={'pos': [(0, (0, 0, 0)), (0.25, (0, 1, 0), O), (0.5, (0, 0, 0), I), (0.75, (0, 1, 0), O), (1.0, (0, 0, 0), I)]},
           leg_fr=step(26, -22), leg_bl=step(22, -18), leg_fl=step(-22, 26), leg_br=step(-18, 22),
           shin_fr=step(0, 16), shin_fl=step(16, 0), head=step(3, -3), halo=rot((0, (0, 0, 0)), (1.0, (0, 0, 30))),
           tail_0=rot((0, (0, -10, 0)), (0.5, (0, 10, 0), S), (1.0, (0, -10, 0), S)),
           **wings((0, 0, 0), (0.5, 9, 0, S), (1.0, 0, 0, S)))
    # Mirada: las alas se cierran al frente, la mascara se abre y suelta el disparo a los 1.0 s.
    m.anim('shoot', 1.5, False,
           body={'pos': [(0, (0, 0, 0)), (0.8, (0, -2, 2), O), (1.0, (0, 0, -3), I), (1.5, (0, 0, 0), S)]},
           neck=rot((0, (0, 0, 0)), (0.8, (16, 0, 0), O), (1.0, (-20, 0, 0), I), (1.5, (0, 0, 0), S)),
           mask={'pos': [(0, (0, 0, 0)), (0.8, (0, 2, -2), O), (1.0, (0, 8, -3), I), (1.2, (0, 8, -3)), (1.5, (0, 0, 0), S)]},
           halo={'rot': [(0, (0, 0, 0)), (1.0, (0, 0, 360), I), (1.5, (0, 0, 420), O)]},
           **wings((0, 0, 0), (0.8, -16, 44, O), (1.0, 22, -12, I), (1.5, 0, 0, S)))
    # Juicio: se para sobre las patas traseras, despliega todo y cae con las garras a los 1.0 s.
    m.anim('rain', 1.5, False,
           body={'rot': [(0, (0, 0, 0)), (0.6, (30, 0, 0), O), (0.95, (34, 0, 0)), (1.05, (-4, 0, 0), I), (1.5, (0, 0, 0), S)],
                 'pos': [(0, (0, 0, 0)), (0.6, (0, 7, 0), O), (1.05, (0, -1, 0), I), (1.5, (0, 0, 0), S)]},
           leg_fr=rot((0, (0, 0, 0)), (0.6, (50, 0, 0), O), (0.95, (74, 0, 0)), (1.05, (0, 0, 0), I)),
           leg_fl=rot((0, (0, 0, 0)), (0.6, (70, 0, 0), O), (0.95, (44, 0, 0)), (1.05, (0, 0, 0), I)),
           shin_fr=rot((0, (0, 0, 0)), (0.6, (-70, 0, 0), O), (1.05, (0, 0, 0), I)),
           shin_fl=rot((0, (0, 0, 0)), (0.6, (-60, 0, 0), O), (1.05, (0, 0, 0), I)),
           leg_br=rot((0, (0, 0, 0)), (0.6, (-28, 0, 0), O), (1.05, (0, 0, 0), I)),
           leg_bl=rot((0, (0, 0, 0)), (0.6, (-28, 0, 0), O), (1.05, (0, 0, 0), I)),
           neck=rot((0, (0, 0, 0)), (0.6, (-18, 0, 0), O), (1.05, (0, 0, 0), I)),
           halo={'rot': [(0, (0, 0, 0)), (1.05, (0, 0, -270), I), (1.5, (0, 0, -300), O)]},
           **wings((0, 0, 0), (0.6, 26, 6, O), (0.95, 32, 6), (1.05, -12, 30, I), (1.5, 0, 0, S)))
    m.anim('leap', 0.8, False,
           body={'pos': [(0, (0, 0, 0)), (0.3, (0, 6, 0), O), (0.65, (0, 0, 0), I)], 'rot': [(0, (0, 0, 0)), (0.3, (14, 0, 0), O), (0.8, (0, 0, 0), S)]},
           leg_fr=rot((0, (0, 0, 0)), (0.3, (44, 0, 0), O), (0.8, (0, 0, 0), S)),
           leg_fl=rot((0, (0, 0, 0)), (0.3, (44, 0, 0), O), (0.8, (0, 0, 0), S)),
           leg_br=rot((0, (0, 0, 0)), (0.3, (-40, 0, 0), O), (0.8, (0, 0, 0), S)),
           leg_bl=rot((0, (0, 0, 0)), (0.3, (-40, 0, 0), O), (0.8, (0, 0, 0), S)),
           **wings((0, 0, 0), (0.15, -20, 24, O), (0.35, 34, -18, I), (0.8, 0, 0, S)))


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    m = build()
    img, glow = m.export(glow_mats=(GLOW,))
    m.sheet(img, glow, os.path.join(out, 'querubin.png'),
            views=(('idle', 0.0, 0.0), ('idle', 0.0, 0.75), ('idle', 0.0, 1.57), ('rain', 0.8, 0.45)),
            scale=6.4, focus=(0, 25, 1), size=(400, 440))
    if '--gif' in sys.argv:
        m.gif(img, glow, os.path.join(out, 'querubin.gif'), ['idle', 'walk', 'shoot', 'rain'], scale=5.2, focus=(0, 25, 1), size=(330, 340))
    print(m.width, m.height)
