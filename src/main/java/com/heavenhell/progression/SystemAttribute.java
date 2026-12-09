package com.heavenhell.progression;

import com.heavenhell.HeavenHellMod;

/** Los cinco atributos del Sistema. Se mejoran gastando los puntos que da cada nivel. */
public enum SystemAttribute {
    STRENGTH("strength"),
    AGILITY("agility"),
    VITALITY("vitality"),
    SPIRIT("spirit"),
    WILL("will");

    private final String id;

    SystemAttribute(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getNameKey() {
        return "attribute." + HeavenHellMod.MODID + "." + id;
    }

    public String getEffectKey() {
        return "attribute." + HeavenHellMod.MODID + "." + id + ".effect";
    }

    public static SystemAttribute fromOrdinal(int ordinal) {
        SystemAttribute[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }
}
