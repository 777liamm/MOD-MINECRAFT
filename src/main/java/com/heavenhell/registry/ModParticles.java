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

    // ---- escuelas de magia (oscuridad / almas / sagrada): sprites en textures/particle/<escuela>_*.png
    public static final RegistryObject<SimpleParticleType> UMBRA_MIST = PARTICLES.register("umbra_mist", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> UMBRA_SHARD = PARTICLES.register("umbra_shard", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> UMBRA_MOTE = PARTICLES.register("umbra_mote", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> UMBRA_RING = PARTICLES.register("umbra_ring", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> UMBRA_FLAME = PARTICLES.register("umbra_flame", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> UMBRA_EMBER = PARTICLES.register("umbra_ember", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SOUL_MIST = PARTICLES.register("soul_mist", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SOUL_SHARD = PARTICLES.register("soul_shard", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SOUL_MOTE = PARTICLES.register("soul_mote", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SOUL_RING = PARTICLES.register("soul_ring", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SOUL_FLAME = PARTICLES.register("soul_flame", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SOUL_WISP = PARTICLES.register("soul_wisp", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> HOLY_MIST = PARTICLES.register("holy_mist", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> HOLY_SHARD = PARTICLES.register("holy_shard", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> HOLY_MOTE = PARTICLES.register("holy_mote", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> HOLY_RING = PARTICLES.register("holy_ring", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> HOLY_FLAME = PARTICLES.register("holy_flame", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> HOLY_SPARK = PARTICLES.register("holy_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> HOLY_FEATHER = PARTICLES.register("holy_feather", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
