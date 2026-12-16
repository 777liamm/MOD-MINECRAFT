"""Abadón, el ángel de la destrucción: esquelético, con costillas a la vista, túnica hecha jirones, corona de espinas,
halo roto, cuatro alas desgarradas y una guadaña de báculo."""
import math, os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat, Part, run
from mobs.herald import pat_plate, pat_trim, pat_cloth, pat_skin, pat_leather, M

ROOT = '/home/claude/mod-minecraft'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/abaddon'

ASH = [(30, 28, 34), (58, 54, 60), (92, 86, 90), (130, 122, 122), (170, 160, 154)]
BONE = [(58, 50, 44), (102, 90, 76), (148, 134, 112), (192, 176, 148), (226, 212, 180)]
ROBE = [(20, 16, 26), (36, 28, 44), (56, 44, 66), (80, 64, 90), (106, 88, 114)]
GOLD = [(60, 44, 26), (98, 74, 40), (138, 108, 58), (176, 144, 80), (206, 178, 110)]
FEATH = [(12, 10, 16), (26, 22, 32), (46, 40, 54), (74, 66, 82), (106, 96, 116)]
STEEL = [(18, 18, 24), (36, 36, 46), (62, 62, 76), (94, 94, 110), (132, 130, 148)]
EMBER = (255, 190, 110)
PALE = (222, 232, 255)


def pat_feather(x, y, w, h, face):
    cx = (w - 1) / 2.0
    s = 0.0
    if face in ('north', 'south') and w >= 3:
        if abs(x - cx) < 0.6:
            s += 0.8
        elif (y + int(abs(x - cx) * 2)) % 3 == 0:
            s -= 0.5
        if y >= h - 3:
            s += 0.5      # puntas más claras, como ceniza
    return s


def cut_tatter(x, y, w, h, face):
    if h < 5 or y < h - 4:
        return False
    depth = h - y
    r = ((x * 7 + y * 13 + w * 3) % 11) / 11.0
    return r > 0.35 + depth * 0.2 and r > 0.55


def cut_hem(x, y, w, h, face):
    if h < 6 or y < h - 3:
        return False
    return ((x * 5 + y * 3) % 7) < (y - (h - 3)) * 2 + 1 and x % 2 == 0


MA = M(ASH, pat_skin, seed=11)
MB = M(BONE, lambda x, y, w, h, f: (0.4 if (x + y * 2) % 5 == 0 else 0.0), seed=12)
MR = M(ROBE, pat_cloth, seed=13, cut=cut_hem)
MG = M(GOLD, pat_trim, seed=14)
MF = Mat(FEATH, pat_feather, noise=0.2, seed=15, cut=cut_tatter)
MS = M(STEEL, pat_plate, seed=16)


def deco_eyes(put, size):
    for (x0, x1) in ((1, 2), (5, 6)):
        for x in range(x0, x1 + 1):
            put('north', x, 3, (8, 8, 12))
            put('north', x, 4, (8, 8, 12))
        pupil = x1 if x0 == 1 else x0
        put('north', pupil, 4, PALE, PALE)
    for x in range(2, 6):
        put('north', x, 6, (14, 12, 16))
        if x % 2 == 0:
            put('north', x, 7, (190, 176, 150))
    put('north', 3, 5, (40, 36, 40)); put('north', 4, 5, (40, 36, 40))


def deco_halo(put, size):
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        for x in range(8):
            for y in range(8):
                put(face, x, y, (150, 108, 52), (150, 108, 52))


def deco_edge(put, size):
    w, h, d = size
    for y in range(h):
        put('north', 0, y, None, (200, 150, 90))
        put('south', w - 1, y, None, (200, 150, 90))


