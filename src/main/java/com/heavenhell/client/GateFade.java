package com.heavenhell.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** El paso por una puerta: hilos de luz que corren hacia el centro, la pantalla se cierra y se vuelve a abrir. */
public final class GateFade {

    private static final float IN_MS = 600.0F;
    private static final float HOLD_MS = 700.0F;
    private static final float OUT_MS = 900.0F;

    private static long start = -1L;
    private static boolean darkness;

    private GateFade() {
    }

    public static void start(boolean dark) {
        darkness = dark;
        start = Util.getMillis();
    }

    public static void render(GuiGraphics g, int width, int height) {
        if (start < 0L) {
            return;
        }
        float t = Util.getMillis() - start;
        if (t > IN_MS + HOLD_MS + OUT_MS) {
            start = -1L;
            return;
        }
        float cover = t < IN_MS ? t / IN_MS : t < IN_MS + HOLD_MS ? 1.0F : 1.0F - (t - IN_MS - HOLD_MS) / OUT_MS;
        cover = Mth.clamp(cover * cover * (3.0F - 2.0F * cover), 0.0F, 1.0F);
        int base = darkness ? 0x0B0313 : 0xFFF4D8;
        int line = darkness ? 0xB45CFF : 0xFFC94D;
        g.fill(0, 0, width, height, argb(base, cover));

        // los hilos nacen en los bordes y se los chupa el centro
        float reach = (float) Math.hypot(width, height) / 2.0F;
        for (int i = 0; i < 46; i++) {
            float phase = (t / 420.0F + i * 0.6180339F) % 1.0F;
            float from = reach * (1.0F - phase);
            float length = 8.0F + 46.0F * phase;
            g.pose().pushPose();
            g.pose().translate(width / 2.0F, height / 2.0F, 0.0F);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(i * 137.5F + t * 0.02F));
            g.fill((int) from, 0, (int) (from + length), 1 + i % 2, argb(line, cover * phase));
            g.pose().popPose();
        }
    }

    private static int argb(int rgb, float alpha) {
        return (Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24) | rgb;
    }
}
