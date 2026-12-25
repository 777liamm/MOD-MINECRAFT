package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.faction.Faction;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Sprites del HUD (hoja de 128x64 por facción, dibujada con tools/gui_hud.py): marcos de barra biselados con adorno,
 * rellenos segmentados, tira de experiencia e insignia de nivel.
 */
public final class HudArt {

    private static final ResourceLocation DARK = tex("hud_dark");
    private static final ResourceLocation LIGHT = tex("hud_light");
    private static final ResourceLocation MANA = tex("hud_mana");

    public static final int FRAME_W = 85;
    public static final int FRAME_H = 15;
    public static final int INNER_X = 2;
    public static final int INNER_Y = 7;
    public static final int FILL_W = 81;
    public static final int FILL_H = 5;
    public static final int XP_FRAME_H = 7;
    public static final int BADGE = 15;

    public static final int FILL_MANA = 32;
    public static final int FILL_BLOOD = 38;

    private HudArt() {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/gui/" + name + ".png");
    }

    public static ResourceLocation sheet(Faction faction) {
        return faction == Faction.DARKNESS ? DARK : faction == Faction.AWAKENED ? MANA : LIGHT;
    }

    /** Barra completa: marco con adorno (arriba) y relleno parcial. y es la fila superior del adorno. */
    public static void bar(GuiGraphics g, ResourceLocation sheet, int x, int y, float frac, int fillV) {
        RenderSystem.enableBlend();
        g.blit(sheet, x, y, 0, 0, FRAME_W, FRAME_H, 128, 64);
        int fw = Math.round(FILL_W * Mth.clamp(frac, 0.0F, 1.0F));
        if (fw > 0) {
            g.blit(sheet, x + INNER_X, y + INNER_Y, 0, fillV, fw, FILL_H, 128, 64);
        }
        RenderSystem.disableBlend();
    }

    /** Tira fina de experiencia. */
    public static void xpBar(GuiGraphics g, ResourceLocation sheet, int x, int y, float frac) {
        RenderSystem.enableBlend();
        g.blit(sheet, x, y, 0, 16, FRAME_W, XP_FRAME_H, 128, 64);
        int fw = Math.round(FILL_W * Mth.clamp(frac, 0.0F, 1.0F));
        if (fw > 0) {
            g.blit(sheet, x + INNER_X, y + 2, 0, 44, fw, 3, 128, 64);
        }
        RenderSystem.disableBlend();
    }

    public static void badge(GuiGraphics g, ResourceLocation sheet, int x, int y, boolean bright) {
        RenderSystem.enableBlend();
        g.blit(sheet, x, y, bright ? 104 : 88, 16, BADGE, BADGE, 128, 64);
        RenderSystem.disableBlend();
    }
}
