"""Heraldo (Aurora / Ocaso): armadura por capas, alas arqueadas de tres tramos, halo octogonal o cuernos curvos."""
import math, os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat, Part, run

ROOT = '/home/claude/mod-minecraft'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/herald'

# ------------------------------------------------------------------ paletas (apagadas, sin neones)
IVORY = [(58, 62, 82), (104, 108, 128), (152, 154, 166), (200, 196, 188), (236, 228, 210)]
GOLD = [(78, 58, 34), (124, 94, 50), (170, 136, 74), (210, 178, 108), (238, 214, 148)]
CLOTH_L = [(52, 60, 88), (78, 90, 122), (108, 122, 156), (144, 158, 188), (184, 194, 216)]
LEATHER_L = [(46, 34, 30), (74, 54, 44), (104, 78, 60), (136, 106, 80), (168, 138, 104)]
FEATH_L = [(120, 124, 146), (170, 172, 186), (210, 208, 206), (238, 232, 220), (252, 248, 236)]
SKIN_L = [(70, 66, 80), (110, 104, 116), (150, 140, 148), (188, 176, 176), (222, 210, 202)]

IRON = [(12, 12, 18), (26, 26, 36), (44, 44, 58), (70, 68, 84), (102, 98, 116)]
COPPER = [(44, 20, 18), (78, 32, 26), (120, 50, 38), (160, 74, 52), (200, 108, 74)]
CLOTH_D = [(24, 10, 14), (46, 16, 22), (72, 24, 30), (98, 34, 40), (126, 48, 54)]
LEATHER_D = [(20, 14, 14), (36, 26, 24), (54, 40, 36), (74, 56, 50), (96, 74, 66)]
FEATH_D = [(10, 10, 14), (22, 22, 30), (38, 38, 50), (60, 58, 72), (88, 84, 100)]
SKIN_D = [(14, 12, 16), (30, 26, 32), (50, 44, 52), (74, 66, 72), (100, 90, 96)]

GLOW_L = (255, 232, 176)
GLOW_D = (255, 96, 44)


# ------------------------------------------------------------------ patrones
def pat_plate(x, y, w, h, face):
    s = 0.0
    if w >= 6 and h >= 6:
        if (x == 1 or x == w - 2) and 1 <= y <= h - 2 or (y == 1 or y == h - 2) and 1 <= x <= w - 2:
            s -= 0.8
        if (x, y) in ((2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)):
            s += 1.3
    return s


def pat_trim(x, y, w, h, face):
    return 0.45 if (x + y) % 4 == 0 else (-0.35 if (x + y) % 4 == 2 else 0.0)


def pat_cloth(x, y, w, h, face):
    return ((x + y) % 2) * 0.25 + math.sin(x * 1.25) * 0.45 - (0.5 if y > h - 2 else 0)


def pat_leather(x, y, w, h, face):
    return 0.6 if (y == 1 and x % 2 == 0) or (y == h - 2 and x % 2 == 0) else 0.0


def pat_feather(x, y, w, h, face):
    cx = (w - 1) / 2.0
    s = 0.0
    if face in ('north', 'south') and w >= 3:
        if abs(x - cx) < 0.6:
            s += 0.9
        elif (y + int(abs(x - cx) * 2)) % 3 == 0:
            s -= 0.55
        if y >= h - 2:
            s -= 0.6
        if y == 0:
            s += 0.4
    return s


def pat_skin(x, y, w, h, face):
    return 0.35 if (x * 3 + y * 5) % 7 == 0 else 0.0


def M(ramp, pat=None, **kw):
    return Mat(ramp, pat, **kw)


PLATE = {'light': M(IVORY, pat_plate, seed=3), 'dark': M(IRON, pat_plate, seed=3)}
TRIM = {'light': M(GOLD, pat_trim, seed=4), 'dark': M(COPPER, pat_trim, seed=4)}
CLOTH = {'light': M(CLOTH_L, pat_cloth, seed=5), 'dark': M(CLOTH_D, pat_cloth, seed=5)}
LEATH = {'light': M(LEATHER_L, pat_leather, seed=6), 'dark': M(LEATHER_D, pat_leather, seed=6)}
FEATH = {'light': M(FEATH_L, pat_feather, seed=7, noise=0.18), 'dark': M(FEATH_D, pat_feather, seed=7, noise=0.18)}
UNDER = {'light': M(SKIN_L, pat_skin, seed=8), 'dark': M(SKIN_D, pat_skin, seed=8)}
GL = {'light': GLOW_L, 'dark': GLOW_D}


