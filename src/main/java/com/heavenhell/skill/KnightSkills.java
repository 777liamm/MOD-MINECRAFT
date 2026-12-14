package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.AuraSlashEntity;
import com.heavenhell.skill.Skill.Kind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.SwordItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Habilidades iniciales del Caballero oscuro (aura de espada a distancia) y del Caballero divino
 * (velocidad: blinks de luz y contraataques).
 */
final class KnightSkills {

    private static final UUID REACH_ID = UUID.fromString("5d0f1c10-7a31-4e58-9a10-6e7b0000a001");
    private static final float[] FLURRY_ROLLS = {-35.0F, 15.0F, -10.0F};

    private KnightSkills() {
    }

    static void register() {
        // Caballero oscuro
        Skills.add(new Skill("aura_charge", SystemClass.DARK_KNIGHT, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("abyss_slash", SystemClass.DARK_KNIGHT, Kind.ACTIVE, 1, 20, 100, KnightSkills::abyssSlash));
        Skills.add(new Skill("slash_flurry", SystemClass.DARK_KNIGHT, Kind.ACTIVE, 5, 30, 180, KnightSkills::slashFlurry));
        Skills.add(new Skill("dark_edge", SystemClass.DARK_KNIGHT, Kind.ACTIVE, 12, 35, 400, KnightSkills::darkEdge));
        Skills.add(new Skill("abyss_cleave", SystemClass.DARK_KNIGHT, Kind.ULTIMATE, 30, 80, 1200, KnightSkills::abyssCleave));

        // Caballero divino
        Skills.add(new Skill("holy_momentum", SystemClass.DIVINE_KNIGHT, Kind.PASSIVE, 1, 0, 0, null));
        Skills.add(new Skill("light_step", SystemClass.DIVINE_KNIGHT, Kind.ACTIVE, 1, 20, 120, KnightSkills::lightStep));
        Skills.add(new Skill("light_wave", SystemClass.DIVINE_KNIGHT, Kind.ACTIVE, 5, 15, 60, KnightSkills::lightWave));
        Skills.add(new Skill("radiant_counter", SystemClass.DIVINE_KNIGHT, Kind.ACTIVE, 12, 25, 240, KnightSkills::radiantCounter));
        Skills.add(new Skill("flash_combo", SystemClass.DIVINE_KNIGHT, Kind.ACTIVE, 20, 45, 320, KnightSkills::flashCombo));
        Skills.add(new Skill("celestial_blade", SystemClass.DIVINE_KNIGHT, Kind.ULTIMATE, 30, 80, 1200, KnightSkills::celestialBlade));
    }

    // ------------------------------------------------------------------ utilidades

    private static double weapon(ServerPlayer player) {
        return player.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent event, float volume, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, volume, pitch);
    }

    private static boolean valid(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved();
    }

    /** Las habilidades de espada solo funcionan con una espada en la mano principal. */
    private static boolean armed(ServerPlayer player, PlayerSkillState state) {
        if (player.getMainHandItem().getItem() instanceof SwordItem) {
            return true;
        }
        SkillManager.refuse(player, state, "message.heavenhell.need_sword");
        return false;
    }

