"""Forja: armas y accesorios como modelos 3D parados, hechos de piezas.

El arma se dibuja en una grilla de celdas (x centrada en 0, y hacia arriba; 1 celda = media unidad de modelo).
Cada celda tiene color, grosor y marcas (brillo propio, destello, flotante). Ademas hay piezas giradas de verdad
(rombos, puas, plumas). De ahi salen el modelo JSON, la textura animada y la vista previa.
"""
import json
import math
import random

import numpy as np
from PIL import Image

from pixelkit import ASSETS, hx, rot_matrix

U = 0.5                 # unidades de modelo por celda
CW, CH = 64, 96         # lienzo en celdas (x de -32 a 31)
AT = 128                # lado de la textura
FRAMES = 16


def mix(a, b, k):
    return tuple(int(round(a[i] + (b[i] - a[i]) * k)) for i in range(3))


def tono(c, k):
    """Aclara (k>0) hacia marfil o oscurece (k<0) hacia violeta noche: nunca hacia blanco ni negro puros."""
    if k >= 0:
        return mix(c, (255, 252, 236), min(1.0, k))
    return mix(c, (18, 6, 34), min(1.0, -k))


def rampa(s):
    return [hx(c) for c in s.split()]


def grad(stops, t):
    t = max(0.0, min(1.0, t))
    for i in range(len(stops) - 1):
        a, ca = stops[i]
        b, cb = stops[i + 1]
        if t <= b:
            return mix(ca, cb, (t - a) / (b - a) if b > a else 0)
    return stops[-1][1]


def degradado(spec):
    """'0 1a0520 0.5 8a1030 1 ffd0a0' -> paradas."""
    p = spec.split()
    return [(float(p[i]), hx(p[i + 1])) for i in range(0, len(p), 2)]


def dentro(pts, x, y):
    hit = False
    for i in range(len(pts)):
        (xi, yi), (xj, yj) = pts[i], pts[i - 1]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
            hit = not hit
    return hit


class Celda:
    __slots__ = ('c', 'd', 'glow', 'shine', 'blink')

    def __init__(self, c, d, glow=False, shine=False, blink=None):
        self.c, self.d, self.glow, self.shine, self.blink = c, d, glow, shine, blink


class Pieza:
    """Caja girada alrededor del eje Z, con su propio dibujo de w x h celdas."""

    def __init__(self, cx, cy, w, h, ang, d, pix, glow=False):
        self.cx, self.cy, self.w, self.h, self.ang, self.d, self.pix, self.glow = cx, cy, w, h, ang, d, pix, glow


