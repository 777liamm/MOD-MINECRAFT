package com.heavenhell.entity.mob;

import com.heavenhell.data.ModCapabilities;
import com.heavenhell.entity.AuraSlashEntity;
import com.heavenhell.faction.Faction;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Heraldo de la vanguardia: un jefe por bando. El Heraldo de la Aurora es de la Luz y lo enfrenta la Oscuridad;
 * el Heraldo del Ocaso es de la Oscuridad y lo enfrenta la Luz. Quien sirve a su mismo bando no puede dañarlo
 * (el Sistema lo avisa), y él tampoco lo ataca. Quien no eligió bando puede pelear contra los dos.
 *
 * Aurora: un halo lo protege (casi no recibe daño) y se apaga cada tanto, dejándolo expuesto; sus alas se
 * quiebran al 66% y al 33% de vida y cada una le quita un ataque. Rayo, pilares de juicio, destello y barrido.
 * Ocaso: más fuerte en la oscuridad y más frágil a plena luz; apaga las antorchas cercanas. Tajo de aura,
 * zarcillos de sombra, salto por detrás del objetivo y pulso de oscuridad. Con menos de la mitad de vida salta más seguido.
 */
public class HeraldEntity extends Monster {

    public static final int SIDE_LIGHT = 0;
    public static final int SIDE_DARK = 1;

    public static final int A_NONE = 0;
    public static final int A_RAY = 1;
    public static final int A_PILLARS = 2;
    public static final int A_FLARE = 3;
    public static final int A_SWEEP = 4;
    public static final int A_SLASH = 5;
    public static final int A_TENDRILS = 6;
    public static final int A_BLINK = 7;
    public static final int A_PULSE = 8;
    public static final int A_STUN = 9;

    private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(HeraldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(HeraldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WINGS = SynchedEntityData.defineId(HeraldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HALO = SynchedEntityData.defineId(HeraldEntity.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(0.93F, 0.80F, 0.46F), 1.3F);
    private static final DustParticleOptions GOLD_FINE = new DustParticleOptions(new Vector3f(1.0F, 0.94F, 0.72F), 0.8F);
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.14F, 0.10F, 0.22F), 1.6F);
    private static final DustParticleOptions SHADOW_FINE = new DustParticleOptions(new Vector3f(0.36F, 0.28F, 0.50F), 0.9F);

    private final ServerBossEvent bossEvent;

    private int introTicks = 70;
    private int actionTicks;
    private int actionLength;
    private int gap = 50;
    private int haloTicks = 160;
    private int msgCooldown;
    private Vec3 lockedDir = Vec3.ZERO;
    private Vec3 lockedPos = Vec3.ZERO;
    private boolean actionDone;

    private int cdRay = 40;
    private int cdPillars = 120;
    private int cdFlare = 260;
    private int cdSweep = 0;
    private int cdSlash = 40;
    private int cdTendrils = 110;
    private int cdBlink = 160;
    private int cdPulse = 300;

    private static final class Marker {
        final Vec3 pos;
        int timer;

        Marker(Vec3 pos, int timer) {
            this.pos = pos;
            this.timer = timer;
        }
    }

    private final List<Marker> markers = new ArrayList<>();

    public HeraldEntity(EntityType<? extends HeraldEntity> type, Level level) {
        super(type, level);
        this.xpReward = 400;
        this.setPersistenceRequired();
        this.bossEvent = new ServerBossEvent(Component.translatable("entity.heavenhell.herald_light"),
                BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        this.bossEvent.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 260.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    /** Invoca a un Heraldo del bando indicado: aparece rodeado de energía y tarda un momento en actuar. */
    public static HeraldEntity summon(ServerLevel level, double x, double y, double z, int side) {
        HeraldEntity boss = new HeraldEntity(ModEntities.HERALD.get(), level);
        boss.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
        boss.setSide(side);
        boss.setInvulnerable(true);
        level.addFreshEntity(boss);
        return boss;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, false) {
            @Override
            public boolean canUse() {
                return getAction() == A_NONE && introTicks <= 0 && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return getAction() == A_NONE && introTicks <= 0 && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 0, false, false, this::canAttackPlayer));
    }

    /** No ataca a quien sirve a su mismo bando ni a los jugadores que no pueden recibir daño. */
    private boolean canAttackPlayer(LivingEntity e) {
        if (!(e instanceof Player p) || p.isCreative() || p.isSpectator()) {
            return false;
        }
        return ModCapabilities.get(p).getFaction() != ownFaction();
    }

    // ------------------------------------------------------------------ datos

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SIDE, SIDE_LIGHT);
        this.entityData.define(ACTION, A_NONE);
        this.entityData.define(WINGS, 2);
        this.entityData.define(HALO, true);
    }

