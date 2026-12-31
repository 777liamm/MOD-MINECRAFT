package com.heavenhell.item;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.dungeon.DungeonManager;
import com.heavenhell.entity.RiftPortalEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.registry.ModEntities;
import com.heavenhell.trial.Trials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Sello del juicio: abre la puerta que lleva al jefe de tu etapa. Se consume al vencerlo. */
public class TrialSealItem extends Item {

    public TrialSealItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        PlayerSystemData data = ModCapabilities.get(serverPlayer);
        String problem = null;
        if (data.getFaction() == Faction.NONE) {
            problem = "dungeon.heavenhell.no_faction";
        } else if (level.dimension() == DungeonManager.RIFT) {
            problem = "dungeon.heavenhell.already_inside";
        } else if (level.getDifficulty() == Difficulty.PEACEFUL) {
            problem = "dungeon.heavenhell.peaceful";
        } else if (!Trials.pending(data)) {
            problem = "trial.heavenhell.not_yet";
        }
        if (problem != null) {
            player.displayClientMessage(Component.translatable(problem), true);
            return InteractionResultHolder.fail(stack);
        }
        Vec3 pos = GatePlacement.find(player);
        if (pos == null) {
            player.displayClientMessage(Component.translatable("dungeon.heavenhell.no_ground"), true);
            return InteractionResultHolder.fail(stack);
        }
        RiftPortalEntity portal = new RiftPortalEntity(ModEntities.RIFT_PORTAL.get(), level);
        portal.moveTo(pos.x, pos.y, pos.z, player.getYRot() + 180.0F, 0.0F);
        portal.configure(data.getFaction(), false, -1);
        portal.setTrialOwner(player.getUUID());
        ((ServerLevel) level).addFreshEntity(portal);
        player.getCooldowns().addCooldown(this, 200);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.heavenhell.trial_seal.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
