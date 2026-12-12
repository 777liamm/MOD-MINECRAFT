package com.heavenhell.registry;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.AuraSlashEntity;
import com.heavenhell.entity.BloodLanceEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HeavenHellMod.MODID);

    /** Corte de aura: proyectil con forma de media luna (oscuro o de luz). */
    public static final RegistryObject<EntityType<AuraSlashEntity>> AURA_SLASH = ENTITIES.register("aura_slash",
            () -> EntityType.Builder.<AuraSlashEntity>of(AuraSlashEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .fireImmune()
                    .noSave()
                    .build("aura_slash"));

    /** Lanza de sangre: se forma delante del lanzador y luego sale disparada. */
    public static final RegistryObject<EntityType<BloodLanceEntity>> BLOOD_LANCE = ENTITIES.register("blood_lance",
            () -> EntityType.Builder.<BloodLanceEntity>of(BloodLanceEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .noSave()
                    .build("blood_lance"));

    private ModEntities() {
    }
}
