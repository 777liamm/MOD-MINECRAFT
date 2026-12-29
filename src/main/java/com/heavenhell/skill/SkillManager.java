package com.heavenhell.skill;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.network.ModNetwork;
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

    /** Solo para las pruebas automáticas: deja juntada la penitencia que pide la absolución. */
    public static void fillPenance(ServerPlayer player) {
        PlayerSkillState state = state(player);
        state.penance = 30.0F;
        state.penanceTime = player.level().getGameTime();
    }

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
        if (state.chargeSlot >= 0) {
            tickCharge(player, data, state, player.level().getGameTime());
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
                if (data.getSystemClass() == SystemClass.MAGE
                        && player.tickCount - player.getLastHurtByMobTimestamp() > 100) {
                    regen *= 1.6D;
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

    /** Devuelve una parte del maná máximo (al transformarse). */
    public static void restoreMana(ServerPlayer player, double fraction) {
        PlayerSystemData data = ModCapabilities.get(player);
        PlayerSkillState state = state(player);
        double max = maxMana(data);
        state.mana = state.mana < 0.0D ? max : Math.min(max, state.mana + max * fraction);
        sendState(player);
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
        if (skill == null || skill.isPassive() || !skill.availableFor(data)) {
            return;
        }
        if (skill.isCharged()) {
            press(player, data, skill, slot);
            return;
        }
        if (skill.getCaster() == null) {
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

    // ------------------------------------------------------------------ habilidades de carga

    /** Apretó la tecla de una habilidad de carga: empieza a cargarse (el maná y el enfriamiento se cobran al soltar). */
    private static void press(ServerPlayer player, PlayerSystemData data, Skill skill, int slot) {
        PlayerSkillState state = state(player);
        long now = player.level().getGameTime();
        if (state.chargeSlot >= 0 || now < state.globalCooldownEnd || now < state.cooldownEnd[slot]) {
            return;
        }
        if (state.mana < 0.0D) {
            state.mana = maxMana(data);
        }
        if (state.mana < Math.ceil(skill.getManaCost() * 0.45D)) {
            player.displayClientMessage(Component.translatable("message.heavenhell.no_mana"), true);
            return;
        }
        state.customRefusal = false;
        if (!skill.getChargeStart().start(player, data, state)) {
            if (!state.customRefusal) {
                player.displayClientMessage(Component.translatable("message.heavenhell.cannot_cast"), true);
            }
            state.customRefusal = false;
            return;
        }
        state.chargeSlot = slot;
        state.chargeStart = now;
        state.chargeSkill = skill.getId();
    }

    /** Soltó la tecla: la habilidad sale con la carga que haya juntado. */
    public static void release(ServerPlayer player, int slot) {
        PlayerSkillState state = peek(player);
        if (state != null && state.chargeSlot == slot) {
            finishCharge(player, state, false);
        }
    }

    static void finishCharge(ServerPlayer player, PlayerSkillState state, boolean cancel) {
        int slot = state.chargeSlot;
        state.chargeSlot = -1;
        Skill skill = Skills.get(state.chargeSkill);
        if (skill == null || !skill.isCharged() || slot < 0) {
            return;
        }
        PlayerSystemData data = ModCapabilities.get(player);
        long now = player.level().getGameTime();
        int held = cancel ? -1 : (int) (now - state.chargeStart);
        float charge = cancel ? 0.0F : Math.max(0.0F, Math.min(Math.min(1.0F, skill.getChargeCap(player)), held / (float) Math.max(1, skill.getMaxCharge())));
        int cooldown = skill.getChargeRelease().release(player, data, state, held, charge);
        state.chargeEntity = -1;
        if (cooldown < 0 || cancel) {
            return;
        }
        state.mana = Math.max(0.0D, state.mana - skill.getManaCost() * (0.45D + 0.55D * charge));
        state.cooldownEnd[slot] = now + cooldown;
        state.globalCooldownEnd = now + GLOBAL_COOLDOWN;
        sendState(player);
    }

    /** Mientras carga se mueve más lento; si muere, cambia de habilidad o se pasa demasiado tiempo, se cancela. */
    private static void tickCharge(ServerPlayer player, PlayerSystemData data, PlayerSkillState state, long now) {
        Skill skill = Skills.get(state.chargeSkill);
        boolean stillEquipped = skill != null && state.chargeSlot >= 0 && skill.getId().equals(data.getEquipped(state.chargeSlot));
        if (!player.isAlive() || !stillEquipped) {
            finishCharge(player, state, true);
            return;
        }
        if (now - state.chargeStart > skill.getMaxCharge() + 100L) {
            finishCharge(player, state, false);
            return;
        }
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,
                4, 1, true, false, false));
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

    /** Las habilidades que el jugador puede usar ahora mismo. */
    public static java.util.Set<String> available(PlayerSystemData data) {
        java.util.Set<String> ids = new java.util.LinkedHashSet<>();
        for (Skill skill : Skills.availableList(data.getSystemClass(), data.getSubclass())) {
            if (skill.availableFor(data)) {
                ids.add(skill.getId());
            }
        }
        return ids;
    }

    /** Avisa (y equipa, si hay lugar) lo que se sumó desde {@code before}. */
    public static void announceNew(ServerPlayer player, java.util.Set<String> before) {
        PlayerSystemData data = ModCapabilities.get(player);
        for (String id : available(data)) {
            Skill skill = Skills.get(id);
            if (before.contains(id) || skill == null) {
                continue;
            }
            if (!skill.isPassive() && skill.getSystemClass() != com.heavenhell.classes.SystemClass.NONE) {
                for (int i = 0; i < SLOTS; i++) {
                    if (data.getEquipped(i).isEmpty()) {
                        data.setEquipped(i, id);
                        break;
                    }
                }
            }
            ModNetwork.sendTo(player, new S2CNotificationPacket(data.getFaction().noticeStyle(),
                    "notification.heavenhell.skill.title", "skill.heavenhell." + id));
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
        int style = data.getFaction().noticeStyle();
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
            ModNetwork.sendTo(player, new S2CNotificationPacket(style,
                    "notification.heavenhell.skill.title", "skill.heavenhell." + skill.getId()));
        }
        // Las generales se avisan pero no se equipan solas: el jugador elige cuáles lleva.
        for (Skill skill : Skills.general()) {
            if (skill.getUnlockLevel() > oldLevel && skill.availableFor(data)) {
                ModNetwork.sendTo(player, new S2CNotificationPacket(style,
                        "notification.heavenhell.skill.title", "skill.heavenhell." + skill.getId()));
            }
        }
    }
}
