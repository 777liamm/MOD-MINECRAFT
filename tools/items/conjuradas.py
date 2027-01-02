"""Las espadas que se invocan con magia: la de hielo (caballero y mago de hielo) y la de aura (caballero de aura).
No son objetos forjados: son cristal o energía con la forma de una espada, sin cuero ni metal.
Uso: python3 tools/items/conjuradas.py <carpeta de vistas>"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import forja as F  # noqa: E402
from forja import Forja, mix  # noqa: E402

H = F.hx


def sólido(f, contorno, relleno, filo, borde, d=2.5, shine=True, glow=False):
    """Pinta una pieza facetada: `relleno(x, y)` da el color de adentro, `filo` (claro, oscuro) el canto y `borde` el
    segundo anillo. El canto es más fino que el centro, así la pieza se ve tallada."""
    m = f.mascara(contorno)
    fuera = lambda x, y: (x, y) not in m
    canto = {(x, y) for x, y in m if fuera(x - 1, y) or fuera(x + 1, y) or fuera(x, y - 1) or fuera(x, y + 1)}
    segundo = {(x, y) for x, y in m - canto
               if any(p in canto for p in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)))}
    for x, y in m:
        if (x, y) in canto:
            c, prof = filo[0] if fuera(x - 1, y) or fuera(x, y + 1) else filo[1], d - 1
        elif (x, y) in segundo:
            c, prof = mix(relleno(x, y), borde, 0.65), d
        else:
            c, prof = relleno(x, y), d + 0.5
        f.celda(x, y, c, prof, shine=shine, glow=glow)
    return m


def faceta(f, dentro_de, pts, color, mezcla=1.0, prof=0.0, **kw):
    """Una cara del cristal: recolorea lo que ya hay sin salirse de la pieza."""
    for k in f.mascara(pts) & dentro_de:
        cel = f.g[k]
        cel.c = mix(cel.c, color, mezcla)
        cel.d += prof
        for n, v in kw.items():
            setattr(cel, n, v)


def astilla(f, cx, cy, alto, ancho, colores, d=1.5):
    """Esquirla suelta que flota al lado de la hoja."""
    for dy in range(-alto, alto + 1):
        w = round(ancho * (1 - abs(dy) / (alto + 0.6)))
        for dx in range(-w, w + 1):
            c = colores[0] if dx < 0 or dy > alto - 2 else colores[1] if dx == 0 else colores[2]
            f.celda(cx + dx + (1 if dy > 1 else 0), cy + dy, c, d, glow=True)


# ---------------------------------------------------------------- hielo
def hielo():
    f = Forja(5)
    abismo, hondo, azul, celeste, cian, pálido, blanco = (H(c) for c in (
        '0c2464', '1648a8', '2270d4', '3ea6ec', '84dcfa', 'ccf4ff', 'ffffff'))

    def cuerpo(x, y):
        t = (y - 26) / 70.0
        base = mix(abismo, azul, min(1.0, t * 1.5)) if t < 0.66 else mix(azul, celeste, (t - 0.66) * 3)
        return mix(base, hondo, 0.35) if (x * 2 + y) % 13 < 3 else base

    # hoja ancha, con dientes de hielo que apuntan hacia arriba y punta en bisel
    hoja = sólido(f, [(-5, 26), (5, 26), (7, 33), (13, 43), (8, 41), (8, 50), (14, 62), (9, 59), (9, 68), (11, 73),
                      (9, 74), (10, 80), (14, 91), (8, 88), (5, 96), (-1, 91), (-7, 84), (-8, 76), (-13, 82), (-9, 70),
                      (-9, 58), (-15, 63), (-8, 48), (-8, 40), (-11, 44), (-7, 33)],
                  cuerpo, (blanco, cian), celeste, d=2.5)
    # caras grandes y cruzadas: lo que hace que se lea como cristal y no como metal
    faceta(f, hoja, [(-9, 40), (-2, 44), (-9, 60)], abismo, 0.75)
    faceta(f, hoja, [(9, 46), (2, 58), (9, 66)], hondo, 0.8)
    faceta(f, hoja, [(-9, 58), (10, 74), (10, 79), (-9, 66)], celeste, 0.8)
    faceta(f, hoja, [(-7, 34), (7, 45), (7, 48), (-7, 39)], azul, 0.9)
    faceta(f, hoja, [(-8, 74), (0, 78), (-6, 85)], abismo, 0.65)
    faceta(f, hoja, [(2, 80), (10, 86), (4, 93)], pálido, 0.75)
    for a, b in (((-8, 58), (10, 74)), ((-7, 34), (7, 45)), ((9, 46), (2, 58)), ((2, 58), (9, 66)),
                 ((-2, 44), (-9, 60)), ((-8, 74), (2, 80))):
        largo = max(abs(b[0] - a[0]), abs(b[1] - a[1]))
        for i in range(largo + 1):
            p = (round(a[0] + (b[0] - a[0]) * i / largo), round(a[1] + (b[1] - a[1]) * i / largo))
            if p in hoja:
                f.g[p].c = mix(f.g[p].c, pálido, 0.8)
    # nervio central encendido, quebrado
    eje = [(0, 28), (-1, 40), (1, 52), (0, 60), (-2, 70), (0, 80), (2, 90)]
    for a, b in zip(eje, eje[1:]):
        for y in range(a[1], b[1]):
            x = round(a[0] + (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]))
            for dx, c in ((-1, cian), (0, blanco), (1, celeste)):
                if (x + dx, y) in hoja:
                    f.celda(x + dx, y, c, 4 if dx == 0 else 3.5, glow=True)
    # rombos blancos
    for cx, cy, r in ((4, 51, 3), (-4, 66, 2), (4, 83, 2), (-4, 36, 2)):
        for dx in range(-r, r + 1):
            for dy in range(-2 * r + 2 * abs(dx), 2 * r - 2 * abs(dx) + 1):
                if (cx + dx, cy + dy) in hoja:
                    f.celda(cx + dx, cy + dy, blanco if abs(dx) + abs(dy) / 2 < r - 0.5 else pálido, 3.5, glow=True)

    # corona de escarcha donde nace la hoja: cristales desparejos, no una guarda
    def escarcha(x, y):
        return mix(hondo, celeste, min(1.0, abs(x) / 16.0))
    for pts, d in (([(2, 22), (9, 24), (19, 37), (10, 31), (11, 38), (5, 31), (2, 29)], 3.5),
                   ([(-2, 21), (-10, 22), (-20, 29), (-12, 28), (-17, 40), (-7, 31), (-2, 29)], 3.5),
                   ([(2, 24), (8, 20), (15, 12), (10, 22), (5, 26)], 3),
                   ([(-2, 25), (-7, 19), (-9, 10), (-11, 20), (-6, 26)], 3),
                   ([(-6, 27), (-11, 36), (-14, 50), (-6, 39)], 3),
                   ([(5, 28), (10, 40), (9, 46), (4, 33)], 3)):
        sólido(f, pts, escarcha, (pálido, celeste), cian, d=d, shine=False)
    sólido(f, [(0, 20), (6, 26), (4, 32), (0, 35), (-4, 32), (-6, 26)], lambda x, y: cian, (blanco, celeste), pálido, d=4.5,
           glow=True)
    for dx, dy in ((0, 27), (0, 28), (0, 26), (-1, 27), (1, 27), (-1, 28)):
        f.celda(dx, dy, blanco, 6, glow=True)
    # empuñadura: el mismo hielo, en una columna tallada a golpes
    puño = sólido(f, [(-3, 22), (-2, 17), (-4, 13), (-2, 9), (3, 9), (2, 14), (4, 18), (3, 22)],
                  lambda x, y: hondo if (y + x) % 7 < 3 else abismo if (y - x) % 9 < 2 else azul,
                  (cian, celeste), celeste, d=2.5, shine=False)
    faceta(f, puño, [(-4, 12), (4, 18), (4, 20), (-4, 15)], pálido, 0.7)
    sólido(f, [(0, 0), (3, 4), (6, 7), (2, 11), (-2, 10), (-5, 6), (-2, 5)], lambda x, y: azul, (blanco, cian), celeste, d=3)
    for cx, cy, alto, ancho in ((-18, 58, 4, 2), (18, 68, 3, 1), (-17, 86, 3, 1), (17, 53, 2, 1), (-13, 94, 2, 1)):
        astilla(f, cx, cy, alto, ancho, (pálido, cian, celeste))
    return f


# ---------------------------------------------------------------- aura
def aura():
    f = Forja(23)
    brasa, cobre, ámbar, miel, crema, blanco = (H(c) for c in ('6a2808', 'b85a16', 'ee9432', 'ffc25c', 'ffe2ac', 'fffaf0'))

    def cuerpo(x, y):
        onda = math.sin(y * 0.33 + abs(x) * 0.9) + 0.5 * math.sin(y * 0.81 - x * 0.6)
        base = mix(miel, ámbar, min(1.0, abs(x) / 7.0))
        return mix(base, crema if onda > 0 else cobre, min(0.55, abs(onda) * 0.5))

    # hoja de energía: el canto son llamaradas que trepan, cada una distinta
    der = [(4, 26), (7, 33), (11, 41), (7, 40), (7, 50), (9, 55), (12, 66), (7, 62), (6, 72), (10, 84), (5, 79), (4, 88), (1, 96)]
    izq = [(-2, 86), (-7, 92), (-5, 78), (-7, 70), (-12, 76), (-7, 60), (-7, 52), (-10, 56), (-6, 44), (-9, 47), (-6, 34),
           (-4, 26)]
    hoja = sólido(f, der + izq, cuerpo, (ámbar, cobre), ámbar, d=2.5)
    for y in range(28, 94):
        x = round(math.sin(y * 0.17) * 1.4)
        medio = 2 if y < 70 else 1
        for dx in range(-medio - 1, medio + 2):
            if (x + dx, y) in hoja:
                f.celda(x + dx, y, blanco if abs(dx) < medio else crema if abs(dx) == medio else miel,
                        4 - abs(dx) * 0.5, glow=True)
    # la base arde: llamaradas desparejas que trepan por la hoja, sin nada que parezca una guarda
    def llama(x, y):
        return mix(crema, cobre, min(1.0, abs(x) / 15.0 + max(0, y - 36) / 60.0))
    for pts, d in (([(2, 23), (9, 22), (15, 27), (17, 36), (14, 34), (16, 47), (10, 37), (9, 41), (6, 31), (2, 30)], 3.5),
                   ([(-2, 22), (-11, 24), (-14, 33), (-19, 38), (-13, 38), (-12, 46), (-8, 36), (-9, 55), (-4, 33)], 3.5),
                   ([(3, 22), (11, 17), (12, 10), (16, 19), (10, 25)], 2.5),
                   ([(-3, 23), (-8, 19), (-8, 14), (-14, 20), (-9, 27)], 2.5),
                   ([(5, 30), (11, 47), (8, 45), (12, 60), (5, 44)], 2.5)):
        sólido(f, pts, llama, (miel, cobre), ámbar, d=d, shine=False, glow=True)
    sólido(f, [(0, 19), (5, 25), (3, 31), (0, 35), (-3, 31), (-5, 25)], lambda x, y: crema, (blanco, miel), blanco, d=4.5,
           glow=True)
    # la empuñadura son dos hebras de luz trenzadas
    for y in range(6, 23):
        for fase, c in ((0.0, miel), (math.pi, cobre)):
            x = round(math.sin(y * 0.75 + fase) * 2.2)
            frente = math.cos(y * 0.75 + fase) > 0
            for dx in (0, 1):
                f.celda(x + dx - 1, y, c if frente else mix(c, brasa, 0.5), 3 if frente else 2, glow=True)
        f.celda(-1, y, crema, 1.5, glow=True)
    astilla(f, 0, 4, 4, 2, (crema, miel, ámbar), d=3)
    for cx, cy, alto, ancho in ((-15, 66, 5, 1), (15, 74, 4, 1), (-12, 88, 3, 1), (17, 55, 3, 1), (8, 94, 2, 1), (-17, 50, 2, 1), (-10, 12, 2, 1)):
        astilla(f, cx, cy, alto, ancho, (crema, miel, ámbar))
    return f


# mismo orden que ConjuredBladeItem en el juego
ESPADAS = [('ice', hielo), ('aura', aura)]


def main(out):
    vistas, manos = [], []
    for el, hacer in ESPADAS:
        n = 'conjured_' + el
        f = hacer()
        print(n, F.guardar(n, f, F.pantalla(f, 15, 0.75, 55, 0.5)), 'cubos')
        vistas.append(F.vista(n, size=(420, 900), escala=19.0))
        manos.append(F.en_mano(n))
    with open(F.ASSETS + 'models/item/conjured_ice.json') as fh:
        base = json.load(fh)
    base['overrides'] = [{"predicate": {"heavenhell:element": i / 10}, "model": "heavenhell:item/conjured_" + el}
                         for i, (el, _) in enumerate(ESPADAS)]
    with open(F.ASSETS + 'models/item/conjured_blade.json', 'w') as fh:
        json.dump(base, fh, separators=(',', ':'))
    F.lamina(vistas, os.path.join(out, 'conjuradas.png'), 2)
    F.lamina(manos, os.path.join(out, 'conjuradas_mano.png'), 2)


if __name__ == '__main__':
    main(sys.argv[1])
