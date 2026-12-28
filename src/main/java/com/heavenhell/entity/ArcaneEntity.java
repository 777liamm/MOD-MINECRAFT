package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Hechizo o arma de maná de un despertado. El movimiento es del servidor y el cliente lo sigue con la misma velocidad.
 * El daño lo decide la habilidad que la crea (onImpact), no la entidad.
 */
public class ArcaneEntity extends Entity {

    public enum Kind {
        FIRE(40), ICE(40), WIND(10), WAVE(18), PANEL(14), SWING(9), THRUST(11), SLAM(16), RAIN_SWORD(34), RAIN_SPEAR(34),
        RAIN_HAMMER(34),
        BOLT(30), NOVA(16), FLAME_RING(100), MARK(34), METEOR(50), ICE_SPIKES(50), ICE_FALL(24), GUST(14), TORNADO(100),
        BUBBLE(84), WHIRLPOOL(100), BLADE_RING(34);

        public final int life;

        Kind(int life) {
            this.life = life;
        }

        public boolean rain() {
            return this == RAIN_SWORD || this == RAIN_SPEAR || this == RAIN_HAMMER || this == METEOR || this == ICE_FALL;
        }

        /** Efecto de área: no choca con nada, vive su tiempo y se mueve con su velocidad. */
        public boolean zone() {
            return this == NOVA || this == FLAME_RING || this == MARK || this == ICE_SPIKES || this == GUST
                    || this == TORNADO || this == WHIRLPOOL || this == BLADE_RING;
        }

        /** Sigue a su dueño (armas en la mano). */
        public boolean held() {
            return this == SWING || this == THRUST || this == SLAM || this == BUBBLE;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ArcaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(ArcaneEntity.class, EntityDataSerializers.INT);

    private LivingEntity owner;
    /** Proyectil: al chocar (entidad o null si fue un bloque, punto). Lluvia: al clavarse. */
    private BiConsumer<LivingEntity, Vec3> onImpact;
    private final Set<Integer> passed = new HashSet<>();
    private boolean landed;

    public ArcaneEntity(EntityType<? extends ArcaneEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static ArcaneEntity spawn(LivingEntity owner, Kind kind, Vec3 pos, Vec3 velocity, BiConsumer<LivingEntity, Vec3> onImpact) {
        ArcaneEntity e = new ArcaneEntity(ModEntities.ARCANE.get(), owner.level());
        e.entityData.set(DATA_KIND, kind.ordinal());
        e.entityData.set(DATA_OWNER, owner.getId());
        e.owner = owner;
        e.onImpact = onImpact;
        e.setPos(pos.x, pos.y, pos.z);
        e.setDeltaMovement(velocity);
        Vec3 dir = velocity.lengthSqr() > 1.0E-4D && !kind.rain() ? velocity : owner.getLookAngle();
        e.setYRot((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F);
        e.setXRot((float) (-Math.asin(Mth.clamp(dir.normalize().y, -1.0D, 1.0D)) * Mth.RAD_TO_DEG));
        e.yRotO = e.getYRot();
        e.xRotO = e.getXRot();
        owner.level().addFreshEntity(e);
        return e;
    }

    public Kind getKind() {
        return Kind.values()[Mth.clamp(this.entityData.get(DATA_KIND), 0, Kind.values().length - 1)];
    }

    public Entity getOwnerEntity() {
        return this.level().getEntity(this.entityData.get(DATA_OWNER));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_KIND, 0);
        this.entityData.define(DATA_OWNER, -1);
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = getKind();
        Entity holder = getOwnerEntity();
        if (kind.held()) {
            if (holder != null) {
                this.setPos(holder.getX(), holder.getY(), holder.getZ());
            }
            if (!this.level().isClientSide && this.tickCount > kind.life) {
                discard();
            }
            return;
        }
        Vec3 from = this.position();
        Vec3 move = this.getDeltaMovement();
        Vec3 to = from.add(move);
        if (kind.zone()) {
            this.setPos(to);
            if (!this.level().isClientSide && this.tickCount > kind.life) {
                discard();
            }
            return;
        }
        if (kind.rain()) {
            // cae hasta tocar el suelo y queda clavada un momento
            if (!this.level().isClientSide && this.tickCount > kind.life) {
                discard();
                return;
            }
            if (!move.equals(Vec3.ZERO)) {
                HitResult ground = clip(from, to);
                if (ground.getType() != HitResult.Type.MISS) {
                    this.setPos(ground.getLocation());
                    this.setDeltaMovement(Vec3.ZERO);
                    if (!this.level().isClientSide && !landed && onImpact != null) {
                        landed = true;
                        onImpact.accept(null, ground.getLocation());
                    }
                    // el meteoro y los cristales de la ventisca revientan; las armas quedan clavadas
                    if (!this.level().isClientSide && (kind == Kind.METEOR || kind == Kind.ICE_FALL)) {
                        discard();
                    }
                } else {
                    this.setPos(to);
                }
            }
            return;
        }
        if (this.level().isClientSide) {
            this.setPos(to);
            return;
        }
        if (this.tickCount > kind.life || owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        boolean pierce = kind == Kind.WIND || kind == Kind.WAVE;
        double reach = kind == Kind.WAVE ? 1.7D : kind == Kind.WIND ? 1.3D : kind == Kind.PANEL ? 0.8D : 0.35D;
        if (onImpact != null) {
            AABB sweep = new AABB(from, to).inflate(reach);
            for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, sweep,
                    t -> t != owner && t.isAlive() && t.isPickable())) {
                if (passed.add(target.getId())) {
                    onImpact.accept(target, target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D));
                    if (!pierce) {
                        discard();
                        return;
                    }
                }
            }
            if (!pierce) {
                HitResult hit = clip(from, to);
                if (hit.getType() != HitResult.Type.MISS) {
                    onImpact.accept(null, hit.getLocation());
                    discard();
                    return;
                }
            }
        }
        this.setPos(to);
    }

    private HitResult clip(Vec3 from, Vec3 to) {
        return this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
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
}
