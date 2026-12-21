"""Hoja de sprites del HUD (barras, tira de XP, insignia de nivel), dibujada pixel a pixel con paleta fija.

Salida: textures/gui/hud_dark.png y hud_light.png (128x64). Diseño de las barras:
  marco de metal biselado (luz arriba-izquierda), cuenca oscura, relleno segmentado cada 9 px con una raya de brillo,
  y un adorno central propio de cada facción (esquirla carmesí / gema alada).
Uso: python3 tools/gui_hud.py [--preview]
"""
import sys
from PIL import Image

OUT = 'src/main/resources/assets/heavenhell/textures/gui/'
SCRATCH = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/'


def rgb(h):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


PAL = {
    'dark': dict(
        o='#0d0509', a='#8a7283', b='#56404f', c='#2f2029',
        t1='#050204', t2='#0e060b', t3='#170b12', t4='#22121b',
        R='#ff6b80', r='#c8243f', d='#6e1024', W='#ffb0bb',
        mana=['#e2c4ff', '#b06cf5', '#8238d0', '#55219a', '#2f1161'],
        blood=['#ffa6ae', '#e63c52', '#b52038', '#74132a', '#3f0a17'],
        xp=['#ffd2a0', '#ff913f', '#d65a20', '#8c2d13', '#4b1209'],
        glint='#fff0fa',
    ),
    'light': dict(
        o='#3d2a0c', a='#fff3c2', b='#e3b24f', c='#a8741f',
        t1='#0a1430', t2='#10204a', t3='#172d63', t4='#1f3a7a',
        R='#ffffff', r='#bfeeff', d='#5fb0e8', W='#ffffff',
        mana=['#f6fdff', '#a6e6ff', '#54b8f2', '#2c7bcc', '#184a90'],
        blood=['#ffb0b8', '#e8505e', '#b52a3a', '#781a2a', '#450c16'],
        xp=['#fff6c6', '#ffd95e', '#e3a72c', '#aa6c1a', '#603c10'],
        glint='#ffffff',
    ),
}

ORN = {
    'dark': [".....o.....",
             "....oRo....",
             "...ordro...",
             ".ocbrdrbco."],
    'light': [".....o.....",
              "....oWo....",
              "..oabWbao..",
              "oaabbWbbaao"],
}


