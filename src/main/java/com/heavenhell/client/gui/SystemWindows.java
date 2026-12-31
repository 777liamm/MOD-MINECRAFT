package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.Subclass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.client.ModKeybinds;
import com.heavenhell.config.HHConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Las ventanas grandes del Sistema (subir de nivel, habilidad nueva, título, especialización): aparecen arriba en el
 * medio, una por vez, sin frenar el juego.
 */
public final class SystemWindows {

    private static final int W = 176;
    private static final long OPEN_MS = 220L;
    private static final long HOLD_MS = 4200L;

    private static final class Win {
        Component heading;
        Component sub = Component.empty();
        final List<String> skills = new ArrayList<>();
        boolean levelUp;
        long start = -1L;
    }

    private static final Deque<Win> QUEUE = new ArrayDeque<>();

    private SystemWindows() {
    }

    public static void clear() {
        QUEUE.clear();
    }

    /** Subida de nivel. Si ya había una esperando o recién abierta, se junta con ella. */
    public static void levelUp(int level, int points) {
        Win w = recent();
        if (w == null) {
            w = new Win();
            QUEUE.add(w);
        }
        w.levelUp = true;
        w.heading = Component.translatable("sys.heavenhell.level", level);
        w.sub = Component.translatable("sys.heavenhell.points", points);
    }

    /** Desvía acá los avisos que merecen ventana grande. Devuelve false si el aviso va a la esquina. */
    public static boolean take(String titleKey, String bodyKey, String arg) {
        String mod = "." + HeavenHellMod.MODID + ".";
        if (titleKey.equals("notification" + mod + "skill.title")) {
            Win w = recent();
            if (w == null) {
                w = new Win();
                w.heading = Component.translatable(titleKey);
                QUEUE.add(w);
            }
            w.skills.add(bodyKey.substring(bodyKey.lastIndexOf('.') + 1));
            return true;
        }
        if (titleKey.equals("title" + mod + "gained.title") || titleKey.equals("notification" + mod + "subclass.title")
                || titleKey.equals("notification" + mod + "stage.title")
                || titleKey.equals("notification" + mod + "form.title")
                || titleKey.equals("notification" + mod + "hidden.title")
                || titleKey.equals("notification" + mod + "trial.title") || titleKey.startsWith("trial" + mod) || titleKey.startsWith("hidden" + mod)) {
            Win w = new Win();
            w.heading = Component.translatable(titleKey);
            w.sub = Component.translatable(bodyKey, arg);
            QUEUE.add(w);
            return true;
        }
        return false;
    }

    /** La ventana a la que todavía se le pueden sumar cosas. */
    private static Win recent() {
        Win w = QUEUE.peekLast();
        if (w == null || (!w.levelUp && w.skills.isEmpty()) || (w.start >= 0L && Util.getMillis() - w.start > 800L)) {
            return null;
        }
        return w;
    }

    public static void render(GuiGraphics g, int width, int height) {
        Win w = QUEUE.peek();
        if (w == null || !HHConfig.CLIENT.notificationsEnabled.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) {
            return;     // espera a que se cierre lo que haya abierto
        }
        Font font = mc.font;
        long now = Util.getMillis();
        if (w.start < 0L) {
            w.start = now;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4F, 0.8F));
        }
        long age = now - w.start;
        boolean spec = w.levelUp && Subclass.pending(ClientPlayerData.getSystemClass(), ClientPlayerData.getSubclass(),
                ClientPlayerData.getLevel());
        long hold = HOLD_MS + w.skills.size() * 500L + (spec ? 1500L : 0L);
        if (age > OPEN_MS * 2 + hold) {
            QUEUE.poll();
            return;
        }
        float open = Mth.clamp(Math.min(age, OPEN_MS * 2 + hold - age) / (float) OPEN_MS, 0.0F, 1.0F);
        open = 1.0F - (1.0F - open) * (1.0F - open);

        List<FormattedCharSequence> hint = spec ? font.split(Component.translatable("sys.heavenhell.spec_hint",
                ModKeybinds.OPEN_SYSTEM.getTranslatedKeyMessage()), W - 16) : List.of();
        List<FormattedCharSequence> sub = w.sub.getString().isEmpty() ? List.of() : font.split(w.sub, W - 16);
        int h = 20 + (w.levelUp ? 24 : 16) + sub.size() * 10 + w.skills.size() * 20 + hint.size() * 10 + 6;
        // Primero se tiende un hilo de luz a lo ancho y después se despliega hacia abajo.
        int wide = Math.max(8, Math.round(W * Mth.clamp(open * 2.0F, 0.0F, 1.0F)));
        int shown = Math.max(2, Math.round(h * Mth.clamp(open * 2.0F - 1.0F, 0.0F, 1.0F)));
        int x = -W / 2;
        int y = (h - shown) / 2;
        int accent = SysUi.accent(ClientPlayerData.getFaction());

        float scale = SysUi.hudScale();
        g.pose().pushPose();
        g.pose().translate(width / 2.0F, 14.0F, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        SysUi.window(g, -wide / 2, y, wide, shown, accent, Math.min(1.0F, open * 2.0F));
        if (open >= 0.98F) {        // el contenido entra cuando la ventana ya se desplegó
            content(g, font, w, x, 0, accent, sub, hint);
        }
        g.pose().popPose();
    }

    private static void content(GuiGraphics g, Font font, Win w, int x, int y, int accent,
                                List<FormattedCharSequence> sub, List<FormattedCharSequence> hint) {
        // cabecera: el "!" enmarcado y la palabra AVISO
        Component notice = Component.translatable(w.levelUp ? "sys.heavenhell.level_up" : "sys.heavenhell.notice");
        int hw = 16 + font.width(notice);
        int hx = x + (W - hw) / 2;
        UiUtil.outline(g, hx, y + 5, 11, 11, accent);
        g.drawString(font, "!", hx + 5, y + 7, accent, false);
        g.drawString(font, notice, hx + 16, y + 7, SysUi.TEXT, false);
        g.fill(x + 8, y + 19, x + W - 8, y + 20, UiUtil.withAlpha(accent, 0.45F));

        int cy = y + 24;
        float big = Math.min(w.levelUp ? 2.0F : 1.25F, (W - 16) / (float) Math.max(1, font.width(w.heading)));
        SysUi.scaled(g, font, w.heading, x + W / 2.0F - font.width(w.heading) * big / 2.0F, cy, big, accent);
        cy += w.levelUp ? 22 : 15;
        for (FormattedCharSequence line : sub) {
            g.drawString(font, line, x + (W - font.width(line)) / 2, cy, SysUi.TEXT, false);
            cy += 10;
        }
        cy += 2;
        for (String id : w.skills) {
            SysUi.box(g, x + 8, cy, W - 16, 18, accent, false);
            SkillBarHud.blitIcon(g, id, x + 10, cy + 1, 16, 1.0F);
            Component name = Component.translatable("skill.heavenhell." + id);
            SysUi.small(g, font, name, x + 30, cy + 6, W - 44, SysUi.TEXT);
            cy += 20;
        }
        for (FormattedCharSequence line : hint) {
            g.drawString(font, line, x + (W - font.width(line)) / 2, cy + 1, SysUi.GOOD, false);
            cy += 10;
        }
    }
}
