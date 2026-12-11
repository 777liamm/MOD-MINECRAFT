package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/** Piezas de dibujo compartidas por las ventanas holográficas flotantes (fondo, botones, texto, emblemas). */
public final class HoloUi {

    public static final ResourceLocation EMBLEM_LIGHT = new ResourceLocation(HeavenHellMod.MODID, "textures/gui/emblem_light.png");
    public static final ResourceLocation EMBLEM_DARK = new ResourceLocation(HeavenHellMod.MODID, "textures/gui/emblem_dark.png");

    private HoloUi() {
    }

    public static void ui(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    public static float appearOf(long elapsedMs) {
        return Mth.clamp(elapsedMs / 700.0F, 0.0F, 1.0F);
    }

    public static float easeOut(float t) {
        float k = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
        return 1.0F - k * k * k;
    }

    /** Opacidad escalonada: cada línea aparece un poco después de la anterior. */
    public static float lineAlpha(long contentAgeMs, int index) {
        return Mth.clamp((contentAgeMs - index * 150L) / 420.0F, 0.0F, 1.0F);
    }

    /** Opacidad holográfica: parpadea mientras se materializa y vibra levemente después. */
    public static float holoAlpha(float appear, float t, float phase) {
        float base = Mth.clamp(appear * 2.0F, 0.0F, 1.0F);
        float flicker;
        if (appear < 1.0F) {
            float s = (float) Math.sin(t * 70.0F + phase * 11.0F);
            flicker = 0.6F + 0.4F * s * s;
        } else {
            flicker = 0.95F + 0.05F * (float) Math.sin(t * 9.0F + phase);
        }
        return base * flicker;
    }

    /** Fondo translúcido, líneas de escaneo, banda de luz, motas y reflejo. */
    public static void drawHoloBase(GuiGraphics g, SystemTheme theme, int x, int y, int w, int h,
                                    float alpha, float focus, float t, float phase, boolean crest) {
        SystemTheme.Kind kind = theme.kind();
        float opacity = kind == SystemTheme.Kind.LIGHT ? 0.84F : (kind == SystemTheme.Kind.DARK ? 0.82F : 0.68F);
        UiUtil.drawPanel(g, x, y, w, h, theme, alpha * opacity, 0.55F + 0.45F * focus, crest);

        int scan = kind == SystemTheme.Kind.DARK
                ? UiUtil.withAlpha(0xFF8A3FFC, alpha * 0.10F)
                : UiUtil.withAlpha(0x50000000, alpha * (kind == SystemTheme.Kind.LIGHT ? 0.35F : 1.0F));
        for (int yy = y + 3; yy < y + h - 3; yy += 3) {
            g.fill(x + 3, yy, x + w - 3, yy + 1, scan);
        }

        float band = ((t * 0.28F + phase * 0.2F) % 1.3F) - 0.15F;
        int by = y + (int) (band * h);
        int glow = UiUtil.withAlpha(theme.glow(), alpha * 0.18F);
        int clear = UiUtil.withAlpha(theme.glow(), 0.0F);
        bandFill(g, x + 3, w - 6, by - 9, by, y + 3, y + h - 3, clear, glow);
        bandFill(g, x + 3, w - 6, by, by + 3, y + 3, y + h - 3, glow, clear);

        for (int i = 0; i < 14; i++) {
            float seed = i * 12.9898F + phase * 7.3F;
            float bx = Mth.frac((float) Math.sin(seed) * 43758.547F);
            float byy = Mth.frac((float) Math.sin(seed * 1.7F + 3.1F) * 9631.17F);
            float rise = 1.0F - Mth.frac(byy + t * (0.05F + (i % 4) * 0.02F));
            int px = x + 4 + (int) (bx * (w - 8));
            int py = y + 4 + (int) (rise * (h - 8));
            float tw = 0.35F + 0.65F * (0.5F + 0.5F * (float) Math.sin(t * 2.0F + i * 1.3F));
            int mote = kind == SystemTheme.Kind.LIGHT ? 0xFFFFFFFF : (i % 3 == 0 ? theme.accent() : theme.title());
            g.fill(px, py, px + 1, py + 1, UiUtil.withAlpha(mote, alpha * tw * 0.8F));
        }

        g.fill(x + 10, y + h + 5, x + w - 10, y + h + 6, UiUtil.withAlpha(theme.glow(), alpha * 0.35F));
        g.fill(x + 30, y + h + 8, x + w - 30, y + h + 9, UiUtil.withAlpha(theme.glow(), alpha * 0.18F));
    }

    private static void bandFill(GuiGraphics g, int x, int w, int y1, int y2, int minY, int maxY, int top, int bottom) {
        int a = Math.max(y1, minY);
        int b = Math.min(y2, maxY);
        if (a < b) {
            g.fillGradient(x, a, x + w, b, top, bottom);
        }
    }

    public static void drawButton(GuiGraphics g, Font font, SystemTheme theme, int x, int y, int w, int h, Component label,
                                  boolean hovered, boolean enabled, float alpha, float t) {
        if (alpha <= 0.02F) {
            return;
        }
        int bg = !enabled ? 0xFF1C1C22 : (hovered ? theme.buttonHover() : theme.buttonBg());
        g.fillGradient(x, y, x + w, y + h, UiUtil.withAlpha(bg, alpha), UiUtil.withAlpha(UiUtil.lerpColor(bg, 0xFF000000, 0.3F), alpha));
        float pulse = hovered && enabled ? 0.8F + 0.2F * (float) Math.sin(t * 8.0F) : 0.85F;
        int outline = !enabled ? 0xFF555560 : (hovered ? theme.glow() : theme.border());
        UiUtil.outline(g, x, y, w, h, UiUtil.withAlpha(outline, alpha * pulse));
        if (hovered && enabled) {
            UiUtil.outline(g, x - 1, y - 1, w + 2, h + 2, UiUtil.withAlpha(theme.glow(), alpha * 0.5F));
        }
        if (alpha > 0.06F) {
            int color = !enabled ? 0xFF8A8A96 : (hovered ? theme.buttonTextHover() : theme.buttonText());
            g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, UiUtil.withAlpha(color, alpha));
        }
    }

    /** Dibuja un párrafo ajustado al ancho y devuelve la coordenada Y siguiente. */
    public static int drawParagraph(GuiGraphics g, Font font, Component text, int x, int y, int width, int color, float alpha) {
        List<FormattedCharSequence> lines = font.split(text, width);
        int drawColor = UiUtil.withAlpha(color | 0xFF000000, alpha);
        for (FormattedCharSequence line : lines) {
            if (alpha > 0.06F) {
                g.drawString(font, line, x, y, drawColor, false);
            }
            y += 9;
        }
        return y;
    }

    public static void drawCentered(GuiGraphics g, Font font, Component text, int cx, int y, int color) {
        if (((color >>> 24) & 0xFF) >= 16) {
            g.drawCenteredString(font, text, cx, y, color);
        }
    }

    public static void drawScaledCentered(GuiGraphics g, Font font, Component text, int cx, int y, float scale, int color) {
        if (((color >>> 24) & 0xFF) < 16) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(cx, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popPose();
    }

    public static void drawEmblem(GuiGraphics g, ResourceLocation texture, int x, int y, int size, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        RenderSystem.enableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        g.blit(texture, x, y, size, size, 0.0F, 0.0F, 96, 96, 96, 96);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
