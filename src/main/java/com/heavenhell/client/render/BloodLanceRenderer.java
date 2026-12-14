package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.BloodLanceEntity;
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
 * Lanza de sangre como geometría propia: un asta octogonal de sangre coagulada, una hoja en forma de hoja de laurel
 * con el filo incandescente, púas y dos hebras de sangre líquida que se enroscan alrededor. Al formarse crece de la
 * cola a la punta mientras las hebras se aprietan; al volar deja una estela larga que se afila hacia atrás.
 */
public class BloodLanceRenderer extends EntityRenderer<BloodLanceEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/blood_lance.png");
    private static final float LENGTH = 3.3F;
    private static final int SIDES = 8;
    private static final int SEGS = 7;
    private static final float HEAD_START = 0.60F;

    public BloodLanceRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodLanceEntity entity) {
        return TEXTURE;
    }

    @Override
    public boolean shouldRender(BloodLanceEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return true;
    }

    @Override
    public void render(BloodLanceEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + partialTick;
        boolean flying = entity.isFlying();
        float form = flying ? 1.0F : Mth.clamp(age / BloodLanceEntity.FORM_TICKS, 0.0F, 1.0F);
        float eased = form * form * (3.0F - 2.0F * form);

        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.ZP.rotationDegrees(age * (flying ? 22.0F : 14.0F)));
        Matrix4f m = pose.last().pose();

        float len = LENGTH * (0.18F + 0.82F * eased);
        float radius = 0.095F * (0.35F + 0.65F * eased);
        float tail = -0.55F * len; // la lanza queda centrada en su posición

        VertexConsumer body = buffer.getBuffer(HHRenderTypes.AURA_BODY);
        shaft(body, m, tail, len, radius);
        head(body, m, tail, len, radius);

        VertexConsumer add = buffer.getBuffer(HHRenderTypes.AURA_ADD);
        float pulse = 0.65F + 0.35F * Mth.sin(age * 0.55F);
        strands(add, m, tail, len, radius, age, form, pulse);
        halo(add, m, tail, len, radius, pulse * (0.45F + 0.55F * eased));
        if (flying) {
            trail(add, m, tail, radius, age);
        }
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    // ------------------------------------------------------------------ piezas

    /** Asta octogonal con sombreado por cara y degradado de la cola oscura a la sangre brillante. */
    private static void shaft(VertexConsumer c, Matrix4f m, float tail, float len, float radius) {
        float shaftLen = len * HEAD_START;
        for (int s = 0; s < SEGS; s++) {
            float t0 = s / (float) SEGS;
            float t1 = (s + 1) / (float) SEGS;
            float z0 = tail + shaftLen * t0;
            float z1 = tail + shaftLen * t1;
            float r0 = radius * (1.15F - 0.25F * t0);
            float r1 = radius * (1.15F - 0.25F * t1);
            for (int k = 0; k < SIDES; k++) {
                float a0 = (float) (Math.PI * 2.0D * k / SIDES);
                float a1 = (float) (Math.PI * 2.0D * (k + 1) / SIDES);
                float shade = 0.45F + 0.55F * Math.max(0.0F, Mth.cos((a0 + a1) * 0.5F - 0.9F));
                float[] c0 = ramp(t0, shade);
                float[] c1 = ramp(t1, shade);
                vtx(c, m, Mth.cos(a0) * r0, Mth.sin(a0) * r0, z0, c0, 1.0F);
                vtx(c, m, Mth.cos(a1) * r0, Mth.sin(a1) * r0, z0, c0, 1.0F);
                vtx(c, m, Mth.cos(a1) * r1, Mth.sin(a1) * r1, z1, c1, 1.0F);
                vtx(c, m, Mth.cos(a0) * r1, Mth.sin(a0) * r1, z1, c1, 1.0F);
            }
        }
        // Collar: un anillo oscuro donde el asta se une con la hoja.
        float zc = tail + shaftLen;
        ring(c, m, zc - 0.03F, zc + 0.05F, radius * 1.9F, new float[] {0.16F, 0.02F, 0.05F});
        ring(c, m, zc + 0.05F, zc + 0.09F, radius * 1.35F, new float[] {0.45F, 0.05F, 0.10F});
        // Cola: tres aletas de sangre endurecida.
        for (int k = 0; k < 3; k++) {
            float a = (float) (Math.PI * 2.0D * k / 3.0D);
            fin(c, m, tail, a, radius);
        }
    }

    private static void ring(VertexConsumer c, Matrix4f m, float z0, float z1, float r, float[] col) {
        for (int k = 0; k < SIDES; k++) {
            float a0 = (float) (Math.PI * 2.0D * k / SIDES);
            float a1 = (float) (Math.PI * 2.0D * (k + 1) / SIDES);
            float shade = 0.5F + 0.5F * Math.max(0.0F, Mth.cos((a0 + a1) * 0.5F - 0.9F));
            float[] cc = {col[0] * shade, col[1] * shade, col[2] * shade};
            vtx(c, m, Mth.cos(a0) * r, Mth.sin(a0) * r, z0, cc, 1.0F);
            vtx(c, m, Mth.cos(a1) * r, Mth.sin(a1) * r, z0, cc, 1.0F);
            vtx(c, m, Mth.cos(a1) * r, Mth.sin(a1) * r, z1, cc, 1.0F);
            vtx(c, m, Mth.cos(a0) * r, Mth.sin(a0) * r, z1, cc, 1.0F);
        }
    }

    private static void fin(VertexConsumer c, Matrix4f m, float tail, float angle, float radius) {
        float ca = Mth.cos(angle);
        float sa = Mth.sin(angle);
        float[] dark = {0.22F, 0.03F, 0.07F};
        float[] mid = {0.55F, 0.07F, 0.14F};
        vtx(c, m, ca * radius, sa * radius, tail + 0.30F, mid, 1.0F);
        vtx(c, m, ca * radius * 3.4F, sa * radius * 3.4F, tail - 0.04F, dark, 1.0F);
        vtx(c, m, ca * radius * 3.4F, sa * radius * 3.4F, tail - 0.04F, dark, 1.0F);
        vtx(c, m, ca * radius, sa * radius, tail, dark, 1.0F);
    }

    /** Hoja de laurel: dos planos cruzados, borde claro e incandescente, centro profundo. */
    private static void head(VertexConsumer c, Matrix4f m, float tail, float len, float radius) {
        float z0 = tail + len * HEAD_START;
        float headLen = len * (1.0F - HEAD_START);
        float wMax = radius * 3.6F;
        final int n = 12;
        for (int plane = 0; plane < 2; plane++) {
            for (int i = 0; i < n; i++) {
                float t0 = i / (float) n;
                float t1 = (i + 1) / (float) n;
                float w0 = wMax * leaf(t0);
                float w1 = wMax * leaf(t1);
                float za = z0 + headLen * t0;
                float zb = z0 + headLen * t1;
                float[] edge = {1.00F, 0.42F, 0.40F};
                float[] core = {0.50F, 0.04F, 0.10F};
                float[] mid = {0.78F, 0.12F, 0.20F};
                // mitad "izquierda" y "derecha" de la hoja
                for (int side = -1; side <= 1; side += 2) {
                    pv(c, m, plane, 0.0F, za, core, 1.0F);
                    pv(c, m, plane, side * w0 * 0.55F, za, mid, 1.0F);
                    pv(c, m, plane, side * w1 * 0.55F, zb, mid, 1.0F);
                    pv(c, m, plane, 0.0F, zb, core, 1.0F);
                    pv(c, m, plane, side * w0 * 0.55F, za, mid, 1.0F);
                    pv(c, m, plane, side * w0, za, edge, 1.0F);
                    pv(c, m, plane, side * w1, zb, edge, 1.0F);
                    pv(c, m, plane, side * w1 * 0.55F, zb, mid, 1.0F);
                }
            }
        }
        // Púas curvas junto al collar.
        for (int k = 0; k < 4; k++) {
            float a = (float) (Math.PI * 0.5D * k + Math.PI * 0.25D);
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            float[] barb = {0.70F, 0.08F, 0.14F};
            vtx(c, m, ca * radius * 1.4F, sa * radius * 1.4F, z0 + 0.02F, barb, 1.0F);
            vtx(c, m, ca * radius * 4.2F, sa * radius * 4.2F, z0 - 0.22F, new float[] {0.35F, 0.04F, 0.08F}, 1.0F);
            vtx(c, m, ca * radius * 3.6F, sa * radius * 3.6F, z0 - 0.26F, new float[] {0.35F, 0.04F, 0.08F}, 1.0F);
            vtx(c, m, ca * radius * 1.4F, sa * radius * 1.4F, z0 + 0.20F, barb, 1.0F);
        }
    }

    /** Perfil de la hoja: ancho máximo hacia el primer tercio y punta fina. */
    private static float leaf(float t) {
        float base = (float) Math.sin(Math.PI * Math.pow(t, 0.62D));
        return Math.max(0.0F, base);
    }

    /** Punto de un plano de la hoja (plano 0 = X-Z, plano 1 = Y-Z). */
    private static void pv(VertexConsumer c, Matrix4f m, int plane, float w, float z, float[] col, float a) {
        if (plane == 0) {
            vtx(c, m, w, 0.0F, z, col, a);
        } else {
            vtx(c, m, 0.0F, w, z, col, a);
        }
    }

    /** Dos hebras de sangre líquida que se enroscan en el asta; se aprietan a medida que la lanza se forma. */
    private static void strands(VertexConsumer c, Matrix4f m, float tail, float len, float radius, float age, float form, float pulse) {
        float shaftLen = len * (HEAD_START + 0.18F);
        final int n = 26;
        float loose = 1.0F - form;
        for (int strand = 0; strand < 2; strand++) {
            float phase = strand * (float) Math.PI;
            for (int i = 0; i < n; i++) {
                float t0 = i / (float) n;
                float t1 = (i + 1) / (float) n;
                float a0 = phase + t0 * 9.0F - age * 0.35F;
                float a1 = phase + t1 * 9.0F - age * 0.35F;
                float r0 = radius * (1.9F + 1.6F * loose * (1.0F - t0) + 0.2F * Mth.sin(t0 * 12.0F + age * 0.4F));
                float r1 = radius * (1.9F + 1.6F * loose * (1.0F - t1) + 0.2F * Mth.sin(t1 * 12.0F + age * 0.4F));
                float z0 = tail + shaftLen * t0;
                float z1 = tail + shaftLen * t1;
                float w = radius * 0.55F;
                float alpha = (0.35F + 0.5F * t0) * pulse;
                float[] col = {1.0F, 0.22F, 0.28F};
                float cx0 = Mth.cos(a0);
                float sy0 = Mth.sin(a0);
                float cx1 = Mth.cos(a1);
                float sy1 = Mth.sin(a1);
                vtx(c, m, cx0 * r0, sy0 * r0, z0 - w, col, alpha);
                vtx(c, m, cx0 * r0, sy0 * r0, z0 + w, col, alpha);
                vtx(c, m, cx1 * r1, sy1 * r1, z1 + w, col, alpha);
                vtx(c, m, cx1 * r1, sy1 * r1, z1 - w, col, alpha);
            }
        }
    }

    /** Resplandor suave alrededor de la hoja y el asta. */
    private static void halo(VertexConsumer c, Matrix4f m, float tail, float len, float radius, float strength) {
        float z0 = tail + len * 0.35F;
        float z1 = tail + len;
        for (int plane = 0; plane < 2; plane++) {
            float w = radius * 7.0F;
            float[] col = {0.95F, 0.14F, 0.20F};
            pv(c, m, plane, -w, z0, col, 0.0F);
            pv(c, m, plane, w, z0, col, 0.0F);
            pv(c, m, plane, w * 0.5F, z1, col, 0.0F);
            pv(c, m, plane, -w * 0.5F, z1, col, 0.0F);
            // línea central más intensa
            pv(c, m, plane, -radius * 2.0F, z0, col, 0.0F);
            pv(c, m, plane, 0.0F, z0 + 0.1F, col, 0.35F * strength);
            pv(c, m, plane, 0.0F, z1, col, 0.55F * strength);
            pv(c, m, plane, -radius * 1.0F, z1, col, 0.0F);
        }
    }

    /** Estela de sangre detrás de la cola mientras vuela: se afila y se desvanece hacia atrás. */
    private static void trail(VertexConsumer c, Matrix4f m, float tail, float radius, float age) {
        final int n = 14;
        float length = 4.2F;
        for (int plane = 0; plane < 2; plane++) {
            for (int i = 0; i < n; i++) {
                float t0 = i / (float) n;
                float t1 = (i + 1) / (float) n;
                float w0 = radius * 5.0F * (1.0F - t0) * (1.0F + 0.12F * Mth.sin(age * 0.8F + t0 * 9.0F));
                float w1 = radius * 5.0F * (1.0F - t1) * (1.0F + 0.12F * Mth.sin(age * 0.8F + t1 * 9.0F));
                float za = tail - length * t0;
                float zb = tail - length * t1;
                float a0 = 0.75F * (1.0F - t0);
                float a1 = 0.75F * (1.0F - t1);
                float[] col = {0.85F, 0.10F, 0.18F};
                float[] core = {1.0F, 0.55F, 0.55F};
                pv(c, m, plane, -w0, za, col, 0.0F);
                pv(c, m, plane, 0.0F, za, col, a0);
                pv(c, m, plane, 0.0F, zb, col, a1);
                pv(c, m, plane, -w1, zb, col, 0.0F);
                pv(c, m, plane, 0.0F, za, col, a0);
                pv(c, m, plane, w0, za, col, 0.0F);
                pv(c, m, plane, w1, zb, col, 0.0F);
                pv(c, m, plane, 0.0F, zb, col, a1);
                if (plane == 0) {
                    pv(c, m, plane, -w0 * 0.25F, za, core, 0.0F);
                    pv(c, m, plane, 0.0F, za, core, a0);
                    pv(c, m, plane, 0.0F, zb, core, a1);
                    pv(c, m, plane, -w1 * 0.25F, zb, core, 0.0F);
                }
            }
        }
    }

    // ------------------------------------------------------------------ utilidades

    /** Degradado del asta: casi negro en la cola, carmesí húmedo cerca de la hoja. */
    private static float[] ramp(float t, float shade) {
        float r = Mth.lerp(t, 0.30F, 0.74F) * shade;
        float g = Mth.lerp(t, 0.03F, 0.09F) * shade;
        float b = Mth.lerp(t, 0.06F, 0.15F) * shade;
        return new float[] {r, g, b};
    }

    private static void vtx(VertexConsumer c, Matrix4f m, float x, float y, float z, float[] col, float alpha) {
        c.vertex(m, x, y, z).color(col[0], col[1], col[2], Mth.clamp(alpha, 0.0F, 1.0F)).endVertex();
    }
}
