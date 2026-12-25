package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Utilidades de dibujo para las ventanas [SISTEMA]. */
public final class UiUtil {

    public static final ResourceLocation EMBLEM_LIGHT = tex("emblem_light");
    public static final ResourceLocation EMBLEM_DARK = tex("emblem_dark");
    public static final ResourceLocation EMBLEM_MANA = tex("emblem_mana");
    private static final ResourceLocation CREST_LIGHT = tex("crest_light");
    private static final ResourceLocation CREST_DARK = tex("crest_dark");

    private static final ResourceLocation[] CORNERS_LIGHT = corners("light");
    private static final ResourceLocation[] CORNERS_DARK = corners("dark");

    private UiUtil() {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/gui/" + name + ".png");
    }

    /** Orden: arriba-izquierda, arriba-derecha, abajo-izquierda, abajo-derecha. */
    private static ResourceLocation[] corners(String name) {
        return new ResourceLocation[]{
                tex("corner_" + name + "_tl"), tex("corner_" + name + "_tr"),
                tex("corner_" + name + "_bl"), tex("corner_" + name + "_br")
        };
    }

    /** Multiplica el alfa de un color ARGB por un factor 0..1. */
    public static int withAlpha(int argb, float factor) {
        int alpha = Mth.clamp((int) (((argb >>> 24) & 0xFF) * factor), 0, 255);
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }

