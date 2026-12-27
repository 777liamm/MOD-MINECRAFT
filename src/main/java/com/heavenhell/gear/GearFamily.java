package com.heavenhell.gear;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.progression.SystemAttribute;

import java.util.EnumSet;
import java.util.Set;

/**
 * Familias de equipo. Cada una está pensada para una o más clases: quien no es de esa clase puede usar el objeto
 * como un arma común, pero no recibe los bonos del Sistema. Los pesos reparten los puntos del rango entre
 * Fuerza, Agilidad, Vitalidad, Espíritu y Voluntad (en ese orden).
 */
public enum GearFamily {
    DARK_SWORD("dark_sword", Slot.HAND, 1.00D, 1.6D, w(0.50, 0.30, 0.10, 0.00, 0.10), SystemClass.DARK_KNIGHT),
    DIVINE_SWORD("divine_sword", Slot.HAND, 1.00D, 1.6D, w(0.40, 0.20, 0.20, 0.00, 0.20), SystemClass.DIVINE_KNIGHT),
    BATTLE_AXE("battle_axe", Slot.HAND, 1.25D, 1.0D, w(0.45, 0.25, 0.20, 0.00, 0.10), SystemClass.VALKYRIE),
    BLOOD_LANCE("blood_lance", Slot.HAND, 1.10D, 1.4D, w(0.30, 0.30, 0.10, 0.30, 0.00), SystemClass.VAMPIRE),
    SCYTHE("scythe", Slot.HAND, 1.20D, 1.2D, w(0.40, 0.10, 0.10, 0.30, 0.10), SystemClass.SOUL_DEVOURER),
    TALISMAN("talisman", Slot.HAND, 0.30D, 1.6D, w(0.00, 0.20, 0.00, 0.50, 0.30), SystemClass.EXORCIST),
    DARK_STAFF("dark_staff", Slot.HAND, 0.60D, 1.6D, w(0.00, 0.10, 0.10, 0.70, 0.10), SystemClass.DARK_MAGE),
    DIVINE_STAFF("divine_staff", Slot.HAND, 0.60D, 1.6D, w(0.00, 0.10, 0.10, 0.60, 0.20), SystemClass.DIVINE_MAGE),
    SAINT_STAFF("saint_staff", Slot.HAND, 0.60D, 1.6D, w(0.00, 0.00, 0.30, 0.40, 0.30), SystemClass.SAINT),
    SHADOW_DAGGER("shadow_dagger", Slot.HAND, 0.70D, 2.2D, w(0.25, 0.50, 0.00, 0.15, 0.10), SystemClass.SHADOW_MONARCH),
    SHADOW_CLOAK("shadow_cloak", Slot.CURIO_BACK, 0.0D, 0.0D, w(0.00, 0.30, 0.20, 0.30, 0.20), SystemClass.SHADOW_MONARCH),
    SYSTEM_RING("system_ring", Slot.CURIO_RING, 0.0D, 0.0D, w(0.20, 0.20, 0.20, 0.20, 0.20)),
    SYSTEM_AMULET("system_amulet", Slot.CURIO_NECKLACE, 0.0D, 0.0D, w(0.00, 0.00, 0.30, 0.40, 0.30));

    public enum Slot { HAND, CURIO_BACK, CURIO_RING, CURIO_NECKLACE }

    private final String id;
    private final Slot slot;
    private final double damageFactor;
    private final double attackSpeed;
    private final double[] weights;
    private final Set<SystemClass> classes;

    GearFamily(String id, Slot slot, double damageFactor, double attackSpeed, double[] weights, SystemClass... classes) {
        this.id = id;
        this.slot = slot;
        this.damageFactor = damageFactor;
        this.attackSpeed = attackSpeed;
        this.weights = weights;
        this.classes = classes.length == 0 ? EnumSet.noneOf(SystemClass.class) : EnumSet.copyOf(java.util.List.of(classes));
    }

    private static double[] w(double... values) {
        return values;
    }

    public String id() {
        return id;
    }

    public Slot slot() {
        return slot;
    }

    public boolean isHeld() {
        return slot == Slot.HAND;
    }

    public boolean isWeapon() {
        return damageFactor > 0.0D;
    }

    public double damageFactor() {
        return damageFactor;
    }

    public double damage(GearRank rank) {
        return rank.damage() * damageFactor;
    }

    public double attackSpeed() {
        return attackSpeed;
    }

    /** Sin clases asignadas, el objeto sirve para cualquiera (anillos y amuletos). */
    public boolean fitsClass(SystemClass systemClass) {
        return classes.isEmpty() || classes.contains(systemClass);
    }

    public Set<SystemClass> classes() {
        return classes;
    }

    public double weight(SystemAttribute attribute) {
        return weights[attribute.ordinal()];
    }

    public int bonus(GearRank rank, SystemAttribute attribute) {
        return (int) Math.round(rank.bonusPoints() * weights[attribute.ordinal()]);
    }
}
