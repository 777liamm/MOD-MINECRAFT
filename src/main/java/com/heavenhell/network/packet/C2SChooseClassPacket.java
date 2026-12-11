package com.heavenhell.network.packet;

import com.heavenhell.classes.ClassManager;
import com.heavenhell.classes.SystemClass;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: el jugador confirma su clase. El servidor valida todo. */
public class C2SChooseClassPacket {

    public final int classOrdinal;

    public C2SChooseClassPacket(SystemClass systemClass) {
        this.classOrdinal = systemClass.ordinal();
    }

    private C2SChooseClassPacket(int classOrdinal) {
        this.classOrdinal = classOrdinal;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(classOrdinal);
    }

    public static C2SChooseClassPacket decode(FriendlyByteBuf buf) {
        return new C2SChooseClassPacket(buf.readVarInt());
    }

    public static void handle(C2SChooseClassPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                ClassManager.handleChoice(sender, SystemClass.fromOrdinal(msg.classOrdinal));
            }
        });
        context.setPacketHandled(true);
    }
}
