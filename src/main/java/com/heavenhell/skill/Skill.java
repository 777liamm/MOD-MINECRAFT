package com.heavenhell.skill;

import com.heavenhell.HeavenHellMod;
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

    private final String id;
    private final SystemClass systemClass;
    private final Kind kind;
    private final int unlockLevel;
    private final int manaCost;
    private final int cooldownTicks;
    private final Caster caster;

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
        return classOk && data.getLevel() >= unlockLevel;
    }
}
