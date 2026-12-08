package com.heavenhell.network;

/** Estilos visuales de las ventanas [SISTEMA]. Se envían como byte por la red. */
public final class NotificationStyle {
    /** Sistema neutro (azul cian). */
    public static final int SYSTEM = 0;
    /** Ventana formal con el diseño de la Luz. */
    public static final int LIGHT = 1;
    /** Ventana formal con el diseño de la Oscuridad. */
    public static final int DARK = 2;
    public static final int WARNING = 3;
    /** El sistema de la Luz hablando como amigo (con avatar). */
    public static final int VOICE_LIGHT = 4;
    /** El sistema de la Oscuridad hablando como amigo (con avatar). */
    public static final int VOICE_DARK = 5;

    private NotificationStyle() {
    }

    public static boolean isVoice(int style) {
        return style == VOICE_LIGHT || style == VOICE_DARK;
    }
}
