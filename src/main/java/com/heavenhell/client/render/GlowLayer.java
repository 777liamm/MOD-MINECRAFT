package com.heavenhell.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Lo que brilla: se vuelve a dibujar el modelo con la máscara "_glowmask" a plena luz.
 * La capa de GeckoLib salía negra en el juego (ojos, fuegos y portales), así que se usa el tipo emisivo de Minecraft.
 */
public class GlowLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {

    public GlowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, T animatable, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers,
                       VertexConsumer buffer, float partialTick, int light, int overlay) {
        ResourceLocation base = getTextureResource(animatable);
        ResourceLocation mask = new ResourceLocation(base.getNamespace(), base.getPath().replace(".png", "_glowmask.png"));
        RenderType glow = RenderType.entityTranslucentEmissive(mask);
        getRenderer().reRender(model, pose, buffers, animatable, glow, buffers.getBuffer(glow), partialTick,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
