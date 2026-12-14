package com.heavenhell.client.gui;

import com.mojang.math.Axis;
import com.heavenhell.skill.SpellSchool;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Random;

/** Líneas de velocidad que irradian desde el centro de la pantalla al lanzar una habilidad (efecto de viñeta). */
public final class ScreenFx {

    private static long startedAt;
    private static long duration;
    private static SpellSchool school = SpellSchool.BLOOD;

    private ScreenFx() {
    }

    public static void trigger(SpellSchool s, long millis) {
        school = s;
        startedAt = Util.getMillis();
        duration = millis;
    }

    public static void render(GuiGraphics g, int width, int height) {
        long age = Util.getMillis() - startedAt;
        if (duration <= 0 || age >= duration) {
            return;
        }
        float t = age / (float) duration;
        float envelope = (float) Math.sin(Math.PI * Math.min(1.0F, t * 1.15F)) * (1.0F - t * 0.35F);
        int cx = width / 2;
        int cy = height / 2;
        // Las líneas parpadean cada ~70 ms para que se sientan dibujadas a mano.
        Random random = new Random(age / 70L * 7919L + 13L);
        int base = school == SpellSchool.HOLY ? 0xFFF3E2A6 : school == SpellSchool.SHADOW ? 0xFFC9C0F0 : 0xFFFF7F8A;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0.0F);
        for (int i = 0; i < 38; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2.0D);
            float inner = height * (0.30F + random.nextFloat() * 0.12F);
            float length = height * (0.10F + random.nextFloat() * 0.34F);
            int thick = random.nextInt(5) == 0 ? 2 : 1;
            float a = envelope * (0.25F + 0.45F * random.nextFloat());
            int color = UiUtil.withAlpha(base, Math.max(0.03F, a));
            g.pose().pushPose();
            g.pose().mulPose(Axis.ZP.rotation(angle));
            g.fill((int) inner, 0, (int) (inner + length), thick, color);
            g.pose().popPose();
        }
        g.pose().popPose();
        // Bordes teñidos con el color de la escuela.
        int tint = UiUtil.withAlpha(base & 0xFFFFFF | 0xFF000000, 0.16F * envelope);
        g.fillGradient(0, 0, width, height / 6, tint, 0x00000000);
        g.fillGradient(0, height - height / 6, width, height, 0x00000000, tint);
    }
}
