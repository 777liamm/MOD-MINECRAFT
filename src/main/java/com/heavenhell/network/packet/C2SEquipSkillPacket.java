package com.heavenhell.network.packet;

import com.heavenhell.skill.SkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: equipar una habilidad en un espacio (id vacío = desequipar). */
public class C2SEquipSkillPacket {

    public final int slot;
    public final String skillId;

    public C2SEquipSkillPacket(int slot, String skillId) {
        this.slot = slot;
        this.skillId = skillId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(slot);
        buf.writeUtf(skillId, 64);
    }

    public static C2SEquipSkillPacket decode(FriendlyByteBuf buf) {
        return new C2SEquipSkillPacket(buf.readVarInt(), buf.readUtf(64));
    }

    public static void handle(C2SEquipSkillPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                SkillManager.equip(sender, msg.slot, msg.skillId);
            }
        });
        context.setPacketHandled(true);
    }
}
