package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.gui.SystemNotifications;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.network.ModNetwork;
import com.heavenhell.network.packet.C2SCastSkillPacket;
import com.heavenhell.config.HHConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraft.resources.ResourceLocation;
import java.util.Set;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos del bus de Forge solo en cliente: tecla, temblor de cámara, limpieza al desconectar. */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {

    /** Elementos del HUD de Minecraft que se ocultan mientras las barras de cine están cerradas. */
    private static final Set<ResourceLocation> CINEMATIC_HIDDEN = Set.of(
            VanillaGuiOverlay.HOTBAR.id(),
            VanillaGuiOverlay.PLAYER_HEALTH.id(),
            VanillaGuiOverlay.ARMOR_LEVEL.id(),
            VanillaGuiOverlay.FOOD_LEVEL.id(),
            VanillaGuiOverlay.AIR_LEVEL.id(),
            VanillaGuiOverlay.MOUNT_HEALTH.id(),
            VanillaGuiOverlay.JUMP_BAR.id(),
            VanillaGuiOverlay.EXPERIENCE_BAR.id(),
            VanillaGuiOverlay.ITEM_NAME.id(),
            VanillaGuiOverlay.CROSSHAIR.id());

    private ClientEvents() {
    }

    /** Durante el clímax el cine ocupa toda la pantalla: sin barra de objetos, vida ni mira. */
    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!ClientAwakeningState.isCinematic() || !HHConfig.CLIENT.awakeningOverlayEnabled.get()) {
            return;
        }
        if (ClientAwakeningState.bars((float) event.getPartialTick()) > 0.02F
                && CINEMATIC_HIDDEN.contains(event.getOverlay().id())) {
            event.setCanceled(true);
        }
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
            ClientHoloClass.tick(minecraft);
            ClientSkillState.clientTick();
        }

        while (ModKeybinds.OPEN_SYSTEM.consumeClick()) {
            if (minecraft.screen != null) {
                continue;
            }
            switch (ClientPlayerData.getState()) {
                case PENDING -> ClientHoloChoice.toggle();
                case CHOSEN -> {
                    if (ClientHoloClass.needsClass()) {
                        ClientHoloClass.toggle();
                    } else {
                        minecraft.setScreen(new com.heavenhell.client.gui.SystemScreen(com.heavenhell.client.gui.SystemScreen.Tab.CHARACTER));
                    }
                }
                default -> minecraft.player.displayClientMessage(Component.translatable("message.heavenhell.not_recognized"), true);
            }
        }

        while (ModKeybinds.TRANSFORM.consumeClick()) {
            if (minecraft.screen == null && ClientPlayerData.isActive()) {
                com.heavenhell.network.ModNetwork.sendToServer(new com.heavenhell.network.packet.C2SToggleFormPacket());
            }
        }

        while (ModKeybinds.OPEN_SKILLS.consumeClick()) {
            if (minecraft.screen == null && ClientPlayerData.isActive()
                    && ClientPlayerData.getSystemClass() != SystemClass.NONE) {
                minecraft.setScreen(new com.heavenhell.client.gui.SystemScreen(com.heavenhell.client.gui.SystemScreen.Tab.SKILLS));
            }
        }

        boolean canCast = minecraft.screen == null && ClientPlayerData.isActive()
                && ClientPlayerData.getSystemClass() != SystemClass.NONE && !ClientAwakeningState.isCinematic();
        for (int i = 0; i < ModKeybinds.SKILL_SLOTS.length; i++) {
            boolean pressed = false;
            while (ModKeybinds.SKILL_SLOTS[i].consumeClick()) {
                pressed = true;
            }
            if (pressed && canCast) {
                ModNetwork.sendToServer(new C2SCastSkillPacket(i));
                com.heavenhell.skill.Skill skill = com.heavenhell.skill.Skills.get(ClientPlayerData.getEquipped(i));
                if (skill != null && skill.isCharged() && com.heavenhell.client.ClientCharge.slot() < 0) {
                    com.heavenhell.client.ClientCharge.begin(i);
                }
            }
            // Las habilidades de carga se lanzan al soltar la tecla (o si se abre una ventana).
            if (com.heavenhell.client.ClientCharge.slot() == i && (!ModKeybinds.SKILL_SLOTS[i].isDown() || !canCast)) {
                com.heavenhell.client.GlyphDraw.send();
                ModNetwork.sendToServer(new C2SCastSkillPacket(i, true));
                com.heavenhell.client.ClientCharge.end();
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!ClientAwakeningState.isCinematic() || !HHConfig.CLIENT.cameraShakeEnabled.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        float climax = ClientAwakeningState.climax((float) event.getPartialTick());
        double intensity = (0.15D + 0.85D * Math.pow(climax, 1.4D)) * HHConfig.CLIENT.cameraShakeIntensity.get();
        if (!ClientAwakeningState.isActive()) {
            // En la secuela el temblor se apaga con la secuela, sin el suelo mínimo de la secuencia.
            intensity = climax * 0.9D * HHConfig.CLIENT.cameraShakeIntensity.get();
        }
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
        if (minecraft.screen != null || !(ClientHoloChoice.isActive() || ClientHoloClass.isActive())
                || !minecraft.mouseHandler.isMouseGrabbed()) {
            return;
        }
        if (ClientHoloChoice.onClick() || ClientHoloClass.onClick()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPlayerData.reset();
        ClientAwakeningState.reset();
        ClientHoloChoice.close();
        ClientHoloClass.reset();
        ClientSkillState.reset();
        SystemNotifications.clear();
        SystemHud.clear();
    }
}
