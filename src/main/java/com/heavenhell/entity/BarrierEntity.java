package com.heavenhell.entity;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Barrera dibujada por un Maestro de barreras. Muro: frena el paso y los proyectiles. Domo: mantiene afuera a los
 * enemigos. Prisión: encierra a los que están dentro. Prisma: devuelve proyectiles. "Ruptura" la activa.
 */
public class BarrierEntity extends Entity {

    public static final int WALL = 0;
    public static final int DOME = 1;
    public static final int CAGE = 2;
    public static final int PRISM = 3;

    private static final EntityDataAccessor<Integer> DATA_SHAPE = SynchedEntityData.defineId(BarrierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(BarrierEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(BarrierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CHARGING = SynchedEntityData.defineId(BarrierEntity.class, EntityDataSerializers.BOOLEAN);

    private ServerPlayer owner;
    private float power = 1.0F;
    private final Set<Integer> prisoners = new HashSet<>();
    private final Set<Integer> rammed = new HashSet<>();
    private int ramTicks;

    public BarrierEntity(EntityType<? extends BarrierEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static BarrierEntity raise(ServerPlayer owner, int shape, Vec3 pos, float yaw, float size, int life, float power) {
        BarrierEntity b = new BarrierEntity(ModEntities.BARRIER.get(), owner.level());
        b.entityData.set(DATA_SHAPE, shape);
        b.entityData.set(DATA_SIZE, size);
        b.entityData.set(DATA_LIFE, life);
        b.owner = owner;
        b.power = power;
        b.setPos(pos.x, pos.y, pos.z);
        b.setYRot(yaw);
        b.yRotO = yaw;
        if (shape == CAGE) {
            for (LivingEntity e : b.foes(b.box(0.0D))) {
                b.prisoners.add(e.getId());
            }
        }
        owner.level().addFreshEntity(b);
        return b;
    }

    public int getShape() {
        return this.entityData.get(DATA_SHAPE);
    }

    public float getSize() {
        return this.entityData.get(DATA_SIZE);
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    public boolean isCharging() {
        return this.entityData.get(DATA_CHARGING);
    }

    public ServerPlayer getOwnerPlayer() {
        return owner;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SHAPE, WALL);
        this.entityData.define(DATA_SIZE, 2.0F);
        this.entityData.define(DATA_LIFE, 200);
        this.entityData.define(DATA_CHARGING, false);
    }

    private Vec3 forward() {
        float r = this.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0.0D, Mth.cos(r));
    }

    private AABB box(double extra) {
        double s = getSize() + extra;
        return new AABB(getX() - s, getY() - 0.5D - extra, getZ() - s, getX() + s, getY() + Math.max(3.0D, getSize()) + extra, getZ() + s);
    }

    private boolean ally(Entity e) {
        if (e == owner) {
            return true;
        }
        return owner != null && e instanceof ServerPlayer p
                && ModCapabilities.get(p).getFaction() == ModCapabilities.get(owner).getFaction();
    }

    private List<LivingEntity> foes(AABB area) {
        return this.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e.isAlive() && !(e instanceof ArmorStand) && !ally(e) && !e.isSpectator());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (isCharging()) {
                this.setPos(this.position().add(forward().scale(0.8D)));
            }
            return;
        }
        if (owner == null || !owner.isAlive() || owner.level() != this.level() || this.tickCount > getLife()) {
            discard();
            return;
        }
        if (isCharging()) {
            ram();
            return;
        }
        switch (getShape()) {
            case WALL -> wall();
            case DOME -> dome();
            case CAGE -> cage();
            default -> prism();
        }
    }

    // ------------------------------------------------------------------ pasivo

    private void wall() {
        Vec3 n = forward();
        Vec3 side = new Vec3(-n.z, 0.0D, n.x);
        double half = getSize();
        double height = 3.0D;
        for (LivingEntity e : foes(box(1.0D))) {
            Vec3 d = e.position().subtract(position());
            double depth = d.dot(n);
            if (Math.abs(depth) < 0.45D + e.getBbWidth() * 0.5D && Math.abs(d.dot(side)) < half && d.y < height && d.y > -1.5D) {
                push(e, n.scale(depth >= 0 ? 0.42D : -0.42D));
            }
        }
        for (Projectile p : this.level().getEntitiesOfClass(Projectile.class, box(3.0D), p -> !ally(p.getOwner()))) {
            Vec3 a = p.position().subtract(position());
            Vec3 b = a.add(p.getDeltaMovement());
            double da = a.dot(n);
            double db = b.dot(n);
            if (da * db <= 0.0D && da != db) {
                Vec3 at = a.lerp(b, da / (da - db));
                if (Math.abs(at.dot(side)) < half && at.y < height && at.y > -0.5D) {
                    stop(p);
                }
            }
        }
    }

    private void dome() {
        double radius = getSize();
        Vec3 center = position();
        for (LivingEntity e : foes(box(1.5D))) {
            Vec3 d = e.position().subtract(center);
            if (d.length() < radius + 0.4D) {
                Vec3 flat = new Vec3(d.x, 0.0D, d.z);
                push(e, (flat.lengthSqr() < 1.0E-4D ? forward() : flat.normalize()).scale(0.45D));
            }
        }
        for (Projectile p : this.level().getEntitiesOfClass(Projectile.class, box(4.0D), p -> !ally(p.getOwner()))) {
            double now = p.position().distanceTo(center);
            double next = p.position().add(p.getDeltaMovement()).distanceTo(center);
            if (now > radius && next <= radius + 0.2D) {
                stop(p);
            }
        }
    }

    private void cage() {
        double half = getSize();
        for (int id : prisoners) {
            if (this.level().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                double dx = e.getX() - getX();
                double dz = e.getZ() - getZ();
                double limit = half - e.getBbWidth() * 0.5D;
                double cx = Mth.clamp(dx, -limit, limit);
                double cz = Mth.clamp(dz, -limit, limit);
                double dy = e.getY() - getY();
                if (cx != dx || cz != dz || dy > 2.6D) {
                    e.teleportTo(getX() + cx, getY() + Math.min(dy, 2.6D), getZ() + cz);
                    e.setDeltaMovement(Vec3.ZERO);
                    e.hurtMarked = true;
                }
            }
        }
    }

    private void prism() {
        double radius = getSize();
        for (Projectile p : this.level().getEntitiesOfClass(Projectile.class, box(3.0D), p -> !ally(p.getOwner()))) {
            double now = p.position().distanceTo(position().add(0.0D, 1.0D, 0.0D));
            double next = p.position().add(p.getDeltaMovement()).distanceTo(position().add(0.0D, 1.0D, 0.0D));
            if (next < radius + 0.5D && next < now) {
                p.setDeltaMovement(p.getDeltaMovement().scale(-1.1D));
                p.setOwner(owner);
                p.hurtMarked = true;
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F);
            }
        }
    }

