"""Arte de los despertados: interfaz plata y turquesa, armas de mana, iconos y texturas de hechizos.
Uso: python3 tools/despertados.py <carpeta de vista previa>"""
import colorsys
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), 'items'))
from pixelkit import ASSETS, hx  # noqa: E402

T = ASSETS + 'textures/'


def rampa(stops, v):
    for i in range(len(stops) - 1):
        a, ca = stops[i]
        b, cb = stops[i + 1]
        if v <= b:
            k = max(0.0, (v - a) / (b - a))
            return tuple(int(ca[j] + (cb[j] - ca[j]) * k) for j in range(3))
    return stops[-1][1]


PLATA = [(0.0, (8, 14, 20)), (0.25, (24, 44, 56)), (0.5, (44, 104, 116)), (0.72, (110, 190, 190)), (1.0, (236, 255, 250))]


def teñir(src, dst, gain=1.0):
    img = Image.open(T + src).convert('RGBA')
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            v = min(1.0, (0.299 * r + 0.587 * g + 0.114 * b) / 255 * gain)
            px[x, y] = rampa(PLATA, v) + (a,)
    img.save(T + dst)


def interfaz():
    for suf in ('', '_back', '_glow'):
        teñir('gui/hex_shadow%s.png' % suf, 'gui/hex_arcane%s.png' % suf, 1.25)
    teñir('fx/glyph_holy.png', 'fx/glyph_arcane.png', 0.95)
    teñir('gui/hud_light.png', 'gui/hud_mana.png', 0.9)
    teñir('gui/emblem_light.png', 'gui/emblem_mana.png', 0.95)
    for k in ('skills', 'stats', 'widgets'):
        teñir('gui/system_dark_%s.png' % k, 'gui/system_mana_%s.png' % k, 1.35)


# ---------------------------------------------------------------- armas de mana
# ---------------------------------------------------------------- iconos 16x16
def icono(fn, ramp):
    """fn dibuja en una mascara de 16x16 con valores 1..3; el motor agrega el contorno."""
    m = Image.new('L', (16, 16), 0)
    fn(ImageDraw.Draw(m))
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    cols = [hx(c) for c in ramp.split()]
    for y in range(16):
        for x in range(16):
            v = m.getpixel((x, y))
            if v:
                img.putpixel((x, y), tuple(cols[v][:3]) + (255,))
            elif any(0 <= x + a < 16 and 0 <= y + b < 16 and m.getpixel((x + a, y + b))
                     for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), tuple(cols[0][:3]) + (255,))
    return img


FUEGO = '2a0604 b8300a ff8a14 fff27a'
HIELO = '06163a 2a6ad0 74d0ff eeffff'
VIENTO = '06281e 1f8a66 6ee0a8 eafff0'
AGUA = '040c34 1c44b0 2e86e8 b8ecff'
MANA = '07181e 24707c 5cc8c4 effffc'
BARR = '14102a 5a48a8 9c8cf0 f4f0ff'


def i_flow(d):
    d.arc((2, 2, 13, 13), 20, 300, fill=2, width=2)
    d.polygon([(13, 2), (14, 7), (9, 6)], fill=3)
    d.rectangle((7, 7, 8, 8), fill=3)


def i_fire(d):
    d.polygon([(8, 1), (10, 5), (12, 4), (13, 10), (10, 14), (5, 14), (2, 10), (4, 6), (6, 7)], fill=1)
    d.polygon([(8, 5), (11, 9), (10, 13), (6, 13), (4, 10), (7, 9)], fill=2)
    d.polygon([(8, 9), (9, 11), (8, 13), (6, 11)], fill=3)


def i_frost(d):
    for x, top, w in ((4, 5, 2), (8, 1, 2), (12, 7, 1)):
        d.polygon([(x, top), (x + w, 13), (x - w, 13)], fill=2)
        d.line((x, top + 1, x - w + 1, 13), fill=3)
    d.line((1, 14, 14, 14), fill=1)


def i_wind(d):
    d.arc((1, 2, 10, 7), 180, 90, fill=2, width=2)
    d.arc((4, 6, 14, 11), 190, 100, fill=3, width=1)
    d.line((1, 10, 9, 10), fill=2)
    d.arc((5, 9, 11, 14), 250, 110, fill=1, width=2)


def i_water(d):
    d.polygon([(1, 13), (3, 7), (7, 3), (12, 3), (14, 6), (11, 6), (9, 8), (11, 11), (15, 13)], fill=1)
    d.polygon([(3, 12), (5, 7), (8, 5), (10, 5), (7, 8), (8, 12)], fill=2)
    d.line((7, 3, 12, 3), fill=3)
    d.line((3, 11, 6, 6), fill=3)


