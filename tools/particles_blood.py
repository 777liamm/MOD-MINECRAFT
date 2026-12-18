"""Texturas de las partículas de sangre del Vampiro (gota, esquirla, niebla, salpicadura, onda).

Se dibujan a mano con funciones de distancia y sombreado direccional (luz arriba a la izquierda): borde oscuro,
cuerpo húmedo, brillo especular. Nada de degradados planos. `python3 tools/particles_blood.py` escribe los PNG en
assets/heavenhell/textures/particle y una hoja de vista previa en el scratchpad.
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = '/home/claude/mod-minecraft'
OUT = ROOT + '/src/main/resources/assets/heavenhell/textures/particle'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/blood_particles'

INK = (46, 3, 9)
DARK = (88, 6, 16)
MID = (136, 12, 24)
LIGHT = (184, 30, 40)
HI = (226, 92, 98)
SPEC = (252, 214, 214)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(t):
    """Rampa de sangre de 0 (borde) a 1 (brillo)."""
    if t < 0.25:
        return mix(INK, DARK, t / 0.25)
    if t < 0.55:
        return mix(DARK, MID, (t - 0.25) / 0.30)
    if t < 0.82:
        return mix(MID, LIGHT, (t - 0.55) / 0.27)
    return mix(LIGHT, HI, (t - 0.82) / 0.18)


def save(img, name):
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, name + '.png'))


# ---------------------------------------------------------------- gotas

def drop(size, cx, tip, belly, radius, seed, lean=0.0):
    """Gota: punta arriba, panza redonda abajo. Sombreada como una esfera mojada."""
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(seed)
    for y in range(size):
        for x in range(size):
            # perfil: el radio crece desde la punta hasta la panza y luego se cierra en círculo
            if y < tip or y > belly + radius:
                continue
            if y <= belly:
                f = (y - tip) / float(belly - tip)
                r = radius * (f ** 0.85)
                ccx = cx + lean * (1.0 - f)
                dx = x + 0.5 - ccx
                inside = abs(dx) <= r + 0.15
                nx = dx / max(r, 0.6)
                ny = -0.35 + 0.35 * f
            else:
                dy = y + 0.5 - belly
                dx = x + 0.5 - cx
                d = math.hypot(dx, dy)
                inside = d <= radius
                nx = dx / radius
                ny = dy / radius
            if not inside:
                continue
            nz = math.sqrt(max(0.0, 1.0 - min(1.0, nx * nx + ny * ny)))
            diff = max(0.0, -0.55 * nx - 0.60 * ny + 0.55 * nz)
            t = 0.18 + 0.62 * diff
            edge = 1.0 - nz
            t -= 0.35 * edge ** 2
            col = shade(t)
            px[x, y] = col + (255,)
    # brillo especular y reflejo de la ventana
    sx, sy = int(cx - radius * 0.45), int(belly - radius * 0.35)
    for (ox, oy, c) in ((0, 0, SPEC), (0, 1, HI), (1, 0, HI)):
        if 0 <= sx + ox < size and 0 <= sy + oy < size and px[sx + ox, sy + oy][3]:
            px[sx + ox, sy + oy] = c + (255,)
    # contorno
    out = img.copy()
    po = out.load()
    for y in range(size):
        for x in range(size):
            if px[x, y][3] == 0:
                for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + ddx, y + ddy
                    if 0 <= xx < size and 0 <= yy < size and px[xx, yy][3] and px[xx, yy][:3] != INK:
                        po[x, y] = INK + (200,)
                        break
    return out


# ---------------------------------------------------------------- esquirlas

def shard(size, seed, length, width, tilt):
    """Esquirla de cristal de sangre: polígono afilado con dos caras de luz distinta y un filo claro."""
    rnd = random.Random(seed)
    cx = cy = size / 2.0
    ca, sa = math.cos(tilt), math.sin(tilt)
    pts_local = [(-length * 0.5, 0.0),
                 (-length * 0.12, -width * (0.8 + 0.25 * rnd.random())),
                 (length * 0.28, -width * (0.45 + 0.25 * rnd.random())),
                 (length * 0.5, 0.0),
                 (length * 0.22, width * (0.5 + 0.3 * rnd.random())),
                 (-length * 0.18, width * (0.75 + 0.25 * rnd.random()))]
    pts = [(cx + x * ca - y * sa, cy + x * sa + y * ca) for x, y in pts_local]
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()

    def inside(x, y):
        c = False
        j = len(pts) - 1
        for i in range(len(pts)):
            xi, yi = pts[i]
            xj, yj = pts[j]
            if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi + 1e-9) + xi:
                c = not c
            j = i
        return c

    tip = (cx + length * 0.5 * ca, cy + length * 0.5 * sa)
    for y in range(size):
        for x in range(size):
            if not inside(x + 0.5, y + 0.5):
                continue
            # cara: a un lado del eje es clara, al otro oscura
            u = (x + 0.5 - cx) * -sa + (y + 0.5 - cy) * ca
            along = ((x + 0.5 - cx) * ca + (y + 0.5 - cy) * sa) / (length * 0.5)
            t = 0.62 - 0.30 * (u / width) if u < 0 else 0.30 - 0.12 * (u / width)
            t += 0.12 * along
            t += 0.06 * (rnd.random() - 0.5)
            if abs(u) < 0.65:
                t = 0.95
            px[x, y] = shade(t) + (255,)
    # contorno oscuro
    out = img.copy()
    po = out.load()
    for y in range(size):
        for x in range(size):
            if px[x, y][3] == 0:
                for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + ddx, y + ddy
                    if 0 <= xx < size and 0 <= yy < size and px[xx, yy][3]:
                        po[x, y] = INK + (210,)
                        break
    # chispa en la punta
    tx, ty = int(tip[0] - ca), int(tip[1] - sa)
    if 0 <= tx < size and 0 <= ty < size and po[tx, ty][3]:
        po[tx, ty] = SPEC + (255,)
    return out


# ---------------------------------------------------------------- niebla

def _lattice(seed, n):
    rnd = random.Random(seed)
    return [[rnd.random() for _ in range(n + 1)] for _ in range(n + 1)]


def _vnoise(lat, n, x, y):
    x = (x % 1.0) * n
    y = (y % 1.0) * n
    xi, yi = int(x), int(y)
    fx, fy = x - xi, y - yi
    fx = fx * fx * (3 - 2 * fx)
    fy = fy * fy * (3 - 2 * fy)
    a = lat[yi][xi] * (1 - fx) + lat[yi][xi + 1] * fx
    b = lat[yi + 1][xi] * (1 - fx) + lat[yi + 1][xi + 1] * fx
    return a * (1 - fy) + b * fy


def _fbm(lats, x, y):
    v, amp, tot = 0.0, 1.0, 0.0
    for i, (lat, n) in enumerate(lats):
        v += amp * _vnoise(lat, n, x, y)
        tot += amp
        amp *= 0.5
    return v / tot


def mist(size, frame, frames, seed):
    """Nube de sangre: ruido fractal con bordes deshilachados. Con los cuadros se abre, se rompe en jirones y se aclara."""
    lats = [(_lattice(seed + i, n), n) for i, n in enumerate((3, 6, 12))]
    warp = [(_lattice(seed + 9, 4), 4)]
    k = frame / float(frames - 1)
    R = 0.38 + 0.12 * k
    cut = 0.40 + 0.20 * k
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    for y in range(size):
        for x in range(size):
            u, v = (x + 0.5) / size, (y + 0.5) / size
            wu = u + 0.10 * (_fbm(warp, u, v) - 0.5)
            wv = v + 0.10 * (_fbm(warp, v + 0.37, u + 0.11) - 0.5)
            d = math.hypot(u - 0.5, v - 0.5) / R
            fall = max(0.0, 1.0 - d ** 1.5)
            n = _fbm(lats, wu + k * 0.15, wv)
            dens = fall * (0.35 + 1.05 * n) - cut * 0.55
            if dens <= 0.0:
                continue
            a = min(1.0, dens * 2.2) * (1.0 - 0.45 * k)
            t = 0.16 + 0.34 * min(1.0, dens * 1.6) + 0.08 * (n - 0.5)
            r, g, b = shade(t)
            px[x, y] = (r, g, b, int(255 * a))
    return img


# ---------------------------------------------------------------- salpicadura en el suelo

def splat(size, seed):
    rnd = random.Random(seed)
    cx = cy = size / 2.0
    harm = [(rnd.randint(2, 6), rnd.random() * 0.22, rnd.random() * math.tau) for _ in range(4)]
    base = size * 0.17
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()

    def rad(a):
        return base * (1.0 + sum(h[1] * math.sin(h[0] * a + h[2]) for h in harm))

    # chorros alargados con gota al final
    spikes = []
    for _ in range(rnd.randint(5, 8)):
        a = rnd.random() * math.tau
        spikes.append((a, size * (0.22 + 0.2 * rnd.random()), 0.9 + 1.1 * rnd.random()))
    for y in range(size):
        for x in range(size):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            inside = d <= rad(a)
            edge = d / max(0.1, rad(a))
            for sa, sl, sw in spikes:
                # distancia al segmento radial
                ux, uy = math.cos(sa), math.sin(sa)
                proj = dx * ux + dy * uy
                if 0 <= proj <= sl:
                    perp = abs(-dx * uy + dy * ux)
                    w = sw * (1.0 - 0.8 * proj / sl)
                    if perp <= w:
                        inside = True
                        edge = max(edge * 0.6, 0.55 + 0.4 * perp / max(w, 0.1))
                # gota suelta al final del chorro
                ex, ey = ux * (sl + 2.2), uy * (sl + 2.2)
                if math.hypot(dx - ex, dy - ey) <= 0.9 + 0.5 * sw * 0.5:
                    inside = True
                    edge = 0.7
            if not inside:
                continue
            t = 0.52 - 0.40 * edge ** 2 + 0.06 * (rnd.random() - 0.5)
            px[x, y] = shade(t) + (255,)
    # destellos de humedad
    for _ in range(3):
        gx = int(cx - base * 0.5 + rnd.random() * base * 0.6)
        gy = int(cy - base * 0.5 + rnd.random() * base * 0.6)
        if px[gx, gy][3]:
            px[gx, gy] = HI + (255,)
            if px[gx + 1, gy][3]:
                px[gx + 1, gy] = SPEC + (255,)
    return img


# ---------------------------------------------------------------- onda de impacto

def ring(size, seed):
    """Corona de sangre vista desde arriba: borde exterior vivo y grueso, cuerpo que se desvanece hacia adentro en
    vetas radiales, y púas que salen hacia afuera con gotas sueltas. Casi circular, con pocos huecos."""
    rnd = random.Random(seed)
    cx = cy = size / 2.0
    R = size * 0.38
    harm = [(rnd.randint(2, 5), 0.012 + rnd.random() * 0.012, rnd.random() * math.tau) for _ in range(3)]
    spikes = []
    for _ in range(30):
        spikes.append((rnd.random() * math.tau, 2.5 + rnd.random() * 6.5, 0.035 + 0.03 * rnd.random()))
    streaks = [(rnd.random() * math.tau, 0.03 + 0.05 * rnd.random(), 0.35 + 0.65 * rnd.random()) for _ in range(40)]
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    for y in range(size):
        for x in range(size):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            r0 = R * (1.0 + sum(h[1] * math.sin(h[0] * a + h[2]) for h in harm))
            outer = d - r0
            alpha = 0.0
            t = 0.0
            # cuerpo: banda que se afina y apaga hacia adentro
            if -9.0 <= outer <= 1.8:
                depth = -outer / 9.0 if outer < 0 else 0.0
                streak = 1.0
                for sa, sw, sl in streaks:
                    da = math.atan2(math.sin(a - sa), math.cos(a - sa))
                    if abs(da) < sw * 0.5:
                        streak = max(streak, 1.0 + sl)
                reach = 0.35 + 0.65 * (0.5 + 0.5 * math.sin(a * 7.0 + seed)) * (0.5 + 0.5 * math.sin(a * 3.0 - 1.0))
                body = max(0.0, 1.0 - depth / max(0.15, reach * (streak - 0.6)))
                if outer > 0:
                    body = max(0.0, 1.0 - outer / 1.8)
                if body > 0.0:
                    alpha = min(1.0, body * 1.25)
                    # borde exterior más brillante, interior más oscuro y húmedo
                    t = 0.30 + 0.55 * (1.0 - min(1.0, abs(outer + 1.0) / 3.0)) + 0.08 * (rnd.random() - 0.5)
            # púas hacia afuera
            for sa, sl, sw in spikes:
                da = math.atan2(math.sin(a - sa), math.cos(a - sa))
                if 0.0 < outer <= sl:
                    wid = sw * (1.0 - outer / sl) * (R / max(d, 1.0))
                    if abs(da) < wid:
                        alpha = 1.0
                        t = 0.62 - 0.35 * outer / sl
                # gota suelta
                if abs(outer - (sl + 2.0)) < 0.9 and abs(da) < 0.5 * sw * (R / max(d, 1.0)) + 0.012:
                    alpha = 1.0
                    t = 0.55
            if alpha <= 0.02:
                continue
            col = shade(t)
            px[x, y] = col + (int(255 * min(1.0, alpha)),)
    return img


# ---------------------------------------------------------------- principal

def main():
    sheet = []
    d0 = drop(16, 7.5, 1, 9, 4.2, 1)
    d1 = drop(16, 7.5, 0, 10, 3.2, 2, lean=0.4)
    d2 = drop(16, 7.5, 3, 9, 3.2, 3)
    for i, im in enumerate((d0, d1, d2)):
        save(im, 'blood_drop_%d' % i)
        sheet.append(im)
    sh = [shard(16, 11, 13, 3.4, -0.5), shard(16, 12, 12, 3.0, 0.4), shard(16, 13, 14, 3.6, 1.1)]
    for i, im in enumerate(sh):
        save(im, 'blood_shard_%d' % i)
        sheet.append(im)
    ms = [mist(32, f, 5, 21) for f in range(5)]
    for i, im in enumerate(ms):
        save(im, 'blood_mist_%d' % i)
    sp = [splat(32, s) for s in (31, 32, 33)]
    for i, im in enumerate(sp):
        save(im, 'blood_splat_%d' % i)
    rg = ring(64, 41)
    save(rg, 'blood_ring')

    os.makedirs(SCR, exist_ok=True)
    # hoja de vista previa sobre dos fondos (pasto y oscuro) para juzgar la legibilidad
    bgs = [(96, 112, 52), (28, 26, 32)]
    Z = 6
    W = 16 * 6 * Z + 20
    H = (16 * Z + 10) + (32 * Z + 10) + (64 * Z // 2 + 10)
    prev = Image.new('RGBA', (W, H * 2), (0, 0, 0, 255))
    for bi, bg in enumerate(bgs):
        y0 = bi * H
        for yy in range(y0, y0 + H):
            for xx in range(W):
                prev.putpixel((xx, yy), bg + (255,))
        x = 6
        for im in sheet:
            big = im.resize((16 * Z, 16 * Z), Image.NEAREST)
            prev.alpha_composite(big, (x, y0 + 6))
            x += 16 * Z + 2
        x = 6
        for im in ms + sp:
            big = im.resize((32 * Z // 2, 32 * Z // 2), Image.NEAREST)
            prev.alpha_composite(big, (x, y0 + 16 * Z + 14))
            x += 32 * Z // 2 + 2
        big = rg.resize((64 * Z // 2, 64 * Z // 2), Image.NEAREST)
        prev.alpha_composite(big, (6, y0 + 16 * Z + 32 * Z + 26 - 16 * Z))
    prev.save(os.path.join(SCR, 'sheet.png'))
    print('ok', OUT)


if __name__ == '__main__':
    main()
