"""Texturas provisionales del Orbe abisal (magia demoniaca: carmesi, negro, nucleos brasa).

Son una version provisional hecha por codigo para probar movimiento y forma. La idea es que las
reemplaces por texturas dibujadas a mano (ver el informe: tamanos y carpeta).
Salida: assets/heavenhell/textures/entity/demon_*.png
"""
import numpy as np
from PIL import Image
import os, sys

OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/heavenhell/textures/entity')
rng = np.random.default_rng(7)


def pnoise(n, cells, seed):
    """Ruido de valor periodico (tileable) de n x n con `cells` celdas."""
    r = np.random.default_rng(seed)
    g = r.random((cells, cells))
    x = np.linspace(0, cells, n, endpoint=False)
    i = x.astype(int)
    f = x - i
    f = f * f * (3 - 2 * f)
    i1 = (i + 1) % cells
    a = g[np.ix_(i, i)]; b = g[np.ix_(i, i1)]; c = g[np.ix_(i1, i)]; d = g[np.ix_(i1, i1)]
    fx = f[:, None]; fy = f[None, :]
    return (a * (1 - fx) * (1 - fy) + c * fx * (1 - fy) + b * (1 - fx) * fy + d * fx * fy)


def fbm(n, base, octaves, seed):
    t = np.zeros((n, n)); amp = 1.0; tot = 0
    for o in range(octaves):
        t += amp * pnoise(n, base * 2 ** o, seed + o * 13)
        tot += amp; amp *= 0.5
    return t / tot


def voronoi_edges(n, cells, seed):
    """Distancia al borde de celdas de Voronoi periodico: 0 en las grietas."""
    r = np.random.default_rng(seed)
    pts = (np.stack(np.meshgrid(np.arange(cells), np.arange(cells), indexing='ij'), -1) + r.random((cells, cells, 2))) / cells
    pts = pts.reshape(-1, 2)
    ys, xs = np.meshgrid(np.arange(n) / n, np.arange(n) / n, indexing='ij')
    d = []
    for px, py in pts:
        dx = np.abs(xs - py); dx = np.minimum(dx, 1 - dx)
        dy = np.abs(ys - px); dy = np.minimum(dy, 1 - dy)
        d.append(np.sqrt(dx * dx + dy * dy))
    d = np.sort(np.stack(d, 0), axis=0)
    return (d[1] - d[0]) * cells


def save(arr, name):
    arr = np.clip(arr, 0, 255).astype(np.uint8)
    Image.fromarray(arr, 'RGBA').save(os.path.join(OUT, name))


def core():
    n = 64
    e = voronoi_edges(n, 5, 3)
    warp = fbm(n, 4, 3, 5)
    crack = np.clip(1.0 - (e + (warp - 0.5) * 0.35) * 5.5, 0, 1) ** 1.6
    patches = fbm(n, 3, 3, 11)
    base = 0.18 + 0.30 * patches
    rgb = np.zeros((n, n, 4))
    rgb[..., 0] = 70 * base + 255 * crack
    rgb[..., 1] = 4 * base + 175 * crack ** 2.2
    rgb[..., 2] = 14 * base + 90 * crack ** 3.0
    rgb[..., 3] = 255
    save(rgb, 'demon_orb_core.png')


def shell():
    n = 64
    f = fbm(n, 4, 4, 21)
    a = np.clip((f - 0.38) * 4.2, 0, 1)
    rgb = np.zeros((n, n, 4))
    rgb[..., 0] = 22 + 30 * f
    rgb[..., 1] = 0
    rgb[..., 2] = 6 + 8 * f
    rgb[..., 3] = 235 * a
    save(rgb, 'demon_orb_shell.png')


