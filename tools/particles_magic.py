"""Texturas de partículas por escuela de magia: oscuridad (umbra), almas (soul) y sagrada (holy).

Misma idea que particles_blood.py: formas dibujadas con funciones de distancia y sombreado, nada de degradados
planos. La oscuridad es humo casi negro con un borde frío que se ve incluso de noche, y llamas de índigo con núcleo
pálido. Las almas son jirones pálidos con cola. La luz es oro y marfil: plumas, destellos, coronas con runas.
`python3 tools/particles_magic.py` escribe los PNG y una hoja de vista previa en el scratchpad.
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image  # noqa: E402

import particles_blood as pb  # noqa: E402

SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/magic_particles'

PAL = {
    'umbra': dict(INK=(5, 3, 11), DARK=(19, 12, 34), MID=(42, 29, 74), LIGHT=(88, 66, 140), HI=(152, 130, 210), SPEC=(228, 216, 255)),
    'soul': dict(INK=(5, 22, 24), DARK=(13, 56, 58), MID=(38, 108, 104), LIGHT=(110, 182, 164), HI=(190, 236, 212), SPEC=(244, 255, 244)),
    'holy': dict(INK=(78, 50, 12), DARK=(158, 112, 34), MID=(222, 176, 76), LIGHT=(248, 226, 146), HI=(255, 246, 206), SPEC=(255, 255, 248)),
}


def use(name):
    for k, v in PAL[name].items():
        setattr(pb, k, v)


def shade(t):
    return pb.shade(t)


def save(img, name):
    pb.save(img, name)


# ---------------------------------------------------------------- humo / nube

def smoke(size, frame, frames, seed, rim):
    """Nube con borde: el centro es denso y oscuro, y el borde deshilachado toma luz (rim 0..1)."""
    lats = [(pb._lattice(seed + i, n), n) for i, n in enumerate((3, 6, 12))]
    warp = [(pb._lattice(seed + 9, 4), 4)]
    k = frame / float(frames - 1)
    R = 0.38 + 0.12 * k
    cut = 0.40 + 0.20 * k
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    for y in range(size):
        for x in range(size):
            u, v = (x + 0.5) / size, (y + 0.5) / size
            wu = u + 0.10 * (pb._fbm(warp, u, v) - 0.5)
            wv = v + 0.10 * (pb._fbm(warp, v + 0.37, u + 0.11) - 0.5)
            d = math.hypot(u - 0.5, v - 0.5) / R
            fall = max(0.0, 1.0 - d ** 1.5)
            n = pb._fbm(lats, wu + k * 0.15, wv)
            dens = fall * (0.35 + 1.05 * n) - cut * 0.55
            if dens <= 0.0:
                continue
            a = min(1.0, dens * 2.2) * (1.0 - 0.45 * k)
            edge = max(0.0, 1.0 - dens * 2.0) ** 1.1
            t = 0.08 + 0.18 * min(1.0, dens * 1.4) + rim * 0.74 * edge + 0.07 * (n - 0.5)
            r, g, b = shade(t)
            px[x, y] = (r, g, b, int(255 * a))
    return img


# ---------------------------------------------------------------- llama

def flame(size, frame, frames, seed):
    """Lengua de fuego: base ancha, cuerpo que ondula y punta afilada. Borde oscuro, cuerpo medio, núcleo claro abajo."""
    rnd = random.Random(seed)
    phase = frame / float(frames) * math.tau
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    top, bot = 1.0, size - 1.5
    for y in range(size):
        f = (y + 0.5 - top) / (bot - top)  # 0 punta, 1 base
        if f < 0 or f > 1:
            continue
        sway = math.sin(f * 5.2 - phase) * (1.0 - f) * size * 0.10 + math.sin(f * 11.0 + phase * 2) * 0.35
        width = size * 0.36 * (f ** 0.62) * (1.0 - 0.18 * math.sin(f * 7.0 + phase))
        if f > 0.88:
            width *= max(0.35, 1.0 - (f - 0.88) * 5.0)
        cx = size / 2.0 + sway
        for x in range(size):
            dx = x + 0.5 - cx
            if abs(dx) > width:
                continue
            nx = abs(dx) / max(width, 0.5)
            core = max(0.0, 1.0 - nx * 1.6) * (0.35 + 0.65 * f)
            t = 0.18 + 0.30 * (1.0 - nx) + 0.50 * core * (f ** 0.7)
            t -= 0.22 * max(0.0, nx - 0.75) * 4.0
            t += 0.05 * (rnd.random() - 0.5)
            a = 255 if nx < 0.9 else 170
            px[x, y] = shade(max(0.0, min(1.0, t))) + (a,)
    return img


# ---------------------------------------------------------------- cuentas, destellos, plumas, jirones

def bead(size, seed, void=False):
    """Cuenta de luz o de vacío: núcleo con halo. Con void=True el centro es negro y solo brilla el borde."""
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    c = (size - 1) / 2.0
    R = size / 2.0 - 0.5
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c) / R
            if d > 1.0:
                continue
            if void:
                t = 0.08 + 0.86 * (max(0.0, d - 0.35) / 0.65) ** 1.4 if d > 0.35 else 0.05
                a = 255 if d < 0.85 else int(255 * (1.0 - d) / 0.15)
            else:
                t = 0.95 - 0.78 * d ** 1.3
                a = 255 if d < 0.7 else int(255 * (1.0 - d) / 0.3)
            px[x, y] = shade(t) + (max(0, a),)
    return img


def spark(size, seed, arms=4):
    """Destello de cuatro puntas con núcleo; brazos afilados y uno más largo."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    c = (size - 1) / 2.0
    rot = rnd.random() * 0.4
    for y in range(size):
        for x in range(size):
            dx, dy = x - c, y - c
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx) - rot
            best = 0.0
            for k in range(arms):
                ang = a - k * math.tau / arms
                da = abs(math.atan2(math.sin(ang), math.cos(ang)))
                length = c * (1.0 if k % 2 == 0 else 0.62)
                thick = (1.0 - d / max(length, 0.1))
                if thick > 0 and da < 0.55 * thick ** 1.5 + 0.02:
                    best = max(best, thick)
            core = max(0.0, 1.0 - d / (c * 0.45))
            v = max(best, core)
            if v <= 0.05:
                continue
            t = 0.35 + 0.65 * v
            px[x, y] = shade(t) + (int(255 * min(1.0, v * 1.5)),)
    return img


