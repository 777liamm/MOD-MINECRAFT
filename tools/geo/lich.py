"""Liche: rey hechicero esqueletico que flota, con filacteria en el pecho y tres calaveras en orbita.
Uso: python3 tools/geo/lich.py <previas> [--gif]"""
import os
import sys

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402

BONE = Mat([(108, 98, 84), (150, 138, 116), (188, 176, 150), (218, 206, 180), (240, 232, 210)], seed=51, noise=0.45)
ROBE = Mat([(10, 6, 16), (20, 12, 30), (34, 20, 48), (52, 30, 70), (74, 46, 98)], seed=53, noise=0.35,
           pat=lambda x, y, w, h, f: -0.9 if x % 4 == 1 else 0)
BLOOD = Mat([(48, 6, 16), (78, 10, 24), (112, 18, 34), (148, 30, 46), (190, 52, 62)], seed=55, noise=0.35)
IRON = Mat([(30, 28, 34), (52, 48, 58), (78, 72, 86), (108, 100, 118), (150, 142, 160)], seed=57, noise=0.4)
SOUL = Mat([(90, 4, 40), (150, 10, 50), (220, 30, 64), (255, 80, 100), (255, 180, 186)], seed=59, noise=0.15, bevel=0.2)

S = 'easeInOutSine'
O = 'easeOutQuad'
I = 'easeInQuad'


