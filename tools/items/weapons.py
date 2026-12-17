"""Armas del sistema: espadas, daga, hacha, lanza, guadaña y báculos, con modelo 3D y textura propia."""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat
from itemkit import Weapon

ROOT = '/home/claude/mod-minecraft'
TEX = ROOT + '/src/main/resources/assets/heavenhell/textures/item'
MOD = ROOT + '/src/main/resources/assets/heavenhell/models/item'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/items'

STEEL = [(64, 72, 90), (112, 122, 142), (162, 172, 188), (210, 216, 228), (246, 248, 252)]
DSTEEL = [(12, 12, 18), (26, 26, 38), (44, 44, 62), (72, 70, 94), (106, 102, 132)]
EDGE = [(70, 22, 22), (122, 40, 30), (176, 66, 42), (220, 106, 62), (250, 160, 100)]
GOLD = [(78, 58, 34), (124, 94, 50), (170, 136, 74), (210, 178, 108), (238, 214, 148)]
IVORY = [(150, 146, 158), (196, 190, 190), (228, 222, 208), (244, 238, 222), (254, 250, 238)]
WOOD = [(30, 21, 16), (52, 37, 26), (78, 56, 38), (106, 80, 52), (136, 104, 68)]
LEATH = [(40, 26, 22), (68, 44, 34), (98, 66, 50), (130, 92, 68), (164, 122, 92)]
BLOOD = [(36, 6, 12), (74, 12, 22), (120, 20, 34), (164, 34, 48), (208, 68, 78)]
BONE = [(58, 50, 44), (102, 90, 76), (148, 134, 112), (192, 176, 148), (226, 212, 180)]
GEM_L = [(150, 120, 60), (206, 176, 98), (244, 220, 150), (255, 242, 196), (255, 252, 232)]
GEM_D = [(36, 22, 66), (66, 38, 116), (100, 62, 168), (142, 98, 214), (192, 154, 250)]
GEM_B = [(60, 8, 16), (110, 14, 28), (164, 24, 42), (212, 56, 68), (250, 110, 112)]
GEM_S = [(60, 120, 120), (96, 170, 164), (140, 210, 196), (190, 240, 224), (232, 255, 244)]


def pat_blade(x, y, w, h, face):
    s = 0.0
    if face in ('north', 'south') and w >= 3 and h >= 6:
        if x == w // 2 and 2 <= y <= h - 3:
            s -= 0.7
        if x == 0 or x == w - 1:
            s += 0.8
    return s


def pat_wrap(x, y, w, h, face):
    return -0.7 if (y % 3 == 0) else (0.3 if (x + y) % 5 == 0 else 0.0)


def pat_grain(x, y, w, h, face):
    return -0.6 if (x * 5 + y * 3) % 11 == 0 else (0.4 if (x * 3 + y) % 9 == 0 else 0.0)


def pat_facet(x, y, w, h, face):
    return 0.9 if (x + y) % 3 == 0 else (-0.6 if (x * 2 + y) % 5 == 0 else 0.0)


def m(ramp, pat=None, seed=1, **kw):
    return Mat(ramp, pat, seed=seed, noise=kw.pop('noise', 0.18), **kw)


S = m(STEEL, pat_blade, 1)
SP = m(STEEL, None, 2, bevel=1.2)
D = m(DSTEEL, pat_blade, 3)
DP = m(DSTEEL, None, 4)
E = m(EDGE, None, 5, bevel=0.5)
G = m(GOLD, None, 6, bevel=1.1)
I = m(IVORY, None, 7, bevel=1.0)
W = m(WOOD, pat_grain, 8)
L = m(LEATH, pat_wrap, 9)
B = m(BLOOD, None, 10, bevel=1.0)
BN = m(BONE, None, 11)
GL = m(GEM_L, pat_facet, 12, bevel=0.5)
GD = m(GEM_D, pat_facet, 13, bevel=0.5)
GB = m(GEM_B, pat_facet, 14, bevel=0.5)
GS = m(GEM_S, pat_facet, 15, bevel=0.5)


