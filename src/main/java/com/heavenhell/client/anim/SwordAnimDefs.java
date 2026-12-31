package com.heavenhell.client.anim;

import com.heavenhell.skill.SwordAnim;

import java.util.EnumMap;
import java.util.Map;

/**
 * Definición de cada animación de espada: fotogramas clave de la mano en primera persona, del
 * cuerpo en tercera persona y de la estela. Los tiempos están en ticks desde que empieza y
 * coinciden con los del servidor en KnightSkills (momento del golpe).
 */
final class SwordAnimDefs {

    /** Una estela de espada: un arco que recorre el aire. Ángulos en grados dentro del plano inclinado. */
    /** tint: 0 = aura oscura, 1 = luz, 2 = acero. */
    record Trail(float start, float end, float tilt, float a0, float a1, float radius, float width,
                 int tint, float height) {
    }

    /**
     * hand: {t, x, y, z, rotX, rotY, rotZ}. body: {t, giro (+ = a la derecha), inclinación adelante, avance}.
     * strikes: ticks del golpe (para la sacudida de cámara). shake: intensidad.
     */
    record Def(float duration, double[][] hand, double[][] body, Trail[] trails, float[] strikes, float shake) {
    }

    private static final Map<SwordAnim, Def> DEFS = new EnumMap<>(SwordAnim.class);

    private SwordAnimDefs() {
    }

    static Def get(SwordAnim anim) {
        return DEFS.get(anim);
    }

    private static double[] k(double... v) {
        return v;
    }

    private static Trail trail(float start, float end, float tilt, float a0, float a1, float radius, float width,
                               boolean light, float height) {
        return new Trail(start, end, tilt, a0, a1, radius, width, light ? 1 : 0, height);
    }

    static {
        // ---- Caballero oscuro --------------------------------------------------------------
        // Corte abisal: el brazo se echa atrás y arriba cargando aura, se queda un instante y luego
        // recorre todo el arco desde la espalda hasta delante con un solo movimiento pesado.
        DEFS.put(SwordAnim.ABYSS_SLASH, new Def(30.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(6, 0.10, 0.18, 0.16, 10, -6, -30),
                        k(11, 0.34, 0.50, 0.36, 24, -16, -86),
                        k(13.5, 0.37, 0.54, 0.40, 27, -18, -92),
                        k(15.2, 0.00, 0.14, -0.20, -10, 4, 20),
                        k(17, -0.46, -0.20, -0.62, -52, 26, 112),
                        k(19, -0.50, -0.24, -0.66, -58, 28, 118),
                        k(30, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(11, 34, -10, -0.16),
                        k(13.5, 38, -12, -0.20),
                        k(17, -40, 20, 0.55),
                        k(19, -42, 22, 0.60),
                        k(30, 0, 0, 0)},
                new Trail[] {trail(13.5F, 17.2F, 22.0F, -50.0F, 200.0F, 2.1F, 0.8F, false, 1.25F)},
                new float[] {15.2F}, 1.7F));

        DEFS.put(SwordAnim.SLASH_FLURRY, new Def(22.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(2, 0.12, 0.18, 0.10, 8, -4, -45),
                        k(5.5, -0.30, 0.00, -0.36, -30, 14, 62),
                        k(7, -0.18, 0.12, 0.05, 8, 8, 48),
                        k(10.5, 0.32, -0.06, -0.36, -30, -14, -64),
                        k(13, 0.10, 0.42, 0.10, 24, 0, -8),
                        k(16.5, 0.00, -0.24, -0.46, -58, 0, 8),
                        k(22, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(2, 18, 4, 0),
                        k(5.5, -26, 8, 0.25),
                        k(7, -18, 4, 0.1),
                        k(10.5, 26, 8, 0.3),
                        k(13, 0, -4, 0.1),
                        k(16.5, 0, 16, 0.45),
                        k(22, 0, 0, 0)},
                new Trail[] {
                        trail(2.0F, 5.5F, -25.0F, 0.0F, 180.0F, 1.8F, 0.45F, false, 1.15F),
                        trail(7.0F, 10.5F, -30.0F, 180.0F, 0.0F, 1.8F, 0.45F, false, 1.2F),
                        trail(13.0F, 16.5F, 90.0F, 0.0F, 180.0F, 2.0F, 0.55F, false, 1.2F)},
                new float[] {4.0F, 9.0F, 15.0F}, 0.7F));

        DEFS.put(SwordAnim.DARK_EDGE, new Def(20.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(5, 0.00, 0.30, 0.02, 12, 0, -14),
                        k(8, 0.02, 0.46, -0.06, 16, 0, -4),
                        k(14, 0.02, 0.46, -0.06, 16, 0, -4),
                        k(20, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(8, 0, -6, 0),
                        k(14, 0, -6, 0),
                        k(20, 0, 0, 0)},
                new Trail[] {trail(5.0F, 9.0F, 90.0F, 0.0F, 120.0F, 1.2F, 0.4F, false, 1.3F)},
                new float[] {8.0F}, 0.4F));

        DEFS.put(SwordAnim.ABYSS_CLEAVE, new Def(34.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(8, 0.04, 0.34, 0.14, 22, 0, -8),
                        k(16, 0.02, 0.58, 0.20, 36, 0, 0),
                        k(18, 0.00, 0.60, 0.20, 38, 0, 0),
                        k(21, 0.00, -0.38, -0.52, -72, 0, 0),
                        k(34, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(16, 0, -14, -0.15),
                        k(18, 0, -16, -0.15),
                        k(21, 0, 26, 0.55),
                        k(34, 0, 0, 0)},
                new Trail[] {trail(18.0F, 21.0F, 90.0F, 0.0F, 180.0F, 2.3F, 1.0F, false, 1.25F)},
                new float[] {20.0F}, 2.4F));

        // ---- Caballero divino --------------------------------------------------------------
        // Puertas: en primera persona la mano sale adelante y empuja; al cruzar, se cubre.
        DEFS.put(SwordAnim.GATE_PUSH, new Def(46.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(7, -0.10, 0.10, 0.20, -20, 10, 8),
                        k(13, -0.30, 0.22, -0.40, -55, 18, 12),
                        k(26, -0.10, 0.20, -0.46, -55, -10, 6),
                        k(38, 0.10, 0.04, -0.10, -12, -8, 0),
                        k(46, 0, 0, 0, 0, 0, 0)},
                new double[][] {k(0, 0, 0, 0), k(46, 0, 0, 0)},
                new Trail[] {},
                new float[] {13.0F}, 0.9F));

