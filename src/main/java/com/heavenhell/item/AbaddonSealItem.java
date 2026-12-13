package com.heavenhell.item;

import com.heavenhell.entity.mob.AbaddonEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Sello del Abismo: al usarlo sobre un bloque, Abadón sube del suelo. Solo uno a la vez por zona. */
public class AbaddonSealItem extends Item {

    public AbaddonSealItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide || !(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.heavenhell.abaddon_peaceful"), true);
            }
            return InteractionResult.FAIL;
        }
        if (!server.getEntitiesOfClass(AbaddonEntity.class, new AABB(pos).inflate(96.0D)).isEmpty()) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.heavenhell.abaddon_exists"), true);
            }
            return InteractionResult.FAIL;
        }
        AbaddonEntity.summon(server, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        if (player == null || !player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.heavenhell.abaddon_seal.desc").withStyle(ChatFormatting.GRAY));
    }
}
