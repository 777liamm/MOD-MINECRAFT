package com.heavenhell.skill;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.ArcaneEntity.Element;
import com.heavenhell.entity.ArcaneEntity.Kind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Las habilidades que abren estilos de juego: en cada clase, algo para controlar el terreno, para flanquear, para
 * cuidar o para pegar distinto, siempre desde lo que esa clase ya es.
 */
final class NewSkills {

    private NewSkills() {
    }

    static void register() {
        // oscuridad
        add("shadow_armory", SystemClass.SHADOW_MONARCH, 10, 35, 600, NewSkills::shadowArmory);
        add("shadow_mantle", SystemClass.SHADOW_MONARCH, 14, 30, 500, NewSkills::shadowMantle);
        add("blood_chains", SystemClass.VAMPIRE, 8, 24, 200, NewSkills::bloodChains);
        add("crimson_mist", SystemClass.VAMPIRE, 14, 30, 400, NewSkills::crimsonMist);
        add("soul_tether", SystemClass.SOUL_DEVOURER, 10, 30, 360, NewSkills::soulTether);
        add("phantom_walk", SystemClass.SOUL_DEVOURER, 14, 24, 300, NewSkills::phantomWalk);
        add("abyss_grip", SystemClass.DARK_KNIGHT, 8, 20, 160, NewSkills::abyssGrip);
        add("abyss_guard", SystemClass.DARK_KNIGHT, 14, 30, 400, NewSkills::abyssGuard);
        add("void_well", SystemClass.DARK_MAGE, 12, 35, 360, NewSkills::voidWell);
        add("shadow_sink", SystemClass.DARK_MAGE, 8, 20, 160, NewSkills::shadowSink);
        // luz
        add("ward_circle", SystemClass.EXORCIST, 8, 30, 360, NewSkills::wardCircle);
        add("binding_rope", SystemClass.EXORCIST, 5, 22, 220, NewSkills::bindingRope);
        add("purge_bell", SystemClass.EXORCIST, 14, 32, 400, NewSkills::purgeBell);
        add("oath_shield", SystemClass.DIVINE_KNIGHT, 10, 30, 500, NewSkills::oathShield);
        add("dawn_verdict", SystemClass.DIVINE_KNIGHT, 14, 32, 260, NewSkills::dawnVerdict);
        add("blinding_flash", SystemClass.DIVINE_MAGE, 8, 24, 260, NewSkills::blindingFlash);
        add("light_walls", SystemClass.DIVINE_MAGE, 14, 35, 400, NewSkills::lightWalls);
        add("sanctuary", SystemClass.SAINT, 12, 45, 700, NewSkills::sanctuary);
        add("purify", SystemClass.SAINT, 8, 25, 300, NewSkills::purify);
        add("dawn_javelin", SystemClass.VALKYRIE, 8, 24, 140, NewSkills::dawnJavelin);
        add("war_hymn", SystemClass.VALKYRIE, 14, 35, 700, NewSkills::warHymn);
        // despertados
        add("chain_sickle", SystemClass.WEAPON_MASTER, 8, 20, 160, NewSkills::chainSickle);
        add("weapon_field", SystemClass.WEAPON_MASTER, 14, 38, 500, NewSkills::weaponField);
        add("barrier_cage", SystemClass.BARRIER_MASTER, 12, 32, 360, NewSkills::barrierCage);
        spec("shield_bash", SystemClass.KNIGHT, Subclass.NONE, 5, 18, 140, NewSkills::shieldBash);
        spec("flank_step", SystemClass.KNIGHT, Subclass.NONE, 8, 16, 140, NewSkills::flankStep);
        spec("vacuum_draw", SystemClass.KNIGHT, Subclass.GALE_KNIGHT, 14, 28, 260, NewSkills::vacuumDraw);
        spec("ember_trail", SystemClass.KNIGHT, Subclass.FLAME_KNIGHT, 10, 22, 220, NewSkills::emberTrail);
        spec("fire_wall", SystemClass.MAGE, Subclass.PYROMANCER, 12, 30, 300, NewSkills::fireWall);
        spec("ice_floor", SystemClass.MAGE, Subclass.CRYOMANCER, 12, 28, 300, NewSkills::iceFloor);
        spec("vacuum_sphere", SystemClass.MAGE, Subclass.AEROMANCER, 12, 30, 300, NewSkills::vacuumSphere);
        spec("air_step", SystemClass.MAGE, Subclass.AEROMANCER, 10, 14, 80, NewSkills::airStep);
        spec("pressure_lance", SystemClass.MAGE, Subclass.HYDROMANCER, 12, 28, 140, NewSkills::pressureLance);
        spec("flood", SystemClass.MAGE, Subclass.HYDROMANCER, 14, 35, 400, NewSkills::flood);
        spec("puddle_dive", SystemClass.MAGE, Subclass.HYDROMANCER, 10, 20, 180, NewSkills::puddleDive);
        spec("static_net", SystemClass.MAGE, Subclass.ELECTROMANCER, 12, 28, 300, NewSkills::staticNet);
    }

    private static void add(String id, SystemClass cls, int level, int mana, int cooldown, Skill.Caster caster) {
        Skills.add(new Skill(id, cls, Skill.Kind.ACTIVE, level, mana, cooldown, caster));
    }

    private static void spec(String id, SystemClass cls, Subclass sub, int level, int mana, int cooldown, Skill.Caster caster) {
        Skills.add(new Skill(id, cls, Skill.Kind.ACTIVE, level, mana, cooldown, caster).of(sub));
    }

    // ------------------------------------------------------------------ piezas comunes

