package com.heavenhell.client.render.magic;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.render.HHRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Pincel de los efectos mágicos: sprites animados, planos en el suelo, cintas, cristales y rocas, todo con textura y a
 * plena luz. Cada llamada pide su propio buffer, así que se pueden mezclar capas en cualquier orden.
 */
final class Vfx {

    /** Una tira vertical de cuadros en textures/vfx. */
    record Sheet(ResourceLocation texture, int frames) {
        static Sheet of(String name, int frames) {
            return new Sheet(new ResourceLocation(HeavenHellMod.MODID, "textures/vfx/" + name + ".png"), frames);
        }
    }

    static final int WHITE = 0xFFFFFF;

    final PoseStack pose;
    private final MultiBufferSource buffers;
    private final Quaternionf facing;
    private final float cameraYaw;
    /** Normal "hacia arriba" tomada antes de girar nada: así la luz no oscurece las caras según para dónde miren. */
    private final Vector3f up;

    Vfx(PoseStack pose, MultiBufferSource buffers, Quaternionf facing, Camera camera) {
        this.pose = pose;
        this.buffers = buffers;
        this.facing = facing;
        this.cameraYaw = camera.getYRot();
        this.up = new Matrix3f(pose.last().normal()).transform(new Vector3f(0.0F, 1.0F, 0.0F));
    }

    /** Si la cámara está metida dentro de este cilindro (centrado en el origen): ahí lo que lo rodea taparía todo. */
    boolean cameraInside(float radius, float height) {
        Vector3f eye = new Matrix4f(pose.last().pose()).invert().transformPosition(new Vector3f());
        return eye.x * eye.x + eye.z * eye.z < radius * radius && eye.y > -0.5F && eye.y < height;
    }

    void push() {
        pose.pushPose();
    }

    void pop() {
        pose.popPose();
    }

    void move(double x, double y, double z) {
        pose.translate(x, y, z);
    }

    void yaw(float degrees) {
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
    }

    void pitch(float degrees) {
        pose.mulPose(Axis.XP.rotationDegrees(degrees));
    }

