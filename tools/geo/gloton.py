"""Gloton abisal: bestia encorvada con una boca vertical que le parte el torso, un brazo enorme y otro flaco.
Carne de cadaver, garganta verde petroleo y muchos ojos acidos. Uso: python3 tools/geo/gloton.py <carpeta> [--gif]"""
import math
import os
import random
import sys

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402


def mottle(x, y, w, h, f):
    """Manchas grandes e irregulares, como piel muerta."""
    v = math.sin(x * 1.3 + y * 0.55 + w) + math.sin(y * 1.1 - x * 0.45 + h)
    return -0.9 if v > 1.15 else 0.7 if v < -1.35 else 0


FLESH = Mat([(52, 54, 56), (86, 90, 84), (122, 126, 110), (156, 160, 136), (188, 190, 164), (214, 214, 190)], seed=61, noise=0.3, pat=mottle)
BRUISE = Mat([(34, 20, 46), (54, 32, 66), (78, 48, 86), (106, 70, 104), (136, 96, 120)], seed=63, noise=0.35, pat=mottle)
MAW = Mat([(2, 12, 16), (5, 26, 32), (10, 46, 52), (18, 70, 72), (32, 100, 94)], seed=65, noise=0.4)
TONGUE = Mat([(40, 8, 40), (70, 16, 62), (104, 30, 82), (142, 52, 102), (180, 86, 126)], seed=67, noise=0.3)
TOOTH = Mat([(96, 78, 46), (146, 124, 76), (192, 172, 114), (224, 210, 156), (246, 238, 200)], seed=69, noise=0.35, bevel=0.5)
HORN = Mat([(14, 10, 14), (30, 24, 28), (50, 40, 42), (74, 62, 58), (108, 94, 82)], seed=71, noise=0.5,
           pat=lambda x, y, w, h, f: -0.9 if y % 3 == 2 else 0)

ACID, ACID_HI, PUPIL = (150, 232, 40), (232, 255, 150), (16, 30, 6)
S, O, I = 'easeInOutSine', 'easeOutQuad', 'easeInQuad'


def put(img, glow, x, y, col, lit=False):
    img.putpixel((x, y), col + (255,))
    if lit:
        glow.putpixel((x, y), col + (255,))


def eye(img, glow, x, y, big=False):
    """Ojo acido hundido: parpado oscuro arriba y abajo, pupila en rendija."""
    lid, under = (46, 24, 52), (96, 52, 84)
    wide = 3 if big else 2
    for i in range(wide):
        put(img, glow, x + i, y - 1, lid)
        put(img, glow, x + i, y + (2 if big else 1), under)
    if big:
        for i, col in enumerate((ACID, PUPIL, ACID)):
            put(img, glow, x + i, y, ACID_HI if i == 0 else col, i != 1)
            put(img, glow, x + i, y + 1, col, i != 1)
    else:
        put(img, glow, x, y, ACID_HI, True)
        put(img, glow, x + 1, y, ACID, True)


