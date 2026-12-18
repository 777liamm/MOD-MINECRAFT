"""Lanza de sangre (proyectil del Vampiro) v2: sangre coagulada que se endureció en cristal. Nada de hierro ni bandas
regulares: asta retorcida y desigual con espinas que brotan en ángulos distintos, un coágulo goteante en la base,
tres garras de cristal que se cierran sobre el arranque de la hoja y una hoja asimétrica de la que salen esquirlas.
Las grietas del cristal son la única parte que brilla. Punta hacia -Z."""
import math, os, random, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat, Part, run
from mobs.herald import M

ROOT = '/home/claude/mod-minecraft'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/blood_lance'

CRYS = [(26, 3, 8), (58, 6, 14), (104, 12, 24), (156, 26, 38), (214, 74, 86)]
COAG = [(16, 2, 6), (36, 4, 10), (66, 7, 15), (100, 12, 22), (142, 22, 34)]
LIQ = [(34, 3, 8), (78, 7, 15), (124, 14, 26), (172, 30, 46), (222, 86, 100)]
CRACK = (255, 96, 104)
CRACK_HOT = (255, 190, 190)

rnd = random.Random(7)


def facets(x, y, w, h, face):
    s = 0.0
    if (x + y) % 5 == 0:
        s += 0.7
    if (x * 2 + y * 3) % 7 == 0:
        s -= 0.8
    if x == 0:
        s += 0.5
    return s


def wet(x, y, w, h, face):
    # corrientes de sangre espesa y un brillo largo en un borde
    s = 0.0
    if x == 0:
        s += 0.6
    if (y * 2 + x * 3) % 11 == 0:
        s -= 0.7
    if (y + x * 5) % 13 == 0:
        s += 0.4
    return s


def flow(x, y, w, h, face):
    return 0.7 if (y * 3 + x * 2) % 9 == 0 else (-0.6 if (y + x * 3) % 7 == 0 else 0.0)


SH = M(COAG, wet, seed=71, noise=0.30)
CR = M(CRYS, facets, seed=72, noise=0.20)
LQ = M(LIQ, flow, seed=74, noise=0.30)


