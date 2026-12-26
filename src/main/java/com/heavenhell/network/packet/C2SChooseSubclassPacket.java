package com.heavenhell.network.packet;

import com.heavenhell.classes.ClassManager;
import com.heavenhell.classes.Subclass;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: especialización elegida. El servidor valida clase y nivel. */
public class C2SChooseSubclassPacket {

    private final String subclass;

    public C2SChooseSubclassPacket(Subclass subclass) {
        this(subclass.getId());
    }

    private C2SChooseSubclassPacket(String subclass) {
        this.subclass = subclass;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(subclass, 32);
    }

    public static C2SChooseSubclassPacket decode(FriendlyByteBuf buf) {
        return new C2SChooseSubclassPacket(buf.readUtf(32));
    }

    public static void handle(C2SChooseSubclassPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                ClassManager.handleSubclass(player, Subclass.byId(msg.subclass));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
