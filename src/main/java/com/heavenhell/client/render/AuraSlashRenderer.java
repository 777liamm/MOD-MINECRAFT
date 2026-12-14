package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.AuraSlashEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Corte de aura dibujado como geometría propia (sin textura): una media luna de energía con borde delantero
 * blanco incandescente, cuerpo que se oscurece hacia atrás y puntas que se arrastran. Detrás de ella quedan
 * imágenes residuales que dan sensación de velocidad y de masa. Crece a medida que recorre su camino.
 */
public class AuraSlashRenderer extends EntityRenderer<AuraSlashEntity> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HeavenHellMod.MODID, "textures/entity/aura_slash_dark.png");

    private static final int SEG = 44;
    private static final float THETA_MAX = 1.15F;

    // Filas a lo ancho del tajo: {v (0 = borde delantero, 1 = borde trasero), h (desplazamiento hacia afuera), r, g, b, a}
    private static final float[][] DARK_BODY = {
            {0.00F, 0.00F, 0.94F, 0.90F, 1.00F, 1.00F},
            {0.10F, 0.00F, 0.58F, 0.42F, 0.92F, 0.96F},
            {0.45F, 0.00F, 0.18F, 0.10F, 0.38F, 0.90F},
            {1.00F, 0.00F, 0.05F, 0.02F, 0.10F, 0.00F}};
    private static final float[][] DARK_GLOW = {
            {0.00F, 0.55F, 0.52F, 0.32F, 0.95F, 0.00F},
            {0.00F, 0.00F, 0.66F, 0.46F, 1.00F, 0.80F},
            {0.30F, 0.00F, 0.42F, 0.26F, 0.84F, 0.30F},
            {0.80F, 0.00F, 0.22F, 0.10F, 0.55F, 0.00F}};
    private static final float[][] LIGHT_BODY = {
            {0.00F, 0.00F, 1.00F, 1.00F, 0.96F, 1.00F},
            {0.10F, 0.00F, 1.00F, 0.90F, 0.58F, 0.96F},
            {0.45F, 0.00F, 1.00F, 0.74F, 0.28F, 0.60F},
            {1.00F, 0.00F, 1.00F, 0.78F, 0.36F, 0.00F}};
    private static final float[][] LIGHT_GLOW = {
            {0.00F, 0.55F, 1.00F, 0.86F, 0.46F, 0.00F},
            {0.00F, 0.00F, 1.00F, 0.92F, 0.60F, 0.80F},
            {0.30F, 0.00F, 1.00F, 0.78F, 0.36F, 0.30F},
            {0.80F, 0.00F, 1.00F, 0.70F, 0.26F, 0.00F}};
    private static final float[][] CORE = {
            {0.00F, 0.07F, 1.0F, 1.0F, 1.0F, 0.00F},
            {0.00F, 0.00F, 1.0F, 1.0F, 1.0F, 1.00F},
            {0.07F, 0.00F, 1.0F, 1.0F, 1.0F, 0.00F}};

    public AuraSlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AuraSlashEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(AuraSlashEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return true;
    }

    @Override
    public void render(AuraSlashEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        float life = Math.max(1.0F, entity.getLifeTicks());
        float progress = Mth.clamp(age / life, 0.0F, 1.0F);
        float reveal = Mth.clamp(age / 3.5F, 0.0F, 1.0F);
        reveal = 0.16F + 0.84F * (reveal * (2.0F - reveal));
        float scale = entity.getBaseScale() * (0.75F + 0.85F * progress);
        float fade = Mth.clamp((1.0F - progress) / 0.22F, 0.0F, 1.0F) * Mth.clamp(age / 1.2F, 0.0F, 1.0F);
        if (fade <= 0.01F) {
            return;
        }
        boolean light = entity.getVariant() == AuraSlashEntity.LIGHT;

        pose.pushPose();
        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(entity.getRoll()));
        Matrix4f m = pose.last().pose();

        // Cuerpo con masa (translúcido normal), después el brillo aditivo y las imágenes residuales.
        VertexConsumer body = buffer.getBuffer(HHRenderTypes.AURA_BODY);
        band(body, m, light ? LIGHT_BODY : DARK_BODY, scale, reveal, 0.0F, fade * 0.95F);

        VertexConsumer add = buffer.getBuffer(HHRenderTypes.AURA_ADD);
        band(add, m, light ? LIGHT_GLOW : DARK_GLOW, scale, reveal, 0.0F, fade);
        band(add, m, CORE, scale, reveal, 0.0F, fade);
        for (int k = 1; k <= 3; k++) {
            float k2 = k;
            band(add, m, light ? LIGHT_GLOW : DARK_GLOW, scale * (1.0F - 0.05F * k2), reveal,
                    -k2 * 0.95F * scale * 0.7F, fade * (float) Math.pow(0.5D, k2));
        }
        pose.popPose();
    }

    /** Una banda de la media luna: SEG tramos a lo largo del arco y una fila de vértices por cada fila de la tabla. */
    private static void band(VertexConsumer c, Matrix4f m, float[][] rows, float scale, float reveal, float zOffset, float alphaMul) {
        float radius = 2.3F * scale;
        float thick = 0.62F * scale;
        float depth = 1.25F * scale;
        float[][][] pts = new float[SEG + 1][rows.length][3];
        for (int i = 0; i <= SEG; i++) {
            float si = -1.0F + 2.0F * i / SEG;
            float theta = si * reveal * THETA_MAX;
            float ox = radius * Mth.sin(theta);
            float oy = radius * (Mth.cos(theta) - 1.0F) + radius * 0.30F;
            float nx = Mth.sin(theta);
            float ny = Mth.cos(theta);
            float t = thick * (float) Math.pow(Math.max(0.0F, 1.0F - si * si), 0.8D);
            float oz = -depth * si * si * reveal + zOffset;
            for (int j = 0; j < rows.length; j++) {
                float off = rows[j][1] * scale - t * rows[j][0];
                pts[i][j][0] = ox + nx * off;
                pts[i][j][1] = oy + ny * off;
                pts[i][j][2] = oz;
            }
        }
        for (int i = 0; i < SEG; i++) {
            for (int j = 0; j < rows.length - 1; j++) {
                v(c, m, pts[i][j], rows[j], alphaMul);
                v(c, m, pts[i + 1][j], rows[j], alphaMul);
                v(c, m, pts[i + 1][j + 1], rows[j + 1], alphaMul);
                v(c, m, pts[i][j + 1], rows[j + 1], alphaMul);
            }
        }
    }

    private static void v(VertexConsumer c, Matrix4f m, float[] p, float[] row, float alphaMul) {
        c.vertex(m, p[0], p[1], p[2]).color(row[2], row[3], row[4], Mth.clamp(row[5] * alphaMul, 0.0F, 1.0F)).endVertex();
    }
}
