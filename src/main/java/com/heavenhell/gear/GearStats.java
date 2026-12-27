package com.heavenhell.gear;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.ClientPlayerData;
import com.heavenhell.progression.SystemAttribute;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/** Lo que comparten todas las piezas de equipo: modificadores de arma, nombre y texto de información. */
public final class GearStats {

    // Los mismos identificadores que usa vanilla para el daño y la velocidad de la mano principal.
    private static final UUID BASE_ATTACK_DAMAGE = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
    private static final UUID BASE_ATTACK_SPEED = UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");

    private GearStats() {
    }

    public static Multimap<Attribute, AttributeModifier> modifiers(IGear gear, ItemStack stack, EquipmentSlot slot,
                                                                   Multimap<Attribute, AttributeModifier> fallback) {
        GearFamily family = gear.family();
        if (slot != EquipmentSlot.MAINHAND || !family.isWeapon()) {
            return fallback;
        }
        // El maná ya viene incluido en las armas del mod.
        double damage = family.damage(IGear.rank(stack)) + ManaCrystals.mana(IGear.rank(stack)) * family.damageFactor();
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE, "Weapon modifier", damage - 1.0D,
                AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED, "Weapon modifier", family.attackSpeed() - 4.0D,
                AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    public static Component name(IGear gear, ItemStack stack, Component base) {
        GearRank rank = IGear.rank(stack);
        return Component.literal("[" + rank.letter() + "] ").withStyle(rank.color()).append(base.copy().withStyle(rank.color()));
    }

    /** Texto de información con el aspecto del Sistema. Se ve en el cliente: compara con su nivel y su clase. */
    public static void tooltip(IGear gear, ItemStack stack, List<Component> lines) {
        GearFamily family = gear.family();
        GearRank rank = IGear.rank(stack);
        lines.add(Component.translatable("gear." + HeavenHellMod.MODID + ".header", rank.letter()).withStyle(ChatFormatting.DARK_AQUA));

        if (!family.classes().isEmpty()) {
            Component names = null;
            for (SystemClass c : family.classes()) {
                names = names == null ? c.getDisplayName() : Component.empty().append(names).append(", ").append(c.getDisplayName());
            }
            boolean ok = family.classes().contains(ClientPlayerData.getSystemClass());
            lines.add(Component.translatable("gear." + HeavenHellMod.MODID + ".class", names)
                    .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED));
        } else {
            lines.add(Component.translatable("gear." + HeavenHellMod.MODID + ".any_class").withStyle(ChatFormatting.GRAY));
        }

        boolean levelOk = ClientPlayerData.getLevel() >= rank.requiredLevel() && ClientPlayerData.isActive();
        lines.add(Component.translatable("gear." + HeavenHellMod.MODID + ".level", rank.requiredLevel())
                .withStyle(levelOk ? ChatFormatting.GREEN : ChatFormatting.RED));

        for (SystemAttribute attribute : SystemAttribute.values()) {
            int bonus = family.bonus(rank, attribute);
            if (bonus > 0) {
                lines.add(Component.literal("  +" + bonus + " ").append(Component.translatable(attribute.getNameKey()))
                        .withStyle(ChatFormatting.AQUA));
            }
        }
        lines.add(Component.translatable("gear." + HeavenHellMod.MODID + ".fallback").withStyle(ChatFormatting.DARK_GRAY));
    }
}
