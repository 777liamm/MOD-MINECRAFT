"""itemkit: armas con modelo 3D (elements de JSON) y textura propia, hechas con los mismos materiales que mobkit.

Se diseña el arma vertical, con el puño abajo: x lateral (centrado), y hacia arriba, z de grosor (centrado). Una unidad
de diseño = media unidad de modelo = un texel del atlas (el doble de densidad que un sprite de 16x16). Al exportar,
todos los elementos giran -45 grados alrededor del puño, así se sostienen exactamente como una espada de vanilla
(que usa un sprite en diagonal) con los mismos 'display' de item/handheld.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mobkit import Mat, Part, pack, paint, face_rects, Bone, turnaround  # noqa: E402

PIVOT = (2.5, 2.5)

DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


class Weapon:
    def __init__(self, name, atlas=(64, 64)):
        self.name = name
        self.atlas = atlas
        self.part = Part('w')

    def box(self, x0, y0, z0, w, h, d, mat, share=None, deco=None):
        """Caja en unidades de diseño: esquina (x0,y0,z0) abajo-izquierda-atrás, tamaño (w,h,d)."""
        self.part.cube((x0, y0, z0), (w, h, d), mat, share=share, deco=deco)
        return self

    def sym(self, x0, y0, z0, w, h, d, mat, share=None, deco=None):
        """Caja y su espejo respecto del eje del arma (x0 es el borde interior del lado +x)."""
        self.box(x0, y0, z0, w, h, d, mat, share=share, deco=deco)
        self.box(-x0 - w, y0, z0, w, h, d, mat, share=share, deco=deco)
        return self

    def build(self, write_dir_tex, write_dir_model, preview_dir=None):
        order, used = pack([self.part], self.atlas)
        tex, _ = paint(order, self.atlas, 'a')
        tex.save(os.path.join(write_dir_tex, self.name + '.png'))
        W, H = self.atlas
        px, py = PIVOT
        els = []
        for c in self.part.cubes:
            x0, y0, z0 = c.origin
            w, h, d = c.size
            fr = [px + x0 / 2.0, py + y0 / 2.0, 8 + z0 / 2.0]
            to = [fr[0] + w / 2.0, fr[1] + h / 2.0, fr[2] + d / 2.0]
            rects = face_rects(c.slot['u'], c.slot['v'], c.size)
            faces = {}
            for f in ('north', 'south', 'east', 'west', 'up', 'down'):
                rx, ry, rw, rh = rects[f]
                faces[f] = {"uv": [round(rx * 16.0 / W, 4), round(ry * 16.0 / H, 4),
                                   round((rx + rw) * 16.0 / W, 4), round((ry + rh) * 16.0 / H, 4)], "texture": "#0"}
            els.append({"from": [round(v, 4) for v in fr], "to": [round(v, 4) for v in to],
                        "rotation": {"angle": -45, "axis": "z", "origin": [px, py, 8]},
                        "faces": faces})
        model = {"gui_light": "front", "textures": {"0": "heavenhell:item/" + self.name, "particle": "heavenhell:item/" + self.name},
                 "elements": els, "display": DISPLAY}
        json.dump(model, open(os.path.join(write_dir_model, self.name + '.json'), 'w'), indent=1)
        if preview_dir:
            os.makedirs(preview_dir, exist_ok=True)
            root = Bone('root')
            b = Bone('w', (0, 0, 0), (0, 0, 0), root)
            for c in self.part.cubes:
                x0, y0, z0 = c.origin
                w, h, d = c.size
                b.box(c.slot['u'], c.slot['v'], (x0, -(y0 + h), z0), (w, h, d), False, 0)
            tp = os.path.join(preview_dir, self.name + '_atlas.png')
            tex.save(tp)
            turnaround(root, tp, os.path.join(preview_dir, 'prev_%s.png' % self.name), angles=(0.0, 0.8, 1.57),
                       focus=(0, -20, 0), dist=70.0, size=(300, 460), scale=9.0)
        return used
