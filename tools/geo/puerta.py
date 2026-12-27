"""La puerta de grieta: arco de piedra de siete bloques con dos hojas que se abren. Dos versiones:
"gate_light" (mármol, oro y alas) y "gate_dark" (piedra negra, hierro, cuernos y cadenas, luz verde espectral).
Uso: python3 tools/geo/puerta.py <carpeta de vistas>"""
import math
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402

C = lambda h, a=255: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def mat(cols, seed, noise=0.12, bevel=0.7, pat=None):
    return Mat([C(c)[:3] for c in cols], seed=seed, noise=noise, bevel=bevel, pat=pat)


def bricks(bh, bw):
    """Sillares: juntas hundidas, desfasadas fila por medio, con el canto de arriba iluminado."""
    def pat(x, y, w, h, f):
        if f in ('up', 'down'):
            return 0
        off = (y // bh) % 2 * (bw // 2)
        if y % bh == bh - 1 or (x + off) % bw == 0:
            return -1.9
        return 0.8 if y % bh == 0 else random.Random((x + off) // bw * 31 + y // bh * 7).choice((-0.5, 0, 0, 0.4))
    return pat


THEMES = {
    'light': dict(
        stone=mat(['5c5668', '8c8694', 'bcb4b4', 'ded6c8', 'f6f0de'], 1, pat=bricks(8, 14)),
        trim=mat(['6a3e18', 'a26c26', 'd29c3c', 'f2c864', 'fff0ac'], 2, noise=0.06, bevel=1.0),
        door=mat(['4c4a6a', '74749c', 'a2a6c4', 'ccd0e2', 'eef0f8'], 3, noise=0.05),
        band=mat(['6a3e18', '98641f', 'c89434', 'eec05a', 'ffe89a'], 4, noise=0.05, bevel=1.0),
        horn=mat(['8a8098', 'b8b0c0', 'dcd6dc', 'f2eeee', 'ffffff'], 5, noise=0.04),
        glow=('fff6cc', 'ffd870', 'e89a40'), void=('fffbe8', 'ffe9a0', 'e8b45a', '8c6a48')),
    'dark': dict(
        stone=mat(['0e0c16', '1a1826', '2a2838', '3c3a4c', '54526a'], 11, pat=bricks(8, 14)),
        trim=mat(['181410', '30281e', '4c4030', '6e5c42', '948062'], 12, noise=0.14, bevel=1.0),
        door=mat(['0a0e14', '131a22', '1e2a32', '2c3c44', '40545a'], 13, noise=0.1),
        band=mat(['101014', '222228', '383842', '54545e', '7a7a84'], 14, noise=0.18, bevel=1.0),
        horn=mat(['241c18', '46382c', '6c5a44', '9a8664', 'cabc94'], 15, noise=0.1),
        glow=('e4fff0', '5cf0b0', '1c9c80'), void=('c8ffe4', '34c896', '0e5c58', '06141c')),
}


def build(kind):
    th = THEMES[kind]
    dark = kind == 'dark'
    hi, mid, low = (C(c) for c in th['glow'])
    m = Model('gate_' + kind, 512)
    m.bone('root', pivot=(0, 0, 0))
    base = m.bone('base', 'root')
    base.cube((-46, 0, -16), (92, 4, 30), th['stone'])
    base.cube((-40, 4, -12), (80, 3, 22), th['stone'])

    def rune(img, glow, r, face):
        """Columna de signos grabados que brillan."""
        x, y, w, h = r
        if face != 'north':
            return
        rnd = random.Random(w * h)
        cx = x + w // 2
        for gy in range(y + 8, y + h - 10, 11):
            cells = [(cx + dx, gy + dy) for dx, dy in ((0, 0), (0, 1), (0, 2), (0, 3), (0, 4))]
            for k in range(4):
                sx, sy = rnd.choice((-2, -1, 1, 2)), rnd.randrange(5)
                cells += [(cx + i, gy + sy) for i in range(min(sx, 0), max(sx, 0) + 1)]
            for p in cells:
                img.putpixel(p, mid)
                glow.putpixel(p, mid)
                img.putpixel((p[0], p[1] + 1), low if img.getpixel((p[0], p[1] + 1)) != mid else mid)

    for side, s in ((1, 'r'), (-1, 'l')):
        def X(x0, w):
            return x0 if side > 0 else -x0 - w
        p = m.bone('pillar_' + s, 'root')
        p.cube((X(26, 18), 7, -10), (18, 8, 18), th['stone'])
        p.cube((X(27, 16), 15, -9), (16, 3, 16), th['trim'])
        p.cube((X(28, 14), 18, -8), (14, 68, 14), th['stone'], deco=rune)
        p.cube((X(27, 16), 86, -9), (16, 3, 16), th['trim'])
        p.cube((X(26, 18), 89, -10), (18, 7, 18), th['stone'])
        # contrafuerte y pináculo
        p.cube((X(42, 6), 7, -6), (6, 46, 10), th['stone'])
        p.cube((X(42, 4), 53, -5), (4, 14, 8), th['trim'])
        p.cube((X(31, 8), 96, -5), (8, 8, 8), th['trim'])
        p.cube((X(33, 4), 104, -3), (4, 8, 4), th['horn'])
        p.cube((X(34, 2), 112, -2), (2, 6, 2), th['horn'])
        # brasero con llama
        lamp = m.bone('flame_' + s, 'root', (35 * side, 58, -12))
        p.cube((X(32, 6), 52, -15), (6, 3, 7), th['band'])
        p.cube((X(34, 2), 46, -10), (2, 6, 2), th['band'])

        def flame(img, glow, r, face):
            x, y, w, h = r
            tile = Image.new('RGBA', (w, h), (0, 0, 0, 0))
            if face not in ('up', 'down') and w and h:
                d = ImageDraw.Draw(tile)
                d.polygon([(w // 2, 0), (w - 1, h * 0.6), (w - 2, h - 1), (1, h - 1), (0, h * 0.6)], fill=low)
                d.polygon([(w // 2, 2), (w - 2, h * 0.7), (w // 2, h - 1), (1, h * 0.7)], fill=mid)
                d.polygon([(w // 2, h // 2), (w // 2 + 1, h - 2), (w // 2 - 1, h - 2)], fill=hi)
            for i in range(w):
                for j in range(h):
                    img.putpixel((x + i, y + j), tile.getpixel((i, j)))
                    glow.putpixel((x + i, y + j), tile.getpixel((i, j)))
        lamp.cube((X(31, 8), 55, -12), (8, 12, 0), th['trim'], deco=flame)
        lamp.cube((X(35, 0), 55, -16), (0, 12, 8), th['trim'], deco=flame)

    # arco apuntado, en escalones
    arch = m.bone('arch', 'root')
    for i, (inner, y) in enumerate(((22, 91), (18, 96), (13, 101), (7, 106))):
        for side in (1, -1):
            x0 = inner if side > 0 else -inner - 12
            arch.cube((x0, y, -8 - (i % 2)), (12, 7, 14), th['stone'])
            arch.cube((inner - 2 if side > 0 else -inner, y - 1, -9), (2, 8, 3), th['trim'])
    arch.cube((-8, 110, -10), (16, 10, 18), th['stone'])

    def eye(img, glow, r, face):
        x, y, w, h = r
        if face != 'north':
            return
        cx, cy = x + w / 2 - 0.5, y + h / 2 - 0.5
        for i in range(x, x + w):
            for j in range(y, y + h):
                d = abs(i - cx) * 0.8 + abs(j - cy) * (1.6 if dark else 1.0)
                if d < 6:
                    col = hi if d < 1.8 else mid if d < 3.6 else low
                    if dark and abs(i - cx) < 1 and d < 5:
                        col = C('06141c')
                    img.putpixel((i, j), col)
                    glow.putpixel((i, j), col)
    arch.cube((-8, 108, -12), (16, 14, 2), th['trim'], deco=eye)
    # tímpano sobre las hojas
    arch.cube((-26, 91, -3), (52, 8, 6), th['stone'])
    arch.cube((-18, 99, -2), (36, 8, 4), th['stone'])
    arch.cube((-26, 89, -5), (52, 2, 9), th['trim'])

    crest = m.bone('crest', 'root')
    if dark:
        for side in (1, -1):
            X = lambda x0, w: x0 if side > 0 else -x0 - w
            for x0, y, w, h in ((8, 116, 10, 8), (16, 120, 7, 9), (21, 127, 5, 9), (23, 135, 3, 9), (23, 143, 2, 6)):
                crest.cube((X(x0, w), y, -7), (w, h, 7), th['horn'])
    else:
        def wing(side):
            def deco(img, glow, r, face):
                x, y, w, h = r
                if face not in ('north', 'south'):
                    return
                tile = Image.new('RGBA', (w, h), (0, 0, 0, 0))
                d = ImageDraw.Draw(tile)
                for i in range(8, -1, -1):
                    bx, by = i * w / 11, h * 0.42 - i * h * 0.045
                    tip = (min(w - 1, bx + w * 0.26), h - 1 - abs(i - 5) * 3)
                    d.polygon([(bx, by), (bx + 7, by - 2), (tip[0] + 2, tip[1] - 6), tip, (tip[0] - 4, tip[1] - 7)],
                              fill=C('f2eeee') if i % 2 else C('dcd6dc'), outline=C('8a8098'))
                    d.line([(bx + 3, by + 3), (tip[0] - 1, tip[1] - 3)], fill=C('b8b0c0'))
                d.line([(0, h * 0.55), (w * 0.3, h * 0.2), (w * 0.68, 1), (w - 1, h * 0.22)], fill=C('d29c3c'), width=3)
                d.line([(0, h * 0.55 - 1), (w * 0.3, h * 0.2 - 1), (w * 0.68, 0)], fill=C('fff0ac'))
                if (face == 'north') != (side < 0):
                    tile = tile.transpose(Image.FLIP_LEFT_RIGHT)
                for i in range(w):
                    for j in range(h):
                        img.putpixel((x + i, y + j), tile.getpixel((i, j)))
            return deco
        for side in (1, -1):
            crest.cube((6 if side > 0 else -52, 100, 1 + side * 0.1), (46, 40, 0), th['horn'], deco=wing(side))

    # lo que hay del otro lado
    void = m.bone('void', 'root', (0, 49, 3))

    def vortex(img, glow, r, face):
        x, y, w, h = r
        if face not in ('north', 'south'):
            return
        cols = [C(c) for c in th['void']]
        rnd = random.Random(7)
        for i in range(w):
            for j in range(h):
                dx, dy = (i - w / 2) / (w / 2), (j - h / 2) / (h / 2)
                d = math.hypot(dx, dy)
                swirl = math.sin(d * 13 - math.atan2(dy, dx) * 3) * 0.35
                k = min(3, max(0, int((d + swirl * d) * 3.4 + rnd.random() * 0.5)))
                img.putpixel((x + i, y + j), cols[k])
                glow.putpixel((x + i, y + j), cols[k])
    void.cube((-26, 7, 3), (52, 84, 0), th['door'], deco=vortex)

    # las dos hojas
    def leaf(side):
        def deco(img, glow, r, face):
            x, y, w, h = r
            if face not in ('north', 'south'):
                return
            tile = img.crop((x, y, x + w, y + h))
            d = ImageDraw.Draw(tile)
            lit = Image.new('RGBA', (w, h), (0, 0, 0, 0))
            g = ImageDraw.Draw(lit)
            pal = [tuple(c) + (255,) for c in th['door'].pal] if hasattr(th['door'], 'pal') else None
            edge_d, edge_l = (C('4c4a6a'), C('eef0f8')) if not dark else (C('05080c'), C('587078'))
            gold_d, gold, gold_l = (C('6a3e18'), C('d29c3c'), C('fff0ac')) if not dark else (C('121216'), C('54545e'), C('94949e'))
            # la hoja se dibuja con el encuentro (la junta del medio) a la derecha
            for top, bot in ((6, 34), (40, 76)):
                d.rectangle([3, top, w - 4, bot], outline=edge_d)
                d.line([(4, bot + 1), (w - 3, bot + 1)], fill=edge_l)
                d.line([(w - 3, top + 1), (w - 3, bot + 1)], fill=edge_l)
                d.rectangle([6, top + 3, w - 7, bot - 3], outline=edge_d)
                d.line([(7, top + 4), (w - 8, top + 4)], fill=edge_l)
            if dark:
                # medio cráneo astado partido por la junta
                d.polygon([(w - 1, 46), (w - 8, 47), (w - 11, 53), (w - 9, 60), (w - 5, 62), (w - 5, 68), (w - 1, 69)],
                          fill=C('9a8664'), outline=C('241c18'))
                d.line([(w - 8, 48), (w - 16, 43), (w - 17, 35)], fill=C('6c5a44'), width=3)
                d.line([(w - 10, 46), (w - 17, 41), (w - 17, 36)], fill=C('cabc94'))
                d.polygon([(w - 8, 53), (w - 4, 55), (w - 5, 58), (w - 8, 57)], fill=C('0a0e14'))
                g.polygon([(w - 7, 55), (w - 5, 56), (w - 6, 57)], fill=mid)
                d.line([(w - 2, 63), (w - 2, 68)], fill=C('241c18'))
                for i in range(11):     # garras
                    d.point((5 + i, 12 + i), fill=C('05080c'))
                    d.point((9 + i, 10 + i), fill=C('05080c'))
                    d.point((13 + i, 8 + i), fill=C('05080c'))
            else:
                # medio sol con rayos partido por la junta
                cx, cy = w, 56
                for k in range(9):
                    a = math.pi / 2 + k * math.pi / 8
                    ln = 21 if k % 2 == 0 else 15
                    d.line([(cx + math.cos(a) * 9, cy - math.sin(a) * 9), (cx + math.cos(a) * ln, cy - math.sin(a) * ln)],
                           fill=gold, width=2 if k % 2 == 0 else 1)
                d.ellipse([cx - 9, cy - 9, cx + 8, cy + 9], fill=gold, outline=gold_d)
                d.ellipse([cx - 6, cy - 6, cx + 5, cy + 6], fill=gold_l)
                g.ellipse([cx - 3, cy - 3, cx + 2, cy + 3], fill=hi)
                d.polygon([(w // 2, 11), (w // 2 + 5, 19), (w // 2, 30), (w // 2 - 5, 19)], outline=gold, fill=C('ccd0e2'))
                g.line([(w // 2, 15), (w // 2, 25)], fill=mid)
            # junta luminosa
            g.line([(w - 1, 2), (w - 1, h - 3)], fill=mid)
            tile.alpha_composite(lit)
            if (face == 'north') == (side < 0):
                tile = tile.transpose(Image.FLIP_LEFT_RIGHT)
                lit = lit.transpose(Image.FLIP_LEFT_RIGHT)
            for i in range(w):
                for j in range(h):
                    img.putpixel((x + i, y + j), tile.getpixel((i, j)))
                    glow.putpixel((x + i, y + j), lit.getpixel((i, j)))
        return deco

    for side, s in ((1, 'r'), (-1, 'l')):
        X = lambda x0, w: x0 if side > 0 else -x0 - w
        door = m.bone('door_' + s, 'root', (26 * side, 7, -2))
        door.cube((X(0, 26), 7, -2), (26, 84, 4), th['door'], deco=leaf(side))
        for y in (12, 44, 82):
            door.cube((X(9, 17), y, -3), (17, 4, 6), th['band'])
            for rx in (11, 17, 23):
                door.cube((X(rx, 2), y + 1, -4), (2, 2, 1), th['trim'])
        # argolla
        for x0, y0, w, h in ((3, 36, 8, 2), (3, 28, 8, 2), (3, 30, 2, 6), (9, 30, 2, 6)):
            door.cube((X(x0, w), y0, -5), (w, h, 2), th['band' if dark else 'trim'])
        door.cube((X(5, 4), 36, -5), (4, 4, 3), th['trim'])

    if dark:
        # cadenas colgando de los pilares
        for side in (1, -1):
            for k in range(11):
                t = k / 10
                x = (29 - 20 * t) * side
                y = 86 - 22 * math.sin(t * math.pi / 1.7)
                crest.cube((x - 2, y, -13), (4, 5, 1) if k % 2 == 0 else (1, 5, 3), th['band'])

    S, I, O = 'easeInOutSine', 'easeInQuad', 'easeOutQuad'
    shake = [(t / 20, ((1 if t % 2 else -1) * 0.8 * (1 - t / 44), -150 * (1 - t / 40) ** 1.6, 0)) for t in range(0, 41, 2)]
    flame = {'scale': [(0, (1, 1, 1)), (0.3, (1.1, 1.25, 1.1)), (0.55, (0.9, 0.85, 0.9)), (0.8, (1.05, 1.15, 1.05)), (1.2, (1, 1, 1))]}
    m.anim('rise', 2.0, False, root={'pos': shake})
    m.anim('closed', 1.2, True, flame_r=flame, flame_l=flame)

    def swing(sg):
        return {'rot': [(0, (0, 0, 0)), (0.5, (0, sg * 3, 0), I), (0.7, (0, sg * 2, 0), S), (2.2, (0, sg * 108, 0), S), (2.5, (0, sg * 102, 0), O)]}
    m.anim('open', 2.5, False, door_r=swing(-1), door_l=swing(1))
    return m


if __name__ == '__main__':
    out = sys.argv[1]
    for kind in THEMES:
        m = build(kind)
        img, glow = m.export()
        kw = dict(size=(520, 640), scale=3.7, focus=(0, 70, 0))
        m.sheet(img, glow, out + '/' + m.name + '.png', views=(('closed', 0.0, 0.0), ('closed', 0.0, 0.55), ('open', 2.5, 0.35)), **kw)
