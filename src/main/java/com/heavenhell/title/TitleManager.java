package com.heavenhell.title;

import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.entity.mob.AbaddonEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.progression.Progression;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Entrega los títulos cuando se cumplen el nivel y las condiciones del siguiente rango. */
public final class TitleManager {

    private TitleManager() {
    }

    public static void onKill(ServerPlayer player, LivingEntity dead) {
        if (dead instanceof AbaddonEntity || dead instanceof com.heavenhell.entity.mob.HeraldEntity) {
            PlayerSystemData data = ModCapabilities.get(player);
            if (data.getState() == AwakeningState.CHOSEN) {
                data.setAbaddonKills(data.getAbaddonKills() + 1);
                AwakeningManager.sync(player);
            }
        }
    }

    public static void check(ServerPlayer player) {
        PlayerSystemData data = ModCapabilities.get(player);
        if (data.getState() != AwakeningState.CHOSEN || data.getLevel() < 1) {
            return;
        }
        int rank = data.getTitleRank();
        if (rank >= TitleLadder.MAX_RANK) {
            return;
        }
        int next = rank + 1;
        int level = Math.min(TitleLadder.level(next), Progression.maxLevel());
        if (data.getLevel() < level || data.getMissionsDone() < TitleLadder.missions(next)
                || data.getAbaddonKills() < TitleLadder.abaddon(next)
                || (next == TitleLadder.MAX_RANK && data.getSystemClass() == SystemClass.NONE)) {
            return;
        }
        grant(player, data, next);
    }

    /** Fija el rango y avisa. También lo usa el comando de administración. */
    public static void grant(ServerPlayer player, PlayerSystemData data, int rank) {
        java.util.Set<String> before = com.heavenhell.skill.SkillManager.available(data);
        data.setTitleRank(rank);
        com.heavenhell.skill.SkillManager.announceNew(player, before);
        data.setPoints(data.getPoints() + TitleLadder.points(rank));
        int style = data.getFaction().noticeStyle();
        ModNetwork.sendTo(player, new S2CNotificationPacket(style, "title.heavenhell.gained.title",
                TitleLadder.nameKey(rank, data.getFaction(), data.getSystemClass())));
        if (rank == com.heavenhell.form.FormManager.MIN_RANK && com.heavenhell.form.Form.of(data.getFaction()) != null) {
            ModNetwork.sendTo(player, new S2CNotificationPacket(style, "notification.heavenhell.form.title",
                    "form.heavenhell." + com.heavenhell.form.Form.of(data.getFaction()).id()));
        }
        player.level().playSound(null, player.blockPosition(),
                rank >= TitleLadder.MAX_RANK ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 1.0F, rank >= TitleLadder.MAX_RANK ? 1.0F : 0.8F);
        AwakeningManager.sync(player);
    }
}
