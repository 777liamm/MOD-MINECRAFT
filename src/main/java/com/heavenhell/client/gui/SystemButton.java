package com.heavenhell.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Botón con el aspecto de las ventanas [SISTEMA]. */
public class SystemButton extends Button {

    private final SystemTheme theme;

    public SystemButton(int x, int y, int width, int height, Component message, OnPress onPress, SystemTheme theme) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.theme = theme;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isHoveredOrFocused();
        int x = getX();
        int y = getY();
        int bg = hovered ? theme.buttonHover() : theme.buttonBg();

        graphics.fillGradient(x, y, x + width, y + height, bg, UiUtil.lerpColor(bg, 0xFF000000, 0.25F));
        UiUtil.outline(graphics, x, y, width, height, hovered ? theme.glow() : UiUtil.withAlpha(theme.border(), 0.9F));

        int textColor = active ? (hovered ? theme.buttonTextHover() : theme.buttonText()) : 0xFF77777F;
        graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(), x + width / 2, y + (height - 8) / 2, textColor);
    }
}
