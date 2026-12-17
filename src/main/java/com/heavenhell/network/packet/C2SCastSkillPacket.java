package com.heavenhell.network.packet;

import com.heavenhell.skill.SkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: el jugador apretó la tecla de un espacio de habilidad. */
public class C2SCastSkillPacket {

    public final int slot;
    /** true cuando el jugador soltó la tecla (las habilidades de carga se lanzan al soltar). */
    public final boolean release;

    public C2SCastSkillPacket(int slot) {
        this(slot, false);
    }

    public C2SCastSkillPacket(int slot, boolean release) {
        this.slot = slot;
        this.release = release;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(slot);
        buf.writeBoolean(release);
    }

    public static C2SCastSkillPacket decode(FriendlyByteBuf buf) {
        return new C2SCastSkillPacket(buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(C2SCastSkillPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                if (msg.release) {
                    SkillManager.release(sender, msg.slot);
                } else {
                    SkillManager.cast(sender, msg.slot);
                }
            }
        });
        context.setPacketHandled(true);
    }
}
