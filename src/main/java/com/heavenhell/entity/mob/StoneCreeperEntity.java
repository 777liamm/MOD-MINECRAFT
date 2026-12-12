package com.heavenhell.entity.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Reptador de piedra: dormido parece una roca plana con púas. Si pasás cerca (o lo golpeás) despierta y se te
 * lanza encima. Después de saltar queda expuesto unos segundos (recibe más daño), y si lo perdés de vista se
 * vuelve a enterrar. Castiga a quien no mira alrededor.
 */
public class StoneCreeperEntity extends Monster {

    private static final EntityDataAccessor<Boolean> DORMANT = SynchedEntityData.defineId(StoneCreeperEntity.class, EntityDataSerializers.BOOLEAN);

    private int exposed;
    private int idle;

    public StoneCreeperEntity(EntityType<? extends StoneCreeperEntity> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !isDormant()));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DORMANT, false);
    }

    public boolean isDormant() {
        return this.entityData.get(DORMANT);
    }

    public boolean isExposed() {
        return this.exposed > 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DORMANT.equals(key)) {
            refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isDormant() ? EntityDimensions.scalable(1.0F, 0.5F) : super.getDimensions(pose);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (reason != MobSpawnType.SPAWN_EGG && reason != MobSpawnType.COMMAND) {
            this.entityData.set(DORMANT, true);
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Dormant", isDormant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DORMANT, tag.getBoolean("Dormant"));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (isDormant()) {
            setTarget(null);
            getNavigation().stop();
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
            Player near = this.level().getNearestPlayer(this, 4.5D);
            if (near != null && !near.isCreative() && !near.isSpectator() && near.isAlive()) {
                wake(near, true);
            }
            return;
        }
        if (exposed > 0) {
            exposed--;
        }
        if (getTarget() == null) {
            if (++idle > 120) {
                burrow();
            }
        } else {
            idle = 0;
        }
    }

    private void wake(@Nullable Player target, boolean leap) {
        this.entityData.set(DORMANT, false);
        this.idle = 0;
        ServerLevel level = (ServerLevel) this.level();
        BlockState below = level.getBlockState(blockPosition().below());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below.isAir() ? Blocks.STONE.defaultBlockState() : below),
                getX(), getY() + 0.2D, getZ(), 24, 0.5D, 0.2D, 0.5D, 0.1D);
        playSound(SoundEvents.DEEPSLATE_BREAK, 1.2F, 0.6F);
        if (target != null) {
            setTarget(target);
        }
        if (leap && target != null) {
            Vec3 d = target.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            d = d.lengthSqr() < 1.0E-4D ? Vec3.ZERO : d.normalize();
            setDeltaMovement(d.x * 0.85D, 0.42D, d.z * 0.85D);
            this.hurtMarked = true;
            this.exposed = 100;
        }
    }

    private void burrow() {
        this.entityData.set(DORMANT, true);
        this.exposed = 0;
        ServerLevel level = (ServerLevel) this.level();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                getX(), getY() + 0.2D, getZ(), 12, 0.4D, 0.1D, 0.4D, 0.05D);
        playSound(SoundEvents.DEEPSLATE_PLACE, 0.8F, 0.6F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isDormant() && !this.level().isClientSide) {
            wake(source.getEntity() instanceof Player p ? p : null, false);
            if (source.getEntity() instanceof Player) {
                this.exposed = 100;
            }
        }
        if (exposed > 0) {
            amount *= 1.5F;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DEEPSLATE_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DEEPSLATE_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.DEEPSLATE_STEP, 0.3F, 0.8F);
    }
}
