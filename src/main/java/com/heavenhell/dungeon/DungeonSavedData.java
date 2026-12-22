package com.heavenhell.dungeon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Cuenta las instancias creadas: cada mazmorra usa un terreno nuevo, así nunca quedan restos de otra. */
public class DungeonSavedData extends SavedData {

    private int nextSlot = 1;

    public static DungeonSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(tag -> {
            DungeonSavedData data = new DungeonSavedData();
            data.nextSlot = Math.max(1, tag.getInt("NextSlot"));
            return data;
        }, DungeonSavedData::new, "heavenhell_dungeons");
    }

    public int takeSlot() {
        int slot = nextSlot++;
        setDirty();
        return slot;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("NextSlot", nextSlot);
        return tag;
    }
}
