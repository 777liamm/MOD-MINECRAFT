"""Texturas provisionales de la magia sagrada (blanco, dorado, celeste): cristal facetado, halos, estrella, pluma, estela.
Son provisionales hechas por codigo; la idea es reemplazarlas por texturas dibujadas a mano con el mismo nombre.
Salida: assets/heavenhell/textures/entity/holy_*.png
"""
import numpy as np, math, os
from PIL import Image, ImageDraw, ImageFilter
import vfx_demon_orb as base

OUT = base.OUT


def save(arr, name):
    base.save(arr, name)


def core():
    n = 64
    # facetas de cristal: cada celda de Voronoi con un brillo plano distinto, bordes claros
    r = np.random.default_rng(5)
    cells = 6
    pts = (np.stack(np.meshgrid(np.arange(cells), np.arange(cells), indexing='ij'), -1) + r.random((cells, cells, 2))) / cells
    pts = pts.reshape(-1, 2)
    ys, xs = np.meshgrid(np.arange(n) / n, np.arange(n) / n, indexing='ij')
    ds = []
    for px, py in pts:
        dx = np.abs(xs - py); dx = np.minimum(dx, 1 - dx)
        dy = np.abs(ys - px); dy = np.minimum(dy, 1 - dy)
        ds.append(np.sqrt(dx * dx + dy * dy))
    ds = np.stack(ds, 0)
    idx = ds.argmin(0)
    srt = np.sort(ds, 0)
    edge = np.clip(1 - (srt[1] - srt[0]) * cells * 5.0, 0, 1)
    shade = (np.array([r.random() for _ in pts])[idx])
    v = 0.78 + 0.22 * shade
    out = np.zeros((n, n, 4))
    out[..., 0] = 255 * np.clip(v * 0.93 + edge * 0.25, 0, 1)
    out[..., 1] = 255 * np.clip(v * 0.97 + edge * 0.2, 0, 1)
    out[..., 2] = 255
    gold = (shade > 0.78)
    out[..., 0][gold] = 255; out[..., 1][gold] = 228 * v[gold]; out[..., 2][gold] = 150 * v[gold]
    cyan = (shade < 0.18)
    out[..., 0][cyan] = 170 * v[cyan]; out[..., 1][cyan] = 215 * v[cyan]; out[..., 2][cyan] = 255
    out[..., 3] = 255
    save(out, 'holy_core.png')


def shell():
    n = 64
    f = base.fbm(n, 3, 4, 71)
    a = np.clip((f - 0.30) * 3.2, 0, 1)
    out = np.zeros((n, n, 4))
    out[..., 0] = 225 + 25 * f
    out[..., 1] = 238 + 15 * f
    out[..., 2] = 255
    out[..., 3] = 120 * a
    save(out, 'holy_shell.png')


def ring():
    S = 4
    n = 128 * S
    img = Image.new('L', (n, n), 0)
    d = ImageDraw.Draw(img)
    c = n / 2
    # tres halos finos con marcas de reloj y rombos en los puntos cardinales
    for R, w in [(58, 1.8), (48, 1.2), (36, 1.6)]:
        d.ellipse([c - R * S, c - R * S, c + R * S, c + R * S], outline=255, width=int(w * S))
    for k in range(48):
        a = k * math.tau / 48 if hasattr(math, 'tau') else k * 2 * math.pi / 48
        long = 5 if k % 4 == 0 else 2.5
        r0, r1 = 58 + 1, 58 + 1 + long
        d.line([c + r0 * S * math.cos(a), c + r0 * S * math.sin(a), c + r1 * S * math.cos(a), c + r1 * S * math.sin(a)], fill=255, width=S)
    for k in range(4):
        a = k * math.pi / 2
        for R, sz in [(58, 5), (48, 3.5)]:
            cx, cy = c + R * S * math.cos(a), c + R * S * math.sin(a)
            d.polygon([(cx + sz * S * math.cos(a), cy + sz * S * math.sin(a)), (cx - sz * 0.5 * S * math.sin(a), cy + sz * 0.5 * S * math.cos(a)),
                       (cx - sz * S * math.cos(a), cy - sz * S * math.sin(a)), (cx + sz * 0.5 * S * math.sin(a), cy - sz * 0.5 * S * math.cos(a))], fill=255)
    # runas cortas entre el halo medio e interno
    for k in range(12):
        a = k * 2 * math.pi / 12 + 0.13
        r0, r1 = 39, 45
        d.line([c + r0 * S * math.cos(a), c + r0 * S * math.sin(a), c + r1 * S * math.cos(a + 0.05), c + r1 * S * math.sin(a + 0.05)], fill=255, width=int(1.4 * S))
    v = np.asarray(img.resize((128, 128), Image.LANCZOS), dtype=float) / 255.0
    out = np.zeros((128, 128, 4))
    out[..., 0] = 255 * v
    out[..., 1] = 236 * v
    out[..., 2] = 170 + 85 * (1 - v)
    out[..., 2] *= v
    out[..., 3] = 255 * v
    save(out, 'holy_ring.png')


