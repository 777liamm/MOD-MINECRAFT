package com.heavenhell.gear;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Todo objeto de equipo del mod: una familia fija y un rango que vive en el NBT del objeto. */
public interface IGear {

    GearFamily family();

    static GearRank rank(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? GearRank.F : GearRank.byOrdinal(tag.getInt(GearRank.TAG));
    }

    static ItemStack stack(net.minecraft.world.item.Item item, GearRank rank) {
        ItemStack stack = new ItemStack(item);
        if (rank != GearRank.F) {
            stack.getOrCreateTag().putInt(GearRank.TAG, rank.ordinal());
        }
        return stack;
    }
}
