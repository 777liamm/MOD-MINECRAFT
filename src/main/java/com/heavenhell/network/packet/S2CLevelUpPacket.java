package com.heavenhell.network.packet;

import com.heavenhell.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: el jugador subió de nivel (para el aviso en pantalla). */
public class S2CLevelUpPacket {

    public final int level;
    public final int points;

    public S2CLevelUpPacket(int level, int points) {
        this.level = level;
        this.points = points;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(level);
        buf.writeVarInt(points);
    }

    public static S2CLevelUpPacket decode(FriendlyByteBuf buf) {
        return new S2CLevelUpPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CLevelUpPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleLevelUp(msg)));
        ctx.get().setPacketHandled(true);
    }
}
