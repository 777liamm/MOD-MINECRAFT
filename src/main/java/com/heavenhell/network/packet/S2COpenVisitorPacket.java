package com.heavenhell.network.packet;

import com.heavenhell.client.gui.VisitorScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: abrir el diálogo con una visitante. */
public class S2COpenVisitorPacket {

    public final int entityId;
    public final int attitude;

    public S2COpenVisitorPacket(int entityId, int attitude) {
        this.entityId = entityId;
        this.attitude = attitude;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(attitude);
    }

    public static S2COpenVisitorPacket decode(FriendlyByteBuf buf) {
        return new S2COpenVisitorPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2COpenVisitorPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VisitorScreen.open(msg.entityId, msg.attitude)));
        ctx.get().setPacketHandled(true);
    }
}
