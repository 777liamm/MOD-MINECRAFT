package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.model.HeraldModel;
import com.heavenhell.entity.mob.HeraldEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Render del Heraldo: la textura y el brillo cambian según el bando (Aurora u Ocaso). */
public class HeraldRenderer extends MobRenderer<HeraldEntity, HeraldModel> {

    private static final ResourceLocation LIGHT = tex("herald_light");
    private static final ResourceLocation LIGHT_GLOW = tex("herald_light_glow");
    private static final ResourceLocation DARK = tex("herald_dark");
    private static final ResourceLocation DARK_GLOW = tex("herald_dark_glow");

    private static final float SCALE = 1.45F;

    public HeraldRenderer(EntityRendererProvider.Context ctx, HeraldModel model) {
        super(ctx, model, 0.9F);
        this.addLayer(new Glow(this));
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(HeraldEntity entity) {
        return entity.isLight() ? LIGHT : DARK;
    }

    @Override
    protected void scale(HeraldEntity entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    private static final class Glow extends RenderLayer<HeraldEntity, HeraldModel> {
        Glow(RenderLayerParent<HeraldEntity, HeraldModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, HeraldEntity entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(entity.isLight() ? LIGHT_GLOW : DARK_GLOW));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
