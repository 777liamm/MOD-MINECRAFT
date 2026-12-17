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
 * convertirla en un soldado. Los jefes dan caballeros, con menos probabilidad de éxito. Las sombras duran un rato,
 * guardan un puesto y obedecen órdenes: el que pelea es el Monarca, no su ejército.
 */
final class ShadowArmy {

    private static final int REMNANT_TICKS = 400;
    private static final double REMNANT_RANGE = 12.0D;
    private static final int MAX_REMNANTS = 4;

    private static final class Remnant {
        final ResourceKey<Level> dimension;
        final Vec3 pos;
        final int tier;
        final int form;
        final long expire;

        Remnant(ResourceKey<Level> dimension, Vec3 pos, int tier, int form, long expire) {
            this.dimension = dimension;
            this.pos = pos;
            this.tier = tier;
            this.form = form;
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

    /** Qué forma de sombra deja cada monstruo: la silueta depende de lo que era en vida. */
    private static int formOf(LivingEntity dead) {
        if (dead instanceof AbaddonEntity || dead instanceof HeraldEntity) {
            return ShadowSoldierEntity.KNIGHT_FORM;
        }
        if (dead instanceof StoneCreeperEntity) {
            return ShadowSoldierEntity.BRUTE;
        }
        if (dead instanceof RiftWatcherEntity) {
            return ShadowSoldierEntity.WASP;
        }
        if (dead instanceof RiftLarvaEntity) {
            return ShadowSoldierEntity.HOUND;
        }
        return ShadowSoldierEntity.SOLDIER;
    }

    static int maxWeight(PlayerSystemData data) {
        return Math.min(6, 2 + data.getLevel() / 15);
    }

    /** Cuánto dura una sombra: de 45 s a casi 2 min según el nivel. */
    static int lifeTicks(PlayerSystemData data) {
        return 20 * (45 + Math.min(data.getLevel(), 70));
    }

    /** Baja desde `pos` hasta encontrar suelo firme, para que nada quede flotando. */
    static Vec3 snapGround(ServerLevel level, Vec3 pos) {
        net.minecraft.core.BlockPos.MutableBlockPos bp = new net.minecraft.core.BlockPos.MutableBlockPos(pos.x, Math.floor(pos.y) + 1, pos.z);
        for (int i = 0; i < 24; i++) {
            if (!level.getBlockState(bp.below()).getCollisionShape(level, bp.below()).isEmpty()) {
                return new Vec3(pos.x, bp.getY(), pos.z);
            }
            bp.move(0, -1, 0);
        }
        return pos;
    }

    static int weight(ServerPlayer owner) {
        int w = 0;
        for (ShadowSoldierEntity s : army(owner)) {
            w += s.weightCost();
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
            list.add(new Remnant(level.dimension(), dead.position(), tier, formOf(dead), now + REMNANT_TICKS));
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
        int form = r.form;
        if (weight(player) + ShadowSoldierEntity.costOf(form) > maxWeight(data)) {
            SkillManager.refuse(player, state, "message.heavenhell.army_full");
            return false;
        }
        REMNANTS.get(player.getUUID()).remove(r);
        double chance = Math.min(0.95D, (r.tier == 1 ? 0.65D : r.tier == 2 ? 0.45D : 0.25D)
                + data.getAttribute(SystemAttribute.SPIRIT) * 0.004D);
        SwordAnim.CAST_GROUND.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 34);
        SpellUtil.sound(player, SoundEvents.WARDEN_EMERGE, 0.6F, 0.6F);
        Vec3 pos = snapGround(level, r.pos);
        int ownerLevel = data.getLevel();
        // El sello, los zarcillos y la silueta que se condensa: dura hasta que la sombra se alza.
        float rw = form == ShadowSoldierEntity.BRUTE ? 1.5F : form == ShadowSoldierEntity.KNIGHT_FORM ? 1.2F : 1.0F;
        com.heavenhell.entity.ShadowRiteEntity.spawn(level, pos, com.heavenhell.entity.ShadowRiteEntity.RITUAL, 38, 1.9F, rw, null);
        int life = lifeTicks(data);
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
                ShadowSoldierEntity.spawn(player, form, pos, ownerLevel, life);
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

    /** Marca al enemigo que mirás para que las sombras lo ataquen, o, si mirás un lugar, les cambia el puesto a ese punto. */
    static boolean recall(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        List<ShadowSoldierEntity> army = army(player);
        if (army.isEmpty()) {
            SkillManager.refuse(player, state, "message.heavenhell.no_army");
            return false;
        }
        ServerLevel level = player.serverLevel();
        LivingEntity target = lookTarget(player, 32.0D);
        SwordAnim.CAST_HOLD.play(player);
        SwordAnim.glyph(player, SpellSchool.SHADOW, 16);
        if (target != null) {
            for (ShadowSoldierEntity s : army) {
                s.designate(target);
            }
            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 100, 0, false, false));
            SpellUtil.sound(player, SoundEvents.WITHER_AMBIENT, 0.5F, 1.5F);
            level.sendParticles(SpellUtil.SHADOW, target.getX(), target.getY() + target.getBbHeight() + 0.4D, target.getZ(), 16, 0.3D, 0.2D, 0.3D, 0.03D);
            player.displayClientMessage(Component.translatable("message.heavenhell.shadows_attack", army.size()), true);
            return true;
        }
        net.minecraft.world.phys.BlockHitResult hit = level.clip(new net.minecraft.world.level.ClipContext(player.getEyePosition(),
                player.getEyePosition().add(player.getLookAngle().scale(40.0D)), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            SkillManager.refuse(player, state, "message.heavenhell.no_room");
            return false;
        }
        Vec3 spot = snapGround(level, hit.getLocation().add(0.0D, 0.5D, 0.0D));
        int i = 0;
        for (ShadowSoldierEntity s : army) {
            double a = i++ * (Math.PI * 2.0D / army.size());
            Vec3 post = spot.add(Math.cos(a) * 1.8D, 0.0D, Math.sin(a) * 1.8D);
            s.setPost(post);
            s.getNavigation().moveTo(post.x, post.y, post.z, 1.2D);
        }
        for (int k = 0; k < 20; k++) {
            double a = k * (Math.PI * 2.0D / 20.0D);
            level.sendParticles(SpellUtil.SHADOW, spot.x + Math.cos(a) * 1.8D, spot.y + 0.1D, spot.z + Math.sin(a) * 1.8D, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
        SpellUtil.soundAt(level, spot, SoundEvents.WITHER_AMBIENT, 0.4F, 1.2F);
        player.displayClientMessage(Component.translatable("message.heavenhell.shadows_post", army.size()), true);
        return true;
    }

    /** Enemigo más cercano a la mira (nunca una de tus sombras). */
    private static LivingEntity lookTarget(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        LivingEntity best = null;
        double bestDot = 0.95D;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e != player && e.isAlive() && !(e instanceof ShadowSoldierEntity) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > range || !player.hasLineOfSight(e)) {
                continue;
            }
            double dot = to.normalize().dot(look);
            if (dot > bestDot) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    /** Intercambiás de lugar con la sombra que mirás; donde estabas estalla en un pulso que daña y frena a los que rodeabas. */
    static boolean swap(ServerPlayer player, PlayerSystemData data, PlayerSkillState state) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        ShadowSoldierEntity pick = null;
        double bestDot = 0.9D;
        for (ShadowSoldierEntity s : army(player)) {
            Vec3 to = s.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > 40.0D) {
                continue;
            }
            double dot = to.normalize().dot(look);
            if (dot > bestDot) {
                bestDot = dot;
                pick = s;
            }
        }
        if (pick == null) {
            SkillManager.refuse(player, state, "message.heavenhell.no_swap_target");
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 a = player.position();
        Vec3 b = pick.position();
        float dmg = (float) (4.0D + data.getAttribute(SystemAttribute.SPIRIT) * 0.08D);
        for (LivingEntity e : SpellUtil.around(player, a.add(0.0D, 1.0D, 0.0D), 3.4D)) {
            if (e instanceof ShadowSoldierEntity) {
                continue;
            }
            SpellUtil.hurt(player, e, dmg);
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
        }
        SwordAnim.CAST_LEAP.play(player);
        com.heavenhell.entity.ShadowRiteEntity.spawn(level, a, com.heavenhell.entity.ShadowRiteEntity.STEP, 16, 1.8F, 1.0F, b.subtract(a));
        SpellUtil.sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.9F, 0.5F);
        player.teleportTo(level, b.x, b.y, b.z, player.getYRot(), player.getXRot());
        pick.teleportTo(a.x, a.y, a.z);
        pick.setPost(a);
        pick.getNavigation().stop();
        SpellUtil.soundAt(level, b, SoundEvents.ENDERMAN_TELEPORT, 0.9F, 0.8F);
        return true;
    }
}
