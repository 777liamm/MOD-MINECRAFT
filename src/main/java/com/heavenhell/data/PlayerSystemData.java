package com.heavenhell.data;

import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.faction.Faction;
import com.heavenhell.progression.Progression;
import com.heavenhell.progression.SystemAttribute;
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

    private static final int DATA_VERSION = 3;
    public static final int SKILL_SLOTS = 6;

    private AwakeningState state = AwakeningState.NONE;
    private Faction faction = Faction.NONE;
    /** 0 = sin sistema, 1 = Despertar, 2 = Iniciado, ... 5 = Trascendencia. */
    private int stage = 0;
    private int level = 0;
    private int xp = 0;
    private int points = 0;
    private final int[] attributes = new int[SystemAttribute.values().length];
    private SystemClass systemClass = SystemClass.NONE;
    private final String[] equipped = new String[SKILL_SLOTS];
    private Subclass subclass = Subclass.NONE;
    /** Habilidades aprendidas leyendo, y dominio ganado peleando. */
    private final java.util.Set<String> learned = new java.util.LinkedHashSet<>();
    private int feats = 0;
    /** Almas del Devoraalmas por grado: 0 bajo, 1 medio, 2 alto. */
    private final int[] souls = new int[3];
    /** Misión activa del Sistema (vacío si no hay), su avance, ticks restantes y ticks hasta la próxima oferta. */
    private String missionId = "";
    private int missionProgress = 0;
    private int missionTicksLeft = 0;
    private int missionDay = 0;
    private int missionsDone = 0;
    private int trial = 0;
    private String lastMissionId = "";
    private int titleRank = 1;
    private int abaddonKills = 0;

    public PlayerSystemData() {
        java.util.Arrays.fill(equipped, "");
    }

    public SystemClass getSystemClass() {
        return systemClass;
    }

    public void setSystemClass(SystemClass systemClass) {
        this.systemClass = systemClass == null ? SystemClass.NONE : systemClass;
        if (subclass.getParent() != this.systemClass) {
            subclass = Subclass.NONE;
        }
    }

    public java.util.Set<String> getLearned() {
        return learned;
    }

    public int getFeats() {
        return feats;
    }

    public void setFeats(int value) {
        this.feats = Math.max(0, value);
    }

    public Subclass getSubclass() {
        return subclass;
    }

    public void setSubclass(Subclass subclass) {
        this.subclass = subclass == null || subclass.getParent() != systemClass ? Subclass.NONE : subclass;
    }

    public String getEquipped(int slot) {
        return slot >= 0 && slot < SKILL_SLOTS ? equipped[slot] : "";
    }

    public void setEquipped(int slot, String skillId) {
        if (slot >= 0 && slot < SKILL_SLOTS) {
            equipped[slot] = skillId == null ? "" : skillId;
        }
    }

    public int getTitleRank() {
        return Math.max(1, titleRank);
    }

    public void setTitleRank(int rank) {
        this.titleRank = Math.max(1, rank);
    }

    public int getAbaddonKills() {
        return abaddonKills;
    }

    public void setAbaddonKills(int kills) {
        this.abaddonKills = Math.max(0, kills);
    }

    public String getMissionId() {
        return missionId;
    }

    public int getMissionProgress() {
        return missionProgress;
    }

    public int getMissionTicksLeft() {
        return missionTicksLeft;
    }

    /** Día de Minecraft (+1) en el que ya se repartió la misión diaria; 0 = todavía ninguno. */
    public int getMissionDay() {
        return missionDay;
    }

    /** Juicios superados (0 a 4). */
    public int getTrial() {
        return trial;
    }

    public void setTrial(int value) {
        this.trial = Math.max(0, Math.min(4, value));
    }

    public int getMissionsDone() {
        return missionsDone;
    }

    public String getLastMissionId() {
        return lastMissionId;
    }

    public void setMission(String id, int progress, int ticksLeft) {
        this.missionId = id == null ? "" : id;
        this.missionProgress = Math.max(0, progress);
        this.missionTicksLeft = Math.max(0, ticksLeft);
    }

    public void setMissionProgress(int progress) {
        this.missionProgress = Math.max(0, progress);
    }

    public void setMissionTicksLeft(int ticks) {
        this.missionTicksLeft = Math.max(0, ticks);
    }

    public void setMissionDay(int day) {
        this.missionDay = Math.max(0, day);
    }

    /** Una misión oculta cumplida también cuenta para los títulos. */
    public void addMissionDone() {
        this.missionsDone++;
    }

    public void finishMission(boolean success) {
        if (success) {
            this.missionsDone++;
        }
        this.lastMissionId = this.missionId;
        this.missionId = "";
        this.missionProgress = 0;
        this.missionTicksLeft = 0;
    }

    public int getSouls(int grade) {
        return grade >= 0 && grade < souls.length ? souls[grade] : 0;
    }

    public void setSouls(int grade, int amount) {
        if (grade >= 0 && grade < souls.length) {
            souls[grade] = Math.max(0, amount);
        }
    }

    public String[] getEquippedCopy() {
        return equipped.clone();
    }

    public void clearEquipped() {
        java.util.Arrays.fill(equipped, "");
    }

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

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = Math.max(0, level);
    }

    public int getXp() {
        return xp;
    }

    public void setXp(int xp) {
        this.xp = Math.max(0, xp);
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = Math.max(0, points);
    }

    public int getAttribute(SystemAttribute attribute) {
        return attributes[attribute.ordinal()];
    }

    public int[] getAttributesCopy() {
        return attributes.clone();
    }

    public void addAttribute(SystemAttribute attribute, int amount) {
        attributes[attribute.ordinal()] = Math.max(0, Math.min(Progression.MAX_ATTRIBUTE, attributes[attribute.ordinal()] + amount));
    }

    public void clearAttributes() {
        java.util.Arrays.fill(attributes, 0);
    }

    /** Empieza la progresión: nivel 1, sin experiencia y con los puntos iniciales. */
    public void startProgression() {
        this.level = 1;
        this.xp = 0;
        this.points = Progression.INITIAL_POINTS;
        clearAttributes();
        this.stage = Progression.stageForLevel(1);
    }

    public void copyFrom(PlayerSystemData other) {
        this.state = other.state;
        this.faction = other.faction;
        this.stage = other.stage;
        this.level = other.level;
        this.xp = other.xp;
        this.points = other.points;
        System.arraycopy(other.attributes, 0, this.attributes, 0, this.attributes.length);
        this.systemClass = other.systemClass;
        this.subclass = other.subclass;
        this.learned.clear();
        this.learned.addAll(other.learned);
        this.feats = other.feats;
        System.arraycopy(other.equipped, 0, this.equipped, 0, this.equipped.length);
        System.arraycopy(other.souls, 0, this.souls, 0, this.souls.length);
        this.missionId = other.missionId;
        this.missionProgress = other.missionProgress;
        this.missionTicksLeft = other.missionTicksLeft;
        this.missionDay = other.missionDay;
        this.missionsDone = other.missionsDone;
        this.trial = other.trial;
        this.lastMissionId = other.lastMissionId;
        this.titleRank = other.titleRank;
        this.abaddonKills = other.abaddonKills;
    }

    public void reset() {
        this.state = AwakeningState.NONE;
        this.faction = Faction.NONE;
        this.stage = 0;
        this.level = 0;
        this.xp = 0;
        this.points = 0;
        clearAttributes();
        this.systemClass = SystemClass.NONE;
        this.subclass = Subclass.NONE;
        this.learned.clear();
        this.feats = 0;
        clearEquipped();
        java.util.Arrays.fill(souls, 0);
        this.missionId = "";
        this.missionProgress = 0;
        this.missionTicksLeft = 0;
        this.missionDay = 0;
        this.missionsDone = 0;
        this.trial = 0;
        this.lastMissionId = "";
        this.titleRank = 1;
        this.abaddonKills = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("DataVersion", DATA_VERSION);
        tag.putString("State", state.name());
        tag.putString("Faction", faction.name());
        tag.putInt("Stage", stage);
        tag.putInt("Level", level);
        tag.putInt("Xp", xp);
        tag.putInt("Points", points);
        tag.putIntArray("Attributes", attributes);
        tag.putString("Class", systemClass.getId());
        tag.putString("Subclass", subclass.getId());
        net.minecraft.nbt.ListTag known = new net.minecraft.nbt.ListTag();
        learned.forEach(id -> known.add(net.minecraft.nbt.StringTag.valueOf(id)));
        tag.put("Learned", known);
        tag.putInt("Feats", feats);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (String id : equipped) {
            list.add(net.minecraft.nbt.StringTag.valueOf(id));
        }
        tag.put("Equipped", list);
        tag.putIntArray("Souls", souls);
        tag.putString("MissionId", missionId);
        tag.putInt("MissionProgress", missionProgress);
        tag.putInt("MissionTicks", missionTicksLeft);
        tag.putInt("MissionDay", missionDay);
        tag.putInt("MissionsDone", missionsDone);
        tag.putInt("Trial", trial);
        tag.putString("LastMission", lastMissionId);
        tag.putInt("TitleRank", titleRank);
        tag.putInt("AbaddonKills", abaddonKills);
        return tag;
    }

    public void load(CompoundTag tag) {
        this.state = readEnum(AwakeningState.class, tag.getString("State"), AwakeningState.NONE);
        this.faction = readEnum(Faction.class, tag.getString("Faction"), Faction.NONE);
        this.stage = Math.max(0, tag.getInt("Stage"));
        this.level = Math.max(0, tag.getInt("Level"));
        this.xp = Math.max(0, tag.getInt("Xp"));
        this.points = Math.max(0, tag.getInt("Points"));
        int[] saved = tag.getIntArray("Attributes");
        clearAttributes();
        for (int i = 0; i < Math.min(saved.length, attributes.length); i++) {
            attributes[i] = Math.max(0, Math.min(Progression.MAX_ATTRIBUTE, saved[i]));
        }

        this.missionId = tag.getString("MissionId");
        this.missionProgress = Math.max(0, tag.getInt("MissionProgress"));
        this.missionTicksLeft = Math.max(0, tag.getInt("MissionTicks"));
        this.missionDay = Math.max(0, tag.getInt("MissionDay"));
        this.missionsDone = Math.max(0, tag.getInt("MissionsDone"));
        // Partidas anteriores a los juicios: lo ya subido se da por superado.
        setTrial(tag.contains("Trial") ? tag.getInt("Trial")
                : com.heavenhell.progression.Progression.stageForLevel(tag.getInt("Level")) - 1);
        this.lastMissionId = tag.getString("LastMission");
        this.titleRank = Math.max(1, tag.getInt("TitleRank"));
        this.abaddonKills = Math.max(0, tag.getInt("AbaddonKills"));

        this.systemClass = SystemClass.byId(tag.getString("Class"));
        clearEquipped();
        int[] savedSouls = tag.getIntArray("Souls");
        for (int i = 0; i < souls.length; i++) {
            souls[i] = i < savedSouls.length ? Math.max(0, savedSouls[i]) : 0;
        }
        net.minecraft.nbt.ListTag list = tag.getList("Equipped", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < Math.min(list.size(), SKILL_SLOTS); i++) {
            equipped[i] = list.getString(i);
        }

        // Coherencia: sin elección completada no puede haber facción ni etapa.
        if (this.state != AwakeningState.CHOSEN || this.faction == Faction.NONE) {
            if (this.state == AwakeningState.CHOSEN) {
                this.state = AwakeningState.PENDING;
            }
            this.faction = Faction.NONE;
            this.stage = 0;
            this.level = 0;
            this.xp = 0;
            this.points = 0;
            clearAttributes();
            this.systemClass = SystemClass.NONE;
            clearEquipped();
        } else if (this.systemClass != SystemClass.NONE && this.systemClass.getFaction() != this.faction) {
            this.systemClass = SystemClass.NONE;
            clearEquipped();
        } else if (this.level < 1) {
            // Partida de una versión anterior (sin niveles): empieza la progresión ahora.
            startProgression();
        }
        setSubclass(Subclass.byId(tag.getString("Subclass")));
        this.learned.clear();
        for (net.minecraft.nbt.Tag entry : tag.getList("Learned", net.minecraft.nbt.Tag.TAG_STRING)) {
            this.learned.add(entry.getAsString());
        }
        this.feats = Math.max(0, tag.getInt("Feats"));
    }

    private static <E extends Enum<E>> E readEnum(Class<E> type, String name, E fallback) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
