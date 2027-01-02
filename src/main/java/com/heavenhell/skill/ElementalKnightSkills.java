package com.heavenhell.skill;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.ArcaneEntity.Element;
import com.heavenhell.entity.AuraSlashEntity;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Caballeros con afinidad mágica: la espada es la misma, el elemento cambia cómo se pelea. El de viento vive en el
 * aire y corta de lejos, el de rayo aparece donde quiere y revienta, el de fuego no se mueve tanto: pega más que nadie.
 */
final class ElementalKnightSkills {

    private ElementalKnightSkills() {
    }

    static void register() {
        add("gale_slash", Subclass.GALE_KNIGHT, Skill.Kind.ACTIVE, 10, 18, 70, ElementalKnightSkills::galeSlash);
        add("wind_dash", Subclass.GALE_KNIGHT, Skill.Kind.ACTIVE, 10, 14, 60, ElementalKnightSkills::windDash);
        add("sky_leap", Subclass.GALE_KNIGHT, Skill.Kind.ACTIVE, 12, 24, 160, ElementalKnightSkills::skyLeap);
        add("blade_cyclone", Subclass.GALE_KNIGHT, Skill.Kind.ACTIVE, 14, 34, 260, ElementalKnightSkills::bladeCyclone);
        add("thousand_cuts", Subclass.GALE_KNIGHT, Skill.Kind.ULTIMATE, 20, 70, 800, ElementalKnightSkills::thousandCuts);

        add("thunder_dash", Subclass.STORM_KNIGHT, Skill.Kind.ACTIVE, 10, 18, 70, ElementalKnightSkills::thunderDash);
        add("volt_slash", Subclass.STORM_KNIGHT, Skill.Kind.ACTIVE, 10, 18, 60, ElementalKnightSkills::voltSlash);
        add("flash_chain", Subclass.STORM_KNIGHT, Skill.Kind.ACTIVE, 12, 30, 200, ElementalKnightSkills::flashChain);
        add("thunder_drop", Subclass.STORM_KNIGHT, Skill.Kind.ACTIVE, 14, 34, 220, ElementalKnightSkills::thunderDrop);
        add("storm_god", Subclass.STORM_KNIGHT, Skill.Kind.ULTIMATE, 20, 70, 900, ElementalKnightSkills::stormGod);

        add("frost_cleave", Subclass.FROST_KNIGHT, Skill.Kind.ACTIVE, 10, 22, 80, ElementalKnightSkills::frostCleave);
        add("ice_skate", Subclass.FROST_KNIGHT, Skill.Kind.ACTIVE, 10, 16, 120, ElementalKnightSkills::iceSkate);
        add("glacial_guard", Subclass.FROST_KNIGHT, Skill.Kind.ACTIVE, 12, 30, 360, ElementalKnightSkills::glacialGuard);
        add("winter_field", Subclass.FROST_KNIGHT, Skill.Kind.ULTIMATE, 20, 70, 800, ElementalKnightSkills::winterField);

        add("flame_cut", Subclass.FLAME_KNIGHT, Skill.Kind.ACTIVE, 10, 24, 90, ElementalKnightSkills::flameCut);
        add("blaze_combo", Subclass.FLAME_KNIGHT, Skill.Kind.ACTIVE, 10, 22, 110, ElementalKnightSkills::blazeCombo);
        add("flame_burst", Subclass.FLAME_KNIGHT, Skill.Kind.ACTIVE, 12, 30, 200, ElementalKnightSkills::flameBurst);
        add("burning_blade", Subclass.FLAME_KNIGHT, Skill.Kind.ACTIVE, 14, 30, 500, ElementalKnightSkills::burningBlade);
        add("inferno_cut", Subclass.FLAME_KNIGHT, Skill.Kind.ULTIMATE, 20, 75, 800, ElementalKnightSkills::infernoCut);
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

    private static void later(ServerPlayer player, int ticks, Runnable task) {
        SkillManager.schedule(ticks, () -> {
            if (SpellUtil.valid(player)) {
                task.run();
            }
        });
    }

    private static void swing(ServerPlayer player) {
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    private static void slash(ServerPlayer player, int variant, Vec3 dir, float roll, float scale, float damage,
                              float range, float speed) {
        Vec3 origin = player.getEyePosition().add(0.0D, -0.32D, 0.0D).add(dir.scale(1.35D));
        AuraSlashEntity.fire(player.level(), player, origin, dir, variant, roll, scale, damage, range, speed);
    }

    private static Vec3 flat(ServerPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        return new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
    }

    private static Vec3 middle(LivingEntity e) {
        return e.position().add(0.0D, e.getBbHeight() * 0.55D, 0.0D);
    }

    private static void push(LivingEntity e, double x, double y, double z) {
        e.setDeltaMovement(x, y, z);
        e.hurtMarked = true;
    }

    /** Golpea todo lo que esté a `radius` de `center`; devuelve a quiénes. */
    private static List<LivingEntity> blast(ServerPlayer player, Vec3 center, double radius, float damage) {
        List<LivingEntity> hit = new ArrayList<>();
        for (LivingEntity e : SpellUtil.around(player, center, radius)) {
            if (!SpellUtil.isAlly(player, e)) {
                SpellUtil.hurt(player, e, damage);
                hit.add(e);
            }
        }
        return hit;
    }

    private static void arc(ServerLevel level, Vec3 from, Vec3 to) {
        MagicFx.send(level, MagicFx.STORM, MagicFx.ARC, from, to.subtract(from), 1.0F);
    }

    private static void cleave(ServerLevel level, int school, LivingEntity e, Vec3 dir, float power) {
        MagicFx.send(level, school, MagicFx.CLEAVE, middle(e), dir, power);
    }

    // ------------------------------------------------------------------ viento

    private static boolean galeSlash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.SLASH_FLURRY.play(player);
        float damage = (float) (2.0D + 0.5D * weapon(player));
        float[] rolls = {-28.0F, 32.0F, 4.0F};
        for (int i = 0; i < 3; i++) {
            float roll = rolls[i];
            later(player, 4 + i * 5, () -> {
                swing(player);
                slash(player, AuraSlashEntity.WIND, player.getLookAngle(), roll, 0.9F, damage, 48.0F, 2.5F);
                SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 0.9F, 1.6F);
                SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.5F);
            });
        }
        return true;
    }

    private static boolean windDash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.MANA_DASH.play(player);
        Vec3 look = player.getLookAngle();
        push(player, look.x * 1.7D, look.y * 1.1D + 0.12D, look.z * 1.7D);
        float damage = (float) (2.0D + 0.8D * weapon(player));
        Set<Integer> done = new HashSet<>();
        ServerLevel level = player.serverLevel();
        SpellUtil.sound(player, SoundEvents.TRIDENT_RIPTIDE_1, 0.8F, 1.6F);
        for (int t = 1; t <= 10; t++) {
            boolean puff = t % 2 == 1;
            later(player, t, () -> {
                player.fallDistance = 0.0F;
                Vec3 at = player.position().add(0.0D, 1.0D, 0.0D);
                if (puff) {
                    MagicFx.send(level, MagicFx.WIND, MagicFx.SWEEP, at, new Vec3(2.0D, 0.0D, 0.0D), 1.0F);
                }
                for (LivingEntity e : SpellUtil.around(player, at.add(player.getLookAngle()), 2.2D)) {
                    if (!SpellUtil.isAlly(player, e) && done.add(e.getId())) {
                        SpellUtil.hurt(player, e, damage);
                        cleave(level, MagicFx.WIND, e, look, 0.5F);
                        push(e, look.x * 0.4D, 0.5D, look.z * 0.4D);
                        SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.4F);
                    }
                }
            });
        }
        return true;
    }

    private static boolean skyLeap(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.CAST_LEAP.play(player);
        ServerLevel level = player.serverLevel();
        Vec3 ahead = flat(player);
        MagicFx.wave(level, MagicFx.WIND, player.position(), 3.0D);
        blast(player, player.position().add(0.0D, 1.0D, 0.0D), 3.0D, 4.0F).forEach(e -> push(e, 0.0D, 0.9D, 0.0D));
        push(player, ahead.x * 0.25D, 1.3D, ahead.z * 0.25D);
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 1.5F, 0.6F);
        float damage = (float) (3.0D + 0.7D * weapon(player));
        later(player, 14, () -> {
            SwordAnim.KNIGHT_CUT.play(player);
            swing(player);
            Vec3 look = player.getLookAngle();
            slash(player, AuraSlashEntity.WIND, look, 45.0F, 1.6F, damage, 40.0F, 2.2F);
            slash(player, AuraSlashEntity.WIND, look, -45.0F, 1.6F, damage, 40.0F, 2.2F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 1.3F);
        });
        return true;
    }

    private static boolean bladeCyclone(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.KNIGHT_SPIN.play(player);
        ServerLevel level = player.serverLevel();
        float damage = (float) (1.0D + 0.35D * weapon(player));
        SpellUtil.sound(player, SoundEvents.ELYTRA_FLYING, 0.5F, 1.6F);
        for (int t = 1; t <= 40; t++) {
            int step = t;
            later(player, t, () -> {
                Vec3 center = player.position();
                if (step % 5 == 1) {
                    MagicFx.send(level, MagicFx.WIND, MagicFx.SWEEP, center.add(0.0D, 0.6D + (step % 3) * 0.5D, 0.0D),
                            new Vec3(4.0D, 0.0D, 0.0D), 1.0F);
                    swing(player);
                    SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.2F);
                }
                for (LivingEntity e : SpellUtil.around(player, center.add(0.0D, 1.0D, 0.0D), 6.0D)) {
                    if (SpellUtil.isAlly(player, e)) {
                        continue;
                    }
                    Vec3 in = center.subtract(e.position()).multiply(1.0D, 0.0D, 1.0D);
                    Vec3 pull = in.length() > 2.0D ? in.normalize().scale(0.28D) : Vec3.ZERO;
                    push(e, pull.x, e.getDeltaMovement().y, pull.z);
                    if (step % 8 == 0 && e.distanceToSqr(player) < 16.0D) {
                        SpellUtil.hurt(player, e, damage * 2.0F);
                        cleave(level, MagicFx.WIND, e, in, 0.3F);
                    }
                }
            });
        }
        later(player, 42, () -> {
            MagicFx.wave(level, MagicFx.WIND, player.position().add(0.0D, 0.5D, 0.0D), 6.0D);
            for (LivingEntity e : blast(player, player.position().add(0.0D, 1.0D, 0.0D), 4.5D, damage * 3.0F)) {
                Vec3 away = e.position().subtract(player.position()).normalize();
                push(e, away.x * 1.4D, 0.6D, away.z * 1.4D);
            }
        });
        return true;
    }

    private static boolean thousandCuts(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.SLASH_FLURRY.play(player);
        float damage = (float) (2.0D + 0.45D * weapon(player));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50, 1, false, false));
        for (int i = 0; i < 12; i++) {
            int n = i;
            later(player, 3 + i * 3, () -> {
                if (n % 4 == 0) {
                    SwordAnim.SLASH_FLURRY.play(player);
                }
                swing(player);
                Vec3 dir = player.getLookAngle().yRot((player.getRandom().nextFloat() - 0.5F) * 0.7F);
                float roll = player.getRandom().nextFloat() * 180.0F - 90.0F;
                slash(player, AuraSlashEntity.WIND, dir, roll, 1.0F, damage, 46.0F, 2.6F);
                SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.4F + player.getRandom().nextFloat() * 0.4F);
            });
        }
        later(player, 46, () -> {
            SwordAnim.KNIGHT_REND.play(player);
        });
        later(player, 62, () -> {
            swing(player);
            slash(player, AuraSlashEntity.WIND, player.getLookAngle(), 90.0F, 3.2F, damage * 5.0F, 52.0F, 2.2F);
            SpellUtil.sound(player, SoundEvents.TRIDENT_THUNDER, 0.9F, 1.6F);
        });
        return true;
    }

    // ------------------------------------------------------------------ rayo

    private static boolean thunderDash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        Vec3 to = SpellUtil.blinkDestination(player, 12.0D, 1.5D);
        if (to == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position();
        SwordAnim.MANA_DASH.play(player);
        float damage = (float) (3.0D + 0.9D * weapon(player));
        Vec3 line = to.subtract(from);
        Set<Integer> done = new HashSet<>();
        for (int i = 0; i <= 12; i++) {
            for (LivingEntity e : SpellUtil.around(player, from.add(line.scale(i / 12.0D)).add(0.0D, 1.0D, 0.0D), 1.8D)) {
                if (!SpellUtil.isAlly(player, e) && done.add(e.getId())) {
                    SpellUtil.hurt(player, e, damage);
                    cleave(level, MagicFx.STORM, e, line, 0.55F);
                }
            }
        }
        arc(level, from.add(0.0D, 1.0D, 0.0D), to.add(0.0D, 1.0D, 0.0D));
        arc(level, from.add(0.0D, 0.3D, 0.0D), to.add(0.0D, 1.6D, 0.0D));
        player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;
        MagicFx.shock(level, MagicFx.STORM, to, 3.0D);
        SpellUtil.sound(player, SoundEvents.TRIDENT_THUNDER, 0.6F, 1.9F);
        return true;
    }

    private static boolean voltSlash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.KNIGHT_CUT.play(player);
        float damage = (float) (3.0D + 0.8D * weapon(player));
        later(player, 7, () -> {
            swing(player);
            slash(player, AuraSlashEntity.STORM, player.getLookAngle(), -20.0F, 1.2F, damage, 46.0F, 3.0F);
            SpellUtil.sound(player, SoundEvents.TRIDENT_THUNDER, 0.5F, 2.0F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.7F);
        });
        return true;
    }

    private static boolean flashChain(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        List<LivingEntity> targets = new ArrayList<>(SpellUtil.around(player, player.position(), 14.0D));
        targets.removeIf(e -> SpellUtil.isAlly(player, e) || !player.hasLineOfSight(e));
        if (targets.isEmpty()) {
            return false;
        }
        targets.sort(Comparator.comparingDouble(player::distanceToSqr));
        float damage = (float) (3.0D + 0.6D * weapon(player));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 2, false, false));
        for (int i = 0; i < 6; i++) {
            LivingEntity target = targets.get(i % targets.size());
            double angle = i * 2.4D;
            later(player, 2 + i * 5, () -> {
                if (!target.isAlive()) {
                    return;
                }
                Vec3 from = player.position().add(0.0D, 1.0D, 0.0D);
                Vec3 beside = target.position().add(Math.cos(angle) * 1.8D, 0.0D, Math.sin(angle) * 1.8D);
                if (!level.noCollision(player, player.getBoundingBox().move(beside.subtract(player.position())))) {
                    beside = target.position();
                }
                float yaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - beside.x), target.getZ() - beside.z));
                player.connection.teleport(beside.x, beside.y, beside.z, yaw, 10.0F);
                player.fallDistance = 0.0F;
                SwordAnim.FLASH_STRIKE.play(player);
                swing(player);
                arc(level, from, beside.add(0.0D, 1.0D, 0.0D));
                SpellUtil.hurt(player, target, damage);
                cleave(level, MagicFx.STORM, target, target.position().subtract(beside), 0.5F);
                SpellUtil.sound(player, SoundEvents.TRIDENT_THUNDER, 0.35F, 2.0F);
                SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.5F);
            });
        }
        return true;
    }

    private static boolean thunderDrop(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_LEAP.play(player);
        Vec3 ahead = flat(player);
        push(player, ahead.x * 0.8D, 1.1D, ahead.z * 0.8D);
        SpellUtil.sound(player, SoundEvents.ENDER_DRAGON_FLAP, 1.0F, 1.4F);
        later(player, 10, () -> {
            SwordAnim.MANA_SLAM.play(player);
            push(player, ahead.x * 0.5D, -2.4D, ahead.z * 0.5D);
        });
        float damage = (float) (6.0D + 1.3D * weapon(player));
        boolean[] landed = {false};
        for (int t = 13; t <= 34; t++) {
            int step = t;
            later(player, t, () -> {
                player.fallDistance = 0.0F;
                if (landed[0] || !player.onGround() && step < 34) {
                    return;
                }
                landed[0] = true;
                Vec3 at = player.position();
                arc(level, at.add(0.0D, 14.0D, 0.0D), at);
                MagicFx.shock(level, MagicFx.STORM, at, 6.0D);
                MagicFx.erupt(level, MagicFx.STORM, at, 1.4D, 5.0D);
                for (LivingEntity e : blast(player, at.add(0.0D, 1.0D, 0.0D), 5.5D, damage)) {
                    arc(level, at.add(0.0D, 0.4D, 0.0D), middle(e));
                    push(e, 0.0D, 0.8D, 0.0D);
                }
                SpellUtil.sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2F, 1.2F);
                SpellUtil.sound(player, SoundEvents.GENERIC_EXPLODE, 0.9F, 1.3F);
            });
        }
        return true;
    }

    private static boolean stormGod(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        ArcaneEntity.charge(player, Element.LIGHTNING, 14);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 3, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1, false, false));
        SpellUtil.sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.0F, 0.7F);
        Auras.body(player, Auras.LIGHTNING, 200);
        Auras.weapon(player, Auras.LIGHTNING, 200);
        float damage = (float) (3.0D + 0.5D * weapon(player));
        for (int t = 14; t <= 200; t += 8) {
            later(player, t, () -> {
                Vec3 body = player.position().add(0.0D, 1.0D, 0.0D);
                double a = player.getRandom().nextDouble() * Math.PI * 2.0D;
                arc(level, body, body.add(Math.cos(a) * 1.6D, player.getRandom().nextDouble() - 0.6D, Math.sin(a) * 1.6D));
                int count = 0;
                for (LivingEntity e : blast(player, body, 7.0D, damage)) {
                    if (count++ < 4) {
                        arc(level, body, middle(e));
                        SpellUtil.sound(player, SoundEvents.TRIDENT_THUNDER, 0.25F, 2.0F);
                    }
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ escarcha

    private static void chill(LivingEntity e, int ticks, int level) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level));
        e.setTicksFrozen(Math.max(e.getTicksFrozen(), ticks * 3));
    }

    /** Tajo que hace brotar púas de hielo en línea delante de la espada. */
    private static boolean frostCleave(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.KNIGHT_REND.play(player);
        float damage = (float) (4.0D + 0.9D * weapon(player) * Mastery.sword(data.getSystemClass()));
        ServerLevel level = player.serverLevel();
        Vec3 dir = flat(player);
        Vec3 start = player.position();
        Set<Integer> done = new HashSet<>();
        for (int i = 1; i <= 7; i++) {
            int n = i;
            later(player, 9 + i * 2, () -> {
                Vec3 at = start.add(dir.scale(n * 1.3D));
                MagicFx.erupt(level, MagicFx.FROST, at, 0.6D, 1.4D + n * 0.18D);
                SpellUtil.soundAt(level, at, SoundEvents.GLASS_BREAK, 0.6F, 0.7F + n * 0.08F);
                for (LivingEntity e : SpellUtil.around(player, at.add(0.0D, 1.0D, 0.0D), 1.7D)) {
                    if (!SpellUtil.isAlly(player, e) && done.add(e.getId())) {
                        SpellUtil.hurt(player, e, damage);
                        chill(e, 60, 2);
                        push(e, 0.0D, 0.45D, 0.0D);
                    }
                }
            });
        }
        return true;
    }

    /** Patina sobre su propio hielo: unos segundos de velocidad para rodear y ponerse a la espalda. */
    private static boolean iceSkate(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 4, false, false));
        ServerLevel level = player.serverLevel();
        SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.7F);
        for (int t = 1; t <= 80; t += 4) {
            later(player, t, () -> {
                Vec3 at = player.position();
                MagicFx.send(level, MagicFx.FROST, MagicFx.WAVE, at, new Vec3(1.2D, 0.0D, 0.0D), 0.3F);
                for (LivingEntity e : SpellUtil.around(player, at.add(0.0D, 1.0D, 0.0D), 1.8D)) {
                    if (!SpellUtil.isAlly(player, e)) {
                        chill(e, 40, 1);
                    }
                }
            });
        }
        return true;
    }

    /** Guardia de hielo: aguanta más, y quien se le acerque queda escarchado. */
    private static boolean glacialGuard(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_HOLD.play(player);
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1, false, false));
        Auras.body(player, Auras.ICE, 160);
        SpellUtil.sound(player, SoundEvents.GLASS_PLACE, 1.0F, 0.5F);
        for (int t = 1; t <= 160; t += 20) {
            later(player, t, () -> {
                MagicFx.send(level, MagicFx.FROST, MagicFx.SWEEP, player.position(), new Vec3(3.0D, 0.0D, 0.0D), 0.5F);
                for (LivingEntity e : SpellUtil.around(player, player.position().add(0.0D, 1.0D, 0.0D), 3.2D)) {
                    if (!SpellUtil.isAlly(player, e)) {
                        chill(e, 30, 2);
                    }
                }
            });
        }
        return true;
    }

    /** El invierno alrededor: el suelo se hiela, los enemigos casi no se mueven y las púas los castigan. */
    private static boolean winterField(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_GROUND.play(player);
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position();
        MagicFx.sigil(level, MagicFx.FROST, at, 8.0D, 100);
        ArcaneEntity.charge(player, Element.ICE, 20);
        float damage = (float) (3.0D + 0.4D * weapon(player));
        for (int t = 20; t <= 160; t += 10) {
            later(player, t, () -> {
                MagicFx.wave(level, MagicFx.FROST, at, 8.0D);
                double a = player.getRandom().nextDouble() * Math.PI * 2.0D;
                double d = 1.5D + player.getRandom().nextDouble() * 6.0D;
                MagicFx.erupt(level, MagicFx.FROST, at.add(Math.cos(a) * d, 0.0D, Math.sin(a) * d), 0.8D, 2.6D);
                for (LivingEntity e : blast(player, at.add(0.0D, 1.0D, 0.0D), 8.0D, damage)) {
                    chill(e, 30, 3);
                }
                SpellUtil.soundAt(level, at, SoundEvents.GLASS_BREAK, 0.7F, 0.6F);
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ fuego

    private static boolean flameCut(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.KNIGHT_CUT.play(player);
        SpellUtil.sound(player, SoundEvents.FIRECHARGE_USE, 0.7F, 0.8F);
        float damage = (float) (5.0D + 1.2D * weapon(player));
        later(player, 12, () -> {
            swing(player);
            slash(player, AuraSlashEntity.FLAME, player.getLookAngle(), 18.0F, 1.6F, damage, 32.0F, 1.5F);
            SpellUtil.sound(player, SoundEvents.BLAZE_SHOOT, 1.0F, 0.7F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.6F);
        });
        return true;
    }

    private static boolean blazeCombo(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        SwordAnim.SLASH_FLURRY.play(player);
        float damage = (float) (3.0D + 0.8D * weapon(player));
        int[] at = {4, 10, 18};
        for (int i = 0; i < 3; i++) {
            int n = i;
            later(player, at[i], () -> {
                swing(player);
                Vec3 ahead = flat(player);
                push(player, ahead.x * 0.45D, player.getDeltaMovement().y, ahead.z * 0.45D);
                Vec3 center = player.position().add(ahead.scale(2.2D));
                float hurt = n == 2 ? damage * 2.0F : damage;
                for (LivingEntity e : blast(player, center.add(0.0D, 1.0D, 0.0D), n == 2 ? 3.4D : 2.6D, hurt)) {
                    cleave(level, MagicFx.FLAME, e, ahead, n == 2 ? 1.0F : 0.5F);
                    e.setSecondsOnFire(4);
                    push(e, ahead.x * (n == 2 ? 1.2D : 0.25D), n == 2 ? 0.6D : 0.15D, ahead.z * (n == 2 ? 1.2D : 0.25D));
                }
                MagicFx.erupt(level, MagicFx.FLAME, center, n == 2 ? 1.3D : 0.7D, n == 2 ? 3.5D : 1.8D);
                SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
                SpellUtil.sound(player, SoundEvents.BLAZE_SHOOT, 0.7F, 0.9F + 0.2F * n);
            });
        }
        return true;
    }

    private static boolean flameBurst(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        SwordAnim.MANA_SLAM.play(player);
        ArcaneEntity.charge(player, Element.FIRE, 11);
        float damage = (float) (6.0D + 1.1D * weapon(player));
        later(player, 11, () -> {
            swing(player);
            Vec3 center = player.position();
            MagicFx.shock(level, MagicFx.FLAME, center, 6.5D);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4.0D;
                MagicFx.erupt(level, MagicFx.FLAME, center.add(Math.cos(a) * 3.6D, 0.0D, Math.sin(a) * 3.6D), 0.7D, 3.0D);
            }
            for (LivingEntity e : blast(player, center.add(0.0D, 1.0D, 0.0D), 6.0D, damage)) {
                Vec3 away = e.position().subtract(center).normalize();
                push(e, away.x * 0.9D, 0.75D, away.z * 0.9D);
                e.setSecondsOnFire(5);
            }
            SpellUtil.sound(player, SoundEvents.GENERIC_EXPLODE, 1.2F, 0.8F);
        });
        return true;
    }

    private static boolean burningBlade(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        state.runeUntil = player.level().getGameTime() + 240L;
        Auras.weapon(player, Auras.FIRE, 240);
        SwordAnim.DARK_EDGE_PLAIN.play(player);
        ArcaneEntity.charge(player, Element.FIRE, 12);
        MagicFx.ascend(player.serverLevel(), MagicFx.FLAME, player.position(), 1.0D);
        SpellUtil.sound(player, SoundEvents.FIRECHARGE_USE, 1.0F, 0.6F);
        return true;
    }

    private static boolean infernoCut(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 26, 3, false, false, false));
        SwordAnim.KNIGHT_REND.play(player);
        ArcaneEntity.charge(player, Element.FIRE, 20);
        SpellUtil.sound(player, SoundEvents.WARDEN_SONIC_CHARGE, 0.8F, 0.7F);
        float damage = (float) (14.0D + 2.2D * weapon(player));
        later(player, 20, () -> {
            swing(player);
            slash(player, AuraSlashEntity.FLAME, player.getLookAngle(), 90.0F, 3.6F, damage, 46.0F, 1.6F);
            Vec3 from = player.position();
            Vec3 ahead = flat(player);
            for (int i = 1; i <= 8; i++) {
                Vec3 spot = from.add(ahead.scale(i * 3.0D));
                later(player, i * 2, () -> {
                    MagicFx.erupt(level, MagicFx.FLAME, spot, 1.2D, 4.0D);
                    for (LivingEntity e : blast(player, spot.add(0.0D, 1.0D, 0.0D), 2.0D, damage * 0.25F)) {
                        e.setSecondsOnFire(6);
                    }
                });
            }
            SpellUtil.sound(player, SoundEvents.GENERIC_EXPLODE, 1.5F, 0.5F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.2F, 0.4F);
        });
        return true;
    }
}
