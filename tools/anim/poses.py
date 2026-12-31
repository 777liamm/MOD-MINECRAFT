"""Las poses en tercera persona de cada corte. Se miran con preview.py y se pasan al juego con generar.py.

Grados. ra/la/rl/ll = brazos y piernas (cabeceo, giro, ladeo); body = cuerpo entero (cabeceo + = hacia atrás,
giro + = hacia la izquierda); item = la espada dentro del puño (cabeceo -90 = en línea con el brazo); h = altura.
Brazo: cabeceo negativo = adelante y arriba; giro + = hacia la derecha del jugador; ladeo del derecho + = hacia
afuera, del izquierdo - = hacia afuera. Pierna: cabeceo negativo = adelante.
"""
from math import cos, radians

REST = {'torso': (0, 0, 0), 'ra': (0, 0, 0), 'la': (0, 0, 0), 'rl': (0, 0, 0), 'll': (0, 0, 0), 'body': (0, 0, 0),
        'item': (0, 0, 0), 'h': (0,), 'head': (0, 0, 0)}


def anim(*steps):
    """Cada paso: (tick, curva, cambios). Lo que no se nombra se queda como estaba."""
    keys, last = [], dict(REST)
    for tick, curve, changes in steps:
        last = dict(last)
        for part, value in changes.items():
            last[part] = value if isinstance(value, tuple) else (value,)
        pitch, yaw, _ = last['body']
        if 'head' not in changes:       # la cabeza sigue mirando al frente aunque el cuerpo gire
            turn = ((yaw + 180) % 360) - 180
            last['head'] = (max(-35, min(35, pitch * 0.7)), max(-75, min(75, turn)), 0)
        # los pies no se hunden en el piso: la altura no baja más de lo que permiten las piernas
        reach = max(cos(radians(last[leg][0])) * cos(radians(last[leg][2])) for leg in ('rl', 'll'))
        if last['h'][0] < 0:
            last['h'] = (max(last['h'][0], -0.70 * (1 - reach) - 0.07),)
        keys.append((tick, curve, last))
    return keys


def stand(tick, curve='SOFT'):
    return (tick, curve, {k: v for k, v in REST.items() if k != 'head'})


ANIMS = {}

# Corte abisal: gira toda la espalda, la espada arrastra atrás y abajo, sube, y cruza el cuerpo entero.
ANIMS['ABYSS_SLASH'] = anim(
    stand(0),
    (5, 'RISE', dict(body=(4, -35, 0), ra=(15, 55, 45), item=(-60, 0, 0), la=(-70, -30, -10),
                     rl=(28, 0, 8), ll=(-32, 0, -6), h=-0.20)),
    (11, 'SOFT', dict(body=(8, -68, 0), ra=(-105, 120, 30), item=(-70, 0, 0), la=(-95, 10, -25),
                      rl=(34, 0, 12), ll=(-38, 0, -8), h=-0.28)),
    (13, 'SOFT', dict(body=(10, -76, 0), ra=(-118, 132, 30), h=-0.32)),
    (16, 'SNAP', dict(body=(-18, 30, 0), ra=(-82, -35, 0), item=(-88, 0, 0), la=(30, 0, -60),
                        rl=(46, 0, 6), ll=(-52, 0, -6), h=-0.34)),
    (19, 'RISE', dict(body=(-22, 58, 0), ra=(-40, -75, -20), item=(-70, 0, 0), la=(45, 0, -75), h=-0.36)),
    (23, 'SOFT', dict(body=(-18, 52, 0), ra=(-34, -70, -18), h=-0.30)),
    stand(30))