    void roll(float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    /** Deja +Z apuntando hacia (yRot, xRot) al estilo de Minecraft. */
    void aim(float yRot, float xRot) {
        yaw(-yRot);
        pitch(xRot);
    }

    private VertexConsumer buffer(Sheet sheet, boolean glow) {
        return buffers.getBuffer(glow ? HHRenderTypes.spriteGlow(sheet.texture())
                : RenderType.entityTranslucentEmissive(sheet.texture()));
    }

    /** Cuadrilátero libre. uv va de 0 a 1 dentro del cuadro elegido; u puede pasar de 1 para repetir. */
    void quad(Sheet sheet, int frame, float[] a, float[] b, float[] c, float[] d,
              float u0, float v0, float u1, float v1, int color, float alpha, boolean glow) {
        if (alpha <= 0.02F) {
            return;
        }
        VertexConsumer out = buffer(sheet, glow);
        int f = Math.floorMod(frame, sheet.frames());
        float top = (f + v0) / sheet.frames();
        float bottom = (f + v1) / sheet.frames();
        float k = Mth.clamp(alpha, 0.0F, 1.0F);
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int bl = color & 0xFF;
        int al = (int) (k * 255.0F);
        if (glow) {     // sumando luz no hay alfa: se apaga bajando el color
            r = (int) (r * k);
            g = (int) (g * k);
            bl = (int) (bl * k);
            al = 255;
        }
        Matrix4f m = pose.last().pose();
        vertex(out, m, a, u0, top, r, g, bl, al);
        vertex(out, m, b, u1, top, r, g, bl, al);
        vertex(out, m, c, u1, bottom, r, g, bl, al);
        vertex(out, m, d, u0, bottom, r, g, bl, al);
    }

    private void vertex(VertexConsumer out, Matrix4f m, float[] p, float u, float v, int r, int g, int b, int a) {
        out.vertex(m, p[0], p[1], p[2]).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(up.x, up.y, up.z).endVertex();
    }

    private void rect(Sheet sheet, int frame, float x0, float y0, float x1, float y1, int color, float alpha, boolean glow) {
        quad(sheet, frame, new float[]{x0, y1, 0}, new float[]{x1, y1, 0}, new float[]{x1, y0, 0}, new float[]{x0, y0, 0},
                0, 0, 1, 1, color, alpha, glow);
    }

    /**
     * Cinta recta de a hasta b que siempre muestra su cara a la cámara, con un grosor en cada punta. lift la acerca un
     * poco al ojo, para apilar capas sin que parpadeen. Se estira medio grosor por punta para cerrar los quiebres.
     */
    void beam(Sheet sheet, Vec3 a, Vec3 b, float half0, float half1, float lift, int color, float alpha, boolean glow) {
        Vector3f eye = new Matrix4f(pose.last().pose()).invert().transformPosition(new Vector3f());
        Vec3 along = b.subtract(a);
        if (along.lengthSqr() < 1.0E-6D) {
            return;
        }
        along = along.normalize();
        Vec3 view = new Vec3(eye.x, eye.y, eye.z).subtract(a.add(b).scale(0.5D)).normalize();
        Vec3 side = along.cross(view);
        if (side.lengthSqr() < 1.0E-6D) {
            return;
        }
        side = side.normalize();
        Vec3 near = view.scale(lift);
        Vec3 start = a.subtract(along.scale(half0 * 0.5D)).add(near);
        Vec3 end = b.add(along.scale(half1 * 0.5D)).add(near);
        quad(sheet, 0, at(start.add(side.scale(half0))), at(end.add(side.scale(half1))),
                at(end.subtract(side.scale(half1))), at(start.subtract(side.scale(half0))), 0, 0, 1, 1, color, alpha, glow);
    }

    private static float[] at(Vec3 v) {
        return new float[]{(float) v.x, (float) v.y, (float) v.z};
    }

    /** Sprite que siempre mira a la cámara, centrado en el origen. */
    void billboard(Sheet sheet, int frame, float half, float roll, int color, float alpha, boolean glow) {
        push();
        pose.mulPose(facing);
        roll(roll);
        rect(sheet, frame, -half, -half, half, half, color, alpha, glow);
        pop();
    }

    /** Como {@link #billboard} pero con ancho y alto distintos. */
    void card(Sheet sheet, int frame, float halfWidth, float halfHeight, float roll, int color, float alpha, boolean glow) {
        push();
        pose.mulPose(facing);
        roll(roll);
        rect(sheet, frame, -halfWidth, -halfHeight, halfWidth, halfHeight, color, alpha, glow);
        pop();
    }

    /** Sprite parado sobre el suelo que gira solo en vertical para mirar a la cámara (llamas). */
    void standing(Sheet sheet, int frame, float halfWidth, float height, int color, float alpha, boolean glow) {
        push();
        yaw(-cameraYaw);
        rect(sheet, frame, -halfWidth, 0, halfWidth, height, color, alpha, glow);
        pop();
    }

    /** Plano vertical centrado, sin girar hacia la cámara (círculos delante de la mano). */
    void panel(Sheet sheet, int frame, float half, int color, float alpha, boolean glow) {
        rect(sheet, frame, -half, -half, half, half, color, alpha, glow);
    }

    /** Plano acostado (círculos en el suelo). */
    void floor(Sheet sheet, int frame, float radius, float spin, int color, float alpha, boolean glow) {
        push();
        yaw(spin);
        quad(sheet, frame, new float[]{-radius, 0, -radius}, new float[]{radius, 0, -radius},
                new float[]{radius, 0, radius}, new float[]{-radius, 0, radius}, 0, 0, 1, 1, color, alpha, glow);
        pop();
    }

    /** Dos planos cruzados a lo largo de -Z: la cabeza de la textura (derecha) queda en el origen. */
    void tail(Sheet sheet, int frame, float length, float half, int color, float alpha, boolean glow) {
        for (int i = 0; i < 2; i++) {
            push();
            roll(45.0F + i * 90.0F);
            quad(sheet, frame, new float[]{0, half, -length}, new float[]{0, half, 0}, new float[]{0, -half, 0},
                    new float[]{0, -half, -length}, 0, 0, 1, 1, color, alpha, glow);
            pop();
        }
    }

    /** Cinta cilíndrica alrededor del eje Y. u0 desplaza la textura para que parezca girar. */
    void band(Sheet sheet, int frame, float bottomRadius, float topRadius, float y0, float y1, float repeat, float u0,
              int color, float alpha, boolean glow) {
        int segments = 24;
        for (int i = 0; i < segments; i++) {
            float a0 = i * Mth.TWO_PI / segments;
            float a1 = (i + 1) * Mth.TWO_PI / segments;
            float c0 = Mth.cos(a0);
            float s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1);
            float s1 = Mth.sin(a1);
            quad(sheet, frame, new float[]{c0 * topRadius, y1, s0 * topRadius}, new float[]{c1 * topRadius, y1, s1 * topRadius},
                    new float[]{c1 * bottomRadius, y0, s1 * bottomRadius}, new float[]{c0 * bottomRadius, y0, s0 * bottomRadius},
                    u0 + i * repeat / segments, 0, u0 + (i + 1) * repeat / segments, 1, color, alpha, glow);
        }
    }

