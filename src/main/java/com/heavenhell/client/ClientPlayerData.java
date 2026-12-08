package com.heavenhell.client;

import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;

/** Copia local (solo lectura para la UI) de los datos del sistema del jugador; el servidor es la fuente de verdad. */
public final class ClientPlayerData {

    private static AwakeningState state = AwakeningState.NONE;
    private static Faction faction = Faction.NONE;
    private static int stage = 0;

    private ClientPlayerData() {
    }

    public static void set(AwakeningState newState, Faction newFaction, int newStage) {
        state = newState;
        faction = newFaction;
        stage = newStage;
    }

    public static void reset() {
        set(AwakeningState.NONE, Faction.NONE, 0);
    }

    public static AwakeningState getState() {
        return state;
    }

    public static Faction getFaction() {
        return faction;
    }

    public static int getStage() {
        return stage;
    }
}
