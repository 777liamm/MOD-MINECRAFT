package com.heavenhell.network.packet;

import com.heavenhell.progression.Progression;
import com.heavenhell.progression.SystemAttribute;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Cliente -> servidor: pide gastar puntos en un atributo.
 * El servidor valida todo (estado, puntos disponibles, tope); el cliente solo expresa una intención.
 */
public class C2SSpendPointPacket {

    public final int attributeOrdinal;
    public final int amount;

    public C2SSpendPointPacket(SystemAttribute attribute, int amount) {
        this(attribute.ordinal(), amount);
    }

    private C2SSpendPointPacket(int attributeOrdinal, int amount) {
        this.attributeOrdinal = attributeOrdinal;
        this.amount = amount;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(attributeOrdinal);
        buf.writeVarInt(amount);
    }

    public static C2SSpendPointPacket decode(FriendlyByteBuf buf) {
        return new C2SSpendPointPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(C2SSpendPointPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                Progression.spendPoints(sender, SystemAttribute.fromOrdinal(msg.attributeOrdinal), msg.amount);
            }
        });
        context.setPacketHandled(true);
    }
}
