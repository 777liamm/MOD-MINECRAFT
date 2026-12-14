package com.heavenhell.entity;

import com.heavenhell.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
 * Lanza de sangre. Primero se FORMA delante del lanzador (la sangre se junta en espiral y se endurece en una
 * lanza que apunta a donde mira); al terminar la formación sale disparada en línea recta y atraviesa enemigos.
 */
public class BloodLanceEntity extends Entity {

    public static final int FORM_TICKS = 16;
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.62F, 0.05F, 0.10F), 1.2F);
    private static final DustParticleOptions BLOOD_FINE = new DustParticleOptions(new Vector3f(0.78F, 0.10F, 0.16F), 0.7F);

    private static final EntityDataAccessor<Boolean> DATA_FLYING =
            SynchedEntityData.defineId(BloodLanceEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerId;
    private float damage = 6.0F;
    private int life = 18;
    private final Set<Integer> alreadyHit = new HashSet<>();

    public BloodLanceEntity(EntityType<? extends BloodLanceEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static BloodLanceEntity create(Level level, LivingEntity owner, float damage) {
        BloodLanceEntity lance = new BloodLanceEntity(ModEntities.BLOOD_LANCE.get(), level);
        lance.ownerId = owner.getUUID();
        lance.damage = damage;
        lance.alignToOwner(owner, 0.0F);
        lance.xo = lance.getX();
        lance.yo = lance.getY();
        lance.zo = lance.getZ();
        level.addFreshEntity(lance);
        return lance;
    }

    public boolean isFlying() {
        return this.entityData.get(DATA_FLYING);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_FLYING, false);
    }

    /** Durante la formación la lanza flota delante del hombro del lanzador, apuntando a donde mira. */
    private void alignToOwner(LivingEntity owner, float form) {
        Vec3 look = owner.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        right = right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 pos = owner.getEyePosition()
                .add(look.scale(1.25D + 0.35D * form))
                .add(right.scale(-0.12D))
                .add(0.0D, -0.30D, 0.0D);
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
            float form = Mth.clamp(this.tickCount / (float) FORM_TICKS, 0.0F, 1.0F);
            alignToOwner(living, form);
            if (this.tickCount % 5 == 1) {
                server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BREWING_STAND_BREW,
                        SoundSource.PLAYERS, 0.7F, 0.55F + 0.1F * (this.tickCount / 5));
            }
            if (this.tickCount >= FORM_TICKS) {
                launch(server, living);
            }
            return;
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);
        BlockHitResult hit = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            impact(server, hit.getLocation(), true);
            this.discard();
            return;
        }
        damageAlong(server, owner, from, to, motion);
        if (--this.life <= 0) {
            impact(server, to, false);
            this.discard();
            return;
        }
        this.setPos(to.x, to.y, to.z);
    }

    private void launch(ServerLevel server, LivingEntity owner) {
        Vec3 look = owner.getLookAngle();
        // Retoma el punto exacto de la lanza formada y sale de ahí, en la dirección de la mirada actual.
        float yaw = (float) (Mth.atan2(-look.x, look.z) * (180.0D / Math.PI));
        float pitch = (float) (-Math.asin(Mth.clamp(look.y, -1.0D, 1.0D)) * (180.0D / Math.PI));
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.setDeltaMovement(look.normalize().scale(2.2D));
        this.entityData.set(DATA_FLYING, true);
        this.life = 16;
        server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0F, 0.7F);
        server.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.9F, 0.6F);
        server.sendParticles(BLOOD, this.getX(), this.getY(), this.getZ(), 14, 0.25D, 0.25D, 0.25D, 0.06D);
    }

    private void damageAlong(ServerLevel server, Entity owner, Vec3 from, Vec3 to, Vec3 motion) {
        AABB box = new AABB(from, to).inflate(0.8D);
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && !(e instanceof ArmorStand) && !this.alreadyHit.contains(e.getId()));
        Vec3 dir = motion.lengthSqr() > 1.0E-6D ? motion.normalize() : Vec3.ZERO;
        for (LivingEntity target : targets) {
            this.alreadyHit.add(target.getId());
            target.invulnerableTime = 0;
            if (target.hurt(this.damageSources().indirectMagic(this, owner), this.damage)) {
                target.knockback(0.6D, -dir.x, -dir.z);
                target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.2D, 0.0D));
                target.hurtMarked = true;
                server.sendParticles(BLOOD, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                        22, 0.25D, 0.35D, 0.25D, 0.12D);
                server.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.TRIDENT_HIT,
                        SoundSource.PLAYERS, 0.9F, 0.8F);
                server.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SLIME_BLOCK_BREAK,
                        SoundSource.PLAYERS, 0.8F, 0.7F);
            }
        }
    }

    /** La lanza se deshace en gotas al chocar o al agotar su alcance. */
    private void impact(ServerLevel server, Vec3 at, boolean hitBlock) {
        server.sendParticles(BLOOD, at.x, at.y, at.z, 26, 0.3D, 0.3D, 0.3D, 0.14D);
        server.sendParticles(BLOOD_FINE, at.x, at.y, at.z, 18, 0.5D, 0.5D, 0.5D, 0.05D);
        server.sendParticles(ParticleTypes.CRIMSON_SPORE, at.x, at.y, at.z, 10, 0.4D, 0.4D, 0.4D, 0.02D);
        com.heavenhell.skill.SwordAnim.impactWord(server, at, 0, com.heavenhell.skill.SpellSchool.BLOOD);
        if (hitBlock) {
            server.playSound(null, at.x, at.y, at.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 0.8F, 0.8F);
        }
    }

    // ------------------------------------------------------------------ cliente

    private void clientTick() {
        Level level = this.level();
        if (!isFlying()) {
            // La sangre se junta en espiral hacia el centro de la lanza (el radio se achica con la edad).
            float p = Mth.clamp(this.tickCount / (float) FORM_TICKS, 0.0F, 1.0F);
            double radius = 1.7D * (1.0D - p) + 0.12D;
            for (int arm = 0; arm < 5; arm++) {
                double a = this.tickCount * 0.62D + arm * (Math.PI * 2.0D / 5.0D);
                double lift = Math.sin(this.tickCount * 0.35D + arm) * 0.35D * (1.0D - p);
                level.addParticle(BLOOD, this.getX() + Math.cos(a) * radius, this.getY() + lift,
                        this.getZ() + Math.sin(a) * radius, 0.0D, 0.0D, 0.0D);
            }
            // La sangre se arranca del suelo en hilos que suben y convergen hacia la lanza.
            for (int i = 0; i < 2; i++) {
                double ang = this.random.nextDouble() * Math.PI * 2.0D;
                double r = 1.6D + this.random.nextDouble() * 0.8D;
                double px = this.getX() + Math.cos(ang) * r;
                double pz = this.getZ() + Math.sin(ang) * r;
                level.addParticle(BLOOD_FINE, px, this.getY() - 1.3D, pz,
                        -Math.cos(ang) * 0.14D, 0.16D, -Math.sin(ang) * 0.14D);
            }
            if (this.tickCount < 6) {
                // Al empezar, la sangre brota desde abajo, como arrancada del suelo.
                level.addParticle(BLOOD_FINE, this.getX() + (this.random.nextDouble() - 0.5D) * 0.8D,
                        this.getY() - 1.2D, this.getZ() + (this.random.nextDouble() - 0.5D) * 0.8D,
                        0.0D, 0.12D, 0.0D);
            }
            if (this.tickCount == FORM_TICKS - 1) {
                for (int i = 0; i < 16; i++) {
                    double a = i * (Math.PI * 2.0D / 16.0D);
                    level.addParticle(BLOOD, this.getX(), this.getY(), this.getZ(),
                            Math.cos(a) * 0.12D, 0.02D, Math.sin(a) * 0.12D);
                }
            }
        } else {
            Vec3 back = this.getDeltaMovement().normalize().scale(-0.9D);
            level.addParticle(BLOOD, this.getX() + back.x * this.random.nextDouble(), this.getY() + back.y * this.random.nextDouble(),
                    this.getZ() + back.z * this.random.nextDouble(), 0.0D, -0.01D, 0.0D);
            level.addParticle(BLOOD_FINE, this.getX() + back.x, this.getY() + back.y + (this.random.nextDouble() - 0.5D) * 0.15D,
                    this.getZ() + back.z, 0.0D, -0.02D, 0.0D);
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
