package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.Altitude;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Criatura que flota: se mantiene a cierta distancia del objetivo y un poco por encima, sin irse al cielo. */
public abstract class FloatingCreature extends RiftCreature {

    protected FloatingCreature(EntityType<? extends FloatingCreature> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2, new HoverGoal());
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        registerTargetGoals();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.getTarget() == null || getAction() != 0) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
        }
        Altitude.cap(this, 4.0D);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    private final class HoverGoal extends Goal {
        private int repath;
        private double side = 1.0D;

        HoverGoal() {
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
            if (--this.repath > 0) {
                return;
            }
            this.repath = 15;
            if (getRandom().nextInt(5) == 0) {
                this.side = -this.side;
            }
            Vec3 from = position().subtract(target.position()).multiply(1, 0, 1).normalize().yRot((float) (0.5D * this.side));
            Vec3 goal = target.position().add(from.scale(7.0D)).add(0.0D, 1.0D, 0.0D);
            getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 0.8D);
        }
    }
}
