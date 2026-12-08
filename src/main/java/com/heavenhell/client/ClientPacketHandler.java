package com.heavenhell.client;

import com.heavenhell.client.gui.AwakeningChoiceScreen;
import com.heavenhell.client.gui.SystemNotifications;
import com.heavenhell.config.HHConfig;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.network.NotificationStyle;
import com.heavenhell.network.packet.S2CNotificationPacket;
import com.heavenhell.network.packet.S2CSequencePacket;
import com.heavenhell.network.packet.S2CSyncDataPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Lógica del lado cliente de los paquetes recibidos. Solo se invoca desde el cliente. */
public final class ClientPacketHandler {

    private ClientPacketHandler() {
    }

    public static void handleSync(S2CSyncDataPacket msg) {
        ClientPlayerData.set(msg.state, msg.faction, msg.stage);
    }

    public static void handleSequence(S2CSequencePacket msg) {
        ClientAwakeningState.apply(msg.totalTicks, msg.remainingTicks);
    }

    public static void handleOpenChoice() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || ClientPlayerData.getState() != AwakeningState.PENDING) {
            return;
        }
        if (!(minecraft.screen instanceof AwakeningChoiceScreen)) {
            minecraft.setScreen(new AwakeningChoiceScreen());
        }
    }

    public static void handleNotification(S2CNotificationPacket msg) {
        Component title = Component.translatable(msg.titleKey);
        Component body = msg.bodyKey.isEmpty() ? Component.empty() : Component.translatable(msg.bodyKey, msg.arg);
        SystemNotifications.push(msg.style, title, body);

        // Un sonido suave distinto para cada sistema cuando te habla como amigo.
        if (NotificationStyle.isVoice(msg.style) && HHConfig.CLIENT.notificationsEnabled.get() && HHConfig.CLIENT.voiceEnabled.get()) {
            boolean light = msg.style == NotificationStyle.VOICE_LIGHT;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                    light ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.ENCHANTMENT_TABLE_USE,
                    light ? 1.8F : 0.6F, 0.5F));
        }
    }
}
