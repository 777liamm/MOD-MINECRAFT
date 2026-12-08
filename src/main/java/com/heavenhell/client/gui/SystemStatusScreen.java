package com.heavenhell.client.gui;

import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.faction.Faction;
import com.heavenhell.voice.VoiceLines;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.Random;

/**
 * Ventana de estado del sistema (tecla K por defecto). Con el diseño de tu facción.
 * Tu sistema te saluda con una frase que va escribiendo letra por letra.
 */
public class SystemStatusScreen extends Screen {

    private static final Random RANDOM = new Random();
    private static final int PW = 300;
    private static final int PH = 196;
    private static final float CHARS_PER_SECOND = 45.0F;

    private final long openedAt = Util.getMillis();
    private final Faction faction;
    private final String speech;
    private final Component speaker;

    public SystemStatusScreen() {
        super(Component.translatable("screen.heavenhell.status.title"));
        this.faction = ClientPlayerData.getFaction();
        if (VoiceLines.hasVoice(faction)) {
            int variant = 1 + RANDOM.nextInt(VoiceLines.count("status"));
            Minecraft minecraft = Minecraft.getInstance();
            String playerName = minecraft.player != null ? minecraft.player.getName().getString() : "";
            this.speech = Component.translatable(VoiceLines.lineKey(faction, "status", variant), playerName).getString();
            this.speaker = Component.translatable(VoiceLines.nameKey(faction));
        } else {
            this.speech = "";
            this.speaker = Component.empty();
        }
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
        int y = (height - PH) / 2 + 12;
        int cx = width / 2;
        int tx = x + 18;
        int tw = pw - 36;

        UiUtil.drawPanel(g, x, y, pw, PH, theme, fade, 0.6F + 0.4F * (float) Math.sin(now / 500.0D), true);

        if (showText) {
            Component header = Component.translatable("screen.heavenhell.status.title").withStyle(Style.EMPTY.withBold(true));
            g.drawCenteredString(font, header, cx, y + 20, UiUtil.withAlpha(theme.title(), fade));
            UiUtil.drawDivider(g, cx, y + 34, pw / 2 - 20, UiUtil.withAlpha(theme.border(), fade));

            int textY = y + 46;
            textY = drawRow(g, theme, "screen.heavenhell.status.faction", faction.getDisplayName(), tx, textY, fade);
            textY = drawRow(g, theme, "screen.heavenhell.status.stage", stageName(ClientPlayerData.getStage()), tx, textY, fade);

            if (!speech.isEmpty()) {
                UiUtil.drawDivider(g, cx, textY + 6, pw / 2 - 40, UiUtil.withAlpha(theme.border(), fade * 0.7F));
                textY += 16;

                Component name = speaker.copy().withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.accent() & 0xFFFFFF)));
                g.drawString(font, name, tx, textY, UiUtil.withAlpha(0xFF000000 | theme.accent(), fade), false);
                textY += 12;

                int shown = Mth.clamp((int) ((now - openedAt - 250L) / 1000.0F * CHARS_PER_SECOND), 0, speech.length());
                List<FormattedCharSequence> lines = font.split(Component.literal(speech.substring(0, shown)), tw);
                for (FormattedCharSequence line : lines) {
                    g.drawString(font, line, tx, textY, UiUtil.withAlpha(0xFF000000 | theme.text(), fade), false);
                    textY += 9;
                }
            }

            Component note = Component.translatable("screen.heavenhell.status.note");
            int noteY = y + PH - 12 - font.split(note, tw).size() * 9;
            for (FormattedCharSequence line : font.split(note, tw)) {
                g.drawString(font, line, tx, noteY, UiUtil.withAlpha(0xFF000000 | theme.text(), fade * 0.65F), false);
                noteY += 9;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private int drawRow(GuiGraphics g, SystemTheme theme, String labelKey, Component value, int x, int y, float fade) {
        Component row = Component.empty()
                .append(Component.translatable(labelKey)
                        .withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(theme.accent() & 0xFFFFFF))))
                .append(Component.literal("  "))
                .append(value);
        g.drawString(font, row, x, y, UiUtil.withAlpha(0xFF000000 | theme.text(), fade), false);
        return y + 13;
    }

    private static Component stageName(int stage) {
        if (stage < 1) {
            return Component.translatable("stage.heavenhell.0");
        }
        return Component.translatable("stage.heavenhell." + Math.min(stage, 5));
    }
}
