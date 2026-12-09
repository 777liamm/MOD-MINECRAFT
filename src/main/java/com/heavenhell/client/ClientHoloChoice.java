package com.heavenhell.client;

import com.heavenhell.client.gui.HoloChoiceView;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Gestiona las ventanas flotantes de la elección: invocarlas frente al jugador, mantenerlas mientras
 * la elección esté pendiente y cerrarlas al terminar. Se dibujan desde el overlay del HUD (no son una Screen).
 */
public final class ClientHoloChoice {

    /** Distancia (bloques) a la que se materializan frente al jugador. */
    private static final double SUMMON_DISTANCE = 3.2D;
    /** Si el jugador se aleja más de esto del punto de invocación, las ventanas lo siguen. */
    private static final double FOLLOW_DISTANCE = 7.0D;

    private static HoloChoiceView view;
    private static ResourceKey<Level> dimension;

    private ClientHoloChoice() {
    }

    public static boolean isActive() {
        return view != null;
    }

    /** Materializa las ventanas frente al jugador (si no estaban ya). */
    public static void summon() {
        if (view != null) {
            return;
        }
        forceSummon();
    }

    private static void forceSummon() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        double yaw = Math.toRadians(player.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));
        Vec3 eye = player.getEyePosition();
        Vec3 center = eye.add(forward.scale(SUMMON_DISTANCE)).add(0.0D, 0.15D, 0.0D);
        view = new HoloChoiceView(center, right, eye);
        dimension = minecraft.level.dimension();
    }

    /** Tecla del Sistema: cierra las ventanas si están abiertas, o las invoca de nuevo. */
    public static void toggle() {
        if (view != null) {
            close();
        } else {
            forceSummon();
        }
    }

    public static void close() {
        view = null;
        dimension = null;
    }

    public static void tick(Minecraft minecraft) {
        if (view == null) {
            return;
        }
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null
                || ClientPlayerData.getState() != AwakeningState.PENDING
                || view.isCloseRequested()
                || minecraft.level.dimension() != dimension) {
            close();
            return;
        }
        Vec3 anchor = view.getViewPoint();
        double dx = player.getX() - anchor.x;
        double dz = player.getZ() - anchor.z;
        if (dx * dx + dz * dz > FOLLOW_DISTANCE * FOLLOW_DISTANCE) {
            forceSummon();
            return;
        }
        view.tick();
    }

    public static void render(GuiGraphics graphics, int width, int height, float partialTick) {
        if (view == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.options.hideGui) {
            return;
        }
        double fov = minecraft.options.fov().get();
        view.render(graphics, width, height, partialTick, minecraft.gameRenderer.getMainCamera(), fov);
        if (view.isCloseRequested()) {
            close();
        }
    }

    /** Clic izquierdo con la mira. @return true si tocó un botón (y por tanto no debe golpear). */
    public static boolean onClick() {
        return view != null && view.click();
    }
}
