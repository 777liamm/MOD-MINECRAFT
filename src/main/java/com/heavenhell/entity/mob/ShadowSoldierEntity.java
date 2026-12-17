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
 * Hay cinco formas, cada una con su propio modelo: soldado, caballero (jefes), sabueso (rápido y frágil), coloso (pesado, empuja
 * a lo que golpea) y avispa (voladora, vigila desde el aire). Cada forma sale de un tipo distinto de monstruo.
 */
public class ShadowSoldierEntity extends PathfinderMob {

    public static final int SOLDIER = 0;
    public static final int KNIGHT_FORM = 1;
    public static final int HOUND = 2;
    public static final int BRUTE = 3;
    public static final int WASP = 4;
    /** Cuánto cupo ocupa cada forma en el ejército del Monarca. */
    private static final int[] WEIGHT = {1, 2, 1, 3, 1};
    /** Ticks que le quedan cuando está por disolverse (0 = todavía le falta mucho); el cliente lo usa para hundirlo en el suelo. */
    public static final int FADE = 30;
    private static final EntityDataAccessor<Integer> FADING = SynchedEntityData.defineId(ShadowSoldierEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(ShadowSoldierEntity.class, EntityDataSerializers.INT);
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
        if (isWasp()) {
            this.moveControl = new net.minecraft.world.entity.ai.control.FlyingMoveControl(this, 20, true);
            this.setNoGravity(true);
        }
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        if (getType() == ModEntities.SHADOW_WASP.get()) {
            net.minecraft.world.entity.ai.navigation.FlyingPathNavigation nav = new net.minecraft.world.entity.ai.navigation.FlyingPathNavigation(this, level);
            nav.setCanOpenDoors(false);
            nav.setCanFloat(true);
            nav.setCanPassDoors(true);
            return nav;
        }
        return super.createNavigation(level);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    public boolean isWasp() {
        return getType() == ModEntities.SHADOW_WASP.get();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.FLYING_SPEED, 0.4D);
    }

    private static net.minecraft.world.entity.EntityType<ShadowSoldierEntity> typeOf(int form) {
        return switch (form) {
            case HOUND -> ModEntities.SHADOW_HOUND.get();
            case BRUTE -> ModEntities.SHADOW_BRUTE.get();
            case WASP -> ModEntities.SHADOW_WASP.get();
            default -> ModEntities.SHADOW_SOLDIER.get();
        };
    }

    /** Crea una sombra de la forma `form` para `owner` en `pos`, con la fuerza que le da el nivel del dueño. */
    public static ShadowSoldierEntity spawn(ServerPlayer owner, int form, Vec3 pos, int ownerLevel, int lifeTicks) {
        ServerLevel level = owner.serverLevel();
        ShadowSoldierEntity s = new ShadowSoldierEntity(typeOf(form), level);
        s.ownerId = owner.getUUID();
        s.entityData.set(FORM, form);
        double lv = ownerLevel;
        double hp;
        double dmg;
        double armor;
        double speed;
        switch (form) {
            case KNIGHT_FORM -> { hp = 34 + lv * 0.6; dmg = 5 + lv * 0.1; armor = 6; speed = 0.29; }
            case HOUND -> { hp = 12 + lv * 0.25; dmg = 3.5 + lv * 0.06; armor = 0; speed = 0.44; }
            case BRUTE -> { hp = 52 + lv * 0.9; dmg = 7 + lv * 0.12; armor = 8; speed = 0.23; }
            case WASP -> { hp = 9 + lv * 0.2; dmg = 2.5 + lv * 0.05; armor = 0; speed = 0.5; }
            default -> { hp = 14 + lv * 0.3; dmg = 3 + lv * 0.05; armor = 1; speed = 0.34; }
        }
        s.life = lifeTicks;
        Vec3 spot = form == WASP ? pos.add(0.0D, 2.4D, 0.0D) : pos;
        s.anchor = spot;
        s.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        s.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dmg);
        s.getAttribute(Attributes.ARMOR).setBaseValue(armor);
        s.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
        if (form == WASP) {
            s.getAttribute(Attributes.FLYING_SPEED).setBaseValue(speed);
        }
        if (form == BRUTE) {
            s.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.9D);
        }
        s.setHealth((float) hp);
        s.moveTo(spot.x, spot.y, spot.z, owner.getYRot(), 0.0F);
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
        this.entityData.define(FORM, SOLDIER);
        this.entityData.define(FADING, 0);
    }

    /** Ticks que le quedan de vida si ya empezó a disolverse, o 0. */
    public int getFading() {
        return this.entityData.get(FADING);
    }

    public int getForm() {
        return this.entityData.get(FORM);
    }

    public boolean isKnight() {
        return getForm() == KNIGHT_FORM;
    }

    /** Cupo que ocupa en el ejército del Monarca. */
    public int weightCost() {
        return costOf(getForm());
    }

    public static int costOf(int form) {
        return WEIGHT[Math.max(0, Math.min(WEIGHT.length - 1, form))];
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
        tag.putInt("Form", getForm());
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
        this.entityData.set(FORM, tag.contains("Form") ? tag.getInt("Form") : (tag.getBoolean("Knight") ? KNIGHT_FORM : SOLDIER));
        this.life = tag.contains("Life") ? tag.getInt("Life") : 1200;
        this.anchor = tag.contains("AX") ? new Vec3(tag.getDouble("AX"), tag.getDouble("AY"), tag.getDouble("AZ")) : null;
    }

    public Vec3 getAnchor() {
        return anchor != null ? anchor : position();
    }

    /** Cambia el puesto de la sombra y cancela cualquier orden de ataque. */
    public void setPost(Vec3 post) {
        this.anchor = isWasp() ? post.add(0.0D, 2.4D, 0.0D) : post;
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
        if (hit && getForm() == BRUTE && target instanceof LivingEntity victim) {
            Vec3 push = victim.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D).normalize().scale(0.9D);
            victim.push(push.x, 0.35D, push.z);
            victim.hurtMarked = true;
        }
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
        if (life <= FADE && life > 0) {
            this.entityData.set(FADING, life);
            if (this.tickCount % 2 == 0) {
                level.sendParticles(SHADOW, getX(), getY() + 0.1D, getZ(), 3, getBbWidth() * 0.4D, 0.05D, getBbWidth() * 0.4D, 0.02D);
            }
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
        return switch (getForm()) {
            case KNIGHT_FORM -> 0.55F;
            case BRUTE -> 0.4F;
            case HOUND -> 1.1F;
            case WASP -> 1.6F;
            default -> 0.75F;
        };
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
