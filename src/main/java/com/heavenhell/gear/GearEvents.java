package com.heavenhell.gear;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.progression.Progression;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;

/** Recalcula los atributos del jugador cuando cambia su equipo (cada medio segundo, solo si algo cambió). */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class GearEvents {

    private static final Map<UUID, Integer> LAST = new java.util.HashMap<>();

    private GearEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 10 != 0) {
            return;
        }
        if (player.isRemoved()) {
            return;
        }
        try {
            int signature = GearBonuses.signature(player);
            Integer last = LAST.put(player.getUUID(), signature);
            if (last == null || last != signature) {
                Progression.applyAttributes(player);
            }
        } catch (IllegalStateException e) {
            com.heavenhell.HeavenHellMod.LOGGER.error("Error en el tick de equipo de {}", com.heavenhell.data.ModCapabilities.describe(player), e);
        }
    }

    @SubscribeEvent
    public static void onLogout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }
}
