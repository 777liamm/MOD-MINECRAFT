package com.heavenhell.skill;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.AuraSlashEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Caballero (despertado): puro oficio de espada al principio; a nivel {@link Subclass#LEVEL} elige entre
 * imbuir el acero con maná (Caballero mágico) o forjar el aura de su propio cuerpo (Caballero de aura).
 */
final class SwordsmanSkills {

    private SwordsmanSkills() {
    }

    static void register() {
        SystemClass knight = SystemClass.KNIGHT;
        Skills.add(new Skill("knight_discipline", knight, Skill.Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("heavy_cut", knight, Skill.Kind.ACTIVE, 1, 10, 50, SwordsmanSkills::heavyCut));
        Skills.add(new Skill("knight_charge", knight, Skill.Kind.ACTIVE, 3, 16, 110, SwordsmanSkills::charge));
        Skills.add(new Skill("parry", knight, Skill.Kind.ACTIVE, 5, 12, 120, SwordsmanSkills::parry));
        Skills.add(new Skill("whirlwind", knight, Skill.Kind.ACTIVE, 7, 26, 200, SwordsmanSkills::whirlwind));

        add("rune_edge", Subclass.SPELLBLADE, Skill.Kind.ACTIVE, 10, 30, 400, SwordsmanSkills::runeEdge);
        add("rune_wave", Subclass.SPELLBLADE, Skill.Kind.ACTIVE, 14, 28, 140, SwordsmanSkills::runeWave);
        add("sword_circle", Subclass.SPELLBLADE, Skill.Kind.ULTIMATE, 20, 65, 700, SwordsmanSkills::swordCircle);

        add("aura_cut", Subclass.AURA_KNIGHT, Skill.Kind.ACTIVE, 10, 22, 100, SwordsmanSkills::auraCut);
        add("aura_body", Subclass.AURA_KNIGHT, Skill.Kind.ACTIVE, 14, 30, 500, SwordsmanSkills::auraBody);
        add("aura_rend", Subclass.AURA_KNIGHT, Skill.Kind.ULTIMATE, 20, 70, 800, SwordsmanSkills::auraRend);
    }

    private static void add(String id, Subclass spec, Skill.Kind kind, int level, int mana, int cooldown, Skill.Caster caster) {
        Skills.add(new Skill(id, SystemClass.KNIGHT, kind, level, mana, cooldown, caster).of(spec));
    }

    // ------------------------------------------------------------------ utilidades

    private static double weapon(ServerPlayer player) {
        return player.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private static boolean armed(ServerPlayer player, PlayerSkillState state) {
        if (player.getMainHandItem().getItem() instanceof SwordItem) {
            return true;
        }
        SkillManager.refuse(player, state, "message.heavenhell.need_sword");
        return false;
    }

    private static void windup(ServerPlayer player) {
        SpellUtil.sound(player, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 0.8F);
    }

    /** Golpea a los enemigos dentro de `radius` cuyo ángulo con la mirada supera `minDot` (-1 = todo alrededor). */
    private static void strike(ServerPlayer player, double radius, double minDot, float damage, double knock) {
        Vec3 look = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize();
        for (LivingEntity e : SpellUtil.around(player, player.position().add(0.0D, 1.0D, 0.0D), radius)) {
            Vec3 to = e.position().subtract(player.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
            if (SpellUtil.isAlly(player, e) || to.dot(look) < minDot) {
                continue;
            }
            SpellUtil.hurt(player, e, damage);
            if (knock > 0.0D) {
                e.setDeltaMovement(to.x * knock, 0.3D, to.z * knock);
                e.hurtMarked = true;
            }
        }
    }

    private static void slash(ServerPlayer player, int variant, float roll, float scale, float damage, float range, float speed) {
        Vec3 dir = player.getLookAngle();
        Vec3 origin = player.getEyePosition().add(0.0D, -0.32D, 0.0D).add(dir.scale(1.35D));
        AuraSlashEntity.fire(player.level(), player, origin, dir, variant, roll, scale, damage, range, speed);
    }

    // ------------------------------------------------------------------ base

    private static boolean heavyCut(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.KNIGHT_CUT.play(player);
        windup(player);
        SkillManager.schedule(12, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            player.swing(InteractionHand.MAIN_HAND, true);
            strike(player, 4.0D, 0.3D, (float) (3.0D + 1.3D * weapon(player)), 0.9D);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.6F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
        });
        return true;
    }

    private static boolean charge(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.MANA_DASH.play(player);
        windup(player);
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 1.8D, 0.15D, look.z * 1.8D);
        player.hurtMarked = true;
        float damage = (float) (2.0D + weapon(player));
        Set<Integer> done = new HashSet<>();
        for (int t = 1; t <= 9; t++) {
            SkillManager.schedule(t, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                player.fallDistance = 0.0F;
                player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1D, player.getZ(),
                        2, 0.2D, 0.05D, 0.2D, 0.01D);
                Vec3 front = player.position().add(0.0D, 1.0D, 0.0D).add(player.getLookAngle().scale(1.0D));
                for (LivingEntity e : SpellUtil.around(player, front, 1.7D)) {
                    if (!SpellUtil.isAlly(player, e) && done.add(e.getId())) {
                        SpellUtil.hurt(player, e, damage);
                        e.setDeltaMovement(look.x * 1.1D, 0.45D, look.z * 1.1D);
                        e.hurtMarked = true;
                        SpellUtil.sound(player, SoundEvents.SHIELD_BLOCK, 0.8F, 0.6F);
                    }
                }
            });
        }
        return true;
    }

    private static boolean parry(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        state.parryUntil = player.level().getGameTime() + 16L;
        SwordAnim.RADIANT_COUNTER.play(player);
        SpellUtil.sound(player, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, 1.5F);
        MagicFx.burst(player.serverLevel(), MagicFx.STEEL, player.getEyePosition().add(player.getLookAngle().scale(1.0D)).add(0.0D, -0.4D, 0.0D), 0.15F);
        // Guardia de maná delante: dura lo que dura el desvío.
        ArcaneEntity.spawn(player, ArcaneEntity.Kind.PANEL, player.getEyePosition().add(player.getLookAngle().scale(1.0D))
                .add(0.0D, -0.45D, 0.0D), Vec3.ZERO, null);
        return true;
    }

    /** El golpe llegó durante la guardia: se desvía y se devuelve. */
    static void riposte(ServerPlayer player, LivingEntity attacker) {
        SwordAnim.MANA_SLASH.play(player);
        player.swing(InteractionHand.MAIN_HAND, true);
        SpellUtil.sound(player, SoundEvents.ANVIL_LAND, 0.4F, 1.8F);
        SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.0F);
        MagicFx.burst(player.serverLevel(), MagicFx.STEEL, attacker.position().add(0.0D, 1.2D, 0.0D), 0.4F);
        SpellUtil.hurt(player, attacker, (float) (4.0D + weapon(player)));
        Vec3 away = attacker.position().subtract(player.position()).normalize();
        attacker.setDeltaMovement(away.x * 0.9D, 0.3D, away.z * 0.9D);
        attacker.hurtMarked = true;
        attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
    }

    private static boolean whirlwind(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.KNIGHT_SPIN.play(player);
        windup(player);
        float damage = (float) (1.5D + 0.6D * weapon(player));
        for (int t : new int[]{4, 9, 15}) {
            SkillManager.schedule(t, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                player.swing(InteractionHand.MAIN_HAND, true);
                strike(player, 3.8D, -1.0D, damage, 0.5D);
                MagicFx.wave(player.serverLevel(), MagicFx.STEEL, player.position().add(0.0D, 1.0D, 0.0D), 3.4D);
                SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.9F);
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Caballero mágico

    private static boolean runeEdge(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        state.runeUntil = player.level().getGameTime() + 240L;
        SwordAnim.DARK_EDGE_PLAIN.play(player);
        SwordAnim.glyph(player, SpellSchool.ARCANE, 20);
        SpellUtil.sound(player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.6F);
        SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.0F);
        return true;
    }

    private static boolean runeWave(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        float damage = (float) (4.0D + 0.8D * weapon(player));
        SwordAnim.KNIGHT_CUT.play(player);
        SwordAnim.glyph(player, SpellSchool.ARCANE, 14);
        windup(player);
        SkillManager.schedule(12, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            player.swing(InteractionHand.MAIN_HAND, true);
            slash(player, AuraSlashEntity.ARCANE, -30.0F, 1.2F, damage, 24.0F, 1.4F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.3F);
            SpellUtil.sound(player, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 0.8F);
        });
        return true;
    }

    private static boolean swordCircle(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.MANA_SLAM.play(player);
        SwordAnim.glyph(player, SpellSchool.ARCANE, 30);
        windup(player);
        SkillManager.schedule(14, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            Vec3 center = player.position();
            ArcaneEntity.spawn(player, ArcaneEntity.Kind.BLADE_RING, center, Vec3.ZERO, null);
            SpellUtil.sound(player, SoundEvents.TRIDENT_HIT_GROUND, 1.4F, 0.6F);
            SpellUtil.sound(player, SoundEvents.ANVIL_LAND, 0.6F, 0.7F);
            float damage = (float) (8.0D + weapon(player));
            for (LivingEntity e : SpellUtil.around(player, center.add(0.0D, 1.0D, 0.0D), 5.5D)) {
                if (!SpellUtil.isAlly(player, e)) {
                    SpellUtil.hurt(player, e, damage);
                    e.setDeltaMovement(e.getDeltaMovement().x, 0.8D, e.getDeltaMovement().z);
                    e.hurtMarked = true;
                }
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Caballero de aura

    private static boolean auraCut(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        float damage = (float) (3.0D + 0.9D * weapon(player));
        SwordAnim.KNIGHT_CUT.play(player);
        windup(player);
        SkillManager.schedule(12, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            player.swing(InteractionHand.MAIN_HAND, true);
            slash(player, AuraSlashEntity.AURA, 20.0F, 1.3F, damage, 28.0F, 1.6F);
            SpellUtil.sound(player, SoundEvents.ENDER_DRAGON_FLAP, 1.1F, 0.8F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.7F);
        });
        return true;
    }

    private static boolean auraBody(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_HOLD.play(player);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 0));
        SpellUtil.sound(player, SoundEvents.WARDEN_SONIC_CHARGE, 0.6F, 1.6F);
        ServerLevel level = player.serverLevel();
        MagicFx.ascend(level, MagicFx.STEEL, player.position(), 1.1D);
        for (int t = 0; t <= 240; t += 40) {
            SkillManager.schedule(t + 1, () -> {
                if (SpellUtil.valid(player)) {
                    MagicFx.ascend(level, MagicFx.STEEL, player.position(), 0.7D);
                }
            });
        }
        return true;
    }

    private static boolean auraRend(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 3, false, false, false));
        SwordAnim.KNIGHT_REND.play(player);
        windup(player);
        SpellUtil.sound(player, SoundEvents.WARDEN_SONIC_CHARGE, 0.9F, 0.9F);
        SkillManager.schedule(20, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            player.swing(InteractionHand.MAIN_HAND, true);
            float damage = (float) (10.0D + 1.8D * weapon(player));
            slash(player, AuraSlashEntity.AURA, 90.0F, 3.2F, damage, 30.0F, 1.5F);
            SpellUtil.sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7F, 1.4F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, 0.4F);
        });
        return true;
    }
}
