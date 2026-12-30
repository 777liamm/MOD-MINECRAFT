package com.heavenhell.entity.mob;

import com.heavenhell.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Abadón, el ángel del abismo (Apocalipsis): el primer enviado que cruza la grieta. No sirve a la Luz ni a la
 * Oscuridad, así que lo enfrenta cualquiera.
 *
 * Fase 1 (aire): vuela en círculo y alterna langostas, pozos que estallan, un apagón y una picada.
 * Fase 2 (suelo): a la mitad de la vida se le rompen las alas, cae y queda aturdido (recibe más daño);
 * después pelea con golpes, un golpe de área y una embestida.
 */
public class AbaddonEntity extends Monster implements GeoEntity {

    public static final int PH_INTRO = 0;
    public static final int PH_AIR = 1;
    public static final int PH_FALL = 2;
    public static final int PH_GROUND = 3;

    public static final int A_NONE = 0;
    public static final int A_DIVE_WIND = 1;
    public static final int A_DIVE = 2;
    public static final int A_LOCUST = 3;
    public static final int A_PITS = 4;
    public static final int A_DARK = 5;
    public static final int A_SLAM_WIND = 6;
    public static final int A_CHARGE_WIND = 7;
    public static final int A_CHARGE = 8;
    public static final int A_STUN = 9;
    public static final int A_PERCH = 10;
    public static final int A_SWEEP = 11;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(AbaddonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(AbaddonEntity.class, EntityDataSerializers.INT);

    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.16F, 0.12F, 0.24F), 1.6F);
    private static final DustParticleOptions SHADOW_FINE = new DustParticleOptions(new Vector3f(0.38F, 0.30F, 0.52F), 0.9F);
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(0.95F, 0.80F, 0.48F), 1.2F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("entity.heavenhell.abaddon"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);

    private int introTicks = 80;
    private int actionTicks;
    private int fallTicks;
    private boolean actionHit;
    private double orbit;
    private Vec3 diveTarget = Vec3.ZERO;
    private Vec3 chargeDir = Vec3.ZERO;

    private int cdDive = 120;
    private int cdLocust = 60;
    private int cdPits = 150;
    private int cdDark = 320;
    private int cdMelee;
    private int cdSlam = 80;
    private int cdCharge = 140;
    private int cdAirMelee = 30;
    private int gap = 40;

    private static final class Pit {
        final Vec3 pos;
        int timer;

        Pit(Vec3 pos, int timer) {
            this.pos = pos;
            this.timer = timer;
        }
    }

    private final List<Pit> pits = new ArrayList<>();

    private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);
    /** Solo cliente: para mostrar el golpe contra el suelo cuando termina la preparación. */
    private int lastSeenAction;
    private int slamShownUntil;

    public AbaddonEntity(EntityType<? extends AbaddonEntity> type, Level level) {
        super(type, level);
        this.xpReward = 500;
        this.setPersistenceRequired();
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    /** Invoca a Abadón en el suelo: sube lentamente mientras la zona tiembla. */
    public static AbaddonEntity summon(ServerLevel level, double x, double y, double z) {
        AbaddonEntity boss = new AbaddonEntity(ModEntities.ABADDON.get(), level);
        boss.moveTo(x, y - 3.0D, z, level.random.nextFloat() * 360.0F, 0.0F);
        boss.setNoGravity(true);
        boss.setInvulnerable(true);
        boss.noPhysics = true;
        level.addFreshEntity(boss);
        return boss;
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 0, false, false, p -> true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, PH_INTRO);
        this.entityData.define(ACTION, A_NONE);
    }

    public int getPhaseId() {
        return this.entityData.get(PHASE);
    }

    public int getAction() {
        return this.entityData.get(ACTION);
    }

    private void setAction(int action, int ticks) {
        this.entityData.set(ACTION, action);
        this.actionTicks = ticks;
        if (action == A_NONE) {
            this.gap = 22;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhaseId());
        tag.putInt("Intro", introTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(PHASE, tag.getInt("Phase"));
        this.introTicks = tag.contains("Intro") ? tag.getInt("Intro") : 0;
        applyPhaseFlags();
        this.bossEvent.setVisible(getPhaseId() != PH_INTRO);
    }

    private void applyPhaseFlags() {
        int phase = getPhaseId();
        setNoGravity(phase == PH_INTRO || phase == PH_AIR);
        this.noPhysics = phase == PH_INTRO;
        setInvulnerable(phase == PH_INTRO);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        super.remove(reason);
        this.bossEvent.removeAllPlayers();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (getPhaseId() == PH_INTRO) {
            return false;
        }
        if (getAction() == A_STUN || getAction() == A_PERCH) {
            amount *= 1.5F;
        }
        return super.hurt(source, amount);
    }

    // ------------------------------------------------------------------ tick principal

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(getHealth() / getMaxHealth());
        int phase = getPhaseId();
        if (phase == PH_INTRO) {
            tickIntro();
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && !target.isAlive()) {
            setTarget(null);
            target = null;
        }
        // Por debajo del 20% de vida entra en furia: todo se recarga el doble de rápido.
        int dec = getHealth() < getMaxHealth() * 0.2F ? 2 : 1;
        cdDive = Math.max(0, cdDive - dec);
        cdLocust = Math.max(0, cdLocust - dec);
        cdPits = Math.max(0, cdPits - dec);
        cdDark = Math.max(0, cdDark - dec);
        cdMelee = Math.max(0, cdMelee - dec);
        cdSlam = Math.max(0, cdSlam - dec);
        cdCharge = Math.max(0, cdCharge - dec);
        cdAirMelee = Math.max(0, cdAirMelee - dec);
        gap = Math.max(0, gap - dec);
        if (actionTicks > 0) {
            actionTicks--;
        }
        tickPits();
        if (phase == PH_AIR) {
            tickAir(target);
        } else if (phase == PH_FALL) {
            tickFall();
        } else {
            tickGround(target);
        }
    }

    private ServerLevel sl() {
        return (ServerLevel) this.level();
    }

    // ------------------------------------------------------------------ intro

    private void tickIntro() {
        introTicks--;
        ServerLevel level = sl();
        setDeltaMovement(0.0D, introTicks > 12 ? 0.04D : 0.0D, 0.0D);
        if (introTicks == 79) {
            playSound(SoundEvents.WARDEN_EMERGE, 4.0F, 0.6F);
        }
        if (introTicks % 16 == 0) {
            playSound(SoundEvents.WITHER_AMBIENT, 3.0F, 0.5F);
            level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() - 1.0D, getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        for (int i = 0; i < 6; i++) {
            double a = random.nextDouble() * Math.PI * 2.0D;
            double r = 0.6D + random.nextDouble() * 1.6D;
            level.sendParticles(SHADOW, getX() + Math.cos(a) * r, getY() + random.nextDouble() * 3.0D, getZ() + Math.sin(a) * r, 1, 0.0D, 0.1D, 0.0D, 0.02D);
        }
        if (this.tickCount % 3 == 0) {
            ring(level, new Vec3(getX(), getY() + 2.9D, getZ()), 2.5D + (80 - introTicks) * 0.03D, 24, SHADOW_FINE);
        }
        if (introTicks <= 0) {
            this.noPhysics = false;
            this.entityData.set(PHASE, PH_AIR);
            applyPhaseFlags();
            this.bossEvent.setVisible(true);
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 5.0F, 0.5F);
            level.sendParticles(SHADOW, getX(), getY() + 1.5D, getZ(), 60, 1.5D, 1.5D, 1.5D, 0.15D);
            level.sendParticles(GOLD, getX(), getY() + 1.5D, getZ(), 30, 1.5D, 1.5D, 1.5D, 0.12D);
        }
    }

    // ------------------------------------------------------------------ fase 1: aire

    private void hover(LivingEntity t, double radius, double height) {
        orbit += 0.028D;
        Vec3 dest = t.position().add(Math.cos(orbit) * radius, height, Math.sin(orbit) * radius);
        Vec3 delta = dest.subtract(position());
        Vec3 want = delta.length() > 0.4D ? delta.normalize().scale(Math.min(0.5D, delta.length() * 0.08D)) : Vec3.ZERO;
        Vec3 cur = getDeltaMovement();
        setDeltaMovement(cur.add(want.subtract(cur).scale(0.14D)));
    }

    private void tickAir(LivingEntity t) {
        if (t == null) {
            setDeltaMovement(getDeltaMovement().scale(0.9D));
            return;
        }
        getLookControl().setLookAt(t, 30.0F, 30.0F);
        int action = getAction();
        if (getHealth() <= getMaxHealth() * 0.5F && action != A_DIVE) {
            startFall();
            return;
        }
        switch (action) {
            case A_NONE -> {
                hover(t, 6.0D, 4.5D);
                chooseAirAction(t);
            }
            case A_SWEEP -> {
                Vec3 cur = getDeltaMovement();
                setDeltaMovement(cur.scale(0.6D));
                if (tickCount % 2 == 0) {
                    ring(sl(), position().add(0.0D, 0.2D, 0.0D), 4.2D, 26, SHADOW);
                }
                if (actionTicks <= 0) {
                    sweep();
                }
            }
            case A_PERCH -> tickPerch();
            case A_LOCUST -> {
                hover(t, 6.0D, 4.5D);
                if (actionTicks == 20) {
                    castLocusts(5);
                }
                if (actionTicks <= 0) {
                    setAction(A_NONE, 0);
                }
            }
            case A_PITS -> {
                hover(t, 6.0D, 4.5D);
                if (actionTicks == 14) {
                    castPits(t);
                }
                if (actionTicks <= 0) {
                    setAction(A_NONE, 0);
                }
            }
            case A_DARK -> {
                hover(t, 6.0D, 6.0D);
                if (actionTicks == 17) {
                    castDark();
                }
                if (actionTicks <= 0) {
                    setAction(A_NONE, 0);
                }
            }
            case A_DIVE_WIND -> {
                Vec3 cur = getDeltaMovement();
                setDeltaMovement(cur.x * 0.8D, cur.y + (0.05D - cur.y) * 0.2D, cur.z * 0.8D);
                Vec3 from = position().add(0.0D, 1.5D, 0.0D);
                if (tickCount % 2 == 0) {
                    line(sl(), from, t.position().add(0.0D, 1.0D, 0.0D), GOLD, 22);
                }
                if (actionTicks <= 0) {
                    diveTarget = t.position().add(0.0D, 0.3D, 0.0D);
                    actionHit = false;
                    playSound(SoundEvents.ENDER_DRAGON_FLAP, 4.0F, 0.6F);
                    setAction(A_DIVE, 22);
                }
            }
            case A_DIVE -> tickDive();
            default -> setAction(A_NONE, 0);
        }
    }

    private void chooseAirAction(LivingEntity t) {
        if (gap > 0) {
            return;
        }
        double d = distanceTo(t);
        if (d < 4.8D && cdAirMelee <= 0) {
            cdAirMelee = 45;
            setAction(A_SWEEP, 14);
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 1.1F);
        } else if (cdDive <= 0 && d < 30.0D) {
            setAction(A_DIVE_WIND, 22);
            playSound(SoundEvents.WITHER_SHOOT, 3.0F, 0.5F);
        } else if (cdPits <= 0) {
            cdPits = 110;
            setAction(A_PITS, 26);
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.7F);
        } else if (cdLocust <= 0 && countLocusts() < 8) {
            cdLocust = 200;
            setAction(A_LOCUST, 36);
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 3.0F, 0.5F);
        } else if (cdDark <= 0 && d < 30.0D) {
            cdDark = 360;
            setAction(A_DARK, 34);
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.4F);
        }
    }

    /** Barrido de alas a corta distancia: castiga a quien se queda pegado. */
    private void sweep() {
        ServerLevel level = sl();
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F);
        playSound(SoundEvents.ENDER_DRAGON_FLAP, 3.0F, 0.7F);
        for (int r = 1; r <= 4; r++) {
            ring(level, position().add(0.0D, 0.9D, 0.0D), r * 1.1D, 12 + r * 6, SHADOW);
        }
        level.sendParticles(GOLD, getX(), getY() + 1.2D, getZ(), 24, 2.5D, 0.5D, 2.5D, 0.05D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.2D, 2.0D, 4.2D),
                e -> e != this && e.isAlive() && !(e instanceof AbyssLocustEntity))) {
            e.hurt(damageSources().mobAttack(this), 11.0F);
            Vec3 push = e.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            if (push.lengthSqr() > 1.0E-4D) {
                e.knockback(1.4D, -push.x, -push.z);
            }
        }
        setAction(A_NONE, 0);
    }

    /** Después de cada picada baja al suelo: es la ventana para pegarle (recibe más daño). */
    private void startPerch() {
        setNoGravity(false);
        setDeltaMovement(getDeltaMovement().x * 0.2D, -0.3D, getDeltaMovement().z * 0.2D);
        playSound(SoundEvents.GENERIC_EXPLODE, 3.0F, 0.6F);
        sl().sendParticles(SHADOW, getX(), getY() + 0.5D, getZ(), 30, 1.2D, 0.4D, 1.2D, 0.12D);
        setAction(A_PERCH, 60);
    }

    private void tickPerch() {
        setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
        if (tickCount % 4 == 0) {
            sl().sendParticles(ParticleTypes.CRIT, getX(), getY() + 3.4D, getZ(), 4, 0.5D, 0.2D, 0.5D, 0.1D);
        }
        if (actionTicks <= 0) {
            setNoGravity(true);
            setDeltaMovement(0.0D, 0.55D, 0.0D);
            playSound(SoundEvents.ENDER_DRAGON_FLAP, 3.0F, 0.7F);
            setAction(A_NONE, 0);
        }
    }

    private void tickDive() {
        Vec3 dir = diveTarget.subtract(position());
        if (dir.lengthSqr() > 1.0E-3D) {
            setDeltaMovement(dir.normalize().scale(1.05D));
        }
        sl().sendParticles(SHADOW, getX(), getY() + 1.5D, getZ(), 6, 0.5D, 0.8D, 0.5D, 0.02D);
        sl().sendParticles(GOLD, getX(), getY() + 1.5D, getZ(), 2, 0.4D, 0.6D, 0.4D, 0.02D);
        if (!actionHit) {
            for (LivingEntity e : sl().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.4D),
                    e -> e != this && e.isAlive() && !(e instanceof AbyssLocustEntity))) {
                e.hurt(damageSources().mobAttack(this), 16.0F);
                Vec3 push = e.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
                if (push.lengthSqr() > 1.0E-4D) {
                    e.knockback(1.2D, -push.x, -push.z);
                }
                actionHit = true;
            }
        }
        if (actionHit || actionTicks <= 0 || this.horizontalCollision || this.verticalCollision) {
            cdDive = 170;
            startPerch();
        }
    }

    private int countLocusts() {
        return sl().getEntitiesOfClass(AbyssLocustEntity.class, getBoundingBox().inflate(40.0D)).size();
    }

    private void castLocusts(int count) {
        ServerLevel level = sl();
        int free = Math.max(0, 8 - countLocusts());
        for (int i = 0; i < Math.min(count, free); i++) {
            AbyssLocustEntity l = new AbyssLocustEntity(ModEntities.ABYSS_LOCUST.get(), level);
            double a = random.nextDouble() * Math.PI * 2.0D;
            l.moveTo(getX() + Math.cos(a) * 1.8D, getY() + 1.5D + random.nextDouble(), getZ() + Math.sin(a) * 1.8D, random.nextFloat() * 360.0F, 0.0F);
            l.setTarget(getTarget());
            level.addFreshEntity(l);
            level.sendParticles(SHADOW, l.getX(), l.getY(), l.getZ(), 10, 0.2D, 0.2D, 0.2D, 0.05D);
            level.sendParticles(GOLD, l.getX(), l.getY(), l.getZ(), 5, 0.2D, 0.2D, 0.2D, 0.06D);
        }
        playSound(SoundEvents.BEE_LOOP_AGGRESSIVE, 3.0F, 0.6F);
    }

    // ------------------------------------------------------------------ pozos

    private void castPits(LivingEntity t) {
        double gy = t.getY();
        Vec3 base = t.position();
        pits.add(new Pit(new Vec3(base.x, gy, base.z), 38));
        for (int i = 0; i < 5; i++) {
            double a = random.nextDouble() * Math.PI * 2.0D;
            double r = 2.0D + random.nextDouble() * 4.5D;
            pits.add(new Pit(new Vec3(base.x + Math.cos(a) * r, gy, base.z + Math.sin(a) * r), 32 + i * 5));
        }
    }

    private void tickPits() {
        if (pits.isEmpty()) {
            return;
        }
        ServerLevel level = sl();
        Iterator<Pit> it = pits.iterator();
        while (it.hasNext()) {
            Pit p = it.next();
            p.timer--;
            if (p.timer % 3 == 0) {
                ring(level, p.pos.add(0.0D, 0.12D, 0.0D), 2.1D, 22, SHADOW);
                ring(level, p.pos.add(0.0D, 0.12D, 0.0D), 1.1D * (1.0D - p.timer / 42.0D) + 0.3D, 12, GOLD);
            }
            if (p.timer <= 0) {
                for (int y = 0; y < 14; y++) {
                    level.sendParticles(SHADOW, p.pos.x, p.pos.y + y * 0.4D, p.pos.z, 4, 0.5D, 0.1D, 0.5D, 0.01D);
                }
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.pos.x, p.pos.y + 0.3D, p.pos.z, 18, 0.7D, 0.3D, 0.7D, 0.12D);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, p.pos.x, p.pos.y + 0.3D, p.pos.z, 10, 0.5D, 0.3D, 0.5D, 0.06D);
                level.playSound(null, p.pos.x, p.pos.y, p.pos.z, SoundEvents.WITHER_BREAK_BLOCK, getSoundSource(), 1.5F, 0.7F);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(p.pos, p.pos).inflate(2.2D, 3.0D, 2.2D),
                        e -> e != this && e.isAlive() && !(e instanceof AbyssLocustEntity))) {
                    e.hurt(damageSources().mobAttack(this), 12.0F);
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                }
                it.remove();
            }
        }
    }

    private void castDark() {
        ServerLevel level = sl();
        for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(28.0D))) {
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
        }
        playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 0.5F);
        for (int r = 1; r <= 8; r++) {
            ring(level, position().add(0.0D, 1.0D, 0.0D), r * 1.6D, 14 + r * 6, SHADOW);
        }
    }

    // ------------------------------------------------------------------ transición: caída de las alas

    private void startFall() {
        this.entityData.set(PHASE, PH_FALL);
        setAction(A_NONE, 0);
        this.fallTicks = 0;
        applyPhaseFlags();
        setDeltaMovement(0.0D, -0.4D, 0.0D);
        ServerLevel level = sl();
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 5.0F, 0.4F);
        playSound(SoundEvents.ANVIL_LAND, 3.0F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 2.0D, getZ(), 3, 1.0D, 1.0D, 1.0D, 0.0D);
        level.sendParticles(SHADOW, getX(), getY() + 2.0D, getZ(), 70, 1.8D, 1.5D, 1.8D, 0.2D);
        level.sendParticles(GOLD, getX(), getY() + 2.0D, getZ(), 40, 1.8D, 1.5D, 1.8D, 0.25D);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0D, getZ(), 30, 1.8D, 1.5D, 1.8D, 0.2D);
    }

    private void tickFall() {
        fallTicks++;
        sl().sendParticles(SHADOW, getX(), getY() + 2.0D, getZ(), 4, 0.8D, 1.0D, 0.8D, 0.02D);
        if ((this.onGround() && fallTicks > 6) || fallTicks > 100) {
            this.entityData.set(PHASE, PH_GROUND);
            applyPhaseFlags();
            setAction(A_STUN, 90);
            ServerLevel level = sl();
            playSound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.5F);
            playSound(SoundEvents.ANVIL_LAND, 3.0F, 0.4F);
            for (int r = 1; r <= 5; r++) {
                ring(level, position().add(0.0D, 0.2D, 0.0D), r * 1.4D, 14 + r * 5, SHADOW);
            }
            level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3D, getZ(), 2, 0.8D, 0.1D, 0.8D, 0.0D);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.0D, 3.0D, 7.0D),
                    e -> e != this && e.isAlive() && !(e instanceof AbyssLocustEntity))) {
                e.hurt(damageSources().mobAttack(this), 8.0F);
                Vec3 push = e.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
                if (push.lengthSqr() > 1.0E-4D) {
                    e.knockback(1.0D, -push.x, -push.z);
                }
            }
        }
    }

    // ------------------------------------------------------------------ fase 2: suelo

    private void tickGround(LivingEntity t) {
        int action = getAction();
        ServerLevel level = sl();
        switch (action) {
            case A_STUN -> {
                getNavigation().stop();
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                if (tickCount % 4 == 0) {
                    level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 3.4D, getZ(), 4, 0.5D, 0.2D, 0.5D, 0.1D);
                }
                if (actionTicks <= 0) {
                    setAction(A_NONE, 0);
                }
                return;
            }
            case A_SLAM_WIND -> {
                getNavigation().stop();
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                if (t != null) {
                    getLookControl().setLookAt(t, 40.0F, 40.0F);
                }
                if (tickCount % 3 == 0) {
                    ring(level, position().add(0.0D, 0.12D, 0.0D), 5.5D, 38, SHADOW);
                }
                if (actionTicks <= 0) {
                    slam();
                }
                return;
            }
            case A_CHARGE_WIND -> {
                getNavigation().stop();
                setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
                if (tickCount % 2 == 0) {
                    Vec3 from = position().add(0.0D, 0.15D, 0.0D);
                    line(level, from, from.add(chargeDir.scale(14.0D)), GOLD, 28);
                }
                if (actionTicks <= 0) {
                    actionHit = false;
                    playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.6F);
                    setAction(A_CHARGE, 20);
                }
                return;
            }
            case A_CHARGE -> {
                tickCharge();
                return;
            }
            case A_LOCUST -> {
                getNavigation().stop();
                if (actionTicks == 20) {
                    castLocusts(4);
                }
                if (actionTicks <= 0) {
                    setAction(A_NONE, 0);
                }
                return;
            }
            case A_PITS -> {
                getNavigation().stop();
                if (actionTicks == 16 && t != null) {
                    castPits(t);
                }
                if (actionTicks <= 0) {
                    setAction(A_NONE, 0);
                }
                return;
            }
            default -> {
            }
        }
        if (t == null) {
            return;
        }
        getLookControl().setLookAt(t, 30.0F, 30.0F);
        double d = distanceTo(t);
        getNavigation().moveTo(t, 1.3D);
        if (d < 3.6D && cdMelee <= 0) {
            cdMelee = 22;
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            playSound(SoundEvents.PLAYER_ATTACK_STRONG, 2.0F, 0.5F);
            t.hurt(damageSources().mobAttack(this), 12.0F);
            Vec3 push = t.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            if (push.lengthSqr() > 1.0E-4D) {
                t.knockback(0.9D, -push.x, -push.z);
            }
        } else if (d < 7.0D && cdSlam <= 0) {
            cdSlam = 100;
            setAction(A_SLAM_WIND, 28);
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.6F);
        } else if (d > 6.0D && d < 22.0D && cdCharge <= 0) {
            cdCharge = 160;
            Vec3 flat = t.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            chargeDir = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
            setAction(A_CHARGE_WIND, 24);
            playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.5F);
        } else if (cdPits <= 0) {
            cdPits = 150;
            setAction(A_PITS, 30);
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.7F);
        } else if (cdLocust <= 0 && countLocusts() < 8) {
            cdLocust = 320;
            setAction(A_LOCUST, 40);
            playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 3.0F, 0.5F);
        }
    }

    private void slam() {
        ServerLevel level = sl();
        setAction(A_NONE, 0);
        playSound(SoundEvents.GENERIC_EXPLODE, 4.0F, 0.6F);
        for (int r = 1; r <= 5; r++) {
            ring(level, position().add(0.0D, 0.25D, 0.0D), r * 1.0D, 12 + r * 6, SHADOW);
            ring(level, position().add(0.0D, 0.35D, 0.0D), r * 1.0D, 10 + r * 5, GOLD);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.4D, getZ(), 2, 1.0D, 0.1D, 1.0D, 0.0D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.5D, 2.5D, 5.5D),
                e -> e != this && e.isAlive() && !(e instanceof AbyssLocustEntity))) {
            e.hurt(damageSources().mobAttack(this), 18.0F);
            Vec3 push = e.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            if (push.lengthSqr() > 1.0E-4D) {
                e.knockback(1.3D, -push.x, -push.z);
            }
        }
    }

    private void tickCharge() {
        setDeltaMovement(chargeDir.x * 0.95D, getDeltaMovement().y, chargeDir.z * 0.95D);
        sl().sendParticles(SHADOW, getX(), getY() + 1.0D, getZ(), 6, 0.6D, 0.8D, 0.6D, 0.02D);
        if (!actionHit) {
            for (LivingEntity e : sl().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.0D),
                    e -> e != this && e.isAlive() && !(e instanceof AbyssLocustEntity))) {
                e.hurt(damageSources().mobAttack(this), 14.0F);
                Vec3 push = chargeDir;
                e.knockback(1.5D, -push.x, -push.z);
                actionHit = true;
            }
        }
        if (this.horizontalCollision) {
            // Se estrella contra algo: queda aturdido y expuesto.
            playSound(SoundEvents.ANVIL_LAND, 3.0F, 0.6F);
            sl().sendParticles(ParticleTypes.EXPLOSION, getX() + chargeDir.x, getY() + 1.0D, getZ() + chargeDir.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
            setAction(A_STUN, 60);
        } else if (actionTicks <= 0) {
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
            setAction(A_NONE, 0);
        }
    }

    // ------------------------------------------------------------------ muerte

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            ServerLevel level = sl();
            level.sendParticles(SHADOW, getX(), getY() + 1.5D, getZ(), 80, 1.5D, 1.5D, 1.5D, 0.15D);
            level.sendParticles(GOLD, getX(), getY() + 1.5D, getZ(), 60, 1.5D, 1.5D, 1.5D, 0.2D);
            for (AbyssLocustEntity l : level.getEntitiesOfClass(AbyssLocustEntity.class, getBoundingBox().inflate(48.0D))) {
                l.discard();
            }
        }
    }

    // ------------------------------------------------------------------ animaciones

    private static final String[] ACTION_ANIMS = {null, "dive_wind", "dive", "locust", "pits", "dark", "slam_wind",
            "charge_wind", "charge", "stun", "perch", "sweep"};

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 4, this::bodyAnimation));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> {
            if (this.swinging && getAction() == A_NONE && getPhaseId() == PH_GROUND) {
                return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("attack"));
            }
            state.getController().forceAnimationReset();
            return PlayState.STOP;
        }));
    }

    private PlayState bodyAnimation(AnimationState<AbaddonEntity> state) {
        int action = getAction();
        if (this.lastSeenAction == A_SLAM_WIND && action != A_SLAM_WIND) {
            this.slamShownUntil = this.tickCount + 12;
        }
        this.lastSeenAction = action;
        if (isDeadOrDying()) {
            return hold(state, "death");
        }
        int phase = getPhaseId();
        if (phase == PH_INTRO) {
            return hold(state, "intro");
        }
        if (phase == PH_FALL) {
            return loop(state, "fall");
        }
        if (action == A_STUN) {
            return loop(state, "stun");
        }
        if (action > A_NONE && action < ACTION_ANIMS.length) {
            return hold(state, ACTION_ANIMS[action]);
        }
        if (this.tickCount < this.slamShownUntil) {
            return hold(state, "slam");
        }
        if (phase == PH_AIR) {
            return loop(state, "idle");
        }
        return loop(state, state.isMoving() ? "walk" : "ground_idle");
    }

    private static PlayState hold(AnimationState<AbaddonEntity> state, String name) {
        return state.setAndContinue(RawAnimation.begin().thenPlayAndHold(name));
    }

    private static PlayState loop(AnimationState<AbaddonEntity> state, String name) {
        return state.setAndContinue(RawAnimation.begin().thenLoop(name));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animCache;
    }

    // ------------------------------------------------------------------ sonidos

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITHER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.55F;
    }

    // ------------------------------------------------------------------ utilidades de partículas

    private static void ring(ServerLevel level, Vec3 c, double r, int points, DustParticleOptions particle) {
        for (int i = 0; i < points; i++) {
            double a = i * (Math.PI * 2.0D / points);
            level.sendParticles(particle, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void line(ServerLevel level, Vec3 from, Vec3 to, DustParticleOptions particle, int steps) {
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }
}
