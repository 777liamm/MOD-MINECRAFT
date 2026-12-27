package com.heavenhell;

import com.heavenhell.config.HHConfig;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.registry.ModBlocks;
import com.heavenhell.registry.ModCreativeTabs;
import com.heavenhell.registry.ModEntities;
import com.heavenhell.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(HeavenHellMod.MODID)
public class HeavenHellMod {
    public static final String MODID = "heavenhell";
    public static final Logger LOGGER = LogUtils.getLogger();

    public HeavenHellMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        software.bernie.geckolib.GeckoLib.initialize();

        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        com.heavenhell.registry.ModParticles.PARTICLES.register(modBus);
        com.heavenhell.registry.ModSounds.SOUNDS.register(modBus);
        com.heavenhell.registry.ModFeatures.register(modBus);
        ModCreativeTabs.TABS.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener(ModCapabilities::register);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, HHConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, HHConfig.CLIENT_SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
