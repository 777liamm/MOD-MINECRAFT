"""Soldado y caballero de sombra: siluetas con capucha rota / armadura negra, ojos que brillan."""
import math, os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat, Part, run
from mobs.herald import pat_cloth, pat_plate, M

ROOT = '/home/claude/mod-minecraft'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/shadow'
SH = [(8, 8, 14), (16, 16, 26), (28, 26, 42), (46, 42, 64), (68, 62, 90)]
IRN = [(10, 10, 16), (22, 22, 34), (38, 38, 54), (62, 60, 82), (92, 88, 116)]
EYE = (176, 126, 255)


def cut_rag(x, y, w, h, face):
    if h < 6 or y < h - 3:
        return False
    return ((x * 5 + y * 7) % 6) < (y - (h - 3)) * 2 + 1 and x % 2 == 1


def wrap(x, y, w, h, face):
    return -0.6 if (y % 4 == 0) else (0.4 if (x + y) % 7 == 0 else 0.0)


CLOTH = {'soldier': M(SH, pat_cloth, seed=41), 'knight': M(SH, pat_cloth, seed=41)}
RAG = {'soldier': Mat(SH, pat_cloth, seed=42, cut=cut_rag), 'knight': Mat(SH, pat_cloth, seed=42, cut=cut_rag)}
WRAP = {'soldier': M(SH, wrap, seed=43), 'knight': M(SH, wrap, seed=43)}
PLATE = {'soldier': M(IRN, pat_plate, seed=44), 'knight': M(IRN, pat_plate, seed=44)}
TRIM = {'soldier': M(SH, None, seed=45), 'knight': Mat([(20, 18, 34), (40, 34, 70), (70, 56, 120), (110, 84, 176), (160, 126, 230)], None, seed=45, noise=0.15)}


def eyes_hood(put, size):
    for x in (1, 2, 5, 6):
        put('north', x, 4, EYE, EYE)
    for x in (1, 6):
        put('north', x, 5, (110, 76, 180), EYE)


def eyes_visor(put, size):
    for x in range(1, 7):
        put('north', x, 4, EYE, EYE)
    for y in range(2, 8):
        put('north', 3, y, (20, 20, 30))
        put('north', 4, y, (16, 16, 24))
    put('north', 3, 4, EYE, EYE)
    put('north', 4, 4, EYE, EYE)