        DEFS.put(SwordAnim.GATE_STEP, new Def(24.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(5, -0.34, 0.30, -0.10, -20, 30, 60),
                        k(14, -0.44, 0.40, -0.14, -26, 36, 74),
                        k(24, 0, 0, 0, 0, 0, 0)},
                new double[][] {k(0, 0, 0, 0), k(24, 0, 0, 0)},
                new Trail[] {},
                new float[] {}, 0.0F));

        DEFS.put(SwordAnim.LIGHT_STEP, new Def(12.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(3, 0.10, 0.06, 0.22, 16, -10, -26),
                        k(5, -0.04, -0.06, -0.58, -62, 0, 0),
                        k(12, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(3, 10, -8, -0.2),
                        k(5, -10, 22, 0.6),
                        k(12, 0, 0, 0)},
                new Trail[] {},
                new float[] {4.0F}, 0.8F));

        // Onda de luz: la espada sube por detrás de la cabeza y baja en un arco largo.
        DEFS.put(SwordAnim.LIGHT_WAVE, new Def(26.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(5, 0.16, 0.40, 0.20, 18, 0, -40),
                        k(9, 0.20, 0.62, 0.30, 30, -10, -70),
                        k(10.5, 0.22, 0.64, 0.32, 32, -10, -74),
                        k(12.5, -0.05, 0.10, -0.30, -18, 8, 30),
                        k(14.5, -0.40, -0.28, -0.60, -54, 22, 104),
                        k(16, -0.44, -0.30, -0.62, -58, 24, 110),
                        k(26, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(9, 20, -8, -0.10),
                        k(10.5, 22, -10, -0.12),
                        k(14.5, -30, 18, 0.50),
                        k(16, -32, 20, 0.55),
                        k(26, 0, 0, 0)},
                new Trail[] {trail(10.5F, 14.8F, -28.0F, -40.0F, 196.0F, 2.0F, 0.7F, true, 1.25F)},
                new float[] {12.5F}, 1.1F));

        DEFS.put(SwordAnim.RADIANT_COUNTER, new Def(20.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(4, -0.16, 0.10, -0.10, 6, 22, 22),
                        k(15, -0.16, 0.10, -0.10, 6, 22, 22),
                        k(20, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(4, -12, 3, 0),
                        k(15, -12, 3, 0),
                        k(20, 0, 0, 0)},
                new Trail[] {},
                new float[] {}, 0.0F));

        DEFS.put(SwordAnim.COUNTER_STRIKE, new Def(12.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(2, 0.14, 0.12, 0.06, 8, -6, -48),
                        k(5, -0.30, -0.02, -0.40, -30, 14, 82),
                        k(12, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(2, 28, 4, 0),
                        k(5, -46, 12, 0.3),
                        k(12, 0, 0, 0)},
                new Trail[] {trail(2.0F, 5.0F, 8.0F, 0.0F, 180.0F, 1.7F, 0.6F, true, 1.2F)},
                new float[] {3.0F}, 1.1F));

        DEFS.put(SwordAnim.FLASH_STRIKE, new Def(10.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(1, 0.14, 0.12, 0.06, 8, -6, -46),
                        k(3.5, -0.28, -0.02, -0.38, -28, 12, 70),
                        k(10, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(1, 20, 3, 0),
                        k(3.5, -28, 10, 0.25),
                        k(10, 0, 0, 0)},
                new Trail[] {trail(1.0F, 3.5F, 14.0F, 0.0F, 180.0F, 1.6F, 0.5F, true, 1.2F)},
                new float[] {2.0F}, 0.5F));

        DEFS.put(SwordAnim.CELESTIAL_BLADE, new Def(34.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(10, 0.02, 0.44, 0.12, 20, 0, -4),
                        k(16, 0.00, 0.60, 0.16, 32, 0, 0),
                        k(18, 0.00, 0.60, 0.16, 34, 0, 0),
                        k(21, 0.00, -0.36, -0.52, -70, 0, 0),
                        k(34, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(16, 0, -12, -0.1),
                        k(18, 0, -14, -0.1),
                        k(21, 0, 24, 0.5),
                        k(34, 0, 0, 0)},
                new Trail[] {trail(18.0F, 21.0F, 90.0F, 0.0F, 180.0F, 2.4F, 1.0F, true, 1.25F)},
                new float[] {19.0F}, 2.2F));
        // ---- Vampiro (hechizos: sin espada) ---------------------------------------------------
        // Lanza de sangre: la mano sube con la palma al frente mientras la lanza se forma, y empuja al soltarla (tick 16).
        DEFS.put(SwordAnim.CAST_LANCE, new Def(28.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(6, -0.10, 0.30, 0.02, 22, 0, 12),
                        k(15, -0.12, 0.36, 0.04, 30, 0, 16),
                        k(18, -0.16, 0.26, -0.36, -18, 0, 8),
                        k(28, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(14, 0, -6, -0.05),
                        k(18, 0, 14, 0.30),
                        k(28, 0, 0, 0)},
                new Trail[] {},
                new float[] {16.0F}, 1.3F));

        // Carga de la lanza: la mano sube con la palma al frente y se queda ahí, firme, mientras la sangre se junta.
        DEFS.put(SwordAnim.LANCE_CHARGE, new Def(160.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(8, -0.10, 0.30, 0.02, 22, 0, 12),
                        k(20, -0.14, 0.38, 0.06, 32, 0, 16),
                        k(160, -0.14, 0.38, 0.06, 32, 0, 16)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(10, 0, -6, -0.05),
                        k(160, 0, -6, -0.05)},
                new Trail[] {},
                new float[] {}, 0.0F));

        // Lanzamiento: el brazo se echa atrás un instante y empuja con todo el cuerpo (empuje en el tick 5).
        DEFS.put(SwordAnim.LANCE_THROW, new Def(16.0F,
                new double[][] {
                        k(0, -0.14, 0.38, 0.06, 32, 0, 16),
                        k(3, -0.18, 0.46, 0.16, 46, 0, 22),
                        k(5, -0.16, 0.20, -0.48, -34, 0, 6),
                        k(16, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, -6, -0.05),
                        k(3, 8, -12, -0.14),
                        k(5, -6, 24, 0.42),
                        k(16, 0, 0, 0)},
                new Trail[] {},
                new float[] {5.0F}, 1.4F));

        // Mordisco: el cuerpo se lanza hacia adelante y la cabeza cae sobre la presa (golpe en el tick 4).
        DEFS.put(SwordAnim.BITE, new Def(16.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(3, 0.00, 0.10, 0.02, 10, 0, 0),
                        k(5, 0.00, -0.08, -0.30, -20, 0, 0),
                        k(16, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(2, 0, -10, -0.10),
                        k(5, 0, 34, 0.55),
                        k(10, 0, 30, 0.50),
                        k(16, 0, 0, 0)},
                new Trail[] {},
                new float[] {4.0F}, 0.9F));

        // Paso de sangre: el cuerpo se encoge y se disuelve (tick 4).
        DEFS.put(SwordAnim.BLOOD_STEP, new Def(14.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(4, 0.00, 0.14, 0.06, 14, 0, 6),
                        k(14, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(4, 18, -16, -0.05),
                        k(14, 0, 0, 0)},
                new Trail[] {},
                new float[] {4.0F}, 0.7F));
        // ---- Hechizos genéricos (sin espada) -----------------------------------------------------
        // Proyectil: la mano sube, el hechizo se condensa (hasta el tick 10) y se empuja hacia adelante.
        DEFS.put(SwordAnim.CAST_BOLT, new Def(20.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(5, -0.10, 0.28, 0.02, 20, 0, 12),
                        k(9, -0.12, 0.32, 0.04, 26, 0, 14),
                        k(11, -0.16, 0.24, -0.34, -16, 0, 8),
                        k(20, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(8, 0, -5, -0.04),
                        k(11, 0, 12, 0.25),
                        k(20, 0, 0, 0)},
                new Trail[] {},
                new float[] {10.0F}, 0.9F));

        // Golpe al suelo: la mano cae sobre el piso y el hechizo surge del punto marcado (tick 8).
        DEFS.put(SwordAnim.CAST_GROUND, new Def(22.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(5, -0.08, 0.34, 0.04, 28, 0, 10),
                        k(8, -0.10, -0.18, -0.30, -48, 0, 6),
                        k(22, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(5, 0, -8, -0.04),
                        k(8, 0, 24, 0.30),
                        k(22, 0, 0, 0)},
                new Trail[] {},
                new float[] {8.0F}, 1.1F));

        // Plegaria / bendición: la mano se eleva y se queda arriba mientras el hechizo se completa.
        DEFS.put(SwordAnim.CAST_HOLD, new Def(24.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(6, -0.06, 0.40, 0.04, 20, 0, 8),
                        k(16, -0.06, 0.44, 0.04, 22, 0, 8),
                        k(24, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(6, 0, -10, 0),
                        k(16, 0, -10, 0),
                        k(24, 0, 0, 0)},
                new Trail[] {},
                new float[] {12.0F}, 0.6F));

        // Salto: el cuerpo se agacha y se lanza hacia adelante y arriba.
        DEFS.put(SwordAnim.CAST_LEAP, new Def(18.0F,
                new double[][] {
                        k(0, 0, 0, 0, 0, 0, 0),
                        k(3, 0.00, -0.10, 0.06, 14, 0, 0),
                        k(6, 0.00, 0.12, -0.20, -26, 0, 0),
                        k(18, 0, 0, 0, 0, 0, 0)},
                new double[][] {
                        k(0, 0, 0, 0),
                        k(3, 0, 22, -0.1),
                        k(6, 0, -14, 0.5),
                        k(18, 0, 0, 0)},
                new Trail[] {},
                new float[] {5.0F}, 0.8F));
        bare(SwordAnim.MANA_SLASH, SwordAnim.SLASH_FLURRY);
        bare(SwordAnim.MANA_DASH, SwordAnim.FLASH_STRIKE);
        bare(SwordAnim.MANA_SLAM, SwordAnim.ABYSS_CLEAVE);
        steel(SwordAnim.KNIGHT_CUT, SwordAnim.LIGHT_WAVE);
        steel(SwordAnim.KNIGHT_SPIN, SwordAnim.SLASH_FLURRY);
        steel(SwordAnim.KNIGHT_REND, SwordAnim.ABYSS_CLEAVE);
        bare(SwordAnim.DARK_EDGE_PLAIN, SwordAnim.DARK_EDGE);
    }

    private static void steel(SwordAnim anim, SwordAnim base) {
        Def d = DEFS.get(base);
        Trail[] trails = java.util.Arrays.stream(d.trails())
                .map(t -> new Trail(t.start(), t.end(), t.tilt(), t.a0(), t.a1(), t.radius(), t.width(), 2, t.height()))
                .toArray(Trail[]::new);
        DEFS.put(anim, new Def(d.duration(), d.hand(), d.body(), trails, d.strikes(), d.shake()));
    }

    private static void bare(SwordAnim anim, SwordAnim base) {
        Def d = DEFS.get(base);
        DEFS.put(anim, new Def(d.duration(), d.hand(), d.body(), new Trail[] {}, d.strikes(), d.shake()));
    }
}
