"""Accesorios y materiales en 32x32 con relieve calculado (luz arriba a la izquierda) y contorno selectivo."""
import json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = '/home/claude/mod-minecraft'
TEX = ROOT + '/src/main/resources/assets/heavenhell/textures/item'
MOD = ROOT + '/src/main/resources/assets/heavenhell/models/item'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/items'
N, K = 32, 8

GOLD = [(70, 50, 30), (118, 88, 48), (166, 132, 72), (210, 178, 108), (244, 222, 160)]
STEEL = [(40, 46, 62), (82, 92, 112), (130, 140, 158), (182, 190, 204), (232, 236, 244)]
TEAL = [(18, 52, 62), (30, 92, 100), (56, 142, 144), (112, 196, 188), (200, 244, 228)]
PAPER = [(120, 100, 70), (176, 154, 112), (214, 196, 152), (236, 222, 184), (250, 242, 214)]
RED = [(60, 10, 14), (110, 20, 26), (160, 32, 38), (204, 62, 62), (240, 112, 100)]
CLOAK = [(10, 8, 18), (22, 18, 38), (38, 30, 62), (58, 46, 90), (84, 68, 124)]
FEATH = [(12, 10, 18), (28, 24, 38), (52, 46, 68), (86, 78, 106), (128, 118, 150)]
EMBER = [(90, 30, 20), (150, 56, 26), (210, 100, 40), (246, 156, 70), (255, 214, 140)]
FLESH = [(30, 8, 16), (62, 14, 26), (98, 24, 38), (140, 42, 56), (186, 78, 90)]
IRON = [(14, 14, 20), (30, 30, 42), (52, 52, 70), (80, 80, 104), (116, 114, 142)]
IVORY = [(150, 146, 158), (196, 190, 190), (228, 222, 208), (244, 238, 222), (254, 250, 238)]
WAX_L = [(110, 84, 34), (168, 134, 58), (214, 182, 96), (240, 214, 134), (255, 240, 184)]
WAX_D = [(40, 10, 12), (82, 20, 22), (126, 36, 34), (168, 60, 48), (208, 98, 70)]


class Canvas:
    def __init__(self):
        self.img = Image.new('RGBA', (N, N), (0, 0, 0, 0))

    def layer(self, draw_fn, ramp, blur=1.4, light=(-0.7, -0.7), strength=1.6, outline=True, flat=False, bias=0.0):
        big = Image.new('L', (N * K, N * K), 0)
        d = ImageDraw.Draw(big)
        draw_fn(d, K)
        mask = big.resize((N, N), Image.LANCZOS).point(lambda v: 255 if v > 118 else 0)
        m = np.array(mask, dtype=np.float32) / 255.0
        if m.sum() == 0:
            return self
        h = np.array(mask.filter(ImageFilter.GaussianBlur(blur)), dtype=np.float32) / 255.0
        gy, gx = np.gradient(h)
        shade = -(gx * light[0] + gy * light[1]) * strength * 4.0
        nsteps = len(ramp) - 1
        base = nsteps / 2.0 + bias
        px = self.img.load()
        edge = np.zeros_like(m)
        for y in range(N):
            for x in range(N):
                if m[y, x] > 0:
                    t = base + shade[y, x] * nsteps * 0.5 + (h[y, x] - 0.6) * 1.2
                    if flat:
                        t = base
                    i = max(0, min(nsteps, int(round(t))))
                    px[x, y] = ramp[i] + (255,)
        if outline:
            dark = tuple(int(c * 0.45) for c in ramp[0])
            for y in range(N):
                for x in range(N):
                    if m[y, x] == 0 and px[x, y][3] == 0:
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                            xx, yy = x + dx, y + dy
                            if 0 <= xx < N and 0 <= yy < N and m[yy, xx] > 0:
                                px[x, y] = dark + (255,)
                                break
        return self

    def dots(self, pts, color):
        px = self.img.load()
        for x, y in pts:
            if 0 <= x < N and 0 <= y < N:
                px[x, y] = color + (255,)
        return self

    def save(self, name, parent='item/generated'):
        self.img.save(os.path.join(TEX, name + '.png'))
        json.dump({"parent": parent, "textures": {"layer0": "heavenhell:item/" + name}},
                  open(os.path.join(MOD, name + '.json'), 'w'), indent=2)


