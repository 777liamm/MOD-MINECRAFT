"""Vista en tercera persona: aplica las mismas transformaciones que el juego (brazo -> display del item)."""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pixelkit import rot_matrix, held_display  # noqa: E402
import armas  # noqa: E402

FACES = [((0, 0, 1), [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]), ((0, 0, -1), [(0, 0, 0), (0, 1, 0), (1, 1, 0), (1, 0, 0)]),
         ((1, 0, 0), [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)]), ((-1, 0, 0), [(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)]),
         ((0, 1, 0), [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)]), ((0, -1, 0), [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)])]


def box(lo, hi, color, fn):
    out = []
    lo, hi = np.array(lo, float), np.array(hi, float)
    for _, corners in FACES:
        out.append(([fn(lo + (hi - lo) * np.array(c)) for c in corners], color))
    return out


def scene(sprite, grip, third, yaw, angle=55, size=(330, 360)):
    disp = held_display(grip, third, 0.8, angle)['thirdperson_righthand']
    R, T, S = rot_matrix(*disp['rotation']), np.array(disp['translation']) / 16, disp['scale'][0]
    arm = rot_matrix(-18, 0, 0)
    pivot = np.array([-5.0, 2.0, 0.0]) / 16
    world = lambda q: np.array([-q[0], -q[1] + 1.501, q[2]])

    def item(p):
        q = T + R @ ((p / 16 - 0.5) * S)
        q = q + np.array([1 / 16, 0.125, -0.625])
        q = rot_matrix(-90, 0, 0) @ (rot_matrix(0, 180, 0) @ q)
        return world(arm @ q + pivot)

    body = lambda p: world(p / 16)
    polys = []
    for lo, hi, col in (((-4, -8, -4), (4, 0, 4), (196, 150, 120)), ((-4, 0, -2), (4, 12, 2), (70, 110, 140)),
                        ((4, 0, -2), (8, 12, 2), (196, 150, 120)), ((-3.9, 12, -2), (0, 24, 2), (60, 60, 110)),
                        ((0, 12, -2), (3.9, 24, 2), (60, 60, 110))):
        polys += box(lo, hi, col, body)
    polys += box((-3, -2, -2), (1, 10, 2), (170, 128, 100), lambda p: world(arm @ (p / 16) + pivot))
    for (x, y), color in sprite.col.items():
        d = sprite.depth[(x, y)]
        polys += box((x / 2, 16 - (y + 1) / 2, 8 - d / 4), ((x + 1) / 2, 16 - y / 2, 8 + d / 4), color, item)
    view = rot_matrix(12, 0, 0) @ rot_matrix(0, yaw, 0)
    img = Image.new('RGB', size, (96, 104, 120))
    draw = ImageDraw.Draw(img)
    order = []
    for pts, col in polys:
        v = [view @ (p - np.array([0, 1.0, 0])) for p in pts]
        n = np.cross(v[1] - v[0], v[2] - v[0])
        n = n / (np.linalg.norm(n) or 1)
        light = 0.65 + 0.35 * abs(float(n @ np.array([0.3, 0.7, 0.65])))
        xy = [(size[0] / 2 + p[0] * 105, size[1] / 2 - p[1] * 105) for p in v]
        order.append((sum(p[2] for p in v) / 4, xy, tuple(int(c * light) for c in col)))
    for _, xy, col in sorted(order, key=lambda o: o[0]):
        draw.polygon(xy, fill=col)
    return img


if __name__ == '__main__':
    tiles = []
    for name, build, grip, third, first, *angle in armas.ALL:
        sprite = build()
        tiles.append(scene(sprite, grip, third, 120, *angle))
    sheet = Image.new('RGB', (330 * 5, 360 * 2), (96, 104, 120))
    for i, t in enumerate(tiles):
        sheet.paste(t, ((i % 5) * 330, (i // 5) * 360))
    sheet.save(sys.argv[1])
