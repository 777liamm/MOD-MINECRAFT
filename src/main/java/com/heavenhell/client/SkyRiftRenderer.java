package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.config.HHConfig;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * Dibuja el cielo del despertar: tinte del cielo, portal con remolino, anillo, rayos y grietas.
 * Todo está anclado al mundo (una dirección fija en el cielo), no a la pantalla.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class SkyRiftRenderer {

    /** Dirección fija del portal en el cielo (mundo). */
    public static final Vec3 CENTER = new Vec3(0.35D, 0.80D, -0.50D).normalize();
    private static final Vec3 AXIS_U = CENTER.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
    private static final Vec3 AXIS_V = CENTER.cross(AXIS_U).normalize();

    private static final double SKY_RADIUS = 100.0D;
    private static final float MAX_RADIUS = 0.46F;

    private SkyRiftRenderer() {
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        if (!HHConfig.CLIENT.skyEffectsEnabled.get() || !ClientAwakeningState.skyVisible()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return;
        }

        float partial = event.getPartialTick();
        float tint = ClientAwakeningState.skyTint(partial);
        float portal = ClientAwakeningState.portal(partial);
        if (tint <= 0.0F && portal <= 0.0F) {
            return;
        }
        float progress = ClientAwakeningState.isActive() ? ClientAwakeningState.progress(partial) : 1.0F;
        float time = (float) ((Util.getMillis() % 1_000_000L) / 1000.0D);
        float pulse = 0.85F + 0.15F * Mth.sin(time * (2.0F + 4.0F * progress));

        Matrix4f pose = event.getPoseStack().last().pose();

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        if (tint > 0.0F) {
            drawDome(pose, tint, pulse);
        }
        if (portal > 0.02F) {
            float radius = Math.max(0.05F, MAX_RADIUS * portal);
            drawCore(pose, radius, portal);

            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            drawHalo(pose, radius, portal, pulse);
            drawSwirl(pose, radius, portal, time);
            drawRim(pose, radius, portal, pulse);
            drawRays(pose, radius, portal, time, pulse);
            if (portal > 0.3F) {
                drawCracks(pose, radius, portal, pulse);
            }
        }

        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    /** Tiñe la niebla y el color del horizonte hacia violeta/carmesí. */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!HHConfig.CLIENT.skyEffectsEnabled.get() || !ClientAwakeningState.skyVisible()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.level.dimension() != Level.OVERWORLD) {
            return;
        }
        float tint = ClientAwakeningState.skyTint((float) event.getPartialTick());
        float sky = minecraft.level.getBrightness(LightLayer.SKY, minecraft.player.blockPosition()) / 15.0F;
        float k = Mth.clamp(tint * 0.8F * sky, 0.0F, 1.0F);
        if (k <= 0.0F) {
            return;
        }
        event.setRed(Mth.lerp(k, event.getRed(), 0.38F));
        event.setGreen(Mth.lerp(k, event.getGreen(), 0.06F));
        event.setBlue(Mth.lerp(k, event.getBlue(), 0.32F));
    }

    /** El campo de visión se abre un poco hacia el clímax, como si el mundo se estirara. */
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (!ClientAwakeningState.isActive() || !HHConfig.CLIENT.cameraShakeEnabled.get()) {
            return;
        }
        float progress = ClientAwakeningState.progress((float) event.getPartialTick());
        double pulse = 0.5D + 0.5D * Math.sin(Util.getMillis() / 1000.0D * (3.0D + 6.0D * progress));
        event.setFOV(event.getFOV() + progress * progress * 7.0D + pulse * progress * 2.5D);
    }

    /** Chispas que suben hacia el portal alrededor del jugador. */
    public static void spawnAmbientParticles(Minecraft minecraft) {
        if (!HHConfig.CLIENT.skyEffectsEnabled.get() || !ClientAwakeningState.isActive()
                || minecraft.level == null || minecraft.player == null
                || minecraft.level.dimension() != Level.OVERWORLD) {
            return;
        }
        float progress = ClientAwakeningState.progress();
        if (progress < 0.2F) {
            return;
        }
        Random random = new Random();
        int count = 1 + (int) (progress * 4.0F);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = 3.0D + random.nextDouble() * 10.0D;
            double x = minecraft.player.getX() + Math.cos(angle) * distance;
            double z = minecraft.player.getZ() + Math.sin(angle) * distance;
            double y = minecraft.player.getY() + random.nextDouble() * 3.0D;
            double speed = 0.05D + random.nextDouble() * 0.07D;
            minecraft.level.addParticle(i % 3 == 0 ? ParticleTypes.PORTAL : ParticleTypes.END_ROD,
                    x, y, z, CENTER.x * speed, 0.07D + speed, CENTER.z * speed);
        }
    }

    // ------------------------------------------------------------------ geometría

    private static BufferBuilder begin(VertexFormat.Mode mode) {
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(mode, DefaultVertexFormat.POSITION_COLOR);
        return builder;
    }

    private static void end(BufferBuilder builder) {
        BufferUploader.drawWithShader(builder.end());
    }

    /** Vértice en la esfera del cielo a partir de una dirección cualquiera. */
    private static void vertex(BufferBuilder b, Matrix4f pose, Vec3 direction, float r, float g, float bl, float a) {
        Vec3 p = direction.normalize().scale(SKY_RADIUS);
        b.vertex(pose, (float) p.x, (float) p.y, (float) p.z).color(r, g, bl, Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }

    /** Punto del plano del portal: ángulo alrededor del centro y distancia angular aproximada. */
    private static Vec3 around(double angle, double radius) {
        return CENTER.add(AXIS_U.scale(Math.cos(angle) * radius)).add(AXIS_V.scale(Math.sin(angle) * radius));
    }

    private static Vec3 skyPoint(double azimuth, double elevation) {
        double c = Math.cos(elevation);
        return new Vec3(Math.cos(azimuth) * c, Math.sin(elevation), Math.sin(azimuth) * c);
    }

    private static void drawDome(Matrix4f pose, float tint, float pulse) {
        final int rings = 12;
        final int segments = 28;
        double minElevation = -0.12D;
        double maxElevation = Math.PI / 2.0D;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int i = 0; i < rings; i++) {
            double e0 = Mth.lerp(i / (double) rings, minElevation, maxElevation);
            double e1 = Mth.lerp((i + 1) / (double) rings, minElevation, maxElevation);
            float f0 = (float) i / rings;
            float f1 = (float) (i + 1) / rings;
            for (int j = 0; j < segments; j++) {
                double a0 = j * Math.PI * 2.0D / segments;
                double a1 = (j + 1) * Math.PI * 2.0D / segments;
                quadDome(b, pose, a0, a1, e0, e1, f0, f1, tint, pulse);
            }
        }
        end(b);
    }

    private static void quadDome(BufferBuilder b, Matrix4f pose, double a0, double a1, double e0, double e1,
                                 float f0, float f1, float tint, float pulse) {
        domeVertex(b, pose, a0, e0, f0, tint, pulse);
        domeVertex(b, pose, a1, e0, f0, tint, pulse);
        domeVertex(b, pose, a1, e1, f1, tint, pulse);
        domeVertex(b, pose, a0, e1, f1, tint, pulse);
    }

    private static void domeVertex(BufferBuilder b, Matrix4f pose, double azimuth, double elevation, float f, float tint, float pulse) {
        // Horizonte carmesí encendido -> cenit violeta profundo.
        float r = Mth.lerp(f, 0.78F, 0.14F);
        float g = Mth.lerp(f, 0.14F, 0.02F);
        float bl = Mth.lerp(f, 0.22F, 0.30F);
        float alpha = tint * Mth.lerp(f, 0.55F, 0.78F) * pulse;
        vertex(b, pose, skyPoint(azimuth, elevation), r, g, bl, alpha);
    }

    private static void drawCore(Matrix4f pose, float radius, float portal) {
        BufferBuilder b = begin(VertexFormat.Mode.TRIANGLE_FAN);
        vertex(b, pose, CENTER, 0.01F, 0.0F, 0.03F, 0.97F * portal);
        final int segments = 56;
        for (int i = 0; i <= segments; i++) {
            vertex(b, pose, around(i * Math.PI * 2.0D / segments, radius), 0.10F, 0.02F, 0.20F, 0.92F * portal);
        }
        end(b);
    }

    private static void drawHalo(Matrix4f pose, float radius, float portal, float pulse) {
        final int segments = 56;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int i = 0; i < segments; i++) {
            double a0 = i * Math.PI * 2.0D / segments;
            double a1 = (i + 1) * Math.PI * 2.0D / segments;
            float inner = 0.55F * portal * pulse;
            vertex(b, pose, around(a0, radius), 1.0F, 0.80F, 0.45F, inner);
            vertex(b, pose, around(a1, radius), 1.0F, 0.80F, 0.45F, inner);
            vertex(b, pose, around(a1, radius * 2.4D), 0.55F, 0.25F, 0.95F, 0.0F);
            vertex(b, pose, around(a0, radius * 2.4D), 0.55F, 0.25F, 0.95F, 0.0F);
        }
        end(b);
    }

    private static void drawSwirl(Matrix4f pose, float radius, float portal, float time) {
        final int arms = 5;
        final int steps = 18;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int arm = 0; arm < arms; arm++) {
            double base = arm * Math.PI * 2.0D / arms + time * 0.55D;
            for (int s = 0; s < steps; s++) {
                float n0 = (float) s / steps;
                float n1 = (float) (s + 1) / steps;
                double a0 = base + n0 * 3.4D;
                double a1 = base + n1 * 3.4D;
                double w0 = 0.30D * (1.0D - n0 * 0.6D);
                double w1 = 0.30D * (1.0D - n1 * 0.6D);
                double r0 = radius * (0.08D + 0.92D * n0);
                double r1 = radius * (0.08D + 0.92D * n1);
                float al0 = portal * 0.55F * Mth.sin(n0 * Mth.PI);
                float al1 = portal * 0.55F * Mth.sin(n1 * Mth.PI);
                swirlVertex(b, pose, a0 - w0, r0, n0, al0);
                swirlVertex(b, pose, a0 + w0, r0, n0, al0);
                swirlVertex(b, pose, a1 + w1, r1, n1, al1);
                swirlVertex(b, pose, a1 - w1, r1, n1, al1);
            }
        }
        end(b);
    }

    private static void swirlVertex(BufferBuilder b, Matrix4f pose, double angle, double radius, float n, float alpha) {
        // Violeta en el centro, dorado hacia el borde.
        vertex(b, pose, around(angle, radius), Mth.lerp(n, 0.55F, 1.0F), Mth.lerp(n, 0.20F, 0.78F), Mth.lerp(n, 0.95F, 0.35F), alpha);
    }

    private static void drawRim(Matrix4f pose, float radius, float portal, float pulse) {
        final int segments = 64;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int i = 0; i < segments; i++) {
            double a0 = i * Math.PI * 2.0D / segments;
            double a1 = (i + 1) * Math.PI * 2.0D / segments;
            float flicker = 0.80F + 0.20F * Mth.sin(i * 0.9F + pulse * 9.0F);
            float alpha = portal * flicker;
            // Anillo dorado brillante.
            vertex(b, pose, around(a0, radius * 0.97D), 1.0F, 0.88F, 0.50F, alpha);
            vertex(b, pose, around(a1, radius * 0.97D), 1.0F, 0.88F, 0.50F, alpha);
            vertex(b, pose, around(a1, radius * 1.07D), 1.0F, 0.75F, 0.35F, alpha * 0.15F);
            vertex(b, pose, around(a0, radius * 1.07D), 1.0F, 0.75F, 0.35F, alpha * 0.15F);
            // Filo interior blanco.
            vertex(b, pose, around(a0, radius * 0.90D), 1.0F, 1.0F, 1.0F, 0.0F);
            vertex(b, pose, around(a1, radius * 0.90D), 1.0F, 1.0F, 1.0F, 0.0F);
            vertex(b, pose, around(a1, radius * 0.97D), 1.0F, 0.98F, 0.85F, alpha * 0.9F);
            vertex(b, pose, around(a0, radius * 0.97D), 1.0F, 0.98F, 0.85F, alpha * 0.9F);
        }
        end(b);
    }

    private static void drawRays(Matrix4f pose, float radius, float portal, float time, float pulse) {
        final int rays = 14;
        Random random = new Random(7731L);
        BufferBuilder b = begin(VertexFormat.Mode.TRIANGLES);
        for (int i = 0; i < rays; i++) {
            double angle = i * Math.PI * 2.0D / rays + time * 0.05D + random.nextDouble() * 0.2D;
            double length = radius * (2.0D + 2.0D * random.nextDouble()) * (0.8D + 0.2D * pulse);
            double width = 0.045D + random.nextDouble() * 0.04D;
            boolean gold = i % 2 == 0;
            float r = gold ? 1.0F : 0.65F;
            float g = gold ? 0.82F : 0.30F;
            float bl = gold ? 0.45F : 1.0F;
            float alpha = portal * 0.5F;
            vertex(b, pose, around(angle - width, radius * 1.03D), r, g, bl, alpha);
            vertex(b, pose, around(angle + width, radius * 1.03D), r, g, bl, alpha);
            vertex(b, pose, around(angle, length), r, g, bl, 0.0F);
        }
        end(b);
    }

    private static void drawCracks(Matrix4f pose, float radius, float portal, float pulse) {
        final int cracks = 8;
        final int points = 9;
        Random random = new Random(1337L);
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        float growth = Mth.clamp((portal - 0.3F) / 0.7F, 0.0F, 1.0F);
        for (int c = 0; c < cracks; c++) {
            double angle = c * Math.PI * 2.0D / cracks + random.nextDouble() * 0.35D;
            double maxLength = radius * (1.7D + 1.8D * random.nextDouble()) * growth;
            double previousAngle = angle;
            double previousRadius = radius;
            for (int p = 1; p <= points; p++) {
                double n = (double) p / points;
                double currentAngle = angle + (random.nextDouble() - 0.5D) * 0.22D;
                double currentRadius = radius + (maxLength - radius) * n;
                if (currentRadius <= previousRadius) {
                    continue;
                }
                double thickness = 0.014D * (1.0D - n * 0.7D) * (0.5D + radius * 2.0D);
                float alpha = portal * pulse * (float) (1.0D - n * 0.8D);
                crackVertex(b, pose, previousAngle, previousRadius, -thickness, alpha);
                crackVertex(b, pose, previousAngle, previousRadius, thickness, alpha);
                crackVertex(b, pose, currentAngle, currentRadius, thickness, alpha);
                crackVertex(b, pose, currentAngle, currentRadius, -thickness, alpha);
                previousAngle = currentAngle;
                previousRadius = currentRadius;
            }
        }
        end(b);
    }

    private static void crackVertex(BufferBuilder b, Matrix4f pose, double angle, double radius, double sideOffset, float alpha) {
        Vec3 p = around(angle, radius);
        // Desplazamiento lateral perpendicular a la dirección radial.
        double sx = -Math.sin(angle) * sideOffset;
        double sy = Math.cos(angle) * sideOffset;
        p = p.add(AXIS_U.scale(sx)).add(AXIS_V.scale(sy));
        vertex(b, pose, p, 1.0F, 0.95F, 0.75F, alpha);
    }
}
