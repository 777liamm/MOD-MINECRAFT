package com.heavenhell.client.model;

import com.heavenhell.HeavenHellMod;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

public final class ModModelLayers {

    public static final ModelLayerLocation RIFT_LARVA = layer("rift_larva");
    public static final ModelLayerLocation RIFT_WATCHER = layer("rift_watcher");
    public static final ModelLayerLocation STONE_CREEPER = layer("stone_creeper");
    public static final ModelLayerLocation ABADDON = layer("abaddon");
    public static final ModelLayerLocation HERALD = layer("herald");
    public static final ModelLayerLocation ABYSS_LOCUST = layer("abyss_locust");
    public static final ModelLayerLocation SHADOW_SOLDIER = layer("shadow_soldier");
    public static final ModelLayerLocation SHADOW_HOUND = layer("shadow_hound");
    public static final ModelLayerLocation BLOOD_LANCE = layer("blood_lance");
    public static final ModelLayerLocation SHADOW_BRUTE = layer("shadow_brute");
    public static final ModelLayerLocation SHADOW_WASP = layer("shadow_wasp");

    private ModModelLayers() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(new ResourceLocation(HeavenHellMod.MODID, name), "main");
    }
}
