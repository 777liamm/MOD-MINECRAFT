package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.mob.ShadowSoldierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Soldado de sombra: silueta oscura con ojos que brillan. Sube del suelo al aparecer; el caballero es más grande. */
public class ShadowSoldierRenderer extends HumanoidMobRenderer<ShadowSoldierEntity, HumanoidModel<ShadowSoldierEntity>> {

    private static final ResourceLocation SOLDIER = tex("shadow_soldier");
    private static final ResourceLocation SOLDIER_GLOW = tex("shadow_soldier_glow");
    private static final ResourceLocation KNIGHT = tex("shadow_knight");
    private static final ResourceLocation KNIGHT_GLOW = tex("shadow_knight_glow");

    public ShadowSoldierRenderer(EntityRendererProvider.Context ctx, HumanoidModel<ShadowSoldierEntity> model) {
        super(ctx, model, 0.5F);
        this.addLayer(new Glow(this));
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowSoldierEntity entity) {
        return entity.isKnight() ? KNIGHT : SOLDIER;
    }

    @Override
    protected void scale(ShadowSoldierEntity entity, PoseStack pose, float partialTick) {
        float s = entity.isKnight() ? 1.25F : 1.0F;
        pose.scale(s, s, s);
        // En scale() el eje Y está invertido: un valor positivo hunde el modelo bajo el suelo mientras se alza.
        float fading = entity.getFading();
        if (fading > 0.0F) {
            // Al final de su vida la sombra se hunde en el suelo, como al alzarse pero al revés.
            float k = 1.0F - Math.max(0.0F, fading - partialTick) / (float) ShadowSoldierEntity.FADE;
            pose.translate(0.0D, k * k * 2.1D, 0.0D);
        }
        float rise = Math.max(0.0F, entity.getRiseTicks() - partialTick) / (float) ShadowSoldierEntity.RISE;
        if (rise > 0.0F) {
            pose.translate(0.0D, rise * rise * 2.1D, 0.0D);
        }
    }

    private static final class Glow extends RenderLayer<ShadowSoldierEntity, HumanoidModel<ShadowSoldierEntity>> {
        Glow(RenderLayerParent<ShadowSoldierEntity, HumanoidModel<ShadowSoldierEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ShadowSoldierEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(entity.isKnight() ? KNIGHT_GLOW : SOLDIER_GLOW));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
