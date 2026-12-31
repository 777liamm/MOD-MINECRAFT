package com.heavenhell.classes;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.Skills;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Elección de clase: un paso permanente que ocurre justo después de elegir facción. */
public final class ClassManager {

    private ClassManager() {
    }

    public static void handleChoice(ServerPlayer player, SystemClass chosen) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (chosen == SystemClass.NONE || data.getState() != AwakeningState.CHOSEN
                || data.getSystemClass() != SystemClass.NONE || chosen.getFaction() != data.getFaction()) {
            HeavenHellMod.LOGGER.warn("{} envió una clase inválida: {}", player.getGameProfile().getName(), chosen);
            return;
        }
        if (!Skills.isImplemented(chosen)) {
            player.displayClientMessage(Component.translatable("message.heavenhell.class_unavailable"), true);
            return;
        }
        apply(player, data, chosen);
    }

    /** Fija la clase (la usan la elección y los comandos de administración). */
    public static void apply(ServerPlayer player, PlayerSystemData data, SystemClass chosen) {
        data.setSystemClass(chosen);
        SkillManager.resetState(player);
        SkillManager.autoEquip(data);
        AwakeningManager.sync(player);

        boolean light = data.getFaction() != Faction.DARKNESS;
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, light ? 1.2F : 0.7F);
        level.playSound(null, player.blockPosition(), light ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.WITHER_SPAWN,
                SoundSource.PLAYERS, light ? 1.0F : 0.25F, light ? 1.5F : 1.6F);
        ParticleOptions particle = light ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME;
        level.sendParticles(particle, player.getX(), player.getY() + 1.0D, player.getZ(), 50, 0.5D, 1.0D, 0.5D, 0.07D);

        int style = data.getFaction().noticeStyle();
        ModNetwork.sendTo(player, new S2CNotificationPacket(style,
                "notification.heavenhell.class.title", chosen.getKey("")));
        HeavenHellMod.LOGGER.info("{} eligió la clase: {}", player.getGameProfile().getName(), chosen);
    }

    public static void handleSubclass(ServerPlayer player, Subclass chosen) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (chosen == Subclass.NONE || data.getState() != AwakeningState.CHOSEN || chosen.getParent() != data.getSystemClass()
                || !Subclass.pending(data.getSystemClass(), data.getSubclass(), data.getLevel())) {
            HeavenHellMod.LOGGER.warn("{} envió una especialización inválida: {}", player.getGameProfile().getName(), chosen);
            return;
        }
        applySubclass(player, data, chosen);
    }

    public static void applySubclass(ServerPlayer player, PlayerSystemData data, Subclass chosen) {
        data.setSubclass(chosen);
        // lo que ya no se puede usar (la magia arcana de aprendiz) sale de la barra
        for (int i = 0; i < PlayerSystemData.SKILL_SLOTS; i++) {
            Skill old = Skills.get(data.getEquipped(i));
            if (old != null && !old.availableFor(data)) {
                data.setEquipped(i, "");
            }
        }
        for (Skill skill : Skills.forClass(data.getSystemClass())) {
            if (skill.getSubclass() != chosen || skill.isPassive() || !skill.availableFor(data)) {
                continue;
            }
            for (int i = 0; i < PlayerSystemData.SKILL_SLOTS; i++) {
                if (data.getEquipped(i).isEmpty()) {
                    data.setEquipped(i, skill.getId());
                    break;
                }
            }
        }
        AwakeningManager.sync(player);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.1F);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.8F);
        ModNetwork.sendTo(player, new S2CNotificationPacket(data.getFaction().noticeStyle(),
                "notification.heavenhell.subclass.title", chosen.getKey()));
    }

    /** Quita la clase (comando de administración) para poder elegir otra. */
    public static void clear(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        data.setSystemClass(SystemClass.NONE);
        data.clearEquipped();
        SkillManager.resetState(player);
        AwakeningManager.sync(player);
    }
}
