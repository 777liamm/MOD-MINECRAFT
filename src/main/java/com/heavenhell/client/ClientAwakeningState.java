package com.heavenhell.client;

import com.heavenhell.config.HHConfig;
import net.minecraft.util.Mth;

/**
 * Estado local de la secuencia del despertar: temblor, oscurecimiento, destello final,
 * y los niveles del cielo (color y portal) que usa el renderizador.
 */
public final class ClientAwakeningState {

    private static final int FLASH_DURATION_TICKS = 24;
    /** Tiempo que tarda el cielo en calmarse tras el clímax (30 s). */
    private static final int AFTERGLOW_TICKS = 600;
    /** Secuela tras el clímax (12 s): las barras de cine siguen y el temblor se apaga poco a poco. Debe coincidir con el servidor. */
    private static final int AFTERMATH_TICKS = 240;
    private static final int BARS_OPEN_TICKS = 30;

    private static int total = 0;
    private static int remaining = 0;
    private static int flashTicks = 0;
    private static int afterglow = 0;
    private static int aftermath = 0;
    private static boolean awakened = false;

    private ClientAwakeningState() {
    }

    /** remaining > 0 inicia/actualiza la secuencia; remaining == 0 la termina con un destello. */
    public static void apply(int newTotal, int newRemaining, boolean newAwakened) {
        if (newRemaining > 0) {
            total = Math.max(newTotal, newRemaining);
            remaining = newRemaining;
            flashTicks = 0;
            afterglow = 0;
            aftermath = 0;
            awakened = false;
        } else {
            boolean wasActive = remaining > 0;
            total = 0;
            remaining = 0;
            awakened = newAwakened;
            if (wasActive && newAwakened) {
                flashTicks = FLASH_DURATION_TICKS;
                afterglow = AFTERGLOW_TICKS;
                aftermath = AFTERMATH_TICKS;
            } else if (!newAwakened) {
                afterglow = 0;
                aftermath = 0;
            }
        }
    }

    public static void reset() {
        total = 0;
        remaining = 0;
        flashTicks = 0;
        afterglow = 0;
        aftermath = 0;
        awakened = false;
    }

    public static void clientTick() {
        // Se queda en 1 hasta que el servidor confirme el final, para no cortar el temblor antes de tiempo.
        if (remaining > 1) {
            remaining--;
        }
        if (flashTicks > 0) {
            flashTicks--;
        }
        if (afterglow > 0) {
            afterglow--;
        }
        if (aftermath > 0) {
            aftermath--;
        }
    }

    /** true mientras dura el cine: la secuencia en sí y su secuela. */
    public static boolean isCinematic() {
        return isActive() || aftermath > 0;
    }

    /**
     * Intensidad del clímax (0..1): sube durante la secuencia y, en la secuela, baja poco a poco desde 1.
     * Gobierna el temblor, el campo de visión y el borde oscuro, para que el final no corte en seco.
     */
    public static float climax(float partialTick) {
        if (isActive()) {
            return progress(partialTick);
        }
        if (aftermath > 0) {
            float k = Mth.clamp((aftermath - partialTick) / AFTERMATH_TICKS, 0.0F, 1.0F);
            return k * k;
        }
        return 0.0F;
    }

    /** Cuánto se han cerrado las barras de cine (0 = abiertas, 1 = cerradas). */
    public static float bars(float partialTick) {
        if (isActive()) {
            float t = Mth.clamp((progress(partialTick) - 0.35F) / 0.25F, 0.0F, 1.0F);
            return ease(t);
        }
        if (aftermath > 0) {
            return ease(Mth.clamp((aftermath - partialTick) / BARS_OPEN_TICKS, 0.0F, 1.0F));
        }
        return 0.0F;
    }

    public static boolean isActive() {
        return remaining > 0 && total > 0;
    }

    /** 0.0 al comenzar la secuencia, ~1.0 al llegar al clímax. */
    public static float progress() {
        return progress(0.0F);
    }

    /** Igual que progress(), suavizado con el tick parcial para que las animaciones no den saltos. */
    public static float progress(float partialTick) {
        if (total <= 0) {
            return 0.0F;
        }
        float left = Math.max(remaining - partialTick, 0.0F);
        return Mth.clamp(1.0F - left / (float) total, 0.0F, 1.0F);
    }

    /** Intensidad (0..1) del destello posterior al clímax. */
    public static float flashAlpha() {
        return flashTicks > 0 ? (float) flashTicks / (float) FLASH_DURATION_TICKS : 0.0F;
    }

    /** Cuánto se tiñe el cielo (0 = normal, 1 = totalmente alterado). */
    public static float skyTint(float partialTick) {
        if (isActive()) {
            return ease(Mth.clamp(progress(partialTick) / 0.6F, 0.0F, 1.0F));
        }
        if (awakened) {
            float frac = afterglow / (float) AFTERGLOW_TICKS;
            if (frac <= 0.0F && !HHConfig.CLIENT.persistentRift.get()) {
                return 0.0F;
            }
            return 0.22F + 0.78F * frac;
        }
        return 0.0F;
    }

    /** Cuánto se ha desgarrado el cielo (0 = intacto, 1 = abierto del todo). El renderizador da la forma. */
    public static float portal(float partialTick) {
        if (isActive()) {
            return Mth.clamp((progress(partialTick) - 0.05F) / 0.92F, 0.0F, 1.0F);
        }
        if (awakened) {
            float frac = afterglow / (float) AFTERGLOW_TICKS;
            if (frac <= 0.0F && !HHConfig.CLIENT.persistentRift.get()) {
                return 0.0F;
            }
            return 0.62F + 0.38F * frac;
        }
        return 0.0F;
    }

    /** true si hay algo que dibujar en el cielo. */
    public static boolean skyVisible() {
        return isActive() || (awakened && (afterglow > 0 || HHConfig.CLIENT.persistentRift.get()));
    }

    private static float ease(float x) {
        return x * x * (3.0F - 2.0F * x);
    }
}