def poly(pts):
    return lambda d, k: d.polygon([(x * k, y * k) for x, y in pts], fill=255)


def ell(box):
    return lambda d, k: d.ellipse([c * k for c in box], fill=255)


def rect(box):
    return lambda d, k: d.rectangle([box[0] * k, box[1] * k, box[2] * k - 1, box[3] * k - 1], fill=255)


def many(*fns):
    def f(d, k):
        for g in fns:
            g(d, k)
    return f


def line(pts, w):
    return lambda d, k: d.line([(x * k, y * k) for x, y in pts], fill=255, width=int(w * k))


def hexa(cx, cy, r, rot=0):
    return [(cx + r * math.cos(math.radians(60 * i + rot)), cy + r * math.sin(math.radians(60 * i + rot))) for i in range(6)]


def ring():
    c = Canvas()
    def band(d, k):
        d.ellipse([7 * k, 9 * k, 25 * k, 29 * k], fill=255)
        d.ellipse([11 * k, 13 * k, 21 * k, 25 * k], fill=0)
    c.layer(band, GOLD, blur=1.8, strength=1.8)
    c.layer(poly([(16, 3), (21, 8), (16, 13), (11, 8)]), TEAL, blur=1.2, strength=1.2)
    c.layer(poly([(16, 5), (19, 8), (16, 11), (13, 8)]), TEAL, blur=0.8, flat=False, bias=1.0, outline=False)
    c.dots([(15, 6), (16, 6)], TEAL[4])
    c.save('system_ring')


def amulet():
    c = Canvas()
    c.layer(line([(5, 2), (9, 12), (16, 18)], 1.0), STEEL, blur=0.6, flat=True)
    c.layer(line([(27, 2), (23, 12), (16, 18)], 1.0), STEEL, blur=0.6, flat=True)
    c.layer(poly(hexa(16, 21, 9.5, 30)), GOLD, blur=1.8, strength=1.6)
    c.layer(poly(hexa(16, 21, 6.2, 30)), IRON, blur=1.2, strength=1.0)
    c.layer(poly(hexa(16, 21, 3.4, 30)), TEAL, blur=1.0, strength=1.2, bias=0.8)
    c.dots([(15, 20), (16, 20)], TEAL[4])
    c.save('system_amulet')


def talisman():
    c = Canvas()
    c.layer(poly([(9, 2), (23, 2), (23, 27), (20, 29), (17, 27), (14, 29), (11, 27), (9, 29)]), PAPER, blur=1.4, strength=0.8)
    c.layer(rect((8, 1, 24, 3)), GOLD, blur=0.8, strength=1.0)
    c.layer(rect((8, 26, 24, 28)), GOLD, blur=0.8, strength=1.0, outline=False)
    c.layer(many(line([(16, 6), (16, 22)], 1.2), line([(12, 10), (20, 10)], 1.0), line([(12, 15), (20, 15)], 1.0),
                 line([(13, 19), (19, 19)], 1.0), ell((14, 5, 18, 9))), RED, blur=0.5, flat=True, outline=False)
    c.layer(many(line([(15, 28), (15, 31)], 1.0), line([(17, 28), (17, 31)], 1.0)), GOLD, blur=0.5, flat=True)
    c.save('talisman')


def cloak():
    c = Canvas()
    c.layer(poly([(10, 3), (22, 3), (28, 12), (30, 29), (22, 26), (16, 30), (10, 26), (2, 29), (4, 12)]), CLOAK, blur=2.0, strength=1.6)
    c.layer(poly([(11, 3), (21, 3), (23, 9), (16, 13), (9, 9)]), CLOAK, blur=1.2, strength=1.4, bias=-0.6)
    c.layer(many(line([(11, 13), (9, 27)], 0.8), line([(16, 14), (16, 28)], 0.8), line([(21, 13), (23, 27)], 0.8)), CLOAK, blur=0.6, flat=True, bias=-1.0, outline=False)
    c.layer(ell((14, 11, 18, 15)), GOLD, blur=1.0, strength=1.2)
    c.save('shadow_cloak')


