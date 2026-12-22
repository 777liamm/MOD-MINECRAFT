"""Alas de las transformaciones: una sola definición de la que salen el modelo del juego, los .bbmodel y la vista previa.

Genera:
  client/model/WingModels.java (LayerDefinition de cada forma)
  textures/entity/form/{demon,seraph}.png y _glow.png
  models/blockbench/{demon_wings,seraph_wings}.bbmodel
  un GIF de vista previa en el scratchpad
Las constantes de animación (POSE) se repiten en client/render/FormLayer.java: si se cambian, cambiar ambas.
"""
import base64, io, json, math, uuid
from PIL import Image, ImageDraw

TEX = 'src/main/resources/assets/heavenhell/textures/entity/form/'
JAVA = 'src/main/java/com/heavenhell/client/model/WingModels.java'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/'
SIZE = 256


def rgb(h, a=255):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def ramp(*h):
    return [rgb(x) for x in h]


MATS = {
    'bone': ramp('0c0508', '1a0a10', '2c1119', '441a22', '5e2830'),
    'claw': ramp('4a3a30', '6e5a48', '9a8468', 'd2bc98', 'f2e4c4'),
    'horn': ramp('10060a', '241016', '3c1a1e', '5a2a28', '8a4a34'),
    'ivory': ramp('a89c84', 'c8bea4', 'e4dcc6', 'f6f1e2', 'ffffff'),
    'gold': ramp('6a4c18', '96701e', 'c89c34', 'ecc766', 'fff0b0'),
}


class Bone:
    def __init__(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), boxes=(), planes=(), kids=()):
        self.name, self.pivot, self.rot = name, pivot, rot  # rot = (x, y, z) como en Minecraft
        self.boxes, self.planes, self.kids = list(boxes), list(planes), list(kids)


class Box:
    def __init__(self, origin, size, mat):
        self.origin, self.size, self.mat, self.uv = origin, size, mat, None
        self.tex = (mat, size)


class Plane:
    """Lámina sin grosor con forma recortada por la transparencia."""

    def __init__(self, key, image, glow, origin):
        self.image, self.glow, self.origin = image, glow, origin
        self.size = (image.width, image.height, 0)
        self.tex, self.uv = ('plane', key), None


# ---------------------------------------------------------------- formas de las láminas

def membrane(key, a0, a1, r0, r1, z, veins=3, scallop=0.24):
    """Membrana entre dos radios que salen del mismo punto, con el borde exterior festoneado y venas."""
    p0 = (r0 * math.cos(a0), r0 * math.sin(a0))
    p1 = (r1 * math.cos(a1), r1 * math.sin(a1))

    def outer(theta):
        t = (theta - a0) / (a1 - a0)
        dx, dy = p1[0] - p0[0], p1[1] - p0[1]
        den = math.cos(theta) * dy - math.sin(theta) * dx
        r = (p0[0] * dy - p0[1] * dx) / den if abs(den) > 1e-6 else r0
        return r * (1 - scallop * math.sin(math.pi * t))

    pts = [(0, 0)] + [(outer(a0 + (a1 - a0) * i / 24) * math.cos(a0 + (a1 - a0) * i / 24),
                       outer(a0 + (a1 - a0) * i / 24) * math.sin(a0 + (a1 - a0) * i / 24)) for i in range(25)]
    x0 = math.floor(min(p[0] for p in pts))
    y0 = math.floor(min(p[1] for p in pts))
    w = math.ceil(max(p[0] for p in pts)) - x0
    h = math.ceil(max(p[1] for p in pts)) - y0
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    glow = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    cols = ramp('24050e', '3c0814', '560c1c', '701226', '8c1c30')

    def inside(x, y):
        r, th = math.hypot(x, y), math.atan2(y, x)
        if th < a0 - 0.02:
            th += 2 * math.pi
        return a0 - 0.02 <= th <= a1 + 0.02 and r <= outer(min(a1, max(a0, th))) + 0.25

    for j in range(h):
        for i in range(w):
            x, y = x0 + i + 0.5, y0 + j + 0.5
            if not inside(x, y):
                continue
            th = math.atan2(y, x)
            if th < a0 - 0.02:
                th += 2 * math.pi
            frac = math.hypot(x, y) / max(1.0, outer(min(a1, max(a0, th))))
            k = 0 if frac < 0.22 else 1 if frac < 0.45 else 2 if frac < 0.72 else 3
            if (i + j) % 2 == 0 and 0.40 < frac < 0.48 or (i + j) % 2 == 0 and 0.67 < frac < 0.75:
                k += 1
            if frac > 0.90:
                k = 0
            im.putpixel((i, j), cols[k])
    for v in range(veins):
        th = a0 + (a1 - a0) * (v + 0.7) / (veins + 0.4)
        length = outer(th) * (0.80 - 0.10 * (v % 2))
        for s in range(2, int(length)):
            wob = 0.55 * math.sin(s * 0.55 + v * 2.1) / max(1, s) * 3
            i, j = int(math.cos(th + wob * 0.12) * s - x0), int(math.sin(th + wob * 0.12) * s - y0)
            if 0 <= i < w and 0 <= j < h and im.getpixel((i, j))[3]:
                im.putpixel((i, j), rgb('1a0309'))
                if s < length * 0.55:
                    glow.putpixel((i, j), rgb('ff3a18') if s < length * 0.28 else rgb('a81410'))
    return Plane(key, im, glow, (x0, y0, z))


