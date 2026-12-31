"""Dibuja las poses de tools/anim/poses.py sin abrir el juego, con las mismas rotaciones que usa Player Animator.

    python3 tools/anim/preview.py salida_dir [NOMBRE ...]

Cada hoja: arriba vista de tres cuartos, abajo de costado. El número es el tick.
"""
import sys
from math import sin, cos, radians, exp
from PIL import Image, ImageDraw
import poses


def rx(a):
    c, s = cos(a), sin(a)
    return [[1, 0, 0], [0, c, -s], [0, s, c]]


def ry(a):
    c, s = cos(a), sin(a)
    return [[c, 0, s], [0, 1, 0], [-s, 0, c]]


def rz(a):
    c, s = cos(a), sin(a)
    return [[c, -s, 0], [s, c, 0], [0, 0, 1]]


def mm(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def mv(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def zyx(pitch, yaw, roll):
    return mm(rz(radians(roll)), mm(ry(radians(yaw)), rx(radians(pitch))))


def ease(name, t):
    if name == 'SOFT':
        return 0.5 - cos(t * 3.14159265) / 2
    if name == 'RISE':
        return 1 - (1 - t) ** 3
    if name == 'SNAP':
        return 1 if t >= 1 else 1 - 2 ** (-10 * t)
    if name == 'WIND':
        return t ** 3
    return t


def sample(keys, t):
    """Pose en el tick t. La curva de un tramo es la de la clave de llegada."""
    if t <= keys[0][0]:
        return keys[0][2]
    for (t0, _, a), (t1, e, b) in zip(keys, keys[1:]):
        if t <= t1:
            f = ease(e, (t - t0) / (t1 - t0))
            return {p: tuple(x + (y - x) * f for x, y in zip(a[p], b[p])) for p in a}
    return keys[-1][2]


# caja del modelo: (pivote, min, tamaño, color)
PARTS = {
    'head': ((0, 0, 0), (-4, -8, -4), (8, 8, 8), (214, 170, 130)),
    'torso': ((0, 0, 0), (-4, 0, -2), (8, 12, 4), (70, 60, 100)),
    'ra': ((-5, 2, 0), (-3, -2, -2), (4, 12, 4), (200, 90, 80)),
    'la': ((5, 2, 0), (-1, -2, -2), (4, 12, 4), (90, 140, 200)),
    'rl': ((-1.9, 12, 0.1), (-2, 0, -2), (4, 12, 4), (60, 60, 70)),
    'll': ((1.9, 12, 0.1), (-2, 0, -2), (4, 12, 4), (90, 90, 105)),
}
FACES = [((0, 1, 3, 2), 0.7), ((4, 6, 7, 5), 0.7), ((0, 4, 5, 1), 1.15), ((2, 3, 7, 6), 0.55), ((0, 2, 6, 4), 1.0),
         ((1, 5, 7, 3), 0.85)]


def corners(lo, size):
    return [(lo[0] + size[0] * i, lo[1] + size[1] * j, lo[2] + size[2] * k) for i in (0, 1) for j in (0, 1) for k in (0, 1)]


def build(pose):
    """Lista de (vértices en el mundo, color): x = derecha del jugador, y = arriba, z = atrás."""
    boxes = []
    body = pose['body']
    spin = mm(rz(radians(body[2])), mm(ry(radians(body[1])), rx(radians(body[0]))))
    height = pose['h'][0]

    def world(model):
        # del modelo (y hacia abajo, +x izquierda) al cuerpo, y luego el giro del cuerpo a 0.7 de altura
        p = [-model[0] * 0.9375 / 16, (24 - model[1]) * 0.9375 / 16, model[2] * 0.9375 / 16]
        p = mv(spin, [p[0], p[1] - 0.7, p[2]])
        return [p[0], p[1] + 0.7 + height, p[2]]

    for name, (pivot, lo, size, color) in PARTS.items():
        rot = zyx(*pose[name])
        pts = [world([a + b for a, b in zip(pivot, mv(rot, c))]) for c in corners(lo, size)]
        boxes.append((pts, color))
        if name == 'head':      # una marca en la cara para saber hacia dónde mira
            face = [world(mv(rot, c)) for c in corners((-3, -5, -4.4), (6, 2, 0.4))]
            boxes.append((face, (30, 20, 20)))
    # la espada: en el puño derecho, hacia adelante, girada por la pose del objeto
    arm = zyx(*pose['ra'])
    ip, iy, ir = pose['item']
    item = mm(rz(radians(ir)), mm(ry(radians(iy)), rx(radians(ip))))
    base = mm(rx(radians(-90)), ry(radians(180)))       # ejes del objeto dentro del brazo
    hand = [-1, 9, 0]

    def sword(c):
        v = mv(base, mv(item, c))
        v = mv(arm, [hand[k] + v[k] for k in range(3)])
        return world([v[0] - 5, v[1] + 2, v[2]])

    boxes.append(([sword(c) for c in corners((-0.5, -3, -0.5), (1, 6, 1))], (110, 70, 40)))
    boxes.append(([sword(c) for c in corners((-0.6, 3, -2.5), (1.2, 1.2, 5))], (150, 40, 60)))
    boxes.append(([sword(c) for c in corners((-0.4, 4, -1.2), (0.8, 17, 2.4))], (235, 60, 110)))
    return boxes


def draw(boxes, view_yaw, view_pitch, size):
    img = Image.new('RGB', (size, size), (150, 185, 225))
    d = ImageDraw.Draw(img)
    view = mm(rx(radians(view_pitch)), ry(radians(view_yaw)))
    scale = size / 3.7

    def project(p):
        v = mv(view, [p[0], p[1] - 1.0, p[2]])
        return (size / 2 + v[0] * scale, size * 0.54 - v[1] * scale), v[2]

    ground = [project((x, 0, z))[0] for x, z in ((-1.3, -1.3), (1.3, -1.3), (1.3, 1.3), (-1.3, 1.3))]
    d.polygon(ground, fill=(95, 125, 60))
    d.line([project((0, 0.01, 0))[0], project((0, 0.01, -1.3))[0]], fill=(230, 230, 230))   # el frente
    faces = []
    for pts, color in boxes:
        projected = [project(p) for p in pts]
        for idx, shade in FACES:
            depth = sum(projected[i][1] for i in idx) / 4
            faces.append((depth, [projected[i][0] for i in idx], tuple(min(255, int(c * shade)) for c in color)))
    for _, poly, color in sorted(faces, key=lambda f: f[0]):
        d.polygon(poly, fill=color, outline=tuple(c // 2 for c in color))
    return img


def sheet(name, keys, out, columns=9, size=230):
    end = keys[-1][0]
    times = sorted({round(end * i / (columns - 1) * 2) / 2 for i in range(columns)})
    canvas = Image.new('RGB', (size * len(times), size * 2))
    for i, t in enumerate(times):
        boxes = build(sample(keys, t))
        # de frente y un poco a la derecha del jugador (la cámara mira hacia +z), y de costado
        canvas.paste(draw(boxes, 35, 14, size), (i * size, 0))
        canvas.paste(draw(boxes, 90, 6, size), (i * size, size))
        ImageDraw.Draw(canvas).text((i * size + 4, 4), '%s t=%g' % (name if i == 0 else '', t), fill=(0, 0, 0))
    canvas.save('%s/%s.png' % (out, name))


if __name__ == '__main__':
    out = sys.argv[1]
    for n in sys.argv[2:] or poses.ANIMS:
        sheet(n, poses.ANIMS[n], out)
