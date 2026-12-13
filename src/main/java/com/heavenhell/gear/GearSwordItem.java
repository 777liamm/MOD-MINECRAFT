package com.heavenhell.gear;

import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Las espadas de los caballeros. Son espadas de verdad (SwordItem), así las habilidades de espada las aceptan. */
public class GearSwordItem extends SwordItem implements IGear {

    private final GearFamily family;

    public GearSwordItem(GearFamily family, Properties properties) {
        super(Tiers.IRON, 3, -2.4F, properties);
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
