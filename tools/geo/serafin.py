"""Serafin lancero: angel alto de armadura blanca y oro, yelmo sin cara, seis alas y una alabarda en cruz.
Sombreado duro de manhwa; plumas, puntas de armadura y faldones se recortan pixel por pixel.
Uso: python3 tools/geo/serafin.py <carpeta> [--gif]"""
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, 'tools')
from geckokit import Mat, Model  # noqa: E402


def cel(split):
    """Corte de sombra en diagonal, como en un panel entintado."""
    return lambda x, y, w, h, f: -1.5 if x + y * 0.8 > (w + h * 0.8) * split else (0.9 if x + y < 2 else 0)


IVORY = Mat([(108, 112, 150), (156, 160, 192), (204, 204, 222), (238, 236, 240), (255, 253, 248)], seed=101, noise=0.04, bevel=0.5, pat=cel(0.58))
GOLD = Mat([(96, 54, 30), (146, 92, 40), (198, 142, 58), (238, 194, 96), (255, 236, 164)], seed=103, noise=0.06, bevel=0.8, pat=cel(0.6))
SLATE = Mat([(14, 16, 34), (24, 30, 58), (40, 50, 88), (62, 76, 118), (92, 108, 152)], seed=105, noise=0.06, bevel=0.5, pat=cel(0.55))
LIGHT = Mat([(120, 190, 230), (170, 224, 248), (214, 246, 255), (240, 253, 255), (255, 255, 255)], seed=107, noise=0.02, bevel=0.1)

C = lambda h: tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
INK, SHADE, MID, WHITE, PURE = C('3a3660'), C('8c8cba'), C('cccce2'), C('f4f2f6'), C('ffffff')
G0, G1, G2, G3 = C('60361e'), C('c68e3a'), C('eec260'), C('ffeca4')
NAVY, NAVY2, CYAN = C('18203c'), C('2a345c'), C('d6f6ff')
S, O, I = 'easeInOutSine', 'easeOutQuad', 'easeInQuad'


def paste(img, glow, r, tile, lit=()):
    x, y, w, h = r
    for i in range(w):
        for j in range(h):
            p = tile.getpixel((i, j))
            img.putpixel((x + i, y + j), p)
            glow.putpixel((x + i, y + j), p if p in lit else (0, 0, 0, 0))


def sheet_plane(draw_fn, mirrored, lit=()):
    """Plano sin grosor con silueta recortada. draw_fn dibuja con la raiz a la izquierda."""
    def deco(img, glow, r, face):
        if face not in ('north', 'south'):
            return
        _, _, w, h = r
        tile = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        draw_fn(ImageDraw.Draw(tile), w, h)
        # La cara sur muestra u=0 del lado -x; la norte, del lado +x.
        if (face == 'north') != mirrored:
            tile = tile.transpose(Image.FLIP_LEFT_RIGHT)
        paste(img, glow, r, tile, lit)
    return deco


def wing_art(d, w, h):
    """Arco de hueso dorado arriba y plumas largas, cada una con su filo de tinta y su sombra."""
    arm = [(0, h * 0.62), (w * 0.22, h * 0.20), (w * 0.52, h * 0.03), (w * 0.80, h * 0.10), (w - 1, h * 0.34)]

    def on_arm(t):
        k = t * (len(arm) - 1)
        i = min(int(k), len(arm) - 2)
        f = k - i
        return (arm[i][0] + (arm[i + 1][0] - arm[i][0]) * f, arm[i][1] + (arm[i + 1][1] - arm[i][1]) * f)
    n = 9
    for i in range(n - 1, -1, -1):
        t = i / (n - 1)
        x0, y0 = on_arm(0.08 + t * 0.9)
        tip = (min(w - 1, w * 0.02 + w * 1.02 * t ** 0.9), min(h - 1, h * (0.80 + 0.19 * (1 - abs(t - 0.6)))))
        if i == n - 1:
            tip = (w - 1, h * 0.72)
        half = max(1.6, w * 0.055)
        d.polygon([(x0 - half, y0), (x0 + half, y0 + 1), (tip[0] + 0.4, tip[1] - h * 0.12), tip, (tip[0] - half * 1.3, tip[1] - h * 0.2)],
                  fill=WHITE if i % 2 == 0 else MID, outline=SHADE)
        d.line([(x0 + half * 0.4, y0 + 2), (tip[0] - 0.6, tip[1] - 2)], fill=SHADE if i % 2 == 0 else INK)
        d.point([tip, (tip[0] - 1, tip[1] - 1)], fill=INK)
    # Plumas cortas que tapan el arranque.
    for i in range(10):
        x, y = on_arm(i / 10 + 0.03)
        d.polygon([(x - 2, y), (x + 3, y), (x + 2, y + h * 0.20), (x, y + h * 0.27), (x - 1, y + h * 0.16)], fill=PURE, outline=MID)
    d.line(arm, fill=G1, width=2)
    d.line([(x, y - 1) for x, y in arm], fill=G3, width=1)
    for x, y in (arm[2], arm[3]):
        d.polygon([(x - 1, y), (x + 1, y - h * 0.12), (x + 2, y)], fill=G2, outline=G0)


