"""Pixel art de armas en 32x32, en diagonal como las espadas de vanilla, y su modelo 3D.

Coordenadas del arma: a = avance por la diagonal (0 = esquina del puño, 62 = punta), c = a traves
(negativo = lado iluminado, arriba a la izquierda). a y c tienen siempre la misma paridad.
Cada pixel tiene un grosor; el modelo levanta esos pixeles en 3D (guarda y gemas sobresalen, el filo queda fino).
"""
import json
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = ROOT + '/src/main/resources/assets/heavenhell/'
N = 32


def hx(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


class Sprite:
    def __init__(self, n=N):
        self.n = n
        self.col = {}
        self.depth = {}

    def put(self, x, y, color, depth=None):
        if 0 <= x < self.n and 0 <= y < self.n:
            self.col[(x, y)] = color
            if depth is not None or (x, y) not in self.depth:
                self.depth[(x, y)] = depth or 1.0

    def at(self, a, c, color, depth=None):
        if (a + c) % 2:
            a += 1
        x = (a + c) // 2
        y = self.n - 1 - (a - c) // 2
        self.put(x, y, color, depth)

    def pixels(self):
        for y in range(self.n):
            for x in range(self.n):
                yield x, y, x + (self.n - 1 - y), x - (self.n - 1 - y)

    def band(self, a0, a1, paint, depth):
        """paint(a, c) -> color o None."""
        for x, y, a, c in self.pixels():
            if a0 <= a <= a1:
                col = paint(a, c)
                if col is not None:
                    self.put(x, y, col, depth)

    def shape(self, pts, ramp, depth, flat=None):
        """Poligono en (a, c) con bisel: borde de arriba/izquierda claro, de abajo/derecha oscuro."""
        inside = set()
        for x, y, a, c in self.pixels():
            hit = False
            j = len(pts) - 1
            for i in range(len(pts)):
                (ai, ci), (aj, cj) = pts[i], pts[j]
                qa, qc = a + 0.01, c + 0.013
                if (ci > qc) != (cj > qc) and qa < (aj - ai) * (qc - ci) / (cj - ci) + ai:
                    hit = not hit
                j = i
            if hit:
                inside.add((x, y))
        for x, y in inside:
            top = (x - 1, y) not in inside or (x, y - 1) not in inside
            bot = (x + 1, y) not in inside or (x, y + 1) not in inside
            if flat is not None:
                col = flat
            elif top and not bot:
                col = ramp[3]
            elif bot and not top:
                col = ramp[1]
            else:
                col = ramp[2]
            self.put(x, y, col, depth)

    def outline(self, color=(22, 14, 20)):
        add = {}
        for x, y, _, _ in self.pixels():
            if (x, y) in self.col:
                continue
            near = [(x + dx, y + dy) for dx, dy in ((1, 0), (0, 1), (-1, 0), (0, -1)) if (x + dx, y + dy) in self.col]
            if near:
                base = self.col[near[0]]
                add[(x, y)] = (tuple(int(k * 0.22 + o * 0.6) for k, o in zip(base, color)), min(self.depth[p] for p in near))
        for p, (col, depth) in add.items():
            self.col[p] = col
            self.depth[p] = depth

    def image(self):
        img = Image.new('RGBA', (self.n, self.n), (0, 0, 0, 0))
        for (x, y), col in self.col.items():
            img.putpixel((x, y), col + (255,))
        return img

    # ------------------------------------------------------------ modelo 3D
    def elements(self):
        unit = 16.0 / self.n
        left = dict(self.depth)
        boxes = []
        while left:
            x, y = min(left, key=lambda p: (p[1], p[0]))
            d = left[(x, y)]
            w = 1
            while left.get((x + w, y)) == d:
                w += 1
            h = 1
            while all(left.get((x + i, y + h)) == d for i in range(w)):
                h += 1
            for i in range(w):
                for j in range(h):
                    del left[(x + i, y + j)]
            boxes.append((x, y, w, h, d))
        els = []
        for x, y, w, h, d in boxes:
            t = d * unit
            uv = lambda x0, y0, x1, y1: {"uv": [x0 * unit, y0 * unit, x1 * unit, y1 * unit], "texture": "#0"}
            faces = {"south": uv(x, y, x + w, y + h), "north": uv(x + w, y, x, y + h)}

            def open_side(cells):
                return any(self.depth.get(p, 0) < d for p in cells)
            if open_side([(x - 1, y + j) for j in range(h)]):
                faces["west"] = uv(x, y, x + 1, y + h)
            if open_side([(x + w, y + j) for j in range(h)]):
                faces["east"] = uv(x + w - 1, y, x + w, y + h)
            if open_side([(x + i, y - 1) for i in range(w)]):
                faces["up"] = uv(x, y, x + w, y + 1)
            if open_side([(x + i, y + h) for i in range(w)]):
                faces["down"] = uv(x, y + h - 1, x + w, y + h)
            els.append({"from": [x * unit, 16 - (y + h) * unit, 8 - t / 2], "to": [(x + w) * unit, 16 - y * unit, 8 + t / 2],
                        "faces": faces})
        return els


def rot_matrix(rx, ry, rz):
    a, b, c = np.radians([rx, ry, rz])
    X = np.array([[1, 0, 0], [0, np.cos(a), -np.sin(a)], [0, np.sin(a), np.cos(a)]])
    Y = np.array([[np.cos(b), 0, np.sin(b)], [0, 1, 0], [-np.sin(b), 0, np.cos(b)]])
    Z = np.array([[np.cos(c), -np.sin(c), 0], [np.sin(c), np.cos(c), 0], [0, 0, 1]])
    return X @ Y @ Z


def held_display(grip, third, first, angle=55):
    """Como item/handheld pero mas grande: se corrige la traslacion para que el puño siga en la mano."""
    # angle: inclinacion en tercera persona (55 = como una espada; los baculos van parados).
    base = {"third": ([0, -90, angle], [0, 4.0, 0.5], 0.85), "first": ([0, -90, 25], [1.13, 3.2, 1.13], 0.68)}
    vanilla = np.array([3.0 - 8, 3.0 - 8, 0.0])
    mine = np.array([grip[0] / 2.0 - 8, (32 - grip[1]) / 2.0 - 8, 0.0])
    out = {}
    for key, name, scale in (('third', 'thirdperson', third), ('first', 'firstperson', first)):
        rot, tr, s0 = base[key]
        t = np.array(tr) + rot_matrix(*rot) @ (vanilla * s0 - mine * scale)
        t = [round(float(v), 3) for v in t]
        out[name + '_righthand'] = {"rotation": rot, "translation": t, "scale": [scale] * 3}
        out[name + '_lefthand'] = {"rotation": [0, 90, -rot[2]], "translation": t, "scale": [scale] * 3}
    out["ground"] = {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]}
    out["fixed"] = {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}
    out["head"] = {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]}
    return out


def save_weapon(name, sprite, grip, third, first, angle=55):
    sprite.image().save(ASSETS + 'textures/item/%s.png' % name)
    model = {"gui_light": "front", "textures": {"0": "heavenhell:item/" + name, "particle": "heavenhell:item/" + name},
             "elements": sprite.elements(), "display": held_display(grip, third, first, angle)}
    json.dump(model, open(ASSETS + 'models/item/%s.json' % name, 'w'), separators=(',', ':'))


def preview(images, path, cols=5, zoom=9):
    size = 32 * zoom
    rows = (len(images) + cols - 1) // cols
    sheet = Image.new('RGBA', (cols * (size + 16), rows * (size + 16)), (139, 139, 139, 255))
    for i, img in enumerate(images):
        big = img.resize((size, size), Image.NEAREST)
        sheet.alpha_composite(big, ((i % cols) * (size + 16) + 8, (i // cols) * (size + 16) + 8))
    sheet.save(path)
