package com.heavenhell.entity.mob;

import com.heavenhell.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Soldado de sombra: una sombra extraída de un monstruo del Otro Mundo por un Monarca de las sombras. Sigue a su
 * dueño, ataca lo que él ataca y lo que lo ataca, y nunca lo daña. Hay dos formas: el soldado (rápido) y el
 * caballero (grande y resistente). Su fuerza crece con el nivel del dueño.
 */
public class ShadowSoldierEntity extends PathfinderMob {

    private static final EntityDataAccessor<Boolean> KNIGHT = SynchedEntityData.defineId(ShadowSoldierEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.18F, 0.13F, 0.28F), 1.2F);

    private UUID ownerId;
    private int ownerMissing;
    private int riseTicks = 24;

    public ShadowSoldierEntity(EntityType<? extends ShadowSoldierEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    /** Crea un soldado para `owner` en `pos`, con la fuerza que le da el nivel del dueño. */
    public static ShadowSoldierEntity spawn(ServerPlayer owner, boolean knight, Vec3 pos, int ownerLevel) {
        ServerLevel level = owner.serverLevel();
        ShadowSoldierEntity s = new ShadowSoldierEntity(ModEntities.SHADOW_SOLDIER.get(), level);
        s.ownerId = owner.getUUID();
        s.entityData.set(KNIGHT, knight);
        double hp = (knight ? 80.0D : 30.0D) + ownerLevel * (knight ? 1.4D : 0.7D);
        double dmg = (knight ? 9.0D : 5.5D) + ownerLevel * (knight ? 0.18D : 0.12D);
        s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        s.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dmg);
        s.getAttribute(Attributes.ARMOR).setBaseValue(knight ? 8.0D : 2.0D);
        s.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(knight ? 0.29D : 0.34D);
        s.setHealth((float) hp);
        s.moveTo(pos.x, pos.y, pos.z, owner.getYRot(), 0.0F);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new OwnerTargetGoal(this, true));
        this.targetSelector.addGoal(2, new OwnerTargetGoal(this, false));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(KNIGHT, false);
    }

    public boolean isKnight() {
        return this.entityData.get(KNIGHT);
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public ServerPlayer getOwner() {
        if (ownerId == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getServer().getPlayerList().getPlayer(ownerId);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putBoolean("Knight", isKnight());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.entityData.set(KNIGHT, tag.getBoolean("Knight"));
        this.riseTicks = 0;
    }

    /** Cuántos ticks lleva alzándose del suelo (el modelo y las partículas lo usan). */
    public int getRiseTicks() {
        return riseTicks;
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (other == getOwner()) {
            return true;
        }
        if (other instanceof ShadowSoldierEntity s && s.ownerId != null && s.ownerId.equals(ownerId)) {
            return true;
        }
        return super.isAlliedTo(other);
    }

    private boolean validTarget(LivingEntity t) {
        if (t == null || !t.isAlive() || t == getOwner() || t instanceof ArmorStand) {
            return false;
        }
        if (t instanceof ShadowSoldierEntity s && s.ownerId != null && s.ownerId.equals(ownerId)) {
            return false;
        }
        return !(t instanceof Player p) || (!p.isCreative() && !p.isSpectator());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker != null && (attacker == getOwner() || isAlliedTo(attacker))) {
            return false;
        }
        if (riseTicks > 0) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && this.level() instanceof ServerLevel level) {
            level.sendParticles(SHADOW, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 8, 0.3D, 0.4D, 0.3D, 0.03D);
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (riseTicks > 0) {
            riseTicks--;
            level.sendParticles(SHADOW, getX(), getY() + 0.2D, getZ(), 4, 0.4D, 0.1D, 0.4D, 0.04D);
            getNavigation().stop();
            return;
        }
        if (this.tickCount % 4 == 0) {
            level.sendParticles(SHADOW, getX(), getY() + getBbHeight() * 0.6D, getZ(), 1, 0.25D, getBbHeight() * 0.35D, 0.25D, 0.005D);
        }
        if (this.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + getBbHeight() * 0.9D, getZ(), 1, 0.2D, 0.2D, 0.2D, 0.0D);
        }
        // Sin dueño cerca durante un rato, la sombra se disuelve.
        if (getOwner() == null) {
            if (++ownerMissing > 600) {
                level.sendParticles(SHADOW, getX(), getY() + 1.0D, getZ(), 20, 0.4D, 0.8D, 0.4D, 0.05D);
                discard();
            }
        } else {
            ownerMissing = 0;
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SOUL_ESCAPE;
    }

    @Override
    public float getVoicePitch() {
        return isKnight() ? 0.55F : 0.75F;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(SHADOW, getX(), getY() + 1.0D, getZ(), 30, 0.4D, 0.8D, 0.4D, 0.06D);
            ServerPlayer owner = getOwner();
            if (owner != null) {
                owner.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.heavenhell.shadow_lost"), true);
            }
        }
    }

    // ------------------------------------------------------------------ comportamiento

    private static final class FollowOwnerGoal extends Goal {
        private final ShadowSoldierEntity soldier;
        private ServerPlayer owner;
        private int recalc;

        FollowOwnerGoal(ShadowSoldierEntity soldier) {
            this.soldier = soldier;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            ServerPlayer o = soldier.getOwner();
            if (o == null || o.level() != soldier.level() || soldier.riseTicks > 0) {
                return false;
            }
            this.owner = o;
            return soldier.distanceToSqr(o) > 49.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && owner.level() == soldier.level() && soldier.distanceToSqr(owner) > 12.0D;
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void tick() {
            soldier.getLookControl().setLookAt(owner, 10.0F, soldier.getMaxHeadXRot());
            if (soldier.distanceToSqr(owner) > 900.0D) {
                Vec3 p = owner.position().add((soldier.getRandom().nextDouble() - 0.5D) * 4.0D, 0.0D, (soldier.getRandom().nextDouble() - 0.5D) * 4.0D);
                soldier.teleportTo(p.x, owner.getY(), p.z);
                soldier.getNavigation().stop();
            } else if (--recalc <= 0) {
                recalc = 10;
                soldier.getNavigation().moveTo(owner, 1.3D);
            }
        }

        @Override
        public void stop() {
            soldier.getNavigation().stop();
        }
    }

    /** Ataca lo que atacó el dueño o lo que lo hirió. */
    private static final class OwnerTargetGoal extends TargetGoal {
        private final ShadowSoldierEntity soldier;
        private final boolean hurtBy;
        private LivingEntity candidate;
        private int timestamp;

        OwnerTargetGoal(ShadowSoldierEntity soldier, boolean hurtBy) {
            super(soldier, false);
            this.soldier = soldier;
            this.hurtBy = hurtBy;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            ServerPlayer owner = soldier.getOwner();
            if (owner == null || soldier.riseTicks > 0) {
                return false;
            }
            LivingEntity c = hurtBy ? owner.getLastHurtByMob() : owner.getLastHurtMob();
            int ts = hurtBy ? owner.getLastHurtByMobTimestamp() : owner.getLastHurtMobTimestamp();
            if (ts == timestamp || !soldier.validTarget(c)) {
                return false;
            }
            this.candidate = c;
            this.timestamp = ts;
            return true;
        }

        @Override
        public void start() {
            soldier.setTarget(candidate);
            super.start();
        }
    }
}
