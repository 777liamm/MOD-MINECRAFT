package com.heavenhell.client;

import com.heavenhell.network.packet.S2CSkillStatePacket;
import com.heavenhell.skill.SkillManager;

/** Maná, enfriamientos y cargas del pasivo, tal como los informa el servidor (solo para dibujar). */
public final class ClientSkillState {

    private static float mana;
    private static float maxMana = 100.0F;
    private static int stacks;
    private static final int[] COOLDOWNS = new int[SkillManager.SLOTS];

    private ClientSkillState() {
    }

    public static void apply(S2CSkillStatePacket msg) {
        mana = msg.mana;
        maxMana = Math.max(1.0F, msg.maxMana);
        stacks = msg.stacks;
        System.arraycopy(msg.cooldowns, 0, COOLDOWNS, 0, Math.min(COOLDOWNS.length, msg.cooldowns.length));
    }

    /** Los enfriamientos bajan solos entre paquetes. */
    public static void clientTick() {
        for (int i = 0; i < COOLDOWNS.length; i++) {
            if (COOLDOWNS[i] > 0) {
                COOLDOWNS[i]--;
            }
        }
    }

    public static void reset() {
        mana = 0.0F;
        maxMana = 100.0F;
        stacks = 0;
        java.util.Arrays.fill(COOLDOWNS, 0);
    }

    public static float getMana() {
        return mana;
    }

    public static float getMaxMana() {
        return maxMana;
    }

    public static int getStacks() {
        return stacks;
    }

    public static int getCooldown(int slot) {
        return slot >= 0 && slot < COOLDOWNS.length ? COOLDOWNS[slot] : 0;
    }
}
