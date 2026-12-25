"""Armas 32x32 por piezas: cada pieza es una forma con su material. El sombreado, la separacion entre
piezas y el contorno salen del motor; la forma, los colores y los detalles se dibujan a mano.

Coordenadas: a = avance por la diagonal (0 puño, 62 punta), c = a traves (negativo = arriba-izquierda).
Rampas de 5 tonos con giro de matiz: 0 contorno, 1 sombra, 2 base, 3 luz, 4 brillo.
Uso: python3 tools/items/pintadas.py <carpeta> [--write]"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pixelkit import ASSETS, Sprite, hx, held_display, rot_matrix  # noqa: E402


def R(s):
    return [hx(c) for c in s.split()]


CARMESI = R('2e0414 6e0a2c b4142e ee4238 ff9c6c')
BRASA = R('4a0c08 a82406 ee5a0c ffa41c fff27a')
ORO = R('45180a 92480c d8860e ffc425 fff3a0')
HIERRO = R('0e0a1c 211a38 3a3058 605282 9c8cc0')
ACERO = R('161a38 404c80 6c88bc a6d0ee f4fdff')
AZUR = R('08164a 0e449e 1a8ade 46d0ff dcfdff')
VIOLETA = R('1c0538 4a1280 8426c4 c250ee ffb4ff')
MAGENTA = R('32042e 7e0c60 c81c84 ff52a4 ffc0d8')
JADE = R('03262c 07605c 10a47e 46e68e dcffb8')
HUESO = R('38201e 76543e b4946c e6d4a4 fffbe0')
MARMOL = R('42305a 8e7ea8 c6bcd6 f0ecf4 ffffff')
MADERA = R('220c08 4c2012 783818 a85e24 d89244')
ROSA = R('4a0c32 9c2458 dc4c74 ff8a94 ffd4c4')


class Arma:
    def __init__(self):
        self.s = Sprite(32)
        self.pieza = {}
        self.ramp = {}
        self.n = 0

    def _pix(self, pts):
        out = set()
        for x, y, a, c in self.s.pixels():
            qa, qc = a + 0.011, c + 0.017
            hit = False
            for i in range(len(pts)):
                (ai, ci), (aj, cj) = pts[i], pts[i - 1]
                if (ci > qc) != (cj > qc) and qa < (aj - ai) * (qc - ci) / (cj - ci) + ai:
                    hit = not hit
            if hit:
                out.add((x, y))
        return out

    def forma(self, pts, ramp, depth=1.0, tono=None):
        """tono(a, c) -> indice de la rampa, (rampa, indice) o None para el bisel automatico."""
        inside = self._pix(pts)
        self.n += 1
        for x, y in inside:
            a, c = x + 31 - y, x - 31 + y
            t = tono(a, c) if tono else None
            r = ramp
            if isinstance(t, tuple):
                r, t = t
            if t is None:
                luz = (x - 1, y) not in inside or (x, y - 1) not in inside
                som = (x + 1, y) not in inside or (x, y + 1) not in inside
                t = 3 if luz and not som else 1 if som and not luz else 2
            self.s.put(x, y, r[t], depth)
            self.pieza[(x, y)] = self.n
            self.ramp[(x, y)] = r

    def punto(self, x, y, ramp, t, depth=None):
        self.s.put(x, y, ramp[t], depth)
        self.ramp[(x, y)] = ramp
        self.pieza.setdefault((x, y), self.n)

    def p(self, a, c, ramp, t, depth=None):
        if (a + c) % 2:
            a += 1
        self.punto((a + c) // 2, 31 - (a - c) // 2, ramp, t, depth)

    def gema(self, a, c, ramp, depth=3.0):
        """Gema de 3x3 con las esquinas cortadas, engarzada en oro."""
        x, y = (a + c) // 2, 31 - (a - c) // 2
        self.n += 1
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                if abs(dx) + abs(dy) <= 2:
                    if abs(dx) + abs(dy) == 2:
                        t = 3 if dx + dy < 0 else 1
                        self.punto(x + dx, y + dy, ORO, t, depth - 0.5)
                    else:
                        t = {(0, 0): 2, (-1, 0): 3, (0, -1): 3, (1, 0): 1, (0, 1): 1}[(dx, dy)]
                        self.punto(x + dx, y + dy, ramp, t, depth)
                    self.pieza[(x + dx, y + dy)] = self.n
        self.punto(x, y - 1, ramp, 4, depth)

    def fin(self):
        col = dict(self.s.col)
        # sombra donde una pieza posterior tapa a otra
        for (x, y), n in self.pieza.items():
            for q in ((x - 1, y), (x, y - 1)):
                if self.pieza.get(q, 0) > n:
                    col[(x, y)] = self.ramp[(x, y)][1 if self.s.col[(x, y)] != self.ramp[(x, y)][1] else 0]
        self.s.col = col
        nuevos = {}
        for x, y, _, _ in self.s.pixels():
            if (x, y) in col:
                continue
            cerca = [q for q in ((x + 1, y), (x, y + 1), (x - 1, y), (x, y - 1)) if q in col]
            if cerca:
                nuevos[(x, y)] = (self.ramp[cerca[0]][0], min(self.s.depth[q] for q in cerca))
        for q, (color, d) in nuevos.items():
            self.s.col[q] = color
            self.s.depth[q] = d
        return self.s


def mango(w, a0, a1, cuero, cinta):
    w.forma([(a0, -2.5), (a1, -2.5), (a1, 2.5), (a0, 2.5)], cuero, 1.5,
            lambda a, c: (cinta, 3 if c <= 0 else 1) if (a - c) % 6 < 2 else None)


def asta(w, a0, a1, ramp, nudos=()):
    w.forma([(a0, -1.5), (a1, -1.5), (a1, 1.5), (a0, 1.5)], ramp, 1.5, lambda a, c: 3 if c < 0 else 2 if c == 0 else 1)
    for k, r in nudos:
        w.forma([(k, -3.5), (k + 3, -3.5), (k + 3, 3.5), (k, 3.5)], r, 2.0)


# ---------------------------------------------------------------- las nueve
def espada_demoniaca():
    """Alfanje infernal: hoja que se ensancha, filo en brasas, lomo aserrado, cuernos y un ojo."""
    w = Arma()

    def hoja(a, c):
        if c <= -6 or (a >= 52 and c <= -3):
            return (BRASA, 4 if (a // 3) % 3 == 0 else 3)
        if c <= -4:
            return (BRASA, 2)
        if c in (0, 1) and 26 <= a <= 48:
            return (BRASA, 3 if (a // 4) % 2 else 2) if c == 0 else 0
        return 3 if c < -1 else 2 if c < 2 else 1
    w.forma([(21, -4), (34, -5.5), (44, -8.5), (52, -9.5), (60, -2.5), (61, 1), (53, 1.5), (55, 6.5), (47, 4), (45, 7.5),
             (39, 4), (36, 7), (31, 3.5), (21, 3.5)], CARMESI, 1.0, hoja)
    mango(w, 8, 18, HIERRO, CARMESI)
    for s in (-1, 1):
        w.forma([(17, 0), (22, s * 4), (24, s * 9), (31, s * 11), (26, s * 12.5), (18, s * 9), (14, s * 4)], HIERRO, 2.0)
        w.forma([(25, s * 9), (33, s * 11.5), (26, s * 12)], HUESO, 2.0)
    w.gema(19, 1, BRASA)
    w.forma([(0, 0), (5, -4.5), (10, 0), (5, 4.5)], ORO, 2.5)
    w.p(5, -1, CARMESI, 3, 2.5)
    return w.fin()


def espada_sagrada():
    """Mandoble del alba: hoja ancha de plata con nervio azur, alas de oro y zafiro."""
    w = Arma()

    def hoja(a, c):
        if -1 <= c <= 1 and a <= 50:
            return (AZUR, {-1: 4 if a % 10 < 4 else 3, 0: 2, 1: 1}[c])
        if abs(c) == 2 and a <= 50:
            return (ORO, 3 if c < 0 else 1)
        if c <= -4:
            return 4
        return 3 if c < 0 else 2 if c < 4 else 1
    w.forma([(20, -5.5), (50, -5.5), (62, 0), (50, 5.5), (20, 5.5)], ACERO, 1.0, hoja)
    mango(w, 8, 18, AZUR, ORO)
    for s in (-1, 1):
        w.forma([(15, 0), (18, s * 6), (21, s * 10), (30, s * 14), (24, s * 9.5), (30, s * 9.5), (24, s * 5),
                 (27, s * 3), (22, 0)], ORO, 2.0)
        w.forma([(21, s * 6), (26, s * 8), (22, s * 8.5)], MARMOL, 2.0)
    w.gema(19, 1, AZUR)
    w.forma([(0, 0), (4, -4.5), (10, -1), (10, 1), (4, 4.5)], ORO, 2.5)
    w.p(5, -1, AZUR, 3, 2.5)
    return w.fin()


def hacha():
    """Hacha de guerra: medialuna enorme de hierro con filo fundido, pua trasera y colgante."""
    w = Arma()
    asta(w, 3, 56, MADERA, ((3, ORO), (13, HIERRO), (24, HIERRO)))

    def filo(a, c):
        r = (a - 43) ** 2 / 2.2 + c * c
        if c <= -12 or (c <= -9 and (a <= 33 or a >= 53)):
            return (BRASA, 4 if c <= -15 else 3)
        if c <= -10 or (c <= -7 and (a <= 35 or a >= 51)):
            return (BRASA, 2)
        if r < 30:
            return 3
        return None
    w.forma([(40, -1), (34, -5), (27, -13), (33, -15.5), (39, -17.5), (47, -15), (55, -8.5), (58, -4), (51, -5), (48, -1)],
            HIERRO, 1.2, filo)
    w.forma([(41, 1), (44, 6), (41, 12), (49, 8), (54, 9), (50, 4), (49, 1)], HIERRO, 1.2)
    w.forma([(38, -3.5), (51, -3.5), (51, 3.5), (38, 3.5)], ORO, 2.0)
    w.forma([(55, -2), (58, -3), (62, 0), (58, 3), (55, 2)], HIERRO, 1.5)
    w.gema(45, -1, JADE)
    for a, c, t in ((36, 5, 3), (34, 6, 2), (32, 7, 3), (30, 7, 2), (28, 8, 1), (26, 8, 3)):
        w.p(a, c, CARMESI, t, 1.0)
        w.p(a + 1, c + 1, CARMESI, max(t - 1, 1), 1.0)
    return w.fin()


def guadana():
    """Guadaña espectral: hoja de jade que cae en gancho, calavera de hueso y asta de hierro."""
    w = Arma()
    asta(w, 2, 52, HIERRO, ((2, ORO), (16, JADE), (30, ORO)))

    interior = [(14, -13), (20, -14.5), (28, -14), (35, -12), (41, -9), (44, -5)]
    exterior = [(49, 1), (57, -3), (56, -9), (50, -15), (42, -19.5), (32, -21), (23, -19)]
    linea = sorted(interior)

    def hoja(a, c):
        d = None
        for (a0, c0), (a1, c1) in zip(linea, linea[1:]):
            if a0 <= a <= a1:
                d = (c0 + (c1 - c0) * (a - a0) / (a1 - a0)) - c   # distancia al filo interior
        if d is None:
            return None
        if d <= 2.2:
            return 4 if a % 5 < 2 else 3
        if d <= 3.8:
            return 1
        return None
    w.forma(exterior + interior, JADE, 1.0, hoja)
    w.forma([(50, 1), (57, 3), (55, 7), (52, 4), (48, 9), (47, 2)], JADE, 1.0)
    w.forma([(42, -2), (45, -5), (52, -5), (56, -1.5), (56, 1.5), (52, 5), (45, 5), (42, 2)], HUESO, 3.0)
    for a, c in ((49, -3), (50, -2), (49, 3), (50, 2)):
        w.p(a, c, HIERRO, 0, 3.0)
    w.p(52, -2, JADE, 3, 3.0)
    w.p(52, 2, JADE, 3, 3.0)
    for a in (44, 46):
        w.p(a, 0, HUESO, 0, 3.0)
    return w.fin()


def lanza():
    """Lanza de sangre: hoja larga de cristal carmesi, gavilanes en medialuna, oro y cinta."""
    w = Arma()
    asta(w, 3, 34, HIERRO, ((10, CARMESI), (22, ORO)))

    def punta(a, c):
        if c == 0 and 36 <= a <= 54:
            return (BRASA, 4 if 42 <= a <= 48 else 3)
        if c < 0:
            return 4 if c <= -3 and a % 8 < 3 else 3
        return 2 if c < 3 else 1
    w.forma([(32, 0), (36, -4), (42, -5.5), (50, -4), (62, 0), (50, 4), (42, 5.5), (36, 4)], CARMESI, 1.2, punta)
    for s_ in (-1, 1):
        w.forma([(28, s_ * 1), (31, s_ * 7), (38, s_ * 11), (47, s_ * 10), (39, s_ * 8), (35, s_ * 4), (34, s_ * 1)],
                ORO, 2.0)
    w.gema(33, 1, MAGENTA)
    for a_, c_, t in ((26, 4, 3), (24, 5, 2), (22, 5, 3), (20, 6, 2), (18, 7, 1)):
        w.p(a_, c_, CARMESI, t, 1.0)
        w.p(a_ + 1, c_ + 1, CARMESI, max(t - 1, 1), 1.0)
    w.forma([(0, 0), (4, -3.5), (7, 0), (4, 3.5)], ORO, 2.0)
    return w.fin()


def daga():
    """Daga de las sombras: hoja ondulada violeta, guarda en medialuna y amatista."""
    w = Arma()

    def hoja(a, c):
        centro = {0: 0, 1: -1, 2: -1, 3: 0, 4: 1, 5: 1}[((a - 26) // 3) % 6]
        d = c - centro
        if d == 0:
            return 4 if (a % 8) < 3 else 3
        return 3 if d < -1 else 2 if d < 2 else 1
    w.forma([(26, -4.5), (30, -6), (35, -3), (40, -5.5), (45, -3), (49, -4), (56, -0.5), (50, 2.5), (46, 4.5), (41, 2.5),
             (36, 5), (31, 3), (26, 4.5)], VIOLETA, 1.0, hoja)
    mango(w, 13, 23, HIERRO, MAGENTA)
    w.forma([(21, 0), (23, -5), (28, -8), (35, -9), (29, -11), (22, -9), (18, -3), (18, 3), (22, 9), (29, 11), (35, 9),
             (28, 8), (23, 5)], ACERO, 2.0)
    w.gema(23, -1, VIOLETA)
    w.forma([(6, 0), (10, -4.5), (15, 0), (10, 4.5)], ACERO, 2.0)
    w.p(10, 0, VIOLETA, 4, 2.0)
    return w.fin()


def orbe(w, a, c, r, ramp, depth=3.0):
    cx, cy = (a + c) / 2.0, 31 - (a - c) / 2.0
    w.n += 1
    for x in range(32):
        for y in range(32):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= r:
                l = ((x - cx + r * 0.38) ** 2 + (y - cy + r * 0.38) ** 2) ** 0.5
                t = 4 if l < r * 0.3 else 3 if l < r * 0.72 else 2 if l < r * 1.15 else 1
                w.punto(x, y, ramp, t, depth)
                w.pieza[(x, y)] = w.n


def baculo_oscuro():
    """Baculo del abismo: madera retorcida, garras de hueso que abrazan un orbe magenta."""
    w = Arma()

    def vetas(a, c):
        return 3 if (a // 4 + c) % 3 == 0 else 1 if c > 0 else 2
    w.forma([(3, -1.5), (14, -2.5), (24, -0.5), (34, -2.5), (42, -1.5), (42, 2), (34, 1), (24, 3), (14, 1), (3, 1.5)],
            MADERA, 1.5, vetas)
    for s in (-1, 1):
        w.forma([(38, s * 1), (44, s * 9), (52, s * 10.5), (60, s * 2), (53, s * 6.5), (47, s * 6), (44, s * 2)],
                HIERRO, 2.0)
        w.forma([(54, s * 4), (61, s * 1), (58, s * 5.5)], HUESO, 2.0)
    orbe(w, 49, 1, 4.3, MAGENTA)
    w.forma([(37, -3.5), (42, -3.5), (42, 3.5), (37, 3.5)], ORO, 2.0)
    w.forma([(1, 0), (4, -3.5), (7, 0), (4, 3.5)], HIERRO, 2.0)
    for a, c, t in ((36, 6, 3), (34, 7, 2), (32, 7, 1)):
        w.p(a, c, MAGENTA, t, 1.0)
    return w.fin()


def baculo_divino():
    """Baculo solar: aro de oro con rayos y un cristal azur flotando en el centro."""
    w = Arma()
    asta(w, 3, 38, MARMOL, ((3, ORO), (14, AZUR), (26, ORO)))
    for s in (-1, 1):
        w.forma([(36, s * 1), (41, s * 10), (50, s * 12), (60, s * 2), (60, 0), (55, s * 2), (50, s * 7.5),
                 (44, s * 6.5), (41, s * 1)], ORO, 2.0)
        w.forma([(49, s * 9), (55, s * 13), (53, s * 7)], ORO, 1.5)
        w.forma([(39, s * 6), (38, s * 13), (44, s * 9)], ORO, 1.5)
    w.forma([(57, -2), (62, 0), (57, 2)], ORO, 2.0)
    w.forma([(42, 0), (48, -4.5), (56, 0), (48, 4.5)], AZUR, 3.0,
            lambda a, c: 4 if c == -1 and 46 <= a <= 52 else 3 if c < 0 else 2 if c < 2 else 1)
    w.forma([(33, -3.5), (39, -3.5), (39, 3.5), (33, 3.5)], ORO, 2.0)
    return w.fin()


def baculo_santo():
    """Baculo de la vida: cayado de marmol en espiral, hojas de jade y una flor rosa."""
    w = Arma()
    asta(w, 3, 40, MARMOL, ((3, JADE), (20, ORO)))
    w.forma([(38, 1.5), (46, 7), (56, 5.5), (60, -1), (55, -9), (46, -10.5), (43, -6.5), (47, -4), (47, -7), (53, -6),
             (55.5, -1), (52, 2.5), (45, 2.5), (39, -2)], MARMOL, 1.5)
    for pts in ([(28, -2), (30, -8), (37, -11), (36, -5), (32, -2)], [(31, 2), (35, 9), (42, 11), (40, 5), (35, 2)],
                [(52, 6), (53, 10), (48, 11), (49, 7)]):
        w.forma(pts, JADE, 2.0)
    for a, c in ((31, -5), (33, -7), (35, -9), (35, 5), (37, 7), (39, 9)):
        w.p(a, c, JADE, 4, 2.0)
    for pts in ([(37, -2), (40, -6), (43, -3), (41, 0)], [(41, 0), (44, 3), (41, 6), (37, 3)],
                [(36, -1), (38, 2), (34, 4), (33, 0)]):
        w.forma(pts, ROSA, 2.5)
    w.gema(39, 1, ORO)
    w.forma([(0, 0), (4, -3.5), (7, 0), (4, 3.5)], ORO, 2.0)
    return w.fin()


ARMAS = {'dark_sword': espada_demoniaca, 'divine_sword': espada_sagrada, 'battle_axe': hacha, 'scythe': guadana,
         'blood_lance': lanza, 'shadow_dagger': daga, 'dark_staff': baculo_oscuro, 'divine_staff': baculo_divino,
         'saint_staff': baculo_santo}


# Puño (en coordenadas de 32), escala en tercera y primera persona, inclinacion.
MANO = {'dark_sword': ((7, 24), 1.3, 0.8, 55), 'divine_sword': ((7, 24), 1.3, 0.8, 55), 'battle_axe': ((7, 24), 1.4, 0.82, 55),
        'scythe': ((9, 22), 1.55, 0.85, 5), 'blood_lance': ((8, 23), 1.6, 0.85, 55), 'shadow_dagger': ((9, 22), 0.95, 0.72, 55),
        'dark_staff': ((10, 21), 1.4, 0.8, -25), 'divine_staff': ((10, 21), 1.4, 0.8, -25), 'saint_staff': ((10, 21), 1.4, 0.8, -25)}


def held(s, name, yaw=110, size=(330, 300)):
    """El arma en la mano, con las mismas transformaciones que usa el juego."""
    grip, third, first, angle = MANO[name]
    disp = held_display(grip, third, first, angle)['thirdperson_righthand']
    R, T, S = rot_matrix(*disp['rotation']), np.array(disp['translation']) / 16, disp['scale'][0]
    arm, pivot = rot_matrix(-18, 0, 0), np.array([-5.0, 2.0, 0.0]) / 16
    world = lambda q: np.array([-q[0], -q[1] + 1.501, q[2]])

    def item(p):
        q = T + R @ ((p / 16 - 0.5) * S) + np.array([1 / 16, 0.125, -0.625])
        return world(arm @ (rot_matrix(-90, 0, 0) @ (rot_matrix(0, 180, 0) @ q)) + pivot)

    body = lambda p: world(p / 16)
    polys = []

    def box(lo, hi, color, fn):
        lo, hi = np.array(lo, float), np.array(hi, float)
        for face in ([(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)], [(0, 0, 0), (0, 1, 0), (1, 1, 0), (1, 0, 0)],
                     [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)], [(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)],
                     [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)], [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)]):
            polys.append(([fn(lo + (hi - lo) * np.array(c)) for c in face], color))

    for lo, hi, col in (((-4, -8, -4), (4, 0, 4), (196, 150, 120)), ((-4, 0, -2), (4, 12, 2), (70, 110, 140)),
                        ((4, 0, -2), (8, 12, 2), (196, 150, 120)), ((-3.9, 12, -2), (0, 24, 2), (60, 60, 110)),
                        ((0, 12, -2), (3.9, 24, 2), (60, 60, 110))):
        box(lo, hi, col, body)
    box((-3, -2, -2), (1, 10, 2), (170, 128, 100), lambda p: world(arm @ (p / 16) + pivot))
    u = 16 / s.n
    for (x, y), color in s.col.items():
        d = s.depth[(x, y)] * u
        box((x * u, 16 - (y + 1) * u, 8 - d / 2), ((x + 1) * u, 16 - y * u, 8 + d / 2), color, item)
    view = rot_matrix(12, 0, 0) @ rot_matrix(0, yaw, 0)
    order = []
    for pts, col in polys:
        v = [view @ (p - np.array([0, 1.0, 0])) for p in pts]
        n = np.cross(v[1] - v[0], v[2] - v[0])
        n = n / (np.linalg.norm(n) or 1)
        light = 0.65 + 0.35 * abs(float(n @ np.array([0.3, 0.7, 0.65])))
        order.append((sum(p[2] for p in v) / 4, [(size[0] * 0.66 + p[0] * 95, size[1] / 2 - p[1] * 95) for p in v],
                      tuple(int(c * light) for c in col)))
    img = Image.new('RGB', size, (96, 104, 120))
    draw = ImageDraw.Draw(img)
    for _, xy, col in sorted(order, key=lambda o: o[0]):
        draw.polygon(xy, fill=col)
    return img


def guardar(name, s, assets):
    grip, third, first, angle = MANO[name]
    s.image().save(assets + 'textures/item/%s.png' % name)
    model = {"gui_light": "front", "textures": {"0": "heavenhell:item/" + name, "particle": "heavenhell:item/" + name},
             "elements": s.elements(), "display": held_display(grip, third, first, angle)}
    json.dump(model, open(assets + 'models/item/%s.json' % name, 'w'), separators=(',', ':'))


def main(out, write):
    hoja = Image.new('RGB', (960, 960), (86, 80, 80))
    mano = Image.new('RGB', (990, 900), (96, 104, 120))
    for i, (name, fn) in enumerate(ARMAS.items()):
        s = fn()
        x, y = (i % 3) * 320, (i // 3) * 320
        big = s.image().resize((288, 288), Image.NEAREST)
        hoja.paste(big, (x + 16, y + 20), big)
        small = s.image().resize((48, 48), Image.NEAREST)
        hoja.paste(small, (x + 4, y + 4), small)
        mano.paste(held(s, name), ((i % 3) * 330, (i // 3) * 300))
        if write:
            guardar(name, s, ASSETS)
    hoja.save(os.path.join(out, 'Armas nuevas.png'))
    mano.save(os.path.join(out, 'Armas en la mano.png'))


if __name__ == '__main__':
    main(sys.argv[1], '--write' in sys.argv)
