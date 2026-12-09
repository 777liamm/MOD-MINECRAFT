package com.heavenhell.network.packet;

import com.heavenhell.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: inicio o fin de la secuencia dramática del despertar.
 * remainingTicks > 0 inicia/actualiza la secuencia; remainingTicks == 0 la termina.
 * awakened indica si el mundo ya despertó (queda una grieta tenue en el cielo).
 */
public class S2CSequencePacket {

    public final int totalTicks;
    public final int remainingTicks;
    public final boolean awakened;

    public S2CSequencePacket(int totalTicks, int remainingTicks, boolean awakened) {
        this.totalTicks = totalTicks;
        this.remainingTicks = remainingTicks;
        this.awakened = awakened;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(totalTicks);
        buf.writeVarInt(remainingTicks);
        buf.writeBoolean(awakened);
    }

    public static S2CSequencePacket decode(FriendlyByteBuf buf) {
        return new S2CSequencePacket(buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(S2CSequencePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSequence(msg)));
        ctx.get().setPacketHandled(true);
    }
}
