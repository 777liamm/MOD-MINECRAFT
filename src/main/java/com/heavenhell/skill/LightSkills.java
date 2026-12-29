package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.SpellBoltEntity;
import com.heavenhell.skill.Skill.Kind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Luz: Exorcista (sellos), Mago divino (cadenas y lanzas de luz), Santo (penitencia) y Valquiria (saltos y lanzas). */
final class LightSkills {

    private LightSkills() {
    }

    static void register() {
        // Exorcista
        Skills.add(new Skill("holy_sense", SystemClass.EXORCIST, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("talisman", SystemClass.EXORCIST, Kind.ACTIVE, 1, 15, 40, LightSkills::talisman));
        Skills.add(new Skill("seal_detonation", SystemClass.EXORCIST, Kind.ACTIVE, 5, 30, 200, LightSkills::detonate));
        // Mago divino
        Skills.add(new Skill("channeling", SystemClass.DIVINE_MAGE, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("light_lance", SystemClass.DIVINE_MAGE, Kind.ACTIVE, 1, 20, 50, LightSkills::lightLance));
        Skills.add(new Skill("chains_of_light", SystemClass.DIVINE_MAGE, Kind.ACTIVE, 3, 30, 160, LightSkills::chains));
        Skills.add(new Skill("rain_of_light", SystemClass.DIVINE_MAGE, Kind.ACTIVE, 15, 60, 400, LightSkills::rain));
        // Santo
        Skills.add(new Skill("stigmata", SystemClass.SAINT, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("heal", SystemClass.SAINT, Kind.ACTIVE, 1, 20, 40, LightSkills::heal));
        Skills.add(new Skill("absolution", SystemClass.SAINT, Kind.ACTIVE, 5, 25, 160, LightSkills::absolution));
        Skills.add(new Skill("consecrate", SystemClass.SAINT, Kind.ACTIVE, 8, 35, 300, LightSkills::consecrate));
        Skills.add(new Skill("pact_of_pain", SystemClass.SAINT, Kind.ACTIVE, 12, 10, 240, LightSkills::pact));
        // Valquiria
        Skills.add(new Skill("grace", SystemClass.VALKYRIE, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("wings", SystemClass.VALKYRIE, Kind.ACTIVE, 1, 15, 240, LightSkills::wings));
        Skills.add(new Skill("winged_leap", SystemClass.VALKYRIE, Kind.ACTIVE, 1, 20, 120, LightSkills::wingedLeap));
        Skills.add(new Skill("celestial_axe", SystemClass.VALKYRIE, Kind.ACTIVE, 5, 30, 100, LightSkills::celestialAxe));
        Skills.add(new Skill("descent", SystemClass.VALKYRIE, Kind.ACTIVE, 20, 60, 600, LightSkills::descent));
    }

    // ------------------------------------------------------------------ Exorcista

    /** Sella a un ser: acumula el daño que reciba durante 10 segundos. */
    static void seal(ServerPlayer owner, LivingEntity target, long now) {
        // Volver a sellar no borra lo acumulado: cada talismán suma sobre el sello que ya estaba.
        Marks.Mark old = Marks.get(Marks.SEALS, target.getId(), now);
        Marks.Mark mark = new Marks.Mark();
        mark.owner = owner.getUUID();
        mark.stored = old != null && owner.getUUID().equals(old.owner) ? Math.min(40.0F, old.stored + 2.0F) : 2.0F;
        mark.expire = now + 200L;
        Marks.SEALS.put(target.getId(), mark);
    }

    private static boolean talisman(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_BOLT.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 18);
        SpellBoltEntity.create(player.level(), player, SpellBoltEntity.TALISMAN, player.getEyePosition(),
                3.0F, 1.8D, 24.0D, 6, false);
        return true;
    }

    private static boolean detonate(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        List<Map.Entry<Integer, Marks.Mark>> mine = new ArrayList<>();
        for (Map.Entry<Integer, Marks.Mark> e : Marks.SEALS.entrySet()) {
            Marks.Mark m = e.getValue();
            if (m.expire >= now && player.getUUID().equals(m.owner)) {
                mine.add(e);
            }
        }
        List<Integer> ids = new ArrayList<>();
        List<Float> damages = new ArrayList<>();
        for (Map.Entry<Integer, Marks.Mark> e : mine) {
            if (level.getEntity(e.getKey()) instanceof LivingEntity le && le.isAlive() && le.distanceToSqr(player) <= 900.0D) {
                ids.add(e.getKey());
                damages.add(e.getValue().stored + 4.0F);
            }
        }
        if (ids.isEmpty()) {
            SkillManager.refuse(player, state, "message.heavenhell.no_seals");
            return false;
        }
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 22);
        SpellUtil.sound(player, SoundEvents.BELL_BLOCK, 1.0F, 1.4F);
        SkillManager.schedule(10, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            ServerLevel lv = player.serverLevel();
            Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6D)).add(0.0D, -0.3D, 0.0D);
            for (int i = 0; i < ids.size(); i++) {
                if (lv.getEntity(ids.get(i)) instanceof LivingEntity le && le.isAlive()) {
                    Vec3 c = le.position().add(0.0D, le.getBbHeight() * 0.5D, 0.0D);
                    // Cada sello estalla en una columna de luz que sube desde los pies del marcado.
                    com.heavenhell.entity.SpellFormEntity.flame(lv, com.heavenhell.entity.SpellFormEntity.HOLY, le.position(), 0.9F + le.getBbWidth() * 0.4F, 3.6F, 22);
                    com.heavenhell.entity.SpellFormEntity.circle(lv, com.heavenhell.entity.SpellFormEntity.HOLY, le.position(), 1.7F, 18);
                    com.heavenhell.entity.SpellFormEntity.blast(lv, com.heavenhell.entity.SpellFormEntity.HOLY, c, 1.7F, 14);
                    SpellUtil.hurt(player, le, damages.get(i));
                    SpellUtil.soundAt(lv, c, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.8F);
                    Marks.SEALS.remove(ids.get(i));
                }
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ Mago divino

    private static float channeling(ServerPlayer player, PlayerSkillState state, long now) {
        return now - state.lastSpell >= 60L ? 1.25F : 1.0F;
    }

    private static boolean lightLance(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        long now = player.level().getGameTime();
        float power = channeling(player, state, now);
        state.lastSpell = now;
        SwordAnim.CAST_BOLT.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 20);
        SpellBoltEntity.create(player.level(), player, SpellBoltEntity.LIGHT_LANCE, player.getEyePosition(),
                7.0F * power, 2.4D, 36.0D, 8, true);
        return true;
    }

    private static boolean chains(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity target = SpellUtil.targetInSight(player, 16.0D, 0.9D);
        if (target == null) {
            SkillManager.refuse(player, state, "message.heavenhell.no_target");
            return false;
        }
        long now = player.level().getGameTime();
        float power = channeling(player, state, now);
        state.lastSpell = now;
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 24);
        SpellUtil.sound(player, SoundEvents.CHAIN_PLACE, 1.0F, 0.7F);
        final Vec3 anchor = target.position();
        com.heavenhell.entity.SpellFormEntity.chain(player.serverLevel(), com.heavenhell.entity.SpellFormEntity.HOLY, player, target, 86);
        com.heavenhell.entity.SpellFormEntity.circle(player.serverLevel(), com.heavenhell.entity.SpellFormEntity.HOLY, anchor, 2.4F, 86);
        for (int i = 0; i < 14; i++) {
            final int step = i;
            SkillManager.schedule(8 + i * 5, () -> {
                if (!SpellUtil.valid(player) || !target.isAlive()) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                Vec3 chest = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
                Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.5D));
                Vec3 off = target.position().subtract(anchor).multiply(1.0D, 0.0D, 1.0D);
                if (off.length() > 2.0D) {
                    Vec3 back = off.normalize().scale(-0.4D);
                    target.setDeltaMovement(back.x, target.getDeltaMovement().y, back.z);
                    target.hurtMarked = true;
                    SpellUtil.soundAt(level, chest, SoundEvents.CHAIN_HIT, 0.8F, 1.0F);
                    MagicFx.send(level, MagicFx.HOLY, MagicFx.BURST, chest, 0.3F);
                }
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 2));
                if (step % 2 == 0) {
                    SpellUtil.hurt(player, target, 1.5F * power);
                    MagicFx.send(level, MagicFx.HOLY, MagicFx.BURST, chest, 0.15F);
                }
            });
        }
        return true;
    }

    private static boolean rain(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        long now = player.level().getGameTime();
        float power = channeling(player, state, now);
        state.lastSpell = now;
        Vec3 center = SpellUtil.groundPoint(player, 16.0D);
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 30);
        SpellUtil.sound(player, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.6F);
        for (int i = 0; i < 14; i++) {
            SkillManager.schedule(14 + i * 4, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                double a = level.random.nextDouble() * Math.PI * 2.0D;
                double r = Math.sqrt(level.random.nextDouble()) * 5.0D;
                Vec3 p = new Vec3(center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r);
                com.heavenhell.entity.SpellFormEntity.flame(level, com.heavenhell.entity.SpellFormEntity.HOLY, p, 0.75F, 9.0F, 14);
                com.heavenhell.entity.SpellFormEntity.circle(level, com.heavenhell.entity.SpellFormEntity.HOLY, p, 1.6F, 14);
                MagicFx.send(level, MagicFx.HOLY, MagicFx.BURST, p.add(0.0D, 0.2D, 0.0D), 0.25F);
                SpellUtil.soundAt(level, p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.25F, 2.0F);
                SpellUtil.soundAt(level, p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.8F);
                for (LivingEntity e : SpellUtil.around(player, p.add(0.0D, 1.0D, 0.0D), 1.7D)) {
                    SpellUtil.hurt(player, e, 5.0F * power);
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Santo

    /** Suma Penitencia (tope 40) después de aplicar el decaimiento de 1 por segundo. */
    static void addPenance(PlayerSkillState state, long now, float amount) {
        state.penance = Math.min(40.0F, penance(state, now) + amount);
        state.penanceTime = now;
    }

    static float penance(PlayerSkillState state, long now) {
        return Math.max(0.0F, state.penance - (now - state.penanceTime) / 20.0F);
    }

    private static boolean heal(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity target = SpellUtil.targetInSight(player, 12.0D, 0.9D);
        ServerLevel level = player.serverLevel();
        if (target != null && SpellUtil.isAlly(player, target)) {
            if (!SpellUtil.payHealth(player, state, 1.0F, SpellUtil.GOLD)) {
                return false;
            }
            SwordAnim.CAST_HOLD.play(player);
            SwordAnim.glyph(player, SpellSchool.HOLY, 20);
            SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
            SkillManager.schedule(10, () -> {
                if (!SpellUtil.valid(player) || !target.isAlive()) {
                    return;
                }
                ServerLevel lv = player.serverLevel();
                Vec3 chest = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
                Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.5D)).add(0.0D, -0.3D, 0.0D);
                com.heavenhell.entity.SpellFormEntity.tether(lv, com.heavenhell.entity.SpellFormEntity.HOLY, player, target, 16);
                com.heavenhell.entity.SpellFormEntity.rings(lv, com.heavenhell.entity.SpellFormEntity.HOLY, target.position(), 0.8F, target.getBbHeight(), 30);
                target.heal(8.0F);
                SpellUtil.soundAt(lv, chest, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.6F);
            });
            return true;
        }
        // Sin aliado: te curás a vos solo con maná, y menos.
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 20);
        SpellUtil.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.0F);
        SkillManager.schedule(10, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            player.heal(4.0F);
            MagicFx.send(player.serverLevel(), MagicFx.HOLY, MagicFx.ASCEND, player.position(), new Vec3(0.9D, 0.0D, 0.0D), 0.6F);
        });
        return true;
    }

    private static boolean absolution(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        long now = player.level().getGameTime();
        float pen = penance(state, now);
        if (pen < 4.0F) {
            SkillManager.refuse(player, state, "message.heavenhell.no_penance");
            return false;
        }
        state.penance = 0.0F;
        state.penanceTime = now;
        final float damage = 3.0F + pen * 0.5F;
        final float heal = pen * 0.6F;
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 24);
        SpellUtil.sound(player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.2F);
        SkillManager.schedule(12, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            ServerLevel level = player.serverLevel();
            Vec3 c = player.position().add(0.0D, 0.9D, 0.0D);
            com.heavenhell.entity.SpellFormEntity.circle(level, com.heavenhell.entity.SpellFormEntity.HOLY, player.position(), 5.0F, 24);
            MagicFx.send(level, MagicFx.HOLY, MagicFx.ASCEND, player.position(), new Vec3(1.3D, 0.0D, 0.0D), 1.0F);
            com.heavenhell.entity.SpellFormEntity.blast(level, com.heavenhell.entity.SpellFormEntity.HOLY, c, 3.6F, 18);
            MagicFx.wave(level, MagicFx.HOLY, player.position(), 4.5D);
            SpellUtil.soundAt(level, c, SoundEvents.GENERIC_EXPLODE, 0.3F, 1.8F);
            SpellUtil.soundAt(level, c, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.7F);
            for (LivingEntity e : SpellUtil.around(player, c, 4.5D)) {
                if (!SpellUtil.isAlly(player, e)) {
                    SpellUtil.hurt(player, e, damage);
                }
            }
            player.heal(heal);
        });
        return true;
    }

    private static boolean consecrate(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 center = player.position();
        final UUID owner = player.getUUID();
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 30);
        SpellUtil.sound(player, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.3F);
        com.heavenhell.entity.SpellFormEntity.circle(player.serverLevel(), com.heavenhell.entity.SpellFormEntity.HOLY, center, 4.3F, 175);
        for (int i = 0; i < 8; i++) {
            SkillManager.schedule(12 + i * 20, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                for (int k = 0; k < 4; k++) {
                    double ang = level.random.nextDouble() * Math.PI * 2.0D;
                    double rad = 1.0D + level.random.nextDouble() * 2.6D;
                    com.heavenhell.entity.SpellFormEntity.flame(level, com.heavenhell.entity.SpellFormEntity.HOLY, center.add(Math.cos(ang) * rad, 0.0D, Math.sin(ang) * rad), 0.45F, 1.6F, 16);
                }
                MagicFx.send(level, MagicFx.HOLY, MagicFx.ASCEND, center, new Vec3(3.0D, 0.0D, 0.0D), 0.5F);
                for (LivingEntity e : SpellUtil.around(player, center.add(0.0D, 1.0D, 0.0D), 4.0D)) {
                    if (SpellUtil.isAlly(player, e)) {
                        e.heal(1.5F);
                    } else if (e.getMobType() == MobType.UNDEAD) {
                        SpellUtil.hurt(player, e, 2.5F);
                    }
                }
                if (player.position().distanceToSqr(center) <= 16.0D) {
                    player.heal(1.5F);
                }
            });
        }
        return true;
    }

    private static boolean pact(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!SpellUtil.payHealth(player, state, 1.5F, SpellUtil.GOLD)) {
            return false;
        }
        SwordAnim.CAST_HOLD.play(player);
        SpellUtil.sound(player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 0.8F);
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 6.0F));
        ServerLevel level = player.serverLevel();
        MagicFx.send(level, MagicFx.HOLY, MagicFx.MARK, player.position(), new Vec3(0.0D, 1.8D, 0.0D), 0.7F);
        MagicFx.send(level, MagicFx.HOLY, MagicFx.ASCEND, player.position(), new Vec3(0.8D, 0.0D, 0.0D), 0.5F);
        return true;
    }

    // ------------------------------------------------------------------ Valquiria

    private static boolean wings(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_LEAP.play(player);
        SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 1.0F, 1.2F);
        com.heavenhell.entity.SpellFormEntity.wings(player.serverLevel(), com.heavenhell.entity.SpellFormEntity.HOLY, player, 28);
        for (int i = 0; i < 24; i++) {
            SkillManager.schedule(i, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                Vec3 look = player.getLookAngle();
                Vec3 m = player.getDeltaMovement();
                player.setDeltaMovement(look.x * 0.32D, Math.max(m.y, -0.06D), look.z * 0.32D);
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
                ServerLevel level = player.serverLevel();
                Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
                if (player.tickCount % 6 == 0) {
                    SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 0.4F, 1.4F);
                }
            });
        }
        return true;
    }

    private static boolean wingedLeap(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_LEAP.play(player);
        SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 1.0F, 0.9F);
        com.heavenhell.entity.SpellFormEntity.blast(player.serverLevel(), com.heavenhell.entity.SpellFormEntity.HOLY, player.position().add(0.0D, 0.2D, 0.0D), 1.5F, 12);
        Vec3 flat = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        flat = flat.lengthSqr() < 1.0E-4D ? Vec3.ZERO : flat.normalize();
        player.setDeltaMovement(flat.x * 0.9D, 0.85D, flat.z * 0.9D);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        SkillManager.schedule(9, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            ServerLevel level = player.serverLevel();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
            look = look.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
            SpellUtil.sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 0.8F, 1.6F);
            for (int j = -2; j <= 2; j++) {
                Vec3 dir = look.yRot((float) Math.toRadians(j * 14.0D)).add(0.0D, -0.35D, 0.0D);
                SpellUtil.ray(player, eye, dir, 12.0D, 0.7D, 3.0F, null);
                MagicFx.send(level, MagicFx.HOLY, MagicFx.BEAM, eye, dir.normalize().scale(12.0D), 0.5F);
            }
            MagicFx.send(level, MagicFx.HOLY, MagicFx.BURST, eye, 0.3F);
        });
        return true;
    }

    /** Hacha celestial: un tajo vertical de luz con el hacha de combate; exige un hacha en la mano principal. */
    private static boolean celestialAxe(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        net.minecraft.world.item.Item held = player.getMainHandItem().getItem();
        boolean axe = held instanceof net.minecraft.world.item.AxeItem;
        if (!axe) {
            SkillManager.refuse(player, state, "message.heavenhell.need_axe");
            return false;
        }
        SwordAnim.ABYSS_CLEAVE.play(player);
        SwordAnim.glyph(player, SpellSchool.HOLY, 22);
        SpellUtil.sound(player, SoundEvents.ANVIL_PLACE, 0.5F, 1.7F);
        SkillManager.schedule(9, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            float damage = (float) (5.0D + 0.8D * player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
            player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            KnightSkills.fireSlash(player, com.heavenhell.entity.AuraSlashEntity.LIGHT, 90.0F, 2.0F, damage, 9.0F, 1.3F);
            SpellUtil.sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.6F);
            SpellUtil.sound(player, SoundEvents.TRIDENT_HIT_GROUND, 0.8F, 1.2F);
        });
        return true;
    }

    private static boolean descent(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_LEAP.play(player);
        SpellUtil.sound(player, SoundEvents.PHANTOM_FLAP, 1.0F, 0.7F);
        player.setDeltaMovement(0.0D, 1.1D, 0.0D);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        SkillManager.schedule(14, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            Vec3 look = player.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
            look = look.lengthSqr() < 1.0E-4D ? Vec3.ZERO : look.normalize();
            player.setDeltaMovement(look.x * 0.4D, -2.4D, look.z * 0.4D);
            player.hurtMarked = true;
            SpellUtil.sound(player, SoundEvents.TRIDENT_RIPTIDE_3, 1.0F, 1.2F);
            descentCheck(player, 0);
        });
        return true;
    }

    private static void descentCheck(ServerPlayer player, int attempt) {
        SkillManager.schedule(2, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            ServerLevel level = player.serverLevel();
            player.fallDistance = 0.0F;
            MagicFx.send(level, MagicFx.HOLY, MagicFx.TRAIL, player.position().add(0.0D, 1.2D, 0.0D), new Vec3(0.0D, -1.0D, 0.0D), 1.0F);
            if (player.onGround() || attempt > 20) {
                Vec3 c = player.position().add(0.0D, 0.3D, 0.0D);
                com.heavenhell.entity.SpellFormEntity.circle(level, com.heavenhell.entity.SpellFormEntity.HOLY, player.position(), 5.6F, 24);
                com.heavenhell.entity.SpellFormEntity.flame(level, com.heavenhell.entity.SpellFormEntity.HOLY, player.position(), 2.4F, 6.5F, 22);
                com.heavenhell.entity.SpellFormEntity.blast(level, com.heavenhell.entity.SpellFormEntity.HOLY, c, 3.6F, 18);
                level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 0.5D, c.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                SpellUtil.soundAt(level, c, SoundEvents.GENERIC_EXPLODE, 0.5F, 1.5F);
                SpellUtil.soundAt(level, c, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.6F);
                for (LivingEntity e : SpellUtil.around(player, c, 4.0D)) {
                    SpellUtil.hurt(player, e, 10.0F);
                    Vec3 push = e.position().subtract(player.position()).multiply(1.0D, 0.0D, 1.0D);
                    if (push.lengthSqr() > 1.0E-4D) {
                        e.knockback(0.7D, -push.x, -push.z);
                    }
                }
            } else {
                descentCheck(player, attempt + 1);
            }
        });
    }
}
