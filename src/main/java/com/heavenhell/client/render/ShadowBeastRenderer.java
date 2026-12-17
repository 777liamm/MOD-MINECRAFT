package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.mob.ShadowSoldierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Renderer de las formas no humanoides de sombra (sabueso, coloso, avispa): textura propia y venas que brillan. */
public class ShadowBeastRenderer extends MobRenderer<ShadowSoldierEntity, EntityModel<ShadowSoldierEntity>> {

    private final ResourceLocation texture;
    private final ResourceLocation glow;
    private final float scale;
    private final boolean flyer;

    public ShadowBeastRenderer(EntityRendererProvider.Context ctx, EntityModel<ShadowSoldierEntity> model, String name,
                               float shadowRadius, float scale, boolean flyer) {
        super(ctx, model, shadowRadius);
        this.texture = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/" + name + ".png");
        this.glow = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/" + name + "_glow.png");
        this.scale = scale;
        this.flyer = flyer;
        this.addLayer(new Glow(this, glow));
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowSoldierEntity entity) {
        return texture;
    }

    @Override
    protected void scale(ShadowSoldierEntity entity, PoseStack pose, float partialTick) {
        float rise = Math.max(0.0F, entity.getRiseTicks() - partialTick) / (float) ShadowSoldierEntity.RISE;
        if (flyer) {
            // la avispa no se hunde: se condensa desde una mancha pequeña
            float s = scale * (1.0F - rise * 0.8F);
            pose.scale(s, s, s);
            return;
        }
        pose.scale(scale, scale, scale);
        float fading = entity.getFading();
        if (fading > 0.0F) {
            // Al final de su vida la sombra se hunde en el suelo, como al alzarse pero al revés.
            float k = 1.0F - Math.max(0.0F, fading - partialTick) / (float) ShadowSoldierEntity.FADE;
            pose.translate(0.0D, k * k * 1.6D, 0.0D);
        }
        // En scale() el eje Y está invertido: un valor positivo hunde el modelo bajo el suelo mientras se alza.
        if (rise > 0.0F) {
            pose.translate(0.0D, rise * rise * 1.6D, 0.0D);
        }
    }

    private static final class Glow extends RenderLayer<ShadowSoldierEntity, EntityModel<ShadowSoldierEntity>> {
        private final ResourceLocation tex;

        Glow(RenderLayerParent<ShadowSoldierEntity, EntityModel<ShadowSoldierEntity>> parent, ResourceLocation tex) {
            super(parent);
            this.tex = tex;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ShadowSoldierEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(tex));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