def feather():
    c = Canvas()
    c.layer(poly([(4, 28), (6, 28), (27, 4), (24, 3), (14, 8), (9, 16)]), FEATH, blur=1.8, strength=1.2)
    c.layer(poly([(24, 3), (27, 4), (28, 9), (22, 12), (17, 18), (11, 22), (14, 14)]), FEATH, blur=1.2, strength=1.2, bias=-0.4)
    c.layer(line([(5, 28), (26, 4)], 0.8), FEATH, blur=0.5, flat=True, bias=2.0, outline=False)
    c.layer(many(line([(24, 4), (27, 6)], 0.7), line([(21, 8), (26, 10)], 0.7), line([(18, 12), (23, 14)], 0.7)), EMBER, blur=0.5, flat=True, bias=1.0, outline=False)
    c.save('abyss_feather')


def heart():
    c = Canvas()
    c.layer(poly([(16, 29), (4, 16), (4, 9), (9, 4), (14, 5), (16, 8), (18, 5), (23, 4), (28, 9), (28, 16)]), FLESH, blur=2.2, strength=1.6)
    c.layer(many(line([(10, 8), (14, 16), (12, 22)], 0.7), line([(21, 8), (17, 16), (19, 23)], 0.7), line([(16, 11), (16, 19)], 0.7)), EMBER, blur=0.4, flat=True, bias=0.5, outline=False)
    c.layer(many(line([(5, 14), (27, 20)], 1.2), line([(6, 20), (26, 12)], 1.2)), IRON, blur=0.8, strength=1.0)
    c.layer(ell((14, 13, 18, 17)), EMBER, blur=0.8, strength=1.0)
    c.save('abaddon_heart')


def seal(name, ramp, light):
    c = Canvas()
    c.layer(ell((3, 3, 29, 29)), ramp, blur=2.2, strength=1.5)
    c.layer(many(ell((6, 6, 26, 26))), ramp, blur=1.2, strength=-1.0 if False else 1.0, bias=-0.5)
    if light:
        rays = [line([(16 + 5 * math.cos(math.radians(a_)), 16 + 5 * math.sin(math.radians(a_))), (16 + 9 * math.cos(math.radians(a_)), 16 + 9 * math.sin(math.radians(a_)))], 1.3) for a_ in range(0, 360, 45)]
        c.layer(many(ell((12, 12, 20, 20)), *rays), ramp, blur=0.7, bias=-1.7, outline=False)
    else:
        c.layer(many(poly([(16, 26), (10, 14), (22, 14)]), poly([(10, 14), (7, 6), (12, 11)]), poly([(22, 14), (25, 6), (20, 11)])), ramp, blur=0.8, bias=1.4, outline=False)
    c.save(name)


def abaddon_seal():
    seal('abaddon_seal', IRON, False)


def main():
    ring(); amulet(); talisman(); cloak(); feather(); heart()
    seal('herald_seal_light', WAX_L, True)
    seal('herald_seal_dark', WAX_D, False)
    seal('abaddon_seal', IRON, False)
    names = ['system_ring', 'system_amulet', 'talisman', 'shadow_cloak', 'abyss_feather', 'abaddon_heart', 'herald_seal_light', 'herald_seal_dark', 'abaddon_seal']
    sheet = Image.new('RGBA', (len(names) * 170, 170), (48, 48, 56, 255))
    for i, n in enumerate(names):
        im = Image.open(os.path.join(TEX, n + '.png')).resize((160, 160), Image.NEAREST)
        sheet.alpha_composite(im, (i * 170 + 5, 5))
    sheet.save(SCR + '/trinkets.png')


if __name__ == '__main__':
    main()
