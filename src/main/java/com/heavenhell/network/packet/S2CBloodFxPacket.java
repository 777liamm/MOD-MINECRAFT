package com.heavenhell.network.packet;

import com.heavenhell.client.particle.BloodFxClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes cercanos: pasó algo con sangre aquí (qué, dónde, hacia dónde y con cuánta fuerza). */
public class S2CBloodFxPacket {

    public final int kind;
    public final double x;
    public final double y;
    public final double z;
    public final float dx;
    public final float dy;
    public final float dz;
    public final float power;

    public S2CBloodFxPacket(int kind, double x, double y, double z, float dx, float dy, float dz, float power) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.power = power;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(kind);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(dx);
        buf.writeFloat(dy);
        buf.writeFloat(dz);
        buf.writeFloat(power);
    }

    public static S2CBloodFxPacket decode(FriendlyByteBuf buf) {
        return new S2CBloodFxPacket(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(S2CBloodFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> BloodFxClient.handle(msg.kind, msg.x, msg.y, msg.z, msg.dx, msg.dy, msg.dz, msg.power)));
        ctx.get().setPacketHandled(true);
    }
}