def tabard_art(back):
    def draw(d, w, h):
        d.polygon([(0, 0), (w - 1, 0), (w - 1, h - 6), (w / 2, h - 1), (0, h - 6)], fill=WHITE)
        d.polygon([(w * 0.55, 0), (w - 1, 0), (w - 1, h - 6), (w / 2, h - 1)], fill=MID)
        d.line([(0, 0), (0, h - 6), (w / 2 - 0.5, h - 1), (w - 1, h - 6), (w - 1, 0)], fill=G1)
        d.line([(1, 0), (1, h - 7), (w / 2 - 0.5, h - 3), (w - 2, h - 7), (w - 2, 0)], fill=NAVY2)
        if not back:
            cx = w // 2
            d.line([(cx, 2), (cx, h - 6)], fill=G1)
            d.line([(cx - 2, 6), (cx + 2, 6)], fill=G2)
            d.polygon([(cx, 8), (cx + 2, 11), (cx, 14), (cx - 2, 11)], fill=NAVY, outline=G2)
            d.point((cx, 11), fill=CYAN)
        else:
            for k in (5, 10):
                d.line([(2, k), (w / 2 - 0.5, k + 3), (w - 3, k)], fill=SHADE)
    return draw


def blade_art(d, w, h):
    """Cabeza de alabarda en cruz: pica, hacha en media luna y gancho."""
    cx = w // 2
    d.polygon([(cx, 0), (cx + 3, 6), (cx + 1, 9), (cx + 1, h - 1), (cx - 1, h - 1), (cx - 1, 9), (cx - 3, 6)], fill=WHITE, outline=INK)
    d.line([(cx, 2), (cx, h - 3)], fill=CYAN)
    d.polygon([(cx + 1, 8), (w - 3, 4), (w - 1, 3), (w - 2, 10), (w - 1, 17), (w - 4, 20), (w - 3, 14), (cx + 1, 15)], fill=MID, outline=INK)
    d.line([(w - 3, 5), (w - 3, 10), (w - 3, 14)], fill=PURE)
    d.polygon([(cx - 1, 10), (2, 9), (0, 13), (4, 12), (cx - 1, 14)], fill=WHITE, outline=INK)
    d.polygon([(cx - 4, h - 7), (cx, h - 10), (cx + 4, h - 7), (cx, h - 3)], fill=G2, outline=G0)
    d.point((cx, h - 7), fill=CYAN)
    d.line([(cx + 2, 11), (cx + 5, 11)], fill=G2)


