package com.heavenhell.shop;

import com.heavenhell.gear.ForgeCosts;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/** Un trato: lo que entregás, lo que recibís, el nivel que pide y la experiencia que deja. */
public record Offer(List<ForgeCosts.Cost> cost, Supplier<ItemStack> result, int level, int xp) {
}
