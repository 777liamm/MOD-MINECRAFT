package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.mob.AbaddonEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Abadón: modelo GeckoLib con su brillo. En el suelo las puntas de las alas ya no están: se le rompieron. */
public class AbaddonRenderer extends GeoEntityRenderer<AbaddonEntity> {

    public AbaddonRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        addRenderLayer(new GlowLayer<>(this));
        withScale(1.1F);
        this.shadowRadius = 1.4F;
    }

    /** La caída la cuenta la animación "death", no el giro de costado de Minecraft. */
    @Override
    protected float getDeathMaxRotation(AbaddonEntity animatable) {
        return 0.0F;
    }

    private static final class Model extends GeoModel<AbaddonEntity> {
        private static final ResourceLocation MODEL = new ResourceLocation(HeavenHellMod.MODID, "geo/abaddon.geo.json");
        private static final ResourceLocation TEXTURE = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/geo/abaddon.png");
        private static final ResourceLocation ANIMATION = new ResourceLocation(HeavenHellMod.MODID, "animations/abaddon.animation.json");
        private static final String[] BREAKABLE = {"wingtip_r", "wingtip_l", "lwingtip_r", "lwingtip_l"};

        @Override
        public ResourceLocation getModelResource(AbaddonEntity entity) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(AbaddonEntity entity) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(AbaddonEntity entity) {
            return ANIMATION;
        }

        @Override
        public void setCustomAnimations(AbaddonEntity entity, long instanceId, AnimationState<AbaddonEntity> state) {
            boolean broken = entity.getPhaseId() == AbaddonEntity.PH_FALL || entity.getPhaseId() == AbaddonEntity.PH_GROUND;
            for (String name : BREAKABLE) {
                CoreGeoBone bone = getAnimationProcessor().getBone(name);
                if (bone != null) {
                    bone.setHidden(broken);
                }
            }
            CoreGeoBone head = getAnimationProcessor().getBone("head");
            if (head != null && entity.getAction() == AbaddonEntity.A_NONE && entity.getPhaseId() != AbaddonEntity.PH_INTRO) {
                EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
                head.setRotX(data.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(data.netHeadYaw() * Mth.DEG_TO_RAD);
            }
        }
    }
}