# Ráfaga: tres tajos encadenados, cada uno usa el final del anterior como carga del siguiente.
ANIMS['SLASH_FLURRY'] = anim(
    stand(0),
    (3, 'RISE', dict(body=(0, -50, 0), ra=(-120, 105, 20), item=(-70, 0, 0), la=(-60, -20, -10),
                       rl=(20, 0, 8), ll=(-26, 0, -6), h=-0.18)),
    (5, 'SNAP', dict(body=(-12, 42, 0), ra=(-55, -65, 0), item=(-85, 0, 0), la=(25, 0, -50), h=-0.24)),
    (7, 'RISE', dict(body=(-4, 66, 0), ra=(-125, -80, -10), item=(-75, 0, 0), la=(-20, 0, -40),
                       rl=(-24, 0, 8), ll=(22, 0, -6))),
    (10, 'SNAP', dict(body=(-12, -46, 0), ra=(-60, 80, 25), item=(-85, 0, 0), la=(-55, 30, -10),
                       rl=(-36, 0, 8), ll=(34, 0, -6), h=-0.28)),
    (13, 'RISE', dict(body=(16, -10, 0), ra=(-195, 15, 20), item=(-35, 0, 0), la=(-165, -15, -20),
                      rl=(10, 0, 8), ll=(-14, 0, -8), h=0.14)),
    (16, 'SNAP', dict(body=(-30, 6, 0), ra=(-35, -12, 0), item=(-52, 0, 0), la=(40, 0, -35),
                        rl=(42, 0, 6), ll=(-54, 0, -6), h=-0.42)),
    (18, 'SOFT', dict(body=(-26, 6, 0), ra=(-25, -14, 0), h=-0.38)),
    stand(22))

# Filo oscuro: la espada se planta delante, la mano libre la recorre y el cuerpo se abre al encenderse.
ANIMS['DARK_EDGE'] = anim(
    stand(0),
    (4, 'RISE', dict(body=(-10, -15, 0), ra=(-75, -35, 0), item=(0, 0, -15), la=(-70, 48, 0),
                     rl=(12, 0, 8), ll=(-16, 0, -8), h=-0.14)),
    (7, 'SOFT', dict(body=(-12, -20, 0), ra=(-95, -30, 0), la=(-112, 40, 0), h=-0.18)),
    (9, 'SNAP', dict(body=(16, 24, 0), ra=(-160, 40, 40), item=(-55, 0, 0), la=(20, 0, -80),
                     rl=(-8, 0, 16), ll=(10, 0, -16), h=0.04)),
    (15, 'SOFT', dict(body=(12, 20, 0), ra=(-150, 45, 45), la=(15, 0, -72), h=0.02)),
    stand(20))

# Tajo del abismo: se agazapa, levanta el mandoble con las dos manos, se arquea y descarga hasta el suelo.
ANIMS['ABYSS_CLEAVE'] = anim(
    stand(0),
    (5, 'RISE', dict(body=(-24, -10, 0), ra=(-15, 0, 18), item=(-70, 0, 0), la=(-30, 25, 0),
                     rl=(30, 0, 10), ll=(-44, 0, -10), h=-0.40)),
    (12, 'SOFT', dict(body=(6, -6, 0), ra=(-145, -10, 0), item=(-60, 0, 0), la=(-135, 38, 0),
                      rl=(16, 0, 10), ll=(-22, 0, -10), h=-0.06)),
    (18, 'SOFT', dict(body=(30, 0, 0), ra=(-222, -8, 8), item=(-45, 0, 0), la=(-212, 30, 0),
                      rl=(20, 0, 8), ll=(-12, 0, -8), h=0.20)),
    (21, 'SNAP', dict(body=(-48, 0, 0), ra=(-48, -22, 0), item=(-50, 0, 0), la=(-52, 36, 0),
                        rl=(52, 0, 12), ll=(-68, 0, -10), h=-0.55)),
    (26, 'SOFT', dict(body=(-44, 0, 0), ra=(-42, -22, 0), la=(-46, 36, 0), h=-0.52)),
    stand(34))

