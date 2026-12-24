package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.SpellFormEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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
 * Cuerpo a cuerpo de cada bando. El serafin lancero cruza la alabarda y las alas y bloquea lo que venga de frente;
 * el gloton abisal aguanta mas golpes, bloquea menos y sus garras marchitan.
 */
public class BladeCreatureEntity extends RiftCreature {

    private static final int SLASH = 1;
    private static final int DASH = 2;
    private static final int PARRY = 3;

    private final boolean light;
    private int dashCooldown = 60;
    private int parryCooldown = 40;
    private boolean dashHit;

    public BladeCreatureEntity(EntityType<? extends BladeCreatureEntity> type, Level level, boolean light) {
        super(type, level);
        this.light = light;
        this.xpReward = 12;
        this.setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder createAttributes(boolean light) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, light ? 34.0D : 42.0D)
                .add(Attributes.ARMOR, light ? 8.0D : 3.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, light ? 0.3D : 0.27D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public boolean isLight() {
        return this.light;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new ChaseGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        registerTargetGoals();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.dashCooldown > 0) {
            this.dashCooldown--;
        }
        if (this.parryCooldown > 0) {
            this.parryCooldown--;
        }
    }

    @Override
    protected String animationFor(int action) {
        return action == SLASH ? "slash" : action == DASH ? "dash" : "parry";
    }

    @Override
    protected void chooseAction(LivingEntity target) {
        double dist = this.distanceTo(target);
        if (dist < 3.0D) {
            startAction(SLASH, 26, 12);
        } else if (dist > 4.5D && dist < 11.0D && this.dashCooldown <= 0 && this.onGround()) {
            this.dashCooldown = 120;
            this.dashHit = false;
            startAction(DASH, 30, 16);
            play(SoundEvents.TRIDENT_RIPTIDE_1, 0.5F, 1.7F);
        }
    }

    @Override
    protected void performAction(int action, int tick) {
        LivingEntity target = getTarget();
        if (action == SLASH) {
            this.getNavigation().stop();
            if (tick == 9 || tick == 17) {
                Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
                play(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, tick == 9 ? 1.1F : 1.3F);
                for (LivingEntity e : foes(this.position().add(look.scale(1.6D)).add(0, 1, 0), 2.0D)) {
                    strike(e, power(tick == 9 ? 0.8F : 1.0F));
                }
            }
        } else if (action == DASH) {
            this.getNavigation().stop();
            if (tick == 16 && target != null) {
                Vec3 to = target.position().subtract(this.position());
                Vec3 flat = new Vec3(to.x, 0.0D, to.z);
                double speed = Math.min(2.2D, 0.35D + flat.length() * 0.2D);
                this.setDeltaMovement(flat.normalize().scale(speed).add(0.0D, 0.25D, 0.0D));
                this.hurtMarked = true;
                play(SoundEvents.TRIDENT_THROW, 1.0F, 0.8F);
                SpellFormEntity.blast((ServerLevel) this.level(), light ? SpellFormEntity.HOLY : SpellFormEntity.UMBRA,
                        this.position().add(0, 1, 0), 1.2F, 10);
            }
            if (tick > 16 && tick < 26 && !this.dashHit) {
                for (LivingEntity e : foes(this.position().add(0, 1, 0), 1.6D)) {
                    this.dashHit = true;
                    strike(e, power(1.6F));
                    e.knockback(0.8D, this.getX() - e.getX(), this.getZ() - e.getZ());
                }
            }
        } else if (action == PARRY) {
            this.getNavigation().stop();
        }
    }

    private void strike(LivingEntity e, float damage) {
        if (e.hurt(this.damageSources().mobAttack(this), damage) && !this.light) {
            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 50, 0));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity from = source.getDirectEntity();
        if (!this.level().isClientSide && from != null) {
            Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
            Vec3 to = from.position().subtract(this.position()).multiply(1, 0, 1).normalize();
            boolean front = look.dot(to) > 0.3D;
            if (front && getAction() == 0 && this.parryCooldown <= 0 && this.random.nextFloat() < (this.light ? 0.55F : 0.25F)) {
                this.parryCooldown = 100;
                startAction(PARRY, 30, 4);
            }
            if (front && getAction() == PARRY) {
                play(SoundEvents.SHIELD_BLOCK, 1.0F, 1.4F);
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        this.playSound(sound, volume, pitch);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.light ? SoundEvents.IRON_GOLEM_HURT : SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.light ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.RAVAGER_DEATH;
    }

    private final class ChaseGoal extends Goal {
        private int repath;

        ChaseGoal() {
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
                getNavigation().moveTo(target, 1.05D);
            }
        }
    }
}
