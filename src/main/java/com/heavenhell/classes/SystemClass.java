package com.heavenhell.classes;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.faction.Faction;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Clases iniciales: definen el camino del jugador dentro de su facción. Se eligen una sola vez, justo después
 * de elegir facción. El título final de cada clase lleva su nombre (por ejemplo, Rey Demonio de la Sangre).
 */
public enum SystemClass {
    NONE("none", Faction.NONE),

    SHADOW_MONARCH("shadow_monarch", Faction.DARKNESS),
    VAMPIRE("vampire", Faction.DARKNESS),
    SOUL_DEVOURER("soul_devourer", Faction.DARKNESS),
    DARK_KNIGHT("dark_knight", Faction.DARKNESS),
    DARK_MAGE("dark_mage", Faction.DARKNESS),

    EXORCIST("exorcist", Faction.LIGHT),
    DIVINE_KNIGHT("divine_knight", Faction.LIGHT),
    DIVINE_MAGE("divine_mage", Faction.LIGHT),
    SAINT("saint", Faction.LIGHT),
    VALKYRIE("valkyrie", Faction.LIGHT),

    MAGE("mage", Faction.AWAKENED),
    BARRIER_MASTER("barrier_master", Faction.AWAKENED),
    WEAPON_MASTER("weapon_master", Faction.AWAKENED),
    KNIGHT("knight", Faction.AWAKENED);

    private final String id;
    private final Faction faction;

    SystemClass(String id, Faction faction) {
        this.id = id;
        this.faction = faction;
    }

    public String getId() {
        return id;
    }

    public Faction getFaction() {
        return faction;
    }

    public String getKey(String suffix) {
        return "class." + HeavenHellMod.MODID + "." + id + (suffix.isEmpty() ? "" : "." + suffix);
    }

    public Component getDisplayName() {
        return Component.translatable(getKey(""));
    }

    public static SystemClass fromOrdinal(int ordinal) {
        SystemClass[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NONE;
    }

    public static SystemClass byId(String id) {
        if ("elemental_mage".equals(id)) {
            return MAGE;        // nombre anterior en partidas guardadas
        }
        for (SystemClass value : values()) {
            if (value.id.equals(id)) {
                return value;
            }
        }
        return NONE;
    }

    /** Las clases que ofrece una facción, en el orden en que se muestran. */
    public static List<SystemClass> forFaction(Faction faction) {
        List<SystemClass> list = new ArrayList<>();
        for (SystemClass value : values()) {
            if (value != NONE && value.faction == faction) {
                list.add(value);
            }
        }
        return list;
    }
}
