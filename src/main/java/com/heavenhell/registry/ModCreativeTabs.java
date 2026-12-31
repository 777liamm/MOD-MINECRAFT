package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HeavenHellMod.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + HeavenHellMod.MODID))
                    .icon(() -> new ItemStack(ModItems.AWAKENING_KEY.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.AWAKENING_KEY.get());
                        output.accept(ModItems.ABADDON_SEAL.get());
                        output.accept(ModItems.HERALD_SEAL_LIGHT.get());
                        output.accept(ModItems.HERALD_SEAL_DARK.get());
                        output.accept(ModItems.RIFT_SHARD.get());
                        output.accept(ModItems.TRIAL_SEAL.get());
                        output.accept(ModItems.LESSER_MANA_CRYSTAL.get());
                        output.accept(ModItems.MANA_CRYSTAL.get());
                        output.accept(ModItems.GREATER_MANA_CRYSTAL.get());
                        output.accept(ModItems.GRIMOIRE.get());
                        output.accept(ModItems.SACRED_SCRIPTURE.get());
                        output.accept(ModItems.GLYPH_TABLET.get());
                        output.accept(ModItems.ANCIENT_RELIC.get());
                        output.accept(ModItems.BATTLE_VESTIGE.get());
                        for (var cls : com.heavenhell.classes.SystemClass.values()) {
                            for (var skill : com.heavenhell.skill.Skills.forClass(cls)) {
                                if (!skill.isPassive()) {
                                    output.accept(com.heavenhell.item.SkillGrimoireItem.of(skill));
                                }
                            }
                        }
                        output.accept(ModItems.VISITOR_EGG_VESPERA.get());
                        output.accept(ModItems.VISITOR_EGG_MALAKAR.get());
                        output.accept(ModItems.VISITOR_EGG_AURELIO.get());
                        output.accept(ModItems.VISITOR_EGG_ILSE.get());
                        ModItems.RESIDENT_EGGS.values().forEach(egg -> output.accept(egg.get()));
                        for (var item : java.util.List.of(ModItems.SERAPH_PLUME, ModItems.BLINDFOLD_SHRED, ModItems.OFANIM_EYE,
                                ModItems.GLUTTON_FANG, ModItems.FROST_SHARD, ModItems.LICH_PHYLACTERY, ModItems.HERALD_CORE,
                                ModItems.DAWN_MARK, ModItems.ASH_MARK)) {
                            output.accept(item.get());
                        }
                        output.accept(ModItems.RIFT_LARVA_SPAWN_EGG.get());
                        output.accept(ModItems.RIFT_WATCHER_SPAWN_EGG.get());
                        output.accept(ModItems.STONE_CREEPER_SPAWN_EGG.get());
                        output.accept(ModItems.SERAPH_LANCER_SPAWN_EGG.get());
                        output.accept(ModItems.BLIND_ARCHER_SPAWN_EGG.get());
                        output.accept(ModItems.OFANIM_SPAWN_EGG.get());
                        output.accept(ModItems.ABYSS_GLUTTON_SPAWN_EGG.get());
                        output.accept(ModItems.FROST_STALKER_SPAWN_EGG.get());
                        output.accept(ModItems.LICH_SPAWN_EGG.get());
                        output.accept(ModItems.SYSTEM_FORGE.get());
                        output.accept(ModItems.ABYSS_FEATHER.get());
                        output.accept(ModItems.ABADDON_HEART.get());
                        for (com.heavenhell.gear.GearFamily family : com.heavenhell.gear.GearFamily.values()) {
                            for (com.heavenhell.gear.GearRank rank : com.heavenhell.gear.GearRank.values()) {
                                output.accept(com.heavenhell.gear.IGear.stack(ModItems.GEAR.get(family).get(), rank));
                            }
                        }
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
