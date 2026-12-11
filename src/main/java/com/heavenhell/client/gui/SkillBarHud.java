package com.heavenhell.client.gui;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.client.ClientSkillState;
import com.heavenhell.client.ModKeybinds;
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

    private static final int SLOT = 22;
    private static final int GAP = 2;
    private static final int PAD = 8;
    private static final int PANEL_H = 56;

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
        int slots = SkillManager.SLOTS;
        int panelW = slots * SLOT + (slots - 1) * GAP + PAD * 2;
        int x = width - panelW - 10;
        int y = height - PANEL_H - 8;

        UiUtil.drawPanel(g, x, y, panelW, PANEL_H, theme, 0.80F, 0.35F);

        // Barra de maná
        float mana = ClientSkillState.getMana();
        float max = ClientSkillState.getMaxMana();
        float frac = Mth.clamp(mana / max, 0.0F, 1.0F);
        int bx = x + PAD;
        int by = y + 7;
        int bw = panelW - PAD * 2;
        g.fill(bx, by, bx + bw, by + 10, 0xCC0A0A12);
        g.fill(bx, by, bx + Math.round(bw * frac), by + 10, 0xFF000000 | manaColor(theme));
        UiUtil.outline(g, bx, by, bw, 10, UiUtil.withAlpha(theme.border(), 0.9F));
        Component label = Component.translatable("hud.heavenhell.mana", (int) mana, (int) max);
        g.drawString(font, label, bx + (bw - font.width(label)) / 2, by + 1, 0xFFFFFFFF, true);

        // Cargas del pasivo
        int stacks = ClientSkillState.getStacks();
        for (int i = 0; i < 5; i++) {
            int px = bx + i * 7;
            int py = y + 20;
            g.fill(px, py, px + 5, py + 4, i < stacks ? (0xFF000000 | theme.border()) : 0x88000000);
            UiUtil.outline(g, px, py, 5, 4, UiUtil.withAlpha(theme.border(), 0.6F));
        }

        // Espacios
        int sy = y + 28;
        for (int i = 0; i < slots; i++) {
            int sx = x + PAD + i * (SLOT + GAP);
            drawSlot(g, font, theme, i, sx, sy);
        }
    }

    private static int manaColor(SystemTheme theme) {
        return theme.kind() == SystemTheme.Kind.DARK ? 0x7A2CE0 : 0x3C8CFF;
    }

    private static void drawSlot(GuiGraphics g, Font font, SystemTheme theme, int slot, int x, int y) {
        g.fill(x, y, x + SLOT, y + SLOT, 0xB0000000);
        UiUtil.outline(g, x, y, SLOT, SLOT, UiUtil.withAlpha(theme.border(), 0.85F));

        Skill skill = Skills.get(ClientPlayerData.getEquipped(slot));
        if (skill != null) {
            blitIcon(g, skill.getId(), x + 3, y + 3, 16, 1.0F);
            int remaining = ClientSkillState.getCooldown(slot);
            if (remaining > 0 && skill.getCooldownTicks() > 0) {
                float frac = Mth.clamp(remaining / (float) skill.getCooldownTicks(), 0.0F, 1.0F);
                int h = Math.round((SLOT - 2) * frac);
                g.fill(x + 1, y + 1, x + SLOT - 1, y + 1 + h, 0xB0000000);
                String text = remaining >= 20 ? String.valueOf((remaining + 19) / 20) : String.format(java.util.Locale.ROOT, "%.1f", remaining / 20.0F);
                g.drawCenteredString(font, text, x + SLOT / 2, y + SLOT / 2 - 4, 0xFFFFFFFF);
            } else if (ClientSkillState.getMana() < skill.getManaCost()) {
                g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x80101040);
            }
        }

        // Tecla
        Component key = ModKeybinds.SKILL_SLOTS[slot].getTranslatedKeyMessage();
        g.pose().pushPose();
        g.pose().translate(x + 2, y + SLOT - 7, 0.0F);
        g.pose().scale(0.6F, 0.6F, 1.0F);
        g.drawString(font, key, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
    }
}
