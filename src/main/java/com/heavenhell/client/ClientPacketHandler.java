package com.heavenhell.client;

import com.heavenhell.client.gui.SystemNotifications;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.network.packet.S2CLevelUpPacket;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.network.packet.S2CSequencePacket;
import com.heavenhell.network.packet.S2CSkillStatePacket;
import com.heavenhell.network.packet.S2CSyncDataPacket;
import com.heavenhell.network.packet.S2CXpGainPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Lógica del lado cliente de los paquetes recibidos. Solo se invoca desde el cliente. */
public final class ClientPacketHandler {

    private ClientPacketHandler() {
    }

    public static void handleSync(S2CSyncDataPacket msg) {
        ClientPlayerData.set(msg);
    }

    public static void handleSkillState(S2CSkillStatePacket msg) {
        ClientSkillState.apply(msg);
    }

    public static void handleXpGain(S2CXpGainPacket msg) {
        SystemHud.pushXp(msg.amount);
    }

    public static void handleLevelUp(S2CLevelUpPacket msg) {
        SystemHud.levelUp(msg.level, msg.points);
    }

    public static void handleSequence(S2CSequencePacket msg) {
        ClientAwakeningState.apply(msg.totalTicks, msg.remainingTicks, msg.awakened);
    }

    public static void handleOpenChoice() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || ClientPlayerData.getState() != AwakeningState.PENDING) {
            return;
        }
        ClientHoloChoice.summon();
    }

    public static void handleNotification(S2CNotificationPacket msg) {
        if (com.heavenhell.client.gui.SystemWindows.take(msg.titleKey, msg.bodyKey, msg.arg)) {
            return;
        }
        Component title = Component.translatable(msg.titleKey);
        Component body = msg.bodyKey.isEmpty() ? Component.empty() : Component.translatable(msg.bodyKey, msg.arg);
        SystemNotifications.push(msg.style, title, body);
    }
}
