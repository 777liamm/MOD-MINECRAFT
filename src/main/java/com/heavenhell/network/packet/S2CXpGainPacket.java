package com.heavenhell.network.packet;

import com.heavenhell.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: el jugador ganó experiencia (para mostrar "+N XP"). */
public class S2CXpGainPacket {

    public final int amount;

    public S2CXpGainPacket(int amount) {
        this.amount = amount;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(amount);
    }

    public static S2CXpGainPacket decode(FriendlyByteBuf buf) {
        return new S2CXpGainPacket(buf.readVarInt());
    }

    public static void handle(S2CXpGainPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleXpGain(msg)));
        ctx.get().setPacketHandled(true);
    }
}
