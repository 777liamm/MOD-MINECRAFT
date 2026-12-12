package com.heavenhell.entity.mob;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Larva de grieta: se arrastra hacia el jugador y, al acercarse, se hincha y parpadea antes de estallar.
 * La mecánica es el aviso: hay un segundo para alejarse (o matarla) antes de que explote.
 */
public class RiftLarvaEntity extends Monster {

    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(RiftLarvaEntity.class, EntityDataSerializers.INT);
    private static final int FUSE_TICKS = 22;
    private static final DustParticleOptions RIFT = new DustParticleOptions(new Vector3f(0.55F, 0.42F, 0.78F), 1.2F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(0.95F, 0.80F, 0.48F), 1.0F);

    public RiftLarvaEntity(EntityType<? extends RiftLarvaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FUSE, -1);
    }

    public int getFuse() {
        return this.entityData.get(FUSE);
    }

    /** Intensidad del parpadeo blanco (0 a 1) para el render. */
    public float flash(float partialTick) {
        int fuse = getFuse();
        if (fuse < 0) {
            return 0.0F;
        }
        float t = fuse + (1.0F - partialTick);
        return ((int) (t / 2.5F)) % 2 == 0 ? 0.75F : 0.0F;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            if (getFuse() >= 0 && this.tickCount % 2 == 0) {
                this.level().addParticle(RIFT, getX() + (random.nextDouble() - 0.5D) * 0.6D, getY() + 0.3D,
                        getZ() + (random.nextDouble() - 0.5D) * 0.6D, 0.0D, 0.0D, 0.0D);
            }
            return;
        }
        LivingEntity target = getTarget();
        int fuse = getFuse();
        if (fuse < 0) {
            if (target != null && target.isAlive() && distanceToSqr(target) <= 2.7D * 2.7D) {
                this.entityData.set(FUSE, FUSE_TICKS);
                playSound(SoundEvents.CREEPER_PRIMED, 0.6F, 1.6F);
            }
            return;
        }
        // Mientras se hincha, no avanza.
        getNavigation().stop();
        if (target == null || !target.isAlive() || distanceToSqr(target) > 5.5D * 5.5D) {
            this.entityData.set(FUSE, -1);
            return;
        }
        fuse--;
        this.entityData.set(FUSE, fuse);
        if (fuse <= 0) {
            explode();
        }
    }

    private void explode() {
        ServerLevel level = (ServerLevel) this.level();
        Vec3 c = position().add(0.0D, 0.3D, 0.0D);
        level.sendParticles(RIFT, c.x, c.y, c.z, 30, 0.6D, 0.4D, 0.6D, 0.1D);
        level.sendParticles(GOLD, c.x, c.y, c.z, 14, 0.5D, 0.3D, 0.5D, 0.12D);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 8, 0.4D, 0.3D, 0.4D, 0.1D);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, getSoundSource(), 0.5F, 1.7F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_BREAK, getSoundSource(), 1.0F, 0.6F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.6D),
                e -> e != this && e.isAlive() && !(e instanceof RiftLarvaEntity) && !(e instanceof RiftWatcherEntity))) {
            e.hurt(damageSources().indirectMagic(this, this), 6.0F);
            Vec3 push = e.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            if (push.lengthSqr() > 1.0E-4D) {
                e.knockback(0.6D, -push.x, -push.z);
            }
        }
        this.discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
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
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.15F, 1.0F);
    }
}
