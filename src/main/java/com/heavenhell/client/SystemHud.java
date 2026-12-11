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

    public static final int ORB_R = 15;
    private static final long POPUP_MS = 1800L;
    private static final long BANNER_MS = 4200L;

    private static final List<long[]> POPUPS = new ArrayList<>(); // {amount, startMs}
    private static long bannerStart = -1L;
    private static int bannerLevel = 0;
    private static int bannerPoints = 0;

    private SystemHud() {
    }

    public static int orbCenterX(int width) {
        return width - ORB_R - 24;
    }

    public static int orbCenterY(int height) {
        return height - ORB_R - 24;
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

        renderOrb(g, font, theme, width, height, now);
        renderPopups(g, font, theme, width, height, now);
        renderBanner(g, font, theme, width, height, now);
    }

    private static void dot(GuiGraphics g, int x, int y, int size, int color) {
        g.fill(x, y, x + size, y + size, color);
    }

    /** Orbe de maná (líquido con oleaje) rodeado por un anillo que se llena con la experiencia. */
    private static void renderOrb(GuiGraphics g, Font font, SystemTheme theme, int width, int height, long now) {
        int cx = orbCenterX(width);
        int cy = orbCenterY(height);
        int r = ORB_R;
        boolean dark = theme.kind() == SystemTheme.Kind.DARK;
        boolean hasMana = ClientPlayerData.getSystemClass() != com.heavenhell.classes.SystemClass.NONE;
        float mana = hasMana ? ClientSkillState.getMana() : 0.0F;
        float max = Math.max(1.0F, ClientSkillState.getMaxMana());
        float frac = Mth.clamp(mana / max, 0.0F, 1.0F);

        int deep = dark ? 0x3A0C78 : 0x184EA8;
        int mid = dark ? 0x7C2FE0 : 0x3F90F5;
        int top = dark ? 0xC27BFF : 0xA6D4FF;

        double wave = now / 380.0D;
        for (int dx = -r; dx <= r; dx++) {
            int half = (int) Math.floor(Math.sqrt(r * r - dx * dx) + 0.3D);
            int y0 = cy - half;
            int y1 = cy + half + 1;
            g.fill(cx + dx, y0, cx + dx + 1, y1, 0xB0050510);
            if (frac <= 0.0F) {
                continue;
            }
            double surface = cy + r - 2.0D * r * frac + Math.sin(wave + dx * 0.55D) * (frac < 0.98F ? 1.2D : 0.0D);
            int liquidTop = Mth.clamp((int) Math.round(surface), y0, y1);
            if (liquidTop >= y1) {
                continue;
            }
            int midTop = Math.min(y1, liquidTop + 2);
            g.fill(cx + dx, liquidTop, cx + dx + 1, midTop, 0xFF000000 | top);
            int deepTop = Math.min(y1, liquidTop + Math.max(3, (y1 - liquidTop) / 2));
            g.fill(cx + dx, midTop, cx + dx + 1, deepTop, 0xFF000000 | mid);
            g.fill(cx + dx, deepTop, cx + dx + 1, y1, 0xFF000000 | deep);
        }

        // Burbujas que suben despacio.
        if (frac > 0.15F) {
            for (int i = 0; i < 3; i++) {
                double life = ((now / 1700.0D) + i * 0.37D) % 1.0D;
                int bx = cx + (int) Math.round(Math.sin(i * 2.4D + now / 2300.0D) * (r * 0.5D));
                int by = cy + r - 2 - (int) Math.round(life * 2.0D * r * Math.max(0.2F, frac - 0.1F));
                dot(g, bx, by, 1, UiUtil.withAlpha(0xFFFFFFFF, (float) (0.55D * (1.0D - life))));
            }
        }

        // Brillo de cristal arriba a la izquierda.
        g.fill(cx - 9, cy - 9, cx - 5, cy - 8, 0x55FFFFFF);
        g.fill(cx - 10, cy - 8, cx - 9, cy - 4, 0x55FFFFFF);

        // Borde del orbe y anillo de experiencia.
        int border = 0xFF000000 | theme.border();
        for (int i = 0; i < 96; i++) {
            double a = i * (Math.PI * 2.0D / 96.0D);
            dot(g, cx + (int) Math.round(Math.cos(a) * (r + 1.5D)), cy + (int) Math.round(Math.sin(a) * (r + 1.5D)), 1, border);
        }
        float xp = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, ClientPlayerData.xpNeeded()), 0.0F, 1.0F);
        int segments = 120;
        int ringR = r + 5;
        for (int i = 0; i < segments; i++) {
            double a = -Math.PI / 2.0D + i * (Math.PI * 2.0D / segments);
            int px = cx + (int) Math.round(Math.cos(a) * ringR);
            int py = cy + (int) Math.round(Math.sin(a) * ringR);
            if (i < Math.round(segments * xp)) {
                dot(g, px, py, 2, 0xFF000000 | theme.glow());
            } else {
                dot(g, px, py, 1, 0x40FFFFFF);
            }
        }

        // Nivel en una pequeña insignia, y aviso parpadeante si hay puntos sin gastar.
        String level = String.valueOf(ClientPlayerData.getLevel());
        int bw = font.width(level) + 8;
        int bx = cx - r - 8;
        int by = cy - r - 4;
        g.fill(bx, by, bx + bw, by + 11, 0xCC050510);
        g.fill(bx, by, bx + bw, by + 1, border);
        g.fill(bx, by + 10, bx + bw, by + 11, border);
        g.fill(bx, by, bx + 1, by + 11, border);
        g.fill(bx + bw - 1, by, bx + bw, by + 11, border);
        g.drawString(font, level, bx + 4, by + 2, 0xFFFFFFFF, false);
        if (ClientPlayerData.getPoints() > 0) {
            float blink = 0.5F + 0.5F * (float) Math.sin(now / 260.0D);
            g.drawString(font, "+" + ClientPlayerData.getPoints(), bx, by - 10, UiUtil.withAlpha(theme.glow(), 0.4F + 0.6F * blink), true);
        }

        // Cantidad de maná, pequeña, debajo del orbe.
        if (hasMana) {
            String text = (int) mana + "/" + (int) max;
            g.pose().pushPose();
            g.pose().translate(cx - font.width(text) * 0.3F, cy + r + 8, 0.0F);
            g.pose().scale(0.6F, 0.6F, 1.0F);
            g.drawString(font, text, 0, 0, 0xC0FFFFFF, false);
            g.pose().popPose();
        }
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
            int y = orbCenterY(height) - ORB_R - 20 - index * 11 - Math.round(t * 8.0F);
            Component text = Component.translatable("hud.heavenhell.xp_gain", (int) p[0]);
            g.drawString(font, text, orbCenterX(width) - font.width(text) / 2, y,
                    UiUtil.withAlpha(theme.glow(), alpha), true);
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
