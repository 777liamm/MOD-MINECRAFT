package com.heavenhell.skill;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.ArcaneEntity.Element;
import com.heavenhell.entity.ArcaneEntity.Kind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Mago: empieza con magia arcana básica y a nivel {@link Subclass#LEVEL} se especializa en un elemento
 * (piromante, criomante, aeromante o hidromante).
 */
final class MageSkills {

    private MageSkills() {
    }

    static void register() {
        SystemClass mage = SystemClass.MAGE;
        Skills.add(new Skill("mana_flow", mage, Skill.Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("arcane_bolt", mage, Skill.Kind.ACTIVE, 1, 8, 14, MageSkills::arcaneBolt));
        Skills.add(new Skill("arcane_step", mage, Skill.Kind.ACTIVE, 3, 18, 100, MageSkills::arcaneStep));
        Skills.add(new Skill("arcane_pulse", mage, Skill.Kind.ACTIVE, 6, 26, 160, MageSkills::arcanePulse));

        add("fire_bolt", Subclass.PYROMANCER, Skill.Kind.ACTIVE, 10, 16, 30, MageSkills::fireBolt);
        add("flame_ring", Subclass.PYROMANCER, Skill.Kind.ACTIVE, 14, 34, 240, MageSkills::flameRing);
        add("meteor", Subclass.PYROMANCER, Skill.Kind.ULTIMATE, 20, 70, 600, MageSkills::meteor);

        add("frost_spike", Subclass.CRYOMANCER, Skill.Kind.ACTIVE, 10, 22, 90, MageSkills::frostSpike);
        add("ice_prison", Subclass.CRYOMANCER, Skill.Kind.ACTIVE, 14, 30, 260, MageSkills::icePrison);
        add("blizzard", Subclass.CRYOMANCER, Skill.Kind.ULTIMATE, 20, 65, 600, MageSkills::blizzard);

        add("wind_burst", Subclass.AEROMANCER, Skill.Kind.ACTIVE, 10, 22, 100, MageSkills::windBurst);
        add("updraft", Subclass.AEROMANCER, Skill.Kind.ACTIVE, 14, 24, 180, MageSkills::updraft);
        add("tornado", Subclass.AEROMANCER, Skill.Kind.ULTIMATE, 20, 65, 600, MageSkills::tornado);

        add("water_wave", Subclass.HYDROMANCER, Skill.Kind.ACTIVE, 10, 34, 200, MageSkills::waterWave);
        add("healing_bubble", Subclass.HYDROMANCER, Skill.Kind.ACTIVE, 14, 30, 360, MageSkills::healingBubble);
        add("whirlpool", Subclass.HYDROMANCER, Skill.Kind.ULTIMATE, 20, 65, 600, MageSkills::whirlpool);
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
        zone(player, Kind.NOVA, from.add(0.0D, 0.1D, 0.0D));
        ArcaneEntity.impact(player, Element.ARCANE, from.add(0.0D, 1.0D, 0.0D));
        SpellUtil.sound(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.9F, 1.4F);
        player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;
        zone(player, Kind.NOVA, to.add(0.0D, 0.1D, 0.0D));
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
            Vec3 from = at.add(-5.0D, 15.0D, -3.0D);
            Vec3 velocity = at.subtract(from).normalize().scale(0.95D);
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
        conjure(player, SwordAnim.CAST_HOLD, Element.ICE, 14, () -> {
        });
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
}
