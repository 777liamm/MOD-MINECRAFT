package com.heavenhell.network.packet;

import com.heavenhell.client.GateFade;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> quien cruza una puerta: la pantalla se la traga mientras viaja. */
public record S2CGateFadePacket(boolean darkness) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(darkness);
    }

    public static S2CGateFadePacket decode(FriendlyByteBuf buf) {
        return new S2CGateFadePacket(buf.readBoolean());
    }

    public static void handle(S2CGateFadePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GateFade.start(msg.darkness)));
        ctx.get().setPacketHandled(true);
    }
}