# Paso de luz: se encoge y se dispara con la espada como lanza.
ANIMS['LIGHT_STEP'] = anim(
    stand(0),
    (3, 'RISE', dict(body=(-6, -45, 0), ra=(20, 40, 30), item=(-90, 0, 0), la=(-80, -15, 0),
                     rl=(30, 0, 6), ll=(-36, 0, -6), h=-0.30)),
    (5, 'SNAP', dict(body=(-36, 38, 0), ra=(-95, -34, 0), item=(-90, 0, 0), la=(60, 0, -30),
                     rl=(55, 0, 4), ll=(-60, 0, -4), h=-0.38)),
    (8, 'SOFT', dict(body=(-30, 34, 0), h=-0.32)),
    stand(12))

# Onda de luz: la espada sube girando por detrás y baja en diagonal de hombro a cadera.
ANIMS['LIGHT_WAVE'] = anim(
    stand(0),
    (5, 'RISE', dict(body=(6, -30, 0), ra=(-120, 40, 35), item=(-55, 0, 0), la=(-105, 30, -10),
                     rl=(20, 0, 8), ll=(-26, 0, -6), h=-0.10)),
    (10, 'SOFT', dict(body=(20, -52, 0), ra=(-205, 45, 30), item=(-45, 0, 0), la=(-120, -10, -20),
                        rl=(26, 0, 10), ll=(-30, 0, -8), h=0.08)),
    (13, 'SNAP', dict(body=(-30, 40, 0), ra=(-40, -55, 0), item=(-85, 0, 0), la=(35, 0, -55),
                      rl=(44, 0, 6), ll=(-52, 0, -6), h=-0.36)),
    (17, 'RISE', dict(body=(-28, 56, 0), ra=(-15, -70, -15), h=-0.38)),
    stand(26))

# Contraataque radiante: guardia firme, la hoja cruzada delante del cuerpo.
ANIMS['RADIANT_COUNTER'] = anim(
    stand(0),
    (4, 'SNAP', dict(body=(8, -28, 0), ra=(-85, -55, 0), item=(10, 0, -40), la=(-92, 30, 0),
                     rl=(30, 0, 10), ll=(-30, 0, -8), h=-0.26)),
    (15, 'SOFT', dict(body=(10, -30, 0), h=-0.28)),
    stand(20))

# Respuesta: desde la guardia, un revés seco que abre todo el pecho.
ANIMS['COUNTER_STRIKE'] = anim(
    stand(0),
    (2, 'RISE', dict(body=(0, 55, 0), ra=(-90, -85, 0), item=(-80, 0, 0), la=(-30, 0, -20),
                     rl=(-18, 0, 8), ll=(20, 0, -6), h=-0.18)),
    (4, 'SNAP', dict(body=(-8, -55, 0), ra=(-88, 100, 15), item=(-90, 0, 0), la=(-50, 40, 0),
                     rl=(-34, 0, 8), ll=(32, 0, -8), h=-0.24)),
    (7, 'SOFT', dict(body=(-6, -62, 0), ra=(-80, 115, 20))),
    stand(12))

ANIMS['FLASH_STRIKE'] = anim(
    stand(0),
    (1, 'RISE', dict(body=(0, -42, 0), ra=(-110, 95, 20), item=(-80, 0, 0), la=(-60, -20, 0),
                     rl=(24, 0, 6), ll=(-28, 0, -6), h=-0.20)),
    (3, 'SNAP', dict(body=(-18, 52, 0), ra=(-55, -70, 0), item=(-90, 0, 0), la=(40, 0, -50),
                     rl=(44, 0, 6), ll=(-48, 0, -6), h=-0.32)),
    (6, 'SOFT', dict(body=(-16, 56, 0), ra=(-48, -74, 0))),
    stand(10))

