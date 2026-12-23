package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.mob.geo.RiftCreature;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Dibuja cualquier criatura GeckoLib del mod a partir de su nombre de archivos, con las partes brillantes. */
public class RiftCreatureRenderer<T extends RiftCreature> extends GeoEntityRenderer<T> {

    public RiftCreatureRenderer(EntityRendererProvider.Context context, String name, float scale, float shadow) {
        super(context, new Model<>(name));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        withScale(scale);
        this.shadowRadius = shadow;
    }

    private static final class Model<T extends RiftCreature> extends GeoModel<T> {
        private final ResourceLocation model;
        private final ResourceLocation texture;
        private final ResourceLocation animation;

        private Model(String name) {
            this.model = new ResourceLocation(HeavenHellMod.MODID, "geo/" + name + ".geo.json");
            this.texture = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/geo/" + name + ".png");
            this.animation = new ResourceLocation(HeavenHellMod.MODID, "animations/" + name + ".animation.json");
        }

        @Override
        public ResourceLocation getModelResource(T entity) {
            return this.model;
        }

        @Override
        public ResourceLocation getTextureResource(T entity) {
            return this.texture;
        }

        @Override
        public ResourceLocation getAnimationResource(T entity) {
            return this.animation;
        }

        @Override
        public void setCustomAnimations(T entity, long instanceId, AnimationState<T> state) {
            CoreGeoBone head = getAnimationProcessor().getBone("head");
            if (head != null && entity.getAction() == 0) {
                EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
                head.setRotX(data.headPitch() * Mth.DEG_TO_RAD);
                head.setRotY(data.netHeadYaw() * Mth.DEG_TO_RAD);
            }
        }
    }
}