def feather(key, length, width, z, tip='gold'):
    im = Image.new('RGBA', (length, width), (0, 0, 0, 0))
    glow = Image.new('RGBA', (length, width), (0, 0, 0, 0))
    cols = MATS['ivory']
    mid = (width - 1) / 2
    for x in range(length):
        t = x / max(1, length - 1)
        half = width / 2 * min(1.0, 0.55 + x / 4) * (1.0 if t < 0.68 else math.cos((t - 0.68) / 0.32 * 1.35))
        for y in range(width):
            d = y - mid
            if abs(d) > half:
                continue
            k = 3
            if abs(d) < 0.6:
                k = 4
            elif (x - int(abs(d) * 1.6)) % 4 == 0:
                k = 2
            if abs(d) > half - 0.8:
                k = 1 if d > 0 else 2
            col = cols[k]
            if tip == 'gold' and t > 0.70 - abs(d) * 0.02:
                col = MATS['gold'][4 if abs(d) < 0.6 else 3 if k >= 2 else 2]
                if t > 0.82:
                    glow.putpixel((x, y), rgb('6a5420'))
            elif tip == 'base' and t < 0.28:
                col = MATS['gold'][3 if k >= 3 else 2]
            im.putpixel((x, y), col)
    return Plane(key, im, glow, (-0.5, -width / 2, z))


# ---------------------------------------------------------------- esqueletos (ala izquierda: +x hacia afuera, y abajo)

def demon_wing():
    f = []
    for name, ang, ln, m in (('f1', -0.15, 19, (0.0, 0.75, 19, 17)), ('f2', 0.60, 17, (0.0, 0.75, 17, 15)), ('f3', 1.35, 16, (0.0, 0.90, 16, 12))):
        f.append(Bone(name, rot=(0, 0, ang), boxes=[Box((0, -0.5, -0.5), (ln, 1, 1), 'bone'), Box((ln, -0.5, -0.5), (2, 1, 1), 'claw')],
                      planes=[membrane('dm_' + name, *m, z=0.15 + 0.04 * len(f))]))
    hand = Bone('hand', (13, 0, 0), kids=f)
    fore = Bone('fore', (11, 0, 0), (0, 0, 0.25), boxes=[Box((0, -1, -0.5), (13, 2, 1), 'bone'), Box((12, -4, -0.5), (1, 3, 1), 'claw'),
                Box((13, -5, -0.5), (1, 1, 1), 'claw')], planes=[membrane('dm_fore', 0.35, 2.05, 12, 11, 0.30, veins=2)], kids=[hand])
    arm = Bone('arm', (0, 0, 0), (0, 0, -0.70), boxes=[Box((0, -1.5, -1), (11, 3, 2), 'bone'), Box((10, -4, -0.5), (1, 3, 1), 'claw')],
               planes=[membrane('dm_arm', 0.30, 2.00, 12, 9, 0.35, veins=2)], kids=[fore])
    return Bone('wing', (1.5, 2.0, 2.8), (0, -0.35, 0), kids=[arm])


