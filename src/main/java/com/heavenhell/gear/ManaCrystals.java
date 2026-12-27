package com.heavenhell.gear;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.item.ManaCrystalItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/**
 * Cristales de maná: engarzados en el yunque, le dan maná a un arma que no es del mod. El arma pasa a pegar al menos
 * como una espada del mod del rango del cristal y deja de sufrir la penalización contra el Otro Mundo.
 * Las armas del mod ya traen el maná incluido.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class ManaCrystals {

    private static final String TAG = "HHCrystal";
    private static final UUID MODIFIER = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b000000c1");

    private ManaCrystals() {
    }

    /** Daño que aporta el maná de un arma de este rango. */
    public static double mana(GearRank rank) {
        return 3.0D + rank.ordinal();
    }

    /** Daño total de una espada del mod de ese rango: la vara con la que se mide. */
    public static double swordDamage(GearRank rank) {
        return GearFamily.DARK_SWORD.damage(rank) + mana(rank) * GearFamily.DARK_SWORD.damageFactor();
    }

    /** Rango del cristal engarzado, o null si no tiene. */
    public static GearRank rankOf(ItemStack stack) {
        var tag = stack.getTag();
        return tag != null && tag.contains(TAG) ? GearRank.byOrdinal(tag.getInt(TAG)) : null;
    }

    private static boolean ours(ItemStack stack) {
        var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && HeavenHellMod.MODID.equals(key.getNamespace());
    }

    private static boolean accepts(ItemStack stack) {
        if (stack.isEmpty() || ours(stack)) {
            return false;
        }
        return stack.getItem() instanceof ProjectileWeaponItem || stack.getItem() instanceof TridentItem
                || stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
    }

    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent event) {
        ItemStack weapon = event.getLeft();
        if (!(event.getRight().getItem() instanceof ManaCrystalItem crystal) || !accepts(weapon)) {
            return;
        }
        GearRank current = rankOf(weapon);
        if (current != null && current.ordinal() >= crystal.rank().ordinal()) {
            return;     // no se cambia por uno igual o peor
        }
        ItemStack result = weapon.copy();
        result.getOrCreateTag().putInt(TAG, crystal.rank().ordinal());
        event.setOutput(result);
        event.setCost(3);
        event.setMaterialCost(1);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onModifiers(ItemAttributeModifierEvent event) {
        GearRank rank = rankOf(event.getItemStack());
        if (rank == null || event.getSlotType() != EquipmentSlot.MAINHAND) {
            return;
        }
        var own = event.getOriginalModifiers().get(Attributes.ATTACK_DAMAGE);
        if (own.isEmpty()) {
            return;     // arcos y ballestas: el cristal solo les da maná
        }
        double current = 1.0D;
        for (AttributeModifier modifier : own) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                current += modifier.getAmount();
            }
        }
        // Las armas flojas suben hasta la espada del mod; las que ya pegan más solo ganan un punto.
        double bonus = Math.max(1.0D, swordDamage(rank) - current);
        event.addModifier(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(MODIFIER, "Heaven&Hell Cristal de maná", bonus, AttributeModifier.Operation.ADDITION));
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        GearRank rank = rankOf(event.getItemStack());
        if (rank != null) {
            event.getToolTip().add(1, Component.translatable("gear.heavenhell.crystal", rank.letter()).withStyle(ChatFormatting.AQUA));
        }
    }
}
