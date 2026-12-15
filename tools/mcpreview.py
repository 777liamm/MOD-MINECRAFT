"""Vista previa 3D de modelos estilo Minecraft (ModelPart): cajas con pivote, rotación y UV, texturizadas.

Se usa para ver los modelos desde varios ángulos antes de subirlos al juego, ya que no hay forma de ejecutarlo
aquí. El espacio es el de Minecraft: x a la derecha, y hacia abajo, z hacia adentro; el frente del modelo mira a -z.
"""
import math
import numpy as np
from PIL import Image


class Bone:
    def __init__(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), parent=None, visible=True):
        self.name = name
        self.pivot = pivot
        self.rot = rot  # (x, y, z) en radianes, como xRot/yRot/zRot
        self.cubes = []
        self.children = []
        self.visible = visible
        if parent:
            parent.children.append(self)

    def box(self, u, v, origin, size, mirror=False, grow=0.0):
        self.cubes.append((u, v, origin, size, mirror, grow))
        return self


def rot_zyx(rx, ry, rz):
    cx, sx = math.cos(rx), math.sin(rx)
    cy, sy = math.cos(ry), math.sin(ry)
    cz, sz = math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def _faces(origin, size, grow):
    x0, y0, z0 = origin[0] - grow, origin[1] - grow, origin[2] - grow
    x1, y1, z1 = origin[0] + size[0] + grow, origin[1] + size[1] + grow, origin[2] + size[2] + grow
    # (nombre, esquinas en orden: arriba-izq, arriba-der, abajo-der, abajo-izq de la imagen de la cara, normal)
    return {
        'north': ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], (0, 0, -1)),
        'south': ([(x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1)], (0, 0, 1)),
        'west': ([(x0, y0, z1), (x0, y0, z0), (x0, y1, z0), (x0, y1, z1)], (-1, 0, 0)),
        'east': ([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], (1, 0, 0)),
        'up': ([(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)], (0, -1, 0)),
        'down': ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0)),
    }


def collect(bone, parentM=np.eye(3), parentT=np.zeros(3), out=None, tex_size=(64, 64)):
    if out is None:
        out = []
    if not bone.visible:
        return out
    R = parentM @ rot_zyx(*bone.rot)
    T = parentT + parentM @ np.array(bone.pivot, float)
    for (u, v, origin, size, mirror, grow) in bone.cubes:
        w, h, d = size
        uv = {
            'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d),
            'west': (u, v + d, d, h), 'north': (u + d, v + d, w, h),
            'east': (u + d + w, v + d, d, h), 'south': (u + d + w + d, v + d, w, h),
        }
        for name, (corners, normal) in _faces(origin, size, grow).items():
            pts = [T + R @ np.array(c, float) for c in corners]
            n = R @ np.array(normal, float)
            fu, fv, fw, fh = uv[name]
            rect = (fu, fv, fw, fh)
            if mirror:
                pts = [pts[1], pts[0], pts[3], pts[2]]
            out.append((pts, n, rect))
    for c in bone.children:
        collect(c, R, T, out, tex_size)
    return out


