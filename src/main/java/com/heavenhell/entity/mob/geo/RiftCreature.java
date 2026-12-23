package com.heavenhell.entity.mob.geo;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Criatura animada con GeckoLib. El servidor elige una "accion" (0 = ninguna) y la avanza tick a tick;
 * el cliente solo reproduce la animacion que corresponde, asi el golpe siempre coincide con lo que se ve.
 */
public abstract class RiftCreature extends Monster implements GeoEntity {

    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(RiftCreature.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    protected int actionTicks;
    private int actionLength;
    /** Pausa entre acciones, para que el jugador tenga una ventana. */
    protected int cooldown = 20;

    protected RiftCreature(EntityType<? extends RiftCreature> type, Level level) {
        super(type, level);
    }

    /** Altos elfos y Ofanim son de la luz; elfos oscuros y liche, de la oscuridad. */
    public abstract boolean isLight();

    /** Nombre de la animacion de cada accion. */
    protected abstract String animationFor(int action);

    /** Lo que pasa en el servidor en cada tick de la accion. */
    protected abstract void performAction(int action, int tick);

    /** Elige la siguiente accion cuando esta libre y hay objetivo a la vista. */
    protected abstract void chooseAction(LivingEntity target);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ACTION, 0);
    }

    public int getAction() {
        return this.entityData.get(DATA_ACTION);
    }

    protected void startAction(int action, int length, int pause) {
        this.entityData.set(DATA_ACTION, action);
        this.actionTicks = 0;
        this.actionLength = length;
        this.cooldown = pause;
    }

    protected void registerTargetGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide || !this.isAlive()) {
            return;
        }
        LivingEntity target = this.getTarget();
        int action = getAction();
        if (action != 0) {
            this.actionTicks++;
            if (target != null && target.isAlive() && this.actionTicks < this.actionLength / 2) {
                face(target.position());
            }
            performAction(action, this.actionTicks);
            if (this.actionTicks >= this.actionLength) {
                this.entityData.set(DATA_ACTION, 0);
            }
        } else if (this.cooldown > 0) {
            this.cooldown--;
        } else if (target != null && target.isAlive() && this.hasLineOfSight(target)) {
            chooseAction(target);
        }
    }

    protected void face(Vec3 at) {
        float yaw = (float) (Mth.atan2(at.z - this.getZ(), at.x - this.getX()) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    protected float power(float factor) {
        return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * factor;
    }

    /** Enemigos (no aliados) dentro de un radio alrededor de un punto. */
    protected List<LivingEntity> foes(Vec3 at, double radius) {
        return this.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> e != this && e.isAlive() && !isAlliedTo(e) && e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(at) <= radius + e.getBbWidth()
                        && (e instanceof Player || e == getTarget()));
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (other instanceof RiftCreature creature) {
            return creature.isLight() == isLight();
        }
        return super.isAlliedTo(other);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 4, state -> {
            int action = getAction();
            if (action != 0) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold(animationFor(action)));
            }
            return state.setAndContinue(RawAnimation.begin().thenLoop(state.isMoving() ? "walk" : "idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return true;
    }

}
