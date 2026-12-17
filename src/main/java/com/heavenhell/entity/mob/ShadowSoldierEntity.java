package com.heavenhell.entity.mob;

import com.heavenhell.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Soldado de sombra: una sombra extraída de un monstruo del Otro Mundo por un Monarca de las sombras. Dura un tiempo
 * limitado y no sigue a su dueño: guarda un puesto, ataca a los hostiles que se acercan a él y obedece órdenes (atacar
 * a un objetivo marcado o cambiar de puesto). Es débil a propósito: quien pelea es el Monarca.
 * Hay dos formas: el soldado (rápido) y el caballero (grande y resistente).
 */
public class ShadowSoldierEntity extends PathfinderMob {

    private static final EntityDataAccessor<Boolean> KNIGHT = SynchedEntityData.defineId(ShadowSoldierEntity.class, EntityDataSerializers.BOOLEAN);
    /** Ticks que tarda en alzarse del suelo; el cliente lo calcula con tickCount, así no depende de datos sincronizados. */
    public static final int RISE = 24;
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.18F, 0.13F, 0.28F), 1.2F);

    private UUID ownerId;
    private int ownerMissing;
    private int life = 1200;
    private Vec3 anchor;
    private int orderTarget = -1;
    private int orderUntil;
    private int scan;

    public ShadowSoldierEntity(EntityType<? extends ShadowSoldierEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    /** Crea un soldado para `owner` en `pos`, con la fuerza que le da el nivel del dueño. */
    public static ShadowSoldierEntity spawn(ServerPlayer owner, boolean knight, Vec3 pos, int ownerLevel, int lifeTicks) {
        ServerLevel level = owner.serverLevel();
        ShadowSoldierEntity s = new ShadowSoldierEntity(ModEntities.SHADOW_SOLDIER.get(), level);
        s.ownerId = owner.getUUID();
        s.entityData.set(KNIGHT, knight);
        double hp = (knight ? 34.0D : 14.0D) + ownerLevel * (knight ? 0.6D : 0.3D);
        double dmg = (knight ? 5.0D : 3.0D) + ownerLevel * (knight ? 0.1D : 0.05D);
        s.life = lifeTicks;
        s.anchor = pos;
        s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        s.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dmg);
        s.getAttribute(Attributes.ARMOR).setBaseValue(knight ? 6.0D : 1.0D);
        s.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(knight ? 0.29D : 0.34D);
        s.setHealth((float) hp);
        s.moveTo(pos.x, pos.y, pos.z, owner.getYRot(), 0.0F);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3D, true));
        this.goalSelector.addGoal(2, new HoldPostGoal(this));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(KNIGHT, false);
    }

    public boolean isKnight() {
        return this.entityData.get(KNIGHT);
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public ServerPlayer getOwner() {
        if (ownerId == null || !(this.level() instanceof ServerLevel level)) {
            return null;
        }
        return level.getServer().getPlayerList().getPlayer(ownerId);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putBoolean("Knight", isKnight());
        tag.putInt("Life", life);
        if (anchor != null) {
            tag.putDouble("AX", anchor.x);
            tag.putDouble("AY", anchor.y);
            tag.putDouble("AZ", anchor.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.entityData.set(KNIGHT, tag.getBoolean("Knight"));
        this.life = tag.contains("Life") ? tag.getInt("Life") : 1200;
        this.anchor = tag.contains("AX") ? new Vec3(tag.getDouble("AX"), tag.getDouble("AY"), tag.getDouble("AZ")) : null;
    }

    public Vec3 getAnchor() {
        return anchor != null ? anchor : position();
    }

    /** Cambia el puesto de la sombra y cancela cualquier orden de ataque. */
    public void setPost(Vec3 post) {
        this.anchor = post;
        this.orderTarget = -1;
        this.setTarget(null);
    }

    /** Ordena atacar a un objetivo, sin importar lo lejos que esté del puesto, hasta que muera o pasen unos segundos. */
    public void designate(LivingEntity target) {
        this.orderTarget = target.getId();
        this.orderUntil = this.tickCount + 240;
        this.setTarget(target);
    }

    public int getLife() {
        return life;
    }

    /** Ticks que le faltan para terminar de alzarse del suelo (0 = ya de pie). Igual en cliente y servidor. */
    public int getRiseTicks() {
        return Math.max(0, RISE - this.tickCount);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (other == getOwner()) {
            return true;
        }
        if (other instanceof ShadowSoldierEntity s && s.ownerId != null && s.ownerId.equals(ownerId)) {
            return true;
        }
        return super.isAlliedTo(other);
    }

    private boolean validTarget(LivingEntity t) {
        if (t == null || !t.isAlive() || t == getOwner() || t instanceof ArmorStand) {
            return false;
        }
        if (t instanceof ShadowSoldierEntity s && s.ownerId != null && s.ownerId.equals(ownerId)) {
            return false;
        }
        return !(t instanceof Player p) || (!p.isCreative() && !p.isSpectator());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker != null && (attacker == getOwner() || isAlliedTo(attacker))) {
            return false;
        }
        if (getRiseTicks() > 0) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && this.level() instanceof ServerLevel level) {
            level.sendParticles(SHADOW, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(), 8, 0.3D, 0.4D, 0.3D, 0.03D);
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (getRiseTicks() > 0) {
            level.sendParticles(SHADOW, getX(), getY() + 0.2D, getZ(), 4, 0.4D, 0.1D, 0.4D, 0.04D);
            getNavigation().stop();
            return;
        }
        if (--life <= 0) {
            level.sendParticles(SHADOW, getX(), getY() + 1.0D, getZ(), 24, 0.4D, 0.8D, 0.4D, 0.05D);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.5D, getZ(), 8, 0.3D, 0.4D, 0.3D, 0.03D);
            discard();
            return;
        }
        if (--scan <= 0) {
            scan = 10;
            chooseTarget();
        }
        if (this.tickCount % 4 == 0) {
            level.sendParticles(SHADOW, getX(), getY() + getBbHeight() * 0.6D, getZ(), 1, 0.25D, getBbHeight() * 0.35D, 0.25D, 0.005D);
        }
        if (this.tickCount % 3 == 0) {
            level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + getBbHeight() * 0.9D, getZ(), 1, 0.2D, 0.2D, 0.2D, 0.0D);
        }
        // Sin dueño cerca durante un rato, la sombra se disuelve.
        if (getOwner() == null) {
            if (++ownerMissing > 600) {
                level.sendParticles(SHADOW, getX(), getY() + 1.0D, getZ(), 20, 0.4D, 0.8D, 0.4D, 0.05D);
                discard();
            }
        } else {
            ownerMissing = 0;
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SOUL_ESCAPE;
    }

    @Override
    public float getVoicePitch() {
        return isKnight() ? 0.55F : 0.75F;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(SHADOW, getX(), getY() + 1.0D, getZ(), 30, 0.4D, 0.8D, 0.4D, 0.06D);
            ServerPlayer owner = getOwner();
            if (owner != null) {
                owner.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.heavenhell.shadow_lost"), true);
            }
        }
    }

    // ------------------------------------------------------------------ comportamiento

    /** Elige a quién atacar: primero la orden del dueño; si no hay, el hostil más cercano a su puesto. */
    private void chooseTarget() {
        LivingEntity cur = getTarget();
        if (orderTarget >= 0) {
            Entity e = this.level().getEntity(orderTarget);
            if (e instanceof LivingEntity t && t.isAlive() && this.tickCount < orderUntil) {
                if (cur != t) {
                    setTarget(t);
                }
                return;
            }
            orderTarget = -1;
            setTarget(null);
            cur = null;
        }
        Vec3 a = getAnchor();
        if (cur != null && (!validTarget(cur) || cur.distanceToSqr(a.x, a.y, a.z) > 18.0D * 18.0D)) {
            setTarget(null);
            cur = null;
        }
        if (cur == null) {
            AABB box = new AABB(a, a).inflate(11.0D, 5.0D, 11.0D);
            List<Mob> list = this.level().getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy && validTarget(m));
            Mob best = null;
            double bd = Double.MAX_VALUE;
            for (Mob m : list) {
                double d = m.distanceToSqr(this);
                if (d < bd) {
                    bd = d;
                    best = m;
                }
            }
            if (best != null) {
                setTarget(best);
            }
        }
    }

    /** Vuelve al puesto cuando no hay nada que atacar. */
    private static final class HoldPostGoal extends Goal {
        private final ShadowSoldierEntity soldier;
        private int recalc;

        HoldPostGoal(ShadowSoldierEntity soldier) {
            this.soldier = soldier;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private double distSqr() {
            Vec3 a = soldier.getAnchor();
            return soldier.distanceToSqr(a.x, a.y, a.z);
        }

        @Override
        public boolean canUse() {
            return soldier.getTarget() == null && soldier.getRiseTicks() == 0 && distSqr() > 6.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return soldier.getTarget() == null && distSqr() > 1.5D;
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void tick() {
            Vec3 a = soldier.getAnchor();
            if (distSqr() > 48.0D * 48.0D) {
                soldier.teleportTo(a.x, a.y, a.z);
                soldier.getNavigation().stop();
            } else if (--recalc <= 0) {
                recalc = 15;
                soldier.getNavigation().moveTo(a.x, a.y, a.z, 1.1D);
            }
        }

        @Override
        public void stop() {
            soldier.getNavigation().stop();
        }
    }
}
