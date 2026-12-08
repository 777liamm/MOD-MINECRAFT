package com.heavenhell.event;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.config.HHConfig;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.data.PlayerSystemProvider;
import com.heavenhell.registry.ModItems;
import com.heavenhell.voice.SystemVoice;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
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
            SystemVoice.onLogout(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AwakeningManager.sync(player);
            // Si murió (no si volvió del End), su sistema comenta algo.
            if (!event.isEndConquered() && ModCapabilities.get(player).getState() == AwakeningState.CHOSEN) {
                SystemVoice.scheduleEvent(player, "respawn", 50);
            }
        }
    }

    /** Aviso de poca vida: se comprueba la vida que quedará después del golpe. */
    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && ModCapabilities.get(player).getState() == AwakeningState.CHOSEN) {
            SystemVoice.onDamaged(player, player.getHealth() - event.getAmount());
        }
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
            SystemVoice.tick(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        AwakeningManager.onServerStarted(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        AwakeningManager.onServerStopped();
        SystemVoice.clearAll();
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
