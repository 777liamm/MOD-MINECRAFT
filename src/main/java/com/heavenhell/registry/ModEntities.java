package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.AuraSlashEntity;
import com.heavenhell.entity.BloodLanceEntity;
import com.heavenhell.entity.SpellBoltEntity;
import com.heavenhell.entity.SpellFormEntity;
import com.heavenhell.entity.mob.AbaddonEntity;
import com.heavenhell.entity.mob.AbyssLocustEntity;
import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.heavenhell.entity.mob.RiftWatcherEntity;
import com.heavenhell.entity.mob.StoneCreeperEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HeavenHellMod.MODID);

    /** Corte de aura: proyectil con forma de media luna (oscuro o de luz). */
    public static final RegistryObject<EntityType<AuraSlashEntity>> AURA_SLASH = ENTITIES.register("aura_slash",
            () -> EntityType.Builder.<AuraSlashEntity>of(AuraSlashEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build("aura_slash"));

    /** Lanza de sangre: se forma delante del lanzador y luego sale disparada. */
    public static final RegistryObject<EntityType<BloodLanceEntity>> BLOOD_LANCE = ENTITIES.register("blood_lance",
            () -> EntityType.Builder.<BloodLanceEntity>of(BloodLanceEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build("blood_lance"));

    /** Proyectil de hechizo genérico (orbe abisal, talismán, lanza de luz, lanza celestial). */
    public static final RegistryObject<EntityType<SpellBoltEntity>> SPELL_BOLT = ENTITIES.register("spell_bolt",
            () -> EntityType.Builder.<SpellBoltEntity>of(SpellBoltEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build("spell_bolt"));

    /** Formas de magia con cuerpo propio: columnas de llama, sellos del suelo, aros y cadenas. */
    public static final RegistryObject<EntityType<com.heavenhell.entity.MobSpellEntity>> MOB_SPELL = ENTITIES.register("mob_spell",
            () -> EntityType.Builder.<com.heavenhell.entity.MobSpellEntity>of(com.heavenhell.entity.MobSpellEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .fireImmune()
                    .build("mob_spell"));

    /** Hechizos y armas de maná de los despertados. */
    public static final RegistryObject<EntityType<com.heavenhell.entity.ArcaneEntity>> ARCANE = ENTITIES.register("arcane",
            () -> EntityType.Builder.<com.heavenhell.entity.ArcaneEntity>of(com.heavenhell.entity.ArcaneEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .build("arcane"));

    /** La espada de hielo que el mago hace flotar y dirige. */
    public static final RegistryObject<EntityType<com.heavenhell.entity.SpiritBladeEntity>> SPIRIT_BLADE = ENTITIES.register("spirit_blade",
            () -> EntityType.Builder.<com.heavenhell.entity.SpiritBladeEntity>of(com.heavenhell.entity.SpiritBladeEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).fireImmune().noSave().build("spirit_blade"));

    public static final RegistryObject<EntityType<com.heavenhell.entity.BarrierEntity>> BARRIER = ENTITIES.register("barrier",
            () -> EntityType.Builder.<com.heavenhell.entity.BarrierEntity>of(com.heavenhell.entity.BarrierEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .build("barrier"));

    public static final RegistryObject<EntityType<SpellFormEntity>> SPELL_FORM = ENTITIES.register("spell_form",
            () -> EntityType.Builder.<SpellFormEntity>of(SpellFormEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .build("spell_form"));

    /** Criaturas de la grieta: mobs normales, hostiles a todos. */
    public static final RegistryObject<EntityType<RiftLarvaEntity>> RIFT_LARVA = ENTITIES.register("rift_larva",
            () -> EntityType.Builder.<RiftLarvaEntity>of(RiftLarvaEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.5F)
                    .clientTrackingRange(8)
                    .build("rift_larva"));

    public static final RegistryObject<EntityType<RiftWatcherEntity>> RIFT_WATCHER = ENTITIES.register("rift_watcher",
            () -> EntityType.Builder.<RiftWatcherEntity>of(RiftWatcherEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.0F)
                    .clientTrackingRange(10)
                    .build("rift_watcher"));

    public static final RegistryObject<EntityType<StoneCreeperEntity>> STONE_CREEPER = ENTITIES.register("stone_creeper",
            () -> EntityType.Builder.<StoneCreeperEntity>of(StoneCreeperEntity::new, MobCategory.MONSTER)
                    .sized(1.0F, 0.9F)
                    .clientTrackingRange(8)
                    .build("stone_creeper"));

    /** Jefe: Abadón, el ángel del abismo. */
    public static final RegistryObject<EntityType<AbaddonEntity>> ABADDON = ENTITIES.register("abaddon",
            () -> EntityType.Builder.<AbaddonEntity>of(AbaddonEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.6F)
                    .clientTrackingRange(16)
                    .fireImmune()
                    .build("abaddon"));

    /** Sombra extraída por un Monarca de las sombras. */
    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.ShadowSoldierEntity>> SHADOW_SOLDIER = ENTITIES.register("shadow_soldier",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.ShadowSoldierEntity>of(com.heavenhell.entity.mob.ShadowSoldierEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build("shadow_soldier"));

    /** Efecto visual del Monarca (ritual de extracción, garras, estela de paso); sin lógica de juego. */
    public static final RegistryObject<EntityType<com.heavenhell.entity.ShadowRiteEntity>> SHADOW_RITE = ENTITIES.register("shadow_rite",
            () -> EntityType.Builder.<com.heavenhell.entity.ShadowRiteEntity>of(com.heavenhell.entity.ShadowRiteEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(16).updateInterval(2).fireImmune().noSave().build("shadow_rite"));

    /** Formas de sombra del Monarca: sabueso, coloso y avispa. Todas son la misma entidad con otro tipo, modelo y estadísticas. */
    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.ShadowSoldierEntity>> SHADOW_HOUND = ENTITIES.register("shadow_hound",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.ShadowSoldierEntity>of(com.heavenhell.entity.mob.ShadowSoldierEntity::new, MobCategory.MISC)
                    .sized(0.8F, 1.1F).clientTrackingRange(10).fireImmune().build("shadow_hound"));
    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.ShadowSoldierEntity>> SHADOW_BRUTE = ENTITIES.register("shadow_brute",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.ShadowSoldierEntity>of(com.heavenhell.entity.mob.ShadowSoldierEntity::new, MobCategory.MISC)
                    .sized(1.8F, 1.9F).clientTrackingRange(10).fireImmune().build("shadow_brute"));
    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.ShadowSoldierEntity>> SHADOW_WASP = ENTITIES.register("shadow_wasp",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.ShadowSoldierEntity>of(com.heavenhell.entity.mob.ShadowSoldierEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(10).fireImmune().build("shadow_wasp"));

    /** Jefe por bando: el Heraldo de la Aurora (Luz) o del Ocaso (Oscuridad). */
    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.HeraldEntity>> HERALD = ENTITIES.register("herald",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.HeraldEntity>of(com.heavenhell.entity.mob.HeraldEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.9F)
                    .clientTrackingRange(16)
                    .fireImmune()
                    .build("herald"));

    /** Visitante del Otro Mundo. */
    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.VisitorEntity>> VISITOR = ENTITIES.register("visitor",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.VisitorEntity>of(com.heavenhell.entity.mob.VisitorEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build("visitor"));

    /** Entrada y salida de las mazmorras de grieta. */
    public static final RegistryObject<EntityType<com.heavenhell.entity.RiftPortalEntity>> RIFT_PORTAL = ENTITIES.register("rift_portal",
            () -> EntityType.Builder.<com.heavenhell.entity.RiftPortalEntity>of(com.heavenhell.entity.RiftPortalEntity::new, MobCategory.MISC)
                    .sized(6.0F, 11.0F)
                    .clientTrackingRange(8)
                    .fireImmune()
                    .noSave()
                    .build("rift_portal"));

    public static final RegistryObject<EntityType<AbyssLocustEntity>> ABYSS_LOCUST = ENTITIES.register("abyss_locust",
            () -> EntityType.Builder.<AbyssLocustEntity>of(AbyssLocustEntity::new, MobCategory.MONSTER)
                    .sized(0.5F, 0.4F)
                    .clientTrackingRange(10)
                    .build("abyss_locust"));

    private ModEntities() {
    }

    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.geo.BladeCreatureEntity>> SERAPH_LANCER = ENTITIES.register("seraph_lancer",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.geo.BladeCreatureEntity>of((t, l) -> new com.heavenhell.entity.mob.geo.BladeCreatureEntity(t, l, true), MobCategory.MONSTER)
                    .sized(0.8F, 2.7F)
                    .clientTrackingRange(8)
                    .build("seraph_lancer"));

    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.geo.BlindArcherEntity>> BLIND_ARCHER = ENTITIES.register("blind_archer",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.geo.BlindArcherEntity>of(com.heavenhell.entity.mob.geo.BlindArcherEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 2.1F)
                    .clientTrackingRange(8)
                    .build("blind_archer"));

    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.geo.OfanimEntity>> OFANIM = ENTITIES.register("ofanim",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.geo.OfanimEntity>of(com.heavenhell.entity.mob.geo.OfanimEntity::new, MobCategory.MONSTER)
                    .sized(1.6F, 2.4F)
                    .clientTrackingRange(8)
                    .build("ofanim"));

    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.geo.BladeCreatureEntity>> ABYSS_GLUTTON = ENTITIES.register("abyss_glutton",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.geo.BladeCreatureEntity>of((t, l) -> new com.heavenhell.entity.mob.geo.BladeCreatureEntity(t, l, false), MobCategory.MONSTER)
                    .sized(1.2F, 2.1F)
                    .clientTrackingRange(8)
                    .build("abyss_glutton"));

    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.geo.FrostStalkerEntity>> FROST_STALKER = ENTITIES.register("frost_stalker",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.geo.FrostStalkerEntity>of(com.heavenhell.entity.mob.geo.FrostStalkerEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 2.1F)
                    .clientTrackingRange(8)
                    .build("frost_stalker"));

    public static final RegistryObject<EntityType<com.heavenhell.entity.mob.geo.LichEntity>> LICH = ENTITIES.register("lich",
            () -> EntityType.Builder.<com.heavenhell.entity.mob.geo.LichEntity>of(com.heavenhell.entity.mob.geo.LichEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.5F)
                    .clientTrackingRange(8)
                    .build("lich"));
}
