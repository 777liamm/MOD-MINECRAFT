package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.BarrierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Paneles de panal con marcos sólidos: muro, domo de facetas, prisión con barrotes y prisma que gira. */
public class BarrierRenderer extends EntityRenderer<BarrierEntity> {

    private static final ResourceLocation PANEL = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/barrier.png");
    private static final ResourceLocation EDGE = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/barrier_edge.png");
    private static final int FILL = 0x6CE0D0;
    private static final int LINE = 0xC8FFF4;

    public BarrierRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(BarrierEntity entity) {
        return PANEL;
    }

    @Override
    public boolean shouldRender(BarrierEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(BarrierEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt;
        float grow = Math.min(1.0F, age / 7.0F);
        float pop = 1.0F + 0.14F * Mth.sin(grow * Mth.PI);
        float fade = e.isCharging() ? 1.0F : Mth.clamp((e.getLife() - age) / 20.0F, 0.0F, 1.0F);
        // parpadea cuando está por caerse
        if (e.getLife() - age < 30.0F && !e.isCharging() && Mth.sin(age * 1.4F) < -0.3F) {
            fade *= 0.55F;
        }
        float size = e.getSize();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        switch (e.getShape()) {
            case BarrierEntity.WALL -> {
                float h = 3.0F * grow * pop;
                pose.translate(0.0F, h * 0.5F, 0.0F);
                panel(pose, buffers, size * pop, h * 0.5F, age, fade);
            }
            case BarrierEntity.DOME -> dome(pose, buffers, size * grow * pop, age, fade);
            case BarrierEntity.CAGE -> cage(pose, buffers, size, 2.8F * grow * pop, age, fade);
            default -> prism(pose, buffers, size * grow * pop, age, fade);
        }
        pose.popPose();
    }

    /** Un panel con su marco, centrado, en el plano XY. */
    private static void panel(PoseStack pose, MultiBufferSource buffers, float hw, float hh, float age, float alpha) {
        VertexConsumer fill = buffers.getBuffer(RenderType.entityTranslucentEmissive(PANEL));
        Cubes.quad(pose, fill, new float[][]{{-hw, hh, 0}, {hw, hh, 0}, {hw, -hh, 0}, {-hw, -hh, 0}},
                hw * 1.3F, hh * 1.3F, FILL, alpha * (0.8F + 0.2F * Mth.sin(age * 0.2F)));
        VertexConsumer edge = buffers.getBuffer(RenderType.entityTranslucentEmissive(EDGE));
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(0.0F, hh * s, 0.0F);
            Cubes.box(pose, edge, hw + 0.05F, 0.04F, 0.05F, LINE, alpha);
            pose.popPose();
            pose.pushPose();
            pose.translate(hw * s, 0.0F, 0.0F);
            Cubes.box(pose, edge, 0.05F, hh, 0.05F, LINE, alpha);
            pose.popPose();
        }
    }

    private static void dome(PoseStack pose, MultiBufferSource buffers, float r, float age, float alpha) {
        int around = 14;
        int up = 4;
        VertexConsumer fill = buffers.getBuffer(RenderType.entityTranslucentEmissive(PANEL));
        for (int j = 0; j < up; j++) {
            for (int i = 0; i < around; i++) {
                Cubes.quad(pose, fill, new float[][]{point(r, i, j + 1, around, up), point(r, i + 1, j + 1, around, up),
                        point(r, i + 1, j, around, up), point(r, i, j, around, up)}, 1.0F, 1.0F, FILL, alpha * 0.65F);
            }
        }
        VertexConsumer edge = buffers.getBuffer(RenderType.entityTranslucentEmissive(EDGE));
        // aro del suelo y cuatro costillas que giran despacio
        for (int i = 0; i < 28; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 360.0F / 28.0F));
            pose.translate(0.0F, 0.04F, r);
            Cubes.box(pose, edge, r * 0.115F, 0.05F, 0.05F, LINE, alpha);
            pose.popPose();
        }
        for (int k = 0; k < 4; k++) {
            for (int j = 1; j <= 9; j++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(age * 1.2F + k * 90.0F));
                pose.mulPose(Axis.XP.rotationDegrees(-j * 10.0F));
                pose.translate(0.0F, 0.0F, r);
                Cubes.box(pose, edge, 0.03F, r * 0.085F, 0.03F, LINE, alpha * 0.9F);
                pose.popPose();
            }
        }
    }

    private static float[] point(float r, int i, int j, int around, int up) {
        float a = i * Mth.TWO_PI / around;
        float b = j * Mth.HALF_PI / up;
        return new float[]{r * Mth.cos(b) * Mth.sin(a), r * Mth.sin(b), r * Mth.cos(b) * Mth.cos(a)};
    }

    private static void cage(PoseStack pose, MultiBufferSource buffers, float half, float h, float age, float alpha) {
        for (int k = 0; k < 4; k++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(k * 90.0F));
            pose.translate(0.0F, h * 0.5F, half);
            panel(pose, buffers, half, h * 0.5F, age, alpha * 0.75F);
            VertexConsumer edge = buffers.getBuffer(RenderType.entityTranslucentEmissive(EDGE));
            for (int i = -1; i <= 1; i++) {
                pose.pushPose();
                pose.translate(i * half * 0.5F, 0.0F, 0.0F);
                Cubes.box(pose, edge, 0.025F, h * 0.5F, 0.025F, LINE, alpha);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0.0F, h, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        panel(pose, buffers, half, half, age, alpha * 0.75F);
        pose.popPose();
    }

    private static void prism(PoseStack pose, MultiBufferSource buffers, float r, float age, float alpha) {
        pose.translate(0.0F, 1.1F + 0.06F * Mth.sin(age * 0.15F), 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(age * 6.0F));
        for (int k = 0; k < 3; k++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(k * 120.0F));
            pose.translate(0.0F, 0.0F, r * 0.5F);
            panel(pose, buffers, r * 0.866F, 0.9F, age, alpha);
            pose.popPose();
        }
    }
}
