package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.RiftPortalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Un tajo vertical irregular: un núcleo oscuro (o claro), dos bordes de luz aditiva que tiemblan
 * y grietas finas que salen hacia los costados.
 */
public class RiftPortalRenderer extends EntityRenderer<RiftPortalEntity> {

    private static final ResourceLocation WHITE = new ResourceLocation(HeavenHellMod.MODID, "textures/vfx/white.png");
    private static final int SEGMENTS = 14;
    private static final float HEIGHT = 3.2F;

    public RiftPortalRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RiftPortalEntity portal, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = portal.tickCount + partial;
        float open = Mth.clamp(age / RiftPortalEntity.OPEN_TICKS, 0.0F, 1.0F);
        open = 1.0F - (1.0F - open) * (1.0F - open) * (1.0F - open);
        boolean dark = portal.showsDarkness();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - this.entityRenderDispatcher.camera.getYRot()));

        float[] left = new float[SEGMENTS + 1];
        float[] right = new float[SEGMENTS + 1];
        float[] ys = new float[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            float t = i / (float) SEGMENTS;
            float belly = Mth.sin(t * Mth.PI) * 0.62F * open;
            float center = (noise(i, 7) - 0.5F) * 0.3F;
            float shake = Mth.sin(age * 0.23F + i * 1.7F) * 0.035F;
            left[i] = center - belly * (0.65F + noise(i, 1) * 0.7F) + shake;
            right[i] = center + belly * (0.65F + noise(i, 2) * 0.7F) - shake;
            ys[i] = 0.05F + t * HEIGHT * (0.3F + 0.7F * open);
        }

        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();

        VertexConsumer core = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        int[] c = dark ? new int[]{14, 2, 18, 245} : new int[]{255, 248, 222, 235};
        for (int i = 0; i < SEGMENTS; i++) {
            solid(core, matrix, normal, left[i], ys[i], c);
            solid(core, matrix, normal, right[i], ys[i], c);
            solid(core, matrix, normal, right[i + 1], ys[i + 1], c);
            solid(core, matrix, normal, left[i + 1], ys[i + 1], c);
        }

        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        int[] inner = dark ? new int[]{255, 60, 90} : new int[]{255, 225, 130};
        int[] outer = dark ? new int[]{130, 20, 170} : new int[]{120, 190, 255};
        float pulse = 0.85F + 0.15F * Mth.sin(age * 0.15F);
        for (int i = 0; i < SEGMENTS; i++) {
            edge(glow, matrix, left[i], left[i + 1], ys[i], ys[i + 1], -0.09F, inner, (int) (230 * pulse));
            edge(glow, matrix, left[i], left[i + 1], ys[i], ys[i + 1], -0.34F, outer, (int) (110 * pulse));
            edge(glow, matrix, right[i], right[i + 1], ys[i], ys[i + 1], 0.09F, inner, (int) (230 * pulse));
            edge(glow, matrix, right[i], right[i + 1], ys[i], ys[i + 1], 0.34F, outer, (int) (110 * pulse));
        }
        // Grietas laterales, cada una con un quiebre.
        for (int k = 0; k < 7; k++) {
            int i = 2 + (k * 5) % (SEGMENTS - 3);
            float side = k % 2 == 0 ? -1.0F : 1.0F;
            float x0 = side < 0 ? left[i] : right[i];
            float reach = (0.35F + noise(k, 3) * 0.6F) * open;
            float x1 = x0 + side * reach * 0.6F;
            float y1 = ys[i] + (noise(k, 4) - 0.5F) * 0.5F;
            float x2 = x0 + side * reach;
            float y2 = y1 + (noise(k, 5) - 0.5F) * 0.5F;
            crack(glow, matrix, x0, ys[i], x1, y1, 0.035F, inner, (int) (200 * pulse));
            crack(glow, matrix, x1, y1, x2, y2, 0.018F, outer, (int) (170 * pulse));
        }
        pose.popPose();
        super.render(portal, yaw, partial, pose, buffers, light);
    }

    private static float noise(int i, int seed) {
        float v = Mth.sin(i * 12.9898F + seed * 78.233F) * 43758.547F;
        return v - Mth.floor(v);
    }

    private static void solid(VertexConsumer out, Matrix4f m, Matrix3f n, float x, float y, int[] c) {
        out.vertex(m, x, y, 0.0F).color(c[0], c[1], c[2], c[3]).uv(0.5F, 0.5F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, 0.0F, 0.0F, 1.0F).endVertex();
    }

    /** Franja de luz que se desvanece desde el borde hacia {@code width}; se dibuja por ambas caras. */
    private static void edge(VertexConsumer out, Matrix4f m, float x0, float x1, float y0, float y1, float width, int[] c, int alpha) {
        quad(out, m, c, alpha, 0, x0, y0, x0 + width, y0, x1 + width, y1, x1, y1);
    }

    private static void crack(VertexConsumer out, Matrix4f m, float x0, float y0, float x1, float y1, float w, int[] c, int alpha) {
        quad(out, m, c, alpha, alpha, x0, y0 - w, x0, y0 + w, x1, y1 + w * 0.4F, x1, y1 - w * 0.4F);
    }

    /** Los vértices 1 y 4 usan {@code alpha}; los 2 y 3, {@code far}. */
    private static void quad(VertexConsumer out, Matrix4f m, int[] c, int alpha, int far,
                             float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy) {
        float z = 0.01F;
        vertex(out, m, ax, ay, z, c, alpha);
        vertex(out, m, bx, by, z, c, far);
        vertex(out, m, cx, cy, z, c, far);
        vertex(out, m, dx, dy, z, c, alpha);
        vertex(out, m, dx, dy, z, c, alpha);
        vertex(out, m, cx, cy, z, c, far);
        vertex(out, m, bx, by, z, c, far);
        vertex(out, m, ax, ay, z, c, alpha);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, int[] c, int alpha) {
        out.vertex(m, x, y, z).color(c[0], c[1], c[2], alpha).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(RiftPortalEntity entity) {
        return WHITE;
    }
}
