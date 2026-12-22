package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.model.VisitorModel;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.visit.VisitorKind;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

/** Cada Visitante del Otro Mundo tiene su propio modelo y su textura de 128x64. */
public class VisitorRenderer extends HumanoidMobRenderer<VisitorEntity, PlayerModel<VisitorEntity>> {

    private final Map<VisitorKind, VisitorModel> models = new EnumMap<>(VisitorKind.class);

    public VisitorRenderer(EntityRendererProvider.Context context) {
        super(context, new VisitorModel(context.bakeLayer(VisitorModel.layer(VisitorKind.VESPERA))), 0.5F);
        for (VisitorKind kind : VisitorKind.values()) {
            models.put(kind, new VisitorModel(context.bakeLayer(VisitorModel.layer(kind))));
        }
    }

    @Override
    public void render(VisitorEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        this.model = models.get(entity.kind());
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(VisitorEntity entity) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/visitor/" + entity.kind().id() + ".png");
    }
}
