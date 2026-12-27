package com.heavenhell.dungeon;

import com.heavenhell.HeavenHellMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Reglas de la dimensión de la grieta: no se rompe ni se construye, y al caer se es expulsado sin perder nada. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class DungeonEvents {

    private DungeonEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            DungeonManager.tick(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DungeonManager.clear();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == DungeonManager.RIFT) {
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth() * 0.5F);
            player.clearFire();
            player.removeAllEffects();
            DungeonManager.leave(player);
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 30, 0));
            player.displayClientMessage(Component.translatable("dungeon.heavenhell.expelled"), false);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == DungeonManager.RIFT
                && !DungeonManager.hasRun(player)
                && !com.heavenhell.quest.HiddenQuests.isActive(player) && !com.heavenhell.trial.Trials.isFighting(player) && !player.isCreative()) {
            DungeonManager.leave(player);
        }
    }

    private static boolean protectedFrom(Object level, Player player) {
        return level instanceof Level l && l.dimension() == DungeonManager.RIFT && (player == null || !player.isCreative());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (protectedFrom(event.getLevel(), event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (protectedFrom(event.getLevel(), event.getEntity() instanceof Player p ? p : null)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().dimension() == DungeonManager.RIFT) {
            event.getAffectedBlocks().clear();
        }
    }
}
