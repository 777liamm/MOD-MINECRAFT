package com.heavenhell.mission;

import com.heavenhell.faction.Faction;
import com.heavenhell.gear.GearRank;

/**
 * Definición de una misión del Sistema.
 *
 * @param faction   {@code Faction.NONE} si la ofrecen a los dos bandos; si no, solo a esa facción
 * @param minStage  etapa mínima del jugador para recibirla
 * @param seconds   tiempo límite
 * @param xp        experiencia del Sistema al completarla
 * @param points    puntos de atributo extra
 * @param gearRank  rango del arma de su clase que entrega (null si no da equipo)
 * @param seal      si entrega un Sello del Abismo
 */
public record Mission(String id, MissionType type, Faction faction, int minStage, int target, int seconds,
                      int xp, int points, GearRank gearRank, boolean seal) {

    public int ticks() {
        return seconds * 20;
    }

    public String titleKey() {
        return "mission.heavenhell." + id;
    }

    public String goalKey() {
        return "mission.heavenhell.goal." + type.name().toLowerCase(java.util.Locale.ROOT);
    }
}
