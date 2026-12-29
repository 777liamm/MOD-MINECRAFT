package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.render.magic.SchoolVfx;
import com.heavenhell.entity.SpellBoltEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Proyectiles de hechizo: ver {@link SchoolVfx#bolt}. */
public class SpellBoltRenderer extends EntityRenderer<SpellBoltEntity> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HeavenHellMod.MODID, "textures/vfx/talisman.png");

    public SpellBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellBoltEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(SpellBoltEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        SchoolVfx.bolt(entity, partialTick, pose, buffer, this.entityRenderDispatcher.cameraOrientation(),
                this.entityRenderDispatcher.camera);
    }
}
