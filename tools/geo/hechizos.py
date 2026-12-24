"""Objetos 3D de los hechizos de las criaturas (modelo + textura + animacion "play" cada uno).
Uso: python3 tools/geo/hechizos.py <carpeta de vistas>"""
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402

C = lambda h, a=255: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def flat(cols, seed, noise=0.1, bevel=0.6):
    return Mat([C(c)[:3] for c in cols], seed=seed, noise=noise, bevel=bevel)


ICE = flat(['2c4a86', '4a7cb8', '7fb6dc', 'bfe6f2', 'f4ffff'], 1)
ICE_D = flat(['1a2450', '2c3c74', '40609c', '5e8cc0', '8cc0e0'], 2)
IVORY = flat(['6c5a8c', 'a894b4', 'd8c8d4', 'f4e8e8', 'ffffff'], 3)
ROSE = flat(['6a2a5c', 'a84c7c', 'd87c98', 'f4b4b4', 'ffe4d8'], 4)
BILE = flat(['1c2c10', '34501a', '587c22', '8cb02c', 'd4ea60'], 5, noise=0.3)
BONE = flat(['4a4438', '74705c', 'a4a088', 'ccc8ac', 'ece8cc'], 6, noise=0.2)
VOID = flat(['0c0814', '161024', '221a36', '30264a', '443860'], 7)
AURUM = flat(['5a3418', '8c5c24', 'c0903c', 'e8c464', 'fff0a8'], 8)


def art(draw_fn, faces, mirror=()):
    """Dibuja con transparencia sobre las caras de un plano. `mirror`: caras que van espejadas."""
    def deco(img, glow, r, face):
        x, y, w, h = r
        if face not in faces:
            return
        tile = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        draw_fn(ImageDraw.Draw(tile), w, h)
        if face in mirror:
            tile = tile.transpose(Image.FLIP_LEFT_RIGHT)
        for i in range(w):
            for j in range(h):
                p = tile.getpixel((i, j))
                img.putpixel((x + i, y + j), p)
                glow.putpixel((x + i, y + j), p if p[3] and sum(p[:3]) > 600 else (0, 0, 0, 0))
    return deco


