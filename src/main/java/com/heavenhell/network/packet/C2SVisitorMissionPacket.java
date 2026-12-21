package com.heavenhell.network.packet;

import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.mission.MissionManager;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: le pido un encargo a la visitante. El servidor revalida todo. */
public class C2SVisitorMissionPacket {

    private final int entityId;

    public C2SVisitorMissionPacket(int entityId) {
        this.entityId = entityId;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
    }

    public static C2SVisitorMissionPacket decode(FriendlyByteBuf buf) {
        return new C2SVisitorMissionPacket(buf.readVarInt());
    }

    public static void handle(C2SVisitorMissionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !(player.level().getEntity(msg.entityId) instanceof VisitorEntity visitor)
                    || player.distanceToSqr(visitor) > 64.0D
                    || visitor.attitudeTo(player) != VisitorEntity.FRIENDLY) {
                return;
            }
            if (!MissionManager.requestMission(player)) {
                ModNetwork.sendTo(player, new S2CNotificationPacket(NotificationStyle.DARK,
                        "visitor.heavenhell.vampire.name", "visitor.heavenhell.vampire.no_task"));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
