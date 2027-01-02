package com.heavenhell.skill;

import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.S2CAuraPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/** Lo que se ve encendido sobre un jugador: el arma en llamas, el cuerpo cargado de rayos. */
public final class Auras {

    public static final int FIRE = 0;
    public static final int ICE = 1;
    public static final int LIGHTNING = 2;
    public static final int WIND = 3;
    public static final int UMBRA = 4;
    public static final int HOLY = 5;
    public static final int AURA = 6;

    private Auras() {
    }

    public static void weapon(ServerPlayer player, int element, int ticks) {
        send(player, element, ticks, false);
    }

    public static void body(ServerPlayer player, int element, int ticks) {
        send(player, element, ticks, true);
    }

    private static void send(ServerPlayer player, int element, int ticks, boolean body) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new S2CAuraPacket(player.getId(), element, ticks, body));
    }
}
