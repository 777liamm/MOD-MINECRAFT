package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import com.heavenhell.skill.MagicFx;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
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
 * Corte de aura: una media luna de energía que viaja atravesando a los enemigos que toca. Al final del recorrido (o al
 * chocar) no desaparece: frena, se parte y se deshace. La variante decide la escuela y algunas costumbres: el de aura
 * corre pegado al suelo y levanta, el de fuego prende y estalla, el de rayo salta a otros, el de viento arrastra.
 */
public class AuraSlashEntity extends Entity {

    public static final int DARK = 0;
    public static final int LIGHT = 1;
    public static final int ARCANE = 2;
    public static final int AURA = 3;
    public static final int WIND = 4;
    public static final int STORM = 5;
    public static final int FLAME = 6;

    /** Ticks que tarda en deshacerse después del recorrido. */
    public static final int DISSOLVE = 11;

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(AuraSlashEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(AuraSlashEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL =
            SynchedEntityData.defineId(AuraSlashEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(AuraSlashEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> DATA_END =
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
        if (variant == AURA) {      // nace a ras del suelo y corre horizontal
            d = new Vec3(d.x, 0.0D, d.z).lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(d.x, 0.0D, d.z).normalize();
            origin = new Vec3(origin.x, owner.getY() + 0.05D, origin.z);
        }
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
        this.entityData.define(DATA_END, -1);
    }

    /** 0 mientras viaja; de 0 a 1 mientras se deshace. */
    public float getDissolve(float partialTick) {
        int end = this.entityData.get(DATA_END);
        if (end < 0) {
            return 0.0F;
        }
        return Mth.clamp((this.tickCount + partialTick - end) / DISSOLVE, 0.001F, 1.0F);
    }

    private int school() {
        return switch (getVariant()) {
            case LIGHT -> MagicFx.HOLY;
            case DARK -> MagicFx.UMBRA;
            case AURA -> MagicFx.AURA;
            case WIND -> MagicFx.WIND;
            case STORM -> MagicFx.STORM;
            case FLAME -> MagicFx.FLAME;
            default -> MagicFx.STEEL;
        };
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        int end = this.entityData.get(DATA_END);
        if (end >= 0) {                                 // deshaciéndose: sigue por inercia y se frena
            motion = motion.scale(0.74D);
            this.setDeltaMovement(motion);
        }
        Vec3 to = from.add(motion);

        if (this.level() instanceof ServerLevel server) {
            if (end >= 0) {
                if (this.tickCount - end >= DISSOLVE) {
                    this.discard();
                    return;
                }
            } else {
                if (getVariant() == AURA) {
                    to = hugGround(server, to);
                }
                Vec3 rise = getVariant() == AURA ? new Vec3(0.0D, 0.6D, 0.0D) : Vec3.ZERO;
                BlockHitResult hit = this.level().clip(new ClipContext(from.add(rise), to.add(rise),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (hit.getType() != HitResult.Type.MISS) {
                    finish(server, hit.getLocation(), true);
                    return;
                }
                damageAlong(server, from, to, motion);
                travel(server, to);
                if (this.tickCount >= this.life) {
                    this.setPos(to.x, to.y, to.z);
                    finish(server, to, false);
                    return;
                }
            }
        }
        this.setPos(to.x, to.y, to.z);
    }

    /** El corte de aura sube escalones y baja pendientes. */
    private Vec3 hugGround(ServerLevel server, Vec3 at) {
        BlockPos pos = BlockPos.containing(at.x, at.y + 1.2D, at.z);
        for (int i = 0; i < 5; i++) {
            BlockPos below = pos.below(i);
            var shape = server.getBlockState(below).getCollisionShape(server, below);
            if (!shape.isEmpty()) {
                double top = below.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
                return top <= at.y + 1.3D ? new Vec3(at.x, top + 0.05D, at.z) : at;
            }
        }
        return new Vec3(at.x, at.y - 0.5D, at.z);
    }

    /** Termina el recorrido: queda deshaciéndose unos ticks. */
    private void finish(ServerLevel server, Vec3 at, boolean wall) {
        this.entityData.set(DATA_END, this.tickCount);
        if (wall) {
            this.setDeltaMovement(Vec3.ZERO);
            MagicFx.send(server, school(), MagicFx.CLEAVE, at, Vec3.ZERO, Mth.clamp(getBaseScale() / 3.0F, 0.2F, 1.0F));
            server.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F,
                    getVariant() == LIGHT ? 1.5F : 0.8F);
        } else {
            MagicFx.burst(server, school(), at, Mth.clamp(0.2F * getBaseScale(), 0.15F, 0.7F));
            server.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.9F, 0.6F);
        }
        if (getVariant() == FLAME) {
            flameBlast(server, at);
        }
    }

    private void flameBlast(ServerLevel server, Vec3 at) {
        Entity owner = server.getEntity(this.ownerId);
        double radius = 1.5D + getBaseScale();
        MagicFx.shock(server, MagicFx.FLAME, at, radius);
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> e.isAlive() && e != owner && !(e instanceof ArmorStand))) {
            e.invulnerableTime = 0;
            e.hurt(this.damageSources().indirectMagic(this, owner), this.damage * 0.35F);
            e.setSecondsOnFire(5);
        }
        server.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2F, 0.6F);
    }