    public int getSide() {
        return this.entityData.get(SIDE);
    }

    public boolean isLight() {
        return getSide() == SIDE_LIGHT;
    }

    public void setSide(int side) {
        this.entityData.set(SIDE, side);
        this.bossEvent.setName(Component.translatable(side == SIDE_LIGHT ? "entity.heavenhell.herald_light" : "entity.heavenhell.herald_dark"));
        this.bossEvent.setColor(side == SIDE_LIGHT ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.PURPLE);
    }

    public Faction ownFaction() {
        return isLight() ? Faction.LIGHT : Faction.DARKNESS;
    }

    public int getAction() {
        return this.entityData.get(ACTION);
    }

    public int getWings() {
        return this.entityData.get(WINGS);
    }

    public boolean isHaloOn() {
        return this.entityData.get(HALO);
    }

    public int getIntroTicks() {
        return introTicks;
    }

    private void setAction(int action, int ticks) {
        this.entityData.set(ACTION, action);
        this.actionTicks = ticks;
        this.actionLength = ticks;
        this.actionDone = false;
        if (action == A_NONE) {
            this.gap = isLight() ? 26 : 22;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Side", getSide());
        tag.putInt("Intro", introTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSide(tag.getInt("Side"));
        this.introTicks = tag.contains("Intro") ? tag.getInt("Intro") : 0;
        this.setInvulnerable(this.introTicks > 0);
        this.bossEvent.setVisible(this.introTicks <= 0);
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
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ------------------------------------------------------------------ daño recibido

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (introTicks > 0) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof Player p && ModCapabilities.get(p).getFaction() == ownFaction()) {
            // Es de su mismo bando: el Sistema no deja que lo dañe.
            if (this.msgCooldown <= 0 && p instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.heavenhell.herald_ally"), true);
                this.msgCooldown = 30;
                this.level().playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, getSoundSource(), 0.8F, 0.8F);
            }
            return false;
        }
        if (isLight()) {
            if (isHaloOn()) {
                amount *= 0.3F;
                if (this.level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.6D, getZ(), 4, 0.5D, 0.6D, 0.5D, 0.05D);
                }
            } else {
                amount *= 1.25F;
            }
        } else if (this.level().getMaxLocalRawBrightness(blockPosition()) >= 12) {
            amount *= 1.2F;
        }
        if (getAction() == A_STUN) {
            amount *= 1.5F;
        }
        return super.hurt(source, amount);
    }

    /** Daño que inflige: el Ocaso pega más fuerte en la oscuridad y menos a plena luz. */
    private float dmg(float base) {
        if (isLight()) {
            return base;
        }
        int light = this.level().getMaxLocalRawBrightness(blockPosition());
        return light <= 7 ? base * 1.3F : light >= 12 ? base * 0.85F : base;
    }

    // ------------------------------------------------------------------ tick principal

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(getHealth() / getMaxHealth());
        if (this.msgCooldown > 0) {
            this.msgCooldown--;
        }
        ServerLevel level = (ServerLevel) this.level();
        if (introTicks > 0) {
            tickIntro(level);
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && !target.isAlive()) {
            setTarget(null);
            target = null;
        }
        int dec = getHealth() < getMaxHealth() * 0.2F ? 2 : 1;
        cdRay = Math.max(0, cdRay - dec);
        cdPillars = Math.max(0, cdPillars - dec);
        cdFlare = Math.max(0, cdFlare - dec);
        cdSweep = Math.max(0, cdSweep - dec);
        cdSlash = Math.max(0, cdSlash - dec);
        cdTendrils = Math.max(0, cdTendrils - dec);
        cdBlink = Math.max(0, cdBlink - dec);
        cdPulse = Math.max(0, cdPulse - dec);
        gap = Math.max(0, gap - dec);
        tickMarkers(level);
        if (isLight()) {
            tickLightPassive(level);
        } else {
            tickDarkPassive(level);
        }
        if (getAction() != A_NONE) {
            if (actionTicks > 0) {
                actionTicks--;
            }
            runAction(level, target);
            return;
        }
        if (target != null && gap <= 0) {
            chooseAction(level, target);
        }
    }

    private void tickIntro(ServerLevel level) {
        introTicks--;
        if (introTicks % 4 == 0) {
            Vec3 c = position();
            for (int i = 0; i < 14; i++) {
                double a = level.random.nextDouble() * Math.PI * 2.0D;
                double r = 1.0D + level.random.nextDouble() * 2.5D;
                level.sendParticles(isLight() ? GOLD_FINE : SHADOW_FINE, c.x + Math.cos(a) * r, c.y + 0.1D, c.z + Math.sin(a) * r,
                        1, 0.0D, 0.4D, 0.0D, 0.05D);
            }
            level.sendParticles(isLight() ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y + 0.2D, c.z, 4, 0.6D, 0.1D, 0.6D, 0.12D);
        }
        if (introTicks == 40) {
            level.playSound(null, blockPosition(), isLight() ? SoundEvents.BEACON_ACTIVATE : SoundEvents.WITHER_SPAWN, getSoundSource(), 3.0F, 0.6F);
        }
        if (introTicks == 0) {
            setInvulnerable(false);
            this.bossEvent.setVisible(true);
            level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, getSoundSource(), 3.0F, 0.7F);
            ring(level, position().add(0.0D, 0.2D, 0.0D), 3.0D, 28, isLight() ? GOLD : SHADOW);
            for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(40.0D))) {
                p.displayClientMessage(Component.translatable(isLight() ? "message.heavenhell.herald_light_rises" : "message.heavenhell.herald_dark_rises"), true);
            }
        }
    }

    // ------------------------------------------------------------------ pasivas

    private void tickLightPassive(ServerLevel level) {
        haloTicks--;
        if (haloTicks <= 0) {
            boolean next = !isHaloOn();
            this.entityData.set(HALO, next);
            haloTicks = next ? 160 : 100;
            level.playSound(null, blockPosition(), next ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, getSoundSource(), 2.5F, next ? 1.2F : 0.7F);
            level.sendParticles(next ? ParticleTypes.END_ROD : ParticleTypes.CLOUD, getX(), getY() + 2.4D, getZ(), 24, 0.5D, 0.3D, 0.5D, 0.08D);
            if (!next) {
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(40.0D))) {
                    p.displayClientMessage(Component.translatable("message.heavenhell.herald_halo_off"), true);
                }
            }
        }
        // Las alas se quiebran al 66% y al 33% de vida.
        int wings = getHealth() > getMaxHealth() * 0.66F ? 2 : getHealth() > getMaxHealth() * 0.33F ? 1 : 0;
        if (wings < getWings()) {
            this.entityData.set(WINGS, wings);
            level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, getSoundSource(), 3.0F, 0.5F);
            level.playSound(null, blockPosition(), SoundEvents.TRIDENT_THUNDER, getSoundSource(), 3.0F, 0.7F);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0D, getZ(), 50, 1.5D, 1.0D, 1.5D, 0.2D);
            level.sendParticles(GOLD, getX(), getY() + 2.0D, getZ(), 40, 1.5D, 1.0D, 1.5D, 0.15D);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.0D),
                    e -> e != this && e.isAlive())) {
                e.knockback(1.6D, getX() - e.getX(), getZ() - e.getZ());
            }
            this.entityData.set(HALO, false);
            haloTicks = 110;
            setAction(A_STUN, 60);
            for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(40.0D))) {
                p.displayClientMessage(Component.translatable("message.heavenhell.herald_wing"), true);
            }
        }
    }

    private void tickDarkPassive(ServerLevel level) {
        if (this.tickCount % 3 == 0) {
            level.sendParticles(SHADOW_FINE, getX(), getY() + 1.2D, getZ(), 2, 0.5D, 0.9D, 0.5D, 0.01D);
        }
    }

    private boolean rageDark() {
        return !isLight() && getHealth() < getMaxHealth() * 0.5F;
    }

    // ------------------------------------------------------------------ elección de ataques

    private void chooseAction(ServerLevel level, LivingEntity t) {
        double dist = distanceTo(t);
        getLookControl().setLookAt(t, 30.0F, 30.0F);
        if (isLight()) {
            int wings = getWings();
            if (dist < 4.5D && cdSweep <= 0) {
                cdSweep = 70;
                setAction(A_SWEEP, 16);
                playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 2.0F, 0.7F);
            } else if (wings >= 1 && cdFlare <= 0 && dist > 4.0D) {
                cdFlare = 340;
                setAction(A_FLARE, 40);
                playSound(SoundEvents.BEACON_POWER_SELECT, 3.0F, 1.3F);
                for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(30.0D))) {
                    p.displayClientMessage(Component.translatable("message.heavenhell.herald_flare"), true);
                }
            } else if (wings >= 2 && cdPillars <= 0 && dist < 24.0D) {
                cdPillars = 200;
                castPillars(level, t);
                setAction(A_PILLARS, 36);
            } else if (cdRay <= 0 && dist > 3.0D && dist < 32.0D) {
                cdRay = wings == 0 ? 70 : 110;
                Vec3 eye = getEyePosition();
                lockedDir = t.getEyePosition().subtract(eye).normalize();
                setAction(A_RAY, 26);
                playSound(SoundEvents.BEACON_POWER_SELECT, 3.0F, 0.8F);
            }
        } else {
            if (cdPulse <= 0 && dist < 26.0D) {
                cdPulse = rageDark() ? 360 : 520;
                setAction(A_PULSE, 30);
                playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 0.6F);
            } else if (cdBlink <= 0 && dist > 3.5D && dist < 26.0D) {
                cdBlink = rageDark() ? 90 : 170;
                setAction(A_BLINK, 22);
                lockedPos = behind(t);
                playSound(SoundEvents.ENDERMAN_TELEPORT, 2.0F, 0.5F);
            } else if (cdTendrils <= 0 && dist < 22.0D) {
                cdTendrils = 150;
                lockedDir = t.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                castTendrils(level);
                setAction(A_TENDRILS, 40);
            } else if (cdSlash <= 0 && dist > 3.0D && dist < 28.0D) {
                cdSlash = rageDark() ? 50 : 80;
                lockedDir = t.getEyePosition().subtract(getEyePosition()).normalize();
                setAction(A_SLASH, 22);
                playSound(SoundEvents.BEACON_POWER_SELECT, 2.5F, 0.5F);
            } else if (dist < 4.0D && cdSweep <= 0) {
                cdSweep = 60;
                setAction(A_SWEEP, 14);
                playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 2.0F, 0.5F);
            }
        }
    }

    private Vec3 behind(LivingEntity t) {
        Vec3 look = t.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        if (look.lengthSqr() < 1.0E-4D) {
            look = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 p = t.position().subtract(look.normalize().scale(2.6D));
        return new Vec3(p.x, t.getY(), p.z);
    }

    // ------------------------------------------------------------------ ejecución

    private void runAction(ServerLevel level, LivingEntity t) {
        int action = getAction();
        if (t != null && action != A_STUN) {
            getLookControl().setLookAt(t, 40.0F, 40.0F);
        }
        switch (action) {
            case A_RAY -> tickRay(level);
            case A_FLARE -> tickFlare(level);
            case A_SWEEP -> tickSweep(level);
            case A_SLASH -> tickSlash(level);
            case A_BLINK -> tickBlink(level, t);
            case A_PULSE -> tickPulse(level);
            case A_PILLARS, A_TENDRILS -> {
                if (actionTicks <= 0) {
                    setAction(A_NONE, 0);
                }
            }
            case A_STUN -> {
                getNavigation().stop();
                if (actionTicks % 6 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.0D, getZ(), 3, 0.5D, 0.4D, 0.5D, 0.03D);
                }
                if (actionTicks <= 0) {
                    setAction(A_NONE, 0);
                }
            }
            default -> setAction(A_NONE, 0);
        }
    }

    private void tickRay(ServerLevel level) {
        getNavigation().stop();
        Vec3 from = getEyePosition();
        if (actionTicks > 8) {
            // Aviso: una línea fina que muestra por dónde va a pasar el rayo.
            if (actionTicks % 2 == 0) {
                line(level, from, from.add(lockedDir.scale(24.0D)), GOLD_FINE, 26);
            }
            return;
        }
        if (!actionDone) {
            actionDone = true;
            playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2.5F, 1.6F);
            playSound(SoundEvents.BEACON_DEACTIVATE, 2.5F, 1.8F);
            Vec3 to = from.add(lockedDir.scale(26.0D));
            for (int i = 0; i <= 52; i++) {
                Vec3 p = from.lerp(to, i / 52.0D);
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
                if (i % 2 == 0) {
                    level.sendParticles(GOLD, p.x, p.y, p.z, 1, 0.25D, 0.25D, 0.25D, 0.0D);
                }
            }
            AABB box = new AABB(from, to).inflate(1.1D);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && e.isAlive() && canHurt(e))) {
                Vec3 ep = e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D);
                Vec3 ab = to.subtract(from);
                double u = Mth.clamp(ep.subtract(from).dot(ab) / ab.lengthSqr(), 0.0D, 1.0D);
                if (from.add(ab.scale(u)).distanceTo(ep) <= 1.4D) {
                    e.hurt(damageSources().mobAttack(this), dmg(15.0F));
                    e.setSecondsOnFire(2);
                }
            }
        }
        if (actionTicks <= 0) {
            setAction(A_NONE, 0);
        }
    }

    private void tickFlare(ServerLevel level) {
        getNavigation().stop();
        if (actionTicks % 3 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getEyeY(), getZ(), 6, 0.3D, 0.3D, 0.3D, 0.12D);
        }
        if (actionTicks <= 0) {
            playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 3.0F, 1.9F);
            level.sendParticles(ParticleTypes.FLASH, getX(), getEyeY(), getZ(), 2, 0.0D, 0.0D, 0.0D, 0.0D);
            for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(30.0D), this::canAttackPlayer)) {
                Vec3 toHerald = getEyePosition().subtract(p.getEyePosition()).normalize();
                if (p.getLookAngle().dot(toHerald) > 0.45D) {
                    p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    p.hurt(damageSources().mobAttack(this), dmg(6.0F));
                }
            }
            setAction(A_NONE, 0);
        }
    }

    private void tickSweep(ServerLevel level) {
        getNavigation().stop();
        if (actionTicks <= 6 && !actionDone) {
            actionDone = true;
            boolean light = isLight();
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, light ? 0.8F : 0.5F);
            for (int r = 1; r <= 4; r++) {
                ring(level, position().add(0.0D, 0.4D, 0.0D), r * 1.2D, 12 + r * 6, light ? GOLD : SHADOW);
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.6D, 1.5D, 4.6D),
                    e -> e != this && e.isAlive() && canHurt(e))) {
                e.hurt(damageSources().mobAttack(this), dmg(light ? 12.0F : 13.0F));
                e.knockback(1.2D, getX() - e.getX(), getZ() - e.getZ());
            }
        }
        if (actionTicks <= 0) {
            setAction(A_NONE, 0);
        }
    }

    private void tickSlash(ServerLevel level) {
        getNavigation().stop();
        if (actionTicks % 2 == 0) {
            Vec3 p = getEyePosition().add(lockedDir.scale(0.8D));
            level.sendParticles(SHADOW_FINE, p.x, p.y, p.z, 4, 0.4D, 0.4D, 0.4D, 0.03D);
        }
        if (actionTicks <= 0) {
            Vec3 origin = position().add(0.0D, 1.3D, 0.0D).add(lockedDir.scale(1.2D));
            float roll = this.random.nextBoolean() ? 24.0F : -24.0F;
            AuraSlashEntity.fire(level, this, origin, lockedDir, AuraSlashEntity.DARK, roll, 1.35F, dmg(16.0F), 28.0F, 1.5F);
            playSound(SoundEvents.ENDER_DRAGON_FLAP, 3.0F, 0.5F);
            playSound(SoundEvents.WITHER_SHOOT, 2.0F, 0.6F);
            setAction(A_NONE, 0);
        }
    }

    private void tickBlink(ServerLevel level, LivingEntity t) {
        getNavigation().stop();
        if (actionTicks > 10) {
            level.sendParticles(SHADOW, getX(), getY() + 1.0D, getZ(), 6, 0.4D, 0.9D, 0.4D, 0.04D);
            return;
        }
        if (!actionDone) {
            actionDone = true;
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(), 40, 0.4D, 0.9D, 0.4D, 0.4D);
            Vec3 dest = t != null ? behind(t) : lockedPos;
            teleportTo(dest.x, dest.y, dest.z);
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(), 40, 0.4D, 0.9D, 0.4D, 0.4D);
            playSound(SoundEvents.ENDERMAN_TELEPORT, 2.5F, 0.4F);
            if (t != null) {
                getLookControl().setLookAt(t, 90.0F, 90.0F);
            }
        }
        if (actionTicks <= 4 && actionLength > 0) {
            // Tajo inmediato desde atrás.
            actionLength = 0;
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.5F);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.2D, 1.2D, 3.2D),
                    e -> e != this && e.isAlive() && canHurt(e))) {
                e.hurt(damageSources().mobAttack(this), dmg(14.0F));
                e.knockback(1.0D, getX() - e.getX(), getZ() - e.getZ());
            }
            ring(level, position().add(0.0D, 0.5D, 0.0D), 2.6D, 20, SHADOW);
        }
        if (actionTicks <= 0) {
            setAction(A_NONE, 0);
        }
    }

    private void tickPulse(ServerLevel level) {
        getNavigation().stop();
        if (actionTicks % 3 == 0) {
            ring(level, position().add(0.0D, 0.3D, 0.0D), 6.0D - actionTicks * 0.15D, 20, SHADOW);
        }
        if (actionTicks <= 0) {
            playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.5F, 0.5F);
            for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(24.0D), this::canAttackPlayer)) {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 140, 0));
            }
            // Apaga las antorchas y farolas cercanas: la pelea se juega con luz que hay que volver a poner.
            BlockPos c = blockPosition();
            int snuffed = 0;
            for (BlockPos pos : BlockPos.betweenClosed(c.offset(-9, -4, -9), c.offset(9, 5, 9))) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof TorchBlock || state.getBlock() instanceof LanternBlock) {
                    level.destroyBlock(pos, true);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D, 4, 0.1D, 0.2D, 0.1D, 0.02D);
                    if (++snuffed >= 40) {
                        break;
                    }
                }
            }
            for (int r = 1; r <= 8; r++) {
                ring(level, position().add(0.0D, 1.0D, 0.0D), r * 1.5D, 14 + r * 5, SHADOW);
            }
            setAction(A_NONE, 0);
        }
    }

    // ------------------------------------------------------------------ marcadores (pilares y zarcillos)

    private void castPillars(ServerLevel level, LivingEntity t) {
        playSound(SoundEvents.EVOKER_CAST_SPELL, 3.0F, 1.4F);
        for (int i = 0; i < 5; i++) {
            double a = this.random.nextDouble() * Math.PI * 2.0D;
            double r = i == 0 ? 0.0D : 2.0D + this.random.nextDouble() * 4.0D;
            Vec3 p = new Vec3(t.getX() + Math.cos(a) * r, t.getY(), t.getZ() + Math.sin(a) * r);
            markers.add(new Marker(p, 32 + i * 3));
        }
    }

    private void castTendrils(ServerLevel level) {
        playSound(SoundEvents.WARDEN_EMERGE, 2.0F, 0.8F);
        for (int i = 1; i <= 7; i++) {
            Vec3 p = position().add(lockedDir.scale(i * 2.4D));
            markers.add(new Marker(new Vec3(p.x, getY(), p.z), 10 + i * 3));
        }
    }

    private void tickMarkers(ServerLevel level) {
        Iterator<Marker> it = markers.iterator();
        boolean light = isLight();
        while (it.hasNext()) {
            Marker m = it.next();
            m.timer--;
            if (m.timer > 0) {
                if (m.timer % 3 == 0) {
                    ring(level, m.pos.add(0.0D, 0.1D, 0.0D), 1.4D, 12, light ? GOLD_FINE : SHADOW_FINE);
                }
                continue;
            }
            if (light) {
                level.sendParticles(ParticleTypes.END_ROD, m.pos.x, m.pos.y + 2.0D, m.pos.z, 24, 0.25D, 2.0D, 0.25D, 0.02D);
                level.sendParticles(GOLD, m.pos.x, m.pos.y + 1.0D, m.pos.z, 20, 0.5D, 1.6D, 0.5D, 0.02D);
                level.playSound(null, m.pos.x, m.pos.y, m.pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, getSoundSource(), 1.2F, 1.8F);
            } else {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.pos.x, m.pos.y + 0.5D, m.pos.z, 14, 0.3D, 0.8D, 0.3D, 0.05D);
                level.sendParticles(SHADOW, m.pos.x, m.pos.y + 1.0D, m.pos.z, 22, 0.4D, 1.2D, 0.4D, 0.04D);
                level.playSound(null, m.pos.x, m.pos.y, m.pos.z, SoundEvents.WITHER_BREAK_BLOCK, getSoundSource(), 1.0F, 0.7F);
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(m.pos, m.pos).inflate(1.6D, 3.0D, 1.6D),
                    e -> e != this && e.isAlive() && canHurt(e))) {
                e.hurt(damageSources().mobAttack(this), dmg(light ? 9.0F : 10.0F));
                e.addEffect(new MobEffectInstance(light ? MobEffects.BLINDNESS : MobEffects.MOVEMENT_SLOWDOWN, light ? 40 : 60, light ? 0 : 1));
            }
            it.remove();
        }
    }

    /** Solo daña a quien no es de su bando; así los ataques de área no hieren a su propio bando. */
    private boolean canHurt(LivingEntity e) {
        if (e instanceof Player p) {
            return !p.isCreative() && !p.isSpectator() && ModCapabilities.get(p).getFaction() != ownFaction();
        }
        return true;
    }

    // ------------------------------------------------------------------ muerte

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide) {
            ServerLevel level = (ServerLevel) this.level();
            level.sendParticles(isLight() ? GOLD : SHADOW, getX(), getY() + 1.5D, getZ(), 80, 1.5D, 1.5D, 1.5D, 0.15D);
            level.sendParticles(isLight() ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.5D, getZ(), 50, 1.2D, 1.5D, 1.2D, 0.2D);
            for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(48.0D))) {
                p.displayClientMessage(Component.translatable(isLight() ? "message.heavenhell.herald_light_defeated" : "message.heavenhell.herald_dark_defeated"), true);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isLight() ? SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM : SoundEvents.WITHER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isLight() ? SoundEvents.ALLAY_HURT : SoundEvents.WITHER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isLight() ? SoundEvents.ALLAY_DEATH : SoundEvents.WITHER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return isLight() ? 0.55F : 0.6F;
    }

    // ------------------------------------------------------------------ partículas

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
