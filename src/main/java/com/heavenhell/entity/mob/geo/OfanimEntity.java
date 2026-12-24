package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.MobSpellEntity;
import com.heavenhell.entity.SpellFormEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ofanim: ruedas llenas de ojos. La Mirada fija un punto y lo atraviesa con luz; el Juicio revienta a su alrededor. */
public class OfanimEntity extends FloatingCreature {

    private static final int GAZE = 1;
    private static final int JUDGMENT = 2;
    private static final int EYES = 3;
    private static final int BIND = 4;

    private Vec3 aim = Vec3.ZERO;
    private int judgmentCooldown = 80;
    private int eyesCooldown = 150;
    private int bindCooldown = 60;

    public OfanimEntity(EntityType<? extends OfanimEntity> type, Level level) {
        super(type, level);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FLYING_SPEED, 0.4D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public boolean isLight() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.judgmentCooldown > 0) {
            this.judgmentCooldown--;
        }
        if (this.eyesCooldown > 0) {
            this.eyesCooldown--;
        }
        if (this.bindCooldown > 0) {
            this.bindCooldown--;
        }
    }

    @Override
    protected String animationFor(int action) {
        return action == GAZE ? "gaze" : action == JUDGMENT ? "judgment" : action == EYES ? "eyes" : "bind";
    }

    @Override
    protected void chooseAction(LivingEntity target) {
        if (this.distanceTo(target) < 7.0D && this.judgmentCooldown <= 0) {
            this.judgmentCooldown = 160;
            startAction(JUDGMENT, 40, 30);
            this.playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 0.6F);
            SpellFormEntity.circle((ServerLevel) this.level(), SpellFormEntity.HOLY, this.position(), 6.0F, 30);
        } else if (this.eyesCooldown <= 0) {
            this.eyesCooldown = 280;
            startAction(EYES, 48, 20);
        } else if (this.bindCooldown <= 0 && this.distanceTo(target) < 16.0D) {
            this.bindCooldown = 200;
            startAction(BIND, 30, 6);
            this.playSound(SoundEvents.BEACON_AMBIENT, 2.0F, 1.2F);
        } else {
            startAction(GAZE, 40, 30);
            this.aim = chest(target);
            this.playSound(SoundEvents.BEACON_AMBIENT, 2.0F, 1.8F);
        }
    }

    private static Vec3 chest(LivingEntity e) {
        return e.position().add(0.0D, e.getBbHeight() * 0.6D, 0.0D);
    }

    @Override
    protected void performAction(int action, int tick) {
        ServerLevel level = (ServerLevel) this.level();
        Vec3 eye = this.position().add(0.0D, 1.5D, 0.0D);
        LivingEntity target = getTarget();
        if (action == GAZE) {
            // Sigue al objetivo hasta el tick 17; despues la linea queda fija y se puede esquivar.
            if (tick < 17 && target != null) {
                this.aim = chest(target);
            }
            Vec3 dir = this.aim.subtract(eye).normalize();
            face(this.aim);
            if (tick < 24 && tick % 2 == 0) {
                for (double d = 1.5D; d < 18.0D; d += 1.2D) {
                    Vec3 p = eye.add(dir.scale(d));
                    level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            if (tick == 24) {
                Vec3 end = eye.add(dir.scale(22.0D));
                HitResult wall = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (wall.getType() != HitResult.Type.MISS) {
                    end = wall.getLocation();
                }
                double length = end.distanceTo(eye);
                for (double d = 1.0D; d < length; d += 1.0D) {
                    SpellFormEntity.blast(level, SpellFormEntity.HOLY, eye.add(dir.scale(d)), 0.55F, 10);
                }
                SpellFormEntity.blast(level, SpellFormEntity.HOLY, end, 1.8F, 14);
                this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.0F, 1.7F);
                for (LivingEntity e : foes(eye.add(dir.scale(length / 2)), length / 2 + 1.0D)) {
                    Vec3 to = chest(e).subtract(eye);
                    double along = to.dot(dir);
                    if (along > 0 && along < length && to.subtract(dir.scale(along)).length() < 1.1D) {
                        e.hurt(damageSources().indirectMagic(this, this), power(1.4F));
                    }
                }
            }
        } else if (action == EYES && tick == 6) {
            MobSpellEntity.attach(level, this, MobSpellEntity.Kind.GAZE_EYE, this, power(1.6F));
        } else if (action == BIND && tick == 16 && target != null && this.hasLineOfSight(target)) {
            MobSpellEntity.attach(level, this, MobSpellEntity.Kind.HALO_BIND, target, power(0.4F));
        } else if (action == JUDGMENT && tick == 28) {
            SpellFormEntity.blast(level, SpellFormEntity.HOLY, eye, 5.5F, 18);
            SpellFormEntity.rings(level, SpellFormEntity.HOLY, this.position(), 4.0F, 3.0F, 20);
            this.playSound(SoundEvents.BEACON_DEACTIVATE, 2.0F, 1.6F);
            this.playSound(SoundEvents.GENERIC_EXPLODE, 0.7F, 1.5F);
            for (LivingEntity e : foes(this.position().add(0, 1, 0), 6.0D)) {
                e.hurt(damageSources().indirectMagic(this, this), power(1.5F));
                e.knockback(1.4D, this.getX() - e.getX(), this.getZ() - e.getZ());
                e.hurtMarked = true;
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }
}
