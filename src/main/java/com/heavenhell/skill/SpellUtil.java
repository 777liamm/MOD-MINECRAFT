package com.heavenhell.skill;

import com.heavenhell.data.ModCapabilities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

/** Utilidades compartidas por las clases de magia: objetivos, teletransportes, partículas y sonidos. */
final class SpellUtil {

    static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.22F, 0.16F, 0.34F), 1.3F);
    static final DustParticleOptions SHADOW_FINE = new DustParticleOptions(new Vector3f(0.42F, 0.36F, 0.58F), 0.7F);
    static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.86F, 0.45F), 1.1F);
    static final DustParticleOptions GOLD_FINE = new DustParticleOptions(new Vector3f(1.0F, 0.95F, 0.78F), 0.7F);

    private SpellUtil() {
    }

    static void sound(ServerPlayer player, SoundEvent event, float volume, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, volume, pitch);
    }

    static void soundAt(ServerLevel level, Vec3 at, SoundEvent event, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, event, SoundSource.PLAYERS, volume, pitch);
    }

    static boolean valid(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved();
    }

    /** Las sombras del propio Monarca no son blanco de sus habilidades. */
    static boolean ownShadow(ServerPlayer owner, LivingEntity e) {
        return e instanceof com.heavenhell.entity.mob.ShadowSoldierEntity s && owner.getUUID().equals(s.getOwnerId());
    }

    /** El enemigo más cercano dentro de un cono frente al jugador, con línea de visión. */
    static LivingEntity targetInSight(ServerPlayer player, double range, double minDot) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        AABB area = player.getBoundingBox().inflate(range);
        List<LivingEntity> list = player.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && e.isAlive() && !(e instanceof ArmorStand) && !ownShadow(player, e) && player.hasLineOfSight(e));
        return list.stream()
                .filter(e -> {
                    Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                    return to.length() <= range && to.normalize().dot(look) >= minDot;
                })
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    /** Enemigos (todo ser vivo salvo el lanzador) dentro de un radio. */
    static List<LivingEntity> around(ServerPlayer owner, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        return owner.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && !(e instanceof ArmorStand) && !ownShadow(owner, e)
                        && e.position().add(0.0D, e.getBbHeight() * 0.5D, 0.0D).distanceToSqr(center) <= radius * radius);
    }

    /** Punto libre hacia donde mira el jugador, hasta `distance` bloques; null si no hay lugar. */
    static Vec3 blinkDestination(ServerPlayer player, double distance, double minDistance) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle();
        // Parado y mirando apenas hacia abajo, el destino quedaba bajo tierra y el salto no salía.
        if (player.onGround() && dir.y < 0.0D && dir.y > -0.7D) {
            dir = new Vec3(dir.x, 0.0D, dir.z).normalize();
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(dir.scale(distance)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        double reach = hit.getType() == HitResult.Type.MISS ? distance : Math.max(0.0D, eye.distanceTo(hit.getLocation()) - 0.6D);
        for (double d = reach; d >= minDistance; d -= 0.5D) {
            Vec3 feet = eye.add(dir.scale(d)).subtract(0.0D, player.getEyeHeight(), 0.0D);
            if (level.noCollision(player, player.getBoundingBox().move(feet.subtract(player.position())))) {
                return feet;
            }
        }
        return null;
    }

    /** Magia pagada con vida: nunca te deja con menos de 1 corazón. */
    static boolean payHealth(ServerPlayer player, PlayerSkillState state, float hearts, ParticleOptions particles) {
        float cost = hearts * 2.0F;
        if (player.getHealth() <= cost + 2.0F) {
            SkillManager.refuse(player, state, "message.heavenhell.too_weak");
            return false;
        }
        player.setHealth(player.getHealth() - cost);
        player.serverLevel().sendParticles(particles, player.getX(), player.getY() + 1.2D, player.getZ(), 10, 0.25D, 0.35D, 0.25D, 0.05D);
        return true;
    }

    static void line(ServerLevel level, Vec3 from, Vec3 to, ParticleOptions particles, int steps) {
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            level.sendParticles(particles, p.x, p.y, p.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
        }
    }

    static void ring(ServerLevel level, Vec3 center, double radius, int points, ParticleOptions particles) {
        for (int i = 0; i < points; i++) {
            double a = i * (Math.PI * 2.0D / points);
            level.sendParticles(particles, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    /** ¿Es aliado? Otro jugador de la misma facción. */
    static boolean isAlly(ServerPlayer player, LivingEntity other) {
        return other instanceof ServerPlayer p && p != player
                && ModCapabilities.get(p).getFaction() == ModCapabilities.get(player).getFaction();
    }

    static int light(ServerPlayer player) {
        return player.level().getMaxLocalRawBrightness(player.blockPosition());
    }

    /** Daño de hechizo: ignora el tiempo de invulnerabilidad para que los golpes múltiples cuenten. */
    static boolean hurt(ServerPlayer player, LivingEntity target, float amount) {
        target.invulnerableTime = 0;
        return target.hurt(player.damageSources().indirectMagic(player, player), amount);
    }

    /** Punto del suelo hacia donde mira el jugador (hasta `range` bloques). */
    static Vec3 groundPoint(ServerPlayer player, double range) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 point = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        BlockHitResult down = level.clip(new ClipContext(point.add(0.0D, 0.5D, 0.0D), point.add(0.0D, -8.0D, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return down.getType() == HitResult.Type.MISS ? point : down.getLocation();
    }

    /** Daña a todos los seres a lo largo de un rayo (una vez cada uno). */
    static void ray(ServerPlayer player, Vec3 from, Vec3 dir, double range, double width, float damage, ParticleOptions particles) {
        ServerLevel level = player.serverLevel();
        java.util.Set<Integer> hit = new java.util.HashSet<>();
        Vec3 d = dir.normalize();
        for (double t = 0.0D; t <= range; t += 0.5D) {
            Vec3 p = from.add(d.scale(t));
            if (particles != null) {
                level.sendParticles(particles, p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
            for (LivingEntity e : around(player, p, width)) {
                if (hit.add(e.getId())) {
                    hurt(player, e, damage);
                }
            }
        }
    }
}
