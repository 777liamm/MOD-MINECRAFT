package com.heavenhell.mission;

import com.heavenhell.HeavenHellMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class MissionEvents {

    private MissionEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            if (player.isRemoved()) {
                return;
            }
            try {
                MissionManager.tick(player);
                if (player.tickCount % 40 == 0) {
                    com.heavenhell.title.TitleManager.check(player);
                }
            } catch (IllegalStateException e) {
                com.heavenhell.HeavenHellMod.LOGGER.error("Error en el tick de misiones de {}", com.heavenhell.data.ModCapabilities.describe(player), e);
            }
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MissionManager.onPlayerDeath(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MissionManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MissionManager.sync(player);
        }
    }
}