class Forja:
    def __init__(self, seed=7):
        self.g = {}
        self.piezas = []
        self.rnd = random.Random(seed)

    # ------------------------------------------------------------------ primitivas
    def celda(self, x, y, c, d=2, **kw):
        if -32 <= x < 32 and 0 <= y < CH:
            self.g[(x, y)] = Celda(c, d, **kw)

    def borrar(self, pts):
        for k in [k for k in self.g if dentro(pts, k[0] + 0.501, k[1] + 0.503)]:
            del self.g[k]

    def mascara(self, pts):
        xs, ys = [p[0] for p in pts], [p[1] for p in pts]
        return {(x, y) for x in range(int(min(xs)) - 1, int(max(xs)) + 2) for y in range(int(min(ys)) - 1, int(max(ys)) + 2)
                if dentro(pts, x + 0.501, y + 0.503)}

    def pintar(self, mask, color, d, **kw):
        for (x, y) in mask:
            self.celda(x, y, color(x, y) if callable(color) else color, d, **kw)

    def metal(self, pts, r, d=3, espejo=False, veta=True, **kw):
        """Pieza de metal con bisel: borde de arriba-izquierda claro, de abajo-derecha oscuro, interior en 2 tonos.
        r = [sombra, base, luz, brillo]. espejo: dibuja tambien la mitad reflejada en x."""
        masks = [self.mascara(pts)]
        if espejo:
            masks.append(self.mascara([(-x, y) for x, y in pts]))
        mask = set().union(*masks)
        for x, y in mask:
            arriba = (x, y + 1) not in mask
            izq = (x - 1, y) not in mask
            abajo = (x, y - 1) not in mask
            der = (x + 1, y) not in mask
            if arriba and izq:
                c = r[3]
            elif arriba or izq:
                c = r[2]
            elif abajo or der:
                c = r[0]
            else:
                c = r[1]
                if veta and (x + 1, y + 1) not in mask:
                    c = mix(r[1], r[0], 0.45)
                elif veta and (x - 1, y + 1) not in mask:
                    c = mix(r[1], r[2], 0.5)
            self.celda(x, y, c, d, **kw)
        return mask

    def hoja(self, perfil, colores, d=2, x0=0, filo=0.55, nucleo=-0.28, lomo=True, shine=True, glow=False, vetas=True):
        """perfil: [(y, izquierda, derecha)] medidos desde x0 (que puede ser funcion de y).
        colores: paradas de degradado de abajo (0) a la punta (1)."""
        ys = [p[0] for p in perfil]
        y0, y1 = ys[0], ys[-1]
        eje = x0 if callable(x0) else (lambda y: x0)
        filas = {}
        for y in range(int(y0), int(y1)):
            yc = y + 0.5
            for i in range(len(perfil) - 1):
                a, b = perfil[i], perfil[i + 1]
                if a[0] <= yc <= b[0]:
                    k = (yc - a[0]) / (b[0] - a[0])
                    l = a[1] + (b[1] - a[1]) * k
                    rr = a[2] + (b[2] - a[2]) * k
                    xa, xb = int(round(eje(yc) - l)), int(round(eje(yc) + rr))
                    if xb > xa:
                        filas[y] = (xa, xb)
        streak = {}
        for x in range(-32, 32):
            y = int(y0)
            while y < y1:
                largo = self.rnd.randint(4, 11)
                k = self.rnd.choice((0.0, 0.0, 0.0, 0.14, -0.12))
                for j in range(y, y + largo):
                    streak[(x, j)] = k if vetas else 0.0
                y += largo
        for y, (xa, xb) in filas.items():
            base = grad(colores, (y - y0) / max(1.0, y1 - y0 - 1))
            # banda entre tono y tono, mezclada en damero como el pixel art
            for x in range(xa, xb):
                t = (y - y0 + (0.9 if (x + y) % 2 else 0.0)) / max(1.0, y1 - y0 - 1)
                base = grad(colores, round(t * 11) / 11)
                izq, der = x - xa, xb - 1 - x
                arriba = (y + 1) not in filas or not (filas[y + 1][0] <= x < filas[y + 1][1])
                cen = x - int(math.floor(eje(y + 0.5)))
                if izq == 0 or arriba and x < eje(y):
                    c = tono(base, filo)
                elif der == 0 or arriba:
                    c = tono(base, filo * 0.45)
                elif izq == 1:
                    c = tono(base, 0.16 + streak[(x, y)])
                elif der == 1:
                    c = tono(base, -0.14 + streak[(x, y)])
                elif lomo and cen == -1:
                    c = tono(base, 0.22 + streak[(x, y)])
                elif lomo and cen == 0:
                    c = tono(base, nucleo - 0.14)
                else:
                    c = tono(base, (nucleo if cen >= 0 else nucleo * 0.45) + streak[(x, y)])
                self.celda(x, y, c, d, shine=shine, glow=glow)
        return filas

    def linea(self, puntos, color, ancho=1.0, solo=True, d=None, **kw):
        """Traza una quebrada. solo=True pinta unicamente sobre lo ya dibujado (vetas, filos, grietas)."""
        for i in range(len(puntos) - 1):
            a, b = np.array(puntos[i], float), np.array(puntos[i + 1], float)
            ab = b - a
            for x in range(int(min(a[0], b[0]) - ancho) - 1, int(max(a[0], b[0]) + ancho) + 2):
                for y in range(int(min(a[1], b[1]) - ancho) - 1, int(max(a[1], b[1]) + ancho) + 2):
                    q = np.array([x + 0.5, y + 0.5])
                    k = max(0.0, min(1.0, float((q - a) @ ab) / max(1e-9, float(ab @ ab))))
                    if np.hypot(*(q - a - ab * k)) > ancho / 2.0 + 0.05:
                        continue
                    viejo = self.g.get((x, y))
                    if solo and viejo is None:
                        continue
                    col = color(x, y) if callable(color) else color
                    self.celda(x, y, col, d if d is not None else viejo.d if viejo else 2, **kw)

    def placa(self, pts, colores, t, d=2, espejo=False, **kw):
        """Poligono macizo con degradado (t(x, y) entre 0 y 1) y bisel en el borde."""
        mask = self.mascara(pts)
        if espejo:
            mask |= self.mascara([(-x, y) for x, y in pts])
        for x, y in mask:
            base = grad(colores, round(max(0.0, min(1.0, t(x, y))) * 11 + (0.3 if (x + y) % 2 else -0.1)) / 11)
            if (x - 1, y) not in mask or (x, y + 1) not in mask:
                k = 0.5
            elif (x + 1, y) not in mask or (x, y - 1) not in mask:
                k = -0.42
            elif (x - 2, y) not in mask or (x, y + 2) not in mask:
                k = 0.18
            elif (x + 2, y) not in mask or (x, y - 2) not in mask:
                k = -0.18
            else:
                k = 0.0
            self.celda(x, y, tono(base, k), d, **kw)
        return mask

    def cerrar(self):
        """Tapa muescas y agujeros sueltos: ninguna celda vacia queda rodeada por tres lados."""
        while True:
            nuevos = {}
            for (x, y), cel in self.g.items():
                for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                    if q in self.g or q in nuevos:
                        continue
                    vec = [self.g[v] for v in ((q[0] + 1, q[1]), (q[0] - 1, q[1]), (q[0], q[1] + 1), (q[0], q[1] - 1))
                           if v in self.g and self.g[v].blink is None]
                    if len(vec) >= 3:
                        nuevos[q] = vec[0]
            if not nuevos:
                return
            for (x, y), cel in nuevos.items():
                self.celda(x, y, cel.c, cel.d, glow=cel.glow, shine=cel.shine)

    def mango(self, y0, y1, r, cinta, hw=2, d=3, paso=4, x0=0):
        for y in range(y0, y1):
            for x in range(x0 - hw, x0 + hw):
                vuelta = (y + (x - x0 + hw)) % paso
                base = cinta if vuelta == 0 else r
                k = 0.3 if x == x0 - hw else -0.35 if x == x0 + hw - 1 else 0.0
                if vuelta == paso - 1:
                    k -= 0.28
                self.celda(x, y, tono(base, k), d)

    def asta(self, puntos, r, ancho=3, d=3, grano=True):
        """Palo que sigue una linea quebrada [(x, y)]: madera, hueso o hierro. r = [sombra, base, luz]."""
        for i in range(len(puntos) - 1):
            (ax, ay), (bx, by) = puntos[i], puntos[i + 1]
            for y in range(int(ay), int(by)):
                k = (y + 0.5 - ay) / (by - ay)
                x = int(round(ax + (bx - ax) * k - ancho / 2))
                for j in range(ancho):
                    c = r[2] if j == 0 else r[0] if j == ancho - 1 else r[1]
                    if grano and self.rnd.random() < 0.13:
                        c = mix(c, r[0], 0.6)
                    self.celda(x + j, y, c, d)

    def banda(self, y, r, hw=3, alto=2, d=4, x0=0):
        for j in range(alto):
            for x in range(x0 - hw, x0 + hw):
                c = r[3] if x == x0 - hw else r[0] if x == x0 + hw - 1 else r[2] if j == alto - 1 else r[1]
                self.celda(x, y + j, c, d)

    def rombo(self, cx, cy, lado, r, d=4, ang=45, hueco=False, glow=False, centro=None):
        """Rombo (cubo girado). r = [sombra, base, luz, brillo]; centro = color de la gema del medio."""
        pix = {}
        for i in range(lado):
            for j in range(lado):
                borde_t, borde_l = j == 0, i == 0
                borde_b, borde_r = j == lado - 1, i == lado - 1
                if borde_t or borde_l:
                    c = r[3] if borde_t and borde_l else r[2]
                elif borde_b or borde_r:
                    c = r[0]
                else:
                    c = r[1]
                    if centro and lado > 2 and 1 <= i < lado - 1 and 1 <= j < lado - 1:
                        c = tono(centro, 0.55 if (i, j) == (1, 1) else 0.0 if i + j < lado else -0.3)
                pix[(i, j)] = c
        if hueco:
            m = max(1, lado // 4)
            for i in range(m + 1, lado - m - 1):
                for j in range(m + 1, lado - m - 1):
                    del pix[(i, j)]
        self.piezas.append(Pieza(cx, cy, lado, lado, ang, d, pix, glow))

    def pluma(self, cx, cy, largo, ancho, ang, r, d=2, glow=False):
        """Tira girada terminada en punta: plumas, puas, cuernos, llamas. Apunta en direccion ang (0 = derecha)."""
        giro = ((ang + 45) % 90) - 45
        giro = round(giro / 22.5) * 22.5
        cuarto = int(round((ang - giro) / 90.0)) % 4
        pix = {}
        dx, dy = math.cos(math.radians(ang)), math.sin(math.radians(ang))
        horizontal = cuarto in (0, 2)
        w, h = (largo, ancho) if horizontal else (ancho, largo)
        for i in range(w):
            for j in range(h):
                if horizontal:
                    s = i if cuarto == 0 else largo - 1 - i
                    q = j
                else:
                    s = (h - 1 - j) if cuarto == 1 else j
                    q = i
                t = s / max(1, largo - 1)
                medio = (ancho - 1) / 2.0
                tope = medio + 0.5 if t < 0.6 else (medio + 0.5) * max(0.25, 1 - (t - 0.6) / 0.4)
                if abs(q - medio) > tope:
                    continue
                c = r[3] if q == 0 or t > 0.85 else r[0] if q == ancho - 1 else r[2] if q < medio else r[1]
                pix[(i, j)] = c
        self.piezas.append(Pieza(cx + dx * largo / 2.0, cy + dy * largo / 2.0, w, h, giro, d, pix, glow))

    def gema(self, cx, cy, color, d=5, r=2):
        """Cabujon redondeado que brilla: cx, cy son la esquina central."""
        for x in range(cx - r, cx + r):
            for y in range(cy - r, cy + r):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                if abs(dx) + abs(dy) > r + 0.3:
                    continue
                k = 0.7 if (dx < 0 < dy and abs(dx) < 1 and abs(dy) < 1) else 0.2 if dx < 0 or dy > 0 else -0.35
                self.celda(x, y, tono(color, k), d, glow=True)

    def curva(self, puntos, anchos, colores, d=2, filo=1, **kw):
        """Hoja o garra que sigue una curva de Bezier. puntos de control, anchos a lo largo, degradado de la base a la
        punta. filo: +1 el borde afilado (claro) queda a la derecha del recorrido, -1 a la izquierda."""
        ctrl = np.array(puntos, float)
        ts = np.linspace(0, 1, 400)
        pts = []
        for t in ts:
            q = ctrl.copy()
            while len(q) > 1:
                q = q[:-1] * (1 - t) + q[1:] * t
            pts.append(q[0])
        pts = np.array(pts)
        der = np.gradient(pts, axis=0)
        der /= np.linalg.norm(der, axis=1)[:, None] + 1e-9
        anch = np.interp(ts, np.linspace(0, 1, len(anchos)), anchos)
        x0, y0 = pts.min(0) - max(anchos)
        x1, y1 = pts.max(0) + max(anchos)
        for x in range(int(x0) - 1, int(x1) + 2):
            for y in range(int(y0) - 1, int(y1) + 2):
                v = np.array([x + 0.5, y + 0.5]) - pts
                i = int(np.argmin((v ** 2).sum(1)))
                dist = float(np.hypot(*v[i]))
                medio = anch[i] / 2.0
                if dist > medio + 0.12:
                    continue
                lado = 1 if der[i][0] * v[i][1] - der[i][1] * v[i][0] < 0 else -1      # +1 = a la derecha
                k = (dist / max(0.5, medio)) * (1 if lado == filo else -1)
                base = grad(colores, round(ts[i] * 10 + (0.35 if (x + y) % 2 else 0)) / 10)
                k_tono = 0.6 if k > 0.6 else 0.22 if k > 0.15 else -0.12 if k > -0.55 else -0.45
                self.celda(x, y, tono(base, k_tono), d, **kw)

    def arco(self, cx, cy, radio, grosor, a0, a1, r, d=3, **kw):
        """Sector de anillo (angulos en grados, 0 = derecha, antihorario). r = [sombra, base, luz, brillo]."""
        for x in range(int(cx - radio - grosor), int(cx + radio + grosor) + 1):
            for y in range(int(cy - radio - grosor), int(cy + radio + grosor) + 1):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                dist = math.hypot(dx, dy)
                if abs(dist - radio) > grosor / 2.0:
                    continue
                ang = math.degrees(math.atan2(dy, dx))
                if not any(a0 <= a <= a1 for a in (ang - 360, ang, ang + 360)):
                    continue
                luz = (-dx + dy) / max(1.0, dist * 1.414)      # hacia arriba-izquierda
                fuera = dist >= radio
                k = luz if fuera else -luz
                c = r[3] if k > 0.75 else r[2] if k > 0.15 else r[1] if k > -0.6 else r[0]
                self.celda(x, y, c, d, **kw)

    def chispa(self, x, y, color, fase, d=1):
        """Pixel suelto que aparece y desaparece."""
        self.celda(x, y, color, d, glow=True, blink=fase)

    # ------------------------------------------------------------------ textura
    def _color(self, cel, x, y, f):
        """Color de la celda en el cuadro f de la animacion (None = transparente)."""
        if cel.blink is not None and (f + cel.blink) % FRAMES >= 7:
            return None
        c = cel.c
        if cel.shine:
            frente = f * 11 - 8
            dist = y + x * 0.7 - frente
            if 0 <= dist < 3:
                c = tono(c, 0.6)
            elif 3 <= dist < 6 or -3 <= dist < 0:
                c = tono(c, 0.25)
        if cel.glow and not cel.shine:
            c = tono(c, 0.16 * math.sin(2 * math.pi * (f / FRAMES) + y * 0.15))
        return c

    def _empaquetar(self):
        """Ubica las piezas giradas en la mitad derecha de la textura."""
        pos, x, y, alto = [], CW, 0, 0
        for p in self.piezas:
            if x + p.w + 1 > AT:
                x, y, alto = CW, y + alto + 1, 0
            assert y + p.h <= AT, 'no entran las piezas en la textura'
            pos.append((x, y))
            x += p.w + 1
            alto = max(alto, p.h)
        return pos

    def textura(self, frames=FRAMES):
        pos = self._empaquetar()
        out = Image.new('RGBA', (AT, AT * frames), (0, 0, 0, 0))
        px = out.load()
        for f in range(frames):
            for (x, y), cel in self.g.items():
                c = self._color(cel, x, y, f)
                if c:
                    px[x + 32, AT * f + CH - 1 - y] = c + (255,)
            for p, (ox, oy) in zip(self.piezas, pos):
                for (i, j), c in p.pix.items():
                    if p.glow:
                        c = tono(c, 0.16 * math.sin(2 * math.pi * f / FRAMES + i * 0.3))
                    px[ox + i, AT * f + oy + j] = c + (255,)
        return out, pos

    # ------------------------------------------------------------------ geometria
    def cajas(self):
        """[(x, y, w, h, d, glow)] uniendo celdas vecinas iguales."""
        left = {k: (c.d, c.glow) for k, c in self.g.items()}
        boxes = []
        for key in sorted(left, key=lambda k: (-k[1], k[0])):
            if key not in left:
                continue
            x, y = key
            v = left[key]
            w = 1
            while left.get((x + w, y)) == v:
                w += 1
            h = 1
            while all(left.get((x + i, y - h)) == v for i in range(w)):
                h += 1
            for i in range(w):
                for j in range(h):
                    del left[(x + i, y - j)]
            boxes.append((x, y - h + 1, w, h, v[0], v[1]))
        return boxes

    def modelo(self, nombre, pos):
        k = 16.0 / AT

        def uv(x0, y0, x1, y1, glow):
            face = {"uv": [round(x0 * k, 4), round(y0 * k, 4), round(x1 * k, 4), round(y1 * k, 4)], "texture": "#0"}
            if glow:
                face["forge_data"] = {"block_light": 15, "sky_light": 15}
            return face

        def mx(x):
            return round(8 + x * U, 4)

        def my(y):
            return round(-16 + y * U, 4)

        els = []
        for x, y, w, h, d, glow in self.cajas():
            t = d * U
            tx, ty = x + 32, CH - y - h
            faces = {"south": uv(tx, ty, tx + w, ty + h, glow), "north": uv(tx + w, ty, tx, ty + h, glow)}

            def abierto(cells):
                return any(p not in self.g or self.g[p].d < d or self.g[p].blink is not None for p in cells)
            if abierto([(x - 1, y + j) for j in range(h)]):
                faces["west"] = uv(tx, ty, tx + 1, ty + h, glow)
            if abierto([(x + w, y + j) for j in range(h)]):
                faces["east"] = uv(tx + w - 1, ty, tx + w, ty + h, glow)
            if abierto([(x + i, y + h) for i in range(w)]):
                faces["up"] = uv(tx, ty, tx + w, ty + 1, glow)
            if abierto([(x + i, y - 1) for i in range(w)]):
                faces["down"] = uv(tx, ty + h - 1, tx + w, ty + h, glow)
            els.append({"from": [mx(x), my(y), 8 - t / 2], "to": [mx(x + w), my(y + h), 8 + t / 2], "faces": faces})
        for n, (p, (ox, oy)) in enumerate(zip(self.piezas, pos)):
            t = p.d * U + 0.02 * (n % 5 + 1)          # grosores apenas distintos: nada parpadea al cruzarse
            faces = {"south": uv(ox, oy, ox + p.w, oy + p.h, p.glow), "north": uv(ox + p.w, oy, ox, oy + p.h, p.glow)}

            def lado(sel, fijo, vertical):
                cells = [c for c in p.pix if c[0 if vertical else 1] == fijo]
                if not cells:
                    return
                a = min(c[1 if vertical else 0] for c in cells)
                b = max(c[1 if vertical else 0] for c in cells) + 1
                faces[sel] = (uv(ox + fijo, oy + a, ox + fijo + 1, oy + b, p.glow) if vertical
                              else uv(ox + a, oy + fijo, ox + b, oy + fijo + 1, p.glow))
            if all((i, j) in p.pix for i in range(p.w) for j in range(p.h)):
                lado("west", 0, True)
                lado("east", p.w - 1, True)
                lado("up", 0, False)
                lado("down", p.h - 1, False)
            hw, hh = p.w * U / 2, p.h * U / 2
            ox_, oy_ = mx(p.cx), my(p.cy)
            el = {"from": [ox_ - hw, oy_ - hh, 8 - t / 2], "to": [ox_ + hw, oy_ + hh, 8 + t / 2], "faces": faces}
            if p.ang:
                el["rotation"] = {"origin": [ox_, oy_, 8], "axis": "z", "angle": p.ang}
            els.append(el)
        for e in els:
            for v in e["from"] + e["to"]:
                assert -16 <= v <= 32, (nombre, 'fuera de rango', e["from"], e["to"])
        return els

    def extremos(self):
        ys = [k[1] for k in self.g] + [p.cy + p.h / 2 for p in self.piezas] + [p.cy - p.h / 2 for p in self.piezas]
        xs = [k[0] for k in self.g] + [p.cx + p.w / 2 for p in self.piezas] + [p.cx - p.w / 2 for p in self.piezas]
        return min(xs), max(xs) + 1, min(ys), max(ys) + 1


# ---------------------------------------------------------------- como se sostiene
def pantalla(f, empuñadura, escala, angulo, escala1, gui=True):
    """Transformaciones de dibujo. empuñadura = y (celdas) donde agarra la mano; angulo como en held_display."""
    x0, x1, y0, y1 = f.extremos()
    centro = np.array([(x0 + x1) / 2 * U, -16 + (y0 + y1) / 2 * U - 8, 0.0])
    mano = np.array([0.0, -16 + empuñadura * U - 8, 0.0])
    vanilla = np.array([-5.0, -5.0, 0.0])
    # En primera persona un arma larga tapa la pantalla: se achica según su largo.
    escala1 = min(escala1, 14.0 / ((y1 - y0) * U), 0.4)  # tope: la daga se veia como un espadon
    out = {}
    for base, nombre, esc, rz, rz_v, tr, s0 in (('t', 'thirdperson', escala, angulo - 45, angulo, [0, 4.0, 0.5], 0.85),
                                                ('f', 'firstperson', escala1, -20, 25, [1.13, 3.2, 1.13], 0.68)):
        t = np.array(tr) + rot_matrix(0, -90, rz_v) @ (vanilla * s0) - rot_matrix(0, -90, rz) @ (mano * esc)
        if base == 'f':  # algo corrida al centro y girada para que se vea la cara del arma
            t = t + np.array([-2.6, 1.2, 0.0])
        t = [round(float(v), 3) for v in t]
        rot_y = -78 if base == 'f' else -90
        rz = -12 if base == 'f' else rz
        out[nombre + '_righthand'] = {"rotation": [0, rot_y, rz], "translation": t, "scale": [esc] * 3}
        out[nombre + '_lefthand'] = {"rotation": [0, -rot_y, -rz], "translation": t, "scale": [esc] * 3}
    # inventario: en diagonal, llenando la casilla
    ancho, alto = (x1 - x0) * U, (y1 - y0) * U
    diag = (ancho + alto) * 0.7071
    for nombre, ang, lugar, lado in (('gui', -45, 0, diag), ('ground', 0, 2.0, max(ancho, alto) * 2.0),
                                     ('fixed', -45, 0, diag)):
        esc = min(4.0, (15.6 if nombre != 'ground' else 16.0) / lado)
        if not gui and nombre == 'gui':
            ang, esc = 0, min(4.0, 15.4 / max(ancho, alto))
        t = -(rot_matrix(0, 0, ang) @ (centro * esc)) + np.array([0.0, lugar, 0.0])
        out[nombre] = {"rotation": [0, 0, ang], "translation": [round(float(v), 3) for v in t], "scale": [round(esc, 4)] * 3}
    out["head"] = {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [0.6] * 3}
    return out


def encuadrar(elements, display):
    """Primera persona: corre el arma para que no se corte a la derecha ni quede escondida abajo.
    Proyecta las esquinas del modelo como lo hace el juego (mano en 0.56 -0.52 -0.72, fov 70, 16:9)."""
    d = display['firstperson_righthand']
    rx, ry, rz = d['rotation']
    giro = rot_matrix(rx, 0, 0) @ rot_matrix(0, ry, 0) @ rot_matrix(0, 0, rz)
    pts = []
    for e in elements:
        for x in (e['from'][0], e['to'][0]):
            for y in (e['from'][1], e['to'][1]):
                for z in (e['from'][2], e['to'][2]):
                    pts.append((np.array([x, y, z]) / 16.0 - 0.5) * d['scale'][0])
    pts = np.array(pts) @ giro.T + np.array([0.56, -0.52, -0.72])
    foco = 0.5 / math.tan(math.radians(35))  # en alturas de pantalla
    t = np.array(d['translation'], float)

    def bordes():
        p = pts + t / 16.0
        p = p[p[:, 2] < -0.08]
        x = 0.5 + foco * p[:, 0] / -p[:, 2] / (16 / 9)
        y = 0.5 - foco * p[:, 1] / -p[:, 2]
        return x.max(), y.min()
    for _ in range(60):
        derecha, arriba = bordes()
        if derecha > 0.97:
            t[0] -= 0.25
        elif arriba > 0.55:  # armas cortas: que se vean enteras
            t[1] += 0.25
        else:
            break
    d['translation'] = [round(float(v), 3) for v in t]
    display['firstperson_lefthand'] = dict(display['firstperson_lefthand'], translation=d['translation'])


def guardar(nombre, f, display):
    f.cerrar()
    tex, pos = f.textura()
    tex.save(ASSETS + 'textures/item/%s.png' % nombre)
    with open(ASSETS + 'textures/item/%s.png.mcmeta' % nombre, 'w') as fh:
        json.dump({"animation": {"frametime": 2, "frames": list(range(FRAMES)) + [{"index": FRAMES - 1, "time": 30}]}}, fh)
    model = {"gui_light": "front", "textures": {"0": "heavenhell:item/" + nombre, "particle": "heavenhell:item/" + nombre},
             "elements": f.modelo(nombre, pos), "display": display}
    encuadrar(model["elements"], display)
    with open(ASSETS + 'models/item/%s.json' % nombre, 'w') as fh:
        json.dump(model, fh, separators=(',', ':'))
    return len(model["elements"])


# ---------------------------------------------------------------- vista previa (lee el mismo JSON que el juego)
CARAS = {  # esquinas (0/1 en x,y,z) en orden: arriba-izq, arriba-der, abajo-der, abajo-izq vistas desde afuera
    'south': [(0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)], 'north': [(1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)],
    'west': [(0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)], 'east': [(1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)],
    'up': [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)], 'down': [(0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)]}


