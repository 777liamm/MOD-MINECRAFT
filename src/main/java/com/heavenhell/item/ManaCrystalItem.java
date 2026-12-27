package com.heavenhell.item;

import com.heavenhell.gear.GearRank;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Cristal de maná: se engarza en el yunque a un arma de otro mod o del juego. */
public class ManaCrystalItem extends Item {

    private final GearRank rank;

    public ManaCrystalItem(GearRank rank, Properties properties) {
        super(properties);
        this.rank = rank;
    }

    public GearRank rank() {
        return rank;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.heavenhell.mana_crystal.tooltip", rank.letter()).withStyle(ChatFormatting.GRAY));
    }
}