def trail():
    w, h = 64, 32
    ys, xs = np.mgrid[0:h, 0:w]
    c = (ys - (h - 1) / 2) / (h / 2)
    core_ = np.clip(1 - np.abs(c) * 2.6, 0, 1) ** 1.2
    halo = np.clip(1 - np.abs(c) * 1.05, 0, 1) ** 2.0
    barbs = 0.65 + 0.35 * np.sin((xs * 0.55 + np.abs(c) * 9.0) * 1.0)
    a = np.clip(core_ + 0.55 * halo * barbs, 0, 1)
    out = np.zeros((h, w, 4))
    out[..., 0] = 255 * np.clip(core_ + 0.8 * halo, 0, 1)
    out[..., 1] = 255 * np.clip(core_ * 0.95 + 0.75 * halo, 0, 1)
    out[..., 2] = 255 * np.clip(core_ * 0.9 + 0.35 * halo, 0, 1)
    out[..., 3] = 255 * a
    save(out, 'holy_trail.png')


def star():
    n = 64
    ys, xs = np.mgrid[0:n, 0:n]
    x = (xs - (n - 1) / 2) / (n / 2)
    y = (ys - (n - 1) / 2) / (n / 2)
    r = np.hypot(x, y)
    ang = np.arctan2(y, x)
    # 4 puntas largas y 4 cortas
    spike = np.maximum(np.abs(np.cos(ang * 2)) ** 14, 0.45 * np.abs(np.sin(ang * 2)) ** 14)
    shape = np.exp(-r * 3.2) * 0.9 + spike * np.exp(-r * 2.1)
    shape = np.clip(shape * (1 - r ** 3), 0, 1)
    out = np.zeros((n, n, 4))
    out[..., 0] = 255 * np.clip(shape * 1.1, 0, 1)
    out[..., 1] = 245 * np.clip(shape * 1.05, 0, 1)
    out[..., 2] = 210 * np.clip(shape, 0, 1)
    out[..., 3] = 255 * shape
    save(out, 'holy_star.png')


def feather():
    w, h = 32, 64
    S = 4
    img = Image.new('L', (w * S, h * S), 0)
    d = ImageDraw.Draw(img)
    cx = w * S / 2
    for k in range(150):
        t = k / 149
        y = (h - 3) * S * (1 - t) + 2 * S
        prof = math.sin(math.pi * min(1.0, 0.08 + t * 0.92)) ** 0.55 * (1 - 0.55 * t ** 2)
        half = (w * S * 0.47) * prof * (0.82 + 0.18 * math.sin(k * 1.7))
        sweep = half * (0.5 + 0.3 * t)
        d.line([cx, y, cx - half, y - sweep], fill=235, width=max(1, int(S * 0.8)))
        d.line([cx, y, cx + half, y - sweep], fill=235, width=max(1, int(S * 0.8)))
    d.line([cx, (h - 1) * S, cx, 0], fill=255, width=int(1.5 * S))
    v = np.asarray(img.resize((w, h), Image.LANCZOS), dtype=float) / 255.0
    t = np.linspace(0, 1, h)[:, None]
    out = np.zeros((h, w, 4))
    out[..., 0] = 255 * v
    out[..., 1] = (238 - 22 * (1 - t)) * v
    out[..., 2] = (250 - 90 * (1 - t)) * v
    out[..., 3] = 255 * v
    save(out, 'holy_feather.png')


def preview():
    names = ['holy_core', 'holy_shell', 'holy_ring', 'holy_trail', 'holy_star', 'holy_feather']
    sheet = Image.new('RGBA', (len(names) * 260, 260), (14, 18, 34, 255))
    for i, nme in enumerate(names):
        im = Image.open(os.path.join(OUT, nme + '.png')).convert('RGBA')
        s = max(1, 256 // max(im.size))
        im = im.resize((im.width * s, im.height * s), Image.NEAREST)
        sheet.alpha_composite(im, (i * 260, 0))
    p = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/holy_tex.png'
    sheet.save(p)
    print(p)


if __name__ == '__main__':
    core(); shell(); ring(); trail(); star(); feather(); preview()
