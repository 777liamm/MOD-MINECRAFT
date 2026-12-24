"""Acechador de escarcha: elfo demoniaco del hielo con dos dagas curvas, pelo blanco en puntas y cuello de piel.
Uso: python3 tools/geo/escarcha.py <carpeta> [--gif]"""
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, 'tools')
sys.path.insert(0, 'tools/geo')
from geckokit import Mat, Model  # noqa: E402
from hechizos import art, C  # noqa: E402


def cel(split):
    return lambda x, y, w, h, f: -1.4 if x + y * 0.8 > (w + h * 0.8) * split else (0.8 if x + y < 2 else 0)


def mat(cols, seed, split=0.58, noise=0.05, bevel=0.5):
    return Mat([C(c)[:3] for c in cols], seed=seed, noise=noise, bevel=bevel, pat=cel(split))


SKIN = mat(['4c5684', '6c80ac', '94aece', 'b8d2e4', 'd8ecf4'], 11)
HAIR = mat(['7480ac', 'a4b4d4', 'd0dcf0', 'eef4ff', 'ffffff'], 12)
FUR = Mat([C(c)[:3] for c in ['4a4868', '767494', 'a8a6c0', 'd4d4e4', 'f4f4fc']], seed=13, noise=0.9, bevel=0.3)
COAT = mat(['120e28', '1e1a40', '2c2a5c', '40447c', '585ea0'], 14)
TEAL = mat(['0c2c38', '13485a', '1e6a78', '34949c', '68c4c0'], 15)
LEATHER = mat(['181020', '2c1c30', '462c44', '604058', '7c586c'], 16)
ICE = mat(['2c4a86', '4a7cb8', '7fb6dc', 'bfe6f2', 'f4ffff'], 17, noise=0.02)


def face_deco(img, glow, r, face):
    if face != 'north':
        return
    x, y, w, h = r
    px = lambda i, j, c, lit=False: (img.putpixel((x + i, y + j), c), glow.putpixel((x + i, y + j), c if lit else (0, 0, 0, 0)))
    ink, eye, core = C('1a1638'), C('5ce8ff'), C('ffffff')
    for i, j in ((1, 3), (2, 3), (3, 4), (6, 4), (7, 3), (8, 3)):
        px(i - 1, j, ink)                     # cejas en V
    for i, c in ((0, ink), (1, eye), (2, core), (5, core), (6, eye), (7, ink)):
        px(i, 5, c, c != ink)
    px(1, 6, C('6c80ac'))
    px(6, 6, C('6c80ac'))
    for i in range(2, 6):
        px(i, 8, ink)                         # media sonrisa
    px(6, 7, ink)
    px(2, 9, core)                            # colmillo
    px(5, 9, core)


def bands(img, glow, r, face):
    """Franjas claras cruzadas en el abrigo."""
    x, y, w, h = r
    if face in ('up', 'down'):
        return
    for j in range(h):
        for i in range(w):
            if (j - 1) % 4 == 0:
                img.putpixel((x + i, y + j), C('bfe6f2') if (i + j) % 7 else C('7fb6dc'))