    private static Vec3 middle(LivingEntity e) {
        return e.position().add(0.0D, e.getBbHeight() * 0.55D, 0.0D);
    }

    private static Vec3 flat(ServerPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        return new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
    }

    private static LivingEntity target(ServerPlayer player, double range) {
        LivingEntity t = SpellUtil.targetInSight(player, range, 0.94D);
        return t == null || SpellUtil.isAlly(player, t) ? null : t;
    }

    private static List<LivingEntity> enemies(ServerPlayer player, Vec3 at, double radius) {
        List<LivingEntity> list = new ArrayList<>(SpellUtil.around(player, at.add(0.0D, 1.0D, 0.0D), radius));
        list.removeIf(e -> SpellUtil.isAlly(player, e));
        return list;
    }

    private static List<ServerPlayer> allies(ServerPlayer player, double radius) {
        List<ServerPlayer> list = new ArrayList<>();
        list.add(player);
        for (ServerPlayer other : player.serverLevel().players()) {
            if (SpellUtil.isAlly(player, other) && other.distanceToSqr(player) <= radius * radius) {
                list.add(other);
            }
        }
        return list;
    }

    private static void effect(LivingEntity e, MobEffect effect, int ticks, int level) {
        e.addEffect(new MobEffectInstance(effect, ticks, level, false, false));
    }

    /** Clavado al suelo: no camina ni salta. */
    private static void root(LivingEntity e, int ticks) {
        effect(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, 6);
        effect(e, MobEffects.JUMP, ticks, 128);
        if (e instanceof Mob mob) {
            mob.getNavigation().stop();
        }
    }

    private static void move(LivingEntity e, Vec3 velocity) {
        e.setDeltaMovement(velocity);
        e.hurtMarked = true;
    }

    /** Arrastra hacia un punto, sin pasarse. */
    private static void pull(LivingEntity e, Vec3 to, double strength) {
        Vec3 d = to.subtract(e.position());
        if (d.length() > 0.8D) {
            Vec3 v = d.normalize().scale(Math.min(strength, d.length() * 0.35D));
            move(e, new Vec3(v.x, Math.max(-0.2D, v.y * 0.5D) + 0.12D, v.z));
        }
    }

    private static void later(ServerPlayer player, int ticks, Runnable task) {
        SkillManager.schedule(ticks, () -> {
            if (SpellUtil.valid(player)) {
                task.run();
            }
        });
    }

    /** Repite algo cada {@code step} ticks hasta {@code until}. */
    private static void every(ServerPlayer player, int from, int step, int until, IntConsumer task) {
        for (int t = from; t <= until; t += step) {
            int tick = t;
            later(player, t, () -> task.accept(tick));
        }
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        SpellUtil.soundAt(level, at, sound, volume, pitch);
    }

    private static void link(ServerLevel level, int school, Vec3 from, Vec3 to) {
        MagicFx.send(level, school, MagicFx.BEAM, from, to.subtract(from), 0.8F);
    }

    private static void bar(ServerLevel level, int school, Vec3 from, Vec3 to) {
        MagicFx.send(level, school, MagicFx.BAR, from, to.subtract(from), 0.8F);
    }

    /** Gesto de conjuro: pose, sello en la mano y recién entonces sale. */
    private static void conjure(ServerPlayer player, SwordAnim anim, Element element, int windup, Runnable release) {
        anim.play(player);
        ArcaneEntity.charge(player, element, windup);
        later(player, windup, release);
    }

    /** Detrás de un blanco, mirándolo. Devuelve false si no hay lugar. */
    private static boolean behind(ServerPlayer player, LivingEntity t) {
        double yaw = Math.toRadians(t.getYRot());
        Vec3 back = t.position().add(Math.sin(yaw) * 1.6D, 0.0D, -Math.cos(yaw) * 1.6D);
        if (!player.serverLevel().noCollision(player, player.getBoundingBox().move(back.subtract(player.position())))) {
            return false;
        }
        float face = (float) Math.toDegrees(Math.atan2(-(t.getX() - back.x), t.getZ() - back.z));
        player.connection.teleport(back.x, back.y, back.z, face, 10.0F);
        player.fallDistance = 0.0F;
        return true;
    }

    /** Una cadena que sale de la mano y trae al enemigo. */
    private static boolean hook(ServerPlayer player, int school, SwordAnim anim, float damage, Consumer<LivingEntity> after) {
        LivingEntity t = target(player, 20.0D);
        if (t == null) {
            return false;
        }
        anim.play(player);
        ServerLevel level = player.serverLevel();
        sound(level, player.position(), SoundEvents.CHAIN_PLACE, 1.2F, 0.6F);
        every(player, 5, 3, 20, tick -> {
            if (!t.isAlive()) {
                return;
            }
            Vec3 hand = player.position().add(0.0D, 1.1D, 0.0D);
            link(level, school, hand, middle(t));
            if (tick == 5) {
                SpellUtil.hurt(player, t, damage);
                MagicFx.burst(level, school, middle(t), 0.4F);
                after.accept(t);
            }
            pull(t, player.position().add(flat(player).scale(1.8D)), 1.4D);
        });
        return true;
    }

    // ------------------------------------------------------------------ monarca de las sombras

    private static boolean hasShadows(ServerPlayer player, PlayerSkillState state) {
        if (ShadowArmy.weight(player) > 0) {
            return true;
        }
        SkillManager.refuse(player, state, "message.heavenhell.no_shadows");
        return false;
    }

