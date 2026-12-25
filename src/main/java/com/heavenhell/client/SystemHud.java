package com.heavenhell.client;

import com.heavenhell.client.gui.ChargeHud;
import com.heavenhell.client.gui.HudArt;
import com.heavenhell.client.gui.SystemTheme;
import com.heavenhell.client.gui.UiUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** HUD permanente del Sistema: nivel, barra de XP, aviso de puntos, "+N XP" y banner de subida de nivel. */
public final class SystemHud {

    public static final int BAR_W = 85;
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
        return height - 63;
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

        renderForm(g, font, theme, height);
        renderBars(g, font, theme, width, height, now);
        renderPopups(g, font, theme, width, height, now);
        renderBanner(g, font, theme, width, height, now);
    }

    /** Arriba de las habilidades: cuánto queda de la transformación, o cuánto falta para repetirla. */
    private static void renderForm(GuiGraphics g, Font font, SystemTheme theme, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        long time = mc.level.getGameTime();
        ClientForms.State state = ClientForms.get(mc.player.getId());
        Component text = null;
        if (state != null && state.endedAt < 0L) {
            text = Component.translatable("form.heavenhell.hud", Component.translatable("form.heavenhell." + state.form.id()),
                    (Math.max(0L, state.endsAt - time) + 19) / 20);
        } else if (ClientForms.cooldownUntil() > time) {
            text = Component.translatable("form.heavenhell.hud_cooldown", (ClientForms.cooldownUntil() - time + 19) / 20);
        }
        if (text == null) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(6.0F, height - 54.0F, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, 0, 0, state != null && state.endedAt < 0L ? 0xFF000000 | theme.glow() : 0xFF9A96A8, true);
        g.pose().popPose();
    }

    private static void dot(GuiGraphics g, int x, int y, int size, int color) {
        g.fill(x, y, x + size, y + size, color);
    }

    /**
     * Barras del Sistema sobre la fila del hambre: maná con marco biselado y adorno de la facción, una tira fina de
     * experiencia debajo y la insignia de nivel a la izquierda. Los vampiros ven además su sangre, que es lo que
     * gastan al conjurar.
     */
    private static void renderBars(GuiGraphics g, Font font, SystemTheme theme, int width, int height, long now) {
        int x = barX(width);
        int y = manaBarY(height);
        ResourceLocation sheet = HudArt.sheet(ClientPlayerData.getFaction());
        boolean dark = ClientPlayerData.getFaction() == com.heavenhell.faction.Faction.DARKNESS;
        boolean awakened = ClientPlayerData.getFaction() == com.heavenhell.faction.Faction.AWAKENED;
        boolean hasMana = ClientPlayerData.getSystemClass() != com.heavenhell.classes.SystemClass.NONE;
        float mana = hasMana ? ClientSkillState.getMana() : 0.0F;
        float max = Math.max(1.0F, ClientSkillState.getMaxMana());
        float frac = Mth.clamp(mana / max, 0.0F, 1.0F);

        if (hasMana) {
            HudArt.bar(g, sheet, x, y, frac, HudArt.FILL_MANA);
            barText(g, font, (int) mana + "/" + (int) max, x, y);
        }

        // sangre (solo vampiros): la vida es la sangre; se ve cuánta hay y cuánto va a gastar la carga en curso
        if (ClientPlayerData.getSystemClass() == com.heavenhell.classes.SystemClass.VAMPIRE && Minecraft.getInstance().player != null) {
            var player = Minecraft.getInstance().player;
            float hp = player.getHealth();
            float maxHp = Math.max(1.0F, player.getMaxHealth());
            int by = y - 15;
            HudArt.bar(g, sheet, x, by, Mth.clamp(hp / maxHp, 0.0F, 1.0F), HudArt.FILL_BLOOD);
            float cost = ChargeHud.pendingBloodCost(); // en puntos de vida
            if (cost > 0.0F) {
                float lo = Mth.clamp((hp - cost) / maxHp, 0.0F, 1.0F);
                float hi = Mth.clamp(hp / maxHp, 0.0F, 1.0F);
                int x0 = x + HudArt.INNER_X + Math.round(HudArt.FILL_W * lo);
                int x1 = x + HudArt.INNER_X + Math.round(HudArt.FILL_W * hi);
                float blink = 0.5F + 0.5F * (float) Math.sin(now / 120.0D);
                int top = by + HudArt.INNER_Y;
                g.fill(x0, top, x1, top + HudArt.FILL_H, UiUtil.withAlpha(0xFF12040A, 0.6F + 0.3F * blink));
                g.fill(x0, top, x0 + 1, top + HudArt.FILL_H, UiUtil.withAlpha(0xFFFFB0BA, 0.5F + 0.4F * blink));
            }
            barText(g, font, String.format(java.util.Locale.ROOT, "%.1f/%d", hp / 2.0F, Math.round(maxHp / 2.0F)), x, by);
        }

        // experiencia del Sistema
        float xp = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, ClientPlayerData.xpNeeded()), 0.0F, 1.0F);
        int xy = y + 16;
        HudArt.xpBar(g, sheet, x, xy, xp);

        // insignia de nivel, a la izquierda de las barras; late cuando hay puntos sin gastar
        int points = ClientPlayerData.getPoints();
        boolean pulse = points > 0 && Math.sin(now / 330.0D) > 0.0D;
        int bx = x - HudArt.BADGE - 2;
        int byb = y + 5;
        HudArt.badge(g, sheet, bx, byb, pulse);
        String level = String.valueOf(ClientPlayerData.getLevel());
        float ls = level.length() > 2 ? 0.55F : 0.7F;
        g.pose().pushPose();
        g.pose().translate(bx + HudArt.BADGE / 2.0F - font.width(level) * ls / 2.0F + 0.2F, byb + HudArt.BADGE / 2.0F - 4.0F * ls, 0.0F);
        g.pose().scale(ls, ls, 1.0F);
        g.drawString(font, level, 0, 0, dark ? 0xFFF3D6DE : awakened ? 0xFFD6FFF6 : 0xFFFFF3C4, true);
        g.pose().popPose();
        if (points > 0) {
            float blink = 0.5F + 0.5F * (float) Math.sin(now / 260.0D);
            String pts = "+" + points;
            g.pose().pushPose();
            g.pose().translate(x + HudArt.FRAME_W + 3, xy - 0.5F, 0.0F);
            g.pose().scale(0.75F, 0.75F, 1.0F);
            g.drawString(font, pts, 0, 0, UiUtil.withAlpha(dark ? 0xFFFF8A9A : awakened ? 0xFF8AF0DC : 0xFFFFE08A, 0.55F + 0.45F * blink), true);
            g.pose().popPose();
        }
    }

    /** Texto chico centrado en la cuenca de una barra. */
    private static void barText(GuiGraphics g, Font font, String text, int x, int y) {
        float s = 0.6F;
        g.pose().pushPose();
        g.pose().translate(x + HudArt.FRAME_W / 2.0F - font.width(text) * s / 2.0F, y + HudArt.INNER_Y + 0.1F, 0.0F);
        g.pose().scale(s, s, 1.0F);
        g.drawString(font, text, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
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
            int y = manaBarY(height) - 32 - index * 11 - Math.round(t * 8.0F);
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
