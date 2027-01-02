package com.heavenhell.classes;

import com.heavenhell.HeavenHellMod;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Especialización de una clase base: se elige una sola vez al llegar a {@link #LEVEL}. */
public enum Subclass {
    NONE("none", SystemClass.NONE, 0xFFFFFF),

    PYROMANCER("pyromancer", SystemClass.MAGE, 0xFF8A3C),
    CRYOMANCER("cryomancer", SystemClass.MAGE, 0x8FD8FF),
    AEROMANCER("aeromancer", SystemClass.MAGE, 0xA8F0C0),
    HYDROMANCER("hydromancer", SystemClass.MAGE, 0x5A9CFF),
    ELECTROMANCER("electromancer", SystemClass.MAGE, 0xFFF27A),

    GALE_KNIGHT("gale_knight", SystemClass.KNIGHT, 0x8AE8B8),
    STORM_KNIGHT("storm_knight", SystemClass.KNIGHT, 0xE9D04A),
    FLAME_KNIGHT("flame_knight", SystemClass.KNIGHT, 0xFF7A2A),
    AURA_KNIGHT("aura_knight", SystemClass.KNIGHT, 0xFFB45A),
    FROST_KNIGHT("frost_knight", SystemClass.KNIGHT, 0xBFEAFF);

    public static final int LEVEL = 10;

    private final String id;
    private final SystemClass parent;
    private final int color;

    Subclass(String id, SystemClass parent, int color) {
        this.id = id;
        this.parent = parent;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public SystemClass getParent() {
        return parent;
    }

    public int getColor() {
        return color;
    }

    public String getKey() {
        return "subclass." + HeavenHellMod.MODID + "." + id;
    }

    public Component getDisplayName() {
        return Component.translatable(getKey());
    }

    public Component getDescription() {
        return Component.translatable(getKey() + ".desc");
    }

    public static Subclass byId(String id) {
        for (Subclass value : values()) {
            if (value.id.equals(id)) {
                return value;
            }
        }
        return NONE;
    }

    public static List<Subclass> of(SystemClass systemClass) {
        List<Subclass> list = new ArrayList<>();
        for (Subclass value : values()) {
            if (value != NONE && value.parent == systemClass) {
                list.add(value);
            }
        }
        return list;
    }

    /** ¿Ya puede especializarse y todavía no lo hizo? */
    public static boolean pending(SystemClass systemClass, Subclass current, int level) {
        return current == NONE && level >= LEVEL && !of(systemClass).isEmpty();
    }
}
