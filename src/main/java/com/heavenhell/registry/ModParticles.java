package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Partículas propias del mod. Los sprites están en textures/particle y se declaran en particles/*.json. */
public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, HeavenHellMod.MODID);

    /** Gota de sangre que cae con gravedad y deja una mancha al tocar el suelo. */
    public static final RegistryObject<SimpleParticleType> BLOOD_DROP = PARTICLES.register("blood_drop", () -> new SimpleParticleType(false));
    /** Nube espesa de sangre que se abre y se deshilacha. */
    public static final RegistryObject<SimpleParticleType> BLOOD_MIST = PARTICLES.register("blood_mist", () -> new SimpleParticleType(false));
    /** Esquirla de cristal de sangre que gira y rebota. */
    public static final RegistryObject<SimpleParticleType> BLOOD_SHARD = PARTICLES.register("blood_shard", () -> new SimpleParticleType(false));
    /** Mancha plana sobre el suelo. */
    public static final RegistryObject<SimpleParticleType> BLOOD_SPLAT = PARTICLES.register("blood_splat", () -> new SimpleParticleType(false));
    /** Corona de sangre que se expande por el suelo; la velocidad X indica su tamaño, la Y cuánto dura. */
    public static final RegistryObject<SimpleParticleType> BLOOD_RING = PARTICLES.register("blood_ring", () -> new SimpleParticleType(false));
    /** Gota que viaja en espiral hasta un punto; la velocidad es el desplazamiento hasta ese punto. */
    public static final RegistryObject<SimpleParticleType> BLOOD_MOTE = PARTICLES.register("blood_mote", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
