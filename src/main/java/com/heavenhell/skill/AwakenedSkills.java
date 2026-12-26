package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.ArcaneEntity.Kind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Maestro de armas: armas de maná que se encadenan. */
final class AwakenedSkills {

    private static final long COMBO_WINDOW = 80L;

    private AwakenedSkills() {
    }

    static void register() {
        SystemClass arms = SystemClass.WEAPON_MASTER;
        Skills.add(new Skill("combo_switch", arms, Skill.Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("mana_blade", arms, Skill.Kind.ACTIVE, 1, 10, 30, AwakenedSkills::blade));
        Skills.add(new Skill("mana_lance", arms, Skill.Kind.ACTIVE, 3, 18, 90, AwakenedSkills::lance));
        Skills.add(Skill.charged("mana_maul", arms, 8, 35, 30, (player, data, state) -> {
            SwordAnim.glyph(player, SpellSchool.ARCANE, 30);
            SpellUtil.sound(player, SoundEvents.BEACON_ACTIVATE, 0.6F, 1.6F);
            return true;
        }, AwakenedSkills::maul));
        Skills.add(new Skill("arsenal", arms, Skill.Kind.ULTIMATE, 20, 70, 900, AwakenedSkills::arsenal));
    }

    private static void burst(ServerLevel level, Vec3 at, net.minecraft.core.particles.ParticleOptions particle, int count, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, 0.15D, 0.15D, 0.15D, speed);
    }

    // ------------------------------------------------------------------ Maestro de armas

    /** Cambio de arma: encadenar técnicas distintas suma hasta +60% de daño. */
    private static float combo(ServerPlayer player, PlayerSkillState state, String weapon) {
        long now = player.level().getGameTime();
        boolean chained = now - state.lastWeaponTime <= COMBO_WINDOW && !state.lastWeapon.equals(weapon);
        state.comboStacks = chained ? Math.min(3, state.comboStacks + 1) : 0;
        state.lastWeapon = weapon;
        state.lastWeaponTime = now;
        if (state.comboStacks > 0) {
            SpellUtil.sound(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7F, 0.9F + 0.25F * state.comboStacks);
        }
        return 1.0F + 0.2F * state.comboStacks;
    }

    private static boolean blade(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        float bonus = combo(player, state, "blade");
        state.guardUntil = player.level().getGameTime() + 10L;
        SwordAnim.MANA_SLASH.play(player);
        ArcaneEntity.spawn(player, Kind.SWING, player.position(), Vec3.ZERO, null);
        SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.2F);
        SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_HIT, 1.0F, 1.5F);
        SkillManager.schedule(4, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            Vec3 look = player.getLookAngle();
            for (LivingEntity e : SpellUtil.around(player, player.position().add(0.0D, 1.0D, 0.0D), 3.8D)) {
                Vec3 to = e.position().subtract(player.position()).normalize();
                if (!SpellUtil.isAlly(player, e) && to.dot(look) > 0.25D) {
                    SpellUtil.hurt(player, e, 7.0F * bonus);
                }
            }
        });
        return true;
    }

    private static boolean lance(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        float bonus = combo(player, state, "lance");
        SwordAnim.MANA_DASH.play(player);
        ArcaneEntity.spawn(player, Kind.THRUST, player.position(), Vec3.ZERO, null);
        SpellUtil.sound(player, SoundEvents.TRIDENT_THROW, 1.0F, 1.2F);
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 1.7D, Math.max(-0.2D, look.y * 0.8D) + 0.12D, look.z * 1.7D);
        player.hurtMarked = true;
        Set<Integer> done = new HashSet<>();
        for (int t = 1; t <= 9; t++) {
            SkillManager.schedule(t, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                player.fallDistance = 0.0F;
                Vec3 front = player.position().add(0.0D, 1.0D, 0.0D).add(player.getLookAngle().scale(1.2D));
                for (LivingEntity e : SpellUtil.around(player, front, 1.6D)) {
                    if (!SpellUtil.isAlly(player, e) && done.add(e.getId())) {
                        SpellUtil.hurt(player, e, 8.0F * bonus);
                    }
                }
            });
        }
        return true;
    }

    private static int maul(ServerPlayer player, PlayerSystemData data, PlayerSkillState state, int held, float charge) {
        if (held < 0) {
            return -1;
        }
        float bonus = combo(player, state, "maul");
        SwordAnim.MANA_SLAM.play(player);
        ArcaneEntity.spawn(player, Kind.SLAM, player.position(), Vec3.ZERO, null);
        SkillManager.schedule(8, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            ServerLevel level = player.serverLevel();
            float yaw = player.getYRot() * ((float) Math.PI / 180.0F);
            Vec3 at = player.position().add(-Math.sin(yaw) * 2.6D, 0.0D, Math.cos(yaw) * 2.6D);
            double radius = 2.5D + 2.0D * charge;
            SpellUtil.soundAt(level, at, SoundEvents.ANVIL_LAND, 0.8F, 0.6F);
            SpellUtil.soundAt(level, at, SoundEvents.GENERIC_EXPLODE, 0.7F, 0.8F);
            net.minecraft.world.level.block.state.BlockState floor = level.getBlockState(net.minecraft.core.BlockPos.containing(at).below());
            if (!floor.isAir()) {
                burst(level, at, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, floor), 60, 0.2D);
            }
            SpellUtil.ring(level, at.add(0.0D, 0.1D, 0.0D), radius, 36, ParticleTypes.END_ROD);
            for (LivingEntity e : SpellUtil.around(player, at, radius)) {
                if (!SpellUtil.isAlly(player, e)) {
                    SpellUtil.hurt(player, e, (8.0F + 8.0F * charge) * bonus);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
                    e.setDeltaMovement(e.getDeltaMovement().add(0.0D, 0.5D, 0.0D));
                    e.hurtMarked = true;
                }
            }
        });
        return 140;
    }

    private static boolean arsenal(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 ground = SpellUtil.groundPoint(player, 24.0D);
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, SpellSchool.ARCANE, 50);
        SpellUtil.sound(player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.3F);
        Kind[] kinds = {Kind.RAIN_SWORD, Kind.RAIN_SPEAR, Kind.RAIN_HAMMER};
        for (int i = 0; i < 18; i++) {
            Kind kind = kinds[i % 3];
            double angle = i * 2.4D;
            double dist = 5.0D * Math.sqrt((i + 0.5D) / 18.0D);
            SkillManager.schedule(8 + i * 2, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                Vec3 from = ground.add(Math.cos(angle) * dist, 11.0D, Math.sin(angle) * dist);
                ArcaneEntity.spawn(player, kind, from, new Vec3(0.0D, -1.4D, 0.0D), (hit, at) -> {
                    ServerLevel level = player.serverLevel();
                    SpellUtil.soundAt(level, at, SoundEvents.TRIDENT_HIT_GROUND, 0.8F, 0.8F);
                    burst(level, at, ParticleTypes.END_ROD, 8, 0.1D);
                    for (LivingEntity e : SpellUtil.around(player, at, 2.0D)) {
                        if (!SpellUtil.isAlly(player, e)) {
                            SpellUtil.hurt(player, e, kind == Kind.RAIN_HAMMER ? 7.0F : 5.0F);
                        }
                    }
                });
            });
        }
        return true;
    }
}
