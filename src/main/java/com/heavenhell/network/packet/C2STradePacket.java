package com.heavenhell.network.packet;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.gear.ForgeCosts;
import com.heavenhell.progression.Progression;
import com.heavenhell.shop.Offer;
import com.heavenhell.shop.Shop;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/** Cliente -> servidor: cierro el trato número {@code index}. El servidor revalida todo. */
public class C2STradePacket {

    private final int entityId;
    private final int index;

    public C2STradePacket(int entityId, int index) {
        this.entityId = entityId;
        this.index = index;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(index);
    }

    public static C2STradePacket decode(FriendlyByteBuf buf) {
        return new C2STradePacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(C2STradePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.level().getEntity(msg.entityId) instanceof VisitorEntity visitor
                    && player.distanceToSqr(visitor) <= 64.0D
                    && visitor.attitudeTo(player) == VisitorEntity.FRIENDLY) {
                trade(player, visitor, msg.index);
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static boolean trade(ServerPlayer player, VisitorEntity visitor, int index) {
        PlayerSystemData data = ModCapabilities.get(player);
        List<Offer> offers = Shop.offers(visitor.kind(), data.getSystemClass());
        if (index < 0 || index >= offers.size()) {
            return false;
        }
        Offer offer = offers.get(index);
        if (data.getLevel() < offer.level() || !ForgeCosts.canAfford(player.getInventory(), offer.cost(), -1)) {
            return false;
        }
        ForgeCosts.consume(player.getInventory(), offer.cost(), -1);
        ItemHandlerHelper.giveItemToPlayer(player, offer.result().get());
        if (offer.xp() > 0) {
            Progression.addXp(player, offer.xp());
        }
        player.containerMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 0.8F);
        return true;
    }
}
