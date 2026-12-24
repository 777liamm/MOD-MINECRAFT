"""Armas dibujadas a mano en 16x16 y 32x32: textura, modelo 3D y hojas de comparacion.
Uso: python3 tools/items/dibujadas.py <carpeta> [--write]"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pixelkit import ASSETS, ROOT, Sprite, hx, held_display, rot_matrix  # noqa: E402
from dibujos16 import ARMAS16  # noqa: E402
from dibujos32 import ARMAS32  # noqa: E402

# Puño (en coordenadas de 32), escala en tercera y primera persona, inclinacion.
MANO = {'dark_sword': ((7, 24), 1.3, 0.8, 55), 'divine_sword': ((7, 24), 1.3, 0.8, 55), 'battle_axe': ((7, 24), 1.4, 0.82, 55),
        'scythe': ((9, 22), 1.55, 0.85, 5), 'blood_lance': ((8, 23), 1.6, 0.85, 55), 'shadow_dagger': ((8, 23), 0.95, 0.72, 55),
        'dark_staff': ((10, 21), 1.4, 0.8, -25), 'divine_staff': ((10, 21), 1.4, 0.8, -25), 'saint_staff': ((10, 21), 1.4, 0.8, -25)}


def sprite(name, table):
    palette, rows = table[name]
    s = Sprite(len(rows))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                color, depth = palette[c]
                s.put(x, y, hx(color), depth * len(rows) / 32 if depth > 1 and len(rows) == 16 else depth)
    return s


def held(s, name, yaw=110, size=(330, 300)):
    """El arma en la mano, con las mismas transformaciones que usa el juego."""
    grip, third, first, angle = MANO[name]
    disp = held_display(grip, third, first, angle)['thirdperson_righthand']
    R, T, S = rot_matrix(*disp['rotation']), np.array(disp['translation']) / 16, disp['scale'][0]
    arm, pivot = rot_matrix(-18, 0, 0), np.array([-5.0, 2.0, 0.0]) / 16
    world = lambda q: np.array([-q[0], -q[1] + 1.501, q[2]])

    def item(p):
        q = T + R @ ((p / 16 - 0.5) * S) + np.array([1 / 16, 0.125, -0.625])
        return world(arm @ (rot_matrix(-90, 0, 0) @ (rot_matrix(0, 180, 0) @ q)) + pivot)

    body = lambda p: world(p / 16)
    polys = []

    def box(lo, hi, color, fn):
        lo, hi = np.array(lo, float), np.array(hi, float)
        for face in ([(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)], [(0, 0, 0), (0, 1, 0), (1, 1, 0), (1, 0, 0)],
                     [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)], [(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)],
                     [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)], [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)]):
            polys.append(([fn(lo + (hi - lo) * np.array(c)) for c in face], color))

    for lo, hi, col in (((-4, -8, -4), (4, 0, 4), (196, 150, 120)), ((-4, 0, -2), (4, 12, 2), (70, 110, 140)),
                        ((4, 0, -2), (8, 12, 2), (196, 150, 120)), ((-3.9, 12, -2), (0, 24, 2), (60, 60, 110)),
                        ((0, 12, -2), (3.9, 24, 2), (60, 60, 110))):
        box(lo, hi, col, body)
    box((-3, -2, -2), (1, 10, 2), (170, 128, 100), lambda p: world(arm @ (p / 16) + pivot))
    u = 16 / s.n
    for (x, y), color in s.col.items():
        d = s.depth[(x, y)] * u
        box((x * u, 16 - (y + 1) * u, 8 - d / 2), ((x + 1) * u, 16 - y * u, 8 + d / 2), color, item)
    view = rot_matrix(12, 0, 0) @ rot_matrix(0, yaw, 0)
    order = []
    for pts, col in polys:
        v = [view @ (p - np.array([0, 1.0, 0])) for p in pts]
        n = np.cross(v[1] - v[0], v[2] - v[0])
        n = n / (np.linalg.norm(n) or 1)
        light = 0.65 + 0.35 * abs(float(n @ np.array([0.3, 0.7, 0.65])))
        order.append((sum(p[2] for p in v) / 4, [(size[0] * 0.66 + p[0] * 95, size[1] / 2 - p[1] * 95) for p in v],
                      tuple(int(c * light) for c in col)))
    img = Image.new('RGB', size, (96, 104, 120))
    draw = ImageDraw.Draw(img)
    for _, xy, col in sorted(order, key=lambda o: o[0]):
        draw.polygon(xy, fill=col)
    return img


def comparacion(names, path, in_hand):
    """Una fila por arma: icono 16, icono 32 y (si se pide) los dos en la mano."""
    cell = 224
    width = 150 + cell * 2 + (330 * 2 if in_hand else 0)
    row = 300 if in_hand else cell
    sheet = Image.new('RGB', (width, row * len(names) + 34), (139, 139, 139))
    d = ImageDraw.Draw(sheet)
    d.text((150 + 90, 10), '16 x 16', fill=(0, 0, 0))
    d.text((150 + cell + 90, 10), '32 x 32', fill=(0, 0, 0))
    for i, name in enumerate(names):
        y = 34 + i * row
        d.text((10, y + row // 2), name, fill=(0, 0, 0))
        for k, table in enumerate((ARMAS16, ARMAS32)):
            s = sprite(name, table)
            big = s.image().resize((s.n * (208 // s.n),) * 2, Image.NEAREST)
            sheet.paste(big, (150 + k * cell + 8, y + (row - big.height) // 2), big)
            if in_hand:
                sheet.paste(held(s, name), (150 + cell * 2 + k * 330, y))
    sheet.save(path)


def guardar(name, s, assets):
    grip, third, first, angle = MANO[name]
    s.image().save(assets + 'textures/item/%s.png' % name)
    model = {"gui_light": "front", "textures": {"0": "heavenhell:item/" + name, "particle": "heavenhell:item/" + name},
             "elements": s.elements(), "display": held_display(grip, third, first, angle)}
    json.dump(model, open(assets + 'models/item/%s.json' % name, 'w'), separators=(',', ':'))


def escribir():
    """32x32 va como textura del mod; 16x16 como paquete de recursos incluido, para comparar en el juego."""
    pack = ROOT + '/src/main/resources/resourcepacks/armas16/'
    assets16 = pack + 'assets/heavenhell/'
    for sub in ('textures/item', 'models/item'):
        os.makedirs(assets16 + sub, exist_ok=True)
    json.dump({"pack": {"pack_format": 15, "description": "Armas de Heaven & Hell en 16x16"}},
              open(pack + 'pack.mcmeta', 'w'))
    for name in ARMAS32:
        guardar(name, sprite(name, ARMAS32), ASSETS)
        guardar(name, sprite(name, ARMAS16), assets16)


if __name__ == '__main__':
    out = sys.argv[1]
    names = list(ARMAS16)
    comparacion(names[:5], os.path.join(out, 'comparacion 1.png'), False)
    comparacion(names[5:], os.path.join(out, 'comparacion 2.png'), False)
    comparacion(['dark_sword', 'battle_axe', 'scythe', 'dark_staff'], os.path.join(out, 'en la mano.png'), True)
    if '--write' in sys.argv:
        escribir()
