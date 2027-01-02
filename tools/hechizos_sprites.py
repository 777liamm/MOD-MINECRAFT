"""Sprites animados de la magia del Mago, en píxel art de bordes duros.

Cada hoja es una tira vertical de cuadros. Los colores salen de una rampa corta por elemento (oscuro → blanco) y las
formas se definen a mano (lenguas de fuego, esquirlas, estrellas, runas), sin ruido ni suavizado.
Uso: python3 tools/hechizos_sprites.py <carpeta de vista previa> [--write]
"""
import math
import sys
from PIL import Image

OUT = 'src/main/resources/assets/heavenhell/textures/vfx/'


def rgb(h):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


# índice 0 = borde oscuro … 4 = centro blanco
RAMP = {
    'arcane': [rgb(x) for x in ('0e3a40', '1d7680', '48c0c0', 'bff6ee', 'ffffff')],
    'fire': [rgb(x) for x in ('8c1606', 'd93a0a', 'ff7a12', 'ffc02e', 'fff6b8')],
    'ice': [rgb(x) for x in ('1d4f8c', '3a8fd0', '74ccf0', 'c2f0ff', 'ffffff')],
    'wind': [rgb(x) for x in ('2e7a5e', '57b98c', '98e6bd', 'd4fbe4', 'ffffff')],
    'water': [rgb(x) for x in ('0c3478', '1666c0', '2ea6ea', '93e2ff', 'f4fdff')],
}
RAMP.update({
    'holy': [rgb(x) for x in ('9a6410', 'e0a422', 'ffd552', 'fff0ac', 'ffffff')],
    'umbra': [rgb(x) for x in ('300a44', '671578', 'ab2670', 'f2506c', 'ffd8de')],
    'soul': [rgb(x) for x in ('0a3e3a', '12745f', '25bc8c', '8cf4c6', 'f2fff8')],
    'blood': [rgb(x) for x in ('3c0309', '780510', 'ba1020', 'f23a40', 'ffc4bc')],
    'abyss': [rgb(x) for x in ('150a30', '3a1c78', '6a3cd0', 'a888ff', 'eee4ff')],
    'steel': [rgb(x) for x in ('2e405a', '5c7ca4', '98c0de', 'daf2ff', 'ffffff')],
    # aura del cuerpo: ámbar cálido con centro casi blanco
    'aura': [rgb(x) for x in ('5a2408', 'a8521a', 'e8953a', 'ffd9a0', 'fffaf0')],
    # rayo: borde violeta, cuerpo amarillo limón y centro blanco
    'lightning': [rgb(x) for x in ('4a1f80', '9a62e8', 'ffdf3a', 'fff7b0', 'ffffff')],
})
# llamas demoníacas: filo encendido y corazón negro
VOID = [rgb(x) for x in ('d8306a', '8c1a74', '50105c', '26083a', '0a0210')]
SMOKE = [rgb(x) for x in ('1c1418', '33262a', '4d3c3e', '6b5656', '8a7370')]


def blank(w, h):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))


def put(im, x, y, col):
    x, y = int(x), int(y)
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), col)


def field(w, h, fn):
    """fn(x, y) devuelve el nivel 0..4 o None."""
    im = blank(w, h)
    for y in range(h):
        for x in range(w):
            lv = fn(x + 0.5, y + 0.5)
            if lv is not None:
                im.putpixel((x, y), lv)
    return im


def sheet(frames):
    w, h = frames[0].size
    s = blank(w, h * len(frames))
    for i, f in enumerate(frames):
        s.paste(f, (0, i * h))
    return s


def level(t, ramp):
    """t>0 adentro de la forma; cuanto mayor, más al centro."""
    if t <= 0:
        return None
    return ramp[min(4, int(t * 5))]


# ------------------------------------------------------------------ fuego

def flame_frame(f, n, ramp):
    w, h = 24, 40
    ph = f / n * math.tau

    def fn(x, y):
        v = 1 - y / h                       # 0 abajo, 1 arriba
        sway = math.sin(v * 6.5 - ph) * 3.2 * v + math.sin(v * 12 - ph * 2) * 1.1 * v
        base = math.sin(min(1.0, v / 0.22) * math.pi / 2)
        half = 10.5 * base * max(0.0, 1 - v) ** 0.72
        half *= 1 + 0.22 * math.sin(v * 17 - ph * 3)
        if half <= 0.3:
            return None
        d = abs(x - w / 2 - sway) / half
        if d >= 1:
            return None
        return ramp[min(4, int(((1 - d) * 0.8 + (1 - v) * 0.55) * 4.2 - 0.3))] if (1 - d) * 0.8 + (1 - v) * 0.55 > 0.07 else ramp[0]

    im = field(w, h, fn)
    for k in range(3):                       # chispas que se desprenden y suben
        t = (f / n + k / 3) % 1
        x = w / 2 + math.sin(k * 2.4 + ph) * (4 + 5 * t)
        y = h * 0.55 - t * h * 0.55
        col = ramp[3 if t < 0.4 else 2 if t < 0.7 else 1]
        put(im, x, y, col)
        if t < 0.5:
            put(im, x, y + 1, col)
    return im


def orb_frame(f, n, ramp, spikes, twist):
    """Núcleo de un proyectil: corazón blanco y llamas/filos que giran alrededor."""
    ph = f / n

    def fn(x, y):
        dx, dy = x - 16, y - 16
        r = math.hypot(dx, dy)
        a = math.atan2(dy, dx)
        arm = max(0.0, math.cos((a + r * twist - ph * math.tau / spikes) * spikes)) ** 3
        edge = 8.2 + 6.6 * arm
        if r >= edge:
            return None
        t = 1 - r / edge
        if r < 4.2:
            return ramp[4]
        if r < 6.4:
            return ramp[3]
        return ramp[min(3, int(t * 6))]

    return field(32, 32, fn)


def tail_frame(f, n, ramp):
    """Cola de un proyectil (cabeza a la derecha): lenguas que se deshacen hacia la izquierda."""
    w, h = 48, 20
    ph = f / n * math.tau

    def fn(x, y):
        u = x / w                              # 0 punta de la cola, 1 cabeza
        half = 8.6 * u ** 1.2
        best = None
        for k, (off, wid, amp) in enumerate(((0.0, 0.62, 1.4), (-0.62, 0.34, 2.6), (0.62, 0.34, 2.6))):
            cy = h / 2 + off * half + math.sin(u * 10 - ph + k * 2.1) * amp * (1 - u)
            hw = half * wid * (1 + 0.3 * math.sin(u * 21 - ph * 2 + k))
            if hw > 0.4 and abs(y - cy) < hw:
                t = (1 - abs(y - cy) / hw) * 0.55 + u * 0.55 - 0.12
                lv = max(0, min(4, int(t * 5)))
                best = lv if best is None else max(best, lv)
        if best is None:
            return None
        if u < 0.28 and int(x + f * 3) % 5 < 2:      # la punta se corta en jirones
            return None
        return ramp[best]

    return field(w, h, fn)


