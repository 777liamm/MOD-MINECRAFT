package com.heavenhell.network.packet;

import com.heavenhell.client.ClientMissionState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: estado de la misión activa. Un id vacío significa que no hay misión. */
public class S2CMissionPacket {

    public final String id;
    public final int type;
    public final int progress;
    public final int target;
    public final int ticksLeft;
    public final int totalTicks;

    public S2CMissionPacket(String id, int type, int progress, int target, int ticksLeft, int totalTicks) {
        this.id = id;
        this.type = type;
        this.progress = progress;
        this.target = target;
        this.ticksLeft = ticksLeft;
        this.totalTicks = totalTicks;
    }

    public static S2CMissionPacket none() {
        return new S2CMissionPacket("", 0, 0, 0, 0, 0);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(id, 64);
        buf.writeVarInt(type);
        buf.writeVarInt(progress);
        buf.writeVarInt(target);
        buf.writeVarInt(ticksLeft);
        buf.writeVarInt(totalTicks);
    }

    public static S2CMissionPacket decode(FriendlyByteBuf buf) {
        return new S2CMissionPacket(buf.readUtf(64), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CMissionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientMissionState.set(msg)));
        ctx.get().setPacketHandled(true);
    }
}
