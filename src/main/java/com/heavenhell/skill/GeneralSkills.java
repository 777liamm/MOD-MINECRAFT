package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.mob.ShadowSoldierEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.skill.Skill.Kind;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.List;

/**
 * Habilidades generales: las puede usar cualquier clase, de cualquier bando, desde cierto nivel. Son de estilo
 * manhwa (aura, instinto, intención asesina) y no ocupan espacio hasta que las equipes.
 */
final class GeneralSkills {

    private GeneralSkills() {
    }

    static void register() {
        Skills.add(new Skill("aura_dash", SystemClass.NONE, Kind.ACTIVE, 3, 15, 60, GeneralSkills::auraDash));
        Skills.add(new Skill("aura_guard", SystemClass.NONE, Kind.ACTIVE, 6, 25, 200, GeneralSkills::auraGuard));
        Skills.add(new Skill("instinct", SystemClass.NONE, Kind.ACTIVE, 10, 20, 300, GeneralSkills::instinct));
        Skills.add(new Skill("killing_intent", SystemClass.NONE, Kind.ACTIVE, 15, 35, 400, GeneralSkills::killingIntent));
        Skills.add(new Skill("aura_shock", SystemClass.NONE, Kind.ACTIVE, 20, 40, 240, GeneralSkills::auraShock));
        Skills.add(new Skill("aura_leap", SystemClass.NONE, Kind.ACTIVE, 25, 25, 120, GeneralSkills::auraLeap));
        Skills.add(new Skill("meditation", SystemClass.NONE, Kind.ACTIVE, 30, 0, 900, GeneralSkills::meditation));
    }

    /** El aura toma el color del bando: dorado pálido para la Luz y sombra azulada para el resto. */
    private static ParticleOptions aura(PlayerSystemData data) {
        return data.getFaction() == Faction.LIGHT ? SpellUtil.GOLD_FINE : SpellUtil.SHADOW_FINE;
    }

    private static ParticleOptions auraBig(PlayerSystemData data) {
        return data.getFaction() == Faction.LIGHT ? SpellUtil.GOLD : SpellUtil.SHADOW;
    }

    private static SpellSchool school(PlayerSystemData data) {
        return SpellSchool.of(data.getSystemClass());
    }

    private static boolean enemyOf(ServerPlayer player, LivingEntity e) {
        if (e == player || !e.isAlive() || SpellUtil.isAlly(player, e)) {
            return false;
        }
        return !(e instanceof ShadowSoldierEntity s && player.getUUID().equals(s.getOwnerId()));
    }

    // ------------------------------------------------------------------ Paso fugaz