    /** Cristal de seis caras con punta, desde el origen hacia +Y. */
    void crystal(Sheet sheet, float radius, float length, int tint, float alpha) {
        float shoulder = length * 0.68F;
        for (int i = 0; i < 6; i++) {
            float a0 = i * Mth.TWO_PI / 6;
            float a1 = (i + 1) * Mth.TWO_PI / 6;
            float[] b0 = {Mth.cos(a0) * radius * 0.7F, 0, Mth.sin(a0) * radius * 0.7F};
            float[] b1 = {Mth.cos(a1) * radius * 0.7F, 0, Mth.sin(a1) * radius * 0.7F};
            float[] s0 = {Mth.cos(a0) * radius, shoulder, Mth.sin(a0) * radius};
            float[] s1 = {Mth.cos(a1) * radius, shoulder, Mth.sin(a1) * radius};
            float[] tip = {0, length, 0};
            int color = shade(tint, 0.68F + 0.32F * Math.abs(Mth.cos((a0 + a1) * 0.5F)));
            quad(sheet, 0, s0, s1, b1, b0, 0, 0.3F, 1, 1, color, alpha, false);
            quad(sheet, 0, tip, tip, s1, s0, 0, 0, 1, 0.3F, shade(color, 1.15F), alpha, false);
            float[] root = {0, -radius * 0.6F, 0};
            quad(sheet, 0, b0, b1, root, root, 0, 0.8F, 1, 1, shade(color, 0.75F), alpha, false);
        }
    }

    private static final float PHI = 1.618F;
    private static final float[][] ICO = {{-1, PHI, 0}, {1, PHI, 0}, {-1, -PHI, 0}, {1, -PHI, 0}, {0, -1, PHI}, {0, 1, PHI},
            {0, -1, -PHI}, {0, 1, -PHI}, {PHI, 0, -1}, {PHI, 0, 1}, {-PHI, 0, -1}, {-PHI, 0, 1}};
    private static final int[][] FACES = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4},
            {11, 10, 2}, {10, 7, 6}, {7, 1, 8}, {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11},
            {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};

    /** Roca irregular de veinte caras. */
    void rock(Sheet sheet, float radius, int tint) {
        float[][] p = new float[12][3];
        for (int i = 0; i < 12; i++) {
            float k = radius / 1.9F * (0.82F + 0.36F * ((i * 7) % 5) / 4.0F);
            p[i] = new float[]{ICO[i][0] * k, ICO[i][1] * k, ICO[i][2] * k};
        }
        for (int i = 0; i < FACES.length; i++) {
            int[] f = FACES[i];
            float du = (i % 3) * 0.25F;
            float dv = (i % 4) * 0.12F;
            quad(sheet, 0, p[f[0]], p[f[0]], p[f[1]], p[f[2]], du, dv, du + 0.5F, dv + 0.6F,
                    shade(tint, 0.7F + 0.3F * ((i * 3) % 4) / 3.0F), 1.0F, false);
        }
    }

    static int shade(int color, float k) {
        int r = Math.min(255, (int) ((color >> 16 & 0xFF) * k));
        int g = Math.min(255, (int) ((color >> 8 & 0xFF) * k));
        int b = Math.min(255, (int) ((color & 0xFF) * k));
        return r << 16 | g << 8 | b;
    }
}
