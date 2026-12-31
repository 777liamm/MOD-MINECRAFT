package com.heavenhell.client.gui;

import com.heavenhell.config.HHConfig;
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
 * Cada tipo usa el diseño de su facción.
 */
public final class SystemNotifications {

    private static final int WIDTH = 150;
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
        QUEUE.add(new Entry(style, title, body));
    }

    public static void clear() {
        QUEUE.clear();
    }

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        if (QUEUE.isEmpty()) {
            return;
        }

        Font font = Minecraft.getInstance().font;
        long now = Util.getMillis();
        long duration = HHConfig.CLIENT.notificationSeconds.get() * 1000L;
        int maxVisible = Math.min(3, HHConfig.CLIENT.maxVisibleNotifications.get());
        float scale = SysUi.hudScale();

        graphics.pose().pushPose();
        graphics.pose().translate(screenWidth - 14.0F * scale, 10.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        int y = 0;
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
            float slide = Mth.clamp(age / (float) SLIDE_IN_MS, 0.0F, 1.0F);
            float eased = 1.0F - (1.0F - slide) * (1.0F - slide) * (1.0F - slide);
            float alpha = age > duration - FADE_OUT_MS ? Mth.clamp((duration - age) / (float) FADE_OUT_MS, 0.0F, 1.0F) : 1.0F;
            alpha *= Math.max(eased, 0.05F);
            int textWidth = WIDTH - 14;

            List<FormattedCharSequence> titleLines = font.split(entry.title, textWidth);
            List<FormattedCharSequence> bodyLines = entry.body.getString().isEmpty() ? List.of() : font.split(entry.body, textWidth);

            int height = 12 + titleLines.size() * 10 + (bodyLines.isEmpty() ? 0 : 5 + bodyLines.size() * 9);
            int x = -WIDTH + (int) ((1.0F - eased) * 30.0F);
            int accent = 0xFF000000 | theme.title();
            SysUi.window(graphics, x, y, WIDTH, height, accent, alpha);

            int textY = y + 7;
            if (alpha > 0.06F) {
                for (FormattedCharSequence line : titleLines) {
                    graphics.drawString(font, line, x + (WIDTH - font.width(line)) / 2, textY, UiUtil.withAlpha(accent, alpha), true);
                    textY += 10;
                }
                if (!bodyLines.isEmpty()) {
                    graphics.fill(x + 14, textY, x + WIDTH - 14, textY + 1, UiUtil.withAlpha(accent, alpha * 0.4F));
                    textY += 5;
                }
                for (FormattedCharSequence line : bodyLines) {
                    graphics.drawString(font, line, x + (WIDTH - font.width(line)) / 2, textY, UiUtil.withAlpha(SysUi.TEXT, alpha), true);
                    textY += 9;
                }
            }

            y += height + 7;
            shown++;
        }
        graphics.pose().popPose();
    }
}
