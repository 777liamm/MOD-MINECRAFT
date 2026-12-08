package com.heavenhell.data;

import com.heavenhell.faction.Faction;
import net.minecraft.nbt.CompoundTag;

/**
 * Datos del "Sistema" de cada jugador. Viven en el servidor (capability del jugador),
 * se guardan junto al jugador y se sincronizan al cliente mediante paquetes.
 */
public class PlayerSystemData {

    public enum AwakeningState {
        /** El jugador todavía no tiene acceso a la elección. */
        NONE,
        /** El despertar ocurrió y el jugador puede (o debe) elegir su camino. */
        PENDING,
        /** El jugador ya eligió; la elección es permanente. */
        CHOSEN
    }

    private static final int DATA_VERSION = 1;

    private AwakeningState state = AwakeningState.NONE;
    private Faction faction = Faction.NONE;
    /** 0 = sin sistema, 1 = Despertar, 2 = Iniciado, ... 5 = Trascendencia. */
    private int stage = 0;

    public AwakeningState getState() {
        return state;
    }

    public void setState(AwakeningState state) {
        this.state = state;
    }

    public Faction getFaction() {
        return faction;
    }

    public void setFaction(Faction faction) {
        this.faction = faction;
    }

    public int getStage() {
        return stage;
    }

    public void setStage(int stage) {
        this.stage = stage;
    }

    public void copyFrom(PlayerSystemData other) {
        this.state = other.state;
        this.faction = other.faction;
        this.stage = other.stage;
    }

    public void reset() {
        this.state = AwakeningState.NONE;
        this.faction = Faction.NONE;
        this.stage = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("DataVersion", DATA_VERSION);
        tag.putString("State", state.name());
        tag.putString("Faction", faction.name());
        tag.putInt("Stage", stage);
        return tag;
    }

    public void load(CompoundTag tag) {
        this.state = readEnum(AwakeningState.class, tag.getString("State"), AwakeningState.NONE);
        this.faction = readEnum(Faction.class, tag.getString("Faction"), Faction.NONE);
        this.stage = Math.max(0, tag.getInt("Stage"));

        // Coherencia: sin elección completada no puede haber facción ni etapa.
        if (this.state != AwakeningState.CHOSEN || this.faction == Faction.NONE) {
            if (this.state == AwakeningState.CHOSEN) {
                this.state = AwakeningState.PENDING;
            }
            this.faction = Faction.NONE;
            this.stage = 0;
        }
    }

    private static <E extends Enum<E>> E readEnum(Class<E> type, String name, E fallback) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
