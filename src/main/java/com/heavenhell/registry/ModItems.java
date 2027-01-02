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

    /** Armas de maná: solo se usan para dibujarlas en el aire; no salen en el creativo. */
    public static final RegistryObject<Item> MANA_SWORD = ITEMS.register("mana_sword", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MANA_SPEAR = ITEMS.register("mana_spear", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MANA_HAMMER = ITEMS.register("mana_hammer", () -> new Item(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> AWAKENING_KEY = ITEMS.register("awakening_key",
            () -> new AwakeningKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> RIFT_SHARD = ITEMS.register("rift_shard",
            () -> new com.heavenhell.item.RiftShardItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<Item> GRIMOIRE = ITEMS.register("grimoire",
            () -> new com.heavenhell.item.SkillTomeItem(com.heavenhell.item.SkillTomeItem.Type.GRIMOIRE, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SACRED_SCRIPTURE = ITEMS.register("sacred_scripture",
            () -> new com.heavenhell.item.SkillTomeItem(com.heavenhell.item.SkillTomeItem.Type.SCRIPTURE, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> GLYPH_TABLET = ITEMS.register("glyph_tablet",
            () -> new com.heavenhell.item.SkillTomeItem(com.heavenhell.item.SkillTomeItem.Type.GLYPHS, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> LESSER_MANA_CRYSTAL = ITEMS.register("lesser_mana_crystal",
            () -> new com.heavenhell.item.ManaCrystalItem(com.heavenhell.gear.GearRank.E, new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> MANA_CRYSTAL = ITEMS.register("mana_crystal",
            () -> new com.heavenhell.item.ManaCrystalItem(com.heavenhell.gear.GearRank.C, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> GREATER_MANA_CRYSTAL = ITEMS.register("greater_mana_crystal",
            () -> new com.heavenhell.item.ManaCrystalItem(com.heavenhell.gear.GearRank.A, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> TRIAL_SEAL = ITEMS.register("trial_seal",
            () -> new com.heavenhell.item.TrialSealItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> ANCIENT_RELIC = ITEMS.register("ancient_relic",
            () -> new com.heavenhell.item.SkillTomeItem(com.heavenhell.item.SkillTomeItem.Type.RELIC, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> BATTLE_VESTIGE = ITEMS.register("battle_vestige",
            () -> new com.heavenhell.item.SkillTomeItem(com.heavenhell.item.SkillTomeItem.Type.VESTIGE, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    /** Un grimorio con una habilidad concreta (va en el NBT). */
    /** Espada invocada (hielo o aura): no se fabrica ni aparece en el creativo. */
    public static final RegistryObject<Item> CONJURED_BLADE = ITEMS.register("conjured_blade",
            () -> new com.heavenhell.item.ConjuredBladeItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SKILL_GRIMOIRE = ITEMS.register("skill_grimoire",
            () -> new com.heavenhell.item.SkillGrimoireItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static Item tome(com.heavenhell.item.SkillTomeItem.Type type) {
        return switch (type) {
            case GRIMOIRE -> GRIMOIRE.get();
            case SCRIPTURE -> SACRED_SCRIPTURE.get();
            case GLYPHS -> GLYPH_TABLET.get();
            case RELIC -> ANCIENT_RELIC.get();
            case VESTIGE -> BATTLE_VESTIGE.get();
        };
    }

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
    public static final RegistryObject<Item> SERAPH_LANCER_SPAWN_EGG = ITEMS.register("seraph_lancer_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SERAPH_LANCER, 0xF4F2F6, 0xD2932A, new Item.Properties()));
    public static final RegistryObject<Item> BLIND_ARCHER_SPAWN_EGG = ITEMS.register("blind_archer_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BLIND_ARCHER, 0x2C5C34, 0xD4CCAC, new Item.Properties()));
    public static final RegistryObject<Item> OFANIM_SPAWN_EGG = ITEMS.register("ofanim_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.OFANIM, 0xEEC658, 0x3CB4FF, new Item.Properties()));
    public static final RegistryObject<Item> ABYSS_GLUTTON_SPAWN_EGG = ITEMS.register("abyss_glutton_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ABYSS_GLUTTON, 0x9CA088, 0x5A2250, new Item.Properties()));
    public static final RegistryObject<Item> FROST_STALKER_SPAWN_EGG = ITEMS.register("frost_stalker_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.FROST_STALKER, 0x2C2A5C, 0xBFE6F2, new Item.Properties()));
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
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // Restos de las criaturas del Otro Mundo y la moneda de cada bando.
    public static final RegistryObject<Item> SERAPH_PLUME = material("seraph_plume");
    public static final RegistryObject<Item> BLINDFOLD_SHRED = material("blindfold_shred");
    public static final RegistryObject<Item> OFANIM_EYE = material("ofanim_eye");
    public static final RegistryObject<Item> GLUTTON_FANG = material("glutton_fang");
    public static final RegistryObject<Item> FROST_SHARD = material("frost_shard");
    public static final RegistryObject<Item> LICH_PHYLACTERY = material("lich_phylactery");
    public static final RegistryObject<Item> HERALD_CORE = ITEMS.register("herald_core",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> DAWN_MARK = ITEMS.register("dawn_mark", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ASH_MARK = ITEMS.register("ash_mark", () -> new Item(new Item.Properties()));

    /** Huevos de los habitantes de los asentamientos. */
    public static final Map<com.heavenhell.visit.VisitorKind, RegistryObject<Item>> RESIDENT_EGGS =
            new EnumMap<>(com.heavenhell.visit.VisitorKind.class);

    static {
        for (com.heavenhell.visit.VisitorKind kind : com.heavenhell.visit.VisitorKind.values()) {
            if (kind.isResident()) {
                RESIDENT_EGGS.put(kind, ITEMS.register("visitor_egg_" + kind.id(),
                        () -> new com.heavenhell.item.VisitorEggItem(kind, new Item.Properties())));
            }
        }
    }

    /** Todos los huevos de gente (los que andan sueltos y los que viven en asentamientos). */
    public static Map<com.heavenhell.visit.VisitorKind, RegistryObject<Item>> peopleEggs() {
        Map<com.heavenhell.visit.VisitorKind, RegistryObject<Item>> eggs = new EnumMap<>(RESIDENT_EGGS);
        eggs.put(com.heavenhell.visit.VisitorKind.VESPERA, VISITOR_EGG_VESPERA);
        eggs.put(com.heavenhell.visit.VisitorKind.MALAKAR, VISITOR_EGG_MALAKAR);
        eggs.put(com.heavenhell.visit.VisitorKind.AURELIO, VISITOR_EGG_AURELIO);
        eggs.put(com.heavenhell.visit.VisitorKind.ILSE, VISITOR_EGG_ILSE);
        return eggs;
    }

    private static RegistryObject<Item> material(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    }

    /** ¿Es un resto de criatura? Sirve para los rangos bajos de la Forja. */
    public static boolean isRemains(Item item) {
        return item == SERAPH_PLUME.get() || item == BLINDFOLD_SHRED.get() || item == OFANIM_EYE.get()
                || item == GLUTTON_FANG.get() || item == FROST_SHARD.get() || item == LICH_PHYLACTERY.get();
    }

    private ModItems() {
    }
}
