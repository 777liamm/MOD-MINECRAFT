package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.BloodLanceEntity;
import com.heavenhell.skill.Skill.Kind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Vampiro: magia de sangre. Cada hechizo cuesta vida además de maná, el poder sube (poco) con la vida máxima,
 * y el mordisco absorbe sobre todo maná. Debilidad: a pleno sol no recupera maná.
 */
public final class VampireSkills {


    private VampireSkills() {
    }

    static void register() {
        Skills.add(new Skill("noble_blood", SystemClass.VAMPIRE, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(Skill.charged("blood_lance", SystemClass.VAMPIRE, 1, 30, BloodLanceEntity.MAX_CHARGE,
                VampireSkills::lanceStart, VampireSkills::lanceRelease).withChargeCap(p -> lanceCap(p)));
        Skills.add(new Skill("vampiric_bite", SystemClass.VAMPIRE, Kind.ACTIVE, 1, 0, 160, VampireSkills::bite));
        Skills.add(new Skill("blood_step", SystemClass.VAMPIRE, Kind.ACTIVE, 5, 15, 120, VampireSkills::bloodStep));
    }

    // ------------------------------------------------------------------ utilidades

    /** Sangre noble: el poder mágico crece con la vida máxima, de forma moderada (tope +60%). */
    private static float power(ServerPlayer player) {
        double extra = Math.max(0.0D, player.getAttributeValue(Attributes.MAX_HEALTH) - 20.0D);
        return (float) (1.0D + Math.min(0.6D, extra * 0.015D));
    }

    /** Magia de sangre: pagar con vida. Nunca te mata, te deja con al menos 1 corazón. */
    private static boolean payBlood(ServerPlayer player, PlayerSkillState state, float hearts) {
        float cost = hearts * 2.0F;
        if (player.getHealth() <= cost + 2.0F) {
            SkillManager.refuse(player, state, "message.heavenhell.too_weak");
            return false;
        }
        player.setHealth(player.getHealth() - cost);
        BloodFx.send(player.serverLevel(), BloodFx.COST, player.position().add(0.0D, 1.2D, 0.0D), Vec3.ZERO, 0.0F);
        return true;
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent event, float volume, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, volume, pitch);
    }

    private static boolean valid(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved();
    }

    /** Debilidad del vampiro: a pleno sol (día, cielo despejado sobre la cabeza, sin lluvia) no recupera maná. */
    static boolean sunBlocksRegen(ServerPlayer player, PlayerSystemData data) {
        if (data.getSystemClass() != SystemClass.VAMPIRE) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        return level.dimensionType().hasSkyLight() && level.isDay() && !level.isRaining()
                && level.canSeeSky(player.blockPosition().above());
    }

    // ------------------------------------------------------------------ Lanza de sangre

    /** Empieza a cargar: la sangre se junta delante del vampiro mientras mantiene la tecla. */
    /** Corazones de sangre que cuesta la lanza según la carga (el mismo cálculo que al soltarla). */
    public static float lanceCostHearts(float charge) {
        return Mth.lerp(charge, 0.6F, 2.6F);
    }

    /**
     * Hasta dónde puede cargar la lanza con la sangre que le queda: siempre se reserva un corazón. Con muy poca sangre
     * el tope es 0 y ni siquiera puede empezar a cargar.
     */
    public static float lanceCap(net.minecraft.world.entity.player.Player player) {
        float hearts = (player.getHealth() - 2.0F) / 2.0F;
        return Mth.clamp((hearts - 0.6F) / 2.0F, 0.0F, 1.0F);
    }

    private static boolean lanceStart(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (lanceCap(player) < 0.06F) {
            SkillManager.refuse(player, state, "message.heavenhell.too_weak");
            return false;
        }
        BloodLanceEntity lance = BloodLanceEntity.create(player.level(), player, power(player));
        state.chargeEntity = lance.getId();
        SwordAnim.LANCE_CHARGE.play(player);
        SwordAnim.glyph(player, SpellSchool.BLOOD, BloodLanceEntity.MAX_CHARGE + 10);
        sound(player, SoundEvents.HONEY_BLOCK_PLACE, 0.9F, 0.5F);
        sound(player, SoundEvents.SOUL_ESCAPE, 0.5F, 0.5F);
        return true;
    }

    /**
     * Al soltar: sale la lanza. Carga corta = lanza ligera y rápida que se frena en el primer enemigo; carga completa =
     * lanza pesada de largo alcance que atraviesa y estalla. Cuesta más vida y enfría más cuanto más se cargó.
     */
    private static int lanceRelease(ServerPlayer player, PlayerSystemData data, PlayerSkillState state, int held, float charge) {
        net.minecraft.world.entity.Entity found = player.serverLevel().getEntity(state.chargeEntity);
        if (!(found instanceof BloodLanceEntity lance) || lance.isRemoved()) {
            return -1;
        }
        if (held < 0) {
            lance.discard();
            return -1;
        }
        if (!payBlood(player, state, lanceCostHearts(charge))) {
            lance.discard();
            return -1;
        }
        lance.lockCharge(charge);
        SwordAnim.LANCE_THROW.play(player);
        // El brazo empuja en el tick 5 de la animación: la lanza sale justo ahí.
        SkillManager.schedule(4, () -> {
            if (valid(player) && !lance.isRemoved()) {
                lance.launch(player.serverLevel(), player);
            } else {
                lance.discard();
            }
        });
        return Mth.floor(Mth.lerp(charge, 30.0F, 150.0F));
    }

    // ------------------------------------------------------------------ Mordisco

    private static boolean bite(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        AABB area = player.getBoundingBox().inflate(3.6D);
        List<LivingEntity> candidates = player.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !(e instanceof ArmorStand) && player.hasLineOfSight(e));
        LivingEntity target = candidates.stream()
                .filter(e -> {
                    Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                    return to.length() <= 3.4D && to.normalize().dot(look) > 0.65D;
                })
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
        if (target == null) {
            SkillManager.refuse(player, state, "message.heavenhell.no_target");
            return false;
        }

        SwordAnim.BITE.play(player);
        sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.6F, 0.7F);
        final LivingEntity victim = target;
        SkillManager.schedule(4, () -> {
            if (!valid(player) || !victim.isAlive() || player.distanceToSqr(victim) > 36.0D) {
                return;
            }
            ServerLevel level = player.serverLevel();
            Vec3 chest = victim.position().add(0.0D, victim.getBbHeight() * 0.7D, 0.0D);
            victim.invulnerableTime = 0;
            victim.hurt(player.damageSources().playerAttack(player), 3.0F * power(player));
            sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 0.7F);
            sound(player, SoundEvents.HONEY_DRINK, 1.0F, 0.6F);

            // Absorbe maná: de otro jugador si lo tiene (se lo quita), y si no, una cantidad fija. Cura apenas.
            PlayerSkillState mine = SkillManager.state(player);
            double stolen = 12.0D;
            if (victim instanceof ServerPlayer other) {
                PlayerSkillState theirs = SkillManager.state(other);
                double taken = Math.max(0.0D, Math.min(16.0D, theirs.mana));
                theirs.mana -= taken;
                stolen = taken;
            }
            mine.mana = Math.min(SkillManager.maxMana(data), Math.max(0.0D, mine.mana) + stolen);
            player.heal(1.0F);

            // La sangre fluye de la presa hacia el vampiro en tres hilos que laten.
            MagicFx.burst(level, MagicFx.BLOOD, chest, 0.35F);
            BloodFx.send(level, BloodFx.BITE, chest, player.position().add(0.0D, 1.3D, 0.0D).subtract(chest), 1.0F);
        });
        Mastery.add(player, 1);
        return true;
    }

    // ------------------------------------------------------------------ Paso de sangre

    private static boolean bloodStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(dir.scale(7.0D)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        double distance = hit.getType() == HitResult.Type.MISS ? 7.0D : Math.max(0.0D, eye.distanceTo(hit.getLocation()) - 0.6D);
        Vec3 destination = null;
        for (double d = distance; d >= 1.5D; d -= 0.5D) {
            Vec3 feet = eye.add(dir.scale(d)).subtract(0.0D, player.getEyeHeight(), 0.0D);
            if (level.noCollision(player, player.getBoundingBox().move(feet.subtract(player.position())))) {
                destination = feet;
                break;
            }
        }
        if (destination == null) {
            return false;
        }
        if (!payBlood(player, state, 1.0F)) {
            return false;
        }

        final Vec3 target = destination;
        SwordAnim.BLOOD_STEP.play(player);
        sound(player, SoundEvents.SLIME_SQUISH, 1.0F, 0.5F);
        // El cuerpo se deshace en sangre: una estela marca el camino y queda un estallido en la salida y en la llegada.
        MagicFx.burst(level, MagicFx.BLOOD, player.position().add(0.0D, 1.0D, 0.0D), 0.5F);
        MagicFx.burst(level, MagicFx.BLOOD, target.add(0.0D, 1.0D, 0.0D), 0.5F);
        BloodFx.send(level, BloodFx.STEP, player.position(), target.subtract(player.position()), 1.0F);
        // ...y se vuelve a formar en el destino.
        SkillManager.schedule(5, () -> {
            if (!valid(player)) {
                return;
            }
            player.connection.teleport(target.x, target.y, target.z, player.getYRot(), player.getXRot());
            player.fallDistance = 0.0F;
            sound(player, SoundEvents.SLIME_BLOCK_PLACE, 1.0F, 0.6F);
            sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.4F, 0.5F);
        });
        return true;
    }
}
