"""Texturas de efectos dibujadas pixel a pixel: píxeles duros, paleta corta, formas decididas una por una.

Reemplaza a vfx_demon_orb.py / vfx_holy.py. Cada textura se arma con trazos explícitos (grietas con puntos a mano, anillos con
espinas en ángulos elegidos, plumas con barbas en diagonal), sin ruido aleatorio ni suavizado.
Uso: python3 tools/vfx_pixel.py [--preview]
"""
import math
import sys
from PIL import Image

OUT = 'src/main/resources/assets/heavenhell/textures/entity/'
SCRATCH = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/'


def c(h, a=255):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def line(im, pts, plot, wrap=True):
    """Bresenham entre puntos consecutivos; plot(x,y,i) recibe el índice del píxel a lo largo del trazo."""
    n = 0
    w, h = im.size
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx + dy
        x, y = x0, y0
        while True:
            plot(x % w if wrap else x, y % h if wrap else y, n)
            n += 1
            if x == x1 and y == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x += sx
            if e2 <= dx:
                err += dx
                y += sy


def put(im, x, y, col):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), col)


# ---------------------------------------------------------------- demonio

def demon_core():
    im = Image.new('RGBA', (64, 64), c('#14040a'))
    paths = [
        [(2, 6), (10, 10), (14, 19), (24, 22), (30, 32), (41, 35), (46, 46), (58, 50), (63, 58)],
        [(14, 19), (9, 28), (11, 38), (5, 47)],
        [(30, 32), (27, 43), (31, 53), (28, 63)],
        [(41, 35), (50, 28), (56, 18), (62, 12)],
        [(24, 22), (26, 12), (33, 6), (35, 0)],
        [(46, 46), (40, 55), (44, 63)],
        [(10, 10), (4, 16), (2, 24)],
        [(56, 18), (52, 9), (57, 3)],
    ]
    glow, edge, mid, hot, white = c('#2a0810'), c('#5c0e20'), c('#c8321f'), c('#ff9a3a'), c('#fff0b0')
    for p in paths:  # halo ancho
        line(im, p, lambda x, y, i: [put(im, x + dx, y + dy, glow) for dx in (-2, -1, 0, 1, 2) for dy in (-2, -1, 0, 1, 2) if abs(dx) + abs(dy) <= 3])
    for p in paths:
        line(im, p, lambda x, y, i: [put(im, x + dx, y + dy, edge) for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))])
    for p in paths:
        line(im, p, lambda x, y, i: [put(im, x + dx, y + dy, mid) for dx, dy in ((0, 0), (1, 0), (0, 1))])
    for p in paths:
        line(im, p, lambda x, y, i: put(im, x, y, white if i % 11 == 5 else hot))
    for x, y in ((8, 33), (20, 5), (36, 49), (52, 38), (60, 28), (18, 52), (47, 7)):
        put(im, x, y, hot)
        put(im, x + 1, y, edge)
    return im


def smoke(size, palette, seed_shift=0.0):
    """Humo con bandas ondulantes cuantizadas a 3 niveles y tramado Bayer; tileable."""
    im = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            u, v = x / size * 2 * math.pi, y / size * 2 * math.pi
            f = (math.sin(u * 2 + math.sin(v) * 1.4 + seed_shift) + math.sin(v * 3 + math.cos(u * 2) * 1.2) * 0.8
                 + math.sin((u + v) * 2 + 1.3) * 0.6) / 2.4
            f = (f + 1) * 0.5  # 0..1
            t = f * 3.0 - 0.7
            lvl = int(t)
            frac = t - lvl
            if frac * 16 > BAYER[y % 4][x % 4]:
                lvl += 1
            lvl = max(0, min(3, lvl))
            if lvl:
                im.putpixel((x, y), palette[lvl - 1])
    return im


def demon_shell():
    return smoke(64, [c('#3a0c1c', 110), c('#5e1630', 155), c('#8e2640', 200)])


def ring_layer(size, rings, bodies):
    """rings: lista de dicts(R, t, arcs=[(a0,a1)], thorns=[(ang, len, side)])."""
    im = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    cx = cy = size / 2 - 0.5
    dark, body, light, tip = bodies
    for y in range(size):
        for x in range(size):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            ang = math.degrees(math.atan2(dy, dx)) % 360
            col = None
            for ring in rings:
                R, t = ring['R'], ring['t']
                d = r - R
                inarc = any((a0 <= ang <= a1) if a0 <= a1 else (ang >= a0 or ang <= a1) for a0, a1 in ring['arcs'])
                if inarc and abs(d) <= t / 2:
                    col = light if d < -t / 2 + 1 else dark if d > t / 2 - 1 else body
                for tang, ln, side in ring['thorns']:
                    da = (ang - tang + 180) % 360 - 180
                    s = abs(math.radians(da)) * r
                    u = (d - t / 2) if side > 0 else (-d - t / 2)
                    if 0 <= u <= ln:
                        wmax = 3.4 * (1 - u / ln) + 0.4
                        if s <= wmax and (side > 0) == (d > 0):
                            col = tip if u > ln * 0.7 else body if s < wmax * 0.5 else dark
            if col:
                im.putpixel((x, y), col)
    return im


