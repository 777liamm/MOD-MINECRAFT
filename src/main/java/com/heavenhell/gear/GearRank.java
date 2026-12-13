package com.heavenhell.gear;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Rarity;

/**
 * Rangos del equipo, de F a S. Más adelante se agregarán SS y SSS: basta con sumar valores al final del enum.
 * El rango se guarda en el NBT del objeto ({@code HHRank}); sin NBT, el objeto es de rango F.
 */
public enum GearRank {
    F("F", 1, 3.0D, 3, ChatFormatting.GRAY, Rarity.COMMON),
    E("E", 10, 4.0D, 6, ChatFormatting.WHITE, Rarity.COMMON),
    D("D", 20, 5.0D, 10, ChatFormatting.GREEN, Rarity.UNCOMMON),
    C("C", 35, 6.5D, 15, ChatFormatting.AQUA, Rarity.UNCOMMON),
    B("B", 50, 8.0D, 22, ChatFormatting.BLUE, Rarity.RARE),
    A("A", 70, 10.0D, 32, ChatFormatting.LIGHT_PURPLE, Rarity.EPIC),
    S("S", 90, 13.0D, 45, ChatFormatting.GOLD, Rarity.EPIC);

    public static final String TAG = "HHRank";

    private final String letter;
    private final int requiredLevel;
    private final double damage;
    private final int bonusPoints;
    private final ChatFormatting color;
    private final Rarity rarity;

    GearRank(String letter, int requiredLevel, double damage, int bonusPoints, ChatFormatting color, Rarity rarity) {
        this.letter = letter;
        this.requiredLevel = requiredLevel;
        this.damage = damage;
        this.bonusPoints = bonusPoints;
        this.color = color;
        this.rarity = rarity;
    }

    public String letter() {
        return letter;
    }

    /** Nivel mínimo del jugador para recibir los bonos del Sistema de este objeto. */
    public int requiredLevel() {
        return requiredLevel;
    }

    /** Daño base de un arma de este rango (antes del multiplicador de su familia). */
    public double damage() {
        return damage;
    }

    /** Puntos de atributo que reparte el objeto entre los cinco atributos. */
    public int bonusPoints() {
        return bonusPoints;
    }

    public ChatFormatting color() {
        return color;
    }

    public Rarity rarity() {
        return rarity;
    }

    public static GearRank byOrdinal(int ordinal) {
        GearRank[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : F;
    }
}