def build():
    head = Part('head')
    head.cube((-4, -8, -4), (8, 8, 8), CLOTH, deco={'soldier': eyes_hood, 'knight': eyes_visor})
    # soldado: capucha con punta caída
    head.cube((-4.5, -8.5, -4.5), (9, 4, 9), RAG, only='soldier', share='hood_top')
    head.cube((-5, -1, -3), (10, 3, 6), RAG, only='soldier', share='cowl')
    # caballero: yelmo con cuernos y cresta
    head.cube((-4.5, -9, -4.5), (9, 3, 9), PLATE, only='knight', share='helm_top')
    head.cube((-4.5, -5.5, -4.5), (9, 1, 9), TRIM, only='knight', share='helm_band')
    for s, side in ((1, 'l'), (-1, 'r')):
        hn = Part('horn_' + side, head, pivot=(4 * s, -7, 0), rot=(0, 0, 0.8 * s), only='knight')
        hn.cube((-1, -4, -1), (2, 4, 2), PLATE, share='horn_a', mirror=(s < 0))
        h2 = Part('horn2_' + side, hn, pivot=(0, -4, 0), rot=(-0.2, 0, -0.9 * s), only='knight')
        h2.cube((-0.5, -4, -0.5), (1, 4, 1), PLATE, share='horn_b', mirror=(s < 0))
    cr = Part('crest', head, pivot=(0, -9, 3), rot=(0.4, 0, 0), only='knight')
    cr.cube((-0.5, -4, -3), (1, 4, 6), TRIM, share='crest')
    Part('hat', None)
    hat = Part('hat')

    body = Part('body')
    body.cube((-4, 0, -2), (8, 12, 4), CLOTH)
    body.cube((-4.5, 8, -2.5), (9, 2, 5), WRAP, share='sash', only='soldier')
    # soldado: harapos que cuelgan
    for k, (x, ln) in enumerate(((-3.5, 9), (-1, 12), (1.5, 10), (3.5, 8))):
        rg = Part('rag_%d' % k, body, pivot=(x, 11, 2.2), rot=(0.12 + 0.03 * k, 0, 0), only='soldier')
        rg.cube((-1.5, 0, 0), (3, ln, 1), RAG, share='rag%d' % ln)
    # caballero: peto, faldón y capa
    body.cube((-4.5, 0.2, -3), (9, 7, 1), PLATE, only='knight', share='cuirass')
    body.cube((-1, 0.6, -3.5), (2, 6, 1), TRIM, only='knight', share='ridge')
    body.cube((-4.5, 7.5, -2.8), (9, 3, 1), PLATE, only='knight', share='tasset')
    body.cube((-4.5, 0.2, 2), (9, 8, 1), PLATE, only='knight', share='backplate')
    body.cube((-5, -1, -3), (10, 2, 6), PLATE, only='knight', share='gorget')
    cp = Part('cape', body, pivot=(0, 1, 3), rot=(0.12, 0, 0), only='knight')
    cp.cube((-4.5, 0, 0), (9, 9, 1), CLOTH, share='cape_a')
    cp2 = Part('cape2', cp, pivot=(0, 9, 0), rot=(0.12, 0, 0), only='knight')
    cp2.cube((-4, 0, 0), (8, 8, 1), RAG, share='cape_b')

    arms = []
    for s, name in ((-1, 'right_arm'), (1, 'left_arm')):
        arm = Part(name, pivot=(5 * s, 2, 0))
        arm.cube((-3 if s < 0 else -1, -2, -2), (4, 12, 4), CLOTH, share='arm')
        arm.cube((-3.5 if s < 0 else -1.5, 5, -2.5), (5, 3, 5), WRAP, only='soldier', share='arm_wrap')
        arm.cube((-3.5 if s < 0 else -1.5, 4, -2.5), (5, 5, 5), PLATE, only='knight', share='vambrace')
        ps = Part('pauld_' + name, arm, pivot=((-1 if s < 0 else 1), -2, 0), rot=(0, 0, 0.3 * s), only='knight')
        for k, (w_, yy) in enumerate(((6, -3), (7, -1.6), (8, -0.2))):
            ps.cube((-w_ / 2.0, yy, -(w_ + 1) / 2.0), (w_, 2, w_ + 1), PLATE, share='pauld%d' % k)
        arms.append(arm)
    legs = []
    for s, name in ((-1, 'right_leg'), (1, 'left_leg')):
        leg = Part(name, pivot=(1.9 * s, 12, 0))
        leg.cube((-2, 0, -2), (4, 12, 4), CLOTH, share='leg')
        leg.cube((-2.5, 7, -2.5), (5, 5, 5), WRAP, only='soldier', share='leg_wrap')
        leg.cube((-2.5, 6, -2.5), (5, 6, 5), PLATE, only='knight', share='greave')
        leg.cube((-2.5, 3, -3), (5, 3, 1), TRIM, only='knight', share='kneecap')
        legs.append(leg)
    return [head, hat, body] + arms + legs


def main(write=True):
    roots = build()
    # evita el segundo 'hat' creado en la construcción
    seen = set(); uniq = []
    for r in roots:
        if r.name in seen:
            continue
        seen.add(r.name); uniq.append(r)
    run(dict(name='shadow', atlas=(128, 128), roots=uniq, variants=['soldier', 'knight'],
             tex={'soldier': 'shadow_soldier', 'knight': 'shadow_knight'},
             tex_dir=ROOT + '/src/main/resources/assets/heavenhell/textures/entity',
             java=ROOT + '/src/main/java/com/heavenhell/client/model/ShadowSoldierLayer.java', out_dir=SCR,
             focus=(0, 10, 0), write=write, view=dict(dist=80.0, size=(420, 600), scale=12.0)))


if __name__ == '__main__':
    main(write='--write' in sys.argv)
