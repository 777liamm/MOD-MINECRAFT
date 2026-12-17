"""Formas de sombra del Monarca: sabueso (rápido), coloso (osos de sombra, pesado) y avispa (voladora).
Cada una con su silueta y su color de venas: la idea es que no sean 'el mismo perro con otro tamaño'."""
import math, os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from mobkit import Mat, Part, run
from mobs.herald import pat_plate, M

ROOT = '/home/claude/mod-minecraft'
SCR = '/tmp/claude-0/-home-claude/de2fcf1a-3108-55d1-a8f2-ca6d049b8baa/scratchpad/shadow_forms'
TEX = ROOT + '/src/main/resources/assets/heavenhell/textures/entity'
JAVA = ROOT + '/src/main/java/com/heavenhell/client/model/'
SH = [(8, 8, 14), (16, 16, 26), (28, 26, 42), (46, 42, 64), (68, 62, 90)]
IRN = [(10, 10, 16), (22, 22, 34), (38, 38, 54), (62, 60, 82), (92, 88, 116)]
CHI = [(6, 8, 14), (12, 16, 26), (22, 28, 44), (36, 46, 68), (58, 72, 100)]
VIO = (176, 126, 255)
EMB = (214, 84, 124)
ICE = (120, 205, 255)


def fur(x, y, w, h, face):
    s = 0.0
    if (x * 3 + y * 5) % 7 == 0:
        s += 0.6
    if (x + y * 2) % 5 == 0:
        s -= 0.7
    return s


def scale_pat(x, y, w, h, face):
    return -0.8 if (x + (y % 2) * 2) % 4 == 0 else (0.5 if (x * 2 + y) % 6 == 0 else 0.0)


def veins(color, glow, seed=0, density=3):
    """Líneas que brillan sobre el cuerpo, como las grietas de luz de las sombras del anime."""
    def deco(put, size):
        w, h, d = size
        for face, (fw, fh) in (('up', (w, d)), ('east', (d, h)), ('west', (d, h)), ('north', (w, h)), ('south', (w, h))):
            for y in range(fh):
                x = int((fw - 1) * (0.5 + 0.5 * math.sin(y * 0.9 + seed + (1 if face in ('east', 'north') else 2))))
                if (y + seed) % density != 2:
                    put(face, x % fw, y, color, glow)
                    if (y + seed) % 4 == 0 and fw > 3:
                        put(face, (x + 1) % fw, y, color, glow)
    return deco


def eyes(color, y=1, xs=(1, 4), extra=None):
    def deco(put, size):
        for x in xs:
            put('north', x, y, color, color)
        if extra:
            for x, yy in extra:
                put('north', x, yy, color, color)
    return deco


FUR = M(SH, fur, seed=51, noise=0.35)
FUR2 = M(SH, fur, seed=52, noise=0.35)
CLAW = Mat([(30, 28, 44), (60, 56, 84), (96, 90, 126), (140, 132, 170), (190, 182, 212)], None, seed=53, noise=0.1)
PLATE = M(IRN, pat_plate, seed=54)
CHITIN = M(CHI, scale_pat, seed=55, noise=0.3)
WING = Mat([(14, 20, 34), (26, 38, 62), (44, 64, 98), (72, 100, 140), (110, 142, 182)], None, seed=56, noise=0.25,
           cut=lambda x, y, w, h, f: x > w - 4 and ((y * 3 + x) % 4 == 0))


