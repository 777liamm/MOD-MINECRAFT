package com.heavenhell.skill;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.PlayerSystemData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Definición de una habilidad. Las pasivas no se equipan ni se lanzan: funcionan siempre. */
public final class Skill {

    public enum Kind {
        PASSIVE, ACTIVE, ULTIMATE
    }

    /** Lógica de lanzamiento. Devuelve false si no se pudo lanzar (no gasta maná ni inicia enfriamiento). */
    @FunctionalInterface
    public interface Caster {
        boolean cast(ServerPlayer player, PlayerSystemData data, PlayerSkillState state);
    }

    /** Habilidad de carga: al apretar la tecla empieza a cargarse; devuelve false si no puede empezar. */
    @FunctionalInterface
    public interface ChargeStart {
        boolean start(ServerPlayer player, PlayerSystemData data, PlayerSkillState state);
    }

    /**
     * Al soltar la tecla. `held` son los ticks cargados (-1 si se canceló) y `charge` va de 0 a 1.
     * Devuelve el enfriamiento en ticks, o -1 si no salió nada (no gasta maná ni enfría).
     */
    @FunctionalInterface
    public interface ChargeRelease {
        int release(ServerPlayer player, PlayerSystemData data, PlayerSkillState state, int held, float charge);
    }

    private final String id;
    private final SystemClass systemClass;
    private final Kind kind;
    private final int unlockLevel;
    private final int manaCost;
    private final int cooldownTicks;
    private final Caster caster;
    private Subclass subclass = Subclass.NONE;
    private boolean baseOnly;
    private int maxCharge;
    private ChargeStart chargeStart;
    private ChargeRelease chargeRelease;
    private java.util.function.ToDoubleFunction<net.minecraft.world.entity.player.Player> chargeCap = player -> 1.0D;

    /** Habilidad que se carga manteniendo la tecla y se lanza al soltarla. */
    static Skill charged(String id, SystemClass systemClass, int unlockLevel, int manaCost, int maxCharge,
                         ChargeStart start, ChargeRelease release) {
        Skill s = new Skill(id, systemClass, Kind.ACTIVE, unlockLevel, manaCost, 0, null);
        s.maxCharge = maxCharge;
        s.chargeStart = start;
        s.chargeRelease = release;
        return s;
    }

    /** Limita hasta dónde puede llegar la carga según el estado del jugador (p. ej. la sangre que le queda). */
    Skill withChargeCap(java.util.function.ToDoubleFunction<net.minecraft.world.entity.player.Player> cap) {
        this.chargeCap = cap;
        return this;
    }

    /** Fracción máxima de carga (0 a 1) que el jugador puede pagar ahora mismo. */
    public float getChargeCap(net.minecraft.world.entity.player.Player player) {
        return (float) Math.max(0.0D, Math.min(1.0D, chargeCap.applyAsDouble(player)));
    }

    /** La habilidad pertenece a una especialización: solo la tiene quien la eligió. */
    Skill of(Subclass spec) {
        this.subclass = spec;
        return this;
    }

    /** Magia de aprendiz: se deja atrás al elegir especialización. */
    Skill untilSpec() {
        this.baseOnly = true;
        return this;
    }

    public boolean isBaseOnly() {
        return baseOnly;
    }

    public Subclass getSubclass() {
        return subclass;
    }

    public boolean isCharged() {
        return chargeStart != null;
    }

    public int getMaxCharge() {
        return maxCharge;
    }

    public ChargeStart getChargeStart() {
        return chargeStart;
    }

    public ChargeRelease getChargeRelease() {
        return chargeRelease;
    }

    Skill(String id, SystemClass systemClass, Kind kind, int unlockLevel, int manaCost, int cooldownTicks, Caster caster) {
        this.id = id;
        this.systemClass = systemClass;
        this.kind = kind;
        this.unlockLevel = unlockLevel;
        this.manaCost = manaCost;
        this.cooldownTicks = cooldownTicks;
        this.caster = caster;
    }

    public String getId() {
        return id;
    }

    public SystemClass getSystemClass() {
        return systemClass;
    }

    public Kind getKind() {
        return kind;
    }

    public boolean isPassive() {
        return kind == Kind.PASSIVE;
    }

    public int getUnlockLevel() {
        return unlockLevel;
    }

    public int getManaCost() {
        return manaCost;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public Caster getCaster() {
        return caster;
    }

    public Component getName() {
        return Component.translatable("skill." + HeavenHellMod.MODID + "." + id);
    }

    public Component getDescription() {
        return Component.translatable("skill." + HeavenHellMod.MODID + "." + id + ".desc");
    }

    /** ¿Puede usar esta habilidad un jugador con esos datos? */
    public boolean availableFor(PlayerSystemData data) {
        boolean classOk = systemClass == SystemClass.NONE ? data.getSystemClass() != SystemClass.NONE : data.getSystemClass() == systemClass;
        return classOk && (subclass == Subclass.NONE || data.getSubclass() == subclass)
                && !(baseOnly && data.getSubclass() != Subclass.NONE) && data.getLevel() >= unlockLevel
                && knownBy(data.getSystemClass(), data.getLearned(), data.getFeats(), data.getTitleRank());
    }

    /** Cómo se consigue una habilidad, además de tener el nivel. */
    public enum Source {
        /** Viene con la clase o la especialización. */
        INNATE,
        /** Se lee: grimorio, escritura o tablilla según la clase. */
        TOME,
        /** Se gana peleando como tu clase (dominio). */
        DEED,
        /** Las definitivas: recién con el rango Élite. */
        ELITE,
        /** Las generales: reliquias antiguas. */
        RELIC
    }

    public Source getSource() {
        if (isPassive() || unlockLevel <= 1 || subclass != Subclass.NONE && unlockLevel <= Subclass.LEVEL) {
            return Source.INNATE;
        }
        if (kind == Kind.ULTIMATE) {
            return Source.ELITE;
        }
        if (systemClass == SystemClass.NONE) {
            return Source.RELIC;
        }
        boolean magicKnight = subclass == Subclass.GALE_KNIGHT || subclass == Subclass.STORM_KNIGHT
                || subclass == Subclass.FLAME_KNIGHT || subclass == Subclass.FROST_KNIGHT;
        return magicKnight || readsTomes(systemClass) ? Source.TOME : Source.DEED;
    }

    /** Rango de la habilidad, de D a S. */
    public String getRank() {
        if (kind == Kind.ULTIMATE) {
            return "S";
        }
        return unlockLevel >= 20 ? "A" : unlockLevel >= 14 ? "B" : unlockLevel >= 10 ? "C" : "D";
    }

    public static boolean readsTomes(SystemClass cls) {
        return switch (cls) {
            case MAGE, DARK_MAGE, DIVINE_MAGE, SAINT, EXORCIST, BARRIER_MASTER -> true;
            default -> false;
        };
    }

    /** Dominio que hace falta. Al vampiro le cuenta cada mordisco, así que pide menos. */
    public int getFeatCost() {
        int cost = 8 + unlockLevel * 2;
        return systemClass == SystemClass.VAMPIRE ? cost / 2 : cost;
    }

    public boolean knownBy(SystemClass cls, java.util.Set<String> learned, int feats, int titleRank) {
        if (learned.contains(id)) {
            return true;
        }
        return switch (getSource()) {
            case INNATE -> true;
            case DEED -> feats >= getFeatCost();
            case ELITE -> titleRank >= com.heavenhell.form.FormManager.MIN_RANK;
            case TOME, RELIC -> false;
        };
    }
}