def seraph_upper():
    def row(prefix, xs, angles, lengths, parent_abs, width, z, tip, y=0.0):
        out = []
        for i, (x, a, ln) in enumerate(zip(xs, angles, lengths)):
            out.append(Bone('%s%d' % (prefix, i), (x, y, z + 0.06 * i), (0, 0, a - parent_abs),
                            planes=[feather('%s_%d_%s' % (width, ln, tip), ln, width, 0.0, tip)]))
        return out

    arm_abs, fore_abs, hand_abs = -0.75, -0.40, -0.15
    hand = Bone('hand', (10, 0, 0), (0, 0, hand_abs - fore_abs), boxes=[Box((0, -1, -0.5), (6, 2, 1), 'ivory')],
                kids=row('p', (0, 1, 2, 3, 4, 5, 6), (1.05, 0.88, 0.70, 0.52, 0.33, 0.14, -0.05), (15, 17, 18, 19, 18, 16, 13), hand_abs, 4, 0.0, 'gold')
                + row('pc', (1, 3, 5), (0.80, 0.50, 0.20), (8, 9, 8), hand_abs, 3, 0.6, 'none'))
    fore = Bone('fore', (8, 0, 0), (0, 0, fore_abs - arm_abs), boxes=[Box((0, -1, -0.75), (10, 2, 1), 'ivory')],
                kids=row('s', (1, 2.6, 4.2, 5.8, 7.4, 9), (1.52, 1.46, 1.39, 1.31, 1.22, 1.14), (12, 12, 13, 13, 14, 14), fore_abs, 4, 0.1, 'gold')
                + row('sc', (1, 3, 5, 7, 9), (1.45, 1.38, 1.30, 1.22, 1.12), (7, 7, 7, 8, 8), fore_abs, 3, 0.7, 'base') + [hand])
    arm = Bone('arm', (0, 0, 0), (0, 0, arm_abs), boxes=[Box((0, -1.5, -1), (8, 3, 2), 'ivory'), Box((0, -2, -1.2), (3, 1, 3), 'gold')],
               kids=row('t', (1.5, 3.3, 5.1, 6.9), (1.72, 1.66, 1.60, 1.56), (8, 9, 10, 11), arm_abs, 4, 0.2, 'none')
               + row('tc', (1, 3, 5, 7), (1.65, 1.60, 1.52, 1.45), (5, 6, 6, 7), arm_abs, 3, 0.8, 'base') + [fore])
    return Bone('wing', (1.5, 2.0, 2.8), (0, -0.30, 0), kids=[arm])


def seraph_lower():
    def row(prefix, xs, angles, lengths, parent_abs):
        return [Bone('%s%d' % (prefix, i), (x, 0, 0.1 + 0.06 * i), (0, 0, a - parent_abs),
                     planes=[feather('3_%d_gold' % ln, ln, 3, 0.0, 'gold')]) for i, (x, a, ln) in enumerate(zip(xs, angles, lengths))]

    fore = Bone('fore', (5, 0, 0), (0, 0, -0.25), boxes=[Box((0, -0.5, -0.5), (6, 1, 1), 'ivory')],
                kids=row('p', (0.5, 1.8, 3.1, 4.4, 5.7), (1.30, 1.08, 0.86, 0.64, 0.42), (10, 11, 12, 12, 10), 0.20))
    arm = Bone('arm', (0, 0, 0), (0, 0, 0.45), boxes=[Box((0, -1, -0.5), (5, 2, 1), 'ivory')],
               kids=row('s', (1, 2.6, 4.2), (1.80, 1.66, 1.50), (7, 8, 9), 0.45) + [fore])
    return Bone('wing_low', (1.5, 6.5, 2.6), (0, -0.45, 0), kids=[arm])


def demon_head():
    horns = []
    for sx, s in ((1, 'l'), (-1, 'r')):
        horns.append(Bone('horn_' + s, (sx * 2.8, -7.6, -1.5), (0.15, 0, sx * 0.70), boxes=[Box((-1, -3, -1), (2, 3, 2), 'horn')], kids=[
            Bone('mid', (0, -2.8, 0), (-0.45, 0, -sx * 0.45), boxes=[Box((-1, -3, -1), (2, 3, 2), 'horn')], kids=[
                Bone('tip', (0, -2.8, 0), (-0.55, 0, -sx * 0.45), boxes=[Box((-0.5, -3, -0.5), (1, 3, 1), 'claw')])])]))
    return Bone('crown', kids=horns)


