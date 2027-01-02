package com.heavenhell.network.packet;

import com.heavenhell.client.AuraClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes cercanos: un jugador tiene el arma o el cuerpo encendidos durante unos ticks. */
public class S2CAuraPacket {

    private final int entityId;
    private final int element;
    private final int ticks;
    private final boolean body;

    public S2CAuraPacket(int entityId, int element, int ticks, boolean body) {
        this.entityId = entityId;
        this.element = element;
        this.ticks = ticks;
        this.body = body;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(element);
        buf.writeVarInt(ticks);
        buf.writeBoolean(body);
    }

    public static S2CAuraPacket decode(FriendlyByteBuf buf) {
        return new S2CAuraPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(S2CAuraPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> AuraClient.set(msg.entityId, msg.element, msg.ticks, msg.body)));
        ctx.get().setPacketHandled(true);
    }
}
