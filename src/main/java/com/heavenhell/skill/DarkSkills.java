package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Oscuridad: Mago oscuro (la oscuridad como elemento), Monarca de las sombras (control de sombras) y
 * Devoraalmas (acumula almas de lo que mata). Los soldados de sombra del Monarca (ver ShadowArmy) salen de los monstruos propios del mod.
 */
final class DarkSkills {

    private DarkSkills() {
    }

    static void register() {
        // Mago oscuro
        Skills.add(new Skill("abyssal_affinity", SystemClass.DARK_MAGE, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("abyssal_orb", SystemClass.DARK_MAGE, Kind.ACTIVE, 1, 20, 60, DarkSkills::abyssalOrb));
        Skills.add(new Skill("curse", SystemClass.DARK_MAGE, Kind.ACTIVE, 3, 25, 160, DarkSkills::curse));
        Skills.add(new Skill("dark_fire", SystemClass.DARK_MAGE, Kind.ACTIVE, 8, 40, 240, DarkSkills::darkFire));
        // Monarca de las sombras
        Skills.add(new Skill("sovereign", SystemClass.SHADOW_MONARCH, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("shadow_grasp", SystemClass.SHADOW_MONARCH, Kind.ACTIVE, 1, 25, 120, DarkSkills::shadowGrasp));
        Skills.add(new Skill("shadow_step", SystemClass.SHADOW_MONARCH, Kind.ACTIVE, 5, 20, 100, DarkSkills::shadowStep));
        Skills.add(new Skill("shadow_extract", SystemClass.SHADOW_MONARCH, Kind.ACTIVE, 8, 30, 80, ShadowArmy::extract));
        Skills.add(new Skill("shadow_recall", SystemClass.SHADOW_MONARCH, Kind.ACTIVE, 12, 12, 40, ShadowArmy::recall));
        Skills.add(new Skill("shadow_swap", SystemClass.SHADOW_MONARCH, Kind.ACTIVE, 15, 25, 100, ShadowArmy::swap));
        // Devoraalmas
        Skills.add(new Skill("soul_hunger", SystemClass.SOUL_DEVOURER, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("soul_rend", SystemClass.SOUL_DEVOURER, Kind.ACTIVE, 1, 15, 100, DarkSkills::soulRend));
        Skills.add(new Skill("devour", SystemClass.SOUL_DEVOURER, Kind.ACTIVE, 3, 0, 100, DarkSkills::devour));
        Skills.add(new Skill("soul_burst", SystemClass.SOUL_DEVOURER, Kind.ACTIVE, 8, 0, 200, DarkSkills::soulBurst));
    }

    // ------------------------------------------------------------------ Mago oscuro

    /** Afinidad abisal: más fuerte con poca luz, algo más débil a pleno sol. */
    static float affinity(ServerPlayer player) {
        if (SpellUtil.light(player) <= 7) {
            return 1.2F;
        }
        ServerLevel level = player.serverLevel();
        boolean sun = level.dimensionType().hasSkyLight() && level.isDay() && !level.isRaining()
                && level.canSeeSky(player.blockPosition().above());
        return sun ? 0.9F : 1.0F;
    }

    static void addCorruption(ServerPlayer owner, LivingEntity target, int stacks, long now) {
        Marks.Mark mark = Marks.get(Marks.CORRUPTION, target.getId(), now);
        if (mark == null || !owner.getUUID().equals(mark.owner)) {
            mark = new Marks.Mark();
            mark.owner = owner.getUUID();
            Marks.CORRUPTION.put(target.getId(), mark);
        }
        mark.stacks = Math.min(5, mark.stacks + stacks);
        mark.expire = now + 200L;
        ServerLevel level = owner.serverLevel();
        level.sendParticles(SpellUtil.SHADOW_FINE, target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                6 + mark.stacks * 2, 0.3D, 0.4D, 0.3D, 0.02D);
    }

    private static boolean abyssalOrb(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        SwordAnim.CAST_BOLT.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 22);
        SpellUtil.sound(player, SoundEvents.WARDEN_AMBIENT, 0.3F, 1.8F);
        SpellUtil.sound(player, SoundEvents.SOUL_ESCAPE, 0.8F, 0.5F);
        SpellBoltEntity.create(player.level(), player, SpellBoltEntity.SHADOW_ORB, player.getEyePosition(),
                6.0F * affinity(player), 1.4D, 30.0D, 10, false);
        return true;
    }

    private static boolean curse(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity target = SpellUtil.targetInSight(player, 20.0D, 0.9D);
        if (target == null) {
            SkillManager.refuse(player, state, "message.heavenhell.no_target");
            return false;
        }
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 24);
        SpellUtil.sound(player, SoundEvents.EVOKER_PREPARE_WOLOLO, 0.8F, 0.6F);
        SkillManager.schedule(12, () -> {
            if (!SpellUtil.valid(player) || !target.isAlive() || player.distanceToSqr(target) > 900.0D) {
                return;
            }
            ServerLevel level = player.serverLevel();
            Vec3 chest = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);
            Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.7D)).add(0.0D, -0.3D, 0.0D);
            // Un sello se abre bajo la presa y tres aros suben por su cuerpo mientras dure la maldición.
            com.heavenhell.entity.SpellFormEntity.circle(level, com.heavenhell.entity.SpellFormEntity.UMBRA, target.position(), 1.5F, 72);
            com.heavenhell.entity.SpellFormEntity.rings(level, com.heavenhell.entity.SpellFormEntity.UMBRA, target.position(), 0.95F, target.getBbHeight(), 72);
            addCorruption(player, target, 2, level.getGameTime());
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            SpellUtil.soundAt(level, chest, SoundEvents.WITHER_AMBIENT, 0.5F, 1.5F);
            SpellUtil.soundAt(level, chest, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.35F, 0.7F);
        });
        return true;
    }

    private static boolean darkFire(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 center = SpellUtil.groundPoint(player, 14.0D);
        float power = affinity(player);
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 26);
        SpellUtil.sound(player, SoundEvents.BLAZE_SHOOT, 0.8F, 0.5F);
        com.heavenhell.entity.SpellFormEntity.circle(player.serverLevel(), com.heavenhell.entity.SpellFormEntity.UMBRA, center, 3.3F, 100);
        for (int i = 0; i < 9; i++) {
            final int step = i;
            SkillManager.schedule(8 + i * 10, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                // Cada pulso: columna de llamas índigo que sube del suelo; al final, un estallido.
                for (int k = 0; k < 3; k++) {
                    double ang = level.random.nextDouble() * Math.PI * 2.0D;
                    double rad = Math.sqrt(level.random.nextDouble()) * 2.5D;
                    com.heavenhell.entity.SpellFormEntity.flame(level, com.heavenhell.entity.SpellFormEntity.UMBRA, center.add(Math.cos(ang) * rad, 0.0D, Math.sin(ang) * rad),
                            0.65F + level.random.nextFloat() * 0.35F, 2.0F + level.random.nextFloat() * 1.0F, 22);
                }
                if (step == 8) {
                    com.heavenhell.entity.SpellFormEntity.flame(level, com.heavenhell.entity.SpellFormEntity.UMBRA, center, 1.7F, 4.2F, 22);
                    MagicFx.send(level, MagicFx.UMBRA, MagicFx.BURST, center.add(0.0D, 0.2D, 0.0D), 0.6F);
                }
                if (step % 2 == 0) {
                    SpellUtil.soundAt(level, center, SoundEvents.FIRE_AMBIENT, 1.0F, 0.6F);
                    SpellUtil.soundAt(level, center, SoundEvents.SOUL_ESCAPE, 0.5F, 0.7F);
                }
                for (LivingEntity e : SpellUtil.around(player, center.add(0.0D, 1.0D, 0.0D), 2.8D)) {
                    SpellUtil.hurt(player, e, 2.5F * power);
                    if (step == 0) {
                        addCorruption(player, e, 1, level.getGameTime());
                    }
                }
            });
        }
        return true;
    }

    // ------------------------------------------------------------------ Monarca de las sombras

    private static boolean shadowGrasp(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity target = SpellUtil.targetInSight(player, 18.0D, 0.9D);
        if (target == null) {
            SkillManager.refuse(player, state, "message.heavenhell.no_target");
            return false;
        }
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 26);
        SpellUtil.sound(player, SoundEvents.WARDEN_EMERGE, 0.4F, 1.4F);
        // Las garras brotan del suelo alrededor del objetivo, lo rodean y lo atan; lo siguen si se mueve.
        SkillManager.schedule(4, () -> {
            if (!SpellUtil.valid(player) || !target.isAlive()) {
                return;
            }
            com.heavenhell.entity.ShadowRiteEntity.spawn(player.serverLevel(), target.position(), com.heavenhell.entity.ShadowRiteEntity.GRASP,
                    30, target.getBbHeight(), target.getBbWidth(), null).follow(target);
            SpellUtil.soundAt(player.serverLevel(), target.position(), SoundEvents.WARDEN_DIG, 0.6F, 1.3F);
        });
        SkillManager.schedule(18, () -> {
            if (!SpellUtil.valid(player) || !target.isAlive()) {
                return;
            }
            ServerLevel level = player.serverLevel();
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 6));
            target.addEffect(new MobEffectInstance(MobEffects.JUMP, 50, 128));
            SpellUtil.hurt(player, target, 3.0F);
            SpellUtil.soundAt(level, target.position(), SoundEvents.WITHER_SHOOT, 0.5F, 0.7F);
        });
        return true;
    }

    private static boolean shadowStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity target = SpellUtil.targetInSight(player, 16.0D, 0.85D);
        Vec3 dest = null;
        float yaw = player.getYRot();
        if (target != null) {
            Vec3 back = Vec3.directionFromRotation(0.0F, target.getYRot()).scale(-1.6D);
            Vec3 cand = target.position().add(back);
            if (player.serverLevel().noCollision(player, player.getBoundingBox().move(cand.subtract(player.position())))) {
                dest = cand;
                yaw = (float) (Math.toDegrees(Math.atan2(target.getZ() - cand.z, target.getX() - cand.x)) - 90.0D);
            }
        }
        if (dest == null) {
            dest = SpellUtil.blinkDestination(player, 8.0D, 2.0D);
        }
        if (dest == null) {
            SkillManager.refuse(player, state, "message.heavenhell.no_room");
            return false;
        }
        ServerLevel level = player.serverLevel();
        com.heavenhell.entity.ShadowRiteEntity.spawn(level, player.position(), com.heavenhell.entity.ShadowRiteEntity.STEP, 16, 1.8F, 1.0F,
                dest.subtract(player.position()));
        SpellUtil.sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.6F);
        player.teleportTo(level, dest.x, dest.y, dest.z, yaw, player.getXRot());
        SpellUtil.soundAt(level, dest, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.9F);
        return true;
    }

    // ------------------------------------------------------------------ Devoraalmas

    static int gradeOf(LivingEntity victim) {
        float max = victim.getMaxHealth();
        return max >= 100.0F ? 2 : max >= 20.0F ? 1 : 0;
    }

    /** Llamado cuando un Devoraalmas mata algo: guarda el alma según su grado. */
    static void onKill(ServerPlayer player, PlayerSystemData data, LivingEntity victim) {
        int grade = gradeOf(victim);
        data.setSouls(grade, data.getSouls(grade) + 1);
        ServerLevel level = player.serverLevel();
        Vec3 p = victim.position().add(0.0D, victim.getBbHeight() * 0.6D, 0.0D);
        Vec3 toPlayer = player.position().add(0.0D, 1.1D, 0.0D).subtract(p);
        // El alma sale del cuerpo y viaja hasta el Devoraalmas; las más fuertes llevan más luz.
        MagicFx.send(level, MagicFx.SOUL, MagicFx.GATHER, p, toPlayer, 0.35F + 0.30F * grade);
        SkillManager.schedule(10, () -> {
            if (SpellUtil.valid(player)) {
                MagicFx.send(player.serverLevel(), MagicFx.SOUL, MagicFx.ASCEND, player.position(), new Vec3(0.9D, 0.0D, 0.0D), 0.3F + 0.25F * grade);
            }
        });
        SpellUtil.soundAt(level, p, SoundEvents.SOUL_ESCAPE, 0.7F, 0.8F + grade * 0.3F);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.heavenhell.soul_taken",
                net.minecraft.network.chat.Component.translatable("soul.heavenhell.grade." + grade)), true);
    }

    /** Al morir pierde una parte de las almas (configurable por servidor). */
    static void onDeath(ServerPlayer player, PlayerSystemData data) {
        double loss = com.heavenhell.config.HHConfig.COMMON.soulLossOnDeath.get();
        for (int g = 0; g < 3; g++) {
            data.setSouls(g, (int) Math.floor(data.getSouls(g) * (1.0D - loss)));
        }
    }

    private static int totalSouls(PlayerSystemData data) {
        return data.getSouls(0) + data.getSouls(1) + data.getSouls(2);
    }

    private static boolean soulRend(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        LivingEntity target = SpellUtil.targetInSight(player, 14.0D, 0.9D);
        if (target == null) {
            SkillManager.refuse(player, state, "message.heavenhell.no_target");
            return false;
        }
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 22);
        SpellUtil.sound(player, SoundEvents.SOUL_ESCAPE, 1.0F, 0.6F);
        float damage = Math.min(30.0F, 4.0F + data.getSouls(0) * 0.6F + data.getSouls(1) * 2.0F + data.getSouls(2) * 5.0F);
        SkillManager.schedule(10, () -> {
            if (!SpellUtil.valid(player) || !target.isAlive()) {
                return;
            }
            ServerLevel level = player.serverLevel();
            Vec3 chest = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);
            Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6D)).add(0.0D, -0.3D, 0.0D);
            // Una garra de alma sale de la mano, se cierra sobre el pecho de la presa y arranca un jirón que vuelve.
            com.heavenhell.entity.SpellFormEntity.tether(level, com.heavenhell.entity.SpellFormEntity.SOUL, player, target, 16);
            SpellUtil.hurt(player, target, damage);
            com.heavenhell.entity.SpellFormEntity.blast(level, com.heavenhell.entity.SpellFormEntity.SOUL, chest, 1.3F, 12);
            SkillManager.schedule(4, () -> {
                if (SpellUtil.valid(player)) {
                    MagicFx.send(level, MagicFx.SOUL, MagicFx.GATHER, chest, player.position().add(0.0D, 1.1D, 0.0D).subtract(chest), 0.5F);
                }
            });
            SpellUtil.soundAt(level, chest, SoundEvents.WITHER_HURT, 0.5F, 1.4F);
        });
        return true;
    }

    private static boolean devour(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (totalSouls(data) == 0) {
            SkillManager.refuse(player, state, "message.heavenhell.no_souls");
            return false;
        }
        float heal = Math.min(20.0F, data.getSouls(0) * 0.5F + data.getSouls(1) * 2.0F + data.getSouls(2) * 6.0F);
        double mana = data.getSouls(0) * 2.0D + data.getSouls(1) * 6.0D + data.getSouls(2) * 15.0D;
        for (int g = 0; g < 3; g++) {
            data.setSouls(g, 0);
        }
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 24);
        SpellUtil.sound(player, SoundEvents.SOUL_ESCAPE, 1.0F, 0.5F);
        final float healFinal = heal;
        final double manaFinal = mana;
        for (int i = 0; i < 5; i++) {
            final int step = i;
            SkillManager.schedule(i * 4, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                ServerLevel level = player.serverLevel();
                // Las almas guardadas se levantan alrededor y se hunden en el pecho, cada vez más rápido.
                MagicFx.send(level, MagicFx.SOUL, MagicFx.GATHER, player.position().add(0.0D, 1.1D, 0.0D), Vec3.ZERO, 0.6F + 0.08F * step);
                MagicFx.send(level, MagicFx.SOUL, MagicFx.ASCEND, player.position(), new Vec3(1.6D - step * 0.2D, 0.0D, 0.0D), 0.5F + 0.1F * step);
            });
        }
        SkillManager.schedule(20, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            player.heal(healFinal);
            PlayerSkillState s = SkillManager.state(player);
            s.mana = Math.min(SkillManager.maxMana(com.heavenhell.data.ModCapabilities.get(player)), s.mana + manaFinal);
            MagicFx.send(player.serverLevel(), MagicFx.SOUL, MagicFx.BURST, player.position().add(0.0D, 0.2D, 0.0D), 0.35F);
            SpellUtil.sound(player, SoundEvents.GENERIC_EAT, 0.8F, 0.5F);
        });
        return true;
    }

    private static boolean soulBurst(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        int total = totalSouls(data);
        if (total < 3) {
            SkillManager.refuse(player, state, "message.heavenhell.no_souls");
            return false;
        }
        int spend = Math.min(8, total);
        int left = spend;
        double power = 0.0D;
        for (int g = 0; g < 3 && left > 0; g++) {
            int take = Math.min(left, data.getSouls(g));
            data.setSouls(g, data.getSouls(g) - take);
            left -= take;
            power += take * (1.0D + g * 1.5D);
        }
        final float damage = (float) (4.0D + power * 1.2D);
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 24);
        SpellUtil.sound(player, SoundEvents.SOUL_ESCAPE, 1.0F, 0.4F);
        // Las almas se juntan en el pecho (preparación) y se sueltan todas de golpe en una onda.
        MagicFx.send(player.serverLevel(), MagicFx.SOUL, MagicFx.GATHER, player.position().add(0.0D, 1.1D, 0.0D), Vec3.ZERO, 1.0F);
        SkillManager.schedule(6, () -> {
            if (SpellUtil.valid(player)) {
                MagicFx.send(player.serverLevel(), MagicFx.SOUL, MagicFx.GATHER, player.position().add(0.0D, 1.1D, 0.0D), Vec3.ZERO, 1.0F);
            }
        });
        SkillManager.schedule(12, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            ServerLevel level = player.serverLevel();
            Vec3 c = player.position().add(0.0D, 0.9D, 0.0D);
            com.heavenhell.entity.SpellFormEntity.circle(level, com.heavenhell.entity.SpellFormEntity.SOUL, player.position(), 4.8F, 22);
            for (int k = 0; k < 6; k++) {
                double ang = k * Math.PI / 3.0D + 0.3D;
                com.heavenhell.entity.SpellFormEntity.flame(level, com.heavenhell.entity.SpellFormEntity.SOUL, player.position().add(Math.cos(ang) * 2.6D, 0.0D, Math.sin(ang) * 2.6D), 0.55F, 2.4F, 20);
            }
            com.heavenhell.entity.SpellFormEntity.blast(level, com.heavenhell.entity.SpellFormEntity.SOUL, c, 4.2F, 20);
            SpellUtil.soundAt(level, c, SoundEvents.WITHER_BREAK_BLOCK, 0.8F, 0.8F);
            List<LivingEntity> hit = SpellUtil.around(player, c, 4.5D);
            for (LivingEntity e : hit) {
                SpellUtil.hurt(player, e, damage);
                Vec3 push = e.position().subtract(player.position()).multiply(1.0D, 0.0D, 1.0D);
                if (push.lengthSqr() > 1.0E-4D) {
                    e.knockback(0.8D, -push.x, -push.z);
                }
            }
        });
        return true;
    }
}
