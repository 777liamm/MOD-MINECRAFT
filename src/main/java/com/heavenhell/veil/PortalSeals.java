package com.heavenhell.veil;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.config.HHConfig;
import com.heavenhell.data.AwakeningSavedData;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.title.TitleLadder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Desde el despertar, los portales del Overworld están sellados: solo los cruza quien ya tiene peso en el Sistema.
 * Volver nunca está sellado, y en creativo tampoco.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class PortalSeals {

    private static final Map<ServerPlayer, Long> WARNED = new WeakHashMap<>();

    private PortalSeals() {
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()
                || player.level().dimension() != Level.OVERWORLD) {
            return;
        }
        int needed = event.getDimension() == Level.NETHER ? HHConfig.COMMON.netherTitleRank.get()
                : event.getDimension() == Level.END ? HHConfig.COMMON.endTitleRank.get() : 0;
        if (needed <= 1 || AwakeningManager.getPhase(player.server) != AwakeningSavedData.Phase.AWAKENED) {
            return;
        }
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() == PlayerSystemData.AwakeningState.CHOSEN && data.getTitleRank() >= needed) {
            return;
        }
        event.setCanceled(true);
        long now = player.level().getGameTime();
        if (now - WARNED.getOrDefault(player, -200L) < 100L) {
            return;         // el portal reintenta cada tick
        }
        WARNED.put(player, now);
        player.sendSystemMessage(Component.translatable("seal.heavenhell.closed", TitleLadder.level(needed), TitleLadder.missions(needed))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        player.level().playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.get(), SoundSource.PLAYERS, 1.0F, 0.6F);
    }
}