    /** Sonido de preparación: el metal de la espada y el aura que se carga. */
    private static void windup(ServerPlayer player, boolean light) {
        sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE, 0.9F, light ? 1.5F : 0.7F);
        if (light) {
            sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.9F);
        } else {
            sound(player, SoundEvents.SOUL_ESCAPE, 0.8F, 0.6F);
        }
    }

    /** Momento del golpe: el brazo se balancea para quien mira. */
    private static void strikeSwing(ServerPlayer player) {
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    /** Punto del arco de la espada donde nace un tajo: delante del jugador, a la altura del hombro. */
    private static Vec3 bladeOrigin(ServerPlayer player, float roll) {
        Vec3 dir = player.getLookAngle();
        Vec3 right = new Vec3(-dir.z, 0.0D, dir.x);
        right = right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        double side = -Math.sin(Math.toRadians(roll)) * 0.25D;
        return player.getEyePosition().add(0.0D, -0.32D, 0.0D).add(dir.scale(1.35D)).add(right.scale(side));
    }

    static void fireSlash(ServerPlayer player, int variant, float roll, float scale, float damage, float range, float speed) {
        Vec3 dir = player.getLookAngle();
        Vec3 origin = bladeOrigin(player, roll);
        AuraSlashEntity.fire(player.level(), player, origin, dir, variant, roll, scale, damage, range, speed);
    }

    // ------------------------------------------------------------------ Caballero oscuro

    private static int consumeAura(PlayerSkillState state, long now) {
        int stacks = state.auraExpire >= now ? state.auraStacks : 0;
        state.auraStacks = 0;
        return stacks;
    }

    private static boolean abyssSlash(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        int stacks = consumeAura(state, now(player));
        SwordAnim.ABYSS_SLASH.play(player);
        windup(player, false);
        // El aura se junta en la espada mientras el brazo se echa hacia atrás.
        SkillManager.schedule(5, () -> {
            if (valid(player)) {
                sound(player, SoundEvents.BEACON_POWER_SELECT, 0.7F, 0.5F);
                sound(player, SoundEvents.SOUL_ESCAPE, 0.9F, 0.5F);
            }
        });
        SkillManager.schedule(15, () -> {
            if (!valid(player)) {
                return;
            }
            float damage = (float) (3.0D + 0.9D * weapon(player) + 1.5D * stacks);
            strikeSwing(player);
            fireSlash(player, AuraSlashEntity.DARK, 22.0F, 1.15F + 0.12F * stacks, damage, 30.0F, 1.5F);
            sound(player, SoundEvents.ENDER_DRAGON_FLAP, 1.2F, 0.55F);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.5F);
            sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.9F, 0.6F);
            sound(player, SoundEvents.WITHER_SHOOT, 0.3F, 1.7F);
        });
        return true;
    }

    private static boolean slashFlurry(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        float damage = (float) (2.0D + 0.45D * weapon(player));
        SwordAnim.SLASH_FLURRY.play(player);
        windup(player, false);
        final int[] ticks = {4, 9, 15};
        final float[] rolls = {-25.0F, -30.0F, 90.0F};
        final float[] scales = {0.8F, 0.8F, 1.1F};
        for (int i = 0; i < ticks.length; i++) {
            final int index = i;
            SkillManager.schedule(ticks[i], () -> {
                if (!valid(player)) {
                    return;
                }
                strikeSwing(player);
                fireSlash(player, AuraSlashEntity.DARK, rolls[index], scales[index], damage, 10.0F, 1.2F);
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 0.8F + 0.12F * index);
                sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.5F, 1.2F + 0.1F * index);
            });
        }
        return true;
    }

    private static boolean darkEdge(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        SwordAnim.DARK_EDGE.play(player);
        windup(player, false);
        SkillManager.schedule(8, () -> {
            if (!valid(player)) {
                return;
            }
            state.edgeUntil = now(player) + 160L;
            sound(player, SoundEvents.WITHER_SPAWN, 0.25F, 1.8F);
            sound(player, SoundEvents.SOUL_ESCAPE, 1.0F, 0.7F);
            player.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0D,
                    player.getZ(), 25, 0.4D, 0.8D, 0.4D, 0.05D);
        });
        return true;
    }

    private static boolean abyssCleave(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        int stacks = consumeAura(state, now(player));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 3, false, false, false));
        SwordAnim.ABYSS_CLEAVE.play(player);
        windup(player, false);
        sound(player, SoundEvents.WARDEN_SONIC_CHARGE, 0.8F, 1.0F);
        for (int i = 0; i < 4; i++) {
            SkillManager.schedule(4 + i * 4, () -> {
                if (valid(player)) {
                    player.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.8D,
                            player.getZ(), 8, 0.35D, 0.5D, 0.35D, 0.06D);
                }
            });
        }
        SkillManager.schedule(20, () -> {
            if (!valid(player)) {
                return;
            }
            float damage = (float) (8.0D + 1.6D * weapon(player) + 2.0D * stacks);
            strikeSwing(player);
            fireSlash(player, AuraSlashEntity.DARK, 90.0F, 3.0F, damage, 20.0F, 1.4F);
            sound(player, SoundEvents.WITHER_BREAK_BLOCK, 0.8F, 0.6F);
            sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.5F);
            sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F, 1.6F);
        });
        return true;
    }

    // ------------------------------------------------------------------ Caballero divino

    private static boolean lightStep(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(dir.scale(8.0D)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        double distance = hit.getType() == HitResult.Type.MISS ? 8.0D : Math.max(0.0D, eye.distanceTo(hit.getLocation()) - 0.6D);

        Vec3 destination = null;
        for (double d = distance; d >= 1.0D; d -= 0.5D) {
            Vec3 feet = eye.add(dir.scale(d)).subtract(0.0D, player.getEyeHeight(), 0.0D);
            if (level.noCollision(player, player.getBoundingBox().move(feet.subtract(player.position())))) {
                destination = feet;
                break;
            }
        }
        if (destination == null) {
            return false;
        }

        final Vec3 target = destination;
        SwordAnim.LIGHT_STEP.play(player);
        windup(player, true);
        SkillManager.schedule(4, () -> {
            if (!valid(player)) {
                return;
            }
            Vec3 from = player.position();
            float damage = (float) (3.0D + 0.4D * weapon(player));
            strikeSwing(player);
            damagePath(player, from, target, damage);
            trail(level, from.add(0.0D, 1.0D, 0.0D), target.add(0.0D, 1.0D, 0.0D));
            level.sendParticles(ParticleTypes.FLASH, from.x, from.y + 1.0D, from.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 1.7F);
            player.connection.teleport(target.x, target.y, target.z, player.getYRot(), player.getXRot());
            player.fallDistance = 0.0F;
            level.sendParticles(ParticleTypes.FLASH, target.x, target.y + 1.0D, target.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.7F);
            sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.8F);
        });
        return true;
    }

    private static void damagePath(ServerPlayer player, Vec3 from, Vec3 to, float damage) {
        ServerLevel level = player.serverLevel();
        Set<Integer> hit = new HashSet<>();
        double length = from.distanceTo(to);
        int steps = Math.max(1, Mth.ceil(length / 0.75D));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.lerp(to, i / (double) steps).add(0.0D, 1.0D, 0.0D);
            AABB box = new AABB(point, point).inflate(1.0D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != player && e.isAlive() && !(e instanceof ArmorStand))) {
                if (hit.add(target.getId())) {
                    target.invulnerableTime = 0;
                    target.hurt(player.damageSources().playerAttack(player), damage);
                }
            }
        }
    }

    private static void trail(ServerLevel level, Vec3 from, Vec3 to) {
        double length = from.distanceTo(to);
        int steps = Math.max(2, Mth.ceil(length * 2.0D));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.1D, 0.2D, 0.1D, 0.01D);
        }
    }

    private static boolean lightWave(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        float damage = (float) (2.0D + 0.7D * weapon(player));
        SwordAnim.LIGHT_WAVE.play(player);
        windup(player, true);
        SkillManager.schedule(4, () -> {
            if (valid(player)) {
                sound(player, SoundEvents.BEACON_POWER_SELECT, 0.6F, 1.5F);
            }
        });
        SkillManager.schedule(12, () -> {
            if (!valid(player)) {
                return;
            }
            strikeSwing(player);
            fireSlash(player, AuraSlashEntity.LIGHT, -28.0F, 1.1F, damage, 26.0F, 1.5F);
            sound(player, SoundEvents.ENDER_DRAGON_FLAP, 1.0F, 0.9F);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.4F);
            sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1.3F);
            sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.5F);
        });
        return true;
    }

    private static boolean radiantCounter(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        state.counterUntil = now(player) + 16L;
        SwordAnim.RADIANT_COUNTER.play(player);
        sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE, 1.0F, 1.4F);
        sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.2F);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(),
                18, 0.5D, 0.9D, 0.5D, 0.02D);
        return true;
    }

    /** Se llama desde el evento de ataque cuando el contraataque detecta un golpe cuerpo a cuerpo. */
    static void counterStrike(ServerPlayer player, LivingEntity attacker, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        Vec3 back = attacker.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        back = back.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : back.normalize();
        Vec3 destination = attacker.position().subtract(back.scale(1.6D));
        if (!level.noCollision(player, player.getBoundingBox().move(destination.subtract(player.position())))) {
            destination = player.position();
        }
        float yaw = (float) (Mth.atan2(-(attacker.getX() - destination.x), attacker.getZ() - destination.z) * (180.0D / Math.PI));

        trail(level, player.position().add(0.0D, 1.0D, 0.0D), destination.add(0.0D, 1.0D, 0.0D));
        player.connection.teleport(destination.x, destination.y, destination.z, yaw, 0.0F);
        sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.9F);
        SwordAnim.COUNTER_STRIKE.play(player);
        state.momentum = Math.min(5, (state.momentumExpire >= now(player) ? state.momentum : 0) + 1);
        state.momentumExpire = now(player) + 60L;

        SkillManager.schedule(3, () -> {
            if (!valid(player) || !attacker.isAlive()) {
                return;
            }
            strikeSwing(player);
            attacker.invulnerableTime = 0;
            attacker.hurt(player.damageSources().playerAttack(player), (float) (6.0D + 0.6D * weapon(player)));
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2));
            level.sendParticles(ParticleTypes.FLASH, attacker.getX(), attacker.getY() + 1.0D, attacker.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.3F);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.6F);
        });
    }

    private static boolean flashCombo(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        List<LivingEntity> targets = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(12.0D),
                e -> e != player && e.isAlive() && !(e instanceof ArmorStand) && player.hasLineOfSight(e)));
        if (targets.isEmpty()) {
            return false;
        }
        targets.sort(Comparator.comparingDouble(player::distanceToSqr));
        float damage = (float) (3.0D + 0.5D * weapon(player));
        windup(player, true);
        for (int i = 0; i < 3; i++) {
            final LivingEntity target = targets.get(i % targets.size());
            final int index = i;
            SkillManager.schedule(2 + i * 8, () -> {
                if (!valid(player) || !target.isAlive()) {
                    return;
                }
                blinkBeside(player, target, index);
                SwordAnim.FLASH_STRIKE.play(player);
                SkillManager.schedule(2, () -> {
                    if (!valid(player) || !target.isAlive()) {
                        return;
                    }
                    strikeSwing(player);
                    target.invulnerableTime = 0;
                    target.hurt(player.damageSources().playerAttack(player), damage);
                    level.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1.0D, target.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
                    sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.5F + 0.15F * index);
                    sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.7F, 1.4F);
                });
            });
        }
        return true;
    }

    private static void blinkBeside(ServerPlayer player, LivingEntity target, int index) {
        ServerLevel level = player.serverLevel();
        Vec3 chosen = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = (index * 2.1D + attempt * (Math.PI / 4.0D)) + 0.6D;
            Vec3 candidate = new Vec3(target.getX() + Math.cos(angle) * 1.8D, target.getY(), target.getZ() + Math.sin(angle) * 1.8D);
            if (level.noCollision(player, player.getBoundingBox().move(candidate.subtract(player.position())))) {
                chosen = candidate;
                break;
            }
        }
        if (chosen == null) {
            return;
        }
        float yaw = (float) (Mth.atan2(-(target.getX() - chosen.x), target.getZ() - chosen.z) * (180.0D / Math.PI));
        trail(level, player.position().add(0.0D, 1.0D, 0.0D), chosen.add(0.0D, 1.0D, 0.0D));
        player.connection.teleport(chosen.x, chosen.y, chosen.z, yaw, 0.0F);
        player.fallDistance = 0.0F;
        sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.8F);
    }

    private static boolean celestialBlade(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        if (!armed(player, state)) {
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 21, 3, false, false, false));
        SwordAnim.CELESTIAL_BLADE.play(player);
        windup(player, true);
        sound(player, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.6F);
        for (int i = 0; i < 4; i++) {
            SkillManager.schedule(3 + i * 4, () -> {
                if (valid(player)) {
                    player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.9D,
                            player.getZ(), 10, 0.3D, 0.6D, 0.3D, 0.08D);
                }
            });
        }
        SkillManager.schedule(19, () -> {
            if (!valid(player)) {
                return;
            }
            float damage = (float) (6.0D + 1.8D * weapon(player));
            strikeSwing(player);
            fireSlash(player, AuraSlashEntity.LIGHT, 90.0F, 3.2F, damage, 20.0F, 1.4F);
            sound(player, SoundEvents.TRIDENT_THUNDER, 0.9F, 1.4F);
            sound(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.6F);
            sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.6F);
        });
        return true;
    }

    // ------------------------------------------------------------------ efectos continuos

    /** Se llama cada tick de un jugador con clase: alcance del Filo oscuro y partículas. */
    static void tick(ServerPlayer player, PlayerSystemData data, PlayerSkillState state, long now) {
        boolean edge = data.getSystemClass() == SystemClass.DARK_KNIGHT && state.edgeUntil >= now;
        setReach(player, edge);
        if (edge && player.tickCount % 3 == 0) {
            player.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.9D, player.getZ(),
                    2, 0.35D, 0.6D, 0.35D, 0.01D);
        }
    }

    /** Quita el alcance extra (si el jugador deja de tener la clase mientras estaba activo). */
    static void clearReach(ServerPlayer player) {
        setReach(player, false);
    }

    private static void setReach(ServerPlayer player, boolean enabled) {
        AttributeInstance reach = player.getAttribute(ForgeMod.ENTITY_REACH.get());
        if (reach == null) {
            return;
        }
        boolean has = reach.getModifier(REACH_ID) != null;
        if (enabled && !has) {
            reach.addTransientModifier(new AttributeModifier(REACH_ID, "Heaven&Hell Filo oscuro", 1.5D,
                    AttributeModifier.Operation.ADDITION));
        } else if (!enabled && has) {
            reach.removeModifier(REACH_ID);
        }
    }
}
