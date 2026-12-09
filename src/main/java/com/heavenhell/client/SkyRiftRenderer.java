package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.SkyRift;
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
    public static final Vec3 CENTER = SkyRift.DIRECTION;
    private static final Vec3 AXIS_U = CENTER.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
    private static final Vec3 AXIS_V = CENTER.cross(AXIS_U).normalize();

    private static final double SKY_RADIUS = 100.0D;

    /** Inclinación del tajo respecto al eje horizontal del plano (casi vertical, algo ladeado). */
    private static final double AXIS_ANGLE = 1.15D;
    private static final double AXIS_COS = Math.cos(AXIS_ANGLE);
    private static final double AXIS_SIN = Math.sin(AXIS_ANGLE);
    /** Mitad del largo del tajo (en unidades del plano del cielo). */
    private static final double HALF_LENGTH = 0.66D;
    /** Mitad del ancho máximo de la abertura. */
    private static final double MAX_HALF_WIDTH = 0.21D;
    private static final int SAMPLES = 160;
    private static final int SPARKS = 36;

    private static final double[] SPARK_POS = new double[SPARKS];
    private static final double[] SPARK_PHASE = new double[SPARKS];
    private static final double[] SPARK_DRIFT = new double[SPARKS];
    private static final double[] SPARK_SPEED = new double[SPARKS];

    static {
        Random random = new Random(2024L);
        for (int i = 0; i < SPARKS; i++) {
            SPARK_POS[i] = random.nextDouble();
            SPARK_PHASE[i] = random.nextDouble();
            SPARK_DRIFT[i] = random.nextDouble() - 0.5D;
            SPARK_SPEED[i] = 0.25D + 0.35D * random.nextDouble();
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
        if (!ClientAwakeningState.isCinematic() || !HHConfig.CLIENT.cameraShakeEnabled.get()) {
            return;
        }
        float progress = ClientAwakeningState.climax((float) event.getPartialTick());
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

    // ------------------------------------------------------------------ el tajo

    /** Contorno del tajo en el plano del cielo: bordes superior e inferior irregulares y línea central curva. */
    private static final class Tear {
        final double[] s = new double[SAMPLES + 1];
        final double[] center = new double[SAMPLES + 1];
        final double[] wTop = new double[SAMPLES + 1];
        final double[] wBottom = new double[SAMPLES + 1];
        final double[][] top = new double[SAMPLES + 1][2];
        final double[][] bottom = new double[SAMPLES + 1][2];
        final double[][] mid = new double[SAMPLES + 1][2];
        /** Último índice ya cortado (el filo avanza de 0 hacia SAMPLES). */
        int last;
        /** 0..1: cuánto del largo ha recorrido el corte. */
        float cut;
        /** 0..1: cuánto se ha abierto el hueco. */
        double widthFrac;
        double length;
    }

    private static void tearXY(double s, double t, double[] out) {
        out[0] = AXIS_COS * s - AXIS_SIN * t;
        out[1] = AXIS_SIN * s + AXIS_COS * t;
    }

    /** Ruido suave (suma de senos) en aprox. [-1, 1]. */
    private static double fbm(double x, double seed) {
        return 0.50D * Math.sin(x * 3.1D + seed)
                + 0.28D * Math.sin(x * 7.3D + seed * 1.7D + 1.1D)
                + 0.15D * Math.sin(x * 15.7D + seed * 2.3D + 2.4D)
                + 0.07D * Math.sin(x * 31.1D + seed * 3.1D);
    }

    /** Dientes afilados irregulares en [0, 1]: los pinchos del borde roto. */
    private static double jag(double x, double seed) {
        return Math.pow(Math.abs(Math.sin(x * 19.3D + seed) * Math.sin(x * 7.1D + seed * 2.0D)), 3.0D);
    }

    private static double frac(double x) {
        return x - Math.floor(x);
    }

    /**
     * p (0..1) es cuánto se ha desgarrado el cielo. Primero el filo recorre el cielo dejando una línea de luz
     * (el tajo, p de 0 a 0.28, empezando lento y acelerando); después el hueco se abre, despacio al principio y
     * cada vez más rápido (potencia 2.4).
     */
    private static Tear buildTear(float p, float time) {
        Tear tear = new Tear();
        float cutT = Mth.clamp(p / 0.28F, 0.0F, 1.0F);
        tear.cut = cutT * cutT * (3.0F - 2.0F * cutT);
        tear.widthFrac = Math.pow(Mth.clamp((p - 0.14F) / 0.86F, 0.0F, 1.0F), 2.4D);
        tear.length = HALF_LENGTH * (0.95D + 0.12D * tear.widthFrac);
        double head = -1.0D + 2.0D * tear.cut;
        tear.last = Mth.clamp((int) Math.floor((head + 1.0D) / 2.0D * SAMPLES), 0, SAMPLES);

        for (int i = 0; i <= tear.last; i++) {
            double u = -1.0D + 2.0D * i / SAMPLES;
            double profile = Math.max(0.0D, 1.0D - Math.pow(Math.abs(u), 1.7D));
            double toHead = head - u;
            double headTaper = Mth.clamp((float) (toHead * 5.0D), 0.0F, 1.0F);
            headTaper = headTaper * headTaper * (3.0D - 2.0D * headTaper);

            tear.s[i] = u * tear.length;
            tear.center[i] = tear.length * (0.11D * Math.sin(u * 2.8D + 0.5D) + 0.06D * fbm(u, 1.3D));

            double open = MAX_HALF_WIDTH * tear.widthFrac * profile * headTaper;
            double topN = Math.max(0.3D, 0.75D + 0.30D * fbm(u * 1.4D, 2.1D) + 0.35D * jag(u, 0.3D));
            double botN = Math.max(0.3D, 0.75D + 0.30D * fbm(u * 1.4D, 5.7D) + 0.35D * jag(u, 4.1D));
            double shimmerTop = 0.0025D * Math.sin(u * 70.0D + time * 9.0D);
            double shimmerBot = 0.0025D * Math.sin(u * 63.0D - time * 8.0D + 1.0D);
            double hair = 0.0022D * (0.3D + 0.7D * profile) * headTaper;

            tear.wTop[i] = Math.max(0.0D, hair + open * topN + shimmerTop * headTaper);
            tear.wBottom[i] = Math.max(0.0D, hair + open * botN + shimmerBot * headTaper);
            tearXY(tear.s[i], tear.center[i] + tear.wTop[i], tear.top[i]);
            tearXY(tear.s[i], tear.center[i] - tear.wBottom[i], tear.bottom[i]);
            tearXY(tear.s[i], tear.center[i], tear.mid[i]);
        }
        return tear;
    }

    private static void edgePoint(Tear tear, int i, double sign, double extra, double[] out) {
        double w = sign > 0.0D ? tear.wTop[i] : tear.wBottom[i];
        tearXY(tear.s[i], tear.center[i] + sign * (w + extra), out);
    }

    private static void drawTear(Matrix4f pose, float p, float time, float pulse) {
        Tear tear = buildTear(p, time);
        float appear = Mth.clamp(p * 20.0F, 0.0F, 1.0F);
        float gate = Mth.clamp((float) tear.widthFrac * 12.0F, 0.0F, 1.0F);

        if (tear.last >= 2) {
            drawShadow(pose, tear, appear);
            drawInterior(pose, tear, time, appear);

            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            if (gate > 0.0F) {
                drawStreaks(pose, tear, time, appear * gate);
                drawStars(pose, tear, time, appear * gate);
            }
            drawEdgeBands(pose, tear, time, appear);
            drawCracks(pose, tear, p, pulse, appear);
            if (gate > 0.0F) {
                drawShafts(pose, tear, time, pulse, appear * gate);
                drawSparks(pose, tear, time, appear * gate);
            }
        } else {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        }

        // Destello en la punta que corta el cielo y en los extremos del tajo.
        double[] start = new double[2];
        tearXY(-tear.length, tear.length * (0.11D * Math.sin(-2.8D + 0.5D) + 0.06D * fbm(-1.0D, 1.3D)), start);
        float headFade = 1.0F - Mth.clamp((p - 0.28F) / 0.12F, 0.0F, 1.0F);
        double[] headPoint = tear.last >= 1 ? tear.mid[tear.last] : start;
        if (headFade > 0.0F) {
            drawFlare(pose, headPoint[0], headPoint[1], 0.05D + 0.015D * Math.sin(time * 14.0D), appear * headFade, pulse, 0.30D);
        }
        if (tear.last >= 2) {
            float tipAlpha = appear * (0.35F + 0.65F * gate);
            double tipRadius = 0.025D + 0.045D * tear.widthFrac;
            drawFlare(pose, tear.mid[0][0], tear.mid[0][1], tipRadius, tipAlpha, pulse, 0.18D + 0.2D * tear.widthFrac);
            if (tear.cut >= 1.0F) {
                drawFlare(pose, tear.mid[tear.last][0], tear.mid[tear.last][1], tipRadius, tipAlpha, pulse, 0.18D + 0.2D * tear.widthFrac);
            }
        } else if (appear > 0.0F) {
            drawFlare(pose, start[0], start[1], 0.03D, appear, pulse, 0.12D);
        }
    }

    /** Sombra violeta oscura alrededor del corte para que resalte contra el cielo. */
    private static void drawShadow(Matrix4f pose, Tear tear, float appear) {
        double[] edge0 = new double[2];
        double[] edge1 = new double[2];
        double[] out0 = new double[2];
        double[] out1 = new double[2];
        double reach = 0.10D + 0.22D * tear.widthFrac;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int side = 0; side < 2; side++) {
            double sign = side == 0 ? 1.0D : -1.0D;
            for (int i = 0; i < tear.last; i++) {
                int j = i + 1;
                edgePoint(tear, i, sign, 0.0D, edge0);
                edgePoint(tear, j, sign, 0.0D, edge1);
                edgePoint(tear, i, sign, reach * ragged(i, sign), out0);
                edgePoint(tear, j, sign, reach * ragged(j, sign), out1);
                float a0 = 0.50F * appear * edgeFade(i, tear.last);
                float a1 = 0.50F * appear * edgeFade(j, tear.last);
                plane(b, pose, edge0[0], edge0[1], 0.03F, 0.0F, 0.08F, a0);
                plane(b, pose, edge1[0], edge1[1], 0.03F, 0.0F, 0.08F, a1);
                plane(b, pose, out1[0], out1[1], 0.03F, 0.0F, 0.08F, 0.0F);
                plane(b, pose, out0[0], out0[1], 0.03F, 0.0F, 0.08F, 0.0F);
            }
        }
        end(b);
    }

    private static double ragged(int i, double sign) {
        return 0.8D + 0.25D * Math.sin(i * 0.31D + sign * 1.3D) + 0.15D * Math.sin(i * 0.83D + 2.0D);
    }

    /** Hace que los efectos se apaguen en los extremos del tajo. */
    private static float edgeFade(int i, int last) {
        float fromStart = Mth.clamp(i / 6.0F, 0.0F, 1.0F);
        float fromHead = Mth.clamp((last - i) / 4.0F, 0.0F, 1.0F);
        return Math.min(fromStart, fromHead) * 0.85F + 0.15F;
    }

    /** Relleno: vacío negro en el centro que se vuelve nebulosa violeta, magenta y azul, y oro incandescente en los bordes. */
    private static void drawInterior(Matrix4f pose, Tear tear, float time, float appear) {
        final int rows = 8;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int i = 0; i < tear.last; i++) {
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
        float n1 = 0.5F + 0.5F * Mth.sin(i * 0.11F + time * 0.8F + v * 4.0F);
        float n2 = 0.5F + 0.5F * Mth.sin(i * 0.07F - time * 0.5F + v * 7.0F + 2.0F);
        float nr = Mth.lerp(n1, Mth.lerp(n2, 0.92F, 0.10F), 0.42F);
        float ng = Mth.lerp(n1, Mth.lerp(n2, 0.22F, 0.28F), 0.10F);
        float nb = Mth.lerp(n1, Mth.lerp(n2, 0.58F, 0.92F), 0.82F);
        float depth = (float) Math.pow(d, 2.0D) * 0.85F;
        float r = Mth.lerp(depth, 0.01F, nr);
        float g = Mth.lerp(depth, 0.0F, ng);
        float bl = Mth.lerp(depth, 0.03F, nb);
        float heat = (float) Math.pow(d, 7.0D) * 0.85F;
        r = Mth.lerp(heat, r, 1.0F);
        g = Mth.lerp(heat, g, 0.8F);
        bl = Mth.lerp(heat, bl, 0.5F);
        plane(b, pose, x, y, r, g, bl, 0.97F * appear);
    }

    /** Franjas de energía que corren por dentro del hueco a lo largo del tajo. */
    private static void drawStreaks(Matrix4f pose, Tear tear, float time, float gate) {
        final int streaks = 14;
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int k = 0; k < streaks; k++) {
            double v = 0.10D + 0.80D * ((k * 0.618034D) % 1.0D);
            double dv = 0.012D;
            float speed = 0.5F + 0.4F * (k % 4);
            boolean cool = k % 3 != 0;
            float r = cool ? (k % 2 == 0 ? 0.45F : 0.75F) : 1.0F;
            float g = cool ? (k % 2 == 0 ? 0.80F : 0.45F) : 0.8F;
            float bl = cool ? 1.0F : 0.5F;
            for (int i = 0; i < tear.last - 1; i += 2) {
                int j = Math.min(i + 2, tear.last);
                float e0 = envelope(i, k, speed, time);
                float e1 = envelope(j, k, speed, time);
                if (e0 < 0.02F && e1 < 0.02F) {
                    continue;
                }
                float a0 = 0.55F * gate * e0 * edgeFade(i, tear.last);
                float a1 = 0.55F * gate * e1 * edgeFade(j, tear.last);
                plane(b, pose, lerp(tear.bottom[i][0], tear.top[i][0], v - dv), lerp(tear.bottom[i][1], tear.top[i][1], v - dv), r, g, bl, a0);
                plane(b, pose, lerp(tear.bottom[j][0], tear.top[j][0], v - dv), lerp(tear.bottom[j][1], tear.top[j][1], v - dv), r, g, bl, a1);
                plane(b, pose, lerp(tear.bottom[j][0], tear.top[j][0], v + dv), lerp(tear.bottom[j][1], tear.top[j][1], v + dv), r, g, bl, a1);
                plane(b, pose, lerp(tear.bottom[i][0], tear.top[i][0], v + dv), lerp(tear.bottom[i][1], tear.top[i][1], v + dv), r, g, bl, a0);
            }
        }
        end(b);
    }

    private static float envelope(int i, int k, float speed, float time) {
        float x = Mth.sin(i * 0.09F - time * speed + k * 1.7F);
        return x <= 0.0F ? 0.0F : x * x * x;
    }

    /** Estrellas que titilan dentro del hueco, como si detrás hubiera otro cielo. */
    private static void drawStars(Matrix4f pose, Tear tear, float time, float gate) {
        if (tear.last < 8) {
            return;
        }
        Random random = new Random(99L);
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int k = 0; k < 40; k++) {
            int i = 2 + (int) (random.nextDouble() * (tear.last - 4));
            double v = 0.2D + 0.6D * random.nextDouble();
            double size = 0.003D + 0.004D * random.nextDouble();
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

    /**
     * Borde incandescente en capas: núcleo blanco, oro, violeta y un halo azul muy suave. Las capas se funden entre
     * sí (gradiente de opacidad) para que no se vean escalones ni bordes duros.
     */
    private static void drawEdgeBands(Matrix4f pose, Tear tear, float time, float appear) {
        double wf = tear.widthFrac;
        // ancho, opacidad inicial, color
        double[] widths = {0.005D + 0.007D * wf, 0.014D + 0.024D * wf, 0.040D + 0.075D * wf, 0.10D + 0.18D * wf, -0.4D};
        float[] alphas = {0.95F, 0.60F, 0.32F, 0.15F, 0.85F};
        float[][] colors = {{1.0F, 0.97F, 0.86F}, {1.0F, 0.78F, 0.40F}, {0.62F, 0.28F, 1.0F}, {0.25F, 0.35F, 1.0F}, {1.0F, 0.80F, 0.50F}};

        double[] p0 = new double[2];
        double[] p1 = new double[2];
        double[] o0 = new double[2];
        double[] o1 = new double[2];
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int side = 0; side < 2; side++) {
            double sign = side == 0 ? 1.0D : -1.0D;
            for (int layer = 0; layer < widths.length; layer++) {
                for (int i = 0; i < tear.last; i++) {
                    int j = i + 1;
                    double w0 = layer == 4 ? -(sign > 0 ? tear.wTop[i] : tear.wBottom[i]) * 0.45D : widths[layer] * ragged(i, sign);
                    double w1 = layer == 4 ? -(sign > 0 ? tear.wTop[j] : tear.wBottom[j]) * 0.45D : widths[layer] * ragged(j, sign);
                    edgePoint(tear, i, sign, 0.0D, p0);
                    edgePoint(tear, j, sign, 0.0D, p1);
                    edgePoint(tear, i, sign, w0, o0);
                    edgePoint(tear, j, sign, w1, o1);
                    float f0 = (0.85F + 0.15F * Mth.sin(i * 0.55F + time * 8.0F + (float) sign * 2.0F)) * edgeFade(i, tear.last);
                    float f1 = (0.85F + 0.15F * Mth.sin(j * 0.55F + time * 8.0F + (float) sign * 2.0F)) * edgeFade(j, tear.last);
                    float[] c = colors[layer];
                    float a = alphas[layer] * appear;
                    plane(b, pose, p0[0], p0[1], c[0], c[1], c[2], a * f0);
                    plane(b, pose, p1[0], p1[1], c[0], c[1], c[2], a * f1);
                    plane(b, pose, o1[0], o1[1], c[0], c[1], c[2], 0.0F);
                    plane(b, pose, o0[0], o0[1], c[0], c[1], c[2], 0.0F);
                }
            }
        }
        end(b);
    }

    /** Fisuras de luz que nacen en los bordes, se ramifican y se afinan hasta desaparecer. */
    private static void drawCracks(Matrix4f pose, Tear tear, float p, float pulse, float appear) {
        float growth = Mth.clamp((p - 0.18F) / 0.60F, 0.0F, 1.0F);
        if (growth <= 0.0F || tear.last < 16) {
            return;
        }
        Random random = new Random(1337L);
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int c = 0; c < 12; c++) {
            boolean topSide = random.nextBoolean();
            int i = 4 + random.nextInt(Math.max(1, tear.last - 8));
            double[] start = topSide ? tear.top[i] : tear.bottom[i];
            double angle = Math.atan2(start[1] - tear.mid[i][1], start[0] - tear.mid[i][0]) + (random.nextDouble() - 0.5D) * 1.4D;
            double length = (0.10D + 0.28D * random.nextDouble()) * growth;
            crack(b, pose, random, start[0], start[1], angle, length, 0.0065D, 0.9F * pulse * appear, 1);
        }
        end(b);
    }

    private static void crack(BufferBuilder b, Matrix4f pose, Random random, double x, double y, double angle,
                              double length, double thickness, float alpha, int branches) {
        final int points = 10;
        double px = x;
        double py = y;
        double step = length / points;
        for (int k = 1; k <= points; k++) {
            double n0 = (double) (k - 1) / points;
            double n1 = (double) k / points;
            angle += (random.nextDouble() - 0.5D) * 0.55D;
            double nx = px + Math.cos(angle) * step;
            double ny = py + Math.sin(angle) * step;
            double t0 = thickness * Math.pow(1.0D - n0, 0.8D);
            double t1 = thickness * Math.pow(1.0D - n1, 0.8D);
            double ax = -Math.sin(angle);
            double ay = Math.cos(angle);
            float a0 = alpha * (float) (1.0D - n0 * 0.9D);
            float a1 = alpha * (float) (1.0D - n1 * 0.9D);
            plane(b, pose, px - ax * t0, py - ay * t0, 1.0F, 0.95F, 0.78F, a0);
            plane(b, pose, px + ax * t0, py + ay * t0, 1.0F, 0.95F, 0.78F, a0);
            plane(b, pose, nx + ax * t1, ny + ay * t1, 1.0F, 0.9F, 0.7F, a1);
            plane(b, pose, nx - ax * t1, ny - ay * t1, 1.0F, 0.9F, 0.7F, a1);
            if (branches > 0 && k == 4 && random.nextFloat() < 0.5F) {
                crack(b, pose, random, nx, ny, angle + (random.nextBoolean() ? 0.7D : -0.7D), length * 0.45D,
                        thickness * 0.6D, alpha * 0.8F, branches - 1);
            }
            px = nx;
            py = ny;
        }
    }

    /** Haces de luz que se derraman desde la abertura hacia abajo. */
    private static void drawShafts(Matrix4f pose, Tear tear, float time, float pulse, float gate) {
        if (tear.last < 24) {
            return;
        }
        Random random = new Random(555L);
        BufferBuilder b = begin(VertexFormat.Mode.TRIANGLES);
        for (int k = 0; k < 6; k++) {
            int i = 8 + random.nextInt(tear.last - 16);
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

    /** Chispas que saltan de los bordes y se alejan mientras se apagan. */
    private static void drawSparks(Matrix4f pose, Tear tear, float time, float gate) {
        if (tear.last < 12) {
            return;
        }
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        double[] edge = new double[2];
        for (int k = 0; k < SPARKS; k++) {
            double life = frac(time * SPARK_SPEED[k] + SPARK_PHASE[k]);
            int i = 2 + (int) (SPARK_POS[k] * (tear.last - 4));
            double sign = k % 2 == 0 ? 1.0D : -1.0D;
            edgePoint(tear, i, sign, 0.0D, edge);
            double dist = life * (0.05D + 0.16D * tear.widthFrac) * (0.6D + SPARK_SPEED[k]);
            double x = edge[0] + (-AXIS_SIN * sign) * dist + AXIS_COS * SPARK_DRIFT[k] * dist * 1.2D;
            double y = edge[1] + (AXIS_COS * sign) * dist + AXIS_SIN * SPARK_DRIFT[k] * dist * 1.2D;
            float alpha = gate * (float) (Math.sin(life * Math.PI)) * 0.9F;
            double size = 0.0035D * (1.0D - life * 0.5D);
            boolean gold = k % 3 != 0;
            float r = 1.0F;
            float g = gold ? 0.85F : 0.7F;
            float bl = gold ? 0.5F : 1.0F;
            plane(b, pose, x - size, y - size, r, g, bl, alpha);
            plane(b, pose, x + size, y - size, r, g, bl, alpha);
            plane(b, pose, x + size, y + size, r, g, bl, alpha);
            plane(b, pose, x - size, y + size, r, g, bl, alpha);
        }
        end(b);
    }

    /** Destello radial con forma de estrella de cuatro puntas (una larga a lo largo del tajo). */
    private static void drawFlare(Matrix4f pose, double x, double y, double radius, float alpha, float pulse, double spike) {
        if (alpha <= 0.01F) {
            return;
        }
        float a = Mth.clamp(alpha * pulse, 0.0F, 1.0F);
        final int segments = 24;
        BufferBuilder glow = begin(VertexFormat.Mode.TRIANGLE_FAN);
        plane(glow, pose, x, y, 1.0F, 0.95F, 0.82F, 0.95F * a);
        for (int i = 0; i <= segments; i++) {
            double ang = i * Math.PI * 2.0D / segments;
            plane(glow, pose, x + Math.cos(ang) * radius, y + Math.sin(ang) * radius, 0.75F, 0.40F, 1.0F, 0.0F);
        }
        end(glow);

        double tx = AXIS_COS;
        double ty = AXIS_SIN;
        double nx = -AXIS_SIN;
        double ny = AXIS_COS;
        double along = spike;
        double across = spike * 0.22D;
        BufferBuilder star = begin(VertexFormat.Mode.TRIANGLE_FAN);
        plane(star, pose, x, y, 1.0F, 0.97F, 0.88F, 0.9F * a);
        plane(star, pose, x + tx * along, y + ty * along, 1.0F, 0.8F, 0.5F, 0.0F);
        plane(star, pose, x + nx * across, y + ny * across, 1.0F, 0.8F, 0.5F, 0.0F);
        plane(star, pose, x - tx * along, y - ty * along, 1.0F, 0.8F, 0.5F, 0.0F);
        plane(star, pose, x - nx * across, y - ny * across, 1.0F, 0.8F, 0.5F, 0.0F);
        plane(star, pose, x + tx * along, y + ty * along, 1.0F, 0.8F, 0.5F, 0.0F);
        end(star);
    }
}
