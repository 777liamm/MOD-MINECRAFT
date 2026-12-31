package com.heavenhell.entity.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Langosta del abismo: frágil, rápida, muerde y desaparece sola a los 30 segundos. La invoca Abadón. */
public class AbyssLocustEntity extends Monster {

    private int life = 600;
    private int biteCooldown;

    public AbyssLocustEntity(EntityType<? extends AbyssLocustEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 30, true);
        this.setNoGravity(true);
        this.xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 4.0D)
                .add(Attributes.FLYING_SPEED, 0.75D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Life", life);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.life = tag.contains("Life") ? tag.getInt("Life") : 600;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (--life <= 0) {
            discard();
            return;
        }
        com.heavenhell.entity.Altitude.cap(this, 4.0D);
        if (biteCooldown > 0) {
            biteCooldown--;
        }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive()) {
            return;
        }
        // Revolotea alrededor del objetivo en vez de ir en línea recta.
        double a = this.tickCount * 0.35D + getId();
        this.moveControl.setWantedPosition(t.getX() + Math.cos(a) * 0.9D, t.getY() + t.getBbHeight() * 0.7D + Math.sin(a * 1.3D) * 0.4D,
                t.getZ() + Math.sin(a) * 0.9D, 1.25D);
        getLookControl().setLookAt(t, 30.0F, 30.0F);
        if (biteCooldown <= 0 && distanceToSqr(t) < 2.2D * 2.2D) {
            biteCooldown = 18;
            t.hurt(damageSources().mobAttack(this), 4.0F);
            playSound(SoundEvents.BEE_STING, 0.6F, 1.8F);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }
}
