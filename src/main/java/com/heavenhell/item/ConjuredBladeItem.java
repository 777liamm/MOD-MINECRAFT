package com.heavenhell.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * Una espada invocada: existe mientras dura el conjuro y solo en manos de quien la llamó. Se deshace al vencer, al
 * tirarla, al morir o si la agarra otro.
 */
public class ConjuredBladeItem extends SwordItem {

    public static final int ICE = 0;
    public static final int AURA = 1;

    public ConjuredBladeItem(Properties properties) {
        super(Tiers.IRON, 4, -2.3F, properties);
    }

    public static ItemStack create(ItemStack stack, int element, Player owner, long until) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("Element", element);
        tag.putUUID("Owner", owner.getUUID());
        tag.putLong("Until", until);
        tag.putBoolean("Unbreakable", true);
        return stack;
    }

    public static int element(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? ICE : tag.getInt("Element");
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide) {
            return;
        }
        CompoundTag tag = stack.getTag();
        UUID owner = tag != null && tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        if (owner == null || !owner.equals(entity.getUUID()) || level.getGameTime() > tag.getLong("Until")
                || entity instanceof Player p && !p.isAlive()) {
            stack.setCount(0);
        }
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public net.minecraft.network.chat.Component getName(ItemStack stack) {
        return net.minecraft.network.chat.Component.translatable(
                getDescriptionId(stack) + (element(stack) == AURA ? ".aura" : ".ice"));
    }
}
