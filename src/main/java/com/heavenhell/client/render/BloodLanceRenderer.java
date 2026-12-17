package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.model.BloodLanceModel;
import com.heavenhell.client.model.ModModelLayers;
import com.heavenhell.entity.BloodLanceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Lanza de sangre: un modelo 3D con textura propia (asta de hueso lacado, collar de hierro con púas, hoja de cristal y
 * cintas de sangre que ondean) más los efectos de magia alrededor. Al cargarse, una gota de sangre se estira en la
 * lanza mientras hilos de sangre suben desde el suelo y se enroscan hacia ella; al volar deja una estela de sangre
 * que se afila hacia atrás. Cuanto más carga, más grande y brillante.
 */
public class BloodLanceRenderer extends EntityRenderer<BloodLanceEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/blood_lance.png");
    private static final ResourceLocation GLOW = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/blood_lance_glow.png");
    private static final float TAU = (float) (Math.PI * 2.0D);
    private static final float[] INK = {0.26F, 0.015F, 0.04F};
    private static final float[] RIM = {0.86F, 0.16F, 0.22F};
    private static final float[] CORE = {1.0F, 0.70F, 0.72F};

    private final BloodLanceModel model;

    public BloodLanceRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new BloodLanceModel(context.bakeLayer(ModModelLayers.BLOOD_LANCE));
    }

    @Override
    public ResourceLocation getTextureLocation(BloodLanceEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(BloodLanceEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(BloodLanceEntity e, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = e.tickCount + partialTick;
        boolean flying = e.isFlying();
        float charge = e.getCharge();
        float g = flying ? 1.0F : ease(age / 10.0F);
        float yaw = Mth.rotLerp(partialTick, e.yRotO, e.getYRot());
        float pitch = Mth.lerp(partialTick, e.xRotO, e.getXRot());
        float yr = yaw * ((float) Math.PI / 180.0F);
        float pr = pitch * ((float) Math.PI / 180.0F);
        float dx = -Mth.sin(yr) * Mth.cos(pr);
        float dy = -Mth.sin(pr);
        float dz = Mth.cos(yr) * Mth.cos(pr);
        float size = flying ? 0.7F + 0.65F * charge : (0.55F + 0.35F * charge) * (0.3F + 0.7F * g);

        Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double ex = Mth.lerp(partialTick, e.xo, e.getX());
        double ey = Mth.lerp(partialTick, e.yo, e.getY());
        double ez = Mth.lerp(partialTick, e.zo, e.getZ());
        float[] cam = {(float) (camPos.x - ex), (float) (camPos.y - ey), (float) (camPos.z - ez)};
        float seed = (e.getId() * 0.6180339F) % 7.0F;

        pose.pushPose();
        Matrix4f m = pose.last().pose();

        // ---- sangre oscura translúcida: hilos que suben del suelo (carga) o estela (vuelo)
        VertexConsumer body = buffer.getBuffer(HHRenderTypes.AURA_BODY);
        if (flying) {
            trail(body, null, m, cam, dx, dy, dz, size, charge, age, seed, true);
        } else {
            streams(body, null, m, cam, e, partialTick, age, charge, seed, ex, ey, ez, true);
        }

        // ---- la gota que se estira hasta ser lanza
        if (g < 1.0F) {
            VertexConsumer solid = buffer.getBuffer(HHRenderTypes.AURA_SOLID);
            orb(solid, m, 0.30F * (1.0F - g) + 0.02F, age, seed);
        }

        // ---- el modelo
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        float spin = flying ? age * 26.0F : 5.0F * Mth.sin(age * 0.3F);
        pose.mulPose(Axis.ZP.rotationDegrees(spin));
        float rad = Mth.lerp(g, 0.25F, 1.0F);
        float zs = 0.10F + 0.90F * g;
        pose.scale(-size * rad, -size * rad, size * zs);
        int lit = LightTexture.pack(Math.max(LightTexture.block(light), 11), LightTexture.sky(light));
        model.setupAnim(e, 0.0F, flying ? 1.0F : 0.0F, age, 0.0F, 0.0F);
        model.renderToBuffer(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), lit, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        float pulse = 0.55F + 0.45F * Mth.sin(age * 0.5F);
        float gl = (0.35F + 0.65F * charge) * (0.7F + 0.3F * pulse);
        model.renderToBuffer(pose, buffer.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY, gl, gl, gl, 1.0F);
        pose.popPose();

        // ---- brillo aditivo: borde de los hilos, estela y un halo largo siguiendo el eje de la lanza
        VertexConsumer add = buffer.getBuffer(HHRenderTypes.AURA_ADD);
        if (flying) {
            trail(null, add, m, cam, dx, dy, dz, size, charge, age, seed, false);
        } else {
            streams(null, add, m, cam, e, partialTick, age, charge, seed, ex, ey, ez, false);
        }
        float halo = (0.16F + 0.30F * charge) * (0.75F + 0.25F * pulse) * g;
        float hl = 2.2F * size;
        ribbon(add, m, new float[][] {{-dx * 1.5F * size, -dy * 1.5F * size, -dz * 1.5F * size},
                        {dx * hl, dy * hl, dz * hl}},
                new float[] {0.5F * size, 0.5F * size}, cam, RIM, 0.0F, RIM, halo);
        pose.popPose();
    }

    // ------------------------------------------------------------------ hilos de sangre que se juntan

    private static void streams(VertexConsumer body, VertexConsumer add, Matrix4f m, float[] cam, BloodLanceEntity e,
                                float partial, float age, float charge, float seed, double ex, double ey, double ez, boolean pass) {
        Entity owner = e.level().getEntity(e.getOwnerEntityId());
        double ox = owner != null ? Mth.lerp(partial, owner.xo, owner.getX()) : ex;
        double oy = owner != null ? Mth.lerp(partial, owner.yo, owner.getY()) : ey - 1.5D;
        double oz = owner != null ? Mth.lerp(partial, owner.zo, owner.getZ()) : ez;
        final int n = 7;
        for (int k = 0; k < n; k++) {
            float a = k * TAU / n + age * 0.035F + seed;
            float reach = 2.1F + 0.5F * noise(seed + k, 0.7F);
            float sx = (float) (ox + Mth.cos(a) * reach - ex);
            float sy = (float) (oy + 0.03D - ey);
            float sz = (float) (oz + Mth.sin(a) * reach - ez);
            float head = ease((age - k * 1.2F) / 10.0F);
            if (head <= 0.0F) {
                continue;
            }
            int pts = 16;
            float[][] p = new float[pts][3];
            float[] w = new float[pts];
            for (int j = 0; j < pts; j++) {
                float f = j / (float) (pts - 1);
                float t = f * head;
                float u = (float) Math.pow(t, 1.35D);
                float swirl = (1.0F - u) * 1.9F;
                float cx = sx * (1.0F - u);
                float cz = sz * (1.0F - u);
                float cs = Mth.cos(swirl);
                float sn = Mth.sin(swirl);
                p[j][0] = cx * cs - cz * sn;
                p[j][2] = cx * sn + cz * cs;
                p[j][1] = sy * (1.0F - u) + 0.7F * Mth.sin(u * (float) Math.PI);
                float pulse = 0.35F + 0.65F * Math.max(0.0F, Mth.sin(f * 8.0F - age * 0.9F + k * 1.7F));
                w[j] = (0.05F + 0.12F * charge) * pulse * (1.0F - 0.5F * f) + 0.012F;
            }
            if (pass) {
                ribbon(body, m, p, w, cam, INK, 0.0F, INK, 0.9F);
            } else {
                float[] thin = new float[pts];
                for (int j = 0; j < pts; j++) {
                    thin[j] = w[j] * 0.35F;
                }
                ribbon(add, m, p, thin, cam, RIM, 0.0F, CORE, 0.6F);
            }
        }
    }

    // ------------------------------------------------------------------ estela al volar

    private static void trail(VertexConsumer body, VertexConsumer add, Matrix4f m, float[] cam, float dx, float dy, float dz,
                              float size, float charge, float age, float seed, boolean pass) {
        float len = 3.0F + 7.0F * charge;
        int n = 18;
        for (int strand = 0; strand < 3; strand++) {
            float[][] p = new float[n][3];
            float[] w = new float[n];
            for (int j = 0; j < n; j++) {
                float f = j / (float) (n - 1);
                float back = 1.4F * size + f * len;
                float sway = (strand == 0 ? 0.0F : 0.22F) * f * noise(seed + strand * 2.0F, f * 5.0F + age * 0.25F);
                float sway2 = (strand == 0 ? 0.0F : 0.22F) * f * noise(seed + strand * 3.0F + 1.0F, f * 4.0F - age * 0.3F);
                p[j][0] = -dx * back + sway;
                p[j][1] = -dy * back + sway2 - 0.12F * f * f;
                p[j][2] = -dz * back - sway;
                float base = strand == 0 ? 0.34F : 0.16F;
                w[j] = base * size * (float) Math.pow(1.0F - f, 0.9D) + 0.01F;
            }
            if (pass) {
                ribbon(body, m, p, w, cam, INK, 0.0F, INK, strand == 0 ? 0.85F : 0.55F);
            } else if (strand < 2) {
                float[] thin = new float[n];
                for (int j = 0; j < n; j++) {
                    thin[j] = w[j] * 0.3F;
                }
                ribbon(add, m, p, thin, cam, RIM, 0.0F, CORE, 0.7F);
            }
        }
    }

    // ------------------------------------------------------------------ geometría

    /** Gota de sangre brillante: esfera que tiembla, sombreada a mano con un brillo especular. */
    private static void orb(VertexConsumer c, Matrix4f m, float r, float age, float seed) {
        int lat = 9;
        int lon = 14;
        float lx = -0.45F;
        float ly = 0.75F;
        float lz = -0.5F;
        for (int i = 0; i < lat; i++) {
            float a0 = (float) Math.PI * (i / (float) lat - 0.5F);
            float a1 = (float) Math.PI * ((i + 1) / (float) lat - 0.5F);
            for (int j = 0; j < lon; j++) {
                float b0 = TAU * j / lon;
                float b1 = TAU * (j + 1) / lon;
                float[][] q = {{a0, b0}, {a1, b0}, {a1, b1}, {a0, b1}};
                for (float[] v : q) {
                    float nx = Mth.cos(v[0]) * Mth.cos(v[1]);
                    float ny = Mth.sin(v[0]);
                    float nz = Mth.cos(v[0]) * Mth.sin(v[1]);
                    float wob = 1.0F + 0.1F * Mth.sin(v[1] * 3.0F + age * 0.7F + seed) * Mth.cos(v[0] * 2.0F + age * 0.5F);
                    float diff = Math.max(0.0F, nx * lx + ny * ly + nz * lz) * 0.9F;
                    float spec = (float) Math.pow(Math.max(0.0F, nx * -0.3F + ny * 0.7F + nz * -0.65F), 18.0D) * 0.75F;
                    float rr = 0.20F + 0.65F * diff + spec;
                    float gg = 0.012F + 0.10F * diff + spec * 0.55F;
                    float bb = 0.03F + 0.12F * diff + spec * 0.6F;
                    c.vertex(m, nx * r * wob, ny * r * wob, nz * r * wob).color(Mth.clamp(rr, 0.0F, 1.0F), Mth.clamp(gg, 0.0F, 1.0F), Mth.clamp(bb, 0.0F, 1.0F), 1.0F).endVertex();
                }
            }
        }
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float noise(float a, float b) {
        return 0.5F * Mth.sin(a * 12.9898F + b * 78.233F) + 0.5F * Mth.sin(a * 4.1F - b * 3.7F + 1.3F);
    }

    private static void vert(VertexConsumer c, Matrix4f m, float x, float y, float z, float[] col, float a) {
        c.vertex(m, x, y, z).color(col[0], col[1], col[2], Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }

    /** Cinta que siempre mira a la cámara, con bordes transparentes que se funden con el fondo. */
    private static void ribbon(VertexConsumer c, Matrix4f m, float[][] p, float[] w, float[] cam,
                               float[] edge, float ea, float[] core, float ca) {
        int n = p.length;
        float[][] l = new float[n][3];
        float[][] r = new float[n][3];
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1);
            int b = Math.min(n - 1, i + 1);
            float tx = p[b][0] - p[a][0];
            float ty = p[b][1] - p[a][1];
            float tz = p[b][2] - p[a][2];
            float vx = cam[0] - p[i][0];
            float vy = cam[1] - p[i][1];
            float vz = cam[2] - p[i][2];
            float sx = ty * vz - tz * vy;
            float sy = tz * vx - tx * vz;
            float sz = tx * vy - ty * vx;
            float len = Mth.sqrt(sx * sx + sy * sy + sz * sz);
            if (len < 1.0E-4F) {
                sx = 1.0F;
                sy = 0.0F;
                sz = 0.0F;
                len = 1.0F;
            }
            float k = w[i] * 0.5F / len;
            l[i][0] = p[i][0] + sx * k;
            l[i][1] = p[i][1] + sy * k;
            l[i][2] = p[i][2] + sz * k;
            r[i][0] = p[i][0] - sx * k;
            r[i][1] = p[i][1] - sy * k;
            r[i][2] = p[i][2] - sz * k;
        }
        for (int i = 0; i < n - 1; i++) {
            int j = i + 1;
            vert(c, m, l[i][0], l[i][1], l[i][2], edge, ea);
            vert(c, m, p[i][0], p[i][1], p[i][2], core, ca);
            vert(c, m, p[j][0], p[j][1], p[j][2], core, ca);
            vert(c, m, l[j][0], l[j][1], l[j][2], edge, ea);
            vert(c, m, p[i][0], p[i][1], p[i][2], core, ca);
            vert(c, m, r[i][0], r[i][1], r[i][2], edge, ea);
            vert(c, m, r[j][0], r[j][1], r[j][2], edge, ea);
            vert(c, m, p[j][0], p[j][1], p[j][2], core, ca);
        }
    }
}