def feather(size, seed):
    """Pluma: raquis claro, vexilo con púas (rayas oscuras cada dos píxeles), borde exterior dentado y punta fina."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    n = 90
    for i in range(n + 1):
        f = i / n
        x = 2.0 + f * (size - 5.0)
        y = size - 3.0 - f * (size - 5.0) - math.sin(f * math.pi) * size * 0.08
        w = (math.sin(min(1.0, f * 1.08) * math.pi) ** 0.7) * size * 0.21
        if f < 0.12:
            w = 0.0
        nx, ny = 0.7071, 0.7071
        for s_ in range(-40, 41):
            off = s_ * 0.25
            if abs(off) > w:
                continue
            xx = int(x + nx * off)
            yy = int(y + ny * off)
            if not (0 <= xx < size and 0 <= yy < size):
                continue
            side = off / max(w, 0.1)
            barb = ((xx + yy) % 3 == 0)
            t = 0.70 + 0.16 * (1.0 - abs(side)) - 0.16 * max(0.0, side)
            if barb:
                t -= 0.20
            if abs(side) > 0.82 and (xx * 7 + yy * 3 + seed) % 4 == 0:
                continue
            px[xx, yy] = shade(max(0.0, min(1.0, t))) + (255,)
    for i in range(n + 1):
        f = i / n
        x = 2.0 + f * (size - 5.0)
        y = size - 3.0 - f * (size - 5.0) - math.sin(f * math.pi) * size * 0.08
        xx, yy = int(x), int(y)
        if 0 <= xx < size and 0 <= yy < size:
            px[xx, yy] = shade(0.99) + (255,)
    out = img.copy()
    po = out.load()
    for y in range(size):
        for x in range(size):
            if px[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < size and 0 <= yy < size and px[xx, yy][3]:
                        po[x, y] = pb.INK + (190,)
                        break
    return out


def wisp(size, seed):
    """Jirón de alma: cabeza redonda y brillante con una cola que serpentea y se apaga."""
    rnd = random.Random(seed)
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    hx, hy = size * 0.30, size * 0.72
    ang = -0.9 + 0.3 * (rnd.random() - 0.5)
    steps = 60
    for i in range(steps):
        f = i / float(steps)
        wob = math.sin(f * 7.0 + seed) * size * 0.06 * f
        cx = hx + math.cos(ang) * f * size * 0.78 - math.sin(ang) * wob
        cy = hy + math.sin(ang) * f * size * 0.78 + math.cos(ang) * wob
        r = size * (0.17 * (1.0 - f) ** 0.9 + 0.012)
        alpha = (1.0 - f) ** 0.8
        for y in range(int(cy - r - 1), int(cy + r + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if not (0 <= x < size and 0 <= y < size):
                    continue
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy) / max(r, 0.4)
                if d > 1.0:
                    continue
                t = 0.28 + 0.62 * (1.0 - d) * (1.0 - f * 0.7)
                a = int(255 * alpha * (1.0 - d ** 3))
                if a > px[x, y][3]:
                    px[x, y] = shade(min(1.0, t)) + (a,)
    return img


# ---------------------------------------------------------------- corona de runas (suelo)

def rune_ring(size, seed):
    """Onda de runas vista desde arriba: dos aros finos, marcas radiales entre ellos, arcos cortados y glifos sueltos."""
    rnd = random.Random(seed)
    cx = cy = size / 2.0
    R = size * 0.40
    ticks = [(rnd.random() * math.tau, 0.5 + rnd.random() * 0.5) for _ in range(34)]
    gaps = [(rnd.random() * math.tau, 0.10 + rnd.random() * 0.22) for _ in range(5)]
    glyphs = [(i * math.tau / 9 + rnd.random() * 0.2, rnd.randint(0, 3)) for i in range(9)]
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()

    def gap(a):
        for ga, gw in gaps:
            if abs(math.atan2(math.sin(a - ga), math.cos(a - ga))) < gw * 0.5:
                return True
        return False

    for y in range(size):
        for x in range(size):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            alpha, t = 0.0, 0.0
            outer = abs(d - R)
            if outer < 1.4 and not gap(a * 0.9):
                alpha, t = 1.0 - outer / 1.4, 0.92
            inner_r = R * 0.80
            if abs(d - inner_r) < 0.9:
                alpha, t = max(alpha, 0.85 * (1.0 - abs(d - inner_r) / 0.9)), 0.60
            if inner_r + 1.2 < d < R - 1.2:
                for ta, tl in ticks:
                    da = math.atan2(math.sin(a - ta), math.cos(a - ta))
                    if abs(da) * d < 0.55:
                        if (d - inner_r) / (R - inner_r) < tl:
                            alpha, t = max(alpha, 0.8), 0.70
            for ga, kind in glyphs:
                da = math.atan2(math.sin(a - ga), math.cos(a - ga))
                rr = (R + inner_r) * 0.5
                if abs(d - rr) < (R - inner_r) * 0.22 and abs(da) * rr < 2.4:
                    u = (d - rr) / ((R - inner_r) * 0.22)
                    v = da * rr / 2.4
                    on = (kind == 0 and abs(abs(u) - 0.55) < 0.28) or (kind == 1 and abs(v) < 0.22) or \
                         (kind == 2 and abs(abs(v) - 0.6) < 0.25) or (kind == 3 and abs(u + v) < 0.30)
                    if on:
                        alpha, t = 1.0, 0.85
            # halo exterior muy suave
            if R < d < R + 4.5:
                halo = 0.30 * (1.0 - (d - R) / 4.5) ** 2
                if halo > alpha:
                    alpha, t = halo, 0.45
            if alpha > 0.03:
                px[x, y] = shade(t) + (int(255 * min(1.0, alpha)),)
    return img


# ---------------------------------------------------------------- principal

def build_school(name, rim, void_bead, shard_args):
    use(name)
    out = {}
    out['mist'] = [smoke(32, f, 5, 21 + hash(name) % 7, rim) for f in range(5)]
    out['shard'] = [pb.shard(16, *a) for a in shard_args]
    out['mote'] = [bead(8, 1, void_bead), bead(8, 2, void_bead), bead(10, 3, void_bead)]
    out['ring'] = [rune_ring(64, 77)]
    return out


def main():
    sets = {}
    # --- umbra
    use('umbra')
    sets['umbra'] = build_school('umbra', 0.95, True, [(11, 13, 3.4, -0.5), (12, 12, 3.0, 0.4), (13, 14, 3.6, 1.1)])
    sets['umbra']['flame'] = [flame(16, f, 4, 5) for f in range(4)]
    sets['umbra']['ember'] = [spark(10, 4, 4), spark(10, 5, 4)]
    # --- soul
    use('soul')
    sets['soul'] = build_school('soul', 0.55, False, [(21, 13, 3.0, -0.3), (22, 12, 2.8, 0.7), (23, 14, 3.2, 1.3)])
    sets['soul']['wisp'] = [wisp(16, 2), wisp(16, 5), wisp(16, 9)]
    sets['soul']['flame'] = [flame(16, f, 4, 8) for f in range(4)]
    # --- holy
    use('holy')
    sets['holy'] = build_school('holy', 0.35, False, [(31, 13, 3.4, -0.5), (32, 12, 3.0, 0.4), (33, 14, 3.6, 1.1)])
    sets['holy']['spark'] = [spark(12, 6, 4), spark(12, 7, 4), spark(12, 8, 4)]
    sets['holy']['feather'] = [feather(24, 1), feather(24, 2), feather(24, 3)]
    sets['holy']['flame'] = [flame(16, f, 4, 11) for f in range(4)]

    files = {}
    for school, kinds in sets.items():
        for kind, imgs in kinds.items():
            for i, im in enumerate(imgs):
                nm = '%s_%s_%d' % (school, kind, i)
                save(im, nm)
                files[nm] = im

    # hoja de vista previa
    os.makedirs(SCR, exist_ok=True)
    bgs = [(94, 110, 54), (24, 22, 30), (150, 150, 156)]
    rows = []
    for school, kinds in sets.items():
        row = []
        for kind, imgs in kinds.items():
            for im in imgs:
                row.append(im)
        rows.append(row)
    Z = 4
    cell = 64 * Z // 2
    W = max(len(r) for r in rows) * (cell // 2 + 4) + 8
    H = len(rows) * (cell + 8) + 8
    for bi, bg in enumerate(bgs):
        prev = Image.new('RGBA', (W, H), bg + (255,))
        for ri, row in enumerate(rows):
            x = 4
            for im in row:
                s = im.size[0] * Z
                big = im.resize((s, s), Image.NEAREST)
                if s > cell:
                    big = big.resize((cell, cell), Image.NEAREST)
                    s = cell
                prev.alpha_composite(big, (x, 4 + ri * (cell + 8)))
                x += max(s, 20) + 4
        prev.save(os.path.join(SCR, 'sheet_%d.png' % bi))
    print('ok', len(files))


if __name__ == '__main__':
    main()
