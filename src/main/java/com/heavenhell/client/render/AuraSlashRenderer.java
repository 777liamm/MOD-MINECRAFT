package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.AuraSlashEntity;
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

/** Dibuja el corte de aura como una media luna de píxeles, luminosa y de doble cara (estilo vanilla). */
public class AuraSlashRenderer extends EntityRenderer<AuraSlashEntity> {

    private static final ResourceLocation DARK = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/aura_slash_dark.png");
    private static final ResourceLocation LIGHT = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/aura_slash_light.png");

    public AuraSlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AuraSlashEntity entity) {
        return entity.getVariant() == AuraSlashEntity.LIGHT ? LIGHT : DARK;
    }

    @Override
    public void render(AuraSlashEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        pose.pushPose();
        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(entity.getRoll()));

        float scale = entity.getSlashScale();
        // El tajo se despliega: nace delgado en el arco de la espada y se abre en sus primeros ticks.
        float grow = Mth.clamp((entity.tickCount + partialTick) / 4.0F, 0.0F, 1.0F);
        grow = 0.3F + 0.7F * grow * (2.0F - grow);
        float halfWidth = 1.6F * scale * grow;
        float halfHeight = 1.0F * scale * (0.45F + 0.55F * grow);
        float alpha = 0.85F + 0.15F * Mth.sin((entity.tickCount + partialTick) * 0.9F);
        int a = Mth.clamp((int) (alpha * 255.0F), 0, 255);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(entity)));
        PoseStack.Pose last = pose.last();
        Matrix4f matrix = last.pose();
        Matrix3f normal = last.normal();
        // Cara delantera y trasera, para no depender del culling.
        quad(consumer, matrix, normal, halfWidth, halfHeight, a, 1.0F);
        quad(consumer, matrix, normal, halfWidth, halfHeight, a, -1.0F);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    private static void quad(VertexConsumer c, Matrix4f m, Matrix3f n, float hw, float hh, int alpha, float side) {
        if (side > 0.0F) {
            vertex(c, m, n, -hw, -hh, 0.0F, 1.0F, alpha, side);
            vertex(c, m, n, hw, -hh, 1.0F, 1.0F, alpha, side);
            vertex(c, m, n, hw, hh, 1.0F, 0.0F, alpha, side);
            vertex(c, m, n, -hw, hh, 0.0F, 0.0F, alpha, side);
        } else {
            vertex(c, m, n, -hw, hh, 0.0F, 0.0F, alpha, side);
            vertex(c, m, n, hw, hh, 1.0F, 0.0F, alpha, side);
            vertex(c, m, n, hw, -hh, 1.0F, 1.0F, alpha, side);
            vertex(c, m, n, -hw, -hh, 0.0F, 1.0F, alpha, side);
        }
    }

    private static void vertex(VertexConsumer c, Matrix4f m, Matrix3f n, float x, float y, float u, float v, int alpha, float side) {
        c.vertex(m, x, y, 0.0F)
                .color(255, 255, 255, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(n, 0.0F, 0.0F, side)
                .endVertex();
    }
}
