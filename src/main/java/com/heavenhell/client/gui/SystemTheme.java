package com.heavenhell.client.gui;

import com.heavenhell.faction.Faction;
import com.heavenhell.network.NotificationStyle;

/**
 * Diseño visual de las ventanas [SISTEMA]. Cada facción tiene un diseño propio (no solo otros colores):
 * <ul>
 *   <li>NEUTRAL: azul cian de ciencia ficción, con escuadras y un "!" (sistema sin facción).</li>
 *   <li>LIGHT: placa dorada con filigrana y corona de alas.</li>
 *   <li>DARK: placa negra con espinas, gotas rojas y corona de cuernos.</li>
 *   <li>WARNING: ámbar, para advertencias.</li>
 * </ul>
 * Colores en formato ARGB.
 */
public record SystemTheme(
        Kind kind,
        int bgTop, int bgBottom,
        int border, int glow,
        int title, int text, int accent,
        int buttonBg, int buttonHover, int buttonText, int buttonTextHover,
        int dimTop, int dimBottom
) {

    public enum Kind {
        NEUTRAL, LIGHT, DARK, WARNING
    }

    public static final SystemTheme NEUTRAL = new SystemTheme(Kind.NEUTRAL,
            0xE00A1624, 0xE0102A44,
            0xFF4FC3F7, 0xFF4FC3F7,
            0xFFE3F4FF, 0xFFC9DCEE, 0xFF7FD6FF,
            0xFF12263F, 0xFF1D4468, 0xFFC9DCEE, 0xFFFFFFFF,
            0xB0040810, 0xC00A1626);

    /** Luz: placa dorada, texto marrón oscuro, brillos blancos. */
    public static final SystemTheme LIGHT = new SystemTheme(Kind.LIGHT,
            0xF0FFF0B8, 0xF0F0BE4E,
            0xFFB8801A, 0xFFFFE9A8,
            0xFF4A2E00, 0xFF3B2A0A, 0xFF8A5200,
            0xFF8A5A12, 0xFFC48A1E, 0xFFFFF3C4, 0xFFFFFFFF,
            0xA0101830, 0xB0243A66);

    /** Oscuridad: placa negra, texto gris, acentos rojos y violetas. */
    public static final SystemTheme DARK = new SystemTheme(Kind.DARK,
            0xF00A0309, 0xF0200812,
            0xFF8E1230, 0xFF8A3FFC,
            0xFFFF3B55, 0xFFD9D2DA, 0xFFB57BFF,
            0xFF2A0A18, 0xFF5A1230, 0xFFE8D8E0, 0xFFFFFFFF,
            0xD0050005, 0xD02A0510);

    public static final SystemTheme WARNING = new SystemTheme(Kind.WARNING,
            0xE0200C08, 0xE03A1A0C,
            0xFFFFB300, 0xFFFF6D00,
            0xFFFFD54F, 0xFFFFE9C2, 0xFFFFB74D,
            0xFF3A1A0C, 0xFF5E2C12, 0xFFFFE9C2, 0xFFFFFFFF,
            0xB0100400, 0xC0301008);

    public static SystemTheme forStyle(int style) {
        return switch (style) {
            case NotificationStyle.LIGHT, NotificationStyle.VOICE_LIGHT -> LIGHT;
            case NotificationStyle.DARK, NotificationStyle.VOICE_DARK -> DARK;
            case NotificationStyle.WARNING -> WARNING;
            default -> NEUTRAL;
        };
    }

    public static SystemTheme forFaction(Faction faction) {
        return switch (faction) {
            case LIGHT -> LIGHT;
            case DARKNESS -> DARK;
            default -> NEUTRAL;
        };
    }
}
