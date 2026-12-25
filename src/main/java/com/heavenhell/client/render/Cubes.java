package com.heavenhell.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Cajas y planos texturados a plena luz, para los hechizos de los despertados. */
final class Cubes {

    private Cubes() {
    }

    static void quad(PoseStack pose, VertexConsumer buffer, float[][] p, float u, float v, int color, float alpha) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        int a = Math.max(0, Math.min(255, (int) (alpha * 255.0F)));
        float[][] uv = {{0, 0}, {u, 0}, {u, v}, {0, v}};
        for (int i = 0; i < 4; i++) {
            buffer.vertex(m, p[i][0], p[i][1], p[i][2]).color(r, g, b, a).uv(uv[i][0], uv[i][1])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
        }
    }

    /** Caja centrada en el origen con medias medidas hx, hy, hz. */
    static void box(PoseStack pose, VertexConsumer buffer, float hx, float hy, float hz, int color, float alpha) {
        float[][][] faces = {
                {{-hx, hy, hz}, {hx, hy, hz}, {hx, -hy, hz}, {-hx, -hy, hz}},
                {{hx, hy, -hz}, {-hx, hy, -hz}, {-hx, -hy, -hz}, {hx, -hy, -hz}},
                {{hx, hy, hz}, {hx, hy, -hz}, {hx, -hy, -hz}, {hx, -hy, hz}},
                {{-hx, hy, -hz}, {-hx, hy, hz}, {-hx, -hy, hz}, {-hx, -hy, -hz}},
                {{-hx, hy, -hz}, {hx, hy, -hz}, {hx, hy, hz}, {-hx, hy, hz}},
                {{-hx, -hy, hz}, {hx, -hy, hz}, {hx, -hy, -hz}, {-hx, -hy, -hz}}};
        for (float[][] face : faces) {
            quad(pose, buffer, face, 1.0F, 1.0F, color, alpha);
        }
    }
}