def demon_ring():
    rings = [
        dict(R=58, t=4, arcs=[(10, 95), (120, 200), (225, 330)],
             thorns=[(20, 12, 1), (50, 8, -1), (80, 11, 1), (130, 10, 1), (160, 13, 1), (190, 7, -1), (240, 12, 1), (275, 9, 1), (310, 13, 1)]),
        dict(R=45, t=3, arcs=[(0, 60), (85, 170), (200, 260), (285, 350)],
             thorns=[(15, 6, -1), (40, 5, 1), (110, 7, -1), (140, 5, 1), (225, 6, -1), (320, 7, -1)]),
    ]
    return ring_layer(128, rings, (c('#4a0a1a'), c('#b82434'), c('#ff7a4a'), c('#ffd070')))


def demon_trail():
    im = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    rows = {16: c('#fff0b0'), 15: c('#ffb04a'), 17: c('#ffb04a'), 14: c('#e0561f'), 18: c('#e0561f'),
            13: c('#8e1c26', 200), 19: c('#8e1c26', 200), 12: c('#4a0c1a', 120), 20: c('#4a0c1a', 120)}
    for y, col in rows.items():
        for x in range(64):
            put(im, x, y, col)
    # hebras: tramos más claros desplazados, a mano
    for y, spans in ((13, [(4, 12), (30, 40), (52, 58)]), (19, [(0, 6), (22, 31), (44, 54)]),
                     (11, [(9, 14), (36, 41)]), (21, [(16, 21), (48, 52)]), (15, [(18, 26), (46, 60)])):
        for a, b in spans:
            for x in range(a, b):
                put(im, x, y, c('#ff8a3a') if y in (15, 13, 19) else c('#a02a2a', 150))
    for x in range(0, 64, 3):
        put(im, x, 16, c('#ffffff'))
    return im


# ---------------------------------------------------------------- luz

