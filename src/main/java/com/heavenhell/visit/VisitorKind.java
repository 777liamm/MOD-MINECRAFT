package com.heavenhell.visit;

import com.heavenhell.faction.Faction;

import java.util.Locale;

/** Gente del Otro Mundo: los Visitantes que andan sueltos y los habitantes de cada asentamiento. */
public enum VisitorKind {
    VESPERA("vampire", Faction.DARKNESS, Role.GUEST),
    MALAKAR("malakar", Faction.DARKNESS, Role.GUEST),
    AURELIO("aurelio", Faction.LIGHT, Role.GUEST),
    ILSE("ilse", Faction.LIGHT, Role.GUEST),
    LIGHT_SMITH("brunilda", Faction.LIGHT, Role.SMITH),
    LIGHT_MERCHANT("teodoro", Faction.LIGHT, Role.MERCHANT),
    LIGHT_CAPTAIN("oriel", Faction.LIGHT, Role.CAPTAIN),
    DARK_SMITH("grom", Faction.DARKNESS, Role.SMITH),
    DARK_MERCHANT("nyssa", Faction.DARKNESS, Role.MERCHANT),
    DARK_CAPTAIN("vorak", Faction.DARKNESS, Role.CAPTAIN);

    /** A qué se dedica. */
    public enum Role { GUEST, SMITH, MERCHANT, CAPTAIN }

    private final String key;
    private final Faction faction;
    private final Role role;

    VisitorKind(String key, Faction faction, Role role) {
        this.key = key;
        this.faction = faction;
        this.role = role;
    }

    public Role role() {
        return role;
    }

    /** Vive en un asentamiento (no llega solo al abrirse la grieta). */
    public boolean isResident() {
        return role != Role.GUEST;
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
