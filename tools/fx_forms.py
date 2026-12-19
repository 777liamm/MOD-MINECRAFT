"""Texturas de las formas de magia (columnas de llama, sellos del suelo, eslabones).

Las columnas usan una textura que se repite hacia los lados (es una banda que envuelve un cilindro) y que el juego
desplaza hacia arriba: llamas hechas con ruido anisótropo, núcleo claro en la base de cada lengua y punta que se
deshace. Los sellos son figuras geométricas de verdad (estrellas {n/k}, aros, marcas) dibujadas con líneas
suavizadas, cada escuela con la suya. `python3 tools/fx_forms.py` escribe los PNG y una vista previa.
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw, ImageFilter  # noqa: E402

import particles_magic as pm  # noqa: E402
import particles_blood as pb  # noqa: E402

OUT = '/home/claude/mod-minecraft/src/main/resources/assets/heavenhell/textures/entity'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/fx_forms'


def lattice(seed, nx, ny):
    rnd = random.Random(seed)
    return [[rnd.random() for _ in range(nx)] for _ in range(ny)]


def pnoise(lat, nx, ny, u, v):
    """Ruido de valor periódico en ambos ejes (u, v en 0..1)."""
    x = (u % 1.0) * nx
    y = (v % 1.0) * ny
    xi, yi = int(x), int(y)
    fx, fy = x - xi, y - yi
    fx = fx * fx * (3 - 2 * fx)
    fy = fy * fy * (3 - 2 * fy)
    x1, y1 = (xi + 1) % nx, (yi + 1) % ny
    a = lat[yi][xi] * (1 - fx) + lat[yi][x1] * fx
    b = lat[y1][xi] * (1 - fx) + lat[y1][x1] * fx
    return a * (1 - fy) + b * fy


def fbm(lats, u, v):
    tot, amp, val = 0.0, 1.0, 0.0
    for (lat, nx, ny) in lats:
        val += amp * pnoise(lat, nx, ny, u, v)
        tot += amp
        amp *= 0.5
    return val / tot


def flame_strip(school, w=64, h=128, seed=3, tongues=6):
    """Banda de llamas sin costuras (se repite hacia los lados y hacia arriba): el juego la desplaza hacia arriba y
    da forma a la columna con la transparencia de los vértices. Lenguas estiradas en vertical, núcleo claro."""
    pm.use(school)
    lats = [(lattice(seed + i, tongues * (2 ** i), 3 * (2 ** i)), tongues * (2 ** i), 3 * (2 ** i)) for i in range(3)]
    warp = (lattice(seed + 40, 3, 4), 3, 4)
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    px = img.load()
    for y in range(h):
        v = y / float(h)
        for x in range(w):
            u = x / float(w)
            ww = (pnoise(warp[0], warp[1], warp[2], u, v) - 0.5) * 0.12
            n = fbm(lats, u + ww, v)
            ridge = 1.0 - abs(2.0 * pnoise(lats[0][0], lats[0][1], lats[0][2], u + ww * 0.5, v * 0.5 + 0.13) - 1.0)
            d = n * 1.05 + ridge * 0.38 - 0.70
            if d <= 0.0:
                continue
            a = max(0.0, min(1.0, d * 3.4))
            core = max(0.0, min(1.0, (d - 0.12) * 2.6))
            t = 0.18 + 0.30 * min(1.0, d * 2.2) + 0.46 * core
            col = pm.shade(max(0.0, min(1.0, t)))
            px[x, y] = col + (int(255 * a),)
    return img


def line_glow(draw, pts, width, col, close=False):
    seq = pts + ([pts[0]] if close else [])
    draw.line(seq, fill=col, width=width, joint='curve')


def star_pts(cx, cy, r, n, rot):
    return [(cx + math.cos(rot + i * math.tau / n) * r, cy + math.sin(rot + i * math.tau / n) * r) for i in range(n)]


def sigil(school, size=128, seed=5):
    """Sello: aros concéntricos, estrella {n/k} inscrita, marcas entre aros y pequeños glifos en las puntas."""
    pm.use(school)
    S = 4
    N = size * S
    c = N / 2.0
    rnd = random.Random(seed)
    img = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    hi = pb.HI + (255,)
    mid = pb.LIGHT + (235,)
    dim = pb.MID + (200,)
    spec = pb.SPEC + (255,)
    R = N * 0.47
    cfg = {'umbra': (7, 3, 0.0), 'soul': (9, 4, math.pi / 9), 'holy': (6, 2, math.pi / 6)}[school]
    n, k, rot0 = cfg
    rot = -math.pi / 2 + rot0
    # aros
    for rr, wd, col in ((R, 3 * S // 2, hi), (R * 0.93, S, dim), (R * 0.66, 2 * S // 2 + 1, mid), (R * 0.28, S, mid)):
        d.ellipse([c - rr, c - rr, c + rr, c + rr], outline=col, width=wd)
    # marcas entre aros
    for i in range(72):
        a = i * math.tau / 72
        l0 = R * 0.935
        l1 = R * (0.985 if i % 6 == 0 else 0.96)
        d.line([(c + math.cos(a) * l0, c + math.sin(a) * l0), (c + math.cos(a) * l1, c + math.sin(a) * l1)],
               fill=hi if i % 6 == 0 else dim, width=S // 2 + 1)
    # estrella {n/k}
    pts = star_pts(c, c, R * 0.90, n, rot)
    g = math.gcd(n, k)
    for st in range(g):
        star = [pts[(st + i * k) % n] for i in range(n // g)]
        line_glow(d, star, 2 * S, mid, close=True)
        line_glow(d, star, S, hi, close=True)
    # segunda estrella más chica girada
    pts2 = star_pts(c, c, R * 0.60, n, rot + math.pi / n)
    k2 = max(1, k - 1 if n > 6 else k)
    g2 = math.gcd(n, k2)
    for st in range(g2):
        star2 = [pts2[(st + i * k2) % n] for i in range(n // g2)]
        line_glow(d, star2, S, dim, close=True)
    # glifos en los vértices
    for i, (px_, py_) in enumerate(pts):
        gr = R * 0.065
        kind = (i + seed) % 4
        if kind == 0:
            d.ellipse([px_ - gr, py_ - gr, px_ + gr, py_ + gr], outline=spec, width=S)
        elif kind == 1:
            d.polygon([(px_, py_ - gr), (px_ + gr, py_ + gr), (px_ - gr, py_ + gr)], outline=spec)
        elif kind == 2:
            d.line([(px_ - gr, py_), (px_ + gr, py_)], fill=spec, width=S)
            d.line([(px_, py_ - gr), (px_, py_ + gr)], fill=spec, width=S)
        else:
            d.rectangle([px_ - gr * 0.8, py_ - gr * 0.8, px_ + gr * 0.8, py_ + gr * 0.8], outline=spec, width=S)
    # centro
    d.ellipse([c - R * 0.06, c - R * 0.06, c + R * 0.06, c + R * 0.06], fill=spec)
    # brillo suave debajo de las líneas
    glow = img.filter(ImageFilter.GaussianBlur(S * 2.2))
    out = Image.new('RGBA', (N, N), (0, 0, 0, 0))
    out = Image.alpha_composite(out, glow)
    out = Image.alpha_composite(out, img)
    return out.resize((size, size), Image.LANCZOS)


def chain_tex():
    """Eslabón de oro viejo: 16x16 con bandas (sombra, cuerpo, luz, destello) para que las caras tomen su tono."""
    pm.use('holy')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 255))
    px = img.load()
    rows = [pb.INK, pb.DARK, pb.MID, pb.LIGHT, pb.HI, pb.SPEC, pb.MID, pb.DARK]
    for y in range(16):
        base = rows[y // 2]
        for x in range(16):
            n = ((x * 7 + y * 13) % 5 - 2) * 3
            px[x, y] = tuple(max(0, min(255, c + n)) for c in base) + (255,)
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(SCR, exist_ok=True)
    made = {}
    for school in ('umbra', 'soul', 'holy'):
        made['fx_flame_' + school] = flame_strip(school, seed={'umbra': 3, 'soul': 8, 'holy': 13}[school])
        made['fx_sigil_' + school] = sigil(school, seed={'umbra': 5, 'soul': 9, 'holy': 2}[school])
    made['fx_chain'] = chain_tex()
    for name, im in made.items():
        im.save(os.path.join(OUT, name + '.png'))
    # vista previa
    bgs = [(94, 110, 54), (22, 20, 28)]
    for bi, bg in enumerate(bgs):
        W = 3 * 140 + 3 * 140 + 20
        prev = Image.new('RGBA', (W, 300), bg + (255,))
        x = 6
        for s in ('umbra', 'soul', 'holy'):
            f = made['fx_flame_' + s]
            prev.alpha_composite(f.resize((64 * 2, 128 * 2), Image.NEAREST), (x, 6))
            x += 140
        for s in ('umbra', 'soul', 'holy'):
            g = made['fx_sigil_' + s]
            prev.alpha_composite(g.resize((128, 128), Image.NEAREST), (x, 6))
            x += 140
        prev.save(os.path.join(SCR, 'sheet_%d.png' % bi))
    print('ok')


if __name__ == '__main__':
    main()
