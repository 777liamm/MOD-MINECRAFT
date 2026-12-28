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

    /** {@code anyRemains}: vale cualquier resto de criatura; {@code item} es solo el que se dibuja. */
    public record Cost(Supplier<Item> item, int count, boolean anyRemains) {

        public Cost(Supplier<Item> item, int count) {
            this(item, count, false);
        }

        public boolean matches(ItemStack stack) {
            return anyRemains ? ModItems.isRemains(stack.getItem()) : stack.is(item.get());
        }

        public static Cost remains(int count) {
            return new Cost(ModItems.GLUTTON_FANG::get, count, true);
        }
    }

    private ForgeCosts() {
    }

    /** Costo de llegar a {@code target}. Los rangos altos piden materiales de Abadón. */
    public static List<Cost> costs(GearRank target) {
        return switch (target) {
            case E -> List.of(new Cost(() -> Items.IRON_INGOT, 6), Cost.remains(2));
            case D -> List.of(new Cost(() -> Items.GOLD_INGOT, 4), Cost.remains(4));
            case C -> List.of(new Cost(() -> Items.DIAMOND, 4), Cost.remains(6));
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
    public static int count(Inventory inventory, Cost cost, int except) {
        int total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getItem(i);
            if (i != except && cost.matches(stack)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static boolean canAfford(Inventory inventory, GearRank target, int except) {
        return canAfford(inventory, costs(target), except);
    }

    public static boolean canAfford(Inventory inventory, List<Cost> costs, int except) {
        for (Cost cost : costs) {
            if (count(inventory, cost, except) < cost.count()) {
                return false;
            }
        }
        return true;
    }

    public static void consume(Inventory inventory, GearRank target, int except) {
        consume(inventory, costs(target), except);
    }

    public static void consume(Inventory inventory, List<Cost> costs, int except) {
        for (Cost cost : costs) {
            int left = cost.count();
            for (int i = 0; i < 36 && left > 0; i++) {
                ItemStack stack = inventory.getItem(i);
                if (i != except && cost.matches(stack)) {
                    int take = Math.min(left, stack.getCount());
                    stack.shrink(take);
                    left -= take;
                }
            }
        }
    }
}
