package com.heavenhell.client.gui;

import com.heavenhell.client.ClientAwakeningState;
import com.heavenhell.client.ClientHoloChoice;
import com.heavenhell.config.HHConfig;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Overlay HUD del sistema: oscurecimiento pulsante de los bordes durante la secuencia del despertar,
 * destello final y ventanas [SISTEMA].
 */
public class SystemOverlay implements IGuiOverlay {

    private static final int VIGNETTE_STEPS = 22;

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        if (HHConfig.CLIENT.awakeningOverlayEnabled.get()) {
            if (ClientAwakeningState.isActive()) {
                renderVignette(graphics, screenWidth, screenHeight);
                renderLetterbox(graphics, screenWidth, screenHeight);
            }
            float flash = ClientAwakeningState.flashAlpha();
            if (flash > 0.0F) {
                int alpha = Mth.clamp((int) (flash * flash * 235.0F), 0, 255);
                graphics.fill(0, 0, screenWidth, screenHeight, (alpha << 24) | 0xF4F0FF);
            }
        }

        ClientHoloChoice.render(graphics, screenWidth, screenHeight, partialTick);
        SystemNotifications.render(graphics, screenWidth);
    }

    /** Barras de cine que se cierran poco a poco para marcar que algo importante está pasando. */
    private static void renderLetterbox(GuiGraphics graphics, int width, int height) {
        float progress = ClientAwakeningState.progress();
        float t = Mth.clamp((progress - 0.35F) / 0.25F, 0.0F, 1.0F);
        if (t <= 0.0F) {
            return;
        }
        float eased = t * t * (3.0F - 2.0F * t);
        int bar = (int) (height * 0.085F * eased);
        if (bar > 0) {
            graphics.fill(0, 0, width, bar, 0xFF000000);
            graphics.fill(0, height - bar, width, height, 0xFF000000);
        }
    }

    private static void renderVignette(GuiGraphics graphics, int width, int height) {
        float progress = ClientAwakeningState.progress();

        // Latido: se acelera conforme avanza la secuencia.
        double seconds = Util.getMillis() / 1000.0D;
        double speed = 3.0D + progress * 7.0D;
        float pulse = 0.5F + 0.5F * (float) Math.sin(seconds * speed);

        float strength = (0.20F + 0.65F * progress) * (0.70F + 0.30F * pulse);
        int color = UiUtil.lerpColor(0xFF3A0F6B, 0xFF8E0A1A, progress);

        int thickness = Math.max(width, height) / 5;
        for (int i = 0; i < VIGNETTE_STEPS; i++) {
            float falloff = 1.0F - (float) i / VIGNETTE_STEPS;
            int a = Mth.clamp((int) (255.0F * strength * falloff * falloff * 0.55F), 0, 255);
            if (a <= 0) {
                continue;
            }
            int c = (a << 24) | (color & 0x00FFFFFF);
            int step = thickness / VIGNETTE_STEPS + 1;
            int offset = i * step;
            // arriba, abajo, izquierda, derecha
            graphics.fill(0, offset, width, offset + step, c);
            graphics.fill(0, height - offset - step, width, height - offset, c);
            graphics.fill(offset, 0, offset + step, height, c);
            graphics.fill(width - offset - step, 0, width - offset, height, c);
        }
    }
}