def blade_pair(bone, mat, length, height, fn):
    """Hoja en cruz: un plano de canto y otro acostado, con la punta hacia -Z."""
    bone.cube((0, -height / 2, -length / 2), (0, height, length), mat, deco=art(fn, ('east', 'west'), ('west',)))
    thin = max(2, height // 2)
    bone.cube((-thin / 2, 0, -length / 2), (thin, 0, length), mat,
              deco=art(lambda d, w, h: d.polygon([(w / 2, 0), (w - 1, h * .4), (w / 2, h - 1), (0, h * .4)], fill=C('bfe6f2', 180)), ('up', 'down')))


def floor(bone, size, fn, y=0.25):
    bone.cube((-size / 2, y, -size / 2), (size, 0, size), VOID, deco=art(fn, ('up', 'down'), ('down',)))


def rise(start, peak, end, length, over=1.25):
    """Escala que brota de golpe, se pasa un poco y al final se hunde."""
    return {'scale': [(0, (0, 0, 0)), (start, (.3, 0, .3)), (peak, (1, over, 1), 'easeOutQuad'),
                      (peak + .12, (1, 1, 1)), (end, (1, 1, 1)), (length, (.7, 0, .7), 'easeInQuad')]}


# ------------------------------------------------------------------ hielo

def ice_dagger():
    m = Model('fx_ice_dagger', 64)
    s = m.bone('spin', pivot=(0, 0, 0))

    def fn(d, w, h):
        c = h / 2
        d.polygon([(w - 1, c - .5), (w * .55, 0), (w * .28, c - 1.5), (w * .28, c + 1), (w * .6, h - 2)], fill=C('7fb6dc'))
        d.polygon([(w - 1, c - .5), (w * .55, 1), (w * .3, c - 1)], fill=C('f4ffff'))
        d.line([(w * .3, c), (w - 2, c)], fill=C('4a7cb8'))
        d.rectangle([w * .2, 0, w * .28, h - 1], fill=C('2c3c74'))
        d.rectangle([0, c - 1, w * .2, c], fill=C('1a2450'))

    blade_pair(s, ICE, 16, 6, fn)
    m.anim('play', 0.5, True, spin={'rot': [(0, (0, 0, 0)), (0.5, (0, 0, 360))]})
    return m


def crystal(bone, x, z, h, w, mat=ICE):
    """Cristal de tres cuerpos que se afina hacia la punta."""
    a, b = int(h * .55), int(h * .3)
    bone.cube((x - w / 2, 0, z - w / 2), (w, a, w), mat)
    bone.cube((x - (w - 1) / 2, a, z - (w - 1) / 2), (w - 1, b, w - 1), mat)
    bone.cube((x - .5, a + b, z - .5), (1, max(2, h - a - b), 1), ICE)


def ice_spike():
    m = Model('fx_ice_spike', 128)

    def ring(d, w, h):
        for r, col in ((15, C('7fb6dc', 210)), (11, C('bfe6f2', 150))):
            pts = [(w / 2 + math.cos(k * math.pi / 8) * (r - (k % 2) * 3), h / 2 + math.sin(k * math.pi / 8) * (r - (k % 2) * 3)) for k in range(16)]
            d.line(pts + [pts[0]], fill=col)
        for k in range(6):
            a = k * math.pi / 3
            d.line([(w / 2, h / 2), (w / 2 + math.cos(a) * 9, h / 2 + math.sin(a) * 9)], fill=C('f4ffff', 190))

    floor(m.bone('ring', pivot=(0, 0, 0)), 32, ring)
    spikes = {}
    for i, (x, z, h, w, rx, rz) in enumerate(((0, 0, 30, 6, 0, 0), (-6, -3, 18, 4, -18, 22), (6, -2, 21, 4, -12, -24),
                                              (-3, 6, 15, 4, 26, 12), (5, 5, 12, 3, 24, -22))):
        crystal(m.bone('s%d' % i, pivot=(x, 0, z), rot=(rx, i * 17, rz)), x, z, h, w, ICE if i % 2 == 0 else ICE_D)
        spikes['s%d' % i] = rise(.55 + i * .02, .68 + i * .02, 1.25, 1.5)
    m.anim('play', 1.5, False, ring={'scale': [(0, (.2, 1, .2)), (.5, (1, 1, 1), 'easeOutQuad'), (1.3, (1, 1, 1)), (1.5, (0, 1, 0))],
                                     'rot': [(0, (0, 0, 0)), (1.5, (0, 90, 0))]}, **spikes)
    return m


def ice_prison():
    m = Model('fx_ice_prison', 128)
    anim = {}
    for i in range(6):
        a = i * math.pi / 3 + .3
        x, z = round(math.cos(a) * 8), round(math.sin(a) * 8)
        h = 34 if i % 2 == 0 else 24
        b = m.bone('c%d' % i, pivot=(x, 0, z), rot=(-math.sin(a) * 11, i * 23, math.cos(a) * 11))
        crystal(b, x, z, h, 5 if i % 2 == 0 else 4, ICE if i % 2 == 0 else ICE_D)
        anim['c%d' % i] = {'scale': [(0, (0, 0, 0)), (.08 + i * .03, (.4, 0, .4)), (.3 + i * .03, (1, 1.15, 1), 'easeOutQuad'),
                                     (.45 + i * .03, (1, 1, 1)), (1.8, (1, 1, 1)), (1.9, (1.25, 1.1, 1.25)), (2.0, (0, 0, 0), 'easeInQuad')]}
    m.anim('play', 2.0, False, **anim)
    return m


# ------------------------------------------------------------------ luz

def feather():
    m = Model('fx_feather', 64)
    s = m.bone('spin', pivot=(0, 0, 0))

    def fn(d, w, h):
        c = h / 2
        d.polygon([(w - 1, c), (w * .7, 0), (w * .1, 1), (w * .28, c - 1), (0, c), (w * .2, c + 1), (w * .05, h - 1), (w * .7, h - 1)], fill=C('f4e8e8'))
        for k in range(3):
            x = w * (.3 + k * .17)
            d.line([(x + 3, c), (x, 0)], fill=C('d87c98'))
            d.line([(x + 3, c), (x, h - 1)], fill=C('a894b4'))
        d.line([(1, c), (w - 1, c)], fill=C('e8c464'))

    blade_pair(s, IVORY, 18, 7, fn)
    m.anim('play', 0.8, True, spin={'rot': [(0, (0, 0, 0)), (0.8, (0, 0, 360))]})
    return m


def light_blade():
    m = Model('fx_light_blade', 128)

    def sigil(d, w, h):
        d.ellipse([1, 1, w - 2, h - 2], outline=C('e8c464', 230))
        d.ellipse([5, 5, w - 6, h - 6], outline=C('f4b4b4', 200))
        d.polygon([(w / 2 - 1, 0), (w / 2, 0), (w / 2 + 2, h / 2 - 2), (w - 1, h / 2 - 1), (w - 1, h / 2), (w / 2 + 2, h / 2 + 1),
                   (w / 2, h - 1), (w / 2 - 1, h - 1), (w / 2 - 3, h / 2 + 1), (0, h / 2), (0, h / 2 - 1), (w / 2 - 3, h / 2 - 2)], fill=C('fff0a8', 235))

    def sword(d, w, h):
        c = w // 2
        d.polygon([(c - 1, 0), (c, 0), (c + 3, 9), (c + 2, h - 1), (c - 3, h - 1), (c - 4, 9)], fill=C('ffe4d8', 235))
        d.line([(c - 1, 2), (c - 1, h - 1)], fill=C('ffffff'), width=2)
        d.line([(c - 4, 10), (c - 4, h - 1)], fill=C('d87c98', 220))
        d.line([(c + 3, 10), (c + 3, h - 1)], fill=C('d87c98', 220))
        d.polygon([(0, h - 14), (c - 2, h - 8), (c + 1, h - 8), (w - 1, h - 14), (c + 2, h - 3), (c - 3, h - 3)], fill=C('e8c464'))

    floor(m.bone('sigil', pivot=(0, 0, 0)), 24, sigil)
    b = m.bone('sword', pivot=(0, 0, 0))
    b.cube((-6, 0, 0), (12, 44, 0), IVORY, deco=art(sword, ('north', 'south')))
    b.cube((0, 0, -6), (0, 44, 12), IVORY, deco=art(sword, ('east', 'west')))
    m.anim('play', 1.5, False,
           sigil={'scale': [(0, (.1, 1, .1)), (.45, (1.15, 1, 1.15), 'easeOutQuad'), (.6, (1, 1, 1)), (1.3, (1, 1, 1)), (1.5, (0, 1, 0))],
                  'rot': [(0, (0, 0, 0)), (.7, (0, 135, 0), 'easeOutQuad')]},
           sword=rise(.55, .7, 1.2, 1.5, 1.3))
    return m


def halo_bind():
    m = Model('fx_halo_bind', 128)
    anim = {}
    for key, y, radius, turn in (('low', 6, 11, 1), ('high', 21, 10, -1)):
        root = m.bone(key, pivot=(0, y, 0))
        for i in range(10):
            seg = m.bone('%s_%d' % (key, i), key, (0, y, 0), (0, i * 36, 0))
            seg.cube((-4, y - 1, -radius - 1), (7, 2, 1), AURUM)
            if i % 2 == 0:
                seg.cube((-1, y - 3, -radius - 2), (2, 6, 1), IVORY,
                         deco=art(lambda d, w, h: (d.rectangle([0, 1, w - 1, h - 2], fill=C('ffffff')), d.point((0, h // 2), fill=C('a84c7c'))), ('north', 'south')))
        anim[key] = {'rot': [(0, (0, 0, 0)), (2.5, (0, 540 * turn, 0))],
                     'scale': [(0, (2.6, 1, 2.6)), (.4, (.9, 1, .9), 'easeInQuad'), (.55, (1, 1, 1)), (2.3, (1, 1, 1)), (2.5, (2, 0, 2))]}
    m.anim('play', 2.5, False, **anim)
    return m


def gaze_eye():
    m = Model('fx_gaze_eye', 128)
    body = m.bone('eye', pivot=(0, 0, 0))

    def eye(d, w, h):
        cx, cy = w / 2, h / 2
        d.polygon([(0, cy), (cx * .5, 2), (cx, 0), (cx * 1.5, 2), (w - 1, cy), (cx * 1.5, h - 3), (cx, h - 1), (cx * .5, h - 3)], fill=C('f4e8e8'), outline=C('8c5c24'))
        d.ellipse([cx - 8, cy - 8, cx + 7, cy + 7], fill=C('a84c7c'), outline=C('6a2a5c'))
        d.ellipse([cx - 5, cy - 5, cx + 4, cy + 4], fill=C('f4b4b4'))
        d.rectangle([cx - 1, cy - 6, cx, cy + 5], fill=C('1a1030'))
        d.rectangle([cx - 5, cy - 4, cx - 3, cy - 3], fill=C('ffffff'))
        for x in (5, 9, w - 10, w - 6):
            d.line([(x, cy), (x + 3 if x < cx else x - 3, cy + 3)], fill=C('d87c98'))

    body.cube((-18, -11, 0), (36, 22, 0), IVORY, deco=art(eye, ('north', 'south')))
    for name, sign in (('lid_up', 1), ('lid_down', -1)):
        lid = m.bone(name, 'eye', (0, 11 * sign, -.4))

        def shut(d, w, h, s=sign):
            pts = [(0, h - 1), (w * .25, 2), (w / 2, 0), (w * .75, 2), (w - 1, h - 1)]
            if s < 0:
                pts = [(x, h - 1 - y) for x, y in pts]
            d.polygon(pts, fill=C('c0903c'), outline=C('5a3418'))

        lid.cube((-18, 0 if sign > 0 else -11, -.4), (36, 11, 0), AURUM, deco=art(shut, ('north', 'south')))
    for i in range(8):
        a = i * math.pi / 4
        ray = m.bone('ray%d' % i, 'eye', (0, 0, 0), (0, 0, i * 45))
        ray.cube((-1, 16, -.5), (2, 7 if i % 2 == 0 else 4, 1), AURUM)
    lids = {'scale': [(0, (1, 1, 1)), (1.0, (1, 1, 1)), (1.4, (1, .12, 1), 'easeInQuad'), (1.5, (1, 0, 1)), (1.85, (1, 0, 1)), (2.0, (1, 1, 1))]}
    anim = {'ray%d' % i: {'scale': [(0, (1, 0, 1)), (.6 + i * .05, (1, 0, 1)), (.9 + i * .05, (1, 1, 1), 'easeOutQuad'), (1.5, (1, 1.5, 1)), (1.9, (1, 0, 1))]}
            for i in range(8)}
    m.anim('play', 2.0, False, lid_up=lids, lid_down=lids,
           eye={'scale': [(0, (0, 0, 1)), (.35, (1, 1, 1), 'easeOutQuad'), (1.5, (1.15, 1.15, 1)), (1.85, (1, 1, 1)), (2.0, (0, 0, 1))]}, **anim)
    return m


# ------------------------------------------------------------------ oscuridad

def bile_glob():
    m = Model('fx_bile_glob', 64)
    b = m.bone('glob', pivot=(0, 0, 0))
    b.cube((-3, -3, -3), (6, 6, 6), BILE)
    b.cube((-2, -2, 2), (4, 4, 4), BILE)
    b.cube((-1, 1, 5), (2, 2, 4), BILE)
    b.cube((-4, -1, -2), (2, 3, 3), BILE)
    m.anim('play', 0.6, True, glob={'rot': [(0, (0, 0, 0)), (0.6, (0, 0, 360))], 'scale': [(0, (1, 1, 1)), (.3, (1.2, .85, 1)), (.6, (1, 1, 1))]})
    return m


def bile_pool():
    m = Model('fx_bile_pool', 256)

    def puddle(d, w, h):
        pts = []
        for k in range(20):
            a = k * math.pi / 10
            r = 19 + math.sin(k * 2.7) * 3.5 + (k % 3)
            pts.append((w / 2 + math.cos(a) * r, h / 2 + math.sin(a) * r))
        d.polygon(pts, fill=C('34501a', 225), outline=C('8cb02c', 240))
        for x, y, r, col in ((14, 17, 7, '587c22'), (28, 26, 9, '587c22'), (24, 12, 4, '8cb02c'), (13, 31, 4, '8cb02c'), (30, 27, 3, 'd4ea60'), (16, 16, 2, 'd4ea60')):
            d.ellipse([x - r, y - r, x + r, y + r], fill=C(col, 235))

    floor(m.bone('puddle', pivot=(0, 0, 0)), 44, puddle)
    anim = {'puddle': {'scale': [(0, (.1, 1, .1)), (.4, (1, 1, 1), 'easeOutQuad'), (5.3, (1, 1, 1)), (6.0, (0, 1, 0))],
                       'rot': [(0, (0, 0, 0)), (6.0, (0, 40, 0))]}}
    for i, (x, z, s) in enumerate(((-9, -5, 3), (7, 8, 4), (11, -9, 2), (-6, 10, 2), (1, -1, 3))):
        b = m.bone('bub%d' % i, pivot=(x, 0, z))
        b.cube((x - s / 2, 0, z - s / 2), (s, s - 1, s), BILE)
        keys, t = [(0, (0, 0, 0))], .3 + i * .17
        while t + .8 < 5.4:
            keys += [(t, (.2, 0, .2)), (t + .55, (1, 1.2, 1), 'easeOutQuad'), (t + .65, (1.4, 0, 1.4)), (t + .8, (0, 0, 0))]
            t += 1.05
        anim['bub%d' % i] = {'scale': keys + [(6.0, (0, 0, 0))]}
    m.anim('play', 6.0, False, **anim)
    return m


def bone_hand():
    m = Model('fx_bone_hand', 128)

    def pit(d, w, h):
        d.ellipse([2, 2, w - 3, h - 3], fill=C('0c0814', 220), outline=C('6a2a5c'))
        for k in range(7):
            a = k * 0.9
            d.line([(w / 2, h / 2), (w / 2 + math.cos(a) * 13, h / 2 + math.sin(a) * 13)], fill=C('a84c7c', 200))

    floor(m.bone('pit', pivot=(0, 0, 0)), 28, pit)
    arm = m.bone('arm', pivot=(0, 0, 0))
    arm.cube((-3, 0, -1), (2, 11, 2), BONE).cube((1, 0, -1), (2, 11, 2), BONE).cube((-4, 10, -2), (8, 3, 3), BONE)
    arm.cube((-4, 13, -2), (8, 4, 2), BONE)
    anim = {'arm': {'pos': [(0, (0, -30, 0)), (.45, (0, -26, 0)), (.65, (0, 2, 0), 'easeOutQuad'), (.8, (0, 0, 0)), (1.5, (0, 0, 0)), (1.8, (0, -30, 0), 'easeInQuad')],
                    'rot': [(0, (0, 0, 0)), (.65, (-10, 20, 0)), (.95, (14, 34, 0), 'easeInQuad')]},
            'pit': {'scale': [(0, (.1, 1, .1)), (.45, (1, 1, 1), 'easeOutQuad'), (1.6, (1, 1, 1)), (1.8, (0, 1, 0))]}}
    for i, x in enumerate((-4, -2, 0, 2)):
        a = m.bone('f%d' % i, 'arm', (x + 1, 17, -1), (0, 0, (1.5 - i) * 11))
        a.cube((x, 17, -2), (2, 6, 2), BONE)
        b = m.bone('f%db' % i, 'f%d' % i, (x + 1, 23, -1))
        b.cube((x, 23, -2), (2, 5, 2), BONE).cube((x + .5, 28, -1.5), (1, 3, 1), BONE)
        curl = lambda deg: {'rot': [(0, (20, 0, 0)), (.65, (-16, 0, 0)), (.95, (deg, 0, 0), 'easeInQuad'), (1.8, (deg, 0, 0))]}
        anim['f%d' % i], anim['f%db' % i] = curl(44), curl(66)
    th = m.bone('thumb', 'arm', (4, 13, -1), (0, 0, -48))
    th.cube((3, 13, -2), (2, 7, 2), BONE).cube((3.5, 20, -1.5), (1, 4, 1), BONE)
    anim['thumb'] = {'rot': [(0, (0, 0, 0)), (.65, (0, 0, -14)), (.95, (30, 0, 30), 'easeInQuad')]}
    m.anim('play', 1.8, False, **anim)
    return m


# ------------------------------------------------------------------ arquero ciego

LEAF = flat(['10281c', '2c5c34', '447c40', '6ca050', 'b4dc80'], 9, noise=0.15)
WOOD = flat(['20140c', '382414', '54381c', '745028', '98703c'], 10, noise=0.25)


def arrow_fn(d, w, h):
    c = h // 2
    d.line([(3, c), (w - 4, c)], fill=C('e4b444'))
    d.line([(6, c - 1), (w - 7, c - 1)], fill=C('e8fcd0', 150))
    d.polygon([(w - 1, c), (w - 7, c - 3), (w - 5, c), (w - 7, c + 3)], fill=C('fffce8'))
    d.polygon([(0, 0), (5, c - 1), (8, c - 1), (3, 0)], fill=C('bcd4a4'))
    d.polygon([(0, h - 1), (5, c + 1), (8, c + 1), (3, h - 1)], fill=C('bcd4a4'))


def arrow():
    m = Model('fx_arrow', 64)
    s = m.bone('spin', pivot=(0, 0, 0))
    s.cube((0, -3.5, -11), (0, 7, 22), IVORY, deco=art(arrow_fn, ('east', 'west'), ('west',)))
    s.cube((-3.5, 0, -11), (7, 0, 22), IVORY,
           deco=art(lambda d, w, h: (d.line([(w // 2, 0), (w // 2, h - 4)], fill=C('e4b444')),
                                     d.polygon([(w // 2, 0), (w - 2, 5), (w // 2, 3), (1, 5)], fill=C('fffce8')),
                                     d.polygon([(w // 2, h - 8), (w - 1, h - 1), (0, h - 1)], fill=C('bcd4a4', 200))), ('up', 'down')))
    m.anim('play', 0.6, True, spin={'rot': [(0, (0, 0, 0)), (0.6, (0, 0, 360))]})
    return m


def echo():
    """Ondas que salen de sus pies mientras escucha."""
    m = Model('fx_echo', 256)
    anim = {}

    def wave(d, w, h):
        for r, col in ((19, C('e8fcd0', 230)), (16, C('b4dc80', 130))):
            for k in range(12):
                d.arc([w / 2 - r, h / 2 - r, w / 2 + r, h / 2 + r], k * 30, k * 30 + 21, fill=col)

    for i, start in enumerate((0.0, 0.3, 0.6)):
        b = m.bone('w%d' % i, pivot=(0, 0, 0))
        floor(b, 40, wave, y=0.4 + i * 0.3)
        anim['w%d' % i] = {'scale': [(0, (0, 0, 0)), (start + 0.01, (.15, 1, .15)), (start + 0.9, (4.5, 1, 4.5), 'easeOutQuad'), (1.6, (0, 0, 0))],
                           'rot': [(0, (0, 0, 0)), (1.6, (0, 60 if i % 2 else -60, 0))]}
    m.anim('play', 1.6, False, **anim)
    return m


def vines():
    m = Model('fx_vines', 128)

    def seed(d, w, h):
        for k in range(8):
            a = k * math.pi / 4 + .2
            mid = (w / 2 + math.cos(a + .3) * 7, h / 2 + math.sin(a + .3) * 7)
            end = (w / 2 + math.cos(a) * 13, h / 2 + math.sin(a) * 13)
            d.line([(w / 2, h / 2), mid, end], fill=C('54381c'), width=2)
            d.point((int(end[0]), int(end[1])), fill=C('b4dc80'))

    floor(m.bone('seed', pivot=(0, 0, 0)), 28, seed)
    anim = {'seed': {'scale': [(0, (.1, 1, .1)), (.5, (1, 1, 1), 'easeOutQuad'), (2.3, (1, 1, 1)), (2.5, (0, 1, 0))]}}
    for i in range(4):
        a = i * math.pi / 2 + .6
        x, z = round(math.cos(a) * 9), round(math.sin(a) * 9)
        # Cada liana sube en tres tramos que se van cerrando sobre la presa.
        prev, px, pz, y = None, x, z, 0
        for j, (th, ln) in enumerate(((3, 10), (2, 9), (2, 8))):
            name = 'v%d_%d' % (i, j)
            b = m.bone(name, prev or None, (px, y, pz))
            b.cube((px - th / 2, y, pz - th / 2), (th, ln, th), WOOD if j == 0 else LEAF)
            for k, side in enumerate((-1, 1)):
                b.cube((px - 1.5 + side * 2, y + 3 + k * 3, pz - .5), (3, 2, 1), LEAF)
            tilt = 14 if j == 0 else 30
            turn = (-math.sin(a) * tilt, 0, math.cos(a) * tilt)
            curl = (math.sin(a) * -tilt * .5, 0, math.cos(a) * tilt * .5)
            anim[name] = {'rot': [(0, (-curl[0], 0, -curl[2])), (.55 + j * .08, (turn[0] * .2, 25, turn[2] * .2)),
                                  (.8 + j * .08, turn, 'easeInQuad'), (2.5, turn)],
                          'scale': [(0, (0, 0, 0)), (.4 + j * .12, (.5, 0, .5)), (.65 + j * .12, (1, 1.1, 1), 'easeOutQuad'),
                                    (.75 + j * .12, (1, 1, 1)), (2.25, (1, 1, 1)), (2.5, (.4, 0, .4), 'easeInQuad')] if j == 0 else
                          [(0, (0, 0, 0)), (.4 + j * .12, (1, 0, 1)), (.65 + j * .12, (1, 1, 1), 'easeOutQuad'), (2.5, (1, 1, 1))]}
            prev, y = name, y + ln
    m.anim('play', 2.5, False, **anim)
    return m


def sky_arrow():
    m = Model('fx_sky_arrow', 128)

    def mark(d, w, h):
        d.ellipse([1, 1, w - 2, h - 2], outline=C('b4dc80', 220))
        for k in range(4):
            a = k * math.pi / 2 + math.pi / 4
            cx, cy = w / 2 + math.cos(a) * 7, h / 2 + math.sin(a) * 7
            d.polygon([(w / 2, h / 2), (cx - math.sin(a) * 3, cy + math.cos(a) * 3),
                       (w / 2 + math.cos(a) * 11, h / 2 + math.sin(a) * 11), (cx + math.sin(a) * 3, cy - math.cos(a) * 3)], fill=C('6ca050', 210))

    def down(d, w, h):
        c = w // 2
        d.line([(c, 4), (c, h - 6)], fill=C('e4b444'))
        d.polygon([(c, h - 1), (c - 3, h - 8), (c, h - 6), (c + 3, h - 8)], fill=C('fffce8'))
        d.polygon([(0, 0), (c - 1, 6), (c - 1, 10), (0, 4)], fill=C('bcd4a4'))
        d.polygon([(w - 1, 0), (c + 1, 6), (c + 1, 10), (w - 1, 4)], fill=C('bcd4a4'))

    floor(m.bone('mark', pivot=(0, 0, 0)), 24, mark)
    a = m.bone('arrow', pivot=(0, 0, 0))
    a.cube((-3.5, 0, 0), (7, 30, 0), IVORY, deco=art(down, ('north', 'south')))
    a.cube((0, 0, -3.5), (0, 30, 7), IVORY, deco=art(down, ('east', 'west')))
    m.anim('play', 1.5, False,
           mark={'scale': [(0, (.1, 1, .1)), (.5, (1, 1, 1), 'easeOutQuad'), (1.3, (1, 1, 1)), (1.5, (0, 1, 0))],
                 'rot': [(0, (0, 0, 0)), (.7, (0, 90, 0), 'easeOutQuad')]},
           arrow={'pos': [(0, (0, 160, 0)), (.45, (0, 160, 0)), (.7, (0, -4, 0), 'easeInQuad'), (1.5, (0, -4, 0))],
                  'scale': [(0, (0, 0, 0)), (.44, (0, 0, 0)), (.45, (1, 1, 1)), (1.2, (1, 1, 1)), (1.45, (0, 1, 0), 'easeInQuad')]})
    return m


ALL = (ice_dagger, ice_spike, ice_prison, feather, light_blade, halo_bind, gaze_eye, bile_glob, bile_pool, bone_hand, arrow, echo, vines, sky_arrow)

if __name__ == '__main__':
    out = sys.argv[1]
    tiles = []
    for fn in ALL:
        m = fn()
        img, glow = m.export()
        length = m.anims['play']['length']
        flat_fx = fn in (ice_dagger, feather, bile_glob, arrow)
        yaw = 1.2 if flat_fx else 0.0 if fn is gaze_eye else 0.55
        t = {gaze_eye: 1.6, bile_pool: 2.0, halo_bind: 1.2, echo: 0.8, vines: 1.6, sky_arrow: 0.8}.get(fn, length * .65)
        scale = 9 if flat_fx else 5
        focus = (0, 0, 0) if flat_fx or fn is gaze_eye else (0, 14, 0)
        tile = m.render(img, glow, 'play', t, yaw, size=(300, 260), scale=scale, focus=focus)
        ImageDraw.Draw(tile).text((5, 4), m.name, fill=(255, 235, 170))
        tiles.append(tile)
    sheet = Image.new('RGB', (1500, 260 * ((len(tiles) + 4) // 5)))
    for i, tile in enumerate(tiles):
        sheet.paste(tile, ((i % 5) * 300, (i // 5) * 260))
    sheet.save(os.path.join(out, 'hechizos.png'))
