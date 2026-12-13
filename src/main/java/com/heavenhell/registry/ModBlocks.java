package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.block.SystemForgeBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HeavenHellMod.MODID);

    public static final RegistryObject<Block> SYSTEM_FORGE = BLOCKS.register("system_forge",
            () -> new SystemForgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(4.0F, 1200.0F)
                    .sound(SoundType.ANVIL)
                    .lightLevel(state -> 7)
                    .requiresCorrectToolForDrops()));

    private ModBlocks() {
    }
}
