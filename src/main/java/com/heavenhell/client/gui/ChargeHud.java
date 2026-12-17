package com.heavenhell.client.gui;

import com.heavenhell.client.ClientCharge;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.Skills;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Anillo de carga alrededor de la mira mientras se mantiene una habilidad de carga: se llena de rojo oscuro a rojo vivo,
 * una marca señala hasta dónde llega la carga corta, y al completarse late.
 */
public final class ChargeHud {

    private static final int SEGMENTS = 72;
    private static final int RADIUS = 18;

    private ChargeHud() {
    }

    public static void render(GuiGraphics g, int width, int height) {
        int slot = ClientCharge.slot();
        if (slot < 0) {
            return;
        }
        Skill skill = Skills.get(ClientPlayerData.getEquipped(slot));
        Minecraft mc = Minecraft.getInstance();
        if (skill == null || !skill.isCharged() || mc.level == null) {
            return;
        }
        float held = (mc.level.getGameTime() - ClientCharge.start()) + mc.getFrameTime();
        float c = Mth.clamp(held / Math.max(1, skill.getMaxCharge()), 0.0F, 1.0F);
        int cx = width / 2;
        int cy = height / 2;
        int filled = Math.round(SEGMENTS * c);
        boolean full = c >= 1.0F;
        float pulse = full ? 0.65F + 0.35F * Mth.sin(held * 0.6F) : 1.0F;
        for (int i = 0; i < SEGMENTS; i++) {
            double a = -Math.PI / 2.0D + i * (Math.PI * 2.0D / SEGMENTS);
            int x = cx + (int) Math.round(Math.cos(a) * RADIUS);
            int y = cy + (int) Math.round(Math.sin(a) * RADIUS);
            int color;
            if (i < filled) {
                float t = i / (float) SEGMENTS;
                int r = (int) (Mth.lerp(t, 118, 255) * pulse);
                int gg = (int) (Mth.lerp(t, 14, 74) * pulse);
                int b = (int) (Mth.lerp(t, 26, 92) * pulse);
                color = 0xFF000000 | (r << 16) | (gg << 8) | b;
            } else {
                color = 0x55181012;
            }
            g.fill(x, y, x + 2, y + 2, color);
        }
        // Marca del límite de la carga corta (cuarto de vuelta).
        double qa = -Math.PI / 2.0D + 0.25D * Math.PI * 2.0D;
        int qx = cx + (int) Math.round(Math.cos(qa) * (RADIUS + 4));
        int qy = cy + (int) Math.round(Math.sin(qa) * (RADIUS + 4));
        g.fill(qx, qy, qx + 3, qy + 1, 0xAAFFFFFF);
    }
}
