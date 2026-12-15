package com.heavenhell.client.gui;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.client.ModKeybinds;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SEquipSkillPacket;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.Skills;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** Ventana del Sistema para ver las habilidades de tu clase y equiparlas en los 6 espacios. */
public class SkillsScreen extends Screen {

    private static final int PW = 344;
    private static final int PH = 222;
    private static final int ROW_H = 21;
    private static final int SLOT_W = 40;

    private final long openedAt = Util.getMillis();
    private final Faction faction = ClientPlayerData.getFaction();
    private final SystemClass systemClass = ClientPlayerData.getSystemClass();
    private final List<Skill> skills = Skills.availableList(systemClass);
    private String selected = "";

    // Zonas clicables del último dibujo: {x, y, w, h, índice}
    private final List<int[]> rowRects = new ArrayList<>();
    private final List<int[]> slotRects = new ArrayList<>();

    public SkillsScreen() {
        super(Component.translatable("screen.heavenhell.skills.title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        SystemTheme theme = SystemTheme.forFaction(faction);
        long now = Util.getMillis();
        float fade = Mth.clamp((now - openedAt) / 300.0F, 0.0F, 1.0F);

        g.fillGradient(0, 0, width, height, UiUtil.withAlpha(theme.dimTop(), fade), UiUtil.withAlpha(theme.dimBottom(), fade));

        int pw = Math.min(PW, width - 12);
        int x = (width - pw) / 2;
        int y = Math.max(4, (height - PH) / 2);
        int cx = width / 2;
        UiUtil.drawPanel(g, x, y, pw, PH, theme, fade, 0.6F + 0.4F * (float) Math.sin(now / 500.0D), true);
        rowRects.clear();
        slotRects.clear();

        if (fade > 0.06F) {
            Component header = Component.translatable("screen.heavenhell.skills.header", systemClass.getDisplayName())
                    .withStyle(Style.EMPTY.withBold(true));
            g.drawCenteredString(font, header, cx, y + 14, UiUtil.withAlpha(theme.title(), fade));
            UiUtil.drawDivider(g, cx, y + 27, pw / 2 - 18, UiUtil.withAlpha(theme.border(), fade));

            int listX = x + 14;
            int listW = 176;
            int rowY = y + 36;
            for (int i = 0; i < skills.size(); i++) {
                drawRow(g, theme, skills.get(i), i, listX, rowY, listW, mouseX, mouseY, fade);
                rowRects.add(new int[]{listX, rowY, listW, ROW_H - 2, i});
                rowY += ROW_H;
            }

            int rightX = x + 14 + listW + 12;
            drawSlots(g, theme, rightX, y + 36, mouseX, mouseY, fade);
            drawDescription(g, theme, rightX, y + 128, x + pw - 14 - rightX, fade);

            Component hint = Component.translatable("screen.heavenhell.skills.hint");
            g.drawCenteredString(font, hint, cx, y + PH + 8, UiUtil.withAlpha(0xFFFFFFFF, fade * 0.7F));
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawRow(GuiGraphics g, SystemTheme theme, Skill skill, int index, int x, int y, int w,
                         int mouseX, int mouseY, float fade) {
        boolean unlocked = ClientPlayerData.getLevel() >= skill.getUnlockLevel();
        boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + ROW_H - 2;
        boolean isSelected = skill.getId().equals(selected);
        int bg = isSelected ? theme.buttonHover() : theme.buttonBg();
        g.fill(x, y, x + w, y + ROW_H - 2, UiUtil.withAlpha(bg, fade * (hovered || isSelected ? 0.95F : 0.7F)));
        UiUtil.outline(g, x, y, w, ROW_H - 2, UiUtil.withAlpha(isSelected ? theme.glow() : theme.border(), fade * (isSelected ? 1.0F : 0.6F)));
        SkillBarHud.blitIcon(g, skill.getId(), x + 3, y + 1, 16, unlocked ? fade : fade * 0.35F);

        int textColor = unlocked ? theme.buttonTextHover() : 0xFF8A8A96;
        g.drawString(font, skill.getName(), x + 24, y + 2, UiUtil.withAlpha(textColor, fade), false);
        Component tag = unlocked
                ? Component.translatable("screen.heavenhell.skills.kind." + skill.getKind().name().toLowerCase(java.util.Locale.ROOT))
                : Component.translatable("screen.heavenhell.skills.locked", skill.getUnlockLevel());
        g.drawString(font, tag, x + 24, y + 11, UiUtil.withAlpha(unlocked ? theme.buttonText() : 0xFF8A8A96, fade * 0.8F), false);
    }

    private void drawSlots(GuiGraphics g, SystemTheme theme, int x, int y, int mouseX, int mouseY, float fade) {
        g.drawString(font, Component.translatable("screen.heavenhell.skills.slots")
                        .withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.accent() & 0xFFFFFF))),
                x, y - 10, UiUtil.withAlpha(0xFF000000 | theme.text(), fade), false);
        for (int i = 0; i < SkillManager.SLOTS; i++) {
            int col = i % 3;
            int row = i / 3;
            int sx = x + col * (SLOT_W + 4);
            int sy = y + row * (SLOT_W + 4);
            boolean hovered = mouseX >= sx && mouseX < sx + SLOT_W && mouseY >= sy && mouseY < sy + SLOT_W;
            g.fill(sx, sy, sx + SLOT_W, sy + SLOT_W, UiUtil.withAlpha(hovered ? theme.buttonHover() : theme.buttonBg(), fade * 0.85F));
            UiUtil.outline(g, sx, sy, SLOT_W, SLOT_W, UiUtil.withAlpha(hovered ? theme.glow() : theme.border(), fade));
            String id = ClientPlayerData.getEquipped(i);
            Skill skill = Skills.get(id);
            if (skill != null) {
                SkillBarHud.blitIcon(g, id, sx + (SLOT_W - 24) / 2, sy + 4, 24, fade);
                Component name = skill.getName();
                int nameW = font.width(name);
                float scale = nameW > SLOT_W - 4 ? (SLOT_W - 4) / (float) nameW : 1.0F;
                g.pose().pushPose();
                g.pose().translate(sx + SLOT_W / 2.0F, sy + 29, 0.0F);
                g.pose().scale(scale * 0.85F, scale * 0.85F, 1.0F);
                g.drawString(font, name, -nameW / 2, 0, UiUtil.withAlpha(theme.buttonTextHover(), fade), false);
                g.pose().popPose();
            }
            Component key = ModKeybinds.SKILL_SLOTS[i].getTranslatedKeyMessage();
            g.drawString(font, key, sx + 3, sy + 3, UiUtil.withAlpha(theme.glow(), fade), false);
            slotRects.add(new int[]{sx, sy, SLOT_W, SLOT_W, i});
        }
    }

    private void drawDescription(GuiGraphics g, SystemTheme theme, int x, int y, int w, float fade) {
        Skill skill = Skills.get(selected);
        int color = UiUtil.withAlpha(0xFF000000 | theme.text(), fade);
        if (skill == null) {
            for (FormattedCharSequence line : font.split(Component.translatable("screen.heavenhell.skills.select"), w)) {
                g.drawString(font, line, x, y, UiUtil.withAlpha(0xFF000000 | theme.text(), fade * 0.65F), false);
                y += 9;
            }
            return;
        }
        g.drawString(font, skill.getName().copy().withStyle(Style.EMPTY.withBold(true)
                .withColor(TextColor.fromRgb(theme.accent() & 0xFFFFFF))), x, y, color, false);
        y += 11;
        if (!skill.isPassive()) {
            g.drawString(font, Component.translatable("screen.heavenhell.skills.cost", skill.getManaCost(),
                    String.format(java.util.Locale.ROOT, "%.0f", skill.getCooldownTicks() / 20.0F)), x, y,
                    UiUtil.withAlpha(0xFF000000 | theme.text(), fade * 0.8F), false);
            y += 11;
        }
        for (FormattedCharSequence line : font.split(skill.getDescription(), w)) {
            g.drawString(font, line, x, y, color, false);
            y += 9;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int[] r : rowRects) {
            if (inside(r, mouseX, mouseY) && button == 0) {
                selected = skills.get(r[4]).getId();
                return true;
            }
        }
        for (int[] r : slotRects) {
            if (!inside(r, mouseX, mouseY)) {
                continue;
            }
            int slot = r[4];
            if (button == 1) {
                if (!ClientPlayerData.getEquipped(slot).isEmpty()) {
                    ModNetwork.sendToServer(new C2SEquipSkillPacket(slot, ""));
                }
                return true;
            }
            if (button == 0) {
                Skill skill = Skills.get(selected);
                if (skill != null && !skill.isPassive() && ClientPlayerData.getLevel() >= skill.getUnlockLevel()) {
                    ModNetwork.sendToServer(new C2SEquipSkillPacket(slot, skill.getId()));
                } else if (!ClientPlayerData.getEquipped(slot).isEmpty()) {
                    selected = ClientPlayerData.getEquipped(slot);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inside(int[] r, double mx, double my) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }
}
