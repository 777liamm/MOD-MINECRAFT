package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.SpellBoltEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Modelos por cajas (estilo vanilla) de los proyectiles de hechizo: orbe abisal, talismán, lanza de luz y lanza celestial. */
public class SpellBoltRenderer extends EntityRenderer<SpellBoltEntity> {

    private static final ResourceLocation[] TEXTURES = {
            new ResourceLocation(HeavenHellMod.MODID, "textures/entity/bolt_shadow_orb.png"),
            new ResourceLocation(HeavenHellMod.MODID, "textures/entity/bolt_talisman.png"),
            new ResourceLocation(HeavenHellMod.MODID, "textures/entity/bolt_light_lance.png"),
            new ResourceLocation(HeavenHellMod.MODID, "textures/entity/bolt_celestial_spear.png")
    };

    private static final ResourceLocation SIGIL_UMBRA = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/fx_sigil_umbra.png");
    private static final ResourceLocation SIGIL_HOLY = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/fx_sigil_holy.png");

    private static final int[] BASE = {0, 0};
    private static final int[] MID = {1, 0};
    private static final int[] BRIGHT = {2, 0};
    private static final int[] WET = {3, 0};
    private static final int[] DARK = {0, 1};
    private static final int[] BLACK = {1, 1};
    private static final int[] BARB = {2, 1};
    private static final int[] CORE = {3, 1};

