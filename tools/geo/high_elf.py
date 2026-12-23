"""Alto elfo: espadachin y tirador. Uso: python3 tools/geo/high_elf.py <carpeta de vistas previas>"""
import os
import sys

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402

ARMOR = Mat([(120, 116, 128), (172, 168, 176), (214, 210, 212), (238, 234, 228), (255, 252, 244)], seed=3, noise=0.25)
GOLD = Mat([(112, 76, 30), (160, 116, 40), (208, 160, 56), (238, 198, 88), (255, 232, 150)], seed=5, noise=0.4)
SKY = Mat([(36, 70, 112), (52, 100, 148), (78, 136, 184), (116, 176, 214), (170, 214, 238)], seed=7, noise=0.35)
SKIN = Mat([(178, 140, 122), (206, 170, 148), (230, 198, 172), (244, 218, 192), (252, 234, 212)], seed=9, noise=0.15, bevel=0.4)
HAIR = Mat([(150, 132, 92), (190, 172, 122), (220, 204, 152), (242, 228, 180), (255, 246, 214)], seed=11, noise=0.7,
           pat=lambda x, y, w, h, f: -0.8 if x % 3 == 0 else 0)
BLADE = Mat([(96, 130, 170), (140, 180, 214), (184, 220, 240), (220, 244, 252), (255, 255, 255)], seed=13, noise=0.2)
BOOT = Mat([(60, 46, 40), (88, 68, 52), (116, 92, 66), (146, 118, 84), (180, 150, 110)], seed=15)
LIGHT = Mat([(180, 160, 90), (230, 210, 130), (255, 238, 170), (255, 248, 210), (255, 255, 240)], seed=17, noise=0.1, bevel=0.2)


# Elfos oscuros: mismo esqueleto, otra paleta (acero negro, plata sombria, carmesi, piel ceniza, pelo blanco).
DROW = dict(
    ARMOR=Mat([(14, 12, 20), (26, 22, 34), (40, 34, 50), (60, 52, 72), (90, 80, 104)], seed=23, noise=0.3),
    GOLD=Mat([(64, 62, 76), (96, 94, 110), (134, 132, 150), (176, 174, 192), (216, 214, 230)], seed=25, noise=0.3),
    SKY=Mat([(48, 6, 16), (78, 10, 24), (112, 18, 34), (148, 30, 46), (190, 52, 62)], seed=27, noise=0.35),
    SKIN=Mat([(58, 50, 72), (76, 66, 92), (96, 84, 112), (116, 102, 132), (138, 122, 152)], seed=29, noise=0.15, bevel=0.4),
    HAIR=Mat([(140, 140, 160), (176, 176, 194), (206, 206, 222), (232, 232, 244), (255, 255, 255)], seed=31, noise=0.7,
             pat=lambda x, y, w, h, f: -0.8 if x % 3 == 0 else 0),
    BLADE=Mat([(90, 4, 20), (140, 8, 28), (196, 20, 40), (236, 50, 62), (255, 130, 130)], seed=33, noise=0.2),
    BOOT=Mat([(16, 12, 16), (30, 22, 28), (46, 34, 40), (66, 50, 56), (92, 72, 76)], seed=35),
    LIGHT=Mat([(120, 0, 24), (180, 10, 40), (232, 34, 58), (255, 80, 96), (255, 170, 170)], seed=37, noise=0.1, bevel=0.2),
)
LIGHT_SET = dict(ARMOR=ARMOR, GOLD=GOLD, SKY=SKY, SKIN=SKIN, HAIR=HAIR, BLADE=BLADE, BOOT=BOOT, LIGHT=LIGHT)
STYLE = dict(eye=(90, 220, 255), eye_hi=(232, 252, 255), brow=(170, 142, 98), lip=(206, 160, 140), trim=(208, 160, 56), trim_hi=(238, 198, 88))
LIGHT_STYLE = dict(STYLE)
DROW_STYLE = dict(eye=(236, 30, 50), eye_hi=(255, 150, 150), brow=(206, 206, 222), lip=(76, 50, 80), trim=(134, 132, 150), trim_hi=(176, 174, 192))