def ragged(col, edge, teeth):
    def fn(d, w, h):
        pts = [(0, 0), (w - 1, 0), (w - 1, h - 6)]
        step = w / teeth
        for k in range(teeth):
            pts += [(w - 1 - step * (k + .5), h - 1 - (k % 2) * 4), (w - 1 - step * (k + 1), h - 7 - (k % 3))]
        d.polygon(pts, fill=C(col))
        d.line(pts[2:], fill=C(edge))
        d.line([(w // 2, 2), (w // 2 - 1, h - 8)], fill=C('120e28'))
        for j in range(3, h - 8, 5):
            d.line([(1, j), (w - 2, j + 1)], fill=C('bfe6f2'))
    return fn


def tufts(col, hi, n):
    """Mechones en punta: la raiz abajo, las puntas hacia arriba."""
    def fn(d, w, h):
        step = w / n
        for k in range(n):
            tip = (step * (k + .5) + (k - n / 2) * .8, (k % 2) * 3)
            d.polygon([(step * k - 1, h - 1), tip, (step * (k + 1) + 1, h - 1)], fill=C(col))
            d.line([(step * (k + .5), h - 2), tip], fill=C(hi))
    return fn


def ear(d, w, h):
    d.polygon([(0, h - 4), (w - 1, 0), (w * .55, h - 2), (0, h - 1)], fill=C('94aece'))
    d.line([(1, h - 3), (w - 3, 2)], fill=C('6c80ac'))
    d.point((2, h - 1), fill=C('e8c464'))


def dagger_art(d, w, h):
    """Hoja curva de hielo, punta abajo (agarre invertido)."""
    d.polygon([(2, 0), (6, 0), (7, 6), (6, 11), (3, h - 1), (4, 10), (3, 5)], fill=C('7fb6dc'))
    d.line([(6, 0), (7, 6), (6, 11), (3, h - 1)], fill=C('f4ffff'))
    d.line([(4, 2), (5, 8), (4, 12)], fill=C('4a7cb8'))
    d.point((1, 2), fill=C('bfe6f2'))


def shard_art(d, w, h):
    for x, top in ((1, 4), (4, 0), (7, 3)):
        d.polygon([(x - 1, h - 1), (x, top), (x + 2, h - 1)], fill=C('7fb6dc'))
        d.line([(x, top), (x + 1, h - 2)], fill=C('f4ffff'))


def build():
    m = Model('frost_stalker', 128)
    m.bone('root', pivot=(0, 0, 0))
    body = m.bone('body', 'root', (0, 17, 0))
    body.cube((-4, 15, -2), (8, 4, 4), COAT).cube((-4.5, 17, -2.5), (9, 2, 5), LEATHER).cube((-1, 16.5, -3), (2, 3, 1), ICE)
    for name, z, rx, w in (('coat_back', 2.4, -12, 12), ('coat_front', -2.4, 8, 6)):
        flap = m.bone(name, 'body', (0, 17, z), (rx, 0, 0))
        flap.cube((-w / 2, 3, z), (w, 14, 0), COAT, deco=art(ragged('1e1a40', '68c4c0', 4 if w > 8 else 2), ('north', 'south')))
    for s, side in (('r', 1), ('l', -1)):
        flap = m.bone('flap_' + s, 'body', (4 * side, 17, 0), (0, 0, 14 * side))
        flap.cube((4 * side, 6, -3), (0, 11, 6), TEAL, deco=art(ragged('13485a', '68c4c0', 2), ('east', 'west')))

    torso = m.bone('torso', 'body', (0, 19, 0))
    torso.cube((-3, 19, -2), (6, 4, 4), COAT, deco=bands)
    torso.cube((-4, 23, -2.5), (8, 6, 5), TEAL, deco=bands)
    fur = m.bone('fur', 'torso', (0, 29, 0))
    fur.cube((-6, 27, -3.5), (12, 3, 7), FUR).cube((-5, 28, 1), (10, 4, 4), FUR).cube((-4, 25.5, -3.5), (3, 2, 2), FUR)
    for x, rz in ((-5.5, 24), (5.5, -24)):
        t = m.bone('fur_%d' % (x > 0), 'fur', (x, 29, 0), (0, 0, rz))
        t.cube((x - 4, 29, 0), (8, 5, 0), FUR, deco=art(tufts('a8a6c0', 'f4f4fc', 4), ('north', 'south')))
    m.bone('fur_back', 'fur', (0, 30, 4), (-38, 0, 0)).cube((-6, 29, 5), (12, 6, 0), FUR, deco=art(tufts('767494', 'd4d4e4', 6), ('north', 'south')))

    head = m.bone('head', 'torso', (0, 30, 0))
    head.cube((-4, 30, -4), (8, 10, 8), SKIN, deco=face_deco)
    head.cube((-4.5, 37.5, -4.5), (9, 3, 9), HAIR)
    head.cube((-4.5, 31, 1), (9, 7, 4), HAIR)
    head.cube((-4.6, 34, -2), (1, 5, 4), HAIR).cube((3.6, 34, -2), (1, 5, 4), HAIR)
    for i, (x, y, z, rx, rz, ln) in enumerate(((-2.5, 39.5, -2, 38, 18, 4), (2, 39.5, -2, 30, -16, 5), (0, 40, 0, 52, 0, 6),
                                               (-3.5, 38.5, 1, 58, 36, 4), (3.5, 38.5, 1, 62, -34, 4), (-1.5, 37.5, 3, 86, 14, 5),
                                               (2, 36.5, 3.5, 96, -16, 4), (0, 34, 3.5, 122, 0, 4))):
        sp = m.bone('spike%d' % i, 'head', (x, y, z), (rx, 0, rz))
        sp.cube((x - 2.5, y - 1, z - 1.5), (5, 4, 3), HAIR).cube((x - 1.5, y + 3, z - 1), (3, ln - 1, 2), HAIR)
        sp.cube((x - .5, y + 2 + ln, z - .5), (1, 3, 1), HAIR)
    for x, rx, rz in ((-2.6, 8, 14), (.4, 4, -18), (2.8, 10, -34)):
        lock = m.bone('bang%d' % int(x + 3), 'head', (x, 40, -4.7), (rx, 0, rz))
        lock.cube((x - 1.5, 36.5, -4.9), (3, 4, 0), HAIR, deco=art(lambda d, w, h: d.polygon([(0, 0), (w - 1, 0), (0, h - 1)], fill=C('eef4ff')), ('north', 'south')))
    for s, side in (('r', 1), ('l', -1)):
        e = m.bone('ear_' + s, 'head', (4 * side, 34, 0), (0, -24 * side, 0))
        x0 = 4 if side > 0 else -13
        e.cube((x0, 32, 0), (9, 7, 0), SKIN, deco=art(ear if side < 0 else (lambda d, w, h: ear(d, w, h)), ('north', 'south'),
                                                      ('north',) if side < 0 else ('south',)))

    for s, side in (('r', 1), ('l', -1)):
        arm = m.bone('arm_' + s, 'torso', (5 * side, 28, 0), (0, 0, 9 * side))
        arm.cube((5 * side - 1.5, 21, -1.5), (3, 8, 3), SKIN).cube((5 * side - 2, 26, -2), (4, 3, 4), COAT, deco=bands)
        fore = m.bone('fore_' + s, 'arm_' + s, (5.5 * side, 21, 0), (16, 0, 0))
        fore.cube((5.5 * side - 2, 14, -2), (4, 7, 4), LEATHER, deco=bands).cube((5.5 * side - 2.5, 20, -2.5), (5, 2, 5), FUR)
        fore.cube((5.5 * side - 1.5, 11.5, -1.5), (3, 3, 3), SKIN)
        dg = m.bone('dagger_' + s, 'fore_' + s, (5.5 * side, 13, 0), (34, 0, 0))
        dg.cube((5.5 * side - .5, 11, -.5), (1, 5, 1), LEATHER).cube((5.5 * side - 1.5, 10.5, -1), (3, 1, 2), ICE)
        dg.cube((5.5 * side, -4, -4), (0, 15, 9), ICE, deco=art(dagger_art, ('east', 'west'), ('west',)))
    sh = m.bone('shard', 'arm_l', (-6, 29, 0), (0, 0, 34))
    sh.cube((-11, 29, 0), (9, 9, 0), ICE, deco=art(shard_art, ('north', 'south')))
    sh.cube((-6.5, 29, -4.5), (0, 8, 9), ICE, deco=art(shard_art, ('east', 'west')))

    for s, side in (('r', 1), ('l', -1)):
        leg = m.bone('leg_' + s, 'body', (2.2 * side, 16, 0), (0, 0, 2 * side))
        leg.cube((2.2 * side - 2, 9, -2), (4, 8, 4), COAT)
        shin = m.bone('shin_' + s, 'leg_' + s, (2.2 * side, 9, 0))
        shin.cube((2.2 * side - 2, 0, -2), (4, 9, 4), LEATHER, deco=bands).cube((2.2 * side - 2.5, 7, -2.5), (5, 2, 5), FUR)
        shin.cube((2.2 * side - 2, 0, -3.5), (4, 2, 2), LEATHER)
    animations(m)
    return m


def rot(*keys):
    return {'rot': list(keys)}


S, O, I = 'easeInOutSine', 'easeOutQuad', 'easeInQuad'


def animations(m):
    hold = {'arm_r': (16, 0, 6), 'arm_l': (16, 0, -6)}
    zero = (0, 0, 0)

    def arms(side, *keys):
        return rot((0, hold[side]), *keys)

    m.anim('idle', 2.8, True,
           body={'pos': [(0, (0, -1, 0)), (1.4, (0, -0.3, 0), S), (2.8, (0, -1, 0), S)]},
           torso=rot((0, (-8, 8, 0)), (1.4, (-5, 8, 0), S), (2.8, (-8, 8, 0), S)),
           head=rot((0, (6, -8, 0)), (1.4, (3, -5, -4), S), (2.8, (6, -8, 0), S)),
           arm_r=rot((0, hold['arm_r']), (1.4, (22, 0, 10), S), (2.8, hold['arm_r'], S)),
           arm_l=rot((0, hold['arm_l']), (1.4, (10, 0, -12), S), (2.8, hold['arm_l'], S)),
           leg_r=rot((0, (-10, 0, 0))), leg_l=rot((0, (22, 0, 0))), shin_r=rot((0, (-8, 0, 0))), shin_l=rot((0, (-30, 0, 0))),
           coat_back=rot((0, zero), (1.4, (-9, 0, 0), S), (2.8, zero, S)))
    step = lambda a, b: rot((0, (a, 0, 0)), (0.4, (b, 0, 0), S), (0.8, (a, 0, 0), S))
    m.anim('walk', 0.8, True,
           body={'pos': [(0, (0, -1.5, 0)), (0.2, (0, 0, 0), O), (0.4, (0, -1.5, 0), I), (0.6, (0, 0, 0), O), (0.8, (0, -1.5, 0), I)]},
           torso=rot((0, (-24, 8, 0)), (0.4, (-24, -8, 0), S), (0.8, (-24, 8, 0), S)),
           head=rot((0, (20, -6, 0)), (0.4, (20, 6, 0), S), (0.8, (20, -6, 0), S)),
           arm_r=rot((0, (-44, 0, 24))), arm_l=rot((0, (-44, 0, -24))),
           leg_r=step(40, -34), leg_l=step(-34, 40),
           shin_r=rot((0, (-10, 0, 0)), (0.2, (-60, 0, 0), S), (0.4, (-8, 0, 0), S), (0.8, (-10, 0, 0))),
           shin_l=rot((0, (-8, 0, 0)), (0.4, (-10, 0, 0)), (0.6, (-60, 0, 0), S), (0.8, (-8, 0, 0), S)),
           coat_back=rot((0, (-34, 0, 0)), (0.4, (-46, 0, 0), S), (0.8, (-34, 0, 0), S)))
    # Dos tajos cruzados (golpes en 0.45 y 0.85).
    m.anim('slash', 1.3, False,
           torso=rot((0, zero), (0.3, (6, -50, 0), O), (0.45, (-18, 46, 0), I), (0.7, (4, 54, 0), O), (0.85, (-24, -40, 0), I), (1.3, zero, S)),
           head=rot((0, zero), (0.3, (0, 36, 0), O), (0.45, (8, -30, 0), I), (0.85, (10, 28, 0), I), (1.3, zero, S)),
           arm_r=arms('arm_r', (0.3, (96, 40, 60), O), (0.45, (60, -50, -30), I), (1.3, hold['arm_r'], S)),
           arm_l=arms('arm_l', (0.7, (110, -40, -60), O), (0.85, (54, 50, 30), I), (1.3, hold['arm_l'], S)),
           leg_r=rot((0, zero), (0.45, (32, 0, 0), O), (0.85, (-22, 0, 0), O), (1.3, zero, S)),
           leg_l=rot((0, zero), (0.45, (-22, 0, 0), O), (0.85, (34, 0, 0), O), (1.3, zero, S)))
    # Lanza tres dagas: cruza los brazos y los abre de golpe (suelta en 0.8).
    m.anim('throw', 1.4, False,
           torso=rot((0, zero), (0.65, (16, 0, 0), O), (0.8, (-26, 0, 0), I), (1.4, zero, S)),
           head=rot((0, zero), (0.65, (-12, 0, 0), O), (0.8, (20, 0, 0), I), (1.4, zero, S)),
           arm_r=arms('arm_r', (0.65, (130, -60, -24), O), (0.8, (90, 46, 40), I), (1.05, (84, 50, 44)), (1.4, hold['arm_r'], S)),
           arm_l=arms('arm_l', (0.65, (130, 60, 24), O), (0.8, (90, -46, -40), I), (1.05, (84, -50, -44)), (1.4, hold['arm_l'], S)),
           leg_r=rot((0, zero), (0.8, (-24, 0, 0), O), (1.4, zero, S)), leg_l=rot((0, zero), (0.8, (26, 0, 0), O), (1.4, zero, S)))
    # Paso helado: se hunde hasta desaparecer (0.45), reaparece a la espalda y apunala (0.85).
    m.anim('step', 1.5, False,
           body={'pos': [(0, zero), (0.45, (0, -9, 0), I), (0.6, (0, -9, 0)), (0.7, (0, 5, 0), O), (0.85, (0, -3, -3), I), (1.5, zero, S)]},
           root={'scale': [(0, (1, 1, 1)), (0.3, (1, 1, 1)), (0.48, (0, 0, 0), I), (0.56, (0, 0, 0)), (0.68, (1, 1, 1), O)]},
           torso=rot((0, zero), (0.45, (-40, 0, 0), I), (0.7, (20, 0, 0), O), (0.85, (-46, 0, 0), I), (1.5, zero, S)),
           arm_r=arms('arm_r', (0.45, (-40, 0, 40), O), (0.7, (170, 0, 20), O), (0.85, (40, -16, 0), I), (1.5, hold['arm_r'], S)),
           arm_l=arms('arm_l', (0.45, (-40, 0, -40), O), (0.7, (170, 0, -20), O), (0.85, (40, 16, 0), I), (1.5, hold['arm_l'], S)),
           leg_r=rot((0, zero), (0.45, (60, 0, 0), O), (0.85, (30, 0, 0)), (1.5, zero, S)),
           shin_r=rot((0, zero), (0.45, (-100, 0, 0), O), (0.85, (-20, 0, 0)), (1.5, zero, S)))
    # Espinas: salta apenas y clava las dos dagas en el suelo (0.9).
    m.anim('spikes', 1.8, False,
           body={'pos': [(0, zero), (0.6, (0, 4, 0), O), (0.9, (0, -8, 0), I), (1.45, (0, -8, 0)), (1.8, zero, S)]},
           torso=rot((0, zero), (0.6, (20, 0, 0), O), (0.9, (-44, 0, 0), I), (1.45, (-40, 0, 0)), (1.8, zero, S)),
           head=rot((0, zero), (0.6, (-10, 0, 0), O), (0.9, (32, 0, 0), I), (1.8, zero, S)),
           arm_r=arms('arm_r', (0.6, (164, 0, 24), O), (0.9, (64, 0, 10), I), (1.45, (60, 0, 10)), (1.8, hold['arm_r'], S)),
           arm_l=arms('arm_l', (0.6, (164, 0, -24), O), (0.9, (64, 0, -10), I), (1.45, (60, 0, -10)), (1.8, hold['arm_l'], S)),
           leg_r=rot((0, zero), (0.9, (78, 0, 8), I), (1.45, (78, 0, 8)), (1.8, zero, S)),
           shin_r=rot((0, zero), (0.9, (-100, 0, 0), I), (1.45, (-100, 0, 0)), (1.8, zero, S)),
           leg_l=rot((0, zero), (0.9, (-20, 0, -8), I), (1.45, (-20, 0, -8)), (1.8, zero, S)),
           shin_l=rot((0, zero), (0.9, (-70, 0, 0), I), (1.45, (-70, 0, 0)), (1.8, zero, S)),
           coat_back=rot((0, zero), (0.9, (-56, 0, 0), O), (1.8, zero, S)))
    # Prision: estira la mano y la cierra (0.8).
    m.anim('prison', 1.6, False,
           torso=rot((0, zero), (0.6, (4, -30, 0), O), (0.8, (-8, 24, 0), I), (1.3, (-8, 24, 0)), (1.6, zero, S)),
           head=rot((0, zero), (0.6, (0, 24, 0), O), (0.8, (4, -20, 0), I), (1.6, zero, S)),
           arm_l=arms('arm_l', (0.6, (92, 0, -6), O), (0.8, (100, 10, 0), I), (1.3, (100, 10, 0)), (1.6, hold['arm_l'], S)),
           fore_l=rot((0, zero), (0.6, (-16, 0, 0), O), (0.8, (70, 0, 0), I), (1.3, (70, 0, 0)), (1.6, zero, S)),
           arm_r=arms('arm_r', (0.6, (-30, 0, 44), O), (1.3, (-30, 0, 44)), (1.6, hold['arm_r'], S)))


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    m = build()
    img, glow = m.export()
    m.sheet(img, glow, os.path.join(out, 'escarcha.png'),
            views=(('idle', 0.0, 0.0), ('idle', 0.0, 0.7), ('idle', 0.0, 3.14), ('spikes', 1.0, 0.8)),
            scale=8.0, focus=(0, 24, 0), size=(420, 460))
    if '--gif' in sys.argv:
        m.gif(img, glow, os.path.join(out, 'escarcha.gif'), ['idle', 'walk', 'slash', 'throw', 'step', 'spikes', 'prison'],
              scale=6.0, focus=(0, 23, -2), size=(340, 360))
    print(m.width, m.height)
