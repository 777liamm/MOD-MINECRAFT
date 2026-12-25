package com.heavenhell.faction;

import com.heavenhell.HeavenHellMod;
import net.minecraft.network.chat.Component;

public enum Faction {
    NONE("none"),
    LIGHT("light"),
    DARKNESS("darkness"),
    /** Despertados sin juramento: maná universal, ni luz ni oscuridad. */
    AWAKENED("awakened");

    private final String id;

    Faction(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    /** Estilo de los avisos del Sistema para este camino. */
    public int noticeStyle() {
        return switch (this) {
            case LIGHT -> com.heavenhell.network.NotificationStyle.LIGHT;
            case DARKNESS -> com.heavenhell.network.NotificationStyle.DARK;
            default -> com.heavenhell.network.NotificationStyle.SYSTEM;
        };
    }

    public String getTranslationKey() {
        return "faction." + HeavenHellMod.MODID + "." + id;
    }

    public Component getDisplayName() {
        return Component.translatable(getTranslationKey());
    }

    /** Devuelve la facción por índice, o NONE si el índice no es válido. */
    public static Faction fromOrdinal(int ordinal) {
        Faction[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NONE;
    }
}