class Sheet:
    def __init__(self, k):
        self.k = k
        self.p = {n: (rgb(v) if isinstance(v, str) else v) for n, v in PAL[k].items()}
        self.im = Image.new('RGBA', (128, 64), (0, 0, 0, 0))

    def px(self, x, y, c):
        self.im.putpixel((x, y), c)

    def col(self, name):
        return self.p[name]

    def frame(self, ox, oy, w, h, interior_top, interior_h, tiers, ornament=False):
        """Marco biselado. interior_top = fila (dentro del marco) donde empieza la cuenca; la cuenca va de x=2 a w-3."""
        P = self.col
        for y in range(h):
            for x in range(w):
                corner = (x in (0, w - 1)) and (y in (0, h - 1))
                if corner:
                    continue
                d = min(x, w - 1 - x, y, h - 1 - y)
                c = None
                inner = 2 <= x <= w - 3 and interior_top <= y < interior_top + interior_h
                if inner:
                    row = y - interior_top
                    c = P('t%d' % (1 + min(3, row * 4 // max(1, interior_h))))
                elif d == 0:
                    c = P('o')
                elif y == 1 or x == 1:
                    c = P('a')
                elif y == h - 2 or x == w - 2:
                    c = P('c')
                elif x in (2, w - 3) or y in (2, h - 3):
                    c = P('b') if not (y in (2, h - 3) and 2 <= x <= w - 3) else None
                    if y == 2 and 2 <= x <= w - 3 and y < interior_top:
                        c = P('t1')
                    if y == h - 3 and 2 <= x <= w - 3 and y >= interior_top + interior_h:
                        c = P('t4')
                else:
                    c = P('b')
                if c:
                    self.px(ox + x, oy + y, c)
        # muescas en el borde superior, cada 9 px, alineadas con los segmentos del relleno
        for k in range(1, 9):
            x = 2 + k * 9 - 1
            if 2 < x < w - 3:
                self.px(ox + x, oy + 1, P('c'))
        # remaches en los extremos
        self.px(ox + 1, oy + h // 2, P('r'))
        self.px(ox + w - 2, oy + h // 2, P('d'))

    def ornament(self, ox, oy):
        m = {'o': 'o', 'a': 'a', 'b': 'b', 'c': 'c', 'R': 'R', 'r': 'r', 'd': 'd', 'W': 'W'}
        for dy, row in enumerate(ORN[self.k]):
            for dx, ch in enumerate(row):
                if ch != '.':
                    self.px(ox + 37 + dx, oy + dy, self.col(m[ch]))

    def fill(self, ox, oy, w, h, ramp, glints):
        cols = [rgb(c) for c in ramp]
        for y in range(h):
            for x in range(w):
                c = cols[0] if y == 0 else cols[1] if y == 1 and h == 5 else cols[min(len(cols) - 1, y + (0 if h == 5 else 1))]
                if h == 3:
                    c = cols[(0, 2, 4)[y]]
                if x % 9 == 8 and y > 0:
                    c = cols[min(4, (cols.index(c) if c in cols else 2) + 1)]
                self.px(ox + x, oy + y, c)
        g = rgb(PAL[self.k]['glint'])
        for gx in glints:
            if gx < w:
                self.px(ox + gx, oy, g)

    def badge(self, ox, oy, rim_bright=False):
        P = self.col
        for y in range(15):
            half = 7 - abs(y - 7)
            for x in range(7 - half, 7 + half + 1):
                dx = x - 7
                edge = x in (7 - half, 7 + half)
                if edge:
                    c = P('o')
                elif (x == 8 - half or y == 1) and dy_up(y):
                    c = P('a')
                elif x == 6 + half or (y == 13 and True):
                    c = P('c')
                elif x == 8 - half:
                    c = P('a')
                else:
                    t = 1 + min(3, abs(y - 7) * 4 // 8)
                    c = P('t%d' % t)
                self.px(ox + x, oy + y, c)
        if rim_bright:
            for y in range(15):
                half = 7 - abs(y - 7)
                for x in (8 - half, 6 + half):
                    if half > 0 and 0 < y < 14:
                        self.px(ox + x, oy + y, P('R') if y < 8 else P('r'))
        # esquirlas en las puntas
        self.px(ox + 7, oy + 0, P('r'))
        self.px(ox + 7, oy + 14, P('d'))


def dy_up(y):
    return y <= 7


def build(k):
    s = Sheet(k)
    s.frame(0, 4, 85, 11, 3, 5, None)
    s.ornament(0, 0)
    s.frame(0, 16, 85, 7, 2, 3, None)
    s.badge(88, 16, False)
    s.badge(104, 16, True)
    s.fill(0, 32, 81, 5, PAL[k]['mana'], (10, 11, 37, 60, 61))
    s.fill(0, 38, 81, 5, PAL[k]['blood'], (7, 30, 31, 58))
    s.fill(0, 44, 81, 3, PAL[k]['xp'], (14, 50))
    return s.im


def preview():
    from PIL import ImageDraw
    sc = 6
    canvas = Image.new('RGBA', (2 * 100 * sc, 118 * sc), (56, 74, 48, 255))
    for i, k in enumerate(('dark', 'light')):
        sh = build(k)
        sh.save(OUT + 'hud_%s.png' % k)
        c = Image.new('RGBA', (100, 118), (46, 62, 40, 255))
        def put(src, x, y):
            c.alpha_composite(src, (x, y))
        def crop(x, y, w, h):
            return sh.crop((x, y, x + w, y + h))
        # blood (arriba), mana, xp
        put(crop(0, 0, 85, 15), 14, 8)
        put(crop(0, 38, 81, 5), 16, 8 + 7)   # blood lleno parcial (nota: se ve entero)
        put(crop(0, 0, 85, 15), 14, 28)
        put(crop(0, 32, 56, 5), 16, 28 + 7)
        put(crop(0, 16, 85, 7), 14, 48)
        put(crop(0, 44, 34, 3), 16, 50)
        put(crop(88, 16, 15, 15), 0, 52)
        put(crop(104, 16, 15, 15), 0, 72)
        canvas.alpha_composite(c.resize((100 * sc, 118 * sc), Image.NEAREST), (i * 100 * sc, 0))
    canvas.save(SCRATCH + 'hud_preview.png')


if __name__ == '__main__':
    for k in ('dark', 'light'):
        build(k).save(OUT + 'hud_%s.png' % k)
    if '--preview' in sys.argv:
        preview()
    print('ok')
