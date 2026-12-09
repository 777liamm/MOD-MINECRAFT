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

    private NotificationStyle() {
    }
}
