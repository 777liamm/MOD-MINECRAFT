package com.heavenhell.client.gui;

import com.heavenhell.client.ClientCharge;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.Skills;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Barra de carga bajo la mira mientras se mantiene una habilidad de carga: una pequeña placa del Sistema con un pozo
 * donde sube la sangre (borde ondulante, brillo arriba, oscura abajo). Una muesca marca hasta dónde llega la carga
 * corta; al completarse, el marco late.
 */
public final class ChargeHud {

    private static final int W = 78;
    private static final int H = 12;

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
        boolean full = c >= 1.0F;
        float beat = full ? 0.5F + 0.5F * Mth.sin(held * 0.6F) : 0.0F;

        int x = width / 2 - W / 2;
        int y = height / 2 + 24;

        // placa: sombra, borde carmesí, filo interior violeta apagado, pozo oscuro
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0x66000000);
        int edge = full ? lerpColor(0xFF7A1624, 0xFFD23A4C, beat) : 0xFF7A1624;
        g.fill(x, y, x + W, y + H, edge);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, 0xFF1A0C16);
        g.fill(x + 2, y + 2, x + W - 2, y + H - 2, 0xFF3C2358);
        int ix = x + 3;
        int iy = y + 3;
        int iw = W - 6;
        int ih = H - 6;
        g.fill(ix, iy, ix + iw, iy + ih, 0xFF0E0508);

        // sangre: sube de izquierda a derecha con el borde ondulando
        int fillW = Math.round(iw * c);
        for (int row = 0; row < ih; row++) {
            int end = fillW;
            if (c > 0.0F && c < 1.0F) {
                end += Math.round(Mth.sin(held * 0.45F + row * 1.3F) * 1.4F);
            }
            end = Mth.clamp(end, 0, iw);
            if (end <= 0) {
                continue;
            }
            int color = row == 0 ? 0xFFE05A64 : row < ih - 1 ? 0xFFAA1E2E : 0xFF5C0A16;
            if (full) {
                color = lerpColor(color, 0xFFFF8A92, beat * 0.35F);
            }
            g.fill(ix, iy + row, ix + end, iy + row + 1, color);
        }

        // muesca de la carga corta (un cuarto)
        int nx = ix + iw / 4;
        g.fill(nx, y + 1, nx + 1, y + H - 1, 0x99D8B4B8);
    }

    private static int lerpColor(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
        int gg = (int) Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
        int bl = (int) Mth.lerp(t, a & 0xFF, b & 0xFF);
        return 0xFF000000 | (r << 16) | (gg << 8) | bl;
    }
}
