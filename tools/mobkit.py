"""mobkit: una sola fuente por mob -> modelo Java (createBodyLayer), textura, brillo y vista previa 3D.

Cada mob se describe como un arbol de Part con cubos. El kit reparte los UV solo (empaquetado en un atlas),
pinta cada cara con una rampa de colores (luz arriba, borde biselado, patrones por material) y escribe:
  - las texturas (una por variante) y sus mascaras de brillo,
  - el metodo createBodyLayer() dentro de las marcas // <mobkit:layer> ... // </mobkit:layer> del .java,
  - un turnaround para revisar la silueta desde varios angulos.
Los tamanos de cubo deben ser enteros (el UV de Minecraft depende de ellos); las fracciones se logran con 'grow'.
"""
import math
import os
import re
import sys
import zlib

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mcpreview import Bone, turnaround  # noqa: E402


# ---------------------------------------------------------------- materiales
class Mat:
    """Rampa de tonos (oscuro -> claro) mas un patron opcional por pixel que devuelve un desplazamiento en pasos."""

    def __init__(self, ramp, pat=None, noise=0.3, bevel=0.9, seed=1, top=0.7, bottom=0.8, cut=None):
        self.cut = cut
        self.ramp = [tuple(c) for c in ramp]
        self.pat = pat
        self.noise = noise
        self.bevel = bevel
        self.seed = seed
        self.top = top
        self.bottom = bottom

    def color(self, step):
        i = int(round(step))
        return self.ramp[max(0, min(len(self.ramp) - 1, i))]


def _rand(seed, x, y, f):
    return (zlib.crc32(("%d:%d:%d:%s" % (seed, x, y, f)).encode()) & 0xFFFF) / 65535.0


FACE_BIAS = {'up': 'top', 'down': 'bottom'}


def paint_face(img, rect, face, mat, deco_put=None):
    fx0, fy0, fw, fh = rect
    mid = (len(mat.ramp) - 1) / 2.0
    for y in range(fh):
        for x in range(fw):
            s = mid
            if face == 'up':
                s += mat.top
            elif face == 'down':
                s -= mat.bottom
            if fw >= 3 and fh >= 3:
                if y == 0:
                    s += mat.bevel
                elif y == fh - 1:
                    s -= mat.bevel
                if x == 0:
                    s += mat.bevel * 0.5
                elif x == fw - 1:
                    s -= mat.bevel * 0.5
            if mat.pat:
                s += mat.pat(x, y, fw, fh, face)
            s += (_rand(mat.seed, x + fx0, y + fy0, face) - 0.5) * 2 * mat.noise
            if mat.cut and mat.cut(x, y, fw, fh, face):
                img.putpixel((fx0 + x, fy0 + y), (0, 0, 0, 0))
                continue
            r, g, b = mat.color(s)
            img.putpixel((fx0 + x, fy0 + y), (r, g, b, 255))


# ---------------------------------------------------------------- arbol de partes
class Cube:
    def __init__(self, origin, size, mat, grow, mirror, share, deco, only):
        for v in size:
            if abs(v - round(v)) > 1e-6:
                raise ValueError('tamano no entero %r' % (size,))
        self.origin = origin
        self.size = tuple(int(round(v)) for v in size)
        self.mat = mat
        self.grow = grow
        self.mirror = mirror
        self.share = share
        self.deco = deco
        self.only = only
        self.slot = None


class Part:
    def __init__(self, name, parent=None, pivot=(0, 0, 0), rot=(0, 0, 0), only=None):
        self.name = name
        self.pivot = pivot
        self.rot = rot
        self.only = only  # None = en todas las variantes; o una variante / lista
        self.cubes = []
        self.children = []
        if parent is not None:
            parent.children.append(self)

    def cube(self, origin, size, mat, grow=0.0, mirror=False, share=None, deco=None, only=None):
        c = Cube(origin, size, mat, grow, mirror, share, deco, only)
        self.cubes.append(c)
        return self

    def walk(self):
        yield self
        for c in self.children:
            yield from c.walk()


