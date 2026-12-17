"""Lanza de sangre (proyectil del Vampiro): asta de hueso lacado con vena de sangre, collar de hierro con púas,
hoja de cristal de sangre con filo brillante y tres cintas de sangre líquida que ondean. Punta hacia -Z."""
import math, os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat, Part, run
from mobs.herald import pat_plate, M

ROOT = '/home/claude/mod-minecraft'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/blood_lance'
CRYS = [(28, 4, 8), (64, 8, 16), (112, 14, 26), (170, 30, 44), (228, 96, 108)]
BONE = [(20, 10, 12), (38, 18, 20), (60, 30, 32), (88, 46, 48), (122, 70, 70)]
IRON = [(12, 10, 14), (26, 22, 30), (44, 40, 52), (70, 64, 80), (104, 96, 116)]
LIQ = [(40, 4, 8), (90, 8, 16), (140, 16, 28), (190, 36, 52), (234, 96, 112)]
VEIN = (255, 70, 90)


def facets(x, y, w, h, face):
    s = 0.0
    if (x + y) % 5 == 0:
        s += 0.7
    if (x * 2 + y * 3) % 7 == 0:
        s -= 0.8
    return s


def flow(x, y, w, h, face):
    return 0.7 if (y * 3 + x * 2) % 9 == 0 else (-0.6 if (y + x * 3) % 7 == 0 else 0.0)


def lacquer(x, y, w, h, face):
    return 0.5 if x == 0 else (-0.4 if (y % 6) == 0 else 0.0)


SH = M(BONE, lacquer, seed=61, noise=0.25)
CR = M(CRYS, facets, seed=62, noise=0.18)
FE = M(IRON, pat_plate, seed=63)
LQ = M(LIQ, flow, seed=64, noise=0.3)


def vein_shaft(put, size):
    w, h, d = size
    for y in range(d):
        x = (y // 3) % 2
        for f in ('up', 'down'):
            put(f, x % w, y, (200, 40, 60), VEIN)
        if y % 5 == 0:
            for f in ('east', 'west'):
                put(f, y % 2, y, (200, 40, 60), VEIN)


def vein_blade(put, size):
    w, h, d = size
    for y in range(d):
        put('up', w // 2, y, (255, 150, 160), (255, 120, 140))
        put('down', w // 2, y, (255, 150, 160), (255, 120, 140))


def build():
    root = Part('lance')
    # asta octogonal: dos cajas cruzadas a 45 grados
    a = Part('shaft_a', root)
    a.cube((-1, -1, -14), (2, 2, 34), SH, deco=vein_shaft, share='shaft')
    b = Part('shaft_b', root, rot=(0, 0, math.pi / 4))
    b.cube((-1, -1, -14), (2, 2, 34), SH, share='shaft')
    for k, z in enumerate((6, 10, 14, 18)):
        ba = Part('band_%da' % k, root)
        ba.cube((-1.6, -1.6, z), (3, 3, 1), FE, share='band')
        bb = Part('band_%db' % k, root, rot=(0, 0, math.pi / 4))
        bb.cube((-1.6, -1.6, z), (3, 3, 1), FE, share='band')
    # pomo de cristal
    p1 = Part('pommel_a', root, pivot=(0, 0, 22), rot=(0.785, 0.785, 0))
    p1.cube((-2, -2, -2), (4, 4, 4), CR, share='pommel')
    p2 = Part('pommel_b', root, pivot=(0, 0, 22), rot=(0, 0.785, 0.785))
    p2.cube((-1.5, -1.5, -1.5), (3, 3, 3), CR, share='pommel2')
    # collar de hierro con cuatro púas hacia atrás
    c1 = Part('collar_a', root)
    c1.cube((-2.5, -2.5, -16), (5, 5, 3), FE, share='collar')
    c2 = Part('collar_b', root, rot=(0, 0, math.pi / 4))
    c2.cube((-2.5, -2.5, -16), (5, 5, 3), FE, share='collar')
    for k in range(4):
        t = Part('thorn_%d' % k, root, pivot=(0, 0, -14), rot=(0, 0, k * math.pi / 2))
        t.cube((2, -0.5, 0), (1, 1, 2), FE, share='thorn_a')
        t2 = Part('thorn_%db' % k, t, pivot=(2.5, 0, 2), rot=(0, 0.55, 0))
        t2.cube((-0.5, -0.5, 0), (1, 1, 4), FE, share='thorn_b')
    # hoja: dos placas cruzadas que se afinan hacia la punta
    widths = [6, 5, 4, 3, 2, 1]
    heights = [4, 4, 3, 2, 2, 1]
    for i in range(6):
        z = -17 - i * 3
        pl = Part('blade_h%d' % i, root)
        pl.cube((-widths[i] / 2.0, -0.5, z), (widths[i], 1, 3), CR, share='bh%d' % i, deco=vein_blade if widths[i] >= 3 else None)
        fn = Part('blade_v%d' % i, root)
        fn.cube((-0.5, -heights[i] / 2.0, z), (1, heights[i], 3), CR, share='bv%d' % i)
    # ganchos de la base de la hoja
    for s, side in ((1, 'l'), (-1, 'r')):
        bw = Part('barb_' + side, root, pivot=(2.6 * s, 0, -16.5), rot=(0, -0.45 * s, 0))
        bw.cube((-0.5, -0.5, 0), (1, 1, 5), CR, share='barb')
        bw2 = Part('barb2_' + side, bw, pivot=(0, 0, 5), rot=(0, 0.7 * s, 0))
        bw2.cube((-0.5, -0.5, 0), (1, 1, 3), CR, share='barb2')
    # cintas de sangre líquida
    for k in range(3):
        ang = k * 2.0944
        r1 = Part('rib_%d' % k, root, pivot=(math.cos(ang) * 1.6, math.sin(ang) * 1.6, -12), rot=(0, 0, ang))
        r1.cube((0, -1, 0), (1, 2, 6), LQ, share='rib_a')
        r2 = Part('rib_%db' % k, r1, pivot=(0, 0, 6))
        r2.cube((0, -1, 0), (1, 2, 6), LQ, share='rib_b')
        r3 = Part('rib_%dc' % k, r2, pivot=(0, 0, 6))
        r3.cube((0, -0.5, 0), (1, 1, 5), LQ, share='rib_c')
    return [root]


def main(write):
    run(dict(name='blood_lance', atlas=(128, 128), roots=build(), variants=['a'], tex={'a': 'blood_lance'},
             tex_dir=ROOT + '/src/main/resources/assets/heavenhell/textures/entity',
             java=ROOT + '/src/main/java/com/heavenhell/client/model/BloodLanceModel.java', out_dir=SCR,
             focus=(0, 0, -4), write=write, view=dict(dist=90.0, size=(520, 420), scale=7.0)))


if __name__ == '__main__':
    main('--write' in sys.argv)
