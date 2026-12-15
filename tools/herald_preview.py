import math, sys
sys.path.insert(0, '/home/claude/mod-minecraft/tools')
from mcpreview import Bone, turnaround
R = '/home/claude/mod-minecraft/src/main/resources/assets/heavenhell/textures/entity/'
FEATHER_LEN = ((12, 11, 10), (11, 10, 8), (9, 7, 5))

def build(light):
    root = Bone('root')
    head = Bone('head', parent=root); head.box(0, 0, (-4, -8, -4), (8, 8, 8))
    halo = Bone('halo', (0, -12, 0), parent=head, visible=light)
    halo.box(64, 48, (-5, 0, -4.5), (10, 1, 1)); halo.box(64, 48, (-5, 0, 3.5), (10, 1, 1))
    halo.box(64, 52, (4, 0, -3.5), (1, 1, 7)); halo.box(64, 52, (-5, 0, -3.5), (1, 1, 7))
    horns = Bone('horns', parent=head, visible=not light)
    Bone('hl', (3, -7, 0), (-0.15, 0, -0.45), horns).box(64, 0, (0, -7, -1), (2, 7, 2))
    Bone('hr', (-3, -7, 0), (-0.15, 0, 0.45), horns).box(64, 0, (-2, -7, -1), (2, 7, 2), mirror=True)
    body = Bone('body', parent=root); body.box(0, 16, (-4, 0, -2), (8, 12, 4))
    Bone('tabard', (0, 8, 0.5), parent=body, visible=light).box(32, 16, (-3, 0, -3), (6, 14, 1))
    Bone('cape', (0, 0.5, 0), parent=body, visible=not light).box(32, 32, (-4, 0, 2.2), (8, 18, 1))
    for s in (1, -1):
        w0 = Bone('wing', (3 * s, 2.5, 2.5), (0, 0.45 * s, -s * 0.38), body)
        segs = [w0]
        segs.append(Bone('s1', (10 * s, 0, 0), (0, 0, -s * 0.16), w0))
        segs.append(Bone('s2', (10 * s, 0, 0), (0, 0, -s * 0.22), segs[1]))
        for i, sg in enumerate(segs):
            sg.box(64, 16, (0 if s > 0 else -10, -1, 0), (10, 1, 1))
            for f in range(3):
                x = 1 + f * 3 if s > 0 else -(1 + f * 3) - 2
                sg.box(64 + f * 7, 20, (x, 0, 0), (2, FEATHER_LEN[i][f], 1))
    ar = Bone('arm_r', (-4, 2, 0), (-0.4, 0, 0.06), root); ar.box(0, 32, (-3, -2, -1.5), (3, 12, 3))
    Bone('pad', parent=ar).box(64, 40, (-3.5, -3, -2.5), (5, 3, 5))
    if light:
        sp = Bone('spear', (-1.5, 9, -1.5), parent=ar); sp.box(96, 0, (-0.5, -14, -0.5), (1, 28, 1)); sp.box(104, 0, (-1, -20, -0.5), (2, 6, 1))
    else:
        bl = Bone('blade', (-1.5, 9, -1.5), parent=ar); bl.box(112, 0, (-1, -24, -0.5), (2, 22, 1)); bl.box(112, 24, (-3, -2.5, -1), (6, 1, 2)); bl.box(96, 0, (-0.5, -2, -0.5), (1, 5, 1))
    al = Bone('arm_l', (4, 2, 0), (0, 0, -0.06), root); al.box(16, 32, (0, -2, -1.5), (3, 12, 3))
    Bone('pad', parent=al).box(64, 40, (-1.5, -3, -2.5), (5, 3, 5))
    Bone('leg_r', (-1.9, 12, 0), parent=root).box(0, 48, (-2, 0, -2), (4, 12, 4))
    Bone('leg_l', (1.9, 12, 0), parent=root).box(16, 48, (-2, 0, -2), (4, 12, 4))
    return root

for name, light in (('herald_light', True), ('herald_dark', False)):
    turnaround(build(light), R + name + '.png', '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/prev_%s.png' % name,
               glow_path=R + name + '_glow.png', focus=(0, 8, 0))
print('ok')
