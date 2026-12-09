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
 * Dibuja el cielo del despertar: tinte del cielo y una grieta irregular que se va desgarrando, con nebulosa
 * en el interior, bordes incandescentes, fisuras y haces de luz.
 * Todo está anclado al mundo (una dirección fija en el cielo), no a la pantalla.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class SkyRiftRenderer {

    /** Dirección fija de la grieta en el cielo (mundo). */
    public static final Vec3 CENTER = new Vec3(0.35D, 0.80D, -0.50D).normalize();
    private static final Vec3 AXIS_U = CENTER.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
    private static final Vec3 AXIS_V = CENTER.cross(AXIS_U).normalize();

    private static final double SKY_RADIUS = 100.0D;

    /** Inclinación de la grieta respecto al eje horizontal del plano (casi vertical, algo ladeada). */
    private static final double AXIS_ANGLE = 1.15D;
    private static final double AXIS_COS = Math.cos(AXIS_ANGLE);
    private static final double AXIS_SIN = Math.sin(AXIS_ANGLE);
    /** Mitad del largo de la grieta totalmente abierta (en unidades del plano del cielo). */
    private static final double HALF_LENGTH = 0.62D;
    /** Mitad del ancho máximo de la abertura. */
    private static final double MAX_HALF_WIDTH = 0.20D;
    private static final int SAMPLES = 48;

    private static final double[] NOISE_TOP = new double[SAMPLES + 1];
    private static final double[] NOISE_BOTTOM = new double[SAMPLES + 1];
    private static final double[] NOISE_ALONG = new double[SAMPLES + 1];

    static {
        Random random = new Random(4242L);
        for (int i = 0; i <= SAMPLES; i++) {
            NOISE_TOP[i] = random.nextDouble();
            NOISE_BOTTOM[i] = random.nextDouble();
            NOISE_ALONG[i] = random.nextDouble();
        }
    }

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
            drawDome(pose, tint, pulse, time);
        }
        if (portal > 0.01F) {
            drawTear(pose, portal, time, pulse);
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

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static float smooth(float x) {
        return x * x * (3.0F - 2.0F * x);
    }

    /** Vértice en la esfera del cielo a partir de una dirección cualquiera. */
    private static void vertex(BufferBuilder b, Matrix4f pose, Vec3 direction, float r, float g, float bl, float a) {
        Vec3 p = direction.normalize().scale(SKY_RADIUS);
        b.vertex(pose, (float) p.x, (float) p.y, (float) p.z).color(r, g, bl, Mth.clamp(a, 0.0F, 1.0F)).endVertex();
    }

    /** Vértice en el plano de la grieta (x hacia un lado, y hacia abajo). */
    private static void plane(BufferBuilder b, Matrix4f pose, double x, double y, float r, float g, float bl, float a) {
        vertex(b, pose, CENTER.add(AXIS_U.scale(x)).add(AXIS_V.scale(y)), r, g, bl, a);
    }

    private static Vec3 skyPoint(double azimuth, double elevation) {
        double c = Math.cos(elevation);
        return new Vec3(Math.cos(azimuth) * c, Math.sin(elevation), Math.sin(azimuth) * c);
    }

    // ------------------------------------------------------------------ cielo

    private static void drawDome(Matrix4f pose, float tint, float pulse, float time) {
        final int rings = 12;
        final int segments = 28;
        double minElevation = -0.12D;
        double maxElevation = Math.PI / 2.0D;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int i = 0; i < rings; i++) {
            double e0 = lerp(minElevation, maxElevation, i / (double) rings);
            double e1 = lerp(minElevation, maxElevation, (i + 1) / (double) rings);
            float f0 = (float) i / rings;
            float f1 = (float) (i + 1) / rings;
            for (int j = 0; j < segments; j++) {
                double a0 = j * Math.PI * 2.0D / segments;
                double a1 = (j + 1) * Math.PI * 2.0D / segments;
                domeVertex(b, pose, a0, e0, f0, tint, pulse, time);
                domeVertex(b, pose, a1, e0, f0, tint, pulse, time);
                domeVertex(b, pose, a1, e1, f1, tint, pulse, time);
                domeVertex(b, pose, a0, e1, f1, tint, pulse, time);
            }
        }
        end(b);
    }

    private static void domeVertex(BufferBuilder b, Matrix4f pose, double azimuth, double elevation, float f,
                                   float tint, float pulse, float time) {
        // Horizonte carmesí encendido -> cenit violeta profundo, con bandas azuladas que se mueven lento.
        float r = Mth.lerp(f, 0.78F, 0.14F);
        float g = Mth.lerp(f, 0.14F, 0.02F);
        float bl = Mth.lerp(f, 0.22F, 0.30F);
        float band = 0.5F + 0.5F * Mth.sin((float) azimuth * 3.0F + time * 0.25F + f * 4.0F);
        float mid = 1.0F - Math.abs(f - 0.5F) * 2.0F;
        float k = band * 0.45F * mid;
        r = Mth.lerp(k, r, 0.12F);
        g = Mth.lerp(k, g, 0.20F);
        bl = Mth.lerp(k, bl, 0.62F);
        float alpha = tint * Mth.lerp(f, 0.55F, 0.78F) * pulse;
        vertex(b, pose, skyPoint(azimuth, elevation), r, g, bl, alpha);
    }

    // ------------------------------------------------------------------ la grieta

    /** Contorno de la grieta en el plano del cielo: bordes superior e inferior irregulares y línea central. */
    private static final class Tear {
        final double[] s = new double[SAMPLES + 1];
        final double[] wobble = new double[SAMPLES + 1];
        final double[] wTop = new double[SAMPLES + 1];
        final double[] wBottom = new double[SAMPLES + 1];
        final double[][] top = new double[SAMPLES + 1][2];
        final double[][] bottom = new double[SAMPLES + 1][2];
        final double[][] mid = new double[SAMPLES + 1][2];
        double widthFrac;
    }

    private static void tearXY(double s, double t, double[] out) {
        out[0] = AXIS_COS * s - AXIS_SIN * t;
        out[1] = AXIS_SIN * s + AXIS_COS * t;
    }

    /**
     * p (0..1) es cuánto se ha abierto el cielo. Primero el desgarro se alarga como una fisura fina y después
     * el hueco se ensancha cada vez más rápido (potencia 2.2): empieza despacio y acelera.
     */
    private static Tear buildTear(float p) {
        Tear tear = new Tear();
        float lengthFrac = smooth(Mth.clamp(p / 0.55F, 0.0F, 1.0F));
        tear.widthFrac = Math.pow(Mth.clamp(p, 0.0F, 1.0F), 2.2D);
        double halfLength = HALF_LENGTH * Math.max(lengthFrac, 0.03F);
        double spacing = 2.0D * halfLength / SAMPLES;
        for (int i = 0; i <= SAMPLES; i++) {
            double u = -1.0D + 2.0D * i / SAMPLES;
            double profile = 1.0D - Math.pow(Math.abs(u), 1.5D);
            double wobble = halfLength * (0.05D * Math.sin(u * 4.0D + 1.3D) + 0.025D * Math.sin(u * 9.0D + 0.4D));
            double hair = 0.004D * profile;
            tear.s[i] = u * halfLength + (NOISE_ALONG[i] - 0.5D) * 0.6D * spacing;
            tear.wobble[i] = wobble;
            tear.wTop[i] = hair + MAX_HALF_WIDTH * tear.widthFrac * profile * (0.65D + 0.7D * NOISE_TOP[i]);
            tear.wBottom[i] = hair + MAX_HALF_WIDTH * tear.widthFrac * profile * (0.65D + 0.7D * NOISE_BOTTOM[i]);
            tearXY(tear.s[i], wobble + tear.wTop[i], tear.top[i]);
            tearXY(tear.s[i], wobble - tear.wBottom[i], tear.bottom[i]);
            tearXY(tear.s[i], wobble, tear.mid[i]);
        }
        return tear;
    }

    private static void drawTear(Matrix4f pose, float p, float time, float pulse) {
        Tear tear = buildTear(p);
        float appear = Mth.clamp(p * 8.0F, 0.0F, 1.0F);
        float openGate = Mth.clamp((float) tear.widthFrac * 10.0F, 0.0F, 1.0F);

        drawInterior(pose, tear, time, appear);

        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        if (openGate > 0.0F) {
            drawStars(pose, tear, time, appear * openGate);
        }
        drawEdgeGlow(pose, tear, time, appear);
        drawCracks(pose, tear, p, pulse, appear);
        if (openGate > 0.0F) {
            drawShafts(pose, tear, time, pulse, appear * openGate);
        }
    }

    /** Relleno: vacío oscuro en el centro que se vuelve nebulosa violeta/magenta/azul y luego oro hacia los bordes. */
    private static void drawInterior(Matrix4f pose, Tear tear, float time, float appear) {
        final int rows = 6;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int i = 0; i < SAMPLES; i++) {
            for (int r = 0; r < rows; r++) {
                float v0 = (float) r / rows;
                float v1 = (float) (r + 1) / rows;
                interiorVertex(b, pose, tear, i, v0, time, appear);
                interiorVertex(b, pose, tear, i + 1, v0, time, appear);
                interiorVertex(b, pose, tear, i + 1, v1, time, appear);
                interiorVertex(b, pose, tear, i, v1, time, appear);
            }
        }
        end(b);
    }

    private static void interiorVertex(BufferBuilder b, Matrix4f pose, Tear tear, int i, float v, float time, float appear) {
        double x = lerp(tear.bottom[i][0], tear.top[i][0], v);
        double y = lerp(tear.bottom[i][1], tear.top[i][1], v);
        float d = Math.abs(2.0F * v - 1.0F);
        float n1 = 0.5F + 0.5F * Mth.sin(i * 0.35F + time * 0.8F + v * 4.0F);
        float n2 = 0.5F + 0.5F * Mth.sin(i * 0.21F - time * 0.5F + v * 7.0F + 2.0F);
        // Mezcla de violeta, magenta y azul que se desplaza.
        float nr = Mth.lerp(n1, Mth.lerp(n2, 0.92F, 0.10F), 0.42F);
        float ng = Mth.lerp(n1, Mth.lerp(n2, 0.22F, 0.28F), 0.10F);
        float nb = Mth.lerp(n1, Mth.lerp(n2, 0.58F, 0.92F), 0.82F);
        float depth = (float) Math.pow(d, 1.8D) * 0.9F;
        float r = Mth.lerp(depth, 0.02F, nr);
        float g = Mth.lerp(depth, 0.0F, ng);
        float bl = Mth.lerp(depth, 0.06F, nb);
        float heat = (float) Math.pow(d, 6.0D) * 0.8F;
        r = Mth.lerp(heat, r, 1.0F);
        g = Mth.lerp(heat, g, 0.78F);
        bl = Mth.lerp(heat, bl, 0.45F);
        plane(b, pose, x, y, r, g, bl, 0.96F * appear);
    }

    /** Estrellas que titilan dentro del hueco, como si detrás hubiera otro cielo. */
    private static void drawStars(Matrix4f pose, Tear tear, float time, float gate) {
        Random random = new Random(99L);
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int k = 0; k < 40; k++) {
            int i = 2 + random.nextInt(SAMPLES - 3);
            double v = 0.2D + 0.6D * random.nextDouble();
            double size = 0.004D + 0.004D * random.nextDouble();
            double x = lerp(tear.bottom[i][0], tear.top[i][0], v);
            double y = lerp(tear.bottom[i][1], tear.top[i][1], v);
            float twinkle = 0.4F + 0.6F * (0.5F + 0.5F * Mth.sin(time * 2.0F + k * 1.7F));
            float alpha = twinkle * gate * 0.9F;
            plane(b, pose, x - size, y - size, 1.0F, 0.95F, 0.8F, alpha);
            plane(b, pose, x + size, y - size, 1.0F, 0.95F, 0.8F, alpha);
            plane(b, pose, x + size, y + size, 1.0F, 0.95F, 0.8F, alpha);
            plane(b, pose, x - size, y + size, 1.0F, 0.95F, 0.8F, alpha);
        }
        end(b);
    }

    /** Resplandor del borde: oro incandescente cerca del filo, violeta y azul más afuera. */
    private static void drawEdgeGlow(Matrix4f pose, Tear tear, float time, float appear) {
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        double[] edge0 = new double[2];
        double[] edge1 = new double[2];
        double[] glow0 = new double[2];
        double[] glow1 = new double[2];
        double[] halo0 = new double[2];
        double[] halo1 = new double[2];
        double[] in0 = new double[2];
        double[] in1 = new double[2];
        for (int side = 0; side < 2; side++) {
            double sign = side == 0 ? 1.0D : -1.0D;
            for (int i = 0; i < SAMPLES; i++) {
                int j = i + 1;
                double w0 = side == 0 ? tear.wTop[i] : tear.wBottom[i];
                double w1 = side == 0 ? tear.wTop[j] : tear.wBottom[j];
                double g0 = (0.03D + 0.06D * tear.widthFrac) * (0.6D + 0.8D * NOISE_TOP[i]);
                double g1 = (0.03D + 0.06D * tear.widthFrac) * (0.6D + 0.8D * NOISE_TOP[j]);
                tearXY(tear.s[i], tear.wobble[i] + sign * w0, edge0);
                tearXY(tear.s[j], tear.wobble[j] + sign * w1, edge1);
                tearXY(tear.s[i], tear.wobble[i] + sign * (w0 + g0), glow0);
                tearXY(tear.s[j], tear.wobble[j] + sign * (w1 + g1), glow1);
                tearXY(tear.s[i], tear.wobble[i] + sign * (w0 + g0 * 3.6D), halo0);
                tearXY(tear.s[j], tear.wobble[j] + sign * (w1 + g1 * 3.6D), halo1);
                tearXY(tear.s[i], tear.wobble[i] + sign * (w0 * 0.80D), in0);
                tearXY(tear.s[j], tear.wobble[j] + sign * (w1 * 0.80D), in1);

                float flick0 = 0.75F + 0.25F * Mth.sin(i * 0.8F + time * 7.0F);
                float flick1 = 0.75F + 0.25F * Mth.sin(j * 0.8F + time * 7.0F);
                float a0 = 0.9F * appear * flick0;
                float a1 = 0.9F * appear * flick1;

                // Franja de oro incandescente hacia afuera.
                plane(b, pose, edge0[0], edge0[1], 1.0F, 0.82F, 0.5F, a0);
                plane(b, pose, edge1[0], edge1[1], 1.0F, 0.82F, 0.5F, a1);
                plane(b, pose, glow1[0], glow1[1], 0.75F, 0.3F, 1.0F, 0.0F);
                plane(b, pose, glow0[0], glow0[1], 0.75F, 0.3F, 1.0F, 0.0F);
                // Halo amplio y tenue de violeta a azul.
                plane(b, pose, glow0[0], glow0[1], 0.6F, 0.25F, 0.95F, 0.28F * appear);
                plane(b, pose, glow1[0], glow1[1], 0.6F, 0.25F, 0.95F, 0.28F * appear);
                plane(b, pose, halo1[0], halo1[1], 0.2F, 0.3F, 1.0F, 0.0F);
                plane(b, pose, halo0[0], halo0[1], 0.2F, 0.3F, 1.0F, 0.0F);
                // Filo blanco justo en el borde.
                plane(b, pose, in0[0], in0[1], 1.0F, 0.95F, 0.8F, 0.0F);
                plane(b, pose, in1[0], in1[1], 1.0F, 0.95F, 0.8F, 0.0F);
                plane(b, pose, edge1[0], edge1[1], 1.0F, 0.98F, 0.88F, a1);
                plane(b, pose, edge0[0], edge0[1], 1.0F, 0.98F, 0.88F, a0);
            }
        }
        end(b);
    }

    /** Fisuras de luz que salen de los bordes y se van extendiendo por el cielo. */
    private static void drawCracks(Matrix4f pose, Tear tear, float p, float pulse, float appear) {
        float growth = Mth.clamp((p - 0.10F) / 0.60F, 0.0F, 1.0F);
        if (growth <= 0.0F) {
            return;
        }
        final int cracks = 16;
        final int points = 7;
        Random random = new Random(1337L);
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int c = 0; c < cracks; c++) {
            boolean topSide = random.nextBoolean();
            int i = 3 + random.nextInt(SAMPLES - 5);
            double[] start = topSide ? tear.top[i] : tear.bottom[i];
            double dirX = start[0] - tear.mid[i][0];
            double dirY = start[1] - tear.mid[i][1];
            double angle = Math.atan2(dirY, dirX) + (random.nextDouble() - 0.5D) * 1.6D;
            double maxLength = (0.10D + 0.30D * random.nextDouble()) * growth;
            double px = start[0];
            double py = start[1];
            for (int k = 1; k <= points; k++) {
                double n = (double) k / points;
                angle += (random.nextDouble() - 0.5D) * 0.7D;
                double step = maxLength / points;
                double nx = px + Math.cos(angle) * step;
                double ny = py + Math.sin(angle) * step;
                double thick = 0.006D * (1.0D - n * 0.6D);
                double sx = -Math.sin(angle) * thick;
                double sy = Math.cos(angle) * thick;
                float a0 = 0.9F * pulse * appear * (float) (1.0D - (n - 1.0D / points) * 0.85D);
                float a1 = 0.9F * pulse * appear * (float) (1.0D - n * 0.85D);
                plane(b, pose, px - sx, py - sy, 1.0F, 0.95F, 0.75F, a0);
                plane(b, pose, px + sx, py + sy, 1.0F, 0.95F, 0.75F, a0);
                plane(b, pose, nx + sx, ny + sy, 1.0F, 0.9F, 0.7F, a1);
                plane(b, pose, nx - sx, ny - sy, 1.0F, 0.9F, 0.7F, a1);
                px = nx;
                py = ny;
            }
        }
        end(b);
    }

    /** Haces de luz que se derraman desde la abertura hacia abajo. */
    private static void drawShafts(Matrix4f pose, Tear tear, float time, float pulse, float gate) {
        Random random = new Random(555L);
        BufferBuilder b = begin(VertexFormat.Mode.TRIANGLES);
        for (int k = 0; k < 6; k++) {
            int i = 6 + random.nextInt(SAMPLES - 11);
            double[] from = tear.mid[i];
            double angle = Math.PI / 2.0D + (random.nextDouble() - 0.5D) * 0.7D;
            double length = (0.5D + 0.5D * random.nextDouble()) * (0.4D + 0.6D * tear.widthFrac);
            double half = 0.03D + 0.05D * tear.widthFrac;
            boolean gold = k % 2 == 0;
            float r = gold ? 1.0F : 0.65F;
            float g = gold ? 0.82F : 0.30F;
            float bl = gold ? 0.45F : 1.0F;
            float alpha = 0.40F * pulse * gate * (0.6F + 0.4F * Mth.sin(time * 3.0F + k * 2.1F));
            double tipX = from[0] + Math.cos(angle) * length;
            double tipY = from[1] + Math.sin(angle) * length;
            plane(b, pose, from[0] - half, from[1], r, g, bl, alpha);
            plane(b, pose, from[0] + half, from[1], r, g, bl, alpha);
            plane(b, pose, tipX, tipY, r, g, bl, 0.0F);
        }
        end(b);
    }
}
