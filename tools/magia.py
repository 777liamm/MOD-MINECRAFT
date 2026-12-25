"""Arte de la magia, pixel por pixel: particulas animadas, sellos con runas, llamas y envolturas.

Cada escuela tiene siluetas propias (no es el mismo dibujo teñido):
  umbra  = torcido, con puas y colmillos
  soul   = redondo, con colas y calaveras
  holy   = cruces, prismas, plumas, halos
  blood  = gotas pesadas
Bordes duros, 3-4 tonos, sin desenfoques ni ruido al azar. Uso: python3 tools/magia.py <carpeta_vista> [--write]
"""
import math
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = ROOT + '/src/main/resources/assets/heavenhell/textures/'
OUT = {}


def c(h, a=255):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def pal(s):
    return [c(h) for h in s.split()]


# 1 borde oscuro, 2 cuerpo, 3 luz, 4 nucleo casi blanco
UMBRA = pal('1c0832 5a1c94 a44ae0 f2c8ff')
SOUL = pal('052e30 0f8674 48e0a8 e6fff0')
HOLY = pal('8a4a0c e09a20 ffd95a fffbe8')
BLOOD = pal('2c0210 82081e d4222e ffa08c')
PALS = {'umbra': UMBRA, 'soul': SOUL, 'holy': HOLY, 'blood': BLOOD}


