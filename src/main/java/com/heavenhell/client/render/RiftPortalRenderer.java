package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.RiftPortalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** La puerta de grieta, en su versión de Luz o de Oscuridad según lo que haya del otro lado. */
public class RiftPortalRenderer extends GeoEntityRenderer<RiftPortalEntity> {

    public RiftPortalRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(RiftPortalEntity gate, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    protected void applyRotations(RiftPortalEntity gate, PoseStack pose, float age, float yaw, float partialTick) {
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - gate.getYRot()));
    }

    private static final class Model extends GeoModel<RiftPortalEntity> {
        private static String name(RiftPortalEntity gate) {
            return gate.showsDarkness() ? "gate_dark" : "gate_light";
        }

        @Override
        public ResourceLocation getModelResource(RiftPortalEntity gate) {
            return new ResourceLocation(HeavenHellMod.MODID, "geo/" + name(gate) + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(RiftPortalEntity gate) {
            return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/geo/" + name(gate) + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(RiftPortalEntity gate) {
            return new ResourceLocation(HeavenHellMod.MODID, "animations/" + name(gate) + ".animation.json");
        }
    }
}
