package com.heavenhell.network.packet;

import com.heavenhell.client.anim.SpellFxClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes cercanos: aparece un círculo de runas bajo un lanzador durante unos ticks. */
public class S2CSpellFxPacket {

    public final int entityId;
    public final int school;
    public final int duration;

    public S2CSpellFxPacket(int entityId, int school, int duration) {
        this.entityId = entityId;
        this.school = school;
        this.duration = duration;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(school);
        buf.writeVarInt(duration);
    }

    public static S2CSpellFxPacket decode(FriendlyByteBuf buf) {
        return new S2CSpellFxPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CSpellFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> SpellFxClient.startGlyph(msg.entityId, msg.school, msg.duration)));
        ctx.get().setPacketHandled(true);
    }
}