def i_combo(d):
    d.line((3, 13, 12, 4), fill=2, width=2)
    d.line((3, 4, 12, 13), fill=1, width=2)
    d.polygon([(10, 2), (14, 2), (14, 6)], fill=3)
    d.polygon([(2, 2), (6, 2), (2, 6)], fill=3)


def i_blade(d):
    d.polygon([(13, 1), (14, 2), (7, 11), (4, 11), (4, 8)], fill=2)
    d.line((12, 2, 5, 9), fill=3)
    d.line((2, 8, 7, 13), fill=1, width=2)
    d.line((1, 14, 4, 11), fill=1, width=2)


def i_lance(d):
    d.line((1, 14, 10, 5), fill=1, width=2)
    d.polygon([(15, 0), (12, 8), (7, 3)], fill=2)
    d.line((14, 1, 10, 5), fill=3)
    d.line((1, 9, 4, 6), fill=3)
    d.line((8, 15, 11, 12), fill=3)


def i_hammer(d):
    d.line((2, 14, 8, 8), fill=1, width=2)
    d.polygon([(8, 1), (15, 8), (11, 12), (4, 5)], fill=2)
    d.line((8, 2, 5, 5), fill=3)
    d.line((9, 5, 11, 7), fill=3, width=2)


def i_arsenal(d):
    for x, y in ((4, 1), (8, 4), (12, 2)):
        d.line((x, y, x, y + 7), fill=2, width=2)
        d.line((x - 1, y + 2, x + 2, y + 2), fill=1)
        d.point((x, y + 8), fill=3)
    d.line((1, 15, 14, 15), fill=3)


def i_hand(d):
    d.line((2, 12, 5, 4), fill=2)
    d.line((5, 4, 9, 10), fill=2)
    d.line((9, 10, 13, 3), fill=2)
    d.rectangle((12, 1, 14, 3), fill=3)
    d.line((2, 14, 13, 14), fill=1)


def i_palm(d):
    d.rectangle((4, 7, 10, 13), fill=2)
    for x in (4, 6, 8, 10):
        d.line((x, 2 if x in (6, 8) else 3, x, 7), fill=2)
    d.line((12, 9, 13, 7), fill=2, width=2)
    d.arc((5, 7, 10, 12), 0, 360, fill=3)


def i_glyph(d):
    d.polygon([(8, 1), (14, 12), (2, 12)], outline=2)
    d.ellipse((5, 6, 11, 12), outline=3)
    d.line((8, 14, 8, 15), fill=1)


def i_break(d):
    d.polygon([(8, 1), (14, 4), (14, 11), (8, 15), (2, 11), (2, 4)], fill=2)
    d.line((8, 2, 3, 5), fill=3)
    d.line((8, 1, 6, 6), fill=0)
    d.line((6, 6, 10, 9), fill=0)
    d.line((10, 9, 8, 15), fill=0)


def i_bolt(d):
    d.polygon([(11, 1), (15, 5), (11, 9), (7, 5)], fill=2)
    d.polygon([(11, 3), (13, 5), (11, 7), (9, 5)], fill=3)
    d.line((2, 14, 7, 9), fill=2, width=2)
    d.line((1, 11, 4, 8), fill=1)
    d.line((5, 15, 8, 12), fill=1)


def i_step(d):
    d.polygon([(2, 13), (6, 6), (8, 13)], fill=1)
    d.polygon([(9, 2), (14, 2), (14, 13), (9, 13)], outline=2)
    d.polygon([(10, 4), (13, 7), (10, 10)], fill=3)
    d.line((3, 4, 7, 4), fill=2)


def i_pulse(d):
    d.ellipse((1, 1, 14, 14), outline=1)
    d.ellipse((4, 4, 11, 11), outline=2)
    d.rectangle((7, 7, 8, 8), fill=3)
    for a, b in (((7, 0), (8, 2)), ((13, 7), (15, 8)), ((7, 13), (8, 15)), ((0, 7), (2, 8))):
        d.rectangle(a + b, fill=3)


def i_ring(d):
    d.ellipse((1, 7, 14, 14), outline=1, width=2)
    for x, y in ((2, 7), (5, 4), (8, 5), (11, 3), (13, 8)):
        d.polygon([(x, y), (x + 1, y + 5), (x - 1, y + 5)], fill=2)
        d.point((x, y + 3), fill=3)


def i_meteor(d):
    d.polygon([(1, 1), (8, 5), (5, 8)], fill=1)
    d.line((4, 1, 9, 6), fill=1)
    d.ellipse((5, 5, 14, 14), fill=2)
    d.ellipse((8, 8, 12, 12), fill=3)
    d.point((7, 11), fill=1)
    d.point((12, 7), fill=1)


