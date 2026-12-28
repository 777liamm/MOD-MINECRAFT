package com.heavenhell.settlement;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.data.AwakeningSavedData;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Tras el despertar, los del Otro Mundo levantan sus asentamientos. Se generan de a un chunk cada medio segundo
 * para no trabar el juego, y cuando el terreno de uno está listo se construye entero.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class SettlementManager {

    private static final int START_DELAY = 600;
    private static final String TOLD = "heavenhell_told_home";

    private static final Deque<ChunkPos> PENDING = new ArrayDeque<>();
    private static SettlementType current;
    private static int waiting;

    private SettlementManager() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
        current = null;
        waiting = 0;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = event.getServer();
        if (event.phase != TickEvent.Phase.END || server.getTickCount() % 10 != 0) {
            return;
        }
        SettlementData data = SettlementData.get(server);
        ServerLevel level = server.overworld();
        if (AwakeningSavedData.get(server).getPhase() != AwakeningSavedData.Phase.AWAKENED) {
            // reinicio del mundo: lo construido queda, pero la próxima grieta levanta todo de nuevo
            if (data.anchor != null) {
                data.anchor = null;
                data.built.clear();
                data.setDirty();
                PENDING.clear();
                current = null;
                waiting = 0;
                server.getPlayerList().getPlayers().forEach(p -> p.getPersistentData().remove(TOLD));
            }
            return;
        }
        if (data.anchor == null) {
            if (level.players().isEmpty()) {
                return;
            }
            data.anchor = level.players().get(0).blockPosition();
            data.setDirty();
        }
        if (server.getTickCount() % 40 == 0) {
            tellHome(server, data);
        }
        if (waiting < START_DELAY) {
            waiting += 10;
            return;
        }
        step(level, data);
    }

    private static void step(ServerLevel level, SettlementData data) {
        if (current == null) {
            for (SettlementType type : SettlementType.values()) {
                if (!data.isBuilt(type)) {
                    queue(level, data, type);
                    return;
                }
            }
            return;
        }
        ChunkPos next = PENDING.poll();
        if (next != null) {
            level.getChunk(next.x, next.z);
            return;
        }
        finish(level, data, current);
        current = null;
    }

    private static void queue(ServerLevel level, SettlementData data, SettlementType type) {
        StructureTemplate template = SettlementBuilder.template(level, type).orElse(null);
        if (template == null) {
            HeavenHellMod.LOGGER.error("Falta la plantilla {}", type.template);
            data.built.put(type, data.where(type));
            data.setDirty();
            return;
        }
        BlockPos center = data.where(type);
        int rx = template.getSize().getX() / 2 + 4;
        int rz = template.getSize().getZ() / 2 + 4;
        for (int x = (center.getX() - rx) >> 4; x <= (center.getX() + rx) >> 4; x++) {
            for (int z = (center.getZ() - rz) >> 4; z <= (center.getZ() + rz) >> 4; z++) {
                PENDING.add(new ChunkPos(x, z));
            }
        }
        current = type;
    }

    /** Levanta ya mismo un asentamiento en su lugar previsto (también lo usan las pruebas). */
    public static BlockPos finish(ServerLevel level, SettlementData data, SettlementType type) {
        BlockPos planned = data.where(type);
        StructureTemplate template = SettlementBuilder.template(level, type).orElseThrow();
        int y = SettlementBuilder.groundLevel(level, planned.getX(), planned.getZ(), template.getSize());
        BlockPos center = new BlockPos(planned.getX(), y, planned.getZ());
        SettlementBuilder.build(level, type, center);
        data.built.put(type, center);
        data.setDirty();
        return center;
    }

    /** A cada jugador con bando se le marca, una sola vez, dónde está su capital. */
    private static void tellHome(MinecraftServer server, SettlementData data) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerSystemData system = ModCapabilities.get(player);
            if (system.getState() != AwakeningState.CHOSEN || player.getPersistentData().getBoolean(TOLD)) {
                continue;
            }
            SettlementType home = system.getFaction() == Faction.LIGHT ? SettlementType.SANTUARIO
                    : system.getFaction() == Faction.DARKNESS ? SettlementType.BASTION : null;
            if (home == null || !data.isBuilt(home)) {
                continue;
            }
            BlockPos pos = data.where(home);
            player.getPersistentData().putBoolean(TOLD, true);
            ModNetwork.sendTo(player, new S2CNotificationPacket(
                    home.faction == Faction.LIGHT ? NotificationStyle.LIGHT : NotificationStyle.DARK,
                    "settlement.heavenhell." + home.template, "settlement.heavenhell.where",
                    pos.getX() + ", " + pos.getZ()));
        }
    }
}
