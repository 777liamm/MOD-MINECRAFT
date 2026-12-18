package com.heavenhell.client.gui;

import com.heavenhell.client.ClientCharge;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.Skills;
import com.heavenhell.skill.VampireSkills;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Barra de carga bajo la mira mientras se mantiene una habilidad de carga, con el aspecto de las barras del juego base:
 * borde negro, fondo gris, relleno con brillo y muescas. Una marca señala hasta dónde llega la carga corta; la parte que
 * el jugador no puede pagar (por ejemplo, por falta de sangre) se ve rayada y oscura y la carga no entra en ella.
 */
public final class ChargeHud {

    private static final int W = 81;
    private static final int H = 7;

    private ChargeHud() {
    }

    /** Habilidad de carga que se está sosteniendo ahora, o null. */
    private static Skill active() {
        int slot = ClientCharge.slot();
        if (slot < 0 || Minecraft.getInstance().level == null) {
            return null;
        }
        Skill skill = Skills.get(ClientPlayerData.getEquipped(slot));
        return skill != null && skill.isCharged() ? skill : null;
    }

    /** Carga actual (0 a 1) respetando el tope que se puede pagar, o -1 si no se está cargando nada. */
    private static float currentCharge(Skill skill) {
        Minecraft mc = Minecraft.getInstance();
        float held = (mc.level.getGameTime() - ClientCharge.start()) + mc.getFrameTime();
        float c = Mth.clamp(held / Math.max(1, skill.getMaxCharge()), 0.0F, 1.0F);
        return mc.player == null ? c : Math.min(c, skill.getChargeCap(mc.player));
    }

    /** Puntos de vida que costará soltar ahora mismo la lanza de sangre (0 si no se está cargando). */
    public static float pendingBloodCost() {
        Skill skill = active();
        if (skill == null || !"blood_lance".equals(skill.getId())) {
            return 0.0F;
        }
        return VampireSkills.lanceCostHearts(currentCharge(skill)) * 2.0F;
    }

    public static void render(GuiGraphics g, int width, int height) {
        Skill skill = active();
        if (skill == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float held = (mc.level.getGameTime() - ClientCharge.start()) + mc.getFrameTime();
        float cap = mc.player == null ? 1.0F : skill.getChargeCap(mc.player);
        float c = currentCharge(skill);
        boolean full = c >= 0.999F && cap >= 0.999F;
        float beat = full ? 0.5F + 0.5F * Mth.sin(held * 0.6F) : 0.0F;

        int x = width / 2 - W / 2;
        int y = height / 2 + 22;

        g.fill(x, y, x + W, y + H, full ? lerpColor(0xFF000000, 0xFFD23A4C, beat) : 0xFF000000);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, 0xFF373737);

        int inner = W - 2;
        int fw = Math.round(inner * c);
        for (int row = 0; row < H - 2; row++) {
            int color = row == 0 ? 0xFFE0707C : row < 3 ? 0xFFB02636 : 0xFF6A0E1A;
            if (full) {
                color = lerpColor(color, 0xFFFF9AA2, beat * 0.4F);
            }
            g.fill(x + 1, y + 1 + row, x + 1 + fw, y + 2 + row, color);
        }

        // zona que no se puede pagar: oscura y rayada
        int capX = x + 1 + Math.round(inner * cap);
        if (capX < x + W - 1) {
            g.fill(capX, y + 1, x + W - 1, y + H - 1, 0xFF1C1C1C);
            for (int sx = capX; sx < x + W - 1; sx += 3) {
                g.fill(sx, y + 1, sx + 1, y + H - 1, 0x66000000);
            }
        }

        // muesca de la carga corta (un cuarto)
        int nx = x + 1 + inner / 4;
        g.fill(nx, y + 1, nx + 1, y + H - 1, 0x99FFFFFF);
    }

    private static int lerpColor(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
        int gg = (int) Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
        int bl = (int) Mth.lerp(t, a & 0xFF, b & 0xFF);
        return 0xFF000000 | (r << 16) | (gg << 8) | bl;
    }
}