def rings():
    """Aros rotos: tramos con grosor irregular, dientes largos hacia afuera y astillas hacia adentro."""
    import math
    from PIL import ImageDraw
    S = 4
    n = 128 * S
    img = Image.new('L', (n, n), 0)
    d = ImageDraw.Draw(img)
    c = n / 2
    spec = [(58, 3.4, 1), (45, 2.6, 2), (32, 2.0, 3)]
    for R, w, seed in spec:
        r = np.random.default_rng(seed)
        a = r.random() * 6.28
        while a < 6.28 + 0.0:
            span = 0.5 + r.random() * 1.3
            gap = 0.22 + r.random() * 0.45
            steps = max(6, int(span * 22))
            outer, inner = [], []
            for k in range(steps + 1):
                t = k / steps
                ang = a + span * t
                taper = math.sin(math.pi * min(1, 0.15 + t * 0.85)) ** 0.6 if k else 0.3
                ww = w * (0.45 + 0.75 * taper) * (0.85 + 0.3 * r.random())
                jr = R + (r.random() - 0.5) * 1.6
                outer.append((c + (jr + ww / 2) * S * math.cos(ang), c + (jr + ww / 2) * S * math.sin(ang)))
                inner.append((c + (jr - ww / 2) * S * math.cos(ang), c + (jr - ww / 2) * S * math.sin(ang)))
            d.polygon(outer + inner[::-1], fill=255)
            # dientes hacia afuera (largos e irregulares) y astillas hacia adentro
            for _ in range(int(span * 3)):
                ta = a + span * (0.1 + 0.8 * r.random())
                ln = 5 + r.random() * 11
                half = 0.035 + r.random() * 0.03
                p0 = (c + (R + w * 0.3) * S * math.cos(ta - half), c + (R + w * 0.3) * S * math.sin(ta - half))
                p1 = (c + (R + w * 0.3) * S * math.cos(ta + half), c + (R + w * 0.3) * S * math.sin(ta + half))
                tip = (c + (R + ln) * S * math.cos(ta + (r.random() - 0.5) * 0.06), c + (R + ln) * S * math.sin(ta + (r.random() - 0.5) * 0.06))
                d.polygon([p0, p1, tip], fill=255)
            if r.random() < 0.6:
                ta = a + span * r.random()
                ln = 3 + r.random() * 6
                half = 0.03
                p0 = (c + (R - w * 0.3) * S * math.cos(ta - half), c + (R - w * 0.3) * S * math.sin(ta - half))
                p1 = (c + (R - w * 0.3) * S * math.cos(ta + half), c + (R - w * 0.3) * S * math.sin(ta + half))
                tip = (c + (R - ln) * S * math.cos(ta), c + (R - ln) * S * math.sin(ta))
                d.polygon([p0, p1, tip], fill=255)
            a += span + gap
            if a > 6.28 + 1.0:
                break
    v = np.asarray(img.resize((128, 128), Image.LANCZOS), dtype=float) / 255.0
    out = np.zeros((128, 128, 4))
    out[..., 0] = 255 * np.clip(v * 1.15, 0, 1)
    out[..., 1] = 85 * v ** 2.2
    out[..., 2] = 45 * v ** 3.5
    out[..., 3] = 255 * v
    save(out, 'demon_ring_broken.png')


def trail():
    w, h = 64, 32
    ys, xs = np.mgrid[0:h, 0:w]
    f = fbm(64, 4, 3, 33)[:h, :w]
    streak = fbm(64, 8, 2, 51)[:h, :w]
    c = (ys - (h - 1) / 2) / (h / 2)
    ragged = np.abs(c) + (f - 0.5) * 0.9
    a = np.clip(1 - ragged * 1.15, 0, 1) ** 1.3
    a *= np.clip(0.55 + streak, 0, 1)
    out = np.zeros((h, w, 4))
    out[..., 0] = 255 * np.clip(a * 1.1, 0, 1)
    out[..., 1] = 90 * a ** 2.4
    out[..., 2] = 40 * a ** 4
    out[..., 3] = 255 * a
    save(out, 'demon_trail.png')


def preview():
    import glob
    sheet = Image.new('RGBA', (4 * 260, 260), (12, 10, 14, 255))
    for i, nme in enumerate(['demon_orb_core', 'demon_orb_shell', 'demon_ring_broken', 'demon_trail']):
        im = Image.open(os.path.join(OUT, nme + '.png')).convert('RGBA')
        s = 256 // max(im.size)
        im = im.resize((im.width * s, im.height * s), Image.NEAREST)
        sheet.alpha_composite(im, (i * 260, 0))
    p = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/demon_tex.png'
    sheet.save(p)
    print(p)


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    core(); shell(); rings(); trail(); preview()
