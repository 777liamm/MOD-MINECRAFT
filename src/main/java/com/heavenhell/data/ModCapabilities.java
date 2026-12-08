package com.heavenhell.data;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;

public final class ModCapabilities {

    public static final Capability<PlayerSystemData> PLAYER_DATA = CapabilityManager.get(new CapabilityToken<>() {
    });

    private ModCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        event.register(PlayerSystemData.class);
    }

    /** Devuelve los datos del sistema del jugador (todo jugador los tiene adjuntos). */
    public static PlayerSystemData get(Player player) {
        return player.getCapability(PLAYER_DATA)
                .orElseThrow(() -> new IllegalStateException("Falta la capability PlayerSystemData en " + player.getName().getString()));
    }
}
