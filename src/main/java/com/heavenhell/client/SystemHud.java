package com.heavenhell.client;

import com.heavenhell.client.gui.ChargeHud;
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

    public static final int BAR_W = 81;
    private static final long POPUP_MS = 1800L;
    private static final long BANNER_MS = 4200L;

    private static final List<long[]> POPUPS = new ArrayList<>(); // {amount, startMs}
    private static long bannerStart = -1L;
    private static int bannerLevel = 0;
    private static int bannerPoints = 0;

    private SystemHud() {
    }

    /** Las barras van sobre la fila del hambre, alineadas con ella (mitad derecha de la hotbar). */
    public static int barX(int width) {
        return width / 2 + 10;
    }

    /** Arriba de la barra de maná (la de sangre del Vampiro va encima de este valor). */
    public static int manaBarY(int height) {
        return height - 51;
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

        renderBars(g, font, theme, width, height, now);
        renderPopups(g, font, theme, width, height, now);
        renderBanner(g, font, theme, width, height, now);
    }

    private static void dot(GuiGraphics g, int x, int y, int size, int color) {
        g.fill(x, y, x + size, y + size, color);
    }

    /**
     * Barras al estilo del juego base, sobre la fila del hambre: maná (azul lapislázuli con muescas como la barra de
     * experiencia), una fina de experiencia del Sistema debajo, y el nivel a la izquierda. Los vampiros ven además su
     * sangre, que es lo que gastan al conjurar.
     */
    private static void renderBars(GuiGraphics g, Font font, SystemTheme theme, int width, int height, long now) {
        int x = barX(width);
        int y = manaBarY(height);
        boolean hasMana = ClientPlayerData.getSystemClass() != com.heavenhell.classes.SystemClass.NONE;
        float mana = hasMana ? ClientSkillState.getMana() : 0.0F;
        float max = Math.max(1.0F, ClientSkillState.getMaxMana());
        float frac = Mth.clamp(mana / max, 0.0F, 1.0F);

        // maná
        if (hasMana) {
            vanillaBar(g, x, y, BAR_W, 7, frac, 0xFF2A3FA0, 0xFF5878E8, 0xFF8EA8FF);
            String text = (int) mana + "/" + (int) max;
            g.pose().pushPose();
            float s = 0.7F;
            g.pose().translate(x + BAR_W / 2.0F - font.width(text) * s / 2.0F, y + 0.5F, 0.0F);
            g.pose().scale(s, s, 1.0F);
            g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
            g.pose().popPose();
        }

        // sangre (solo vampiros): la vida es la sangre; se ve cuánta hay y cuánto va a gastar la carga en curso
        if (ClientPlayerData.getSystemClass() == com.heavenhell.classes.SystemClass.VAMPIRE && Minecraft.getInstance().player != null) {
            var player = Minecraft.getInstance().player;
            float hp = player.getHealth();
            float maxHp = Math.max(1.0F, player.getMaxHealth());
            int by = y - 9;
            vanillaBar(g, x, by, BAR_W, 7, Mth.clamp(hp / maxHp, 0.0F, 1.0F), 0xFF6A0E1A, 0xFFB02636, 0xFFE0707C);
            float cost = ChargeHud.pendingBloodCost(); // en puntos de vida
            if (cost > 0.0F) {
                float lo = Mth.clamp((hp - cost) / maxHp, 0.0F, 1.0F);
                float hi = Mth.clamp(hp / maxHp, 0.0F, 1.0F);
                int x0 = x + 1 + Math.round((BAR_W - 2) * lo);
                int x1 = x + 1 + Math.round((BAR_W - 2) * hi);
                float blink = 0.55F + 0.45F * (float) Math.sin(now / 120.0D);
                g.fill(x0, by + 1, x1, by + 6, UiUtil.withAlpha(0xFF1A0508, 0.55F + 0.35F * blink));
            }
            String text = String.format(java.util.Locale.ROOT, "%.1f/%d", hp / 2.0F, Math.round(maxHp / 2.0F));
            g.pose().pushPose();
            float s = 0.7F;
            g.pose().translate(x + BAR_W / 2.0F - font.width(text) * s / 2.0F, by + 0.5F, 0.0F);
            g.pose().scale(s, s, 1.0F);
            g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
            g.pose().popPose();
        }

        // experiencia del Sistema: tira fina bajo el maná
        float xp = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, ClientPlayerData.xpNeeded()), 0.0F, 1.0F);
        int xy = y + 9;
        g.fill(x, xy, x + BAR_W, xy + 3, 0xFF000000);
        g.fill(x + 1, xy + 1, x + BAR_W - 1, xy + 2, 0xFF3B3B3B);
        int xw = Math.round((BAR_W - 2) * xp);
        if (xw > 0) {
            g.fill(x + 1, xy + 1, x + 1 + xw, xy + 2, 0xFF000000 | theme.glow());
        }

        // nivel, a la izquierda de la tira de experiencia, con aviso si hay puntos sin gastar
        String level = String.valueOf(ClientPlayerData.getLevel());
        g.drawString(font, level, x - 3 - font.width(level), xy - 3, 0xFF000000 | theme.glow(), true);
        if (ClientPlayerData.getPoints() > 0) {
            float blink = 0.5F + 0.5F * (float) Math.sin(now / 260.0D);
            String pts = "+" + ClientPlayerData.getPoints();
            g.drawString(font, pts, x + BAR_W - font.width(pts), xy + 4, UiUtil.withAlpha(0xFFFFFF, 0.45F + 0.55F * blink), true);
        }
    }

    /** Barra con el aspecto de las del juego base: borde negro, fondo gris oscuro, relleno con brillo y muescas. */
    static void vanillaBar(GuiGraphics g, int x, int y, int w, int h, float frac, int dark, int mid, int light) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF373737);
        int fw = Math.round((w - 2) * Mth.clamp(frac, 0.0F, 1.0F));
        if (fw > 0) {
            int ih = h - 2;
            g.fill(x + 1, y + 1, x + 1 + fw, y + 1 + ih, dark);
            g.fill(x + 1, y + 1, x + 1 + fw, y + 1 + Math.max(1, ih * 2 / 3), mid);
            g.fill(x + 1, y + 1, x + 1 + fw, y + 2, light);
        }
        // muescas como las de la barra de experiencia
        for (int i = 1; i < 10; i++) {
            int nx = x + 1 + Math.round((w - 2) * i / 10.0F);
            g.fill(nx, y + 1, nx + 1, y + h - 1, 0x55000000);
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
            int y = manaBarY(height) - 24 - index * 11 - Math.round(t * 8.0F);
            Component text = Component.translatable("hud.heavenhell.xp_gain", (int) p[0]);
            g.drawString(font, text, barX(width) + BAR_W / 2 - font.width(text) / 2, y,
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
