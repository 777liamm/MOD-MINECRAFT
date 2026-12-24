"""Ofanim: ruedas concentricas llenas de ojos alrededor de un gran ojo central. Uso: python3 tools/geo/ofanim.py <previas> [--gif]"""
import math
import os
import sys

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402

GOLD = Mat([(112, 76, 30), (160, 116, 40), (208, 160, 56), (238, 198, 88), (255, 232, 150)], seed=41, noise=0.4)
IVORY = Mat([(150, 138, 130), (196, 186, 172), (228, 220, 204), (246, 240, 226), (255, 253, 244)], seed=43, noise=0.25)
LIGHT = Mat([(190, 150, 70), (236, 204, 110), (255, 232, 160), (255, 246, 208), (255, 255, 244)], seed=45, noise=0.12, bevel=0.2)
FEATHER = Mat([(132, 150, 180), (182, 198, 220), (222, 232, 244), (244, 248, 253), (255, 255, 255)], seed=47, noise=0.5,
              pat=lambda x, y, w, h, f: -0.9 if y % 3 == 2 else 0)

C = 24  # altura del centro
S = 'easeInOutSine'
O = 'easeOutQuad'
I = 'easeInQuad'


def ring_eye(img, glow, r, face):
    """Un ojo abierto en el medio de cada cara grande del segmento."""
    x, y, w, h = r
    if face not in ('north', 'south') or w < 4 or h < 2:
        return
    cx, cy = x + w // 2, y + h // 2
    pix = {(-2, 0): (255, 250, 236), (-1, 0): (60, 180, 255), (0, 0): (10, 30, 70), (1, 0): (255, 250, 236),
           (-1, -1): (70, 44, 20), (0, -1): (70, 44, 20), (-1, 1): (120, 84, 36), (0, 1): (120, 84, 36)}
    for (dx, dy), col in pix.items():
        px, py = cx + dx, cy + dy
        if x <= px < x + w and y <= py < y + h:
            img.putpixel((px, py), col + (255,))
            if dy == 0:
                glow.putpixel((px, py), col + (255,))


def big_eye(img, glow, r, face):
    if face != 'north':
        return
    x, y, w, h = r
    cx, cy = x + (w - 1) / 2, y + (h - 1) / 2
    for px in range(x, x + w):
        for py in range(y, y + h):
            dx, dy = (px - cx) / (w / 2), (py - cy) / (h / 2 * 0.72)
            d = math.hypot(dx, dy)
            if d > 1.08:
                continue
            if d > 0.9:
                col = (150, 104, 40)
            elif abs(px - cx) < 0.9 and abs(py - cy) < 2:
                col = (8, 20, 50)
            elif math.hypot(px - cx, py - cy) < 2.6:
                col = (60, 190, 255)
            else:
                col = (255, 251, 238)
            img.putpixel((px, py), col + (255,))
            if d <= 0.9:
                glow.putpixel((px, py), col + (255,))
    img.putpixel((int(cx - 1), int(cy - 1)), (255, 255, 255, 255))


def ring(m, key, radius, parent, thick=3, segments=12):
    """tilt_<key> (inclinacion) -> spin_<key> (giro propio) -> segmentos."""
    m.bone('spin_' + key, parent, (0, C, 0))
    length = int(math.ceil(2 * radius * math.tan(math.pi / segments)))
    for i in range(segments):
        seg = m.bone('%s_%d' % (key, i), 'spin_' + key, (0, C, 0), (0, 0, i * 360 / segments))
        eye = i % 3 == 0
        h = thick + 1 if eye else thick - 1
        seg.cube((-length / 2, C + radius - h / 2, -1), (length, h, 2), IVORY if eye else GOLD,
                 inflate=0.02 * (i % 2), deco=ring_eye if eye else None)
        if i % 3 == 2:
            seg.cube((-0.5, C + radius + 1, -0.5), (1, 3, 1), LIGHT)


