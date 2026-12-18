package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.model.BloodLanceModel;
import com.heavenhell.client.model.ModModelLayers;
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
import org.joml.Matrix4f;

/**
 * Lanza de sangre: sólo dibuja el cuerpo (modelo 3D con textura propia) y la gota que se estira hasta ser lanza.
 * Todo lo demás —nubes, gotas, esquirlas, la sangre que sube del suelo— son partículas propias que genera
 * BloodFxClient, porque la sangre de verdad tiene volumen y cae; no es una línea de luz.
 */
public class BloodLanceRenderer extends EntityRenderer<BloodLanceEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/blood_lance.png");
    private static final ResourceLocation GLOW = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/blood_lance_glow.png");
    private static final float TAU = (float) (Math.PI * 2.0D);

    private final BloodLanceModel model;

    public BloodLanceRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new BloodLanceModel(context.bakeLayer(ModModelLayers.BLOOD_LANCE));
    }

    @Override
    public ResourceLocation getTextureLocation(BloodLanceEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(BloodLanceEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(BloodLanceEntity e, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = e.tickCount + partialTick;
        boolean flying = e.isFlying();
        float charge = e.getCharge();
        float g = flying ? 1.0F : ease(age / 10.0F);
        float yaw = Mth.rotLerp(partialTick, e.yRotO, e.getYRot());
        float pitch = Mth.lerp(partialTick, e.xRotO, e.getXRot());
        float size = flying ? 0.7F + 0.65F * charge : (0.55F + 0.35F * charge) * (0.3F + 0.7F * g);
        float seed = (e.getId() * 0.6180339F) % 7.0F;

        pose.pushPose();

        // ---- la gota que se estira hasta ser lanza
        if (g < 1.0F) {
            VertexConsumer solid = buffer.getBuffer(HHRenderTypes.AURA_SOLID);
            orb(solid, pose.last().pose(), 0.30F * (1.0F - g) + 0.02F, age, seed);
        }

        // ---- el modelo
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        float spin = flying ? age * 9.0F : 4.0F * Mth.sin(age * 0.3F);
        pose.mulPose(Axis.ZP.rotationDegrees(spin));
        float rad = Mth.lerp(g, 0.25F, 1.0F);
        float zs = 0.10F + 0.90F * g;
        pose.scale(-size * rad, -size * rad, size * zs);
        int lit = LightTexture.pack(Math.max(LightTexture.block(light), 9), LightTexture.sky(light));
        model.setupAnim(e, 0.0F, flying ? 1.0F : 0.0F, age, 0.0F, 0.0F);
        model.renderToBuffer(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), lit, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        // El interior de las grietas late más fuerte cuanto más cargada está.
        float pulse = 0.55F + 0.45F * Mth.sin(age * 0.5F);
        float gl = (0.30F + 0.70F * charge) * (0.7F + 0.3F * pulse);
        model.renderToBuffer(pose, buffer.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY, gl, gl, gl, 1.0F);
        pose.popPose();

        pose.popPose();
    }

    /** Gota de sangre brillante: esfera que tiembla, sombreada a mano con un brillo especular. */
    private static void orb(VertexConsumer c, Matrix4f m, float r, float age, float seed) {
        int lat = 9;
        int lon = 14;
        float lx = -0.45F;
        float ly = 0.75F;
        float lz = -0.5F;
        for (int i = 0; i < lat; i++) {
            float a0 = (float) Math.PI * (i / (float) lat - 0.5F);
            float a1 = (float) Math.PI * ((i + 1) / (float) lat - 0.5F);
            for (int j = 0; j < lon; j++) {
                float b0 = TAU * j / lon;
                float b1 = TAU * (j + 1) / lon;
                float[][] q = {{a0, b0}, {a1, b0}, {a1, b1}, {a0, b1}};
                for (float[] v : q) {
                    float nx = Mth.cos(v[0]) * Mth.cos(v[1]);
                    float ny = Mth.sin(v[0]);
                    float nz = Mth.cos(v[0]) * Mth.sin(v[1]);
                    float wob = 1.0F + 0.1F * Mth.sin(v[1] * 3.0F + age * 0.7F + seed) * Mth.cos(v[0] * 2.0F + age * 0.5F);
                    float diff = Math.max(0.0F, nx * lx + ny * ly + nz * lz) * 0.9F;
                    float spec = (float) Math.pow(Math.max(0.0F, nx * -0.3F + ny * 0.7F + nz * -0.65F), 18.0D) * 0.75F;
                    float rr = 0.20F + 0.65F * diff + spec;
                    float gg = 0.012F + 0.10F * diff + spec * 0.55F;
                    float bb = 0.03F + 0.12F * diff + spec * 0.6F;
                    c.vertex(m, nx * r * wob, ny * r * wob, nz * r * wob).color(Mth.clamp(rr, 0.0F, 1.0F), Mth.clamp(gg, 0.0F, 1.0F), Mth.clamp(bb, 0.0F, 1.0F), 1.0F).endVertex();
                }
            }
        }
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
