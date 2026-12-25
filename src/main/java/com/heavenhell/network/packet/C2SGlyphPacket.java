package com.heavenhell.network.packet;

import com.heavenhell.skill.BarrierSkills;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: el trazo dibujado (pares x, y en grados). El servidor decide qué sello es. */
public class C2SGlyphPacket {

    public static final int MAX_POINTS = 128;

    public final float[] points;

    public C2SGlyphPacket(float[] points) {
        this.points = points;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(points.length);
        for (float v : points) {
            buf.writeFloat(v);
        }
    }

    public static C2SGlyphPacket decode(FriendlyByteBuf buf) {
        int n = Math.max(0, Math.min(MAX_POINTS * 2, buf.readVarInt()));
        float[] points = new float[n];
        for (int i = 0; i < n; i++) {
            float v = buf.readFloat();
            points[i] = Float.isFinite(v) ? Math.max(-90.0F, Math.min(90.0F, v)) : 0.0F;
        }
        return new C2SGlyphPacket(points);
    }

    public static void handle(C2SGlyphPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                BarrierSkills.receiveGlyph(sender, msg.points);
            }
        });
        context.setPacketHandled(true);
    }
}
