package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.item.AbaddonSealItem;
import com.heavenhell.gear.GearAxeItem;
import com.heavenhell.gear.GearFamily;
import com.heavenhell.gear.GearItem;
import com.heavenhell.gear.GearSwordItem;
import com.heavenhell.item.AwakeningKeyItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HeavenHellMod.MODID);

    public static final RegistryObject<Item> AWAKENING_KEY = ITEMS.register("awakening_key",
            () -> new AwakeningKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RIFT_SHARD = ITEMS.register("rift_shard",
            () -> new com.heavenhell.item.RiftShardItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> ABADDON_SEAL = ITEMS.register("abaddon_seal",
            () -> new AbaddonSealItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> VISITOR_EGG_VESPERA = ITEMS.register("visitor_egg_vespera",
            () -> new com.heavenhell.item.VisitorEggItem(com.heavenhell.visit.VisitorKind.VESPERA, new Item.Properties()));
    public static final RegistryObject<Item> VISITOR_EGG_MALAKAR = ITEMS.register("visitor_egg_malakar",
            () -> new com.heavenhell.item.VisitorEggItem(com.heavenhell.visit.VisitorKind.MALAKAR, new Item.Properties()));
    public static final RegistryObject<Item> VISITOR_EGG_AURELIO = ITEMS.register("visitor_egg_aurelio",
            () -> new com.heavenhell.item.VisitorEggItem(com.heavenhell.visit.VisitorKind.AURELIO, new Item.Properties()));
    public static final RegistryObject<Item> VISITOR_EGG_ILSE = ITEMS.register("visitor_egg_ilse",
            () -> new com.heavenhell.item.VisitorEggItem(com.heavenhell.visit.VisitorKind.ILSE, new Item.Properties()));

    public static final RegistryObject<Item> HERALD_SEAL_LIGHT = ITEMS.register("herald_seal_light",
            () -> new com.heavenhell.item.HeraldSealItem(com.heavenhell.entity.mob.HeraldEntity.SIDE_LIGHT,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> HERALD_SEAL_DARK = ITEMS.register("herald_seal_dark",
            () -> new com.heavenhell.item.HeraldSealItem(com.heavenhell.entity.mob.HeraldEntity.SIDE_DARK,
                    new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RIFT_LARVA_SPAWN_EGG = ITEMS.register("rift_larva_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RIFT_LARVA, 0x3E3A55, 0xE8C77A, new Item.Properties()));
    public static final RegistryObject<Item> RIFT_WATCHER_SPAWN_EGG = ITEMS.register("rift_watcher_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.RIFT_WATCHER, 0x2C2A3C, 0xF2D27A, new Item.Properties()));
    public static final RegistryObject<Item> HIGH_ELF_BLADE_SPAWN_EGG = ITEMS.register("high_elf_blade_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.HIGH_ELF_BLADE, 0xD6D2D4, 0x4E88B8, new Item.Properties()));
    public static final RegistryObject<Item> HIGH_ELF_ARCHER_SPAWN_EGG = ITEMS.register("high_elf_archer_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.HIGH_ELF_ARCHER, 0x4E88B8, 0xEEC658, new Item.Properties()));
    public static final RegistryObject<Item> OFANIM_SPAWN_EGG = ITEMS.register("ofanim_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.OFANIM, 0xEEC658, 0x3CB4FF, new Item.Properties()));
    public static final RegistryObject<Item> DARK_ELF_BLADE_SPAWN_EGG = ITEMS.register("dark_elf_blade_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.DARK_ELF_BLADE, 0x1A1622, 0xC4142A, new Item.Properties()));
    public static final RegistryObject<Item> DARK_ELF_SORCERESS_SPAWN_EGG = ITEMS.register("dark_elf_sorceress_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.DARK_ELF_SORCERESS, 0x701222, 0xCECEDE, new Item.Properties()));
    public static final RegistryObject<Item> LICH_SPAWN_EGG = ITEMS.register("lich_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.LICH, 0x221430, 0xFF3448, new Item.Properties()));
    public static final RegistryObject<Item> STONE_CREEPER_SPAWN_EGG = ITEMS.register("stone_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.STONE_CREEPER, 0x5E5C63, 0xE8C77A, new Item.Properties()));

    /** Una pieza de equipo por familia; el rango (F a S) vive en el NBT del objeto. */
    public static final Map<GearFamily, RegistryObject<Item>> GEAR = new EnumMap<>(GearFamily.class);

    static {
        for (GearFamily family : GearFamily.values()) {
            GEAR.put(family, ITEMS.register(family.id(), () -> {
                Item.Properties properties = new Item.Properties().stacksTo(1);
                return switch (family) {
                    case DARK_SWORD, DIVINE_SWORD -> new GearSwordItem(family, properties);
                    case BATTLE_AXE -> new GearAxeItem(family, properties);
                    default -> new GearItem(family, properties);
                };
            }));
        }
    }

    public static final RegistryObject<Item> SYSTEM_FORGE = ITEMS.register("system_forge",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.SYSTEM_FORGE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ABYSS_FEATHER = ITEMS.register("abyss_feather",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> ABADDON_HEART = ITEMS.register("abaddon_heart",
            () -> new Item(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    private ModItems() {
    }
}
