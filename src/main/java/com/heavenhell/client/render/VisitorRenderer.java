package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.mob.VisitorEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Visitante del Otro Mundo con forma humana: usa el formato de skin de jugador. */
public class VisitorRenderer extends HumanoidMobRenderer<VisitorEntity, PlayerModel<VisitorEntity>> {

    private static final ResourceLocation VAMPIRE =
            new ResourceLocation(HeavenHellMod.MODID, "textures/entity/visitor/vampire.png");

    public VisitorRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(VisitorEntity entity) {
        return VAMPIRE;
    }
}
