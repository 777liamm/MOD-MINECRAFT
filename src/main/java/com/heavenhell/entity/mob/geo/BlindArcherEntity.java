package com.heavenhell.entity.mob.geo;

import com.heavenhell.entity.MobSpellEntity;
import com.heavenhell.skill.SkillManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Arquero ciego de la luz. No ve: escucha. Mientras apoya la mano en la tierra, todo el que se mueva de pie queda
 * marcado y recibe una flecha; quedarse quieto o agacharse lo deja sin nada a que apuntar. Ademas hace llover
 * flechas, amarra con raices y salta hacia atras si lo acorralan.
 */
public class BlindArcherEntity extends RiftCreature {

    private static final int SHOOT = 1;
    private static final int VOLLEY = 2;
    private static final int LISTEN = 3;
    private static final int ROOTS = 4;
    private static final int LEAP = 5;

    private static final double HEARING = 24.0D;

    private int listenCooldown = 90;
    private int volleyCooldown = 140;
    private int rootsCooldown = 60;
    private int leapCooldown = 40;
    /** Escucha en curso: ultima posicion de cada jugador y a quienes ya oyo. */
    private final Map<ServerPlayer, Vec3> lastHeard = new LinkedHashMap<>();
    private final Set<ServerPlayer> heard = new LinkedHashSet<>();

