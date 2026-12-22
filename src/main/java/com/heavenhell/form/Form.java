package com.heavenhell.form;

import com.heavenhell.faction.Faction;

/** Las dos transformaciones; cada facción tiene la suya. */
public enum Form {
    /** Más daño y velocidad. */
    DEMON("demon", Faction.DARKNESS, 1.40F, 0.85F, 0.22D),
    /** Más resistencia y regeneración. */
    SERAPH("seraph", Faction.LIGHT, 1.25F, 0.70F, 0.12D);

    private final String id;
    private final Faction faction;
    private final float dealt;
    private final float taken;
    private final double speed;

    Form(String id, Faction faction, float dealt, float taken, double speed) {
        this.id = id;
        this.faction = faction;
        this.dealt = dealt;
        this.taken = taken;
        this.speed = speed;
    }

    public String id() {
        return id;
    }

    public float dealt() {
        return dealt;
    }

    public float taken() {
        return taken;
    }

    public double speed() {
        return speed;
    }

    public static Form of(Faction faction) {
        for (Form form : values()) {
            if (form.faction == faction) {
                return form;
            }
        }
        return null;
    }

    public static Form byOrdinal(int i) {
        return i >= 0 && i < values().length ? values()[i] : null;
    }
}
