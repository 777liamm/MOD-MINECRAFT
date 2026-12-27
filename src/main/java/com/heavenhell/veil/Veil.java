package com.heavenhell.veil;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.config.HHConfig;
import com.heavenhell.entity.mob.ShadowSoldierEntity;
import com.heavenhell.entity.mob.VisitorEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
 * Las criaturas del Otro Mundo aguantan el acero común: un golpe sin maná (puño, espada o flecha de este mundo)
 * les hace menos daño. Con magia o con armas del mod se pega completo. Sin barras, avisos ni escudos.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class Veil {

    /** Tick del último golpe cuerpo a cuerpo de cada jugador, para distinguirlo de un hechizo. */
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
        if (target.level().isClientSide || !HHConfig.COMMON.veilEnabled.get() || !fromOtherWorld(target)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || isMod(source.getDirectEntity())) {
            return;         // criaturas, caídas, lava y proyectiles del mod no cambian
        }
        boolean melee = source.getDirectEntity() == player && !source.is(DamageTypes.INDIRECT_MAGIC) && !source.is(DamageTypes.MAGIC)
                && SWINGS.getOrDefault(player, -1L) == player.level().getGameTime();
        boolean magic = source.getDirectEntity() == player && !melee
                || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC);
        var item = ForgeRegistries.ITEMS.getKey(player.getMainHandItem().getItem());
        boolean manaWeapon = item != null && HeavenHellMod.MODID.equals(item.getNamespace())
                || com.heavenhell.gear.ManaCrystals.rankOf(player.getMainHandItem()) != null;
        if (!magic && !manaWeapon) {
            event.setAmount((float) (event.getAmount() * HHConfig.COMMON.veilPhysicalDamage.get()));
        }
    }

    private static boolean fromOtherWorld(LivingEntity e) {
        return e instanceof Enemy && !(e instanceof VisitorEntity) && !(e instanceof ShadowSoldierEntity) && isMod(e);
    }

    private static boolean isMod(net.minecraft.world.entity.Entity e) {
        if (e == null) {
            return false;
        }
        var key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return key != null && HeavenHellMod.MODID.equals(key.getNamespace());
    }
}
