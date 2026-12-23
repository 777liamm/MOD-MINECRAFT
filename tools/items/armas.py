"""Las diez armas, pixel por pixel. Uso: python3 tools/items/armas.py [--write] [carpeta de vista]"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pixelkit import Sprite, hx, preview, save_weapon  # noqa: E402

GOLD = [hx(c) for c in ('6b3f14', 'a86a1c', 'd99b2b', 'f7c950', 'fff0a6')]
SILVER = [hx(c) for c in ('39455e', '66748f', '9aa8bd', 'd3dce6', 'ffffff')]
OBSID = [hx(c) for c in ('15101c', '2b2236', '453752', '6a5878', 'a793b0')]
IRON = [hx(c) for c in ('1d1a24', '37333f', '57525f', '807a86', 'b5aeb6')]
CRIM = [hx(c) for c in ('3d0411', '7a0a1c', 'c01830', 'ff3d46', 'ffb0a0')]
SKY = [hx(c) for c in ('10325c', '1b5c99', '2f93d6', '6fd0f7', 'd6f8ff')]
WOOD = [hx(c) for c in ('2a150c', '4a2814', '6e4122', '976034', 'bd8a52')]
LEATHER = [hx(c) for c in ('26100c', '4b1f16', '733224', '9c4b32', 'c47650')]
WHITE = [hx(c) for c in ('8b8798', 'bcb6c2', 'dedad8', 'f6f1e6', 'fffdf4')]
VIOLET = [hx(c) for c in ('1c0b38', '42207a', '7a43c4', 'b985f2', 'ead4ff')]
SOUL = [hx(c) for c in ('063a34', '0e7360', '22b88c', '78f0bc', 'e0fff0')]


def grip(s, a0, a1, leather, band, depth=1.6):
    """Empuñadura de 3 px con el cuero enrollado en diagonal."""
    def paint(a, c):
        if abs(c) > 1:
            return None
        turn = (a - c) % 6
        if turn < 2:
            return band[1] if c >= 0 else band[2]
        return leather[3] if c < 0 else leather[2] if c == 0 else leather[1]
    s.band(a0, a1, paint, depth)


def pole(s, a0, a1, ramp, depth=1.4, knots=()):
    def paint(a, c):
        if c < -1 or c > 0:
            return None
        if a in knots or a - 1 in knots:
            return ramp[1]
        return ramp[3] if c < 0 and (a // 2) % 7 != 3 else ramp[2] if c < 0 else ramp[1]
    s.band(a0, a1, paint, depth)


def wrap(s, a0, a1, ramp, depth=1.9):
    s.band(a0, a1, lambda a, c: None if abs(c) > 1 else (ramp[1] if (a + c) % 4 == 0 else ramp[3] if c < 0 else ramp[2]), depth)


def gem(s, a, c, ramp, depth=3.0):
    s.shape([(a - 3.5, c), (a, c - 3.5), (a + 3.5, c), (a, c + 3.5)], ramp, depth)
    s.at(a, c - 2, ramp[4], depth)
    s.at(a - 1, c - 1, ramp[3], depth)
    s.at(a + 1, c + 1, ramp[0], depth)


# ---------------------------------------------------------------- espada demoniaca
def dark_sword():
    """Mandoble de un solo filo: lomo aserrado, vena carmesi y guarda de cuernos."""
    s = Sprite()
    notch = {31: 1, 33: 2, 41: 1, 43: 2, 49: 1, 51: 2}

    def blade(a, c):
        back = 5 - notch.get(a, notch.get(a + 1, 0) and 0) if a < 52 else max(0, 5 - (a - 51) // 2)
        back = back if a not in notch else 5 - notch[a] + 1
        edge = 3 if a < 46 else 4 if a < 54 else max(-2, 4 - (a - 53) * 2 // 3)
        if c < -back or c > edge:
            return None
        if c == 0 or (c == -1 and a % 10 in (6, 7)):
            if 28 <= a <= 52:
                return CRIM[3] if a % 12 < 6 else CRIM[2]
        if c == edge or c == edge - 1:
            return OBSID[4] if c == edge else OBSID[3]
        if c <= -back + 1:
            return OBSID[1]
        return OBSID[2] if c < 0 else OBSID[1] if c < 2 else OBSID[2]
    s.band(25, 61, blade, 1.0)
    # Guarda: dos cuernos, uno largo que trepa por el lomo.
    s.shape([(21, -3), (25, -6), (31, -8), (37, -7), (31, -10), (23, -10), (18, -5)], IRON, 2.2)
    s.shape([(21, 2), (25, 5), (28, 9), (23, 8), (18, 4)], IRON, 2.2)
    s.shape([(19, -5), (26, -5), (26, 4), (19, 4)], IRON, 2.4)
    gem(s, 23, 0, CRIM, 3.2)
    s.at(36, -8, CRIM[3], 2.2)
    s.at(27, 8, CRIM[3], 2.2)
    grip(s, 9, 19, OBSID, CRIM)
    s.shape([(2, 0), (6, -4), (9, -2), (10, 2), (6, 4)], IRON, 2.2)
    s.at(6, 0, CRIM[3], 2.6)
    # Jiron de tela colgando del pomo.
    for x, y, col in ((5, 28, 2), (6, 29, 2), (6, 30, 1), (7, 30, 2), (7, 31, 1), (4, 30, 1), (4, 31, 2)):
        s.put(x, y, CRIM[col], 0.6)
    s.outline()
    return s


# ---------------------------------------------------------------- espada sagrada
def divine_sword():
    """Hoja ancha con cintura, canal de oro y guarda de alas."""
    s = Sprite()

    def half(a):
        if a < 30:
            return 3
        if a < 36:
            return 2
        if a < 52:
            return 4 if a >= 42 else 3
        return max(0, 4 - (a - 51) // 2)

    def blade(a, c):
        w = half(a)
        if abs(c) > w:
            return None
        if c == 0 and 27 <= a <= 48:
            return GOLD[3] if a % 8 else GOLD[4]
        if c == 0:
            return SILVER[4]
        if abs(c) == w:
            return SILVER[4] if c < 0 else SILVER[1]
        if abs(c) == 1 and 27 <= a <= 46:
            return SKY[3] if c < 0 else SKY[2]
        return SILVER[3] if c < 0 else SILVER[2]
    s.band(25, 61, blade, 1.0)
    # Alas: tres plumas por lado, escalonadas, abiertas hacia la punta.
    for side in (-1, 1):
        s.shape([(21, 2 * side), (27, 6 * side), (34, 12 * side), (27, 10 * side), (24, 9 * side)], WHITE, 1.6)
        s.shape([(19, 2 * side), (22, 7 * side), (27, 13 * side), (20, 9 * side)], WHITE, 1.9)
        s.shape([(17, 2 * side), (18, 6 * side), (20, 10 * side), (15, 6 * side)], WHITE, 2.2)
        s.shape([(18, side), (22, 6 * side), (26, 5 * side), (26, side)], GOLD, 2.4)
    s.shape([(17, -3), (26, -3), (26, 3), (17, 3)], GOLD, 2.4)
    gem(s, 22, 0, SKY, 3.4)
    grip(s, 9, 17, WHITE, GOLD)
    s.shape([(1, 0), (5, -4), (10, -1), (10, 1), (5, 4)], GOLD, 2.2)
    s.at(5, -1, SKY[4], 2.8)
    s.at(5, 1, SKY[2], 2.8)
    s.outline((30, 26, 52))
    s.put(27, 2, hx('ffffff'), 1.0)
    return s


# ---------------------------------------------------------------- hacha celestial
def battle_axe():
    s = Sprite()
    pole(s, 3, 55, WOOD, knots=(31,))
    wrap(s, 9, 19, SKY)
    s.shape([(1, -1), (5, -4), (8, -1), (6, 3), (3, 2)], GOLD, 2.2)
    # Hoja en media luna hacia el lado de la luz, con las dos puntas largas.
    s.shape([(38, -1), (33, -6), (24, -13), (29, -17), (37, -20), (43, -17), (48, -12), (53, -6), (47, -6), (46, -1)],
            SILVER, 1.2)
    # Filo blanco siguiendo la curva.
    for a, c in ((25, -13), (27, -15), (29, -15), (31, -17), (33, -17), (35, -19), (37, -19), (39, -19), (41, -17),
                 (43, -17), (45, -15), (47, -13), (49, -11), (51, -9), (52, -6)):
        s.at(a, c, SILVER[4], 0.7)
    # Incrustacion de oro y runa azul.
    s.shape([(37, -2), (34, -7), (37, -12), (44, -11), (43, -6), (46, -2)], GOLD, 1.8)
    for a, c in ((38, -8), (39, -9), (40, -8), (39, -7), (41, -7)):
        s.at(a, c, SKY[3], 2.0)
    # Pico trasero.
    s.shape([(39, 0), (43, 7), (42, 11), (46, 8), (48, 0)], SILVER, 1.3)
    s.shape([(36, -2), (50, -2), (50, 2), (36, 2)], GOLD, 2.4)
    gem(s, 43, 0, SKY, 3.2)
    s.shape([(52, -3), (60, 0), (52, 3)], SILVER, 1.4)
    # Cintas.
    for x, y, col in ((18, 16, 2), (19, 17, 3), (20, 17, 2), (21, 18, 2), (22, 19, 1), (18, 17, 1), (18, 18, 2),
                      (19, 19, 3), (19, 20, 2), (20, 21, 1)):
        s.put(x, y, SKY[col], 0.6)
    s.outline((34, 24, 44))
    return s


# ---------------------------------------------------------------- guadaña
def scythe():
    s = Sprite()
    pole(s, 2, 50, WOOD, knots=(21, 37))
    wrap(s, 7, 15, LEATHER)
    wrap(s, 27, 33, LEATHER)
    # Hoja ancha que sale de la punta y cae hacia la izquierda.
    s.shape([(50, 3), (57, 1), (56, -4), (50, -11), (42, -17), (33, -21), (23, -21), (31, -18), (37, -14), (42, -9),
             (44, -3)], IRON, 1.1)
    # Filo interior (el que corta) y lomo oscuro.
    for a, c in ((25, -21), (27, -19), (29, -19), (31, -17), (33, -17), (35, -15), (37, -13), (39, -11), (41, -9),
                 (43, -7), (44, -4)):
        s.at(a, c, IRON[4], 0.7)
        s.at(a + 1, c - 1, IRON[3], 0.9)
    for a, c in ((52, -4), (49, -9), (45, -13), (40, -16)):
        s.at(a, c, SOUL[3], 1.3)
        s.at(a + 1, c + 1, SOUL[1], 1.3)
    # Union: una calavera mordiendo la hoja.
    s.shape([(44, -2), (48, -4), (53, -2), (54, 2), (49, 4), (44, 2)], WHITE, 2.6)
    for a, c in ((49, -2), (51, 2)):
        s.at(a, c, hx('170a18'), 2.6)
    s.at(48, -2, SOUL[3], 2.8)
    s.at(46, 0, hx('3a2430'), 2.6)
    s.shape([(52, 2), (58, 6), (50, 5)], IRON, 1.6)
    s.shape([(0, 0), (4, -3), (6, 1), (3, 2)], IRON, 2.0)
    s.outline()
    for x, y, col in ((9, 7, 2), (10, 8, 1), (21, 13, 3), (7, 11, 1)):
        s.put(x, y, SOUL[col], 0.5)
    return s


# ---------------------------------------------------------------- lanza de sangre
def blood_lance():
    s = Sprite()
    pole(s, 2, 40, OBSID, knots=(17,))
    wrap(s, 9, 17, CRIM)
    s.shape([(0, 0), (4, -3), (7, 0), (4, 3)], CRIM, 2.2)

    def blade(a, c):
        w = 1 if a < 42 else min(4, (a - 40) // 2) if a < 50 else max(0, 4 - (a - 49) // 3)
        if abs(c) > w:
            return None
        if c == 0:
            return CRIM[4] if a % 9 < 4 else CRIM[3]
        if abs(c) == w:
            return CRIM[3] if c < 0 else CRIM[0]
        return CRIM[2] if c < 0 else CRIM[1]
    s.band(40, 62, blade, 1.2)
    # Aletas: sangre que se curva hacia atras como colmillos.
    s.shape([(42, -1), (40, -6), (33, -7), (37, -4), (38, -1)], CRIM, 1.4)
    s.shape([(44, 1), (41, 6), (36, 7), (39, 4), (40, 1)], CRIM, 1.4)
    s.shape([(36, -3), (42, -3), (42, 3), (36, 3)], IRON, 2.4)
    gem(s, 39, 0, CRIM, 3.0)
    s.outline((30, 6, 16))
    for x, y, col in ((30, 6, 3), (30, 7, 2), (23, 4, 2), (28, 11, 1)):
        s.put(x, y, CRIM[col], 0.8)
    return s


# ---------------------------------------------------------------- daga de sombra
def shadow_dagger():
    s = Sprite()

    def blade(a, c):
        # Hoja ondulada.
        bend = (0, 0, 1, 1, 1, 0, -1, -1, -1, 0, 0, 1)[(a - 27) // 2 % 12]
        d = c - bend
        w = 3 if a < 46 else max(0, 3 - (a - 45) // 3)
        if abs(d) > w:
            return None
        if d == -w:
            return VIOLET[4] if a % 14 < 8 else VIOLET[3]
        if d == 0:
            return VIOLET[2]
        return OBSID[2] if d < 0 else OBSID[1]
    s.band(27, 56, blade, 1.0)
    s.shape([(23, -2), (29, -7), (33, -7), (29, -4), (27, -1)], IRON, 2.0)
    s.shape([(23, 2), (25, 6), (20, 8), (21, 4), (20, 1)], IRON, 2.0)
    s.shape([(21, -3), (28, -3), (28, 3), (21, 3)], IRON, 2.2)
    gem(s, 25, 0, VIOLET, 3.0)
    grip(s, 13, 21, OBSID, VIOLET)
    s.shape([(5, 0), (9, -5), (14, -1), (14, 1), (9, 5)], IRON, 1.8)
    for a, c in ((9, -1), (10, 0), (9, 1), (8, 0)):
        x, y = (a + c) // 2, 31 - (a - c) // 2
        s.col.pop((x, y), None)
        s.depth.pop((x, y), None)
    s.outline()
    return s


# ---------------------------------------------------------------- baculos
def dark_staff():
    s = Sprite()
    pole(s, 2, 44, WOOD, depth=1.6, knots=(13, 29))
    s.band(4, 40, lambda a, c: WOOD[1] if (c == 1 and a % 14 < 5) or (c == -2 and (a + 7) % 16 < 4) else None, 1.2)
    wrap(s, 17, 25, CRIM)
    # Garra de tres dedos alrededor del orbe.
    s.shape([(40, -2), (44, -7), (52, -9), (58, -6), (54, -6), (50, -6), (47, -3), (45, -1)], OBSID, 2.0)
    s.shape([(40, 2), (44, 7), (52, 9), (58, 5), (54, 6), (50, 6), (47, 3), (45, 1)], OBSID, 2.0)
    s.shape([(46, -3), (50, -4), (56, -3), (59, 0), (56, 3), (50, 4), (46, 3)], CRIM, 3.0)
    for a, c, col in ((52, -2, 4), (53, -1, 3), (50, 0, 3), (54, 2, 0), (52, 2, 1), (49, -1, 4)):
        s.at(a, c, CRIM[col], 3.0)
    s.shape([(56, 1), (62, 0), (57, -2)], OBSID, 2.0)
    s.shape([(0, 0), (4, -2), (4, 2)], IRON, 1.8)
    s.outline()
    for x, y in ((24, 3), (30, 10), (20, 5)):
        s.put(x, y, CRIM[3], 0.5)
    return s


def divine_staff():
    s = Sprite()
    pole(s, 2, 40, WHITE, depth=1.6)
    for a in (8, 26, 36):
        s.shape([(a, -3), (a + 3, -3), (a + 3, 2), (a, 2)], GOLD, 2.2)
    wrap(s, 14, 20, SKY)
    s.shape([(0, 0), (5, -3), (7, 0), (5, 3)], GOLD, 2.2)
    # Aureola rota en dos medias lunas y un cristal suspendido.
    s.shape([(38, -1), (40, -7), (46, -10), (56, -9), (60, -5), (55, -7), (47, -7), (43, -5), (42, -1)], GOLD, 1.8)
    s.shape([(38, 1), (40, 7), (46, 10), (56, 9), (60, 5), (55, 7), (47, 7), (43, 5), (42, 1)], GOLD, 1.8)
    s.shape([(44, 0), (50, -4), (60, 0), (50, 4)], SKY, 2.8)
    for a, c, col in ((52, -2, 4), (50, -2, 4), (48, -1, 3), (54, 1, 1), (51, 1, 1), (53, 0, 3)):
        s.at(a, c, SKY[col], 2.8)
    s.shape([(36, -3), (40, -3), (40, 3), (36, 3)], GOLD, 2.6)
    s.outline((40, 30, 50))
    for x, y in ((31, 6), (25, 1), (19, 7)):
        s.put(x, y, SKY[4], 0.5)
    return s


def saint_staff():
    s = Sprite()
    pole(s, 2, 45, WOOD, depth=1.6, knots=(23,))
    wrap(s, 11, 19, WHITE)
    # Cayado curvo que se cierra sobre un farol.
    s.shape([(41, -2), (49, -3), (55, -1), (56, -5), (50, -11), (42, -13), (43, -9), (48, -8), (51, -5), (49, -2),
             (43, 2)], GOLD, 1.8)
    s.shape([(47, 1), (52, 2), (55, 5), (50, 4)], GOLD, 1.5)
    # Farol colgando (en pixeles rectos, porque cuelga a plomo).
    x0, y0 = 14, 6
    for dx, dy, col in ((1, 0, GOLD[2]), (0, 1, GOLD[3]), (1, 1, GOLD[4]), (2, 1, GOLD[1]),
                        (0, 2, GOLD[2]), (1, 2, hx('fffbe0')), (2, 2, GOLD[1]),
                        (0, 3, GOLD[2]), (1, 3, hx('ffe28a')), (2, 3, GOLD[1]),
                        (0, 4, GOLD[1]), (1, 4, GOLD[2]), (2, 4, GOLD[0])):
        s.put(x0 + dx, y0 + dy, col, 2.4)
    s.shape([(39, -2), (43, -2), (43, 2), (39, 2)], GOLD, 2.4)
    s.shape([(0, 0), (4, -2), (5, 1), (3, 2)], GOLD, 1.8)
    s.outline((40, 26, 30))
    for x, y, col in ((11, 19, 3), (11, 20, 2), (12, 21, 3), (12, 22, 1), (10, 21, 2), (10, 22, 3), (9, 23, 1)):
        s.put(x, y, WHITE[col], 0.6)
    return s


ALL = [('dark_sword', dark_sword, (7, 24), 1.3, 0.8), ('divine_sword', divine_sword, (6, 25), 1.3, 0.8),
       ('battle_axe', battle_axe, (7, 24), 1.45, 0.82), ('scythe', scythe, (10, 21), 1.6, 0.85, 5),
       ('blood_lance', blood_lance, (6, 25), 1.7, 0.85), ('shadow_dagger', shadow_dagger, (8, 23), 0.95, 0.72),
       ('dark_staff', dark_staff, (10, 21), 1.45, 0.8, -25), ('divine_staff', divine_staff, (9, 22), 1.45, 0.8, -25),
       ('saint_staff', saint_staff, (9, 22), 1.45, 0.8, -25)]

if __name__ == '__main__':
    images = []
    for name, build, hand, third, first, *angle in ALL:
        sprite = build()
        images.append(sprite.image())
        if '--write' in sys.argv:
            save_weapon(name, sprite, hand, third, first, *angle)
    if sys.argv[-1] != '--write' and len(sys.argv) > 1:
        preview(images, os.path.join(sys.argv[-1], 'armas.png'))
