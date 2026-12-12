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
                float s = 0.35F + 0.65F * eased;
                pose.mulPose(Axis.YP.rotationDegrees(age * 18.0F));
                pose.mulPose(Axis.XP.rotationDegrees(age * 11.0F));
                pose.scale(s, s, s);
                Matrix4f m = pose.last().pose();
                Matrix3f n = pose.last().normal();
                box(solid, m, n, -0.15F, -0.15F, -0.15F, 0.15F, 0.15F, 0.15F, BRIGHT, BASE, DARK, 255);
                box(solid, m, n, -0.09F, -0.09F, -0.09F, 0.09F, 0.09F, 0.09F, CORE, WET, WET, 255);
                for (int i = 0; i < 4; i++) {
                    double a = age * 0.25D + i * (Math.PI / 2.0D);
                    float x = (float) Math.cos(a) * 0.27F;
                    float z = (float) Math.sin(a) * 0.27F;
                    float y = (float) Math.sin(a * 1.7D + i) * 0.10F;
                    box(solid, m, n, x - 0.05F, y - 0.05F, z - 0.05F, x + 0.05F, y + 0.05F, z + 0.05F, WET, BARB, BLACK, 255);
                }
                int ga = (int) (70.0F * eased * pulse) + 25;
                box(glow, m, n, -0.24F, -0.24F, -0.24F, 0.24F, 0.24F, 0.24F, BARB, BARB, BARB, ga);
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
                    // punta en hoja
                    box(solid, m, n, -0.07F, -0.025F, 1.50F, 0.07F, 0.025F, 1.66F, BRIGHT, MID, BASE, 255);
                    box(solid, m, n, -0.05F, -0.02F, 1.66F, 0.05F, 0.02F, 1.82F, WET, BRIGHT, MID, 255);
                    box(solid, m, n, -0.025F, -0.015F, 1.82F, 0.025F, 0.015F, 1.96F, CORE, WET, BRIGHT, 255);
                    // alas de plumas en la cola
                    box(solid, m, n, -0.30F, -0.01F, 0.00F, -0.04F, 0.01F, 0.14F, BARB, BARB, BARB, 255);
                    box(solid, m, n, 0.04F, -0.01F, 0.00F, 0.30F, 0.01F, 0.14F, BARB, BARB, BARB, 255);
                    box(solid, m, n, -0.24F, -0.01F, 0.14F, -0.04F, 0.01F, 0.26F, BARB, BARB, BARB, 255);
                    box(solid, m, n, 0.04F, -0.01F, 0.14F, 0.24F, 0.01F, 0.26F, BARB, BARB, BARB, 255);
                } else {
                    box(solid, m, n, -0.060F, -0.060F, 1.50F, 0.060F, 0.060F, 1.68F, BRIGHT, MID, BASE, 255);
                    box(solid, m, n, -0.042F, -0.042F, 1.68F, 0.042F, 0.042F, 1.84F, WET, BRIGHT, MID, 255);
                    box(solid, m, n, -0.022F, -0.022F, 1.84F, 0.022F, 0.022F, 1.96F, CORE, WET, BRIGHT, 255);
                    box(solid, m, n, -0.10F, -0.012F, 0.0F, 0.10F, 0.012F, 0.22F, MID, DARK, DARK, 255);
                    box(solid, m, n, -0.012F, -0.10F, 0.0F, 0.012F, 0.10F, 0.22F, MID, DARK, DARK, 255);
                }
                int ga = (int) (60.0F * eased * pulse) + 20;
                box(glow, m, n, -0.075F, -0.075F, 0.1F, 0.075F, 0.075F, 1.5F, BRIGHT, BRIGHT, BRIGHT, ga);
                box(glow, m, n, -0.09F, -0.09F, 1.45F, 0.09F, 0.09F, 1.98F, CORE, CORE, CORE, ga);
            }
        }
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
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
