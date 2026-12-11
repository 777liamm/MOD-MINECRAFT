package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.client.ClientSkillState;
import com.heavenhell.client.ModKeybinds;
import com.heavenhell.client.SystemHud;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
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

    private static final int SLOT = 20;
    private static final int GAP = 3;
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

        int rowW = slots * SLOT + (slots - 1) * GAP;
        int x0 = SystemHud.orbCenterX(width) - SystemHud.ORB_R - 14 - rowW;
        int y0 = SystemHud.orbCenterY(height) + SystemHud.ORB_R - SLOT - 8;

        // Cargas del pasivo: rombos pequeños sobre la fila, sin recuadro.
        int stacks = ClientSkillState.getStacks();
        if (stacks > 0) {
            for (int i = 0; i < 5; i++) {
                int px = x0 + i * 6;
                int py = y0 - 7;
                int color = i < stacks ? (0xFF000000 | theme.glow()) : 0x55FFFFFF;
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
            drawSlot(g, font, theme, i, x0 + i * (SLOT + GAP), y0, now);
        }
    }

    private static void drawSlot(GuiGraphics g, Font font, SystemTheme theme, int slot, int x, int y, long now) {
        Skill skill = Skills.get(ClientPlayerData.getEquipped(slot));
        int remaining = ClientSkillState.getCooldown(slot);
        boolean cooling = skill != null && remaining > 0 && skill.getCooldownTicks() > 0;
        boolean noMana = skill != null && !cooling && ClientSkillState.getMana() < skill.getManaCost();

        int border = skill == null ? 0x44FFFFFF
                : cooling ? 0x66FFFFFF
                : noMana ? 0xAA5070C0
                : (0xFF000000 | theme.border());

        // Marco con las esquinas cortadas (una "gema") en lugar de un cuadrado plano.
        g.fill(x + 1, y, x + SLOT - 1, y + SLOT, 0x99000000);
        g.fill(x, y + 1, x + SLOT, y + SLOT - 1, 0x99000000);
        g.fill(x + 2, y, x + SLOT - 2, y + 1, border);
        g.fill(x + 2, y + SLOT - 1, x + SLOT - 2, y + SLOT, border);
        g.fill(x, y + 2, x + 1, y + SLOT - 2, border);
        g.fill(x + SLOT - 1, y + 2, x + SLOT, y + SLOT - 2, border);
        g.fill(x + 1, y + 1, x + 2, y + 2, border);
        g.fill(x + SLOT - 2, y + 1, x + SLOT - 1, y + 2, border);
        g.fill(x + 1, y + SLOT - 2, x + 2, y + SLOT - 1, border);
        g.fill(x + SLOT - 2, y + SLOT - 2, x + SLOT - 1, y + SLOT - 1, border);

        if (skill != null) {
            blitIcon(g, skill.getId(), x + 2, y + 2, 16, cooling ? 0.45F : noMana ? 0.6F : 1.0F);
            if (cooling) {
                float frac = Mth.clamp(remaining / (float) skill.getCooldownTicks(), 0.0F, 1.0F);
                int h = Math.round((SLOT - 2) * frac);
                g.fill(x + 1, y + 1, x + SLOT - 1, y + 1 + h, 0x99000000);
                String text = remaining >= 20 ? String.valueOf((remaining + 19) / 20)
                        : String.format(java.util.Locale.ROOT, "%.1f", remaining / 20.0F);
                g.drawCenteredString(font, text, x + SLOT / 2, y + SLOT / 2 - 4, 0xFFFFFFFF);
            }
        }

        // Destello cuando la habilidad vuelve a estar lista.
        float since = (now - READY_FLASH[slot]) / 320.0F;
        if (since >= 0.0F && since < 1.0F) {
            g.fill(x, y, x + SLOT, y + SLOT, UiUtil.withAlpha(0xFFFFFFFF, (1.0F - since) * 0.55F));
        }

        Component key = ModKeybinds.SKILL_SLOTS[slot].getTranslatedKeyMessage();
        g.pose().pushPose();
        g.pose().translate(x + SLOT / 2.0F - font.width(key) * 0.3F, y + SLOT + 2, 0.0F);
        g.pose().scale(0.6F, 0.6F, 1.0F);
        g.drawString(font, key, 0, 0, 0xB0FFFFFF, false);
        g.pose().popPose();
    }
}