# Hoja celestial: la espada al cielo, el cuerpo se estira, y cae con todo el peso.
ANIMS['CELESTIAL_BLADE'] = anim(
    stand(0),
    (6, 'RISE', dict(body=(-14, 0, 0), ra=(-60, -30, 0), item=(10, 0, 0), la=(-62, 40, 0),
                     rl=(16, 0, 10), ll=(-24, 0, -10), h=-0.24)),
    (13, 'SOFT', dict(body=(16, 0, 0), ra=(-180, -18, 0), item=(5, 0, 0), la=(-178, 22, 0),
                      rl=(0, 0, 6), ll=(-4, 0, -6), h=0.18)),
    (20, 'SOFT', dict(body=(24, 0, 0), ra=(-205, -14, 4), item=(-30, 0, 0), la=(-200, 24, 0), h=0.30)),
    (23, 'SNAP', dict(body=(-42, 0, 0), ra=(-55, -22, 0), item=(-50, 0, 0), la=(-58, 36, 0),
                      rl=(48, 0, 12), ll=(-66, 0, -12), h=-0.52)),
    (28, 'SOFT', dict(body=(-38, 0, 0), h=-0.48)),
    stand(34))

# Caballero despertado: esgrima a dos manos, más baja y pesada que la de las facciones.
ANIMS['KNIGHT_CUT'] = anim(
    stand(0),
    (4, 'RISE', dict(body=(8, -40, 0), ra=(-185, 40, 35), item=(-55, 0, 0), la=(-160, 10, 0),
                     rl=(26, 0, 12), ll=(-34, 0, -8), h=-0.20)),
    (6, 'SOFT', dict(body=(12, -48, 0), ra=(-195, 45, 35))),
    (8, 'SNAP', dict(body=(-32, 36, 0), ra=(-38, -50, 0), item=(-80, 0, 0), la=(-45, 8, 0),
                     rl=(48, 0, 8), ll=(-58, 0, -8), h=-0.42)),
    (12, 'RISE', dict(body=(-30, 46, 0), ra=(-22, -62, -10), h=-0.44)),
    stand(18))

# Giro completo con la hoja extendida.
ANIMS['KNIGHT_SPIN'] = anim(
    stand(0),
    (4, 'RISE', dict(body=(-8, -70, 0), ra=(-85, 120, 20), item=(-88, 0, 0), la=(-70, -30, -30),
                     rl=(24, 0, 14), ll=(-28, 0, -14), h=-0.34)),
    (7, 'WIND', dict(body=(-10, 90, 0), ra=(-90, 70, 30), la=(-20, 0, -90), h=-0.30)),
    (10, 'LINE', dict(body=(-10, 270, 0), ra=(-90, 65, 30), h=-0.28)),
    (13, 'RISE', dict(body=(-6, 360, 0), ra=(-70, -30, 0), la=(10, 0, -50), h=-0.30)),
    (18, 'SOFT', dict(body=(0, 360, 0), ra=(0, 0, 0), la=(0, 0, 0), item=(0, 0, 0), rl=(0, 0, 0),
                      ll=(0, 0, 0), h=0)))

# Desgarro: carga la hoja hacia atrás junto a la cadera y la arranca hacia arriba.
ANIMS['KNIGHT_REND'] = anim(
    stand(0),
    (6, 'RISE', dict(body=(-30, -55, 0), ra=(35, 30, 30), item=(-80, 0, 0), la=(-40, 30, 0),
                     rl=(40, 0, 10), ll=(-52, 0, -8), h=-0.50)),
    (12, 'SOFT', dict(body=(-34, -68, 0), ra=(50, 38, 32), h=-0.56)),
    (15, 'SNAP', dict(body=(24, 30, 0), ra=(-175, -28, 10), item=(-60, 0, 0), la=(30, 0, -60),
                      rl=(-6, 0, 8), ll=(8, 0, -8), h=0.16)),
    (19, 'RISE', dict(body=(30, 38, 0), ra=(-198, -30, 10), h=0.10)),
    stand(26))

# Puertas: las dos manos empujan las hojas, con el peso del cuerpo detrás.
ANIMS['GATE_PUSH'] = anim(
    stand(0),
    (7, 'RISE', dict(body=(6, 0, 0), ra=(-60, -10, 20), la=(-60, 10, -20), rl=(10, 0, 6), ll=(-20, 0, -6), h=-0.08)),
    (13, 'SNAP', dict(body=(-22, 0, 0), ra=(-92, -8, 6), la=(-92, 8, -6), rl=(38, 0, 6), ll=(-42, 0, -6), h=-0.26)),
    (26, 'SOFT', dict(body=(-28, 0, 0), ra=(-96, 22, 6), la=(-96, -22, -6), rl=(42, 0, 6), h=-0.28)),
    (38, 'SOFT', dict(body=(-6, 0, 0), ra=(-40, 30, 30), la=(-40, -30, -30), rl=(8, 0, 4), ll=(-10, 0, -4), h=-0.04)),
    stand(46))

