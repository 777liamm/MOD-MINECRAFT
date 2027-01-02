package com.heavenhell.skill;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.ArcaneEntity.Element;
import com.heavenhell.entity.ArcaneEntity.Kind;
import com.heavenhell.entity.AuraSlashEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Mago: empieza con magia arcana básica y a nivel {@link Subclass#LEVEL} se especializa en un elemento
 * (piromante, criomante, aeromante, hidromante o electromante). La magia arcana queda atrás.
 */
final class MageSkills {

    private MageSkills() {
    }

    static void register() {
        SystemClass mage = SystemClass.MAGE;
        Skills.add(new Skill("mana_flow", mage, Skill.Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("arcane_bolt", mage, Skill.Kind.ACTIVE, 1, 8, 14, MageSkills::arcaneBolt).untilSpec());
        Skills.add(new Skill("arcane_step", mage, Skill.Kind.ACTIVE, 3, 18, 100, MageSkills::arcaneStep).untilSpec());
        Skills.add(new Skill("arcane_pulse", mage, Skill.Kind.ACTIVE, 6, 26, 160, MageSkills::arcanePulse).untilSpec());

        add("fire_bolt", Subclass.PYROMANCER, Skill.Kind.ACTIVE, 10, 16, 30, MageSkills::fireBolt);
        add("flame_ring", Subclass.PYROMANCER, Skill.Kind.ACTIVE, 14, 34, 240, MageSkills::flameRing);
        add("flame_dash", Subclass.PYROMANCER, Skill.Kind.ACTIVE, 10, 18, 90, MageSkills::flameDash);
        add("meteor", Subclass.PYROMANCER, Skill.Kind.ULTIMATE, 20, 70, 600, MageSkills::meteor);

        add("frost_spike", Subclass.CRYOMANCER, Skill.Kind.ACTIVE, 10, 22, 90, MageSkills::frostSpike);
        add("ice_prison", Subclass.CRYOMANCER, Skill.Kind.ACTIVE, 14, 30, 260, MageSkills::icePrison);
        add("frost_step", Subclass.CRYOMANCER, Skill.Kind.ACTIVE, 10, 18, 100, MageSkills::frostStep);
        add("blizzard", Subclass.CRYOMANCER, Skill.Kind.ULTIMATE, 20, 65, 600, MageSkills::blizzard);

        add("wind_burst", Subclass.AEROMANCER, Skill.Kind.ACTIVE, 10, 22, 100, MageSkills::windBurst);
        add("updraft", Subclass.AEROMANCER, Skill.Kind.ACTIVE, 14, 24, 180, MageSkills::updraft);
        add("wind_blades", Subclass.AEROMANCER, Skill.Kind.ACTIVE, 10, 14, 30, MageSkills::windBlades);
        add("tornado", Subclass.AEROMANCER, Skill.Kind.ULTIMATE, 20, 65, 600, MageSkills::tornado);

        add("water_wave", Subclass.HYDROMANCER, Skill.Kind.ACTIVE, 10, 34, 200, MageSkills::waterWave);
        add("healing_bubble", Subclass.HYDROMANCER, Skill.Kind.ACTIVE, 14, 30, 360, MageSkills::healingBubble);
        add("whirlpool", Subclass.HYDROMANCER, Skill.Kind.ULTIMATE, 20, 65, 600, MageSkills::whirlpool);
        add("water_jet", Subclass.HYDROMANCER, Skill.Kind.ACTIVE, 10, 12, 24, MageSkills::waterJet);
        add("tide_step", Subclass.HYDROMANCER, Skill.Kind.ACTIVE, 10, 18, 100, MageSkills::tideStep);

        add("spark_bolt", Subclass.ELECTROMANCER, Skill.Kind.ACTIVE, 10, 12, 20, MageSkills::sparkBolt);
        add("volt_step", Subclass.ELECTROMANCER, Skill.Kind.ACTIVE, 10, 18, 80, MageSkills::voltStep);
        add("chain_lightning", Subclass.ELECTROMANCER, Skill.Kind.ACTIVE, 12, 28, 140, MageSkills::chainLightning);
        add("thunderstrike", Subclass.ELECTROMANCER, Skill.Kind.ACTIVE, 14, 34, 220, MageSkills::thunderstrike);
        add("thunder_storm", Subclass.ELECTROMANCER, Skill.Kind.ULTIMATE, 20, 70, 700, MageSkills::thunderStorm);
    }

    private static void add(String id, Subclass spec, Skill.Kind kind, int level, int mana, int cooldown, Skill.Caster caster) {
        Skills.add(new Skill(id, SystemClass.MAGE, kind, level, mana, cooldown, caster).of(spec));
    }

    // ------------------------------------------------------------------ utilidades

    private static Vec3 hand(ServerPlayer player) {
        return player.getEyePosition().add(player.getLookAngle().scale(0.8D)).add(0.0D, -0.25D, 0.0D);
    }

    /** El gesto común de todo conjuro: pose, sello de preparación y, al terminar, el hechizo sale. */
    private static void conjure(ServerPlayer player, SwordAnim anim, Element element, int windup, Runnable release) {
        anim.play(player);
        ArcaneEntity.charge(player, element, windup);
        SkillManager.schedule(windup, () -> {
            if (SpellUtil.valid(player)) {
                release.run();
            }
        });
    }

    private static ArcaneEntity zone(ServerPlayer player, Kind kind, Vec3 at) {
        return ArcaneEntity.spawn(player, kind, at, Vec3.ZERO, null);
    }

    // ------------------------------------------------------------------ magia básica

    private static Vec3 flat(ServerPlayer player) {
        float yaw = player.getYRot() * ((float) Math.PI / 180.0F);
        return new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
    }

    private static boolean arcaneBolt(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.6F);
        conjure(player, SwordAnim.CAST_BOLT, Element.ARCANE, 7, () -> {
            SpellUtil.sound(player, SoundEvents.ILLUSIONER_CAST_SPELL, 0.7F, 1.7F);
            ArcaneEntity.spawn(player, Kind.BOLT, hand(player), player.getLookAngle().scale(1.4D), (hit, at) -> {
                ArcaneEntity.impact(player, Element.ARCANE, at);
                SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8F, 1.2F);
                if (hit != null && !SpellUtil.isAlly(player, hit)) {
                    SpellUtil.hurt(player, hit, 6.0F);
                }
            });
        });
        return true;
    }

    private static boolean arcaneStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 to = SpellUtil.blinkDestination(player, 8.0D, 1.5D);
        if (to == null) {
            return false;
        }
        Vec3 from = player.position();
        zone(player, Kind.WARP, from);
        SpellUtil.sound(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9F, 1.4F);
        player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;
        zone(player, Kind.WARP, to);
        SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.6F);
        return true;
    }

    private static boolean arcanePulse(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SpellUtil.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.7F);
        conjure(player, SwordAnim.CAST_GROUND, Element.ARCANE, 13, () -> {
            Vec3 center = player.position();
            zone(player, Kind.NOVA, center.add(0.0D, 0.1D, 0.0D));
            SpellUtil.sound(player, SoundEvents.WARDEN_SONIC_BOOM, 0.3F, 2.0F);
            for (LivingEntity e : SpellUtil.around(player, center.add(0.0D, 1.0D, 0.0D), 4.5D)) {
                if (!SpellUtil.isAlly(player, e)) {
                    SpellUtil.hurt(player, e, 5.0F);
                    ArcaneEntity.impact(player, Element.ARCANE, e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D));
                    Vec3 away = e.position().subtract(center).normalize();
                    e.setDeltaMovement(away.x * 1.3D, 0.4D, away.z * 1.3D);
                    e.hurtMarked = true;
                }
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Piromante

    private static boolean fireBolt(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SpellUtil.sound(player, SoundEvents.FIRECHARGE_USE, 0.6F, 1.5F);
        conjure(player, SwordAnim.CAST_BOLT, Element.FIRE, 7, () -> {
            SpellUtil.sound(player, SoundEvents.BLAZE_SHOOT, 0.9F, 1.2F);
            ArcaneEntity.spawn(player, Kind.FIRE, hand(player), player.getLookAngle().scale(1.25D), (hit, at) -> {
                ServerLevel level = player.serverLevel();
                SpellUtil.soundAt(level, at, SoundEvents.GENERIC_EXPLODE, 0.6F, 1.6F);
                ArcaneEntity.impact(player, Element.FIRE, at);
                for (LivingEntity e : SpellUtil.around(player, at, 2.5D)) {
                    if (!SpellUtil.isAlly(player, e)) {
                        SpellUtil.hurt(player, e, e == hit ? 8.0F : 5.0F);
                        e.setSecondsOnFire(3);
                    }
                }
            });
        });
        return true;
    }

    private static boolean flameRing(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 at = SpellUtil.groundPoint(player, 16.0D);
        conjure(player, SwordAnim.CAST_HOLD, Element.FIRE, 14, () ->
                SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.FIRECHARGE_USE, 1.0F, 0.7F));
        // el círculo se marca en el suelo mientras se prepara; el fuego brota a los 6 ticks
        SkillManager.schedule(8, () -> {
            if (SpellUtil.valid(player)) {
                zone(player, Kind.FLAME_RING, at);
            }
        });
        for (int t = 16; t <= 106; t += 10) {
            SkillManager.schedule(t, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.FIRE_AMBIENT, 1.2F, 0.8F);
                for (LivingEntity e : SpellUtil.around(player, at.add(0.0D, 1.0D, 0.0D), 3.6D)) {
                    if (!SpellUtil.isAlly(player, e)) {
                        SpellUtil.hurt(player, e, 3.0F);
                        e.setSecondsOnFire(3);
                    }
                }
            });
        }
        return true;
    }

    private static boolean meteor(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 at = SpellUtil.groundPoint(player, 32.0D);
        SpellUtil.sound(player, SoundEvents.BEACON_ACTIVATE, 1.0F, 0.6F);
        zone(player, Kind.MARK, at);
        conjure(player, SwordAnim.CAST_HOLD, Element.FIRE, 14, () -> {
            Vec3 from = at.add(-3.6D, 9.0D, -2.16D);        // el portal que dibuja la marca
            Vec3 velocity = at.subtract(from).normalize().scale(0.62D);
            SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.GHAST_SHOOT, 1.5F, 0.5F);
            ArcaneEntity.spawn(player, Kind.METEOR, from, velocity, (hit, where) -> {
                ServerLevel level = player.serverLevel();
                SpellUtil.soundAt(level, where, SoundEvents.GENERIC_EXPLODE, 2.0F, 0.7F);
                zone(player, Kind.BLAST, where);
                for (LivingEntity e : SpellUtil.around(player, where.add(0.0D, 1.0D, 0.0D), 5.0D)) {
                    if (!SpellUtil.isAlly(player, e)) {
                        SpellUtil.hurt(player, e, 20.0F);
                        e.setSecondsOnFire(6);
                        Vec3 away = e.position().subtract(where).normalize();
                        e.setDeltaMovement(away.x * 1.2D, 0.7D, away.z * 1.2D);
                        e.hurtMarked = true;
                    }
                }
                // el cráter sigue ardiendo un momento
                for (int t = 10; t <= 30; t += 10) {
                    SkillManager.schedule(t, () -> {
                        if (!SpellUtil.valid(player)) {
                            return;
                        }
                        for (LivingEntity e : SpellUtil.around(player, where.add(0.0D, 1.0D, 0.0D), 4.0D)) {
                            if (!SpellUtil.isAlly(player, e)) {
                                SpellUtil.hurt(player, e, 2.0F);
                            }
                        }
                    });
                }
            });
        });
        return true;
    }

    // ------------------------------------------------------------------ Criomante

    private static void chill(LivingEntity e, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amplifier));
        e.setTicksFrozen(e.getTicksRequiredToFreeze() + ticks);
    }

    private static boolean frostSpike(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SpellUtil.sound(player, SoundEvents.GLASS_PLACE, 1.0F, 1.7F);
        conjure(player, SwordAnim.CAST_BOLT, Element.ICE, 7, () -> {
            SpellUtil.sound(player, SoundEvents.PLAYER_HURT_FREEZE, 0.6F, 1.4F);
            for (int i = -1; i <= 1; i++) {
                Vec3 dir = player.getLookAngle().yRot(i * 0.14F);
                ArcaneEntity.spawn(player, Kind.ICE, hand(player), dir.scale(1.2D), (hit, at) -> {
                    ArcaneEntity.impact(player, Element.ICE, at);
                    SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.7F, 1.4F);
                    if (hit != null && !SpellUtil.isAlly(player, hit)) {
                        SpellUtil.hurt(player, hit, 5.0F);
                        chill(hit, 60, 2);
                    }
                });
            }
        });
        return true;
    }

    private static boolean icePrison(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 at = SpellUtil.groundPoint(player, 18.0D);
        conjure(player, SwordAnim.CAST_GROUND, Element.ICE, 13, () -> {
            zone(player, Kind.ICE_SPIKES, at);
            ServerLevel level = player.serverLevel();
            SpellUtil.soundAt(level, at, SoundEvents.PLAYER_HURT_FREEZE, 1.2F, 0.7F);
            SpellUtil.soundAt(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2F, 0.6F);
            for (LivingEntity e : SpellUtil.around(player, at.add(0.0D, 1.0D, 0.0D), 3.0D)) {
                if (!SpellUtil.isAlly(player, e)) {
                    SpellUtil.hurt(player, e, 6.0F);
                    chill(e, 80, 6);
                }
            }
        });
        return true;
    }

    private static boolean blizzard(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 ground = SpellUtil.groundPoint(player, 24.0D);
        SpellUtil.soundAt(player.serverLevel(), ground, SoundEvents.ELYTRA_FLYING, 0.8F, 1.7F);
        conjure(player, SwordAnim.CAST_HOLD, Element.ICE, 14, () -> zone(player, Kind.STORM, ground));
        for (int i = 0; i < 36; i++) {
            double angle = i * 2.4D;
            double dist = 6.0D * Math.sqrt((i + 0.5D) / 36.0D);
            SkillManager.schedule(14 + i * 2, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                Vec3 from = ground.add(Math.cos(angle) * dist + 2.5D, 9.0D, Math.sin(angle) * dist + 1.0D);
                ArcaneEntity.spawn(player, Kind.ICE_FALL, from, new Vec3(-0.3D, -1.1D, -0.12D), (hit, at) -> {
                    ArcaneEntity.impact(player, Element.ICE, at.add(0.0D, 0.3D, 0.0D));
                    SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.4F, 1.6F);
                    for (LivingEntity e : SpellUtil.around(player, at.add(0.0D, 0.8D, 0.0D), 2.0D)) {
                        if (!SpellUtil.isAlly(player, e)) {
                            SpellUtil.hurt(player, e, 3.0F);
                            chill(e, 50, 2);
                        }
                    }
                });
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Aeromante

    private static boolean windBurst(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 1.2F, 0.6F);
        conjure(player, SwordAnim.CAST_BOLT, Element.WIND, 7, () -> {
            SpellUtil.sound(player, SoundEvents.ELYTRA_FLYING, 0.25F, 2.0F);
            Vec3 look = player.getLookAngle();
            ArcaneEntity.spawn(player, Kind.WIND, hand(player), look.scale(1.0D), (hit, at) -> {
                if (hit != null && !SpellUtil.isAlly(player, hit)) {
                    ArcaneEntity.impact(player, Element.WIND, at);
                    SpellUtil.hurt(player, hit, 5.0F);
                    hit.setDeltaMovement(look.x * 1.3D, 0.45D, look.z * 1.3D);
                    hit.hurtMarked = true;
                }
            });
            // Mirando al suelo o en el aire, el viento te impulsa en sentido contrario.
            if (!player.onGround() || player.getXRot() > 45.0F) {
                player.setDeltaMovement(player.getDeltaMovement().add(-look.x * 0.9D, Math.max(0.55D, -look.y * 1.1D), -look.z * 0.9D));
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
            }
        });
        return true;
    }

    private static boolean updraft(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        conjure(player, SwordAnim.CAST_LEAP, Element.WIND, 4, () -> {
            Vec3 center = player.position();
            zone(player, Kind.GUST, center);
            SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 1.4F, 0.5F);
            SpellUtil.sound(player, SoundEvents.TRIDENT_RIPTIDE_1, 0.8F, 1.3F);
            player.setDeltaMovement(player.getDeltaMovement().x, 1.25D, player.getDeltaMovement().z);
            player.hurtMarked = true;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false));
            for (LivingEntity e : SpellUtil.around(player, center.add(0.0D, 1.0D, 0.0D), 3.5D)) {
                if (!SpellUtil.isAlly(player, e)) {
                    SpellUtil.hurt(player, e, 4.0F);
                    ArcaneEntity.impact(player, Element.WIND, e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D));
                    e.setDeltaMovement(e.getDeltaMovement().x, 1.0D, e.getDeltaMovement().z);
                    e.hurtMarked = true;
                }
            }
        });
        return true;
    }

    private static boolean tornado(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SpellUtil.sound(player, SoundEvents.ELYTRA_FLYING, 1.0F, 0.6F);
        conjure(player, SwordAnim.CAST_HOLD, Element.WIND, 14, () -> {
            Vec3 dir = flat(player);
            ArcaneEntity vortex = ArcaneEntity.spawn(player, Kind.TORNADO, player.position().add(dir.scale(3.0D)), dir.scale(0.16D), null);
            for (int t = 2; t <= Kind.TORNADO.life; t += 2) {
                boolean damages = t % 10 == 0;
                SkillManager.schedule(t, () -> {
                    if (!SpellUtil.valid(player) || vortex.isRemoved()) {
                        return;
                    }
                    Vec3 eye = vortex.position();
                    for (LivingEntity e : SpellUtil.around(player, eye.add(0.0D, 1.5D, 0.0D), 4.5D)) {
                        if (SpellUtil.isAlly(player, e)) {
                            continue;
                        }
                        Vec3 in = eye.subtract(e.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                        Vec3 spin = new Vec3(-in.z, 0.0D, in.x);
                        e.setDeltaMovement(in.x * 0.22D + spin.x * 0.35D, e.getY() < eye.y + 2.5D ? 0.22D : 0.0D,
                                in.z * 0.22D + spin.z * 0.35D);
                        e.hurtMarked = true;
                        if (damages) {
                            SpellUtil.hurt(player, e, 3.0F);
                        }
                    }
                });
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Hidromante

    private static boolean waterWave(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SpellUtil.sound(player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.0F, 0.7F);
        conjure(player, SwordAnim.CAST_GROUND, Element.WATER, 13, () -> {
            SpellUtil.sound(player, SoundEvents.TRIDENT_RIPTIDE_3, 0.8F, 0.8F);
            Vec3 dir = flat(player);
            player.clearFire();
            ArcaneEntity.spawn(player, Kind.WAVE, player.position().add(dir.scale(1.2D)), dir.scale(0.6D), (hit, at) -> {
                if (hit != null && !SpellUtil.isAlly(player, hit)) {
                    ArcaneEntity.impact(player, Element.WATER, at);
                    hit.clearFire();
                    SpellUtil.hurt(player, hit, 9.0F);
                    hit.setDeltaMovement(dir.x * 1.5D, 0.4D, dir.z * 1.5D);
                    hit.hurtMarked = true;
                }
            });
        });
        return true;
    }

    private static boolean healingBubble(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SpellUtil.sound(player, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 2.0F, 1.0F);
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        conjure(player, SwordAnim.CAST_HOLD, Element.WATER, 12, () -> {
            zone(player, Kind.BUBBLE, player.position());
            SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.3F);
        });
        for (int t = 20; t <= 90; t += 10) {
            SkillManager.schedule(t, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                player.heal(1.0F);
                for (ServerPlayer other : player.serverLevel().players()) {
                    if (other != player && SpellUtil.isAlly(player, other) && other.distanceToSqr(player) < 25.0D) {
                        other.heal(1.0F);
                        other.clearFire();
                    }
                }
            });
        }
        return true;
    }

    private static boolean whirlpool(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 at = SpellUtil.groundPoint(player, 24.0D);
        conjure(player, SwordAnim.CAST_HOLD, Element.WATER, 14, () -> {
            zone(player, Kind.WHIRLPOOL, at);
            SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.TRIDENT_RIPTIDE_3, 1.2F, 0.5F);
            for (int t = 2; t <= Kind.WHIRLPOOL.life; t += 2) {
                boolean damages = t % 10 == 0;
                SkillManager.schedule(t, () -> {
                    if (!SpellUtil.valid(player)) {
                        return;
                    }
                    if (damages) {
                        SpellUtil.soundAt(player.serverLevel(), at, SoundEvents.PLAYER_SWIM, 1.5F, 0.6F);
                    }
                    for (LivingEntity e : SpellUtil.around(player, at.add(0.0D, 1.0D, 0.0D), 5.0D)) {
                        if (SpellUtil.isAlly(player, e)) {
                            continue;
                        }
                        Vec3 in = at.subtract(e.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                        e.setDeltaMovement(in.x * 0.2D - in.z * 0.2D, -0.05D, in.z * 0.2D + in.x * 0.2D);
                        e.hurtMarked = true;
                        if (damages) {
                            SpellUtil.hurt(player, e, 3.0F);
                            e.clearFire();
                        }
                    }
                });
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ pasos y magias cortas de cada elemento

    private static List<LivingEntity> burst(ServerPlayer player, Vec3 center, double radius, float damage) {
        List<LivingEntity> hit = new ArrayList<>();
        for (LivingEntity e : SpellUtil.around(player, center, radius)) {
            if (!SpellUtil.isAlly(player, e)) {
                SpellUtil.hurt(player, e, damage);
                hit.add(e);
            }
        }
        return hit;
    }

    private static Vec3 middle(LivingEntity e) {
        return e.position().add(0.0D, e.getBbHeight() * 0.55D, 0.0D);
    }

    private static boolean flameDash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_LEAP.play(player);
        Vec3 dir = flat(player);
        player.setDeltaMovement(dir.x * 1.6D, 0.25D, dir.z * 1.6D);
        player.hurtMarked = true;
        SpellUtil.sound(player, SoundEvents.BLAZE_SHOOT, 1.0F, 1.0F);
        for (int t = 1; t <= 9; t += 2) {
            SkillManager.schedule(t, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                player.fallDistance = 0.0F;
                MagicFx.erupt(player.serverLevel(), MagicFx.FLAME, player.position(), 0.8D, 2.2D);
                for (LivingEntity e : burst(player, player.position().add(0.0D, 1.0D, 0.0D), 2.2D, 3.0F)) {
                    e.setSecondsOnFire(4);
                }
            });
        }
        return true;
    }

    private static boolean frostStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 to = SpellUtil.blinkDestination(player, 9.0D, 1.5D);
        if (to == null) {
            return false;
        }
        Vec3 from = player.position();
        zone(player, Kind.ICE_SPIKES, from);
        for (LivingEntity e : burst(player, from.add(0.0D, 1.0D, 0.0D), 3.0D, 5.0F)) {
            chill(e, 70, 4);
        }
        player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;
        ArcaneEntity.impact(player, Element.ICE, from.add(0.0D, 1.0D, 0.0D));
        ArcaneEntity.impact(player, Element.ICE, to.add(0.0D, 1.0D, 0.0D));
        SpellUtil.sound(player, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 1.2F);
        SpellUtil.sound(player, SoundEvents.PLAYER_HURT_FREEZE, 0.8F, 1.5F);
        return true;
    }

    private static boolean windBlades(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        conjure(player, SwordAnim.CAST_BOLT, Element.WIND, 6, () -> {
            float[] rolls = {-35.0F, 90.0F, 35.0F};
            for (int i = 0; i < 3; i++) {
                Vec3 dir = player.getLookAngle().yRot((i - 1) * 0.12F);
                AuraSlashEntity.fire(player.level(), player, hand(player), dir, AuraSlashEntity.WIND, rolls[i], 0.55F, 4.0F,
                        40.0F, 2.2F);
            }
            SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 1.2F, 1.4F);
        });
        return true;
    }

    /** Un chorro que avanza a saltos: cada tick moja el tramo siguiente. */
    private static boolean waterJet(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        conjure(player, SwordAnim.CAST_BOLT, Element.WATER, 5, () -> {
            Vec3 from = hand(player);
            Vec3 dir = player.getLookAngle();
            ServerLevel level = player.serverLevel();
            Set<Integer> done = new HashSet<>();
            boolean[] stopped = {false};
            SpellUtil.sound(player, SoundEvents.TRIDENT_RIPTIDE_1, 0.6F, 1.6F);
            for (int i = 0; i < 14; i++) {
                int n = i;
                SkillManager.schedule(1 + i / 2, () -> {
                    if (!SpellUtil.valid(player) || stopped[0]) {
                        return;
                    }
                    Vec3 at = from.add(dir.scale(1.0D + n * 1.6D));
                    if (!level.getBlockState(net.minecraft.core.BlockPos.containing(at))
                            .getCollisionShape(level, net.minecraft.core.BlockPos.containing(at)).isEmpty()) {
                        stopped[0] = true;
                        ArcaneEntity.impact(player, Element.WATER, at);
                        return;
                    }
                    ArcaneEntity.impact(player, Element.WATER, at);
                    for (LivingEntity e : SpellUtil.around(player, at, 1.6D)) {
                        if (!SpellUtil.isAlly(player, e) && done.add(e.getId())) {
                            SpellUtil.hurt(player, e, 5.0F);
                            e.clearFire();
                            e.setDeltaMovement(dir.x * 0.9D, 0.3D, dir.z * 0.9D);
                            e.hurtMarked = true;
                        }
                    }
                });
            }
        });
        return true;
    }

    private static boolean tideStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_LEAP.play(player);
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * 1.7D, look.y * 0.8D + 0.3D, look.z * 1.7D);
        player.hurtMarked = true;
        player.clearFire();
        player.heal(2.0F);
        SpellUtil.sound(player, SoundEvents.TRIDENT_RIPTIDE_2, 0.9F, 1.3F);
        for (int t = 1; t <= 9; t += 2) {
            SkillManager.schedule(t, () -> {
                if (SpellUtil.valid(player)) {
                    player.fallDistance = 0.0F;
                    ArcaneEntity.impact(player, Element.WATER, player.position().add(0.0D, 0.6D, 0.0D));
                    burst(player, player.position().add(0.0D, 1.0D, 0.0D), 2.0D, 3.0F);
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Electromante

    private static void arc(ServerLevel level, Vec3 from, Vec3 to) {
        MagicFx.send(level, MagicFx.STORM, MagicFx.ARC, from, to.subtract(from), 1.0F);
    }

    /** Una lanza de rayo: se la ve salir y viajar, y deja el aire chisporroteando detrás. */
    private static boolean sparkBolt(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        conjure(player, SwordAnim.CAST_BOLT, Element.LIGHTNING, 5, () -> {
            ServerLevel level = player.serverLevel();
            ArcaneEntity bolt = ArcaneEntity.spawn(player, Kind.BOLT, hand(player), player.getLookAngle().scale(1.3D),
                    (hit, at) -> {
                        ArcaneEntity.impact(player, Element.LIGHTNING, at);
                        MagicFx.burst(level, MagicFx.STORM, at, 0.5F);
                        if (hit != null && !SpellUtil.isAlly(player, hit)) {
                            SpellUtil.hurt(player, hit, 7.0F);
                            arc(level, at, at.add(0.0D, -1.2D, 0.0D));
                        }
                        SpellUtil.soundAt(level, at, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.8F, 1.8F);
                    });
            Vec3[] last = {bolt.position()};
            for (int t = 2; t <= 24; t += 2) {
                SkillManager.schedule(t, () -> {
                    if (bolt.isAlive()) {
                        arc(level, last[0], bolt.position());
                        last[0] = bolt.position();
                    }
                });
            }
            SpellUtil.sound(player, SoundEvents.TRIDENT_THUNDER, 0.35F, 2.0F);
        });
        return true;
    }

    /** Una carrera a velocidad de relámpago: se ve el recorrido, y quien queda en el camino recibe la descarga. */
    private static boolean voltStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 to = SpellUtil.blinkDestination(player, 12.0D, 1.5D);
        if (to == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position();
        Vec3 step = to.subtract(from).scale(1.0D / 6.0D);
        Set<Integer> done = new HashSet<>();
        Auras.body(player, Auras.LIGHTNING, 30);
        for (int i = 1; i <= 6; i++) {
            int n = i;
            SkillManager.schedule(i, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                Vec3 before = from.add(step.scale(n - 1));
                Vec3 now = from.add(step.scale(n));
                if (!level.noCollision(player, player.getBoundingBox().move(now.subtract(player.position())))) {
                    return;
                }
                player.connection.teleport(now.x, now.y, now.z, player.getYRot(), player.getXRot());
                player.fallDistance = 0.0F;
                arc(level, before.add(0.0D, 1.1D, 0.0D), now.add(0.0D, 1.1D, 0.0D));
                arc(level, before.add(0.0D, 0.2D, 0.0D), now.add(0.0D, 0.6D, 0.0D));
                for (LivingEntity e : SpellUtil.around(player, now.add(0.0D, 1.0D, 0.0D), 2.2D)) {
                    if (!SpellUtil.isAlly(player, e) && done.add(e.getId())) {
                        SpellUtil.hurt(player, e, 6.0F);
                        arc(level, now.add(0.0D, 1.0D, 0.0D), middle(e));
                    }
                }
                if (n == 6) {
                    MagicFx.shock(level, MagicFx.STORM, now, 3.5D);
                }
            });
        }
        SpellUtil.sound(player, SoundEvents.TRIDENT_THUNDER, 0.6F, 1.8F);
        return true;
    }

    private static boolean chainLightning(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity first = SpellUtil.targetInSight(player, 24.0D, 0.95D);
        if (first == null || SpellUtil.isAlly(player, first)) {
            return false;
        }
        conjure(player, SwordAnim.CAST_BOLT, Element.LIGHTNING, 8, () -> {
            ServerLevel level = player.serverLevel();
            Set<Integer> done = new HashSet<>();
            Vec3 from = hand(player);
            LivingEntity next = first;
            for (int i = 0; i < 6 && next != null; i++) {
                LivingEntity target = next;
                Vec3 start = from;
                float damage = 9.0F - i;
                done.add(target.getId());
                // cada salto se ve por separado y la cadena entera queda encendida un momento
                SkillManager.schedule(1 + i * 5, () -> {
                    if (SpellUtil.valid(player) && target.isAlive()) {
                        arc(level, start, middle(target));
                        SpellUtil.hurt(player, target, damage);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
                        MagicFx.burst(level, MagicFx.STORM, middle(target), 0.4F);
                        SpellUtil.soundAt(level, target.position(), SoundEvents.TRIDENT_THUNDER, 0.3F, 2.0F);
                    }
                });
                SkillManager.schedule(11 + i * 5, () -> {
                    if (SpellUtil.valid(player) && target.isAlive()) {
                        arc(level, start, middle(target));
                    }
                });
                from = middle(target);
                next = null;
                for (LivingEntity e : SpellUtil.around(player, from, 7.0D)) {
                    if (!SpellUtil.isAlly(player, e) && !done.contains(e.getId())
                            && (next == null || e.distanceToSqr(target) < next.distanceToSqr(target))) {
                        next = e;
                    }
                }
            }
        });
        return true;
    }

    private static void strikeAt(ServerPlayer player, Vec3 at, float damage) {
        ServerLevel level = player.serverLevel();
        arc(level, at.add(1.5D, 16.0D, -1.0D), at);
        MagicFx.erupt(level, MagicFx.STORM, at, 1.0D, 4.0D);
        MagicFx.shock(level, MagicFx.STORM, at, 3.0D);
        for (LivingEntity e : burst(player, at.add(0.0D, 1.0D, 0.0D), 3.0D, damage)) {
            e.setDeltaMovement(e.getDeltaMovement().x, 0.5D, e.getDeltaMovement().z);
            e.hurtMarked = true;
        }
        for (int t = 5; t <= 30; t += 5) {
            SkillManager.schedule(t, () -> {
                double a = player.getRandom().nextDouble() * Math.PI * 2.0D;
                Vec3 edge = at.add(Math.cos(a) * 2.6D, 0.15D, Math.sin(a) * 2.6D);
                arc(level, at.add(0.0D, 0.15D, 0.0D), edge);
            });
        }
        SpellUtil.soundAt(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8F, 1.4F);
        SpellUtil.soundAt(level, at, SoundEvents.GENERIC_EXPLODE, 0.5F, 1.6F);
    }

    private static boolean thunderstrike(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 at = SpellUtil.groundPoint(player, 32.0D);
        MagicFx.sigil(player.serverLevel(), MagicFx.STORM, at, 3.0D, 14);
        conjure(player, SwordAnim.CAST_HOLD, Element.LIGHTNING, 14, () -> strikeAt(player, at, 14.0F));
        return true;
    }

    private static boolean thunderStorm(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 at = SpellUtil.groundPoint(player, 32.0D);
        MagicFx.sigil(player.serverLevel(), MagicFx.STORM, at, 8.0D, 90);
        conjure(player, SwordAnim.CAST_HOLD, Element.LIGHTNING, 16, () -> {
            for (int i = 0; i < 18; i++) {
                SkillManager.schedule(1 + i * 5, () -> {
                    if (!SpellUtil.valid(player)) {
                        return;
                    }
                    List<LivingEntity> inside = new ArrayList<>(SpellUtil.around(player, at.add(0.0D, 1.0D, 0.0D), 8.0D));
                    inside.removeIf(e -> SpellUtil.isAlly(player, e));
                    Vec3 spot;
                    if (!inside.isEmpty()) {
                        spot = inside.get(player.getRandom().nextInt(inside.size())).position();
                    } else {
                        double a = player.getRandom().nextDouble() * Math.PI * 2.0D;
                        double d = player.getRandom().nextDouble() * 7.0D;
                        spot = at.add(Math.cos(a) * d, 0.0D, Math.sin(a) * d);
                    }
                    strikeAt(player, spot, 6.0F);
                });
            }
        });
        return true;
    }
}