def art(rows, p, size=None):
    """Dibujo a mano: '.' vacio, 1-4 tonos de la paleta. Se centra en un lienzo de 'size'."""
    w, h = max(len(r) for r in rows), len(rows)
    n = size or max(w, h)
    im = Image.new('RGBA', (n, n))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch != '.':
                im.putpixel((x + (n - w) // 2, y + (n - h) // 2), p[int(ch) - 1])
    return im


def put(school, name, frames):
    for i, f in enumerate(frames):
        OUT['particle/%s_%s_%d' % (school, name, i)] = f


# ================================================================ motas (chispa que titila)
put('umbra', 'mote', [art(r, UMBRA, n) for n, r in (
    (8, ['....1...', '...131..', '.1134...', '..34431.', '.13443..', '...4311.', '..131...', '...1....']),
    (10, ['......1...', '..1..131..', '..131131..', '...1343...', '.11344311.', '...3443...', '...1431...',
          '..131.131.', '..1....1..', '..........']),
    (8, ['........', '..1..1..', '...31...', '..1443..', '..3441..', '...13...', '..1..1..', '........']))])
put('soul', 'mote', [art(r, SOUL, n) for n, r in (
    (8, ['........', '...11...', '..1331..', '.134431.', '.134431.', '..1331..', '...11...', '........']),
    (10, ['...11.....', '..1231....', '...1331...', '..133331..', '.13444431.', '.13414141.', '.13444431.',
          '..133331..', '...1111...', '..........']),
    (8, ['.1......', '.21.....', '..231...', '..3443..', '.34444..', '..3443..', '...33...', '........']))])
put('holy', 'mote', [art(r, HOLY, n) for n, r in (
    (8, ['...3....', '...3....', '...4....', '3344433.', '...4....', '...3....', '...3....', '........']),
    (10, ['....2.....', '....3.....', '.2..4..2..', '..3.4.3...', '23444444432', '..3.4.3...', '.2..4..2..',
          '....3.....', '....2.....', '..........']),
    (8, ['........', '.3....3.', '..3..3..', '...44...', '...44...', '..3..3..', '.3....3.', '........']))])

# ================================================================ esquirlas
put('umbra', 'shard', [art(r, UMBRA, 16) for r in (
    ['..........11....', '.........131....', '........1341....', '.......13421....', '..11..134221....', '..131.34221.....',
     '...133422211....', '....1342221311..', '....134221.111..', '...134221.......', '...14221........', '..13211.........',
     '..1311..........', '.111............', '.1..............'],
    ['.1..............', '.11.............', '.131............', '..1431..........', '..13421.........', '...14221..11....',
     '...124221.131...', '....1242221.....', '.....1242221....', '...11.1224221...', '...1311.122241..', '..........12241.',
     '...........1231.', '.............111', '..............1.'],
    ['......1.........', '.....131........', '.....141........', '....1342........', '....1342...11...', '...134221..131..',
     '...13422211311..', '...1342222231...', '....13422221....', '....1342221.....', '.....142221.....', '......1221......',
     '......121.......', '.......11.......', '.......1........'])])
put('soul', 'shard', [art(r, SOUL, 16) for r in (
    ['.........111....', '.......113441...', '......1344431...', '.....13443211...', '....1344211.....', '...1344211......',
     '...134221.......', '..134221........', '..134221........', '..13421.........', '..13421.........', '...1421.........',
     '...1211.........', '....11..........'],
    ['....111.........', '...144311.......', '...1344431......', '....1123441.....', '......113441....', '.......113441...',
     '........12431...', '.........12431..', '.........12431..', '..........1231..', '..........1231..', '..........1221..',
     '..........1121..', '...........11...'],
    ['................', '..11......11....', '..141....141....', '..1341..1431....', '...13411431.....', '....134431......',
     '.....1441.......', '.....1441.......', '....124421......', '...12311321.....', '..1231..1321....', '..121....121....',
     '..11......11....'])])
put('holy', 'shard', [art(r, HOLY, 16) for r in (
    ['...........11...', '.........11441..', '........134431..', '.......1344321..', '......13443221..', '.....13443221...',
     '....13443221....', '...13443221.....', '..13443221......', '..1443221.......', '..1433211.......', '..132211........',
     '..1111..........'],
    ['.......1........', '......141.......', '.....13421......', '.....13421......', '....1344221.....', '....1344221.....',
     '....1344221.....', '....1344221.....', '....1344221.....', '.....13421......', '.....13421......', '......121.......',
     '.......1........'],
    ['..11............', '..1441..........', '..134431........', '...1234431......', '....12344431....', '.....12234431...',
     '......1223441...', '.......12234.1..', '........12231...', '.........1221...', '..........111...'])])

# ================================================================ brasas, chispas, volutas, plumas
put('umbra', 'ember', [art(r, UMBRA, 10) for r in (
    ['..........', '......31..', '.....34...', '....343...', '...13441..', '....143...', '...43.....', '..31......'],
    ['..........', '..3.......', '..13......', '...44.....', '....43....', '...14431..', '....1..3..', '........1.'])])
put('holy', 'spark', [art(r, HOLY, 12) for r in (
    ['.....2......', '.....3......', '.....3......', '.....4......', '....444.....', '23344444332.', '....444.....',
     '.....4......', '.....3......', '.....3......', '.....2......'],
    ['............', '.....3......', '.....4......', '.....4......', '...34443....', '.344444443..', '...34443....',
     '.....4......', '.....4......', '.....3......'],
    ['............', '............', '..2.....2...', '...3...3....', '....343.....', '.....4......', '....343.....',
     '...3...3....', '..2.....2...'])])
put('soul', 'wisp', [art(r, SOUL, 16) for r in (
    ['.............1..', '............11..', '...........12...', '..........121...', '.........122....', '........1231....',
     '......11231.....', '....1133331.....', '...134443331....', '..13444443321...', '..13414414321...', '..13444444321...',
     '...134411431....', '....13333311....', '.....11111......'],
    ['................', '...........111..', '..........12....', '..........12....', '.........122....', '.......11231....',
     '.....1123321....', '....133333321...', '...13444443321..', '..1344444443.1..', '..1341444143....', '..1344444443....',
     '...13441444.....', '....133333......', '.....1111.......'],
    ['.........111....', '............1...', '............21..', '...........121..', '.........11221..', '.......1123221..',
     '.....113333321..', '....1334443321..', '...134444443....', '...141444143....', '...144444443....', '...13444443.....',
     '....133133......', '.....111.1......'])])
put('holy', 'feather', [art(r, HOLY, 24) for r in (
    ['..................11....', '................11441...', '..............114433....', '.............13443......',
     '...........113443344....', '..........13344434......', '.........1334443........', '........13344433.3......',
     '.......1334434433.......', '......133443443.........', '.....13344344...........', '.....1334434.33.........',
     '....13344433............', '....1334433.............', '...13344.3..............', '...1334333..............',
     '...13333................', '...1221.................', '..122...................', '..12....................',
     '.12.....................', '.1......................'],
    ['........1111............', '.......144441...........', '......13444431..........', '.....1334443331.........',
     '.....13344433.1.........', '....133344333...........', '....133344.3331.........', '....13334433331.........',
     '....133.443333..........', '....133344333...........', '.....13344.3331.........', '.....1333443331.........',
     '......133443331.........', '.......133433...........', '........13433...........', '.........143............',
     '.........12.............', '.........12.............', '..........12............', '..........12............',
     '...........1............'],
    ['........................', '........................', '.1......................', '.121....................',
     '..11221....111111.......', '....1122113444444111....', '.....13342233344444411..', '....133333322233344441..',
     '.....1333.333322233341..', '......133333.33333222341', '........13333333.33.111.', '..........113333331.....',
     '.............11111......'])])


# ================================================================ humo en bloques (se rompe, no se difumina)
def puff(p, frame, curl):
    n = 32
    base = [(16, 17, 9), (10, 14, 6), (22, 14, 6.5), (13, 22, 6), (21, 22, 5.5), (16, 10, 6)]
    holes = [[], [(11, 25, 3)], [(11, 24, 4), (25, 13, 3.5), (17, 16, 2.5)],
             [(11, 23, 5), (24, 13, 5), (17, 16, 4), (16, 6, 3)], [(12, 22, 7), (23, 14, 7), (17, 15, 6), (17, 6, 5), (22, 24, 5)]]
    grow = 0.86 + frame * 0.06
    mask = set()
    for x in range(n):
        for y in range(n):
            if any((x - 16 - (cx - 16) * grow) ** 2 + (y - 16 - (cy - 16) * grow) ** 2 <= (r * grow) ** 2 for cx, cy, r in base) \
                    and not any((x - cx) ** 2 + (y - cy) ** 2 <= r * r for cx, cy, r in holes[frame]):
                mask.add((x, y))
    im = Image.new('RGBA', (n, n))
    a = (235, 215, 190, 150, 110)[frame]
    for x, y in mask:
        edge = any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        low = (x, y + 3) not in mask or (x + 2, y + 2) not in mask
        high = (x - 2, y - 3) not in mask
        col = p[0] if edge and low else p[1] if low or edge else p[2] if high else p[1]
        im.putpixel((x, y), col[:3] + (a,))
    for pts, tone in curl:
        if frame < 3:
            for x, y in pts:
                if (x, y) in mask:
                    im.putpixel((x, y), p[tone][:3] + (a,))
    return im


def spiral(cx, cy, r, turns, phase, sign=1):
    pts = []
    for i in range(48):
        t = i / 47.0
        a = phase + sign * t * turns * math.tau
        pts.append((round(cx + math.cos(a) * r * (1 - t * 0.75)), round(cy + math.sin(a) * r * (1 - t * 0.75))))
    return pts


MIST_PAL = {'umbra': pal('0e0420 2a0c50 6a2aa8 000000'), 'soul': pal('04201e 0b4e48 2aa888 000000'),
            'holy': pal('a8701c e8bc58 fff0b0 000000'), 'blood': pal('26020c 5c0616 a81824 000000')}
for school, p in MIST_PAL.items():
    put(school, 'mist', [puff(p, f, [(spiral(12, 15, 6, 1.1, 2.5 + f * 0.5), 2), (spiral(21, 18, 5, 0.9, 5.5 + f * 0.5, -1), 2)])
                         for f in range(5)])

# ================================================================ llamas de particula (4 cuadros)
FLAMES = {
    'umbra': [
        ['.......1........', '......121...1...', '..1...121..121..', '..11..1231.131..', '..121.1231.121..', '..1231123211231.',
         '...123223322321.', '..1122233323321.', '..1223334333322.', '.12233344433322.', '.12233444443321.', '.12233444443321.',
         '..1223344433221.', '...11223332211..', '.....1111111....'],
        ['...........1....', '..1.......121...', '..11..1...131...', '..121.11.1231...', '...1211211231...', '...1231231232...',
         '..112332332321..', '..122333333321..', '.1223334433322..', '.12233444433321.', '.12334444443321.', '.12233444443321.',
         '..1223344433221.', '...11223332211..', '.....1111111....'],
        ['.....1..........', '....121.........', '....131....1....', '...1231...121...', '...12321..131.1.', '..112332.12311..',
         '..1223332233221.', '..1223333333221.', '.12233344333221.', '.12334444433322.', '.12334444443321.', '.12233444443321.',
         '..1223344433221.', '...11223332211..', '.....1111111....'],
        ['........1.......', '.......121......', '...1...131...1..', '...121.1231.11..', '..1231.1231121..', '..12321233.231..',
         '..123333333321..', '.12233334333221.', '.12233344433321.', '.12334444443321.', '.12334444443321.', '.12233444443321.',
         '..1223344433221.', '...11223332211..', '.....1111111....']],
    'soul': [
        ['.........11.....', '........121.....', '.......1231.....', '......12321.....', '.....123321.11..', '....12333211221.',
         '...1233333322...', '..123334433321..', '..123344443321..', '.1233414414321..', '.1233414414321..', '.1233444444321..',
         '..12334114321...', '...123333321....', '.....11111......'],
        ['......111.......', '.........12.....', '........121.....', '.......1231.....', '..11..12321.....', '..12212333321...',
         '...12233333321..', '..123334433321..', '.1233344443321..', '.1233414414321..', '.1233414414321..', '.1233444444321..',
         '..12334114321...', '...123333321....', '.....11111......'],
        ['....11..........', '.....121........', '......1231......', '......12321.....', '......123321....', '.11..1233321....',
         '.122123333321...', '...1233443332...', '..123344443321..', '..1233414414321.', '..1233414414321.', '..1233444444321.',
         '...12334114321..', '....123333321...', '......11111.....'],
        ['................', '.......111......', '......12321.....', '.....1233.21....', '.....123..21....', '....12332.1.....',
         '...1233333211...', '..123334433321..', '..123344443321..', '.1233414414321..', '.1233414414321..', '.1233444444321..',
         '..12334114321...', '...123333321....', '.....11111......']],
    'holy': [
        ['.......1........', '.......2........', '......131.......', '......131.......', '.....12321......', '..1..12321..1...',
         '..12.13431.21...', '..131234321.31..', '.1231234321.321.', '.1232334332.321.', '.12323444323321.', '.12333444333321.',
         '..123344443321..', '...1233443321...', '....11222211....'],
        ['................', '.......1........', '.......2........', '..1...131...1...', '..2...131...2...', '..31.12321.13...',
         '..121.343.121...', '..13123432131...', '.1231234432321..', '.1232344443321..', '.1233344443321..', '.1233344443321..',
         '..123344443321..', '...1233443321...', '....11222211....'],
        ['.......2........', '.......3........', '......131.......', '.....12321......', '.....12321......', '....1234321.....',
         '.1..1234321..1..', '.12.1234321.21..', '.13123443213.1..', '.1232344432321..', '.1233344433321..', '.1233344443321..',
         '..123344443321..', '...1233443321...', '....11222211....'],
        ['................', '...1.......1....', '...2...1...2....', '...31..2..13....', '...121.3.121....', '....13131.31....',
         '..1..23432..1...', '..12123432121...', '.1231234432321..', '.1232344443321..', '.1233344443321..', '.1233344443321..',
         '..123344443321..', '...1233443321...', '....11222211....']]}
for school, frames in FLAMES.items():
    put(school, 'flame', [art(r, PALS[school], 16) for r in frames])


# ================================================================ alfabeto de runas (5x7, propio)
RUNES = [r.split('/') for r in (
    'x.../xx../x.x./x..x/x.../x.../xx..', '..x../.x.x./x...x/..x../..x../.x.x./x...x', 'xxxx./...x./..x../.x.../xxxxx/..x../..x..',
    'x...x/x...x/.x.x./..x../.x.x./.x.x./.xxx.', '..x../..x../xxxxx/x.x.x/..x../.x.../x....', 'xxxxx/x...x/x.x../x.x../x.xxx/x..../xxxxx',
    'x...x/.x.x./..x../xxxxx/..x../.x.x./x...x', 'x.x.x/x.x.x/.xxx./..x../..x../..x../.xxx.', '...xx/..x../.x.../xxxx./...x./..x../xx...',
    '..x../.xxx./x.x.x/..x../x.x.x/.xxx./..x..', 'xx.../..x../..x../..xxx/..x.x/..x.x/xx...', '.x.x./.x.x./xxxxx/.x.x./xxxxx/x...x/.....')]


class Disco:
    def __init__(self, n=128):
        self.n, self.m = n, (n - 1) / 2.0
        self.im = Image.new('RGBA', (n, n))

    def p(self, x, y, col):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < self.n and 0 <= y < self.n:
            self.im.putpixel((x, y), col)

    def at(self, ang, r):
        a = math.radians(ang)
        return self.m + math.sin(a) * r, self.m - math.cos(a) * r

    def aro(self, r, col, w=1, cortes=()):
        for x in range(self.n):
            for y in range(self.n):
                d = math.hypot(x - self.m, y - self.m)
                if r - w / 2.0 <= d < r + w / 2.0:
                    ang = math.degrees(math.atan2(x - self.m, self.m - y)) % 360
                    if not any((ang - a0) % 360 < l for a0, l in cortes):
                        self.im.putpixel((x, y), col)

    def linea(self, pts, col, w=1):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
            for i in range(n + 1):
                x, y = x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n
                for k in range(w):
                    self.p(x + k, y, col)

    def polar(self, pts, col, w=1):
        self.linea([self.at(a, r) for a, r in pts], col, w)

    def runa(self, ang, r, i, col, k=1):
        cx, cy = self.at(ang, r)
        x0, y0 = int(cx) - 2, int(cy) - 3
        for y, row in enumerate(RUNES[i % len(RUNES)]):
            for x, ch in enumerate(row):
                if ch == 'x':
                    self.p(x0 + x, y0 + y, col)

    def dibujo(self, x0, y0, rows, tonos, espejo=False):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != '.':
                    self.p(x0 - x if espejo else x0 + x, y0 + y, tonos[ch])

    def sello(self, ang, r, radio, col, dentro=None):
        cx, cy = self.at(ang, r)
        for x in range(self.n):
            for y in range(self.n):
                d = math.hypot(x - cx, y - cy)
                if d <= radio:
                    self.im.putpixel((x, y), col if d > radio - 1.5 else (0, 0, 0, 0))
        if dentro:
            dentro(cx, cy)


def sello_umbra(p):
    """Circulo de pacto: aro roto, colmillos hacia adentro, tres zarpazos y un ojo rasgado."""
    d = Disco()
    o, m, l, b = p
    d.aro(62, m, 2, ((20, 34), (148, 12), (251, 47)))
    d.aro(59, o, 1, ((10, 50), (140, 30), (250, 60)))
    for a, largo in ((0, 13), (31, 6), (72, 9), (111, 5), (138, 11), (180, 14), (203, 6), (229, 10), (318, 12), (343, 6)):
        d.polar([(a - 5, 61), (a - 1, 61 - largo * 0.55), (a + 3, 61 - largo)], l)
        d.polar([(a + 5, 61), (a + 2, 61 - largo * 0.5), (a + 3, 61 - largo)], m)
    for i, a in enumerate(range(14, 374, 27)):
        d.runa(a + (i % 3) * 2, 44, i * 5 + 1, l if i % 4 else b)
    d.aro(36, m, 1, ((66, 24), (195, 40)))
    d.aro(33, o, 2, ((300, 30),))
    for base in (60, 180, 300):
        for k in (-7, 0, 7):
            d.polar([(base + k - 4, 19), (base + k + 3, 25), (base + k + 7, 31), (base + k + 9, 38 - abs(k) // 2)], l if k == 0 else m)
    cuerno = ['l..........', 'll.........', '.ll........', '.lll.......', '..lll......', '..llll.....', '...llll....',
              '....lllll..', '.....llllll', '.......llll', '.........ll']
    for esp, x0 in ((False, 46), (True, 81)):
        d.dibujo(x0, 49, cuerno, {'l': l}, esp)
    ojo = [(-13, 0), (-8, -5), (0, -7), (8, -5), (13, 0), (8, 5), (0, 7), (-8, 5), (-13, 0)]
    d.linea([(d.m + x, 66 + y) for x, y in ojo], l)
    d.dibujo(61, 60, ['..bb..', '..bb..', '.bbbb.', '.bmmb.', 'bbmmbb', 'bbmmbb', 'bbmmbb', '.bmmb.', '.bbbb.', '..bb..', '..bb..',
                      '..bb..'], {'b': b, 'm': m})
    return d.im


def sello_soul(p):
    """Circulo de almas: lunas, cadena de cuentas, seis fuegos y una calavera."""
    d = Disco()
    o, m, l, b = p
    d.aro(62, m, 1)
    d.aro(58, l, 2, ((48, 14), (168, 14), (288, 14)))
    for i in range(36):
        x, y = d.at(i * 10 + 5, 53)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1)) if i % 3 == 0 else ((0, 0),):
            d.p(x + dx, y + dy, l if i % 3 == 0 else m)
    for i, a in enumerate(range(0, 360, 24)):
        d.runa(a + 4, 44, i * 7 + 3, l)
    d.aro(36, m, 1)
    fuego = ['..l..', '.ll..', '.lll.', 'll.ll', 'lbbbl', '.lll.']
    for k, a in enumerate(range(0, 360, 60)):
        d.sello(a + 30, 36, 7.5, m, lambda cx, cy, k=k: d.dibujo(int(cx) + (-2 if k % 2 == 0 else 3), int(cy) - 3, fuego,
                                                                  {'l': l, 'b': b}, k % 2 == 1))
        d.polar([(a + 44, 33), (a + 60, 24), (a + 76, 33)], o)
    d.aro(21, l, 1, ((150, 60),))
    craneo = ['......bbbbbbbb......', '...bbbllllllllbbb...', '..bllllllllllllllb..', '.llllllllllllllllll.',
              '.llllllllllllllllll.', 'lll....llllll....lll', 'll......llll......ll', 'll......llll......ll',
              'lll....ll..ll....lll', 'llllllll....llllllll', '.lllllll.ll.lllllll.', '..llllllllllllllll..',
              '....ll.ll.ll.ll.....', '....ll.ll.ll.ll.....', '.....llllllllll.....']
    d.dibujo(54, 56, craneo, {'l': l, 'b': b})
    return d.im


def sello_holy(p):
    """Circulo celestial: doble halo, rayos alternos, runas, cruz de estrella y dos alas."""
    d = Disco()
    o, m, l, b = p
    d.aro(62, l, 1)
    d.aro(59, m, 2)
    for i, a in enumerate(range(0, 360, 15)):
        if i % 6 == 0:
            d.polar([(a - 3, 50), (a, 58), (a + 3, 50), (a, 42), (a - 3, 50)], b)
        else:
            d.polar([(a, 57), (a, 52 if i % 2 else 49)], l if i % 2 else m)
    for i, a in enumerate(range(0, 360, 20)):
        if a % 90:
            d.runa(a, 43, i + 2, l)
    d.aro(36, l, 1)
    d.aro(34, o, 1)
    for a in (45, 135, 225, 315):
        def estrella(cx, cy):
            for k in range(-4, 5):
                d.p(cx + k, cy, b if abs(k) < 2 else l)
                d.p(cx, cy + k, b if abs(k) < 2 else l)
        d.sello(a, 35, 7, l, estrella)
    ala = ['bb.......................', 'bbbb.....................', '.bbbbb...................', '..bbbbbbb................',
           '..llbbbbbbbb.............', '...lllbbbbbbbbbb.........', '...m.lllllbbbbbbbbbbb....', '....mm.lllllllbbbbbbbbbb.',
           '....m.mm.llllllllllbbbbbb', '.....m..m..lllllllllllbb.', '.....mm.mm.m.llllllllll..', '......m..m..m..llllllll..',
           '.......m..m..mm.lllllll..', '........m..m...m..llll...', '...........m....m..ll....']
    for esp, x0 in ((False, 34), (True, 93)):
        d.dibujo(x0, 52, ala, {'b': b, 'l': l, 'm': m}, esp)
    for y in range(40, 92):
        col = b if 48 < y < 80 else l
        d.p(63, y, col)
        d.p(64, y, col)
    for x in range(56, 72):
        d.p(x, 47, l)
        d.p(x, 48, b)
    d.aro(9, b, 1, ((150, 60), (330, 60)))
    return d.im


OUT['entity/fx_sigil_umbra'] = sello_umbra(pal('4a1884 8c34d0 c878ff f8e0ff'))
OUT['entity/fx_sigil_soul'] = sello_soul(pal('0c6458 1ea888 6cf4bc eafff4'))
OUT['entity/fx_sigil_holy'] = sello_holy(pal('b87414 e8a82c ffe074 fffcec'))


def anillo_particula(school, p, huecos):
    d = Disco(64)
    d.aro(30, p[2], 1, huecos)
    d.aro(23, p[1], 1, tuple((a + 90, l) for a, l in huecos))
    for i, a in enumerate(range(0, 360, 45)):
        if school == 'holy' or i % 3:
            d.runa(a + 10, 26.5, i * 3, p[3] if i % 2 else p[2])
    return d.im


OUT['particle/umbra_ring_0'] = anillo_particula('umbra', UMBRA, ((30, 40), (200, 60)))
OUT['particle/soul_ring_0'] = anillo_particula('soul', SOUL, ((100, 25), (280, 25)))
OUT['particle/holy_ring_0'] = anillo_particula('holy', HOLY, ())


# ================================================================ llamas de columna (64x128, se repiten)
def lengua(im, cx, base, alto, ancho, fase, p):
    """Lengua de fuego con panza abajo, cintura y punta que se dobla."""
    for k in range(alto):
        t = k / float(alto - 1)
        w = ancho * math.sin(min(1.0, t * 3.2 + 0.25) * math.pi / 2) * (1 - t) ** 0.8 + 0.5
        w *= 1 + 0.22 * math.sin(t * 11 + fase * 2)
        x0 = cx + math.sin(t * 6.5 + fase) * 8.0 * t
        for x in range(int(x0 - w - 1), int(x0 + w + 2)):
            d = abs(x - x0) / max(w, 0.6)
            if d > 1:
                continue
            i = 0 if d > 0.74 or t > 0.88 else 1 if d > 0.46 or t > 0.62 else 2 if d > 0.2 or t > 0.36 else 3
            y = (base - k) % im.height
            old = im.getpixel((x % im.width, y))
            if old[3] == 0 or i > p.index(old[:3] + (255,)):
                im.putpixel((x % im.width, y), p[i])


def columna(p):
    im = Image.new('RGBA', (64, 128))
    for cx, base, alto, ancho, fase in ((8, 46, 58, 9, 0.4), (30, 70, 40, 6, 2.4), (46, 38, 70, 10, 4.1), (60, 92, 36, 5, 1.1),
                                        (20, 112, 66, 10, 3.0), (40, 128, 46, 7, 5.2), (55, 6, 34, 5, 0.0), (4, 98, 30, 4, 2.0),
                                        (34, 18, 30, 4, 3.8)):
        lengua(im, cx, base, alto, ancho, fase, p)
        tx = int(cx + math.sin(6.5 + fase) * 8.0)
        for dy, tono in ((4, 2), (5, 1), (6, 1)):
            im.putpixel((tx % 64, (base - alto - dy) % 128), p[tono])
    return im


OUT['entity/fx_flame_umbra'] = columna(UMBRA)
OUT['entity/fx_flame_soul'] = columna(SOUL)
OUT['entity/fx_flame_holy'] = columna(HOLY)


# ================================================================ envolturas, estelas, pluma, nucleo
def garfios(p, curvas):
    """64x64 repetible: trazos curvos gruesos en la punta y finos en la cola."""
    im = Image.new('RGBA', (64, 64))
    for x0, y0, largo, giro, grosor in curvas:
        x, y, a = float(x0), float(y0), -0.35
        for i in range(largo):
            t = i / float(largo)
            a += giro * t * t
            x += math.cos(a)
            y += math.sin(a)
            g = max(1, int(round(grosor * math.sin(math.pi * min(1.0, t * 0.8 + 0.12)))))
            for k in range(g):
                col = p[0] if k == g - 1 and g > 1 else p[3] if t > 0.78 and k == 0 else p[2] if k == 0 else p[1]
                im.putpixel((int(x) % 64, int(y + k) % 64), col)
    return im


CURVAS = ((2, 10, 34, 0.19, 4), (30, 26, 28, -0.2, 3), (8, 44, 40, 0.15, 5), (44, 6, 22, 0.26, 3), (40, 52, 30, -0.17, 4),
          (58, 34, 18, 0.3, 2), (20, 60, 20, -0.28, 2))
OUT['entity/demon_orb_shell'] = garfios(pal('2a0212 6e0a20 c41e2c ff9a70'), CURVAS)
OUT['entity/holy_shell'] = garfios(pal('b87818 e8ac30 ffe680 ffffff'), tuple((x, y, l, -g * 0.7, w) for x, y, l, g, w in CURVAS))


def estela(p, dientes):
    im = Image.new('RGBA', (64, 32))
    for x in range(64):
        arriba = 11 + dientes[x % len(dientes)]
        abajo = 20 - dientes[(x * 1 + 7) % len(dientes)]
        for y in range(arriba, abajo + 1):
            d = abs(y - 15.5) / max(1.0, (abajo - arriba) / 2.0)
            veta = (x + y * 3) % 23 < 9
            tono = p[0] if d > 0.82 else p[1] if d > 0.5 else p[2] if d > 0.22 or veta else p[3]
            im.putpixel((x, y), tono)
    for x, y, l in ((3, 5, 7), (21, 26, 9), (38, 3, 5), (50, 27, 6), (12, 28, 4)):
        for i in range(l):
            im.putpixel(((x + i) % 64, y), p[2] if i > l // 2 else p[1])
    return im


OUT['entity/demon_trail'] = estela(pal('30020e 8a0c1e e8481c ffd878'), [0, -1, -3, -5, -2, 0, 1, -1, -4, -1, 2, 1, 0, -2, -6, -3, -1, 1])
OUT['entity/holy_trail'] = estela(pal('2a6ab8 58b4f0 ffe680 ffffff'), [0, 0, -1, -1, -2, -3, -2, -2, -1, 0, 1, 1, 0, -1, -1, 0])


def pluma_grande():
    o, m, l, b = pal('b07820 e8c468 fff0c0 ffffff')
    im = Image.new('RGBA', (32, 64))
    for y in range(2, 56):
        t = (y - 2) / 54.0
        eje = 17 - round(math.sin(t * math.pi) * 3)
        ancho = 11 * math.sin(math.pi * min(0.97, t * 0.92 + 0.04)) ** 0.8
        for lado in (-1, 1):
            for i in range(1, int(ancho) + 1):
                yy = y + i // 2                       # las barbas salen en diagonal
                corte = (lado == -1 and 30 <= y <= 32 and i > 3) or (lado == 1 and 18 <= y <= 19 and i > 4)
                if not corte and yy < 62:
                    col = o if i >= int(ancho) - 0 else m if (y % 5 == 0 and i > 2) else b if (lado == -1 and i < ancho * 0.6) else l
                    im.putpixel((eje + lado * i, yy), col)
        im.putpixel((eje, y), m)
    for y in range(54, 63):
        im.putpixel((17 - (y > 58), y), o)
    return im


OUT['entity/holy_feather'] = pluma_grande()


def cristal():
    """Nucleo sagrado: gema tallada en facetas, en vez de sombrilla de playa."""
    o, a, m, l, b = pal('a86c10 e8a020 ffc838 ffec9a ffffff')
    im = Image.new('RGBA', (64, 64))
    d = ImageDraw.Draw(im)
    fuera = [(32, 0), (54, 10), (63, 32), (54, 53), (32, 63), (10, 53), (0, 32), (10, 10)]
    dentro = [(32, 15), (44, 22), (49, 32), (43, 45), (32, 49), (20, 44), (15, 32), (21, 19)]
    tonos = [l, m, a, a, m, m, l, b]
    for i in range(8):
        j = (i + 1) % 8
        d.polygon([fuera[i], fuera[j], dentro[j], dentro[i]], fill=tonos[i], outline=o)
        d.polygon([dentro[i], dentro[j], (29, 28)], fill=(b, l, m, l, l, b, b, b)[i], outline=m)
    for x, y in ((29, 28), (28, 28), (30, 28), (29, 27), (29, 29), (18, 14), (19, 14), (18, 15)):
        im.putpixel((x, y), b)
    return im


OUT['entity/holy_core'] = cristal()


def vista(carpeta):
    for nombre, prefijo, celda, cols in (('particulas', 'particle/', 80, 12), ('sellos y llamas', 'entity/', 256, 4)):
        claves = [k for k in OUT if k.startswith(prefijo)]
        filas = (len(claves) + cols - 1) // cols
        hoja = Image.new('RGBA', (cols * celda, filas * celda), (22, 20, 30, 255))
        for i, k in enumerate(claves):
            im = OUT[k]
            z = max(1, (celda - 8) // max(im.size))
            g = im.resize((im.width * z, im.height * z), Image.NEAREST)
            hoja.alpha_composite(g, ((i % cols) * celda + 4, (i // cols) * celda + 4))
        hoja.save(os.path.join(carpeta, nombre + '.png'))


if __name__ == '__main__':
    vista(sys.argv[1])
    if '--write' in sys.argv:
        for k, im in OUT.items():
            im.save(TEX + k + '.png')
        print(len(OUT), 'texturas escritas')