    private void stop(Projectile p) {
        p.discard();
        sound(SoundEvents.SHIELD_BLOCK, 1.5F);
    }

    private static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v.x, Math.max(e.getDeltaMovement().y, 0.08D), v.z);
        e.hurtMarked = true;
    }

    private void sound(net.minecraft.sounds.SoundEvent event, float pitch) {
        this.level().playSound(null, getX(), getY() + 1.0D, getZ(), event, SoundSource.PLAYERS, 0.8F, pitch);
    }

    // ------------------------------------------------------------------ ruptura

    private void hurt(LivingEntity e, float amount) {
        e.invulnerableTime = 0;
        e.hurt(owner.damageSources().indirectMagic(this, owner), amount * power);
    }

    /** Activa la barrera: cada forma hace algo distinto. */
    public void detonate() {
        if (owner == null || isCharging()) {
            return;
        }
        switch (getShape()) {
            case WALL -> {
                this.entityData.set(DATA_CHARGING, true);
                ramTicks = 0;
                sound(SoundEvents.BEACON_POWER_SELECT, 1.5F);
                return;
            }
            case DOME -> {
                for (LivingEntity e : foes(box(3.5D))) {
                    Vec3 d = e.position().subtract(position());
                    if (d.length() < getSize() + 3.5D) {
                        hurt(e, 9.0F);
                        Vec3 out = new Vec3(d.x, 0.0D, d.z).normalize().scale(1.2D);
                        e.setDeltaMovement(out.x, 0.45D, out.z);
                        e.hurtMarked = true;
                    }
                }
            }
            case CAGE -> {
                for (int id : prisoners) {
                    if (this.level().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                        hurt(e, 14.0F);
                    }
                }
            }
            default -> {
                Vec3 look = owner.getLookAngle();
                Vec3 from = position().add(0.0D, 1.0D, 0.0D);
                Set<Integer> done = new HashSet<>();
                for (double t = 1.0D; t <= 16.0D; t += 0.8D) {
                    Vec3 at = from.add(look.scale(t));
                    for (LivingEntity e : foes(new AABB(at, at).inflate(1.0D))) {
                        if (done.add(e.getId())) {
                            hurt(e, 10.0F);
                        }
                    }
                    ((net.minecraft.server.level.ServerLevel) this.level()).sendParticles(
                            net.minecraft.core.particles.ParticleTypes.END_ROD, at.x, at.y, at.z, 2, 0.05D, 0.05D, 0.05D, 0.0D);
                }
            }
        }
        sound(SoundEvents.SHIELD_BREAK, 0.8F);
        sound(SoundEvents.AMETHYST_CLUSTER_PLACE, 0.6F);
        discard();
    }

    private void ram() {
        this.setPos(this.position().add(forward().scale(0.8D)));
        for (LivingEntity e : foes(box(0.5D))) {
            Vec3 d = e.position().subtract(position());
            Vec3 n = forward();
            if (Math.abs(d.dot(n)) < 1.2D && Math.abs(d.dot(new Vec3(-n.z, 0.0D, n.x))) < getSize() + 0.4D) {
                if (rammed.add(e.getId())) {
                    hurt(e, 8.0F);
                }
                push(e, n.scale(0.95D));
            }
        }
        if (++ramTicks > 14) {
            sound(SoundEvents.SHIELD_BREAK, 1.2F);
            discard();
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
}