    /** Interpola linealmente entre dos colores ARGB. */
    public static int lerpColor(int from, int to, float t) {
        float k = Mth.clamp(t, 0.0F, 1.0F);
        int a = (int) Mth.lerp(k, (from >>> 24) & 0xFF, (to >>> 24) & 0xFF);
        int r = (int) Mth.lerp(k, (from >> 16) & 0xFF, (to >> 16) & 0xFF);
        int g = (int) Mth.lerp(k, (from >> 8) & 0xFF, (to >> 8) & 0xFF);
        int b = (int) Mth.lerp(k, from & 0xFF, to & 0xFF);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Borde de 1 px. */
    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Dibuja una textura completa escalada al rectángulo dado, con opacidad. */
    public static void drawTexture(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h,
                                   int texW, int texH, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        g.blit(texture, x, y, w, h, 0.0F, 0.0F, texW, texH, texW, texH);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static ResourceLocation emblemFor(SystemTheme theme) {
        return theme.kind() == SystemTheme.Kind.DARK ? EMBLEM_DARK : theme.kind() == SystemTheme.Kind.NEUTRAL ? EMBLEM_MANA : EMBLEM_LIGHT;
    }

    /** Ventana sin corona. */
    public static void drawPanel(GuiGraphics g, int x, int y, int w, int h, SystemTheme theme, float alpha, float glow) {
        drawPanel(g, x, y, w, h, theme, alpha, glow, false);
    }

    /**
     * Ventana con el diseño de su facción.
     *
     * @param alpha opacidad global 0..1
     * @param glow  intensidad del resplandor 0..1
     * @param crest dibuja la corona (alas / cuernos) sobresaliendo del borde superior; ocupa 28 px por encima
     *              y 12 px por dentro del borde (solo Luz y Oscuridad)
     */
    public static void drawPanel(GuiGraphics g, int x, int y, int w, int h, SystemTheme theme, float alpha, float glow, boolean crest) {
        // Resplandor exterior (capas concéntricas cada vez más tenues).
        for (int i = 4; i >= 1; i--) {
            float falloff = (5 - i) / 4.0F;
            outline(g, x - i, y - i, w + i * 2, h + i * 2, withAlpha(theme.glow(), alpha * glow * 0.10F * falloff));
        }

        g.fillGradient(x, y, x + w, y + h, withAlpha(theme.bgTop(), alpha), withAlpha(theme.bgBottom(), alpha));

        switch (theme.kind()) {
            case LIGHT -> frameLight(g, x, y, w, h, theme, alpha);
            case DARK -> frameDark(g, x, y, w, h, theme, alpha);
            default -> frameTech(g, x, y, w, h, theme, alpha);
        }

        if (crest) {
            int cx = x + w / 2;
            if (theme.kind() == SystemTheme.Kind.LIGHT) {
                drawTexture(g, CREST_LIGHT, cx - 64, y - 28, 128, 40, 256, 80, alpha);
            } else if (theme.kind() == SystemTheme.Kind.DARK) {
                drawTexture(g, CREST_DARK, cx - 64, y - 28, 128, 40, 256, 80, alpha);
            }
        }
    }

    /** Neutro y advertencia: marco de ciencia ficción con escuadras gruesas y cuadraditos de píxel. */
    private static void frameTech(GuiGraphics g, int x, int y, int w, int h, SystemTheme theme, float alpha) {
        outline(g, x, y, w, h, withAlpha(theme.border(), alpha));
        outline(g, x + 3, y + 3, w - 6, h - 6, withAlpha(theme.border(), alpha * 0.35F));
        g.fill(x + 10, y + 1, x + w - 10, y + 2, withAlpha(theme.title(), alpha * 0.55F));
        g.fill(x + 10, y + h - 2, x + w - 10, y + h - 1, withAlpha(theme.title(), alpha * 0.55F));

        int c = withAlpha(theme.border(), alpha);
        int cc = withAlpha(theme.title(), alpha);
        int corner = 12;
        // escuadras gruesas en las cuatro esquinas
        g.fill(x - 2, y - 2, x - 2 + corner, y, c);
        g.fill(x - 2, y - 2, x, y - 2 + corner, c);
        g.fill(x + w + 2 - corner, y - 2, x + w + 2, y, c);
        g.fill(x + w, y - 2, x + w + 2, y - 2 + corner, c);
        g.fill(x - 2, y + h, x - 2 + corner, y + h + 2, c);
        g.fill(x - 2, y + h + 2 - corner, x, y + h + 2, c);
        g.fill(x + w + 2 - corner, y + h, x + w + 2, y + h + 2, c);
        g.fill(x + w, y + h + 2 - corner, x + w + 2, y + h + 2, c);
        g.fill(x - 2, y - 2, x + 1, y + 1, cc);
        g.fill(x + w - 1, y - 2, x + w + 2, y + 1, cc);
        g.fill(x - 2, y + h - 1, x + 1, y + h + 2, cc);
        g.fill(x + w - 1, y + h - 1, x + w + 2, y + h + 2, cc);

        // cuadraditos de píxel sueltos, como en las ventanas de los manhwas
        int px = withAlpha(theme.accent(), alpha * 0.9F);
        g.fill(x + w + 5, y + h - 14, x + w + 8, y + h - 11, px);
        g.fill(x + w + 9, y + h - 9, x + w + 11, y + h - 7, withAlpha(theme.accent(), alpha * 0.6F));
        g.fill(x - 8, y + 10, x - 5, y + 13, px);
        g.fill(x - 11, y + 15, x - 9, y + 17, withAlpha(theme.accent(), alpha * 0.6F));
    }

    /** Luz: marco dorado con línea blanca interior, brillo suave y volutas en las esquinas. */
    private static void frameLight(GuiGraphics g, int x, int y, int w, int h, SystemTheme theme, float alpha) {
        outline(g, x, y, w, h, withAlpha(theme.border(), alpha));
        outline(g, x + 1, y + 1, w - 2, h - 2, withAlpha(0xFFFFFBE6, alpha * 0.9F));
        outline(g, x + 4, y + 4, w - 8, h - 8, withAlpha(theme.border(), alpha * 0.45F));

        // Resplandor interior blanco-dorado en los bordes superior e inferior.
        g.fillGradient(x + 2, y + 2, x + w - 2, y + 12, withAlpha(0xFFFFFFFF, alpha * 0.35F), withAlpha(0xFFFFFFFF, 0.0F));
        g.fillGradient(x + 2, y + h - 12, x + w - 2, y + h - 2, withAlpha(0xFFFFFFFF, 0.0F), withAlpha(0xFFFFFFFF, alpha * 0.22F));

        drawCorners(g, CORNERS_LIGHT, x, y, w, h, alpha);
    }

    /** Oscuridad: marco carmesí con espinas arriba y abajo, gotas rojas y esquinas de zarpa. */
    private static void frameDark(GuiGraphics g, int x, int y, int w, int h, SystemTheme theme, float alpha) {
        outline(g, x, y, w, h, withAlpha(theme.border(), alpha));
        outline(g, x + 2, y + 2, w - 4, h - 4, withAlpha(0xFF000000, alpha * 0.6F));
        outline(g, x + 3, y + 3, w - 6, h - 6, withAlpha(theme.glow(), alpha * 0.35F));

        int thorn = withAlpha(0xFF2A0610, alpha);
        int tip = withAlpha(0xFFE1284A, alpha);
        int index = 0;
        for (int sx = x + 14; sx < x + w - 14; sx += 13) {
            int hs = 4 + ((index * 7 + 3) % 4);
            for (int r = 0; r < hs; r++) {
                int half = 2 - (r * 2) / hs;
                g.fill(sx - half, y - 1 - r, sx + half + 1, y - r, thorn);
                g.fill(sx - half, y + h + r, sx + half + 1, y + h + r + 1, thorn);
            }
            g.fill(sx, y - hs, sx + 1, y - hs + 1, tip);
            g.fill(sx, y + h + hs - 1, sx + 1, y + h + hs, tip);
            index++;
        }

        // Gotas rojas que cuelgan del borde superior.
        int drip = withAlpha(0xFFB0102A, alpha * 0.85F);
        int spacing = Math.max(12, (w - 40) / 5);
        for (int i = 0; i < 5; i++) {
            int dx = x + 20 + i * spacing + (i * 5) % 7;
            int len = 5 + (i * 5) % 9;
            g.fill(dx, y + 2, dx + 1, y + 2 + len, drip);
            g.fill(dx - 1, y + 2 + len, dx + 2, y + 3 + len, drip);
        }

        drawCorners(g, CORNERS_DARK, x, y, w, h, alpha);
    }

    private static void drawCorners(GuiGraphics g, ResourceLocation[] corners, int x, int y, int w, int h, float alpha) {
        int s = 16;
        drawTexture(g, corners[0], x - 5, y - 5, s, s, 32, 32, alpha);
        drawTexture(g, corners[1], x + w - s + 5, y - 5, s, s, 32, 32, alpha);
        drawTexture(g, corners[2], x - 5, y + h - s + 5, s, s, 32, 32, alpha);
        drawTexture(g, corners[3], x + w - s + 5, y + h - s + 5, s, s, 32, 32, alpha);
    }

    /** Línea decorativa con un rombo en el centro. */
    public static void drawDivider(GuiGraphics g, int centerX, int y, int halfWidth, int color) {
        g.fill(centerX - halfWidth, y, centerX - 5, y + 1, color);
        g.fill(centerX + 5, y, centerX + halfWidth, y + 1, color);
        g.fill(centerX - 1, y - 2, centerX + 1, y + 3, color);
        g.fill(centerX - 3, y - 1, centerX + 3, y + 2, color);
    }
}
