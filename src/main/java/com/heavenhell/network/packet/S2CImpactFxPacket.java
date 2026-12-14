package com.heavenhell.network.packet;

import com.heavenhell.client.anim.ImpactFxClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes cercanos: una onomatopeya aparece en el aire donde pegó una habilidad. */
public class S2CImpactFxPacket {

    public final float x;
    public final float y;
    public final float z;
    public final int word;
    public final int school;

    public S2CImpactFxPacket(float x, float y, float z, int word, int school) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.word = word;
        this.school = school;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(x);
        buf.writeFloat(y);
        buf.writeFloat(z);
        buf.writeVarInt(word);
        buf.writeVarInt(school);
    }

    public static S2CImpactFxPacket decode(FriendlyByteBuf buf) {
        return new S2CImpactFxPacket(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CImpactFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ImpactFxClient.pop(msg.x, msg.y, msg.z, msg.word, msg.school)));
        ctx.get().setPacketHandled(true);
    }
}
