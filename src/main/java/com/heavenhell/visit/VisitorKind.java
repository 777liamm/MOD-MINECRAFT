package com.heavenhell.visit;

import com.heavenhell.faction.Faction;

import java.util.Locale;

/** Quién cruzó la grieta. La Oscuridad llega de noche y la Luz de día. */
public enum VisitorKind {
    VESPERA("vampire", Faction.DARKNESS),
    MALAKAR("malakar", Faction.DARKNESS),
    AURELIO("aurelio", Faction.LIGHT),
    ILSE("ilse", Faction.LIGHT);

    private final String key;
    private final Faction faction;

    VisitorKind(String key, Faction faction) {
        this.key = key;
        this.faction = faction;
    }

    /** Nombre usado en las claves de traducción. */
    public String key() {
        return key;
    }

    /** Nombre del archivo de textura y del literal del comando. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Faction faction() {
        return faction;
    }

    public String langKey(String suffix) {
        return "visitor.heavenhell." + key + "." + suffix;
    }

    public static VisitorKind byOrdinal(int i) {
        VisitorKind[] all = values();
        return all[i >= 0 && i < all.length ? i : 0];
    }
}
