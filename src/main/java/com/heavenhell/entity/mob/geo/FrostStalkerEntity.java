package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.MobSpellEntity;
import com.heavenhell.skill.SkillManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Acechador de escarcha: elfo demoniaco del hielo. Lanza dagas en abanico, desaparece y reaparece a la espalda,
 * clava las dagas para levantar una hilera de picos y encierra a su presa en una prision de hielo.
 */
public class FrostStalkerEntity extends RiftCreature {

    private static final int SLASH = 1;
    private static final int THROW = 2;
    private static final int STEP = 3;
    private static final int SPIKES = 4;
    private static final int PRISON = 5;

    private int throwCooldown = 20;
    private int stepCooldown = 70;
    private int spikesCooldown = 100;
    private int prisonCooldown = 180;

    public FrostStalkerEntity(EntityType<? extends FrostStalkerEntity> type, Level level) {
        super(type, level);
        this.xpReward = 15;
        this.setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.ARMOR, 3.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public boolean isLight() {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new StalkGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        registerTargetGoals();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.throwCooldown > 0) {
            this.throwCooldown--;
        }
        if (this.stepCooldown > 0) {
            this.stepCooldown--;
        }
        if (this.spikesCooldown > 0) {
            this.spikesCooldown--;
        }
        if (this.prisonCooldown > 0) {
            this.prisonCooldown--;
        }
    }

    @Override
    protected String animationFor(int action) {
        return switch (action) {
            case SLASH -> "slash";
            case THROW -> "throw";
            case STEP -> "step";
            case SPIKES -> "spikes";
            default -> "prison";
        };
    }

    @Override
    protected void chooseAction(LivingEntity target) {
        double dist = this.distanceTo(target);
        if (dist < 3.0D) {
            startAction(SLASH, 26, 14);
        } else if (dist < 10.0D && this.prisonCooldown <= 0) {
            this.prisonCooldown = 300;
            startAction(PRISON, 32, 4);
            this.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.0F, 1.6F);
        } else if (dist < 13.0D && this.spikesCooldown <= 0 && this.onGround()) {
            this.spikesCooldown = 170;
            startAction(SPIKES, 36, 20);
            this.playSound(SoundEvents.PLAYER_HURT_FREEZE, 1.0F, 1.2F);
        } else if (dist < 16.0D && this.stepCooldown <= 0 && this.onGround()) {
            this.stepCooldown = 150;
            startAction(STEP, 30, 14);
            this.playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F, 1.5F);
        } else if (dist < 16.0D && this.throwCooldown <= 0) {
            this.throwCooldown = 70;
            startAction(THROW, 28, 12);
            this.playSound(SoundEvents.TRIDENT_RETURN, 0.8F, 1.7F);
        }
    }

    @Override
    protected void performAction(int action, int tick) {
        LivingEntity target = getTarget();
        ServerLevel level = (ServerLevel) this.level();
        this.getNavigation().stop();
        if (action == SLASH && (tick == 9 || tick == 17)) {
            cut(power(tick == 9 ? 0.7F : 0.9F), tick == 9 ? 1.2F : 1.4F);
        } else if (action == THROW && tick == 16 && target != null) {
            Vec3 from = this.position().add(0.0D, 1.4D, 0.0D);
            Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D).subtract(from).normalize();
            for (int i = -1; i <= 1; i++) {
                Vec3 dir = aim.yRot(i * 0.22F);
                MobSpellEntity.shoot(level, this, MobSpellEntity.Kind.ICE_DAGGER, from.add(dir.scale(0.8D)),
                        dir.scale(1.1D), power(0.8F));
            }
            this.playSound(SoundEvents.TRIDENT_THROW, 1.0F, 1.6F);
        } else if (action == STEP) {
            if (tick == 11 && target != null) {
                appearBehind(level, target);
            } else if (tick == 17) {
                cut(power(1.7F), 0.8F);
            }
        } else if (action == SPIKES && tick == 18 && target != null) {
            line(level, target.position());
        } else if (action == PRISON && tick == 16 && target != null && this.hasLineOfSight(target)) {
            MobSpellEntity.attach(level, this, MobSpellEntity.Kind.ICE_PRISON, target, power(1.2F));
        }
    }

    private void cut(float damage, float pitch) {
        Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, pitch);
        for (LivingEntity e : foes(this.position().add(look.scale(1.5D)).add(0, 1, 0), 1.9D)) {
            if (e.hurt(this.damageSources().mobAttack(this), damage)) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                e.setTicksFrozen(Math.min(130, e.getTicksFrozen() + 40));
            }
        }
    }

    private void appearBehind(ServerLevel level, LivingEntity target) {
        Vec3 back = Vec3.directionFromRotation(0.0F, target.getYRot()).scale(-1.7D);
        Vec3 at = target.position().add(back);
        Vec3 move = at.subtract(this.position());
        if (!level.noCollision(this, this.getBoundingBox().move(move))) {
            return;
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.0D, getZ(), 25, 0.3D, 0.6D, 0.3D, 0.02D);
        this.teleportTo(at.x, at.y, at.z);
        face(target.position());
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 1.0D, at.z, 25, 0.3D, 0.6D, 0.3D, 0.02D);
    }

    /** Seis picos que avanzan hacia donde estaba el objetivo. */
    private void line(ServerLevel level, Vec3 toward) {
        Vec3 start = this.position();
        Vec3 dir = toward.subtract(start).multiply(1, 0, 1).normalize();
        float damage = power(1.3F);
        for (int i = 0; i < 6; i++) {
            Vec3 at = new Vec3(start.x + dir.x * (1.8D + i * 1.7D), toward.y, start.z + dir.z * (1.8D + i * 1.7D));
            if (i == 0) {
                MobSpellEntity.erupt(level, this, MobSpellEntity.Kind.ICE_SPIKE, at, damage);
            } else {
                SkillManager.schedule(i * 3, () -> {
                    if (isAlive()) {
                        MobSpellEntity.erupt(level, this, MobSpellEntity.Kind.ICE_SPIKE, at, damage);
                    }
                });
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.STRAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STRAY_DEATH;
    }

    private final class StalkGoal extends Goal {
        private int repath;

        StalkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || getAction() != 0) {
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (distanceTo(target) < 2.2D) {
                getNavigation().stop();
                face(target.position());
            } else if (--this.repath <= 0) {
                this.repath = 8;
                getNavigation().moveTo(target, 1.0D);
            }
        }
    }
}
