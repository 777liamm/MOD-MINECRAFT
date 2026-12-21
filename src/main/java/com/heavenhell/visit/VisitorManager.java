package com.heavenhell.visit;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Decide cuándo aparece un Visitante cerca de un jugador: los de su bando, la Oscuridad de noche y la Luz de día. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class VisitorManager {

    private static final int FIRST_SECONDS = 150;
    private static final int MIN_SECONDS = 600;
    private static final int RANGE_SECONDS = 300;

    private static final Map<UUID, Integer> WAIT = new HashMap<>();

    private VisitorManager() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        PlayerSystemData data = ModCapabilities.get(player);
        ServerLevel level = player.serverLevel();
        if (data.getState() != AwakeningState.CHOSEN || data.getFaction() == Faction.NONE || data.getLevel() < 1
                || level.dimension() != Level.OVERWORLD || level.isNight() != (data.getFaction() == Faction.DARKNESS) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        int left = WAIT.getOrDefault(player.getUUID(), FIRST_SECONDS) - 1;
        if (left <= 0) {
            boolean near = !level.getEntitiesOfClass(VisitorEntity.class, player.getBoundingBox().inflate(96.0D)).isEmpty();
            if (!near && visit(player, randomFor(player, data.getFaction()))) {
                left = MIN_SECONDS + player.getRandom().nextInt(RANGE_SECONDS);
            } else {
                left = 30;
            }
        }
        WAIT.put(player.getUUID(), left);
    }

    /** Uno de los Visitantes de ese bando al azar (sin bando: cualquiera). */
    public static VisitorKind randomFor(ServerPlayer player, Faction faction) {
        List<VisitorKind> options = new ArrayList<>();
        for (VisitorKind kind : VisitorKind.values()) {
            if (faction == Faction.NONE || kind.faction() == faction) {
                options.add(kind);
            }
        }
        return options.get(player.getRandom().nextInt(options.size()));
    }

    /** Hace aparecer una visitante a unos pasos, sobre el suelo. Devuelve false si no hay lugar. */
    public static boolean visit(ServerPlayer player, VisitorKind kind) {
        ServerLevel level = player.serverLevel();
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2.0D;
            double dist = 7.0D + player.getRandom().nextDouble() * 6.0D;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (Math.abs(pos.getY() - player.getY()) > 8.0D || !level.getFluidState(pos.below()).isEmpty()) {
                continue;
            }
            VisitorEntity visitor = ModEntities.VISITOR.get().create(level);
            if (visitor == null) {
                return false;
            }
            visitor.setKind(kind);
            float yaw = (float) (Math.toDegrees(Math.atan2(player.getZ() - z, player.getX() - x)) - 90.0D);
            visitor.moveTo(x + 0.5D, pos.getY(), z + 0.5D, yaw, 0.0F);
            visitor.setYHeadRot(yaw);
            if (!level.noCollision(visitor)) {
                continue;
            }
            level.addFreshEntity(visitor);
            level.playSound(null, pos, SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.NEUTRAL, 1.0F, 0.7F);
            int style = kind.faction() == Faction.LIGHT ? NotificationStyle.LIGHT : NotificationStyle.DARK;
            ModNetwork.sendTo(player, new S2CNotificationPacket(style,
                    "visitor.heavenhell.arrival.title", "visitor.heavenhell.arrival.body"));
            return true;
        }
        return false;
    }
}
