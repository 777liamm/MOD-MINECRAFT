package com.heavenhell.item;

import com.heavenhell.awakening.AwakeningManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * La Llave del Despertar. Se encuentra en cofres de estructuras. Al usarla (clic derecho) comienza,
 * para todos los jugadores del servidor, la secuencia que termina en la elección de camino.
 */
public class AwakeningKeyItem extends Item {

    public AwakeningKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && serverPlayer.getServer() != null) {
            boolean started = AwakeningManager.tryStartSequence(serverPlayer.getServer());
            if (started) {
                if (!serverPlayer.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            } else {
                serverPlayer.displayClientMessage(Component.translatable("message.heavenhell.key_inert"), true);
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.heavenhell.awakening_key.tooltip1").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.heavenhell.awakening_key.tooltip2").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }
}
