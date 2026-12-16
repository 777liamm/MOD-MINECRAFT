"""Vigía de la grieta (ojo flotante) y langosta del abismo."""
import math, os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat, Part, run
from mobs.herald import pat_trim, pat_cloth, pat_skin, M

ROOT = '/home/claude/mod-minecraft'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/small'
TEX = ROOT + '/src/main/resources/assets/heavenhell/textures/entity'
JAVA = ROOT + '/src/main/java/com/heavenhell/client/model/'

FLESH = [(38, 20, 34), (70, 34, 56), (104, 52, 78), (140, 78, 100), (176, 112, 128)]
SCLERA = [(120, 104, 100), (166, 148, 138), (206, 192, 174), (232, 220, 200), (248, 240, 224)]
BONE = [(58, 50, 44), (102, 90, 76), (148, 134, 112), (192, 176, 148), (226, 212, 180)]
CHIT = [(14, 12, 12), (30, 24, 20), (52, 40, 30), (80, 62, 44), (112, 88, 62)]
AMBER = (255, 176, 70)


def veins(x, y, w, h, face):
    return -0.9 if ((x * 3 + y * 2) % 7 == 0 or (x * 2 - y * 3) % 9 == 0) else 0.0


def cut_membrane(x, y, w, h, face):
    # deja solo las nervaduras y el borde: la membrana queda casi transparente
    if face not in ('up', 'down'):
        return False
    return not (x % 3 == 0 or y % 3 == 0 or x == w - 1 or y == 0)


def cut_fin(x, y, w, h, face):
    if face not in ('up', 'down'):
        return False
    if x == 0 or y == 0:
        return False
    return (x * 5 + y * 7) % 11 < 3 and x > w // 3


MF = M(FLESH, veins, seed=21)
MS = M(SCLERA, veins, seed=22, noise=0.2)
MBN = M(BONE, None, seed=23)
MC = M(CHIT, lambda x, y, w, h, f: 0.5 if (x + y) % 5 == 0 else 0.0, seed=24)
MMEM = Mat([(52, 28, 18), (96, 52, 26), (150, 88, 38), (198, 130, 60), (232, 176, 96)], None, seed=25, cut=cut_membrane)
MFIN = Mat(FLESH, veins, seed=26, cut=cut_fin)


def deco_iris(put, size):
    w, h, d = size
    cx = w // 2
    for y in range(h):
        for x in range(w):
            dx, dy = x - (w - 1) / 2.0, y - (h - 1) / 2.0
            r = math.hypot(dx, dy)
            if r < 3.4:
                put('north', x, y, (170, 90, 30) if r > 2.2 else (230, 150, 50), (255, 176, 70) if r < 2.6 else None)
            if abs(dx) < 0.6 and abs(dy) < 2.2:
                put('north', x, y, (8, 6, 8), None)


def build_watcher():
    body = Part('body', pivot=(0, 15, 0))
    body.cube((-6, -4, -4), (12, 8, 8), MS, share='eye_a')
    body.cube((-4, -6, -4), (8, 12, 8), MS, share='eye_b')
    body.cube((-4, -4, -6), (8, 8, 12), MS, share='eye_c', deco=deco_iris)
    # párpados carnosos alrededor del iris
    lid = Part('lids', body)
    lid.cube((-5, -5, -6.6), (10, 2, 1), MF, share='lid_u')
    lid.cube((-5, 3, -6.6), (10, 2, 1), MF, share='lid_d')
    lid.cube((-5.6, -3, -6.6), (1, 6, 1), MF, share='lid_s')
    lid.cube((4.6, -3, -6.6), (1, 6, 1), MF, share='lid_s')
    crest = Part('crest', body, pivot=(0, -6, 1))
    for k, (x, hh, rx) in enumerate(((-2.5, 3, -0.2), (0, 5, -0.35), (2.5, 3, -0.2), (-1.2, 3, -0.5), (1.2, 3, -0.5))):
        sp = Part('spine_%d' % k, crest, pivot=(x, 0, k * 0.4), rot=(rx, 0, 0))
        sp.cube((-0.5, -hh, -0.5), (1, hh, 1), MBN, share='spine%d' % hh)
    for s, side in ((1, 'l'), (-1, 'r')):
        fin = Part('fin_' + side, body, pivot=(6 * s, -1, 0))
        fin.cube((0 if s > 0 else -2, -0.5, -0.5), (2, 1, 1), MBN, mirror=(s < 0), share='fin_root')
        fin.cube((1 if s > 0 else -10, -0.5, -3), (9, 1, 7), MFIN, mirror=(s < 0), share='fin_a')
        f2 = Part('fin2_' + side, fin, pivot=(9 * s, 0, 0), rot=(0, 0, 0.35 * s))
        f2.cube((0 if s > 0 else -7, -0.5, -2.5), (7, 1, 5), MFIN, mirror=(s < 0), share='fin_b')
        f2.cube((0 if s > 0 else -7, -0.5, -3), (7, 1, 1), MBN, mirror=(s < 0), share='fin_bone')
    for i, (x, z) in enumerate(((-3, -3), (3, -3), (-3, 3), (3, 3), (0, -3.5), (0, 3.5))):
        t = Part('tentacle_%d' % i, body, pivot=(x, 5, z))
        t.cube((-1.5, 0, -1.5), (3, 5, 3), MF, share='ten_a')
        t2 = Part('tentacle_%db' % i, t, pivot=(0, 5, 0), rot=(0.25, 0, 0))
        t2.cube((-1, 0, -1), (2, 5, 2), MF, share='ten_b')
        t3 = Part('tentacle_%dc' % i, t2, pivot=(0, 5, 0), rot=(0.3, 0, 0))
        t3.cube((-0.5, 0, -0.5), (1, 4, 1), MBN, share='ten_c')
    return [body]