    /** Forja un arma con las sombras que lo siguen: cuantas más tiene, más pesa el golpe. */
    private static boolean shadowArmory(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!hasShadows(player, state)) {
            return false;
        }
        int weight = Math.min(10, ShadowArmy.weight(player));
        SwordAnim.DARK_EDGE_PLAIN.play(player);
        ServerLevel level = player.serverLevel();
        MagicFx.send(level, MagicFx.UMBRA, MagicFx.GATHER, player.position().add(0.0D, 1.0D, 0.0D), 0.9F);
        Auras.weapon(player, Auras.UMBRA, 300);
        effect(player, MobEffects.DAMAGE_BOOST, 300, Math.min(3, weight / 3));
        effect(player, MobEffects.DIG_SPEED, 300, 1);
        sound(level, player.position(), SoundEvents.SOUL_ESCAPE, 1.0F, 0.5F);
        return true;
    }

    /** Las sombras se le pegan al cuerpo como armadura. */
    private static boolean shadowMantle(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!hasShadows(player, state)) {
            return false;
        }
        int weight = Math.min(10, ShadowArmy.weight(player));
        SwordAnim.CAST_HOLD.play(player);
        ServerLevel level = player.serverLevel();
        Auras.body(player, Auras.UMBRA, 240);
        effect(player, MobEffects.ABSORPTION, 240, Math.min(4, weight / 2));
        effect(player, MobEffects.DAMAGE_RESISTANCE, 240, weight >= 6 ? 1 : 0);
        MagicFx.ascend(level, MagicFx.UMBRA, player.position(), 1.2D);
        sound(level, player.position(), SoundEvents.ARMOR_EQUIP_NETHERITE, 1.2F, 0.6F);
        return true;
    }

    // ------------------------------------------------------------------ vampiro

    private static boolean bloodChains(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        return hook(player, MagicFx.BLOOD, SwordAnim.CAST_BOLT, 5.0F, t -> {
            effect(t, MobEffects.MOVEMENT_SLOWDOWN, 60, 2);
            player.heal(3.0F);
        });
    }

    /** Se deshace en niebla de sangre: invisible, veloz y sin venenos ni lentitud encima. */
    private static boolean crimsonMist(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(MobEffects.GLOWING);
        effect(player, MobEffects.INVISIBILITY, 70, 0);
        effect(player, MobEffects.MOVEMENT_SPEED, 70, 3);
        effect(player, MobEffects.DAMAGE_RESISTANCE, 70, 3);
        sound(level, player.position(), SoundEvents.WARDEN_HEARTBEAT, 1.5F, 1.4F);
        every(player, 1, 4, 70, tick -> {
            MagicFx.send(level, MagicFx.BLOOD, MagicFx.BURST, player.position().add(0.0D, 0.8D, 0.0D), 0.25F);
            for (LivingEntity e : enemies(player, player.position(), 2.0D)) {
                if (e instanceof Mob mob) {
                    mob.setTarget(null);
                }
                effect(e, MobEffects.WEAKNESS, 40, 0);
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ devorador de almas

    /** Ata las almas de varios enemigos: lo que le pasa a uno, les pasa en parte a los demás. */
    private static boolean soulTether(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity first = target(player, 20.0D);
        if (first == null) {
            return false;
        }
        List<LivingEntity> bound = new ArrayList<>(enemies(player, first.position(), 6.0D));
        bound.sort(Comparator.comparingDouble(first::distanceToSqr));
        if (bound.size() > 4) {
            bound = bound.subList(0, 4);
        }
        List<LivingEntity> group = bound;
        SwordAnim.CAST_HOLD.play(player);
        ServerLevel level = player.serverLevel();
        sound(level, first.position(), SoundEvents.SOUL_ESCAPE, 1.2F, 0.6F);
        Map<LivingEntity, Float> health = new HashMap<>();
        group.forEach(e -> health.put(e, e.getHealth()));
        every(player, 4, 4, 160, tick -> {
            float[] lost = {0.0F};
            List<LivingEntity> hurtNow = new ArrayList<>();
            for (LivingEntity e : group) {
                float before = health.getOrDefault(e, 0.0F);
                if (e.getHealth() < before) {
                    lost[0] += before - e.getHealth();
                    hurtNow.add(e);
                }
            }
            for (LivingEntity e : group) {
                if (e.isAlive() && lost[0] > 0.0F && !hurtNow.contains(e)) {
                    SpellUtil.hurt(player, e, lost[0] * 0.4F);
                    MagicFx.burst(level, MagicFx.SOUL, middle(e), 0.25F);
                }
                health.put(e, e.getHealth());
            }
            if (tick % 8 == 0) {
                LivingEntity last = null;
                for (LivingEntity e : group) {
                    if (e.isAlive()) {
                        if (last != null) {
                            link(level, MagicFx.SOUL, middle(last), middle(e));
                        } else {
                            MagicFx.send(level, MagicFx.SOUL, MagicFx.MARK, e.position(), new Vec3(0.0D, e.getBbHeight(), 0.0D), 0.6F);
                        }
                        last = e;
                    }
                }
            }
        });
        return true;
    }

    /** Camina como un espíritu: nadie lo ve ni lo puede dañar de verdad por unos instantes. */
    private static boolean phantomWalk(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        effect(player, MobEffects.INVISIBILITY, 60, 0);
        effect(player, MobEffects.DAMAGE_RESISTANCE, 60, 4);
        effect(player, MobEffects.MOVEMENT_SPEED, 60, 2);
        sound(level, player.position(), SoundEvents.SOUL_ESCAPE, 1.5F, 1.4F);
        Vec3[] last = {player.position()};
        every(player, 2, 5, 60, tick -> {
            Vec3 now = player.position();
            MagicFx.send(level, MagicFx.SOUL, MagicFx.TRAIL, now.add(0.0D, 1.0D, 0.0D), now.subtract(last[0]), 0.6F);
            last[0] = now;
        });
        return true;
    }

    // ------------------------------------------------------------------ caballero y mago oscuros

    private static boolean abyssGrip(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        return hook(player, MagicFx.ABYSS, SwordAnim.KNIGHT_CUT, 6.0F, t -> effect(t, MobEffects.MOVEMENT_SLOWDOWN, 50, 3));
    }

    /** En guardia: el que lo golpea se lleva el abismo encima. */
    private static boolean abyssGuard(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        effect(player, MobEffects.DAMAGE_RESISTANCE, 120, 2);
        Auras.body(player, Auras.UMBRA, 120);
        MagicFx.ascend(level, MagicFx.ABYSS, player.position(), 1.1D);
        sound(level, player.position(), SoundEvents.ARMOR_EQUIP_NETHERITE, 1.2F, 0.5F);
        int[] seen = {player.getLastHurtByMobTimestamp()};
        every(player, 2, 2, 120, tick -> {
            LivingEntity by = player.getLastHurtByMob();
            if (player.getLastHurtByMobTimestamp() != seen[0] && by != null && by.isAlive()) {
                seen[0] = player.getLastHurtByMobTimestamp();
                SpellUtil.hurt(player, by, 6.0F);
                effect(by, MobEffects.WITHER, 60, 0);
                link(level, MagicFx.ABYSS, player.position().add(0.0D, 1.1D, 0.0D), middle(by));
                MagicFx.burst(level, MagicFx.ABYSS, middle(by), 0.5F);
            }
        });
        return true;
    }

    /** Un pozo que traga: junta a los enemigos en el centro y los muele. */
    private static boolean voidWell(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 at = SpellUtil.groundPoint(player, 24.0D);
        ServerLevel level = player.serverLevel();
        MagicFx.sigil(level, MagicFx.ABYSS, at, 5.0D, 110);
        conjure(player, SwordAnim.CAST_HOLD, Element.ABYSS, 14, () -> {
            sound(level, at, SoundEvents.PORTAL_TRIGGER, 0.5F, 1.8F);
            every(player, 1, 3, 90, tick -> {
                for (LivingEntity e : enemies(player, at, 7.0D)) {
                    pull(e, at, 0.55D);
                    if (tick % 12 == 1 && e.distanceToSqr(at) < 9.0D) {
                        SpellUtil.hurt(player, e, 3.0F);
                    }
                }
                if (tick % 9 == 1) {
                    MagicFx.send(level, MagicFx.ABYSS, MagicFx.GATHER, at.add(0.0D, 0.8D, 0.0D), 1.0F);
                    MagicFx.send(level, MagicFx.ABYSS, MagicFx.PILLAR, at, new Vec3(0.8D, 2.4D, 0.0D), 0.6F);
                }
            });
        });
        return true;
    }

    /** Se hunde en su sombra y sale a la espalda del enemigo. */
    private static boolean shadowSink(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity t = target(player, 18.0D);
        if (t == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        MagicFx.erupt(level, MagicFx.UMBRA, player.position(), 0.8D, 1.6D);
        sound(level, player.position(), SoundEvents.ENDERMAN_TELEPORT, 0.6F, 0.5F);
        effect(player, MobEffects.INVISIBILITY, 14, 0);
        later(player, 10, () -> {
            if (t.isAlive() && behind(player, t)) {
                MagicFx.erupt(level, MagicFx.UMBRA, player.position(), 0.8D, 2.2D);
                effect(player, MobEffects.DAMAGE_BOOST, 40, 1);
                sound(level, player.position(), SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.7F);
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ exorcista

    /** Un círculo de sellos: adentro los enemigos se arrastran y se queman. */
    private static boolean wardCircle(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 at = SpellUtil.groundPoint(player, 16.0D);
        SwordAnim.CAST_GROUND.play(player);
        MagicFx.sigil(level, MagicFx.HOLY, at, 5.0D, 180);
        sound(level, at, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.8F);
        every(player, 10, 10, 170, tick -> {
            MagicFx.wave(level, MagicFx.HOLY, at, 5.0D);
            for (LivingEntity e : enemies(player, at, 5.0D)) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 2);
                SpellUtil.hurt(player, e, e.isInvertedHealAndHarm() ? 4.0F : 2.0F);
            }
        });
        return true;
    }

    /** Soga bendita: ata a un solo enemigo donde está. */
    private static boolean bindingRope(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity t = target(player, 20.0D);
        if (t == null) {
            return false;
        }
        SwordAnim.CAST_BOLT.play(player);
        ServerLevel level = player.serverLevel();
        later(player, 6, () -> {
            root(t, 80);
            effect(t, MobEffects.GLOWING, 80, 0);
            SpellUtil.hurt(player, t, 3.0F);
            link(level, MagicFx.HOLY, player.position().add(0.0D, 1.1D, 0.0D), middle(t));
            sound(level, t.position(), SoundEvents.CHAIN_PLACE, 1.3F, 1.3F);
            every(player, 1, 8, 78, tick -> {
                if (t.isAlive()) {
                    MagicFx.send(level, MagicFx.HOLY, MagicFx.MARK, t.position(), new Vec3(0.0D, t.getBbHeight(), 0.0D), 0.7F);
                }
            });
        });
        return true;
    }

    /** Campana de expulsión: tres tañidos que aturden y arrancan las bendiciones del enemigo. */
    private static boolean purgeBell(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        every(player, 6, 12, 30, tick -> {
            Vec3 at = player.position();
            sound(level, at, SoundEvents.BELL_BLOCK, 2.0F, 0.6F);
            MagicFx.shock(level, MagicFx.HOLY, at, 7.0D);
            for (LivingEntity e : enemies(player, at, 7.0D)) {
                e.removeEffect(MobEffects.DAMAGE_BOOST);
                e.removeEffect(MobEffects.MOVEMENT_SPEED);
                e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                e.removeEffect(MobEffects.INVISIBILITY);
                effect(e, MobEffects.WEAKNESS, 80, 0);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 3);
                SpellUtil.hurt(player, e, 2.5F);
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ caballero y mago divinos

    /** Juramento: él y los suyos aguantan más, y los enemigos cercanos lo eligen a él. */
    private static boolean oathShield(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        for (ServerPlayer ally : allies(player, 10.0D)) {
            effect(ally, MobEffects.DAMAGE_RESISTANCE, 200, ally == player ? 1 : 0);
            effect(ally, MobEffects.ABSORPTION, 200, 1);
            Auras.body(ally, Auras.HOLY, 200);
            MagicFx.ascend(level, MagicFx.HOLY, ally.position(), 1.0D);
        }
        for (LivingEntity e : enemies(player, player.position(), 12.0D)) {
            if (e instanceof Mob mob) {
                mob.setTarget(player);
            }
        }
        sound(level, player.position(), SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.3F);
        return true;
    }

    /** Marca al enemigo y le baja el juicio encima un momento después: se puede esquivar, pero pega fuerte. */
    private static boolean dawnVerdict(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity t = target(player, 20.0D);
        if (t == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        SwordAnim.KNIGHT_REND.play(player);
        Vec3 at = t.position();
        MagicFx.sigil(level, MagicFx.HOLY, at, 2.5D, 24);
        later(player, 24, () -> {
            MagicFx.erupt(level, MagicFx.HOLY, at, 2.0D, 9.0D);
            MagicFx.shock(level, MagicFx.HOLY, at, 3.5D);
            for (LivingEntity e : enemies(player, at, 2.8D)) {
                SpellUtil.hurt(player, e, 16.0F);
                move(e, new Vec3(0.0D, 0.55D, 0.0D));
            }
            sound(level, at, SoundEvents.TOTEM_USE, 0.6F, 1.6F);
        });
        return true;
    }

    private static boolean blindingFlash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        conjure(player, SwordAnim.CAST_BOLT, Element.HOLY, 10, () -> {
            Vec3 look = player.getLookAngle();
            Vec3 at = player.position().add(flat(player).scale(3.0D));
            MagicFx.burst(level, MagicFx.HOLY, player.getEyePosition().add(look.scale(2.0D)), 1.0F);
            MagicFx.shock(level, MagicFx.HOLY, at, 6.0D);
            for (LivingEntity e : enemies(player, at, 6.0D)) {
                effect(e, MobEffects.BLINDNESS, 80, 0);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
                effect(e, MobEffects.GLOWING, 80, 0);
                if (e instanceof Mob mob) {
                    mob.setTarget(null);
                }
            }
            sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0F, 1.7F);
        });
        return true;
    }

    /** Dos muros de luz que encierran un pasillo delante: el que los toca sale despedido hacia adentro. */
    private static boolean lightWalls(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = flat(player);
        Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
        Vec3 start = player.position();
        conjure(player, SwordAnim.CAST_GROUND, Element.HOLY, 10, () -> {
            sound(level, start, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.4F);
            every(player, 1, 6, 120, tick -> {
                for (int i = 2; i <= 10; i += 2) {
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 p = start.add(dir.scale(i)).add(side.scale(2.6D * s));
                        MagicFx.send(level, MagicFx.HOLY, MagicFx.PILLAR, p, new Vec3(0.5D, 3.0D, 0.0D), 0.5F);
                        for (LivingEntity e : enemies(player, p, 1.1D)) {
                            move(e, side.scale(-0.7D * s).add(0.0D, 0.25D, 0.0D));
                            SpellUtil.hurt(player, e, 2.0F);
                        }
                    }
                }
            });
        });
        return true;
    }

    // ------------------------------------------------------------------ santo y valquiria

    /** Un santuario: quienes pelean a su lado sanan y aguantan mientras no se muevan de ahí. */
    private static boolean sanctuary(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_GROUND.play(player);
        Vec3 at = player.position();
        MagicFx.sigil(level, MagicFx.HOLY, at, 6.0D, 200);
        sound(level, at, SoundEvents.BEACON_ACTIVATE, 1.2F, 1.0F);
        every(player, 5, 20, 185, tick -> {
            MagicFx.wave(level, MagicFx.HOLY, at, 6.0D);
            for (ServerPlayer ally : allies(player, 64.0D)) {
                if (ally.position().distanceToSqr(at) <= 36.0D) {
                    ally.heal(2.0F);
                    effect(ally, MobEffects.DAMAGE_RESISTANCE, 30, 1);
                    MagicFx.ascend(level, MagicFx.HOLY, ally.position(), 0.8D);
                }
            }
        });
        return true;
    }

    private static boolean purify(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        for (ServerPlayer ally : allies(player, 12.0D)) {
            for (MobEffectInstance active : new ArrayList<>(ally.getActiveEffects())) {
                if (!active.getEffect().isBeneficial()) {
                    ally.removeEffect(active.getEffect());
                }
            }
            ally.clearFire();
            ally.setTicksFrozen(0);
            effect(ally, MobEffects.MOVEMENT_SPEED, 100, 1);
            MagicFx.ascend(level, MagicFx.HOLY, ally.position(), 0.9D);
        }
        sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5F, 1.4F);
        return true;
    }

    /** Jabalina de luz que atraviesa y vuelve a la mano, pegando otra vez en el camino. */
    private static boolean dawnJavelin(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_BOLT.play(player);
        later(player, 6, () -> {
            Vec3 from = player.getEyePosition().add(0.0D, -0.2D, 0.0D);
            Vec3 look = player.getLookAngle();
            sound(level, from, SoundEvents.TRIDENT_THROW, 1.0F, 1.2F);
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 1; i <= 8; i++) {
                    double d = pass == 0 ? i * 2.2D : (9 - i) * 2.2D;
                    later(player, pass * 12 + i, () -> {
                        Vec3 p = from.add(look.scale(d));
                        MagicFx.send(level, MagicFx.HOLY, MagicFx.TRAIL, p, look, 1.0F);
                        link(level, MagicFx.HOLY, p.subtract(look.scale(2.2D)), p);
                        for (LivingEntity e : SpellUtil.around(player, p, 1.6D)) {
                            if (!SpellUtil.isAlly(player, e)) {
                                SpellUtil.hurt(player, e, 7.0F);
                                MagicFx.burst(level, MagicFx.HOLY, middle(e), 0.4F);
                            }
                        }
                    });
                }
            }
        });
        return true;
    }

    private static boolean warHymn(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        sound(level, player.position(), SoundEvents.RAID_HORN.value(), 1.5F, 1.3F);
        for (ServerPlayer ally : allies(player, 16.0D)) {
            effect(ally, MobEffects.DAMAGE_BOOST, 240, 0);
            effect(ally, MobEffects.MOVEMENT_SPEED, 240, 1);
            Auras.weapon(ally, Auras.HOLY, 240);
            MagicFx.ascend(level, MagicFx.HOLY, ally.position(), 1.0D);
        }
        MagicFx.shock(level, MagicFx.HOLY, player.position(), 6.0D);
        return true;
    }

    // ------------------------------------------------------------------ maestro de armas, barreras, caballero

    private static boolean chainSickle(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        return hook(player, MagicFx.STEEL, SwordAnim.KNIGHT_CUT, 6.0F, t -> effect(t, MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
    }

    /** Planta armas de maná alrededor: un terreno que lastima al que lo pisa. */
    private static boolean weaponField(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 at = SpellUtil.groundPoint(player, 16.0D);
        SwordAnim.MANA_SLAM.play(player);
        MagicFx.sigil(level, MagicFx.STEEL, at, 4.0D, 14);
        every(player, 12, 34, 114, tick -> {
            ArcaneEntity.spawn(player, Kind.BLADE_RING, at.add(0.0D, 0.1D, 0.0D), Vec3.ZERO, null);
            sound(level, at, SoundEvents.ANVIL_PLACE, 0.4F, 1.8F);
        });
        every(player, 16, 10, 136, tick -> {
            for (LivingEntity e : enemies(player, at, 4.2D)) {
                SpellUtil.hurt(player, e, 3.5F);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 15, 2);
            }
        });
        return true;
    }

    private static boolean barrierCage(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity t = target(player, 20.0D);
        if (t == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        Vec3 at = t.position();
        MagicFx.sigil(level, MagicFx.ARCANE, at, 1.8D, 100);
        sound(level, at, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.9F);
        every(player, 6, 3, 96, tick -> {
            if (!t.isAlive()) {
                return;
            }
            effect(t, MobEffects.WEAKNESS, 10, 0);
            Vec3 d = t.position().subtract(at);
            if (d.horizontalDistance() > 1.1D) {
                move(t, new Vec3(-d.x * 0.5D, t.getDeltaMovement().y, -d.z * 0.5D));
            }
            if (tick % 12 == 6) {
                for (int i = 0; i < 4; i++) {
                    double a = i * Math.PI / 2.0D + Math.PI / 4.0D;
                    Vec3 post = at.add(Math.cos(a) * 1.4D, 0.0D, Math.sin(a) * 1.4D);
                    Vec3 next = at.add(Math.cos(a + Math.PI / 2.0D) * 1.4D, 0.0D, Math.sin(a + Math.PI / 2.0D) * 1.4D);
                    bar(level, MagicFx.ARCANE, post, post.add(0.0D, 2.4D, 0.0D));
                    bar(level, MagicFx.ARCANE, post.add(0.0D, 2.4D, 0.0D), next.add(0.0D, 2.4D, 0.0D));
                    bar(level, MagicFx.ARCANE, post.add(0.0D, 1.1D, 0.0D), next.add(0.0D, 1.1D, 0.0D));
                }
            }
        });
        return true;
    }

    private static boolean shieldBash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = flat(player);
        SwordAnim.KNIGHT_CUT.play(player);
        move(player, dir.scale(0.9D).add(0.0D, 0.15D, 0.0D));
        later(player, 6, () -> {
            Vec3 at = player.position().add(dir.scale(1.6D));
            MagicFx.burst(level, MagicFx.STEEL, at.add(0.0D, 1.0D, 0.0D), 0.6F);
            for (LivingEntity e : enemies(player, at, 2.2D)) {
                SpellUtil.hurt(player, e, 5.0F);
                root(e, 30);
                move(e, dir.scale(0.8D).add(0.0D, 0.3D, 0.0D));
            }
            sound(level, at, SoundEvents.SHIELD_BLOCK, 1.4F, 0.7F);
        });
        return true;
    }

    private static boolean flankStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity t = target(player, 10.0D);
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position();
        if (t == null || !behind(player, t)) {
            return false;
        }
        SwordAnim.FLASH_STRIKE.play(player);
        MagicFx.send(level, MagicFx.STEEL, MagicFx.TRAIL, from.add(0.0D, 1.0D, 0.0D), player.position().subtract(from), 1.0F);
        effect(player, MobEffects.DAMAGE_BOOST, 40, 0);
        sound(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.6F);
        return true;
    }

    private static boolean vacuumDraw(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_HOLD.play(player);
        sound(level, player.position(), SoundEvents.ENDER_DRAGON_FLAP, 1.2F, 0.6F);
        every(player, 2, 3, 20, tick -> {
            MagicFx.send(level, MagicFx.WIND, MagicFx.GATHER, player.position().add(0.0D, 1.0D, 0.0D), 1.0F);
            for (LivingEntity e : enemies(player, player.position(), 10.0D)) {
                link(level, MagicFx.WIND, middle(e), player.position().add(0.0D, 1.0D, 0.0D));
                pull(e, player.position().add(flat(player).scale(1.6D)), 1.0D);
            }
        });
        return true;
    }

    /** Corre dejando brasas: el camino que hace queda ardiendo y corta el paso. */
    private static boolean emberTrail(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        effect(player, MobEffects.MOVEMENT_SPEED, 50, 3);
        effect(player, MobEffects.FIRE_RESISTANCE, 160, 0);
        Auras.weapon(player, Auras.FIRE, 100);
        sound(level, player.position(), SoundEvents.FIRECHARGE_USE, 1.0F, 0.8F);
        List<Vec3> path = new ArrayList<>();
        every(player, 1, 3, 50, tick -> path.add(player.position()));
        every(player, 6, 8, 140, tick -> {
            for (int i = 0; i < path.size(); i += 2) {
                Vec3 p = path.get(i);
                MagicFx.send(level, MagicFx.FLAME, MagicFx.PILLAR, p, new Vec3(0.6D, 1.1D, 0.0D), 0.4F);
                for (LivingEntity e : enemies(player, p, 1.2D)) {
                    e.setSecondsOnFire(4);
                    SpellUtil.hurt(player, e, 2.0F);
                }
            }
        });
        return true;
    }

    // ------------------------------------------------------------------ elementos del mago

    private static boolean fireWall(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 at = SpellUtil.groundPoint(player, 20.0D);
        Vec3 dir = flat(player);
        Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
        MagicFx.lane(level, MagicFx.FLAME, at.subtract(side.scale(5.0D)), side.scale(10.0D), 12);
        conjure(player, SwordAnim.CAST_GROUND, Element.FIRE, 12, () -> {
            sound(level, at, SoundEvents.BLAZE_SHOOT, 1.0F, 0.6F);
            every(player, 1, 6, 150, tick -> {
                for (int i = -4; i <= 4; i++) {
                    Vec3 p = at.add(side.scale(i * 1.2D));
                    MagicFx.send(level, MagicFx.FLAME, MagicFx.PILLAR, p, new Vec3(0.7D, 2.6D, 0.0D), 0.6F);
                    for (LivingEntity e : enemies(player, p, 0.9D)) {
                        e.setSecondsOnFire(5);
                        SpellUtil.hurt(player, e, 2.5F);
                    }
                }
            });
        });
        return true;
    }

    private static boolean iceFloor(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 at = SpellUtil.groundPoint(player, 20.0D);
        MagicFx.sigil(level, MagicFx.FROST, at, 6.0D, 160);
        conjure(player, SwordAnim.CAST_GROUND, Element.ICE, 12, () -> {
            sound(level, at, SoundEvents.GLASS_PLACE, 1.2F, 0.5F);
            every(player, 1, 8, 150, tick -> {
                if (tick % 24 == 1) {
                    MagicFx.wave(level, MagicFx.FROST, at, 6.0D);
                }
                for (int i = 0; i < 3; i++) {
                    double a = player.getRandom().nextDouble() * Math.PI * 2.0D;
                    double d = player.getRandom().nextDouble() * 5.5D;
                    MagicFx.send(level, MagicFx.FROST, MagicFx.PILLAR, at.add(Math.cos(a) * d, 0.0D, Math.sin(a) * d),
                            new Vec3(0.4D, 0.7D, 0.0D), 0.4F);
                }
                for (LivingEntity e : enemies(player, at, 6.0D)) {
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 3);
                    e.setTicksFrozen(Math.max(e.getTicksFrozen(), 160));
                }
            });
        });
        return true;
    }

    private static boolean vacuumSphere(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 at = SpellUtil.groundPoint(player, 24.0D).add(0.0D, 2.0D, 0.0D);
        MagicFx.sigil(level, MagicFx.WIND, at.add(0.0D, -2.0D, 0.0D), 4.0D, 60);
        conjure(player, SwordAnim.CAST_HOLD, Element.WIND, 12, () -> {
            sound(level, at, SoundEvents.ENDER_DRAGON_FLAP, 1.4F, 0.5F);
            every(player, 1, 3, 45, tick -> {
                MagicFx.send(level, MagicFx.WIND, MagicFx.GATHER, at, 1.0F);
                for (LivingEntity e : enemies(player, at, 6.0D)) {
                    Vec3 d = at.subtract(middle(e));
                    move(e, d.scale(0.22D));
                }
            });
            later(player, 50, () -> {
                MagicFx.burst(level, MagicFx.WIND, at, 1.0F);
                MagicFx.shock(level, MagicFx.WIND, at.add(0.0D, -2.0D, 0.0D), 5.0D);
                for (LivingEntity e : enemies(player, at, 4.0D)) {
                    SpellUtil.hurt(player, e, 8.0F);
                    move(e, middle(e).subtract(at).normalize().scale(1.4D).add(0.0D, 0.5D, 0.0D));
                }
                sound(level, at, SoundEvents.GENERIC_EXPLODE, 0.6F, 1.7F);
            });
        });
        return true;
    }

    /** Un paso en el aire: impulso hacia donde mira, sin daño de caída. */
    private static boolean airStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        move(player, new Vec3(look.x * 1.25D, Math.max(0.35D, look.y * 1.1D), look.z * 1.25D));
        effect(player, MobEffects.SLOW_FALLING, 40, 0);
        player.fallDistance = 0.0F;
        MagicFx.shock(level, MagicFx.WIND, player.position(), 2.0D);
        sound(level, player.position(), SoundEvents.ENDER_DRAGON_FLAP, 0.8F, 1.6F);
        return true;
    }

    private static boolean pressureLance(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        conjure(player, SwordAnim.CAST_BOLT, Element.WATER, 14, () -> {
            Vec3 from = player.getEyePosition().add(0.0D, -0.25D, 0.0D);
            Vec3 look = player.getLookAngle();
            sound(level, from, SoundEvents.TRIDENT_RIPTIDE_1, 1.0F, 1.4F);
            every(player, 1, 3, 13, tick -> {
                link(level, MagicFx.TIDE, from.add(look.scale(0.8D)), from.add(look.scale(18.0D)));
                if (tick == 1) {
                    SpellUtil.ray(player, from, look, 18.0D, 1.0D, 13.0F, null);
                    for (int d = 3; d <= 18; d += 3) {
                        MagicFx.burst(level, MagicFx.TIDE, from.add(look.scale(d)), 0.3F);
                    }
                }
            });
        });
        return true;
    }

    /** Marea: el suelo se inunda y la corriente empuja y frena a todos los enemigos lejos del mago. */
    private static boolean flood(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        conjure(player, SwordAnim.CAST_GROUND, Element.WATER, 12, () -> {
            Vec3 at = player.position();
            MagicFx.sigil(level, MagicFx.TIDE, at, 8.0D, 100);
            every(player, 1, 10, 91, tick -> {
                MagicFx.wave(level, MagicFx.TIDE, at, 8.0D);
                sound(level, at, SoundEvents.GENERIC_SPLASH, 1.0F, 0.7F);
                for (LivingEntity e : enemies(player, at, 8.0D)) {
                    Vec3 away = e.position().subtract(player.position());
                    if (away.lengthSqr() > 0.01D) {
                        move(e, away.normalize().scale(0.5D).add(0.0D, 0.2D, 0.0D));
                    }
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 2);
                    e.clearFire();
                    SpellUtil.hurt(player, e, 1.5F);
                }
            });
        });
        return true;
    }

    /** Se vuelve un charco, corre por el suelo y sale a la espalda. */
    private static boolean puddleDive(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity t = target(player, 20.0D);
        if (t == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position();
        MagicFx.burst(level, MagicFx.TIDE, from.add(0.0D, 0.4D, 0.0D), 0.8F);
        effect(player, MobEffects.INVISIBILITY, 18, 0);
        effect(player, MobEffects.DAMAGE_RESISTANCE, 18, 4);
        sound(level, from, SoundEvents.PLAYER_SPLASH, 1.0F, 1.2F);
        every(player, 2, 3, 14, tick -> {
            Vec3 p = from.lerp(t.position(), tick / 14.0D);
            MagicFx.wave(level, MagicFx.TIDE, p, 1.1D);
        });
        later(player, 16, () -> {
            if (t.isAlive() && behind(player, t)) {
                MagicFx.erupt(level, MagicFx.TIDE, player.position(), 0.9D, 2.6D);
                sound(level, player.position(), SoundEvents.PLAYER_SPLASH, 1.2F, 0.8F);
                for (LivingEntity e : enemies(player, player.position(), 2.4D)) {
                    SpellUtil.hurt(player, e, 6.0F);
                    move(e, new Vec3(0.0D, 0.45D, 0.0D));
                }
            }
        });
        return true;
    }

    /** Una red cargada en el suelo: atrapa y electrocuta al que entra. */
    private static boolean staticNet(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 at = SpellUtil.groundPoint(player, 20.0D);
        MagicFx.sigil(level, MagicFx.STORM, at, 4.0D, 200);
        conjure(player, SwordAnim.CAST_BOLT, Element.LIGHTNING, 10, () -> {
            Map<Integer, Integer> caught = new HashMap<>();
            every(player, 1, 5, 186, tick -> {
                if (tick % 15 == 1) {
                    double turn = player.getRandom().nextDouble();
                    for (int i = 0; i < 6; i++) {
                        double a = (i + turn) * Math.PI / 3.0D;
                        double b = (i + 1 + turn) * Math.PI / 3.0D;
                        Vec3 p = at.add(Math.cos(a) * 4.0D, 0.2D, Math.sin(a) * 4.0D);
                        Vec3 q = at.add(Math.cos(b) * 4.0D, 0.2D, Math.sin(b) * 4.0D);
                        MagicFx.send(level, MagicFx.STORM, MagicFx.ARC, p, q.subtract(p), 1.0F);
                    }
                }
                for (LivingEntity e : enemies(player, at, 4.0D)) {
                    if (tick - caught.getOrDefault(e.getId(), -100) >= 40) {
                        caught.put(e.getId(), tick);
                        root(e, 25);
                        SpellUtil.hurt(player, e, 5.0F);
                        Vec3 center = at.add(0.0D, 0.2D, 0.0D);
                        MagicFx.send(level, MagicFx.STORM, MagicFx.ARC, center, middle(e).subtract(center), 1.0F);
                        sound(level, e.position(), SoundEvents.TRIDENT_THUNDER, 0.3F, 2.0F);
                    }
                }
            });
        });
        return true;
    }
}