    /** Lo que deja el tajo a su paso: polvo del suelo, sonido y, en los grandes, columnas que revientan. */
    private void travel(ServerLevel server, Vec3 at) {
        scarGround(server, at);
        if (this.tickCount % 3 == 0) {
            server.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                    0.7F, getVariant() == LIGHT ? 1.2F : 0.55F);
        }
        boolean vertical = Math.abs(getRoll()) > 70.0F;
        if (this.tickCount % 3 == 1 && (getVariant() == AURA || getBaseScale() >= 2.0F && vertical)) {
            Vec3 floor = hugGround(server, at.add(0.0D, -1.0D, 0.0D));
            if (at.y - floor.y < 3.0D) {
                MagicFx.erupt(server, school(), floor, 0.45D + 0.12D * getBaseScale(), 1.0D + 0.5D * getBaseScale());
            }
        }
    }

    /** Levanta tierra cuando pasa cerca del suelo, como si arrastrara el camino. */
    private void scarGround(ServerLevel server, Vec3 at) {
        if (this.tickCount % 2 != 0) {
            return;
        }
        BlockPos base = BlockPos.containing(at.x, at.y, at.z);
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos pos = base.below(dy);
            BlockState state = server.getBlockState(pos);
            if (!state.isAir() && state.getRenderShape() != RenderShape.INVISIBLE) {
                double spread = Math.min(2.0D, 0.8D * getSlashScale());
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        at.x, pos.getY() + 1.05D, at.z, getVariant() == AURA ? 18 : 7, spread, 0.15D, spread, 0.3D);
                break;
            }
        }
    }

    /** El golpe sigue el filo tal como se ve: ancho a lo largo de la hoja (según su giro) y fino de canto. */
    private void damageAlong(ServerLevel server, Vec3 from, Vec3 to, Vec3 motion) {
        Entity owner = server.getEntity(this.ownerId);
        float scale = getSlashScale();
        Vec3 dir = motion.lengthSqr() > 1.0E-6D ? motion.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 left = new Vec3(0.0D, 1.0D, 0.0D).cross(dir);
        left = left.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : left.normalize();
        Vec3 up = dir.cross(left).normalize();
        double roll = Math.toRadians(getRoll());
        Vec3 blade = left.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
        Vec3 edge = left.scale(-Math.sin(roll)).add(up.scale(Math.cos(roll)));
        double half = 2.1D * scale;
        double thick = 0.7D + 0.45D * scale;
        double length = from.distanceTo(to);
        if (getVariant() == AURA) {                     // la grieta: angosta y alta
            blade = up;
            edge = left;
            half = 1.9D * scale;
            thick = 0.9D + 0.3D * scale;
        }
        AABB box = new AABB(from, to).inflate(half + 2.0D);
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && !(e instanceof ArmorStand) && !this.alreadyHit.contains(e.getId()));
        for (LivingEntity target : targets) {
            Vec3 off = target.getBoundingBox().getCenter().subtract(from);
            double w = target.getBbWidth() * 0.5D;
            double h = target.getBbHeight() * 0.5D;
            double along = off.dot(dir);
            if (along < -1.0D - w || along > length + 0.8D + w
                    || Math.abs(off.dot(blade)) > half + Math.abs(blade.y) * h + (1.0D - Math.abs(blade.y)) * w
                    || Math.abs(off.dot(edge)) > thick + Math.abs(edge.y) * h + (1.0D - Math.abs(edge.y)) * w) {
                continue;
            }
            this.alreadyHit.add(target.getId());
            strike(server, owner, target, dir, this.damage);
            if (getVariant() == STORM) {
                chain(server, owner, target, dir);
            }
        }
    }

    private void strike(ServerLevel server, Entity owner, LivingEntity target, Vec3 dir, float amount) {
        target.invulnerableTime = 0;
        if (!target.hurt(this.damageSources().indirectMagic(this, owner), amount)) {
            return;
        }
        float base = getBaseScale();
        target.knockback(1.0D + 0.35D * base, -dir.x, -dir.z);
        double lift = getVariant() == AURA ? 0.75D : 0.25D + 0.08D * base;
        target.setDeltaMovement(target.getDeltaMovement().add(0.0D, lift, 0.0D));
        if (getVariant() == WIND) {                     // el viento se los lleva por delante
            target.setDeltaMovement(target.getDeltaMovement().add(dir.scale(0.7D)));
        }
        if (getVariant() == FLAME) {
            target.setSecondsOnFire(5);
        }
        target.hurtMarked = true;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 2, false, false, false));
        Vec3 at = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ());
        float power = Mth.clamp(0.25F + base / 4.0F, 0.25F, 1.0F);
        MagicFx.send(server, school(), MagicFx.CLEAVE, at, dir, power);
        MagicFx.burst(server, school(), at, 0.35F + 0.4F * power);
        if (base >= 2.0F) {
            MagicFx.shock(server, school(), target.position(), 2.2D);
        }
        server.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.2F,
                getVariant() == LIGHT ? 1.2F : 0.65F);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.25F + 0.1F * base, 1.7F);
    }

    /** El rayo salta del golpeado a los dos que tenga más cerca. */
    private void chain(ServerLevel server, Entity owner, LivingEntity first, Vec3 dir) {
        Vec3 from = first.getBoundingBox().getCenter();
        int jumps = 0;
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, first.getBoundingBox().inflate(5.0D),
                e -> e.isAlive() && e != owner && e != first && !(e instanceof ArmorStand) && !this.alreadyHit.contains(e.getId()))) {
            Vec3 to = e.getBoundingBox().getCenter();
            MagicFx.send(server, MagicFx.STORM, MagicFx.ARC, from, to.subtract(from), 1.0F);
            this.alreadyHit.add(e.getId());
            strike(server, owner, e, dir, this.damage * 0.5F);
            if (++jumps >= 2) {
                break;
            }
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
