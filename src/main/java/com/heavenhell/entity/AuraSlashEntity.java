package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Corte de aura: una media luna de energía que viaja en línea recta atravesando a los enemigos que toca.
 * Se detiene al chocar con un bloque. Variante 0 = oscura, 1 = de luz.
 */
public class AuraSlashEntity extends Entity {

    public static final int DARK = 0;
    public static final int LIGHT = 1;

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(AuraSlashEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(AuraSlashEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL =
            SynchedEntityData.defineId(AuraSlashEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerId;
    private float damage = 4.0F;
    private int life = 20;
    private final Set<Integer> alreadyHit = new HashSet<>();

    public AuraSlashEntity(EntityType<? extends AuraSlashEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Crea y lanza un corte desde `origin` en la dirección `dir`. */
    public static AuraSlashEntity fire(Level level, LivingEntity owner, Vec3 origin, Vec3 dir, int variant,
                                       float rollDegrees, float scale, float damage, float range, float speed) {
        AuraSlashEntity slash = new AuraSlashEntity(ModEntities.AURA_SLASH.get(), level);
        Vec3 d = dir.normalize();
        slash.ownerId = owner.getUUID();
        slash.damage = damage;
        slash.life = Math.max(1, Mth.ceil(range / speed));
        slash.entityData.set(DATA_VARIANT, variant);
        slash.entityData.set(DATA_SCALE, scale);
        slash.entityData.set(DATA_ROLL, rollDegrees);
        slash.setPos(origin.x, origin.y, origin.z);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * (180.0D / Math.PI));
        float pitch = (float) (-Math.asin(Mth.clamp(d.y, -1.0D, 1.0D)) * (180.0D / Math.PI));
        slash.setYRot(yaw);
        slash.setXRot(pitch);
        slash.yRotO = yaw;
        slash.xRotO = pitch;
        slash.setDeltaMovement(d.scale(speed));
        level.addFreshEntity(slash);
        return slash;
    }

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT);
    }

    public float getSlashScale() {
        return this.entityData.get(DATA_SCALE);
    }

    public float getRoll() {
        return this.entityData.get(DATA_ROLL);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_VARIANT, DARK);
        this.entityData.define(DATA_SCALE, 1.0F);
        this.entityData.define(DATA_ROLL, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);

        if (!this.level().isClientSide) {
            BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this));
            if (hit.getType() != HitResult.Type.MISS) {
                if (this.level() instanceof ServerLevel server) {
                    Vec3 p = hit.getLocation();
                    server.sendParticles(getVariant() == LIGHT ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                            p.x, p.y, p.z, 8, 0.25D, 0.25D, 0.25D, 0.05D);
                }
                this.discard();
                return;
            }
            damageAlong(from, to, motion);
            if (--this.life <= 0) {
                this.discard();
                return;
            }
        } else {
            spawnTrail();
        }
        this.setPos(to.x, to.y, to.z);
    }

    private void damageAlong(Vec3 from, Vec3 to, Vec3 motion) {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        Entity owner = server.getEntity(this.ownerId);
        float scale = getSlashScale();
        AABB box = new AABB(from, to).inflate(0.45D + 0.6D * scale);
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && !(e instanceof ArmorStand) && !this.alreadyHit.contains(e.getId()));
        Vec3 dir = motion.lengthSqr() > 1.0E-6D ? motion.normalize() : Vec3.ZERO;
        for (LivingEntity target : targets) {
            this.alreadyHit.add(target.getId());
            target.invulnerableTime = 0;
            if (target.hurt(this.damageSources().indirectMagic(this, owner), this.damage)) {
                target.knockback(0.45D, -dir.x, -dir.z);
                server.sendParticles(getVariant() == LIGHT ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 10, 0.3D, 0.4D, 0.3D, 0.08D);
            }
        }
    }

    private void spawnTrail() {
        float scale = getSlashScale();
        double roll = Math.toRadians(getRoll());
        double yaw = Math.toRadians(this.getYRot());
        for (int i = 0; i < 2; i++) {
            double u = (this.random.nextDouble() * 2.0D - 1.0D) * 1.4D * scale;
            double sx = Math.cos(yaw) * Math.cos(roll) * u;
            double sz = Math.sin(yaw) * Math.cos(roll) * u;
            double sy = Math.sin(roll) * u + 0.3D * scale * (1.0D - Math.abs(u) / (1.4D * scale));
            this.level().addParticle(getVariant() == LIGHT ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX() + sx, this.getY() + sy, this.getZ() + sz, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }
}