def render_view(polys, tex, yaw, pitch=0.12, size=(420, 560), dist=70.0, focus=(0, 12, 0), bg=(58, 60, 68), glow=None, scale=None):
    W, H = size
    img = np.zeros((H, W, 3), np.float32)
    img[:] = bg
    zbuf = np.full((H, W), 1e9, np.float32)
    tw, th = tex.size
    t = np.asarray(tex.convert('RGBA'), np.float32)
    g = np.asarray(glow.convert('RGBA'), np.float32) if glow is not None else None
    cy, sy = math.cos(yaw), math.sin(yaw)
    cp, sp = math.cos(pitch), math.sin(pitch)
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rp = np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]])
    M = Rp @ Ry
    fc = np.array(focus, float)
    f = scale or (H * 0.85 / 40.0)
    light = np.array([0.35, -0.7, -0.6]); light /= np.linalg.norm(light)

    def project(p):
        q = M @ (np.array(p) - fc)
        z = q[2] + dist
        return np.array([W / 2 + q[0] * f * dist / z, H * 0.56 + q[1] * f * dist / z, z])

    for pts, n, (fu, fv, fw, fh) in polys:
        nr = M @ n
        P = [project(p) for p in pts]
        # cara de espaldas: normal apuntando lejos de la cámara
        center = sum((M @ (np.array(p) - fc) for p in pts)) / 4.0
        if np.dot(nr, center + np.array([0, 0, dist])) > 0:
            continue
        shade = 0.55 + 0.45 * max(0.0, float(np.dot(M.T @ nr if False else n, -light)))
        shade = 0.5 + 0.5 * max(0.0, float(np.dot(n, -light) * 0.5 + 0.5))
        for tri, uvs in (((0, 1, 2), ((0, 0), (1, 0), (1, 1))), ((0, 2, 3), ((0, 0), (1, 1), (0, 1)))):
            a, b, c = (P[i] for i in tri)
            ua, ub, uc = uvs
            xs = [a[0], b[0], c[0]]; ys = [a[1], b[1], c[1]]
            x0 = max(0, int(math.floor(min(xs)))); x1 = min(W - 1, int(math.ceil(max(xs))))
            y0 = max(0, int(math.floor(min(ys)))); y1 = min(H - 1, int(math.ceil(max(ys))))
            if x1 < x0 or y1 < y0:
                continue
            den = (b[1] - c[1]) * (a[0] - c[0]) + (c[0] - b[0]) * (a[1] - c[1])
            if abs(den) < 1e-9:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
            l1 = ((b[1] - c[1]) * (gx - c[0]) + (c[0] - b[0]) * (gy - c[1])) / den
            l2 = ((c[1] - a[1]) * (gx - c[0]) + (a[0] - c[0]) * (gy - c[1])) / den
            l3 = 1 - l1 - l2
            inside = (l1 >= -1e-4) & (l2 >= -1e-4) & (l3 >= -1e-4)
            if not inside.any():
                continue
            z = l1 * a[2] + l2 * b[2] + l3 * c[2]
            uu = l1 * ua[0] + l2 * ub[0] + l3 * uc[0]
            vv = l1 * ua[1] + l2 * ub[1] + l3 * uc[1]
            tx = np.clip((fu + uu * fw).astype(np.float32), 0, tw - 1e-3).astype(int)
            ty = np.clip((fv + vv * fh).astype(np.float32), 0, th - 1e-3).astype(int)
            texel = t[ty, tx]
            ok = inside & (texel[..., 3] > 127) & (z < zbuf[y0:y1 + 1, x0:x1 + 1])
            if not ok.any():
                continue
            col = texel[..., :3] * shade
            if g is not None:
                gl = g[ty, tx]
                col = np.where((gl[..., 3:4] > 127), np.minimum(255, texel[..., :3] * 1.15 + 40), col)
            region = img[y0:y1 + 1, x0:x1 + 1]
            region[ok] = col[ok]
            zbuf[y0:y1 + 1, x0:x1 + 1][ok] = z[ok]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))


def turnaround(root, tex_path, out_path, glow_path=None, angles=(0.0, 0.6, 1.57, 3.14), **kw):
    tex = Image.open(tex_path)
    glow = Image.open(glow_path) if glow_path else None
    polys = collect(root, tex_size=tex.size)
    views = [render_view(polys, tex, a, glow=glow, **kw) for a in angles]
    sheet = Image.new('RGB', (sum(v.width for v in views) + 8 * (len(views) - 1), views[0].height), (30, 30, 36))
    x = 0
    for v in views:
        sheet.paste(v, (x, 0)); x += v.width + 8
    sheet.save(out_path)
    return out_path
