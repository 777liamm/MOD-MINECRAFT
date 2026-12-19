package com.heavenhell.client.render.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * RenderTypes propios para la magia demoniaca. Mismo enfoque que Iron's Spells (comprobado en su codigo 1.20.1):
 * shader vanilla energy_swirl + mezcla aditiva + sin culling, sin shaders propios.
 */
public final class DemonRenderTypes extends RenderType {

    private DemonRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling,
                             boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** Aditivo, sin culling, con la textura fija. */
    public static RenderType additive(ResourceLocation tex) {
        return create("heavenhell_demon_add", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(false));
    }

    /** Aditivo con la textura desplazada (grietas que se arrastran por la superficie). */
    public static RenderType additiveScroll(ResourceLocation tex, float u, float v) {
        return create("heavenhell_demon_scroll", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTexturingState(new RenderStateShard.OffsetTexturingStateShard(u, v))
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(false));
    }
}
