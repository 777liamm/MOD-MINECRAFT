package com.heavenhell.item;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.entity.mob.HeraldEntity;
import com.heavenhell.faction.Faction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Sello del Heraldo: llama al Heraldo de un bando. El sello de la Aurora solo responde a quien sirve a la
 * Oscuridad (que es quien lo enfrenta) y el del Ocaso a quien sirve a la Luz; quien no eligió bando puede usar los dos.
 */
public class HeraldSealItem extends Item {

    private final int side;

    public HeraldSealItem(int side, Properties properties) {
        super(properties);
        this.side = side;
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
            message(player, "message.heavenhell.herald_peaceful");
            return InteractionResult.FAIL;
        }
        Faction own = side == HeraldEntity.SIDE_LIGHT ? Faction.LIGHT : Faction.DARKNESS;
        if (player != null && !player.getAbilities().instabuild && ModCapabilities.get(player).getFaction() == own) {
            message(player, side == HeraldEntity.SIDE_LIGHT ? "message.heavenhell.herald_seal_light_wrong" : "message.heavenhell.herald_seal_dark_wrong");
            return InteractionResult.FAIL;
        }
        if (!server.getEntitiesOfClass(HeraldEntity.class, new AABB(pos).inflate(96.0D), h -> h.getSide() == side).isEmpty()) {
            message(player, "message.heavenhell.herald_exists");
            return InteractionResult.FAIL;
        }
        HeraldEntity.summon(server, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, side);
        if (player == null || !player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    private static void message(@Nullable Player player, String key) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(side == HeraldEntity.SIDE_LIGHT ? "item.heavenhell.herald_seal_light.desc" : "item.heavenhell.herald_seal_dark.desc")
                .withStyle(ChatFormatting.GRAY));
    }
}