def seraph_head():
    ring = [Bone('h%d' % i, (round(math.sin(i * math.pi / 8) * 5.0, 3), 0, round(-math.cos(i * math.pi / 8) * 5.0, 3)),
                 (0, round(-i * math.pi / 8, 4), 0), boxes=[Box((-1.0, -0.5, -0.5), (2, 1, 1), 'gold')]) for i in range(16)]
    for i in range(4):
        ring.append(Bone('r%d' % i, (round(math.sin(i * math.pi / 2) * 6.4, 3), 0, round(-math.cos(i * math.pi / 2) * 6.4, 3)),
                         (0, round(-i * math.pi / 2, 4), 0), boxes=[Box((-0.5, -0.5, -1.0), (1, 1, 2), 'gold')]))
    return Bone('crown', kids=[Bone('halo', (0, -11.5, 0.5), (0.18, 0, 0), kids=ring)])


FORMS = {'demon': [demon_wing(), demon_head()], 'seraph': [seraph_upper(), seraph_lower(), seraph_head()]}


def walk(b):
    yield b
    for k in b.kids:
        yield from walk(k)


# ---------------------------------------------------------------- textura

def footprint(e):
    w, h, d = (int(math.ceil(v)) for v in e.size)
    return (2 * w + 2 * d, h + d) if d else (2 * w, h)


def bake(roots):
    elems = {}
    for r in roots:
        for b in walk(r):
            for e in b.boxes + b.planes:
                elems.setdefault(e.tex, []).append(e)
    im = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
    glow = Image.new('RGBA', (SIZE, SIZE), (0, 0, 0, 0))
    x = y = shelf = 0
    for key, es in sorted(elems.items(), key=lambda kv: -footprint(kv[1][0])[1]):
        fw, fh = footprint(es[0])
        if x + fw > SIZE:
            x, y, shelf = 0, y + shelf + 1, 0
        assert y + fh <= SIZE, 'no entra en la textura'
        for e in es:
            e.uv = (x, y)
        e = es[0]
        if isinstance(e, Plane):
            im.paste(e.image, (x, y))
            im.paste(e.image.transpose(Image.FLIP_LEFT_RIGHT), (x + e.image.width, y))
            glow.paste(e.glow, (x, y))
            glow.paste(e.glow.transpose(Image.FLIP_LEFT_RIGHT), (x + e.image.width, y))
        else:
            paint_box(im, glow, e)
        x += fw + 1
        shelf = max(shelf, fh)
    return im, glow


def box_faces(u, v, w, h, d):
    return {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'west': (u, v + d, d, h),
            'north': (u + d, v + d, w, h), 'east': (u + d + w, v + d, d, h), 'south': (u + 2 * d + w, v + d, w, h)}