def burst_frame(f, n, ramp, smoke=True, petals=11):
    """Explosión: destello, corona de lóbulos que se abre y se ahueca, y al final humo."""
    t = f / (n - 1)
    out = 1 - (1 - t) ** 2.2
    im = blank(64, 64)

    def disc(cx, cy, r, col):
        for y in range(int(cy - r) - 1, int(cy + r) + 2):
            for x in range(int(cx - r) - 1, int(cx + r) + 2):
                if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r:
                    put(im, x, y, col)

    if f == 0:
        disc(32, 32, 13, ramp[3])
        disc(32, 32, 9, ramp[4])
        for k in range(8):
            a = k * math.tau / 8
            for s in range(10, 30 if k % 2 == 0 else 22):
                put(im, 32 + math.cos(a) * s, 32 + math.sin(a) * s, ramp[4])
        return im
    lobes = []
    for k in range(petals):
        a = k * math.tau / petals + (0.35 if k % 2 else 0.0)
        reach = (8 + 19 * out) * (1.0 if k % 3 else 0.82)
        size = (8.5 - 5.5 * t) * (1.0 if k % 2 else 1.25)
        lobes.append((32 + math.cos(a) * reach * (1.0), 32 + math.sin(a) * reach, size, a))
    if smoke and t > 0.45:
        for cx, cy, size, a in lobes[::2]:
            disc(cx - math.cos(a) * 4, cy - math.sin(a) * 4 - 3 * t, size * 1.15, SMOKE[1])
            disc(cx - math.cos(a) * 5, cy - math.sin(a) * 5 - 3 * t - 1, size * 0.7, SMOKE[2])
    heat = 1 - t
    for k in range(petals):                     # corona interior: tapa los huecos entre lóbulos
        a = (k + 0.5) * math.tau / petals
        reach = (4 + 15 * out)
        size = 7.5 - 8.5 * t
        if size > 0.8:
            lobes.append((32 + math.cos(a) * reach, 32 + math.sin(a) * reach, size, a))
    layers = [(1.0, 0), (0.78, 1), (0.56, 2), (0.36, 3), (0.18, 4)]
    for scale, lv in layers:
        if lv > 4 * heat + 1.2:
            break
        for cx, cy, size, a in lobes:
            disc(cx - math.cos(a) * (1 - scale) * 3, cy - math.sin(a) * (1 - scale) * 3, size * scale, ramp[lv])
        if t < 0.35:
            disc(32, 32, (14 - 20 * t) * scale + 4, ramp[min(4, lv + 1)])
    return im


def smoke_frame(f, n):
    t = f / (n - 1)
    im = blank(32, 32)
    for k, (ox, oy, r) in enumerate(((0, 2, 8), (-6, -1, 5.5), (6, 0, 6), (1, -6, 5), (-3, 6, 4.5))):
        rr = r * (1 + 0.5 * t) * (1 - max(0.0, t - 0.55) * 1.7)
        cx, cy = 16 + ox * (1 + 0.7 * t), 18 + oy * (1 + 0.5 * t) - 7 * t
        for y in range(32):
            for x in range(32):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if d <= rr:
                    lit = (x + 0.5 - cx) * -0.5 + (y + 0.5 - cy) * -0.9
                    put(im, x, y, SMOKE[3 if lit > rr * 0.45 else 2 if lit > -rr * 0.2 else 1])
    return im


# ------------------------------------------------------------------ arcano / destellos

def star_frame(f, n, ramp):
    """Impacto: estrella de cuatro puntas que estalla, con un aro que se abre."""
    t = f / (n - 1)

    def fn(x, y):
        dx, dy = x - 32, y - 32
        r = math.hypot(dx, dy)
        ring = 9 + 21 * (1 - (1 - t) ** 2)
        reach = 30 * (1 - t) + 4
        thick = 7.5 * (1 - t) ** 1.4 + 0.6
        best = None
        for ang, size in ((0.0, 1.0), (math.pi / 4, 0.55)):
            u = dx * math.cos(ang) + dy * math.sin(ang)
            v = -dx * math.sin(ang) + dy * math.cos(ang)
            for a, b in ((u, v), (v, u)):
                if abs(a) < reach * size:
                    w = thick * size * (1 - abs(a) / (reach * size)) ** 1.5
                    if abs(b) < w:
                        lv = min(4, int((1 - abs(b) / w) * 3 + (1 - r / 32) * 2.6))
                        best = lv if best is None else max(best, lv)
        width = 3.2 * (1 - t) + 0.5
        if best is None and abs(r - ring) < width and t > 0.05:
            if t > 0.6 and int((math.atan2(dy, dx) + math.pi) * 14 / math.pi) % 3 == 0:
                return None
            best = 3 if abs(r - ring) < width * 0.4 else 1
        return None if best is None else ramp[max(0, best)]

    return field(64, 64, fn)


def spark_frame(f, ramp):
    im = blank(9, 9)
    size = (4, 3, 2, 1)[f]
    for s in range(1, size + 1):
        col = ramp[4 if s == 0 else 3 if s <= size / 2 else 2]
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            put(im, 4 + dx * s, 4 + dy * s, col)
    put(im, 4, 4, ramp[4])
    if size > 2:
        for dx, dy in ((1, 1), (-1, -1), (1, -1), (-1, 1)):
            put(im, 4 + dx, 4 + dy, ramp[3])
    return im


def halo_frame(ramp):
    """Resplandor redondo en muchos escalones finos (se dibuja sumando luz, así que va oscuro)."""
    def fn(x, y):
        r = math.hypot(x - 32, y - 32) / 31
        if r >= 1:
            return None
        step = int((1 - r) ** 1.7 * 14) / 14
        col = ramp[1] if r > 0.55 else ramp[2] if r > 0.28 else ramp[3]
        k = 0.62 * step
        return (int(col[0] * k), int(col[1] * k), int(col[2] * k), 255)
    return field(64, 64, fn)


# ------------------------------------------------------------------ hielo / viento / agua

