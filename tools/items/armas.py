"""Las armas y accesorios del mod, dibujados pieza por pieza con la forja. Cada silueta es maciza: las separaciones
(plumas, vetas, grietas) se pintan encima, no se dejan vacias.
Uso: python3 tools/items/armas.py <carpeta de vistas> [nombres...]  (siempre escribe los modelos)"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import forja as F  # noqa: E402
from forja import Forja, degradado, grad, mix, rampa, tono  # noqa: E402

# rampas: sombra, base, luz, brillo
ORO = rampa('5a2c10 b4781c ecb640 fff2b0')
PLATA = rampa('3a3c58 7c84a4 bcc6da f6fbff')
HIERRO = rampa('14101e 2c2638 4c445e 857a9c')
CARMIN = rampa('3a0414 7c0a24 bc1c30 ff6a52')
HUESO = rampa('4c3a30 8c7458 c8b48c f4e8c4')
MARFIL = rampa('8c7c9c cfc4d8 f2ecf2 ffffff')
MADERA = rampa('1c0c08 3c2014 603820 8c5c34')
BLANCA = rampa('6c5a50 b8a488 e4d6b8 fff6de')
JADE = rampa('073026 126a4c 2cb474 9cf4b0')
ZAFIRO = F.hx('2f9be8')
RUBI = F.hx('e8203c')
AMATISTA = F.hx('b048f0')
TURQUESA = F.hx('26dcc0')
AMBAR = F.hx('ffb020')


def alto(y0, y1):
    return lambda x, y: (y - y0) / float(y1 - y0)


# ================================================================ espadas
def divine_sword():
    """Espada del alba: hoja de cielo (azur abajo, amanecer en la punta), alas macizas y galones en el recazo."""
    f = Forja(3)
    cielo = degradado('0 1c2f7c 0.22 2e6cc8 0.45 5cc4ee 0.66 d8f6ff 0.82 ffe9b0 1 fffdf2')
    f.hoja([(30, 6, 6), (36, 5, 5), (56, 4, 4), (59, 6, 6), (62, 4, 4), (80, 5, 5), (88, 3, 3), (95, 0.5, 0.5)],
           cielo, d=2, filo=0.62, nucleo=-0.2)
    for x, y in ((-2, 47), (1, 53), (-1, 68), (2, 74), (-2, 82)):
        f.celda(x, y, F.hx('ffffff'), 2, glow=True)
    for y, ancho in ((31, 7), (37, 5), (43, 3)):
        f.metal([(0, y + 7), (ancho, y + 2), (ancho, y - 1), (0, y + 4)], ORO, d=4, espejo=True, veta=False)
    f.pluma(0, 46, 6, 3, 90, ORO, d=4)
    # alas: una sola silueta por lado, con el borde de abajo en ondas; las plumas se separan con vetas
    ala = [(3, 24), (8, 22), (9, 25), (13, 23), (14, 27), (18, 26), (18, 31), (22, 31), (21, 36), (24, 38), (22, 43),
           (23, 50), (18, 45), (15, 38), (11, 34), (3, 33)]
    f.metal(ala, MARFIL, d=3, espejo=True, veta=False)
    for s in (-1, 1):
        for a, b in (((6, 29), (9, 24)), ((9, 30), (14, 25)), ((12, 31), (18, 28)), ((14, 34), (21, 33)),
                     ((16, 37), (23, 39))):
            f.linea([(s * a[0], a[1]), (s * b[0], b[1])], MARFIL[0], 1.0)
        f.curva([(s * 3, 30), (s * 11, 30), (s * 18, 36), (s * 22, 49)], [8, 7, 5, 1.5],
                degradado('0 b4781c 0.5 ecb640 1 fff6c4'), d=4.5, filo=-s)
        f.pluma(s * 3, 23, 9, 3, 270 + s * 45, ORO, d=3)
    f.metal([(-4, 21), (4, 21), (7, 26), (4, 33), (0, 36), (-4, 33), (-7, 26)], ORO, d=5, veta=False)
    f.rombo(0, 27, 7, ORO, d=6.5, centro=ZAFIRO)
    f.gema(0, 27, ZAFIRO, d=8, r=2)
    f.mango(9, 21, F.hx('1c4890'), ORO[2], hw=2, d=3, paso=4)
    f.banda(8, ORO, hw=3, alto=2, d=4)
    f.banda(20, ORO, hw=3, alto=2, d=4)
    f.rombo(0, 5, 6, ORO, d=5, centro=ZAFIRO)
    f.pluma(0, 3, 3, 3, 270, ORO, d=3)
    return f, ('espada', 15, 0.72, 0.5, 55)


def dark_sword():
    """Espada del abismo: mandoble recto de acero negro, filos carmesi, canal encendido con runas y cruz de cuernos."""
    f = Forja(11)
    acero = degradado('0 1a1626 0.5 241e34 1 3c3050')
    f.hoja([(32, 6, 6), (38, 5, 5), (78, 5, 5), (86, 4, 4), (95, 0.5, 0.5)], acero, d=2.5, filo=0.3, nucleo=-0.2,
           lomo=False, vetas=False)
    # filos carmesi de dos pixeles, mas vivos hacia la punta
    brasa = degradado('0 8c0c26 0.55 d01c34 0.85 ff5440 1 ffb070')
    borde = {(x, y) for (x, y) in f.g if (x - 1, y) not in f.g or (x + 1, y) not in f.g}
    interior = {(x, y) for (x, y) in f.g if (x, y) not in borde and ((x - 1, y) in borde or (x + 1, y) in borde)}
    for x, y in borde:
        f.g[(x, y)].c = grad(brasa, (y - 30) / 64.0 + 0.12)
        f.g[(x, y)].shine = True
    for x, y in interior:
        f.g[(x, y)].c = tono(grad(brasa, (y - 30) / 64.0), -0.3)
    # canal y runas en rombo
    f.linea([(0, 34), (0, 84)], lambda x, y: F.hx('8c0c26') if x else F.hx('b81830'), 2.0, glow=True)
    for y in (44, 56, 68):
        for dx, dy in ((-2, 0), (-1, 1), (-1, -1), (0, 2), (0, -2), (1, 1), (1, -1), (1, 0), (-2, -1), (1, -1)):
            f.celda(dx, y + dy, F.hx('ff6038'), 3, glow=True)
        for dx, dy in ((-1, 0), (0, 0), (-1, 1), (0, -1)):
            f.celda(dx, y + dy, F.hx('ffd070'), 3, glow=True)
    # cruz: brazos que caen en punta y dos cuernos que suben pegados a la hoja
    brazo = [(3, 30), (10, 30), (16, 27), (20, 21), (18, 29), (14, 34), (8, 35), (3, 36)]
    f.metal(brazo, HIERRO, d=4, espejo=True)
    f.metal([(5, 34), (10, 35), (11, 40), (9, 46), (8, 40), (5, 37)], HIERRO, d=3.5, espejo=True, veta=False)
    for s in (-1, 1):
        f.linea([(s * 4, 32), (s * 11, 32), (s * 16, 29), (s * 19, 23)], CARMIN[2], 1.2)
    f.metal([(-4, 24), (4, 24), (7, 30), (4, 36), (0, 40), (-4, 36), (-7, 30)], HIERRO, d=5.5, veta=False)
    f.rombo(0, 31, 6, CARMIN, d=7, centro=AMBAR)
    f.gema(0, 31, RUBI, d=8.5, r=2)
    f.mango(9, 24, F.hx('1c1020'), CARMIN[2], hw=2, d=3, paso=4)
    f.banda(8, HIERRO, hw=3, alto=2, d=4.5)
    f.banda(23, HIERRO, hw=3, alto=2, d=4.5)
    f.metal([(-2, 8), (2, 8), (5, 5), (2, 4), (0, 0), (-2, 4), (-5, 5)], HIERRO, d=4, veta=False)
    f.gema(0, 6, RUBI, d=5.5, r=2)
    return f, ('espada', 16, 0.72, 0.5, 55)


def shadow_dagger():
    """Daga del monarca: corta y compacta, hoja de hoja de laurel violeta."""
    f = Forja(5)
    violeta = degradado('0 24104c 0.4 46209c 0.75 8c48e0 1 ecd0ff')
    f.hoja([(19, 3, 3), (24, 5, 5), (31, 5.5, 5.5), (37, 3.5, 3.5), (44, 0.5, 0.5)], violeta, d=2, filo=0.55, nucleo=-0.32)
    f.linea([(0, 22), (0, 34)], F.hx('e8c0ff'), 1.0, glow=True)
    f.metal([(2, 16), (6, 16), (10, 19), (11, 24), (7, 21), (2, 21)], HIERRO, d=3.5, espejo=True, veta=False)
    f.metal([(-3, 15), (3, 15), (4, 19), (0, 23), (-4, 19)], HIERRO, d=4.5, veta=False)
    f.gema(0, 18, AMATISTA, d=5.5, r=2)
    f.mango(6, 15, F.hx('120c1e'), F.hx('6c3cb0'), hw=2, d=3, paso=3)
    f.banda(14, PLATA, hw=3, alto=1, d=4)
    f.metal([(-3, 6), (3, 6), (3, 3), (0, 0), (-3, 3)], HIERRO, d=4, veta=False)
    f.gema(0, 4, AMATISTA, d=5, r=1)
    return f, ('daga', 11, 0.78, 0.56, 55)


# ================================================================ hacha, guadana y lanza
def battle_axe():
    """Hacha de la valquiria: gran media luna de plata y turquesa, pico trasero y lanza de remate."""
    f = Forja(21)
    f.asta([(0, 3), (0, 72)], MADERA[:3], ancho=4, d=3)
    f.mango(10, 30, F.hx('4a1c50'), ORO[1], hw=2, d=3.5, paso=4)
    frio = degradado('0 24506c 0.45 4c98ac 0.75 b4e4e4 1 ffffff')
    media_luna = [(2, 60), (8, 62), (13, 57), (19, 49), (23, 52), (27, 60), (28, 68), (27, 76), (23, 84), (19, 87),
                  (13, 79), (8, 74), (2, 76)]
    f.placa(media_luna, frio, lambda x, y: (x - 2) / 26.0, d=2.5, shine=True)
    f.linea([(20, 50), (25, 58), (27, 68), (25, 77), (20, 85)], F.hx('f4ffff'), 2.0, shine=True)
    for pts in ([(5, 68), (11, 68), (17, 62), (20, 57)], [(11, 68), (17, 74), (20, 80)]):
        f.linea(pts, F.hx('2c6478'), 1.0)
    pico = [(-2, 62), (-8, 63), (-14, 59), (-13, 66), (-18, 70), (-12, 72), (-8, 73), (-2, 74)]
    f.placa(pico, frio, lambda x, y: (-x - 2) / 16.0, d=2.5)
    f.metal([(-4, 57), (4, 57), (5, 61), (4, 76), (5, 79), (-5, 79), (-4, 76), (-5, 61)], ORO, d=4.5, veta=False)
    f.rombo(0, 68, 6, ORO, d=6, centro=TURQUESA)
    f.gema(0, 68, TURQUESA, d=7.5, r=2)
    f.placa([(-2, 79), (2, 79), (5, 84), (0, 95), (-5, 84)], frio, alto(74, 95), d=2.5, shine=True)
    for y in (8, 30, 46):
        f.banda(y, ORO, hw=3, alto=2, d=4)
    f.metal([(-3, 8), (3, 8), (4, 4), (0, 0), (-4, 4)], ORO, d=4, veta=False)
    f.curva([(-3, 56), (-9, 50), (-6, 44), (-11, 36)], [4, 4, 3, 2], degradado('0 8c1c50 1 f06c8c'), d=2, filo=-1)
    return f, ('espada', 18, 0.72, 0.48, 55)


def scythe():
    """Guadana del devorador: asta retorcida, hoja espectral y un farol con un alma adentro."""
    f = Forja(31)
    f.asta([(3, 2), (6, 22), (1, 44), (-1, 62), (3, 76), (5, 84)], MADERA[:3], ancho=4, d=3)
    espectro = degradado('0 1c4c44 0.35 2c8c70 0.7 86e0ae 1 f4fff0')
    f.curva([(2, 79), (-10, 92), (-28, 88), (-30, 60)], [13, 14, 10, 1.5], espectro, d=2.5, filo=-1, shine=True)
    f.curva([(2, 83), (-10, 94), (-24, 92), (-29, 74)], [5, 5, 3, 1], degradado('0 0c1c20 1 1c4c48'), d=3, filo=1)
    f.metal([(4, 76), (12, 78), (17, 84), (18, 92), (13, 86), (8, 84), (4, 85)], HUESO, d=3, veta=False)
    f.metal([(-2, 74), (7, 73), (9, 79), (8, 86), (3, 89), (-2, 85)], HUESO, d=5, veta=False)
    for x, y in ((0, 80), (1, 80), (0, 81), (1, 81), (5, 80), (6, 80), (5, 81), (6, 81)):
        f.celda(x, y, F.hx('50ffc0'), 5.5, glow=True)
    f.linea([(2, 76), (6, 76)], HUESO[0], 1.0)
    # farol: brazo, cadena, capucha, luz y base
    f.asta([(9, 70), (9, 74)], HIERRO[:3], ancho=2, d=3, grano=False)
    f.linea([(3, 73), (10, 73)], HIERRO[2], 2.0, solo=False, d=2.5)
    f.metal([(5, 66), (10, 71), (15, 66)], ORO, d=5, veta=False)
    f.metal([(6, 56), (14, 56), (14, 66), (6, 66)], HIERRO, d=4, veta=False)
    for x in range(8, 12):
        for y in range(58, 64):
            f.celda(x, y, tono(F.hx('50ffc0'), 0.6 if x in (9, 10) and 59 <= y <= 61 else 0.0), 4.6, glow=True)
    f.metal([(7, 53), (13, 53), (14, 56), (6, 56)], ORO, d=5, veta=False)
    for y in (12, 36, 56, 66):
        x = 5 if y == 12 else 2 if y == 36 else -1
        f.banda(y, HIERRO, hw=3, alto=2, d=4, x0=x)
    f.mango(16, 32, F.hx('241030'), F.hx('5c3c7c'), hw=2, d=3.6, paso=4, x0=4)
    f.metal([(0, 4), (6, 4), (4, 0), (2, 0)], HUESO, d=4, veta=False)
    for x, y, fase in ((-20, 66, 0), (-14, 72, 6), (15, 52, 10), (-27, 52, 3)):
        f.chispa(x, y, F.hx('80ffd0'), fase)
    return f, ('espada', 24, 0.8, 0.5, 5)


def blood_lance():
    """Lanza de sangre: punta de hoja carmesi con alas de hueso, asta oscura y borla."""
    f = Forja(41)
    f.asta([(0, 3), (0, 58)], rampa('12060c 30101c 561c2c')[:3], ancho=3, d=2.5, grano=False)
    f.mango(14, 30, F.hx('2c0810'), CARMIN[2], hw=2, d=3, paso=4)
    sangre = degradado('0 4c0418 0.35 90081c 0.65 d81c2c 0.85 ff5c4c 1 ffd0b8')
    f.hoja([(66, 3, 3), (72, 7, 7), (78, 6, 6), (88, 3, 3), (95, 0.5, 0.5)], sangre, d=2.5, filo=0.55, nucleo=-0.3, x0=0)
    f.linea([(0, 68), (0, 86)], F.hx('ff9070'), 1.0, glow=True)
    f.metal([(2, 60), (8, 62), (12, 68), (12, 78), (9, 72), (6, 69), (2, 68)], HUESO, d=3, espejo=True, veta=False)
    f.metal([(-4, 56), (4, 56), (5, 62), (3, 68), (0, 70), (-3, 68), (-5, 62)], HUESO, d=4.5, veta=False)
    f.gema(0, 62, RUBI, d=6, r=3)
    for y in (6, 30, 52):
        f.banda(y, ORO, hw=3, alto=2, d=3.5)
    for s in (-1, 1):
        f.curva([(s * 3, 55), (s * 9, 50), (s * 6, 42), (s * 9, 34)], [3, 4, 4, 1.5],
                degradado('0 7c0a24 1 e03c44'), d=2, filo=s)
    f.metal([(-2, 6), (2, 6), (3, 3), (0, 0), (-3, 3)], HUESO, d=3.5, veta=False)
    for x, y, fase in ((-10, 84, 0), (9, 90, 7), (11, 56, 11), (-12, 62, 4)):
        f.chispa(x, y, F.hx('ff2840'), fase)
        f.chispa(x, y + 1, F.hx('ff6c60'), fase)
    return f, ('espada', 24, 0.82, 0.52, 55)


# ================================================================ baculos
def dark_staff():
    """Baculo abisal: cuernos de hierro que abrazan un cristal violeta flotante."""
    f = Forja(51)
    f.asta([(0, 3), (0, 58)], HIERRO[:3], ancho=4, d=3, grano=False)
    for y in (8, 20, 34, 46):
        f.banda(y, HIERRO, hw=3, alto=3, d=4)
        f.linea([(-3, y + 1.5), (3, y + 1.5)], HIERRO[3], 1.0)
    f.mango(22, 34, F.hx('1c0c30'), AMATISTA, hw=2, d=3.5, paso=4)
    negro = degradado('0 1c1628 0.6 362c4c 1 8c74b4')
    f.curva([(-1, 56), (-18, 58), (-20, 76), (-7, 90)], [8, 8, 5, 1.5], negro, d=3.5, filo=1)
    f.curva([(1, 56), (15, 60), (16, 70), (9, 80)], [8, 7, 4, 1.5], negro, d=3.5, filo=-1)
    f.curva([(-12, 63), (-19, 64), (-22, 60), (-24, 52)], [4, 3, 2, 1], negro, d=3, filo=-1)
    f.metal([(-5, 52), (5, 52), (7, 58), (0, 63), (-7, 58)], HIERRO, d=5.5, veta=False)
    f.gema(0, 57, RUBI, d=7, r=2)
    f.rombo(-1, 73, 10, rampa('2c0c5c 6c20bc a850f0 e8c0ff'), d=5, glow=True)
    f.rombo(-1, 73, 5, rampa('8c40d8 d090ff ecd0ff ffffff'), d=6, glow=True)
    f.metal([(-3, 5), (3, 5), (0, 0)], HIERRO, d=4, veta=False)
    for x, y, fase in ((-9, 72, 0), (7, 68, 6), (-1, 86, 10), (7, 88, 3), (-13, 82, 12)):
        f.chispa(x, y, F.hx('d8a0ff'), fase)
        f.chispa(x + 1, y + 1, F.hx('8c40d8'), fase)
    return f, ('baculo', 28, 0.76, 0.48, -25)


def divine_staff():
    """Baculo del alba: aureola de oro con rayos y un prisma celeste en el centro, sobre dos alas cortas."""
    f = Forja(61)
    f.asta([(0, 3), (0, 58)], BLANCA[:3], ancho=4, d=3, grano=False)
    for y in (8, 30, 48):
        f.banda(y, ORO, hw=3, alto=3, d=4)
    f.mango(16, 30, F.hx('1c4890'), ORO[2], hw=2, d=3.5, paso=4)
    ala = [(3, 52), (10, 53), (11, 56), (16, 57), (17, 61), (21, 63), (20, 70), (15, 65), (10, 62), (3, 61)]
    f.metal(ala, MARFIL, d=3, espejo=True, veta=False)
    for s in (-1, 1):
        for a, b in (((5, 57), (10, 53)), ((9, 59), (15, 57)), ((12, 61), (19, 63))):
            f.linea([(s * a[0], a[1]), (s * b[0], b[1])], MARFIL[0], 1.0)
    for ang in (90, 45, 135, 0, 180):
        cx, cy = math.cos(math.radians(ang)), math.sin(math.radians(ang))
        f.pluma(cx * 12, 76 + cy * 12, 7 if ang == 90 else 6, 4, ang, ORO, d=2.5)
    f.arco(0, 76, 11.5, 4.2, 0, 360, ORO, d=3.5)
    f.metal([(-3, 58), (3, 58), (2, 66), (-2, 66)], ORO, d=4, veta=False)
    f.metal([(-5, 54), (5, 54), (6, 58), (0, 61), (-6, 58)], ORO, d=5, veta=False)
    f.gema(0, 57, ZAFIRO, d=6.5, r=2)
    f.rombo(0, 76, 8, rampa('1c5cb0 3ca4e8 90e0ff f0ffff'), d=4, glow=True)
    f.rombo(0, 76, 4, rampa('90e0ff d8f8ff ffffff ffffff'), d=5, glow=True)
    f.metal([(-3, 8), (3, 8), (0, 0)], ORO, d=4, veta=False)
    return f, ('baculo', 28, 0.76, 0.48, -25)


def saint_staff():
    """Baculo de la santa: cayado de madera clara con hojas vivas, una campana de oro y una esmeralda."""
    f = Forja(71)
    f.asta([(1, 3), (-1, 30), (1, 58), (-2, 70)], BLANCA[:3], ancho=4, d=3)
    f.curva([(-1, 68), (-6, 96), (19, 98), (17, 76)], [5, 5, 5, 4], degradado('0 8c7458 0.5 c8b48c 1 f4e8c4'), d=3, filo=-1)
    f.arco(13, 76, 4, 3.4, 90, 360, BLANCA, d=3)
    hoja = [(-3, 62), (-10, 62), (-16, 68), (-17, 74), (-10, 72), (-5, 68)]
    f.metal(hoja, JADE, d=2.5, veta=False)
    f.linea([(-4, 65), (-15, 72)], JADE[3], 1.0)
    f.metal([(-2, 76), (-7, 80), (-9, 87), (-3, 85), (0, 80)], JADE, d=2.5, veta=False)
    f.metal([(1, 40), (7, 41), (11, 46), (12, 51), (6, 49), (2, 45)], JADE, d=2.5, veta=False)
    f.linea([(2, 43), (10, 49)], JADE[3], 1.0)
    f.linea([(12, 74), (12, 70)], ORO[2], 2.0, solo=False, d=2)
    f.metal([(9, 70), (15, 70), (16, 64), (18, 61), (6, 61), (8, 64)], ORO, d=5, veta=False)
    f.linea([(8, 63), (16, 63)], ORO[0], 1.0)
    f.gema(12, 60, F.hx('ffe070'), d=4, r=2)
    f.gema(1, 74, F.hx('28d478'), d=5, r=3)
    for y, x in ((10, 1), (28, -1), (56, 1)):
        f.banda(y, ORO, hw=3, alto=2, d=4, x0=x)
    f.mango(14, 26, F.hx('186048'), ORO[2], hw=2, d=3.5, paso=4)
    f.metal([(-2, 6), (4, 6), (1, 0)], ORO, d=4, veta=False)
    for x, y, fase in ((20, 58, 0), (5, 57, 6), (-13, 84, 11), (19, 90, 3)):
        f.chispa(x, y, F.hx('fff0a0'), fase)
    return f, ('baculo', 26, 0.76, 0.48, -25)


# ================================================================ armas de mana (energia cristalizada)
MANA = rampa('0c4858 18908c 54d8c8 d8fff6')
CRISTAL = degradado('0 0c3c58 0.4 1890a0 0.75 68e8d4 1 eafff8')


AURORA = degradado('0 0c5c6c 0.3 1cb8b0 0.55 48c8ec 0.78 7c7cf4 1 e4b8ff')


def mana_sword():
    f = Forja(81)
    f.hoja([(30, 5, 5), (34, 4, 4), (76, 4, 4), (84, 5, 5), (95, 0.5, 0.5)], AURORA, d=2, filo=0.55, nucleo=-0.3, glow=True)
    f.linea([(0, 34), (0, 80)], F.hx('e8fff8'), 1.0, glow=True)
    for y in (44, 58, 72):
        f.rombo(0, y, 5, MANA, d=3.2, glow=True)
        f.rombo(0, y, 2, rampa('e8fff8 ffffff ffffff ffffff'), d=4, glow=True)
    f.metal([(3, 24), (10, 26), (15, 32), (16, 39), (11, 33), (7, 31), (3, 31)], MANA, d=3.5, espejo=True, veta=False, glow=True)
    f.rombo(0, 28, 7, MANA, d=5.5, centro=AMATISTA, glow=True)
    f.mango(9, 23, F.hx('123848'), MANA[2], hw=2, d=3, paso=4)
    f.banda(8, MANA, hw=3, alto=2, d=4)
    f.rombo(0, 5, 5, MANA, d=4.5, centro=AMATISTA, glow=True)
    for x, y, fase in ((-9, 50, 0), (8, 66, 5), (-8, 80, 9), (10, 42, 12)):
        f.chispa(x, y, F.hx('a0fff0'), fase)
    return f, ('espada', 15, 0.72, 0.5, 55)


def mana_spear():
    f = Forja(83)
    f.asta([(0, 3), (0, 60)], MANA[:3], ancho=3, d=2.5, grano=False)
    f.mango(16, 30, F.hx('123848'), MANA[2], hw=2, d=3, paso=4)
    f.hoja([(64, 3, 3), (72, 6, 6), (95, 0.5, 0.5)], AURORA, d=2.5, filo=0.55, nucleo=-0.3, glow=True)
    f.metal([(2, 58), (9, 62), (12, 72), (12, 80), (8, 70), (2, 66)], MANA, d=3, espejo=True, veta=False, glow=True)
    f.rombo(0, 62, 8, MANA, d=5, centro=AMATISTA, glow=True)
    for y in (8, 34, 52):
        f.rombo(0, y, 4, MANA, d=4, glow=True)
    f.metal([(-2, 6), (2, 6), (0, 0)], MANA, d=3, veta=False, glow=True)
    for x, y, fase in ((-9, 86, 0), (8, 90, 7), (-7, 54, 11)):
        f.chispa(x, y, F.hx('a0fff0'), fase)
    return f, ('espada', 24, 0.82, 0.52, 55)


def mana_hammer():
    f = Forja(85)
    f.asta([(0, 3), (0, 62)], MANA[:3], ancho=4, d=3, grano=False)
    f.mango(14, 30, F.hx('123848'), MANA[2], hw=2, d=3.5, paso=4)
    cabeza = [(-17, 62), (17, 62), (21, 66), (21, 80), (17, 84), (-17, 84), (-21, 80), (-21, 66)]
    f.placa(cabeza, AURORA, lambda x, y: 0.75 - abs(x) / 34.0 + (y - 73) / 60.0, d=7, glow=True)
    for s in (-1, 1):
        f.metal([(s * 11, 60), (s * 14, 60), (s * 14, 86), (s * 11, 86)], MANA, d=9, veta=False, glow=True)
    f.rombo(0, 73, 11, MANA, d=9, centro=AMATISTA, glow=True)
    f.rombo(0, 73, 4, rampa('a0fff0 e8fff8 ffffff ffffff'), d=10, glow=True)
    f.placa([(-3, 84), (3, 84), (0, 94)], AURORA, alto(70, 94), d=3, glow=True)
    f.banda(57, MANA, hw=4, alto=4, d=5)
    for y in (8, 44):
        f.banda(y, MANA, hw=3, alto=2, d=4)
    f.rombo(0, 5, 5, MANA, d=4.5, centro=AMATISTA, glow=True)
    return f, ('espada', 20, 0.78, 0.48, 55)


# ================================================================ talisman y accesorios
def talisman():
    """Sellos de exorcista: tira de papel escrita, con cordon rojo, moneda y borla."""
    f = Forja(91)
    papel = degradado('0 c8a868 0.5 ecd8a4 1 fff2cc')
    f.placa([(-9, 16), (-5, 19), (0, 16), (5, 19), (9, 16), (9, 56), (-9, 56)], papel, alto(16, 56), d=1.5)
    tinta = F.hx('b01828')
    f.arco(0, 39, 7.2, 2.0, 0, 360, rampa('7c0a18 b01828 d02838 e85050'), d=2)
    for pts in ([(-6, 51), (6, 51)], [(0, 51), (0, 46)], [(-4, 48), (4, 48)],
                [(0, 44), (0, 34)], [(-4, 39), (4, 39)], [(-3, 42), (3, 36)], [(3, 42), (-3, 36)],
                [(0, 32), (0, 22)], [(-5, 28), (5, 28)], [(-5, 28), (-5, 23)], [(5, 28), (5, 23)]):
        f.linea(pts, tinta, 1.6, glow=True)
    f.metal([(-11, 55), (11, 55), (11, 60), (-11, 60)], CARMIN, d=3, veta=False)
    f.arco(0, 66, 6.5, 3.4, 0, 360, ORO, d=3)
    f.linea([(0, 59), (0, 61)], CARMIN[2], 3.0, solo=False, d=3)
    f.gema(0, 66, RUBI, d=3, r=2)
    f.curva([(0, 18), (-2, 12), (2, 8), (0, 1)], [4, 5, 6, 3], degradado('0 bc1c30 1 6c0820'), d=2.5, filo=1)
    f.banda(13, ORO, hw=3, alto=3, d=3.5)
    return f, ('talisman', 58, 0.45, 0.36, 55)


def system_ring():
    f = Forja(93)
    f.arco(0, 17, 12.5, 6, 0, 360, ORO, d=4)
    f.metal([(-10, 25), (-6, 34), (6, 34), (10, 25), (5, 27), (-5, 27)], ORO, d=5, veta=False)
    f.rombo(0, 36, 10, rampa('0c2c68 1c68c0 3cb4f0 d0f8ff'), d=6, centro=ZAFIRO, glow=True)
    f.gema(0, 36, ZAFIRO, d=7.5, r=3)
    for s in (-1, 1):
        f.gema(s * 12, 17, ZAFIRO, d=5, r=2)
    f.chispa(9, 45, F.hx('d0f8ff'), 2)
    return f, ('accesorio', 17, 0.3, 0.28, 55)


def system_amulet():
    f = Forja(95)
    f.arco(0, 40, 17, 2.6, -25, 205, ORO, d=2)
    for s in (-1, 1):
        f.linea([(s * 15.5, 33), (s * 3, 26)], ORO[2], 2.4, solo=False, d=2)
    ala = [(4, 14), (11, 16), (12, 19), (17, 20), (16, 25), (19, 29), (12, 27), (8, 24), (4, 23)]
    f.metal(ala, MARFIL, d=2.5, espejo=True, veta=False)
    for s in (-1, 1):
        for a, b in (((6, 20), (11, 16)), ((9, 22), (16, 21))):
            f.linea([(s * a[0], a[1]), (s * b[0], b[1])], MARFIL[0], 1.0)
    f.metal([(-7, 18), (0, 28), (7, 18), (0, 3)], ORO, d=4, veta=False)
    f.rombo(0, 17, 8, ORO, d=5, centro=ZAFIRO)
    f.gema(0, 17, ZAFIRO, d=6.5, r=3)
    f.metal([(-3, 25), (3, 25), (3, 30), (-3, 30)], ORO, d=3.5, veta=False)
    return f, ('accesorio', 16, 0.3, 0.28, 55)


def shadow_cloak():
    """Manto del monarca plegado: capucha, hombreras de hierro, broche y faldon en puntas."""
    f = Forja(97)
    tela = degradado('0 0c0818 0.5 221640 1 442c74')
    f.placa([(-14, 40), (14, 40), (17, 26), (20, 4), (13, 10), (9, 2), (4, 9), (0, 1), (-4, 9), (-9, 2), (-13, 10),
             (-20, 4), (-17, 26)], tela, alto(0, 42), d=2)
    for pts in ([(-8, 34), (-12, 10)], [(-2, 34), (-3, 10)], [(5, 34), (7, 10)], [(11, 34), (15, 12)]):
        f.linea(pts, F.hx('0a0614'), 1.6)
    for pts in ([(-10, 34), (-15, 10)], [(2, 34), (2, 12)], [(8, 34), (11, 10)]):
        f.linea(pts, F.hx('503888'), 1.0)
    f.placa([(-11, 39), (-12, 46), (-7, 53), (0, 56), (7, 53), (12, 46), (11, 39), (0, 34)], tela, alto(20, 56), d=3)
    f.placa([(-7, 41), (-7, 46), (-3, 50), (3, 50), (7, 46), (7, 41), (0, 37)],
            degradado('0 000000 1 140c24'), alto(34, 52), d=3.5)
    for s in (-1, 1):
        f.celda(s * 3 - (1 if s > 0 else 0), 44, F.hx('c890ff'), 4, glow=True)
        f.celda(s * 4 - (1 if s > 0 else 0), 44, F.hx('8c40d8'), 4, glow=True)
    f.metal([(8, 41), (16, 42), (21, 37), (19, 33), (10, 35)], HIERRO, d=4.5, espejo=True, veta=False)
    f.linea([(-9, 36), (0, 33), (9, 36)], ORO[2], 2.0)
    f.gema(0, 34, AMATISTA, d=5, r=3)
    return f, ('accesorio', 28, 0.3, 0.28, 55)


ARMAS = {n: globals()[n] for n in (
    'divine_sword', 'dark_sword', 'shadow_dagger', 'battle_axe', 'scythe', 'blood_lance', 'dark_staff', 'divine_staff',
    'saint_staff', 'mana_sword', 'mana_spear', 'mana_hammer', 'talisman', 'system_ring', 'system_amulet', 'shadow_cloak')}


def main(out, nombres):
    nombres = nombres or list(ARMAS)
    vistas, manos = [], []
    for n in nombres:
        f, (tipo, agarre, t, p, ang) = ARMAS[n]()
        cuantos = F.guardar(n, f, F.pantalla(f, agarre, t, ang, p, gui=tipo != 'accesorio'))
        print(n, cuantos, 'cubos')
        vistas.append(F.vista(n))
        manos.append(F.en_mano(n))
    F.lamina(vistas, os.path.join(out, 'vista.png'), min(6, len(vistas)))
    F.lamina(manos, os.path.join(out, 'mano.png'), min(4, len(manos)))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2:])
