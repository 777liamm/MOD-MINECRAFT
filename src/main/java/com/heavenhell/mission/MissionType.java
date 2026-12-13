package com.heavenhell.mission;

/** Qué pide una misión. El avance se mide siempre como "progreso / objetivo". */
public enum MissionType {
    /** Matar criaturas de la grieta (larvas, vigías, reptadores y la nube de Abadón). */
    KILL_RIFT,
    /** Matar cualquier enemigo hostil. */
    KILL_HOSTILE,
    /** Seguir con vida durante un tiempo: el progreso son los segundos que pasaron; morir es fallar. */
    SURVIVE,
    /** Vencer a Abadón. */
    SLAY_ABADDON;

    public static MissionType byOrdinal(int ordinal) {
        MissionType[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : KILL_RIFT;
    }
}