def face_deco(img, glow, r, face):
    if face != 'north':
        return
    x, y, w, h = r
    for dx, col in ((1, STYLE['eye']), (2, STYLE['eye_hi']), (w - 3, STYLE['eye_hi']), (w - 2, STYLE['eye'])):
        img.putpixel((x + dx, y + 4), col + (255,))
        glow.putpixel((x + dx, y + 4), col + (255,))
    for dx in (1, 2, w - 3, w - 2):
        img.putpixel((x + dx, y + 3), STYLE['brow'] + (255,))
    img.putpixel((x + w // 2, y + 6), STYLE['lip'] + (255,))


def build(name, kind, dark=False):
    """kind: 'blade' (cuerpo a cuerpo), 'archer' (arco) o 'caster' (baston)."""
    globals().update(DROW if dark else LIGHT_SET)
    STYLE.update(DROW_STYLE if dark else LIGHT_STYLE)
    archer = kind == 'archer'
    hooded = kind != 'blade'
    m = Model(name, 128)
    root = m.bone('root', pivot=(0, 0, 0))
    m.bone('hips', 'root', (0, 19, 0)).cube((-4, 17, -2), (8, 3, 4), ARMOR).cube((-4, 19, -2), (8, 1, 4), GOLD, inflate=0.25)
    # Faldon de tela adelante y atras.
    m.bone('tabard', 'hips', (0, 18, -2.2)).cube((-2, 9, -2.6), (4, 9, 1), SKY).cube((-2, 9, -2.6), (4, 1, 1), GOLD, inflate=0.1)
    m.bone('torso', 'hips', (0, 20, 0)) \
        .cube((-3, 20, -2), (6, 4, 4), SKY) \
        .cube((-4, 24, -2), (8, 7, 4), ARMOR) \
        .cube((-4, 24, -2), (8, 1, 4), GOLD, inflate=0.2) \
        .cube((-1, 26, -3), (2, 3, 1), GOLD) \
        .cube((-1, 27, -3), (1, 1, 1), LIGHT, inflate=0.15) \
        .cube((-4, 30, -2), (8, 1, 4), GOLD, inflate=0.25)
    head = m.bone('head', 'torso', (0, 31, 0))
    head.cube((-1, 31, -1), (2, 1, 2), SKIN)
    head.cube((-4, 32, -4), (8, 8, 8), SKIN, deco=face_deco)
    head.cube((-4, 39, -4), (8, 1, 8), HAIR, inflate=0.55)
    head.cube((-4, 33, 2), (8, 7, 2), HAIR, inflate=0.5)
    for side in (-1, 1):
        head.cube((4 * side - (0 if side > 0 else 1), 35, -3), (1, 5, 5), HAIR, inflate=0.3)
        # Orejas largas: nacen al costado y apuntan hacia atras y arriba.
        ear = m.bone('ear_' + ('r' if side > 0 else 'l'), 'head', (4.5 * side, 35.5, 0), (20, 28 * side, 0))
        ear.cube((4.4 * side - (0 if side > 0 else 1), 34, -0.5), (1, 3, 3), SKIN)
        ear.cube((4.4 * side - (0 if side > 0 else 1), 35.5, 2.5), (1, 1, 3), SKIN)
        lock = m.bone('lock_' + ('r' if side > 0 else 'l'), 'head', (3.5 * side, 35, -3.5))
        lock.cube((3.5 * side - (1 if side > 0 else 0), 27, -4.6), (1, 8, 1), HAIR)
    if hooded:
        head.cube((-4, 32, -4), (8, 9, 8), SKY, inflate=1.05, deco=hood_deco)
    else:
        head.cube((-4, 38, -5), (8, 1, 1), GOLD, inflate=0.1)
        head.cube((-1, 38, -5), (2, 3, 1), GOLD)
        head.cube((-1, 39, -6), (1, 1, 1), LIGHT)
        for side in (-1, 1):
            wing = m.bone('circlet_' + ('r' if side > 0 else 'l'), 'head', (4.5 * side, 38, -3), (-18, 16 * side, 0))
            wing.cube((4.3 * side - (0 if side > 0 else 1), 38, -3), (1, 1, 6), GOLD)
            wing.cube((4.3 * side - (0 if side > 0 else 1), 39, 0), (1, 1, 4), GOLD)
    mane = m.bone('mane', 'head', (0, 34, 3.5))
    mane.cube((-3, 25, 3.2), (6, 9, 1), HAIR, inflate=0.15)
    m.bone('mane_tip', 'mane', (0, 25, 3.7)).cube((-2, 19, 3.3), (4, 6, 1), HAIR)

    for side, s in ((1, 'r'), (-1, 'l')):
        ax = 4 if side > 0 else -7
        arm = m.bone('arm_' + s, 'torso', (5 * side, 29, 0), (0, 0, 5 * side))
        arm.cube((ax, 25, -1.5), (3, 6, 3), SKY)
        arm.cube((ax - (0 if side > 0 else 1), 29, -2), (4, 3, 4), ARMOR, inflate=0.2)
        arm.cube((ax - (0 if side > 0 else 1), 29, -2), (4, 1, 4), GOLD, inflate=0.35)
        tip = m.bone('pauldron_' + s, 'arm_' + s, (6 * side, 32, 0), (0, 0, -30 * side))
        tip.cube((6 * side - (1 if side > 0 else 1), 31, -1), (2, 4, 2), GOLD)
        fore = m.bone('fore_' + s, 'arm_' + s, (5.5 * side, 25, 0))
        fore.cube((ax, 19, -1.5), (3, 6, 3), ARMOR, inflate=0.1)
        fore.cube((ax, 23, -1.5), (3, 1, 3), GOLD, inflate=0.3)
        fore.cube((ax, 17, -1.5), (3, 2, 3), SKIN)
        leg = m.bone('leg_' + s, 'hips', (2 * side, 18, 0))
        lx = 0.5 if side > 0 else -3.5
        leg.cube((lx, 9, -1.5), (3, 9, 3), SKY)
        leg.cube((lx, 12, -2), (3, 5, 1), ARMOR, inflate=0.1)
        shin = m.bone('shin_' + s, 'leg_' + s, (2 * side, 9, 0))
        shin.cube((lx, 0, -1.5), (3, 9, 3), BOOT)
        shin.cube((lx, 2, -2), (3, 7, 1), ARMOR, inflate=0.2)
        shin.cube((lx, 8, -2), (3, 2, 1), GOLD, inflate=0.35)
        shin.cube((lx, 0, -3), (3, 2, 2), BOOT)

    cape = m.bone('cape', 'torso', (0, 30, 2.6), (-6, 0, 0))
    cape.cube((-4, 19, 2.4), (8, 11, 1), SKY).cube((-4, 29, 2.4), (8, 1, 1), GOLD, inflate=0.2)
    cape2 = m.bone('cape_tip', 'cape', (0, 19, 2.9), (-4, 0, 0))
    cape2.cube((-4, 10, 2.4), (8, 9, 1), SKY, deco=ragged)

    if archer:
        bow = m.bone('bow', 'fore_l', (-5.5, 17.5, 0))
        bow.cube((-6, 15, -1), (1, 5, 1), GOLD)
        bow.cube((-6, 19.5, -2), (1, 6, 1), ARMOR, inflate=0.1)
        bow.cube((-6, 25, -1), (1, 4, 1), GOLD)
        bow.cube((-6, 9.5, -2), (1, 6, 1), ARMOR, inflate=0.1)
        bow.cube((-6, 6, -1), (1, 4, 1), GOLD)
        bow.cube((-6, 7, 0), (1, 21, 1), LIGHT, inflate=-0.35)
        quiver = m.bone('quiver', 'torso', (1, 27, 3.5), (0, 0, -28))
        quiver.cube((-1, 21, 3.2), (3, 10, 2), BOOT).cube((-1, 30, 3.2), (3, 1, 2), GOLD, inflate=0.2)
        for i in range(3):
            quiver.cube((-1 + i, 31, 3.6), (1, 3, 1), LIGHT, inflate=-0.2)
    elif kind == 'caster':
        staff = m.bone('staff', 'fore_r', (5.5, 17.5, 0), (-22, 0, -14))
        staff.cube((5, 3, -1), (1, 28, 1), BOOT, inflate=0.1)
        for y in (8, 16, 24):
            staff.cube((5, y, -1), (1, 1, 1), GOLD, inflate=0.35)
        staff.cube((4, 31, -2), (3, 1, 3), GOLD, inflate=0.1)
        for dx, dz in ((3, -1), (7, -1), (5, -3), (5, 1)):
            staff.cube((dx, 31, dz), (1, 5, 1), GOLD)
        orb = m.bone('orb', 'staff', (5.5, 36, -0.5))
        orb.cube((4, 34.5, -2), (3, 3, 3), LIGHT)
        orb.cube((5, 38, -1), (1, 2, 1), LIGHT)
    elif dark:
        # Dos dagas curvas, una en cada mano.
        for side, s in ((1, 'r'), (-1, 'l')):
            x = 5 if side > 0 else -6
            d = m.bone('sword' if side > 0 else 'sword_l', 'fore_' + s, (5.5 * side, 17.5, 0))
            d.cube((x, 16.5, -1), (1, 2, 4), BOOT)
            d.cube((x - 0.5, 15.5, -2), (2, 4, 1), GOLD)
            d.cube((x, 16.5, -8), (1, 2, 6), BLADE, inflate=-0.1)
            d.cube((x, 17, -12), (1, 2, 4), BLADE, inflate=-0.2)
            d.cube((x, 18, -14), (1, 1, 3), BLADE, inflate=-0.25)
    else:
        sword = m.bone('sword', 'fore_r', (5.5, 17.5, 0))
        sword.cube((5, 16.5, -1), (1, 2, 4), BOOT)
        sword.cube((5, 16.5, 3), (1, 2, 1), GOLD, inflate=0.3)
        sword.cube((4.5, 14.5, -2), (2, 6, 1), GOLD)
        # La hoja apunta hacia adelante, levemente curvada hacia arriba.
        sword.cube((5, 16.5, -9), (1, 2, 7), BLADE, inflate=-0.1)
        sword.cube((5, 17, -15), (1, 2, 6), BLADE, inflate=-0.15)
        sword.cube((5, 18, -19), (1, 2, 4), BLADE, inflate=-0.25)
        sword.cube((5, 19, -21), (1, 1, 2), BLADE, inflate=-0.3)
    animations(m, archer)
    if kind == 'caster':
        caster_animations(m)
    elif dark:
        dagger_animations(m)
    return m


def hood_deco(img, glow, r, face):
    x, y, w, h = r
    if face == 'north':
        for px in range(x + 1, x + w - 1):
            for py in range(y + 2, y + h):
                img.putpixel((px, py), (0, 0, 0, 0))
        for px in range(x, x + w):
            img.putpixel((px, y + 1), STYLE['trim_hi'] + (255,))
    if face == 'down':
        for px in range(x, x + w):
            for py in range(y, y + h):
                img.putpixel((px, py), (0, 0, 0, 0))


def ragged(img, glow, r, face):
    x, y, w, h = r
    if face in ('north', 'south'):
        for i in range(w):
            for k in range((0, 2, 1, 0, 3, 1, 0, 2)[i % 8]):
                img.putpixel((x + i, y + h - 1 - k), (0, 0, 0, 0))
        for i in range(w):
            img.putpixel((x + i, y + h - 4), STYLE['trim'] + (255,))


S = 'easeInOutSine'
O = 'easeOutQuad'
I = 'easeInQuad'


def rot(*keys):
    return {'rot': list(keys)}


def dagger_animations(m):
    """El brazo izquierdo acompaña: segundo tajo con la otra daga y guardia cruzada."""
    slash = m.anims['slash']['bones']
    slash['arm_l'] = rot((0, (4, 0, 0)), (0.35, (30, 0, -44), O), (0.55, (-20, 0, -30), I), (0.72, (150, -30, -40), O),
                         (0.9, (40, 20, 34), I), (1.3, (4, 0, 0), S))['rot'] and {'rot': [
        (0, (4, 0, 0)), (0.35, (30, 0, -44), O), (0.55, (-20, 0, -30), I), (0.72, (150, -30, -40), O), (0.9, (40, 20, 34), I), (1.3, (4, 0, 0), S)]}
    slash['fore_l'] = rot((0, (10, 0, 0)), (0.72, (66, 0, 0), O), (0.9, (0, 0, 0), I), (1.3, (10, 0, 0), S))
    parry = m.anims['parry']['bones']
    parry['sword_l'] = rot((0, (0, 0, 0)), (0.2, (20, -62, 0), O), (1.3, (20, -62, 0)), (1.5, (0, 0, 0), S))


def caster_animations(m):
    """Baston: idle y caminata lo mantienen erguido; lanza estocando y lanza la lluvia golpeando el suelo."""
    for n in ('slash', 'dash', 'parry'):
        del m.anims[n]
    for n in ('idle', 'walk'):
        m.anims[n]['bones']['arm_r'] = rot((0, (16, 0, 4)))
        m.anims[n]['bones']['fore_r'] = rot((0, (8, 0, 0)))
    m.anims['idle']['bones']['orb'] = {'pos': [(0, (0, 0, 0)), (1.5, (0, 0.8, 0), S), (3.0, (0, 0, 0), S)],
                                       'rot': [(0, (0, 0, 0)), (3.0, (0, 180, 0))]}
    m.anim('shoot', 1.5, False,
           torso=rot((0, (0, 0, 0)), (0.75, (10, 36, 0), O), (1.0, (-16, -16, 0), I), (1.2, (-12, -12, 0)), (1.5, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.75, (-6, -30, 0), O), (1.0, (10, 14, 0), I), (1.5, (0, 0, 0), S)),
           arm_r=rot((0, (16, 0, 4)), (0.75, (60, 20, 36), O), (1.0, (92, -10, 0), I), (1.2, (86, -10, 0)), (1.5, (16, 0, 4), S)),
           fore_r=rot((0, (8, 0, 0)), (0.75, (84, 0, 0), O), (1.0, (0, 0, 0), I), (1.5, (8, 0, 0), S)),
           staff=rot((0, (0, 0, 0)), (0.75, (-30, 0, 0), O), (1.0, (-62, 0, 0), I), (1.2, (-58, 0, 0)), (1.5, (0, 0, 0), S)),
           arm_l=rot((0, (4, 0, 0)), (0.75, (96, 30, -20), O), (1.0, (-24, 0, -40), I), (1.5, (4, 0, 0), S)),
           leg_r=rot((0, (0, 0, 0)), (0.75, (-16, 0, 3), O), (1.0, (26, 0, 3), I), (1.5, (0, 0, 0), S)),
           leg_l=rot((0, (0, 0, 0)), (0.75, (18, 0, -3), O), (1.0, (-18, 0, -3), I), (1.5, (0, 0, 0), S)),
           cape=rot((0, (0, 0, 0)), (1.0, (-30, 0, 0), O), (1.5, (0, 0, 0), S)))
    m.anim('rain', 1.5, False,
           root={'pos': [(0, (0, 0, 0)), (0.6, (0, 2.5, 0), O), (0.9, (0, 3, 0), S), (1.05, (0, -2, 0), I), (1.5, (0, 0, 0), S)]},
           torso=rot((0, (0, 0, 0)), (0.6, (18, 0, 0), O), (0.9, (22, 0, 0)), (1.05, (-30, 0, 0), I), (1.5, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.6, (24, 0, 0), O), (1.05, (-6, 0, 0), I), (1.5, (0, 0, 0), S)),
           arm_r=rot((0, (16, 0, 4)), (0.6, (160, 0, 14), O), (0.9, (168, 0, 12), S), (1.05, (58, 0, 0), I), (1.5, (16, 0, 4), S)),
           arm_l=rot((0, (4, 0, 0)), (0.6, (140, 0, -30), O), (0.9, (150, 0, -36), S), (1.05, (20, 0, -20), I), (1.5, (4, 0, 0), S)),
           staff=rot((0, (0, 0, 0)), (0.6, (-138, 0, 0), O), (0.9, (-146, 0, 0)), (1.05, (-36, 0, 0), I), (1.5, (0, 0, 0), S)),
           shin_r=rot((0, (0, 0, 0)), (1.05, (-30, 0, 0), I), (1.5, (0, 0, 0), S)),
           shin_l=rot((0, (0, 0, 0)), (1.05, (-30, 0, 0), I), (1.5, (0, 0, 0), S)),
           cape=rot((0, (0, 0, 0)), (0.6, (-34, 0, 0), O), (1.05, (-52, 0, 0), I), (1.5, (0, 0, 0), S)))
    m.anim('leap', 0.8, False,
           root={'pos': [(0, (0, 0, 0)), (0.3, (0, 5, 0), O), (0.65, (0, 0, 0), I)]},
           torso=rot((0, (-10, 0, 0)), (0.3, (20, 0, 0), O), (0.8, (0, 0, 0), S)),
           leg_r=rot((0, (0, 0, 0)), (0.3, (48, 0, 0), O), (0.8, (0, 0, 0), S)),
           shin_r=rot((0, (0, 0, 0)), (0.3, (-70, 0, 0), O), (0.8, (0, 0, 0), S)),
           shin_l=rot((0, (0, 0, 0)), (0.3, (-40, 0, 0), O), (0.8, (0, 0, 0), S)),
           arm_l=rot((0, (4, 0, 0)), (0.3, (40, 0, -54), O), (0.8, (4, 0, 0), S)),
           cape=rot((0, (0, 0, 0)), (0.3, (-46, 0, 0), O), (0.8, (0, 0, 0), S)))


def animations(m, archer):
    rest_r = (-6, 0, 0) if archer else (10, 0, 0)
    m.anim('idle', 3.0, True,
           torso=rot((0, (0, 0, 0)), (1.5, (1.5, 0, 0), S), (3.0, (0, 0, 0), S)),
           head=rot((0, (0, -3, 0)), (1.5, (-2, 3, 0), S), (3.0, (0, -3, 0), S)),
           arm_r=rot((0, rest_r), (1.5, (rest_r[0] + 3, 0, 2), S), (3.0, rest_r, S)),
           arm_l=rot((0, (4, 0, 0)), (1.5, (0, 0, -2), S), (3.0, (4, 0, 0), S)),
           fore_r=rot((0, (14, 0, 0))), fore_l=rot((0, (10, 0, 0))),
           cape=rot((0, (0, 0, 0)), (1.5, (-5, 0, 0), S), (3.0, (0, 0, 0), S)),
           cape_tip=rot((0, (0, 0, 0)), (0.75, (-5, 0, 0), S), (2.25, (3, 0, 0), S), (3.0, (0, 0, 0), S)),
           mane=rot((0, (-2, 0, 0)), (1.5, (-6, 0, 0), S), (3.0, (-2, 0, 0), S)))
    swing = 34
    m.anim('walk', 1.0, True,
           root={'pos': [(0, (0, 0, 0)), (0.25, (0, 0.8, 0), O), (0.5, (0, 0, 0), I), (0.75, (0, 0.8, 0), O), (1.0, (0, 0, 0), I)]},
           torso=rot((0, (-6, 5, 0)), (0.5, (-6, -5, 0), S), (1.0, (-6, 5, 0), S)),
           leg_r=rot((0, (swing, 0, 0)), (0.5, (-swing, 0, 0), S), (1.0, (swing, 0, 0), S)),
           leg_l=rot((0, (-swing, 0, 0)), (0.5, (swing, 0, 0), S), (1.0, (-swing, 0, 0), S)),
           shin_r=rot((0, (-6, 0, 0)), (0.5, (-12, 0, 0), S), (0.75, (-52, 0, 0), S), (1.0, (-6, 0, 0), S)),
           shin_l=rot((0, (-12, 0, 0)), (0.25, (-52, 0, 0), S), (0.5, (-6, 0, 0), S), (1.0, (-12, 0, 0), S)),
           arm_r=rot((0, (-16, 0, 0)), (0.5, (18, 0, 0), S), (1.0, (-16, 0, 0), S)),
           arm_l=rot((0, (24, 0, 0)), (0.5, (-24, 0, 0), S), (1.0, (24, 0, 0), S)),
           fore_r=rot((0, (20, 0, 0))), fore_l=rot((0, (18, 0, 0))),
           cape=rot((0, (-24, 0, 0)), (0.5, (-32, 0, 0), S), (1.0, (-24, 0, 0), S)),
           cape_tip=rot((0, (-8, 0, 0)), (0.25, (-18, 0, 0), S), (0.75, (-6, 0, 0), S), (1.0, (-8, 0, 0), S)),
           mane=rot((0, (-14, 0, 0)), (0.5, (-20, 0, 0), S), (1.0, (-14, 0, 0), S)),
           tabard=rot((0, (swing * 0.6, 0, 0)), (0.5, (swing * 0.6, 0, 0), S), (0.25, (8, 0, 0)), (0.75, (8, 0, 0)), (1.0, (swing * 0.6, 0, 0))))
    m.anims['walk']['bones']['tabard']['rot'] = [(0, (20, 0, 0)), (0.25, (6, 0, 0), S), (0.5, (20, 0, 0), S), (0.75, (6, 0, 0), S), (1.0, (20, 0, 0), S)]
    if archer:
        # Tensa el arco (0.75 s), sostiene y suelta en 1.0 s.
        m.anim('shoot', 1.5, False,
               torso=rot((0, (0, 0, 0)), (0.6, (2, -55, 0), O), (1.0, (2, -55, 0)), (1.1, (6, -48, 0), O), (1.5, (0, 0, 0), S)),
               head=rot((0, (0, 0, 0)), (0.6, (0, 52, 0), O), (1.0, (0, 52, 0)), (1.5, (0, 0, 0), S)),
               arm_l=rot((0, (4, 0, 0)), (0.5, (10, 0, -86), O), (1.0, (12, 0, -88)), (1.15, (14, 0, -76), O), (1.5, (4, 0, 0), S)),
               arm_r=rot((0, (0, 0, 0)), (0.35, (86, 40, 0), O), (0.9, (82, -8, 20), S), (1.0, (82, -10, 22)), (1.1, (70, -30, 40), O), (1.5, (0, 0, 0), S)),
               fore_r=rot((0, (14, 0, 0)), (0.35, (30, 0, 0), O), (0.9, (132, 0, 0), S), (1.0, (135, 0, 0)), (1.1, (80, 0, 0), O), (1.5, (14, 0, 0), S)),
               leg_r=rot((0, (0, 0, 0)), (0.5, (-18, 0, 4), O), (1.1, (-18, 0, 4)), (1.5, (0, 0, 0), S)),
               leg_l=rot((0, (0, 0, 0)), (0.5, (20, 0, -4), O), (1.1, (20, 0, -4)), (1.5, (0, 0, 0), S)),
               cape=rot((0, (0, 0, 0)), (1.0, (-4, 0, 0)), (1.15, (-28, 0, 0), O), (1.5, (0, 0, 0), S)))
        # Lluvia: apunta al cielo.
        m.anim('rain', 1.5, False,
               torso=rot((0, (0, 0, 0)), (0.5, (20, -35, 0), O), (1.1, (20, -35, 0)), (1.5, (0, 0, 0), S)),
               head=rot((0, (0, 0, 0)), (0.5, (28, 30, 0), O), (1.1, (28, 30, 0)), (1.5, (0, 0, 0), S)),
               arm_l=rot((0, (4, 0, 0)), (0.5, (30, 0, -128), O), (1.1, (30, 0, -130)), (1.5, (4, 0, 0), S)),
               arm_r=rot((0, (0, 0, 0)), (0.5, (120, -10, 20), O), (0.9, (112, -12, 26), S), (1.0, (96, -30, 40), O), (1.5, (0, 0, 0), S)),
               fore_r=rot((0, (14, 0, 0)), (0.5, (60, 0, 0), O), (0.9, (130, 0, 0), S), (1.0, (70, 0, 0), O), (1.5, (14, 0, 0), S)),
               shin_r=rot((0, (0, 0, 0)), (0.5, (-20, 0, 0), O), (1.1, (-20, 0, 0)), (1.5, (0, 0, 0), S)),
               leg_r=rot((0, (0, 0, 0)), (0.5, (-22, 0, 0), O), (1.1, (-22, 0, 0)), (1.5, (0, 0, 0), S)))
        m.anim('leap', 0.8, False,
               root={'pos': [(0, (0, 0, 0)), (0.3, (0, 6, 0), O), (0.65, (0, 0, 0), I)]},
               torso=rot((0, (-20, 0, 0)), (0.3, (26, 0, 0), O), (0.65, (-12, 0, 0), S), (0.8, (0, 0, 0), S)),
               leg_r=rot((0, (0, 0, 0)), (0.3, (70, 0, 0), O), (0.65, (10, 0, 0), S), (0.8, (0, 0, 0))),
               leg_l=rot((0, (0, 0, 0)), (0.3, (50, 0, 0), O), (0.65, (-14, 0, 0), S), (0.8, (0, 0, 0))),
               shin_r=rot((0, (0, 0, 0)), (0.3, (-90, 0, 0), O), (0.65, (-20, 0, 0), S), (0.8, (0, 0, 0))),
               shin_l=rot((0, (0, 0, 0)), (0.3, (-70, 0, 0), O), (0.65, (-30, 0, 0), S), (0.8, (0, 0, 0))),
               arm_r=rot((0, (0, 0, 0)), (0.3, (40, 0, 50), O), (0.8, (0, 0, 0), S)),
               arm_l=rot((0, (0, 0, 0)), (0.3, (40, 0, -50), O), (0.8, (0, 0, 0), S)),
               cape=rot((0, (0, 0, 0)), (0.3, (-50, 0, 0), O), (0.8, (0, 0, 0), S)))
    else:
        # Dos tajos cruzados: golpea en 0.45 s y en 0.85 s.
        m.anim('slash', 1.3, False,
               torso=rot((0, (0, 0, 0)), (0.35, (6, 50, 0), O), (0.5, (-14, -48, 0), I), (0.7, (0, -58, 0), O), (0.9, (-12, 46, 0), I), (1.3, (0, 0, 0), S)),
               head=rot((0, (0, 0, 0)), (0.35, (0, -36, 0), O), (0.5, (6, 34, 0), I), (0.7, (0, 40, 0)), (0.9, (6, -30, 0), I), (1.3, (0, 0, 0), S)),
               arm_r=rot((0, rest_r), (0.35, (150, 30, 40), O), (0.5, (46, -20, -34), I), (0.7, (60, -40, -50), O), (0.9, (92, 30, 55), I), (1.3, rest_r, S)),
               fore_r=rot((0, (14, 0, 0)), (0.35, (70, 0, 0), O), (0.5, (6, 0, 0), I), (0.7, (50, 0, 0), O), (0.9, (0, 0, 0), I), (1.3, (14, 0, 0), S)),
               arm_l=rot((0, (4, 0, 0)), (0.35, (30, 0, -44), O), (0.5, (-30, 0, -30), I), (0.9, (-20, 0, -50), I), (1.3, (4, 0, 0), S)),
               leg_r=rot((0, (0, 0, 0)), (0.35, (-22, 0, 3), O), (0.5, (34, 0, 3), I), (0.9, (26, 0, 3)), (1.3, (0, 0, 0), S)),
               leg_l=rot((0, (0, 0, 0)), (0.35, (20, 0, -3), O), (0.5, (-22, 0, -3), I), (0.9, (-18, 0, -3)), (1.3, (0, 0, 0), S)),
               shin_r=rot((0, (0, 0, 0)), (0.5, (-34, 0, 0), I), (1.3, (0, 0, 0), S)),
               cape=rot((0, (0, 0, 0)), (0.5, (-30, 14, 0), O), (0.9, (-36, -16, 0), O), (1.3, (0, 0, 0), S)),
               root={'pos': [(0, (0, 0, 0)), (0.5, (0, -1.2, -2), O), (0.9, (0, -1.0, -3), O), (1.3, (0, 0, 0), S)]})
        # Estocada: se encoge apuntando (0.8 s) y sale disparado.
        m.anim('dash', 1.5, False,
               root={'pos': [(0, (0, 0, 0)), (0.7, (0, -3.5, 2), O), (0.8, (0, -3.5, 2)), (0.95, (0, -2, -5), I), (1.2, (0, -2, -4)), (1.5, (0, 0, 0), S)]},
               torso=rot((0, (0, 0, 0)), (0.7, (-14, 58, 0), O), (0.8, (-14, 60, 0)), (0.95, (-34, -28, 0), I), (1.2, (-28, -24, 0)), (1.5, (0, 0, 0), S)),
               head=rot((0, (0, 0, 0)), (0.7, (12, -52, 0), O), (0.95, (26, 24, 0), I), (1.2, (22, 20, 0)), (1.5, (0, 0, 0), S)),
               arm_r=rot((0, rest_r), (0.7, (36, 62, 30), O), (0.8, (34, 64, 32)), (0.95, (122, 20, 0), I), (1.2, (118, 16, 0)), (1.5, rest_r, S)),
               fore_r=rot((0, (14, 0, 0)), (0.7, (62, 0, 0), O), (0.95, (0, 0, 0), I), (1.5, (14, 0, 0), S)),
               arm_l=rot((0, (4, 0, 0)), (0.7, (86, -20, -10), O), (0.95, (-52, 0, -36), I), (1.2, (-46, 0, -34)), (1.5, (4, 0, 0), S)),
               leg_r=rot((0, (0, 0, 0)), (0.7, (-30, 0, 6), O), (0.95, (68, 0, 4), I), (1.2, (62, 0, 4)), (1.5, (0, 0, 0), S)),
               leg_l=rot((0, (0, 0, 0)), (0.7, (50, 0, -6), O), (0.95, (-46, 0, -4), I), (1.2, (-42, 0, -4)), (1.5, (0, 0, 0), S)),
               shin_r=rot((0, (0, 0, 0)), (0.7, (-30, 0, 0), O), (0.95, (-66, 0, 0), I), (1.5, (0, 0, 0), S)),
               shin_l=rot((0, (0, 0, 0)), (0.7, (-80, 0, 0), O), (0.95, (-8, 0, 0), I), (1.5, (0, 0, 0), S)),
               cape=rot((0, (0, 0, 0)), (0.8, (-8, 0, 0)), (0.95, (-62, 0, 0), O), (1.2, (-48, 0, 0)), (1.5, (0, 0, 0), S)),
               mane=rot((0, (0, 0, 0)), (0.95, (-40, 0, 0), O), (1.5, (0, 0, 0), S)))
        # Guardia: la hoja cruzada delante del cuerpo.
        m.anim('parry', 1.5, False,
               root={'pos': [(0, (0, 0, 0)), (0.2, (0, -1.5, 0), O), (1.3, (0, -1.5, 0)), (1.5, (0, 0, 0), S)]},
               torso=rot((0, (0, 0, 0)), (0.2, (-8, 22, 0), O), (1.3, (-8, 22, 0)), (1.5, (0, 0, 0), S)),
               head=rot((0, (0, 0, 0)), (0.2, (-4, -20, 0), O), (1.3, (-4, -20, 0)), (1.5, (0, 0, 0), S)),
               arm_r=rot((0, rest_r), (0.2, (58, -48, -10), O), (1.3, (60, -48, -10)), (1.5, rest_r, S)),
               fore_r=rot((0, (14, 0, 0)), (0.2, (62, 0, 0), O), (1.3, (62, 0, 0)), (1.5, (14, 0, 0), S)),
               sword=rot((0, (0, 0, 0)), (0.2, (20, 62, 0), O), (1.3, (20, 62, 0)), (1.5, (0, 0, 0), S)),
               arm_l=rot((0, (4, 0, 0)), (0.2, (64, 34, 0), O), (1.3, (64, 34, 0)), (1.5, (4, 0, 0), S)),
               fore_l=rot((0, (10, 0, 0)), (0.2, (48, 0, 0), O), (1.3, (48, 0, 0)), (1.5, (10, 0, 0), S)),
               leg_r=rot((0, (0, 0, 0)), (0.2, (-20, 0, 5), O), (1.3, (-20, 0, 5)), (1.5, (0, 0, 0), S)),
               leg_l=rot((0, (0, 0, 0)), (0.2, (22, 0, -5), O), (1.3, (22, 0, -5)), (1.5, (0, 0, 0), S)),
               shin_r=rot((0, (0, 0, 0)), (0.2, (-18, 0, 0), O), (1.3, (-18, 0, 0)), (1.5, (0, 0, 0), S)),
               shin_l=rot((0, (0, 0, 0)), (0.2, (-26, 0, 0), O), (1.3, (-26, 0, 0)), (1.5, (0, 0, 0), S)))


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for name, kind, dark in (('elf_blade', 'blade', False), ('elf_archer', 'archer', False),
                             ('drow_blade', 'blade', True), ('drow_caster', 'caster', True)):
        m = build(name, kind, dark)
        img, glow = m.export(glow_mats=(LIGHT, BLADE))
        m.sheet(img, glow, os.path.join(out, name + '.png'), scale=6.6, focus=(0, 21, 0))
        if '--gif' in sys.argv:
            m.gif(img, glow, os.path.join(out, name + '.gif'), [n for n in m.anims], scale=6.0, focus=(0, 21, -2))
        print(name, m.width, m.height)
