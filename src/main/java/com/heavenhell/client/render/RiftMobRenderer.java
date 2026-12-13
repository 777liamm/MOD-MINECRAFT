package com.heavenhell.client.render;

import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** Render común de los mobs de la grieta: textura base más una capa que brilla en la oscuridad. */
public class RiftMobRenderer<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {

    private final ResourceLocation texture;
    private final float scale;

    public RiftMobRenderer(EntityRendererProvider.Context ctx, M model, float shadow, ResourceLocation texture, ResourceLocation glow) {
        this(ctx, model, shadow, texture, glow, 1.0F);
    }

    public RiftMobRenderer(EntityRendererProvider.Context ctx, M model, float shadow, ResourceLocation texture, ResourceLocation glow, float scale) {
        super(ctx, model, shadow);
        this.scale = scale;
        this.texture = texture;
        this.addLayer(new GlowLayer<>(this, glow));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        pose.scale(scale, scale, scale);
    }

    @Override
    protected float getWhiteOverlayProgress(T entity, float partialTick) {
        return entity instanceof RiftLarvaEntity larva ? larva.flash(partialTick) : 0.0F;
    }

    private static final class GlowLayer<T extends Mob, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final ResourceLocation glow;

        GlowLayer(RenderLayerParent<T, M> parent, ResourceLocation glow) {
            super(parent);
            this.glow = glow;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float age, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(glow));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
