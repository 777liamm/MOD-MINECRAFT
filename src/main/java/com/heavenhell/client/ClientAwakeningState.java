package com.heavenhell.client;

import net.minecraft.util.Mth;

/** Estado local de la secuencia del despertar (temblor, oscurecimiento y destello final). */
public final class ClientAwakeningState {

    private static final int FLASH_DURATION_TICKS = 24;

    private static int total = 0;
    private static int remaining = 0;
    private static int flashTicks = 0;

    private ClientAwakeningState() {
    }

    /** remaining > 0 inicia/actualiza la secuencia; remaining == 0 la termina con un destello. */
    public static void apply(int newTotal, int newRemaining) {
        if (newRemaining > 0) {
            total = Math.max(newTotal, newRemaining);
            remaining = newRemaining;
            flashTicks = 0;
        } else {
            if (remaining > 0) {
                flashTicks = FLASH_DURATION_TICKS;
            }
            total = 0;
            remaining = 0;
        }
    }

    public static void reset() {
        total = 0;
        remaining = 0;
        flashTicks = 0;
    }

    public static void clientTick() {
        // Se queda en 1 hasta que el servidor confirme el final, para no cortar el temblor antes de tiempo.
        if (remaining > 1) {
            remaining--;
        }
        if (flashTicks > 0) {
            flashTicks--;
        }
    }

    public static boolean isActive() {
        return remaining > 0 && total > 0;
    }

    /** 0.0 al comenzar la secuencia, ~1.0 al llegar al clímax. */
    public static float progress() {
        if (total <= 0) {
            return 0.0F;
        }
        return Mth.clamp(1.0F - (float) remaining / (float) total, 0.0F, 1.0F);
    }

    /** Intensidad (0..1) del destello posterior al clímax. */
    public static float flashAlpha() {
        return flashTicks > 0 ? (float) flashTicks / (float) FLASH_DURATION_TICKS : 0.0F;
    }
}
