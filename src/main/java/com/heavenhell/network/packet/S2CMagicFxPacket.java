package com.heavenhell.network.packet;

import com.heavenhell.client.particle.MagicFxClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes cercanos: pasó algo de magia de una escuela (qué, dónde, hacia dónde y con cuánta fuerza). */
public class S2CMagicFxPacket {

    public final int school;
    public final int kind;
    public final double x;
    public final double y;
    public final double z;
    public final float dx;
    public final float dy;
    public final float dz;
    public final float power;

    public S2CMagicFxPacket(int school, int kind, double x, double y, double z, float dx, float dy, float dz, float power) {
        this.school = school;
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
        buf.writeVarInt(school);
        buf.writeVarInt(kind);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(dx);
        buf.writeFloat(dy);
        buf.writeFloat(dz);
        buf.writeFloat(power);
    }

    public static S2CMagicFxPacket decode(FriendlyByteBuf buf) {
        return new S2CMagicFxPacket(buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(S2CMagicFxPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> MagicFxClient.handle(msg.school, msg.kind, msg.x, msg.y, msg.z, msg.dx, msg.dy, msg.dz, msg.power)));
        ctx.get().setPacketHandled(true);
    }
}
