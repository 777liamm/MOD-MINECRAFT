package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.ShadowRiteEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Dibuja los efectos del Monarca de las sombras con geometría propia (sin texturas): cintas de humo que siempre miran a
 * la cámara, anillos con marcas de sello, garras y estelas. Cada efecto tiene su propia semilla para que no salgan
 * iguales. Orden de dibujo: primero todo lo opaco-translúcido (la masa oscura) y después lo aditivo (el borde que brilla).
 */
public class ShadowRiteRenderer extends EntityRenderer<ShadowRiteEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/aura_slash_dark.png");
    private static final float TAU = (float) (Math.PI * 2.0D);

    // Humo oscuro del cuerpo, brillo violeta apagado del borde y un núcleo claro muy pequeño.
    private static final float[] INK = {0.045F, 0.035F, 0.080F};
    private static final float[] RIM = {0.40F, 0.29F, 0.72F};
    private static final float[] CORE = {0.80F, 0.72F, 1.00F};

    // Sangre del Vampiro: carmesí oscuro con borde rojo vivo y núcleo rosado.
    private static final float[] B_INK = {0.30F, 0.02F, 0.05F};
    private static final float[] B_RIM = {0.86F, 0.17F, 0.23F};
    private static final float[] B_CORE = {1.00F, 0.72F, 0.74F};

    /** Paleta del efecto que se está dibujando (el render ocurre en un solo hilo). */
    private static float[] cInk = INK;
    private static float[] cRim = RIM;
    private static float[] cCore = CORE;

    public ShadowRiteRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowRiteEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(ShadowRiteEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ShadowRiteEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = e.tickCount + partialTick;
        float life = e.getLifeTicks();
        if (age >= life) {
            return;
        }
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        float[] c = {
                (float) (cam.x - Mth.lerp(partialTick, e.xo, e.getX())),
                (float) (cam.y - Mth.lerp(partialTick, e.yo, e.getY())),
                (float) (cam.z - Mth.lerp(partialTick, e.zo, e.getZ()))};
        float seed = (e.getId() * 0.6180339F) % 7.0F;
        boolean blood = e.getKind() >= ShadowRiteEntity.BLOOD_BURST;
        cInk = blood ? B_INK : INK;
        cRim = blood ? B_RIM : RIM;
        cCore = blood ? B_CORE : CORE;
        pose.pushPose();
        Matrix4f m = pose.last().pose();
        VertexConsumer body = buffer.getBuffer(HHRenderTypes.AURA_BODY);
        switch (e.getKind()) {
            case ShadowRiteEntity.GRASP -> grasp(body, null, m, c, e, age, life, seed, true);
            case ShadowRiteEntity.STEP, ShadowRiteEntity.BLOOD_STEP -> step(body, null, m, c, e, age, life, seed, true);
            case ShadowRiteEntity.BLOOD_BURST -> bloodBurst(body, null, m, c, e, age, life, seed, true);
            case ShadowRiteEntity.BITE -> bite(body, null, m, c, e, age, life, seed, true);
            default -> ritual(body, null, m, c, e, age, life, seed, true);
        }
        VertexConsumer add = buffer.getBuffer(HHRenderTypes.AURA_ADD);
        switch (e.getKind()) {
            case ShadowRiteEntity.GRASP -> grasp(null, add, m, c, e, age, life, seed, false);
            case ShadowRiteEntity.STEP, ShadowRiteEntity.BLOOD_STEP -> step(null, add, m, c, e, age, life, seed, false);
            case ShadowRiteEntity.BLOOD_BURST -> bloodBurst(null, add, m, c, e, age, life, seed, false);
            case ShadowRiteEntity.BITE -> bite(null, add, m, c, e, age, life, seed, false);
            default -> ritual(null, add, m, c, e, age, life, seed, false);
        }
        pose.popPose();
    }

    // ------------------------------------------------------------------ ritual de extracción

    private static void ritual(VertexConsumer body, VertexConsumer add, Matrix4f m, float[] cam, ShadowRiteEntity e,
                               float age, float life, float seed, boolean pass) {
        float fadeOut = Mth.clamp((life - age) / 9.0F, 0.0F, 1.0F);
        float radius = 1.9F * Math.max(1.0F, e.getRiteWidth() * 0.8F) * ease(age / 7.0F);
        final int tendrils = 8;
        if (pass) {
            // Mancha oscura bajo el sello.
            ring(body, m, 0.02F, radius * 0.04F, radius, 40, cInk, 0.0F, 0.62F * fadeOut, 0.0F, seed, false);
        } else {
            // Sello: dos anillos que giran en sentidos opuestos, con marcas de runa.
            ring(add, m, 0.03F, radius * 0.93F, radius, 44, cRim, 0.55F * fadeOut, 0.15F * fadeOut, age * 0.04F, seed, true);
            ring(add, m, 0.035F, radius * 0.56F, radius * 0.6F, 32, cRim, 0.4F * fadeOut, 0.4F * fadeOut, -age * 0.07F, seed + 2.0F, true);
            ticks(add, m, 0.04F, radius * 0.6F, radius * 0.9F, 12, 0.05F, age * 0.04F + seed, cRim, 0.55F * fadeOut);
            ticks(add, m, 0.04F, radius * 0.3F, radius * 0.52F, 7, 0.045F, -age * 0.07F, cCore, 0.4F * fadeOut * ease(age / 12.0F));
        }
        for (int k = 0; k < tendrils; k++) {
            float start = 2.0F + k * 1.3F;
            float g = ease((age - start) / 16.0F);
            if (g <= 0.0F) {
                continue;
            }
            float a0 = k * TAU / tendrils + seed;
            int n = 14;
            float[][] p = new float[n][3];
            float[] w = new float[n];
            for (int j = 0; j < n; j++) {
                float f = j / (float) (n - 1);
                float u = f * g;
                float rr = Mth.lerp((float) Math.pow(u, 0.9D), radius * 0.92F, 0.10F);
                float ang = a0 + u * 2.6F + 0.35F * noise(seed + k, u * 3.0F + age * 0.05F);
                p[j][0] = Mth.cos(ang) * rr + 0.12F * noise(k, u * 5.0F + age * 0.2F);
                p[j][1] = 0.06F + 2.5F * (float) Math.pow(u, 0.85D);
                p[j][2] = Mth.sin(ang) * rr + 0.12F * noise(k + 9.0F, u * 5.0F + age * 0.2F);
                w[j] = 0.30F * (float) Math.pow(1.0F - f, 0.65D) * (0.4F + 0.6F * Math.min(1.0F, g * 2.0F)) + 0.015F;
            }
            if (pass) {
                ribbon(body, m, p, w, cam, cInk, 0.0F, cInk, 0.92F * fadeOut);
            } else {
                float[] thin = new float[n];
                for (int j = 0; j < n; j++) {
                    thin[j] = w[j] * 0.35F;
                }
                ribbon(add, m, p, thin, cam, cRim, 0.0F, cRim, 0.65F * fadeOut);
            }
        }
        // Columna: la silueta se condensa en el centro y se queda quieta hasta que la sombra se alza.
        float col = ease((age - 14.0F) / 12.0F);
        if (col > 0.0F) {
            float h = 1.95F * col;
            float hw = 0.5F * (1.0F - 0.25F * col);
            for (int k = 0; k < 3; k++) {
                float a = k * TAU / 6.0F + seed + age * 0.02F;
                float dx = Mth.cos(a) * hw;
                float dz = Mth.sin(a) * hw;
                if (pass) {
                    vert(body, m, -dx, 0.0F, -dz, cInk, 0.85F * fadeOut);
                    vert(body, m, dx, 0.0F, dz, cInk, 0.85F * fadeOut);
                    vert(body, m, dx * 0.45F, h, dz * 0.45F, cInk, 0.0F);
                    vert(body, m, -dx * 0.45F, h, -dz * 0.45F, cInk, 0.0F);
                } else {
                    vert(add, m, -dx, 0.0F, -dz, cRim, 0.30F * fadeOut);
                    vert(add, m, dx, 0.0F, dz, cRim, 0.30F * fadeOut);
                    vert(add, m, dx * 0.45F, h, dz * 0.45F, cRim, 0.0F);
                    vert(add, m, -dx * 0.45F, h, -dz * 0.45F, cRim, 0.0F);
                }
            }
        }
        if (!pass) {
            float flash = Mth.clamp(1.0F - Math.abs(age - 27.0F) / 4.0F, 0.0F, 1.0F);
            if (flash > 0.0F) {
                ring(add, m, 0.05F, radius * 0.2F, radius * 0.7F, 32, cCore, 0.0F, 0.55F * flash, 0.0F, seed, false);
            }
        }
    }

    // ------------------------------------------------------------------ garras que atan al objetivo

    private static void grasp(VertexConsumer body, VertexConsumer add, Matrix4f m, float[] cam, ShadowRiteEntity e,
                              float age, float life, float seed, boolean pass) {
        float h = Math.max(1.0F, e.getRiteHeight());
        float r0 = Math.max(1.0F, e.getRiteWidth() * 0.9F + 0.6F);
        float retreat = ease((life - age) / 9.0F);
        final int claws = 7;
        if (pass) {
            ring(body, m, 0.02F, r0 * 0.05F, r0 * 0.95F * ease(age / 6.0F), 36, cInk, 0.0F, 0.6F * retreat, 0.0F, seed, false);
        } else {
            ring(add, m, 0.03F, r0 * 0.85F * ease(age / 6.0F), r0 * 0.95F * ease(age / 6.0F), 40, cRim, 0.5F * retreat, 0.1F * retreat, age * 0.05F, seed, true);
        }
        for (int k = 0; k < claws; k++) {
            float g = ease((age - k * 0.9F) / 10.0F) * retreat;
            if (g <= 0.0F) {
                continue;
            }
            float a0 = k * TAU / claws + seed;
            int n = 12;
            float[][] p = new float[n][3];
            float[] w = new float[n];
            for (int j = 0; j < n; j++) {
                float f = j / (float) (n - 1);
                float u = f * g;
                float rr = r0 * (1.0F - 0.78F * (float) Math.pow(u, 1.3D));
                float ang = a0 + u * 0.9F + 0.25F * noise(seed + k, u * 4.0F);
                p[j][0] = Mth.cos(ang) * rr;
                p[j][1] = 0.04F + h * 1.05F * (float) Math.pow(u, 0.9D);
                p[j][2] = Mth.sin(ang) * rr;
                w[j] = (0.36F * (float) Math.pow(1.0F - f, 0.55D) + 0.02F) * (1.0F + 0.3F * Mth.sin(j * 2.1F + k))
                        * (0.4F + 0.6F * Math.min(1.0F, g * 3.0F));
            }
            if (pass) {
                ribbon(body, m, p, w, cam, cInk, 0.0F, cInk, 0.95F * retreat);
            } else {
                float[] thin = new float[n];
                for (int j = 0; j < n; j++) {
                    thin[j] = w[j] * 0.3F;
                }
                ribbon(add, m, p, thin, cam, cRim, 0.0F, cCore, 0.7F * retreat);
            }
        }
        if (!pass) {
            // Hilos que se enroscan al cuerpo del objetivo.
            for (int k = 0; k < 4; k++) {
                int n = 16;
                float[][] p = new float[n][3];
                float[] w = new float[n];
                for (int j = 0; j < n; j++) {
                    float f = j / (float) (n - 1);
                    float ang = age * 0.35F + k * TAU / 4.0F + f * 5.0F;
                    float rr = e.getRiteWidth() * 0.55F + 0.12F * Mth.sin(f * 7.0F + seed);
                    p[j][0] = Mth.cos(ang) * rr;
                    p[j][1] = f * h * ease((age - 6.0F) / 8.0F);
                    p[j][2] = Mth.sin(ang) * rr;
                    w[j] = 0.07F * Mth.sin(f * (float) Math.PI) + 0.01F;
                }
                ribbon(add, m, p, w, cam, cRim, 0.0F, cRim, 0.55F * retreat * ease((age - 6.0F) / 6.0F));
            }
        }
    }

    // ------------------------------------------------------------------ estela del paso de sombra

    private static void step(VertexConsumer body, VertexConsumer add, Matrix4f m, float[] cam, ShadowRiteEntity e,
                             float age, float life, float seed, boolean pass) {
        Vec3 d = e.getDelta();
        float fade = Mth.clamp((life - age) / (life * 0.65F), 0.0F, 1.0F);
        float head = ease(age / 4.0F);
        for (int layer = 0; layer < 3; layer++) {
            int n = 18;
            float[][] p = new float[n][3];
            float[] w = new float[n];
            for (int j = 0; j < n; j++) {
                float f = j / (float) (n - 1) * head;
                float sway = (layer == 0 ? 0.0F : 0.28F) * Mth.sin(f * (float) Math.PI) * noise(seed + layer * 3.0F, f * 4.0F + age * 0.1F);
                p[j][0] = (float) d.x * f + sway;
                p[j][1] = 1.0F + (float) d.y * f + 0.5F * sway;
                p[j][2] = (float) d.z * f - sway;
                float prof = (float) Math.pow(Math.max(0.0F, Mth.sin(j / (float) (n - 1) * (float) Math.PI)), 0.7D);
                w[j] = (layer == 0 ? 0.62F : 0.36F) * prof * (1.0F - 0.5F * age / life) + 0.03F;
            }
            if (pass) {
                ribbon(body, m, p, w, cam, cInk, 0.0F, cInk, (layer == 0 ? 0.9F : 0.6F) * fade);
            } else if (layer < 2) {
                float[] thin = new float[n];
                for (int j = 0; j < n; j++) {
                    thin[j] = w[j] * 0.22F;
                }
                ribbon(add, m, p, thin, cam, cRim, 0.0F, cCore, 0.65F * fade);
            }
        }
        // Estallido de tinta en la salida y en la llegada: espinas que salen hacia todos lados y un anillo en el suelo.
        float burst = ease(age / 5.0F);
        float burstFade = Mth.clamp((life - age) / (life * 0.7F), 0.0F, 1.0F);
        for (int end = 0; end < 2; end++) {
            float ox = end == 0 ? 0.0F : (float) d.x;
            float oy = end == 0 ? 0.0F : (float) d.y;
            float oz = end == 0 ? 0.0F : (float) d.z;
            if (!pass) {
                ring(add, m, oy + 0.04F, 0.2F + 1.3F * burst, 0.3F + 1.4F * burst, 28, cRim, 0.0F, 0.5F * burstFade, 0.0F, seed + end, false);
            }
            for (int k = 0; k < 9; k++) {
                float a = k * TAU / 9.0F + seed * 2.0F + end;
                float el = 0.9F * noise(seed + k, end * 5.0F);
                float len = (0.9F + 0.7F * (0.5F + 0.5F * noise(k, seed))) * burst;
                int n = 5;
                float[][] p = new float[n][3];
                float[] w = new float[n];
                for (int j = 0; j < n; j++) {
                    float f = j / (float) (n - 1);
                    p[j][0] = ox + Mth.cos(a) * Mth.cos(el) * len * f;
                    p[j][1] = oy + 1.0F + Mth.sin(el) * len * f - 0.25F * f * f * len;
                    p[j][2] = oz + Mth.sin(a) * Mth.cos(el) * len * f;
                    w[j] = 0.16F * (1.0F - f) + 0.01F;
                }
                if (pass) {
                    ribbon(body, m, p, w, cam, cInk, 0.0F, cInk, 0.9F * burstFade);
                } else {
                    float[] thin = new float[n];
                    for (int j = 0; j < n; j++) {
                        thin[j] = w[j] * 0.3F;
                    }
                    ribbon(add, m, p, thin, cam, cRim, 0.0F, cRim, 0.55F * burstFade);
                }
            }
        }
    }

    // ------------------------------------------------------------------ estallido de sangre

    /** La sangre revienta: espinas que salen en todas direcciones y se doblan hacia abajo, gotas sueltas y un destello. */
    private static void bloodBurst(VertexConsumer body, VertexConsumer add, Matrix4f m, float[] cam, ShadowRiteEntity e,
                                   float age, float life, float seed, boolean pass) {
        float size = Math.max(0.4F, e.getRiteHeight());
        float grow = ease(age / 4.0F);
        float fade = Mth.clamp((life - age) / (life * 0.6F), 0.0F, 1.0F);
        final int spikes = 13;
        for (int k = 0; k < spikes; k++) {
            float a = k * TAU / spikes + seed + 0.3F * noise(seed, k);
            float el = 0.95F * noise(seed + k, 1.3F);
            float len = (0.6F + 0.9F * (0.5F + 0.5F * noise(k, seed))) * size * grow;
            int n = 6;
            float[][] p = new float[n][3];
            float[] w = new float[n];
            for (int j = 0; j < n; j++) {
                float f = j / (float) (n - 1);
                p[j][0] = Mth.cos(a) * Mth.cos(el) * len * f;
                p[j][1] = Mth.sin(el) * len * f - 0.4F * len * f * f;
                p[j][2] = Mth.sin(a) * Mth.cos(el) * len * f;
                w[j] = 0.2F * size * (float) Math.pow(1.0F - f, 0.8D) + 0.012F;
            }
            if (pass) {
                ribbon(body, m, p, w, cam, cInk, 0.0F, cInk, 0.95F * fade);
            } else {
                float[] thin = new float[n];
                for (int j = 0; j < n; j++) {
                    thin[j] = w[j] * 0.3F;
                }
                ribbon(add, m, p, thin, cam, cRim, 0.0F, cRim, 0.6F * fade);
                // gota suelta que se separa de la punta
                float f2 = 1.0F + 0.25F * grow;
                float gx = Mth.cos(a) * Mth.cos(el) * len * f2;
                float gy = Mth.sin(el) * len * f2 - 0.4F * len * f2 * f2;
                float gz = Mth.sin(a) * Mth.cos(el) * len * f2;
                float[][] dp = {{gx, gy, gz}, {gx * 1.06F, gy - 0.05F * size, gz * 1.06F}};
                ribbon(add, m, dp, new float[] {0.07F * size, 0.04F * size}, cam, cRim, 0.0F, cCore, 0.8F * fade);
            }
        }
        if (!pass && age < 4.0F) {
            float fl = (1.0F - age / 4.0F) * 0.85F;
            float r = 0.9F * size * (0.4F + 0.6F * grow);
            ribbon(add, m, new float[][] {{-r, 0, 0}, {r, 0, 0}}, new float[] {0.16F * size, 0.16F * size}, cam, cCore, 0.0F, cCore, fl);
            ribbon(add, m, new float[][] {{0, -r, 0}, {0, r, 0}}, new float[] {0.16F * size, 0.16F * size}, cam, cCore, 0.0F, cCore, fl);
            ribbon(add, m, new float[][] {{0, 0, -r}, {0, 0, r}}, new float[] {0.16F * size, 0.16F * size}, cam, cCore, 0.0F, cCore, fl);
        }
    }

    // ------------------------------------------------------------------ mordisco: la sangre fluye hacia el vampiro

    private static void bite(VertexConsumer body, VertexConsumer add, Matrix4f m, float[] cam, ShadowRiteEntity e,
                             float age, float life, float seed, boolean pass) {
        Vec3 d = e.getDelta();
        float fade = Mth.clamp((life - age) / (life * 0.5F), 0.0F, 1.0F);
        float head = ease(age / 4.0F);
        for (int lane = 0; lane < 3; lane++) {
            int n = 20;
            float[][] p = new float[n][3];
            float[] w = new float[n];
            for (int j = 0; j < n; j++) {
                float f = j / (float) (n - 1);
                float fh = f * head;
                float sway = (lane - 1) * 0.2F * Mth.sin(fh * (float) Math.PI) + 0.1F * noise(seed + lane, fh * 5.0F + age * 0.3F);
                p[j][0] = (float) d.x * fh + sway;
                p[j][1] = 1.2F + ((float) d.y + 0.1F) * fh + 0.45F * Mth.sin(fh * (float) Math.PI);
                p[j][2] = (float) d.z * fh - sway;
                float prof = Mth.sin(f * (float) Math.PI);
                float pulse = 0.3F + 0.7F * Math.max(0.0F, Mth.sin(f * 9.0F - age * 1.1F + lane * 2.0F));
                w[j] = 0.17F * pulse * (float) Math.pow(Math.max(0.0F, prof), 0.6D) + 0.012F;
            }
            if (pass) {
                ribbon(body, m, p, w, cam, cInk, 0.0F, cInk, 0.95F * fade);
            } else {
                float[] thin = new float[n];
                for (int j = 0; j < n; j++) {
                    thin[j] = w[j] * 0.3F;
                }
                ribbon(add, m, p, thin, cam, cRim, 0.0F, cCore, 0.7F * fade);
            }
        }
    }

    // ------------------------------------------------------------------ geometría

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Ruido barato en [-1, 1]: lo justo para que las curvas no sean perfectas. */
    private static float noise(float a, float b) {
        return 0.5F * Mth.sin(a * 12.9898F + b * 78.233F) + 0.5F * Mth.sin(a * 4.1F - b * 3.7F + 1.3F);
    }

    private static void vert(VertexConsumer c, Matrix4f m, float x, float y, float z, float[] col, float a) {
        c.vertex(m, x, y, z).color(col[0], col[1], col[2], Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }

    /**
     * Cinta que siempre mira a la cámara. Los bordes llevan el color y la transparencia de `edge`/`ea`, el eje el de
     * `core`/`ca`, así se funde con el fondo en vez de cortar.
     */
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

    /** Anillo plano en el suelo; con `runes` se parte en arcos de distinto largo, como un sello dibujado a mano. */
    private static void ring(VertexConsumer c, Matrix4f m, float y, float rIn, float rOut, int segs, float[] col,
                             float aIn, float aOut, float rot, float seed, boolean runes) {
        for (int i = 0; i < segs; i++) {
            if (runes && ((i * 7 + (int) (seed * 10.0F)) % 5 == 0)) {
                continue;
            }
            float a0 = rot + i * TAU / segs;
            float a1 = rot + (i + 1) * TAU / segs;
            vert(c, m, Mth.cos(a0) * rIn, y, Mth.sin(a0) * rIn, col, aIn);
            vert(c, m, Mth.cos(a0) * rOut, y, Mth.sin(a0) * rOut, col, aOut);
            vert(c, m, Mth.cos(a1) * rOut, y, Mth.sin(a1) * rOut, col, aOut);
            vert(c, m, Mth.cos(a1) * rIn, y, Mth.sin(a1) * rIn, col, aIn);
        }
    }

    /** Marcas radiales cortas entre dos radios, para el estilo de sello. */
    private static void ticks(VertexConsumer c, Matrix4f m, float y, float rIn, float rOut, int count, float halfWidth,
                              float rot, float[] col, float a) {
        for (int i = 0; i < count; i++) {
            float ang = rot + i * TAU / count;
            float cx = Mth.cos(ang);
            float sz = Mth.sin(ang);
            float px = -sz * halfWidth;
            float pz = cx * halfWidth;
            vert(c, m, cx * rIn - px, y, sz * rIn - pz, col, a);
            vert(c, m, cx * rIn + px, y, sz * rIn + pz, col, a);
            vert(c, m, cx * rOut + px, y, sz * rOut + pz, col, a * 0.2F);
            vert(c, m, cx * rOut - px, y, sz * rOut - pz, col, a * 0.2F);
        }
    }
}