def divine_sword():
    w = Weapon('divine_sword')
    w.box(-1, 3, -1, 2, 7, 2, L)
    w.box(-2, 0, -1.5, 4, 3, 3, G, share='pom')
    w.box(-6, 9, -1.5, 12, 2, 3, G)
    w.sym(4, 11, -1, 2, 2, 2, G)
    w.sym(5, 10, -0.5, 2, 5, 1, I)
    w.box(-1, 9, -2, 2, 2, 4, GL)
    w.box(-2, 11, -1, 4, 17, 2, S)
    w.box(-1, 11, -1.5, 2, 17, 3, SP)
    w.box(-2, 28, -1, 4, 3, 2, S)
    w.box(-1, 28, -1.5, 2, 3, 3, SP)
    w.box(-1, 31, -1, 2, 3, 2, SP)
    w.box(-0.5, 34, -0.5, 1, 2, 1, SP, share='tip')
    return w


def dark_sword():
    w = Weapon('dark_sword')
    w.box(-1, 3, -1, 2, 6, 2, L)
    w.box(-2, 0, -1.5, 4, 3, 3, G, share='pom')
    w.box(-6, 9, -1.5, 12, 2, 3, DP)
    w.sym(4, 10, -1, 2, 3, 2, E)
    w.sym(5, 12, -1, 1, 2, 2, E)
    w.box(-3, 11, -1, 6, 16, 2, D)
    w.sym(2, 11, -1.5, 1, 16, 3, E)
    for k, y in enumerate((13, 16, 19, 22)):
        w.box(3, y, -1, 1, 2, 2, D, share='nt%d' % k)
        w.box(-4, y + 1, -1, 1, 2, 2, D, share='nu%d' % k)
    w.box(-1, 11, -1.5, 2, 18, 3, DP)
    w.box(-2, 27, -1, 4, 4, 2, D)
    w.box(-1, 31, -1, 2, 3, 2, D)
    w.box(-0.5, 34, -0.5, 1, 2, 1, E, share='tip')
    return w


def shadow_dagger():
    w = Weapon('shadow_dagger')
    w.box(-1, 2, -1, 2, 7, 2, L)
    w.box(-1.5, 0, -1.5, 3, 2, 3, G, share='pom')
    w.box(-4, 9, -1.5, 8, 2, 3, DP)
    w.box(-2, 11, -1, 4, 9, 2, D)
    w.box(-1, 11, -1.5, 2, 9, 3, DP)
    w.box(-1, 20, -1, 2, 4, 2, D)
    w.box(-1, 24, -1, 2, 2, 2, E)
    w.box(2, 11, -0.5, 1, 4, 1, E)
    return w


def battle_axe():
    w = Weapon('battle_axe')
    w.box(-1, 0, -1, 2, 30, 2, W)
    w.box(-1.5, 2, -1.5, 3, 8, 3, L)
    w.box(-1.5, 0, -1.5, 3, 2, 3, G, share='cap')
    w.box(-2, 22, -2, 4, 11, 4, SP)
    w.box(-1.5, 20, -1.5, 3, 2, 3, G)
    for s in (1, -1):
        pass
    w.sym(2, 23, -1, 3, 9, 2, S)
    w.sym(5, 20, -1, 2, 15, 2, S)
    w.sym(7, 18, -1, 1, 19, 2, SP)
    w.sym(2, 24, -1.5, 1, 7, 3, G)
    w.box(-1, 33, -1, 2, 5, 2, SP)
    w.box(-1, 28, -2, 2, 2, 4, GB)
    return w


def blood_lance():
    w = Weapon('blood_lance')
    w.box(-1, 0, -1, 2, 26, 2, W)
    for y in (4, 12, 20):
        w.box(-1.5, y, -1.5, 3, 3, 3, B, share='band')
    w.box(-1, -2 + 2, -1, 2, 2, 2, BN, share='foot')
    w.box(-2, 24, -2, 4, 3, 4, G)
    w.box(-3, 27, -1, 6, 5, 2, B)
    w.box(-1, 27, -1.5, 2, 5, 3, m(BLOOD, None, 21, bevel=1.4))
    w.box(-2, 32, -1, 4, 3, 2, B)
    w.box(-1, 35, -1, 2, 3, 2, m(BLOOD, None, 22, bevel=1.4))
    w.sym(3, 26, -0.5, 2, 3, 1, B)
    w.sym(2, 24, -1, 1, 5, 2, BN)
    w.box(-1, 24.5, -2.5, 2, 2, 1, GB)
    return w


