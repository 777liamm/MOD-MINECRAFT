package com.heavenhell.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Estado global del despertar en este mundo (se guarda con el mundo).
 * <ul>
 *   <li>DORMANT: nadie ha usado todavía la Llave del Despertar.</li>
 *   <li>SEQUENCE: la secuencia dramática está en curso.</li>
 *   <li>AWAKENED: el despertar ocurrió; todo jugador sin elegir puede hacerlo.</li>
 * </ul>
 */
public class AwakeningSavedData extends SavedData {

    public enum Phase {
        DORMANT,
        SEQUENCE,
        AWAKENED
    }

    private static final String NAME = "heavenhell_awakening";

    private Phase phase = Phase.DORMANT;

    public static AwakeningSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(AwakeningSavedData::load, AwakeningSavedData::new, NAME);
    }

    public Phase getPhase() {
        return phase;
    }

    public void setPhase(Phase phase) {
        if (this.phase != phase) {
            this.phase = phase;
            setDirty();
        }
    }

    public static AwakeningSavedData load(CompoundTag tag) {
        AwakeningSavedData data = new AwakeningSavedData();
        try {
            data.phase = Phase.valueOf(tag.getString("Phase"));
        } catch (IllegalArgumentException ex) {
            data.phase = Phase.DORMANT;
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("Phase", phase.name());
        return tag;
    }
}
