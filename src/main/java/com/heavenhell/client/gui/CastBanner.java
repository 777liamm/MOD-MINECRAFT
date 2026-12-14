package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.skill.Skills;
import com.heavenhell.skill.SpellSchool;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Locale;

/**
 * Aviso del Sistema al lanzar una habilidad grande: un emblema hexagonal con el ícono sobre una ventana que dice
 * "¡ACTIVA 'NOMBRE'!". Dura menos de dos segundos y solo aparece con las habilidades poderosas.
 */
public final class CastBanner {

    private static final long IN = 160L;
    private static final long HOLD = 1500L;
    private static final long OUT = 420L;

    private static String skillId = "";
    private static long startedAt;

    private CastBanner() {
    }

    public static void trigger(String id) {
        skillId = id;
        startedAt = Util.getMillis();
    }

    private static ResourceLocation hex(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/gui/hex_" + name + ".png");
    }

    public static void render(GuiGraphics g, int width, int height) {
        if (skillId.isEmpty() || !ClientPlayerData.isActive()) {
            return;
        }
        long age = Util.getMillis() - startedAt;
        if (age > IN + HOLD + OUT || Skills.get(skillId) == null) {
            skillId = "";
            return;
        }
        float alpha = age < IN ? age / (float) IN : age < IN + HOLD ? 1.0F : 1.0F - (age - IN - HOLD) / (float) OUT;
        alpha = Mth.clamp(alpha, 0.05F, 1.0F);
        float rise = age < IN ? (1.0F - age / (float) IN) * 8.0F : 0.0F;

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        SystemTheme theme = SystemTheme.forFaction(ClientPlayerData.getFaction());
        String school = SpellSchool.of(ClientPlayerData.getSystemClass()).name().toLowerCase(Locale.ROOT);

        String label = Component.translatable("banner.heavenhell.activate",
                Component.translatable("skill.heavenhell." + skillId).getString()).getString().toUpperCase(Locale.ROOT);
        int panelW = Math.max(150, font.width(label) + 36);
        int panelH = 26;
        int px = (width - panelW) / 2;
        int py = (int) (height * 0.60F + rise) + 20;

        UiUtil.drawPanel(g, px, py, panelW, panelH, theme, 0.94F * alpha, 0.55F * alpha);
        g.drawCenteredString(font, label, width / 2, py + 12, UiUtil.withAlpha(theme.title(), alpha));

        // Emblema hexagonal montado sobre el borde superior de la ventana.
        int ex = width / 2 - 14;
        int ey = py - 24;
        RenderSystem.enableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, alpha * 0.9F);
        g.blit(hex(school + "_glow"), ex - 4, ey - 4, 0, 0, 36, 42, 36, 42);
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(hex(school + "_back"), ex, ey, 0, 0, 28, 34, 28, 34);
        SkillBarHud.blitIcon(g, skillId, ex + 6, ey + 9, 16, alpha);
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(hex(school), ex, ey, 0, 0, 28, 34, 28, 34);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
