"""La puerta de grieta: unos once bloques de alto, con dos hojas que se abren.

"gate_dark": una calavera demoníaca gigante corona el arco y dos manos colosales agarran los pilares desde atrás.
"gate_light": dos ángeles de mármol con la espada clavada custodian la entrada, bajo un rosetón, un halo y alas.
Uso: python3 tools/geo/puerta.py <carpeta de vistas>"""
import math
import random
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402

C = lambda h, a=255: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)
DOOR_H = 100                      # alto de las hojas, desde y = 8
TOP = 8 + DOOR_H                  # dintel


def mat(cols, seed, noise=0.12, bevel=0.7, pat=None):
    return Mat([C(c)[:3] for c in cols], seed=seed, noise=noise, bevel=bevel, pat=pat)


# ------------------------------------------------------------ patrones de material
def _r(*k):
    return random.Random(hash(k) & 0xFFFFFFF).random()


def ashlar(seed, bh=9, bw=13, cracks=True):
    """Sillares de distinto ancho, con juntas hondas, esquinas descascaradas y alguna grieta que baja."""
    def pat(x, y, w, h, f):
        if f in ('up', 'down'):
            return -0.6 if (x % 9 == 0) else 0
        row = y // bh
        off = int(_r(seed, row, w) * bw)
        col = (x + off) // bw
        jx, jy = (x + off) % bw, y % bh
        tone = (-0.7, -0.2, 0, 0.1, 0.6)[int(_r(seed, col, row, w) * 5)]
        if jy == bh - 1 or jx == 0:
            return -2.2
        if jy == 0 or jx == 1:
            tone += 0.9
        if jy == bh - 2 or jx == bw - 1:
            tone -= 0.7
        # esquina rota
        if _r(seed, col, row, 'chip') < 0.3 and jx + jy < 4:
            tone -= 1.4
        if cracks and _r(seed, col, row, 'crack') < 0.22:
            cx = 4 + int(_r(seed, col, row) * (bw - 7)) + (1 if (jy // 2) % 2 else 0) + jy // 4
            if jx == cx:
                return -1.9
            if jx == cx + 1:
                tone += 0.7
        return tone
    return pat


def marble(seed):
    def pat(x, y, w, h, f):
        v = math.sin((x * 0.33 + y * 0.12) + math.sin(y * 0.21 + seed) * 2.2)
        s = -1.1 if abs(v) < 0.09 else (0.45 if 0.09 <= v < 0.3 else 0)
        if f not in ('up', 'down') and h > 12 and y % 24 == 23:
            s -= 1.3
        return s + (-0.8 if y > h - 4 and h > 8 else 0)
    return pat


def bone_pat(seed):
    def pat(x, y, w, h, f):
        s = 0.0
        if _r(seed, x // 2, y // 3, w) < 0.08:
            s -= 1.3                               # poros
        if (x * 3 + y + seed) % 17 == 0 and _r(seed, y // 6, w) < 0.5:
            s -= 1.0                               # fisuras
        if f not in ('up', 'down') and h > 6:
            s += 0.9 - 1.8 * y / h                 # sombra hacia abajo
        return s
    return pat


def ridged(x, y, w, h, f):
    """Anillos de cuerno."""
    return -1.5 if y % 4 == 3 else (0.7 if y % 4 == 0 else 0)


def skin(x, y, w, h, f):
    s = -1.0 if (x + y * 2) % 11 == 0 and _r(x // 4, y // 4, w) < 0.4 else 0
    if h > 14 and w > 6 and (x == w // 3 or x == 2 * w // 3) and y > 3:
        s += 1.1                                   # tendones
    if f not in ('up', 'down') and w > 3:
        s += 0.8 - 1.6 * x / w
    return s


def iron(seed):
    def pat(x, y, w, h, f):
        s = 0.9 if _r(seed, x, y // 5) < 0.05 else 0          # rayones
        if _r(seed, x // 3, y // 4, w) < 0.12:
            s -= 0.8                                          # picaduras
        if h > 20 and y > h - 12:
            s -= (y - h + 12) / 9
        return s
    return pat


# ------------------------------------------------------------ dibujos hechos a mano
def stamp(img, glow, x, y, rows, pal, lit=''):
    """Estampa un dibujo de caracteres; '.' es transparente y las letras de `lit` también brillan."""
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != '.' and 0 <= x + i < img.width and 0 <= y + j < img.height:
                img.putpixel((x + i, y + j), C(pal[ch]))
                if ch in lit:
                    glow.putpixel((x + i, y + j), C(pal[ch]))


SKULL = ['..hhhh..', '.hmmmmh.', 'hmmmmmmd', 'hkkmmkkd', 'mkgmmgkd', '.mmkkmd.', '..hmhm..', '..d.d...']
THORN = ['.....h......', '....hm....h.', '.h..md...hm.', '.mhhmmh.hmd.', '..dd.dmmmd..', '.....hmd....', '....hmd.h...', '...hmd..mh..',
         '..hmmhhhmd..', '.hmd.dddd...', '.md.........', '.d..........']
RUNES = [
    ['..g..', '.ggg.', 'g.g.g', '..g..', '..g.g', '..gg.', '..g..'],
    ['g...g', 'gg.gg', 'g.g.g', 'g...g', '.g.g.', '..g..', '..g..'],
    ['.ggg.', 'g...g', '..gg.', '.g...', 'ggggg', '..g..', '.g.g.'],
    ['g.g..', 'g.g..', 'ggggg', '..g.g', '..g.g', '.g..g', 'g....'],
]
ACANTHUS = ['......h.......', '.h...hmh...h..', '.mh..mmm..hm..', '..mh.mdm.hm...', 'h..mhmdmhm..h.', 'mhh.mmdmm.hhm.',
            '.dmmhmdmhmmd..', '...ddmdmdd....', '.....mdm......', '....ddddd.....']


def frieze(motif, pal, step, lit='', y0=1):
    def deco(img, glow, r, face):
        x, y, w, h = r
        if face not in ('north', 'east', 'west'):
            return
        mw, mh = len(motif[0]), len(motif)
        n = max(1, (w - 1) // step)
        off = (w - (n - 1) * step - mw) // 2
        for k in range(n):
            if off + k * step >= 0 and y0 + mh <= h:
                stamp(img, glow, x + off + k * step, y + y0, motif, pal, lit)
    return deco


def fire(cols):
    lo, mid, hi = (C(c) for c in cols)

    def deco(img, glow, r, face):
        x, y, w, h = r
        tile = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        if face not in ('up', 'down') and w and h:
            d = ImageDraw.Draw(tile)
            d.polygon([(w * .55, 0), (w * .65, h * .3), (w - 1, h * .25), (w * .85, h * .6), (w - 2, h - 1), (1, h - 1),
                       (0, h * .55), (w * .25, h * .62), (w * .2, h * .2), (w * .42, h * .42)], fill=lo)
            d.polygon([(w * .5, h * .28), (w * .72, h * .7), (w * .55, h - 1), (2, h * .85), (w * .32, h * .55)], fill=mid)
            d.polygon([(w * .5, h * .58), (w * .62, h - 2), (w * .38, h - 2)], fill=hi)
        for i in range(w):
            for j in range(h):
                p = tile.getpixel((i, j))
                img.putpixel((x + i, y + j), p)
                glow.putpixel((x + i, y + j), p)
    return deco


def X(side, x0, w):
    """Espejo: x0 y w medidos hacia el costado `side`."""
    return x0 if side > 0 else -x0 - w


def vortex(cols, seed=7):
    def deco(img, glow, r, face):
        x, y, w, h = r
        if face not in ('north', 'south'):
            return
        pal = [C(c) for c in cols]
        rnd = random.Random(seed)
        for i in range(w):
            for j in range(h):
                dx, dy = (i - w / 2) / (w / 2), (j - h * 0.52) / (h / 2)
                d = math.hypot(dx, dy)
                a = math.atan2(dy, dx)
                arm = math.sin(a * 3 + d * 11) * 0.9 + math.sin(a * 5 - d * 23) * 0.35
                k = int(d * 4.2 + arm * min(1, d * 2.2) + rnd.random() * 0.45)
                col = pal[min(len(pal) - 1, max(0, k))]
                if rnd.random() < 0.006 and d > 0.4:
                    col = pal[0]
                img.putpixel((x + i, y + j), col)
                glow.putpixel((x + i, y + j), col)
    return deco


def curve(m, name, parent, start, segs, material, depth_of=None, axis='z', deco=None):
    """Una pieza curva: cadena de huesos, cada uno gira respecto del anterior. segs = (largo, grosor, giro)."""
    px, py, pz = start
    for i, (length, th, turn) in enumerate(segs):
        rot = (0, 0, turn) if axis == 'z' else (turn, 0, 0)
        b = m.bone('%s%d' % (name, i), parent, (px, py, pz), rot)
        dp = depth_of(th) if depth_of else th
        b.cube((px - th / 2, py - 1, pz - dp / 2), (th, length + 2, dp), material, deco=deco)
        parent, py = b.name, py + length
    return parent, (px, py, pz)


def chain(bone, a, b, sag, material, z):
    """Cadena de eslabones alternados entre a y b, colgando en el medio."""
    n = max(2, int(math.hypot(b[0] - a[0], b[1] - a[1]) / 4.2))
    for k in range(n + 1):
        t = k / n
        x = round(a[0] + (b[0] - a[0]) * t)
        y = round(a[1] + (b[1] - a[1]) * t - sag * math.sin(t * math.pi))
        if k % 2 == 0:
            bone.cube((x - 3, y - 3, z), (6, 2, 2), material)
            bone.cube((x - 3, y + 1, z), (6, 2, 2), material)
            bone.cube((x - 3, y - 1, z), (2, 2, 2), material)
            bone.cube((x + 1, y - 1, z), (2, 2, 2), material)
        else:
            bone.cube((x - 1, y - 3, z - 1), (2, 6, 4), material)


def common_anims(m, extra_closed, extra_open):
    S, I, O = 'easeInOutSine', 'easeInQuad', 'easeOutQuad'
    shake = [(t / 20, ((1 if t % 2 else -1) * 0.9 * (1 - t / 44), -215 * (1 - t / 40) ** 1.6, 0)) for t in range(0, 41, 2)]
    m.anim('rise', 2.0, False, root={'pos': shake})
    m.anim('closed', 2.4, True, **extra_closed)

    def swing(sg):
        return {'rot': [(0, (0, 0, 0)), (0.5, (0, 0, 0)), (0.65, (0, sg * 3, 0), I), (0.85, (0, sg * 1.5, 0), S),
                        (2.3, (0, sg * 106, 0), S), (2.5, (0, sg * 101, 0), O)]}
    m.anim('open', 2.5, False, door_r=swing(-1), door_l=swing(1), **extra_open)


def flames_anim(names, length):
    keys = [(length * k / 8, (1 + .12 * (k % 2), 1 + (.3 if k % 2 else -.08) + (.1 if k == 3 else 0), 1 + .12 * (k % 2)))
            for k in range(8)]
    keys.append((length, keys[0][1]))
    return {n: {'scale': keys} for n in names}


# ============================================================ OSCURIDAD
def build_dark():
    m = Model('gate_dark', 1024)
    stone = mat(['08070d', '12101b', '1d1a2a', '2a273a', '3a364c', '4e4962', '6a637c'], 11, 0.2, 0.6, ashlar(11))
    stone2 = mat(['0b0910', '17141f', '231f2f', '332e41', '453f55', '5b546c'], 12, 0.2, 0.9, ashlar(12, 7, 9))
    bone = mat(['1c1410', '35281e', '564234', '7a634c', '9e8766', 'c2ad86', 'e0d2ac'], 13, 0.22, 0.8, bone_pat(3))
    horn = mat(['0a0808', '171213', '261d1e', '382b2a', '4e3d38', '6b564a', '8c755e'], 14, 0.15, 0.9, ridged)
    flesh = mat(['120c14', '261a28', '3c2a3e', '553c56', '72546e', '927088', 'b492a2'], 15, 0.2, 0.9, skin)
    claw = mat(['120c0a', '33261e', '5c4a38', '8a765a', 'b8a47e', 'ded0a8'], 16, 0.1, 1.2)
    door = mat(['05070a', '0b0f14', '131920', '1d252d', '29343c', '3a474e'], 17, 0.18, 0.6, iron(5))
    band = mat(['0c0c10', '1a1a20', '2b2b33', '41414a', '5c5c66', '80808a'], 18, 0.25, 1.1, iron(9))
    dark_void = mat(['030806', '061410'], 19, 0.1, 0)
    glow = ['effff6', 'c8ffe4', '7df5c0', '34c896', '189478', '0e5c58', '093a3e', '06222a', '04121a']
    gpal = {'h': '6a637c', 'm': '453f55', 'd': '231f2f', 'k': '08070d', 'g': '5cf0b0'}

    m.bone('root')
    base = m.bone('base', 'root')
    for i, (hw, z0) in enumerate(((66, -34), (60, -28), (54, -22))):
        base.cube((-hw, i * 3 - (1 if i == 0 else 0), z0), (hw * 2, 3 + (1 if i == 0 else 0), 16 - z0), stone2)

    def runes_col(seed):
        def deco(img, glow_img, r, face):
            x, y, w, h = r
            if face != 'north':
                return
            rnd = random.Random(seed)
            for k, gy in enumerate(range(6, h - 10, 12)):
                sign = RUNES[(k + seed) % len(RUNES)]
                faded = rnd.random() < 0.3       # algunos signos ya están apagados
                stamp(img, glow_img, x + w // 2 - 2, y + gy, sign,
                      {'g': '189478' if faded else '5cf0b0'}, '' if faded else 'g')
        return deco

    for side, s in ((1, 'r'), (-1, 'l')):
        p = m.bone('pillar_' + s, 'root')
        p.cube((X(side, 26, 24), 9, -12), (24, 12, 24), stone2)
        p.cube((X(side, 27, 22), 21, -11), (22, 9, 22), stone2, deco=frieze(SKULL, gpal, 10))
        p.cube((X(side, 29, 18), 30, -9), (18, 74, 18), stone, deco=runes_col(3 if side > 0 else 8))
        for yy in (54, 80):
            p.cube((X(side, 28, 20), yy, -10), (20, 4, 20), band)
        p.cube((X(side, 27, 22), 104, -11), (22, 9, 22), stone2, deco=frieze(THORN, gpal, 12, y0=0))
        p.cube((X(side, 25, 26), 113, -13), (26, 8, 26), stone2)
        # contrafuerte escalonado y púas
        p.cube((X(side, 47, 12), 9, -5), (12, 52, 14), stone)
        p.cube((X(side, 47, 8), 61, -3), (8, 34, 10), stone)
        p.cube((X(side, 47, 14), 58, -7), (14, 5, 17), stone2)
        for k, (bx, by, sz) in enumerate(((57, 20, 1), (59, 44, 2), (55, 72, 1), (55, 88, 2))):
            curve(m, 'spike_%s%d' % (s, k), 'pillar_' + s, (bx * side, by, 1),
                  [(6 + sz * 2, 5, -side * 62), (6 + sz, 3, side * 18), (5, 1, side * 22)], horn)
        curve(m, 'pin_' + s, 'pillar_' + s, (40 * side, 120, 0),
              [(12, 9, -side * 6), (11, 7, -side * 5), (11, 5, side * 3), (10, 3, side * 6), (8, 1, side * 8)], horn)

        # brasero al frente, sobre su columnita
        br = m.bone('brazier_' + s, 'root')
        bx = 50 * side
        br.cube((bx - 6, 9, -28), (12, 4, 12), stone2)
        br.cube((bx - 3, 13, -25), (6, 5, 6), stone)
        br.cube((bx - 5, 18, -27), (10, 3, 10), band)
        br.cube((bx - 7, 21, -29), (14, 6, 14), band)
        for dx, dz in ((-7, -29), (5, -29), (-7, -17), (5, -17)):
            br.cube((bx + dx, 27, dz), (2, 6, 2), claw)
        fl = m.bone('flame_' + s, 'root', (bx, 27, -22))
        fl.cube((bx - 7, 26, -22), (14, 22, 0), door, deco=fire(['189478', '5cf0b0', 'effff6']))
        fl.cube((bx, 26, -29), (0, 19, 14), door, deco=fire(['0e5c58', '34c896', 'c8ffe4']))

        # la mano colosal: sale de atrás y abraza el pilar, con los dedos bien separados
        hand = m.bone('hand_' + s, 'root', (52 * side, 70, 4))
        curve(m, 'arm_' + s, 'hand_' + s, (86 * side, -2, 12),
              [(30, 17, side * 12), (24, 14, side * 16), (16, 12, side * 22)], flesh)
        hand.cube((X(side, 49, 17), 50, -3), (17, 44, 12), flesh)
        for i, (fy, reach, th, drop) in enumerate(((90, 9, 7, -10), (77, 13, 8, -4), (63, 12, 8, 4), (50, 7, 7, 11))):
            name = 'finger_%s%d' % (s, i)
            k0 = m.bone(name + 'a', 'hand_' + s, (54 * side, fy, -2))
            k0.cube((54 * side - th / 2, fy - th / 2, -17), (th, th, 17), flesh)
            k0.cube((54 * side - th / 2 - 1, fy - th / 2 - 1, -21), (th + 2, th + 2, 8), flesh)     # nudillo
            k0.cube((54 * side - 2, fy - 1, -23), (4, 4, 2), claw)
            k1 = m.bone(name + 'b', name + 'a', (52 * side, fy, -18), (0, 0, side * drop))
            tip = 52 - reach
            k1.cube((X(side, tip, reach), fy - th / 2 + 1, -21), (reach, th - 2, 6), flesh)
            k1.cube((X(side, tip - 2, 7), fy - th / 2, -22), (7, th, 8), flesh)                       # segunda falange
            k2 = m.bone(name + 'c', name + 'b', ((tip - 1) * side, fy, -18), (0, 0, side * 18))
            k2.cube((X(side, tip - 8, 8), fy - th / 2 + 1, -20), (8, th - 2, 5), flesh)
            k2.cube((X(side, tip - 12, 5), fy - th / 2 + 1, -20), (5, th - 3, 4), claw)
            k2.cube((X(side, tip - 15, 4), fy - th / 2, -19), (4, th - 5, 3), claw)
            curve(m, 'kn_%s%d' % (s, i), name + 'a', (56 * side, fy, -16), [(5, 4, -side * 70), (4, 2, -side * 20)], claw)

    # dintel
    arch = m.bone('arch', 'root')
    arch.cube((-27, TOP, -8), (54, 13, 18), stone2, deco=frieze(SKULL, gpal, 9, y0=3))
    arch.cube((-28, TOP - 2, -10), (56, 3, 20), band)
    arch.cube((-34, TOP + 13, -10), (68, 6, 20), stone)
    arch.cube((-24, TOP + 19, -7), (48, 16, 16), stone)
    for k in range(-2, 3):                                   # dientes de piedra bajo el dintel
        arch.cube((k * 10 - 3, TOP - 7, -9), (6, 6, 4), stone2)
        arch.cube((k * 10 - 1, TOP - 12, -9), (2, 5, 3), claw)

    # la calavera
    head = m.bone('skull', 'root', (0, TOP + 20, -12))
    y = TOP + 8

    def forehead(img, glow_img, r, face):
        x, ry, w, h = r
        if face != 'north':
            return
        stamp(img, glow_img, x + w // 2 - 5, ry + 4,
              ['....gg....', '...g..g...', 'g.g.gg.g.g', 'g..gkkg..g', '.g.gkkg.g.', '..g.gg.g..', '...g..g...', '....gg....'],
              {'g': '5cf0b0', 'k': '08070d'}, 'g')
        d = ImageDraw.Draw(img)
        d.line([(x + 3, ry + 1), (x + 7, ry + 7), (x + 6, ry + 11), (x + 9, ry + 15)], fill=C('35281e'))
        d.line([(x + w - 5, ry + h - 2), (x + w - 9, ry + h - 7), (x + w - 8, ry + h - 10)], fill=C('35281e'))
    head.cube((-18, y + 24, -18), (36, 18, 14), bone, deco=forehead)
    head.cube((-13, y + 42, -17), (26, 6, 12), bone)
    head.cube((-3, y + 27, -20), (6, 18, 3), bone)
    for side, s in ((1, 'r'), (-1, 'l')):
        br = m.bone('brow_' + s, 'skull', (4 * side, y + 24, -19), (0, 0, side * 16))
        br.cube((X(side, 2, 20), y + 22, -23), (20, 7, 9), bone)
        br.cube((X(side, 6, 14), y + 28, -21), (14, 3, 5), bone)
        head.cube((X(side, 5, 12), y + 11, -13), (12, 13, 4), dark_void)

        def eye(img, glow_img, r, face):
            x, ry, w, h = r
            if face == 'north':
                stamp(img, glow_img, x, ry, ['..gggg..', '.gwwwwg.', 'ggwkkwgg', '.gwkkwg.', '..gwwg..', '...gg...'],
                      {'g': '34c896', 'w': 'c8ffe4', 'k': '06222a'}, 'gwk')
        head.cube((X(side, 7, 8), y + 15, -14), (8, 6, 1), dark_void, deco=eye)
        head.cube((X(side, 17, 7), y + 8, -18), (7, 17, 12), bone)         # sien
        head.cube((X(side, 11, 12), y + 4, -20), (12, 8, 10), bone)        # pómulo
        head.cube((X(side, 18, 8), y - 6, -16), (8, 11, 8), bone)
        head.cube((X(side, 2, 4), y + 9, -19), (4, 16, 7), bone)           # costados de la nariz
        curve(m, 'fang_' + s, 'skull', (13 * side, y + 1, -18),
              [(8, 6, side * 178), (7, 4, -side * 8), (5, 2, -side * 14)], claw)
        # cuernos grandes: salen de la sien, abren y vuelven hacia adentro
        curve(m, 'horn_' + s, 'skull', (20 * side, y + 24, -10),
              [(14, 14, -side * 72), (14, 13, side * 20), (14, 11, side * 24), (13, 9, side * 24), (12, 7, side * 14),
               (11, 5, side * 8), (10, 3, side * 6), (7, 1, 0)], horn)
        curve(m, 'horn2_' + s, 'skull', (11 * side, y + 46, -11),
              [(9, 7, -side * 22), (8, 5, -side * 16), (7, 3, -side * 12), (6, 1, -side * 8)], horn)
    head.cube((-9, y + 1, -19), (18, 9, 10), bone)                          # maxilar
    head.cube((-3, y + 9, -15), (6, 9, 4), dark_void)
    for k, tx in enumerate((-8, -5, -2, 1, 4, 7)):
        head.cube((tx - (0 if k < 3 else 0), y - 4 + (1 if k in (0, 5) else 0), -19), (2, 5, 3), claw)

    void = m.bone('void', 'root', (0, 58, 3))
    void.cube((-27, 9, 3), (54, DOOR_H, 0), door, deco=vortex(glow))

    # las hojas
    def leaf(side):
        def deco(img, glow_img, r, face):
            x, y_, w, h = r
            if face not in ('north', 'south'):
                return
            tile = img.crop((x, y_, x + w, y_ + h))
            lit = Image.new('RGBA', (w, h), (0, 0, 0, 0))
            d = ImageDraw.Draw(tile)
            lo, hi = C('04060a'), C('46555c')
            # marco de arco apuntado hundido, con su borde de luz
            pts = [(5, h - 7), (5, 26), (10, 14), (w - 4, 4)]
            d.line(pts, fill=lo, width=2)
            d.line([(p[0] + 2, p[1] + 1) for p in pts], fill=hi)
            d.line([(5, h - 7), (w - 2, h - 7)], fill=lo, width=2)
            for k in range(3):                              # enredadera de espinas tallada
                stamp(tile, lit, 9, 18 + k * 25, THORN if k % 2 == 0 else [t[::-1] for t in THORN],
                      {'h': '46555c', 'm': '29343c', 'd': '05070a'})
            for yy in range(10, h - 8, 9):                  # remaches
                for xx in (1, w - 3):
                    d.point((xx, yy), fill=C('80808a'))
                    d.point((xx + 1, yy + 1), fill=lo)
                    d.point((xx, yy + 1), fill=C('2b2b33'))
            for sx, sy, ln in ((14, 70, 13), (18, 68, 14), (22, 67, 12)):   # zarpazos
                d.line([(sx, sy), (sx - 6, sy + ln)], fill=lo)
                d.line([(sx + 1, sy), (sx - 5, sy + ln)], fill=hi)
            for k, yy in enumerate((24, 52, 80)):           # luz que se filtra por la junta, despareja
                d.line([(w - 1, yy), (w - 1, yy + 9 + 3 * k)], fill=C('189478'))
                ImageDraw.Draw(lit).line([(w - 1, yy + 2), (w - 1, yy + 7 + 3 * k)], fill=C('34c896'))
            tile.alpha_composite(lit)
            if (face == 'north') == (side < 0):
                tile = tile.transpose(Image.FLIP_LEFT_RIGHT)
                lit = lit.transpose(Image.FLIP_LEFT_RIGHT)
            for i in range(w):
                for j in range(h):
                    img.putpixel((x + i, y_ + j), tile.getpixel((i, j)))
                    if lit.getpixel((i, j))[3]:
                        glow_img.putpixel((x + i, y_ + j), lit.getpixel((i, j)))
        return deco

    for side, s in ((1, 'r'), (-1, 'l')):
        d = m.bone('door_' + s, 'root', (27 * side, 9, -2))
        d.cube((X(side, 0, 27), 9, -2), (27, DOOR_H, 5), door, deco=leaf(side))
        for yy in (15, 41, 91):
            d.cube((X(side, 7, 20), yy, -4), (20, 5, 2), band)
            for rx in (10, 17, 23):
                d.cube((X(side, rx, 2), yy + 1, -5), (2, 3, 1), claw)
            d.cube((X(side, 4, 3), yy + 1, -4), (3, 3, 2), band)
        # media cara de demonio en relieve, partida por la junta
        d.cube((X(side, 0, 11), 58, -6), (11, 16, 4), band)
        d.cube((X(side, 0, 14), 71, -8), (14, 4, 6), band)
        d.cube((X(side, 0, 8), 52, -7), (8, 7, 5), band)
        d.cube((X(side, 0, 3), 61, -9), (3, 10, 3), band)

        def slit(img, glow_img, r, face):
            x, y_, w, h = r
            if face == 'north':
                rows = ['wwg...', '.wwwg.', '...ggg']
                stamp(img, glow_img, x, y_, rows if side < 0 else [t[::-1] for t in rows], {'g': '34c896', 'w': 'c8ffe4'}, 'gw')
        d.cube((X(side, 3, 6), 66, -7), (6, 3, 1), dark_void, deco=slit)
        d.cube((X(side, 1, 2), 49, -8), (2, 5, 2), claw)
        d.cube((X(side, 5, 2), 50, -8), (2, 4, 2), claw)
        curve(m, 'dhorn_' + s, 'door_' + s, (10 * side, 72, -5),
              [(8, 5, -side * 50), (7, 4, side * 26), (6, 2, side * 30), (4, 1, side * 16)], claw)
        # argolla
        d.cube((X(side, 4, 2), 38, -7), (2, 11, 2), band)
        d.cube((X(side, 12, 2), 38, -7), (2, 11, 2), band)
        d.cube((X(side, 6, 6), 36, -7), (6, 2, 2), band)
        d.cube((X(side, 6, 6), 49, -7), (6, 2, 2), band)
        d.cube((X(side, 6, 6), 47, -6), (6, 6, 4), claw)

    chains = m.bone('chains', 'root', (0, 30, -12))
    chain(chains, (-32, 58), (-5, 34), 5, band, -13)
    chain(chains, (32, 58), (5, 34), 5, band, -13)
    lock = m.bone('lock', 'chains', (0, 32, -16))
    lock.cube((-6, 24, -19), (12, 12, 4), band, deco=lambda img, g, r, f: f == 'north' and stamp(
        img, g, r[0] + 2, r[1] + 2, ['.gggg.', 'gg..gg', 'g.gg.g', '.gggg.', '..gg..', '..gg..', '.gggg.', '......'],
        {'g': '5cf0b0'}, 'g'))
    lock.cube((-4, 36, -18), (2, 5, 2), band)
    lock.cube((2, 36, -18), (2, 5, 2), band)
    lock.cube((-4, 41, -18), (8, 2, 2), band)

    S, I = 'easeInOutSine', 'easeInQuad'
    closed = flames_anim(('flame_r', 'flame_l'), 2.4)
    closed['skull'] = {'pos': [(0, (0, 0, 0)), (1.2, (0, 1.2, 0), S), (2.4, (0, 0, 0), S)]}
    closed['hand_r'] = {'pos': [(0, (0, 0, 0)), (1.6, (0, 0, 0)), (1.8, (-1, 0, 0), S), (2.4, (0, 0, 0), S)]}
    closed['hand_l'] = {'pos': [(0, (0, 0, 0)), (0.5, (0, 0, 0)), (0.7, (1, 0, 0), S), (1.3, (0, 0, 0), S)]}
    opening = flames_anim(('flame_r', 'flame_l'), 2.5)
    opening['chains'] = {'pos': [(0, (0, 0, 0)), (0.12, (0, -3, 0)), (0.6, (0, -34, -6), I), (2.5, (0, -34, -6))],
                         'scale': [(0, (1, 1, 1)), (0.3, (1, 1, 1)), (0.62, (1, 0.02, 1), I), (0.7, (0, 0, 0)), (2.5, (0, 0, 0))]}
    opening['skull'] = {'pos': [(0, (0, 0, 0)), (0.5, (0, -2, 0), S), (1.4, (0, 5, 0), S), (2.5, (0, 4, 0), S)],
                        'rot': [(0, (0, 0, 0)), (0.5, (-3, 0, 0), S), (1.4, (8, 0, 0), S), (2.5, (6, 0, 0), S)]}
    common_anims(m, closed, opening)
    return m


# ============================================================ LUZ
def build_light():
    m = Model('gate_light', 1024)
    stone = mat(['5a5468', '7e788a', 'a39ca6', 'c4bcba', 'ded5c6', 'eee8d8', 'fbf7ea'], 1, 0.14, 0.6, ashlar(21, 11, 17, False))
    mar = mat(['6c6880', '908c9e', 'b4b0bc', 'd2ced2', 'e8e4e0', 'f7f4ee', 'ffffff'], 2, 0.1, 0.8, marble(2))
    robe = mat(['5e5a74', '838096', 'a8a5b6', 'c8c6d0', 'e2e0e4', 'f4f2f0'], 3, 0.1, 0.9)
    gold = mat(['3c2008', '6a3e14', '9c6a22', 'c89636', 'eabf56', 'fde28a', 'fff6c6'], 4, 0.18, 1.3)
    door = mat(['16244a', '22386a', '31508c', '466cac', '648cc6', '8aaeda'], 5, 0.12, 0.6, marble(5))
    steel = mat(['1c2844', '38507c', '5c7cae', '8cacd6', 'c4dcf6', 'ffffff'], 6, 0.08, 1.4)
    shade = mat(['2a2640', '3c3856'], 7, 0.1, 0)
    cloth = mat(['0e1a40', '162a60', '223e84', '3458a6', '4a74c4'], 8, 0.15, 0.6)
    glow = ['ffffff', 'fffbe8', 'fff0b4', 'ffdc80', 'f4bc5a', 'd8984c', 'a87048', '76505c', '4a3864']
    gp = {'h': 'fde28a', 'm': 'c89636', 'd': '6a3e14', 'k': '3c2008', 'g': 'fff6c6'}

    m.bone('root')
    base = m.bone('base', 'root')
    for i, (hw, z0) in enumerate(((68, -34), (62, -28), (56, -22))):
        base.cube((-hw, i * 3 - (1 if i == 0 else 0), z0), (hw * 2, 3 + (1 if i == 0 else 0), 16 - z0), stone)

    def runner(img, g, r, face):
        x, y, w, h = r
        if face != 'up':
            return
        d = ImageDraw.Draw(img)
        d.rectangle([x, y, x + w - 1, y + h - 1], fill=C('223e84'))
        for xx in (x, x + w - 1):
            d.line([(xx, y), (xx, y + h - 1)], fill=C('eabf56'))
        for xx in (x + 2, x + w - 3):
            d.line([(xx, y), (xx, y + h - 1)], fill=C('9c6a22'))
    base.cube((-13, 9, -22), (26, 1, 20), cloth, deco=runner)

    def flutes(img, g, r, face):
        x, y, w, h = r
        if face not in ('north', 'east', 'west') or w < 8:
            return
        d = ImageDraw.Draw(img)
        for xx in range(x + 3, x + w - 2, 4):
            d.line([(xx, y + 3), (xx, y + h - 4)], fill=C('908c9e'))
            d.line([(xx + 1, y + 3), (xx + 1, y + h - 4)], fill=C('ffffff'))
            d.point((xx, y + 2), fill=C('b4b0bc'))

    shaft = mat(['34304a', '484460', '5e5a78', '767290', '908ca8', 'aaa6c0'], 9, 0.14, 0.7, ashlar(31, 12, 14, False))

    def flutes_d(img, g, r, face):
        x, y, w, h = r
        if face not in ('north', 'east', 'west') or w < 8:
            return
        d = ImageDraw.Draw(img)
        for xx in range(x + 4, x + w - 3, 5):
            d.line([(xx, y + 3), (xx, y + h - 4)], fill=C('34304a'))
            d.line([(xx + 1, y + 3), (xx + 1, y + h - 4)], fill=C('aaa6c0'))

    for side, s in ((1, 'r'), (-1, 'l')):
        p = m.bone('pillar_' + s, 'root')
        p.cube((X(side, 26, 20), 9, -10), (20, 10, 20), stone)
        p.cube((X(side, 27, 18), 19, -9), (18, 3, 18), gold)
        p.cube((X(side, 29, 14), 22, -7), (14, 84, 14), shaft, deco=flutes_d)
        p.cube((X(side, 27, 18), 106, -9), (18, 12, 18), gold, deco=frieze(ACANTHUS, gp, 14))
        p.cube((X(side, 25, 22), 118, -11), (22, 5, 22), stone)
        # pináculo
        p.cube((X(side, 29, 14), 123, -7), (14, 16, 14), stone, deco=frieze(
            ['..kk..', '.kggk.', 'kggggk', 'kggggk', 'kggggk', 'kkggkk', 'kggggk', 'kggggk', 'kggggk', 'kkkkkk'],
            {'k': '6a3e14', 'g': 'fff0b4'}, 14, 'g', 3))
        p.cube((X(side, 28, 16), 139, -8), (16, 3, 16), gold)
        for k, (wd, ht) in enumerate(((10, 9), (7, 9), (4, 9), (2, 9))):
            p.cube((X(side, 36 - wd // 2 - wd % 2, wd), 142 + k * 9, -wd // 2), (wd, ht, wd), mar)
        p.cube((X(side, 34, 4), 178, -2), (4, 4, 4), gold)
        p.cube((X(side, 35, 2), 182, -1), (2, 6, 2), gold)

        # estandarte
        ban = m.bone('banner_' + s, 'root', (36 * side, 102, -8))

        def banner(img, g, r, face, side=side):
            x, y, w, h = r
            if face not in ('north', 'south') or w < 8:
                return
            d = ImageDraw.Draw(img)
            for xx in range(x + 2, x + w - 2, 3):
                d.line([(xx, y), (xx, y + h - 10)], fill=C('162a60'))
            d.rectangle([x, y, x, y + h - 1], fill=C('eabf56'))
            d.rectangle([x + w - 1, y, x + w - 1, y + h - 1], fill=C('9c6a22'))
            stamp(img, g, x + w // 2 - 4, y + 9,
                  ['...hh...', '...hh...', 'm..hh..m', '.mhggdm.', 'hhhgghhh', '.mdhhdm.', 'm..hh..m', '...hh...', '...md...',
                   '...md...', '...d....'], gp)
            for i in range(w):                        # borde inferior en punta
                for j in range(max(0, h - 1 - min(i, w - 1 - i)), h):
                    if j > h - 8 + min(i, w - 1 - i):
                        img.putpixel((x + i, y + j), (0, 0, 0, 0))
        ban.cube((X(side, 30, 12), 62, -9), (12, 42, 0), cloth, deco=banner)
        ban.cube((X(side, 28, 16), 104, -10), (16, 2, 2), gold)

        # el ángel guardián
        a = m.bone('angel_' + s, 'root', (53 * side, 30, -12))
        ax = 53 * side

        def A(dx, y, z, w, h, d, material, deco=None, bone=a):
            bone.cube((ax + dx - w / 2, y, z), (w, h, d), material, deco=deco)

        A(0, 9, -24, 24, 6, 24, stone)
        A(0, 15, -22, 20, 12, 20, stone, frieze(ACANTHUS, gp, 16))
        A(0, 27, -23, 22, 3, 22, gold)

        def folds(img, g, r, face, seed=side):
            x, y, w, h = r
            if face in ('up', 'down') or w < 5:
                return
            d = ImageDraw.Draw(img)
            rnd = random.Random(w * 13 + h + seed)
            xx = x + 2
            while xx < x + w - 2:
                top = y + rnd.randrange(0, max(1, h // 3))
                sway = rnd.choice((-1, 0, 1))
                d.line([(xx, top), (xx + sway, y + h - 1)], fill=C('838096'))
                d.line([(xx + 1, top + 1), (xx + 1 + sway, y + h - 1)], fill=C('f4f2f0'))
                xx += rnd.randrange(3, 5)
        A(0, 30, -20, 20, 16, 14, robe, folds)
        A(0, 46, -19, 17, 18, 12, robe, folds)
        A(0, 64, -18, 14, 8, 11, robe, folds)
        A(0, 64, -19, 15, 3, 13, gold)
        A(0, 72, -19, 18, 17, 12, robe, folds)
        def tabard(img, g, r, face):
            x, y, w, h = r
            if face != 'north':
                return
            d = ImageDraw.Draw(img)
            d.line([(x, y), (x, y + h - 1)], fill=C('eabf56'))
            d.line([(x + w - 1, y), (x + w - 1, y + h - 1)], fill=C('9c6a22'))
            for yy in range(y + 6, y + h - 6, 11):
                stamp(img, g, x + w // 2 - 2, yy, ['..h..', '.hmh.', 'hm.mh', '.hmh.', '..h..'], gp)
        A(0, 33, -21, 9, 52, 1, cloth, tabard)
        A(0, 85, -20, 20, 5, 14, gold, frieze(['.hh.', 'hggh', '.hh.'], gp, 6))
        for sx in (-1, 1):
            A(sx * 11, 80, -18, 6, 11, 11, mar)
            A(sx * 11, 89, -19, 8, 4, 13, gold)
            A(sx * 9, 70, -22, 5, 13, 7, robe)
            A(sx * 6, 68, -26, 5, 5, 8, robe)
        A(0, 68, -27, 7, 6, 5, mar)                              # manos sobre el pomo
        # cabeza con velo
        A(0, 90, -17, 6, 3, 6, mar)

        def face_(img, g, r, face):
            x, y, w, h = r
            if face == 'north':
                stamp(img, g, x, y, ['hhhhhhhh', 'hmmmmmmh', 'mmmmmmmm', 'mddmmddm', 'mkkmmkkm', 'mmmhdmmm', 'mmmmmmmm',
                                     'mmdkkdmm', '.mmmmmm.', '..dmmd..'],
                      {'h': 'f7f4ee', 'm': 'd2ced2', 'd': '908c9e', 'k': '5a5468'})
        A(0, 93, -20, 8, 10, 8, mar, face_)
        for sx in (-1, 1):
            A(sx * 5.5, 89, -20, 3, 17, 11, robe, folds)
        A(0, 103, -20, 14, 4, 12, robe)
        A(0, 93, -12, 12, 11, 4, robe, folds)
        A(0, 103, -21, 10, 2, 2, gold)

        def ring(img, g, r, face):
            x, y, w, h = r
            if face not in ('north', 'south'):
                return
            for i in range(w):
                for j in range(h):
                    dd = math.hypot(i - w / 2 + 0.5, j - h / 2 + 0.5)
                    if w / 2 - 2.2 < dd <= w / 2:
                        col = C('fff6c6') if dd > w / 2 - 1.2 else C('eabf56')
                        img.putpixel((x + i, y + j), col)
                        g.putpixel((x + i, y + j), col)
                    else:
                        img.putpixel((x + i, y + j), (0, 0, 0, 0))
        hb = m.bone('ahalo_' + s, 'angel_' + s, (ax, 111, -15))
        hb.cube((ax - 9, 102, -10), (18, 18, 0), gold, deco=ring)
        # la espada, clavada en el pedestal
        def blade(img, g, r, face):
            x, y, w, h = r
            if face not in ('north', 'south'):
                return
            for i in range(w):
                for j in range(h):
                    half = min(w / 2, 0.5 + (h - 1 - j) * 0.55)       # termina en punta
                    off = abs(i - (w - 1) / 2)
                    if off > half - 0.3:
                        img.putpixel((x + i, y + j), (0, 0, 0, 0))
                        continue
                    col = 'ffffff' if off < 0.5 else ('c4dcf6' if i < w / 2 else '5c7cae')
                    if off > half - 1.3:
                        col = '1c2844'
                    img.putpixel((x + i, y + j), C(col))
                    if off < 0.5:
                        g.putpixel((x + i, y + j), C(col))
        A(0, 28, -29, 7, 36, 0, steel, blade)
        A(0, 62, -28, 17, 4, 4, gold)
        for sx in (-1, 1):
            A(sx * 9, 60, -28, 3, 3, 4, gold)
        A(0, 66, -27, 3, 8, 2, cloth)
        A(0, 74, -28, 5, 5, 4, gold)

        # alas plegadas del ángel: tres capas de plumas
        for layer, (n, ln, wd, zz) in enumerate(((5, 46, 8, -8), (4, 32, 7, -10), (3, 20, 6, -12))):
            for k in range(n):
                wx = ax + side * (7 + k * 4)
                wy = 94 + k * 3 - layer * 3
                length = ln + (6 if k == n - 2 else -k * 2)
                fb = m.bone('aw_%s%d%d' % (s, layer, k), 'angel_' + s, (wx, wy, zz + k), (0, 0, -side * (4 + k * 4)))
                fb.cube((wx - wd / 2, wy - length, zz + k * 0.7), (wd, length, 0), mar, deco=feather)
        curve(m, 'awr_%s' % s, 'angel_' + s, (ax + side * 7, 86, -9),
              [(14, 6, -side * 26), (10, 5, -side * 30), (8, 3, -side * 75)], mar)

    # arco apuntado
    arch = m.bone('arch', 'root')
    arch.cube((-27, TOP, -6), (54, 9, 14), stone, deco=frieze(
        ['...hh...', '..hmmh..', 'hhmggmhh', '.dmggmd.', '..dmmd..', '...dd...'], gp, 9, 'g', 1))
    arch.cube((-29, TOP - 2, -9), (58, 3, 18), gold)
    arch.cube((-29, TOP + 9, -9), (58, 3, 18), gold)
    for side, s in ((1, 'r'), (-1, 'l')):
        ang = m.bone('gable_' + s, 'root', (29 * side, TOP + 12, 0), (0, 0, side * 50))
        ang.cube((29 * side - 4, TOP + 12, -8), (8, 46, 16), stone)
        ang.cube((29 * side - (6 if side > 0 else -4), TOP + 12, -10), (2, 46, 3), gold)
        for k in range(1, 5):                                     # ganchos tallados
            ang.cube((29 * side + (3 if side > 0 else -8), TOP + 12 + k * 9, -5), (5, 3, 5), gold)

    def rose(img, g, r, face):
        x, y, w, h = r
        if face != 'north':
            img.paste((0, 0, 0, 0), (x, y, x + w, y + h))
            return
        cx, cy = w / 2 - 0.5, h / 2 - 0.5
        for i in range(w):
            for j in range(h):
                dx, dy = i - cx, j - cy
                d = math.hypot(dx, dy)
                a = math.atan2(dy, dx)
                if d > w / 2:
                    img.putpixel((x + i, y + j), (0, 0, 0, 0))
                    continue
                lead = None
                if d > w / 2 - 3:
                    col = ['fde28a', 'c89636', '6a3e14'][int(d - (w / 2 - 3))] if d < w / 2 else '6a3e14'
                    img.putpixel((x + i, y + j), C(col))
                    continue
                petal = (a / (math.pi / 4)) % 1
                outer = 9.5 + 4.5 * math.sin(petal * math.pi)
                if d < 4:
                    col = 'ffffff' if d < 2 else 'fff0b4'
                elif d < outer:
                    col = ('ffdc80', 'f4bc5a')[int((a + math.pi) / (math.pi / 4)) % 2]
                    if abs(petal - 0.5) < 0.12:
                        col = 'fff0b4'
                else:
                    col = ('8aaeda', '466cac')[int((a + math.pi) / (math.pi / 8)) % 2]
                lead = min(petal, 1 - petal) * d * 0.78 < 0.8 or abs(d - outer) < 0.8 or abs(d - 4.4) < 0.6
                if lead:
                    img.putpixel((x + i, y + j), C('6a3e14'))
                else:
                    img.putpixel((x + i, y + j), C(col))
                    g.putpixel((x + i, y + j), C(col))
    arch.cube((-20, TOP + 12, -5), (40, 16, 10), stone)
    arch.cube((-12, TOP + 28, -5), (24, 9, 10), stone)
    arch.cube((-16, TOP + 10, -10), (32, 32, 2), gold, deco=rose)
    arch.cube((-4, TOP + 46, -6), (8, 8, 8), gold)
    arch.cube((-2, TOP + 54, -4), (4, 12, 4), mar)
    arch.cube((-1, TOP + 66, -3), (2, 12, 2), gold)
    arch.cube((-5, TOP + 68, -3), (10, 2, 2), gold)

    halo = m.bone('halo', 'root', (0, TOP + 26, 6))
    R = 40
    for k in range(20):
        a = k * 18
        seg = m.bone('halo%d' % k, 'halo', (0, TOP + 26, 6), (0, 0, a))

        def shine(img, g, r, face):
            x, y, w, h = r
            for i in range(x, x + w):
                for j in range(y, y + h):
                    g.putpixel((i, j), img.getpixel((i, j)))
        seg.cube((-7, TOP + 26 + R, 6), (14, 3, 2), gold, deco=shine)
        if k % 2 == 0:
            seg.cube((-1, TOP + 26 + R + 3, 6), (2, 11 if k % 4 == 0 else 6, 2), gold, deco=shine)

    # las grandes alas detrás del arco
    for side, s in ((1, 'r'), (-1, 'l')):
        w = m.bone('wing_' + s, 'root', (20 * side, TOP + 12, 10))
        curve(m, 'wbone_' + s, 'wing_' + s, (20 * side, TOP + 14, 10),
              [(22, 6, -side * 62), (22, 5, -side * 9), (20, 4, -side * 16), (16, 3, -side * 35)], gold)
        # puntos a lo largo del hueso del ala
        spine = [(20, TOP + 14), (39, TOP + 25), (60, TOP + 32), (80, TOP + 33), (93, TOP + 25)]
        for layer, (count, scale_, wd, zz) in enumerate(((15, 1.0, 10, 12), (12, 0.62, 9, 10), (9, 0.34, 8, 8))):
            for k in range(count):
                t = k / (count - 1) * (len(spine) - 1.001)
                i0 = int(t)
                fr = t - i0
                px = spine[i0][0] + (spine[i0 + 1][0] - spine[i0][0]) * fr
                py = spine[i0][1] + (spine[i0 + 1][1] - spine[i0][1]) * fr
                u = k / (count - 1)
                length = int((30 + 40 * math.sin(u * 2.5 + 0.25)) * scale_)
                turn = 6 + 128 * u ** 1.7
                fb = m.bone('wf_%s%d_%d' % (s, layer, k), 'wing_' + s, (px * side, py, zz), (0, 0, side * turn))
                fb.cube((px * side - wd / 2, py - length, zz + (k % 2) * 0.6 - k * 0.04), (wd, length, 0), mar, deco=feather)

    void = m.bone('void', 'root', (0, 58, 3))
    void.cube((-27, 9, 3), (54, DOOR_H, 0), door, deco=vortex(glow, 3))

    def leaf(side):
        def deco(img, g, r, face):
            x, y, w, h = r
            if face not in ('north', 'south'):
                return
            tile = img.crop((x, y, x + w, y + h))
            lit = Image.new('RGBA', (w, h), (0, 0, 0, 0))
            d = ImageDraw.Draw(tile)
            gd, gm, gl = C('6a3e14'), C('c89636'), C('fde28a')

            def gline(pts, wide=True):
                d.line([(px + 1, py + 1) for px, py in pts], fill=gd)
                d.line(pts, fill=gm, width=2 if wide else 1)
                d.line(pts, fill=gl)
            gline([(3, h - 4), (3, 24), (9, 12), (w - 3, 3)])
            gline([(3, h - 4), (w - 3, h - 4)])
            gline([(w - 3, 3), (w - 3, h - 4)], False)
            gline([(7, 68), (w - 6, 68), (w - 6, h - 9), (7, h - 9), (7, 68)], False)
            gline([(7, 63), (7, 27), (12, 18), (w - 6, 10), (w - 6, 63), (7, 63)], False)
            # el árbol dorado, dibujado rama por rama, mitad en cada hoja
            gline([(w - 7, 61), (w - 8, 48), (w - 7, 36), (w - 8, 22)])
            for br in ([(w - 8, 52), (w - 13, 47), (w - 14, 40), (w - 18, 37)], [(w - 7, 43), (w - 11, 36), (w - 11, 30), (w - 15, 26)],
                       [(w - 8, 30), (w - 12, 25), (w - 12, 20)], [(w - 14, 42), (w - 18, 44)], [(w - 12, 31), (w - 17, 33)]):
                gline(br, False)
            for lx, ly in ((18, 36), (16, 25), (12, 19), (19, 44), (18, 32), (8, 21), (17, 49), (13, 33)):
                stamp(tile, lit, w - lx - 1, ly - 1, ['.g.', 'gwg', '.g.'], {'g': 'fde28a', 'w': 'fff6c6'}, 'w')
            for k, sx in enumerate((8, 13, 18)):                 # raíces
                gline([(w - 7, 58), (w - sx, 61 + k % 2), (w - sx - 2, 63)], False)
            stamp(tile, lit, 9, 75, ['......hh......', '....hmmmmh....', '...hm.hh.mh...', '..hm.hggh.mh..', 'hhmm.hggh.mmhh',
                                     '..dm..hh..md..', '...dm....md...', '....dmmmmd....', '......dd......'], gp, 'g')
            for yy in range(8, h - 8, 12):
                d.point((w - 1, yy), fill=C('fff0b4'))
                d.line([(w - 1, yy + 1), (w - 1, yy + 5)], fill=C('ffdc80'))
                ImageDraw.Draw(lit).line([(w - 1, yy + 1), (w - 1, yy + 4)], fill=C('ffdc80'))
            tile.alpha_composite(lit)
            if (face == 'north') == (side < 0):
                tile = tile.transpose(Image.FLIP_LEFT_RIGHT)
                lit = lit.transpose(Image.FLIP_LEFT_RIGHT)
            for i in range(w):
                for j in range(h):
                    img.putpixel((x + i, y + j), tile.getpixel((i, j)))
                    if lit.getpixel((i, j))[3]:
                        g.putpixel((x + i, y + j), lit.getpixel((i, j)))
        return deco

    for side, s in ((1, 'r'), (-1, 'l')):
        d = m.bone('door_' + s, 'root', (27 * side, 9, -2))
        d.cube((X(side, 0, 27), 9, -2), (27, DOOR_H, 5), door, deco=leaf(side))
        for yy in (14, 44, 92):
            d.cube((X(side, 18, 9), yy, -3), (9, 4, 1), gold)
            d.cube((X(side, 16, 3), yy + 1, -4), (3, 2, 2), gold)
        d.cube((X(side, 2, 3), 36, -5), (3, 14, 3), gold)          # tirador
        d.cube((X(side, 1, 5), 35, -4), (5, 3, 2), gold)
        d.cube((X(side, 1, 5), 48, -4), (5, 3, 2), gold)

    # el sello que cierra las hojas
    seal = m.bone('seal', 'root', (0, 70, -6))

    def sigil(img, g, r, face):
        x, y, w, h = r
        if face not in ('north', 'south'):
            return
        cx, cy = w / 2 - 0.5, h / 2 - 0.5
        for i in range(w):
            for j in range(h):
                d = math.hypot(i - cx, j - cy)
                a = math.atan2(j - cy, i - cx)
                star = 3 + 5.5 * abs(math.cos(a * 4)) ** 6
                col = None
                if d < star:
                    col = 'ffffff' if d < 2.2 else 'fff0b4'
                elif w / 2 - 1.6 < d <= w / 2 or abs(d - w / 2 + 3.6) < 0.6:
                    col = 'fde28a'
                if col:
                    img.putpixel((x + i, y + j), C(col))
                    g.putpixel((x + i, y + j), C(col))
                else:
                    img.putpixel((x + i, y + j), (0, 0, 0, 0))
    seal.cube((-12, 58, -7), (24, 24, 0), gold, deco=sigil)

    S, I, O = 'easeInOutSine', 'easeInQuad', 'easeOutQuad'
    floating = {
        'halo': {'rot': [(0, (0, 0, 0)), (2.4, (0, 0, 36))]},
        'wing_r': {'rot': [(0, (0, 0, 0)), (1.2, (0, 0, -4), S), (2.4, (0, 0, 0), S)]},
        'wing_l': {'rot': [(0, (0, 0, 0)), (1.2, (0, 0, 4), S), (2.4, (0, 0, 0), S)]},
        'seal': {'scale': [(0, (1, 1, 1)), (1.2, (1.12, 1.12, 1), S), (2.4, (1, 1, 1), S)]},
    }
    opening = {
        'seal': {'scale': [(0, (1, 1, 1)), (0.3, (1.7, 1.7, 1), O), (0.62, (0, 0, 0), I), (2.5, (0, 0, 0))]},
        'halo': {'rot': [(0, (0, 0, 0)), (2.5, (0, 0, 144), S)]},
        'wing_r': {'rot': [(0, (0, 0, 0)), (0.5, (0, 0, 8), S), (1.5, (0, 0, -16), O), (2.5, (0, 0, -12), S)]},
        'wing_l': {'rot': [(0, (0, 0, 0)), (0.5, (0, 0, -8), S), (1.5, (0, 0, 16), O), (2.5, (0, 0, 12), S)]},
    }
    common_anims(m, floating, opening)
    return m


def feather(img, g, r, face):
    """Una pluma: cañón, barbas en diagonal, punta redondeada y algún corte en el borde."""
    x, y, w, h = r
    if face not in ('north', 'south'):
        return
    rnd = random.Random(w * 100 + h)
    cx = (w - 1) / 2
    nick = [(rnd.randrange(h // 3, max(h // 3 + 1, h - 6)), rnd.choice((0, w - 1))) for _ in range(2)]
    for j in range(h):
        half = w / 2
        if j > h - w:
            half = math.sqrt(max(0, 1 - ((j - (h - w)) / w) ** 2)) * w / 2 + 0.3
        if j < 6:
            half = min(half, 1 + j * 0.6)
        for i in range(w):
            off = abs(i - cx)
            if off > half or any(0 <= j - ny < 2 and abs(i - nx) <= (1 - (j - ny)) for ny, nx in nick):
                img.putpixel((x + i, y + j), (0, 0, 0, 0))
                continue
            col = 'f7f4ee' if i < cx else 'e2e0e4'
            if (j + int(off)) % 4 == 0:
                col = 'c8c6d0'
            if off > half - 1:
                col = '908c9e' if i > cx or j > h - w else 'b4b0bc'
            if off < 0.6 and j < h - 4:
                col = 'c89636' if j < h * 0.3 else 'a8a5b6'
            if j > h - 5 and off <= half - 1:
                col = 'fde28a' if j > h - 3 else col
            img.putpixel((x + i, y + j), C(col))


def build(kind):
    m = build_dark() if kind == 'dark' else build_light()
    m.separate()
    return m


if __name__ == '__main__':
    out = sys.argv[1]
    for kind in (sys.argv[2:] or ('dark', 'light')):
        m = build(kind)
        img, glow_img = m.export()
        print(kind, img.size)
        kw = dict(size=(860, 800), scale=3.5, focus=(0, 95, 0))
        m.sheet(img, glow_img, out + '/' + m.name + '.png', views=(('closed', 0.0, 0.0), ('closed', 0.0, 0.55), ('open', 2.5, 0.3)), **kw)
