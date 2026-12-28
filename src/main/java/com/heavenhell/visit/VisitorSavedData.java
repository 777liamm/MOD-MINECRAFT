package com.heavenhell.visit;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.EnumMap;
import java.util.Map;

/** Dónde vive cada Visitante del mundo y cuáles fueron derrotados. */
public class VisitorSavedData extends SavedData {

    private static final String NAME = "heavenhell_visitors";

    /** Lugar donde quedó instalado cada uno. */
    final Map<VisitorKind, BlockPos> homes = new EnumMap<>(VisitorKind.class);
    /** Momento (tiempo del mundo) en que cayó; vuelve un día después. */
    final Map<VisitorKind, Long> fallen = new EnumMap<>(VisitorKind.class);
    /** Sube cada vez que se reinicia el mundo, para retirar a los de la partida anterior. */
    int epoch = 0;

    public static VisitorSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(VisitorSavedData::load, VisitorSavedData::new, NAME);
    }

    public int epoch() {
        return epoch;
    }

    public void setHome(VisitorKind kind, BlockPos pos) {
        homes.put(kind, pos);
        fallen.remove(kind);
        setDirty();
    }

    public void markFallen(VisitorKind kind, long time) {
        fallen.put(kind, time);
        setDirty();
    }

    private static VisitorSavedData load(CompoundTag tag) {
        VisitorSavedData data = new VisitorSavedData();
        data.epoch = tag.getInt("Epoch");
        for (VisitorKind kind : VisitorKind.values()) {
            if (tag.contains("Home_" + kind.name())) {
                data.homes.put(kind, NbtUtils.readBlockPos(tag.getCompound("Home_" + kind.name())));
            }
            if (tag.contains("Fallen_" + kind.name())) {
                data.fallen.put(kind, tag.getLong("Fallen_" + kind.name()));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("Epoch", epoch);
        homes.forEach((kind, pos) -> tag.put("Home_" + kind.name(), NbtUtils.writeBlockPos(pos)));
        fallen.forEach((kind, time) -> tag.putLong("Fallen_" + kind.name(), time));
        return tag;
    }
}
