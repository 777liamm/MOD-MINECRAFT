package com.heavenhell.skill;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.network.packet.S2CSkillStatePacket;
import com.heavenhell.progression.SystemAttribute;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Maná, enfriamientos, equipar y lanzar habilidades. Todo se valida aquí, en el servidor. */
public final class SkillManager {

    public static final int SLOTS = PlayerSystemData.SKILL_SLOTS;
    /** Pausa mínima entre dos habilidades (ticks), para frenar spam de paquetes. */
    private static final long GLOBAL_COOLDOWN = 4L;

    private static final Map<UUID, PlayerSkillState> STATES = new HashMap<>();
    private static final List<Delayed> DELAYED = new ArrayList<>();

    private static final class Delayed {
        int ticks;
        final Runnable task;

        Delayed(int ticks, Runnable task) {
            this.ticks = ticks;
            this.task = task;
        }
    }

    private SkillManager() {
    }

    // ------------------------------------------------------------------ estado

    public static PlayerSkillState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new PlayerSkillState());
    }

    public static PlayerSkillState peek(ServerPlayer player) {
        return STATES.get(player.getUUID());
    }

    public static void forget(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    public static void clearAll() {
        STATES.clear();
        DELAYED.clear();
    }

    /** Maná lleno y sin enfriamientos (al elegir clase o reaparecer). */
    public static void resetState(ServerPlayer player) {
        STATES.put(player.getUUID(), new PlayerSkillState());
    }

    public static void schedule(int ticks, Runnable task) {
        DELAYED.add(new Delayed(Math.max(1, ticks), task));
    }

    public static void serverTick() {
        if (DELAYED.isEmpty()) {
            return;
        }
        List<Runnable> due = new ArrayList<>();
        Iterator<Delayed> iterator = DELAYED.iterator();
        while (iterator.hasNext()) {
            Delayed delayed = iterator.next();
            if (--delayed.ticks <= 0) {
                due.add(delayed.task);
                iterator.remove();
            }
        }
        for (Runnable task : due) {
            try {
                task.run();
            } catch (RuntimeException ex) {
                HeavenHellMod.LOGGER.error("Error en una habilidad programada", ex);
            }
        }
    }

    public static boolean isActive(PlayerSystemData data) {
        return data.getState() == AwakeningState.CHOSEN && data.getSystemClass() != SystemClass.NONE;
    }

    public static double maxMana(PlayerSystemData data) {
        return 100.0D + 2.0D * data.getAttribute(SystemAttribute.SPIRIT) + 2.0D * Math.max(0, data.getLevel() - 1);
    }

    // ------------------------------------------------------------------ tick por jugador

    public static void playerTick(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (!isActive(data)) {
            KnightSkills.clearReach(player);
            return;
        }
        PlayerSkillState state = state(player);
        double max = maxMana(data);
        if (state.mana < 0.0D) {
            state.mana = max;
        }
        if (player.isAlive()) {
            if (VampireSkills.sunBlocksRegen(player, data)) {
                if (player.tickCount % 20 == 0) {
                    player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                            player.getX(), player.getY() + 1.9D, player.getZ(), 3, 0.2D, 0.1D, 0.2D, 0.01D);
                }
            } else {
                double regen = (1.5D + max * 0.015D) / 20.0D;
                if (data.getSystemClass() == SystemClass.SHADOW_MONARCH && SpellUtil.light(player) <= 7) {
                    regen *= 1.5D;
                }
                state.mana = Math.min(max, state.mana + regen);
            }
        }
        long now = player.level().getGameTime();
        KnightSkills.tick(player, data, state, now);
        if (data.getSystemClass() == SystemClass.SHADOW_MONARCH) {
            ShadowArmy.tick(player, now);
        }

        if (player.tickCount % 5 == 0) {
            int stacks = state.visibleStacks(now, data.getSystemClass() == SystemClass.DARK_KNIGHT);
            if ((int) state.mana != state.sentMana || stacks != state.sentStacks) {
                sendState(player);
            }
        }
    }

    public static void sendState(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        PlayerSkillState state = state(player);
        double max = maxMana(data);
        if (state.mana < 0.0D) {
            state.mana = max;
        }
        long now = player.level().getGameTime();
        int[] cooldowns = new int[SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            cooldowns[i] = (int) Math.max(0L, state.cooldownEnd[i] - now);
        }
        int stacks = state.visibleStacks(now, data.getSystemClass() == SystemClass.DARK_KNIGHT);
        state.sentMana = (int) state.mana;
        state.sentStacks = stacks;
        ModNetwork.sendTo(player, new S2CSkillStatePacket((float) state.mana, (float) max, stacks, cooldowns));
    }

    // ------------------------------------------------------------------ lanzar

    /** La habilidad no se pudo usar por un motivo propio: se avisa con ese motivo y no con el genérico. */
    static void refuse(ServerPlayer player, PlayerSkillState state, String messageKey) {
        state.customRefusal = true;
        player.displayClientMessage(Component.translatable(messageKey), true);
    }

    public static void cast(ServerPlayer player, int slot) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (!isActive(data) || slot < 0 || slot >= SLOTS || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Skill skill = Skills.get(data.getEquipped(slot));
        if (skill == null || skill.isPassive() || skill.getCaster() == null || !skill.availableFor(data)) {
            return;
        }
        PlayerSkillState state = state(player);
        long now = player.level().getGameTime();
        if (now < state.globalCooldownEnd || now < state.cooldownEnd[slot]) {
            return;
        }
        double max = maxMana(data);
        if (state.mana < 0.0D) {
            state.mana = max;
        }
        if (state.mana < skill.getManaCost()) {
            player.displayClientMessage(Component.translatable("message.heavenhell.no_mana"), true);
            return;
        }
        state.customRefusal = false;
        if (!skill.getCaster().cast(player, data, state)) {
            if (!state.customRefusal) {
                player.displayClientMessage(Component.translatable("message.heavenhell.cannot_cast"), true);
            }
            state.customRefusal = false;
            return;
        }
        state.mana -= skill.getManaCost();
        state.cooldownEnd[slot] = now + skill.getCooldownTicks();
        state.globalCooldownEnd = now + GLOBAL_COOLDOWN;
        sendState(player);
    }

    // ------------------------------------------------------------------ equipar

    public static void equip(ServerPlayer player, int slot, String skillId) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (!isActive(data) || slot < 0 || slot >= SLOTS) {
            return;
        }
        if (skillId == null || skillId.isEmpty()) {
            data.setEquipped(slot, "");
        } else {
            Skill skill = Skills.get(skillId);
            if (skill == null || skill.isPassive() || !skill.availableFor(data)) {
                return;
            }
            for (int i = 0; i < SLOTS; i++) {
                if (skillId.equals(data.getEquipped(i))) {
                    data.setEquipped(i, "");
                }
            }
            data.setEquipped(slot, skillId);
        }
        AwakeningManager.sync(player);
    }

    /** Equipa las habilidades activas disponibles, en orden, al elegir la clase. */
    public static void autoEquip(PlayerSystemData data) {
        data.clearEquipped();
        int slot = 0;
        for (Skill skill : Skills.forClass(data.getSystemClass())) {
            if (!skill.isPassive() && skill.availableFor(data) && slot < SLOTS) {
                data.setEquipped(slot++, skill.getId());
            }
        }
    }

    /** Tras cambiar de nivel: quita lo que ya no está disponible y equipa (y avisa) lo recién desbloqueado. */
    public static void onLevelChanged(ServerPlayer player, int oldLevel) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (!isActive(data)) {
            return;
        }
        for (int i = 0; i < SLOTS; i++) {
            Skill equipped = Skills.get(data.getEquipped(i));
            if (!data.getEquipped(i).isEmpty() && (equipped == null || !equipped.availableFor(data))) {
                data.setEquipped(i, "");
            }
        }
        boolean light = data.getFaction() == Faction.LIGHT;
        for (Skill skill : Skills.forClass(data.getSystemClass())) {
            if (skill.getUnlockLevel() <= oldLevel || !skill.availableFor(data)) {
                continue;
            }
            if (!skill.isPassive()) {
                for (int i = 0; i < SLOTS; i++) {
                    if (data.getEquipped(i).isEmpty()) {
                        data.setEquipped(i, skill.getId());
                        break;
                    }
                }
            }
            ModNetwork.sendTo(player, new S2CNotificationPacket(light ? NotificationStyle.LIGHT : NotificationStyle.DARK,
                    "notification.heavenhell.skill.title", "skill.heavenhell." + skill.getId()));
        }
        // Las generales se avisan pero no se equipan solas: el jugador elige cuáles lleva.
        for (Skill skill : Skills.general()) {
            if (skill.getUnlockLevel() > oldLevel && skill.availableFor(data)) {
                ModNetwork.sendTo(player, new S2CNotificationPacket(light ? NotificationStyle.LIGHT : NotificationStyle.DARK,
                        "notification.heavenhell.skill.title", "skill.heavenhell." + skill.getId()));
            }
        }
    }
}
