package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;

/**
 * Escuela de magia: da la identidad de color a las interfaces y a los efectos de una clase,
 * como en los mods de magia (cada escuela tiene su propia paleta apagada, no un neón genérico).
 */
public enum SpellSchool {
    /** Sangre: carmesí profundo, casi negro, con brillos rosados como sangre fresca. */
    BLOOD(0x9E1B2A, 0x2A0608, 0xE0505C),
    /** Sombra: acero oscuro y gris frío, sin saturación. */
    SHADOW(0x6E6A80, 0x0E0C14, 0xB4AECB),
    /** Sagrada: oro viejo y marfil. */
    HOLY(0xC9A24B, 0x2A2412, 0xF3E2A6),
    /** Maná puro de los despertados: plata y turquesa. */
    ARCANE(0x3C9CA0, 0x081C20, 0xC4FFF4);

    public final int rim;
    public final int dark;
    public final int light;

    SpellSchool(int rim, int dark, int light) {
        this.rim = rim;
        this.dark = dark;
        this.light = light;
    }

    public static SpellSchool of(SystemClass systemClass) {
        switch (systemClass) {
            case VAMPIRE:
                return BLOOD;
            case DIVINE_KNIGHT:
            case DIVINE_MAGE:
            case EXORCIST:
            case SAINT:
            case VALKYRIE:
                return HOLY;
            case MAGE:
            case KNIGHT:
            case BARRIER_MASTER:
            case WEAPON_MASTER:
                return ARCANE;
            default:
                return SHADOW;
        }
    }
}