# ---------------------------------------------------------------- sabueso
def hound():
    body = Part('body', pivot=(0, 13, 0))
    body.cube((-3.5, -3, -6), (7, 6, 12), FUR, deco=veins(VIO, VIO, 1))
    for i in range(4):
        sp = Part('spike_%d' % i, body, pivot=(0, -3, -4.5 + i * 3), rot=(-0.4, 0, 0))
        sp.cube((-0.5, -3, -1), (1, 3, 2), CLAW, share='spk%d' % (3 - i % 2))
    head = Part('head', body, pivot=(0, -1, -6))
    head.cube((-3, -3, -4), (6, 6, 5), FUR2, deco=eyes(VIO, 2, (0, 4), [(1, 3), (4, 3)]))
    head.cube((-2, 0, -8), (4, 2, 4), FUR2, share='snout')
    jaw = Part('jaw', head, pivot=(0, 2, -4))
    jaw.cube((-2, 0, -4), (4, 1, 4), FUR, share='jaw')
    for s, side in ((1, 'l'), (-1, 'r')):
        ear = Part('ear_' + side, head, pivot=(2 * s, -3, 0), rot=(0.5, 0, 0.3 * s))
        ear.cube((-1, -3, -1), (2, 3, 1), FUR, share='ear', mirror=(s < 0))
    tail = Part('tail', body, pivot=(0, -2, 6), rot=(0.8, 0, 0))
    tail.cube((-1, 0, -1), (2, 8, 2), FUR2, share='tail', deco=veins(VIO, VIO, 4, 4))
    legs = []
    for z, tag in ((-4.4, 'f'), (4.4, 'b')):
        for s, side in ((-1, 'r'), (1, 'l')):
            leg = Part('leg_%s%s' % (tag, side), pivot=(3.2 * s, 15, z))
            leg.cube((-1.5, 0, -1.5), (3, 5, 3), FUR, share='hleg')
            sh = Part('shin_%s%s' % (tag, side), leg, pivot=(0, 5, 0))
            sh.cube((-1, 0, -1), (2, 4, 2), FUR2, share='hshin')
            sh.cube((-2, 3, -3), (4, 1, 4), CLAW, share='paw')
            legs.append(leg)
    return [body] + legs


# ---------------------------------------------------------------- coloso
def brute():
    body = Part('body', pivot=(0, 10, 0))
    body.cube((-6, -6, -7), (12, 11, 14), FUR, deco=veins(EMB, EMB, 2, 3))
    hump = Part('hump', body, pivot=(0, -6, -3), rot=(0.1, 0, 0))
    hump.cube((-7, -4, -4), (14, 5, 8), FUR2, share='hump')
    for i in range(3):
        pl = Part('plate_%d' % i, body, pivot=(0, -7, -3 + i * 4), rot=(-0.12, 0, 0))
        pl.cube((-5.5 + i * 0.5, -2, -2), (11 - i, 2, 4), PLATE, share='plate%d' % i)
    for s, side in ((1, 'l'), (-1, 'r')):
        for k in range(2):
            sp = Part('shspike_%s%d' % (side, k), body, pivot=(6.5 * s, -6 + k * 3, -4), rot=(0, 0, 0.6 * s))
            sp.cube((-0.5, -4, -1), (1, 4, 2), CLAW, share='shsp')
    head = Part('head', body, pivot=(0, -3, -8))
    head.cube((-4, -4, -5), (8, 7, 6), FUR2, deco=eyes(EMB, 3, (1, 5)))
    head.cube((-2.5, 0, -9), (5, 3, 4), FUR, share='bsnout')
    for s, side in ((1, 'l'), (-1, 'r')):
        ear = Part('ear_' + side, head, pivot=(4 * s, -4, -1))
        ear.cube((-1.5, -2, -1), (3, 2, 2), FUR, share='bear')
        tk = Part('tusk_' + side, head, pivot=(2 * s, 3, -8), rot=(-0.5, 0, 0.1 * s))
        tk.cube((-0.5, -3, -0.5), (1, 3, 1), CLAW, share='tusk')
    legs = []
    for z, tag in ((-5.5, 'f'), (5.5, 'b')):
        for s, side in ((-1, 'r'), (1, 'l')):
            if tag == 'f':
                leg = Part('leg_%s%s' % (tag, side), pivot=(7.5 * s, 6, z))
                leg.cube((-2.5, 0, -2.5), (5, 9, 5), FUR, share='farm', deco=veins(EMB, EMB, 3, 4))
                fo = Part('shin_%s%s' % (tag, side), leg, pivot=(0, 9, 0))
                fo.cube((-2.5, 0, -2.5), (5, 9, 5), FUR2, share='ffore')
                for c in (-1.5, 0.0, 1.5):
                    fo.cube((c - 0.5, 7, -3.5), (1, 2, 2), CLAW, share='claw')
            else:
                leg = Part('leg_%s%s' % (tag, side), pivot=(5.5 * s, 12, z))
                leg.cube((-3, 0, -3), (6, 6, 6), FUR, share='hthigh')
                fo = Part('shin_%s%s' % (tag, side), leg, pivot=(0, 6, 0))
                fo.cube((-2.5, 0, -2.5), (5, 6, 5), FUR2, share='hshin2')
            legs.append(leg)
    return [body] + legs


