package com.heavenhell.client.gui;

import com.heavenhell.config.HHConfig;
import com.heavenhell.network.NotificationStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Cola y dibujo de las ventanas [SISTEMA] (esquina superior derecha).
 * Cada tipo usa el diseño de su facción; los mensajes amistosos del sistema llevan avatar.
 */
public final class SystemNotifications {

    private static final int PANEL_WIDTH = 210;
    private static final int MARGIN = 10;
    private static final long SLIDE_IN_MS = 350L;
    private static final long FADE_OUT_MS = 450L;

    private static final class Entry {
        final int style;
        final Component title;
        final Component body;
        long shownAt = -1L;

        Entry(int style, Component title, Component body) {
            this.style = style;
            this.title = title;
            this.body = body;
        }
    }

    private static final List<Entry> QUEUE = new ArrayList<>();

    private SystemNotifications() {
    }

    public static void push(int style, Component title, Component body) {
        if (!HHConfig.CLIENT.notificationsEnabled.get()) {
            return;
        }
        if (NotificationStyle.isVoice(style) && !HHConfig.CLIENT.voiceEnabled.get()) {
            return;
        }
        QUEUE.add(new Entry(style, title, body));
    }

    public static void clear() {
        QUEUE.clear();
    }

    public static void render(GuiGraphics graphics, int screenWidth) {
        if (QUEUE.isEmpty()) {
            return;
        }

        Font font = Minecraft.getInstance().font;
        long now = Util.getMillis();
        long duration = HHConfig.CLIENT.notificationSeconds.get() * 1000L;
        int maxVisible = HHConfig.CLIENT.maxVisibleNotifications.get();
        int width = Math.min(PANEL_WIDTH, screenWidth / 2);

        int y = MARGIN;
        int shown = 0;
        Iterator<Entry> iterator = QUEUE.iterator();
        while (iterator.hasNext() && shown < maxVisible) {
            Entry entry = iterator.next();
            if (entry.shownAt < 0L) {
                entry.shownAt = now;
            }
            long age = now - entry.shownAt;
            if (age > duration) {
                iterator.remove();
                continue;
            }

            SystemTheme theme = SystemTheme.forStyle(entry.style);
            boolean voice = NotificationStyle.isVoice(entry.style);
            boolean tech = theme.kind() == SystemTheme.Kind.NEUTRAL || theme.kind() == SystemTheme.Kind.WARNING;
            int gutter = voice ? 38 : (tech ? 28 : 14);
            int textWidth = width - gutter - 12;

            float slide = Mth.clamp(age / (float) SLIDE_IN_MS, 0.0F, 1.0F);
            float eased = 1.0F - (1.0F - slide) * (1.0F - slide) * (1.0F - slide);
            float alpha = age > duration - FADE_OUT_MS ? Mth.clamp((duration - age) / (float) FADE_OUT_MS, 0.0F, 1.0F) : 1.0F;
            alpha *= Math.max(eased, 0.05F);

            List<FormattedCharSequence> titleLines = font.split(entry.title.copy().withStyle(ChatFormatting.BOLD), textWidth);
            List<FormattedCharSequence> bodyLines = entry.body.getString().isEmpty() ? List.of() : font.split(entry.body, textWidth);

            int textHeight = titleLines.size() * 10 + (bodyLines.isEmpty() ? 0 : 3 + bodyLines.size() * 9);
            int height = Math.max(voice ? 38 : 0, 16 + textHeight);
            int x = screenWidth - width - MARGIN + (int) ((1.0F - eased) * (width + MARGIN * 2));

            UiUtil.drawPanel(graphics, x, y, width, height, theme, alpha * 0.96F, 0.6F + 0.4F * Mth.sin(age / 250.0F));

            if (voice) {
                // Avatar del sistema (el emblema de su facción).
                UiUtil.drawTexture(graphics, UiUtil.emblemFor(theme), x + 8, y + (height - 24) / 2, 24, 24, 96, 96, alpha);
            } else if (tech) {
                // Icono de aviso: "!" dentro de un cuadrado, como en las ventanas de los manhwas.
                UiUtil.outline(graphics, x + 9, y + 8, 12, 12, UiUtil.withAlpha(theme.title(), alpha));
                if (alpha > 0.06F) {
                    graphics.drawCenteredString(font, "!", x + 15, y + 10, UiUtil.withAlpha(theme.title(), alpha));
                }
            }

            int titleColor = UiUtil.withAlpha(theme.title(), alpha);
            int bodyColor = UiUtil.withAlpha(theme.text(), alpha);
            int textY = y + (height - textHeight) / 2;
            if (alpha > 0.06F) {
                for (FormattedCharSequence line : titleLines) {
                    graphics.drawString(font, line, x + gutter, textY, titleColor, false);
                    textY += 10;
                }
                textY += 3;
                for (FormattedCharSequence line : bodyLines) {
                    graphics.drawString(font, line, x + gutter, textY, bodyColor, false);
                    textY += 9;
                }
            }

            y += height + 8;
            shown++;
        }
    }
}
