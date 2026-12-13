package com.heavenhell.network.packet;

import com.heavenhell.block.SystemForgeBlock;
import com.heavenhell.gear.ForgeCosts;
import com.heavenhell.gear.GearRank;
import com.heavenhell.gear.IGear;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: sube al siguiente rango el objeto de esa casilla. El servidor valida todo. */
public class C2SForgeAscendPacket {

    public final int slot;

    public C2SForgeAscendPacket(int slot) {
        this.slot = slot;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(slot);
    }

    public static C2SForgeAscendPacket decode(FriendlyByteBuf buf) {
        return new C2SForgeAscendPacket(buf.readVarInt());
    }

    public static void handle(C2SForgeAscendPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                ascend(player, msg.slot);
            }
        });
        context.setPacketHandled(true);
    }

    private static void ascend(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= 36 || !SystemForgeBlock.isNear(player)) {
            return;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        if (!(stack.getItem() instanceof IGear)) {
            return;
        }
        GearRank rank = IGear.rank(stack);
        if (rank.ordinal() >= GearRank.values().length - 1) {
            return;
        }
        GearRank target = GearRank.byOrdinal(rank.ordinal() + 1);
        if (!ForgeCosts.canAfford(player.getInventory(), target, slot)) {
            return;
        }
        ForgeCosts.consume(player.getInventory(), target, slot);
        ItemStack result = stack.copy();
        result.getOrCreateTag().putInt(GearRank.TAG, target.ordinal());
        player.getInventory().setItem(slot, result);
        player.containerMenu.broadcastChanges();

        player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 1.1F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
        if (player.level() instanceof net.minecraft.server.level.ServerLevel level) {
            level.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 1.0D, player.getZ(), 10, 0.5D, 0.4D, 0.5D, 0.02D);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2D, player.getZ(), 14, 0.4D, 0.5D, 0.4D, 0.05D);
        }
    }
}