def crack_deco(seed, density):
    """Grieta que serpentea por las caras anchas: núcleo caliente, bordes rojos."""
    def deco(put, size):
        w, h, d = size
        for face in ('up', 'down'):
            r = random.Random(seed + (7 if face == 'down' else 0))
            x = max(0, w // 2)
            for y in range(d):
                if r.random() < density:
                    x = max(0, min(w - 1, x + r.choice((-1, 0, 1))))
                put(face, x, y, (214, 52, 66), CRACK)
                if r.random() < 0.25 and w > 2:
                    put(face, max(0, min(w - 1, x + r.choice((-1, 1)))), y, (170, 30, 44), (255, 70, 84))
                if y % 4 == 1:
                    put(face, x, y, (236, 120, 128), CRACK_HOT)
    return deco


def spine_deco(put, size):
    w, h, d = size
    for y in range(d):
        put('up', w // 2, y, (214, 84, 96), CRACK)
        put('down', w // 2, y, (214, 84, 96), CRACK)


def chain(prefix, parent, pivot, segs, mat, deco=None, share=None):
    """Cadena de cubos a lo largo de -Z; cada eslabón puede torcerse un poco respecto al anterior.
    segs: (ancho, alto, largo, giro_x, giro_y, desvío_x)."""
    parts = []
    prev = parent
    prev_len = 0.0
    for i, (w, h, l, rx, ry, ox) in enumerate(segs):
        pv = pivot if i == 0 else (0, 0, -prev_len)
        p = Part('%s%d' % (prefix, i), prev, pivot=pv, rot=(rx, ry, 0))
        p.cube((-w / 2.0 + ox, -h / 2.0, -l), (w, h, l), mat, deco=deco if i < 3 else None,
               share=(share + str(i)) if share else None)
        parts.append(p)
        prev = p
        prev_len = l
    return parts


def build():
    root = Part('lance')

    # ---- asta: seis eslabones que serpentean y se afinan hacia la hoja
    shaft_defs = [
        (3, 3, 6, 0.00, 0.00, 0.0),
        (3, 3, 6, 0.05, -0.07, 0.0),
        (3, 3, 6, -0.04, 0.08, 0.0),
        (3, 3, 6, 0.06, -0.05, 0.0),
        (2, 3, 6, -0.05, 0.06, 0.0),
        (4, 4, 5, 0.04, -0.04, 0.0),
    ]
    shaft = chain('sh', root, (0, 0, 17), shaft_defs, SH, deco=crack_deco(11, 0.35))

    # ---- espinas: brotan hacia atrás, inclinadas hacia afuera, de largos y ángulos distintos
    # (eslabón, z local, ángulo alrededor del asta, largo, inclinación)
    thorns = [
        (0, 2.0, 0.6, 5, 0.50), (1, 3.5, 2.6, 4, 0.60), (1, 1.5, 4.5, 6, 0.40),
        (2, 4.0, 1.4, 5, 0.55), (2, 1.5, 3.7, 3, 0.70), (3, 3.5, 5.4, 6, 0.45),
        (3, 1.0, 2.1, 4, 0.65), (4, 3.0, 0.2, 5, 0.50), (5, 2.5, 3.3, 4, 0.60),
    ]
    for k, (seg, zl, phi, length, lean) in enumerate(thorns):
        r = 1.4
        t = Part('thorn_%d' % k, shaft[seg], pivot=(math.cos(phi) * r, math.sin(phi) * r, -zl),
                 rot=(-lean * math.sin(phi), lean * math.cos(phi), 0))
        t.cube((-0.5, -0.5, 0), (1, 1, length), CR, share='thorn%d' % length)
        if length >= 5:
            t2 = Part('thorn_%db' % k, t, pivot=(0, 0, length), rot=(-0.35 * math.sin(phi), 0.35 * math.cos(phi), 0))
            t2.cube((-0.5, -0.5, 0), (1, 1, 2), CR, share='thorn_tip')

    # ---- coágulo en la base: masa irregular que gotea
    clots = [((0.0, 0.0, 0.0), (5, 5, 4), (0.5, 0.7, 0.2)), ((1.2, -0.8, 2.5), (3, 3, 3), (0.9, 0.2, 0.6)),
             ((-1.0, 1.0, 3.5), (3, 2, 3), (0.2, 0.9, 0.4)), ((0.4, 1.4, 1.5), (2, 3, 3), (0.6, 0.3, 0.8))]
    for k, (off, size, rot) in enumerate(clots):
        c = Part('clot_%d' % k, root, pivot=(off[0], off[1], 19 + off[2]), rot=rot)
        c.cube((-size[0] / 2.0, -size[1] / 2.0, -size[2] / 2.0), size, LQ, share='clot%d' % k)

    # ---- hoja: cristal asimétrico, cada tramo ligeramente desviado
    blade_defs = [
        (8, 3, 7, 0.00, 0.00, 0.0),
        (7, 3, 6, 0.02, 0.05, 0.5),
        (6, 2, 6, -0.03, -0.04, 0.3),
        (4, 2, 5, 0.03, 0.05, 0.4),
        (3, 1, 4, -0.02, -0.04, 0.1),
        (1, 1, 3, 0.01, 0.02, 0.0),
    ]
    blade = chain('bl', shaft[-1], (0, 0, -5), blade_defs, CR, deco=spine_deco, share='bl')
    # ya que 'bl0' cuelga del último eslabón del asta, el pivote está al final de ese eslabón
    # esquirlas que brotan de la hoja: (eslabón, lado, largo, inclinación)
    shards = [(0, 1, 9, 0.55), (0, -1, 6, 0.75), (1, 1, 5, 0.65), (1, -1, 8, 0.50), (2, -1, 4, 0.80)]
    for k, (seg, side, length, lean) in enumerate(shards):
        w = [8, 7, 6][seg]
        s = Part('shard_%d' % k, blade[seg], pivot=(side * (w / 2.0 - 0.5), 0, -2.0), rot=(0, -side * lean, 0))
        s.cube((-1.5, -0.5, -length), (3, 1, length), CR, share='shard%d' % length, deco=spine_deco)
        s2 = Part('shard_%db' % k, s, pivot=(0, 0, -length), rot=(0, side * 0.25, 0))
        s2.cube((-0.5, -0.5, -3), (1, 1, 3), CR, share='shard_t%d' % length)

    # ---- tres garras que se cierran sobre el arranque de la hoja (a lo largo de ±X y -Y, largos distintos)
    fangs = [(0.0, 5, 0.85), (math.pi, 4, 0.95), (-math.pi / 2, 5, 0.75)]
    for k, (phi, length, lean) in enumerate(fangs):
        r = 1.6
        f1 = Part('fang_%d' % k, shaft[-1], pivot=(math.cos(phi) * r, math.sin(phi) * r, -1.0),
                  rot=(lean * math.sin(phi), -lean * math.cos(phi), 0))
        f1.cube((-0.5, -0.5, -length), (1, 1, length), CR, share='fang%d' % length)
        f2 = Part('fang_%db' % k, f1, pivot=(0, 0, -length),
                  rot=(-1.5 * math.sin(phi), 1.5 * math.cos(phi), 0))
        f2.cube((-0.5, -0.5, -3), (1, 1, 3), CR, share='fang_t%d' % k)

    # ---- tres hilos de sangre que cuelgan del coágulo y ondean
    for k in range(3):
        ang = k * 2.0944 + 0.4
        r1 = Part('rib_%d' % k, root, pivot=(math.cos(ang) * 1.8, math.sin(ang) * 1.8, 20), rot=(0, 0, ang))
        r1.cube((0, -1, 0), (1, 2, 6), LQ, share='rib_a')
        r2 = Part('rib_%db' % k, r1, pivot=(0, 0, 6))
        r2.cube((0, -1, 0), (1, 2, 5), LQ, share='rib_b')
        r3 = Part('rib_%dc' % k, r2, pivot=(0, 0, 5))
        r3.cube((0, -0.5, 0), (1, 1, 4), LQ, share='rib_c')
    return [root]


def main(write):
    run(dict(name='blood_lance', atlas=(128, 128), roots=build(), variants=['a'], tex={'a': 'blood_lance'},
             tex_dir=ROOT + '/src/main/resources/assets/heavenhell/textures/entity',
             java=ROOT + '/src/main/java/com/heavenhell/client/model/BloodLanceModel.java', out_dir=SCR,
             focus=(0, 0, -10), write=write, view=dict(dist=130.0, size=(520, 420), scale=5.2)))


if __name__ == '__main__':
    main('--write' in sys.argv)