    private static boolean auraDash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0.0D, look.z);
        if (dir.lengthSqr() < 1.0E-4D) {
            dir = Vec3.directionFromRotation(0.0F, player.getYRot());
        }
        dir = dir.normalize();
        SwordAnim.CAST_LEAP.play(player);
        SpellUtil.sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.6F, 1.7F);
        SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.5F);
        player.setDeltaMovement(dir.x * 1.9D, Math.max(player.getDeltaMovement().y, 0.12D), dir.z * 1.9D);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        // Un instante de invulnerabilidad: el cuerpo ya no está donde el golpe lo busca.
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 8, 4, false, false, false));
        ParticleOptions p = aura(data);
        for (int k = 0; k < 9; k++) {
            SkillManager.schedule(k, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                level.sendParticles(p, player.getX(), player.getY() + 1.0D, player.getZ(), 12, 0.22D, 0.6D, 0.22D, 0.01D);
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1D, player.getZ(), 2, 0.2D, 0.0D, 0.2D, 0.01D);
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Guardia de aura

    private static boolean auraGuard(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        int amp = Math.min(4, 1 + data.getLevel() / 20);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, amp, false, false, true));
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, school(data), 18);
        SpellUtil.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.5F);
        SpellUtil.sound(player, SoundEvents.SHIELD_BLOCK, 0.7F, 0.7F);
        ParticleOptions p = aura(data);
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 4; i++) {
            final int step = i;
            SkillManager.schedule(i * 3, () -> {
                if (SpellUtil.valid(player)) {
                    SpellUtil.ring(level, player.position().add(0.0D, 0.15D + step * 0.55D, 0.0D), 1.1D - step * 0.06D, 18, p);
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Instinto

    private static boolean instinct(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(28.0D),
                e -> e instanceof Enemy && e.isAlive() && e != player);
        for (LivingEntity e : found) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false, false));
        }
        SwordAnim.CAST_HOLD.play(player);
        SpellUtil.sound(player, SoundEvents.WARDEN_HEARTBEAT, 1.0F, 1.0F);
        SpellUtil.ring(level, player.position().add(0.0D, 0.2D, 0.0D), 1.0D, 14, aura(data));
        for (int r = 1; r <= 6; r++) {
            final int radius = r;
            SkillManager.schedule(r * 2, () -> {
                if (SpellUtil.valid(player)) {
                    SpellUtil.ring(level, player.position().add(0.0D, 0.2D, 0.0D), radius * 4.5D, 14 + radius * 8, aura(data));
                }
            });
        }
        player.displayClientMessage(Component.translatable("message.heavenhell.instinct", found.size()), true);
        return true;
    }

    // ------------------------------------------------------------------ Intención asesina

    private static boolean killingIntent(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, school(data), 24);
        SpellUtil.sound(player, SoundEvents.WARDEN_ROAR, 0.7F, 0.6F);
        Vec3 c = player.position();
        for (int r = 1; r <= 6; r++) {
            final int radius = r;
            SkillManager.schedule(r, () -> {
                if (SpellUtil.valid(player)) {
                    SpellUtil.ring(level, c.add(0.0D, 0.3D, 0.0D), radius * 2.0D, 12 + radius * 6, auraBig(data));
                    SpellUtil.ring(level, c.add(0.0D, 1.2D, 0.0D), radius * 2.0D, 12 + radius * 6, ParticleTypes.SMOKE);
                }
            });
        }
        SkillManager.schedule(4, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(12.0D),
                    e -> e instanceof Enemy && e.isAlive() && !e.getType().is(Tags.EntityTypes.BOSSES))) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
                Vec3 away = e.position().subtract(player.position()).multiply(1.0D, 0.0D, 1.0D);
                if (away.lengthSqr() > 1.0E-4D) {
                    e.knockback(0.5D, -away.x, -away.z);
                }
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Impacto de aura

    private static boolean auraShock(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, school(data), 18);
        SpellUtil.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 0.6F);
        float damage = 6.0F + data.getLevel() * 0.15F;
        SkillManager.schedule(10, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            ServerLevel level = player.serverLevel();
            Vec3 c = player.position();
            SpellUtil.sound(player, SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.9F, 1.3F);
            level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.3D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            for (int r = 1; r <= 6; r++) {
                SpellUtil.ring(level, c.add(0.0D, 0.15D + r * 0.03D, 0.0D), r * 1.0D, 12 + r * 6, auraBig(data));
            }
            for (LivingEntity e : SpellUtil.around(player, c.add(0.0D, 1.0D, 0.0D), 6.0D)) {
                if (!enemyOf(player, e)) {
                    continue;
                }
                SpellUtil.hurt(player, e, damage);
                Vec3 push = e.position().subtract(c).multiply(1.0D, 0.0D, 1.0D);
                if (push.lengthSqr() > 1.0E-4D) {
                    e.knockback(1.1D, -push.x, -push.z);
                }
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Salto de aura

    private static boolean auraLeap(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0.0D, look.z);
        dir = dir.lengthSqr() < 1.0E-4D ? Vec3.ZERO : dir.normalize();
        SwordAnim.CAST_LEAP.play(player);
        SpellUtil.sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.8F, 1.1F);
        player.setDeltaMovement(dir.x * 0.75D, 1.05D, dir.z * 0.75D);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 70, 0, false, false, false));
        ServerLevel level = player.serverLevel();
        SpellUtil.ring(level, player.position().add(0.0D, 0.15D, 0.0D), 1.2D, 16, auraBig(data));
        ParticleOptions p = aura(data);
        for (int k = 1; k <= 12; k++) {
            SkillManager.schedule(k, () -> {
                if (SpellUtil.valid(player)) {
                    level.sendParticles(p, player.getX(), player.getY() + 0.4D, player.getZ(), 6, 0.25D, 0.2D, 0.25D, 0.01D);
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Meditación

    private static boolean meditation(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 start = player.position();
        boolean[] broken = {false};
        SwordAnim.CAST_HOLD.play(player);
        SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 0.7F);
        ParticleOptions p = aura(data);
        ServerLevel level = player.serverLevel();
        for (int k = 1; k <= 10; k++) {
            final int step = k;
            SkillManager.schedule(k * 4, () -> {
                if (broken[0] || !SpellUtil.valid(player)) {
                    return;
                }
                if (player.position().distanceToSqr(start) > 2.25D || player.hurtTime > 0) {
                    broken[0] = true;
                    player.displayClientMessage(Component.translatable("message.heavenhell.meditation_broken"), true);
                    return;
                }
                double a = step * 0.9D;
                level.sendParticles(p, player.getX() + Math.cos(a) * 0.9D, player.getY() + step * 0.18D, player.getZ() + Math.sin(a) * 0.9D, 2, 0.0D, 0.0D, 0.0D, 0.0D);
                level.sendParticles(p, player.getX() - Math.cos(a) * 0.9D, player.getY() + step * 0.18D, player.getZ() - Math.sin(a) * 0.9D, 2, 0.0D, 0.0D, 0.0D, 0.0D);
            });
        }
        SkillManager.schedule(42, () -> {
            if (broken[0] || !SpellUtil.valid(player)) {
                return;
            }
            double max = SkillManager.maxMana(data);
            state.mana = Math.min(max, state.mana + max * 0.35D);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 14, 0.3D, 0.6D, 0.3D, 0.04D);
            SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.9F, 1.1F);
        });
        return true;
    }
}
