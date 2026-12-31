"""geckokit: una fuente por criatura -> geo.json, animaciones, textura, brillo y vista previa (GIF) de GeckoLib.

Todo se escribe en el espacio en que se ve en el juego: unidades de pixel, y hacia arriba, el frente mira a -Z
y la derecha de la criatura es +X. La exportacion deshace las conversiones de GeckoLib (BakedModelFactory y
BakedAnimationsAdapter), que invierten X en pivotes y cubos, e invierten los giros en X e Y.
Giro +X en un miembro que cuelga = hacia adelante.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mobkit import Mat, paint_face  # noqa: E402,F401

ASSETS = 'src/main/resources/assets/heavenhell/'


class Bone:
    def __init__(self, name, parent=None, pivot=(0, 0, 0), rot=(0, 0, 0)):
        self.name, self.parent, self.pivot, self.rot = name, parent, pivot, rot
        self.cubes = []

    def cube(self, origin, size, mat, inflate=0.0, deco=None):
        self.cubes.append(dict(origin=origin, size=size, mat=mat, inflate=inflate, deco=deco))
        return self


class Model:
    def __init__(self, name, width=128):
        self.name, self.width, self.height = name, width, 0
        self.bones = []
        self.anims = {}

    def bone(self, name, parent=None, pivot=(0, 0, 0), rot=(0, 0, 0)):
        b = Bone(name, parent, pivot, rot)
        self.bones.append(b)
        return b

    def anim(self, name, length, loop, **bones):
        """bones: nombre = {'rot': [(t, (x,y,z)[, easing])...], 'pos': [...]}"""
        self.anims[name] = dict(length=length, loop=loop, bones=bones)

    # ------------------------------------------------------------ caras pisadas
    def separate(self, step=0.07):
        """Dos caras en el mismo plano titilan en el juego. A los cubos que se pisan se les da
        un grosor apenas distinto, y a los planos sin grosor uno mínimo."""
        by_name = {b.name: b for b in self.bones}

        def turned(b):
            chain = []
            while b:
                if any(b.rot):
                    chain.append(b.name)
                b = by_name.get(b.parent)
            return tuple(chain)

        faces, cubes = {}, []
        for b in self.bones:
            for c in b.cubes:
                o, s, inf = c['origin'], c['size'], c['inflate']
                lo = [o[k] - inf for k in range(3)]
                hi = [o[k] + s[k] + inf for k in range(3)]
                for axis in range(3):
                    u, v = [k for k in range(3) if k != axis]
                    for side, at in (('-', lo[axis]), ('+', hi[axis])):
                        key = (turned(b), axis, side, round(at, 3))
                        faces.setdefault(key, []).append((len(cubes), lo[u], hi[u], lo[v], hi[v]))
                cubes.append(c)
        clash = [set() for _ in cubes]
        for group in faces.values():
            for i, a in enumerate(group):
                for b in group[i + 1:]:
                    if a[0] != b[0] and min(a[2], b[2]) - max(a[1], b[1]) > 0.01 and min(a[4], b[4]) - max(a[3], b[3]) > 0.01:
                        clash[a[0]].add(b[0])
                        clash[b[0]].add(a[0])
        level = {}
        for i in sorted(range(len(cubes)), key=lambda i: -len(clash[i])):
            used = {level[j] for j in clash[i] if j in level}
            level[i] = next(n for n in range(len(cubes)) if n not in used)
        for i, c in enumerate(cubes):
            flat = 0 in c['size']
            c['inflate'] += level[i] * step + (step if flat else 0.0)

    # ------------------------------------------------------------ textura
    def pack(self):
        items = []
        for b in self.bones:
            for c in b.cubes:
                w, h, d = c['size']
                items.append((d + h, 2 * (w + d), c))
        items.sort(key=lambda i: (-i[0], -i[1]))
        x = y = row = 0
        for height, width, c in items:
            assert width <= self.width, (self.name, c['size'])
            if x + width > self.width:
                x, y, row = 0, y + row, 0
            c['uv'] = (x, y)
            x += width
            row = max(row, height)
        need = y + row
        self.height = 32
        while self.height < need:
            self.height *= 2

    def paint(self, mats_glow):
        img = Image.new('RGBA', (self.width, self.height), (0, 0, 0, 0))
        glow = Image.new('RGBA', (self.width, self.height), (0, 0, 0, 0))
        for b in self.bones:
            for c in b.cubes:
                w, h, d = c['size']
                u, v = c['uv']
                rects = {'east': (u, v + d, d, h), 'north': (u + d, v + d, w, h), 'west': (u + d + w, v + d, d, h),
                         'south': (u + 2 * d + w, v + d, w, h), 'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d)}
                for face, r in rects.items():
                    if r[2] <= 0 or r[3] <= 0:
                        continue
                    paint_face(img, r, face, c['mat'])
                    if c['deco']:
                        c['deco'](img, glow, r, face)
                    if c['mat'] in mats_glow:
                        for px in range(r[0], r[0] + r[2]):
                            for py in range(r[1], r[1] + r[3]):
                                glow.putpixel((px, py), img.getpixel((px, py)))
        return img, glow

    # ------------------------------------------------------------ exportar
    def export(self, glow_mats=()):
        self.pack()
        img, glow = self.paint(glow_mats)
        tex = ASSETS + 'textures/entity/geo/'
        os.makedirs(tex, exist_ok=True)
        os.makedirs(ASSETS + 'geo', exist_ok=True)
        os.makedirs(ASSETS + 'animations', exist_ok=True)
        img.save(tex + self.name + '.png')
        # GeckoLib cierra el juego si la mascara esta vacia: si nada brilla, se marca un pixel que ninguna cara usa.
        if glow.getbbox() is None:
            glow.putpixel((glow.width - 1, glow.height - 1), (0, 0, 0, 255))
        glow.save(tex + self.name + '_glowmask.png')

        r = lambda v: round(float(v), 3) + 0.0
        bones = []
        for b in self.bones:
            entry = {'name': b.name, 'pivot': [r(-b.pivot[0]), r(b.pivot[1]), r(b.pivot[2])]}
            if b.parent:
                entry['parent'] = b.parent
            if any(b.rot):
                entry['rotation'] = [r(-b.rot[0]), r(-b.rot[1]), r(b.rot[2])]
            cubes = []
            for c in b.cubes:
                (ox, oy, oz), (w, h, d) = c['origin'], c['size']
                cube = {'origin': [r(-(ox + w)), r(oy), r(oz)], 'size': [w, h, d], 'uv': list(c['uv'])}
                if c['inflate']:
                    cube['inflate'] = c['inflate']
                cubes.append(cube)
            if cubes:
                entry['cubes'] = cubes
            bones.append(entry)
        geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
            'identifier': 'geometry.' + self.name, 'texture_width': self.width, 'texture_height': self.height,
            'visible_bounds_width': 6, 'visible_bounds_height': 5, 'visible_bounds_offset': [0, 2, 0]}, 'bones': bones}]}
        json.dump(geo, open(ASSETS + 'geo/' + self.name + '.geo.json', 'w'), separators=(',', ':'))

        names = {b.name for b in self.bones}
        out = {}
        for name, a in self.anims.items():
            entry = {'animation_length': a['length'], 'bones': {}}
            if a['loop']:
                entry['loop'] = True
            else:
                entry['loop'] = 'hold_on_last_frame'
            for bone, channels in a['bones'].items():
                assert bone in names, (name, bone)
                e = {}
                for channel, keys in channels.items():
                    frames = {}
                    for key in keys:
                        t, v = key[0], key[1]
                        assert t <= a['length'] + 1e-6, (name, bone, t)
                        if channel == 'rot':
                            vec = [r(-v[0]), r(-v[1]), r(v[2])]
                        elif channel == 'scale':
                            vec = [r(v[0]), r(v[1]), r(v[2])]
                        else:
                            vec = [r(-v[0]), r(v[1]), r(v[2])]
                        frame = {'vector': vec}
                        if len(key) > 2:
                            frame['easing'] = key[2]
                        frames['%.3f' % t] = frame
                    e[{'rot': 'rotation', 'pos': 'position', 'scale': 'scale'}[channel]] = frames
                entry['bones'][bone] = e
            out[name] = entry
        json.dump({'format_version': '1.8.0', 'animations': out, 'geckolib_format_version': 2},
                  open(ASSETS + 'animations/' + self.name + '.animation.json', 'w'), separators=(',', ':'))
        return img, glow

    # ------------------------------------------------------------ vista previa
    def _sample(self, anim, bone, channel, t):
        keys = self.anims.get(anim, {}).get('bones', {}).get(bone, {}).get(channel)
        if not keys:
            return np.ones(3) if channel == 'scale' else np.zeros(3)
        if t <= keys[0][0]:
            return np.array(keys[0][1], float)
        for a, b in zip(keys, keys[1:]):
            if a[0] <= t <= b[0]:
                k = (t - a[0]) / max(1e-6, b[0] - a[0])
                ease = b[2] if len(b) > 2 else ''
                if ease == 'easeInOutSine':
                    k = -(math.cos(math.pi * k) - 1) / 2
                elif ease == 'easeOutQuad':
                    k = 1 - (1 - k) * (1 - k)
                elif ease == 'easeInQuad':
                    k = k * k
                return np.array(a[1], float) + (np.array(b[1], float) - np.array(a[1], float)) * k
        return np.array(keys[-1][1], float)

    def _matrices(self, anim, t):
        out = {}
        for b in self.bones:
            rx, ry, rz = np.radians(np.array(b.rot, float) + self._sample(anim, b.name, 'rot', t))
            def rot(a, i, j):
                m = np.eye(3)
                m[i, i] = m[j, j] = math.cos(a)
                m[i, j] = -math.sin(a)
                m[j, i] = math.sin(a)
                return m
            R = rot(rz, 0, 1) @ rot(ry, 2, 0) @ rot(rx, 1, 2)
            p = np.array(b.pivot, float)
            d = self._sample(anim, b.name, 'pos', t)
            local = np.eye(4)
            R = R @ np.diag(self._sample(anim, b.name, 'scale', t))
            local[:3, :3] = R
            local[:3, 3] = d + p - R @ p
            out[b.name] = (out[b.parent] @ local) if b.parent else local
        return out

    def render(self, img, glow, anim, t, yaw, size=(300, 340), scale=6.4, focus=(0, 20, 0), bg=(46, 44, 56)):
        mats = self._matrices(anim, t)
        cy, sy, pitch = math.cos(yaw), math.sin(yaw), 0.16
        turn = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
        tilt = np.array([[1, 0, 0], [0, math.cos(pitch), -math.sin(pitch)], [0, math.sin(pitch), math.cos(pitch)]])
        view = tilt @ turn
        px, gx = img.load(), glow.load()
        polys = []
        for b in self.bones:
            M = mats[b.name]
            for c in b.cubes:
                (ox, oy, oz), (w, h, d) = c['origin'], c['size']
                g = c['inflate']
                x0, y0, z0, x1, y1, z1 = ox - g, oy - g, oz - g, ox + w + g, oy + h + g, oz + d + g
                u, v = c['uv']
                faces = [((u + d, v + d, w, h), [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)], (0, 0, -1)),
                         ((u + 2 * d + w, v + d, w, h), [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)], (0, 0, 1)),
                         ((u, v + d, d, h), [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)], (1, 0, 0)),
                         ((u + d + w, v + d, d, h), [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)], (-1, 0, 0)),
                         ((u + d, v, w, d), [(x1, y1, z1), (x0, y1, z1), (x0, y1, z0), (x1, y1, z0)], (0, 1, 0)),
                         ((u + d + w, v, w, d), [(x1, y0, z0), (x0, y0, z0), (x0, y0, z1), (x1, y0, z1)], (0, -1, 0))]
                for (fu, fv, fw, fh), corners, normal in faces:
                    if fw <= 0 or fh <= 0:
                        continue
                    pts = [view @ ((M @ np.array([*q, 1.0]))[:3] - np.array(focus, float)) for q in corners]
                    n = view @ (M[:3, :3] @ np.array(normal, float))
                    facing = float(n @ np.array([-0.3, 0.6, -0.74]))
                    light = 0.62 + 0.38 * max(0.0, abs(facing) if d == 0 else facing)
                    for j in range(fh):
                        for i in range(fw):
                            col = px[fu + i, fv + j]
                            if col[3] == 0:
                                continue
                            lit = 1.0 if gx[fu + i, fv + j][3] else light
                            quad = []
                            for du, dv in ((0, 0), (1, 0), (1, 1), (0, 1)):
                                a, k = (i + du) / fw, (j + dv) / fh
                                q = (pts[0] * (1 - a) + pts[1] * a) * (1 - k) + (pts[3] * (1 - a) + pts[2] * a) * k
                                quad.append((size[0] / 2 - q[0] * scale, size[1] / 2 - q[1] * scale))
                            depth = float(sum(p[2] for p in pts) / 4) * 0.02 + float(
                                ((pts[0] + pts[2]) / 2 * 0 + (pts[0] * (1 - (i + .5) / fw) + pts[1] * ((i + .5) / fw)) * (1 - (j + .5) / fh)
                                 + (pts[3] * (1 - (i + .5) / fw) + pts[2] * ((i + .5) / fw)) * ((j + .5) / fh))[2])
                            polys.append((depth, quad, tuple(int(col[k] * lit) for k in range(3))))
        out = Image.new('RGB', size, bg)
        draw = ImageDraw.Draw(out)
        for _, quad, col in sorted(polys, key=lambda p: -p[0]):
            draw.polygon(quad, fill=col, outline=col)
        return out

    def sheet(self, img, glow, path, views=(('idle', 0.0, 0.0), ('idle', 0.0, 0.7), ('idle', 0.0, 1.57), ('idle', 0.0, 3.14)), **kw):
        tiles = [self.render(img, glow, a, t, yaw, **kw) for a, t, yaw in views]
        out = Image.new('RGB', (sum(i.width for i in tiles), tiles[0].height))
        x = 0
        for i in tiles:
            out.paste(i, (x, 0))
            x += i.width
        out.save(path)

    def gif(self, img, glow, path, names, yaw=0.6, fps=12, **kw):
        frames = []
        for name in names:
            length = self.anims[name]['length']
            for i in range(max(2, int(length * fps))):
                f = self.render(img, glow, name, i / fps, yaw, **kw)
                ImageDraw.Draw(f).text((6, 6), name, fill=(255, 235, 170))
                frames.append(f)
        frames[0].save(path, save_all=True, append_images=frames[1:], duration=int(1000 / fps), loop=0)
