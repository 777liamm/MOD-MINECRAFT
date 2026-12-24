package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.data.AwakeningSavedData;
import com.heavenhell.entity.mob.AbaddonEntity;
import com.heavenhell.entity.mob.AbyssLocustEntity;
import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.heavenhell.entity.mob.RiftWatcherEntity;
import com.heavenhell.entity.mob.StoneCreeperEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Atributos y reglas de aparición de los mobs de la grieta. Solo aparecen después del despertar. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModMobEvents {

    private ModMobEvents() {
    }

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.RIFT_LARVA.get(), RiftLarvaEntity.createAttributes().build());
        event.put(ModEntities.RIFT_WATCHER.get(), RiftWatcherEntity.createAttributes().build());
        event.put(ModEntities.STONE_CREEPER.get(), StoneCreeperEntity.createAttributes().build());
        event.put(ModEntities.ABADDON.get(), AbaddonEntity.createAttributes().build());
        event.put(ModEntities.SHADOW_SOLDIER.get(), com.heavenhell.entity.mob.ShadowSoldierEntity.createAttributes().build());
        event.put(ModEntities.SHADOW_HOUND.get(), com.heavenhell.entity.mob.ShadowSoldierEntity.createAttributes().build());
        event.put(ModEntities.SHADOW_BRUTE.get(), com.heavenhell.entity.mob.ShadowSoldierEntity.createAttributes().build());
        event.put(ModEntities.SHADOW_WASP.get(), com.heavenhell.entity.mob.ShadowSoldierEntity.createAttributes().build());
        event.put(ModEntities.HERALD.get(), com.heavenhell.entity.mob.HeraldEntity.createAttributes().build());
        event.put(ModEntities.VISITOR.get(), com.heavenhell.entity.mob.VisitorEntity.createAttributes().build());
        event.put(ModEntities.SERAPH_LANCER.get(), com.heavenhell.entity.mob.geo.BladeCreatureEntity.createAttributes(true).build());
        event.put(ModEntities.HIGH_ELF_ARCHER.get(), com.heavenhell.entity.mob.geo.CasterElfEntity.createAttributes().build());
        event.put(ModEntities.OFANIM.get(), com.heavenhell.entity.mob.geo.OfanimEntity.createAttributes().build());
        event.put(ModEntities.ABYSS_GLUTTON.get(), com.heavenhell.entity.mob.geo.BladeCreatureEntity.createAttributes(false).build());
        event.put(ModEntities.DARK_ELF_SORCERESS.get(), com.heavenhell.entity.mob.geo.CasterElfEntity.createAttributes().build());
        event.put(ModEntities.LICH.get(), com.heavenhell.entity.mob.geo.LichEntity.createAttributes().build());
        event.put(ModEntities.ABYSS_LOCUST.get(), AbyssLocustEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(ModEntities.RIFT_LARVA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModMobEvents::larvaRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.RIFT_WATCHER.get(), SpawnPlacements.Type.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                ModMobEvents::watcherRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(ModEntities.STONE_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ModMobEvents::creeperRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private static boolean awakened(ServerLevelAccessor level) {
        MinecraftServer server = level.getServer();
        return server != null && AwakeningSavedData.get(server).getPhase() == AwakeningSavedData.Phase.AWAKENED;
    }

    private static boolean larvaRules(EntityType<RiftLarvaEntity> type, ServerLevelAccessor level, MobSpawnType reason,
                                      BlockPos pos, RandomSource random) {
        return awakened(level) && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }

    private static boolean watcherRules(EntityType<RiftWatcherEntity> type, ServerLevelAccessor level, MobSpawnType reason,
                                        BlockPos pos, RandomSource random) {
        return awakened(level) && level.getDifficulty() != Difficulty.PEACEFUL
                && pos.getY() > level.getSeaLevel() && Monster.isDarkEnoughToSpawn(level, pos, random);
    }

    private static boolean creeperRules(EntityType<StoneCreeperEntity> type, ServerLevelAccessor level, MobSpawnType reason,
                                        BlockPos pos, RandomSource random) {
        return awakened(level) && level.getBlockState(pos.below()).is(BlockTags.BASE_STONE_OVERWORLD)
                && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }
}