def spike_art(d, w, h):
    """Placa de hombro que sube en tres puntas."""
    pts = [(0, h - 1), (1, h // 2), (w * 0.45, h * 0.30), (w - 1, 0), (w * 0.72, h * 0.45), (w - 1, h * 0.42),
           (w * 0.70, h * 0.68), (w * 0.88, h - 2), (w * 0.4, h - 1)]
    d.polygon(pts, fill=WHITE, outline=G1)
    d.polygon([(w * 0.35, h - 2), (w * 0.55, h * 0.55), (w - 2, 2), (w * 0.62, h * 0.62), (w * 0.75, h - 2)], fill=MID)
    d.line([(1, h - 2), (w * 0.42, h * 0.45), (w - 2, 1)], fill=G3)


def breast(img, glow, r, face):
    x, y, w, h = r
    if face != 'north':
        return
    t = Image.new('RGBA', (w, h))
    d = ImageDraw.Draw(t)
    d.polygon([(0, 0), (w - 1, 0), (w - 1, h - 1), (0, h - 1)], fill=WHITE)
    d.polygon([(w // 2, 0), (w - 1, 0), (w - 1, h - 1), (w // 2, h - 1)], fill=MID)
    d.line([(0, 0), (w // 2 - 1, h - 3)], fill=G1)
    d.line([(w - 1, 0), (w // 2, h - 3)], fill=G1)
    d.line([(1, 0), (w // 2 - 1, h - 5)], fill=G3)
    d.line([(1, h - 2), (3, h - 1)], fill=SHADE)
    d.line([(w - 2, h - 2), (w - 4, h - 1)], fill=INK)
    d.polygon([(w // 2 - 1, 1), (w // 2, 1), (w // 2 + 1, 3), (w // 2, 5), (w // 2 - 1, 5), (w // 2 - 2, 3)], fill=CYAN, outline=G0)
    paste(img, glow, r, t, lit=(CYAN,))


def visor(img, glow, r, face):
    x, y, w, h = r
    if face != 'north':
        return
    t = Image.new('RGBA', (w, h))
    d = ImageDraw.Draw(t)
    d.rectangle([0, 0, w - 1, h - 1], fill=WHITE)
    d.polygon([(w // 2, 0), (w - 1, 0), (w - 1, h - 1), (w // 2, h - 1)], fill=MID)
    d.rectangle([0, 2, w - 1, 3], fill=NAVY)
    d.line([(w // 2 - 1, 2), (w // 2 - 1, h - 1)], fill=NAVY)
    d.line([(w // 2, 2), (w // 2, h - 1)], fill=NAVY)
    for i in (0, 1, w - 2, w - 1):
        d.point((i, 3), fill=CYAN)
    d.line([(0, 1), (w // 2 - 1, 0)], fill=G2)
    d.line([(w - 1, 1), (w // 2, 0)], fill=G1)
    d.line([(0, h - 3), (1, h - 1)], fill=SHADE)
    d.line([(w - 1, h - 3), (w - 2, h - 1)], fill=INK)
    paste(img, glow, r, t, lit=(CYAN,))


def trim(img, glow, r, face):
    x, y, w, h = r
    if face in ('up', 'down') or h < 2:
        return
    for i in range(w):
        img.putpixel((x + i, y), G2 if i < w * 0.6 else G1)
        img.putpixel((x + i, y + h - 1), G1 if i < w * 0.6 else G0)


def rot(*keys):
    return {'rot': list(keys)}


def build():
    m = Model('seraph_lancer', 256)
    m.bone('root', pivot=(0, 0, 0))
    body = m.bone('body', 'root', (0, 24, 0))
    body.cube((-3, 22, -2), (6, 3, 4), SLATE)
    body.cube((-4, 23, -2), (8, 2, 4), GOLD, inflate=0.2)
    body.cube((-1, 21, -2.6), (2, 4, 1), GOLD)
    front = m.bone('tabard', 'body', (0, 23, -2.6), (8, 0, 0))
    front.cube((-4, 5, -2.8), (8, 18, 0), IVORY, deco=sheet_plane(tabard_art(False), False, (CYAN,)))
    back = m.bone('tabard_back', 'body', (0, 23, 2.4), (-10, 0, 0))
    back.cube((-6, 2, 2.6), (12, 21, 0), IVORY, deco=sheet_plane(tabard_art(True), False))
    for side, s in ((1, 'r'), (-1, 'l')):
        flap = m.bone('flap_' + s, 'body', (4 * side, 24, 0), (0, 0, 14 * side))
        flap.cube((3 if side > 0 else -6, 16, -2), (3, 8, 4), IVORY, inflate=0.1, deco=trim)

    torso = m.bone('torso', 'body', (0, 25, 0))
    torso.cube((-3, 25, -2), (6, 4, 4), SLATE)
    torso.cube((-1, 25, -2.4), (2, 4, 1), GOLD)
    torso.cube((-5, 29, -3), (10, 8, 6), IVORY, deco=breast)
    torso.cube((-4, 36, -2), (8, 2, 5), GOLD, inflate=0.1)
    for side in (1, -1):
        torso.cube((0 if side > 0 else -5, 29, -3.4), (5, 1, 1), GOLD, inflate=-0.1)

    head = m.bone('head', 'torso', (0, 38, 0))
    head.cube((-2, 37, -1), (4, 2, 3), SLATE)
    head.cube((-3, 39, -3), (6, 7, 6), IVORY, deco=visor)
    head.cube((-1, 45, -3.5), (2, 3, 6), GOLD)
    head.cube((-0.5, 48, -2), (1, 2, 3), GOLD)
    for side, s in ((1, 'r'), (-1, 'l')):
        h1 = m.bone('crest_' + s, 'head', (3 * side, 43, 0), (0, 0, -24 * side))
        h1.cube((3 if side > 0 else -4, 42, -1), (1, 8, 2), GOLD, inflate=0.15)
        h2 = m.bone('crest2_' + s, 'crest_' + s, (3.5 * side, 50, 0), (0, 0, 34 * side))
        h2.cube((3 if side > 0 else -4, 50, -0.5), (1, 6, 1), IVORY, inflate=0.1)
    m.bone('orb', 'head', (0, 55, 0)).cube((-1.5, 53.5, -1.5), (3, 3, 3), LIGHT)

    # Tres pares de alas.
    for side, s in ((1, 'r'), (-1, 'l')):
        for tag, y, z, ang, w, h in (('a', 37, 3.2, 56, 34, 21), ('b', 33, 3.8, 6, 34, 17), ('c', 29, 3.4, -54, 26, 15)):
            wing = m.bone('wing_%s_%s' % (tag, s), 'torso', (2 * side, y, z), (0, -22 * side, -ang * side))
            x = 2 if side > 0 else -2 - w
            wing.cube((x, y - h * 0.62, z), (w, h, 0), IVORY, deco=sheet_plane(wing_art, side < 0))

    for side, s in ((1, 'r'), (-1, 'l')):
        arm = m.bone('arm_' + s, 'torso', (6 * side, 35, 0), (0, 0, 7 * side))
        ax = 5 if side > 0 else -8
        arm.cube((ax + (0.5 if side > 0 else -0.5), 27, -1.5), (3, 9, 3), SLATE, inflate=-0.1)
        arm.cube((ax, 33, -2.5), (3, 4, 5), IVORY, inflate=0.3, deco=trim)
        arm.cube((ax - (0 if side > 0 else 1), 36, -3), (4, 2, 6), GOLD, inflate=0.1)
        sp = m.bone('pauldron_' + s, 'arm_' + s, (6 * side, 37, 0), (0, -8 * side, 0))
        x = 5 if side > 0 else -16
        sp.cube((x, 35, -2.8), (11, 10, 0), IVORY, deco=sheet_plane(spike_art, side < 0))
        sp.cube((x + (0 if side > 0 else 1), 34, 2.4), (10, 9, 0), IVORY, deco=sheet_plane(spike_art, side < 0))
        fore = m.bone('fore_' + s, 'arm_' + s, (6.5 * side, 27, 0))
        fore.cube((ax, 20, -2), (3, 7, 4), IVORY, inflate=0.25, deco=trim)
        fore.cube((ax + (2 if side > 0 else 0), 25, 1), (1, 5, 1), GOLD)
        fore.cube((ax + 0.5, 17, -1.5), (2, 3, 3), GOLD)

        leg = m.bone('leg_' + s, 'body', (2.2 * side, 23, 0), (0, 0, 2 * side))
        lx = 0.5 if side > 0 else -3.5
        leg.cube((lx, 13, -1.5), (3, 10, 3), SLATE)
        leg.cube((lx, 15, -2), (3, 6, 1), IVORY, inflate=0.2, deco=trim)
        shin = m.bone('shin_' + s, 'leg_' + s, (2 * side, 13, 0))
        shin.cube((lx, 3, -1.5), (3, 10, 3), IVORY, inflate=0.2, deco=trim)
        shin.cube((lx + 0.5, 11, -2.8), (2, 5, 1), GOLD, inflate=0.15)
        shin.cube((lx + (2.6 if side > 0 else -0.6), 6, -0.5), (1, 7, 2), IVORY)
        shin.cube((lx, 0, -3), (3, 3, 5), IVORY, inflate=0.15, deco=trim)
        shin.cube((lx + 1, 0, -5.5), (1, 2, 3), GOLD)

    spear = m.bone('spear', 'fore_r', (6.5, 18, 0), (-6, 0, -6))
    spear.cube((6, -4, -0.5), (1, 50, 1), SLATE, inflate=0.15)
    for y in (-4, 4, 26, 45):
        spear.cube((6, y, -0.5), (1, 2, 1), GOLD, inflate=0.5)
    spear.cube((5.5, -9, -1), (2, 5, 2), GOLD, inflate=-0.2)
    spear.cube((-1.5, 46, 0), (16, 24, 0), IVORY, deco=sheet_plane(blade_art, False, (CYAN,)))
    animations(m)
    return m


def wings(*keys):
    """(t, alzar, adelantar[, easing]) para las seis alas; las de abajo se mueven al reves."""
    out = {}
    for side, s in ((1, 'r'), (-1, 'l')):
        for tag, up, fw in (('a', 1.0, 1.0), ('b', 0.6, 0.8), ('c', -0.5, 0.6)):
            out['wing_%s_%s' % (tag, s)] = rot(*[(t, (0, f * fw * side, u * up * side), *e) for t, u, f, *e in keys])
    return out


def animations(m):
    hold = dict(arm_r=(14, 0, 36), fore_r=(34, 0, 0))
    m.anim('idle', 3.6, True,
           body={'pos': [(0, (0, 1, 0)), (1.8, (0, 2.6, 0), S), (3.6, (0, 1, 0), S)]},
           head=rot((0, (0, 0, 0)), (1.8, (-4, 0, 0), S), (3.6, (0, 0, 0), S)),
           arm_r=rot((0, hold['arm_r'])), fore_r=rot((0, hold['fore_r'])), spear=rot((0, (-44, 0, -30))),
           arm_l=rot((0, (4, 0, -6)), (1.8, (8, 0, -12), S), (3.6, (4, 0, -6), S)),
           leg_l=rot((0, (10, 0, 0))), shin_l=rot((0, (-22, 0, 0))),
           orb={'pos': [(0, (0, 0, 0)), (1.8, (0, 1.5, 0), S), (3.6, (0, 0, 0), S)], 'rot': [(0, (0, 0, 0)), (3.6, (0, 180, 0))]},
           tabard_back=rot((0, (0, 0, 0)), (1.8, (-8, 0, 0), S), (3.6, (0, 0, 0), S)),
           **wings((0, 0, 0), (1.8, 9, 12, S), (3.6, 0, 0, S)))
    step = lambda a, b: rot((0, (a, 0, 0)), (0.6, (b, 0, 0), S), (1.2, (a, 0, 0), S))
    m.anim('walk', 1.2, True,
           torso=rot((0, (-4, 5, 0)), (0.6, (-4, -5, 0), S), (1.2, (-4, 5, 0), S)),
           leg_r=step(26, -24), leg_l=step(-24, 26), shin_r=rot((0, (0, 0, 0)), (0.3, (-34, 0, 0), S), (0.6, (0, 0, 0), S), (1.2, (0, 0, 0))),
           shin_l=rot((0, (0, 0, 0)), (0.6, (0, 0, 0)), (0.9, (-34, 0, 0), S), (1.2, (0, 0, 0), S)),
           arm_r=rot((0, hold['arm_r'])), fore_r=rot((0, hold['fore_r'])), spear=rot((0, (-44, 0, -30))), arm_l=step(-20, 22),
           tabard=step(-6, 8), tabard_back=rot((0, (-12, 0, 0)), (0.6, (-20, 0, 0), S), (1.2, (-12, 0, 0), S)),
           **wings((0, 0, 0), (0.6, 5, 6, S), (1.2, 0, 0, S)))
    m.anim('slash', 1.3, False,
           torso=rot((0, (0, 0, 0)), (0.32, (6, -54, 0), O), (0.45, (-14, 42, 0), I), (0.68, (12, 58, 0), O), (0.85, (-30, -16, 0), I), (1.3, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.32, (0, 40, 0), O), (0.45, (8, -28, 0), I), (0.68, (0, -38, 0), O), (0.85, (14, 10, 0), I), (1.3, (0, 0, 0), S)),
           arm_r=rot((0, hold['arm_r']), (0.32, (84, 0, 70), O), (0.45, (84, -20, -40), I), (0.68, (176, 0, 14), O), (0.85, (46, 0, 0), I), (1.3, hold['arm_r'], S)),
           fore_r=rot((0, hold['fore_r']), (0.32, (14, 0, 0), O), (0.45, (4, 0, 0), I), (0.68, (30, 0, 0), O), (0.85, (0, 0, 0), I), (1.3, hold['fore_r'], S)),
           spear=rot((0, (-44, 0, -30)), (0.32, (0, 0, -74), O), (0.45, (0, 0, 40), I), (0.68, (-16, 0, 0), O), (0.85, (-30, 0, 0), I), (1.3, (-44, 0, -30), S)),
           arm_l=rot((0, (4, 0, -6)), (0.45, (50, 0, -70), O), (0.85, (-40, 0, -30), O), (1.3, (4, 0, -6), S)),
           leg_r=rot((0, (0, 0, 0)), (0.45, (34, 0, 0), O), (0.85, (-24, 0, 0), O), (1.3, (0, 0, 0), S)),
           leg_l=rot((0, (10, 0, 0)), (0.45, (-22, 0, 0), O), (0.85, (38, 0, 0), O), (1.3, (10, 0, 0), S)),
           **wings((0, 0, 0), (0.32, -14, -10, O), (0.45, 16, 30, I), (0.68, 26, -14, O), (0.85, -20, 40, I), (1.3, 0, 0, S)))
    m.anim('dash', 1.5, False,
           body={'pos': [(0, (0, 1, 0)), (0.75, (0, 5, 4), O), (0.95, (0, 1, -4), I), (1.3, (0, 1, -2)), (1.5, (0, 1, 0), S)]},
           torso=rot((0, (0, 0, 0)), (0.75, (14, -40, 0), O), (0.95, (-42, 24, 0), I), (1.3, (-42, 24, 0)), (1.5, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.75, (-8, 32, 0), O), (0.95, (36, -20, 0), I), (1.3, (36, -20, 0)), (1.5, (0, 0, 0), S)),
           arm_r=rot((0, hold['arm_r']), (0.75, (-34, 0, 40), O), (0.95, (128, -20, 0), I), (1.3, (124, -20, 0)), (1.5, hold['arm_r'], S)),
           fore_r=rot((0, hold['fore_r']), (0.75, (80, 0, 0), O), (0.95, (0, 0, 0), I), (1.3, (0, 0, 0)), (1.5, hold['fore_r'], S)),
           spear=rot((0, (-44, 0, -30)), (0.75, (-130, 0, 0), O), (0.95, (-176, 0, 0), I), (1.3, (-176, 0, 0)), (1.5, (-44, 0, -30), S)),
           leg_r=rot((0, (0, 0, 0)), (0.95, (-50, 0, 0), I), (1.5, (0, 0, 0), S)),
           leg_l=rot((0, (10, 0, 0)), (0.95, (60, 0, 0), I), (1.5, (10, 0, 0), S)),
           shin_l=rot((0, (-22, 0, 0)), (0.95, (-60, 0, 0), I), (1.5, (-22, 0, 0), S)),
           tabard_back=rot((0, (0, 0, 0)), (0.95, (-60, 0, 0), O), (1.3, (-50, 0, 0)), (1.5, (0, 0, 0), S)),
           **wings((0, 0, 0), (0.75, 30, -16, O), (0.95, -6, -54, I), (1.3, -6, -48), (1.5, 0, 0, S)))
    m.anim('parry', 1.5, False,
           torso=rot((0, (0, 0, 0)), (0.2, (4, 16, 0), O), (1.3, (4, 16, 0)), (1.5, (0, 0, 0), S)),
           arm_r=rot((0, hold['arm_r']), (0.2, (66, -34, 0), O), (1.3, (66, -34, 0)), (1.5, hold['arm_r'], S)),
           fore_r=rot((0, hold['fore_r']), (0.2, (48, 0, -20), O), (1.3, (48, 0, -20)), (1.5, hold['fore_r'], S)),
           spear=rot((0, (-44, 0, -30)), (0.2, (-112, 0, -62), O), (1.3, (-112, 0, -62)), (1.5, (-44, 0, -30), S)),
           **wings((0, 0, 0), (0.25, -14, 74, O), (1.3, -14, 74), (1.5, 0, 0, S)))

    # Plumas: recoge las alas y las abre de golpe (salen a los 0.9 s).
    m.anim('feathers', 1.6, False,
           body={'pos': [(0, (0, 1, 0)), (0.75, (0, 6, 0), O), (0.9, (0, 7, 1)), (1.6, (0, 1, 0), S)]},
           torso=rot((0, (0, 0, 0)), (0.75, (-18, 0, 0), O), (0.9, (20, 0, 0), I), (1.6, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.75, (14, 0, 0), O), (0.9, (-14, 0, 0), I), (1.6, (0, 0, 0), S)),
           arm_r=rot((0, hold['arm_r']), (0.75, (30, 0, 20), O), (0.9, (-20, 0, 60), I), (1.6, hold['arm_r'], S)),
           fore_r=rot((0, hold['fore_r'])), spear=rot((0, (-44, 0, -30))),
           arm_l=rot((0, (4, 0, -6)), (0.75, (60, 30, -10), O), (0.9, (-10, 0, -80), I), (1.6, (4, 0, -6), S)),
           **wings((0, 0, 0), (0.75, -16, 66, O), (0.9, 18, -40, I), (1.2, 14, -34), (1.6, 0, 0, S)))
    # Sentencia: alza la alabarda y la clava (1.0 s); las espadas de luz brotan en linea.
    m.anim('verdict', 2.0, False,
           body={'pos': [(0, (0, 1, 0)), (0.8, (0, 6, 0), O), (1.0, (0, -5, 0), I), (1.6, (0, -5, 0)), (2.0, (0, 1, 0), S)]},
           torso=rot((0, (0, 0, 0)), (0.8, (16, 0, 0), O), (1.0, (-30, 0, 0), I), (1.6, (-28, 0, 0)), (2.0, (0, 0, 0), S)),
           head=rot((0, (0, 0, 0)), (0.8, (10, 0, 0), O), (1.0, (18, 0, 0), I), (2.0, (0, 0, 0), S)),
           arm_r=rot((0, hold['arm_r']), (0.8, (170, 0, 8), O), (1.0, (50, 0, 0), I), (1.6, (50, 0, 0)), (2.0, hold['arm_r'], S)),
           fore_r=rot((0, hold['fore_r']), (0.8, (10, 0, 0), O), (1.0, (20, 0, 0), I), (2.0, hold['fore_r'], S)),
           spear=rot((0, (-44, 0, -30)), (0.8, (10, 0, 0), O), (1.0, (112, 0, 0), I), (1.6, (112, 0, 0)), (2.0, (-44, 0, -30), S)),
           arm_l=rot((0, (4, 0, -6)), (0.8, (150, 0, -20), O), (1.0, (56, 20, 0), I), (2.0, (4, 0, -6), S)),
           leg_r=rot((0, (0, 0, 0)), (1.0, (50, 0, 0), I), (1.6, (50, 0, 0)), (2.0, (0, 0, 0), S)),
           shin_r=rot((0, (0, 0, 0)), (1.0, (-70, 0, 0), I), (1.6, (-70, 0, 0)), (2.0, (0, 0, 0), S)),
           **wings((0, 0, 0), (0.8, -10, 34, O), (1.0, 10, -30, I), (1.6, 8, -24), (2.0, 0, 0, S)))


if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    m = build()
    img, glow = m.export(glow_mats=(LIGHT,))
    m.sheet(img, glow, os.path.join(out, 'serafin.png'),
            views=(('idle', 0.0, 0.0), ('idle', 0.0, 0.6), ('idle', 0.0, 3.14), ('dash', 1.0, 0.7)),
            scale=6.0, focus=(0, 34, 0), size=(520, 540))
    if '--gif' in sys.argv:
        m.gif(img, glow, os.path.join(out, 'serafin.gif'), ['idle', 'walk', 'slash', 'dash', 'feathers', 'verdict'], scale=4.4, focus=(0, 31, -2), size=(360, 360))
    print(m.width, m.height)