def build():
    m = Model('ofanim', 128)
    m.bone('root', pivot=(0, 0, 0))
    m.bone('body', 'root', (0, C, 0))
    core = m.bone('core', 'body', (0, C, 0))
    core.cube((-4, C - 4, -4), (8, 8, 8), IVORY)
    core.cube((-3, C - 3, -5), (6, 6, 1), LIGHT, deco=big_eye)
    core.cube((-4, C + 4, -3), (8, 1, 6), GOLD)
    core.cube((-4, C - 5, -3), (8, 1, 6), GOLD)
    core.cube((-5, C - 3, -3), (1, 6, 6), GOLD)
    core.cube((4, C - 3, -3), (1, 6, 6), GOLD)
    core.cube((-1, C + 5, -1), (2, 2, 2), LIGHT)
    core.cube((-1, C - 7, -1), (2, 2, 2), LIGHT)
    for side, s in ((1, 'r'), (-1, 'l')):
        for j, (lift, long) in enumerate(((34, 9), (0, 8), (-36, 7))):
            w = m.bone('wing_%s%d' % (s, j), 'core', (4 * side, C, 3), (0, -18 * side, lift * side))
            x = 4 if side > 0 else -4 - long
            w.cube((x, C - 1, 3), (long, 3, 1), FEATHER)
            x2 = 4 + 2 if side > 0 else -4 - 2 - (long - 1)
            w.cube((x2, C - 3, 3.2), (long - 1, 2, 1), FEATHER, inflate=-0.1)
            x3 = 4 + long if side > 0 else -4 - long - 3
            w.cube((x3, C, 3.1), (3, 1, 1), GOLD)
    for key, radius, tilt in (('a', 9, (68, 0, 0)), ('b', 13, (0, 58, 20)), ('c', 17, (-24, -20, 0))):
        m.bone('tilt_' + key, 'body', (0, C, 0), tilt)
        ring(m, key, radius, 'tilt_' + key)
    animations(m)
    return m


def turns(length, n, axis=2):
    v = [0, 0, 0]
    v[axis] = 360 * n
    return {'rot': [(0, (0, 0, 0)), (length, tuple(v))]}


