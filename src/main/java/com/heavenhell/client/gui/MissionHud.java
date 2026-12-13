package com.heavenhell.client.gui;

import com.heavenhell.client.ClientMissionState;
import com.heavenhell.client.ClientPlayerData;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Ventana del Sistema con la misión activa: nombre, objetivo y cuenta regresiva. Arriba a la derecha. */
public final class MissionHud {

    private static final int W = 176;
    private static final int H = 58;

    private MissionHud() {
    }

    public static void render(GuiGraphics g, int width, int height) {
        if (!ClientMissionState.active() || !ClientPlayerData.isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        SystemTheme theme = SystemTheme.forFaction(ClientPlayerData.getFaction());

        float age = ClientMissionState.age();
        float slide = Mth.clamp(age / 0.45F, 0.0F, 1.0F);
        slide = 1.0F - (1.0F - slide) * (1.0F - slide);
        int x = (int) (width - W - 8 + (1.0F - slide) * (W + 16));
        int y = 34;

        int seconds = ClientMissionState.secondsLeft();
        boolean urgent = seconds <= 30;
        float pulse = 0.5F + 0.5F * (float) Math.sin(Util.getMillis() / (urgent ? 140.0D : 600.0D));
        float glow = (age < 2.0F ? 1.0F - age / 2.0F : 0.0F) * 0.8F + (urgent ? 0.5F * pulse : 0.15F * pulse);
        UiUtil.drawPanel(g, x, y, W, H, theme, 0.92F, Mth.clamp(glow, 0.0F, 1.0F), false);

        g.drawString(font, Component.translatable("mission.heavenhell.header"), x + 8, y + 6, theme.title(), false);
        g.drawString(font, Component.translatable("mission.heavenhell." + ClientMissionState.id()), x + 8, y + 17, theme.text(), false);

        int type = ClientMissionState.type();
        Component goal = switch (com.heavenhell.mission.MissionType.byOrdinal(type)) {
            case SURVIVE -> Component.translatable("mission.heavenhell.goal.survive",
                    ClientMissionState.progress(), ClientMissionState.target());
            default -> Component.translatable("mission.heavenhell.goal." + com.heavenhell.mission.MissionType.byOrdinal(type).name().toLowerCase(java.util.Locale.ROOT),
                    ClientMissionState.progress(), ClientMissionState.target());
        };
        g.drawString(font, goal, x + 8, y + 28, theme.accent(), false);

        // Cuenta regresiva: barra que se vacía y el tiempo en texto.
        int barX = x + 8;
        int barY = y + 42;
        int barW = W - 16 - 34;
        float frac = ClientMissionState.timeFraction();
        int barColor = urgent ? 0xFFD8323F : theme.accent();
        g.fill(barX, barY, barX + barW, barY + 5, UiUtil.withAlpha(0xFF000000, 0.55F));
        g.fill(barX, barY, barX + Math.max(1, (int) (barW * frac)), barY + 5, barColor);
        UiUtil.outline(g, barX - 1, barY - 1, barW + 2, 7, UiUtil.withAlpha(theme.border(), 0.8F));
        String time = String.format("%d:%02d", seconds / 60, seconds % 60);
        g.drawString(font, time, x + W - 8 - font.width(time), barY - 1, urgent ? 0xFFFF6B6B : theme.text(), false);
    }
}