def _pick(x, variant):
    if isinstance(x, dict):
        return x.get(variant, x.get('*'))
    return x


def _in(only, variant):
    if only is None:
        return True
    return variant == only if isinstance(only, str) else variant in only


# ---------------------------------------------------------------- atlas
def face_rects(u, v, size):
    w, h, d = size
    return {
        'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d),
        'west': (u, v + d, d, h), 'north': (u + d, v + d, w, h),
        'east': (u + d + w, v + d, d, h), 'south': (u + d + w + d, v + d, w, h),
    }


def pack(parts, atlas):
    AW, AH = atlas
    slots = {}
    order = []
    n = 0
    for p in parts:
        for c in p.cubes:
            key = c.share if c.share else ('#%d' % n)
            n += 1
            if key in slots:
                if slots[key]['size'] != c.size:
                    raise ValueError('share %s con tamanos distintos' % key)
                c.slot = slots[key]
            else:
                w, h, d = c.size
                s = {'size': c.size, 'W': 2 * (d + w), 'H': d + h, 'u': 0, 'v': 0, 'cubes': []}
                slots[key] = s
                order.append(s)
                c.slot = s
            c.slot['cubes'].append(c)
    order.sort(key=lambda s: (-s['H'], -s['W']))
    x = y = rowh = 0
    for s in order:
        if x + s['W'] > AW:
            x = 0
            y += rowh
            rowh = 0
        s['u'], s['v'] = x, y
        x += s['W']
        rowh = max(rowh, s['H'])
    used = y + rowh
    if used > AH:
        raise ValueError('el atlas no alcanza: hacen falta %d filas y hay %d' % (used, AH))
    return order, used


def paint(order, atlas, variant):
    tex = Image.new('RGBA', atlas, (0, 0, 0, 0))
    glow = Image.new('RGBA', atlas, (0, 0, 0, 0))
    for s in order:
        # se pinta con el primer cubo visible en la variante; los demas comparten el mismo dibujo
        cs = [c for c in s['cubes'] if _in(c.only, variant)]
        if not cs:
            continue
        c = cs[0]
        mat = _pick(c.mat, variant)
        if mat is None:
            continue
        rects = face_rects(s['u'], s['v'], s['size'])
        for face, rect in rects.items():
            paint_face(tex, rect, face, mat)
        deco = _pick(c.deco, variant)
        if deco:
            def put(face, fx, fy, color, g=None, _r=rects):
                x0, y0, fw, fh = _r[face]
                if 0 <= fx < fw and 0 <= fy < fh:
                    if color is not None:
                        tex.putpixel((x0 + fx, y0 + fy), tuple(color) + (255,))
                    if g is not None:
                        glow.putpixel((x0 + fx, y0 + fy), tuple(g) + (255,))
            deco(put, s['size'])
    return tex, glow


# ---------------------------------------------------------------- Java
def _f(v):
    s = ('%.4f' % v).rstrip('0').rstrip('.')
    if s in ('', '-0'):
        s = '0'
    if '.' not in s:
        s += '.0'
    return s + 'F'


def _var(name):
    parts = re.split(r'[^A-Za-z0-9]+', name)
    out = parts[0][:1].lower() + parts[0][1:] + ''.join(p[:1].upper() + p[1:] for p in parts[1:])
    if out[0].isdigit():
        out = 'p' + out
    return out