# ---------------------------------------------------------------- avispa
def wasp():
    body = Part('body', pivot=(0, 12, 0))
    body.cube((-2.5, -2.5, -3), (5, 5, 6), CHITIN, deco=veins(ICE, ICE, 5, 3))
    ab = Part('abdomen', body, pivot=(0, 0, 3), rot=(0.5, 0, 0))
    ab.cube((-2, -2, 0), (4, 4, 7), CHITIN, share='ab1', deco=veins(ICE, ICE, 2, 4))
    ab2 = Part('tail', ab, pivot=(0, 0, 7), rot=(0.45, 0, 0))
    ab2.cube((-1.5, -1.5, 0), (3, 3, 5), CHITIN, share='ab2')
    st = Part('stinger', ab2, pivot=(0, 0, 5), rot=(0.3, 0, 0))
    st.cube((-0.5, -0.5, 0), (1, 1, 5), CLAW, share='sting')
    head = Part('head', body, pivot=(0, -0.5, -3))
    head.cube((-2, -2, -4), (4, 4, 4), CHITIN, share='whead', deco=eyes(ICE, 1, (0, 3), [(0, 2), (3, 2)]))
    for s, side in ((1, 'l'), (-1, 'r')):
        md = Part('mand_' + side, head, pivot=(1 * s, 1.5, -4), rot=(0, -0.5 * s, 0))
        md.cube((-0.5, 0, -3), (1, 1, 3), CLAW, share='mandb')
        an = Part('antenna_' + side, head, pivot=(1 * s, -2, -3), rot=(-0.9, 0, 0.3 * s))
        an.cube((-0.5, -5, -0.5), (1, 5, 1), CLAW, share='ant')
        w1 = Part('wing_' + side, body, pivot=(2 * s, -2.5, -1), rot=(0, 0, -0.5 * s))
        w1.cube((0 if s > 0 else -10, -0.5, -1.5), (10, 1, 5), WING, share='wing', mirror=(s < 0))
        w2 = Part('wing2_' + side, body, pivot=(2 * s, -2.2, 1.5), rot=(0, 0, -0.4 * s))
        w2.cube((0 if s > 0 else -7, -0.5, -1), (7, 1, 4), WING, share='wing2', mirror=(s < 0))
    legs = []
    for z, tag in ((-1.5, 'f'), (1.5, 'b')):
        for s, side in ((-1, 'r'), (1, 'l')):
            lg = Part('leg_%s%s' % (tag, side), body, pivot=(2 * s, 2.5, z), rot=(0.4 if tag == 'f' else -0.2, 0, 0.5 * s))
            lg.cube((-0.5, 0, -0.5), (1, 5, 1), CHITIN, share='wleg')
            lo = Part('shin_%s%s' % (tag, side), lg, pivot=(0, 5, 0), rot=(0, 0, -0.9 * s))
            lo.cube((-0.5, 0, -0.5), (1, 4, 1), CLAW, share='wshin')
    return [body]


SPECS = {
    'hound': dict(atlas=(64, 64), roots=hound, tex='shadow_hound', java='ShadowHoundModel.java', focus=(0, 14, 0), view=dict(dist=36.0, size=(420, 420), scale=11.0)),
    'brute': dict(atlas=(128, 128), roots=brute, tex='shadow_brute', java='ShadowBruteModel.java', focus=(0, 12, 0), view=dict(dist=56.0, size=(420, 420), scale=8.5)),
    'wasp': dict(atlas=(64, 64), roots=wasp, tex='shadow_wasp', java='ShadowWaspModel.java', focus=(0, 12, 0), view=dict(dist=36.0, size=(420, 420), scale=11.0)),
}


def main(which, write):
    s = SPECS[which]
    run(dict(name='shadow_' + which, atlas=s['atlas'], roots=s['roots'](), variants=['a'], tex={'a': s['tex']}, tex_dir=TEX,
             java=JAVA + s['java'], out_dir=SCR, focus=s['focus'], write=write, view=s['view']))


if __name__ == '__main__':
    names = [a for a in sys.argv[1:] if not a.startswith('--')] or list(SPECS)
    for n in names:
        main(n, '--write' in sys.argv)
