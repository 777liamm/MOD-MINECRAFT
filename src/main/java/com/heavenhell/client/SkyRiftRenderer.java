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
 * Dibuja el cielo del despertar: tinte del cielo y un tajo hecho de "píxeles" cuadrados, como una textura de
 * Minecraft vista en grande: interior de obsidiana con estrellas tipo End, borde incandescente, escombros,
 * fisuras y haces de luz tipo baliza.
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
    /** Tamaño de cada "píxel" del tajo en el cielo (unidades del plano). Da el aspecto de textura de Minecraft. */
    private static final double CELL = 0.018D;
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

    /** Número pseudoaleatorio estable en [0, 1] para una celda: da el "ruido de textura". */
    private static float hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65535.0F;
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
            double shimmerTop = 0.004D * Math.sin(u * 70.0D + time * 5.0D);
            double shimmerBot = 0.004D * Math.sin(u * 63.0D - time * 4.0D + 1.0D);
            // Mínimo de ~1 celda de ancho para que la línea del tajo se vea como una escalera de píxeles continua.
            double hair = 0.55D * CELL * (0.3D + 0.7D * profile) * headTaper;

            tear.wTop[i] = Math.max(0.0D, hair + open * topN + shimmerTop * headTaper);
            tear.wBottom[i] = Math.max(0.0D, hair + open * botN + shimmerBot * headTaper);
            tearXY(tear.s[i], tear.center[i] + tear.wTop[i], tear.top[i]);
            tearXY(tear.s[i], tear.center[i] - tear.wBottom[i], tear.bottom[i]);
            tearXY(tear.s[i], tear.center[i], tear.mid[i]);
        }
        return tear;
    }

    // ------------------------------------------------------------------ cuadrícula de píxeles

    /** Máscara del tajo sobre una cuadrícula alineada con el plano del cielo (los diagonales quedan escalonados). */
    private static final class Grid {
        final int minX;
        final int minY;
        final int nx;
        final int ny;
        final boolean[] inside;
        final boolean[] edge;
        final byte[] ring;

        Grid(int minX, int minY, int nx, int ny) {
            this.minX = minX;
            this.minY = minY;
            this.nx = nx;
            this.ny = ny;
            this.inside = new boolean[nx * ny];
            this.edge = new boolean[nx * ny];
            this.ring = new byte[nx * ny];
        }

        boolean has(int ix, int iy) {
            return ix >= minX && ix < minX + nx && iy >= minY && iy < minY + ny;
        }

        int idx(int ix, int iy) {
            return (iy - minY) * nx + (ix - minX);
        }

        boolean in(int ix, int iy) {
            return has(ix, iy) && inside[idx(ix, iy)];
        }

        boolean ringIs(int ix, int iy, int value) {
            return has(ix, iy) && ring[idx(ix, iy)] == value;
        }
    }

    private static boolean insideAt(Tear tear, double x, double y) {
        double s = AXIS_COS * x + AXIS_SIN * y;
        double t = -AXIS_SIN * x + AXIS_COS * y;
        int i = (int) Math.round((s / tear.length + 1.0D) / 2.0D * SAMPLES);
        if (i < 0 || i > tear.last) {
            return false;
        }
        double c = tear.center[i];
        return t <= c + tear.wTop[i] && t >= c - tear.wBottom[i];
    }

    private static float edgeness(Tear tear, int ix, int iy) {
        double x = (ix + 0.5D) * CELL;
        double y = (iy + 0.5D) * CELL;
        double s = AXIS_COS * x + AXIS_SIN * y;
        double t = -AXIS_SIN * x + AXIS_COS * y;
        int i = Mth.clamp((int) Math.round((s / tear.length + 1.0D) / 2.0D * SAMPLES), 0, tear.last);
        double rel = t - tear.center[i];
        double w = rel >= 0.0D ? tear.wTop[i] : tear.wBottom[i];
        return w > 1.0E-6D ? Mth.clamp((float) (Math.abs(rel) / w), 0.0F, 1.0F) : 1.0F;
    }

    private static Grid buildGrid(Tear tear) {
        double minx = Double.MAX_VALUE;
        double maxx = -Double.MAX_VALUE;
        double miny = Double.MAX_VALUE;
        double maxy = -Double.MAX_VALUE;
        for (int i = 0; i <= tear.last; i++) {
            for (double[] p : new double[][]{tear.top[i], tear.bottom[i]}) {
                minx = Math.min(minx, p[0]);
                maxx = Math.max(maxx, p[0]);
                miny = Math.min(miny, p[1]);
                maxy = Math.max(maxy, p[1]);
            }
        }
        final int margin = 4;
        int minX = (int) Math.floor(minx / CELL) - margin;
        int maxX = (int) Math.ceil(maxx / CELL) + margin;
        int minY = (int) Math.floor(miny / CELL) - margin;
        int maxY = (int) Math.ceil(maxy / CELL) + margin;
        Grid grid = new Grid(minX, minY, maxX - minX + 1, maxY - minY + 1);

        for (int iy = minY; iy <= maxY; iy++) {
            for (int ix = minX; ix <= maxX; ix++) {
                grid.inside[grid.idx(ix, iy)] = insideAt(tear, (ix + 0.5D) * CELL, (iy + 0.5D) * CELL);
            }
        }
        for (int iy = minY; iy <= maxY; iy++) {
            for (int ix = minX; ix <= maxX; ix++) {
                int k = grid.idx(ix, iy);
                if (grid.inside[k]) {
                    grid.edge[k] = !grid.in(ix + 1, iy) || !grid.in(ix - 1, iy) || !grid.in(ix, iy + 1) || !grid.in(ix, iy - 1);
                } else if (anyNeighbor(grid, ix, iy, true, 0)) {
                    grid.ring[k] = 1;
                }
            }
        }
        for (int iy = minY; iy <= maxY; iy++) {
            for (int ix = minX; ix <= maxX; ix++) {
                int k = grid.idx(ix, iy);
                if (!grid.inside[k] && grid.ring[k] == 0 && anyNeighbor(grid, ix, iy, false, 1)) {
                    grid.ring[k] = 2;
                }
            }
        }
        return grid;
    }

    /** Si algún vecino (8 direcciones) está dentro del tajo (insideMode) o tiene ese valor de anillo. */
    private static boolean anyNeighbor(Grid grid, int ix, int iy, boolean insideMode, int ringValue) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                if (insideMode ? grid.in(ix + dx, iy + dy) : grid.ringIs(ix + dx, iy + dy, ringValue)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void cell(BufferBuilder b, Matrix4f pose, int ix, int iy, float r, float g, float bl, float a) {
        if (a <= 0.01F) {
            return;
        }
        double x0 = ix * CELL;
        double y0 = iy * CELL;
        double x1 = x0 + CELL;
        double y1 = y0 + CELL;
        plane(b, pose, x0, y0, r, g, bl, a);
        plane(b, pose, x1, y0, r, g, bl, a);
        plane(b, pose, x1, y1, r, g, bl, a);
        plane(b, pose, x0, y1, r, g, bl, a);
    }

    /** Cuadradito más pequeño que una celda (chispas), como las partículas de Minecraft. */
    private static void pixel(BufferBuilder b, Matrix4f pose, double x, double y, double size, float r, float g, float bl, float a) {
        if (a <= 0.01F) {
            return;
        }
        double h = size / 2.0D;
        plane(b, pose, x - h, y - h, r, g, bl, a);
        plane(b, pose, x + h, y - h, r, g, bl, a);
        plane(b, pose, x + h, y + h, r, g, bl, a);
        plane(b, pose, x - h, y + h, r, g, bl, a);
    }

    // ------------------------------------------------------------------ dibujo del tajo

    private static void drawTear(Matrix4f pose, float p, float time, float pulse) {
        Tear tear = buildTear(p, time);
        float appear = Mth.clamp(p * 20.0F, 0.0F, 1.0F);
        float gate = Mth.clamp((float) tear.widthFrac * 12.0F, 0.0F, 1.0F);
        float headFade = 1.0F - Mth.clamp((p - 0.28F) / 0.12F, 0.0F, 1.0F);

        if (tear.last < 2) {
            // Solo el destello inicial en el punto donde empieza el corte.
            double[] start = new double[2];
            tearXY(-tear.length, tear.length * (0.11D * Math.sin(-2.8D + 0.5D) + 0.06D * fbm(-1.0D, 1.3D)), start);
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            BufferBuilder b = begin(VertexFormat.Mode.QUADS);
            pixelFlare(b, pose, start[0], start[1], 3, appear, pulse);
            end(b);
            return;
        }

        Grid grid = buildGrid(tear);

        // Pasada 1: obsidiana, escombros y resplandor violeta (mezcla normal).
        BufferBuilder b = begin(VertexFormat.Mode.QUADS);
        for (int iy = grid.minY; iy < grid.minY + grid.ny; iy++) {
            for (int ix = grid.minX; ix < grid.minX + grid.nx; ix++) {
                int k = grid.idx(ix, iy);
                if (grid.inside[k]) {
                    if (grid.edge[k]) {
                        cell(b, pose, ix, iy, 0.10F, 0.03F, 0.18F, 0.95F * appear);
                    } else {
                        interiorCell(b, pose, tear, ix, iy, time, appear);
                    }
                } else if (grid.ring[k] == 1) {
                    float h = hash(ix, iy, 31);
                    if (h < 0.30F) {
                        cell(b, pose, ix, iy, 0.05F, 0.02F, 0.09F, 0.92F * appear);
                    } else if (h < 0.75F) {
                        cell(b, pose, ix, iy, 0.35F, 0.12F, 0.65F, 0.55F * appear);
                    }
                } else if (grid.ring[k] == 2) {
                    float h = hash(ix, iy, 37);
                    if (h < 0.35F) {
                        cell(b, pose, ix, iy, 0.25F, 0.08F, 0.45F, 0.30F * appear);
                    } else if (h < 0.50F) {
                        cell(b, pose, ix, iy, 0.05F, 0.02F, 0.09F, 0.65F * appear);
                    }
                }
            }
        }
        end(b);

        // Pasada 2: brillos (mezcla aditiva): borde incandescente, estrellas, fisuras, haces, chispas y destellos.
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        BufferBuilder a = begin(VertexFormat.Mode.QUADS);
        int shift1 = (int) Math.floor(time * 1.5F);
        int shift2 = (int) Math.floor(time * 0.6F);
        for (int iy = grid.minY; iy < grid.minY + grid.ny; iy++) {
            for (int ix = grid.minX; ix < grid.minX + grid.nx; ix++) {
                int k = grid.idx(ix, iy);
                if (grid.inside[k]) {
                    if (grid.edge[k]) {
                        float h = hash(ix, iy, 3);
                        float flick = 0.75F + 0.25F * Mth.sin(time * 7.0F + h * 6.28F);
                        float r = 1.0F;
                        float g = h < 0.35F ? 0.96F : (h < 0.75F ? 0.76F : 0.55F);
                        float bl = h < 0.35F ? 0.82F : (h < 0.75F ? 0.32F : 0.20F);
                        cell(a, pose, ix, iy, r, g, bl, flick * appear);
                    } else if (gate > 0.0F) {
                        // Estrellas que corren por el hueco, como el paisaje del End.
                        if (hash(ix - shift1, iy, 11) < 0.05F) {
                            boolean teal = hash(ix, iy, 12) < 0.6F;
                            float tw = 0.6F + 0.4F * Mth.sin(time * 3.0F + hash(ix, iy, 14) * 6.28F);
                            cell(a, pose, ix, iy, teal ? 0.45F : 1.0F, teal ? 0.95F : 1.0F, teal ? 0.90F : 1.0F, 0.80F * tw * gate * appear);
                        } else if (hash(ix + shift2, iy, 23) < 0.04F) {
                            cell(a, pose, ix, iy, 0.8F, 0.6F, 1.0F, 0.45F * gate * appear);
                        }
                    }
                } else if (grid.ring[k] == 1) {
                    float h = hash(ix, iy, 31);
                    if (h >= 0.75F && h < 0.85F) {
                        float flick = 0.6F + 0.4F * Mth.sin(time * 5.0F + h * 40.0F);
                        cell(a, pose, ix, iy, 0.75F, 0.45F, 1.0F, 0.55F * flick * appear);
                    }
                }
            }
        }

        drawCracks(a, pose, tear, grid, p, pulse, appear);
        if (gate > 0.0F) {
            drawBeams(a, pose, tear, time, pulse, appear * gate);
            drawSparks(a, pose, tear, time, appear * gate);
        }

        // Destellos: en la punta del filo mientras corta y en los extremos del tajo.
        if (headFade > 0.0F) {
            pixelFlare(a, pose, tear.mid[tear.last][0], tear.mid[tear.last][1], 4, appear * headFade, pulse);
        }
        float tipAlpha = appear * (0.35F + 0.65F * gate);
        pixelFlare(a, pose, tear.mid[0][0], tear.mid[0][1], 2, tipAlpha, pulse);
        if (tear.cut >= 1.0F) {
            pixelFlare(a, pose, tear.mid[tear.last][0], tear.mid[tear.last][1], 2, tipAlpha, pulse);
        }
        end(a);
    }

    /** Interior: obsidiana oscura con píxeles de morado, más viva hacia los bordes (como obsidiana llorosa). */
    private static void interiorCell(BufferBuilder b, Matrix4f pose, Tear tear, int ix, int iy, float time, float appear) {
        float h = hash(ix, iy, 5);
        float r;
        float g;
        float bl;
        if (h < 0.55F) {
            r = 0.035F;
            g = 0.015F;
            bl = 0.07F;
        } else if (h < 0.80F) {
            r = 0.06F;
            g = 0.025F;
            bl = 0.11F;
        } else if (h < 0.93F) {
            r = 0.10F;
            g = 0.04F;
            bl = 0.18F;
        } else {
            r = 0.16F;
            g = 0.06F;
            bl = 0.30F;
        }
        float e = edgeness(tear, ix, iy);
        if (e > 0.7F && hash(ix, iy, 9) < 0.5F) {
            r = 0.30F;
            g = 0.10F;
            bl = 0.55F;
        }
        // Algunos píxeles se encienden un instante, como la textura animada de un portal.
        if (hash(ix, iy, 13 + (int) Math.floor(time * 2.0F)) < 0.035F) {
            r = 0.35F;
            g = 0.12F;
            bl = 0.65F;
        }
        cell(b, pose, ix, iy, r, g, bl, 0.97F * appear);
    }

    /** Fisuras de píxeles que salen de los bordes, se ramifican y se apagan. */
    private static void drawCracks(BufferBuilder b, Matrix4f pose, Tear tear, Grid grid, float p, float pulse, float appear) {
        float growth = Mth.clamp((p - 0.18F) / 0.60F, 0.0F, 1.0F);
        if (growth <= 0.0F || tear.last < 16) {
            return;
        }
        Random random = new Random(1337L);
        for (int c = 0; c < 12; c++) {
            boolean topSide = random.nextBoolean();
            int i = 4 + random.nextInt(Math.max(1, tear.last - 8));
            double[] start = topSide ? tear.top[i] : tear.bottom[i];
            double angle = Math.atan2(start[1] - tear.mid[i][1], start[0] - tear.mid[i][0]) + (random.nextDouble() - 0.5D) * 1.4D;
            int length = (int) ((6.0D + 16.0D * random.nextDouble()) * growth);
            pixelCrack(b, pose, random, grid, start[0] / CELL, start[1] / CELL, angle, length, 0.85F * pulse * appear, 1);
        }
    }

    private static void pixelCrack(BufferBuilder b, Matrix4f pose, Random random, Grid grid, double cx, double cy,
                                   double angle, int length, float alpha, int branches) {
        double x = cx;
        double y = cy;
        for (int k = 0; k < length; k++) {
            angle += (random.nextDouble() - 0.5D) * 0.7D;
            x += Math.cos(angle);
            y += Math.sin(angle);
            int ix = (int) Math.floor(x);
            int iy = (int) Math.floor(y);
            if (!grid.in(ix, iy)) {
                float fade = alpha * (1.0F - (float) k / length);
                boolean gold = k % 5 == 0;
                cell(b, pose, ix, iy, gold ? 1.0F : 0.78F, gold ? 0.80F : 0.50F, gold ? 0.45F : 1.0F, fade);
            }
            if (branches > 0 && k == length * 2 / 5 && random.nextFloat() < 0.55F) {
                pixelCrack(b, pose, random, grid, x, y, angle + (random.nextBoolean() ? 0.8D : -0.8D), length * 2 / 5,
                        alpha * 0.8F, branches - 1);
            }
        }
    }

    /** Haces de luz verticales hechos de celdas, como una baliza, que caen desde la abertura. */
    private static void drawBeams(BufferBuilder b, Matrix4f pose, Tear tear, float time, float pulse, float gate) {
        if (tear.last < 24) {
            return;
        }
        Random random = new Random(555L);
        for (int k = 0; k < 5; k++) {
            int i = 8 + random.nextInt(tear.last - 16);
            int ix = (int) Math.floor(tear.mid[i][0] / CELL);
            int iy = (int) Math.floor(tear.mid[i][1] / CELL);
            int length = (int) ((8.0D + 22.0D * random.nextDouble()) * (0.4D + 0.6D * tear.widthFrac));
            boolean gold = k % 2 == 0;
            float r = gold ? 1.0F : 0.70F;
            float g = gold ? 0.85F : 0.40F;
            float bl = gold ? 0.50F : 1.0F;
            float flick = 0.65F + 0.35F * Mth.sin(time * 3.0F + k * 2.1F);
            for (int j = 0; j < length; j++) {
                float fall = (float) Math.pow(1.0D - (double) j / length, 1.2D);
                float a = 0.45F * fall * flick * pulse * gate;
                cell(b, pose, ix, iy + j, r, g, bl, a);
                cell(b, pose, ix + 1, iy + j, r, g, bl, a * 0.5F);
            }
        }
    }

    /** Chispas cuadradas que saltan de los bordes y se alejan mientras se apagan. */
    private static void drawSparks(BufferBuilder b, Matrix4f pose, Tear tear, float time, float gate) {
        if (tear.last < 12) {
            return;
        }
        double[] edge = new double[2];
        double half = CELL / 2.0D;
        for (int k = 0; k < SPARKS; k++) {
            double life = frac(time * SPARK_SPEED[k] + SPARK_PHASE[k]);
            int i = 2 + (int) (SPARK_POS[k] * (tear.last - 4));
            double sign = k % 2 == 0 ? 1.0D : -1.0D;
            double w = sign > 0.0D ? tear.wTop[i] : tear.wBottom[i];
            tearXY(tear.s[i], tear.center[i] + sign * w, edge);
            double dist = life * (0.05D + 0.16D * tear.widthFrac) * (0.6D + SPARK_SPEED[k]);
            double x = edge[0] + (-AXIS_SIN * sign) * dist + AXIS_COS * SPARK_DRIFT[k] * dist * 1.2D;
            double y = edge[1] + (AXIS_COS * sign) * dist + AXIS_SIN * SPARK_DRIFT[k] * dist * 1.2D;
            // Se ajusta a media celda para que se muevan a saltos, como píxeles.
            x = Math.round(x / half) * half;
            y = Math.round(y / half) * half;
            float alpha = gate * (float) Math.sin(life * Math.PI) * 0.9F;
            boolean gold = k % 3 != 0;
            pixel(b, pose, x, y, half * 1.2D, 1.0F, gold ? 0.85F : 0.7F, gold ? 0.5F : 1.0F, alpha);
        }
    }

    /** Destello de píxeles en forma de cruz con brazos que se desvanecen. */
    private static void pixelFlare(BufferBuilder b, Matrix4f pose, double x, double y, int arm, float alpha, float pulse) {
        float a = Mth.clamp(alpha * pulse, 0.0F, 1.0F);
        if (a <= 0.01F) {
            return;
        }
        int ix = (int) Math.floor(x / CELL);
        int iy = (int) Math.floor(y / CELL);
        cell(b, pose, ix, iy, 1.0F, 0.97F, 0.88F, a);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            for (int k = 1; k <= arm; k++) {
                float fall = 1.0F - (float) (k - 1) / (arm + 1);
                cell(b, pose, ix + d[0] * k, iy + d[1] * k, k == 1 ? 1.0F : 0.85F, k == 1 ? 0.82F : 0.6F, k == 1 ? 0.45F : 1.0F, a * 0.85F * fall);
            }
        }
        float diag = a * 0.45F;
        cell(b, pose, ix + 1, iy + 1, 1.0F, 0.8F, 0.5F, diag);
        cell(b, pose, ix - 1, iy + 1, 1.0F, 0.8F, 0.5F, diag);
        cell(b, pose, ix + 1, iy - 1, 1.0F, 0.8F, 0.5F, diag);
        cell(b, pose, ix - 1, iy - 1, 1.0F, 0.8F, 0.5F, diag);
    }
}