def glowfill(put_face_variant_color):
    pass


def deco_visor(variant):
    def f(put, size):
        g = GL[variant]
        # franja de la visera con un destello a cada lado de la nariz, y la barra nasal
        for x in (1, 2, 5, 6):
            put('north', x, 4, g, g)
        for x in (2, 5):
            put('north', x, 5, tuple(int(c * 0.6) for c in g), g)
        for y in range(3, 8):
            put('north', 3, y, (30, 30, 40) if variant == 'dark' else (150, 150, 162))
            put('north', 4, y, (24, 24, 32) if variant == 'dark' else (130, 130, 144))
    return f


def deco_gem(variant):
    def f(put, size):
        g = GL[variant]
        put('north', size[0] // 2, size[1] // 2, g, g)
    return f


def deco_tabard(variant):
    def f(put, size):
        w, h, d = size
        g = GL[variant]
        gold = GOLD[3] if variant == 'light' else COPPER[3]
        for y in range(h):
            put('north', 0, y, gold)
            put('north', w - 1, y, gold)
        cx = w // 2
        for dy, ww in ((2, 0), (3, 1), (4, 2), (3 + 2, 1), (6, 0)):
            pass
        for k, y in enumerate((3, 4, 5, 6, 7)):
            span = [0, 1, 2, 1, 0][k]
            for x in range(cx - span, cx + span + 1):
                put('north', x, y, gold, g if k == 2 and x == cx else None)
    return f


def deco_blade(variant):
    def f(put, size):
        w, h, d = size
        g = GL[variant]
        cx = w // 2
        for y in range(2, h - 3):
            put('north', cx, y, None, tuple(int(c * 0.55) for c in g))
            put('south', cx, y, None, tuple(int(c * 0.55) for c in g))
    return f


def deco_halo(variant):
    def f(put, size):
        g = GL[variant]
        for face in ('north', 'south', 'east', 'west', 'up', 'down'):
            for x in range(8):
                for y in range(8):
                    put(face, x, y, g, g)
    return f


def only(*a):
    return a if len(a) > 1 else a[0]


# ------------------------------------------------------------------ construccion
def build():
    head = Part('head')
    head.cube((-4, -8, -4), (8, 8, 8), PLATE, deco={'light': deco_visor('light'), 'dark': deco_visor('dark')})
    head.cube((-4.5, -5.5, -4.5), (9, 1, 9), TRIM, share='helm_band')
    head.cube((-3, -9, -2.5), (6, 1, 5), TRIM, share='helm_top')
    # Aurora: penacho caido y alitas laterales; Ocaso: cresta de astillas
    plume = Part('plume', head, pivot=(0, -8, 1), rot=(0.55, 0, 0), only='light')
    plume.cube((-1, -1, 0), (2, 2, 6), CLOTH, share='plume_a')
    plume2 = Part('plume2', plume, pivot=(0, 0, 6), rot=(0.55, 0, 0), only='light')
    plume2.cube((-1, -1, 0), (2, 2, 5), CLOTH, share='plume_b')
    for s, side in ((1, 'l'), (-1, 'r')):
        hw = Part('helmwing_' + side, head, pivot=(4 * s, -5, 0), rot=(0, 0.25 * s, -0.35 * s), only='light')
        for k, (ln, yy) in enumerate(((5, -1), (4, 1), (3, 3))):
            f = Part('hwf_%s%d' % (side, k), hw, pivot=(0, yy, 0), rot=(0, 0, s * (-0.15 - 0.2 * k)))
            f.cube((0 if s > 0 else -ln, 0, -0.5), (ln, 1, 1), FEATH, mirror=(s < 0), share='hwf%d' % k)
    # halo octogonal
    halo = Part('halo', head, pivot=(0, -13, 0), only='light')
    for k in range(8):
        seg = Part('halo_%d' % k, halo, pivot=(0, 0, 0), rot=(0, k * math.pi / 4, 0))
        seg.cube((-2.5, 0, 5.6), (5, 1, 1), {'light': M([(200, 170, 100), (230, 200, 130), (250, 226, 160), (255, 240, 190), (255, 250, 220)], seed=9, noise=0.1, bevel=0.3)},
                 share='halo_seg', deco={'light': deco_halo('light')})
    # cuernos curvos de tres tramos
    for s, side in ((1, 'l'), (-1, 'r')):
        hn = Part('horn_%s' % side, head, pivot=(3.5 * s, -6.5, 0), rot=(0, 0, 0.75 * s), only='dark')
        hn.cube((-1.5, -4, -1.5), (3, 4, 3), TRIM, share='horn_a', mirror=(s < 0))
        h2 = Part('horn2_%s' % side, hn, pivot=(0, -4, 0), rot=(-0.15, 0, -0.75 * s), only='dark')
        h2.cube((-1, -4, -1), (2, 4, 2), TRIM, share='horn_b', mirror=(s < 0))
        h3 = Part('horn3_%s' % side, h2, pivot=(0, -4, 0), rot=(-0.3, 0, -0.65 * s), only='dark')
        h3.cube((-0.5, -4, -0.5), (1, 4, 1), TRIM, share='horn_c', mirror=(s < 0))
    for k, (hh, zz, tilt) in enumerate(((2, -2, 0.2), (3, 0, 0.3), (2, 2, 0.45))):
        sp = Part('shard_%d' % k, head, pivot=(0, -9, zz), rot=(tilt, 0, 0), only='dark')
        sp.cube((-0.5, -hh, -1), (1, hh, 2), TRIM, share='shard_%d' % k)

    body = Part('body')
    body.cube((-4, 0, -2), (8, 12, 4), CLOTH)
    chest = Part('chest', body)
    chest.cube((-4.5, 0.2, -3), (9, 6, 1), PLATE, share='chest_f')
    chest.cube((-1, 0.6, -3.6), (2, 5, 1), TRIM, share='chest_r')
    chest.cube((-4, 6.2, -2.8), (8, 2, 1), PLATE, share='lame1')
    chest.cube((-4, 7.6, -2.7), (8, 2, 1), PLATE, share='lame2')
    chest.cube((-4, 9.0, -2.6), (8, 2, 1), PLATE, share='lame3')
    chest.cube((-4.5, 0.2, 2), (9, 8, 1), PLATE, share='chest_b')
    chest.cube((-5, -1, -3.5), (10, 2, 7), PLATE, share='collar')
    belt = Part('belt', body)
    belt.cube((-4.5, 10, -2.5), (9, 2, 5), LEATH, share='belt')
    belt.cube((-1.5, 9.6, -3.2), (3, 2, 1), TRIM, share='buckle', deco={'light': deco_gem('light'), 'dark': deco_gem('dark')})
    for s, side in ((1, 'l'), (-1, 'r')):
        ts = Part('tasset_' + side, body, pivot=(4.2 * s, 11.2, 0), rot=(0, 0, -0.14 * s))
        ts.cube((-0.5, 0, -2.5), (1, 5, 5), PLATE, share='tasset_s')
    tf = Part('tasset_f', body, pivot=(0, 11.4, -2.4), rot=(0.1, 0, 0))
    tf.cube((-3, 0, -0.5), (6, 5, 1), PLATE, share='tasset_f')
    tab = Part('tabard', body, pivot=(0, 11.5, -2.9), rot=(0.05, 0, 0), only='light')
    tab.cube((-2, 0, -0.5), (5, 10, 1), CLOTH, share='tabard', deco={'light': deco_tabard('light')})
    c1 = Part('cape1', body, pivot=(0, 0.5, 2.8), rot=(0.1, 0, 0), only='dark')
    c1.cube((-4.5, 0, 0), (9, 7, 1), CLOTH, share='cape1')
    c2 = Part('cape2', c1, pivot=(0, 7, 0), rot=(0.1, 0, 0), only='dark')
    c2.cube((-4, 0, 0), (8, 6, 1), CLOTH, share='cape2')
    c3 = Part('cape3', c2, pivot=(0, 6, 0), rot=(0.1, 0, 0), only='dark')
    c3.cube((-4, 0, 0), (3, 5, 1), CLOTH, share='cape3a')
    c3.cube((-1, 0, 0), (2, 7, 1), CLOTH, share='cape3b')
    c3.cube((1, 0, 0), (3, 4, 1), CLOTH, share='cape3c')

    # alas
    for s, side in ((1, 'l'), (-1, 'r')):
        w0 = Part('wing_' + side, body, pivot=(3 * s, 1.5, 2.5), rot=(0, 0.45 * s, -0.9 * s))
        w0.cube((0 if s > 0 else -7, -1, -1), (7, 2, 2), TRIM, mirror=(s < 0), share='spar0')
        for k, (ln, x, ang) in enumerate(((9, 1.5, 0.95), (11, 3.5, 0.8), (12, 5.5, 0.62))):
            f = Part('fa_%s%d' % (side, k), w0, pivot=(x * s, 1, 0), rot=(0, 0, s * ang))
            f.cube((-1.5, 0, -0.5), (3, ln, 1), FEATH, share='fa%d' % k)
        for k, (ln, x, ang) in enumerate(((5, 2.5, 0.95), (6, 4.5, 0.75))):
            f = Part('fb_%s%d' % (side, k), w0, pivot=(x * s, 1, 1.0), rot=(0, 0, s * ang))
            f.cube((-1.5, 0, -0.5), (3, ln, 1), FEATH, share='fb%d' % k)
        w1 = Part('wing_%s1' % side, w0, pivot=(7 * s, 0, 0), rot=(0, 0, 0.55 * s))
        w1.cube((-1.5, -1.5, -1.5), (3, 3, 3), TRIM, share='wrist')
        w1.cube((0 if s > 0 else -7, -1, -1), (7, 2, 2), TRIM, mirror=(s < 0), share='spar1')
        for k, (ln, x, ang) in enumerate(((12, 1.5, -0.15), (14, 3.5, -0.3), (15, 5.5, -0.45), (13, 7, -0.6))):
            f = Part('fc_%s%d' % (side, k), w1, pivot=(x * s, 1, 0), rot=(0, 0, s * ang))
            f.cube((-1.5, 0, -0.5), (3, ln, 1), FEATH, share='fc%d' % k)
        for k, (ln, x, ang) in enumerate(((6, 2.5, -0.1), (7, 4.5, -0.3), (6, 6.5, -0.5))):
            f = Part('fd_%s%d' % (side, k), w1, pivot=(x * s, 1, 1.0), rot=(0, 0, s * ang))
            f.cube((-1.5, 0, -0.5), (3, ln, 1), FEATH, share='fd%d' % k)
        w2 = Part('wing_%s2' % side, w1, pivot=(7 * s, 0, 0), rot=(0, 0, 0.5 * s))
        w2.cube((0 if s > 0 else -5, -1, -1), (5, 2, 2), TRIM, mirror=(s < 0), share='spar2')
        for k, (ln, x, ang) in enumerate(((16, 1, -0.7), (18, 2.5, -0.85), (17, 4, -1.0), (14, 5.5, -1.15))):
            f = Part('fe_%s%d' % (side, k), w2, pivot=(x * s, 1, 0), rot=(0, 0, s * ang))
            f.cube((-1.5, 0, -0.5), (3, ln, 1), FEATH, share='fe%d' % k)
        for k, (ln, x, ang) in enumerate(((7, 1.5, -0.6), (8, 3.5, -0.85))):
            f = Part('ff_%s%d' % (side, k), w2, pivot=(x * s, 1, 1.0), rot=(0, 0, s * ang))
            f.cube((-1.5, 0, -0.5), (3, ln, 1), FEATH, share='ff%d' % k)

    # brazos
    arms = []
    for s, side in ((-1, 'r'), (1, 'l')):
        arm = Part('arm_' + side, pivot=(5 * s, 2, 0))
        arm.cube((-2, -2, -2), (4, 6, 4), CLOTH, share='arm_up')
        for k, (w_, yy, ang) in enumerate(((5, -3.4, 0.0), (6, -2.1, 0.0), (7, -0.8, 0.0))):
            pl = Part('pauld_%s%d' % (side, k), arm, pivot=(0.5 * s, -2, 0), rot=(0, 0, 0.32 * s))
            pl.cube((-w_ / 2.0 - (0.5 if w_ % 2 else 0) + (0.5 if w_ % 2 else 0), yy + 1.5, -(w_ + 1) / 2.0), (w_, 1 + (k == 2), w_ + 1), PLATE, share='pauld%d' % k)
        el = Part('forearm_' + side, arm, pivot=(0, 4, 0))
        el.cube((-2, 0, -2), (4, 5, 4), CLOTH, share='arm_lo')
        el.cube((-2.5, -1.5, -2.5), (5, 3, 5), TRIM, share='elbow')
        el.cube((-2.5, 1.5, -2.5), (5, 4, 5), PLATE, share='bracer')
        hand = Part('hand_' + side, el, pivot=(0, 5, 0))
        hand.cube((-1.5, 0, -1.5), (3, 3, 3), UNDER, share='hand')
        arms.append((side, s, hand, arm))
    hand_r = [a for a in arms if a[0] == 'r'][0][2]
    # lanza de Aurora
    sp = Part('spear', hand_r, pivot=(0, 1.5, 0), rot=(0, 0, 0), only='light')
    sp.cube((-0.5, -22, -0.5), (1, 30, 1), TRIM, share='pole')
    sp.cube((-1, -23, -1), (2, 1, 2), TRIM, share='ferrule')
    sp.cube((-1.5, -30, -0.5), (3, 7, 1), PLATE, share='sp_blade', deco={'light': deco_blade('light')})
    sp.cube((-0.5, -33, -0.5), (1, 3, 1), PLATE, share='sp_tip')
    sp.cube((-3.5, -24, -0.5), (7, 1, 1), TRIM, share='sp_guard')
    # hoja de Ocaso
    bl = Part('blade', hand_r, pivot=(0, 1.5, 0), rot=(0, 0, 0), only='dark')
    bl.cube((-1.5, -26, -0.5), (3, 22, 1), PLATE, share='bl_blade', deco={'dark': deco_blade('dark')})
    bl.cube((-1, -29, -0.5), (2, 3, 1), PLATE, share='bl_tip')
    bl.cube((-4.5, -4, -1), (9, 1, 2), TRIM, share='bl_guard')
    bl.cube((-0.5, -3, -0.5), (1, 7, 1), LEATH, share='bl_grip')
    bl.cube((-1, 4, -1), (2, 2, 2), TRIM, share='bl_pommel')

    legs = []
    for s, side in ((-1, 'r'), (1, 'l')):
        leg = Part('leg_' + side, pivot=(1.9 * s, 12, 0))
        leg.cube((-2, 0, -2), (4, 6, 4), CLOTH, share='thigh')
        leg.cube((-2.5, 0.5, -2.5), (5, 4, 5), PLATE, share='cuisse')
        sh = Part('shin_' + side, leg, pivot=(0, 6, 0))
        sh.cube((-2.5, -1.5, -3), (5, 3, 2), TRIM, share='kneecap')
        sh.cube((-2, 0, -2), (4, 4, 4), CLOTH, share='shin')
        sh.cube((-2.5, 0.5, -2.5), (5, 3, 5), PLATE, share='greave')
        bt = Part('boot_' + side, sh, pivot=(0, 4, 0))
        bt.cube((-2.5, 0, -3.5), (5, 2, 6), LEATH, share='boot')
        legs.append(leg)
    return [head, body, arms[0][3], arms[1][3], legs[0], legs[1]]


def main(write=True):
    roots = build()
    java = ROOT + '/src/main/java/com/heavenhell/client/model/HeraldModel.java'
    run(dict(name='herald', atlas=(128, 128), roots=roots, variants=['light', 'dark'],
             tex={'light': 'herald_light', 'dark': 'herald_dark'},
             tex_dir=ROOT + '/src/main/resources/assets/heavenhell/textures/entity',
             java=java, out_dir=SCR, focus=(0, 8, 2), write=write, view=dict(dist=88.0)))


if __name__ == '__main__':
    main(write='--write' in sys.argv)
