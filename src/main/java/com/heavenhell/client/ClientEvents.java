package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.gui.SystemNotifications;
import com.heavenhell.client.gui.SystemStatusScreen;
import com.heavenhell.config.HHConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus de Forge solo en cliente: tecla, temblor de cámara, limpieza al desconectar. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null) {
            return;
        }
        if (!minecraft.isPaused()) {
            ClientAwakeningState.clientTick();
            SkyRiftRenderer.spawnAmbientParticles(minecraft);
            ClientHoloChoice.tick(minecraft);
        }

        while (ModKeybinds.OPEN_SYSTEM.consumeClick()) {
            if (minecraft.screen != null) {
                continue;
            }
            switch (ClientPlayerData.getState()) {
                case PENDING -> ClientHoloChoice.toggle();
                case CHOSEN -> minecraft.setScreen(new SystemStatusScreen());
                default -> minecraft.player.displayClientMessage(Component.translatable("message.heavenhell.not_recognized"), true);
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!ClientAwakeningState.isActive() || !HHConfig.CLIENT.cameraShakeEnabled.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        float progress = ClientAwakeningState.progress();
        double intensity = (0.15D + 0.85D * Math.pow(progress, 1.4D)) * HHConfig.CLIENT.cameraShakeIntensity.get();
        double t = minecraft.player.tickCount + event.getPartialTick();

        float yaw = (float) ((Math.sin(t * 1.7D) * 1.2D + Math.sin(t * 3.9D) * 0.8D) * intensity);
        float pitch = (float) ((Math.sin(t * 2.3D + 1.3D) * 1.0D + Math.sin(t * 4.7D) * 0.7D) * intensity);
        float roll = (float) ((Math.sin(t * 1.3D + 2.1D) * 1.6D + Math.sin(t * 5.1D) * 0.9D) * intensity);

        event.setYaw(event.getYaw() + yaw);
        event.setPitch(event.getPitch() + pitch);
        event.setRoll(event.getRoll() + roll);
    }

    /** Tocar una ventana flotante con la mira: el clic sobre un botón no debe golpear. */
    @SubscribeEvent
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (event.getButton() != 0 || event.getAction() != 1) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen != null || !ClientHoloChoice.isActive() || !minecraft.mouseHandler.isMouseGrabbed()) {
            return;
        }
        if (ClientHoloChoice.onClick()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPlayerData.reset();
        ClientAwakeningState.reset();
        ClientHoloChoice.close();
        SystemNotifications.clear();
    }
}
