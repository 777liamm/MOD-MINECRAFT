package com.heavenhell.client;

import com.heavenhell.client.gui.SystemTheme;
import com.heavenhell.client.gui.UiUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** HUD permanente del Sistema: nivel, barra de XP, aviso de puntos, "+N XP" y banner de subida de nivel. */
public final class SystemHud {

    private static final long POPUP_MS = 1800L;
    private static final long BANNER_MS = 4200L;

    private static final List<long[]> POPUPS = new ArrayList<>(); // {amount, startMs}
    private static long bannerStart = -1L;
    private static int bannerLevel = 0;
    private static int bannerPoints = 0;

    private SystemHud() {
    }

    public static void pushXp(int amount) {
        if (amount > 0) {
            POPUPS.add(new long[]{amount, Util.getMillis()});
        }
    }

    public static void levelUp(int level, int points) {
        bannerStart = Util.getMillis();
        bannerLevel = level;
        bannerPoints = points;
    }

    public static void clear() {
        POPUPS.clear();
        bannerStart = -1L;
    }

    public static void render(GuiGraphics g, int width, int height) {
        if (!ClientPlayerData.isActive() || ClientAwakeningState.isCinematic()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        SystemTheme theme = SystemTheme.forFaction(ClientPlayerData.getFaction());
        long now = Util.getMillis();

        renderBar(g, font, theme, width, now);
        renderPopups(g, font, theme, width, height, now);
        renderBanner(g, font, theme, width, height, now);
    }

    private static void renderBar(GuiGraphics g, Font font, SystemTheme theme, int width, long now) {
        int barW = 112;
        int x = 8;
        int y = 8;
        int level = ClientPlayerData.getLevel();
        float frac = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, ClientPlayerData.xpNeeded()), 0.0F, 1.0F);

        g.fill(x - 3, y - 3, x + barW + 3, y + 25, 0x99000000);
        UiUtil.outline(g, x - 3, y - 3, barW + 6, 28, UiUtil.withAlpha(theme.border(), 0.8F));
        g.drawString(font, Component.translatable("hud.heavenhell.level", level), x, y, theme.glow(), false);

        if (ClientPlayerData.getPoints() > 0) {
            float blink = 0.65F + 0.35F * (float) Math.sin(now / 280.0D);
            Component hint = Component.translatable("hud.heavenhell.points", ClientPlayerData.getPoints());
            g.drawString(font, hint, x + barW - font.width(hint), y, UiUtil.withAlpha(theme.glow(), blink), false);
        }

        int by = y + 13;
        g.fill(x, by, x + barW, by + 5, 0xFF111111);
        g.fill(x, by, x + Math.round(barW * frac), by + 5, theme.border());
        UiUtil.outline(g, x, by, barW, 5, UiUtil.withAlpha(theme.border(), 0.9F));
    }

    private static void renderPopups(GuiGraphics g, Font font, SystemTheme theme, int width, int height, long now) {
        Iterator<long[]> it = POPUPS.iterator();
        int index = 0;
        while (it.hasNext()) {
            long[] p = it.next();
            float t = (now - p[1]) / (float) POPUP_MS;
            if (t >= 1.0F) {
                it.remove();
                continue;
            }
            float alpha = t < 0.15F ? t / 0.15F : 1.0F - Mth.clamp((t - 0.55F) / 0.45F, 0.0F, 1.0F);
            int y = 40 + index * 11 - Math.round(t * 8.0F);
            g.drawString(font, Component.translatable("hud.heavenhell.xp_gain", (int) p[0]), 11, y,
                    UiUtil.withAlpha(theme.glow(), alpha), false);
            index++;
        }
    }

    private static void renderBanner(GuiGraphics g, Font font, SystemTheme theme, int width, int height, long now) {
        if (bannerStart < 0L) {
            return;
        }
        float t = (now - bannerStart) / (float) BANNER_MS;
        if (t >= 1.0F) {
            bannerStart = -1L;
            return;
        }
        float alpha = Mth.clamp(Math.min(t / 0.10F, (1.0F - t) / 0.25F), 0.0F, 1.0F);
        int cx = width / 2;
        int cy = height / 4;
        int half = Math.round(Mth.lerp(Mth.clamp(t / 0.20F, 0.0F, 1.0F), 20.0F, 118.0F));

        g.fill(cx - half, cy - 14, cx + half, cy + 30, UiUtil.withAlpha(0xFF000000, alpha * 0.55F));
        UiUtil.drawDivider(g, cx, cy - 14, half, UiUtil.withAlpha(theme.border(), alpha));
        UiUtil.drawDivider(g, cx, cy + 30, half, UiUtil.withAlpha(theme.border(), alpha));

        g.pose().pushPose();
        g.pose().translate(cx, cy - 8, 0);
        g.pose().scale(2.0F, 2.0F, 1.0F);
        Component title = Component.translatable("hud.heavenhell.levelup.title", bannerLevel);
        g.drawString(font, title, -font.width(title) / 2, 0, UiUtil.withAlpha(theme.glow(), alpha), false);
        g.pose().popPose();

        Component sub = Component.translatable("hud.heavenhell.levelup.subtitle", bannerPoints);
        g.drawCenteredString(font, sub, cx, cy + 16, UiUtil.withAlpha(theme.glow(), alpha));
    }
}
