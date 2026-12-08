package com.heavenhell.network.packet;

import com.heavenhell.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: abre las pantallas de elección (solo si el cliente está en estado PENDING). */
public class S2COpenChoicePacket {

    public S2COpenChoicePacket() {
    }

    public void encode(FriendlyByteBuf buf) {
    }

    public static S2COpenChoicePacket decode(FriendlyByteBuf buf) {
        return new S2COpenChoicePacket();
    }

    public static void handle(S2COpenChoicePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientPacketHandler::handleOpenChoice));
        ctx.get().setPacketHandled(true);
    }
}
