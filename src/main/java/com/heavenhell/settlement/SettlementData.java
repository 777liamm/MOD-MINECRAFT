package com.heavenhell.settlement;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.EnumMap;
import java.util.Map;

/** Dónde quedó (o va a quedar) cada asentamiento. */
public class SettlementData extends SavedData {

    private static final String NAME = "heavenhell_settlements";

    /** Punto de la grieta: desde acá se miden las distancias. */
    BlockPos anchor;
    /** Centro a la altura del piso de los que ya se levantaron. */
    final Map<SettlementType, BlockPos> built = new EnumMap<>(SettlementType.class);

    public static SettlementData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SettlementData::load, SettlementData::new, NAME);
    }

    public BlockPos anchor() {
        return anchor;
    }

    /** Lugar del asentamiento: el real si ya está, o el previsto (con y = 0). Null antes del despertar. */
    public BlockPos where(SettlementType type) {
        BlockPos pos = built.get(type);
        if (pos != null || anchor == null) {
            return pos;
        }
        return new BlockPos(anchor.getX() + type.dx, 0, anchor.getZ() + type.dz);
    }

    public boolean isBuilt(SettlementType type) {
        return built.containsKey(type);
    }

    private static SettlementData load(CompoundTag tag) {
        SettlementData data = new SettlementData();
        if (tag.contains("Anchor")) {
            data.anchor = NbtUtils.readBlockPos(tag.getCompound("Anchor"));
        }
        for (SettlementType type : SettlementType.values()) {
            if (tag.contains(type.name())) {
                data.built.put(type, NbtUtils.readBlockPos(tag.getCompound(type.name())));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (anchor != null) {
            tag.put("Anchor", NbtUtils.writeBlockPos(anchor));
        }
        built.forEach((type, pos) -> tag.put(type.name(), NbtUtils.writeBlockPos(pos)));
        return tag;
    }
}
