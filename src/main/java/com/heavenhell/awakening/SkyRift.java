package com.heavenhell.awakening;

import net.minecraft.world.phys.Vec3;

/** Datos compartidos (servidor y cliente) de la grieta que se abre en el cielo durante el despertar. */
public final class SkyRift {

    /** Dirección fija de la grieta en el cielo. El cliente la dibuja ahí y el servidor emite los sonidos desde ahí. */
    public static final Vec3 DIRECTION = new Vec3(0.35D, 0.80D, -0.50D).normalize();

    private SkyRift() {
    }
}
