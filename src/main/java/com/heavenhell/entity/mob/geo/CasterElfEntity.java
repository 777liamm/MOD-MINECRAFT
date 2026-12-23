package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.SpellBoltEntity;
import com.heavenhell.entity.SpellFormEntity;
import com.heavenhell.skill.SkillManager;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Elfo a distancia. El alto elfo dispara flechas de luz; la hechicera oscura lanza orbes que marchitan.
 * Los dos hacen llover magia sobre el suelo (con sello de aviso) y saltan hacia atras si los acorralan.
 */
public class CasterElfEntity extends RiftCreature {

    private static final int SHOOT = 1;
    private static final int RAIN = 2;
    private static final int LEAP = 3;

    private final boolean light;
    private int rainCooldown = 100;
    private int leapCooldown = 40;

    public CasterElfEntity(EntityType<? extends CasterElfEntity> type, Level level, boolean light) {
        super(type, level);
        this.light = light;
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public boolean isLight() {
        return this.light;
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
        if (this.rainCooldown > 0) {
            this.rainCooldown--;
        }
        if (this.leapCooldown > 0) {
            this.leapCooldown--;
        }
    }

    @Override
    protected String animationFor(int action) {
        return action == SHOOT ? "shoot" : action == RAIN ? "rain" : "leap";
    }

    @Override
    protected void chooseAction(LivingEntity target) {
        double dist = this.distanceTo(target);
        if (dist < 4.0D && this.leapCooldown <= 0 && this.onGround()) {
            this.leapCooldown = 100;
            startAction(LEAP, 16, 4);
        } else if (dist < 20.0D && this.rainCooldown <= 0) {
            this.rainCooldown = 180;
            startAction(RAIN, 30, 30);
            play(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 1.0F, this.light ? 1.6F : 0.8F);
        } else if (dist < 20.0D) {
            startAction(SHOOT, 30, 24);
            play(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.0F, 0.8F);
        }
    }

    @Override
    protected void performAction(int action, int tick) {
        LivingEntity target = getTarget();
        ServerLevel level = (ServerLevel) this.level();
        this.getNavigation().stop();
        int school = this.light ? SpellFormEntity.HOLY : SpellFormEntity.UMBRA;
        if (action == SHOOT && tick == 20 && target != null) {
            Vec3 from = this.position().add(0.0D, 1.5D, 0.0D);
            Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D).subtract(from).normalize();
            Vec3 origin = from.add(aim.scale(0.9D));
            SpellBoltEntity.create(level, this, this.light ? SpellBoltEntity.LIGHT_LANCE : SpellBoltEntity.SHADOW_ORB,
                    origin, power(1.0F), this.light ? 1.4D : 0.75D, 28.0D, 0, false).direct(aim);
            play(this.light ? SoundEvents.TRIDENT_THROW : SoundEvents.WITHER_SHOOT, 0.7F, 1.6F);
        } else if (action == RAIN && tick == 10 && target != null) {
            rain(level, target.position(), school);
        } else if (action == LEAP && tick == 3 && target != null) {
            Vec3 away = this.position().subtract(target.position()).multiply(1, 0, 1).normalize();
            this.setDeltaMovement(away.x * 0.9D, 0.5D, away.z * 0.9D);
            this.hurtMarked = true;
            SpellFormEntity.blast(level, school, this.position().add(0, 0.5D, 0), 1.0F, 10);
            play(SoundEvents.ENDERMAN_TELEPORT, 0.5F, 1.8F);
        }
    }

    /** Tres sellos: uno bajo el objetivo y dos al lado. Un segundo despues estallan. */
    private void rain(ServerLevel level, Vec3 center, int school) {
        float damage = power(1.3F);
        for (int i = 0; i < 3; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double off = i == 0 ? 0.0D : 3.0D;
            Vec3 at = center.add(Math.cos(angle) * off, 0.0D, Math.sin(angle) * off);
            SpellFormEntity.circle(level, school, at.add(0.0D, 0.05D, 0.0D), 1.6F, 26);
            SkillManager.schedule(22 + i * 4, () -> {
                if (!isAlive()) {
                    return;
                }
                SpellFormEntity.flame(level, school, at, 1.3F, 3.5F, 14);
                level.playSound(null, at.x, at.y, at.z, this.light ? SoundEvents.AMETHYST_BLOCK_BREAK : SoundEvents.SOUL_ESCAPE,
                        getSoundSource(), 1.5F, 0.8F);
                for (LivingEntity e : foes(at.add(0, 1, 0), 1.6D)) {
                    if (e.hurt(damageSources().indirectMagic(this, this), damage) && !this.light) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                    }
                }
            });
        }
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        this.playSound(sound, volume, pitch);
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
                Vec3 away = DefaultRandomPos.getPosAway(CasterElfEntity.this, 10, 4, target.position());
                if (away != null) {
                    getNavigation().moveTo(away.x, away.y, away.z, 1.1D);
                }
            } else if (dist > 15.0D || !hasLineOfSight(target)) {
                getNavigation().moveTo(target, 1.0D);
            } else {
                getNavigation().stop();
                face(target.position());
            }
        }
    }
}