def holy_core():
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    ramp = [c('#ffffff'), c('#e0f8ff'), c('#9fe0ff'), c('#56b0ec'), c('#2f78c4'), c('#ffe08a')]
    cx = cy = 31.5
    for y in range(64):
        for x in range(64):
            dx, dy = x - cx, y - cy
            r = max(abs(dx), abs(dy)) * 0.45 + (abs(dx) + abs(dy)) * 0.55
            if r > 31:
                continue
            band = int(r / 7)
            sector = int(((math.degrees(math.atan2(dy, dx)) + 360) % 360) // 45)
            k = min(4, band + (1 if sector % 2 else 0))
            if r > 28.5:
                k = 5
            im.putpixel((x, y), ramp[k])
    for ang in range(0, 360, 45):
        a = math.radians(ang)
        for r in range(0, 28):
            put(im, round(31.5 + math.cos(a) * r), round(31.5 + math.sin(a) * r), ramp[0] if r < 20 else ramp[1])
    return im


def holy_shell():
    return smoke(64, [c('#b8e4ff', 90), c('#dff4ff', 130), c('#ffffff', 175)], 1.7)


def holy_ring():
    size = 128
    im = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    cx = cy = size / 2 - 0.5
    gold, white, pale = c('#e8b848'), c('#fff6d0'), c('#9fe0ff')
    ticks = {58: (12, 5), 46: (12, 3)}
    for y in range(size):
        for x in range(size):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            ang = (math.degrees(math.atan2(dy, dx)) + 360) % 360
            col = None
            for R, t in ((61, 2), (51, 1), (40, 2)):
                d = r - R
                if abs(d) <= t / 2 + 0.25:
                    col = white if d < 0 else gold
            for R0, (n, ln) in ticks.items():
                step = 360 / (n * 2)
                k = round(ang / step)
                if abs(ang - k * step) * r * math.pi / 180 <= 0.6 and R0 + 2 <= r <= R0 + 2 + ln and k % 2 == 0:
                    col = gold
            if col:
                im.putpixel((x, y), col)
    for ang in (0, 90, 180, 270):  # rombos en los puntos cardinales
        a = math.radians(ang)
        px, py = round(cx + math.cos(a) * 61), round(cy + math.sin(a) * 61)
        for dx in range(-3, 4):
            for dy in range(-3, 4):
                if abs(dx) + abs(dy) <= 3:
                    put(im, px + dx, py + dy, white if abs(dx) + abs(dy) <= 1 else gold)
    for ang in range(15, 360, 30):  # marcas de runa entre los anillos
        a = math.radians(ang)
        for r in range(44, 49):
            put(im, round(cx + math.cos(a) * r), round(cy + math.sin(a) * r), pale if r % 2 else gold)
    return im


def holy_trail():
    im = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    rows = {16: c('#ffffff'), 15: c('#fff6c8'), 17: c('#fff6c8'), 14: c('#bfeeff'), 18: c('#bfeeff'),
            13: c('#6cc0f0', 190), 19: c('#6cc0f0', 190), 12: c('#3a7ed0', 110), 20: c('#3a7ed0', 110)}
    for y, col in rows.items():
        for x in range(64):
            put(im, x, y, col)
    for sx in (10, 40):  # destellos en cruz
        for d in range(-3, 4):
            put(im, sx + d, 16, c('#ffffff'))
            put(im, sx, 16 + d, c('#ffffff') if abs(d) < 3 else c('#bfeeff'))
    for x in range(0, 64, 5):
        put(im, x, 11, c('#9fe0ff', 140))
        put(im, (x + 2) % 64, 21, c('#9fe0ff', 140))
    return im


def holy_star():
    im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    cx = cy = 31.5
    for y in range(64):
        for x in range(64):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r < 15 and (r * 3 > BAYER[y % 4][x % 4] * 3 + 6) and r > 6:
                im.putpixel((x, y), c('#9fe0ff', 70 if r > 11 else 110))
    for y in range(64):
        for x in range(64):
            dx, dy = x - cx, y - cy
            for along, across in ((abs(dy), abs(dx)), (abs(dx), abs(dy))):
                if 0 < along <= 31:
                    w = 2.4 * (1 - along / 31) ** 1.3
                    if across <= w:
                        im.putpixel((x, y), c('#ffffff') if across < 0.9 and along < 24 else c('#fff2b0'))
    for sx in (1, -1):
        for sy in (1, -1):
            for t in range(2, 13):
                put(im, round(cx + sx * t * 0.8), round(cy + sy * t * 0.8), c('#fff2b0') if t < 9 else c('#9fe0ff'))
    for dx in range(-2, 3):
        for dy in range(-2, 3):
            if abs(dx) + abs(dy) <= 3:
                put(im, 31 + dx, 31 + dy, c('#ffffff'))
    return im


def holy_feather():
    im = Image.new('RGBA', (32, 64), (0, 0, 0, 0))
    body, shade, hi, shaft, edge = c('#f6f1e2'), c('#cdc4ad'), c('#ffffff'), c('#e0b860'), c('#a89878')
    for y in range(2, 62):
        t = (y - 2) / 59
        hw = 13 * math.sin(math.pi * (t * 0.92 + 0.04)) ** 0.75
        cxs = 15.5 + 1.6 * math.sin(t * 2.2)
        for x in range(32):
            dx = x - cxs
            if abs(dx) > hw:
                continue
            if abs(dx) < 1.2:
                put(im, x, y, shaft)
                continue
            side = 1 if dx > 0 else -1
            k = (abs(dx) + t * 22 * 0.6 * 1) % 4  # barbas en diagonal
            col = shade if k < 1.0 else hi if k > 3.0 and abs(dx) < hw * 0.6 else body
            if abs(dx) > hw - 1:
                col = edge if y % 3 else body
            put(im, x, y, col)
    for y in range(58, 64):
        put(im, 15, y, shaft)
    return im


JOBS = {
    'demon_orb_core': demon_core, 'demon_orb_shell': demon_shell, 'demon_ring_broken': demon_ring, 'demon_trail': demon_trail,
    'holy_core': holy_core, 'holy_shell': holy_shell, 'holy_ring': holy_ring, 'holy_trail': holy_trail,
    'holy_star': holy_star, 'holy_feather': holy_feather,
}

if __name__ == '__main__':
    made = {}
    for name, fn in JOBS.items():
        made[name] = fn()
        made[name].save(OUT + name + '.png')
    if '--preview' in sys.argv:
        sc = 4
        W = sum(im.width * sc + 10 for im in made.values())
        H = max(im.height * sc for im in made.values())
        sh = Image.new('RGBA', (W, H), (34, 34, 44, 255))
        x = 0
        for im in made.values():
            sh.alpha_composite(im.resize((im.width * sc, im.height * sc), Image.NEAREST), (x, 0))
            x += im.width * sc + 10
        sh.save(SCRATCH + 'fx_pixel.png')
    print('ok')
