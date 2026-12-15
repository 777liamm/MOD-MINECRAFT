package com.heavenhell.skill;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.entity.mob.AbaddonEntity;
import com.heavenhell.entity.mob.HeraldEntity;
import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.heavenhell.entity.mob.RiftWatcherEntity;
import com.heavenhell.entity.mob.ShadowSoldierEntity;
import com.heavenhell.entity.mob.StoneCreeperEntity;
import com.heavenhell.progression.SystemAttribute;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * El ejército del Monarca de las sombras. Solo se extraen sombras de monstruos del Otro Mundo (los de este mod) y de
 * los jefes: al morir cerca de un Monarca dejan una sombra flotando unos segundos, y la habilidad Extracción puede
 * convertirla en un soldado. Los jefes dan caballeros, con menos probabilidad de éxito.
 */
final class ShadowArmy {

    private static final int REMNANT_TICKS = 400;
    private static final double REMNANT_RANGE = 12.0D;
    private static final int MAX_REMNANTS = 4;

    private static final class Remnant {
        final ResourceKey<Level> dimension;
        final Vec3 pos;
        final int tier;
        final long expire;

        Remnant(ResourceKey<Level> dimension, Vec3 pos, int tier, long expire) {
            this.dimension = dimension;
            this.pos = pos;
            this.tier = tier;
            this.expire = expire;
        }
    }

    private static final Map<UUID, List<Remnant>> REMNANTS = new HashMap<>();

    private ShadowArmy() {
    }

    /** 0 = no se puede extraer, 1 = débil (soldado), 2 = fuerte (caballero), 3 = jefe (caballero, difícil). */
    private static int tierOf(LivingEntity dead) {
        if (dead instanceof AbaddonEntity || dead instanceof HeraldEntity) {
            return 3;
        }
        if (dead instanceof StoneCreeperEntity) {
            return 2;
        }
        if (dead instanceof RiftLarvaEntity || dead instanceof RiftWatcherEntity) {
            return 1;
        }
        return 0;
    }

    static int maxWeight(PlayerSystemData data) {
        return Math.min(10, 2 + data.getLevel() / 10);
    }

    static int weight(ServerPlayer owner) {
        int w = 0;
        for (ShadowSoldierEntity s : army(owner)) {
            w += s.isKnight() ? 2 : 1;
        }
        return w;
    }

    static List<ShadowSoldierEntity> army(ServerPlayer owner) {
        return owner.serverLevel().getEntitiesOfClass(ShadowSoldierEntity.class, owner.getBoundingBox().inflate(192.0D),
                s -> owner.getUUID().equals(s.getOwnerId()) && s.isAlive());
    }

