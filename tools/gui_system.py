"""Arte de la ventana del Sistema (pestañas Personaje y Habilidades) para los dos bandos.
Las posiciones son las mismas que usa SystemScreen.java. Uso: python3 tools/gui_system.py"""
import math, random
from PIL import Image, ImageDraw

OUT = 'src/main/resources/assets/heavenhell/textures/gui/'
W, H = 380, 236

THEMES = {
    'dark': dict(bg0=(24, 12, 26), bg1=(12, 6, 16), card=(32, 17, 36), card2=(22, 11, 27), edge=(122, 28, 54), edge_hi=(196, 52, 78),
                 trim=(112, 70, 176), trim_hi=(176, 132, 240), dark=(6, 2, 8), well=(10, 5, 14), btn=(78, 22, 44), btn_hi=(128, 34, 62),
                 off=(44, 34, 46), off_hi=(70, 58, 72)),
    'light': dict(bg0=(246, 240, 222), bg1=(228, 218, 192), card=(252, 248, 236), card2=(238, 230, 207), edge=(176, 128, 38),
                  edge_hi=(232, 190, 84), trim=(96, 152, 204), trim_hi=(150, 200, 238), dark=(92, 66, 30), well=(214, 202, 170),
                  btn=(238, 206, 120), btn_hi=(250, 228, 160), off=(208, 200, 182), off_hi=(226, 220, 204)),
}


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


def rgb(c):
    return tuple(c) + (255,)


def bevel(d, x, y, w, h, outer, hi, fill_top, fill_bot, cut=3):
    """Placa con esquinas recortadas, borde oscuro, filo de color y relleno en degradé."""
    def octo(i):
        x0, y0, x1, y1, c = x + i, y + i, x + w - 1 - i, y + h - 1 - i, max(0, cut - i)
        return [(x0 + c, y0), (x1 - c, y0), (x1, y0 + c), (x1, y1 - c), (x1 - c, y1), (x0 + c, y1), (x0, y1 - c), (x0, y0 + c)]
    d.polygon(octo(0), fill=rgb(outer))
    d.polygon(octo(1), fill=rgb(hi))
    for row in range(y + 2, y + h - 2):
        inset = 2 + max(0, cut - 2 - min(row - (y + 2), (y + h - 3) - row))
        d.line([(x + inset, row), (x + w - 1 - inset, row)], fill=lerp(fill_top, fill_bot, (row - y) / max(1, h - 1)))


def diamond(d, cx, cy, r, fill, line):
    d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=rgb(fill), outline=rgb(line))


def grain(img, box, amount, seed):
    rnd = random.Random(seed)
    px = img.load()
    for y in range(box[1], box[3]):
        for x in range(box[0], box[2]):
            r, g, b, a = px[x, y]
            if a and rnd.random() < 0.22:
                v = rnd.randint(-amount, amount)
                px[x, y] = (max(0, min(255, r + v)), max(0, min(255, g + v)), max(0, min(255, b + v)), a)


def corner(d, t, kind, x, y, sx, sy):
    """Remate de esquina: espinas para la Oscuridad, plumas para la Luz."""
    p = lambda dx, dy: (x + dx * sx, y + dy * sy)
    if kind == 'dark':
        d.polygon([p(-4, -4), p(22, 0), p(8, 3), p(3, 8), p(0, 22)], fill=rgb(t['edge']), outline=rgb(t['dark']))
        d.line([p(-2, -2), p(12, 1)], fill=rgb(t['edge_hi']))
        d.line([p(-2, -2), p(1, 12)], fill=rgb(t['edge_hi']))
        diamond(d, x + 2 * sx, y + 2 * sy, 4, t['trim'], t['dark'])
        d.point(p(2, 1), fill=rgb(t['trim_hi']))
    else:
        for i, length in enumerate((24, 18, 12)):
            d.polygon([p(-3, -3 + i * 3), p(length, -1 + i * 3), p(length - 5, 2 + i * 3), p(1, 2 + i * 3)],
                      fill=rgb(t['edge_hi'] if i == 0 else t['edge']), outline=rgb(t['dark']))
            d.polygon([p(-3 + i * 3, -3), p(-1 + i * 3, length), p(2 + i * 3, length - 5), p(2 + i * 3, 1)],
                      fill=rgb(t['edge_hi'] if i == 0 else t['edge']), outline=rgb(t['dark']))
        diamond(d, x + 2 * sx, y + 2 * sy, 5, t['trim'], t['dark'])
        d.point(p(1, 1), fill=rgb(t['trim_hi']))


