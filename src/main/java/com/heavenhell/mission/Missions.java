package com.heavenhell.mission;

import com.heavenhell.faction.Faction;
import com.heavenhell.gear.GearRank;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Catálogo de misiones. Las comunes las reciben los dos bandos y cada facción tiene las suyas. */
public final class Missions {

    private static final List<Mission> ALL = new ArrayList<>();

    static {
        // --- comunes a los dos bandos
        add(new Mission("rift_cull", MissionType.KILL_RIFT, Faction.NONE, 1, 8, 300, 120, 0, GearRank.F, false));
        add(new Mission("hostile_hunt", MissionType.KILL_HOSTILE, Faction.NONE, 1, 15, 420, 150, 0, null, false));
        add(new Mission("endure", MissionType.SURVIVE, Faction.NONE, 1, 240, 240, 110, 0, null, false));
        add(new Mission("rift_swarm", MissionType.KILL_RIFT, Faction.NONE, 2, 20, 480, 420, 1, GearRank.E, true));
        add(new Mission("great_hunt", MissionType.KILL_HOSTILE, Faction.NONE, 3, 40, 720, 900, 1, GearRank.D, false));
        add(new Mission("abaddon_trial", MissionType.SLAY_ABADDON, Faction.NONE, 3, 1, 1800, 2400, 3, GearRank.C, false));
        // --- Oscuridad: avance y conquista
        add(new Mission("dark_advance", MissionType.KILL_HOSTILE, Faction.DARKNESS, 1, 25, 480, 300, 0, GearRank.F, false));
        add(new Mission("dark_conquest", MissionType.KILL_RIFT, Faction.DARKNESS, 2, 14, 420, 450, 1, GearRank.E, false));
        // --- Luz: defensa y purga
        add(new Mission("light_defense", MissionType.SURVIVE, Faction.LIGHT, 1, 300, 300, 300, 0, GearRank.F, false));
        add(new Mission("light_purge", MissionType.KILL_RIFT, Faction.LIGHT, 2, 14, 420, 450, 1, GearRank.E, false));
    }

    private Missions() {
    }

    private static void add(Mission mission) {
        ALL.add(mission);
    }

    public static List<Mission> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static Mission byId(String id) {
        for (Mission mission : ALL) {
            if (mission.id().equals(id)) {
                return mission;
            }
        }
        return null;
    }

    /** Misiones que le pueden tocar a alguien de esta facción y etapa. */
    public static List<Mission> eligible(Faction faction, int stage) {
        List<Mission> list = new ArrayList<>();
        for (Mission mission : ALL) {
            if (stage >= mission.minStage() && (mission.faction() == Faction.NONE || mission.faction() == faction)) {
                list.add(mission);
            }
        }
        return list;
    }
}
