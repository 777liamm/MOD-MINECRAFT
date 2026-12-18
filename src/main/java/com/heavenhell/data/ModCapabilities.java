package com.heavenhell.data;

import com.heavenhell.HeavenHellMod;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;

public final class ModCapabilities {

    public static final Capability<PlayerSystemData> PLAYER_DATA = CapabilityManager.get(new CapabilityToken<>() {
    });

    private ModCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        event.register(PlayerSystemData.class);
    }

    /**
     * Devuelve los datos del sistema del jugador (todo jugador los tiene adjuntos).
     * Si Forge dejó las capabilities invalidadas (jugador muerto o ya quitado del mundo, que puede seguir referenciado
     * un tick más al reaparecer) las revive y lo deja anotado en el registro, en vez de tirar al jugador del juego.
     */
    public static PlayerSystemData get(Player player) {
        LazyOptional<PlayerSystemData> optional = player.getCapability(PLAYER_DATA);
        if (optional.isPresent()) {
            return optional.orElseThrow(() -> new IllegalStateException("capability sin datos"));
        }
        player.reviveCaps();
        optional = player.getCapability(PLAYER_DATA);
        if (optional.isPresent()) {
            HeavenHellMod.LOGGER.warn("Capability PlayerSystemData estaba invalidada; revivida. {}", describe(player), new Throwable("traza"));
            return optional.orElseThrow(() -> new IllegalStateException("capability sin datos"));
        }
        throw new IllegalStateException("Falta la capability PlayerSystemData en " + describe(player));
    }

    /** Descripción del estado del jugador para los informes de error. */
    public static String describe(Player player) {
        return player.getName().getString() + " [" + player.getClass().getSimpleName() + ", removido=" + player.isRemoved()
                + ", vivo=" + player.isAlive() + ", muriendo=" + player.isDeadOrDying() + ", ticks=" + player.tickCount + "]";
    }
}
