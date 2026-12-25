package com.heavenhell.veil;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.config.HHConfig;
import com.heavenhell.entity.mob.AbaddonEntity;
import com.heavenhell.entity.mob.HeraldEntity;
import com.heavenhell.entity.mob.ShadowSoldierEntity;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.entity.mob.geo.RiftCreature;
import com.heavenhell.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Velo del Otro Mundo: las criaturas de la grieta no son de este mundo y el acero común apenas las toca.
 * <ul>
 *   <li>Mientras el velo aguanta, los golpes normales hacen una fracción del daño.</li>
 *   <li>La magia (habilidades, hechizos, sombras) hace daño completo y además desgasta el velo.</li>
 *   <li>Las armas del mod canalizan un poco: pegan más que las comunes y también lo desgastan.</li>
 *   <li>Cuando se rompe, la criatura queda expuesta unos segundos: ahí el arma pega con todo.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class Veil {

    private static final String VEIL = "hh_veil";
    private static final String EXPOSED_UNTIL = "hh_veil_open";
    private static final String LAST_HIT = "hh_veil_hit";
    private static final int EXPOSED_TICKS = 120;
    private static final int RECOVER_TICKS = 200;
    private static final float EXPOSED_BONUS = 1.25F;

    /** Tick del ultimo golpe cuerpo a cuerpo de cada jugador (el barrido no avisa por separado). */
    private static final Map<Player, Long> SWINGS = new WeakHashMap<>();

    private Veil() {
    }

    @SubscribeEvent
    public static void onSwing(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide) {
            SWINGS.put(event.getEntity(), event.getEntity().level().getGameTime());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !HHConfig.COMMON.veilEnabled.get() || !hasVeil(target)) {
            return;
        }
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        ServerPlayer player = source.getEntity() instanceof ServerPlayer p ? p : null;
        boolean soldier = direct instanceof ShadowSoldierEntity;
        if (player == null && !soldier) {
            return;         // caidas, lava y peleas entre criaturas no cambian
        }
        boolean melee = player != null && direct == player && !source.is(DamageTypes.INDIRECT_MAGIC) && !source.is(DamageTypes.MAGIC)
                && SWINGS.getOrDefault(player, -1L) == level.getGameTime();
        boolean magic = soldier || (direct == player && !melee) || isModEntity(direct);

        CompoundTag data = target.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLong(EXPOSED_UNTIL)) {
            event.setAmount(event.getAmount() * EXPOSED_BONUS);
            return;
        }
        float max = maxVeil(target);
        // sin golpes durante un rato (o recien pasada la exposicion) el velo vuelve entero
        float veil = !data.contains(VEIL) || data.getFloat(VEIL) <= 0.0F || now - data.getLong(LAST_HIT) > RECOVER_TICKS
                ? max : data.getFloat(VEIL);
        data.putLong(LAST_HIT, now);

        float raw = event.getAmount();
        boolean modWeapon = melee && isModItem(player);
        if (magic) {
            veil -= raw;
        } else {
            double through = HHConfig.COMMON.veilPhysicalDamage.get();
            if (modWeapon) {
                through = Math.min(1.0D, through * 2.5D);
                veil -= raw * 0.5F;
            }
            event.setAmount((float) (raw * through));
        }
        data.putFloat(VEIL, Math.max(0.0F, veil));

        boolean light = target instanceof RiftCreature creature && creature.isLight();
        if (veil <= 0.0F) {
            data.putLong(EXPOSED_UNTIL, now + EXPOSED_TICKS);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false));
            burst(level, target, light ? ModParticles.HOLY_SHARD.get() : ModParticles.UMBRA_SHARD.get(), 14);
            level.playSound(null, target.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.0F, 0.7F);
            tell(player, Component.translatable("veil.heavenhell.broken").withStyle(ChatFormatting.GOLD));
            return;
        }
        if (!magic && !modWeapon) {
            burst(level, target, light ? ModParticles.HOLY_RING.get() : ModParticles.UMBRA_RING.get(), 1);
            level.playSound(null, target.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.7F, 1.5F);
            tell(player, Component.translatable("veil.heavenhell.blocked", bar(veil / max)).withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            tell(player, Component.translatable("veil.heavenhell.state", bar(veil / max)).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** Rompe el velo de golpe (mazo de maná): la criatura queda expuesta. */
    public static void shatter(LivingEntity target) {
        if (!HHConfig.COMMON.veilEnabled.get() || !hasVeil(target) || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        target.getPersistentData().putFloat(VEIL, 0.0F);
        target.getPersistentData().putLong(LAST_HIT, now);
        target.getPersistentData().putLong(EXPOSED_UNTIL, now + EXPOSED_TICKS);
        level.playSound(null, target.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.0F, 0.7F);
    }

    private static boolean hasVeil(LivingEntity e) {
        if (!(e instanceof Enemy) || e instanceof VisitorEntity || e instanceof ShadowSoldierEntity) {
            return false;
        }
        return isModEntity(e);
    }

    private static float maxVeil(LivingEntity e) {
        boolean boss = e instanceof AbaddonEntity || e instanceof HeraldEntity;
        return Math.max(6.0F, e.getMaxHealth() * (boss ? 0.15F : 0.35F));
    }

    private static boolean isModEntity(Entity e) {
        if (e == null) {
            return false;
        }
        var key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return key != null && HeavenHellMod.MODID.equals(key.getNamespace());
    }

    private static boolean isModItem(ServerPlayer player) {
        var key = ForgeRegistries.ITEMS.getKey(player.getMainHandItem().getItem());
        return key != null && HeavenHellMod.MODID.equals(key.getNamespace());
    }

    private static String bar(float fraction) {
        int full = (int) Math.ceil(Math.max(0.0F, Math.min(1.0F, fraction)) * 10);
        return "▮".repeat(full) + "▯".repeat(10 - full);
    }

    private static void tell(ServerPlayer player, Component message) {
        if (player != null) {
            player.displayClientMessage(message, true);
        }
    }

    private static void burst(ServerLevel level, LivingEntity target, SimpleParticleType type, int count) {
        double spread = count > 1 ? target.getBbWidth() * 0.5D : 0.0D;
        level.sendParticles(type, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(), count,
                spread, spread, spread, count > 1 ? 0.12D : 0.0D);
    }
}