def i_prison(d):
    d.polygon([(8, 1), (10, 6), (10, 14), (6, 14), (6, 6)], fill=2)
    d.polygon([(3, 5), (5, 9), (5, 14), (1, 14), (1, 9)], fill=1)
    d.polygon([(13, 5), (15, 9), (15, 14), (11, 14), (11, 9)], fill=1)
    d.line((8, 3, 8, 13), fill=3)


def i_blizzard(d):
    for x, y in ((3, 1), (9, 3), (13, 1), (6, 8), (12, 10)):
        d.polygon([(x + 1, y), (x + 2, y + 1), (x - 2, y + 5)], fill=2)
        d.point((x, y + 2), fill=3)
    d.line((1, 15, 14, 15), fill=1)


def i_updraft(d):
    for y, v in ((2, 3), (6, 2), (10, 1)):
        d.line((3, y + 4, 8, y, 12, y + 4), fill=v, width=2)


def i_tornado(d):
    for y, x0, x1, v in ((2, 1, 14, 2), (5, 3, 13, 3), (8, 4, 11, 2), (11, 6, 10, 3), (14, 7, 8, 1)):
        d.line((x0, y, x1, y), fill=v, width=2)


def i_bubble(d):
    d.ellipse((1, 1, 14, 14), outline=2)
    d.rectangle((7, 4, 8, 11), fill=3)
    d.rectangle((4, 7, 11, 8), fill=3)
    d.arc((3, 3, 12, 12), 190, 260, fill=3)


def i_whirl(d):
    d.arc((1, 1, 14, 14), 20, 300, fill=2, width=2)
    d.arc((4, 4, 12, 12), 150, 80, fill=1, width=2)
    d.arc((6, 6, 10, 10), 270, 200, fill=3, width=2)


def i_discipline(d):
    d.polygon([(2, 2), (13, 2), (13, 8), (8, 15), (7, 15), (2, 8)], fill=2)
    d.line((7, 4, 7, 12), fill=3, width=2)
    d.line((4, 6, 11, 6), fill=1, width=2)


def i_heavy(d):
    d.arc((0, 2, 13, 15), 270, 360, fill=1, width=3)
    d.line((3, 3, 11, 11), fill=2, width=3)
    d.line((3, 2, 11, 10), fill=3)
    d.line((9, 14, 14, 9), fill=1, width=2)
    d.line((12, 12, 14, 14), fill=2, width=2)


def i_charge(d):
    d.polygon([(9, 3), (15, 8), (9, 12), (10, 8)], fill=2)
    d.line((10, 7, 14, 8), fill=3)
    for y, x in ((4, 3), (8, 1), (11, 4)):
        d.line((x, y, x + 5, y), fill=1, width=1)


def i_parry(d):
    d.line((2, 13, 12, 3), fill=2, width=2)
    d.line((13, 13, 6, 6), fill=1, width=2)
    for x, y in ((5, 2), (3, 5), (8, 1), (2, 2)):
        d.point((x, y), fill=3)
    d.line((3, 3, 6, 6), fill=3)


def i_spin(d):
    d.arc((1, 1, 14, 14), 200, 70, fill=2, width=2)
    d.arc((1, 1, 14, 14), 20, 160, fill=1, width=2)
    d.line((5, 11, 11, 5), fill=3, width=2)
    d.line((4, 9, 7, 12), fill=2)


def i_runeedge(d):
    d.polygon([(13, 1), (14, 2), (7, 11), (4, 11), (4, 8)], fill=2)
    d.line((2, 8, 7, 13), fill=1, width=2)
    d.line((1, 14, 4, 11), fill=1, width=2)
    for x, y in ((11, 4), (9, 6), (7, 8)):
        d.point((x, y), fill=3)
    d.point((3, 3), fill=3)
    d.point((13, 10), fill=3)


def i_runewave(d):
    d.pieslice((-6, 1, 15, 14), 290, 70, fill=2)
    d.ellipse((-6, 1, 10, 14), fill=0)
    d.arc((-1, 2, 13, 13), 300, 60, fill=3)
    d.line((1, 5, 6, 5), fill=1)
    d.line((0, 10, 6, 10), fill=1)


def i_circle(d):
    d.ellipse((1, 9, 14, 15), outline=1)
    for x, y in ((2, 4), (6, 1), (10, 2), (13, 5)):
        d.line((x, y, x, y + 7), fill=2, width=1)
        d.line((x - 1, y + 5, x + 1, y + 5), fill=3)


def i_auracut(d):
    d.polygon([(4, 1), (12, 4), (14, 10), (11, 15), (12, 9), (9, 5)], fill=2)
    d.line((6, 2, 11, 5, 13, 10), fill=3)
    d.line((1, 8, 7, 8), fill=1)
    d.line((2, 12, 8, 12), fill=1)


def i_aurabody(d):
    d.rectangle((6, 3, 9, 6), fill=3)
    d.polygon([(4, 7), (11, 7), (10, 14), (5, 14)], fill=2)
    for x, y in ((2, 12), (13, 11), (1, 6), (14, 5), (3, 2), (12, 1)):
        d.line((x, y, x, y + 2), fill=1)


