package com.heavenhell.network.packet;

import com.heavenhell.client.ClientPacketHandler;
import com.heavenhell.skill.SkillManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: maná, enfriamientos restantes (en ticks) y cargas del pasivo de la clase. */
public class S2CSkillStatePacket {

    public final float mana;
    public final float maxMana;
    public final int stacks;
    public final int[] cooldowns;

    public S2CSkillStatePacket(float mana, float maxMana, int stacks, int[] cooldowns) {
        this.mana = mana;
        this.maxMana = maxMana;
        this.stacks = stacks;
        this.cooldowns = cooldowns;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(mana);
        buf.writeFloat(maxMana);
        buf.writeVarInt(stacks);
        for (int value : cooldowns) {
            buf.writeVarInt(value);
        }
    }

    public static S2CSkillStatePacket decode(FriendlyByteBuf buf) {
        float mana = buf.readFloat();
        float max = buf.readFloat();
        int stacks = buf.readVarInt();
        int[] cooldowns = new int[SkillManager.SLOTS];
        for (int i = 0; i < cooldowns.length; i++) {
            cooldowns[i] = buf.readVarInt();
        }
        return new S2CSkillStatePacket(mana, max, stacks, cooldowns);
    }

    public static void handle(S2CSkillStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSkillState(msg)));
        ctx.get().setPacketHandled(true);
    }
}
