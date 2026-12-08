package com.heavenhell.network.packet;

import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.faction.Faction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Cliente -> servidor: el jugador confirma su camino.
 * El servidor valida todo (estado del jugador y facción válida); el cliente solo expresa una intención.
 */
public class C2SChoosePathPacket {

    public final int factionOrdinal;

    public C2SChoosePathPacket(Faction faction) {
        this.factionOrdinal = faction.ordinal();
    }

    private C2SChoosePathPacket(int factionOrdinal) {
        this.factionOrdinal = factionOrdinal;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(factionOrdinal);
    }

    public static C2SChoosePathPacket decode(FriendlyByteBuf buf) {
        return new C2SChoosePathPacket(buf.readVarInt());
    }

    public static void handle(C2SChoosePathPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                AwakeningManager.handleChoice(sender, Faction.fromOrdinal(msg.factionOrdinal));
            }
        });
        context.setPacketHandled(true);
    }
}