def build_locust():
    body = Part('body', pivot=(0, 19, 0))
    body.cube((-2, -2, -2), (4, 4, 5), MC, share='thorax')
    body.cube((-2.5, -3, -2.5), (5, 1, 4), MC, share='pronotum', grow=0.0)
    a1 = Part('abd1', body, pivot=(0, 0, 3), rot=(-0.1, 0, 0))
    a1.cube((-1.5, -1.5, 0), (3, 3, 3), MC, share='abd1')
    a2 = Part('abd2', a1, pivot=(0, 0, 3), rot=(-0.15, 0, 0))
    a2.cube((-1.5, -1.5, 0), (3, 3, 3), MC, share='abd2')
    a3 = Part('abd3', a2, pivot=(0, 0, 3), rot=(-0.2, 0, 0))
    a3.cube((-1, -1, 0), (2, 2, 2), MC, share='abd3')
    a3.cube((-0.5, -0.5, 2), (1, 1, 2), MBN, share='sting')
    head = Part('head', pivot=(0, 19, -2))
    head.cube((-1.5, -1.5, -3), (3, 3, 3), MC, share='head', deco=None)
    for s in (1, -1):
        head.cube((1.5 if s > 0 else -2.5, -2, -2.5), (1, 2, 2), MBN, share='eye' + ('l' if s > 0 else 'r'),
                  deco=lambda put, size: [put(f, x, y, (255, 176, 70), (255, 176, 70)) for f in ('north', 'east', 'west') for x in range(size[0]) for y in range(size[1])])
        mand = Part('mand_%s' % ('l' if s > 0 else 'r'), head, pivot=(0.6 * s, 1, -3), rot=(0, 0.35 * -s, 0))
        mand.cube((-0.5, 0, -2), (1, 1, 2), MBN, share='mand')
        an = Part('ant_%s' % ('l' if s > 0 else 'r'), head, pivot=(0.8 * s, -1.2, -2.8), rot=(-0.6, 0.25 * s, 0))
        an.cube((-0.5, -3, -0.5), (1, 3, 1), MBN, share='ant_a')
        an2 = Part('ant2_%s' % ('l' if s > 0 else 'r'), an, pivot=(0, -3, 0), rot=(-0.5, 0, 0))
        an2.cube((-0.5, -3, -0.5), (1, 3, 1), MBN, share='ant_b')
    wings = []
    for s, side in ((1, 'l'), (-1, 'r')):
        w = Part('wing_' + side, pivot=(1.2 * s, 17.2, -1))
        w.cube((0 if s > 0 else -7, -0.5, 0), (7, 1, 4), MC, mirror=(s < 0), share='elytron')
        w2 = Part('wing_%s2' % side, w, pivot=(0, 0.4, 0.5))
        w2.cube((0 if s > 0 else -9, -0.5, -1), (9, 1, 5), MMEM, mirror=(s < 0), share='underwing')
        wings.append(w)
    legs = []
    for s, side in ((1, 'l'), (-1, 'r')):
        leg = Part('leg_' + side, pivot=(1.4 * s, 20.5, 2.5), rot=(0.7, 0, 0))
        leg.cube((-1, 0, -1), (2, 4, 2), MC, share='femur')
        tib = Part('tibia_' + side, leg, pivot=(0, 4, 0), rot=(-1.3, 0, 0))
        tib.cube((-0.5, 0, -0.5), (1, 5, 1), MBN, share='tibia')
        tib.cube((-0.5, 1.5, 0.5), (1, 1, 1), MBN, share='spur')
        tib.cube((-0.5, 3.0, 0.5), (1, 1, 1), MBN, share='spur')
        tar = Part('tarsus_' + side, tib, pivot=(0, 5, 0), rot=(0.9, 0, 0))
        tar.cube((-0.5, 0, -0.5), (1, 2, 1), MC, share='tarsus')
        legs.append(leg)
    small = []
    for i, (zz, ang) in enumerate(((-1.5, 0.5), (0.5, 0.0))):
        for s, side in ((1, 'l'), (-1, 'r')):
            lg = Part('smallleg_%s%d' % (side, i), pivot=(1.4 * s, 20.5, zz), rot=(ang, 0, 0.3 * s))
            lg.cube((-0.5, 0, -0.5), (1, 3, 1), MC, share='sl_a')
            lg2 = Part('smallleg2_%s%d' % (side, i), lg, pivot=(0, 3, 0), rot=(0, 0, -0.5 * s))
            lg2.cube((-0.5, 0, -0.5), (1, 3, 1), MBN, share='sl_b')
            small.append(lg)
    return [body, head] + wings + legs + small


def main(write=True):
    run(dict(name='rift_watcher', atlas=(64, 96), roots=build_watcher(), variants=['a'], tex={'a': 'rift_watcher'},
             tex_dir=TEX, java=JAVA + 'RiftWatcherModel.java', out_dir=SCR, focus=(0, 16, 0), write=write,
             view=dict(dist=40.0, size=(420, 420), scale=9.0)))
    run(dict(name='abyss_locust', atlas=(64, 64), roots=build_locust(), variants=['a'], tex={'a': 'abyss_locust'},
             tex_dir=TEX, java=JAVA + 'AbyssLocustModel.java', out_dir=SCR, focus=(0, 20, 0), write=write,
             view=dict(dist=22.0, size=(420, 420), scale=16.0)))


if __name__ == '__main__':
    main(write='--write' in sys.argv)
