package com.heavenhell.gear;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.progression.SystemAttribute;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;

/**
 * Suma los bonos de atributo del equipo puesto: arma en la mano principal y objetos de Curios (manto, anillos,
 * amuletos). Solo cuenta lo que es de la clase del jugador y de un rango que su nivel ya permite.
 */
public final class GearBonuses {

    private GearBonuses() {
    }

    /** Todo el equipo del Sistema que lleva puesto el jugador. */
    public static List<ItemStack> worn(ServerPlayer player) {
        List<ItemStack> list = new ArrayList<>();
        ItemStack hand = player.getMainHandItem();
        if (hand.getItem() instanceof IGear gear && gear.family().isHeld()) {
            list.add(hand);
        }
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            IItemHandlerModifiable curios = handler.getEquippedCurios();
            for (int i = 0; i < curios.getSlots(); i++) {
                ItemStack stack = curios.getStackInSlot(i);
                if (stack.getItem() instanceof IGear gear && !gear.family().isHeld()) {
                    list.add(stack);
                }
            }
        });
        return list;
    }

    public static int bonus(ServerPlayer player, SystemAttribute attribute) {
        PlayerSystemData data = ModCapabilities.get(player);
        SystemClass systemClass = data.getSystemClass();
        int total = 0;
        for (ItemStack stack : worn(player)) {
            IGear gear = (IGear) stack.getItem();
            GearRank rank = IGear.rank(stack);
            if (gear.family().fitsClass(systemClass) && data.getLevel() >= rank.requiredLevel()) {
                total += gear.family().bonus(rank, attribute);
            }
        }
        return total;
    }

    /** Número que cambia cuando cambia el equipo o lo que este da; sirve para saber cuándo recalcular. */
    public static int signature(ServerPlayer player) {
        int hash = 7;
        for (SystemAttribute attribute : SystemAttribute.values()) {
            hash = hash * 31 + bonus(player, attribute);
        }
        return hash;
    }
}
