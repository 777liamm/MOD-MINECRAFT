package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.MobSpellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Dibuja el modelo que corresponde a cada hechizo de criatura, orientado hacia donde va. */
public class MobSpellRenderer extends GeoEntityRenderer<MobSpellEntity> {

    public MobSpellRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(MobSpellEntity spell, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    @Override
    protected void applyRotations(MobSpellEntity spell, PoseStack poseStack, float age, float yaw, float partialTick) {
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, spell.yRotO, spell.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, spell.xRotO, spell.getXRot())));
    }

    private static final class Model extends GeoModel<MobSpellEntity> {
        @Override
        public ResourceLocation getModelResource(MobSpellEntity spell) {
            return new ResourceLocation(HeavenHellMod.MODID, "geo/" + spell.getKind().file + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(MobSpellEntity spell) {
            return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/geo/" + spell.getKind().file + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(MobSpellEntity spell) {
            return new ResourceLocation(HeavenHellMod.MODID, "animations/" + spell.getKind().file + ".animation.json");
        }
    }
}
