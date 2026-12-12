package com.heavenhell.client.model;

import com.heavenhell.HeavenHellMod;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

public final class ModModelLayers {

    public static final ModelLayerLocation RIFT_LARVA = layer("rift_larva");
    public static final ModelLayerLocation RIFT_WATCHER = layer("rift_watcher");
    public static final ModelLayerLocation STONE_CREEPER = layer("stone_creeper");

    private ModModelLayers() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(new ResourceLocation(HeavenHellMod.MODID, name), "main");
    }
}
