package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.item.AwakeningKeyItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HeavenHellMod.MODID);

    public static final RegistryObject<Item> AWAKENING_KEY = ITEMS.register("awakening_key",
            () -> new AwakeningKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    private ModItems() {
    }
}
