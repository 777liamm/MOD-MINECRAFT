package com.heavenhell.client.anim;

import com.heavenhell.skill.SwordAnim;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;

import java.util.Map;

/**
 * Cuerpo entero de cada corte en tercera persona. GENERADO por tools/anim/generar.py: las poses se editan en
 * tools/anim/poses.py.
 */
final class SwordPoses {

    /** tick, curva de llegada y 22 valores: brazos, piernas, cuerpo, espada y cabeza (grados) más la altura. */
    private record Key(float tick, Ease ease, float[] v) {
    }

    private static Map<SwordAnim, KeyframeAnimation> target;

    private SwordPoses() {
    }

    static void register(Map<SwordAnim, KeyframeAnimation> poses) {
        target = poses;
        put(SwordAnim.ABYSS_SLASH,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(5F, Ease.OUTCUBIC, 15F, 55F, 45F, -70F, -30F, -10F, 28F, 0F, 8F, -32F, 0F, -6F, 4F, -35F, 0F, -60F, 0F, 0F, 2.8F, -35F, 0F, -0.158F),
                k(11F, Ease.INOUTSINE, -105F, 120F, 30F, -95F, 10F, -25F, 34F, 0F, 12F, -38F, 0F, -8F, 8F, -68F, 0F, -70F, 0F, 0F, 5.6F, -68F, 0F, -0.202F),
                k(13F, Ease.INOUTSINE, -118F, 132F, 30F, -95F, 10F, -25F, 34F, 0F, 12F, -38F, 0F, -8F, 10F, -76F, 0F, -70F, 0F, 0F, 7F, -75F, 0F, -0.202F),
                k(16F, Ease.OUTEXPO, -82F, -35F, 0F, 30F, 0F, -60F, 46F, 0F, 6F, -52F, 0F, -6F, -18F, 30F, 0F, -88F, 0F, 0F, -12.6F, 30F, 0F, -0.286F),
                k(19F, Ease.OUTCUBIC, -40F, -75F, -20F, 45F, 0F, -75F, 46F, 0F, 6F, -52F, 0F, -6F, -22F, 58F, 0F, -70F, 0F, 0F, -15.4F, 58F, 0F, -0.286F),
                k(23F, Ease.INOUTSINE, -34F, -70F, -18F, 45F, 0F, -75F, 46F, 0F, 6F, -52F, 0F, -6F, -18F, 52F, 0F, -70F, 0F, 0F, -12.6F, 52F, 0F, -0.286F),
                k(30F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.SLASH_FLURRY,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(3F, Ease.OUTCUBIC, -120F, 105F, 20F, -60F, -20F, -10F, 20F, 0F, 8F, -26F, 0F, -6F, 0F, -50F, 0F, -70F, 0F, 0F, 0F, -50F, 0F, -0.119F),
                k(5F, Ease.OUTEXPO, -55F, -65F, 0F, 25F, 0F, -50F, 20F, 0F, 8F, -26F, 0F, -6F, -12F, 42F, 0F, -85F, 0F, 0F, -8.4F, 42F, 0F, -0.119F),
                k(7F, Ease.OUTCUBIC, -125F, -80F, -10F, -20F, 0F, -40F, -24F, 0F, 8F, 22F, 0F, -6F, -4F, 66F, 0F, -75F, 0F, 0F, -2.8F, 66F, 0F, -0.119F),
                k(10F, Ease.OUTEXPO, -60F, 80F, 25F, -55F, 30F, -10F, -36F, 0F, 8F, 34F, 0F, -6F, -12F, -46F, 0F, -85F, 0F, 0F, -8.4F, -46F, 0F, -0.193F),
                k(13F, Ease.OUTCUBIC, -195F, 15F, 20F, -165F, -15F, -20F, 10F, 0F, 8F, -14F, 0F, -8F, 16F, -10F, 0F, -35F, 0F, 0F, 11.2F, -10F, 0F, 0.14F),
                k(16F, Ease.OUTEXPO, -35F, -12F, 0F, 40F, 0F, -35F, 42F, 0F, 6F, -54F, 0F, -6F, -30F, 6F, 0F, -52F, 0F, 0F, -21F, 6F, 0F, -0.253F),
                k(18F, Ease.INOUTSINE, -25F, -14F, 0F, 40F, 0F, -35F, 42F, 0F, 6F, -54F, 0F, -6F, -26F, 6F, 0F, -52F, 0F, 0F, -18.2F, 6F, 0F, -0.253F),
                k(22F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.DARK_EDGE,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(4F, Ease.OUTCUBIC, -75F, -35F, 0F, -70F, 48F, 0F, 12F, 0F, 8F, -16F, 0F, -8F, -10F, -15F, 0F, 0F, 0F, -15F, -7F, -15F, 0F, -0.092F),
                k(7F, Ease.INOUTSINE, -95F, -30F, 0F, -112F, 40F, 0F, 12F, 0F, 8F, -16F, 0F, -8F, -12F, -20F, 0F, 0F, 0F, -15F, -8.4F, -20F, 0F, -0.092F),
                k(9F, Ease.OUTEXPO, -160F, 40F, 40F, 20F, 0F, -80F, -8F, 0F, 16F, 10F, 0F, -16F, 16F, 24F, 0F, -55F, 0F, 0F, 11.2F, 24F, 0F, 0.04F),
                k(15F, Ease.INOUTSINE, -150F, 45F, 45F, 15F, 0F, -72F, -8F, 0F, 16F, 10F, 0F, -16F, 12F, 20F, 0F, -55F, 0F, 0F, 8.4F, 20F, 0F, 0.02F),
                k(20F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.ABYSS_CLEAVE,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(5F, Ease.OUTCUBIC, -15F, 0F, 18F, -30F, 25F, 0F, 30F, 0F, 10F, -44F, 0F, -10F, -24F, -10F, 0F, -70F, 0F, 0F, -16.8F, -10F, 0F, -0.173F),
                k(12F, Ease.INOUTSINE, -145F, -10F, 0F, -135F, 38F, 0F, 16F, 0F, 10F, -22F, 0F, -10F, 6F, -6F, 0F, -60F, 0F, 0F, 4.2F, -6F, 0F, -0.06F),
                k(18F, Ease.INOUTSINE, -222F, -8F, 8F, -212F, 30F, 0F, 20F, 0F, 8F, -12F, 0F, -8F, 30F, 0F, 0F, -45F, 0F, 0F, 21F, 0F, 0F, 0.2F),
                k(21F, Ease.OUTEXPO, -48F, -22F, 0F, -52F, 36F, 0F, 52F, 0F, 12F, -68F, 0F, -10F, -48F, 0F, 0F, -50F, 0F, 0F, -33.6F, 0F, 0F, -0.348F),
                k(26F, Ease.INOUTSINE, -42F, -22F, 0F, -46F, 36F, 0F, 52F, 0F, 12F, -68F, 0F, -10F, -44F, 0F, 0F, -50F, 0F, 0F, -30.8F, 0F, 0F, -0.348F),
                k(34F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.LIGHT_STEP,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(3F, Ease.OUTCUBIC, 20F, 40F, 30F, -80F, -15F, 0F, 30F, 0F, 6F, -36F, 0F, -6F, -6F, -45F, 0F, -90F, 0F, 0F, -4.2F, -45F, 0F, -0.167F),
                k(5F, Ease.OUTEXPO, -95F, -34F, 0F, 60F, 0F, -30F, 55F, 0F, 4F, -60F, 0F, -4F, -36F, 38F, 0F, -90F, 0F, 0F, -25.2F, 38F, 0F, -0.369F),
                k(8F, Ease.INOUTSINE, -95F, -34F, 0F, 60F, 0F, -30F, 55F, 0F, 4F, -60F, 0F, -4F, -30F, 34F, 0F, -90F, 0F, 0F, -21F, 34F, 0F, -0.32F),
                k(12F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.LIGHT_WAVE,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(5F, Ease.OUTCUBIC, -120F, 40F, 35F, -105F, 30F, -10F, 20F, 0F, 8F, -26F, 0F, -6F, 6F, -30F, 0F, -55F, 0F, 0F, 4.2F, -30F, 0F, -0.1F),
                k(10F, Ease.INOUTSINE, -205F, 45F, 30F, -120F, -10F, -20F, 26F, 0F, 10F, -30F, 0F, -8F, 20F, -52F, 0F, -45F, 0F, 0F, 14F, -52F, 0F, 0.08F),
                k(13F, Ease.OUTEXPO, -40F, -55F, 0F, 35F, 0F, -55F, 44F, 0F, 6F, -52F, 0F, -6F, -30F, 40F, 0F, -85F, 0F, 0F, -21F, 40F, 0F, -0.269F),
                k(17F, Ease.OUTCUBIC, -15F, -70F, -15F, 35F, 0F, -55F, 44F, 0F, 6F, -52F, 0F, -6F, -28F, 56F, 0F, -85F, 0F, 0F, -19.6F, 56F, 0F, -0.269F),
                k(26F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.RADIANT_COUNTER,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(4F, Ease.OUTEXPO, -85F, -55F, 0F, -92F, 30F, 0F, 30F, 0F, 10F, -30F, 0F, -8F, 8F, -28F, 0F, 10F, 0F, -40F, 5.6F, -28F, 0F, -0.17F),
                k(15F, Ease.INOUTSINE, -85F, -55F, 0F, -92F, 30F, 0F, 30F, 0F, 10F, -30F, 0F, -8F, 10F, -30F, 0F, 10F, 0F, -40F, 7F, -30F, 0F, -0.17F),
                k(20F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.COUNTER_STRIKE,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(2F, Ease.OUTCUBIC, -90F, -85F, 0F, -30F, 0F, -20F, -18F, 0F, 8F, 20F, 0F, -6F, 0F, 55F, 0F, -80F, 0F, 0F, 0F, 55F, 0F, -0.111F),
                k(4F, Ease.OUTEXPO, -88F, 100F, 15F, -50F, 40F, 0F, -34F, 0F, 8F, 32F, 0F, -8F, -8F, -55F, 0F, -90F, 0F, 0F, -5.6F, -55F, 0F, -0.182F),
                k(7F, Ease.INOUTSINE, -80F, 115F, 20F, -50F, 40F, 0F, -34F, 0F, 8F, 32F, 0F, -8F, -6F, -62F, 0F, -90F, 0F, 0F, -4.2F, -62F, 0F, -0.182F),
                k(12F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.FLASH_STRIKE,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(1F, Ease.OUTCUBIC, -110F, 95F, 20F, -60F, -20F, 0F, 24F, 0F, 6F, -28F, 0F, -6F, 0F, -42F, 0F, -80F, 0F, 0F, 0F, -42F, 0F, -0.134F),
                k(3F, Ease.OUTEXPO, -55F, -70F, 0F, 40F, 0F, -50F, 44F, 0F, 6F, -48F, 0F, -6F, -18F, 52F, 0F, -90F, 0F, 0F, -12.6F, 52F, 0F, -0.269F),
                k(6F, Ease.INOUTSINE, -48F, -74F, 0F, 40F, 0F, -50F, 44F, 0F, 6F, -48F, 0F, -6F, -16F, 56F, 0F, -90F, 0F, 0F, -11.2F, 56F, 0F, -0.269F),
                k(10F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.CELESTIAL_BLADE,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(6F, Ease.OUTCUBIC, -60F, -30F, 0F, -62F, 40F, 0F, 16F, 0F, 10F, -24F, 0F, -10F, -14F, 0F, 0F, 10F, 0F, 0F, -9.8F, 0F, 0F, -0.107F),
                k(13F, Ease.INOUTSINE, -180F, -18F, 0F, -178F, 22F, 0F, 0F, 0F, 6F, -4F, 0F, -6F, 16F, 0F, 0F, 5F, 0F, 0F, 11.2F, 0F, 0F, 0.18F),
                k(20F, Ease.INOUTSINE, -205F, -14F, 4F, -200F, 24F, 0F, 0F, 0F, 6F, -4F, 0F, -6F, 24F, 0F, 0F, -30F, 0F, 0F, 16.8F, 0F, 0F, 0.3F),
                k(23F, Ease.OUTEXPO, -55F, -22F, 0F, -58F, 36F, 0F, 48F, 0F, 12F, -66F, 0F, -12F, -42F, 0F, 0F, -50F, 0F, 0F, -29.4F, 0F, 0F, -0.312F),
                k(28F, Ease.INOUTSINE, -55F, -22F, 0F, -58F, 36F, 0F, 48F, 0F, 12F, -66F, 0F, -12F, -38F, 0F, 0F, -50F, 0F, 0F, -26.6F, 0F, 0F, -0.312F),
                k(34F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.KNIGHT_CUT,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(4F, Ease.OUTCUBIC, -185F, 40F, 35F, -160F, 10F, 0F, 26F, 0F, 12F, -34F, 0F, -8F, 8F, -40F, 0F, -55F, 0F, 0F, 5.6F, -40F, 0F, -0.155F),
                k(6F, Ease.INOUTSINE, -195F, 45F, 35F, -160F, 10F, 0F, 26F, 0F, 12F, -34F, 0F, -8F, 12F, -48F, 0F, -55F, 0F, 0F, 8.4F, -48F, 0F, -0.155F),
                k(8F, Ease.OUTEXPO, -38F, -50F, 0F, -45F, 8F, 0F, 48F, 0F, 8F, -58F, 0F, -8F, -32F, 36F, 0F, -80F, 0F, 0F, -22.4F, 36F, 0F, -0.306F),
                k(12F, Ease.OUTCUBIC, -22F, -62F, -10F, -45F, 8F, 0F, 48F, 0F, 8F, -58F, 0F, -8F, -30F, 46F, 0F, -80F, 0F, 0F, -21F, 46F, 0F, -0.306F),
                k(18F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.KNIGHT_SPIN,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(4F, Ease.OUTCUBIC, -85F, 120F, 20F, -70F, -30F, -30F, 24F, 0F, 14F, -28F, 0F, -14F, -8F, -70F, 0F, -88F, 0F, 0F, -5.6F, -70F, 0F, -0.15F),
                k(7F, Ease.INCUBIC, -90F, 70F, 30F, -20F, 0F, -90F, 24F, 0F, 14F, -28F, 0F, -14F, -10F, 90F, 0F, -88F, 0F, 0F, -7F, 75F, 0F, -0.15F),
                k(10F, Ease.LINEAR, -90F, 65F, 30F, -20F, 0F, -90F, 24F, 0F, 14F, -28F, 0F, -14F, -10F, 270F, 0F, -88F, 0F, 0F, -7F, -75F, 0F, -0.15F),
                k(13F, Ease.OUTCUBIC, -70F, -30F, 0F, 10F, 0F, -50F, 24F, 0F, 14F, -28F, 0F, -14F, -6F, 360F, 0F, -88F, 0F, 0F, -4.2F, 0F, 0F, -0.15F),
                k(18F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 360F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.KNIGHT_REND,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(6F, Ease.OUTCUBIC, 35F, 30F, 30F, -40F, 30F, 0F, 40F, 0F, 10F, -52F, 0F, -8F, -30F, -55F, 0F, -80F, 0F, 0F, -21F, -55F, 0F, -0.242F),
                k(12F, Ease.INOUTSINE, 50F, 38F, 32F, -40F, 30F, 0F, 40F, 0F, 10F, -52F, 0F, -8F, -34F, -68F, 0F, -80F, 0F, 0F, -23.8F, -68F, 0F, -0.242F),
                k(15F, Ease.OUTEXPO, -175F, -28F, 10F, 30F, 0F, -60F, -6F, 0F, 8F, 8F, 0F, -8F, 24F, 30F, 0F, -60F, 0F, 0F, 16.8F, 30F, 0F, 0.16F),
                k(19F, Ease.OUTCUBIC, -198F, -30F, 10F, 30F, 0F, -60F, -6F, 0F, 8F, 8F, 0F, -8F, 30F, 38F, 0F, -60F, 0F, 0F, 21F, 38F, 0F, 0.1F),
                k(26F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.GATE_PUSH,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(7F, Ease.OUTCUBIC, -60F, -10F, 20F, -60F, 10F, -20F, 10F, 0F, 6F, -20F, 0F, -6F, 6F, 0F, 0F, 0F, 0F, 0F, 4.2F, 0F, 0F, -0.08F),
                k(13F, Ease.OUTEXPO, -92F, -8F, 6F, -92F, 8F, -6F, 38F, 0F, 6F, -42F, 0F, -6F, -22F, 0F, 0F, 0F, 0F, 0F, -15.4F, 0F, 0F, -0.221F),
                k(26F, Ease.INOUTSINE, -96F, 22F, 6F, -96F, -22F, -6F, 42F, 0F, 6F, -42F, 0F, -6F, -28F, 0F, 0F, 0F, 0F, 0F, -19.6F, 0F, 0F, -0.253F),
                k(38F, Ease.INOUTSINE, -40F, 30F, 30F, -40F, -30F, -30F, 8F, 0F, 4F, -10F, 0F, -4F, -6F, 0F, 0F, 0F, 0F, 0F, -4.2F, 0F, 0F, -0.04F),
                k(46F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.GATE_STEP,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(5F, Ease.OUTCUBIC, 20F, 0F, 22F, -115F, 45F, 0F, 30F, 0F, 4F, -38F, 0F, -4F, -16F, -12F, 0F, 0F, 0F, 0F, -11.2F, -12F, 0F, -0.165F),
                k(11F, Ease.INOUTSINE, 35F, 0F, 30F, -125F, 52F, 0F, -36F, 0F, 4F, 30F, 0F, -4F, -26F, -16F, 0F, 0F, 0F, 0F, -18.2F, -16F, 0F, -0.165F),
                k(18F, Ease.INOUTSINE, 35F, 0F, 30F, -125F, 52F, 0F, 20F, 0F, 4F, -26F, 0F, -4F, -18F, -10F, 0F, 0F, 0F, 0F, -12.6F, -10F, 0F, -0.114F),
                k(24F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.CAST_BOLT,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(4F, Ease.OUTCUBIC, -25F, 55F, 45F, -92F, 22F, 0F, 24F, 0F, 8F, -26F, 0F, -6F, 8F, -48F, 0F, 0F, 0F, 0F, 5.6F, -48F, 0F, -0.137F),
                k(7F, Ease.OUTEXPO, -96F, -16F, 0F, 35F, 0F, -55F, 40F, 0F, 6F, -48F, 0F, -6F, -18F, 32F, 0F, 0F, 0F, 0F, -12.6F, 32F, 0F, -0.237F),
                k(11F, Ease.INOUTSINE, -116F, -10F, 8F, 40F, 0F, -60F, 40F, 0F, 6F, -48F, 0F, -6F, -10F, 38F, 0F, 0F, 0F, 0F, -7F, 38F, 0F, -0.237F),
                k(20F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.CAST_GROUND,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(4F, Ease.OUTCUBIC, -30F, -20F, 10F, -30F, 20F, -10F, 22F, 0F, 12F, -32F, 0F, -12F, -22F, 0F, 0F, 0F, 0F, 0F, -15.4F, 0F, 0F, -0.135F),
                k(10F, Ease.INOUTSINE, -188F, 10F, 26F, -188F, -10F, -26F, 6F, 0F, 10F, -8F, 0F, -10F, 24F, 0F, 0F, 0F, 0F, 0F, 16.8F, 0F, 0F, 0.22F),
                k(13F, Ease.OUTEXPO, -48F, -14F, 6F, -48F, 14F, -6F, 56F, 0F, 14F, -70F, 0F, -12F, -44F, 0F, 0F, 0F, 0F, 0F, -30.8F, 0F, 0F, -0.39F),
                k(18F, Ease.INOUTSINE, -48F, -14F, 6F, -48F, 14F, -6F, 56F, 0F, 14F, -70F, 0F, -12F, -40F, 0F, 0F, 0F, 0F, 0F, -28F, 0F, 0F, -0.39F),
                k(26F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.CAST_HOLD,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(6F, Ease.OUTCUBIC, -78F, -46F, 0F, -78F, 46F, 0F, 16F, 0F, 10F, -22F, 0F, -10F, -14F, 0F, 0F, 0F, 0F, 0F, -9.8F, 0F, 0F, -0.107F),
                k(11F, Ease.INOUTSINE, -68F, -54F, 0F, -68F, 54F, 0F, 16F, 0F, 10F, -22F, 0F, -10F, -22F, 0F, 0F, 0F, 0F, 0F, -15.4F, 0F, 0F, -0.107F),
                k(14F, Ease.OUTEXPO, -132F, 45F, 68F, -132F, -45F, -68F, -6F, 0F, 14F, 8F, 0F, -14F, 18F, 0F, 0F, 0F, 0F, 0F, 12.6F, 0F, 0F, 0.08F),
                k(20F, Ease.INOUTSINE, -142F, 48F, 72F, -142F, -48F, -72F, -6F, 0F, 14F, 8F, 0F, -14F, 14F, 0F, 0F, 0F, 0F, 0F, 9.8F, 0F, 0F, 0.06F),
                k(28F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.CAST_LEAP,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(2F, Ease.OUTCUBIC, 42F, 0F, 28F, 42F, 0F, -28F, 30F, 0F, 8F, -42F, 0F, -8F, -26F, 0F, 0F, 0F, 0F, 0F, -18.2F, 0F, 0F, -0.17F),
                k(5F, Ease.OUTEXPO, -152F, 25F, 52F, -152F, -25F, -52F, 22F, 0F, 6F, -30F, 0F, -6F, 14F, 0F, 0F, 0F, 0F, 0F, 9.8F, 0F, 0F, 0.18F),
                k(11F, Ease.INOUTSINE, -135F, 30F, 62F, -135F, -30F, -62F, 22F, 0F, 6F, -30F, 0F, -6F, 10F, 0F, 0F, 0F, 0F, 0F, 7F, 0F, 0F, 0.1F),
                k(18F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.CAST_LANCE,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(8F, Ease.OUTCUBIC, -172F, 32F, 30F, -95F, 25F, 0F, 30F, 0F, 10F, -30F, 0F, -8F, 10F, -55F, 0F, -45F, 0F, 0F, 7F, -55F, 0F, -0.17F),
                k(13F, Ease.INOUTSINE, -192F, 36F, 34F, -95F, 25F, 0F, 30F, 0F, 10F, -30F, 0F, -8F, 18F, -68F, 0F, -45F, 0F, 0F, 12.6F, -68F, 0F, -0.17F),
                k(15F, Ease.OUTEXPO, -70F, -30F, 0F, 42F, 0F, -55F, 50F, 0F, 6F, -58F, 0F, -6F, -30F, 36F, 0F, -70F, 0F, 0F, -21F, 36F, 0F, -0.323F),
                k(20F, Ease.INOUTSINE, -55F, -36F, 0F, 42F, 0F, -55F, 50F, 0F, 6F, -58F, 0F, -6F, -28F, 40F, 0F, -70F, 0F, 0F, -19.6F, 40F, 0F, -0.323F),
                k(28F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.MANA_SLASH,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(2F, Ease.OUTCUBIC, -160F, 70F, 30F, -70F, -10F, -10F, 24F, 0F, 10F, -28F, 0F, -8F, 6F, -48F, 0F, -60F, 0F, 0F, 4.2F, -48F, 0F, -0.14F),
                k(4F, Ease.OUTEXPO, -50F, -62F, 0F, 32F, 0F, -55F, 42F, 0F, 6F, -50F, 0F, -6F, -20F, 46F, 0F, -84F, 0F, 0F, -14F, 46F, 0F, -0.253F),
                k(8F, Ease.INOUTSINE, -38F, -68F, -10F, 32F, 0F, -55F, 42F, 0F, 6F, -50F, 0F, -6F, -18F, 52F, 0F, -84F, 0F, 0F, -12.6F, 52F, 0F, -0.253F),
                k(14F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.MANA_DASH,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(1F, Ease.OUTCUBIC, 18F, 42F, 30F, -85F, 15F, 0F, 30F, 0F, 6F, -36F, 0F, -6F, -6F, -48F, 0F, -90F, 0F, 0F, -4.2F, -48F, 0F, -0.167F),
                k(3F, Ease.OUTEXPO, -96F, -32F, 0F, 62F, 0F, -32F, 56F, 0F, 4F, -62F, 0F, -4F, -38F, 36F, 0F, -90F, 0F, 0F, -26.6F, 36F, 0F, -0.38F),
                k(10F, Ease.INOUTSINE, -96F, -32F, 0F, 62F, 0F, -32F, 56F, 0F, 4F, -62F, 0F, -4F, -32F, 32F, 0F, -90F, 0F, 0F, -22.4F, 32F, 0F, -0.34F),
                k(16F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        put(SwordAnim.MANA_SLAM,
                k(0F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F),
                k(5F, Ease.OUTCUBIC, -205F, -10F, 8F, -198F, 30F, 0F, 12F, 0F, 10F, -18F, 0F, -10F, 26F, -6F, 0F, -45F, 0F, 0F, 18.2F, -6F, 0F, 0.14F),
                k(6F, Ease.INOUTSINE, -218F, -10F, 8F, -198F, 30F, 0F, 12F, 0F, 10F, -18F, 0F, -10F, 30F, -6F, 0F, -45F, 0F, 0F, 21F, -6F, 0F, 0.14F),
                k(8F, Ease.OUTEXPO, -44F, -22F, 0F, -48F, 36F, 0F, 54F, 0F, 14F, -68F, 0F, -12F, -48F, 0F, 0F, -50F, 0F, 0F, -33.6F, 0F, 0F, -0.371F),
                k(13F, Ease.INOUTSINE, -44F, -22F, 0F, -48F, 36F, 0F, 54F, 0F, 14F, -68F, 0F, -12F, -44F, 0F, 0F, -50F, 0F, 0F, -30.8F, 0F, 0F, -0.371F),
                k(20F, Ease.INOUTSINE, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F, 0F));
        target = null;
    }

    private static Key k(float tick, Ease ease, float... v) {
        return new Key(tick, ease, v);
    }

    private static void put(SwordAnim anim, Key... keys) {
        KeyframeAnimation.AnimationBuilder b = new KeyframeAnimation.AnimationBuilder(AnimationFormat.JSON_EMOTECRAFT);
        int end = Math.round(keys[keys.length - 1].tick());
        b.beginTick = 0;
        b.endTick = end;
        b.stopTick = end;
        b.isEasingBefore = true;       // la curva es la de la pose a la que se llega
        KeyframeAnimation.StateCollection[] parts = {b.rightArm, b.leftArm, b.rightLeg, b.leftLeg, b.body, b.rightItem, b.head};
        for (Key key : keys) {
            int tick = Math.round(key.tick());
            for (int i = 0; i < parts.length; i++) {
                KeyframeAnimation.StateCollection part = parts[i];
                part.pitch.setEnabled(true);
                part.yaw.setEnabled(true);
                part.roll.setEnabled(true);
                part.pitch.addKeyFrame(tick, (float) Math.toRadians(key.v()[i * 3]), key.ease());
                part.yaw.addKeyFrame(tick, (float) Math.toRadians(key.v()[i * 3 + 1]), key.ease());
                part.roll.addKeyFrame(tick, (float) Math.toRadians(key.v()[i * 3 + 2]), key.ease());
            }
            b.body.y.setEnabled(true);
            b.body.y.addKeyFrame(tick, key.v()[21], key.ease());
        }
        target.put(anim, b.build());
    }
}
