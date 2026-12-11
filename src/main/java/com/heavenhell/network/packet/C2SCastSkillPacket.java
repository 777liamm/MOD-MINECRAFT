package com.heavenhell.network.packet;

import com.heavenhell.skill.SkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: el jugador apretó la tecla de un espacio de habilidad. */
public class C2SCastSkillPacket {

    public final int slot;

    public C2SCastSkillPacket(int slot) {
        this.slot = slot;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(slot);
    }

    public static C2SCastSkillPacket decode(FriendlyByteBuf buf) {
        return new C2SCastSkillPacket(buf.readVarInt());
    }

    public static void handle(C2SCastSkillPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                SkillManager.cast(sender, msg.slot);
            }
        });
        context.setPacketHandled(true);
    }
}