def veins(seed, n=3):
    def deco(img, glow, r, face):
        x, y, w, h = r
        if w < 4 or h < 4:
            return
        rng = random.Random(seed * 31 + len(face) * 7 + w)
        for _ in range(n):
            px, py = rng.randrange(w), rng.randrange(h // 2)
            for step in range(rng.randrange(4, 9)):
                if 0 <= px < w and 0 <= py < h:
                    put(img, glow, x + px, y + py, (98, 44, 88) if step % 3 else (128, 58, 98))
                py += 1
                px += rng.choice((-1, 0, 0, 1))
    return deco


def stitches(seed):
    base = veins(seed, 2)

    def deco(img, glow, r, face):
        base(img, glow, r, face)
        x, y, w, h = r
        if face not in ('south', 'east') or w < 5 or h < 6:
            return
        row = y + h // 2
        for i in range(w):
            put(img, glow, x + i, row, (52, 22, 42))
            if i % 3 == 1:
                put(img, glow, x + i, row - 1, (30, 18, 20))
                put(img, glow, x + i, row + 1, (30, 18, 20))
    return deco


def head_face(img, glow, r, face):
    x, y, w, h = r
    if face == 'north':
        eye(img, glow, x + 1, y + 2, True)
        eye(img, glow, x + 5, y + 1)
        eye(img, glow, x + 6, y + 4)
        eye(img, glow, x + 4, y + 4)
        for i in range(1, w - 1):
            put(img, glow, x + i, y + h - 1, (30, 10, 24))
            if i % 2:
                put(img, glow, x + i, y + h - 1, (224, 210, 156))
    elif face in ('east', 'west'):
        eye(img, glow, x + 2, y + 2)


def shoulder_eyes(img, glow, r, face):
    veins(5)(img, glow, r, face)
    x, y, w, h = r
    if face == 'north' and w >= 6:
        eye(img, glow, x + 1, y + 2)
        eye(img, glow, x + w - 4, y + 3, True)
    if face == 'up' and w >= 6:
        eye(img, glow, x + 2, y + 2)


def gullet(img, glow, r, face):
    """Garganta: anillos concentricos que se hunden y una fila de dientecitos."""
    x, y, w, h = r
    if face != 'north':
        return
    cx, cy = (w - 1) / 2, (h - 1) / 2
    for i in range(w):
        for j in range(h):
            d = math.hypot((i - cx) / (w / 2), (j - cy) / (h / 2))
            col = (1, 6, 8) if d < 0.25 else (4, 20, 26) if d < 0.45 else (10, 44, 50) if d < 0.62 else None
            if col:
                put(img, glow, x + i, y + j, col)
            elif abs(d - 0.7) < 0.07 and (i + j) % 2 == 0:
                put(img, glow, x + i, y + j, (192, 172, 114))
    for i, j in ((int(cx) - 1, int(cy) - 1), (int(cx) + 1, int(cy) + 2)):
        put(img, glow, x + i, y + j, ACID, True)


def lip(side):
    """Borde de la boca en carne viva sobre la mandibula."""
    base = stitches(11 + side)

    def deco(img, glow, r, face):
        base(img, glow, r, face)
        x, y, w, h = r
        if face == 'north':
            edge = 0 if side > 0 else w - 1
            for j in range(h):
                put(img, glow, x + edge, y + j, (110, 30, 78))
                if j % 3 != 0:
                    put(img, glow, x + edge + (1 if side > 0 else -1), y + j, (150, 66, 108))
        elif face in ('east', 'west'):
            for i in range(w):
                for j in range(h):
                    put(img, glow, x + i, y + j, (60, 14, 50) if (i + j) % 4 else (104, 30, 82))
    return deco


def rot(*keys):
    return {'rot': list(keys)}


def build():
    m = Model('abyss_glutton', 128)
    m.bone('root', pivot=(0, 0, 0))
    body = m.bone('body', 'root', (0, 14, 2))
    hips = m.bone('hips', 'body', (0, 14, 2))
    hips.cube((-5, 11, -1), (10, 6, 7), BRUISE, deco=veins(1))
    hips.cube((-2, 9, -1.5), (4, 3, 2), BRUISE)
    torso = m.bone('torso', 'body', (0, 16, 2), (-24, 0, 0))
    torso.cube((-6, 16, -2), (12, 4, 8), FLESH, deco=stitches(3))
    # Caja toracica: dos costados y la garganta hundida en el medio.
    torso.cube((-8, 20, -1), (4, 12, 9), FLESH, deco=stitches(7))
    torso.cube((4, 20, -1), (4, 12, 9), FLESH, deco=veins(9))
    torso.cube((-4, 20, 2), (8, 12, 6), MAW, deco=gullet)
    torso.cube((-8, 30, -1), (16, 5, 10), FLESH, inflate=0.02, deco=veins(13, 5))
    for y, z, size in ((21, 8, 2), (25, 8, 2), (29, 8, 2)):
        torso.cube((-1, y, z), (2, size, 1), TOOTH, inflate=-0.1)
    # Mandibulas verticales, con dientes desparejos.
    for side, s in ((1, 'r'), (-1, 'l')):
        jaw = m.bone('jaw_' + s, 'torso', (6 * side, 25, -1), (0, -36 * side, 0))
        x = 1 if side > 0 else -6
        jaw.cube((x, 19, -3), (5, 13, 2), FLESH, deco=lip(side))
        inner = 0 if side > 0 else -1
        for k, (y, long) in enumerate(((20, 2), (22.5, 3), (25.5, 2), (27.5, 4), (30.5, 2))):
            if side < 0:
                y += 1.0
                long = 5 - long if long < 4 else 2
            tx = 1 - long if side > 0 else -1
            jaw.cube((tx + (0.5 if side > 0 else -0.5), y, -2.6), (long, 1, 1), TOOTH, inflate=-0.05 * (k % 2))
    tongue = m.bone('tongue', 'torso', (0, 22, 0), (8, 0, 0))
    tongue.cube((-2, 20.5, -5), (4, 2, 6), TONGUE)
    t2 = m.bone('tongue_2', 'tongue', (0, 21.5, -5), (34, 0, 0))
    t2.cube((-1.5, 20.5, -10), (3, 2, 5), TONGUE, inflate=-0.1)
    t3 = m.bone('tongue_3', 'tongue_2', (0, 21.5, -10), (26, 0, 0))
    t3.cube((-1, 21, -14), (2, 1, 4), TONGUE)
    # Cabeza chica, baja y torcida, por delante de los hombros.
    neck = m.bone('neck', 'torso', (0, 36, -1), (6, 0, 0))
    neck.cube((-2, 34, -5), (4, 4, 5), BRUISE, deco=veins(2))
    head = m.bone('head', 'neck', (0, 38, -5), (12, 6, -9))
    head.cube((-4, 36, -11), (8, 6, 7), FLESH, deco=head_face)
    head.cube((-3, 34, -10), (6, 2, 5), BRUISE)
    for i, x in enumerate((-3, -1, 1)):
        head.cube((x + 0.5, 35.5, -10.8), (1, 2 if i != 1 else 1, 1), TOOTH)
    horn = m.bone('horn_r', 'head', (3, 42, -7), (-18, 0, -28))
    horn.cube((2, 41, -8), (2, 5, 2), HORN)
    m.bone('horn_r2', 'horn_r', (3, 46, -7), (-34, 0, -10)).cube((2.5, 45, -7.5), (1, 4, 1), HORN)
    m.bone('horn_l', 'head', (-3, 42, -7), (10, 0, 34)).cube((-4, 41, -8), (2, 3, 2), HORN)
    # Puas del lomo, cada una con su angulo.
    for i, (x, y, long, rx, rz) in enumerate(((0, 34, 7, 40, 0), (-4, 33, 5, 52, 16), (4, 32, 6, 58, -20),
                                               (0, 29, 5, 66, -6), (-5, 27, 4, 74, 24), (1, 24, 3, 82, 0))):
        sp = m.bone('spine_%d' % i, 'torso', (x, y, 7), (rx, 0, rz))
        sp.cube((x - 1, y - 1, 6), (2, 3, 2), BRUISE)
        sp.cube((x - 0.5, y + 1.5, 6.5), (1, long, 1), HORN, inflate=0.1)

    # Brazo derecho: un garrote de carne con garras.
    arm = m.bone('arm_r', 'torso', (8, 32, 3), (20, 0, 12))
    arm.cube((6, 30, 0), (7, 6, 7), BRUISE, inflate=0.1, deco=shoulder_eyes)
    arm.cube((8, 21, 1), (4, 10, 4), FLESH, deco=stitches(17))
    fore = m.bone('fore_r', 'arm_r', (10, 21, 3), (22, 0, -4))
    fore.cube((7, 9, 0), (7, 13, 7), FLESH, deco=stitches(19))
    fore.cube((6.5, 17, -0.5), (8, 2, 8), BRUISE, inflate=-0.15)
    hand = m.bone('hand_r', 'fore_r', (10, 9, 3))
    hand.cube((8, 6, 0), (6, 4, 6), BRUISE, deco=veins(23))
    for i, x in enumerate((8, 10.5, 13)):
        claw = m.bone('claw_r%d' % i, 'hand_r', (x + 0.5, 7, 0), (38, 0, (i - 1) * 9))
        claw.cube((x, 1, -1), (1, 6, 2), HORN)
        claw.cube((x, -2, -0.5), (1, 3, 1), TOOTH, inflate=-0.1)

    # Brazo izquierdo: huesudo y larguisimo.
    arm = m.bone('arm_l', 'torso', (-8, 31, 3), (14, 0, -18))
    arm.cube((-10, 29, 1), (3, 4, 4), BRUISE, deco=shoulder_eyes)
    arm.cube((-9.5, 18, 2), (2, 12, 2), FLESH, inflate=0.15, deco=veins(29))
    fore = m.bone('fore_l', 'arm_l', (-8.5, 18, 3), (36, 0, 8))
    fore.cube((-10, 16.5, 1.5), (3, 3, 3), BRUISE)
    fore.cube((-9.5, 5, 2), (2, 12, 2), FLESH, inflate=-0.1, deco=veins(31))
    hand = m.bone('hand_l', 'fore_l', (-8.5, 5, 3))
    hand.cube((-10, 3, 1), (3, 3, 3), BRUISE)
    for i, (x, long) in enumerate(((-10.5, 6), (-9, 8), (-7.5, 5))):
        f = m.bone('claw_l%d' % i, 'hand_l', (x + 0.5, 3.5, 2), (20 + i * 8, 0, (i - 1) * -12))
        f.cube((x, 4 - long, 1.5), (1, long, 1), HORN, inflate=-0.05)

    for side, s in ((1, 'r'), (-1, 'l')):
        leg = m.bone('leg_' + s, 'body', (4 * side, 14, 3), (40, 0, 8 * side))
        leg.cube((4 * side - 2.5, 6, 0), (5, 9, 6), BRUISE, deco=veins(37 + side))
        shin = m.bone('shin_' + s, 'leg_' + s, (4 * side, 7, 3), (-78, 0, 0))
        shin.cube((4 * side - 1.5, -1, 1.5), (3, 9, 3), FLESH, deco=stitches(41))
        foot = m.bone('foot_' + s, 'shin_' + s, (4 * side, -0.5, 3), (38, 0, -8 * side))
        foot.cube((4 * side - 2.5, -2, -1), (5, 2, 6), BRUISE)
        for t in (-2, 1):
            foot.cube((4 * side + t, -2, -3), (1, 1, 2), HORN)
    animations(m)
    return m


def animations(m):
    def jaws(*keys):
        # Positivo = se abre mas (el borde interno se adelanta).
        return (rot(*[(t, (0, -a, 0), *e) for t, a, *e in keys]), rot(*[(t, (0, a, 0), *e) for t, a, *e in keys]))

    jr, jl = jaws((0, 0), (1.6, 9, S), (3.2, 0, S))
    m.anim('idle', 3.2, True,
           body={'pos': [(0, (0, 0, 0)), (1.6, (0, -0.8, 0), S), (3.2, (0, 0, 0), S)]},
           torso=rot((0, (0, 0, 0)), (1.6, (-4, 0, 0), S), (3.2, (0, 0, 0), S)),
           jaw_r=jr, jaw_l=jl,
           head=rot((0, (0, 0, 0)), (1.0, (0, 0, 0)), (1.1, (6, -16, 14), O), (1.25, (0, 6, -6)), (1.4, (0, 0, 0), S), (3.2, (0, 0, 0))),
           tongue=rot((0, (0, -6, 0)), (1.6, (6, 8, 0), S), (3.2, (0, -6, 0), S)),
           tongue_3=rot((0, (0, 10, 0)), (1.6, (14, -14, 0), S), (3.2, (0, 10, 0), S)),
           arm_l=rot((0, (0, 0, 0)), (1.6, (6, 0, -4), S), (3.2, (0, 0, 0), S)),
           claw_l1=rot((0, (0, 0, 0)), (0.5, (-24, 0, 0), O), (0.7, (0, 0, 0), I), (3.2, (0, 0, 0))))
    step = lambda a, b: rot((0, (a, 0, 0)), (0.5, (b, 0, 0), S), (1.0, (a, 0, 0), S))
    m.anim('walk', 1.0, True,
           body={'pos': [(0, (0, 0, 0)), (0.25, (0, 1.4, 0), O), (0.5, (0, -0.4, 0), I), (0.75, (0, 0.9, 0), O), (1.0, (0, 0, 0), I)]},
           torso=rot((0, (-6, 8, 0)), (0.5, (-10, -8, 0), S), (1.0, (-6, 8, 0), S)),
           head=rot((0, (6, -8, 0)), (0.5, (10, 8, 0), S), (1.0, (6, -8, 0), S)),
           arm_r=step(30, -26), fore_r=step(-6, 18), arm_l=step(-30, 34), fore_l=step(20, -12),
           leg_r=step(-24, 28), leg_l=step(28, -24), shin_r=step(14, -8), shin_l=step(-8, 14),
           tongue=step(8, -4), tongue_2=step(-6, 10))
    jr, jl = jaws((0, 0), (0.35, 18, O), (0.5, -10, I), (0.7, 28, O), (0.88, -12, I), (1.3, 0, S))
    m.anim('slash', 1.3, False,
           torso=rot((0, (0, 0, 0)), (0.3, (14, -30, 0), O), (0.45, (-22, 26, 0), I), (0.7, (10, 40, 0), O), (0.85, (-28, -26, 0), I), (1.3, (0, 0, 0), S)),
           arm_r=rot((0, (0, 0, 0)), (0.3, (70, 40, 40), O), (0.45, (40, -46, -20), I), (0.7, (150, -10, 10), O), (0.85, (24, -20, -6), I), (1.3, (0, 0, 0), S)),
           fore_r=rot((0, (0, 0, 0)), (0.3, (40, 0, 0), O), (0.45, (-14, 0, 0), I), (0.7, (34, 0, 0), O), (0.85, (-18, 0, 0), I), (1.3, (0, 0, 0), S)),
           arm_l=rot((0, (0, 0, 0)), (0.45, (-30, 0, -34), O), (1.3, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.45, (10, -14, 0), O), (0.85, (-8, 12, 0), I), (1.3, (0, 0, 0), S)),
           jaw_r=jr, jaw_l=jl)
    jr, jl = jaws((0, 0), (0.6, -30, O), (0.85, 40, O), (1.15, 40), (1.25, -34, I), (1.5, 0, S))
    m.anim('dash', 1.5, False,
           body={'pos': [(0, (0, 0, 0)), (0.75, (0, -4, 3), O), (0.95, (0, 3, -3), O), (1.25, (0, -2, 0), I), (1.5, (0, 0, 0), S)]},
           torso=rot((0, (0, 0, 0)), (0.75, (18, 0, 0), O), (0.95, (-40, 0, 0), I), (1.25, (-48, 0, 0)), (1.5, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.75, (-20, 0, 0), O), (0.95, (44, 0, 0), I), (1.5, (0, 0, 0), S)),
           arm_r=rot((0, (0, 0, 0)), (0.75, (-40, 0, 30), O), (0.95, (100, 20, 40), I), (1.25, (50, -20, 0)), (1.5, (0, 0, 0), S)),
           arm_l=rot((0, (0, 0, 0)), (0.75, (-40, 0, -30), O), (0.95, (100, -20, -40), I), (1.25, (50, 20, 0)), (1.5, (0, 0, 0), S)),
           tongue=rot((0, (0, 0, 0)), (0.85, (-10, 0, 0), O), (1.15, (-8, 0, 0)), (1.5, (0, 0, 0), S)),
           tongue_2=rot((0, (0, 0, 0)), (0.9, (-36, 0, 0), O), (1.15, (-30, 0, 0)), (1.5, (0, 0, 0), S)),
           tongue_3=rot((0, (0, 0, 0)), (0.95, (-26, 0, 0), O), (1.5, (0, 0, 0), S)),
           jaw_r=jr, jaw_l=jl)
    m.anim('parry', 1.5, False,
           body={'pos': [(0, (0, 0, 0)), (0.2, (0, -2.5, 0), O), (1.3, (0, -2.5, 0)), (1.5, (0, 0, 0), S)]},
           torso=rot((0, (0, 0, 0)), (0.2, (-14, 34, 0), O), (1.3, (-14, 34, 0)), (1.5, (0, 0, 0), S)),
           arm_r=rot((0, (0, 0, 0)), (0.2, (56, -54, -16), O), (1.3, (56, -54, -16)), (1.5, (0, 0, 0), S)),
           fore_r=rot((0, (0, 0, 0)), (0.2, (62, 0, -14), O), (1.3, (62, 0, -14)), (1.5, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.2, (-16, -24, 0), O), (1.3, (-16, -24, 0)), (1.5, (0, 0, 0), S)))

    # Devorar: abre las fauces y aspira (0.4-1.6 s), muerde a los 1.7 s.
    jr, jl = jaws((0, 0), (0.45, 46, O), (0.8, 38), (1.1, 48), (1.4, 40), (1.6, 52), (1.7, -16, I), (2.2, 0, S))
    m.anim('devour', 2.2, False,
           body={'pos': [(0, (0, 0, 0)), (0.45, (0, -2, 2), O), (1.6, (0, -2, 3)), (1.7, (0, 0, -4), I), (2.2, (0, 0, 0), S)]},
           torso=rot((0, (0, 0, 0)), (0.45, (16, 0, 0), O), (1.0, (20, 5, 0), S), (1.6, (20, -5, 0), S), (1.7, (-30, 0, 0), I), (2.2, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.45, (30, 0, 0), O), (1.6, (34, 0, 0)), (1.7, (-10, 0, 0), I), (2.2, (0, 0, 0), S)),
           arm_r=rot((0, (0, 0, 0)), (0.45, (30, 0, 56), O), (1.6, (30, 0, 62)), (1.7, (70, -30, 0), I), (2.2, (0, 0, 0), S)),
           arm_l=rot((0, (0, 0, 0)), (0.45, (30, 0, -56), O), (1.6, (30, 0, -62)), (1.7, (70, 30, 0), I), (2.2, (0, 0, 0), S)),
           tongue=rot((0, (0, 0, 0)), (0.45, (-24, 0, 0), O), (1.0, (-20, 18, 0), S), (1.6, (-24, -18, 0), S), (1.75, (20, 0, 0), I), (2.2, (0, 0, 0), S)),
           tongue_2=rot((0, (0, 0, 0)), (0.8, (10, -22, 0), S), (1.3, (-10, 22, 0), S), (2.2, (0, 0, 0), S)),
           jaw_r=jr, jaw_l=jl)
    # Bilis: se hincha y escupe a los 0.9 s.
    jr, jl = jaws((0, 0), (0.75, -18, O), (0.9, 34, I), (1.2, 26), (1.6, 0, S))
    m.anim('spit', 1.6, False,
           torso=rot((0, (0, 0, 0)), (0.75, (30, 0, 0), O), (0.9, (-32, 0, 0), I), (1.2, (-24, 0, 0)), (1.6, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.75, (26, 0, 0), O), (0.9, (-6, 0, 0), I), (1.6, (0, 0, 0), S)),
           arm_r=rot((0, (0, 0, 0)), (0.75, (-30, 0, 20), O), (0.9, (40, 0, 30), I), (1.6, (0, 0, 0), S)),
           arm_l=rot((0, (0, 0, 0)), (0.75, (-30, 0, -20), O), (0.9, (40, 0, -30), I), (1.6, (0, 0, 0), S)),
           tongue=rot((0, (0, 0, 0)), (0.9, (-14, 0, 0), I), (1.6, (0, 0, 0), S)),
           jaw_r=jr, jaw_l=jl)


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    m = build()
    img, glow = m.export()
    m.sheet(img, glow, os.path.join(out, 'gloton.png'),
            views=(('idle', 0.0, 0.0), ('idle', 0.0, 0.75), ('idle', 0.0, 1.57), ('dash', 1.0, 0.45)),
            scale=8.0, focus=(0, 21, -2), size=(400, 440))
    if '--gif' in sys.argv:
        m.gif(img, glow, os.path.join(out, 'gloton.gif'), ['idle', 'walk', 'slash', 'dash', 'devour', 'spit'], scale=6.4, focus=(0, 19, -3), size=(320, 340))
    print(m.width, m.height)
