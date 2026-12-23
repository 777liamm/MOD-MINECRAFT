package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.entity.SpellBoltEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Lo que hacen los proyectiles de hechizo al salir y al chocar, y las pasivas que modifican el daño recibido o causado. */
public final class SpellHooks {

    private SpellHooks() {
    }

    // ------------------------------------------------------------------ proyectiles

    public static void onBoltLaunch(ServerLevel level, SpellBoltEntity bolt, int variant) {
        Vec3 at = bolt.position();
        switch (variant) {
            case SpellBoltEntity.SHADOW_ORB -> {
                SpellUtil.soundAt(level, at, SoundEvents.WITHER_SHOOT, 0.5F, 1.6F);
                SpellUtil.soundAt(level, at, SoundEvents.SOUL_ESCAPE, 0.8F, 0.6F);
            }
            case SpellBoltEntity.TALISMAN -> {
                SpellUtil.soundAt(level, at, SoundEvents.BOOK_PAGE_TURN, 1.0F, 0.8F);
                SpellUtil.soundAt(level, at, SoundEvents.ENCHANTMENT_TABLE_USE, 0.6F, 1.4F);
            }
            case SpellBoltEntity.LIGHT_LANCE -> {
                SpellUtil.soundAt(level, at, SoundEvents.TRIDENT_THROW, 0.8F, 1.5F);
                SpellUtil.soundAt(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.7F);
            }
            default -> {
                SpellUtil.soundAt(level, at, SoundEvents.TRIDENT_THROW, 1.0F, 1.0F);
                SpellUtil.soundAt(level, at, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.6F, 1.2F);
            }
        }
    }

    /** Devuelve true si el proyectil debe detenerse al golpear a este ser. */
    public static boolean onBoltEntity(ServerLevel level, SpellBoltEntity bolt, int variant, Entity ownerEntity,
                                       LivingEntity target, float damage, Vec3 motion) {
        ServerPlayer owner = ownerEntity instanceof ServerPlayer p ? p : null;
        Vec3 chest = target.position().add(0.0D, target.getBbHeight() * 0.6D, 0.0D);
        long now = level.getGameTime();
        switch (variant) {
            case SpellBoltEntity.SHADOW_ORB -> {
                explodeOrb(level, owner, ownerEntity, chest, damage);
                return true;
            }
            case SpellBoltEntity.TALISMAN -> {
                if (owner != null) {
                    SpellUtil.hurt(owner, target, damage);
                    LightSkills.seal(owner, target, now);
                }
                // El talismán se pega y el sello se enrosca sobre el cuerpo.
                com.heavenhell.entity.SpellFormEntity.rings(level, com.heavenhell.entity.SpellFormEntity.HOLY, target.position(), 0.75F, target.getBbHeight(), 50);
                com.heavenhell.entity.SpellFormEntity.blast(level, com.heavenhell.entity.SpellFormEntity.HOLY, chest, 0.8F, 10);
                SpellUtil.soundAt(level, chest, SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 0.7F);
                return true;
            }
            default -> {
                if (owner != null) {
                    SpellUtil.hurt(owner, target, damage);
                } else if (ownerEntity instanceof net.minecraft.world.entity.Mob mob) {
                    target.hurt(level.damageSources().indirectMagic(bolt, mob), damage);
                }
                Vec3 dir = motion.lengthSqr() > 1.0E-6D ? motion.normalize() : Vec3.ZERO;
                if (variant == SpellBoltEntity.CELESTIAL_SPEAR) {
                    target.knockback(0.5D, -dir.x, -dir.z);
                }
                com.heavenhell.entity.SpellFormEntity.blast(level, com.heavenhell.entity.SpellFormEntity.HOLY, chest, variant == SpellBoltEntity.CELESTIAL_SPEAR ? 2.0F : 1.1F, variant == SpellBoltEntity.CELESTIAL_SPEAR ? 15 : 12);
                SpellUtil.soundAt(level, chest, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 1.5F);
                SpellUtil.soundAt(level, chest, SoundEvents.TRIDENT_HIT, 0.7F, 1.3F);
                return false;
            }
        }
    }

