package com.heavenhell.gear;

import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** El hacha de combate de la Valquiria. */
public class GearAxeItem extends AxeItem implements IGear {

    private final GearFamily family;

    public GearAxeItem(GearFamily family, Properties properties) {
        super(Tiers.IRON, 6.0F, -3.1F, properties);
        this.family = family;
    }

    @Override
    public GearFamily family() {
        return family;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return GearStats.modifiers(this, stack, slot, super.getAttributeModifiers(slot, stack));
    }

    @Override
    public Component getName(ItemStack stack) {
        return GearStats.name(this, stack, super.getName(stack));
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return IGear.rank(stack).rarity();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return IGear.rank(stack).ordinal() >= GearRank.A.ordinal();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        GearStats.tooltip(this, stack, lines);
    }
}
