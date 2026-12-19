package com.heavenhell.client.render.vfx;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.SpellBoltEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Iterator;

/**
 * Magia demoniaca (carmesi, negro, nucleos brasa): orbe abisal con volumen propio.
 * Capas: cascara de humo, nucleo deformado con grietas, aros rotos con espinas, esquirlas, garras de formacion y estela con volumen.
 * Las texturas provisionales salen de tools/vfx_demon_orb.py; se pueden reemplazar por texturas dibujadas a mano.
 */
public final class DemonFx {

    private static final ResourceLocation CORE = tex("demon_orb_core");
    private static final ResourceLocation SHELL = tex("demon_orb_shell");
    private static final ResourceLocation RING = tex("demon_ring_broken");
    private static final ResourceLocation TRAIL = tex("demon_trail");

    private DemonFx() {
    }

    private static ResourceLocation tex(String n) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/" + n + ".png");
    }

    // ------------------------------------------------------------------ orbe en vuelo / formacion

    /** `pose` esta en el origen de la entidad, sin rotar. */
    public static void orb(SpellBoltEntity e, float pt, PoseStack pose, MultiBufferSource buffer, float eased) {
        float age = e.tickCount + pt;
        float pulse = 0.5F + 0.5F * Mth.sin(age * 0.43F + 1.7F * Mth.sin(age * 0.11F));
        float s = 0.22F + 0.78F * eased;

        pose.pushPose();
        pose.translate(0.0D, 0.0D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees(age * 7.0F));
        pose.mulPose(Axis.XP.rotationDegrees(18.0F * Mth.sin(age * 0.05F)));
        pose.scale(s, s, s);

        // 1) cascara de humo oscuro (detras de todo, con alfa irregular)
        VertexConsumer smoke = buffer.getBuffer(RenderType.entityTranslucent(SHELL));
        sphere(smoke, pose, 0.31F, 14, 8, age * 0.8F, 0.20F, 3.0F, 255, 255, 255, (int) (215 * eased), 0.0F);

        // 2) nucleo deformado con grietas brasa que se arrastran por la superficie
        float su = (age * 0.011F) % 1.0F;
        float sv = (-age * 0.007F) % 1.0F;
        VertexConsumer core = buffer.getBuffer(DemonRenderTypes.additiveScroll(CORE, su, sv));
        float throb = 1.0F + 0.07F * pulse;
        sphere(core, pose, 0.205F * throb, 16, 9, age, 0.17F, 1.0F, 255, 255, 255, 255, 0.0F);
        // corazon incandescente mas chico
        VertexConsumer hot = buffer.getBuffer(DemonRenderTypes.additive(CORE));
        sphere(hot, pose, 0.085F * throb, 10, 6, age * 1.4F, 0.12F, 6.0F, 255, 225, 190, (int) (150 + 90 * pulse), 0.6F);
        pose.popPose();

        // 3) aros rotos: giran a tirones (no a velocidad constante) en tres planos distintos
        VertexConsumer rings = buffer.getBuffer(DemonRenderTypes.additive(RING));
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            float spin = age * (i % 2 == 0 ? 9.0F : -13.0F) + 38.0F * Mth.sin(age * (0.09F + 0.04F * i) + i * 2.1F)
                    + 14.0F * Mth.sin(age * 0.37F + i);
            pose.mulPose(Axis.YP.rotationDegrees(55.0F * i + 20.0F * Mth.sin(age * 0.03F + i)));
            pose.mulPose(Axis.XP.rotationDegrees(78.0F - 31.0F * i));
            pose.mulPose(Axis.ZP.rotationDegrees(spin));
            float size = (0.78F - 0.15F * i) * s;
            int alpha = (int) (Mth.clamp((eased - 0.15F * i) / 0.6F, 0.0F, 1.0F) * (190 + 55 * pulse));
            quad(rings, pose, size, 255, 255, 255, alpha);
            pose.popPose();
        }

        // 4) esquirlas de tamanos y orbitas distintas
        VertexConsumer shard = buffer.getBuffer(DemonRenderTypes.additive(CORE));
        for (int i = 0; i < 6; i++) {
            float h = hash(i * 7 + 3);
            float h2 = hash(i * 13 + 5);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(age * (11.0F + 9.0F * h) * (i % 2 == 0 ? 1 : -1) + i * 60.0F));
            pose.mulPose(Axis.XP.rotationDegrees(-35.0F + 70.0F * h2));
            pose.translate(0.0D, 0.0D, (0.34F + 0.16F * h + 0.03F * Mth.sin(age * 0.3F + i)) * s);
            pose.mulPose(Axis.ZP.rotationDegrees(age * (20.0F + 30.0F * h2) + i * 50.0F));
            pose.mulPose(Axis.XP.rotationDegrees(age * (15.0F + 25.0F * h)));
            float w = (0.028F + 0.05F * h2) * s;
            float len = (0.09F + 0.12F * h) * s;
            shardMesh(shard, pose, w, len, 255, 200, 150, (int) (230 * eased));
            pose.popPose();
        }

        // 5) formacion: garras de energia que se cierran sobre el nucleo y se retraen
        if (eased < 0.98F) {
            VertexConsumer claws = buffer.getBuffer(DemonRenderTypes.additive(RING));
            float close = 1.0F - eased;
            for (int i = 0; i < 6; i++) {
                float h = hash(i * 5 + 1);
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(i * 60.0F + 25.0F * h + age * 14.0F));
                pose.mulPose(Axis.XP.rotationDegrees(-50.0F + 100.0F * hash(i * 11 + 2)));
                pose.translate(0.0D, 0.0D, 0.18D + 0.75D * close * (0.7F + 0.3F * h));
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                float w = 0.045F + 0.03F * h;
                shardMesh(claws, pose, w, 0.30F * (0.5F + close), 255, 255, 255, (int) (230 * close + 20));
                pose.popPose();
            }
        }

        // 6) estela con volumen: dos cintas cruzadas siguen el recorrido real
        if (e.isFlying() && e.trail.size() > 1) {
            trail(e, pt, pose, buffer, age);
        }
    }

    private static void trail(SpellBoltEntity e, float pt, PoseStack pose, MultiBufferSource buffer, float age) {
        Vec3 now = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()));
        int n = e.trail.size();
        Vec3[] pts = new Vec3[n + 1];
        pts[0] = Vec3.ZERO;
        int idx = 1;
        Iterator<Vec3> it = e.trail.iterator();
        while (it.hasNext() && idx <= n) {
            pts[idx++] = it.next().subtract(now);
        }
        VertexConsumer c = buffer.getBuffer(DemonRenderTypes.additive(TRAIL));
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        float shift = (age * 0.09F) % 1.0F;
        for (int i = 0; i < idx - 1; i++) {
            Vec3 a = pts[i];
            Vec3 b = pts[i + 1];
            Vec3 d = a.subtract(b);
            if (d.lengthSqr() < 1.0E-6D) {
                continue;
            }
            d = d.normalize();
            Vec3 up = Math.abs(d.y) > 0.95D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
            Vec3 p1 = d.cross(up).normalize();
            Vec3 p2 = d.cross(p1).normalize();
            float t0 = i / (float) (idx - 1);
            float t1 = (i + 1) / (float) (idx - 1);
            float w0 = 0.19F * (float) Math.pow(1.0F - t0, 0.8F) + 0.01F;
            float w1 = 0.19F * (float) Math.pow(1.0F - t1, 0.8F) + 0.01F;
            int a0 = (int) (235 * Math.pow(1.0F - t0, 1.25F));
            int a1 = (int) (235 * Math.pow(1.0F - t1, 1.25F));
            for (Vec3 p : new Vec3[]{p1, p2}) {
                float u0 = (t0 * 1.1F + shift) % 1.0F;
                float u1 = u0 + (t1 - t0) * 1.1F;
                vtx(c, m, nm, a.add(p.scale(w0)), u0, 0.0F, 255, 255, 255, a0);
                vtx(c, m, nm, a.subtract(p.scale(w0)), u0, 1.0F, 255, 255, 255, a0);
                vtx(c, m, nm, b.subtract(p.scale(w1)), u1, 1.0F, 255, 255, 255, a1);
                vtx(c, m, nm, b.add(p.scale(w1)), u1, 0.0F, 255, 255, 255, a1);
            }
        }
    }

    // ------------------------------------------------------------------ explosion

    /** `pose` esta en el centro del impacto. t = 0..1 a lo largo de la vida. */
    public static void blast(float size, float age, int life, PoseStack pose, MultiBufferSource buffer) {
        float t = Mth.clamp(age / life, 0.0F, 1.0F);
        float out = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        float fade = (float) Math.pow(1.0F - t, 1.4F);
        float r = size * (0.22F + 0.78F * out);

        // cascara de oscuridad que se infla y se desgarra
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(age * 11.0F));
        VertexConsumer smoke = buffer.getBuffer(RenderType.entityTranslucent(SHELL));
        sphere(smoke, pose, r * 1.08F, 16, 9, age * 1.3F, 0.32F * (0.4F + t), 2.0F, 255, 255, 255, (int) (225 * fade), 0.0F);
        VertexConsumer core = buffer.getBuffer(DemonRenderTypes.additiveScroll(CORE, (age * 0.03F) % 1.0F, (-age * 0.02F) % 1.0F));
        sphere(core, pose, r * 0.92F, 16, 9, age * 1.6F, 0.34F * (0.4F + t), 1.0F, 255, 255, 255, (int) (255 * fade), 0.0F);
        pose.popPose();

        // onda de aros rotos
        VertexConsumer rings = buffer.getBuffer(DemonRenderTypes.additive(RING));
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees((i == 0 ? 1 : -1) * age * 17.0F + i * 40.0F));
            float rs = size * (0.35F + (1.25F - 0.25F * i) * out);
            quad(rings, pose, rs, 255, 255, 255, (int) (240 * fade));
            pose.popPose();
        }

        // esquirlas despedidas, frenando
        VertexConsumer shard = buffer.getBuffer(DemonRenderTypes.additive(CORE));
        for (int i = 0; i < 12; i++) {
            float h = hash(i * 17 + 2);
            float h2 = hash(i * 29 + 9);
            float yaw = (i * 137.5F + 40.0F * h) % 360.0F;
            float elev = -10.0F + 65.0F * h2;
            float dist = size * (0.35F + 1.25F * h) * out;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.mulPose(Axis.XP.rotationDegrees(-elev));
            pose.translate(0.0D, -0.5D * t * t * size * h2, dist);
            pose.mulPose(Axis.ZP.rotationDegrees(age * (30.0F + 40.0F * h2)));
            pose.mulPose(Axis.XP.rotationDegrees(age * (20.0F + 30.0F * h)));
            float k = 1.0F - 0.6F * t;
            shardMesh(shard, pose, (0.04F + 0.06F * h2) * k, (0.12F + 0.20F * h) * k, 255, 190, 140, (int) (240 * fade));
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ geometria

    private static float hash(int i) {
        float x = Mth.sin(i * 12.9898F) * 43758.5453F;
        return x - (float) Math.floor(x);
    }

    /** Variacion suave del radio segun la direccion y el tiempo: da una forma irregular y viva. */
    private static float deform(float x, float y, float z, float t, float amp, float freq) {
        float a = Mth.sin(x * 3.1F * freq + t * 0.17F) * Mth.cos(y * 2.7F * freq - t * 0.13F + 1.3F);
        float b = Mth.sin(z * 4.3F * freq + t * 0.23F - 0.7F) * Mth.sin((x * 5.1F + y * 3.3F) * freq + t * 0.09F);
        float c = Mth.sin((x + y + z) * 7.7F * freq + t * 0.41F + 2.3F);
        return 1.0F + amp * (0.55F * a + 0.30F * b + 0.15F * c);
    }

    private static void sphere(VertexConsumer c, PoseStack pose, float r, int lon, int lat, float t, float amp, float freq,
                               int cr, int cg, int cb, int alpha, float uvShift) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float[][][] p = new float[lat + 1][lon + 1][3];
        for (int i = 0; i <= lat; i++) {
            float a = (float) Math.PI * i / lat - (float) Math.PI / 2.0F;
            for (int j = 0; j <= lon; j++) {
                float b = (float) (Math.PI * 2.0D * j / lon);
                float x = Mth.cos(a) * Mth.cos(b);
                float y = Mth.sin(a);
                float z = Mth.cos(a) * Mth.sin(b);
                float k = r * deform(x, y, z, t, amp, freq);
                p[i][j][0] = x * k;
                p[i][j][1] = y * k;
                p[i][j][2] = z * k;
            }
        }
        for (int i = 0; i < lat; i++) {
            for (int j = 0; j < lon; j++) {
                float u0 = j / (float) lon + uvShift;
                float u1 = (j + 1) / (float) lon + uvShift;
                float v0 = i / (float) lat;
                float v1 = (i + 1) / (float) lat;
                put(c, m, n, p[i][j], u0, v0, cr, cg, cb, alpha);
                put(c, m, n, p[i][j + 1], u1, v0, cr, cg, cb, alpha);
                put(c, m, n, p[i + 1][j + 1], u1, v1, cr, cg, cb, alpha);
                put(c, m, n, p[i + 1][j], u0, v1, cr, cg, cb, alpha);
            }
        }
    }

    /** Cuadrado plano en XY con la textura completa. */
    private static void quad(VertexConsumer c, PoseStack pose, float h, int r, int g, int b, int a) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        a = Mth.clamp(a, 0, 255);
        vtx(c, m, n, new Vec3(-h, -h, 0), 0, 0, r, g, b, a);
        vtx(c, m, n, new Vec3(h, -h, 0), 1, 0, r, g, b, a);
        vtx(c, m, n, new Vec3(h, h, 0), 1, 1, r, g, b, a);
        vtx(c, m, n, new Vec3(-h, h, 0), 0, 1, r, g, b, a);
    }

    /** Esquirla: bipiramide alargada a lo largo de Z (punta larga hacia +Z). */
    private static void shardMesh(VertexConsumer c, PoseStack pose, float w, float len, int r, int g, int b, int a) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        a = Mth.clamp(a, 0, 255);
        Vec3 tip = new Vec3(0, 0, len);
        Vec3 tail = new Vec3(0, 0, -len * 0.55F);
        Vec3[] ring = {new Vec3(-w, 0, 0), new Vec3(0, w * 0.7F, 0), new Vec3(w, 0, 0), new Vec3(0, -w * 0.7F, 0)};
        for (int i = 0; i < 4; i++) {
            Vec3 p0 = ring[i];
            Vec3 p1 = ring[(i + 1) % 4];
            vtx(c, m, n, p0, 0.0F, 0.0F, r, g, b, a);
            vtx(c, m, n, p1, 1.0F, 0.0F, r, g, b, a);
            vtx(c, m, n, tip, 1.0F, 1.0F, r, g, b, a);
            vtx(c, m, n, tip, 0.0F, 1.0F, r, g, b, a);
            vtx(c, m, n, p1, 1.0F, 0.0F, r, g, b, a);
            vtx(c, m, n, p0, 0.0F, 0.0F, r, g, b, a);
            vtx(c, m, n, tail, 0.0F, 1.0F, r, g, b, a);
            vtx(c, m, n, tail, 1.0F, 1.0F, r, g, b, a);
        }
    }

    private static void put(VertexConsumer c, Matrix4f m, Matrix3f n, float[] p, float u, float v, int r, int g, int b, int a) {
        c.vertex(m, p[0], p[1], p[2]).color(r, g, b, Mth.clamp(a, 0, 255)).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }

    private static void vtx(VertexConsumer c, Matrix4f m, Matrix3f n, Vec3 p, float u, float v, int r, int g, int b, int a) {
        c.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(r, g, b, Mth.clamp(a, 0, 255)).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }
}
