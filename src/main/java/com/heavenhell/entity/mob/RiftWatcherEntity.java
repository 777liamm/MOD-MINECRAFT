package com.heavenhell.entity.mob;

import com.heavenhell.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.List;

/**
 * Vigía errante: un ojo flotante que no pelea. Orbita a distancia, marca al jugador (lo hace brillar para todos)
 * y llama larvas de la grieta mientras lo ve. Hay que matarlo rápido, o la pelea se llena de larvas.
 */
public class RiftWatcherEntity extends Monster {

    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(0.95F, 0.80F, 0.48F), 1.0F);
    private static final DustParticleOptions RIFT = new DustParticleOptions(new Vector3f(0.55F, 0.42F, 0.78F), 1.2F);

    public RiftWatcherEntity(EntityType<? extends RiftWatcherEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0D)
                .add(Attributes.FLYING_SPEED, 0.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new WatcherGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.9D));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        com.heavenhell.entity.Altitude.cap(this, 5.0D);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    /** Llama a dos larvas a su posición (hasta 4 cerca). */
    void summon(LivingEntity target) {
        ServerLevel level = (ServerLevel) this.level();
        List<RiftLarvaEntity> near = level.getEntitiesOfClass(RiftLarvaEntity.class, getBoundingBox().inflate(20.0D));
        if (near.size() >= 4) {
            return;
        }
        playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 0.8F, 1.5F);
        for (int i = 0; i < 2; i++) {
            RiftLarvaEntity larva = new RiftLarvaEntity(ModEntities.RIFT_LARVA.get(), level);
            double a = random.nextDouble() * Math.PI * 2.0D;
            larva.moveTo(getX() + Math.cos(a) * 1.5D, getY() - 0.5D, getZ() + Math.sin(a) * 1.5D, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(larva)) {
                larva.moveTo(getX(), getY(), getZ(), random.nextFloat() * 360.0F, 0.0F);
            }
            larva.setTarget(target);
            level.addFreshEntity(larva);
            level.sendParticles(RIFT, larva.getX(), larva.getY() + 0.3D, larva.getZ(), 14, 0.3D, 0.3D, 0.3D, 0.05D);
            level.sendParticles(GOLD, larva.getX(), larva.getY() + 0.3D, larva.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.08D);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    private static final class WatcherGoal extends Goal {
        private final RiftWatcherEntity mob;
        private int markCooldown = 60;
        private int summonCooldown = 90;
        private double angle;

        WatcherGoal(RiftWatcherEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = mob.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) {
                return;
            }
            mob.getLookControl().setLookAt(t, 30.0F, 30.0F);
            angle += 0.045D;
            Vec3 center = t.position().add(0.0D, 2.6D, 0.0D);
            Vec3 dest = center.add(Math.cos(angle) * 8.0D, 0.0D, Math.sin(angle) * 8.0D);
            mob.getMoveControl().setWantedPosition(dest.x, dest.y, dest.z, 1.0D);

            ServerLevel level = (ServerLevel) mob.level();
            if (--markCooldown <= 0 && mob.hasLineOfSight(t) && mob.distanceToSqr(t) < 28.0D * 28.0D) {
                markCooldown = 160;
                t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                mob.playSound(SoundEvents.ENDER_EYE_DEATH, 1.0F, 0.6F);
                Vec3 e = mob.position().add(0.0D, mob.getBbHeight() * 0.5D, 0.0D);
                Vec3 c = t.position().add(0.0D, t.getBbHeight() * 0.6D, 0.0D);
                for (int i = 0; i <= 16; i++) {
                    Vec3 p = e.lerp(c, i / 16.0D);
                    level.sendParticles(GOLD, p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
                }
            }
            if (--summonCooldown <= 0 && mob.distanceToSqr(t) < 24.0D * 24.0D) {
                summonCooldown = 200;
                mob.summon(t);
            }
        }
    }
}
