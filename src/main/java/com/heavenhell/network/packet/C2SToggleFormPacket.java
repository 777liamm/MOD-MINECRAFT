package com.heavenhell.network.packet;

import com.heavenhell.form.FormManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: quiero transformarme (o dejar de estarlo). */
public class C2SToggleFormPacket {

    public void encode(FriendlyByteBuf buf) {
    }

    public static C2SToggleFormPacket decode(FriendlyByteBuf buf) {
        return new C2SToggleFormPacket();
    }

    public static void handle(C2SToggleFormPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                FormManager.toggle(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
