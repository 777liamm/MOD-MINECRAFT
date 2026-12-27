package com.heavenhell.client;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.packet.S2CSyncDataPacket;
import com.heavenhell.progression.Progression;
import com.heavenhell.progression.SystemAttribute;

/** Copia local (solo lectura para la UI) de los datos del sistema del jugador; el servidor es la fuente de verdad. */
public final class ClientPlayerData {

    private static AwakeningState state = AwakeningState.NONE;
    private static Faction faction = Faction.NONE;
    private static int stage = 0;
    private static int level = 0;
    private static int xp = 0;
    private static int points = 0;
    private static int[] attributes = new int[SystemAttribute.values().length];
    private static SystemClass systemClass = SystemClass.NONE;
    private static String[] equipped = emptySlots();
    private static int titleRank = 1;
    private static Subclass subclass = Subclass.NONE;
    private static int missionsDone = 0;
    private static java.util.Set<String> learned = java.util.Set.of();
    private static int feats = 0;
    private static int abaddonKills = 0;

    private ClientPlayerData() {
    }

    public static void set(S2CSyncDataPacket msg) {
        state = msg.state;
        faction = msg.faction;
        stage = msg.stage;
        level = msg.level;
        xp = msg.xp;
        points = msg.points;
        int[] copy = new int[SystemAttribute.values().length];
        if (msg.attributes != null) {
            System.arraycopy(msg.attributes, 0, copy, 0, Math.min(copy.length, msg.attributes.length));
        }
        attributes = copy;
        systemClass = msg.systemClass == null ? SystemClass.NONE : msg.systemClass;
        String[] slots = emptySlots();
        if (msg.equipped != null) {
            System.arraycopy(msg.equipped, 0, slots, 0, Math.min(slots.length, msg.equipped.length));
        }
        equipped = slots;
        titleRank = Math.max(1, msg.titleRank);
        missionsDone = msg.missionsDone;
        abaddonKills = msg.abaddonKills;
        subclass = msg.subclass == null ? Subclass.NONE : msg.subclass;
        learned = msg.learned;
        feats = msg.feats;
    }

    public static java.util.Set<String> getLearned() {
        return learned;
    }

    public static int getFeats() {
        return feats;
    }

    public static Subclass getSubclass() {
        return subclass;
    }

    public static int getTitleRank() {
        return titleRank;
    }

    public static int getMissionsDone() {
        return missionsDone;
    }

    public static int getAbaddonKills() {
        return abaddonKills;
    }

    private static String[] emptySlots() {
        String[] slots = new String[PlayerSystemData.SKILL_SLOTS];
        java.util.Arrays.fill(slots, "");
        return slots;
    }

    public static void reset() {
        state = AwakeningState.NONE;
        faction = Faction.NONE;
        stage = 0;
        level = 0;
        xp = 0;
        points = 0;
        attributes = new int[SystemAttribute.values().length];
        systemClass = SystemClass.NONE;
        equipped = emptySlots();
        titleRank = 1;
        missionsDone = 0;
        abaddonKills = 0;
        subclass = Subclass.NONE;
    }

    public static SystemClass getSystemClass() {
        return systemClass;
    }

    public static String getEquipped(int slot) {
        return slot >= 0 && slot < equipped.length ? equipped[slot] : "";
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

    public static int getLevel() {
        return level;
    }

    public static int getXp() {
        return xp;
    }

    public static int getPoints() {
        return points;
    }

    public static int getAttribute(SystemAttribute attribute) {
        return attributes[attribute.ordinal()];
    }

    /** Experiencia necesaria para pasar al siguiente nivel. */
    public static int xpNeeded() {
        return Progression.xpForLevel(Math.max(1, level));
    }

    public static boolean isActive() {
        return state == AwakeningState.CHOSEN && level >= 1;
    }
}