def java_layer(roots, atlas, indent='        '):
    seen_vars = {}
    lines = []
    for root in roots:
        for p in root.walk():
            if p.children:
                v = _var(p.name)
                if v in seen_vars and seen_vars[v] is not p:
                    raise ValueError('variable Java repetida: ' + v)
                seen_vars[v] = p
            sib = [c.name for c in p.children]
            if len(sib) != len(set(sib)):
                raise ValueError('hijos repetidos en ' + p.name)

    def emit(p, parent_var):
        var = _var(p.name)
        cl = 'CubeListBuilder.create()'
        for c in p.cubes:
            o = c.origin
            sz = c.size
            cl += '.texOffs(%d, %d)' % (c.slot['u'], c.slot['v'])
            if c.mirror:
                cl += '.mirror()'
            args = '%s, %s, %s, %s, %s, %s' % (_f(o[0]), _f(o[1]), _f(o[2]), _f(sz[0]), _f(sz[1]), _f(sz[2]))
            if c.grow:
                args += ', new CubeDeformation(%s)' % _f(c.grow)
            cl += '.addBox(%s)' % args
            if c.mirror:
                cl += '.mirror(false)'
        px, py, pz = p.pivot
        rx, ry, rz = p.rot
        if rx or ry or rz:
            pose = 'PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s)' % (_f(px), _f(py), _f(pz), _f(rx), _f(ry), _f(rz))
        elif px or py or pz:
            pose = 'PartPose.offset(%s, %s, %s)' % (_f(px), _f(py), _f(pz))
        else:
            pose = 'PartPose.ZERO'
        has_kids = bool(p.children)
        decl = ('PartDefinition %s = ' % var) if has_kids else ''
        lines.append('%s%s%s.addOrReplaceChild("%s", %s, %s);' % (indent, decl, parent_var, p.name, cl, pose))
        for k in p.children:
            emit(k, var)

    for root in roots:
        emit(root, 'root')
    body = '\n'.join(lines)
    return ('    public static LayerDefinition createBodyLayer() {\n'
            '        MeshDefinition mesh = new MeshDefinition();\n'
            '        PartDefinition root = mesh.getRoot();\n'
            + body + '\n'
            '        return LayerDefinition.create(mesh, %d, %d);\n'
            '    }\n') % atlas


def write_java(path, code):
    src = open(path).read()
    a, b = '// <mobkit:layer>', '// </mobkit:layer>'
    i, j = src.index(a), src.index(b)
    new = src[:i + len(a)] + '\n' + code + '    ' + src[j:]
    open(path, 'w').write(new)


# ---------------------------------------------------------------- vista previa
def to_bones(p, variant, uv_atlas, parent=None):
    b = Bone(p.name, p.pivot, p.rot, parent, visible=_in(p.only, variant))
    for c in p.cubes:
        if _in(c.only, variant):
            b.box(c.slot['u'], c.slot['v'], c.origin, c.size, c.mirror, c.grow)
    for k in p.children:
        to_bones(k, variant, uv_atlas, b)
    return b


def run(spec):
    """spec: dict(name, atlas=(w,h), roots=[Part], variants=[...], tex={variant: nombre}, tex_dir, java, out_dir, focus, angles)"""
    atlas = spec['atlas']
    allparts = [q for r in spec['roots'] for q in r.walk()]
    order, used = pack(allparts, atlas)
    print('%s: atlas %dx%d, filas usadas %d, %d cubos, %d huecos de UV'
          % (spec['name'], atlas[0], atlas[1], used, sum(len(p.cubes) for p in allparts), len(order)))
    os.makedirs(spec['out_dir'], exist_ok=True)
    for variant in spec['variants']:
        tex, glow = paint(order, atlas, variant)
        name = spec['tex'][variant]
        if spec.get('write', True):
            tex.save(os.path.join(spec['tex_dir'], name + '.png'))
            glow.save(os.path.join(spec['tex_dir'], name + '_glow.png'))
        tpath = os.path.join(spec['out_dir'], 'atlas_%s.png' % name)
        tex.save(tpath)
        glow.save(os.path.join(spec['out_dir'], 'atlas_%s_glow.png' % name))
        root = Bone('root')
        for r in spec['roots']:
            to_bones(r, variant, atlas, root)
        turnaround(root, tpath, os.path.join(spec['out_dir'], 'prev_%s.png' % name),
                   glow_path=os.path.join(spec['out_dir'], 'atlas_%s_glow.png' % name),
                   angles=spec.get('angles', (0.0, 0.6, 1.57, 3.14)), focus=spec.get('focus', (0, 8, 0)),
                   **spec.get('view', {}))
    if spec.get('java') and spec.get('write', True):
        write_java(spec['java'], java_layer(spec['roots'], atlas))
        print('java escrito en', spec['java'])
    return order
