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
    """Lanza v3: limpia y elegante. Asta recta, aletas barridas hacia adelante, hoja de cristal en forma de hoja con
    nervadura brillante y tres gotas que orbitan la base de la hoja (la sangre que se junta)."""
    root = Part('lance')

    # asta recta de sangre coagulada, con una vena que brilla
    shaft_defs = [(3, 3, 6, 0, 0, 0), (3, 3, 6, 0, 0, 0), (3, 3, 6, 0, 0, 0), (3, 3, 6, 0, 0, 0), (3, 3, 4, 0, 0, 0)]
    shaft = chain('sh', root, (0, 0, 22), shaft_defs, SH, deco=crack_deco(11, 0.10))

    # pomo: gota de cristal que termina en punta hacia atras
    pom = Part('pommel', root, pivot=(0, 0, 22))
    pom.cube((-1.5, -1.5, 0), (3, 3, 2), CR, share='pom_a')
    pom2 = Part('pommel_tip', pom, pivot=(0, 0, 2))
    pom2.cube((-1.0, -1.0, 0), (2, 2, 2), CR, share='pom_b')
    pom3 = Part('pommel_pt', pom2, pivot=(0, 0, 2))
    pom3.cube((-0.5, -0.5, 0), (1, 1, 2), CR, share='pom_c')

    # anillos de cristal que abrazan el asta
    for seg, zl in ((1, 1.5), (3, 2.5)):
        ring = Part('band_%d' % seg, shaft[seg], pivot=(0, 0, -zl))
        ring.cube((-2.0, -2.0, -1.0), (4, 4, 1), CR, share='band')

    # aletas barridas hacia adelante, simetricas, tres tramos que se afinan
    fin_defs = [(6, 2, 2, 0.0), (6, 2, 2, 0.55), (5, 1, 2, 0.6), (3, 1, 1, 0.7)]
    for side in (1, -1):
        prev = shaft[-1]
        pv = (side * 1.0, 0, -1.5)
        for i, (length, th, wd, bend) in enumerate(fin_defs):
            part = Part('fin_%s%d' % ('r' if side > 0 else 'l', i), prev, pivot=pv, rot=(0, side * (bend if i else 0.25), 0))
            if side > 0:
                part.cube((0, -th / 2.0, -wd / 2.0), (length, th, wd), CR, share='fin%d' % i)
            else:
                part.cube((-length, -th / 2.0, -wd / 2.0), (length, th, wd), CR, share='fin%d' % i)
            prev = part
            pv = (side * length, 0, 0)

    # hoja en forma de hoja: ancha en el tercio medio, se cierra en punta, con nervadura central brillante
    blade_defs = [(3, 2, 4, 0, 0, 0), (5, 2, 4, 0, 0, 0), (7, 2, 4, 0, 0, 0), (7, 2, 5, 0, 0, 0), (6, 2, 5, 0, 0, 0),
                  (5, 2, 5, 0, 0, 0), (4, 2, 4, 0, 0, 0), (3, 2, 4, 0, 0, 0), (2, 2, 4, 0, 0, 0), (1, 2, 4, 0, 0, 0)]
    chain('bl', shaft[-1], (0, 0, -4), blade_defs, CR, deco=spine_deco, share='bl')

    # tres gotas orbitando la base de la hoja (se animan en setupAnim)
    for k in range(3):
        orb = Part('orbit_%d' % k, root, pivot=(0, 0, -6), rot=(0, 0, k * 2.0944))
        d = Part('drop_%d' % k, orb, pivot=(0, 0, 0))
        d.cube((4.0, -1.0, -1.0), (2, 2, 2), LQ, share='drop_a')
        t = Part('drop_%dt' % k, d, pivot=(0, 0, 0))
        t.cube((4.5, -0.5, 1.0), (1, 1, 2), LQ, share='drop_b')
    return [root]


def main(write):
    run(dict(name='blood_lance', atlas=(128, 128), roots=build(), variants=['a'], tex={'a': 'blood_lance'},
             tex_dir=ROOT + '/src/main/resources/assets/heavenhell/textures/entity',
             java=ROOT + '/src/main/java/com/heavenhell/client/model/BloodLanceModel.java', out_dir=SCR,
             focus=(0, 0, -10), write=write, view=dict(dist=130.0, size=(520, 420), scale=5.2)))


if __name__ == '__main__':
    main('--write' in sys.argv)