def i_aurarend(d):
    d.polygon([(8, 0), (11, 7), (9, 15), (7, 15), (5, 7)], fill=2)
    d.line((8, 2, 8, 13), fill=3, width=2)
    d.line((1, 15, 5, 11), fill=1, width=2)
    d.line((14, 15, 11, 11), fill=1, width=2)


ACERO = '101822 47606e 9fc0cc eefaff'
RUNA = '0c1430 33408c 46c8d8 e4fff8'
AURA = '2a2618 8a7c4c e0d6a8 fffdf0'
ICONOS = {'mana_flow': (i_flow, MANA), 'fire_bolt': (i_fire, FUEGO), 'frost_spike': (i_frost, HIELO),
          'wind_burst': (i_wind, VIENTO), 'water_wave': (i_water, AGUA), 'combo_switch': (i_combo, MANA),
          'mana_blade': (i_blade, MANA), 'mana_lance': (i_lance, MANA), 'mana_maul': (i_hammer, MANA),
          'arsenal': (i_arsenal, MANA), 'steady_hand': (i_hand, BARR), 'barrier_palm': (i_palm, BARR),
          'glyph_draw': (i_glyph, BARR), 'barrier_break': (i_break, BARR),
          'arcane_bolt': (i_bolt, MANA), 'arcane_step': (i_step, MANA), 'arcane_pulse': (i_pulse, MANA),
          'flame_ring': (i_ring, FUEGO), 'meteor': (i_meteor, FUEGO), 'ice_prison': (i_prison, HIELO),
          'blizzard': (i_blizzard, HIELO), 'updraft': (i_updraft, VIENTO), 'tornado': (i_tornado, VIENTO),
          'healing_bubble': (i_bubble, AGUA), 'whirlpool': (i_whirl, AGUA), 'knight_discipline': (i_discipline, ACERO),
          'heavy_cut': (i_heavy, ACERO), 'knight_charge': (i_charge, ACERO), 'parry': (i_parry, ACERO),
          'whirlwind': (i_spin, ACERO), 'rune_edge': (i_runeedge, RUNA), 'rune_wave': (i_runewave, RUNA),
          'sword_circle': (i_circle, RUNA), 'aura_cut': (i_auracut, AURA), 'aura_body': (i_aurabody, AURA),
          'aura_rend': (i_aurarend, AURA)}


def iconos(hoja):
    for i, (n, (fn, ramp)) in enumerate(ICONOS.items()):
        img = icono(fn, ramp)
        img.save(T + 'skill/%s.png' % n)
        big = img.resize((80, 80), Image.NEAREST)
        hoja.paste(big, ((i % 7) * 86 + 4, 210 + (i // 7) * 86), big)


# ---------------------------------------------------------------- texturas de hechizos
def elemento(nombre, ramp):
    """Caras de 8x8 para los cubos de un proyectil: centro claro, borde del color del elemento."""
    cols = [hx(c)[:3] for c in ramp.split()]
    img = Image.new('RGBA', (8, 8))
    patron = ['11111111', '11222111', '12232221', '12333221', '12233211', '11223321', '11122211', '11111111']
    for y, fila in enumerate(patron):
        for x, v in enumerate(fila):
            img.putpixel((x, y), tuple(cols[int(v)]) + (255,))
    img.save(T + 'entity/elem_%s.png' % nombre)


def barrera():
    """Panal de 32x32 en blanco: el color se lo pone el juego."""
    img = Image.new('RGBA', (32, 32), (255, 255, 255, 38))
    d = ImageDraw.Draw(img)
    r = 32 / 6
    paso_x, paso_y = 16, 32 / 3.0
    for j in range(-1, 5):
        for i in range(-1, 4):
            cx, cy = i * paso_x + (paso_x / 2 if j % 2 else 0), j * paso_y
            d.polygon([(cx + 9 * math.sin(k * math.pi / 3), cy + 7 * math.cos(k * math.pi / 3)) for k in range(6)],
                      outline=(255, 255, 255, 170))
    img.save(T + 'entity/barrier.png')
    borde = Image.new('RGBA', (8, 8), (255, 255, 255, 230))
    borde.save(T + 'entity/barrier_edge.png')


def main(out):
    interfaz()
    hoja = Image.new('RGBA', (610, 640), (60, 64, 78, 255))
    iconos(hoja)
    elemento('fire', FUEGO)
    elemento('ice', HIELO)
    elemento('wind', VIENTO)
    elemento('water', AGUA)
    elemento('mana', MANA)
    barrera()
    hoja.save(os.path.join(out, 'despertados.png'))


if __name__ == '__main__':
    main(sys.argv[1])
