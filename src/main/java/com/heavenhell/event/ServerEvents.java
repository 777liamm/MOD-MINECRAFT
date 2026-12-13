package com.heavenhell.event;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.config.HHConfig;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemProvider;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.progression.Progression;
import com.heavenhell.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class ServerEvents {

    private static final ResourceLocation PLAYER_DATA_ID = new ResourceLocation(HeavenHellMod.MODID, "player_system");

    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            PlayerSystemProvider provider = new PlayerSystemProvider();
            event.addCapability(PLAYER_DATA_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    /** Conserva los datos al morir y al volver del End. */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        try {
            PlayerSystemData oldData = ModCapabilities.get(event.getOriginal());
            PlayerSystemData newData = ModCapabilities.get(event.getEntity());
            newData.copyFrom(oldData);
        } finally {
            event.getOriginal().invalidateCaps();
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AwakeningManager.onPlayerLogin(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AwakeningManager.onPlayerLogout(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AwakeningManager.sync(player);
            // Reaparece con la vida máxima que le dan sus atributos.
            player.setHealth(player.getMaxHealth());
        }
    }

    /** Experiencia del Sistema por matar enemigos (o a otro jugador). */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || !(event.getSource().getEntity() instanceof ServerPlayer killer) || killer == dead) {
            return;
        }
        if (ModCapabilities.get(killer).getState() != AwakeningState.CHOSEN) {
            return;
        }
        com.heavenhell.mission.MissionManager.onKill(killer, dead);
        com.heavenhell.title.TitleManager.onKill(killer, dead);
        int xp = killXp(dead);
        if (xp > 0) {
            Progression.addXp(killer, xp);
        }
    }

    private static int killXp(LivingEntity dead) {
        if (dead instanceof ServerPlayer victim) {
            PlayerSystemData data = ModCapabilities.get(victim);
            return data.getState() == AwakeningState.CHOSEN ? 15 + 5 * data.getLevel() : 0;
        }
        if (!(dead instanceof Enemy)) {
            return 0;
        }
        int xp = Math.max(1, Math.round(dead.getMaxHealth() * 0.6F));
        if (dead.getType().is(Tags.EntityTypes.BOSSES)) {
            xp *= 6;
        }
        return xp;
    }

    /** Experiencia del Sistema por picar minerales (no en creativo). */
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative()
                || ModCapabilities.get(player).getState() != AwakeningState.CHOSEN) {
            return;
        }
        BlockState state = event.getState();
        if (!state.is(Tags.Blocks.ORES)) {
            return;
        }
        Progression.addXp(player, oreXp(state));
    }

    private static int oreXp(BlockState state) {
        if (state.is(Tags.Blocks.ORES_NETHERITE_SCRAP)) {
            return 25;
        }
        if (state.is(Tags.Blocks.ORES_DIAMOND) || state.is(Tags.Blocks.ORES_EMERALD)) {
            return 10;
        }
        if (state.is(Tags.Blocks.ORES_GOLD) || state.is(Tags.Blocks.ORES_LAPIS)) {
            return 4;
        }
        if (state.is(Tags.Blocks.ORES_IRON) || state.is(Tags.Blocks.ORES_REDSTONE) || state.is(Tags.Blocks.ORES_QUARTZ)) {
            return 3;
        }
        return 2;
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AwakeningManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            AwakeningManager.serverTick(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        AwakeningManager.onServerStarted(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        AwakeningManager.onServerStopped();
    }

    /** Añade la Llave del Despertar, con baja probabilidad, a los cofres configurados. */
    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (!HHConfig.COMMON.keyLootTables.get().contains(event.getName().toString())) {
            return;
        }
        LootPool pool = LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .when(LootItemRandomChanceCondition.randomChance(HHConfig.COMMON.keyLootChance.get().floatValue()))
                .add(LootItem.lootTableItem(ModItems.AWAKENING_KEY.get()))
                .build();
        event.getTable().addPool(pool);
    }
}
