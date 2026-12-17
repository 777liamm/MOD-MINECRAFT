package com.heavenhell.client;

import net.minecraft.client.Minecraft;

/** Habilidad de carga que el jugador está manteniendo apretada (solo para dibujar el anillo de carga). */
public final class ClientCharge {

    private static int slot = -1;
    private static long start;

    private ClientCharge() {
    }

    public static void begin(int s) {
        Minecraft mc = Minecraft.getInstance();
        slot = s;
        start = mc.level != null ? mc.level.getGameTime() : 0L;
    }

    public static void end() {
        slot = -1;
    }

    public static int slot() {
        return slot;
    }

    public static long start() {
        return start;
    }
}
