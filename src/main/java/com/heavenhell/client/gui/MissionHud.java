package com.heavenhell.client.gui;

import com.heavenhell.client.ClientMissionState;
import com.heavenhell.client.ClientPlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Ventana del Sistema con la misión activa: nombre, objetivo y tiempo, chico y contra el borde derecho. */
public final class MissionHud {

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
        float scale = SysUi.hudScale();
        int accent = SysUi.accent(ClientPlayerData.getFaction());

        int seconds = ClientMissionState.secondsLeft();
        boolean urgent = seconds <= 30;
        if (urgent) {
            accent = SysUi.BAD;
        }
        var type = com.heavenhell.mission.MissionType.byOrdinal(ClientMissionState.type());
        Component goal = Component.translatable("mission.heavenhell.goal." + type.name().toLowerCase(java.util.Locale.ROOT),
                ClientMissionState.progress(), ClientMissionState.target());
        Component name = Component.translatable("mission.heavenhell." + ClientMissionState.id());
        String time = String.format("%d:%02d", seconds / 60, seconds % 60);
        int w = Mth.clamp(Math.max(font.width(name) + 8 + font.width(time), font.width(goal)) + 14, 96, 170);

        g.pose().pushPose();
        g.pose().translate(width - 12.0F * scale + (1.0F - slide) * (w + 24) * scale, height * 0.52F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        SysUi.window(g, -w, 0, w, 30, accent, 0.82F);
        SysUi.small(g, font, name, -w + 6, 5, w - 16 - font.width(time), SysUi.TEXT);
        g.drawString(font, time, -6 - font.width(time), 4, urgent ? SysUi.BAD : SysUi.SOFT, true);
        SysUi.small(g, font, goal, -w + 6, 17, w - 12, accent);
        g.fill(-w + 6, 26, -6, 27, UiUtil.withAlpha(0xFF000000, 0.6F));
        g.fill(-w + 6, 26, -w + 6 + Math.round((w - 12) * ClientMissionState.timeFraction()), 27, accent);
        g.pose().popPose();
    }
}
