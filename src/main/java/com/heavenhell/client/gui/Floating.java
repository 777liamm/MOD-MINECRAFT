package com.heavenhell.client.gui;

import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Hace que una ventana flote en el aire delante del jugador en vez de estar pegada a la pantalla: tiene un lugar en el
 * espacio, al girar la cabeza se queda atrás y vuelve planeando, se inclina según desde dónde se la mire y se mece.
 */
public final class Floating {

    private static final double FOLLOW = 3.2D;

    /** Lugar en reposo, en fracciones de media pantalla desde el centro. */
    private final float restX;
    private final float restY;
    private Vec3 direction;
    private long last;

    public Floating(float restX, float restY) {
        this.restX = restX;
        this.restY = restY;
    }

    public void reset() {
        direction = null;
    }

    /**
     * Deja el dibujo parado en el punto donde está la ventana: lo que se dibuje alrededor de (0,0) queda flotando ahí.
     * Devuelve false (sin apilar nada) si quedó a la espalda del jugador.
     */
    public boolean begin(GuiGraphics g, int width, int height, int halfWidth) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 look = vec(camera.getLookVector());
        Vec3 right = vec(camera.getLeftVector()).scale(-1.0D);
        Vec3 up = vec(camera.getUpVector());
        double focal = height / 2.0D / Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0D);

        float maxX = Math.max(0.0F, 1.0F - 2.0F * (halfWidth + 6) / width);
        double x = Mth.clamp(restX, -maxX, maxX) * width / 2.0D;
        double y = restY * height / 2.0D;
        Vec3 target = look.add(right.scale(x / focal)).add(up.scale(-y / focal)).normalize();

        long now = Util.getMillis();
        if (direction == null || now - last > 500L) {
            // Aparece un poco más abajo de su sitio y sube hasta él.
            direction = target.add(up.scale(-0.12D)).normalize();
            last = now;
        }
        double k = 1.0D - Math.exp(-(now - last) / 1000.0D * FOLLOW);
        last = now;
        Vec3 next = direction.lerp(target, k);
        direction = next.lengthSqr() < 0.01D ? target : next.normalize();

        double depth = direction.dot(look);
        if (depth < 0.3D) {
            return false;
        }
        double t = now / 1000.0D;
        float px = (float) (width / 2.0D + direction.dot(right) / depth * focal + Math.sin(t * 0.9D + restX * 5.0D) * 1.5D);
        float py = (float) (height / 2.0D - direction.dot(up) / depth * focal + Math.sin(t * 1.7D + restY * 3.0D) * 2.5D);

        // Inclinación: cuanto más al costado está, más de canto se la ve.
        float side = Mth.clamp((px - width / 2.0F) / width, -0.6F, 0.6F);
        float shear = -side * 0.14F;
        float squeeze = 1.0F - Math.abs(side) * 0.22F;

        g.pose().pushPose();
        g.pose().translate(px, py, 0.0F);
        g.pose().mulPoseMatrix(new Matrix4f().m01(shear));
        g.pose().scale(squeeze, 1.0F, 1.0F);
        return true;
    }

    public void end(GuiGraphics g) {
        g.pose().popPose();
    }

    /** La luz que sostiene la ventana: dos líneas tenues debajo y un barrido que la recorre. */
    public static void glow(GuiGraphics g, int x, int y, int w, int h, int accent, float alpha) {
        g.fill(x + 10, y + h + 4, x + w - 10, y + h + 5, UiUtil.withAlpha(accent, alpha * 0.40F));
        g.fill(x + 32, y + h + 7, x + w - 32, y + h + 8, UiUtil.withAlpha(accent, alpha * 0.18F));
        int sweep = y + (int) (Util.getMillis() % 2600L / 2600.0F * h);
        g.fill(x + 1, sweep, x + w - 1, sweep + 1, UiUtil.withAlpha(accent, alpha * 0.22F));
    }

    private static Vec3 vec(Vector3f v) {
        return new Vec3(v.x(), v.y(), v.z());
    }
}