# Cruzar: se cubre la cara con el brazo y da un paso largo hacia adentro.
ANIMS['GATE_STEP'] = anim(
    stand(0),
    (5, 'RISE', dict(body=(-16, -12, 0), ra=(20, 0, 22), la=(-115, 45, 0), rl=(30, 0, 4), ll=(-38, 0, -4), h=-0.18)),
    (11, 'SOFT', dict(body=(-26, -16, 0), ra=(35, 0, 30), la=(-125, 52, 0), rl=(-36, 0, 4), ll=(30, 0, -4), h=-0.22)),
    (18, 'SOFT', dict(body=(-18, -10, 0), rl=(20, 0, 4), ll=(-26, 0, -4), h=-0.12)),
    stand(24))
# ------------------------------------------------------------------ conjuros
# Los tiempos coinciden con el momento en que sale cada hechizo en el servidor.

# Proyectil: lleva la mano atrás girando el hombro, apunta con la otra y la arroja dando un paso.
ANIMS['CAST_BOLT'] = anim(
    stand(0),
    (4, 'RISE', dict(body=(8, -48, 0), ra=(-25, 55, 45), la=(-92, 22, 0), rl=(24, 0, 8), ll=(-26, 0, -6), h=-0.18)),
    (7, 'SNAP', dict(body=(-18, 32, 0), ra=(-96, -16, 0), la=(35, 0, -55), rl=(40, 0, 6), ll=(-48, 0, -6), h=-0.30)),
    (11, 'SOFT', dict(body=(-10, 38, 0), ra=(-116, -10, 8), la=(40, 0, -60), h=-0.24)),
    stand(20))

# Suelo: junta el poder abajo, lo levanta sobre la cabeza y cae de rodilla golpeando.
ANIMS['CAST_GROUND'] = anim(
    stand(0),
    (4, 'RISE', dict(body=(-22, 0, 0), ra=(-30, -20, 10), la=(-30, 20, -10), rl=(22, 0, 12), ll=(-32, 0, -12), h=-0.30)),
    (10, 'SOFT', dict(body=(24, 0, 0), ra=(-188, 10, 26), la=(-188, -10, -26), rl=(6, 0, 10), ll=(-8, 0, -10), h=0.22)),
    (13, 'SNAP', dict(body=(-44, 0, 0), ra=(-48, -14, 6), la=(-48, 14, -6), rl=(56, 0, 14), ll=(-70, 0, -12), h=-0.56)),
    (18, 'SOFT', dict(body=(-40, 0, 0), h=-0.52)),
    stand(26))

# Canalizar: se cierra sobre el poder con los brazos cruzados y lo revienta abriendo el pecho.
ANIMS['CAST_HOLD'] = anim(
    stand(0),
    (6, 'RISE', dict(body=(-14, 0, 0), ra=(-78, -46, 0), la=(-78, 46, 0), rl=(16, 0, 10), ll=(-22, 0, -10), h=-0.22)),
    (11, 'SOFT', dict(body=(-22, 0, 0), ra=(-68, -54, 0), la=(-68, 54, 0), h=-0.30)),
    (14, 'SNAP', dict(body=(18, 0, 0), ra=(-132, 45, 68), la=(-132, -45, -68), rl=(-6, 0, 14), ll=(8, 0, -14), h=0.08)),
    (20, 'SOFT', dict(body=(14, 0, 0), ra=(-142, 48, 72), la=(-142, -48, -72), h=0.06)),
    stand(28))