    public BlindArcherEntity(EntityType<? extends BlindArcherEntity> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public boolean isLight() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new KeepDistanceGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        registerTargetGoals();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.listenCooldown > 0) {
            this.listenCooldown--;
        }
        if (this.volleyCooldown > 0) {
            this.volleyCooldown--;
        }
        if (this.rootsCooldown > 0) {
            this.rootsCooldown--;
        }
        if (this.leapCooldown > 0) {
            this.leapCooldown--;
        }
    }

    @Override
    protected String animationFor(int action) {
        return switch (action) {
            case SHOOT -> "shoot";
            case VOLLEY -> "volley";
            case LISTEN -> "listen";
            case ROOTS -> "roots";
            default -> "leap";
        };
    }

    @Override
    protected void chooseAction(LivingEntity target) {
        double dist = this.distanceTo(target);
        if (dist < 4.0D && this.leapCooldown <= 0 && this.onGround()) {
            this.leapCooldown = 100;
            startAction(LEAP, 16, 4);
        } else if (dist < HEARING && this.listenCooldown <= 0 && this.onGround()) {
            this.listenCooldown = 220;
            startAction(LISTEN, 44, 20);
        } else if (dist < 12.0D && this.rootsCooldown <= 0) {
            this.rootsCooldown = 180;
            startAction(ROOTS, 28, 10);
            this.playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.0F, 1.2F);
        } else if (dist < 22.0D && this.volleyCooldown <= 0) {
            this.volleyCooldown = 200;
            startAction(VOLLEY, 36, 20);
            this.playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.0F, 0.7F);
        } else if (dist < 22.0D) {
            startAction(SHOOT, 30, 14);
            this.playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE, 1.0F, 0.9F);
        }
    }

    @Override
    protected void performAction(int action, int tick) {
        LivingEntity target = getTarget();
        ServerLevel level = (ServerLevel) this.level();
        this.getNavigation().stop();
        if (action == SHOOT && tick == 20 && target != null) {
            Vec3 aim = aimAt(target);
            // No ve: a un blanco que no hace ruido le apunta de memoria.
            if (target.isCrouching() && this.distanceTo(target) > 8.0D) {
                aim = aim.yRot((this.random.nextFloat() - 0.5F) * 0.3F);
            }
            loose(level, aim, 1.6D, power(1.0F));
        } else if (action == VOLLEY && tick == 22 && target != null) {
            volley(level, target.position());
            this.playSound(SoundEvents.ARROW_SHOOT, 1.2F, 0.6F);
        } else if (action == ROOTS && tick == 16 && target != null) {
            this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F);
            MobSpellEntity.erupt(level, this, MobSpellEntity.Kind.VINES, target.position(), power(0.8F));
        } else if (action == LISTEN) {
            listen(level, tick);
        } else if (action == LEAP && tick == 2 && target != null) {
            Vec3 away = this.position().subtract(target.position()).multiply(1, 0, 1).normalize();
            face(target.position());
            this.setDeltaMovement(away.x * 0.95D, 0.45D, away.z * 0.95D);
            this.hurtMarked = true;
            this.playSound(SoundEvents.PHANTOM_FLAP, 1.0F, 1.6F);
        }
    }

    private void listen(ServerLevel level, int tick) {
        if (tick == 8) {
            this.lastHeard.clear();
            this.heard.clear();
            MobSpellEntity.attach(level, this, MobSpellEntity.Kind.ECHO, this, 0.0F);
            this.playSound(SoundEvents.WARDEN_HEARTBEAT, 3.0F, 1.4F);
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.5F);
            for (ServerPlayer player : listeners(level)) {
                this.lastHeard.put(player, player.position());
                player.displayClientMessage(Component.translatable("msg.heavenhell.archer_listen"), true);
            }
        } else if (tick == 12) {
            this.lastHeard.replaceAll((player, old) -> player.position());
        } else if (tick > 12 && tick <= 30) {
            // Los primeros 4 ticks de aviso no cuentan, para dar tiempo a frenar.
            for (Map.Entry<ServerPlayer, Vec3> entry : this.lastHeard.entrySet()) {
                ServerPlayer player = entry.getKey();
                Vec3 now = player.position();
                if (now.distanceToSqr(entry.getValue()) > 0.008D && !player.isCrouching() && this.heard.add(player)) {
                    player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0));
                    player.displayClientMessage(Component.translatable("msg.heavenhell.archer_heard"), true);
                    this.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2.0F, 1.8F);
                }
                entry.setValue(now);
            }
        }
        if (tick == 30 && !this.heard.isEmpty()) {
            face(this.heard.iterator().next().position());
        }
        if (tick == 32) {
            for (ServerPlayer player : this.heard) {
                if (player.isAlive() && this.hasLineOfSight(player)) {
                    loose(level, aimAt(player), 2.4D, power(1.7F));
                }
            }
        }
    }

    private java.util.List<ServerPlayer> listeners(ServerLevel level) {
        return level.getPlayers(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceTo(this) <= HEARING);
    }

    private Vec3 eye() {
        return this.position().add(0.0D, 1.5D, 0.0D);
    }

    private Vec3 aimAt(LivingEntity target) {
        return target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D).subtract(eye()).normalize();
    }

    private void loose(ServerLevel level, Vec3 aim, double speed, float damage) {
        MobSpellEntity.shoot(level, this, MobSpellEntity.Kind.ARROW, eye().add(aim.scale(0.9D)), aim.scale(speed), damage);
        this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.5F);
        this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.8F);
    }

    /** Siete flechas que caen: la primera sobre el objetivo, las demas alrededor. */
    private void volley(ServerLevel level, Vec3 center) {
        float damage = power(1.2F);
        for (int i = 0; i < 7; i++) {
            double angle = i * Math.PI / 3.0D + this.random.nextDouble() * 0.5D;
            double off = i == 0 ? 0.0D : 2.2D + this.random.nextDouble() * 1.6D;
            Vec3 at = center.add(Math.cos(angle) * off, 0.0D, Math.sin(angle) * off);
            SkillManager.schedule(1 + i * 3, () -> {
                if (isAlive()) {
                    MobSpellEntity.erupt(level, this, MobSpellEntity.Kind.SKY_ARROW, at, damage);
                }
            });
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    private final class KeepDistanceGoal extends Goal {
        private int repath;

        KeepDistanceGoal() {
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
            double dist = distanceTo(target);
            if (--this.repath > 0) {
                return;
            }
            this.repath = 10;
            if (dist < 6.0D) {
                Vec3 away = DefaultRandomPos.getPosAway(BlindArcherEntity.this, 10, 4, target.position());
                if (away != null) {
                    getNavigation().moveTo(away.x, away.y, away.z, 1.1D);
                }
            } else if (dist > 16.0D || !hasLineOfSight(target)) {
                getNavigation().moveTo(target, 1.0D);
            } else {
                getNavigation().stop();
                face(target.position());
            }
        }
    }
}