def animations(m):
    bob = lambda amp: {'pos': [(0, (0, 0, 0)), (1.0, (0, amp, 0), S), (2.0, (0, 0, 0), S), (3.0, (0, -amp, 0), S), (4.0, (0, 0, 0), S)]}
    for name in ('idle', 'walk'):
        m.anim(name, 4.0, True,
               body=bob(1.2),
               spin_a=turns(4.0, 1), spin_b=turns(4.0, -1), spin_c=turns(4.0, 1),
               tilt_a={'rot': [(0, (0, 0, 0)), (4.0, (0, 360, 0))]},
               tilt_b={'rot': [(0, (0, 0, 0)), (2.0, (18, 0, -14), S), (4.0, (0, 0, 0), S)]},
               tilt_c={'rot': [(0, (0, 0, 0)), (2.0, (-12, 22, 0), S), (4.0, (0, 0, 0), S)]},
               core={'rot': [(0, (0, -6, 0)), (2.0, (4, 6, 0), S), (4.0, (0, -6, 0), S)]},
               **{'wing_%s%d' % (s, j): {'rot': [(0, (0, 0, 0)), (1.0, (0, 0, 12 * k), S), (2.0, (0, 0, 0), S),
                                                  (3.0, (0, 0, 12 * k), S), (4.0, (0, 0, 0), S)]}
                  for s, k in (('r', 1), ('l', -1)) for j in range(3)})
    tilts = {'a': (68, 0, 0), 'b': (0, 58, 20), 'c': (-24, -20, 0)}

    def align(length, t0, t1):
        """Las tres ruedas se ponen de frente (anulan su inclinacion)."""
        out = {}
        for k, t in tilts.items():
            back = tuple(-a for a in t)
            out['tilt_' + k] = {'rot': [(0, (0, 0, 0)), (t0, back, O), (t1, back), (length, (0, 0, 0), S)]}
        return out

    # Mirada: las ruedas forman una diana, el ojo se echa atras y dispara a los 1.2 s.
    m.anim('gaze', 2.0, False,
           body={'pos': [(0, (0, 0, 0)), (1.1, (0, 1, 2), O), (1.2, (0, 0, -3), I), (2.0, (0, 0, 0), S)]},
           spin_a={'rot': [(0, (0, 0, 0)), (1.2, (0, 0, 360), I), (2.0, (0, 0, 360))]},
           spin_b={'rot': [(0, (0, 0, 0)), (1.2, (0, 0, -240), I), (2.0, (0, 0, -360), O)]},
           spin_c={'rot': [(0, (0, 0, 0)), (1.2, (0, 0, 180), I), (2.0, (0, 0, 360), O)]},
           **align(2.0, 0.7, 1.4),
           **{'wing_%s%d' % (s, j): {'rot': [(0, (0, 0, 0)), (1.1, (0, 0, 26 * k), O), (1.25, (0, 0, -20 * k), I), (2.0, (0, 0, 0), S)]}
              for s, k in (('r', 1), ('l', -1)) for j in range(3)})
    # Juicio: las ruedas se aceleran, se acuestan y estallan a los 1.4 s.
    flat = {}
    for k, t in tilts.items():
        v = (90 - t[0], -t[1], -t[2])
        flat['tilt_' + k] = {'rot': [(0, (0, 0, 0)), (0.6, v, O), (1.5, v), (2.0, (0, 0, 0), S)]}
    m.anim('judgment', 2.0, False,
           body={'pos': [(0, (0, 0, 0)), (1.3, (0, 7, 0), O), (1.45, (0, -6, 0), I), (2.0, (0, 0, 0), S)]},
           spin_a={'rot': [(0, (0, 0, 0)), (1.4, (0, 0, 1440), I), (2.0, (0, 0, 1800), O)]},
           spin_b={'rot': [(0, (0, 0, 0)), (1.4, (0, 0, -1080), I), (2.0, (0, 0, -1440), O)]},
           spin_c={'rot': [(0, (0, 0, 0)), (1.4, (0, 0, 720), I), (2.0, (0, 0, 1080), O)]},
           core={'rot': [(0, (0, 0, 0)), (1.3, (30, 0, 0), O), (1.45, (-24, 0, 0), I), (2.0, (0, 0, 0), S)]},
           **flat)

    # Mil ojos: el nucleo se eleva, las ruedas se abren y giran lento mientras se abre el ojo.
    wingset = lambda *keys: {'wing_%s%d' % (s, j): {'rot': [(0, (0, 0, 0))] + [(t, (0, 0, a * k), e) for t, a, e in keys]}
                             for s, k in (('r', 1), ('l', -1)) for j in range(3)}
    m.anim('eyes', 2.4, False,
           body={'pos': [(0, (0, 0, 0)), (0.7, (0, 6, 0), O), (1.9, (0, 7, 0)), (2.4, (0, 0, 0), S)]},
           spin_a={'rot': [(0, (0, 0, 0)), (1.7, (0, 0, 180), S), (2.4, (0, 0, 360), S)]},
           spin_b={'rot': [(0, (0, 0, 0)), (1.7, (0, 0, -240), S), (2.4, (0, 0, -360), S)]},
           spin_c={'rot': [(0, (0, 0, 0)), (1.7, (0, 0, 120), S), (2.4, (0, 0, 360), S)]},
           core={'rot': [(0, (0, 0, 0)), (0.7, (18, 0, 0), O), (1.7, (18, 0, 0)), (1.9, (-18, 0, 0), I), (2.4, (0, 0, 0), S)]},
           **align(2.4, 0.7, 1.9), **wingset((0.7, 30, O), (1.7, 34, S), (1.9, -18, I), (2.4, 0, S)))
    # Cenir: las ruedas se contraen de golpe (0.8 s) y los aros atrapan al objetivo.
    m.anim('bind', 1.5, False,
           body={'pos': [(0, (0, 0, 0)), (0.7, (0, 3, 3), O), (0.8, (0, 0, -4), I), (1.5, (0, 0, 0), S)]},
           spin_a={'rot': [(0, (0, 0, 0)), (0.8, (0, 0, 540), I), (1.5, (0, 0, 720), O)]},
           spin_b={'rot': [(0, (0, 0, 0)), (0.8, (0, 0, -540), I), (1.5, (0, 0, -720), O)]},
           spin_c={'rot': [(0, (0, 0, 0)), (0.8, (0, 0, 360), I), (1.5, (0, 0, 360))]},
           **align(1.5, 0.5, 1.0), **wingset((0.7, 40, O), (0.8, -28, I), (1.5, 0, S)))


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    m = build()
    img, glow = m.export(glow_mats=(LIGHT,))
    view = dict(scale=7.0, focus=(0, C, 0), size=(320, 320))
    m.sheet(img, glow, os.path.join(out, 'ofanim.png'),
            views=(('idle', 0.0, 0.0), ('idle', 0.9, 0.6), ('gaze', 1.0, 0.0), ('judgment', 0.9, 0.5)), **view)
    if '--gif' in sys.argv:
        m.gif(img, glow, os.path.join(out, 'ofanim.gif'), ['idle', 'gaze', 'judgment', 'eyes', 'bind'], scale=6.4, focus=(0, C, 0), size=(300, 320))
    print(m.width, m.height)
