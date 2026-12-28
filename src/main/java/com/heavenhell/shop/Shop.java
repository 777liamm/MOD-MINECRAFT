package com.heavenhell.shop;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.faction.Faction;
import com.heavenhell.gear.ForgeCosts.Cost;
import com.heavenhell.gear.GearFamily;
import com.heavenhell.gear.GearRank;
import com.heavenhell.gear.IGear;
import com.heavenhell.registry.ModItems;
import com.heavenhell.visit.VisitorKind;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Qué ofrece cada habitante. Lo calculan igual el cliente (para mostrarlo) y el servidor (para cumplirlo).
 * Cada bando trabaja con los restos del bando contrario, que son los que puede conseguir en las mazmorras.
 */
public final class Shop {

    private Shop() {
    }

    public static List<Offer> offers(VisitorKind kind, SystemClass systemClass) {
        boolean light = kind.faction() == Faction.LIGHT;
        Item mark = light ? ModItems.DAWN_MARK.get() : ModItems.ASH_MARK.get();
        // restos del enemigo, del más común al más raro
        RegistryObject<Item> a = light ? ModItems.GLUTTON_FANG : ModItems.SERAPH_PLUME;
        RegistryObject<Item> b = light ? ModItems.FROST_SHARD : ModItems.BLINDFOLD_SHRED;
        RegistryObject<Item> c = light ? ModItems.LICH_PHYLACTERY : ModItems.OFANIM_EYE;

        List<Offer> list = new ArrayList<>();
        switch (kind.role()) {
            case SMITH -> {
                GearFamily weapon = weapon(systemClass);
                if (weapon != null) {
                    list.add(gear(weapon, GearRank.D, cost(a, 4), cost(b, 4), cost(mark, 8)));
                    list.add(gear(weapon, GearRank.C, cost(b, 6), cost(c, 3), cost(mark, 20)));
                    list.add(gear(weapon, GearRank.B, cost(c, 6), cost(ModItems.HERALD_CORE, 1), cost(mark, 45)));
                }
                list.add(gear(GearFamily.SYSTEM_RING, GearRank.D, cost(a, 6), cost(mark, 10)));
                list.add(gear(GearFamily.SYSTEM_AMULET, GearRank.D, cost(c, 3), cost(mark, 10)));
                list.add(new Offer(List.of(cost(b, 2), cost(mark, 6)),
                        () -> new ItemStack(ModItems.MANA_CRYSTAL.get()), 1, 0));
            }
            case MERCHANT -> {
                list.add(sell(mark, 6, ModItems.LESSER_MANA_CRYSTAL.get(), 1));
                list.add(sell(mark, 18, ModItems.MANA_CRYSTAL.get(), 1));
                list.add(sell(mark, 5, Items.GOLDEN_APPLE, 1));
                list.add(sell(mark, 10, ModItems.RIFT_SHARD.get(), 1));
                list.add(sell(mark, 40, ModItems.TRIAL_SEAL.get(), 1));
                list.add(sell(mark, 30, light ? ModItems.SACRED_SCRIPTURE.get() : ModItems.GRIMOIRE.get(), 1));
                list.add(sell(mark, 30, light ? ModItems.GLYPH_TABLET.get() : ModItems.ANCIENT_RELIC.get(), 1));
                list.add(sell(mark, 30, ModItems.BATTLE_VESTIGE.get(), 1));
                // lo que compra
                list.add(sell(a.get(), 1, mark, 3));
                list.add(sell(b.get(), 1, mark, 4));
                list.add(sell(c.get(), 1, mark, 6));
                list.add(sell(ModItems.HERALD_CORE.get(), 1, mark, 30));
            }
            case CAPTAIN -> {
                list.add(new Offer(List.of(cost(a, 5)), () -> new ItemStack(mark, 18), 1, 150));
                list.add(new Offer(List.of(cost(b, 5)), () -> new ItemStack(mark, 24), 10, 250));
                list.add(new Offer(List.of(cost(c, 4)), () -> new ItemStack(mark, 30), 20, 400));
                list.add(new Offer(List.of(cost(ModItems.HERALD_CORE, 1)), () -> new ItemStack(mark, 50), 25, 900));
            }
            default -> {
            }
        }
        return list;
    }

    private static Cost cost(RegistryObject<Item> item, int count) {
        return new Cost(item::get, count);
    }

    private static Cost cost(Item item, int count) {
        return new Cost(() -> item, count);
    }

    private static Offer sell(Item pay, int price, Item get, int count) {
        return new Offer(List.of(cost(pay, price)), () -> new ItemStack(get, count), 1, 0);
    }

    private static Offer gear(GearFamily family, GearRank rank, Cost... cost) {
        return new Offer(List.of(cost), () -> IGear.stack(ModItems.GEAR.get(family).get(), rank), rank.requiredLevel(), 0);
    }

    private static GearFamily weapon(SystemClass systemClass) {
        for (GearFamily family : GearFamily.values()) {
            if (family.isHeld() && !family.classes().isEmpty() && family.fitsClass(systemClass)) {
                return family;
            }
        }
        return null;
    }
}