def window(kind):
    t = THEMES[kind]
    img = Image.new('RGBA', (512, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    bevel(d, 2, 2, W - 4, H - 4, t['dark'], t['edge'], t['bg0'], t['bg1'], cut=7)
    d.rectangle([6, 6, W - 7, H - 7], outline=rgb(t['dark']))
    d.rectangle([7, 7, W - 8, H - 8], outline=lerp(t['edge'], t['bg1'], 0.55))
    # Sello de fondo, muy tenue.
    cx, cy = W // 2, H // 2 + 12
    for r in (88, 80, 52):
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=lerp(t['bg0'], t['trim'], 0.18))
    for i in range(6):
        a, b = i * math.pi / 3, (i + 2) * math.pi / 3
        d.line([(cx + 80 * math.cos(a), cy + 80 * math.sin(a)), (cx + 80 * math.cos(b), cy + 80 * math.sin(b))], fill=lerp(t['bg0'], t['trim'], 0.15))
    # Filete bajo el encabezado.
    for x in range(12, W - 12):
        fade = 1 - abs(x - W / 2) / (W / 2)
        d.point((x, 29), fill=lerp(t['bg0'], t['edge_hi'], min(1, fade * 1.6)))
        d.point((x, 30), fill=rgb(t['dark']))
    diamond(d, W // 2, 29, 4, t['trim'], t['dark'])
    return img, d, t


def card(d, t, x, y, w, h):
    bevel(d, x, y, w, h, t['dark'], lerp(t['edge'], t['bg1'], 0.25)[:3], t['card'], t['card2'], cut=4)
    for cx, cy in ((x + 5, y + 5), (x + w - 6, y + 5), (x + 5, y + h - 6), (x + w - 6, y + h - 6)):
        d.point((cx, cy), fill=rgb(t['trim_hi']))
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            d.point((cx + dx, cy + dy), fill=rgb(t['trim']))


def rule(d, t, x0, x1, y):
    for x in range(x0, x1):
        k = 1 - abs(x - (x0 + x1) / 2) / ((x1 - x0) / 2)
        d.point((x, y), fill=lerp(t['card'], t['edge_hi'], min(1, k * 1.8)))


def finish(img, d, t, kind, name, seed):
    for x, y, sx, sy in ((4, 4, 1, 1), (W - 5, 4, -1, 1), (4, H - 5, 1, -1), (W - 5, H - 5, -1, -1)):
        corner(d, t, kind, x, y, sx, sy)
    grain(img, (8, 8, W - 8, H - 8), 4, seed)
    img.save(OUT + f'system_{kind}_{name}.png')


def stats(kind):
    img, d, t = window(kind)
    card(d, t, 10, 34, 122, 192)
    card(d, t, 138, 34, 232, 192)
    # Pedestal del emblema.
    d.ellipse([47, 74, 95, 82], fill=lerp(t['card2'], t['dark'], 0.35))
    rule(d, t, 18, 124, 105)
    rule(d, t, 18, 124, 151)
    for i in range(5):
        y = 52 + i * 28
        bevel(d, 143, y, 222, 27, lerp(t['dark'], t['card'], 0.35)[:3], t['card2'], t['card2'], t['card2'], cut=2)
        bevel(d, 146, y + 3, 21, 21, t['dark'], t['trim'], t['well'], t['well'], cut=4)
    finish(img, d, t, kind, 'stats', 3)


def skills(kind):
    img, d, t = window(kind)
    card(d, t, 10, 34, 232, 152)
    card(d, t, 248, 34, 122, 192)
    card(d, t, 10, 189, 232, 37)
    bevel(d, 291, 42, 36, 36, t['dark'], t['trim'], t['well'], t['well'], cut=8)
    rule(d, t, 256, 362, 107)
    finish(img, d, t, kind, 'skills', 5)


def widgets(kind):
    t = THEMES[kind]
    img = Image.new('RGBA', (256, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Botones: normal, encima, apagado (24x16) y cuadrados 14x14.
    for i, (top, edge) in enumerate(((t['btn'], t['edge_hi']), (t['btn_hi'], t['trim_hi']), (t['off'], t['off_hi']))):
        bevel(d, i * 24, 0, 24, 16, t['dark'], edge, top, lerp(top, t['dark'], 0.3)[:3], cut=3)
        bevel(d, i * 14, 20, 14, 14, t['dark'], edge, top, lerp(top, t['dark'], 0.3)[:3], cut=2)
    # Pestañas: activa e inactiva (70x16).
    bevel(d, 0, 36, 70, 16, t['dark'], t['edge_hi'], t['btn_hi'], t['btn'], cut=5)
    bevel(d, 70, 36, 70, 16, t['dark'], lerp(t['edge'], t['bg1'], 0.5)[:3], t['card2'], t['bg1'], cut=5)
    # Marcos de habilidad (26x26): normal, elegido, bloqueado, encima.
    for i, edge in enumerate((t['edge'], t['trim_hi'], t['off_hi'], t['edge_hi'])):
        x = i * 26
        bevel(d, x, 54, 26, 26, t['dark'], edge, t['well'], lerp(t['well'], t['card'], 0.6)[:3], cut=6)
        if i == 1:
            d.rectangle([x + 3, 57, x + 22, 76], outline=rgb(t['trim']))
    attribute_icons(d, t)
    img.save(OUT + f'system_{kind}_widgets.png')


ICONS = [
    # fuerza (espada), agilidad (ala), vitalidad (corazón), espíritu (llama), voluntad (escudo)
    ["..........kk", ".........kwk", "........kwsk", ".......kwsk.", "..kk..kwsk..", "..kgkkwsk...", "...kgwsk....",
     "...kggk.....", "..kbkkgk....", ".kbk..kk....", "kbk.........", "kk.........."],
    ["............", ".....kkkkkk.", "...kkwwwwwk.", "..kwwssssk..", ".kwsskkkk...", ".kwwwwwk....", "kwssssk.....",
     "kwkkkk......", "kwwwk.......", "kssk........", "kkk.........", "............"],
    ["............", ".kkk....kkk.", "krrrk..krrrk", "krwrrkkrrrrk", "krwrrrrrrrrk", "krrrrrrrrrrk", ".krrrrrrrrk.",
     "..krrrrrrk..", "...krrrrk...", "....krrk....", ".....kk.....", "............"],
    [".....k......", "....kpk.....", "....kppk....", "...kpppk.k..", "..kpppppkpk.", ".kppwppppppk", ".kppwwppwppk",
     ".kppwwwwwppk", ".kpppwwwpppk", "..kpppppppk.", "...kkpppkk..", ".....kkk...."],
    ["............", ".kkkkkkkkkk.", ".kggggggggk.", ".kgwsssssgk.", ".kgssggsssk.", ".kgsggggsgk.", ".kgssggssgk.",
     "..kgssssgk..", "..kggssggk..", "...kggggk...", "....kggk....", ".....kk....."],
]


def attribute_icons(d, t):
    pal = {'k': (20, 8, 20), 'w': (250, 246, 235), 's': (160, 170, 196), 'g': (222, 172, 70), 'b': (132, 84, 48),
           'r': (206, 46, 72), 'p': (130, 110, 236)}
    for i, rows in enumerate(ICONS):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in pal:
                    d.point((i * 16 + 2 + x, 82 + 2 + y), fill=rgb(pal[ch]))


for kind in THEMES:
    stats(kind)
    skills(kind)
    widgets(kind)
print('ok')