def skull_face(img, glow, r, face):
    if face != 'north':
        return
    x, y, w, h = r
    ey = y + h // 2
    for side in (1, w - 3):
        for dx in (0, 1):
            for dy in (-1, 0):
                img.putpixel((x + side + dx, ey + dy), (12, 6, 10, 255))
        px = x + side + (1 if side == 1 else 0)
        img.putpixel((px, ey), (255, 52, 72, 255))
        glow.putpixel((px, ey), (255, 52, 72, 255))
    img.putpixel((x + w // 2 - 1, ey + 2), (30, 18, 20, 255))
    img.putpixel((x + w // 2, ey + 2), (30, 18, 20, 255))


def teeth(img, glow, r, face):
    if face != 'north':
        return
    x, y, w, h = r
    for i in range(w):
        img.putpixel((x + i, y), (30, 18, 20, 255) if i % 2 else (236, 228, 206, 255))


def tatters(img, glow, r, face):
    x, y, w, h = r
    if face in ('up', 'down'):
        if face == 'down':
            for px in range(x, x + w):
                for py in range(y, y + h):
                    img.putpixel((px, py), (0, 0, 0, 0))
        return
    for i in range(w):
        for k in range((0, 3, 1, 4, 2, 0, 5, 1)[(i + len(face)) % 8]):
            if k < h:
                img.putpixel((x + i, y + h - 1 - k), (0, 0, 0, 0))


def trim(img, glow, r, face):
    x, y, w, h = r
    if face in ('up', 'down'):
        return
    for i in range(w):
        img.putpixel((x + i, y + h - 1), (116, 16, 32, 255))


def build():
    m = Model('lich', 128)
    m.bone('root', pivot=(0, 0, 0))
    body = m.bone('body', 'root', (0, 22, 0))
    body.cube((-4, 18, -2), (8, 3, 4), ROBE).cube((-4, 20, -2), (8, 1, 4), IRON, inflate=0.3)
    # Columna y costillas al descubierto, con la filacteria adentro.
    torso = m.bone('torso', 'body', (0, 21, 0))
    torso.cube((-1, 21, 0), (2, 10, 1), BONE)
    for y in (23, 25, 27):
        torso.cube((-4, y, -2), (8, 1, 1), BONE, inflate=-0.05)
        torso.cube((-4, y, -1), (1, 1, 3), BONE, inflate=-0.1)
        torso.cube((3, y, -1), (1, 1, 3), BONE, inflate=-0.1)
    torso.cube((-4, 29, -2), (8, 2, 4), ROBE, inflate=0.15, deco=trim)
    torso.cube((-4, 21, 1), (8, 8, 1), ROBE)
    m.bone('heart', 'torso', (0, 26, -0.5)).cube((-1, 25, -1.5), (2, 2, 2), SOUL)
    head = m.bone('head', 'torso', (0, 31, 0))
    head.cube((-4, 33, -4), (8, 7, 8), BONE, deco=skull_face)
    head.cube((-3, 31, -3.8), (6, 2, 5), BONE, deco=teeth)
    head.cube((-4, 39, -4), (8, 2, 8), IRON, inflate=0.35)
    for x, z, h in ((-4.6, -4.6, 3), (-1, -4.8, 5), (3.6, -4.6, 3), (-4.6, 3.6, 3), (3.6, 3.6, 3), (-4.8, -0.5, 2), (3.8, -0.5, 2)):
        head.cube((x, 41, z), (1, h, 1), IRON)
    head.cube((-1, 40, -5.2), (2, 2, 1), SOUL)
    # Cuello alto de la capa.
    collar = m.bone('collar', 'torso', (0, 30, 2.5), (-12, 0, 0))
    collar.cube((-6, 29, 2.4), (12, 9, 1), BLOOD, deco=tatters_up)
    cape = m.bone('cape', 'torso', (0, 30, 2.6), (-6, 0, 0))
    cape.cube((-5, 17, 2.6), (10, 13, 1), ROBE)
    m.bone('cape_tip', 'cape', (0, 17, 3.1), (-5, 0, 0)).cube((-6, 5, 2.6), (12, 12, 1), ROBE, deco=tatters)
    skirt = m.bone('skirt', 'body', (0, 19, 0))
    skirt.cube((-4.5, 12, -2.5), (9, 7, 5), ROBE)
    skirt.cube((-1, 9, -3), (2, 10, 1), BLOOD, inflate=0.05)
    m.bone('skirt_tip', 'skirt', (0, 12, 0)).cube((-5, 3, -3), (10, 9, 6), ROBE, deco=tatters)

    for side, s in ((1, 'r'), (-1, 'l')):
        arm = m.bone('arm_' + s, 'torso', (5 * side, 29, 0), (0, 0, 8 * side))
        ax = 4 if side > 0 else -7
        arm.cube((ax, 24, -1.5), (3, 6, 3), ROBE)
        arm.cube((ax - (0 if side > 0 else 1), 29, -2), (4, 2, 4), IRON, inflate=0.25)
        arm.cube((5.5 * side - 0.5, 31, -0.5), (1, 3, 1), BONE)
        fore = m.bone('fore_' + s, 'arm_' + s, (5.5 * side, 24, 0))
        fore.cube((ax, 20, -1.5), (3, 4, 3), ROBE, inflate=0.35, deco=trim)
        fore.cube((5.5 * side - 0.5, 17, -0.5), (1, 4, 1), BONE, inflate=0.1)
        fore.cube((5.5 * side - 1.5, 15, -1), (3, 2, 2), BONE)
        for dx in (-1.5, -0.5, 0.5):
            fore.cube((5.5 * side + dx, 12.5, -1), (1, 3, 1), BONE, inflate=-0.2)
    m.bone('orbit', 'body', (0, 26, 0))
    for i, (x, y, z) in enumerate(((11, 30, -7), (-11, 25, -7), (0, 27, 13))):
        sk = m.bone('skull_%d' % i, 'orbit', (x, y, z))
        sk.cube((x - 2, y - 1, z - 2), (4, 4, 4), BONE, deco=skull_face)
        sk.cube((x - 1.5, y - 2, z - 1.8), (3, 1, 3), BONE)
        sk.cube((x - 0.5, y + 3, z - 0.5), (1, 2, 1), SOUL, inflate=-0.1)
    animations(m)
    return m


def tatters_up(img, glow, r, face):
    """Borde superior en puntas."""
    x, y, w, h = r
    if face not in ('north', 'south'):
        return
    for i in range(w):
        for k in range((0, 1, 3, 4, 3, 1, 2, 4, 3, 1, 0, 1)[i % 12]):
            img.putpixel((x + i, y + k), (0, 0, 0, 0))


def rot(*keys):
    return {'rot': list(keys)}


def animations(m):
    def base(length, lean):
        h = length / 2
        d = dict(
            body={'pos': [(0, (0, 0, 0)), (h, (0, 1.6, 0), S), (length, (0, 0, 0), S)]},
            torso=rot((0, (lean, 0, 0)), (h, (lean + 2, 0, 0), S), (length, (lean, 0, 0), S)),
            head=rot((0, (0, -5, 0)), (h, (-3, 5, 3), S), (length, (0, -5, 0), S)),
            arm_r=rot((0, (14, 0, 6)), (h, (20, 0, 10), S), (length, (14, 0, 6), S)),
            arm_l=rot((0, (20, 0, -10)), (h, (14, 0, -6), S), (length, (20, 0, -10), S)),
            fore_r=rot((0, (30, 0, 0))), fore_l=rot((0, (30, 0, 0))),
            cape=rot((0, (lean, 0, 0)), (h, (lean - 7, 0, 0), S), (length, (lean, 0, 0), S)),
            cape_tip=rot((0, (0, 0, 0)), (length * 0.25, (-8, 0, 0), S), (length * 0.75, (4, 0, 0), S), (length, (0, 0, 0), S)),
            skirt=rot((0, (lean, 0, 0))),
            skirt_tip=rot((0, (lean, 0, 0)), (h, (lean - 8, 0, 0), S), (length, (lean, 0, 0), S)),
            orbit=rot((0, (0, 0, 0)), (length, (0, 360, 0))))
        return d

    m.anim('idle', 4.0, True, **base(4.0, 0))
    m.anim('walk', 2.0, True, **base(2.0, -14))
    # Saeta: las calaveras se cierran adelante y sale el orbe a los 1.0 s.
    m.anim('cast', 1.6, False,
           torso=rot((0, (0, 0, 0)), (0.8, (14, 26, 0), O), (1.0, (-20, -10, 0), I), (1.6, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.8, (-10, -22, 0), O), (1.0, (14, 8, 0), I), (1.6, (0, 0, 0), S)),
           arm_r=rot((0, (14, 0, 6)), (0.8, (70, 10, 42), O), (1.0, (96, -14, 0), I), (1.25, (90, -14, 0)), (1.6, (14, 0, 6), S)),
           fore_r=rot((0, (30, 0, 0)), (0.8, (90, 0, 0), O), (1.0, (0, 0, 0), I), (1.6, (30, 0, 0), S)),
           arm_l=rot((0, (20, 0, -10)), (0.8, (100, 20, -20), O), (1.6, (20, 0, -10), S)),
           fore_l=rot((0, (30, 0, 0)), (0.8, (60, 0, 0), O), (1.6, (30, 0, 0), S)),
           orbit=rot((0, (0, 0, 0)), (1.0, (0, 720, 0), I), (1.6, (0, 720, 0))),
           heart={'pos': [(0, (0, 0, 0)), (0.9, (0, 0, -3), O), (1.1, (0, 0, 0), I)]},
           cape=rot((0, (0, 0, 0)), (1.0, (-30, 0, 0), O), (1.6, (0, 0, 0), S)))
    # Invocacion: se eleva con los brazos en cruz; los sellos aparecen a los 1.4 s.
    m.anim('summon', 2.2, False,
           body={'pos': [(0, (0, 0, 0)), (1.2, (0, 7, 0), O), (1.4, (0, 8, 0)), (1.55, (0, 3, 0), I), (2.2, (0, 0, 0), S)]},
           torso=rot((0, (0, 0, 0)), (1.2, (16, 0, 0), O), (1.55, (-14, 0, 0), I), (2.2, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (1.2, (28, 0, 0), O), (1.55, (-8, 0, 0), I), (2.2, (0, 0, 0), S)),
           arm_r=rot((0, (14, 0, 6)), (1.2, (20, 0, 118), O), (1.4, (24, 0, 126)), (1.55, (70, 0, 40), I), (2.2, (14, 0, 6), S)),
           arm_l=rot((0, (20, 0, -10)), (1.2, (20, 0, -118), O), (1.4, (24, 0, -126)), (1.55, (70, 0, -40), I), (2.2, (20, 0, -10), S)),
           fore_r=rot((0, (30, 0, 0)), (1.2, (50, 0, 0), O), (2.2, (30, 0, 0), S)),
           fore_l=rot((0, (30, 0, 0)), (1.2, (50, 0, 0), O), (2.2, (30, 0, 0), S)),
           orbit={'rot': [(0, (0, 0, 0)), (1.4, (0, 1080, 0), I), (2.2, (0, 1440, 0), O)],
                  'pos': [(0, (0, 0, 0)), (1.2, (0, 12, 0), O), (1.55, (0, 0, 0), I)]},
           cape=rot((0, (0, 0, 0)), (1.2, (-26, 0, 0), O), (2.2, (0, 0, 0), S)),
           skirt_tip=rot((0, (0, 0, 0)), (1.2, (-12, 0, 0), O), (2.2, (0, 0, 0), S)))

    # Manos: baja el brazo como tirando de algo desde abajo (0.9 s).
    m.anim('hands', 1.8, False,
           body={'pos': [(0, (0, 0, 0)), (0.7, (0, 4, 0), O), (0.9, (0, -5, 0), I), (1.4, (0, -5, 0)), (1.8, (0, 0, 0), S)]},
           torso=rot((0, (0, 0, 0)), (0.7, (12, 0, 0), O), (0.9, (-28, 0, 0), I), (1.4, (-26, 0, 0)), (1.8, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.9, (16, 0, 0), I), (1.8, (0, 0, 0), S)),
           arm_r=rot((0, (14, 0, 6)), (0.7, (140, 0, 24), O), (0.9, (44, 0, 14), I), (1.4, (60, 0, 14)), (1.8, (14, 0, 6), S)),
           arm_l=rot((0, (20, 0, -10)), (0.7, (140, 0, -24), O), (0.9, (44, 0, -14), I), (1.4, (60, 0, -14)), (1.8, (20, 0, -10), S)),
           fore_r=rot((0, (30, 0, 0)), (0.7, (60, 0, 0), O), (0.9, (0, 0, 0), I), (1.4, (70, 0, 0), S), (1.8, (30, 0, 0), S)),
           fore_l=rot((0, (30, 0, 0)), (0.7, (60, 0, 0), O), (0.9, (0, 0, 0), I), (1.4, (70, 0, 0), S), (1.8, (30, 0, 0), S)),
           cape=rot((0, (0, 0, 0)), (0.9, (-22, 0, 0), O), (1.8, (0, 0, 0), S)))
    # Drenaje: brazo extendido sorbiendo el alma, con temblor.
    shake = lambda base, amp: rot((0, (0, 0, 0)), (0.5, base, O), *[(0.5 + 0.25 * i, (base[0] + (amp if i % 2 else -amp), base[1], base[2]), S)
                                                             for i in range(1, 10)], (3.2, (0, 0, 0), S))
    m.anim('drain', 3.2, False,
           body={'pos': [(0, (0, 0, 0)), (0.6, (0, 3, 1), O), (2.75, (0, 4, 1)), (3.2, (0, 0, 0), S)]},
           torso=shake((12, 0, 0), 3), head=shake((14, 0, 0), 5),
           arm_r=shake((94, 0, 4), 4), fore_r=rot((0, (30, 0, 0)), (0.5, (6, 0, 0), O), (2.75, (6, 0, 0)), (3.2, (30, 0, 0), S)),
           arm_l=rot((0, (20, 0, -10)), (0.5, (30, 0, -60), O), (2.75, (36, 0, -66)), (3.2, (20, 0, -10), S)),
           orbit=rot((0, (0, 0, 0)), (3.2, (0, 1080, 0))),
           cape=rot((0, (0, 0, 0)), (0.6, (-18, 0, 0), O), (2.75, (-24, 0, 0)), (3.2, (0, 0, 0), S)))


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    m = build()
    img, glow = m.export(glow_mats=(SOUL,))
    m.sheet(img, glow, os.path.join(out, 'lich.png'),
            views=(('idle', 0.0, 0.0), ('idle', 0.0, 0.7), ('cast', 0.8, 0.6), ('summon', 1.3, 0.0)),
            scale=6.2, focus=(0, 25, 0), size=(320, 360))
    if '--gif' in sys.argv:
        m.gif(img, glow, os.path.join(out, 'lich.gif'), ['idle', 'walk', 'cast', 'summon', 'hands', 'drain'], scale=5.6, focus=(0, 26, -2), size=(300, 340))
    print(m.width, m.height)
