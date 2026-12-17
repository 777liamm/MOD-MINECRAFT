package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Lanza de sangre. Mientras el vampiro mantiene la tecla, la sangre se junta delante de él y se endurece en una lanza
 * (la carga crece con el tiempo); al soltar, sale disparada. Una carga corta da una lanza rápida y débil que se frena
 * en el primer enemigo; una carga completa da una lanza pesada, de largo alcance, que atraviesa a varios y estalla al
 * impactar. El modelo y los efectos los dibuja el cliente (BloodLanceRenderer).
 */
public class BloodLanceEntity extends Entity {

    /** Ticks de carga hasta el máximo; coincide con el máximo de la habilidad. */
    public static final int MAX_CHARGE = 50;
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.62F, 0.05F, 0.10F), 1.1F);
    private static final DustParticleOptions BLOOD_FINE = new DustParticleOptions(new Vector3f(0.78F, 0.10F, 0.16F), 0.65F);

    private static final EntityDataAccessor<Boolean> DATA_FLYING = SynchedEntityData.defineId(BloodLanceEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_CHARGE = SynchedEntityData.defineId(BloodLanceEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(BloodLanceEntity.class, EntityDataSerializers.INT);

    private UUID ownerId;
    private float powerMul = 1.0F;
    private float damage = 6.0F;
    private float radius = 0.7F;
    private int pierce = 1;
    private int life = 18;
    private boolean locked;
    private boolean fullPing;
    private final Set<Integer> alreadyHit = new HashSet<>();

    public BloodLanceEntity(EntityType<? extends BloodLanceEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static BloodLanceEntity create(Level level, LivingEntity owner, float powerMul) {
        BloodLanceEntity lance = new BloodLanceEntity(ModEntities.BLOOD_LANCE.get(), level);
        lance.ownerId = owner.getUUID();
        lance.powerMul = powerMul;
        lance.entityData.set(DATA_OWNER, owner.getId());
        lance.alignToOwner(owner);
        lance.xo = lance.getX();
        lance.yo = lance.getY();
        lance.zo = lance.getZ();
        level.addFreshEntity(lance);
        return lance;
    }

    public boolean isFlying() {
        return this.entityData.get(DATA_FLYING);
    }

    /** 0..1: cuánto se cargó (durante la formación) o con qué carga salió disparada. */
    public float getCharge() {
        return this.entityData.get(DATA_CHARGE);
    }

    public int getOwnerEntityId() {
        return this.entityData.get(DATA_OWNER);
    }

    /** El brazo ya está empujando: la carga queda fija hasta que sale. */
    public void lockCharge(float charge) {
        this.locked = true;
        this.entityData.set(DATA_CHARGE, Mth.clamp(charge, 0.0F, 1.0F));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_FLYING, false);
        this.entityData.define(DATA_CHARGE, 0.0F);
        this.entityData.define(DATA_OWNER, -1);
    }

    /** Mientras se forma flota delante del lanzador, un poco a la derecha y abajo para no tapar la mira. */
    private void alignToOwner(LivingEntity owner) {
        Vec3 look = owner.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        right = right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 pos = owner.getEyePosition()
                .add(look.scale(1.9D))
                .add(right.scale(0.55D))
                .add(0.0D, -0.32D, 0.0D);
        this.setPos(pos.x, pos.y, pos.z);
        float yaw = (float) (Mth.atan2(-look.x, look.z) * (180.0D / Math.PI));
        float pitch = (float) (-Math.asin(Mth.clamp(look.y, -1.0D, 1.0D)) * (180.0D / Math.PI));
        this.setYRot(yaw);
        this.setXRot(pitch);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            clientTick();
            if (isFlying()) {
                Vec3 motion = this.getDeltaMovement();
                this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
            }
            return;
        }

        ServerLevel server = (ServerLevel) this.level();
        Entity owner = this.ownerId == null ? null : server.getEntity(this.ownerId);
        if (!isFlying()) {
            if (!(owner instanceof LivingEntity living) || !living.isAlive()) {
                this.discard();
                return;
            }
            alignToOwner(living);
            if (!locked) {
                float c = Mth.clamp(this.tickCount / (float) MAX_CHARGE, 0.0F, 1.0F);
                this.entityData.set(DATA_CHARGE, c);
                // La sangre burbujea cada vez más rápido y más agudo a medida que se carga.
                if (this.tickCount % 6 == 2) {
                    server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BREWING_STAND_BREW,
                            SoundSource.PLAYERS, 0.55F, 0.5F + 0.5F * c);
                }
                if (this.tickCount % 12 == 4 && c < 1.0F) {
                    server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.HONEY_BLOCK_SLIDE,
                            SoundSource.PLAYERS, 0.5F, 0.6F + 0.5F * c);
                }
                if (c >= 1.0F && !fullPing) {
                    fullPing = true;
                    server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                            SoundSource.PLAYERS, 1.0F, 0.55F);
                    server.sendParticles(BLOOD, this.getX(), this.getY(), this.getZ(), 20, 0.5D, 0.5D, 0.5D, 0.1D);
                }
            }
            return;
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);
        BlockHitResult hit = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
        if (damageAlong(server, owner, from, end, motion)) {
            impact(server, owner, end, false);
            this.discard();
            return;
        }
        if (hit.getType() != HitResult.Type.MISS) {
            impact(server, owner, hit.getLocation(), true);
            this.discard();
            return;
        }
        if (--this.life <= 0) {
            impact(server, owner, to, false);
            this.discard();
            return;
        }
        this.setPos(to.x, to.y, to.z);
    }

    /** Sale disparada con la carga acumulada: más carga = más daño, más velocidad, más alcance y atraviesa más. */
    public void launch(ServerLevel server, LivingEntity owner) {
        float c = getCharge();
        Vec3 look = owner.getLookAngle();
        float yaw = (float) (Mth.atan2(-look.x, look.z) * (180.0D / Math.PI));
        float pitch = (float) (-Math.asin(Mth.clamp(look.y, -1.0D, 1.0D)) * (180.0D / Math.PI));
        this.setYRot(yaw);
        this.setXRot(pitch);
        double speed = Mth.lerp(c, 1.7F, 3.0F);
        double range = Mth.lerp(c, 11.0F, 38.0F);
        this.damage = Mth.lerp((float) Math.pow(c, 1.15D), 4.0F, 15.0F) * powerMul;
        this.radius = Mth.lerp(c, 0.65F, 1.0F);
        this.pierce = c < 0.35F ? 1 : c < 0.8F ? 3 : 99;
        this.life = Math.max(1, Mth.ceil(range / speed));
        this.setDeltaMovement(look.normalize().scale(speed));
        this.entityData.set(DATA_FLYING, true);
        server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.9F + 0.3F * c, 0.8F - 0.3F * c);
        server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.9F, 0.55F);
        server.sendParticles(BLOOD, this.getX(), this.getY(), this.getZ(), 10 + (int) (16 * c), 0.25D, 0.25D, 0.25D, 0.07D);
    }

    /** Daña a lo que toca el recorrido. Devuelve true si la lanza se agotó (ya atravesó todo lo que podía). */
    private boolean damageAlong(ServerLevel server, Entity owner, Vec3 from, Vec3 to, Vec3 motion) {
        AABB box = new AABB(from, to).inflate(radius + 0.1D);
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && !(e instanceof ArmorStand) && !this.alreadyHit.contains(e.getId()));
        Vec3 dir = motion.lengthSqr() > 1.0E-6D ? motion.normalize() : Vec3.ZERO;
        float c = getCharge();
        boolean spent = false;
        for (LivingEntity target : targets) {
            this.alreadyHit.add(target.getId());
            target.invulnerableTime = 0;
            if (target.hurt(this.damageSources().indirectMagic(this, owner), this.damage)) {
                target.knockback(0.4D + 0.9D * c, -dir.x, -dir.z);
                target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.18D, 0.0D));
                target.hurtMarked = true;
                Vec3 at = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ());
                ShadowRiteEntity.spawn(server, at, ShadowRiteEntity.BLOOD_BURST, 12, 0.55F + 0.35F * c, 1.0F, null);
                server.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.9F, 0.8F);
                server.playSound(null, at.x, at.y, at.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 0.9F, 0.65F);
            }
            if (--pierce <= 0) {
                spent = true;
                break;
            }
        }
        return spent;
    }

    /** Al chocar o agotar su alcance la lanza revienta en sangre; con carga completa el estallido hiere alrededor. */
    private void impact(ServerLevel server, Entity owner, Vec3 at, boolean hitBlock) {
        float c = getCharge();
        ShadowRiteEntity.spawn(server, at, ShadowRiteEntity.BLOOD_BURST, 18, 1.0F + 1.1F * c, 1.0F, null);
        server.sendParticles(BLOOD_FINE, at.x, at.y, at.z, 10, 0.4D, 0.4D, 0.4D, 0.05D);
        com.heavenhell.skill.SwordAnim.impactWord(server, at, 0, com.heavenhell.skill.SpellSchool.BLOOD);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
        if (hitBlock) {
            server.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 0.8F, 0.8F);
        }
        if (c >= 0.9F) {
            server.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.6F, 1.4F);
            AABB area = new AABB(at, at).inflate(3.2D);
            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, area, t -> t.isAlive() && t != owner && !(t instanceof ArmorStand))) {
                if (this.alreadyHit.contains(e.getId())) {
                    continue;
                }
                e.invulnerableTime = 0;
                if (e.hurt(this.damageSources().indirectMagic(this, owner), this.damage * 0.4F)) {
                    Vec3 away = e.position().subtract(at).multiply(1.0D, 0.0D, 1.0D);
                    if (away.lengthSqr() > 1.0E-4D) {
                        away = away.normalize();
                        e.knockback(0.9D, -away.x, -away.z);
                    }
                    e.hurtMarked = true;
                }
            }
        }
    }

    // ------------------------------------------------------------------ cliente

    private void clientTick() {
        Level level = this.level();
        if (isFlying()) {
            Vec3 back = this.getDeltaMovement().normalize().scale(-1.2D);
            if (this.tickCount % 2 == 0) {
                level.addParticle(BLOOD_FINE, this.getX() + back.x * this.random.nextDouble(), this.getY() + back.y * this.random.nextDouble() - 0.05D,
                        this.getZ() + back.z * this.random.nextDouble(), 0.0D, -0.02D, 0.0D);
            }
        } else if (this.tickCount % 3 == 0) {
            // Gotas que se desprenden de la lanza mientras se forma.
            level.addParticle(BLOOD_FINE, this.getX() + (this.random.nextDouble() - 0.5D) * 0.8D, this.getY() - 0.1D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * 0.8D, 0.0D, -0.03D, 0.0D);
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