    public SpellBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellBoltEntity entity) {
        return TEXTURES[Mth.clamp(entity.getVariant(), 0, TEXTURES.length - 1)];
    }

    @Override
    public void render(SpellBoltEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        int variant = entity.getVariant();
        float age = entity.tickCount + partialTick;
        float form = entity.isFlying() || entity.getFormTicks() <= 0 ? 1.0F
                : Mth.clamp(age / entity.getFormTicks(), 0.0F, 1.0F);
        float eased = form * form * (3.0F - 2.0F * form);
        ResourceLocation tex = getTextureLocation(entity);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));

        VertexConsumer solid = buffer.getBuffer(RenderType.entityTranslucent(tex));
        VertexConsumer glow = buffer.getBuffer(RenderType.entityTranslucentEmissive(tex));
        float pulse = 0.55F + 0.45F * Mth.sin(age * 0.5F);

        switch (variant) {
            case SpellBoltEntity.SHADOW_ORB -> {
                float sc = 0.3F + 0.7F * eased;
                pose.scale(sc, sc, sc);
                // nucleo y capas de bruma: esferas concentricas translucidas dan un degradado suave
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(age * 9.0F));
                Matrix4f m = pose.last().pose();
                Matrix3f n = pose.last().normal();
                sphere(solid, m, n, 0.13F, 12, BLACK, 255);
                sphere(glow, m, n, 0.17F, 12, WET, (int) (150.0F * (0.7F + 0.3F * pulse)));
                sphere(glow, m, n, 0.24F, 12, BARB, (int) (70.0F * (0.6F + 0.4F * pulse)));
                sphere(glow, m, n, 0.34F, 10, DARK, (int) (34.0F * pulse) + 10);
                pose.popPose();
                // fragmentos de oscuridad girando como esquirlas de cristal
                for (int i = 0; i < 5; i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(age * (14.0F + i * 3.0F) + i * 72.0F));
                    pose.mulPose(Axis.XP.rotationDegrees(24.0F * (i % 3) - 20.0F));
                    pose.translate(0.0D, 0.0D, 0.30D + 0.03D * Mth.sin(age * 0.2F + i));
                    pose.mulPose(Axis.ZP.rotationDegrees(age * 25.0F + i * 40.0F));
                    Matrix4f ms = pose.last().pose();
                    Matrix3f ns = pose.last().normal();
                    shard(solid, ms, ns, 0.05F, 0.11F, BASE, BARB);
                    pose.popPose();
                }
                // aros de runas en tres planos
                VertexConsumer swirl = buffer.getBuffer(RenderType.energySwirl(SIGIL_UMBRA, 0.0F, 0.0F));
                for (int i = 0; i < 3; i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(60.0F * i + age * (i % 2 == 0 ? 6.0F : -9.0F)));
                    pose.mulPose(Axis.XP.rotationDegrees(70.0F - 25.0F * i));
                    pose.mulPose(Axis.ZP.rotationDegrees(age * (i % 2 == 0 ? -15.0F : 12.0F)));
                    ring(swirl, pose.last().pose(), pose.last().normal(), 0.42F - 0.04F * i, (int) (200 * eased) + 30);
                    pose.popPose();
                }
            }
            case SpellBoltEntity.TALISMAN -> {
                float s = 0.3F + 0.7F * eased;
                pose.mulPose(Axis.ZP.rotationDegrees(age * 24.0F));
                pose.scale(s, s, s);
                Matrix4f m = pose.last().pose();
                Matrix3f n = pose.last().normal();
                box(solid, m, n, -0.11F, -0.006F, -0.28F, 0.11F, 0.006F, 0.28F, BRIGHT, MID, MID, 255);
                // tinta roja: trazo central y travesaños, por ambas caras
                for (int side = -1; side <= 1; side += 2) {
                    float y0 = side * 0.006F;
                    float y1 = side * 0.0085F;
                    float lo = Math.min(y0, y1);
                    float hi = Math.max(y0, y1);
                    box(solid, m, n, -0.012F, lo, -0.22F, 0.012F, hi, 0.22F, WET, WET, WET, 255);
                    box(solid, m, n, -0.07F, lo, -0.15F, 0.07F, hi, -0.125F, WET, WET, WET, 255);
                    box(solid, m, n, -0.06F, lo, -0.03F, 0.06F, hi, -0.005F, WET, WET, WET, 255);
                    box(solid, m, n, -0.07F, lo, 0.09F, 0.07F, hi, 0.115F, WET, WET, WET, 255);
                }
                // borlas de la cola
                box(solid, m, n, -0.02F, -0.01F, -0.36F, 0.02F, 0.01F, -0.28F, BARB, BARB, BARB, 255);
                int ga = (int) (55.0F * eased * pulse) + 20;
                box(glow, m, n, -0.15F, -0.03F, -0.32F, 0.15F, 0.03F, 0.32F, CORE, CORE, CORE, ga);
                VertexConsumer swirl = buffer.getBuffer(RenderType.energySwirl(SIGIL_HOLY, 0.0F, 0.0F));
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(-age * 48.0F));
                ring(swirl, pose.last().pose(), pose.last().normal(), 0.5F, (int) (170 * eased) + 20);
                pose.popPose();
            }
            default -> {
                boolean spear = variant == SpellBoltEntity.CELESTIAL_SPEAR;
                float length = 0.25F + 0.75F * eased;
                float thick = (spear ? 1.5F : 1.0F) * (0.4F + 0.6F * eased);
                pose.mulPose(Axis.ZP.rotationDegrees(age * (entity.isFlying() ? 30.0F : 20.0F)));
                pose.translate(0.0D, 0.0D, -0.9D * length);
                pose.scale(thick, thick, length * (spear ? 1.2F : 1.0F));
                Matrix4f m = pose.last().pose();
                Matrix3f n = pose.last().normal();
                box(solid, m, n, -0.035F, -0.035F, 0.0F, 0.035F, 0.035F, 1.4F, BRIGHT, BASE, DARK, 255);
                box(solid, m, n, -0.015F, 0.030F, 0.2F, 0.015F, 0.040F, 1.2F, WET, WET, WET, 255);
                box(solid, m, n, -0.075F, -0.075F, 1.40F, 0.075F, 0.075F, 1.50F, BLACK, DARK, BLACK, 255);
                if (spear) {
                    // hoja larga de dos filos: cuatro troncos que se afinan hasta la punta
                    taper(solid, m, n, 1.50F, 1.74F, 0.075F, 0.040F, 0.028F, 0.022F, BRIGHT, MID);
                    taper(solid, m, n, 1.74F, 2.02F, 0.040F, 0.018F, 0.022F, 0.012F, WET, BRIGHT);
                    taper(solid, m, n, 2.02F, 2.26F, 0.018F, 0.002F, 0.012F, 0.002F, CORE, WET);
                    // alas de plumas escalonadas en la cola
                    for (int side = -1; side <= 1; side += 2) {
                        for (int k = 0; k < 4; k++) {
                            float z0 = 0.02F + k * 0.075F;
                            float reach = 0.34F - k * 0.05F;
                            float x0 = side > 0 ? 0.04F : -0.04F - reach;
                            float x1 = side > 0 ? 0.04F + reach : -0.04F;
                            box(solid, m, n, x0, -0.008F, z0, x1, 0.008F, z0 + 0.07F, BARB, BRIGHT, BARB, 255);
                        }
                    }
                } else {
                    // lanza de luz: punta facetada con guarda en cruz
                    taper(solid, m, n, 1.50F, 1.70F, 0.060F, 0.042F, 0.060F, 0.042F, BRIGHT, MID);
                    taper(solid, m, n, 1.70F, 1.92F, 0.042F, 0.018F, 0.042F, 0.018F, WET, BRIGHT);
                    taper(solid, m, n, 1.92F, 2.12F, 0.018F, 0.002F, 0.018F, 0.002F, CORE, WET);
                    box(solid, m, n, -0.10F, -0.012F, 0.0F, 0.10F, 0.012F, 0.22F, MID, DARK, DARK, 255);
                    box(solid, m, n, -0.012F, -0.10F, 0.0F, 0.012F, 0.10F, 0.22F, MID, DARK, DARK, 255);
                }
                VertexConsumer swirl = buffer.getBuffer(RenderType.energySwirl(SIGIL_HOLY, 0.0F, 0.0F));
                pose.pushPose();
                pose.translate(0.0D, 0.0D, 1.46D);
                pose.mulPose(Axis.ZP.rotationDegrees(-age * 40.0F));
                pose.scale(1.0F / Math.max(thick, 0.2F), 1.0F / Math.max(thick, 0.2F), 1.0F);
                ring(swirl, pose.last().pose(), pose.last().normal(), spear ? 0.62F : 0.46F, (int) (190 * eased) + 20);
                pose.popPose();
                int ga = (int) (60.0F * eased * pulse) + 20;
                box(glow, m, n, -0.075F, -0.075F, 0.1F, 0.075F, 0.075F, 1.5F, BRIGHT, BRIGHT, BRIGHT, ga);
                box(glow, m, n, -0.09F, -0.09F, 1.45F, 0.09F, 0.09F, 1.98F, CORE, CORE, CORE, ga);
            }
        }
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    /** Esfera UV de color plano (varias capas translucidas dan el degradado). */
    private static void sphere(VertexConsumer c, Matrix4f m, Matrix3f n, float r, int seg, int[] tile, int alpha) {
        int lat = Math.max(4, seg / 2);
        for (int i = 0; i < lat; i++) {
            float a0 = (float) Math.PI * i / lat - (float) Math.PI / 2.0F;
            float a1 = (float) Math.PI * (i + 1) / lat - (float) Math.PI / 2.0F;
            for (int j = 0; j < seg; j++) {
                float b0 = (float) (Math.PI * 2.0D * j / seg);
                float b1 = (float) (Math.PI * 2.0D * (j + 1) / seg);
                float[] p00 = sp(r, a0, b0), p10 = sp(r, a0, b1), p11 = sp(r, a1, b1), p01 = sp(r, a1, b0);
                float nx = (p00[0] + p11[0]) / r, ny = (p00[1] + p11[1]) / r, nz = (p00[2] + p11[2]) / r;
                face(c, m, n, p00[0], p00[1], p00[2], p10[0], p10[1], p10[2], p11[0], p11[1], p11[2],
                        p01[0], p01[1], p01[2], nx, ny, nz, tile, alpha);
            }
        }
    }

    private static float[] sp(float r, float lat, float lon) {
        float cl = Mth.cos(lat);
        return new float[]{r * cl * Mth.cos(lon), r * Mth.sin(lat), r * cl * Mth.sin(lon)};
    }

    /** Anillo plano (sello) en el plano XY, con la textura completa. */
    private static void ring(VertexConsumer c, Matrix4f m, Matrix3f n, float r, int alpha) {
        float[][] q = {{-r, -r, 0, 0}, {r, -r, 1, 0}, {r, r, 1, 1}, {-r, r, 0, 1}};
        for (float[] v : q) {
            c.vertex(m, v[0], v[1], 0.0F).color(255, 255, 255, Mth.clamp(alpha, 0, 255)).uv(v[2], v[3])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 0, 1).endVertex();
        }
        for (int i = 3; i >= 0; i--) {
            float[] v = q[i];
            c.vertex(m, v[0], v[1], 0.0F).color(255, 255, 255, Mth.clamp(alpha, 0, 255)).uv(v[2], v[3])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 0, -1).endVertex();
        }
    }

    /** Esquirla: bipiramide alargada a lo largo de Z. */
    private static void shard(VertexConsumer c, Matrix4f m, Matrix3f n, float w, float len, int[] a, int[] b) {
        taper(c, m, n, 0.0F, len, w, 0.0F, w * 0.6F, 0.0F, a, b);
        taper(c, m, n, 0.0F, -len * 0.7F, w, 0.0F, w * 0.6F, 0.0F, b, a);
    }

    /** Tronco de piramide rectangular entre z0 y z1 (semiancho x/y al inicio y al final). */
    private static void taper(VertexConsumer c, Matrix4f m, Matrix3f n, float z0, float z1,
                              float x0, float x1, float y0, float y1, int[] top, int[] side) {
        float[][] a = {{-x0, -y0}, {x0, -y0}, {x0, y0}, {-x0, y0}};
        float[][] b = {{-x1, -y1}, {x1, -y1}, {x1, y1}, {-x1, y1}};
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            float ex = a[j][0] - a[i][0], ey = a[j][1] - a[i][1];
            float nx = ey, ny = -ex;
            float len = Mth.sqrt(nx * nx + ny * ny);
            nx /= len == 0 ? 1 : len;
            ny /= len == 0 ? 1 : len;
            face(c, m, n, a[i][0], a[i][1], z0, a[j][0], a[j][1], z0, b[j][0], b[j][1], z1, b[i][0], b[i][1], z1,
                    nx, ny, 0, (i % 2 == 0) ? side : top, 255);
        }
    }

    private static float u(int[] tile) {
        return (tile[0] * 4 + 2) / 16.0F;
    }

    private static float v(int[] tile) {
        return (tile[1] * 4 + 2) / 16.0F;
    }

    private static void box(VertexConsumer c, Matrix4f m, Matrix3f n, float x0, float y0, float z0, float x1, float y1,
                            float z1, int[] top, int[] side, int[] bottom, int alpha) {
        face(c, m, n, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, top, alpha);
        face(c, m, n, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, bottom, alpha);
        face(c, m, n, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0, side, alpha);
        face(c, m, n, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0, side, alpha);
        face(c, m, n, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, 0, 0, 1, side, alpha);
        face(c, m, n, x1, y0, z0, x1, y1, z0, x0, y1, z0, x0, y0, z0, 0, 0, -1, side, alpha);
    }

    private static void face(VertexConsumer c, Matrix4f m, Matrix3f n,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz, int[] tile, int alpha) {
        vertex(c, m, n, ax, ay, az, nx, ny, nz, tile, alpha);
        vertex(c, m, n, bx, by, bz, nx, ny, nz, tile, alpha);
        vertex(c, m, n, cx, cy, cz, nx, ny, nz, tile, alpha);
        vertex(c, m, n, dx, dy, dz, nx, ny, nz, tile, alpha);
        vertex(c, m, n, dx, dy, dz, -nx, -ny, -nz, tile, alpha);
        vertex(c, m, n, cx, cy, cz, -nx, -ny, -nz, tile, alpha);
        vertex(c, m, n, bx, by, bz, -nx, -ny, -nz, tile, alpha);
        vertex(c, m, n, ax, ay, az, -nx, -ny, -nz, tile, alpha);
    }

    private static void vertex(VertexConsumer c, Matrix4f m, Matrix3f n, float x, float y, float z,
                               float nx, float ny, float nz, int[] tile, int alpha) {
        c.vertex(m, x, y, z)
                .color(255, 255, 255, alpha)
                .uv(u(tile), v(tile))
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(n, nx, ny, nz)
                .endVertex();
    }
}
