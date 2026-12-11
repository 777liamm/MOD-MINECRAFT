package com.heavenhell.client.gui;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SSpendPointPacket;
import com.heavenhell.progression.Progression;
import com.heavenhell.progression.SystemAttribute;
import com.heavenhell.faction.Faction;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;


/**
 * Ventana de estado del sistema (tecla K por defecto). Con el diseño de tu facción.
 */
public class SystemStatusScreen extends Screen {

    private static final int PW = 300;
    private static final int PH = 246;
    private static final int ROW_H = 20;
    private static final int BTN = 14;

    private final long openedAt = Util.getMillis();
    private final Faction faction;

    // Zonas clicables calculadas en cada render: {x, y, w, h, atributo}
    private final java.util.List<int[]> buttons = new java.util.ArrayList<>();
    private int[] skillsButton;

    public SystemStatusScreen() {
        super(Component.translatable("screen.heavenhell.status.title"));
        this.faction = ClientPlayerData.getFaction();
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
        boolean showText = fade > 0.06F;

        g.fillGradient(0, 0, width, height, UiUtil.withAlpha(theme.dimTop(), fade), UiUtil.withAlpha(theme.dimBottom(), fade));

        int pw = Math.min(PW, width - 16);
        int x = (width - pw) / 2;
        int y = Math.max(4, (height - PH) / 2);
        int cx = width / 2;
        int tx = x + 18;
        int tw = pw - 36;

        UiUtil.drawPanel(g, x, y, pw, PH, theme, fade, 0.6F + 0.4F * (float) Math.sin(now / 500.0D), true);
        buttons.clear();
        skillsButton = null;

        if (showText) {
            Component header = Component.translatable("screen.heavenhell.status.title").withStyle(Style.EMPTY.withBold(true));
            g.drawCenteredString(font, header, cx, y + 16, UiUtil.withAlpha(theme.title(), fade));
            UiUtil.drawDivider(g, cx, y + 29, pw / 2 - 20, UiUtil.withAlpha(theme.border(), fade));

            // Botón que abre las habilidades (o la elección de clase si todavía falta).
            Component skillsLabel = ClientPlayerData.getSystemClass() == SystemClass.NONE
                    ? Component.translatable("screen.heavenhell.status.choose_class")
                    : Component.translatable("screen.heavenhell.status.skills");
            int sbw = font.width(skillsLabel) + 14;
            int sbx = x + pw - 14 - sbw;
            int sby = y + 36;
            boolean sbHover = mouseX >= sbx && mouseX < sbx + sbw && mouseY >= sby && mouseY < sby + 14;
            g.fill(sbx, sby, sbx + sbw, sby + 14, UiUtil.withAlpha(sbHover ? theme.buttonHover() : theme.buttonBg(), fade));
            UiUtil.outline(g, sbx, sby, sbw, 14, UiUtil.withAlpha(sbHover ? theme.glow() : theme.border(), fade));
            g.drawCenteredString(font, skillsLabel, sbx + sbw / 2, sby + 3,
                    UiUtil.withAlpha(sbHover ? theme.buttonTextHover() : theme.buttonText(), fade));
            skillsButton = new int[]{sbx, sby, sbw, 14};

            int textY = y + 38;
            textY = drawRow(g, theme, "screen.heavenhell.status.faction", faction.getDisplayName(), tx, textY, fade);
            textY = drawRow(g, theme, "screen.heavenhell.status.stage", stageName(ClientPlayerData.getStage()), tx, textY, fade);
            Component className = ClientPlayerData.getSystemClass() == SystemClass.NONE
                    ? Component.translatable("screen.heavenhell.status.no_class")
                    : ClientPlayerData.getSystemClass().getDisplayName();
            textY = drawRow(g, theme, "screen.heavenhell.status.class", className, tx, textY, fade);
            textY = drawRow(g, theme, "screen.heavenhell.status.level", Component.literal(String.valueOf(ClientPlayerData.getLevel())), tx, textY, fade);

            // Barra de XP
            int needed = ClientPlayerData.xpNeeded();
            float frac = Mth.clamp(ClientPlayerData.getXp() / (float) Math.max(1, needed), 0.0F, 1.0F);
            g.fill(tx, textY + 1, tx + tw, textY + 8, UiUtil.withAlpha(0xFF111111, fade));
            g.fill(tx, textY + 1, tx + Math.round(tw * frac), textY + 8, UiUtil.withAlpha(0xFF000000 | theme.accent(), fade));
            UiUtil.outline(g, tx, textY + 1, tw, 7, UiUtil.withAlpha(theme.border(), fade));
            Component xpText = Component.translatable("screen.heavenhell.status.xp", ClientPlayerData.getXp(), needed);
            g.drawString(font, xpText, tx + tw - font.width(xpText), textY + 10, UiUtil.withAlpha(0xFF000000 | theme.text(), fade * 0.8F), false);
            textY += 22;

            Component pts = Component.translatable("screen.heavenhell.status.points", ClientPlayerData.getPoints());
            g.drawString(font, pts, tx, textY - 10, UiUtil.withAlpha(ClientPlayerData.getPoints() > 0 ? theme.accent() : (0xFF000000 | theme.text()), fade), false);
            UiUtil.drawDivider(g, cx, textY + 3, pw / 2 - 20, UiUtil.withAlpha(theme.border(), fade * 0.6F));
            textY += 9;

            for (SystemAttribute attribute : SystemAttribute.values()) {
                drawAttribute(g, theme, attribute, tx, textY, tw, mouseX, mouseY, fade);
                textY += ROW_H;
            }

            Component note = Component.translatable("screen.heavenhell.status.hint");
            int noteY = y + PH - 10 - font.split(note, tw).size() * 9;
            for (FormattedCharSequence line : font.split(note, tw)) {
                g.drawString(font, line, tx, noteY, UiUtil.withAlpha(0xFF000000 | theme.text(), fade * 0.6F), false);
                noteY += 9;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawAttribute(GuiGraphics g, SystemTheme theme, SystemAttribute attribute, int x, int y, int tw,
                               int mouseX, int mouseY, float fade) {
        int value = ClientPlayerData.getAttribute(attribute);
        Component name = Component.translatable(attribute.getNameKey())
                .withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.accent() & 0xFFFFFF)));
        g.drawString(font, name, x, y, UiUtil.withAlpha(0xFF000000 | theme.text(), fade), false);
        g.drawString(font, String.valueOf(value), x + 74, y, UiUtil.withAlpha(0xFF000000 | theme.title(), fade), false);

        double[] fx = Progression.effects(faction, attribute, value);
        Object[] args = new Object[fx.length];
        for (int i = 0; i < fx.length; i++) {
            args[i] = String.format(java.util.Locale.ROOT, "%.1f", fx[i]);
        }
        Component effect = Component.translatable(attribute.getEffectKey(), args);
        int btnX = x + tw - BTN;
        int effectW = btnX - (x + 96) - 4;
        int ey = y;
        for (FormattedCharSequence line : font.split(effect, effectW)) {
            g.drawString(font, line, x + 96, ey, UiUtil.withAlpha(0xFF000000 | theme.text(), fade * 0.7F), false);
            ey += 9;
        }

        boolean canSpend = ClientPlayerData.getPoints() > 0 && value < Progression.MAX_ATTRIBUTE;
        boolean hover = canSpend && mouseX >= btnX && mouseX < btnX + BTN && mouseY >= y - 2 && mouseY < y - 2 + BTN;
        int bg = canSpend ? (hover ? theme.buttonHover() : theme.buttonBg()) : 0xFF1A1A1A;
        g.fill(btnX, y - 2, btnX + BTN, y - 2 + BTN, UiUtil.withAlpha(bg, fade));
        UiUtil.outline(g, btnX, y - 2, BTN, BTN, UiUtil.withAlpha(canSpend ? theme.border() : 0xFF444444, fade));
        g.drawCenteredString(font, "+", btnX + BTN / 2, y + 1, UiUtil.withAlpha(canSpend ? (0xFF000000 | theme.title()) : 0xFF666666, fade));
        if (canSpend) {
            buttons.add(new int[]{btnX, y - 2, BTN, BTN, attribute.ordinal()});
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && skillsButton != null && mouseX >= skillsButton[0] && mouseX < skillsButton[0] + skillsButton[2]
                && mouseY >= skillsButton[1] && mouseY < skillsButton[1] + skillsButton[3]) {
            if (ClientPlayerData.getSystemClass() == SystemClass.NONE) {
                onClose();
                com.heavenhell.client.ClientHoloClass.toggle();
            } else {
                minecraft.setScreen(new SkillsScreen());
            }
            return true;
        }
        if (button == 0) {
            for (int[] b : buttons) {
                if (mouseX >= b[0] && mouseX < b[0] + b[2] && mouseY >= b[1] && mouseY < b[1] + b[3]) {
                    int amount = hasShiftDown() ? 5 : 1;
                    ModNetwork.CHANNEL.sendToServer(new C2SSpendPointPacket(SystemAttribute.values()[b[4]], amount));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int drawRow(GuiGraphics g, SystemTheme theme, String labelKey, Component value, int x, int y, float fade) {
        Component row = Component.empty()
                .append(Component.translatable(labelKey)
                        .withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.accent() & 0xFFFFFF))))
                .append(Component.literal("  "))
                .append(value);
        g.drawString(font, row, x, y, UiUtil.withAlpha(0xFF000000 | theme.text(), fade), false);
        return y + 12;
    }

    private static Component stageName(int stage) {
        if (stage < 1) {
            return Component.translatable("stage.heavenhell.0");
        }
        return Component.translatable("stage.heavenhell." + Math.min(stage, 5));
    }
}
