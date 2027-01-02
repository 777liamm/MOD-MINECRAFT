"""GUARDADAS PARA DESPUES (no se generan todavia): fuego, rayo, viento, sombra y luz.
Uso: python3 tools/items/conjuradas.py <carpeta de vistas>"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import forja as F  # noqa: E402
from forja import Forja, degradado, rampa  # noqa: E402

HIELO = rampa('143a6e 2e7cc4 7ccdf2 eefcff')
BRASA = rampa('4a0c04 a82808 ff7a14 fff0a0')
RAYO = rampa('3a1668 7a44c8 ffdc3c fffbd0')
VIENTO = rampa('14503e 2e9470 8ce4bc f2fff8')
SOMBRA = rampa('16041e 3c0c4c 8c2068 ff6a80')
LUZ = rampa('8a5410 d89c20 ffe070 fffef0')


def puño(f, metal, cinta, gema):
    f.mango(9, 22, F.hx(cinta), metal[2], hw=2, d=3, paso=4)
    f.banda(8, metal, hw=3, alto=2, d=4)
    f.banda(21, metal, hw=3, alto=2, d=4)
    f.rombo(0, 5, 5, metal, d=5, centro=F.hx(gema))


def hielo():
    """Cristal facetado: bordes escalonados como un carámbano y esquirlas a los lados."""
    f = Forja(5)
    f.hoja([(27, 4, 4), (36, 6, 5), (37, 3, 4), (52, 5, 5), (53, 3, 3), (60, 4, 6), (61, 3, 3), (74, 5, 4),
            (75, 2, 3), (88, 3, 2), (93, 0.5, 0.5)],
           degradado('0 143a6e 0.3 2e7cc4 0.65 7ccdf2 1 f4feff'), d=2.5, filo=0.6, nucleo=0.25)
    for s in (-1, 1):
        f.metal([(s * 3, 23), (s * 13, 25), (s * 17, 33), (s * 9, 29), (s * 10, 36), (s * 3, 29)], HIELO, d=3.5)
    for x, y in ((-9, 44), (8, 55), (-8, 70), (7, 79)):
        f.rombo(x, y, 3, HIELO, d=2, glow=True)
    f.gema(0, 26, F.hx('e8fbff'), d=6, r=2)
    puño(f, HIELO, '12284c', '9ce8ff')
    return f


def fuego():
    """Hoja ondulada de brasa, como una llama quieta, con el núcleo al rojo blanco."""
    f = Forja(7)
    f.hoja([(27, 5, 5), (36, 3, 7), (45, 6, 4), (54, 3, 7), (63, 6, 3), (72, 3, 6), (80, 5, 3), (88, 2, 3),
            (95, 0.5, 0.5)], degradado('0 5a0c04 0.25 a82808 0.55 e85a0c 0.8 ffa828 1 fff4b0'), d=2.5, filo=0.55,
           nucleo=0.1)
    f.linea([(0, 30), (1, 44), (-1, 58), (1, 72), (0, 84)], F.hx('fff0a0'), 2.0, glow=True)
    for s in (-1, 1):
        f.curva([(s * 3, 26), (s * 12, 25), (s * 16, 32), (s * 13, 41)], [7, 6, 4, 1],
                degradado('0 4a0c04 0.6 a82808 1 ff9a20'), d=4, filo=-s)
    f.gema(0, 26, F.hx('ffd040'), d=6, r=3)
    puño(f, BRASA, '2a0a06', 'ffb020')
    return f


def rayo():
    """Hoja quebrada en zigzag: el propio relámpago hecho espada."""
    f = Forja(9)
    f.hoja([(27, 4, 4), (44, 4, 4), (45, 8, 0), (56, 8, 0), (57, 3, 5), (70, 3, 5), (71, 7, 1), (80, 7, 1),
            (94, 0.5, 0.5)], degradado('0 3a1668 0.35 7a44c8 0.6 ffdc3c 1 fffde0'), d=2.5, filo=0.6, nucleo=0.2,
           lomo=False)
    f.linea([(0, 30), (-2, 45), (-4, 56), (0, 60), (1, 70), (-3, 74), (-2, 84)], F.hx('ffffff'), 1.0, glow=True)
    f.metal([(3, 23), (16, 30), (9, 30), (14, 40), (3, 30)], RAYO, d=4)
    f.metal([(-3, 23), (-14, 20), (-9, 27), (-18, 27), (-3, 30)], RAYO, d=4)
    f.gema(0, 26, F.hx('ffee60'), d=6, r=2)
    puño(f, RAYO, '221040', 'ffe050')
    return f


def viento():
    """Hoja curva y liviana, con tres aletas como ráfagas en el lomo."""
    f = Forja(13)
    eje = lambda y: ((y - 27) / 66.0) ** 2 * 9
    f.hoja([(27, 3, 3), (40, 4, 3), (70, 5, 3), (84, 4, 3), (94, 0.5, 0.5)],
           degradado('0 14503e 0.4 3ca880 0.75 8ce4bc 1 f8fffc'), d=2, x0=eje, filo=0.55, nucleo=0.15)
    for y in (46, 58, 70):
        x = int(eje(y)) - 4
        f.curva([(x, y), (x - 5, y + 1), (x - 8, y + 5), (x - 9, y + 11)], [5, 4, 3, 1],
                degradado('0 2e9470 1 d8fff0'), d=2, filo=1)
    f.curva([(-2, 26), (-11, 23), (-14, 29), (-9, 34)], [6, 5, 3, 1], degradado('0 14503e 1 8ce4bc'), d=4, filo=1)
    f.curva([(2, 26), (9, 27), (13, 23), (11, 18)], [6, 5, 3, 1], degradado('0 14503e 1 8ce4bc'), d=4, filo=-1)
    f.gema(0, 25, F.hx('b8ffe4'), d=6, r=2)
    puño(f, VIENTO, '0c2c24', '8ce4bc')
    return f


def sombra():
    """Hoja ancha con dientes hacia atrás y un ojo en la guarda."""
    f = Forja(17)
    f.hoja([(27, 4, 4), (44, 6, 5), (45, 10, 5), (52, 5, 5), (60, 6, 5), (61, 10, 5), (68, 5, 5), (82, 6, 5),
            (95, 0.5, 2)], degradado('0 16041e 0.5 2c0a3a 1 5c1660'), d=2.5, filo=0.9, nucleo=-0.3, lomo=False)
    f.linea([(1, 30), (1, 84)], F.hx('ff3a70'), 1.0, glow=True)
    for y in (40, 56, 72):
        f.rombo(1, y, 3, SOMBRA, d=3.5, glow=True)
    for s in (-1, 1):
        f.curva([(s * 3, 27), (s * 11, 29), (s * 15, 23), (s * 13, 15)], [8, 6, 4, 1],
                degradado('0 16041e 0.5 3c0c4c 1 a02870'), d=4, filo=-s)
    f.gema(0, 26, F.hx('ff4060'), d=6, r=3)
    puño(f, SOMBRA, '1c0620', 'ff6a80')
    return f


def luz():
    """Hoja recta y angosta con un halo atravesado y alas cortas."""
    f = Forja(19)
    f.hoja([(27, 4, 4), (34, 3, 3), (74, 3, 3), (78, 6, 6), (84, 3, 3), (95, 0.5, 0.5)],
           degradado('0 b87c18 0.35 ffd860 0.7 fff4c0 1 ffffff'), d=2.5, filo=0.5, nucleo=0.3)
    f.arco(0, 44, 9, 2.6, 0, 360, LUZ, d=2, glow=True)
    for s in (-1, 1):
        for largo, y, ang in ((15, 27, 35), (12, 23, 12), (9, 20, -12)):
            a = ang if s > 0 else 180 - ang
            f.pluma(s * 3, y, largo, 3, a, LUZ, d=3)
    f.gema(0, 26, F.hx('fffbe0'), d=6, r=2)
    puño(f, LUZ, '7c5a20', 'fff4c0')
    return f


# mismo orden que Affinity en el juego
ESPADAS = [('fire', fuego), ('ice', hielo), ('lightning', rayo), ('wind', viento), ('umbra', sombra), ('holy', luz)]


def main(out):
    vistas = []
    for el, hacer in ESPADAS:
        n = 'conjured_' + el
        f = hacer()
        print(n, F.guardar(n, f, F.pantalla(f, 15, 0.72, 55, 0.5)), 'cubos')
        vistas.append(F.vista(n))
    with open(F.ASSETS + 'models/item/conjured_ice.json') as fh:
        base = json.load(fh)
    base['overrides'] = [{"predicate": {"heavenhell:element": i / 10}, "model": "heavenhell:item/conjured_" + el}
                         for i, (el, _) in enumerate(ESPADAS)]
    with open(F.ASSETS + 'models/item/conjured_blade.json', 'w') as fh:
        json.dump(base, fh, separators=(',', ':'))
    F.lamina(vistas, os.path.join(out, 'conjuradas.png'), 6)


if __name__ == '__main__':
    main(sys.argv[1])
