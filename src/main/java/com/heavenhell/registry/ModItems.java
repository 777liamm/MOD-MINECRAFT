package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.item.AbaddonSealItem;
import com.heavenhell.item.AwakeningKeyItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HeavenHellMod.MODID);

    public static final RegistryObject<Item> AWAKENING_KEY = ITEMS.register("awakening_key",
            () -> new AwakeningKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> ABADDON_SEAL = ITEMS.register("abaddon_seal",
            () -> new AbaddonSealItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RIFT_LARVA_SPAWN_EGG = ITEMS.register("rift_larva_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RIFT_LARVA, 0x3E3A55, 0xE8C77A, new Item.Properties()));
    public static final RegistryObject<Item> RIFT_WATCHER_SPAWN_EGG = ITEMS.register("rift_watcher_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RIFT_WATCHER, 0x2C2A3C, 0xF2D27A, new Item.Properties()));
    public static final RegistryObject<Item> STONE_CREEPER_SPAWN_EGG = ITEMS.register("stone_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.STONE_CREEPER, 0x5E5C63, 0xE8C77A, new Item.Properties()));

    private ModItems() {
    }
}
