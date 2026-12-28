package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.ArcaneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Hechizos de área del Mago, armados con bloquecitos en movimiento (nada de nubes de partículas). */
final class ArcaneZones {

    private static final ResourceLocation FIRE = tex("elem_fire");
    private static final ResourceLocation ICE = tex("elem_ice");
    private static final ResourceLocation WIND = tex("elem_wind");
    private static final ResourceLocation WATER = tex("elem_water");
    private static final ResourceLocation MANA = tex("elem_mana");

    private ArcaneZones() {
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/" + name + ".png");
    }

    private static VertexConsumer glow(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(RenderType.entityTranslucentEmissive(texture));
    }

    private static VertexConsumer solid(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
    }

    /** Entrada y salida suaves de un efecto que dura `life` ticks. */
    private static float envelope(float age, float life, float in, float out) {
        return Mth.clamp(age / in, 0.0F, 1.0F) * Mth.clamp((life - age) / out, 0.0F, 1.0F);
    }

    /** Una pieza a `radius` del centro, en el ángulo dado, mirando hacia afuera. */
    private static void piece(PoseStack pose, VertexConsumer buffer, float angle, float radius, float y,
                              float hx, float hy, float hz, int color, float alpha) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.translate(0.0F, y, radius);
        Cubes.box(pose, buffer, hx, hy, hz, color, alpha);
        pose.popPose();
    }

    static void bolt(ArcaneEntity e, float age, PoseStack pose, MultiBufferSource buffers) {
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(e.getXRot()));
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(age * 30.0F));
        pose.mulPose(Axis.XP.rotationDegrees(45.0F));
        Cubes.box(pose, solid(buffers, MANA), 0.17F, 0.17F, 0.17F, 0xFFFFFF, 1.0F);
        Cubes.box(pose, glow(buffers, MANA), 0.28F, 0.28F, 0.28F, 0x9FF8E8, 0.4F);
        pose.popPose();
        VertexConsumer trail = glow(buffers, MANA);
        // estela: cubos cada vez más chicos que quedan atrás
        for (int i = 1; i <= 5; i++) {
            pose.pushPose();
            pose.translate(0.0F, 0.0F, -0.34F * i);
            pose.mulPose(Axis.ZP.rotationDegrees(age * 25.0F + i * 40.0F));
            float s = 0.13F * (1.0F - i / 6.5F);
            Cubes.box(pose, trail, s, s, s, 0x9FF8E8, 0.75F - i * 0.11F);
            pose.popPose();
        }
        for (int i = 0; i < 3; i++) {
            float a = age * 38.0F + i * 120.0F;
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(a));
            pose.translate(0.0F, 0.36F, -0.08F);
            Cubes.box(pose, trail, 0.035F, 0.035F, 0.09F, 0xD8FFF6, 0.95F);
            pose.translate(0.0F, -0.1F, -0.34F);
            Cubes.box(pose, trail, 0.02F, 0.02F, 0.2F, 0x6FE0D0, 0.5F);
            pose.popPose();
        }
    }

    /** Anillo de maná que se expande desde los pies. */
    static void nova(float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = glow(buffers, MANA);
        float t = Mth.clamp(age / 15.0F, 0.0F, 1.0F);
        float radius = 0.4F + 4.0F * (1.0F - (1.0F - t) * (1.0F - t));
        float fade = 1.0F - t * t;
        for (int i = 0; i < 40; i++) {
            piece(pose, buffer, i * 9.0F, radius, 0.12F, radius * 0.085F, 0.04F + 0.22F * fade * (i % 2), 0.05F, 0xC4FFF4, fade);
        }
        for (int i = 0; i < 24; i++) {
            piece(pose, buffer, i * 15.0F + 7.0F, radius * 0.7F, 0.05F, radius * 0.09F, 0.03F, 0.03F, 0x6FE0D0, fade * 0.7F);
        }
    }

    static void flameRing(float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer core = solid(buffers, FIRE);
        VertexConsumer halo = glow(buffers, FIRE);
        float grow = envelope(age, ArcaneEntity.Kind.FLAME_RING.life, 7.0F, 12.0F);
        for (int i = 0; i < 28; i++) {
            float flicker = 0.7F + 0.3F * Mth.sin(age * 0.8F + i * 1.9F);
            float height = (0.55F + 0.45F * (i % 3 == 0 ? 1.0F : 0.4F)) * flicker * grow;
            float angle = i * (360.0F / 28.0F) + age * 1.4F;
            piece(pose, core, angle, 3.3F, height * 0.5F, 0.2F * grow, height * 0.5F, 0.12F * grow, 0xFFFFFF, 1.0F);
            piece(pose, core, angle + 3.0F, 3.3F, height * 1.15F, 0.1F * grow, height * 0.25F, 0.07F * grow, 0xFFE0A0, 1.0F);
            piece(pose, halo, angle, 3.3F, height * 0.7F, 0.27F * grow, height * 0.75F, 0.18F * grow, 0xFF7020, 0.35F);
        }
        for (int i = 0; i < 12; i++) {
            float rise = (age * 0.09F + i * 0.37F) % 1.0F;
            piece(pose, halo, i * 77.0F - age * 3.0F, 1.0F + (i % 4) * 0.7F, rise * 2.2F, 0.05F, 0.05F, 0.05F, 0xFFC040, (1.0F - rise) * grow);
        }
    }

    /** Aviso en el piso: dónde va a caer. */
    static void mark(float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = glow(buffers, FIRE);
        float fade = envelope(age, ArcaneEntity.Kind.MARK.life, 4.0F, 4.0F);
        float shrink = 1.0F - 0.55F * Mth.clamp(age / 34.0F, 0.0F, 1.0F);
        for (int i = 0; i < 32; i++) {
            piece(pose, buffer, i * 11.25F + age * 5.0F, 4.6F, 0.04F, 0.3F, 0.02F, 0.06F, 0xFF8030, fade);
        }
        for (int i = 0; i < 8; i++) {
            piece(pose, buffer, i * 45.0F - age * 7.0F, 4.6F * shrink, 0.05F, 0.06F, 0.02F, 0.6F, 0xFFD060, fade);
        }
    }

    static void meteor(float age, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(age * 11.0F));
        pose.mulPose(Axis.XP.rotationDegrees(age * 17.0F));
        VertexConsumer rock = solid(buffers, FIRE);
        Cubes.box(pose, rock, 0.85F, 0.85F, 0.85F, 0x6A2A18, 1.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
        Cubes.box(pose, rock, 0.72F, 0.72F, 0.95F, 0x4A1C12, 1.0F);
        pose.mulPose(Axis.YP.rotationDegrees(45.0F));
        Cubes.box(pose, rock, 0.98F, 0.3F, 0.3F, 0xFF9030, 1.0F);
        Cubes.box(pose, rock, 0.3F, 0.98F, 0.3F, 0xFFB040, 1.0F);
        Cubes.box(pose, glow(buffers, FIRE), 1.2F, 1.2F, 1.2F, 0xFF6010, 0.3F);
        pose.popPose();
        // cola: apunta hacia atrás de la caída
        VertexConsumer flame = glow(buffers, FIRE);
        for (int i = 1; i <= 8; i++) {
            float s = 0.75F * (1.0F - i / 9.5F);
            pose.pushPose();
            pose.translate(-0.3F * i + 0.12F * Mth.sin(age * 2.0F + i), 0.9F * i, -0.18F * i);
            pose.mulPose(Axis.YP.rotationDegrees(age * 40.0F + i * 33.0F));
            Cubes.box(pose, flame, s, s, s, i > 4 ? 0xB03018 : 0xFFC050, 0.75F - i * 0.07F);
            pose.popPose();
        }
    }

    static void iceSpikes(float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = solid(buffers, ICE);
        float grow = envelope(age, ArcaneEntity.Kind.ICE_SPIKES.life, 3.0F, 6.0F);
        for (int i = 0; i < 22; i++) {
            float radius = i < 8 ? 1.3F : 2.5F;
            float height = (i < 8 ? 1.9F : 0.9F + 0.5F * (i % 3)) * grow;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * (i < 8 ? 45.0F : 25.7F)));
            pose.translate(0.0F, 0.0F, radius);
            pose.mulPose(Axis.XP.rotationDegrees(i < 8 ? -18.0F : 24.0F));
            // tres tramos cada vez más finos: un cristal en punta
            Cubes.box(pose, buffer, 0.2F, height * 0.25F, 0.2F, 0xB8E8FF, 1.0F);
            pose.translate(0.0F, height * 0.45F, 0.0F);
            Cubes.box(pose, buffer, 0.13F, height * 0.25F, 0.13F, 0xE0F6FF, 1.0F);
            pose.translate(0.0F, height * 0.4F, 0.0F);
            Cubes.box(pose, buffer, 0.06F, height * 0.18F, 0.06F, 0xFFFFFF, 1.0F);
            pose.popPose();
        }
    }

    static void iceFall(ArcaneEntity e, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = solid(buffers, ICE);
        pose.mulPose(Axis.YP.rotationDegrees(e.getId() * 53.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(-15.0F));
        Cubes.box(pose, buffer, 0.11F, 0.3F, 0.11F, 0xD8F2FF, 1.0F);
        pose.translate(0.0F, -0.4F, 0.0F);
        Cubes.box(pose, buffer, 0.05F, 0.12F, 0.05F, 0xFFFFFF, 1.0F);
        pose.translate(0.0F, 0.85F, 0.0F);
        Cubes.box(pose, glow(buffers, ICE), 0.04F, 0.35F, 0.04F, 0xA0D8FF, 0.5F);
    }

    static void gust(float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = glow(buffers, WIND);
        float fade = envelope(age, ArcaneEntity.Kind.GUST.life, 2.0F, 7.0F);
        for (int layer = 0; layer < 5; layer++) {
            float y = layer * 0.5F + age * 0.22F;
            float radius = 1.0F + 0.45F * layer + age * 0.08F;
            for (int i = 0; i < 9; i++) {
                piece(pose, buffer, i * 40.0F + layer * 23.0F + age * 26.0F, radius, y, radius * 0.22F, 0.04F, 0.03F,
                        0xE8FFF0, fade * (i % 3 == 0 ? 0.3F : 0.8F));
            }
        }
    }

    static void tornado(float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = glow(buffers, WIND);
        float grow = envelope(age, ArcaneEntity.Kind.TORNADO.life, 10.0F, 12.0F);
        for (int layer = 0; layer < 14; layer++) {
            float h = layer / 13.0F;
            float radius = (0.25F + 1.9F * h * h + 0.3F * h) * grow;
            float sway = 0.25F * Mth.sin(age * 0.2F + layer * 0.5F) * h;
            pose.pushPose();
            pose.translate(sway, layer * 0.34F * grow, sway * 0.6F);
            float spin = age * (34.0F - 14.0F * h) + layer * 49.0F;
            for (int i = 0; i < 7; i++) {
                piece(pose, buffer, spin + i * 51.4F, radius, 0.05F * (i % 3), radius * 0.3F, 0.07F, 0.04F,
                        i % 3 == 0 ? 0xFFFFFF : 0xBFF0D8, 0.75F * grow * (i % 2 == 0 ? 1.0F : 0.55F));
            }
            pose.popPose();
        }
        VertexConsumer debris = solid(buffers, WIND);
        for (int i = 0; i < 8; i++) {
            float h = (age * 0.035F + i * 0.125F) % 1.0F;
            piece(pose, debris, age * 21.0F + i * 45.0F, 0.5F + 2.0F * h, h * 4.4F, 0.08F, 0.08F, 0.08F, 0x8A8470, 1.0F);
        }
    }

    static void bubble(float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = glow(buffers, WATER);
        float grow = envelope(age, ArcaneEntity.Kind.BUBBLE.life, 6.0F, 10.0F);
        float radius = 1.35F * grow;
        pose.translate(0.0F, 1.0F, 0.0F);
        // tres cintas de agua que orbitan en planos distintos
        for (int ring = 0; ring < 3; ring++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(age * 5.0F + ring * 60.0F));
            pose.mulPose(Axis.XP.rotationDegrees(ring * 55.0F - 40.0F));
            for (int i = 0; i < 26; i++) {
                float wave = 1.0F + 0.06F * Mth.sin(age * 0.5F + i * 0.9F);
                piece(pose, buffer, i * (360.0F / 26.0F) + age * (8.0F + ring * 3.0F), radius * wave, 0.0F,
                        radius * 0.12F, 0.05F, 0.04F, i % 4 == 0 ? 0xE8FAFF : 0x7FC8FF, 0.85F * grow);
            }
            pose.popPose();
        }
    }

    static void whirlpool(float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucent(WATER));
        VertexConsumer foam = glow(buffers, WATER);
        float grow = envelope(age, ArcaneEntity.Kind.WHIRLPOOL.life, 10.0F, 12.0F);
        // tres brazos en espiral que se cierran hacia el centro
        for (int arm = 0; arm < 3; arm++) {
            for (int i = 0; i < 18; i++) {
                float k = i / 17.0F;
                float radius = (0.4F + 4.2F * k) * grow;
                float angle = arm * 120.0F + k * 250.0F + age * 9.0F;
                float height = 0.08F + 0.35F * k * (0.6F + 0.4F * Mth.sin(age * 0.5F + i));
                piece(pose, body, angle, radius, height * 0.5F, 0.16F + 0.3F * k, height * 0.5F * grow, 0.18F, 0xFFFFFF, 0.8F);
                if (i % 3 == 0) {
                    piece(pose, foam, angle, radius, height + 0.05F, 0.14F + 0.2F * k, 0.05F, 0.1F, 0xE8FAFF, 0.9F * grow);
                }
            }
        }
    }
}