def quads(elements, tex, xform):
    """Lista de (esquinas en mundo, uv en pixeles, textura, emisivo)."""
    out = []
    for e in elements:
        lo, hi = np.array(e['from'], float), np.array(e['to'], float)
        rot = e.get('rotation')
        for name, face in e['faces'].items():
            pts = []
            for c in CARAS[name]:
                p = lo + (hi - lo) * np.array(c)
                if rot:
                    o = np.array(rot['origin'], float)
                    p = o + rot_matrix(0, 0, rot['angle']) @ (p - o)
                pts.append(xform(p))
            u0, v0, u1, v1 = [v * tex.shape[1] / 16.0 for v in face['uv']]
            out.append((pts, [(u0, v0), (u1, v0), (u1, v1), (u0, v1)], tex, 'forge_data' in face))
    return out


def caja(lo, hi, color, xform):
    tex = np.zeros((4, 4, 4), np.uint8)
    tex[:, :] = tuple(color) + (255,)
    el = {'from': lo, 'to': hi, 'faces': {n: {'uv': [0, 0, 16, 16]} for n in CARAS}}
    return quads([el], tex, xform)


def render(qs, size, escala, centro, fondo=None):
    """Proyeccion ortografica con z-buffer; el mundo se mira desde +z."""
    w, h = size
    rgb = np.zeros((h, w, 4), np.uint8)
    if fondo:
        rgb[:] = fondo + (255,)
    z = np.full((h, w), -1e9)
    luz = np.array([-0.35, 0.55, 0.75])
    luz = luz / np.linalg.norm(luz)
    for pts, uvs, tex, emis in qs:
        p = np.array([[w / 2 + (q[0] - centro[0]) * escala, h / 2 - (q[1] - centro[1]) * escala, q[2]] for q in pts])
        e1, e2 = p[1, :2] - p[0, :2], p[3, :2] - p[0, :2]
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if det <= 1e-9:          # de espaldas o de canto
            continue
        n = np.cross(np.array(pts[3]) - np.array(pts[0]), np.array(pts[1]) - np.array(pts[0]))
        n = n / (np.linalg.norm(n) or 1)
        k = 1.0 if emis else 0.62 + 0.42 * max(0.0, float(n @ luz))
        x0, x1 = max(0, int(p[:, 0].min())), min(w, int(p[:, 0].max()) + 2)
        y0, y1 = max(0, int(p[:, 1].min())), min(h, int(p[:, 1].max()) + 2)
        if x0 >= x1 or y0 >= y1:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        dx, dy = gx - p[0, 0], gy - p[0, 1]
        s = (dx * e2[1] - dy * e2[0]) / det
        t = (dy * e1[0] - dx * e1[1]) / det
        m = (s >= -1e-6) & (s < 1) & (t >= -1e-6) & (t < 1)
        if not m.any():
            continue
        depth = p[0, 2] + s * (p[1, 2] - p[0, 2]) + t * (p[3, 2] - p[0, 2])
        u = uvs[0][0] + s * (uvs[1][0] - uvs[0][0])
        v = uvs[0][1] + t * (uvs[3][1] - uvs[0][1])
        th, tw = tex.shape[0], tex.shape[1]
        col = tex[np.clip(v.astype(int), 0, th - 1), np.clip(u.astype(int), 0, tw - 1)]
        m &= (col[:, :, 3] > 0) & (depth > z[y0:y1, x0:x1])
        z[y0:y1, x0:x1][m] = depth[m]
        out = np.clip(col[:, :, :3] * k, 0, 255).astype(np.uint8)
        rgb[y0:y1, x0:x1][m, :3] = out[m]
        rgb[y0:y1, x0:x1][m, 3] = 255
    return Image.fromarray(rgb)