def paint_box(im, glow, e):
    w, h, d = e.size
    cols = MATS[e.mat]
    base = {'up': 4, 'down': 0, 'west': 1, 'north': 2, 'east': 1, 'south': 3}
    for name, (fx, fy, fw, fh) in box_faces(e.uv[0], e.uv[1], w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                k = base[name]
                if e.mat in ('bone', 'horn'):
                    k += -1 if (x % 4 == 3) else (1 if x % 4 == 0 and y == 0 else 0)
                elif e.mat == 'claw':
                    k += 1 if x % 2 == 0 else 0
                elif e.mat == 'gold':
                    k += 1 if (x + y) % 3 == 0 else 0
                im.putpixel((fx + x, fy + y), cols[max(0, min(4, k))])
                if e.mat == 'gold':
                    glow.putpixel((fx + x, fy + y), rgb('8a6a24'))
                elif e.mat == 'bone' and name in ('south', 'north') and h >= 2 and y == h // 2 and x % 5 < 2:
                    glow.putpixel((fx + x, fy + y), rgb('c02a14'))


# ---------------------------------------------------------------- animación (igual en FormLayer.java)

def pose(name, form, unfurl, phase, amp):
    """Desplazamientos (x, y, z) sobre el reposo para cada hueso animado."""
    fold = 1.0 - unfurl
    s = math.sin
    if name in ('wing', 'wing_low'):
        low = -0.7 if name == 'wing_low' else 1.0
        return (0, -0.95 * fold - 0.55 * amp * math.cos(phase) * low, amp * s(phase) * low)
    if name == 'arm':
        return (0, 0, -0.30 * fold + 0.25 * amp * s(phase - 0.3))
    if name == 'fore':
        return (0, 0, 1.70 * fold + 0.55 * amp * s(phase - 0.9))
    if name == 'hand':
        return (0, 0, (0.55 if form == 'demon' else 1.25) * fold + 0.45 * amp * s(phase - 1.6))
    if form == 'demon' and name in ('f1', 'f2', 'f3'):
        return (0, 0, {'f1': 0.85, 'f2': 0.20, 'f3': -0.45}[name] * fold + 0.12 * amp * s(phase - 2.0) * int(name[1]))
    return (0, 0, 0)


# ---------------------------------------------------------------- vista previa

def rmat(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    mul = lambda a, b: [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
    return mul(mul([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]], [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]), [[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


def apply(m, v):
    return [m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2], m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
            m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2]]


def cube_quads(origin, size, uv, tf, uvsize=None):
    x0, y0, z0 = origin
    w, h, d = size
    tw, th, td = uvsize or size
    u, v = uv
    faces = [((x0, y0, z0), (w, 0, 0), (0, h, 0), (u + td, v + td, tw, th), 1.0),
             ((x0 + w, y0, z0 + d), (-w, 0, 0), (0, h, 0), (u + 2 * td + tw, v + td, tw, th), 0.85)]
    if d:
        faces += [((x0, y0, z0 + d), (0, 0, -d), (0, h, 0), (u, v + td, td, th), 0.75),
                  ((x0 + w, y0, z0), (0, 0, d), (0, h, 0), (u + td + tw, v + td, td, th), 0.75),
                  ((x0, y0, z0 + d), (w, 0, 0), (0, 0, -d), (u + td, v, tw, td), 1.1),
                  ((x0, y0 + h, z0), (w, 0, 0), (0, 0, d), (u + td + tw, v, tw, td), 0.6)]
    for corner, au, av, (ru, rv, rw, rh), light in faces:
        for i in range(int(math.ceil(rw))):
            for j in range(int(math.ceil(rh))):
                pts = [tf([corner[k] + au[k] * a / rw + av[k] * b / rh for k in range(3)])
                       for a, b in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
                yield pts, (int(ru) + i, int(rv) + j), light


def render(form, tex, glow, skin, unfurl, phase, amp, yaw, scale=4.6, size=(440, 330)):
    polys = []
    R, P = rmat(0, yaw, 0), rmat(0.12, 0, 0)

    def emit(img, gimg, origin, sz, uv, tf):
        for pts, t, light in cube_quads(origin, sz, uv, tf):
            col = img.getpixel(t)
            if col[3] < 10:
                continue
            g = gimg.getpixel(t) if gimg else (0, 0, 0, 0)
            if g[3]:
                col = tuple(min(255, col[i] * light + g[i] * 0.8) for i in range(3))
            else:
                col = tuple(min(255, col[i] * light) for i in range(3))
            w = [apply(P, apply(R, p)) for p in pts]
            polys.append((sum(p[2] for p in w) / 4, [(size[0] / 2 + p[0] * scale, 130 + p[1] * scale) for p in w], tuple(int(c) for c in col)))

    def bone(b, tf, mirror, scale_in):
        d = pose(b.name, form, unfurl, phase, amp)
        m = rmat(b.rot[0] + d[0], b.rot[1] + d[1], b.rot[2] + d[2])
        k = scale_in if b.name.startswith('wing') else 1.0

        def here(v):
            r = apply(m, [v[0] * k, v[1] * k, v[2] * k])
            q = [r[0] + b.pivot[0], r[1] + b.pivot[1], r[2] + b.pivot[2]]
            if b.name.startswith('wing'):
                q[0] *= mirror
            return tf(q)
        for e in b.boxes + b.planes:
            emit(tex, glow, e.origin, e.size, e.uv, here)
        for k2 in b.kids:
            bone(k2, here, mirror, scale_in)

    ident = lambda v: v
    grow = 0.3 + 0.7 * unfurl
    for root in FORMS[form]:
        if root.name.startswith('wing'):
            for mirror in (1, -1):
                bone(root, ident, mirror, grow)
        else:
            bone(root, ident, 1, 1.0)
    # el jugador (skin de referencia)
    for origin, sz, uv, piv in (((-4, -8, -4), (8, 8, 8), (0, 0), (0, 0, 0)), ((-4, 0, -2), (8, 12, 4), (16, 16), (0, 0, 0)),
                                ((-3, -2, -2), (4, 12, 4), (40, 16), (-5, 2, 0)), ((-1, -2, -2), (4, 12, 4), (32, 48), (5, 2, 0)),
                                ((-2, 0, -2), (4, 12, 4), (0, 16), (-1.9, 12, 0)), ((-2, 0, -2), (4, 12, 4), (16, 48), (1.9, 12, 0))):
        emit(skin, None, origin, sz, uv, lambda v, piv=piv: [v[i] + piv[i] for i in range(3)])
    out = Image.new('RGB', size, (34, 38, 52))
    dr = ImageDraw.Draw(out)
    for _, pts, col in sorted(polys, key=lambda t: -t[0]):
        dr.polygon(pts, fill=col)
    return out


# ---------------------------------------------------------------- Java

def fl(v):
    return '%.4fF' % v


def java_bone(b, parent, n, lines):
    var = 'b%d' % n[0]
    n[0] += 1
    cubes = 'CubeListBuilder.create()'
    for e in b.boxes + b.planes:
        cubes += '.texOffs(%d, %d).addBox(%s)' % (e.uv[0], e.uv[1], ', '.join(fl(v) for v in (*e.origin, *e.size)))
    decl = 'PartDefinition %s = ' % var if b.kids else ''
    lines.append('        %s%s.addOrReplaceChild("%s", %s, PartPose.offsetAndRotation(%s));'
                 % (decl, parent, b.name, cubes, ', '.join(fl(v) for v in (*b.pivot, *b.rot))))
    for k in b.kids:
        java_bone(k, var, n, lines)


def write_java():
    out = ['package com.heavenhell.client.model;', '', '// GENERADO por tools/wings.py: editar allí.', '',
           'import net.minecraft.client.model.geom.PartPose;', 'import net.minecraft.client.model.geom.builders.CubeListBuilder;',
           'import net.minecraft.client.model.geom.builders.LayerDefinition;', 'import net.minecraft.client.model.geom.builders.MeshDefinition;',
           'import net.minecraft.client.model.geom.builders.PartDefinition;', '',
           '/** Alas, cuernos y aureola de las dos transformaciones. */', 'public final class WingModels {', '',
           '    private WingModels() {', '    }', '']
    for form, roots in FORMS.items():
        lines, n = [], [0]
        for r in roots:
            java_bone(r, 'root', n, lines)
        out += ['    public static LayerDefinition %s() {' % form, '        MeshDefinition mesh = new MeshDefinition();',
                '        PartDefinition root = mesh.getRoot();'] + lines + ['        return LayerDefinition.create(mesh, %d, %d);' % (SIZE, SIZE), '    }', '']
    out[-1] = '}'
    open(JAVA, 'w').write('\n'.join(out) + '\n')


# ---------------------------------------------------------------- Blockbench

def write_bbmodel(form, tex):
    elements, anim_groups = [], []

    def conv(p):
        return [round(-p[0], 4), round(24 - p[1], 4), round(p[2], 4)]

    def rot(r):
        return [round(-math.degrees(r[0]), 3), round(-math.degrees(r[1]), 3), round(math.degrees(r[2]), 3)]

    def group(b, base, mirror, suffix):
        piv = [base[i] + b.pivot[i] for i in range(3)]
        if mirror < 0 and b.name.startswith('wing'):
            piv[0] = -b.pivot[0]
        gid = str(uuid.uuid4())
        r = (b.rot[0], b.rot[1] * mirror, b.rot[2] * mirror)
        children = []
        for e in b.boxes + b.planes:
            w, h, d = e.size
            x = piv[0] + (e.origin[0] if mirror > 0 else -e.origin[0] - w)
            y, z = piv[1] + e.origin[1], piv[2] + e.origin[2]
            a, c = conv((x, y, z)), conv((x + w, y + h, z + d))
            faces = {}
            rects = box_faces(e.uv[0], e.uv[1], w, h, d)
            for name in ('north', 'south', 'east', 'west', 'up', 'down'):
                src = {'east': 'west', 'west': 'east'}.get(name, name)
                fx, fy, fw, fh = rects[src]
                if isinstance(e, Plane) and name not in ('north', 'south'):
                    faces[name] = {'uv': [0, 0, 0, 0], 'texture': None}
                    continue
                uvr = [fx, fy, fx + fw, fy + fh]
                if mirror < 0:
                    uvr = [uvr[2], uvr[1], uvr[0], uvr[3]]
                faces[name] = {'uv': uvr, 'texture': 0}
            eid = str(uuid.uuid4())
            elements.append({'name': b.name + suffix, 'type': 'cube', 'uuid': eid, 'box_uv': False,
                             'from': [min(a[i], c[i]) for i in range(3)], 'to': [max(a[i], c[i]) for i in range(3)],
                             'origin': conv(piv), 'faces': faces})
            children.append(eid)
        kids_base = piv
        children += [group(k, kids_base, mirror, suffix) for k in b.kids]
        anim_groups.append((gid, b.name, mirror))
        return {'name': b.name + suffix, 'uuid': gid, 'origin': conv(piv), 'rotation': rot(r), 'isOpen': False, 'children': children}

    outliner = []
    for root in FORMS[form]:
        if root.name.startswith('wing'):
            outliner += [group(root, [0, 0, 0], 1, '_l'), group(root, [0, 0, 0], -1, '_r')]
        else:
            outliner.append(group(root, [0, 0, 0], 1, ''))

    def animation(name, length, loop, fn):
        animators = {}
        steps = int(length * 20)
        for gid, bname, mirror in anim_groups:
            frames = []
            for i in range(0, steps + 1, 2):
                t = i / 20
                d = pose(bname, form, *fn(t))
                if d == (0, 0, 0):
                    continue
                deg = [round(math.degrees(d[0]), 2), round(math.degrees(d[1] * mirror), 2), round(math.degrees(d[2] * mirror), 2)]
                frames.append({'channel': 'rotation', 'uuid': str(uuid.uuid4()), 'time': t, 'interpolation': 'linear',
                               'data_points': [{'x': deg[0], 'y': deg[1], 'z': deg[2]}]})
            if frames:
                animators[gid] = {'name': bname, 'type': 'bone', 'keyframes': frames}
        return {'uuid': str(uuid.uuid4()), 'name': name, 'loop': loop, 'length': length, 'snapping': 20, 'animators': animators}

    buf = io.BytesIO()
    tex.save(buf, 'PNG')
    model = {'meta': {'format_version': '4.5', 'model_format': 'free', 'box_uv': False}, 'name': form + '_wings',
             'resolution': {'width': SIZE, 'height': SIZE}, 'elements': elements, 'outliner': outliner,
             'textures': [{'name': form + '.png', 'id': '0', 'uuid': str(uuid.uuid4()), 'mode': 'bitmap',
                           'source': 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()}],
             'animations': [animation('desplegar', 1.0, 'hold', lambda t: (ease(t), 0.0, 0.0)),
                            animation('reposo', 70 / 20, 'loop', lambda t: (1.0, t * 20 * 2 * math.pi / 70, 0.07)),
                            animation('volar', 16 / 20, 'loop', lambda t: (1.0, t * 20 * 2 * math.pi / 16, 0.50))]}
    json.dump(model, open('models/blockbench/%s_wings.bbmodel' % form, 'w'))


def ease(t):
    """Salida con un pequeño rebote."""
    t = max(0.0, min(1.0, t))
    u = t - 1.0
    return 1.0 + 2.4 * u * u * u + 1.4 * u * u


if __name__ == '__main__':
    skin = Image.open('src/main/resources/assets/heavenhell/textures/entity/visitor/vespera.png').convert('RGBA')
    baked = {}
    for form in FORMS:
        tex, glow = bake(FORMS[form])
        tex.save(TEX + form + '.png')
        glow.save(TEX + form + '_glow.png')
        baked[form] = (tex, glow)
        write_bbmodel(form, tex)
    write_java()
    frames = []
    for i in range(36):
        if i < 14:
            u, ph, amp = ease(i / 13), 0.0, 0.0
        else:
            u, ph, amp = 1.0, (i - 14) / 11 * 2 * math.pi, 0.45
        row = Image.new('RGB', (880, 330))
        for k, form in enumerate(FORMS):
            tex, glow = baked[form]
            row.paste(render(form, tex, glow, skin, u, ph, amp, math.pi - 0.25), (440 * k, 0))
        frames.append(row)
    frames[0].save(SCR + 'alas.gif', save_all=True, append_images=frames[1:], duration=[70] * 35 + [70], loop=0)
    still = Image.new('RGB', (880, 660))
    for k, form in enumerate(FORMS):
        tex, glow = baked[form]
        still.paste(render(form, tex, glow, skin, 1.0, 0.0, 0.0, math.pi), (440 * k, 0))
        still.paste(render(form, tex, glow, skin, 1.0, 0.0, 0.0, 0.6), (440 * k, 330))
    still.save(SCR + 'alas.png')
    print('ok')
