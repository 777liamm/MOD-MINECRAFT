package com.heavenhell.client;

import com.heavenhell.network.packet.S2CMissionPacket;
import net.minecraft.Util;

/** Misión activa tal como la conoce el cliente. El tiempo corre solo entre avisos del servidor. */
public final class ClientMissionState {

    private static String id = "";
    private static int type;
    private static int progress;
    private static int target;
    private static int totalTicks;
    private static long endMillis;
    private static long startedMillis;

    private ClientMissionState() {
    }

    public static void set(S2CMissionPacket msg) {
        boolean isNew = !msg.id.equals(id) && !msg.id.isEmpty();
        id = msg.id;
        type = msg.type;
        progress = msg.progress;
        target = msg.target;
        totalTicks = msg.totalTicks;
        endMillis = Util.getMillis() + msg.ticksLeft * 50L;
        if (isNew) {
            startedMillis = Util.getMillis();
        }
    }

    public static void clear() {
        id = "";
    }

    public static boolean active() {
        return !id.isEmpty();
    }

    public static String id() {
        return id;
    }

    public static int type() {
        return type;
    }

    public static int progress() {
        return progress;
    }

    public static int target() {
        return target;
    }

    public static int secondsLeft() {
        return (int) Math.max(0L, (endMillis - Util.getMillis() + 999L) / 1000L);
    }

    public static float timeFraction() {
        if (totalTicks <= 0) {
            return 0.0F;
        }
        float left = Math.max(0L, endMillis - Util.getMillis()) / 50.0F;
        return Math.min(1.0F, left / totalTicks);
    }

    /** Segundos desde que apareció la ventana (para el destello de entrada). */
    public static float age() {
        return (Util.getMillis() - startedMillis) / 1000.0F;
    }
}