def scythe():
    w = Weapon('scythe')
    w.box(-1, 0, -1, 2, 27, 2, W)
    w.box(-1.5, 3, -1.5, 3, 6, 3, L)
    w.box(-1.5, 11, -1.5, 3, 6, 3, L)
    w.box(-1.5, 0, -1.5, 3, 2, 3, G, share='cap')
    w.box(-2, 26, -2, 4, 3, 4, G)
    w.box(-1, 28, -1, 6, 3, 2, DP)
    w.box(4, 27, -1, 5, 4, 2, D)
    w.box(8, 24, -1, 4, 5, 2, D)
    w.box(11, 20, -1, 2, 6, 2, D)
    w.box(12, 17, -1, 1, 4, 2, SP)
    w.box(-1, 28.5, -1.5, 9, 1, 3, E)
    w.box(2, 23, -2, 2, 2, 4, GS)
    return w


def dark_staff():
    w = Weapon('dark_staff')
    w.box(-1, 0, -1, 2, 28, 2, W)
    for k, (x, y) in enumerate(((1, 5), (-2, 11), (1, 17), (-2, 22))):
        w.box(x, y, -0.5, 1, 2, 1, W, share='knot%d' % k)
    w.box(-1.5, 0, -1.5, 3, 2, 3, DP, share='cap')
    w.box(-2, 27, -2, 4, 2, 4, DP)
    w.sym(3, 28, -1, 1, 7, 2, BN)
    w.sym(2, 34, -1, 1, 3, 2, BN)
    w.box(-3, 29, -2, 6, 7, 4, GD)
    w.box(-2, 36, -1, 4, 2, 2, GD, share='gtop')
    w.box(-1, 38, -1, 2, 2, 2, GD, share='gtop2')
    w.sym(5, 31, -0.5, 1, 1, 1, GD, share='mote1')
    w.box(6, 35, -0.5, 1, 1, 1, GD, share='mote2')
    w.box(-6, 33, -0.5, 1, 1, 1, GD, share='mote3')
    return w


def divine_staff():
    w = Weapon('divine_staff')
    w.box(-1, 0, -1, 2, 26, 2, I)
    w.box(-1.5, 6, -1.5, 3, 2, 3, G, share='band')
    w.box(-1.5, 16, -1.5, 3, 2, 3, G, share='band')
    w.box(-1.5, 0, -1.5, 3, 2, 3, G, share='cap')
    w.box(-3, 26, -1, 6, 2, 2, G)
    w.sym(3, 28, -1, 1, 6, 2, G)
    w.sym(2, 34, -1, 1, 1, 2, G)
    w.box(-2, 34, -1, 4, 1, 2, G)
    w.box(-2, 28, -1, 4, 1, 2, G, share='ringb')
    w.box(-2, 29, -1, 4, 5, 2, GL)
    w.box(-1, 35, -1, 2, 3, 2, G)
    w.sym(5, 30, -0.5, 4, 2, 1, I)
    w.sym(6, 32, -0.5, 3, 2, 1, I)
    w.sym(7, 34, -0.5, 2, 1, 1, I)
    return w


def saint_staff():
    w = Weapon('saint_staff')
    w.box(-1, 0, -1, 2, 28, 2, W)
    w.box(-1.5, 8, -1.5, 3, 2, 3, G, share='band')
    w.box(-1.5, 0, -1.5, 3, 2, 3, G, share='cap')
    w.box(-1.5, 22, -1.5, 3, 2, 3, G, share='band')
    w.box(-1, 28, -1, 2, 4, 2, G)
    w.box(0, 32, -1, 4, 2, 2, G)
    w.box(3, 28, -1, 2, 5, 2, G)
    w.box(2, 26, -1, 2, 2, 2, G)
    w.box(1.5, 23, -1.5, 3, 3, 3, G, share='lant')
    w.box(2.5, 24, -1.8, 1, 1, 4, GS, share='flame')
    w.sym(2, 18, -0.5, 3, 2, 1, I)
    return w


def main(write=True, only=None):
    os.makedirs(TEX, exist_ok=True)
    for fn in (divine_sword, dark_sword, shadow_dagger, battle_axe, blood_lance, scythe, dark_staff, divine_staff, saint_staff):
        n = fn.__name__
        if only and n not in only:
            continue
        wp = fn()
        used = wp.build(TEX if write else SCR, MOD if write else SCR, preview_dir=SCR)
        print(n, 'filas', used, 'de', wp.atlas[1])


if __name__ == '__main__':
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    main(write='--write' in sys.argv, only=args or None)
