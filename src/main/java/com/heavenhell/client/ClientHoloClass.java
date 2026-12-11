package com.heavenhell.client;

import com.heavenhell.classes.SystemClass;
import com.heavenhell.client.gui.HoloClassView;
import com.heavenhell.data.PlayerSystemData.AwakeningState;
import com.heavenhell.faction.Faction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Gestiona las ventanas flotantes de la elección de clase. Se invocan solas poco después de elegir facción
 * (o al volver a entrar si todavía no se eligió) y se pueden cerrar y volver a abrir con la tecla del Sistema.
 */
public final class ClientHoloClass {

    private static final double FOLLOW_DISTANCE = 7.0D;
    /** Ticks que se espera tras elegir facción para que termine la ceremonia antes de mostrar las clases. */
    private static final int AUTO_OPEN_DELAY = 110;

    private static HoloClassView view;
    private static ResourceKey<Level> dimension;
    private static int waitTicks;
    private static boolean dismissed;

    private ClientHoloClass() {
    }

    public static boolean isActive() {
        return view != null;
    }

    /** ¿Falta elegir clase? */
    public static boolean needsClass() {
        return ClientPlayerData.getState() == AwakeningState.CHOSEN
                && ClientPlayerData.getFaction() != Faction.NONE
                && ClientPlayerData.getSystemClass() == SystemClass.NONE;
    }

    public static void toggle() {
        if (view != null) {
            dismissed = true;
            close();
        } else {
            forceSummon();
        }
    }

    private static void forceSummon() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || !needsClass()) {
            return;
        }
        view = new HoloClassView(player.getEyePosition(), Math.toRadians(player.getYRot()), ClientPlayerData.getFaction());
        dimension = minecraft.level.dimension();
    }

    public static void close() {
        view = null;
        dimension = null;
    }

    public static void reset() {
        close();
        waitTicks = 0;
        dismissed = false;
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        if (!needsClass()) {
            waitTicks = 0;
            dismissed = false;
            if (view != null) {
                close();
            }
            return;
        }
        if (view == null) {
            if (dismissed || ClientAwakeningState.isCinematic() || minecraft.screen != null) {
                return;
            }
            if (++waitTicks >= AUTO_OPEN_DELAY) {
                forceSummon();
            }
            return;
        }
        if (view.isCloseRequested() || minecraft.level.dimension() != dimension) {
            close();
            return;
        }
        net.minecraft.world.phys.Vec3 anchor = view.getViewPoint();
        double dx = player.getX() - anchor.x;
        double dz = player.getZ() - anchor.z;
        if (dx * dx + dz * dz > FOLLOW_DISTANCE * FOLLOW_DISTANCE) {
            close();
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