    public static void onBoltBlock(ServerLevel level, SpellBoltEntity bolt, int variant, Entity ownerEntity, Vec3 at, float damage) {
        ServerPlayer owner = ownerEntity instanceof ServerPlayer p ? p : null;
        if (variant == SpellBoltEntity.SHADOW_ORB) {
            explodeOrb(level, owner, ownerEntity, at, damage);
            return;
        }
        com.heavenhell.entity.SpellFormEntity.blast(level, com.heavenhell.entity.SpellFormEntity.HOLY, at, variant == SpellBoltEntity.CELESTIAL_SPEAR ? 1.8F : 1.0F, variant == SpellBoltEntity.CELESTIAL_SPEAR ? 15 : 12);
        SpellUtil.soundAt(level, at, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 1.3F);
        if (variant == SpellBoltEntity.CELESTIAL_SPEAR) {
            SpellUtil.soundAt(level, at, SoundEvents.TRIDENT_HIT_GROUND, 1.0F, 0.9F);
        }
    }

    /** El orbe abisal se rompe en una explosión de oscuridad: daña en área y deja Corrupción. */
    private static void explodeOrb(ServerLevel level, ServerPlayer owner, Entity caster, Vec3 at, float damage) {
        // Primero el orbe se traga la luz de alrededor (colapso) y recién después estalla.
        MagicFx.send(level, MagicFx.UMBRA, MagicFx.GATHER, at, Vec3.ZERO, 0.5F);
        SpellUtil.soundAt(level, at, SoundEvents.SOUL_ESCAPE, 0.9F, 0.5F);
        SpellUtil.soundAt(level, at, SoundEvents.SCULK_CLICKING, 0.8F, 0.6F);
        SkillManager.schedule(5, () -> {
            com.heavenhell.entity.SpellFormEntity.blast(level, com.heavenhell.entity.SpellFormEntity.UMBRA, at, 2.8F, 18);
            MagicFx.send(level, MagicFx.UMBRA, MagicFx.BURST, at, 0.3F);
            SpellUtil.soundAt(level, at, SoundEvents.WITHER_BREAK_BLOCK, 0.7F, 1.3F);
            SpellUtil.soundAt(level, at, SoundEvents.GENERIC_EXPLODE, 0.35F, 1.6F);
            if (caster instanceof com.heavenhell.entity.mob.geo.RiftCreature mob && mob.isAlive()) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(2.4D),
                        e -> e != mob && e.isAlive() && !mob.isAlliedTo(e))) {
                    if (e.hurt(level.damageSources().indirectMagic(mob, mob), damage)) {
                        e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 60, 0));
                    }
                }
                return;
            }
            if (owner == null || !owner.isAlive()) {
                return;
            }
            long now = level.getGameTime();
            for (LivingEntity e : SpellUtil.around(owner, at, 2.8D)) {
                Marks.Mark mark = Marks.get(Marks.CORRUPTION, e.getId(), now);
                int stacks = mark != null ? mark.stacks : 0;
                SpellUtil.hurt(owner, e, damage * (1.0F + 0.15F * stacks));
                DarkSkills.addCorruption(owner, e, 1, now);
            }
        });
    }

    // ------------------------------------------------------------------ pasivas que tocan el daño

    public static void onAnyHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        DamageSource source = event.getSource();
        long now = victim.level().getGameTime();

        // Sellos del Exorcista: acumulan todo el daño que reciba el marcado (de quien sea).
        Marks.Mark seal = Marks.get(Marks.SEALS, victim.getId(), now);
        if (seal != null) {
            seal.stored = Math.min(40.0F, seal.stored + event.getAmount());
        }

        if (source.getEntity() instanceof ServerPlayer attacker) {
            SystemClass cls = ModCapabilities.get(attacker).getSystemClass();
            if (cls == SystemClass.DARK_MAGE) {
                Marks.Mark corruption = Marks.get(Marks.CORRUPTION, victim.getId(), now);
                if (corruption != null && attacker.getUUID().equals(corruption.owner)) {
                    event.setAmount(event.getAmount() * (1.0F + 0.08F * corruption.stacks));
                }
            } else if (cls == SystemClass.EXORCIST && victim.getMobType() == MobType.UNDEAD) {
                event.setAmount(event.getAmount() * 1.3F);
            }
        }

        // Estigmas del Santo: parte del daño que recibe se guarda como Penitencia.
        if (victim instanceof ServerPlayer saint && ModCapabilities.get(saint).getSystemClass() == SystemClass.SAINT) {
            LightSkills.addPenance(SkillManager.state(saint), now, event.getAmount() * 0.6F);
        }
    }
}
