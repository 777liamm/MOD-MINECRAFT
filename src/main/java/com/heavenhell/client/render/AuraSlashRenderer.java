package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.render.magic.SchoolVfx;
import com.heavenhell.entity.AuraSlashEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Tajo de aura: ver {@link SchoolVfx#slash}. */
public class AuraSlashRenderer extends EntityRenderer<AuraSlashEntity> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HeavenHellMod.MODID, "textures/vfx/slash_steel.png");

    public AuraSlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AuraSlashEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(AuraSlashEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(AuraSlashEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer,
                       int packedLight) {
        SchoolVfx.slash(entity, partialTick, pose, buffer, this.entityRenderDispatcher.cameraOrientation(),
                this.entityRenderDispatcher.camera);
    }
}
