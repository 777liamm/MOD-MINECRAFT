package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.client.ClientSkillState;
import com.heavenhell.client.ModKeybinds;
import com.heavenhell.client.SystemHud;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.SpellSchool;
import com.heavenhell.skill.Skills;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Ventana del Sistema en la esquina inferior derecha: barra de maná, cargas del pasivo y los 6 espacios de habilidad. */
public final class SkillBarHud {

    private static final int SW = 28;
    private static final int SH = 34;
    private static final int GAP = 2;
    private static final int[] PREV_COOLDOWN = new int[SkillManager.SLOTS];
    private static final long[] READY_FLASH = new long[SkillManager.SLOTS];

    private SkillBarHud() {
    }

    public static ResourceLocation icon(String skillId) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/skill/" + skillId + ".png");
    }

    public static void blitIcon(GuiGraphics g, String skillId, int x, int y, int size, float alpha) {
        RenderSystem.enableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        g.blit(icon(skillId), x, y, size, size, 0.0F, 0.0F, 16, 16, 16, 16);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    public static void render(GuiGraphics g, int width, int height) {
        if (!ClientPlayerData.isActive() || ClientPlayerData.getSystemClass() == SystemClass.NONE) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        SystemTheme theme = SystemTheme.forFaction(ClientPlayerData.getFaction());
        long now = net.minecraft.Util.getMillis();
        int slots = SkillManager.SLOTS;

        int rowW = slots * SW + (slots - 1) * GAP;
        int x0 = SystemHud.orbCenterX(width) - SystemHud.ORB_R - 14 - rowW;
        int y0 = SystemHud.orbCenterY(height) + SystemHud.ORB_R - SH - 6;

        // Cargas del pasivo: rombos pequeños sobre la fila, sin recuadro.
        int stacks = ClientSkillState.getStacks();
        if (stacks > 0) {
            for (int i = 0; i < 5; i++) {
                int px = x0 + i * 6;
                int py = y0 - 7;
                int color = i < stacks ? rgb(SpellSchool.of(ClientPlayerData.getSystemClass()).light) : 0x55FFFFFF;
                g.fill(px + 1, py, px + 2, py + 1, color);
                g.fill(px, py + 1, px + 3, py + 2, color);
                g.fill(px + 1, py + 2, px + 2, py + 3, color);
            }
        }

        for (int i = 0; i < slots; i++) {
            int cd = ClientSkillState.getCooldown(i);
            if (PREV_COOLDOWN[i] > 0 && cd <= 0 && ClientPlayerData.getEquipped(i) != null) {
                READY_FLASH[i] = now;
            }
            Skill cast = Skills.get(ClientPlayerData.getEquipped(i));
            if (cast != null && cd > 0 && PREV_COOLDOWN[i] <= 0 && isMajor(cast)) {
                CastBanner.trigger(cast.getId());
            }
            PREV_COOLDOWN[i] = cd;
            drawSlot(g, font, theme, i, x0 + i * (SW + GAP), y0, now);
        }
    }

    private static int rgb(int color) {
        return 0xFF000000 | (color & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round(Mth.lerp(t, (a >> 16) & 255, (b >> 16) & 255)) & 255;
        int g = Math.round(Mth.lerp(t, (a >> 8) & 255, (b >> 8) & 255)) & 255;
        int bl = Math.round(Mth.lerp(t, a & 255, b & 255)) & 255;
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static net.minecraft.resources.ResourceLocation hexTexture(String name) {
        return new net.minecraft.resources.ResourceLocation(com.heavenhell.HeavenHellMod.MODID, "textures/gui/hex_" + name + ".png");
    }

    /** Si una habilidad es lo bastante grande como para anunciarla con la ventana del Sistema al lanzarla. */
    private static boolean isMajor(Skill skill) {
        return skill.getManaCost() >= 40 || skill.getCooldownTicks() >= 400;
    }

    /** Espacio de habilidad: emblema hexagonal con fondo de la escuela, ícono hundido y marco de metal con gema. */
    private static void drawSlot(GuiGraphics g, Font font, SystemTheme theme, int slot, int x, int y, long now) {
        SpellSchool school = SpellSchool.of(ClientPlayerData.getSystemClass());
        String name = school.name().toLowerCase(java.util.Locale.ROOT);
        Skill skill = Skills.get(ClientPlayerData.getEquipped(slot));
        int remaining = ClientSkillState.getCooldown(slot);
        boolean cooling = skill != null && remaining > 0 && skill.getCooldownTicks() > 0;
        boolean noMana = skill != null && !cooling && ClientSkillState.getMana() < skill.getManaCost();
        boolean ready = skill != null && !cooling && !noMana;

        // Resplandor del color de la escuela, que respira despacio mientras la habilidad está lista.
        if (ready) {
            float breathe = 0.35F + 0.2F * (float) Math.sin(now / 520.0D + slot);
            RenderSystem.enableBlend();
            g.setColor(1.0F, 1.0F, 1.0F, breathe);
            g.blit(hexTexture(name + "_glow"), x - 4, y - 4, 0, 0, SW + 8, SH + 8, SW + 8, SH + 8);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
        }
        g.blit(hexTexture(name + "_back"), x, y, 0, 0, SW, SH, SW, SH);

        int ix = x + (SW - 16) / 2;
        int iy = y + 9;
        if (skill != null) {
            blitIcon(g, skill.getId(), ix, iy, 16, cooling ? 0.5F : noMana ? 0.65F : 1.0F);
            if (cooling) {
                float frac = Mth.clamp(remaining / (float) skill.getCooldownTicks(), 0.0F, 1.0F);
                float elapsed = 1.0F - frac;
                // Barrido en el sentido del reloj, empezando arriba: lo ya recuperado se aclara.
                for (int py = 0; py < 16; py++) {
                    for (int px = 0; px < 16; px++) {
                        double angle = Math.atan2(px - 7.5D, -(py - 7.5D));
                        if (angle < 0.0D) {
                            angle += Math.PI * 2.0D;
                        }
                        if (angle / (Math.PI * 2.0D) >= elapsed) {
                            g.fill(ix + px, iy + py, ix + px + 1, iy + py + 1, 0xB8000000);
                        }
                    }
                }
            } else if (noMana) {
                g.fill(ix, iy, ix + 16, iy + 16, 0x70101020);
            }
        }

        g.blit(hexTexture(name), x, y, 0, 0, SW, SH, SW, SH);

        // Número de recarga sobre el marco, con sombra, para que se lea sobre cualquier ícono.
        if (skill != null && cooling) {
            String text = remaining >= 20 ? String.valueOf((remaining + 19) / 20)
                    : String.format(java.util.Locale.ROOT, "%.1f", remaining / 20.0F);
            g.drawCenteredString(font, text, x + SW / 2 + 1, y + SH / 2 - 3, 0xFF000000);
            g.drawCenteredString(font, text, x + SW / 2, y + SH / 2 - 4, 0xFFFFFFFF);
        }

        // Destello cuando la habilidad vuelve a estar lista.
        float since = (now - READY_FLASH[slot]) / 320.0F;
        if (since >= 0.0F && since < 1.0F) {
            g.fill(ix, iy, ix + 16, iy + 16, UiUtil.withAlpha(rgb(school.light), (1.0F - since) * 0.6F));
        }

        Component key = ModKeybinds.SKILL_SLOTS[slot].getTranslatedKeyMessage();
        g.pose().pushPose();
        g.pose().translate(x + SW / 2.0F - font.width(key) * 0.3F, y + SH + 1, 0.0F);
        g.pose().scale(0.6F, 0.6F, 1.0F);
        g.drawString(font, key, 0, 0, rgb(school.light), false);
        g.pose().popPose();
    }
}
