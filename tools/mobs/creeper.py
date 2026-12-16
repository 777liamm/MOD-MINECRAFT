"""Reptador de piedra: cangrejo de roca con placas, grietas incandescentes, pinzas y seis patas."""
import math, os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat, Part, run
from mobs.herald import M

ROOT = '/home/claude/mod-minecraft'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/creeper'
STONE = [(40, 40, 46), (72, 70, 74), (106, 102, 100), (142, 136, 128), (178, 170, 158)]
DARK = [(26, 26, 32), (48, 46, 52), (74, 72, 76), (102, 98, 98), (132, 126, 120)]
EMBER = (255, 150, 60)


def strata(x, y, w, h, face):
    s = 0.0
    if (y * 2 + (x // 3)) % 5 == 0:
        s -= 0.7
    if (x * 7 + y * 3) % 13 == 0:
        s -= 1.0   # grietitas oscuras
    if (x * 5 + y * 11) % 17 == 0:
        s += 0.6
    return s


MS = M(STONE, strata, seed=31, noise=0.35)
MD = M(DARK, strata, seed=32, noise=0.3)


def deco_cracks(put, size):
    w, h, d = size
    # grieta quebrada en la cara de arriba, incandescente
    for y in range(d):
        x = 1 + int(2 + 2 * math.sin(y * 1.1)) + (y // 3)
        put('up', x % w, y, (210, 110, 40), EMBER)
        if y % 3 == 0:
            put('up', (x + 1) % w, y, (170, 80, 30), EMBER)
    for yy in range(0, h, 2):
        put('north', 1 + (yy % 3), yy, (210, 110, 40), EMBER)


def deco_eyes(put, size):
    for x in (1, 4):
        put('north', x, 1, (255, 190, 90), EMBER)
        put('north', x, 2, (200, 110, 40), EMBER)


def deco_seam(put, size):
    for f in ('north', 'south', 'east', 'west', 'up', 'down'):
        w, h = (size[0], size[1])
        for x in range(2 * (size[0] + size[2])):
            for y in range(size[1] + size[2]):
                put(f, x, y, (230, 130, 50), EMBER)


def build():
    body = Part('body', pivot=(0, 20, 0))
    body.cube((-5, -5, -6), (10, 5, 12), MS, deco=deco_cracks)
    p1 = Part('plate_a', body, pivot=(0, -5, -2.5), rot=(0.04, 0, 0.05))
    p1.cube((-4, -2, -3), (8, 2, 6), MS, share='plate_a', deco=deco_cracks)
    p2 = Part('plate_b', body, pivot=(0, -5, 3), rot=(-0.05, 0.1, -0.06))
    p2.cube((-3.5, -2.5, -3), (7, 2, 6), MD, share='plate_b')
    for s, side in ((1, 'l'), (-1, 'r')):
        sl = Part('slab_' + side, body, pivot=(5.3 * s, -2.5, 0), rot=(0, 0, 0.12 * s))
        sl.cube((-0.5, -2, -4), (1, 4, 8), MD, share='slab')
    seam = Part('seam', body, pivot=(0, -4.6, 0))
    seam.cube((-3, 0, -3.8), (6, 1, 1), Mat([(150, 70, 30), (200, 100, 40), (240, 140, 60), (255, 180, 90), (255, 214, 140)], seed=33, noise=0.1), share='seam', deco=deco_seam)
    for i in range(3):
        sp = Part('spike_%d' % i, body, pivot=(0, -7, -3.5 + i * 3.5), rot=(0, 0, (i - 1) * 0.18))
        sp.cube((-1, -4, -1), (2, 4, 2), MD, share='spk_a')
        sp2 = Part('spike_%db' % i, sp, pivot=(0, -4, 0), rot=(0, 0, (i - 1) * 0.25))
        sp2.cube((-0.5, -3, -0.5), (1, 3, 1), MS, share='spk_b')
    head = Part('head', body, pivot=(0, -1.5, -6))
    head.cube((-3, -3, -4), (6, 4, 4), MS, deco=deco_eyes, share='head')
    head.cube((-4, -4, -4.6), (8, 1, 2), MD, share='brow')
    for s, side in ((1, 'l'), (-1, 'r')):
        md = Part('mand_' + side, head, pivot=(1.3 * s, 0.5, -4), rot=(0, -0.3 * s, 0))
        md.cube((-0.5, 0, -2), (1, 2, 2), MD, share='mand')
        # pinzas
        arm = Part('claw_' + side, body, pivot=(5 * s, -2, -5), rot=(0, -0.5 * s, 0))
        arm.cube((-1, -1, -4), (2, 2, 4), MS, share='arm_a')
        fo = Part('claw2_' + side, arm, pivot=(0, 0, -4), rot=(0, 0.6 * s, 0))
        fo.cube((-1.5, -1.5, -3), (3, 3, 3), MD, share='claw_pal')
        up = Part('claw_up_' + side, fo, pivot=(0, 0, -3), rot=(0, -0.25 * s, 0))
        up.cube((-0.5, -1.5, -3), (1, 1, 3), MS, share='pinch')
        lo = Part('claw_lo_' + side, fo, pivot=(0, 0, -3), rot=(0, 0.35 * s, 0))
        lo.cube((-0.5, 0.5, -3), (1, 1, 3), MS, share='pinch')
    legs = []
    i = 0
    for z in (-3.5, 0.0, 3.5):
        for s in (-1, 1):
            leg = Part('leg_%d' % i, pivot=(5 * s, 20, z), rot=(0, 0, 0.45 * s))
            leg.cube((-1, 0, -1), (2, 4, 2), MD, share='leg_up')
            sh = Part('shin_%d' % i, leg, pivot=(0, 4, 0), rot=(0, 0, -0.9 * s))
            sh.cube((-0.5, 0, -0.5), (1, 4, 1), MS, share='leg_lo')
            legs.append(leg)
            i += 1
    return [body] + legs


def main(write=True):
    run(dict(name='stone_creeper', atlas=(64, 64), roots=build(), variants=['a'], tex={'a': 'stone_creeper'},
             tex_dir=ROOT + '/src/main/resources/assets/heavenhell/textures/entity',
             java=ROOT + '/src/main/java/com/heavenhell/client/model/StoneCreeperModel.java', out_dir=SCR,
             focus=(0, 18, 0), write=write, view=dict(dist=40.0, size=(420, 420), scale=11.0)))


if __name__ == '__main__':
    main(write='--write' in sys.argv)
