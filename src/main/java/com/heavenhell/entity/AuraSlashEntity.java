package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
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
    private static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(AuraSlashEntity.class, EntityDataSerializers.INT);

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
        slash.entityData.set(DATA_LIFE, slash.life);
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

    /** Escala con la que nació el tajo. */
    public float getBaseScale() {
        return this.entityData.get(DATA_SCALE);
    }

    /** Escala actual: el tajo se ensancha a medida que recorre su camino. */
    public float getSlashScale() {
        float p = Mth.clamp(this.tickCount / (float) Math.max(1, getLifeTicks()), 0.0F, 1.0F);
        return getBaseScale() * (0.75F + 0.85F * p);
    }

    public int getLifeTicks() {
        return this.entityData.get(DATA_LIFE);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(3.5D * getBaseScale() + 2.0D);
    }

    public float getRoll() {
        return this.entityData.get(DATA_ROLL);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_VARIANT, DARK);
        this.entityData.define(DATA_SCALE, 1.0F);
        this.entityData.define(DATA_ROLL, 0.0F);
        this.entityData.define(DATA_LIFE, 20);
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
                    boolean light = getVariant() == LIGHT;
                    server.sendParticles(light ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                            p.x, p.y, p.z, 26, 0.5D * getSlashScale(), 0.5D * getSlashScale(), 0.5D * getSlashScale(), 0.12D);
                    server.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    server.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.5F, light ? 1.5F : 0.8F);
                }
                this.discard();
                return;
            }
            damageAlong(from, to, motion);
            scarGround(to);
            if (this.tickCount % 3 == 0 && this.level() instanceof ServerLevel server) {
                server.playSound(null, to.x, to.y, to.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                        0.5F, getVariant() == LIGHT ? 1.2F : 0.55F);
            }
            if (--this.life <= 0) {
                this.discard();
                return;
            }
        } else {
            spawnTrail();
        }
        this.setPos(to.x, to.y, to.z);
    }

    /** Si el tajo pasa cerca del suelo levanta tierra y deja polvo, como si arrastrara el camino. */
    private void scarGround(Vec3 at) {
        if (!(this.level() instanceof ServerLevel server) || this.tickCount % 2 != 0) {
            return;
        }
        BlockPos base = BlockPos.containing(at.x, at.y, at.z);
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos pos = base.below(dy);
            BlockState state = server.getBlockState(pos);
            if (!state.isAir() && state.getRenderShape() != RenderShape.INVISIBLE) {
                double spread = 1.6D * getSlashScale();
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        at.x, pos.getY() + 1.05D, at.z, 7, spread, 0.1D, spread, 0.22D);
                break;
            }
        }
    }

    private void damageAlong(Vec3 from, Vec3 to, Vec3 motion) {
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        Entity owner = server.getEntity(this.ownerId);
        float scale = getSlashScale();
        boolean light = getVariant() == LIGHT;
        AABB box = new AABB(from, to).inflate(0.6D + 0.9D * scale);
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && !(e instanceof ArmorStand) && !this.alreadyHit.contains(e.getId()));
        Vec3 dir = motion.lengthSqr() > 1.0E-6D ? motion.normalize() : Vec3.ZERO;
        for (LivingEntity target : targets) {
            this.alreadyHit.add(target.getId());
            target.invulnerableTime = 0;
            if (target.hurt(this.damageSources().indirectMagic(this, owner), this.damage)) {
                target.knockback(1.0D, -dir.x, -dir.z);
                target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.28D, 0.0D));
                target.hurtMarked = true;
                double cy = target.getY() + target.getBbHeight() * 0.5D;
                server.sendParticles(light ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                        target.getX(), cy, target.getZ(), 22, 0.35D, 0.45D, 0.35D, 0.16D);
                server.sendParticles(ParticleTypes.CRIT, target.getX(), cy, target.getZ(), 14, 0.3D, 0.4D, 0.3D, 0.4D);
                server.sendParticles(ParticleTypes.EXPLOSION, target.getX(), cy, target.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                server.playSound(null, target.getX(), cy, target.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, light ? 1.3F : 0.7F);
                if (this.alreadyHit.size() <= 2) {
                    com.heavenhell.skill.SwordAnim.impactWord(server, new Vec3(target.getX(), cy + 0.4D, target.getZ()), 3,
                            light ? com.heavenhell.skill.SpellSchool.HOLY : com.heavenhell.skill.SpellSchool.SHADOW);
                }
            }
        }
    }

    /** Partículas del tajo: chispas del borde delantero y una estela que se arrastra hacia atrás. */
    private void spawnTrail() {
        float scale = getSlashScale();
        boolean light = getVariant() == LIGHT;
        Quaternionf q = new Quaternionf()
                .rotateY((float) Math.toRadians(-this.getYRot()))
                .rotateX((float) Math.toRadians(this.getXRot()))
                .rotateZ((float) Math.toRadians(getRoll()));
        Vector3f fwd = q.transform(new Vector3f(0.0F, 0.0F, 1.0F));
        float radius = 2.3F * scale;
        for (int i = 0; i < 6; i++) {
            float si = (this.random.nextFloat() * 2.0F - 1.0F);
            float theta = si * 1.15F;
            Vector3f local = new Vector3f(radius * Mth.sin(theta),
                    radius * (Mth.cos(theta) - 1.0F) + radius * 0.30F,
                    -1.25F * scale * si * si);
            q.transform(local);
            double px = this.getX() + local.x;
            double py = this.getY() + local.y;
            double pz = this.getZ() + local.z;
            double back = 0.04D + this.random.nextDouble() * 0.08D;
            this.level().addParticle(light ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME, px, py, pz,
                    -fwd.x * back, -fwd.y * back + 0.01D, -fwd.z * back);
        }
        if (this.random.nextInt(2) == 0) {
            float si = (this.random.nextFloat() * 2.0F - 1.0F) * 0.9F;
            Vector3f local = new Vector3f(radius * Mth.sin(si * 1.15F), radius * (Mth.cos(si * 1.15F) - 1.0F) + radius * 0.30F, 0.0F);
            q.transform(local);
            this.level().addParticle(light ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.LARGE_SMOKE,
                    this.getX() + local.x, this.getY() + local.y, this.getZ() + local.z,
                    (this.random.nextDouble() - 0.5D) * 0.1D, 0.04D, (this.random.nextDouble() - 0.5D) * 0.1D);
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
