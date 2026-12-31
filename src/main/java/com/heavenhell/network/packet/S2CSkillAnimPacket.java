package com.heavenhell.network.packet;

import com.heavenhell.client.anim.SwordAnimClient;
import com.heavenhell.skill.SwordAnim;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> clientes cercanos: un jugador empieza una animación de espada. */
public class S2CSkillAnimPacket {

    public final int entityId;
    public final int anim;

    public final int tint;

    public S2CSkillAnimPacket(int entityId, int anim, int tint) {
        this.tint = tint;
        this.entityId = entityId;
        this.anim = anim;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(anim);
        buf.writeVarInt(tint + 1);
    }

    public static S2CSkillAnimPacket decode(FriendlyByteBuf buf) {
        return new S2CSkillAnimPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt() - 1);
    }

    public static void handle(S2CSkillAnimPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> SwordAnimClient.start(msg.entityId, SwordAnim.byOrdinal(msg.anim), msg.tint)));
        ctx.get().setPacketHandled(true);
    }
}
