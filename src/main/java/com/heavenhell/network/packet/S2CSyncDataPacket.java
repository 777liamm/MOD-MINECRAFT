package com.heavenhell.network.packet;

import com.heavenhell.client.ClientPacketHandler;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: estado completo del sistema del jugador. */
public class S2CSyncDataPacket {

    public final AwakeningState state;
    public final Faction faction;
    public final int stage;

    public S2CSyncDataPacket(AwakeningState state, Faction faction, int stage) {
        this.state = state;
        this.faction = faction;
        this.stage = stage;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(state);
        buf.writeEnum(faction);
        buf.writeVarInt(stage);
    }

    public static S2CSyncDataPacket decode(FriendlyByteBuf buf) {
        AwakeningState state = buf.readEnum(AwakeningState.class);
        Faction faction = buf.readEnum(Faction.class);
        int stage = buf.readVarInt();
        return new S2CSyncDataPacket(state, faction, stage);
    }

    public static void handle(S2CSyncDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSync(msg)));
        ctx.get().setPacketHandled(true);
    }
}