def vista(nombre, size=(220, 620), escala=13.0, yaw=16, cuadro=12, alto_max=None):
    """El arma parada, levemente girada, como en una ficha de Blockbench."""
    model = json.load(open(ASSETS + 'models/item/%s.json' % nombre))
    full = np.array(Image.open(ASSETS + 'textures/item/%s.png' % nombre).convert('RGBA'))
    n = full.shape[1]
    tex = full[n * (cuadro % (full.shape[0] // n)):][:n]
    R = rot_matrix(-6, 0, 0) @ rot_matrix(0, -yaw, 0)
    ys = [v for e in model['elements'] for v in (e['from'][1], e['to'][1])]
    xs = [v for e in model['elements'] for v in (e['from'][0], e['to'][0])]
    c = np.array([(min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2, 8.0])
    esc = min(escala, (size[1] - 24) / (max(ys) - min(ys) + 1), (size[0] - 16) / (max(xs) - min(xs) + 1))
    return render(quads(model['elements'], tex, lambda p: R @ (p - c)), size, esc, (0, 0))


def lamina(imagenes, ruta, cols):
    """Fondo morado oscuro con sombra, para juzgar las siluetas."""
    w, h = imagenes[0].size
    rows = (len(imagenes) + cols - 1) // cols
    hoja = np.zeros((h * rows, w * cols, 3), float)
    yy, xx = np.mgrid[0:h * rows, 0:w * cols]
    d = np.hypot((xx - w * cols / 2) / (w * cols), (yy - h * rows / 2) / (h * rows))
    hoja[:] = np.array([88, 70, 88]) - d[..., None] * np.array([80, 66, 76])
    hoja = Image.fromarray(np.clip(hoja, 0, 255).astype(np.uint8)).convert('RGBA')
    for i, img in enumerate(imagenes):
        at = ((i % cols) * w, (i // cols) * h)
        sombra = Image.new('RGBA', img.size, (10, 4, 14, 0))
        sombra.putalpha(img.getchannel('A').point(lambda a: a * 2 // 5))
        hoja.alpha_composite(sombra, (at[0] + 8, at[1] + 9))
        hoja.alpha_composite(img, at)
    hoja.convert('RGB').save(ruta)


def en_mano(nombre, size=(360, 360), yaw=105, cuadro=12):
    """El arma en la mano de un muñeco, con las transformaciones de tercera persona del juego."""
    model = json.load(open(ASSETS + 'models/item/%s.json' % nombre))
    full = np.array(Image.open(ASSETS + 'textures/item/%s.png' % nombre).convert('RGBA'))
    n = full.shape[1]
    tex = full[n * (cuadro % (full.shape[0] // n)):][:n]
    disp = model['display']['thirdperson_righthand']
    R, T, S = rot_matrix(*disp['rotation']), np.array(disp['translation']) / 16, disp['scale'][0]
    arm, pivot = rot_matrix(-18, 0, 0), np.array([-5.0, 2.0, 0.0]) / 16
    view = rot_matrix(12, 0, 0) @ rot_matrix(0, yaw, 0)

    def world(q):
        return view @ (np.array([-q[0], -q[1] + 1.501, q[2]]) - np.array([0, 1.05, 0]))

    def item(p):
        q = T + R @ ((p / 16 - 0.5) * S) + np.array([1 / 16, 0.125, -0.625])
        return world(arm @ (rot_matrix(-90, 0, 0) @ (rot_matrix(0, 180, 0) @ q)) + pivot)

    def body(p):
        return world(p / 16)

    qs = []
    for lo, hi, col in (((-4, -8, -4), (4, 0, 4), (196, 150, 120)), ((-4, 0, -2), (4, 12, 2), (70, 110, 140)),
                        ((4, 0, -2), (8, 12, 2), (196, 150, 120)), ((-3.9, 12, -2), (0, 24, 2), (60, 60, 110)),
                        ((0, 12, -2), (3.9, 24, 2), (60, 60, 110))):
        qs += caja_mundo(lo, hi, col, body)
    qs += caja_mundo((-3, -2, -2), (1, 10, 2), (170, 128, 100), lambda p: world(arm @ (p / 16) + pivot))
    qs += quads(model['elements'], tex, item)
    return render(qs, size, size[1] / 2.9, (0, 0), fondo=(96, 104, 120))


def caja_mundo(lo, hi, color, xform):
    """Caja del muñeco: se prueban las dos orientaciones de cada cara porque su espacio esta reflejado."""
    out = caja(list(lo), list(hi), color, xform)
    return out + [([q[0][1], q[0][0], q[0][3], q[0][2]], q[1], q[2], q[3]) for q in out]