def crystal_texture():
    """Cara de cristal: facetas largas con un filo claro y brillos puntuales."""
    ramp = RAMP['ice']
    im = blank(16, 32)
    for y in range(32):
        for x in range(16):
            v = y + (x * 0.9 if x < 8 else (15 - x) * 0.9)
            lv = 1 if v > 30 else 2 if v > 17 else 3
            if x in (0, 15):
                lv = 4
            elif x in (7,):
                lv = min(4, lv + 1)
            elif x == 8:
                lv = max(0, lv - 1)
            im.putpixel((x, y), ramp[lv])
    for x0, y0, ln in ((3, 6, 5), (11, 13, 7), (4, 21, 4), (12, 3, 3)):
        for i in range(ln):
            put(im, x0 + i // 3, y0 + i, ramp[4])
    return im


def frost_frame(f, n):
    """Escarcha que estalla: agujas de hielo con barbas."""
    ramp = RAMP['ice']
    t = f / (n - 1)
    grow = 1 - (1 - min(1.0, t * 1.8)) ** 2
    fade = max(0.0, (t - 0.45) / 0.55)
    im = blank(64, 64)
    for k in range(10):
        a = k * math.tau / 10 + 0.2
        ln = (29 if k % 2 == 0 else 19) * grow
        start = 3 + fade * ln * 0.85
        for s in range(int(start), int(ln)):
            w = 2.4 * (1 - s / max(1.0, ln))
            for o in range(-int(w), int(w) + 1):
                col = ramp[4 if o == 0 else 2]
                put(im, 32 + math.cos(a) * s - math.sin(a) * o, 32 + math.sin(a) * s + math.cos(a) * o, col)
            if k % 2 == 0 and s % 7 == 4:
                for side in (-1, 1):
                    for b in range(1, 6):
                        ang = a + side * 0.75
                        put(im, 32 + math.cos(a) * s + math.cos(ang) * b, 32 + math.sin(a) * s + math.sin(ang) * b, ramp[3 if b < 4 else 1])
    if f < 2:
        for y in range(64):
            for x in range(64):
                if abs(x - 32) + abs(y - 32) < 9 - f * 3:
                    put(im, x, y, ramp[4])
    return im


def flake_frame(f):
    ramp = RAMP['ice']
    im = blank(11, 11)
    arm = 4 if f % 2 == 0 else 3
    dirs = ((1, 0), (0, 1), (1, 1), (1, -1))
    for i, (dx, dy) in enumerate(dirs):
        ln = arm if (i < 2) == (f < 2) else arm - 2
        for s in range(-ln, ln + 1):
            put(im, 5 + dx * s, 5 + dy * s, ramp[4 if abs(s) < 2 else 2])
    return im


def crescent_frame(f, n):
    """Tajo de viento: media luna fina con estrías (la punta convexa mira hacia arriba de la textura)."""
    ramp = RAMP['wind']
    ph = f / n

    def fn(x, y):
        outer = math.hypot(x - 32, y - 40) - 33
        inner = math.hypot(x - 32, y - 52) - 36
        if outer > 0 or inner < 0 or y > 30:
            return None
        depth = min(-outer, inner)
        streak = ((x * 0.11 + (y - 7) * 0.02 - ph) % 1.0)
        lv = 4 if -outer < 1.7 else 3 if depth > 2.5 and streak < 0.45 else 2 if streak < 0.75 else 1
        if abs(x - 32) > 22 and streak > 0.6:
            return None
        return ramp[lv]

    return field(64, 32, fn)


def streak_texture():
    """Cinta de viento que se repite: hilos de distinto largo."""
    ramp = RAMP['wind']
    im = blank(64, 12)
    for y, x0, ln, lv in ((5, 0, 44, 4), (6, 6, 46, 3), (4, 12, 30, 3), (2, 34, 24, 2), (8, 40, 30, 2), (9, 4, 18, 1), (1, 8, 14, 1),
                          (7, 24, 30, 3), (3, 48, 24, 1), (10, 30, 16, 1)):
        for i in range(ln):
            col = ramp[max(0, lv - (2 if i < ln * 0.18 or i > ln * 0.85 else 0))]
            put(im, (x0 + i) % 64, y, col)
    return im


def water_frame(f, n):
    """Cinta de agua que corre: cuerpo azul, vetas claras y espuma en el borde de arriba."""
    ramp = RAMP['water']
    ph = f / n * math.tau

    def fn(x, y):
        u = x / 32 * math.tau
        crest = 2.4 + 1.8 * math.sin(u + ph) + 0.8 * math.sin(u * 3 - ph)
        if y < crest:
            return None
        if y < crest + 1.6:
            return ramp[4]
        if y < crest + 3.2:
            return ramp[3]
        vein = math.sin(u * 2 - ph + y * 0.55) + math.sin(u - ph * 2 - y * 0.3)
        if vein > 1.35:
            return ramp[3]
        return ramp[2 if y < 13 else 1 if y < 19 else 0]

    return field(32, 24, fn)


def splash_frame(f, n):
    ramp = RAMP['water']
    t = f / (n - 1)
    im = blank(48, 48)
    for k in range(13):
        a = -math.pi * (0.08 + 0.84 * k / 12)
        speed = 26 if k % 2 == 0 else 18
        for back in range(7, -1, -1):
            tt = max(0.0, t - back * 0.035)
            x = 24 + math.cos(a) * speed * tt
            y = 38 + math.sin(a) * speed * tt * 1.45 + 26 * tt * tt
            r = max(0, int((2.6 - back * 0.35) * (1 - t * 0.6)))
            col = ramp[4 if back == 0 else 3 if back < 3 else 2]
            for dy in range(-r, r + 1):
                for dx in range(-r, r + 1):
                    if dx * dx + dy * dy <= r * r:
                        put(im, x + dx, y + dy, col)
    if t < 0.5:
        for x in range(48):
            h = int((9 - 16 * t) * max(0.0, 1 - ((x - 24) / (8 + 22 * t)) ** 2))
            for y in range(h):
                put(im, x, 40 - y, ramp[4 if y >= h - 1 else 2])
    return im


def rock_texture():
    """Roca del meteoro: piedra oscura con grietas de lava dibujadas a mano."""
    base = [rgb(x) for x in ('160b0c', '2a1412', '40201a', '5c2e22')]
    im = blank(32, 32)
    for y in range(32):
        for x in range(32):
            im.putpixel((x, y), base[1])
    for cx, cy, r, lv in ((6, 5, 5, 2), (22, 8, 6, 0), (13, 18, 7, 2), (27, 24, 6, 2), (4, 26, 5, 0), (18, 29, 4, 3), (16, 3, 3, 3), (9, 11, 3, 0)):
        for y in range(-r, r + 1):
            for x in range(-r, r + 1):
                if abs(x) + abs(y) * 1.2 <= r:
                    im.putpixel(((cx + x) % 32, (cy + y) % 32), base[lv])
    cracks = [[(0, 14), (6, 16), (9, 22), (15, 24), (19, 31)], [(9, 22), (6, 27), (7, 31)], [(6, 16), (10, 9), (16, 11), (20, 5), (19, 0)],
              [(16, 11), (21, 16), (28, 15), (31, 14)], [(21, 16), (20, 22), (25, 28), (26, 31)], [(20, 5), (27, 2), (31, 3)]]
    fire = RAMP['fire']
    for halo in (True, False):
        for pts in cracks:
            for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
                steps = max(abs(x1 - x0), abs(y1 - y0))
                for i in range(steps + 1):
                    x = round(x0 + (x1 - x0) * i / steps)
                    y = round(y0 + (y1 - y0) * i / steps)
                    if halo:
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                            put(im, x + dx, y + dy, fire[0])
                    else:
                        put(im, x, y, fire[4 if i == 0 else 3 if i % 3 else 2])
    return im


# ------------------------------------------------------------------ círculos mágicos

RUNES = [
    ('1.1', '111', '.1.', '.1.', '1.1'), ('111', '..1', '.1.', '1..', '111'), ('.1.', '1.1', '.1.', '.1.', '.11'),
    ('1..', '11.', '1.1', '11.', '1..'), ('1.1', '.1.', '111', '.1.', '.1.'), ('111', '1..', '111', '..1', '.1.'),
    ('.1.', '111', '1.1', '1.1', '1.1'), ('11.', '.1.', '.11', '.1.', '11.'),
]


def circle(element, size=128):
    ramp = RAMP[element]
    im = blank(size, size)
    c = size / 2

    def ring(r, w, col, dash=0, gap=0):
        for y in range(size):
            for x in range(size):
                d = math.hypot(x + 0.5 - c, y + 0.5 - c)
                if r - w / 2 <= d < r + w / 2:
                    if dash:
                        a = (math.atan2(y + 0.5 - c, x + 0.5 - c) % math.tau) / math.tau * 360
                        if a % (dash + gap) > dash:
                            continue
                    put(im, x, y, col)

    def line(x0, y0, x1, y1, col, w=1):
        steps = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for i in range(steps + 1):
            x = x0 + (x1 - x0) * i / steps
            y = y0 + (y1 - y0) * i / steps
            for o in range(w):
                put(im, x + o, y, col)
                put(im, x, y + o, col)

    def pt(r, a):
        return c + math.cos(a) * r, c + math.sin(a) * r

    def poly(n, r, step, rot, col, w=1):
        for k in range(n):
            a = pt(r, rot + k * math.tau / n)
            b = pt(r, rot + (k + step) * math.tau / n)
            line(a[0], a[1], b[0], b[1], col, w)

    def disc(x, y, r, col):
        for yy in range(int(y - r) - 1, int(y + r) + 2):
            for xx in range(int(x - r) - 1, int(x + r) + 2):
                if math.hypot(xx + 0.5 - x, yy + 0.5 - y) <= r:
                    put(im, xx, yy, col)

    ring(62, 2.2, ramp[2])
    ring(59.4, 1.0, ramp[4])
    ring(48.5, 1.6, ramp[2])
    ring(46, 1.0, ramp[1], 9, 4)
    # runas en la banda exterior, cada una girada hacia el centro
    count = 16
    for k in range(count):
        a = k * math.tau / count
        g = RUNES[(k * 3 + len(element)) % len(RUNES)]
        for row, bits in enumerate(g):
            for col, bit in enumerate(bits):
                if bit != '1':
                    continue
                for sx in (0, 1):
                    for sy in (0, 1):
                        u = (col - 1.5) * 1.7 + sx * 0.85
                        v = (row - 2.5) * 1.7 + sy * 0.85
                        r = 54 - v
                        put(im, c + math.cos(a) * r - math.sin(a) * u, c + math.sin(a) * r + math.cos(a) * u, ramp[3])
        a2 = a + math.pi / count
        x, y = pt(54, a2)
        disc(x, y, 1.3, ramp[1])
    if element == 'arcane':
        poly(6, 45, 2, -math.pi / 2, ramp[3], 1)
        ring(23, 1.4, ramp[4])
        poly(3, 22, 1, math.pi / 2, ramp[2])
        for k in range(6):
            x, y = pt(45, -math.pi / 2 + k * math.tau / 6)
            disc(x, y, 5, ramp[1])
            disc(x, y, 2.6, ramp[4])
    elif element == 'fire':
        poly(8, 45, 3, -math.pi / 2, ramp[2], 1)
        ring(25, 1.8, ramp[3])
        for k in range(8):                       # llamas que salen del anillo interior
            a = k * math.tau / 8 + math.pi / 8
            for s in range(0, 13):
                w = (1 - s / 13) * 4.2
                bend = math.sin(s / 13 * math.pi) * 2.6
                for o in range(-int(w), int(w) + 1):
                    r = 26 + s
                    x = c + math.cos(a) * r - math.sin(a) * (o + bend)
                    y = c + math.sin(a) * r + math.cos(a) * (o + bend)
                    put(im, x, y, ramp[4 if o == 0 and s < 7 else 3 if abs(o) < 2 else 1])
        poly(4, 18, 1, 0, ramp[4])
        poly(4, 18, 1, math.pi / 4, ramp[2])
    elif element == 'ice':
        for k in range(6):
            a = k * math.tau / 6 - math.pi / 2
            x, y = pt(45, a)
            line(c, c, x, y, ramp[3], 2)
            for r, ln in ((20, 11), (32, 8)):
                bx, by = pt(r, a)
                for side in (-1, 1):
                    line(bx, by, bx + math.cos(a + side * 0.9) * ln, by + math.sin(a + side * 0.9) * ln, ramp[4])
        poly(6, 45, 1, -math.pi / 2, ramp[2])
        poly(6, 14, 1, -math.pi / 3, ramp[4])
    elif element == 'wind':
        for k in range(3):                       # tres brazos en espiral
            for s in range(0, 150):
                t = s / 150
                a = k * math.tau / 3 + t * 3.6
                r = 6 + 39 * t
                x, y = pt(r, a)
                disc(x, y, 2.6 * math.sin(t * math.pi) + 0.6, ramp[3 if t < 0.7 else 2])
                x, y = pt(r, a + 0.42)
                put(im, x, y, ramp[1])
        ring(36, 1.0, ramp[2], 26, 14)
        ring(18, 1.0, ramp[4], 20, 10)
    elif element == 'holy':
        for k in range(16):                      # rayos de sol, largos y cortos
            a = k * math.tau / 16 - math.pi / 2
            long = k % 2 == 0
            for s in range(19, 45 if long else 34):
                w = (1 - (s - 19) / (27 if long else 16)) * (2.6 if long else 1.6)
                for o in range(-int(w), int(w) + 1):
                    x = c + math.cos(a) * s - math.sin(a) * o
                    y = c + math.sin(a) * s + math.cos(a) * o
                    put(im, x, y, ramp[4 if o == 0 else 2])
        ring(19, 2.0, ramp[3])
        ring(36, 1.0, ramp[1])
        for y in range(-13, 14):                 # cruz de brazos que se ensanchan
            w = 1 + abs(y) // 5
            for x in range(-w, w + 1):
                put(im, c + x, c + y, ramp[4])
                put(im, c + y, c + x, ramp[4])
    elif element == 'umbra':
        poly(5, 45, 2, math.pi / 2, ramp[2], 2)
        ring(45.5, 1.2, ramp[1])
        ring(20, 1.6, ramp[3])
        for k in range(10):                      # espinas curvas hacia adentro
            a = k * math.tau / 10
            for s in range(0, 14):
                w = (1 - s / 14) * 2.8
                bend = (s / 14) ** 2 * 7
                for o in range(-int(w), int(w) + 1):
                    r = 46 - s
                    put(im, c + math.cos(a) * r - math.sin(a) * (o + bend), c + math.sin(a) * r + math.cos(a) * (o + bend), ramp[2 if o else 3])
        for y in range(-7, 8):                   # ojo central, pupila vertical
            half = int(13 * (1 - (y / 7.5) ** 2))
            for x in range(-half, half + 1):
                put(im, c + x, c + y, ramp[1 if abs(x) < half - 1 else 3])
            put(im, c, c + y, ramp[4])
            if abs(y) < 5:
                put(im, c - 1, c + y, ramp[3])
                put(im, c + 1, c + y, ramp[3])
    elif element == 'abyss':
        poly(5, 45, 2, -math.pi / 2, ramp[2], 2)           # estrella invertida del pozo
        ring(31, 1.4, ramp[3])
        for k in range(5):                                 # cadenas entre las puntas y el centro
            a = math.pi / 2 + k * math.tau / 5
            for s in range(3):
                x, y = pt(19 + s * 8, a)
                ring_r = 3.4
                for t in range(40):
                    u = t / 40 * math.tau
                    lx, ly = math.cos(u) * ring_r * 1.4, math.sin(u) * ring_r * 0.8
                    put(im, x + math.cos(a) * lx - math.sin(a) * ly, y + math.sin(a) * lx + math.cos(a) * ly, ramp[2])
        ring(15, 2.0, ramp[2])                             # la cerradura de la llave
        disc(c, c - 4, 5.5, ramp[4])
        for s in range(0, 12):
            for o in range(-int(1.5 + s * 0.35), int(1.5 + s * 0.35) + 1):
                put(im, c + o, c - 1 + s, ramp[4 if abs(o) < 2 else 3])
    elif element == 'soul':
        for k in range(5):                       # almas que giran en ronda
            for s in range(0, 40):
                t = s / 40
                a = k * math.tau / 5 - t * 1.25
                x, y = pt(33 + 4 * math.sin(t * 6), a)
                disc(x, y, 4.2 * (1 - t) ** 1.4 + 0.3, ramp[3 if t < 0.15 else 2 if t < 0.6 else 1])
            x, y = pt(33, k * math.tau / 5)
            put(im, x - 2, y, ramp[0])
            put(im, x + 1, y, ramp[0])
        ring(45, 1.0, ramp[1], 14, 6)
        ring(20, 1.2, ramp[3], 24, 12)
        poly(3, 17, 1, -math.pi / 2, ramp[2])
        disc(c, c, 4, ramp[4])
    elif element == 'blood':
        poly(3, 45, 1, -math.pi / 2, ramp[2], 2)
        poly(3, 45, 1, math.pi / 2, ramp[1])
        ring(23, 2.2, ramp[2])
        for k in range(6):                       # gotas apuntando hacia afuera
            a = k * math.tau / 6
            x, y = pt(33, a)
            disc(x, y, 4.2, ramp[2])
            for s in range(0, 10):
                w = (1 - s / 10) * 3.6
                for o in range(-int(w), int(w) + 1):
                    put(im, c + math.cos(a) * (35 + s) - math.sin(a) * o, c + math.sin(a) * (35 + s) + math.cos(a) * o, ramp[2])
            disc(x - 1, y - 1, 1.2, ramp[4])
        for k in range(12):
            a = k * math.tau / 12 + 0.26
            x0, y0 = pt(23, a)
            x1, y1 = pt(10 + 5 * (k % 3), a + 0.3)
            line(x0, y0, x1, y1, ramp[3])
    elif element == 'steel':
        for k in range(8):                       # hojas de espada en rueda
            a = k * math.tau / 8 - math.pi / 2
            for s in range(14, 45):
                w = 2.6 if s < 36 else 2.6 * (44 - s) / 8
                for o in range(-int(w), int(w) + 1):
                    put(im, c + math.cos(a) * s - math.sin(a) * o, c + math.sin(a) * s + math.cos(a) * o,
                        ramp[4 if o == 0 else 3 if o < 0 else 1])
            bx, by = pt(17, a)
            line(bx - math.sin(a) * 6, by + math.cos(a) * 6, bx + math.sin(a) * 6, by - math.cos(a) * 6, ramp[2], 2)
        ring(12, 1.6, ramp[3])
        poly(8, 30, 1, -math.pi / 8, ramp[1])
    else:
        for k, r in enumerate((16, 27, 38)):     # ondas
            for s in range(0, 720):
                a = s / 720 * math.tau
                rr = r + math.sin(a * 8 + k * math.pi) * 2.6
                x, y = pt(rr, a)
                put(im, x, y, ramp[3 if k != 1 else 4])
                if k == 1:
                    x, y = pt(rr - 1, a)
                    put(im, x, y, ramp[2])
        poly(3, 45, 1, -math.pi / 2, ramp[2])
        disc(c, c - 3, 6.5, ramp[2])
        for s in range(0, 9):
            for o in range(-int((9 - s) * 0.7), int((9 - s) * 0.7) + 1):
                put(im, c + o, c - 8 - s, ramp[2])
        disc(c - 2, c - 4, 2.2, ramp[4])
    return im


def slash_frame(f, n, ramp):
    """Arco de un tajo: media luna gruesa con filo blanco, que nace entera y se deshilacha."""
    t = f / (n - 1)

    def fn(x, y):
        outer = math.hypot(x - 48, y - 58) - 46
        inner = math.hypot(x - 48, y - 78) - 54
        if outer > 0 or inner < 0 or y > 46:
            return None
        side = abs(x - 48) / 46
        if side > 1:
            return None
        edge = -outer
        streak = (math.atan2(y - 78, x - 48) * 9 + (x * 0.02)) % 1.0
        if edge < 2.2 * (1 - side * 0.6):
            lv = 4
        elif edge < 5:
            lv = 3
        elif inner < 2.5:
            lv = 1
        else:
            lv = 2 if streak < 0.7 else 1
        # se rompe desde atrás hacia el filo
        if t > 0.3 and edge > (1 - t) * 24 and streak < t:
            return None
        if side > 1 - t * 0.55 and streak < 0.55:
            return None
        return ramp[lv]

    return field(96, 48, fn)


def pillar_frame(f, n, ramp):
    """Columna de energía: hebras finas que suben, afinadas en las puntas (se repite de costado)."""
    im = blank(16, 64)
    ph = f / n
    for x, ln, off in ((1, 22, 0.0), (4, 12, 0.55), (7, 34, 0.3), (10, 16, 0.8), (13, 26, 0.15)):
        top = int((1 - ((ph + off) % 1.0)) * 64)
        for i in range(ln):
            y = (top + i) % 64
            k = i / ln
            lv = 4 if k < 0.16 else 3 if k < 0.36 else 2 if k < 0.7 else 1
            if k > 0.82 and i % 2:
                continue
            put(im, x, y, ramp[lv])
            if 0.1 < k < 0.45 and ln > 20:
                put(im, x + 1, y, ramp[max(1, lv - 1)])
    return im


def trail_frame(f, n, ramp):
    """Estela del arma: filo blanco arriba, cuerpo, y vetas que se deshacen hacia adentro y hacia la cola (izquierda)."""
    ph = f / n

    def fn(x, y):
        u = (x + 0.5) / 64
        v = (y + 0.5) / 24
        streak = (math.sin(y * 2.7 + math.sin((x / 64 - ph) * math.tau) * 2.4) + 1) / 2
        hole = (math.sin((x / 64 - ph * 2) * math.tau * 3 + y * 1.3) + 1) / 2
        reach = u ** 0.6                              # la cola es fina
        if v > reach:
            return None
        deep = v / max(reach, 0.01)
        if deep > 0.55 and streak < (deep - 0.55) * 2.0:
            return None
        if u < 0.35 and hole < (0.35 - u) * 2.6 and v > 0.08:
            return None
        if v < 0.09 and u > 0.25:
            return ramp[4]
        lv = 3 if deep < 0.3 else 2 if deep < 0.62 else 1
        if streak > 0.86 and deep < 0.8:
            lv = min(4, lv + 1)
        return ramp[lv]

    return field(64, 24, fn)


def link_texture(ramp):
    """Un eslabón visto de frente."""
    im = blank(8, 12)
    for y in range(12):
        for x in range(8):
            d = ((x + 0.5 - 4) / 4) ** 2 + ((y + 0.5 - 6) / 6) ** 2
            h = ((x + 0.5 - 4) / 1.6) ** 2 + ((y + 0.5 - 6) / 3.4) ** 2
            if d <= 1 < h:
                im.putpixel((x, y), ramp[4 if x < 3 and y < 6 else 1 if x > 4 and y > 6 else 2])
    return im


def talisman_texture():
    paper, shade_, ink, edge = rgb('f4e7b8'), rgb('d9c688'), rgb('a81e18'), rgb('7a5a20')
    im = blank(12, 28)
    for y in range(28):
        for x in range(12):
            im.putpixel((x, y), edge if x in (0, 11) or y in (0, 27) else shade_ if x > 8 else paper)
    for x0, y0, x1, y1 in ((3, 3, 8, 3), (5, 3, 5, 13), (6, 3, 6, 13), (3, 6, 8, 6), (4, 9, 7, 9), (2, 13, 9, 13), (3, 16, 3, 20),
                           (8, 16, 8, 20), (3, 16, 8, 16), (3, 20, 8, 20), (5, 18, 6, 18), (5, 22, 5, 25), (6, 22, 6, 25), (3, 23, 8, 23)):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                im.putpixel((x, y), ink)
    return im


def void_orb_frame(f, n):
    """Orbe abisal: esfera negra con borde violeta y lenguas carmesí que la rodean."""
    ramp = RAMP['umbra']
    ph = f / n

    def fn(x, y):
        dx, dy = x - 16, y - 16
        r = math.hypot(dx, dy)
        a = math.atan2(dy, dx)
        arm = max(0.0, math.cos((a + r * 0.28 - ph * math.tau / 5) * 5)) ** 3
        if r >= 9 + 6 * arm:
            return None
        if r < 6.2:
            if math.hypot(dx + 2.5, dy + 2.5) < 1.6:
                return ramp[3]
            return VOID[4]
        if r < 7.6:
            return ramp[4] if dy < -dx else ramp[3]
        return ramp[2 if r < 10 else 1]

    return field(32, 32, fn)


def feather_texture(ramp):
    """Pluma negra con el raquis claro, vista de plano."""
    im = blank(12, 28)
    for y in range(1, 24):
        t = y / 24
        half = 5.2 * math.sin(math.pi * min(1.0, t * 0.9 + 0.05)) ** 0.7
        for x in range(12):
            d = x + 0.5 - 6 - (1.0 - t) * 1.2
            if abs(d) > half or (y % 6 == 4 and abs(d) > half - 2):
                continue
            put(im, x, y, ramp[1] if d < 0 else ramp[0])
            if abs(d) > half - 1:
                put(im, x, y, ramp[2])
    for y in range(2, 28):
        put(im, 6 + (1.0 - y / 24) * 1.2, y, ramp[3])
    return im


def chevron_texture(ramp):
    """Punta de flecha que marca por dónde va a pasar (apunta hacia arriba de la imagen)."""
    im = blank(32, 24)
    for x in range(32):
        d = abs(x + 0.5 - 16)
        top = int(d * 0.75) + 1
        for k, col in enumerate((ramp[4], ramp[3], ramp[2], ramp[2], ramp[1], ramp[0])):
            if d < 15:
                put(im, x, top + k, col)
    return im


def crack_texture(ramp, size=96):
    """Grietas que salen del centro."""
    import random
    r = random.Random(11)
    im = blank(size, size)
    c = size / 2

    def walk(x, y, a, steps, w):
        for s in range(steps):
            a += r.uniform(-0.45, 0.45)
            x += math.cos(a)
            y += math.sin(a)
            thick = w * (1 - s / steps)
            put(im, x, y, ramp[4] if s < steps * 0.25 else ramp[3] if s < steps * 0.6 else ramp[2])
            if thick > 1:
                put(im, x + 1, y, ramp[2])
                put(im, x, y + 1, ramp[1])
            if r.random() < 0.06 and w > 1:
                walk(x, y, a + r.choice((-1.0, 1.0)), int((steps - s) * 0.6), w - 1)

    for k in range(9):
        walk(c, c, k * math.tau / 9 + r.uniform(-0.2, 0.2), int(size * 0.46), 2.4)
    return im


def disc_texture(ramp, size=64):
    """Sombra redonda de borde encendido: lo que se llena mientras el ataque se carga."""
    def fn(x, y):
        d = math.hypot(x - size / 2, y - size / 2) / (size / 2)
        if d > 1:
            return None
        return 3 if d > 0.95 else 2 if d > 0.88 else 1 if d > 0.72 and (int(x) + int(y)) % 2 == 0 else 0

    im = blank(size, size)
    for y in range(size):
        for x in range(size):
            lv = fn(x + 0.5, y + 0.5)
            if lv is not None:
                r, g, b, _ = ramp[lv]
                im.putpixel((x, y), (r, g, b, 120 if lv == 0 else 190 if lv == 1 else 255))
    return im


def edge_frame(f, n, el):
    """Envoltura de una hoja vertical: la base abajo, la punta arriba. Cada elemento se mueve a su manera."""
    w, h = 20, 48
    r = RAMP[el]
    im = blank(w, h)
    ph = f / n

    def dot(x, y, lv):
        put(im, round(x), round(y), r[max(0, min(4, lv))])

    if el in ('fire', 'umbra', 'aura'):
        # lenguas sueltas que nacen sobre la hoja, suben, se afinan y se apagan
        for k in range(14):
            t = (ph + (k * 0.618) % 1) % 1
            y0 = h - 3 - ((k * 11) % (h - 10)) - t * 9
            side = -1 if k % 2 else 1
            size = 4.6 * math.sin(math.pi * min(1.0, t * 0.85 + 0.1))
            tall = int(5 + size * 1.6)
            for j in range(tall):
                v = j / tall
                half = size * (1 - v) ** 1.3 * (0.75 if j == 0 else 1.0)
                cx = w / 2 + side * (1.6 + size * 0.35 + v * 1.4) + math.sin(v * 5 - ph * math.tau * 2 + k) * 1.3 * v
                for dx in range(-int(half), int(half) + 1):
                    edge = abs(dx) / (half + 0.4)
                    lv = int(round((1 - edge) * 2.6 + (1 - v) * 1.4 - t * 1.2))
                    if lv >= 0:
                        x, y = round(cx + dx), round(y0 - j)
                        if 0 <= x < w and 0 <= y < h and (im.getpixel((x, y))[3] == 0 or r.index(im.getpixel((x, y))) < lv):
                            dot(x, y, lv)
        for k in range(6):
            t = (ph + k / 6) % 1
            dot(w / 2 + math.sin(k * 2.7) * 7, h - 6 - t * (h - 8), 3 if t < 0.5 else 1)
    elif el == 'ice':
        for k in range(9):
            y = 4 + (k * 5) % (h - 8)
            side = -1 if k % 2 else 1
            size = 2 + (k * 7 + f) % 4
            for i in range(size):
                dot(w / 2 + side * (2 + i), y - i, 3 if i < 2 else 2)
                if i < size - 1:
                    dot(w / 2 + side * (2 + i), y - i + 1, 1)
        for k in range(5):
            t = (ph + k / 5) % 1
            x, y = w / 2 + math.sin(k * 2.1) * 8, 6 + t * (h - 12)
            dot(x, y, 4)
            if f % 2 == k % 2:
                dot(x - 1, y, 2), dot(x + 1, y, 2), dot(x, y - 1, 2), dot(x, y + 1, 2)
    elif el == 'lightning':
        import random
        rnd = random.Random(91 + f * 17)

        def bolt(x0, y0, x1, y1, core):
            n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
            for i in range(n + 1):
                x, y = x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n
                if core:
                    dot(x - 1, y, 1), dot(x + 1, y, 2), dot(x, y, 4)
                else:
                    dot(x, y, rnd.choice((0, 1, 1, 2)))
        x, y = w / 2, h - 2
        while y > 3:
            ny = max(3, y - rnd.randint(3, 9))
            nx = w / 2 + rnd.uniform(-5.5, 5.5)
            bolt(x, y, nx, ny, True)
            if rnd.random() < 0.6:
                side = rnd.choice((-1, 1))
                mx, my = nx + side * rnd.uniform(2, 5), ny - rnd.uniform(-2, 4)
                bolt(nx, ny, mx, my, False)
                bolt(mx, my, mx + side * rnd.uniform(1, 3), my - rnd.uniform(1, 5), False)
            x, y = nx, ny
    elif el == 'wind':
        for k in range(5):
            base = (ph + k / 5) % 1
            y0 = h - 2 - base * (h - 6)
            for i in range(12):
                a = i / 11 * math.pi + k
                dot(w / 2 + math.cos(a) * 7, y0 - math.sin(a) * 3 - i * 0.2, 3 if 2 < i < 9 else 1)
    else:   # sagrado: motas y cruces de luz que suben
        for y in range(2, h - 2):
            if (y + f) % 3 == 0:
                dot(w / 2 - 3, y, 2), dot(w / 2 + 2, y, 2)
        for k in range(7):
            t = (ph + k / 7) % 1
            x, y = w / 2 + math.sin(k * 2.4) * 7, h - 4 - t * (h - 8)
            dot(x, y, 4), dot(x, y - 1, 3), dot(x, y + 1, 3), dot(x - 1, y, 2), dot(x + 1, y, 2)
            if t < 0.5:
                dot(x, y - 2, 1), dot(x, y + 2, 1)
    return im


def build():
    out = {}
    for el, ramp in RAMP.items():
        out['slash_' + el] = sheet([slash_frame(f, 6, ramp) for f in range(6)])
        out['pillar_' + el] = sheet([pillar_frame(f, 8, ramp) for f in range(8)])
        out['link_' + el] = link_texture(ramp)
        out['trail_' + el] = sheet([trail_frame(f, 4, ramp) for f in range(4)])
        out['circle_' + el] = circle(el)
        out['halo_' + el] = halo_frame(ramp)
        out['spark_' + el] = sheet([spark_frame(f, ramp) for f in range(4)])
        out['star_' + el] = sheet([star_frame(f, 8, ramp) for f in range(8)])
    for el, ramp in (('holy', RAMP['holy']), ('umbra', VOID), ('soul', RAMP['soul']), ('blood', RAMP['blood']), ('steel', RAMP['steel'])):
        out['flame_' + el] = sheet([flame_frame(f, 8, ramp) for f in range(8)])
        out['burst_' + el] = sheet([burst_frame(f, 10, RAMP[el], smoke=el in ('umbra', 'blood')) for f in range(10)])
        out['tail_' + el] = sheet([tail_frame(f, 8, RAMP[el]) for f in range(8)])
    out['orb_holy'] = sheet([orb_frame(f, 8, RAMP['holy'], 4, 0.0) for f in range(8)])
    out['orb_umbra'] = sheet([void_orb_frame(f, 8) for f in range(8)])
    out['orb_soul'] = sheet([orb_frame(f, 8, RAMP['soul'], 3, 0.36) for f in range(8)])
    out['orb_blood'] = sheet([orb_frame(f, 8, RAMP['blood'], 6, 0.2) for f in range(8)])
    out['orb_steel'] = sheet([orb_frame(f, 8, RAMP['steel'], 4, 0.0) for f in range(8)])
    out['talisman'] = talisman_texture()
    # lo que envuelve a un arma o a un cuerpo encendido
    for el in ('fire', 'ice', 'lightning', 'wind', 'umbra', 'holy', 'aura'):
        out['edge_' + el] = sheet([edge_frame(f, 8, el) for f in range(8)])
    # los elementos con los que pelean los caballeros y el mago de rayo: el juego entero de piezas
    for i, el in enumerate(('aura', 'lightning', 'wind', 'fire', 'ice', 'water', 'arcane')):
        r = RAMP[el]
        out['flame_' + el] = sheet([flame_frame(f, 8, r) for f in range(8)])
        out['burst_' + el] = sheet([burst_frame(f, 10, r, smoke=el == 'fire') for f in range(10)])
        out['tail_' + el] = sheet([tail_frame(f, 8, r) for f in range(8)])
        if el in ('aura', 'lightning'):
            out['orb_' + el] = sheet([orb_frame(f, 8, r, 6 if el == 'lightning' else 4, 0.3) for f in range(8)])
    ab = RAMP['abyss']
    out['flame_abyss'] = sheet([flame_frame(f, 8, ab) for f in range(8)])
    out['burst_abyss'] = sheet([burst_frame(f, 10, ab, smoke=True) for f in range(10)])
    out['tail_abyss'] = sheet([tail_frame(f, 8, ab) for f in range(8)])
    out['orb_abyss'] = sheet([orb_frame(f, 8, ab, 5, -0.3) for f in range(8)])
    out['feather_abyss'] = feather_texture(ab)
    out['chevron_abyss'] = chevron_texture(ab)
    out['crack_abyss'] = crack_texture(ab)
    out['disc_abyss'] = disc_texture(ab)
    base = crystal_texture()
    gray = base.convert('L').point(lambda c: min(255, int(c * 1.25)))
    out['crystal_white'] = Image.merge('RGBA', (gray, gray, gray, base.getchannel('A')))
    out['flame'] = sheet([flame_frame(f, 8, RAMP['fire']) for f in range(8)])
    out['orb_fire'] = sheet([orb_frame(f, 8, RAMP['fire'], 5, 0.24) for f in range(8)])
    out['orb_arcane'] = sheet([orb_frame(f, 8, RAMP['arcane'], 4, -0.16) for f in range(8)])
    out['orb_ice'] = sheet([orb_frame(f, 8, RAMP['ice'], 6, 0.0) for f in range(8)])
    out['orb_wind'] = sheet([orb_frame(f, 8, RAMP['wind'], 3, 0.42) for f in range(8)])
    out['orb_water'] = sheet([orb_frame(f, 8, RAMP['water'], 3, -0.34) for f in range(8)])
    out['tail_fire'] = sheet([tail_frame(f, 8, RAMP['fire']) for f in range(8)])
    out['tail_arcane'] = sheet([tail_frame(f, 8, RAMP['arcane']) for f in range(8)])
    out['tail_ice'] = sheet([tail_frame(f, 8, RAMP['ice']) for f in range(8)])
    out['burst_fire'] = sheet([burst_frame(f, 10, RAMP['fire']) for f in range(10)])
    out['smoke'] = sheet([smoke_frame(f, 8) for f in range(8)])
    out['frost'] = sheet([frost_frame(f, 8) for f in range(8)])
    out['flake'] = sheet([flake_frame(f) for f in range(4)])
    out['crystal'] = crystal_texture()
    out['crescent'] = sheet([crescent_frame(f, 6) for f in range(6)])
    out['streak'] = streak_texture()
    gray = streak_texture()
    for y in range(gray.height):                 # la misma cinta en blanco y grises, para teñirla de cualquier color
        for x in range(gray.width):
            r, g, b, a = gray.getpixel((x, y))
            if a:
                v = min(255, int((r + g + b) / 3 * 1.12))
                gray.putpixel((x, y), (v, v, v, a))
    out['streak_white'] = gray
    out['water'] = sheet([water_frame(f, 8) for f in range(8)])
    out['splash'] = sheet([splash_frame(f, 8) for f in range(8)])
    out['rock'] = rock_texture()
    return out


def preview(out, folder, only=''):
    """Hoja de contactos sobre gris: cada textura completa, las tiras acostadas."""
    tiles = []
    for name, im in out.items():
        if only and not name.endswith(only) and not name.startswith(only):
            continue
        fw = im.width
        n = 1
        for h in (fw * 1, 40, 48, 20, 24, 12, 9, 11, 64):
            if h and im.height > h and im.height % h == 0:
                n = im.height // h
                break
        if name.startswith(('slash_',)):
            n = 6
        if name.startswith(('pillar_',)):
            n = 8
        h = im.height // n
        row = blank((fw + 2) * n, h)
        for i in range(n):
            row.paste(im.crop((0, i * h, fw, (i + 1) * h)), (i * (fw + 2), 0))
        scale = 1 if h >= 128 else 2
        tiles.append(row.resize((row.width * scale, row.height * scale), Image.NEAREST))
    w = max(r.width for r in tiles)
    canvas = Image.new('RGBA', (w, sum(r.height + 6 for r in tiles)), (112, 120, 128, 255))
    y = 0
    for r in tiles:
        canvas.alpha_composite(r, (0, y))
        y += r.height + 6
    canvas.convert('RGB').save(folder + '/sprites%s.png' % only)


if __name__ == '__main__':
    out = build()
    folder = sys.argv[1]
    for only in ('_holy', '_umbra', '_blood', '_abyss', 'talisman'):
        preview(out, folder, only)
    if '--write' in sys.argv:
        import os
        os.makedirs(OUT, exist_ok=True)
        for name, im in out.items():
            im.save(OUT + name + '.png')
    print(len(out), 'texturas')
