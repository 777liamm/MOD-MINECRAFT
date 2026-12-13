package com.heavenhell.gear;

import com.heavenhell.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

/** Qué cuesta subir un objeto al siguiente rango en la Forja del Sistema. Lo comparten el cliente (para mostrarlo) y el servidor. */
public final class ForgeCosts {

    public record Cost(Supplier<Item> item, int count) {
    }

    private ForgeCosts() {
    }

    /** Costo de llegar a {@code target}. Los rangos altos piden materiales de Abadón. */
    public static List<Cost> costs(GearRank target) {
        return switch (target) {
            case E -> List.of(new Cost(() -> Items.IRON_INGOT, 6), new Cost(ModItems.ABYSS_FEATHER::get, 1));
            case D -> List.of(new Cost(() -> Items.GOLD_INGOT, 4), new Cost(ModItems.ABYSS_FEATHER::get, 2));
            case C -> List.of(new Cost(() -> Items.DIAMOND, 4), new Cost(ModItems.ABYSS_FEATHER::get, 4));
            case B -> List.of(new Cost(() -> Items.DIAMOND, 2), new Cost(ModItems.ABYSS_FEATHER::get, 6),
                    new Cost(ModItems.ABADDON_HEART::get, 1));
            case A -> List.of(new Cost(() -> Items.NETHERITE_INGOT, 1), new Cost(ModItems.ABYSS_FEATHER::get, 8),
                    new Cost(ModItems.ABADDON_HEART::get, 2));
            case S -> List.of(new Cost(() -> Items.NETHERITE_INGOT, 2), new Cost(ModItems.ABYSS_FEATHER::get, 12),
                    new Cost(ModItems.ABADDON_HEART::get, 4));
            default -> List.of();
        };
    }

    /** Cuántos objetos de ese tipo hay en las 36 casillas principales, sin contar la casilla {@code except}. */
    public static int count(Inventory inventory, Item item, int except) {
        int total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getItem(i);
            if (i != except && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static boolean canAfford(Inventory inventory, GearRank target, int except) {
        for (Cost cost : costs(target)) {
            if (count(inventory, cost.item().get(), except) < cost.count()) {
                return false;
            }
        }
        return true;
    }

    public static void consume(Inventory inventory, GearRank target, int except) {
        for (Cost cost : costs(target)) {
            int left = cost.count();
            for (int i = 0; i < 36 && left > 0; i++) {
                ItemStack stack = inventory.getItem(i);
                if (i != except && stack.is(cost.item().get())) {
                    int take = Math.min(left, stack.getCount());
                    stack.shrink(take);
                    left -= take;
                }
            }
        }
    }
}
