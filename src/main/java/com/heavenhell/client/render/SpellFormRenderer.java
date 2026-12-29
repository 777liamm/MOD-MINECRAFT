package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.render.magic.SchoolVfx;
import com.heavenhell.client.render.vfx.ArcaneFx;
import com.heavenhell.entity.SpellFormEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Formas de magia sobre el terreno (ver {@link SchoolVfx#form}); las alas tienen su propia malla. */
public class SpellFormRenderer extends EntityRenderer<SpellFormEntity> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HeavenHellMod.MODID, "textures/vfx/talisman.png");

    public SpellFormRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellFormEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(SpellFormEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(SpellFormEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        if (e.getKind() == SpellFormEntity.WINGS) {
            ArcaneFx.wings(e, pt, pose, buffer, e.tickCount + pt, (int) e.getLife());
            return;
        }
        SchoolVfx.form(e, pt, pose, buffer, this.entityRenderDispatcher.cameraOrientation(),
                this.entityRenderDispatcher.camera);
    }
}