def build():
    head = Part('head')
    head.cube((-4, -8, -4), (8, 8, 8), MA, deco=deco_eyes)
    head.cube((-3, -2, -4.2), (6, 2, 1), MB, share='jaw')
    head.cube((-4.5, -5.6, -4.4), (9, 1, 2), MB, share='brow')
    head.cube((-4.5, -3.4, -4.4), (2, 2, 1), MB, share='cheek')
    head.cube((2.5, -3.4, -4.4), (2, 2, 1), MB, share='cheek')
    head.cube((-4.5, -9, -4.5), (9, 1, 9), MG, share='crown')
    for k, (x, z, hh, tx, tz) in enumerate(((-3.5, -3.5, 4, -0.25, -0.25), (0, -4, 6, 0, -0.3), (3.5, -3.5, 4, 0.25, -0.25),
                                              (-4, 0, 5, -0.35, 0), (4, 0, 5, 0.35, 0), (-3, 3.5, 4, -0.2, 0.25),
                                              (0, 4, 6, 0, 0.3), (3, 3.5, 4, 0.2, 0.25))):
        sp = Part('thorn_%d' % k, head, pivot=(x, -9, z), rot=(tz, 0, -tx))
        sp.cube((-0.5, -hh, -0.5), (1, hh, 1), MG, share='thorn%d' % hh)
    halo = Part('halo', head, pivot=(0, -14, 0), rot=(0.12, 0, 0))
    for k in (0, 1, 2, 4, 5, 7):
        sg = Part('halo_%d' % k, halo, rot=(0, k * math.pi / 4, 0))
        sg.cube((-2.5, 0, 5.4), (5, 1, 2), Mat([(120, 86, 40), (160, 120, 60), (200, 156, 80), (230, 190, 110), (250, 220, 150)], seed=17, noise=0.1, bevel=0.3),
                share='halo_seg', deco=deco_halo)

    body = Part('body')
    body.cube((-4, 0, -2), (8, 12, 4), MA)
    ribs = Part('ribs', body)
    ribs.cube((-5, -0.5, -1.5), (10, 1, 2), MB, share='clav')
    for k in range(4):
        ribs.cube((-3.5, 1.8 + k * 1.9, -2.7 + k * 0.05), (7 - (k > 2), 1, 1), MB, share='rib%d' % (7 - (k > 2)))
    ribs.cube((-0.5, 1.5, -2.9), (1, 8, 1), MB, share='sternum')
    for k in range(5):
        ribs.cube((-0.5, 0.5 + k * 2, 2.1), (1, 1, 1), MB, share='vert')
    ribs.cube((-3, 0, 2), (6, 9, 1), MA, share='backplate')
    belt = Part('belt', body)
    belt.cube((-4.5, 10, -2.5), (9, 2, 5), MG, share='belt')
    robe = Part('robe', body, pivot=(0, 10, 0))
    robe.cube((-5, 0, -3), (10, 11, 6), MR, share='robe')
    for k, (x, z, ln, rx, rz) in enumerate(((-3, -3.6, 12, -0.1, 0.05), (0, -3.8, 14, -0.12, 0), (3, -3.6, 11, -0.1, -0.05),
                                              (-3.5, 3.4, 12, 0.12, 0), (0.5, 3.6, 14, 0.14, 0), (3.5, 3.4, 11, 0.12, 0),
                                              (-5.4, 0, 10, 0, 0.12), (5.4, 0, 10, 0, -0.12))):
        st = Part('tatter_%d' % k, robe, pivot=(x, 7, z), rot=(rx, 0, rz))
        st.cube((-1.5, 0, -0.5), (3, ln, 1), MR, share='tatter%d' % ln)

    for w, (name, px, py, small) in enumerate((('wing_l', 3, 2.5, 1.0), ('wing_r', -3, 2.5, 1.0), ('wing2_l', 3, 6, 0.7), ('wing2_r', -3, 6, 0.7))):
        s = 1.0 if px > 0 else -1.0
        wing = Part(name, body, pivot=(px, py, 2.5), rot=(0, 0.4 * s, -0.55 * s * small))
        L = 10 if small == 1.0 else 7
        wing.cube((0 if s > 0 else -L, -1, -1), (L, 2, 2), MB, mirror=(s < 0), share='wspar%d' % L)
        lens = [11, 14, 17, 15, 11] if small == 1.0 else [8, 10, 12, 10, 7]
        tg = [0.1, -0.05, -0.2, -0.35, -0.5]
        for f in range(5):
            x = L * (0.12 + f * 0.19)
            rel = tg[f] + 0.55 * small
            fp = Part('feather_%d' % f, wing, pivot=(x * s, 1, 0), rot=(0, 0, s * rel))
            fp.cube((-1.5, 0, -0.5), (3, lens[f], 1), MF, share='wf%d_%d' % (int(small * 10), f))
        for f in range(4):
            x = L * (0.2 + f * 0.2)
            rel = tg[f] + 0.55 * small
            cp = Part('cov_%d' % f, wing, pivot=(x * s, 1, 1.0), rot=(0, 0, s * rel))
            cp.cube((-1.5, 0, -0.5), (3, 6 if small == 1.0 else 4, 1), MF, share='wc%d' % int(small * 10))
        if small == 1.0:
            b2 = Part(name + '_tip', wing, pivot=(L * s, 0, 0), rot=(0, 0, 0.5 * s))
            b2.cube((-1.5, -1.5, -1.5), (3, 3, 3), MG, share='wjoint')
            b2.cube((0 if s > 0 else -6, -1, -1), (6, 2, 2), MB, mirror=(s < 0), share='wspar6')
            for f, (ln, ang) in enumerate(((17, -0.55), (19, -0.7), (15, -0.85))):
                fp = Part('%s_pf%d' % (name, f), b2, pivot=((1.5 + f * 2) * s, 1, 0), rot=(0, 0, s * ang))
                fp.cube((-1.5, 0, -0.5), (3, ln, 1), MF, share='wp%d' % f)

    arms = []
    for s, side in ((-1, 'r'), (1, 'l')):
        arm = Part('arm_' + side, pivot=(5 * s, 2, 0))
        arm.cube((-1.5, -2, -1.5), (3, 7, 3), MA, share='arm_up')
        ps = Part('pauld_' + side, arm, pivot=(0.5 * s, -2, 0), rot=(0, 0, 0.35 * s))
        ps.cube((-3, -1, -3), (6, 2, 6), MS, share='pauld')
        for k in range(2):
            sp = Part('pspike_%s%d' % (side, k), ps, pivot=((-1.5 + k * 3), -1, 0), rot=(0, 0, 0))
            sp.cube((-0.5, -3, -0.5), (1, 3, 1), MB, share='pspike')
        el = Part('forearm_' + side, arm, pivot=(0, 5, 0))
        el.cube((-1.5, 0, -1.5), (3, 6, 3), MA, share='arm_lo')
        el.cube((-2, 0.5, -2), (4, 3, 4), MS, share='bracer')
        es = Part('espike_' + side, el, pivot=(0, 0, 1.5), rot=(0.6, 0, 0))
        es.cube((-0.5, 0, 0), (1, 1, 3), MB, share='espike')
        hand = Part('hand_' + side, el, pivot=(0, 6, 0))
        hand.cube((-1.5, 0, -1.5), (3, 2, 3), MA, share='palm')
        for k in range(3):
            fg = Part('finger_%s%d' % (side, k), hand, pivot=(-1 + k, 2, -1.2), rot=(-0.35, 0, 0))
            fg.cube((-0.5, 0, -0.5), (1, 3, 1), MB, share='finger')
        arms.append((side, hand, arm))
    hand_r = arms[0][1]
    staff = Part('staff', hand_r, pivot=(0, 1, 0))
    staff.cube((-0.5, -26, -0.5), (1, 36, 1), MS, share='pole')
    staff.cube((-1, -27, -1), (2, 2, 2), MG, share='cap')
    staff.cube((-1, -9, -1), (2, 1, 2), MG, share='ring')
    prev, rot_chain = staff, ((0.0, -27, 0), (0.55, -0, -6), (0.55, 0, -5), (0.6, 0, -4))
    sc = Part('scythe', staff, pivot=(0, -27, 0))
    sc.cube((-0.5, -1.5, -6), (1, 3, 6), MS, share='sc1', deco=deco_edge)
    s2 = Part('scythe2', sc, pivot=(0, 0, -6), rot=(0.55, 0, 0))
    s2.cube((-0.5, -1.25, -5), (1, 3, 5), MS, share='sc2', deco=deco_edge)
    s3 = Part('scythe3', s2, pivot=(0, 0, -5), rot=(0.6, 0, 0))
    s3.cube((-0.5, -1.0, -4), (1, 2, 4), MS, share='sc3', deco=deco_edge)
    s4 = Part('scythe4', s3, pivot=(0, 0, -4), rot=(0.7, 0, 0))
    s4.cube((-0.5, -0.5, -3), (1, 1, 3), MS, share='sc4')

    legs = []
    for s, side in ((-1, 'r'), (1, 'l')):
        leg = Part('leg_' + side, pivot=(1.9 * s, 12, 0))
        leg.cube((-1.5, 0, -1.5), (3, 6, 3), MA, share='thigh')
        leg.cube((-2, 0.5, -2), (4, 3, 4), MR, share='thighwrap')
        sh = Part('shin_' + side, leg, pivot=(0, 6, 0))
        sh.cube((-1.5, 0, -1.5), (3, 4, 3), MA, share='shin')
        sh.cube((-2, 0.5, -2), (4, 2, 4), MB, share='kneeband')
        ft = Part('foot_' + side, sh, pivot=(0, 4, 0))
        ft.cube((-2, 0, -2.5), (4, 2, 5), MA, share='foot')
        for k in range(3):
            ft.cube((-1.5 + k * 1.5, 0.5, -4.5), (1, 1, 2), MB, share='claw%d' % k) if False else None
            tp = Part('toe_%s%d' % (side, k), ft, pivot=(-1.5 + k * 1.5, 0, -2.5))
            tp.cube((-0.5, 0, -2), (1, 2, 2), MB, share='toe')
        legs.append(leg)
    return [head, body, arms[0][2], arms[1][2], legs[0], legs[1]]


def main(write=True):
    roots = build()
    run(dict(name='abaddon', atlas=(128, 128), roots=roots, variants=['a'], tex={'a': 'abaddon'},
             tex_dir=ROOT + '/src/main/resources/assets/heavenhell/textures/entity',
             java=ROOT + '/src/main/java/com/heavenhell/client/model/AbaddonModel.java', out_dir=SCR,
             focus=(0, 10, 2), write=write, view=dict(dist=110.0, size=(420, 640))))


if __name__ == '__main__':
    main(write='--write' in sys.argv)