    /** Un monstruo murió: deja una sombra a cada Monarca cercano. */
    static void onDeath(LivingEntity dead) {
        int tier = tierOf(dead);
        if (tier == 0 || !(dead.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        for (ServerPlayer p : level.players()) {
            PlayerSystemData d = ModCapabilities.get(p);
            if (!SkillManager.isActive(d) || d.getSystemClass() != SystemClass.SHADOW_MONARCH || p.distanceToSqr(dead) > 28.0D * 28.0D) {
                continue;
            }
            List<Remnant> list = REMNANTS.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
            list.add(new Remnant(level.dimension(), dead.position(), tier, now + REMNANT_TICKS));
            while (list.size() > MAX_REMNANTS) {
                list.remove(0);
            }
            p.displayClientMessage(Component.translatable("message.heavenhell.shadow_rises"), true);
            level.playSound(null, dead.getX(), dead.getY(), dead.getZ(), SoundEvents.SOUL_ESCAPE, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.6F);
        }
    }

    /** Partículas de las sombras que esperan y limpieza de las vencidas. */
    static void tick(ServerPlayer player, long now) {
        List<Remnant> list = REMNANTS.get(player.getUUID());
        if (list == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Iterator<Remnant> it = list.iterator();
        while (it.hasNext()) {
            Remnant r = it.next();
            if (now >= r.expire) {
                it.remove();
                continue;
            }
            if (r.dimension == level.dimension() && player.tickCount % 4 == 0) {
                double rise = ((now + r.expire) % 40) / 40.0D;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, r.pos.x, r.pos.y + 0.3D + rise * 1.4D, r.pos.z, 1, 0.25D, 0.1D, 0.25D, 0.01D);
                level.sendParticles(SpellUtil.SHADOW, r.pos.x, r.pos.y + 0.5D, r.pos.z, 2, 0.35D, 0.5D, 0.35D, 0.01D);
            }
        }
    }

    private static Remnant nearest(ServerPlayer player, long now) {
        List<Remnant> list = REMNANTS.get(player.getUUID());
        if (list == null) {
            return null;
        }
        Remnant best = null;
        double bestD = REMNANT_RANGE * REMNANT_RANGE;
        for (Remnant r : list) {
            if (now >= r.expire || r.dimension != player.serverLevel().dimension()) {
                continue;
            }
            double d = r.pos.distanceToSqr(player.position());
            if (d <= bestD) {
                bestD = d;
                best = r;
            }
        }
        return best;
    }

    static boolean extract(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Remnant r = nearest(player, now);
        if (r == null) {
            SkillManager.refuse(player, state, "message.heavenhell.no_shadow");
            return false;
        }
        boolean knight = r.tier >= 2;
        if (weight(player) + (knight ? 2 : 1) > maxWeight(data)) {
            SkillManager.refuse(player, state, "message.heavenhell.army_full");
            return false;
        }
        REMNANTS.get(player.getUUID()).remove(r);
        double chance = Math.min(0.95D, (r.tier == 1 ? 0.65D : r.tier == 2 ? 0.45D : 0.25D)
                + data.getAttribute(SystemAttribute.SPIRIT) * 0.004D);
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 34);
        SpellUtil.sound(player, SoundEvents.WARDEN_EMERGE, 0.6F, 0.6F);
        Vec3 pos = r.pos;
        int ownerLevel = data.getLevel();
        // La mano del Monarca se extiende hacia la sombra: una línea de humo del jugador al lugar.
        for (int i = 0; i < 6; i++) {
            final int step = i;
            SkillManager.schedule(4 + i * 4, () -> {
                if (!SpellUtil.valid(player)) {
                    return;
                }
                Vec3 from = player.position().add(0.0D, 1.1D, 0.0D);
                Vec3 to = pos.add(0.0D, 0.6D, 0.0D);
                SpellUtil.line(level, from, from.lerp(to, (step + 1) / 6.0D), SpellUtil.SHADOW_FINE, 14 + step * 3);
            });
        }
        SkillManager.schedule(30, () -> {
            if (!SpellUtil.valid(player)) {
                return;
            }
            if (player.getRandom().nextDouble() < chance) {
                ShadowSoldierEntity.spawn(player, knight, pos, ownerLevel);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + 0.5D, pos.z, 30, 0.4D, 0.7D, 0.4D, 0.08D);
                SpellUtil.soundAt(level, pos, SoundEvents.WITHER_SPAWN, 0.4F, 1.6F);
                player.displayClientMessage(Component.translatable("message.heavenhell.shadow_extracted"), true);
            } else {
                level.sendParticles(SpellUtil.SHADOW, pos.x, pos.y + 0.8D, pos.z, 30, 0.4D, 0.7D, 0.4D, 0.05D);
                SpellUtil.soundAt(level, pos, SoundEvents.SOUL_ESCAPE, 1.0F, 0.5F);
                player.displayClientMessage(Component.translatable("message.heavenhell.shadow_failed"), true);
            }
        });
        return true;
    }

    static boolean recall(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        List<ShadowSoldierEntity> army = army(player);
        if (army.isEmpty()) {
            SkillManager.refuse(player, state, "message.heavenhell.no_army");
            return false;
        }
        ServerLevel level = player.serverLevel();
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 22);
        SpellUtil.sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.7F, 0.5F);
        int i = 0;
        for (ShadowSoldierEntity s : army) {
            double a = i++ * (Math.PI * 2.0D / army.size());
            Vec3 p = player.position().add(Math.cos(a) * 2.4D, 0.0D, Math.sin(a) * 2.4D);
            level.sendParticles(SpellUtil.SHADOW, s.getX(), s.getY() + 1.0D, s.getZ(), 14, 0.3D, 0.6D, 0.3D, 0.05D);
            s.teleportTo(p.x, player.getY(), p.z);
            s.getNavigation().stop();
            level.sendParticles(SpellUtil.SHADOW, p.x, player.getY() + 1.0D, p.z, 14, 0.3D, 0.6D, 0.3D, 0.05D);
        }
        player.displayClientMessage(Component.translatable("message.heavenhell.shadows_recalled", army.size()), true);
        return true;
    }
}
