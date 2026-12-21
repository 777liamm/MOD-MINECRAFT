package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Sonidos propios de la magia (sintetizados con tools/sfx.py). */
public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HeavenHellMod.MODID);

    public static final RegistryObject<SoundEvent> DEMON_CAST = reg("demon_cast");
    public static final RegistryObject<SoundEvent> DEMON_IMPACT = reg("demon_impact");
    public static final RegistryObject<SoundEvent> HOLY_CAST = reg("holy_cast");
    public static final RegistryObject<SoundEvent> HOLY_IMPACT = reg("holy_impact");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(HeavenHellMod.MODID, name)));
    }
}