# Impulso: se encoge con los brazos atrás y salta abriéndolos.
ANIMS['CAST_LEAP'] = anim(
    stand(0),
    (2, 'RISE', dict(body=(-26, 0, 0), ra=(42, 0, 28), la=(42, 0, -28), rl=(30, 0, 8), ll=(-42, 0, -8), h=-0.40)),
    (5, 'SNAP', dict(body=(14, 0, 0), ra=(-152, 25, 52), la=(-152, -25, -52), rl=(22, 0, 6), ll=(-30, 0, -6), h=0.18)),
    (11, 'SOFT', dict(body=(10, 0, 0), ra=(-135, 30, 62), la=(-135, -30, -62), h=0.10)),
    stand(18))

# Lanza conjurada: la sostiene sobre el hombro con todo el torso girado y la dispara de una zancada.
ANIMS['CAST_LANCE'] = anim(
    stand(0),
    (8, 'RISE', dict(body=(10, -55, 0), ra=(-172, 32, 30), item=(-45, 0, 0), la=(-95, 25, 0),
                     rl=(30, 0, 10), ll=(-30, 0, -8), h=-0.20)),
    (13, 'SOFT', dict(body=(18, -68, 0), ra=(-192, 36, 34), h=-0.24)),
    (15, 'SNAP', dict(body=(-30, 36, 0), ra=(-70, -30, 0), item=(-70, 0, 0), la=(42, 0, -55),
                      rl=(50, 0, 6), ll=(-58, 0, -6), h=-0.42)),
    (20, 'SOFT', dict(body=(-28, 40, 0), ra=(-55, -36, 0), h=-0.40)),
    stand(28))

# Tajo de maná: carga sobre el hombro y cruza.
ANIMS['MANA_SLASH'] = anim(
    stand(0),
    (2, 'RISE', dict(body=(6, -48, 0), ra=(-160, 70, 30), item=(-60, 0, 0), la=(-70, -10, -10),
                     rl=(24, 0, 10), ll=(-28, 0, -8), h=-0.18)),
    (4, 'SNAP', dict(body=(-20, 46, 0), ra=(-50, -62, 0), item=(-84, 0, 0), la=(32, 0, -55),
                     rl=(42, 0, 6), ll=(-50, 0, -6), h=-0.34)),
    (8, 'SOFT', dict(body=(-18, 52, 0), ra=(-38, -68, -10), h=-0.32)),
    stand(14))

# Estocada en carrera: el cuerpo se tira entero detrás de la punta.
ANIMS['MANA_DASH'] = anim(
    stand(0),
    (1, 'RISE', dict(body=(-6, -48, 0), ra=(18, 42, 30), item=(-90, 0, 0), la=(-85, 15, 0),
                     rl=(30, 0, 6), ll=(-36, 0, -6), h=-0.28)),
    (3, 'SNAP', dict(body=(-38, 36, 0), ra=(-96, -32, 0), item=(-90, 0, 0), la=(62, 0, -32),
                     rl=(56, 0, 4), ll=(-62, 0, -4), h=-0.40)),
    (10, 'SOFT', dict(body=(-32, 32, 0), h=-0.34)),
    stand(16))

# Golpe de mazo: las dos manos arriba, la espalda arqueada y todo abajo.
ANIMS['MANA_SLAM'] = anim(
    stand(0),
    (5, 'RISE', dict(body=(26, -6, 0), ra=(-205, -10, 8), item=(-45, 0, 0), la=(-198, 30, 0),
                     rl=(12, 0, 10), ll=(-18, 0, -10), h=0.14)),
    (6, 'SOFT', dict(body=(30, -6, 0), ra=(-218, -10, 8))),
    (8, 'SNAP', dict(body=(-48, 0, 0), ra=(-44, -22, 0), item=(-50, 0, 0), la=(-48, 36, 0),
                     rl=(54, 0, 14), ll=(-68, 0, -12), h=-0.56)),
    (13, 'SOFT', dict(body=(-44, 0, 0), h=-0.52)),
    stand(20))
