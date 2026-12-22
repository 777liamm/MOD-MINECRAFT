package com.heavenhell.network.packet;

import com.heavenhell.client.ClientForms;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: un jugador se transformó o volvió a la normalidad (form -1). */
public class S2CFormPacket {

    public final int entityId;
    public final int form;
    public final int ticksLeft;
    public final int cooldown;

    public S2CFormPacket(int entityId, int form, int ticksLeft, int cooldown) {
        this.entityId = entityId;
        this.form = form;
        this.ticksLeft = ticksLeft;
        this.cooldown = cooldown;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeByte(form);
        buf.writeVarInt(ticksLeft);
        buf.writeVarInt(cooldown);
    }

    public static S2CFormPacket decode(FriendlyByteBuf buf) {
        return new S2CFormPacket(buf.readVarInt(), buf.readByte(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CFormPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientForms.accept(msg)));
        ctx.get().setPacketHandled(true);
    }
}
