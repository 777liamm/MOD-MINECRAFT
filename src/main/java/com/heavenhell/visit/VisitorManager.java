package com.heavenhell.visit;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.data.AwakeningSavedData;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Los Visitantes están en el mundo desde que se abre la grieta: la Luz hacia el este y la Oscuridad hacia el oeste
 * del lugar donde ocurrió. Si uno cae, vuelve al día siguiente.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class VisitorManager {

    private static final int DISTANCE = 32;
    private static final long RETURN_TICKS = 24000L;
    private static final long GUESTS = java.util.Arrays.stream(VisitorKind.values()).filter(k -> !k.isResident()).count();

    private VisitorManager() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = event.getServer();
        if (event.phase != TickEvent.Phase.END || server.getTickCount() % 40 != 0) {
            return;
        }
        VisitorSavedData data = VisitorSavedData.get(server);
        if (AwakeningSavedData.get(server).getPhase() != AwakeningSavedData.Phase.AWAKENED) {
            if (!data.homes.isEmpty()) {
                data.homes.clear();
                data.fallen.clear();
                data.epoch++;
                data.setDirty();
            }
            return;
        }
        ServerLevel level = server.overworld();
        if (data.homes.keySet().stream().filter(kind -> !kind.isResident()).count() < GUESTS) {
            settle(level, data);
        }
        for (VisitorKind kind : VisitorKind.values()) {
            Long when = data.fallen.get(kind);
            BlockPos home = data.homes.get(kind);
            if (when != null && home != null && level.getGameTime() - when >= RETURN_TICKS && level.isLoaded(home)
                    && spawn(level, kind, home, data.epoch) != null) {
                data.fallen.remove(kind);
                data.setDirty();
            }
        }
    }

    /** Instala a los que falten alrededor del primer jugador que esté en el mundo principal. */
    private static void settle(ServerLevel level, VisitorSavedData data) {
        if (level.players().isEmpty()) {
            return;
        }
        BlockPos anchor = level.players().get(0).blockPosition();
        for (VisitorKind kind : VisitorKind.values()) {
            if (kind.isResident() || data.homes.containsKey(kind)) {
                continue;
            }
            int x = anchor.getX() + (kind.faction() == Faction.LIGHT ? DISTANCE : -DISTANCE);
            int z = anchor.getZ() + (kind.ordinal() % 2 == 0 ? -5 : 5);
            VisitorEntity visitor = spawnNear(level, kind, x, z, data.epoch);
            if (visitor != null) {
                data.homes.put(kind, visitor.blockPosition());
                data.setDirty();
            }
        }
    }

    /** Busca suelo firme cerca de (x, z). Devuelve null si la zona todavía no está cargada o no hay lugar. */
    private static VisitorEntity spawnNear(ServerLevel level, VisitorKind kind, int x, int z, int epoch) {
        for (int r = 0; r <= 8; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !level.isLoaded(new BlockPos(x + dx, 64, z + dz))) {
                        continue;
                    }
                    BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x + dx, 0, z + dz));
                    if (!level.getFluidState(pos.below()).isEmpty()) {
                        continue;
                    }
                    VisitorEntity visitor = spawn(level, kind, pos, epoch);
                    if (visitor != null) {
                        return visitor;
                    }
                }
            }
        }
        return null;
    }

    /** Coloca un Visitante en esa posición; epoch -1 es uno puesto a mano (huevo o comando). */
    public static VisitorEntity spawn(ServerLevel level, VisitorKind kind, BlockPos pos, int epoch) {
        VisitorEntity visitor = ModEntities.VISITOR.get().create(level);
        if (visitor == null) {
            return null;
        }
        visitor.setKind(kind);
        visitor.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(visitor)) {
            return null;
        }
        visitor.settle(pos, epoch);
        level.addFreshEntity(visitor);
        return visitor;
    }

    /** Uno de los Visitantes de ese bando al azar (sin bando: cualquiera). */
    public static VisitorKind randomFor(ServerPlayer player, Faction faction) {
        List<VisitorKind> options = new ArrayList<>();
        for (VisitorKind kind : VisitorKind.values()) {
            if (!kind.isResident() && (faction == Faction.NONE || kind.faction() == faction)) {
                options.add(kind);
            }
        }
        return options.get(player.getRandom().nextInt(options.size()));
    }

    /** Para el comando: lo hace aparecer dos bloques delante del jugador. */
    public static boolean visit(ServerPlayer player, VisitorKind kind) {
        BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
        return spawn(player.serverLevel(), kind, pos, -1) != null;
    }
}
