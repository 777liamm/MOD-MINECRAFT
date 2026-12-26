package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.AuraSlashEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Corte de aura irregular, a la manera de los manhwas y no de un juego 2D: varias hojas de energía superpuestas con
 * el filo dentado y cada una con su propia forma, estelas que se enroscan alrededor del camino, rayos que saltan del
 * borde, esquirlas oscuras que quedan atrás y un cuerpo que se retuerce mientras avanza. Cada tajo tiene una
 * semilla propia, así que ninguno sale igual a otro. Todo es geometría con color por vértice, sin texturas.
 */
public class AuraSlashRenderer extends EntityRenderer<AuraSlashEntity> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HeavenHellMod.MODID, "textures/entity/aura_slash_dark.png");

    private static final int SEG = 72;
    private static final float THETA_MAX = 1.15F;

    // Filas a lo ancho de la hoja: {v (0 = filo, 1 = lomo), h (hacia afuera), r, g, b, a}
    private static final float[][] DARK_BODY = {
            {0.00F, 0.00F, 0.92F, 0.88F, 1.00F, 1.00F},
            {0.10F, 0.00F, 0.50F, 0.40F, 0.98F, 0.96F},
            {0.42F, 0.00F, 0.14F, 0.09F, 0.40F, 0.92F},
            {1.00F, 0.00F, 0.03F, 0.02F, 0.10F, 0.00F}};
    private static final float[][] DARK_GLOW = {
            {0.00F, 0.60F, 0.42F, 0.34F, 1.00F, 0.00F},
            {0.00F, 0.00F, 0.60F, 0.52F, 1.00F, 0.85F},
            {0.30F, 0.00F, 0.30F, 0.22F, 0.90F, 0.32F},
            {0.85F, 0.00F, 0.14F, 0.08F, 0.55F, 0.00F}};
    private static final float[][] LIGHT_BODY = {
            {0.00F, 0.00F, 1.00F, 1.00F, 0.96F, 1.00F},
            {0.10F, 0.00F, 1.00F, 0.90F, 0.58F, 0.96F},
            {0.42F, 0.00F, 1.00F, 0.72F, 0.26F, 0.62F},
            {1.00F, 0.00F, 1.00F, 0.78F, 0.36F, 0.00F}};
    private static final float[][] LIGHT_GLOW = {
            {0.00F, 0.60F, 1.00F, 0.86F, 0.46F, 0.00F},
            {0.00F, 0.00F, 1.00F, 0.92F, 0.60F, 0.85F},
            {0.30F, 0.00F, 1.00F, 0.76F, 0.34F, 0.32F},
            {0.85F, 0.00F, 1.00F, 0.70F, 0.26F, 0.00F}};
    private static final float[][] ARCANE_BODY = {
            {0.00F, 0.00F, 0.90F, 1.00F, 0.98F, 1.00F},
            {0.10F, 0.00F, 0.40F, 0.95F, 0.92F, 0.96F},
            {0.42F, 0.00F, 0.22F, 0.45F, 0.80F, 0.70F},
            {1.00F, 0.00F, 0.30F, 0.20F, 0.60F, 0.00F}};
    private static final float[][] ARCANE_GLOW = {
            {0.00F, 0.60F, 0.36F, 0.90F, 1.00F, 0.00F},
            {0.00F, 0.00F, 0.55F, 1.00F, 0.95F, 0.85F},
            {0.30F, 0.00F, 0.28F, 0.70F, 1.00F, 0.32F},
            {0.85F, 0.00F, 0.40F, 0.30F, 0.90F, 0.00F}};
    private static final float[][] AURA_BODY_ROWS = {
            {0.00F, 0.00F, 1.00F, 1.00F, 1.00F, 1.00F},
            {0.10F, 0.00F, 0.94F, 0.92F, 0.84F, 0.95F},
            {0.42F, 0.00F, 0.62F, 0.66F, 0.72F, 0.66F},
            {1.00F, 0.00F, 0.30F, 0.36F, 0.50F, 0.00F}};
    private static final float[][] AURA_GLOW_ROWS = {
            {0.00F, 0.60F, 0.90F, 0.92F, 1.00F, 0.00F},
            {0.00F, 0.00F, 1.00F, 0.97F, 0.86F, 0.80F},
            {0.30F, 0.00F, 0.70F, 0.78F, 0.90F, 0.30F},
            {0.85F, 0.00F, 0.50F, 0.60F, 0.85F, 0.00F}};
    private static final float[][] CORE = {
            {0.00F, 0.08F, 1.0F, 1.0F, 1.0F, 0.00F},
            {0.00F, 0.00F, 1.0F, 1.0F, 1.0F, 1.00F},
            {0.07F, 0.00F, 1.0F, 1.0F, 1.0F, 0.00F}};

    public AuraSlashRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AuraSlashEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(AuraSlashEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return true;
    }

    @Override
    public void render(AuraSlashEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        float life = Math.max(1.0F, entity.getLifeTicks());
        float progress = Mth.clamp(age / life, 0.0F, 1.0F);
        float reveal = Mth.clamp(age / 3.5F, 0.0F, 1.0F);
        reveal = 0.16F + 0.84F * (reveal * (2.0F - reveal));
        float scale = entity.getBaseScale() * (0.75F + 0.85F * progress);
        float fade = Mth.clamp((1.0F - progress) / 0.22F, 0.0F, 1.0F) * Mth.clamp(age / 1.2F, 0.0F, 1.0F);
        if (fade <= 0.01F) {
            return;
        }
        float seed = (entity.getId() * 0.6180339F) % 7.0F;

        pose.pushPose();
        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        // El tajo se retuerce un poco mientras avanza: no viaja como un semicírculo rígido.
        pose.mulPose(Axis.ZP.rotationDegrees(entity.getRoll() + 7.0F * Mth.sin(age * 0.33F + seed)));
        Matrix4f m = pose.last().pose();

        int variant = entity.getVariant();
        boolean light = variant == AuraSlashEntity.LIGHT || variant == AuraSlashEntity.AURA;
        float[][] bodyRows = variant == AuraSlashEntity.LIGHT ? LIGHT_BODY : variant == AuraSlashEntity.ARCANE ? ARCANE_BODY
                : variant == AuraSlashEntity.AURA ? AURA_BODY_ROWS : DARK_BODY;
        float[][] glowRows = variant == AuraSlashEntity.LIGHT ? LIGHT_GLOW : variant == AuraSlashEntity.ARCANE ? ARCANE_GLOW
                : variant == AuraSlashEntity.AURA ? AURA_GLOW_ROWS : DARK_GLOW;

        // Hoja principal con masa y dos hojas más cortas desfasadas, como un zarpazo de varias garras.
        VertexConsumer body = buffer.getBuffer(HHRenderTypes.AURA_BODY);
        crescent(body, m, bodyRows, scale, reveal, 0.0F, 0.0F, seed, age, fade * 0.95F, 1.0F);
        crescent(body, m, bodyRows, scale * 0.78F, reveal, -0.55F * scale, 17.0F, seed + 1.7F, age, fade * 0.8F, 1.2F);
        crescent(body, m, bodyRows, scale * 0.58F, reveal, -1.1F * scale, -13.0F, seed + 3.1F, age, fade * 0.65F, 1.4F);

        VertexConsumer add = buffer.getBuffer(HHRenderTypes.AURA_ADD);
        crescent(add, m, glowRows, scale, reveal, 0.0F, 0.0F, seed, age, fade, 1.0F);
        crescent(add, m, CORE, scale, reveal, 0.0F, 0.0F, seed, age, fade, 1.0F);
        crescent(add, m, glowRows, scale * 0.78F, reveal, -0.55F * scale, 17.0F, seed + 1.7F, age, fade * 0.7F, 1.2F);
        crescent(add, m, glowRows, scale * 0.58F, reveal, -1.1F * scale, -13.0F, seed + 3.1F, age, fade * 0.5F, 1.4F);
        crescent(add, m, glowRows, scale * 0.95F, reveal, -2.2F * scale, 4.0F, seed + 5.3F, age, fade * 0.35F, 1.0F);

        wisps(add, m, scale, age, seed, fade, light);
        lightning(add, m, scale, reveal, age, seed, fade, light);
        debris(body, add, m, scale, age, seed, fade, light);
        pose.popPose();
    }

    // ------------------------------------------------------------------ hoja irregular

    /** Una hoja: arco con radio y grosor que varían, asimétrica y con el filo dentado. */
    private static void crescent(VertexConsumer c, Matrix4f m, float[][] rows, float scale, float reveal, float zOff,
                                 float rollDeg, float seed, float age, float alphaMul, float jag) {
        float rad = (float) Math.toRadians(rollDeg);
        float cr = Mth.cos(rad);
        float sr = Mth.sin(rad);
        float[][][] pts = new float[SEG + 1][rows.length][3];
        for (int i = 0; i <= SEG; i++) {
            float si = -1.0F + 2.0F * i / SEG;
            float tipScale = si > 0.0F ? 1.0F + 0.28F * noise(seed, 0.3F) : 1.0F - 0.28F * noise(seed, 0.3F);
            float theta = si * reveal * THETA_MAX * tipScale;
            float radius = 2.3F * scale * (1.0F + 0.16F * noise(seed + 0.5F, si * 2.5F + age * 0.30F));
            float ox = radius * Mth.sin(theta);
            float oy = radius * (Mth.cos(theta) - 1.0F) + radius * 0.30F;
            float nx = Mth.sin(theta);
            float ny = Mth.cos(theta);
            float profile = (float) Math.pow(Math.max(0.0F, 1.0F - si * si), 0.8D);
            float thick = 0.62F * scale * profile * (0.65F + 0.7F * (0.5F + 0.5F * noise(seed + 1.0F, si * 3.0F + age * 0.4F)));
            // Dientes del filo: picos afilados a distintos intervalos, que se corren con el tiempo.
            float tooth = (float) Math.pow(Math.max(0.0F, Mth.sin(si * 17.0F + seed * 9.0F + age * 0.55F)), 6.0D);
            float tooth2 = (float) Math.pow(Math.max(0.0F, Mth.sin(si * 29.0F + seed * 5.0F - age * 0.8F)), 8.0D);
            float spike = (0.55F * tooth + 0.35F * tooth2) * jag * scale * profile;
            float oz = -1.25F * scale * si * si * reveal + zOff + 0.25F * scale * noise(seed + 2.0F, si * 3.0F);
            for (int j = 0; j < rows.length; j++) {
                float edgeBias = Math.max(0.0F, 1.0F - rows[j][0] * 4.0F);
                float off = rows[j][1] * scale - thick * rows[j][0] + spike * edgeBias;
                float x = ox + nx * off;
                float y = oy + ny * off;
                pts[i][j][0] = x * cr - y * sr;
                pts[i][j][1] = x * sr + y * cr;
                pts[i][j][2] = oz;
            }
        }
        for (int i = 0; i < SEG; i++) {
            for (int j = 0; j < rows.length - 1; j++) {
                v(c, m, pts[i][j], rows[j], alphaMul);
                v(c, m, pts[i + 1][j], rows[j], alphaMul);
                v(c, m, pts[i + 1][j + 1], rows[j + 1], alphaMul);
                v(c, m, pts[i][j + 1], rows[j + 1], alphaMul);
            }
        }
    }

    // ------------------------------------------------------------------ estelas, rayos y esquirlas

    /** Cintas finas que se enroscan alrededor del camino y se estiran hacia atrás, como las corrientes de aire del manhwa. */
    private static void wisps(VertexConsumer c, Matrix4f m, float scale, float age, float seed, float fade, boolean light) {
        float[] col = light ? new float[] {1.0F, 0.94F, 0.66F} : new float[] {0.74F, 0.70F, 1.0F};
        for (int w = 0; w < 7; w++) {
            float baseAng = w * 0.9F + seed;
            float dir = (w % 2 == 0) ? 1.0F : -1.0F;
            float r0 = (0.9F + 0.28F * (w % 4)) * scale;
            float length = (4.2F + 0.9F * (w % 3)) * scale;
            final int n = 30;
            for (int k = 0; k < n; k++) {
                float t0 = k / (float) n;
                float t1 = (k + 1) / (float) n;
                float[] p0 = wispPoint(t0, baseAng, dir, r0, length, scale, age, seed + w);
                float[] p1 = wispPoint(t1, baseAng, dir, r0, length, scale, age, seed + w);
                float w0 = 0.075F * scale * (1.0F - t0);
                float w1 = 0.075F * scale * (1.0F - t1);
                float a0 = (float) Math.pow(1.0F - t0, 1.3D) * 0.85F * fade;
                float a1 = (float) Math.pow(1.0F - t1, 1.3D) * 0.85F * fade;
                float[] d0 = dirOf(p0);
                float[] d1 = dirOf(p1);
                vtx(c, m, p0[0] - d0[0] * w0, p0[1] - d0[1] * w0, p0[2], col, a0);
                vtx(c, m, p0[0] + d0[0] * w0, p0[1] + d0[1] * w0, p0[2], col, a0);
                vtx(c, m, p1[0] + d1[0] * w1, p1[1] + d1[1] * w1, p1[2], col, a1);
                vtx(c, m, p1[0] - d1[0] * w1, p1[1] - d1[1] * w1, p1[2], col, a1);
            }
        }
    }

    private static float[] wispPoint(float t, float baseAng, float dir, float r0, float length, float scale, float age, float seed) {
        float ang = baseAng + dir * (t * 5.2F - age * 0.42F);
        float r = r0 * (0.5F + 0.95F * t) * (1.0F + 0.22F * noise(seed, t * 6.0F + age * 0.2F));
        float x = Mth.cos(ang) * r * 1.4F;
        float y = Mth.sin(ang) * r * 0.8F + 0.35F * scale;
        float z = 0.9F * scale - length * t;
        return new float[] {x, y, z};
    }

    private static float[] dirOf(float[] p) {
        float len = (float) Math.sqrt(p[0] * p[0] + (p[1]) * (p[1])) + 1.0E-4F;
        return new float[] {p[0] / len, p[1] / len};
    }

    /** Rayos en zigzag que saltan del filo y cambian de forma cada dos ticks. */
    private static void lightning(VertexConsumer c, Matrix4f m, float scale, float reveal, float age, float seed, float fade, boolean light) {
        float[] col = light ? new float[] {1.0F, 0.96F, 0.74F} : new float[] {0.82F, 0.78F, 1.0F};
        int frame = (int) (age * 0.5F);
        for (int b = 0; b < 6; b++) {
            float si = (hash(b, 11, (int) (seed * 10.0F)) * 2.0F - 1.0F) * 0.82F;
            float theta = si * reveal * THETA_MAX;
            float radius = 2.3F * scale;
            float px = radius * Mth.sin(theta);
            float py = radius * (Mth.cos(theta) - 1.0F) + radius * 0.30F;
            float pz = -1.25F * scale * si * si * reveal;
            float ang = (float) Math.atan2(Mth.cos(theta), Mth.sin(theta)) + (hash(b, frame, 3) - 0.5F) * 1.2F;
            ang = (float) Math.atan2(Mth.cos(theta), Mth.sin(theta));
            float step = 0.42F * scale;
            float x = px;
            float y = py;
            float z = pz;
            float curAng = ang + (hash(b, frame, 5) - 0.5F) * 0.8F;
            final int n = 6;
            for (int k = 0; k < n; k++) {
                float jitter = (hash(b, frame, 20 + k) - 0.5F) * 1.7F;
                float a2 = curAng + jitter;
                float nx = x + Mth.cos(a2) * step;
                float ny = y + Mth.sin(a2) * step;
                float nz = z - (0.15F + 0.35F * hash(b, frame, 40 + k)) * scale;
                float t0 = k / (float) n;
                float t1 = (k + 1) / (float) n;
                float w0 = 0.05F * scale * (1.0F - t0);
                float w1 = 0.05F * scale * (1.0F - t1);
                float al0 = (1.0F - t0) * 0.95F * fade;
                float al1 = (1.0F - t1) * 0.95F * fade;
                float sx = -Mth.sin(a2);
                float sy = Mth.cos(a2);
                vtx(c, m, x - sx * w0, y - sy * w0, z, col, al0);
                vtx(c, m, x + sx * w0, y + sy * w0, z, col, al0);
                vtx(c, m, nx + sx * w1, ny + sy * w1, nz, col, al1);
                vtx(c, m, nx - sx * w1, ny - sy * w1, nz, col, al1);
                x = nx;
                y = ny;
                z = nz;
                curAng = a2 * 0.6F + curAng * 0.4F;
            }
        }
    }

    /** Esquirlas oscuras y chispas claras que quedan flotando atrás, como los pedazos que arranca el golpe. */
    private static void debris(VertexConsumer body, VertexConsumer add, Matrix4f m, float scale, float age, float seed,
                               float fade, boolean light) {
        int sd = (int) (seed * 10.0F);
        for (int d = 0; d < 22; d++) {
            float ts = (age * 0.09F + hash(d, sd, 1)) % 1.0F;
            float x = (hash(d, sd, 2) * 2.0F - 1.0F) * 2.6F * scale;
            float y = (hash(d, sd, 3) * 2.0F - 1.0F) * 1.1F * scale + 0.2F * scale;
            float z = 0.8F * scale - ts * 5.2F * scale;
            float size = (0.05F + 0.11F * hash(d, sd, 4)) * scale;
            float rot = hash(d, sd, 5) * 6.28F + age * (0.15F + hash(d, sd, 6) * 0.3F);
            float alpha = (1.0F - ts) * fade;
            float cx = Mth.cos(rot) * size;
            float cy = Mth.sin(rot) * size;
            boolean bright = d % 4 == 0;
            VertexConsumer out = bright ? add : body;
            float[] col = bright ? (light ? new float[] {1.0F, 0.9F, 0.6F} : new float[] {0.8F, 0.76F, 1.0F})
                    : (light ? new float[] {0.45F, 0.34F, 0.16F} : new float[] {0.07F, 0.05F, 0.14F});
            vtx(out, m, x + cx, y + cy, z, col, alpha * (bright ? 1.0F : 0.9F));
            vtx(out, m, x - cy, y + cx, z, col, alpha * (bright ? 1.0F : 0.9F));
            vtx(out, m, x - cx * 1.8F, y - cy * 1.8F, z - size, col, alpha * 0.2F);
            vtx(out, m, x + cy, y - cx, z, col, alpha * (bright ? 1.0F : 0.9F));
        }
    }

    // ------------------------------------------------------------------ utilidades

    /** Ruido suave y repetible en [-1, 1]: tres senos de distinta frecuencia con fases según la semilla. */
    private static float noise(float seed, float x) {
        return 0.5F * Mth.sin(x * 1.7F + seed * 6.1F) + 0.3F * Mth.sin(x * 3.9F + seed * 2.3F + 1.3F)
                + 0.2F * Mth.sin(x * 8.3F + seed * 4.7F + 0.7F);
    }

    /** Valor pseudoaleatorio estable en [0, 1) a partir de tres enteros. */
    private static float hash(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 2147483647;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private static void v(VertexConsumer c, Matrix4f m, float[] p, float[] row, float alphaMul) {
        c.vertex(m, p[0], p[1], p[2]).color(row[2], row[3], row[4], Mth.clamp(row[5] * alphaMul, 0.0F, 1.0F)).endVertex();
    }

    private static void vtx(VertexConsumer c, Matrix4f m, float x, float y, float z, float[] col, float alpha) {
        c.vertex(m, x, y, z).color(col[0], col[1], col[2], Mth.clamp(alpha, 0.0F, 1.0F)).endVertex();
    }
}
