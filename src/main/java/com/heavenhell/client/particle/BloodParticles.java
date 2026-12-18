package com.heavenhell.client.particle;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.registry.ModParticles;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registra los proveedores de las partículas de sangre y reúne utilidades comunes. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BloodParticles {

    private BloodParticles() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.BLOOD_DROP.get(), BloodDropParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLOOD_MIST.get(), BloodMistParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLOOD_SHARD.get(), BloodShardParticle.Provider::new);
        event.registerSpriteSet(ModParticles.BLOOD_SPLAT.get(), BloodFlatParticle.SplatProvider::new);
        event.registerSpriteSet(ModParticles.BLOOD_RING.get(), BloodFlatParticle.RingProvider::new);
        event.registerSpriteSet(ModParticles.BLOOD_MOTE.get(), BloodMoteParticle.Provider::new);
    }

    /** Sube la luz de la partícula hasta un mínimo (0..15 por canal) para que no se pierda del todo en la oscuridad. */
    static int lift(int packed, int minBlock, int minSky) {
        int block = Math.max(packed & 0xFFFF, minBlock << 4);
        int sky = Math.max(packed >>> 16, minSky << 4);
        return (sky << 16) | block;
    }
}
