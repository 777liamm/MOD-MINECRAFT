package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.MobSpellEntity;
import com.heavenhell.skill.SkillManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Arquero ciego de la luz. La venda no le estorba: tiene una punteria perfecta y apunta adonde vas a estar, no
 * donde estas. Ademas hace llover flechas, amarra con raices y salta hacia atras si lo acorralan.
 */
public class BlindArcherEntity extends RiftCreature {

    private static final int SHOOT = 1;
    private static final int VOLLEY = 2;
    private static final int ROOTS = 3;
    private static final int LEAP = 4;

    private static final double ARROW_SPEED = 2.4D;

    private int volleyCooldown = 120;
    private int rootsCooldown = 60;
    private int leapCooldown = 40;
    /** Ultima posicion del objetivo y cuanto avanza por tick, para apuntar por delante. */
    private Vec3 lastTargetPos = Vec3.ZERO;
    private Vec3 targetSpeed = Vec3.ZERO;
    private int trackedId = -1;

    public BlindArcherEntity(EntityType<? extends BlindArcherEntity> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public boolean isLight() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new KeepDistanceGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        registerTargetGoals();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        track();
        if (this.volleyCooldown > 0) {
            this.volleyCooldown--;
        }
        if (this.rootsCooldown > 0) {
            this.rootsCooldown--;
        }
        if (this.leapCooldown > 0) {
            this.leapCooldown--;
        }
    }

    /** Mide el movimiento del objetivo (el servidor no conoce bien la velocidad de un jugador). */
    private void track() {
        LivingEntity target = getTarget();
        if (this.level().isClientSide || target == null) {
            this.trackedId = -1;
            return;
        }
        Vec3 now = target.position();
        if (target.getId() == this.trackedId) {
            Vec3 step = now.subtract(this.lastTargetPos).multiply(1, 0, 1);
            // Un teletransporte no cuenta como carrera.
            this.targetSpeed = step.lengthSqr() > 1.0D ? Vec3.ZERO : this.targetSpeed.scale(0.5D).add(step.scale(0.5D));
        } else {
            this.targetSpeed = Vec3.ZERO;
        }
        this.trackedId = target.getId();
        this.lastTargetPos = now;
    }

    @Override
    protected String animationFor(int action) {
        return switch (action) {
            case SHOOT -> "shoot";
            case VOLLEY -> "volley";
            case ROOTS -> "roots";
            default -> "leap";
        };
    }

    @Override
    protected void chooseAction(LivingEntity target) {
        double dist = this.distanceTo(target);
        if (dist < 4.0D && this.leapCooldown <= 0 && this.onGround()) {
            this.leapCooldown = 100;
            startAction(LEAP, 16, 4);
        } else if (dist < 12.0D && this.rootsCooldown <= 0) {
            this.rootsCooldown = 180;
            startAction(ROOTS, 28, 10);
            this.playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.0F, 1.2F);
        } else if (dist < 22.0D && this.volleyCooldown <= 0) {
            this.volleyCooldown = 200;
            startAction(VOLLEY, 36, 20);
            this.playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.0F, 0.7F);
        } else if (dist < 22.0D) {
            startAction(SHOOT, 30, 14);
            this.playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.0F, 0.9F);
        }
    }

    @Override
    protected void performAction(int action, int tick) {
        LivingEntity target = getTarget();
        ServerLevel level = (ServerLevel) this.level();
        this.getNavigation().stop();
        if (action == SHOOT && tick == 20 && target != null) {
            Vec3 aim = lead(target, eye().distanceTo(target.position()) / ARROW_SPEED);
            loose(level, aim, ARROW_SPEED, power(1.1F));
        } else if (action == VOLLEY && tick == 22 && target != null) {
            // Las flechas tardan en caer: la lluvia va adonde va el objetivo.
            volley(level, target.position().add(this.targetSpeed.scale(14.0D)));
            this.playSound(SoundEvents.ARROW_SHOOT, 1.2F, 0.6F);
        } else if (action == ROOTS && tick == 16 && target != null) {
            this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F);
            MobSpellEntity.erupt(level, this, MobSpellEntity.Kind.VINES, target.position().add(this.targetSpeed.scale(12.0D)), power(0.8F));
        } else if (action == LEAP && tick == 2 && target != null) {
            Vec3 away = this.position().subtract(target.position()).multiply(1, 0, 1).normalize();
            face(target.position());
            this.setDeltaMovement(away.x * 0.95D, 0.45D, away.z * 0.95D);
            this.hurtMarked = true;
            this.playSound(SoundEvents.PHANTOM_FLAP, 1.0F, 1.6F);
        }
    }

    private Vec3 eye() {
        return this.position().add(0.0D, 1.5D, 0.0D);
    }

    /** Direccion hacia donde estara el pecho del objetivo dentro de `ticks`. */
    private Vec3 lead(LivingEntity target, double ticks) {
        return target.position().add(this.targetSpeed.scale(ticks)).add(0.0D, target.getBbHeight() * 0.6D, 0.0D)
                .subtract(eye()).normalize();
    }

    private void loose(ServerLevel level, Vec3 aim, double speed, float damage) {
        MobSpellEntity.shoot(level, this, MobSpellEntity.Kind.ARROW, eye().add(aim.scale(0.9D)), aim.scale(speed), damage);
        this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.5F);
        this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.8F);
    }

    /** Siete flechas que caen: la primera sobre el objetivo, las demas alrededor. */
    private void volley(ServerLevel level, Vec3 center) {
        float damage = power(1.2F);
        for (int i = 0; i < 7; i++) {
            double angle = i * Math.PI / 3.0D + this.random.nextDouble() * 0.5D;
            double off = i == 0 ? 0.0D : 2.2D + this.random.nextDouble() * 1.6D;
            Vec3 at = center.add(Math.cos(angle) * off, 0.0D, Math.sin(angle) * off);
            SkillManager.schedule(1 + i * 3, () -> {
                if (isAlive()) {
                    MobSpellEntity.erupt(level, this, MobSpellEntity.Kind.SKY_ARROW, at, damage);
                }
            });
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    private final class KeepDistanceGoal extends Goal {
        private int repath;

        KeepDistanceGoal() {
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
            double dist = distanceTo(target);
            if (--this.repath > 0) {
                return;
            }
            this.repath = 10;
            if (dist < 6.0D) {
                Vec3 away = DefaultRandomPos.getPosAway(BlindArcherEntity.this, 10, 4, target.position());
                if (away != null) {
                    getNavigation().moveTo(away.x, away.y, away.z, 1.1D);
                }
            } else if (dist > 16.0D || !hasLineOfSight(target)) {
                getNavigation().moveTo(target, 1.0D);
            } else {
                getNavigation().stop();
                face(target.position());
            }
        }
    }
}
