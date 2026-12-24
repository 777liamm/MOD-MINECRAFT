package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.MobSpellEntity;
import com.heavenhell.entity.SpellFormEntity;
import com.heavenhell.skill.SkillManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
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
    private static final int FEATHERS = 4;
    private static final int VERDICT = 5;
    private static final int DEVOUR = 6;
    private static final int SPIT = 7;

    private final boolean light;
    private int dashCooldown = 60;
    private int parryCooldown = 40;
    private boolean dashHit;
    /** Poderes propios: serafin (plumas, sentencia) o gloton (devorar, bilis). */
    private int firstCooldown = 60;
    private int secondCooldown = 160;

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
        if (this.firstCooldown > 0) {
            this.firstCooldown--;
        }
        if (this.secondCooldown > 0) {
            this.secondCooldown--;
        }
    }

    @Override
    protected String animationFor(int action) {
        return switch (action) {
            case SLASH -> "slash";
            case DASH -> "dash";
            case FEATHERS -> "feathers";
            case VERDICT -> "verdict";
            case DEVOUR -> "devour";
            case SPIT -> "spit";
            default -> "parry";
        };
    }

    @Override
    protected void chooseAction(LivingEntity target) {
        double dist = this.distanceTo(target);
        if (this.light && dist > 3.0D && dist < 14.0D && this.secondCooldown <= 0 && this.onGround()) {
            this.secondCooldown = 220;
            startAction(VERDICT, 40, 20);
            play(SoundEvents.BEACON_POWER_SELECT, 1.5F, 1.4F);
        } else if (this.light && dist > 4.0D && dist < 18.0D && this.firstCooldown <= 0) {
            this.firstCooldown = 130;
            startAction(FEATHERS, 32, 16);
            play(SoundEvents.ELYTRA_FLYING, 0.5F, 1.8F);
        } else if (!this.light && dist < 8.0D && this.secondCooldown <= 0) {
            this.secondCooldown = 240;
            startAction(DEVOUR, 44, 26);
            play(SoundEvents.WARDEN_ROAR, 1.0F, 1.4F);
        } else if (!this.light && dist > 4.0D && dist < 16.0D && this.firstCooldown <= 0) {
            this.firstCooldown = 140;
            startAction(SPIT, 32, 20);
            play(SoundEvents.HOGLIN_ANGRY, 1.0F, 0.6F);
        } else if (dist < 3.0D) {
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
        } else {
            this.getNavigation().stop();
            if (action == FEATHERS && tick == 18 && target != null) {
                feathers(target);
            } else if (action == VERDICT && tick == 20 && target != null) {
                verdict(target.position());
            } else if (action == DEVOUR) {
                devour(tick);
            } else if (action == SPIT && tick == 18 && target != null) {
                spit(target);
            }
        }
    }

    /** Siete plumas-cuchilla en abanico desde las alas. */
    private void feathers(LivingEntity target) {
        Vec3 from = this.position().add(0.0D, 2.0D, 0.0D);
        Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(from).normalize();
        for (int i = -3; i <= 3; i++) {
            Vec3 dir = aim.yRot(i * 0.17F);
            MobSpellEntity.shoot((ServerLevel) this.level(), this, MobSpellEntity.Kind.FEATHER, from.add(dir.scale(0.9D)),
                    dir.scale(1.0D), power(0.7F));
        }
        play(SoundEvents.TRIDENT_THROW, 1.0F, 1.5F);
        play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 1.2F);
    }

    /** Tres hileras de espadas de luz que avanzan desde donde clava la alabarda. */
    private void verdict(Vec3 toward) {
        ServerLevel level = (ServerLevel) this.level();
        Vec3 start = this.position();
        Vec3 ahead = toward.subtract(start).multiply(1, 0, 1).normalize();
        float damage = power(1.5F);
        play(SoundEvents.ANVIL_LAND, 0.5F, 1.6F);
        for (int row = -1; row <= 1; row++) {
            Vec3 dir = ahead.yRot(row * 0.55F);
            for (int i = 0; i < 5; i++) {
                double reach = 2.2D + i * 2.1D;
                Vec3 at = new Vec3(start.x + dir.x * reach, toward.y, start.z + dir.z * reach);
                SkillManager.schedule(1 + i * 3, () -> {
                    if (isAlive()) {
                        MobSpellEntity.erupt(level, this, MobSpellEntity.Kind.LIGHT_BLADE, at, damage);
                    }
                });
            }
        }
    }

    /** Aspira lo que tiene delante hacia las fauces y despues muerde; si atrapa algo, se cura. */
    private void devour(int tick) {
        ServerLevel level = (ServerLevel) this.level();
        Vec3 look = Vec3.directionFromRotation(0.0F, this.getYRot());
        Vec3 mouth = this.position().add(look.scale(0.9D)).add(0.0D, 1.2D, 0.0D);
        if (tick >= 9 && tick < 32) {
            if (tick % 8 == 1) {
                play(SoundEvents.ENDER_DRAGON_GROWL, 0.3F, 1.8F);
            }
            for (int i = 0; i < 6; i++) {
                Vec3 p = mouth.add(look.scale(1.0D + this.random.nextDouble() * 6.0D))
                        .add((this.random.nextDouble() - 0.5D) * 3.0D, (this.random.nextDouble() - 0.5D) * 1.5D, (this.random.nextDouble() - 0.5D) * 3.0D);
                Vec3 v = mouth.subtract(p).scale(0.12D);
                level.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0D);
            }
            for (LivingEntity e : foes(mouth, 8.0D)) {
                Vec3 pull = mouth.subtract(e.position().add(0, e.getBbHeight() * 0.5D, 0));
                if (pull.lengthSqr() > 1.0D && look.dot(pull.scale(-1.0D).normalize()) > 0.4D && this.hasLineOfSight(e)) {
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.7D).add(pull.normalize().scale(0.13D)));
                    e.hurtMarked = true;
                }
            }
        } else if (tick == 34) {
            play(SoundEvents.RAVAGER_ATTACK, 1.4F, 0.7F);
            for (LivingEntity e : foes(mouth.add(look.scale(0.6D)), 1.8D)) {
                if (e.hurt(this.damageSources().mobAttack(this), power(2.0F))) {
                    heal(8.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0));
                }
            }
        }
    }

    /** Tres gargajos en arco; donde caen queda un charco. */
    private void spit(LivingEntity target) {
        ServerLevel level = (ServerLevel) this.level();
        Vec3 from = this.position().add(Vec3.directionFromRotation(0.0F, this.getYRot()).scale(0.9D)).add(0.0D, 1.5D, 0.0D);
        Vec3 side = target.position().subtract(from).multiply(1, 0, 1).normalize().yRot((float) (Math.PI / 2));
        for (int i = -1; i <= 1; i++) {
            Vec3 to = target.position().add(side.scale(i * 2.6D)).add(0.0D, 0.3D, 0.0D).subtract(from);
            double flight = Mth.clamp(Math.sqrt(to.x * to.x + to.z * to.z) / 0.6D, 10.0D, 28.0D);
            Vec3 velocity = new Vec3(to.x / flight, to.y / flight + MobSpellEntity.BILE_GRAVITY * (flight + 1) / 2.0D, to.z / flight);
            MobSpellEntity.shoot(level, this, MobSpellEntity.Kind.BILE_GLOB, from, velocity, power(0.8F));
        }
        play(SoundEvents.LLAMA_SPIT, 1.4F, 0.5F);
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
