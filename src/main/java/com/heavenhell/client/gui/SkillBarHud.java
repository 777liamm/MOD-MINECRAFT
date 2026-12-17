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

/** Los 6 espacios de habilidad, chicos y en dos filas de tres abajo a la izquierda (como en Iron's Spells), y las cargas del pasivo. */
public final class SkillBarHud {

    private static final int SW = 16;
    private static final int SH = 19;
    private static final int GAP = 1;
    private static final int ICON = 10;
    private static final int COLS = 3;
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
        ChargeHud.render(g, width, height);
        SystemTheme theme = SystemTheme.forFaction(ClientPlayerData.getFaction());
        long now = net.minecraft.Util.getMillis();
        int slots = SkillManager.SLOTS;

        // Cuadrícula chica en la esquina inferior izquierda, fuera del camino de la hotbar y de la mira.
        int rows = (slots + COLS - 1) / COLS;
        int gridH = rows * SH + (rows - 1) * GAP;
        int x0 = 6;
        int y0 = height - 6 - gridH;

        // Cargas del pasivo: rombos pequeños sobre la fila, sin recuadro.
        int stacks = ClientSkillState.getStacks();
        if (stacks > 0) {
            for (int i = 0; i < 5; i++) {
                int px = x0 + 1 + i * 4;
                int py = y0 - 5;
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
            PREV_COOLDOWN[i] = cd;
            drawSlot(g, font, theme, i, x0 + (i % COLS) * (SW + GAP), y0 + (i / COLS) * (SH + GAP), now);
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
            g.blit(hexTexture(name + "_glow"), x - 2, y - 2, SW + 4, SH + 4, 0.0F, 0.0F, 36, 42, 36, 42);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
        }
        g.blit(hexTexture(name + "_back"), x, y, SW, SH, 0.0F, 0.0F, 28, 34, 28, 34);

        int ix = x + (SW - ICON) / 2;
        int iy = y + 4;
        if (skill != null) {
            blitIcon(g, skill.getId(), ix, iy, ICON, cooling ? 0.5F : noMana ? 0.65F : 1.0F);
            if (cooling) {
                float frac = Mth.clamp(remaining / (float) skill.getCooldownTicks(), 0.0F, 1.0F);
                float elapsed = 1.0F - frac;
                // Barrido en el sentido del reloj, empezando arriba: lo ya recuperado se aclara.
                for (int py = 0; py < ICON; py++) {
                    for (int px = 0; px < ICON; px++) {
                        double angle = Math.atan2(px - (ICON - 1) / 2.0D, -(py - (ICON - 1) / 2.0D));
                        if (angle < 0.0D) {
                            angle += Math.PI * 2.0D;
                        }
                        if (angle / (Math.PI * 2.0D) >= elapsed) {
                            g.fill(ix + px, iy + py, ix + px + 1, iy + py + 1, 0xB8000000);
                        }
                    }
                }
            } else if (noMana) {
                g.fill(ix, iy, ix + ICON, iy + ICON, 0x70101020);
            }
        }

        g.blit(hexTexture(name), x, y, SW, SH, 0.0F, 0.0F, 28, 34, 28, 34);

        // Número de recarga sobre el marco, con sombra, para que se lea sobre cualquier ícono.
        if (skill != null && cooling) {
            String text = remaining >= 20 ? String.valueOf((remaining + 19) / 20)
                    : String.format(java.util.Locale.ROOT, "%.1f", remaining / 20.0F);
            g.pose().pushPose();
            g.pose().translate(x + SW / 2.0F, y + SH / 2.0F - 4.0F, 0.0F);
            g.pose().scale(0.55F, 0.55F, 1.0F);
            g.drawCenteredString(font, text, 1, 1, 0xFF000000);
            g.drawCenteredString(font, text, 0, 0, 0xFFFFFFFF);
            g.pose().popPose();
        }

        // Destello cuando la habilidad vuelve a estar lista.
        float since = (now - READY_FLASH[slot]) / 320.0F;
        if (since >= 0.0F && since < 1.0F) {
            g.fill(ix, iy, ix + ICON, iy + ICON, UiUtil.withAlpha(rgb(school.light), (1.0F - since) * 0.6F));
        }

        Component key = ModKeybinds.SKILL_SLOTS[slot].getTranslatedKeyMessage();
        g.pose().pushPose();
        // La tecla va chiquita en la esquina inferior derecha del marco, con sombra para leerse sobre el ícono.
        String keyText = key.getString();
        float kx = x + SW - 4.5F - (keyText.length() - 1) * 1.6F;
        g.pose().translate(kx, y + SH - 7.0F, 0.0F);
        g.pose().scale(0.5F, 0.5F, 1.0F);
        g.drawString(font, keyText, 1, 1, 0xFF000000, false);
        g.drawString(font, keyText, 0, 0, rgb(school.light), false);
        g.pose().popPose();
    }
}
