package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.BloodLanceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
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
 * Modelo de la lanza de sangre, armado con cajas (estilo vanilla): asta, collar, punta escalonada, púas y aletas.
 * Mientras se forma crece desde la cola hacia la punta y gira sobre su eje; al volar queda completa.
 */
public class BloodLanceRenderer extends EntityRenderer<BloodLanceEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/blood_lance.png");

    // Teselas de color de la textura 16x16 (4x4 píxeles cada una): {columna, fila}
    private static final int[] BASE = {0, 0};
    private static final int[] MID = {1, 0};
    private static final int[] BRIGHT = {2, 0};
    private static final int[] WET = {3, 0};
    private static final int[] DARK = {0, 1};
    private static final int[] BLACK = {1, 1};
    private static final int[] BARB = {2, 1};
    private static final int[] CORE = {3, 1};

    public BloodLanceRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodLanceEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(BloodLanceEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        float form = entity.isFlying() ? 1.0F : Mth.clamp(age / BloodLanceEntity.FORM_TICKS, 0.0F, 1.0F);
        float eased = form * form * (3.0F - 2.0F * form);

        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(age * (entity.isFlying() ? 40.0F : 26.0F)));

        // Crece de la cola a la punta: se escala en Z con el origen en la cola.
        float length = 0.25F + 0.75F * eased;
        float thick = 0.4F + 0.6F * eased;
        pose.translate(0.0D, 0.0D, -0.9D * length);
        pose.scale(thick, thick, length);

        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f n = last.normal();

        VertexConsumer solid = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        int a = 255;
        // asta
        box(solid, m, n, -0.035F, -0.035F, 0.0F, 0.035F, 0.035F, 1.4F, BRIGHT, BASE, DARK, a);
        // vetas más claras sobre el asta (da aspecto de sangre densa y húmeda)
        box(solid, m, n, -0.015F, 0.030F, 0.2F, 0.015F, 0.040F, 1.2F, WET, WET, WET, a);
        // aletas de cola
        box(solid, m, n, -0.10F, -0.012F, 0.0F, 0.10F, 0.012F, 0.22F, MID, DARK, DARK, a);
        box(solid, m, n, -0.012F, -0.10F, 0.0F, 0.012F, 0.10F, 0.22F, MID, DARK, DARK, a);
        // collar oscuro y puntas
        box(solid, m, n, -0.075F, -0.075F, 1.40F, 0.075F, 0.075F, 1.50F, BLACK, DARK, BLACK, a);
        // punta escalonada
        box(solid, m, n, -0.060F, -0.060F, 1.50F, 0.060F, 0.060F, 1.68F, BRIGHT, MID, BASE, a);
        box(solid, m, n, -0.042F, -0.042F, 1.68F, 0.042F, 0.042F, 1.84F, WET, BRIGHT, MID, a);
        box(solid, m, n, -0.022F, -0.022F, 1.84F, 0.022F, 0.022F, 1.96F, CORE, WET, BRIGHT, a);
        // púas laterales
        box(solid, m, n, 0.060F, -0.015F, 1.50F, 0.115F, 0.015F, 1.60F, BARB, BARB, BARB, a);
        box(solid, m, n, -0.115F, -0.015F, 1.50F, -0.060F, 0.015F, 1.60F, BARB, BARB, BARB, a);
        box(solid, m, n, -0.015F, 0.060F, 1.50F, 0.015F, 0.115F, 1.60F, BARB, BARB, BARB, a);
        box(solid, m, n, -0.015F, -0.115F, 1.50F, 0.015F, -0.060F, 1.60F, BARB, BARB, BARB, a);

        // Resplandor húmedo: una capa translúcida más gruesa alrededor del asta y la punta.
        VertexConsumer glow = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        float pulse = 0.55F + 0.45F * Mth.sin(age * 0.5F);
        int ga = (int) (60.0F * eased * pulse) + 20;
        box(glow, m, n, -0.075F, -0.075F, 0.1F, 0.075F, 0.075F, 1.5F, BRIGHT, BRIGHT, BRIGHT, ga);
        box(glow, m, n, -0.09F, -0.09F, 1.45F, 0.09F, 0.09F, 1.98F, CORE, CORE, CORE, ga);

        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    private static float u(int[] tile) {
        return (tile[0] * 4 + 2) / 16.0F;
    }

    private static float v(int[] tile) {
        return (tile[1] * 4 + 2) / 16.0F;
    }

    /** Caja con color plano por cara: arriba, lados y abajo tienen teselas distintas para dar volumen. */
    private static void box(VertexConsumer c, Matrix4f m, Matrix3f n, float x0, float y0, float z0, float x1, float y1,
                            float z1, int[] top, int[] side, int[] bottom, int alpha) {
        // +Y
        face(c, m, n, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, top, alpha);
        // -Y
        face(c, m, n, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, bottom, alpha);
        // +X
        face(c, m, n, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0, side, alpha);
        // -X
        face(c, m, n, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0, side, alpha);
        // +Z
        face(c, m, n, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, 0, 0, 1, side, alpha);
        // -Z
        face(c, m, n, x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, 0, 0, -1, side, alpha);
    }

    private static void face(VertexConsumer c, Matrix4f m, Matrix3f n,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz, int[] tile, int alpha) {
        vertex(c, m, n, ax, ay, az, nx, ny, nz, tile, alpha);
        vertex(c, m, n, bx, by, bz, nx, ny, nz, tile, alpha);
        vertex(c, m, n, cx, cy, cz, nx, ny, nz, tile, alpha);
        vertex(c, m, n, dx, dy, dz, nx, ny, nz, tile, alpha);
        // cara trasera (por si el renderizado descarta las caras que miran hacia atrás)
        vertex(c, m, n, dx, dy, dz, -nx, -ny, -nz, tile, alpha);
        vertex(c, m, n, cx, cy, cz, -nx, -ny, -nz, tile, alpha);
        vertex(c, m, n, bx, by, bz, -nx, -ny, -nz, tile, alpha);
        vertex(c, m, n, ax, ay, az, -nx, -ny, -nz, tile, alpha);
    }

    private static void vertex(VertexConsumer c, Matrix4f m, Matrix3f n, float x, float y, float z,
                               float nx, float ny, float nz, int[] tile, int alpha) {
        c.vertex(m, x, y, z)
                .color(255, 255, 255, alpha)
                .uv(u(tile), v(tile))
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(n, nx, ny, nz)
                .endVertex();
    }
}
