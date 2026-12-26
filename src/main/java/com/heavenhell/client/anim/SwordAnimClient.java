package com.heavenhell.client.anim;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.anim.SwordAnimDefs.Def;
import com.heavenhell.client.anim.SwordAnimDefs.Trail;
import com.heavenhell.skill.SwordAnim;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Animación de espada en el cliente, sin librerías externas:
 * <ul>
 *   <li>Primera persona: se mueve la mano que sostiene la espada (levantar, tajo, recuperar).</li>
 *   <li>Tercera persona: el cuerpo gira, se inclina y avanza al golpear.</li>
 *   <li>Estela de luz en el aire siguiendo el arco de la espada, y una pequeña sacudida de cámara.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class SwordAnimClient {

    private static final double PIVOT_X = 0.45D;
    private static final double PIVOT_Y = -0.65D;
    private static final double PIVOT_Z = -0.2D;
    private static final float TRAIL_LAG = 2.5F;

    private static final class Active {
        final SwordAnim anim;
        final Def def;
        final float start;
        final Vec3 origin;
        final float yaw;

        Active(SwordAnim anim, Def def, float start, Vec3 origin, float yaw) {
            this.anim = anim;
            this.def = def;
            this.start = start;
            this.origin = origin;
            this.yaw = yaw;
        }
    }

    /** Ventana de carga de aura por animación: {desde, hasta, 1 si es luz}. Las partículas se juntan hacia el cuerpo. */
    private static final Map<SwordAnim, float[]> CHARGE = new java.util.EnumMap<>(SwordAnim.class);

    static {
        CHARGE.put(SwordAnim.ABYSS_SLASH, new float[] {0.0F, 13.5F, 0.0F});
        CHARGE.put(SwordAnim.LIGHT_WAVE, new float[] {0.0F, 10.5F, 1.0F});
    }

    private static final Map<Integer, Active> ACTIVE = new HashMap<>();
    private static final Set<Integer> BODY_PUSHED = new HashSet<>();
    private static boolean handPushed;

    private SwordAnimClient() {
    }

    // ------------------------------------------------------------------ control

    public static void start(int entityId, SwordAnim anim) {
        CastPose.play(entityId, anim);
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || anim == null) {
            return;
        }
        Entity entity = level.getEntity(entityId);
        Def def = SwordAnimDefs.get(anim);
        if (entity == null || def == null) {
            return;
        }
        ACTIVE.put(entityId, new Active(anim, def, level.getGameTime(), entity.position(), entity.getYRot()));
    }

    public static void reset() {
        CastPose.clear();
        ACTIVE.clear();
        BODY_PUSHED.clear();
        handPushed = false;
    }

    private static float time(Active active, float partial) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return -1.0F;
        }
        return (level.getGameTime() - active.start) + partial;
    }

    private static float smooth(float x) {
        return x * x * (3.0F - 2.0F * x);
    }

    /** Interpola fotogramas clave {t, v...} con suavizado entre cada par. */
    private static void sample(double[][] keys, float t, double[] out) {
        if (keys.length == 0) {
            return;
        }
        if (t <= keys[0][0]) {
            for (int i = 0; i < out.length; i++) {
                out[i] = keys[0][i + 1];
            }
            return;
        }
        for (int k = 0; k < keys.length - 1; k++) {
            double t0 = keys[k][0];
            double t1 = keys[k + 1][0];
            if (t <= t1) {
                float f = smooth((float) Mth.clamp((t - t0) / Math.max(1.0E-4D, t1 - t0), 0.0D, 1.0D));
                for (int i = 0; i < out.length; i++) {
                    out[i] = Mth.lerp(f, keys[k][i + 1], keys[k + 1][i + 1]);
                }
                return;
            }
        }
        double[] last = keys[keys.length - 1];
        for (int i = 0; i < out.length; i++) {
            out[i] = last[i + 1];
        }
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            reset();
            return;
        }
        Iterator<Active> it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            Active active = it.next();
            if (time(active, 0.0F) > active.def.duration() + 6.0F) {
                it.remove();
            }
        }
        for (Map.Entry<Integer, Active> entry : ACTIVE.entrySet()) {
            Active a = entry.getValue();
            float[] window = CHARGE.get(a.anim);
            float t = time(a, 0.0F);
            if (window == null || t < window[0] || t > window[1]) {
                continue;
            }
            Entity who = minecraft.level.getEntity(entry.getKey());
            if (who == null) {
                continue;
            }
            float k = t / window[1];
            for (int i = 0; i < 3; i++) {
                double ang = minecraft.level.random.nextDouble() * Math.PI * 2.0D;
                double r = 2.6D - 1.3D * k + minecraft.level.random.nextDouble() * 0.4D;
                double cx = Math.cos(ang);
                double sz = Math.sin(ang);
                double py = who.getY() + 0.2D + minecraft.level.random.nextDouble() * 1.8D;
                double pull = 0.12D + 0.1D * k;
                minecraft.level.addParticle(window[2] > 0.5F ? net.minecraft.core.particles.ParticleTypes.END_ROD
                                : net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME,
                        who.getX() + cx * r, py, who.getZ() + sz * r, -cx * pull, 0.012D, -sz * pull);
            }
        }
    }

    /** Primera persona: la mano principal hace el movimiento de la habilidad. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        if (event.getHand() == InteractionHand.OFF_HAND) {
            if (handPushed) {
                pose.popPose();
                handPushed = false;
            }
            return;
        }
        Active active = ACTIVE.get(minecraft.player.getId());
        if (active == null) {
            return;
        }
        float t = time(active, event.getPartialTick());
        if (t < 0.0F || t > active.def.duration()) {
            return;
        }
        double[] p = new double[6];
        sample(active.def.hand(), t, p);

        pose.pushPose();
        handPushed = true;
        pose.translate(p[0], p[1], p[2]);
        pose.translate(PIVOT_X, PIVOT_Y, PIVOT_Z);
        pose.mulPose(Axis.ZP.rotationDegrees((float) p[5]));
        pose.mulPose(Axis.XP.rotationDegrees((float) p[3]));
        pose.mulPose(Axis.YP.rotationDegrees((float) p[4]));
        pose.translate(-PIVOT_X, -PIVOT_Y, -PIVOT_Z);
    }

    /** Tercera persona: giro, inclinación y avance del cuerpo. */
    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        int id = event.getEntity().getId();
        Active active = ACTIVE.get(id);
        if (active == null) {
            return;
        }
        float t = time(active, event.getPartialTick());
        if (t < 0.0F || t > active.def.duration()) {
            return;
        }
        double[] b = new double[3];
        sample(active.def.body(), t, b);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        BODY_PUSHED.add(id);

        double yaw = Math.toRadians(active.yaw);
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        pose.translate(fx * b[2], 0.0D, fz * b[2]);

        pose.translate(0.0D, 0.9D, 0.0D);
        pose.mulPose(Axis.YP.rotationDegrees((float) -b[0]));
        // Inclinación hacia adelante alrededor del eje lateral del cuerpo.
        org.joml.Vector3f right = new org.joml.Vector3f((float) -Math.cos(yaw), 0.0F, (float) -Math.sin(yaw));
        pose.mulPose(Axis.of(right).rotationDegrees((float) -b[1]));
        pose.translate(0.0D, -0.9D, 0.0D);
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (BODY_PUSHED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    /** Sacudida de cámara breve en cada golpe del propio jugador. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        float amp = shakeAmount((float) event.getPartialTick());
        if (amp <= 0.0F) {
            return;
        }
        double t = Minecraft.getInstance().player.tickCount + event.getPartialTick();
        event.setRoll(event.getRoll() + (float) (Math.sin(t * 2.4D) * amp * 1.4D));
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 3.1D + 1.0D) * amp * 0.9D));
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 2.0D + 2.0D) * amp * 0.6D));
    }

    /** Un empujón de campo de visión al golpear, como si el tajo "abriera" la pantalla. */
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        float amp = shakeAmount((float) event.getPartialTick());
        if (amp > 0.0F) {
            event.setFOV(event.getFOV() * (1.0D + 0.018D * amp));
        }
    }

    private static float shakeAmount(float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0.0F;
        }
        Active active = ACTIVE.get(minecraft.player.getId());
        if (active == null || active.def.shake() <= 0.0F) {
            return 0.0F;
        }
        float t = time(active, partial);
        float best = 0.0F;
        for (float strike : active.def.strikes()) {
            float dt = t - strike;
            if (dt >= 0.0F && dt < 7.0F) {
                float f = 1.0F - dt / 7.0F;
                best = Math.max(best, f * f * active.def.shake());
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ estela

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        float partial = event.getPartialTick();

        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        for (Active active : ACTIVE.values()) {
            float t = time(active, partial);
            for (Trail trail : active.def.trails()) {
                drawTrail(pose, cam, active, trail, t);
            }
        }

        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static float jagNoise(float x) {
        return 0.5F * Mth.sin(x * 1.7F) + 0.3F * Mth.sin(x * 3.9F + 1.3F) + 0.2F * Mth.sin(x * 8.3F + 0.7F);
    }

    /** La estela se dibuja como un manojo de cintas: una principal gruesa y dentada y dos finas que se enroscan a sus lados. */
    private static void drawTrail(Matrix4f pose, Vec3 cam, Active active, Trail trail, float t) {
        drawTrailLayer(pose, cam, active, trail, t, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        drawTrailLayer(pose, cam, active, trail, t, 11.0F, 0.28F, 0.40F, 0.75F, 2.3F);
        drawTrailLayer(pose, cam, active, trail, t, -9.0F, -0.22F, 0.34F, 0.65F, 3.7F);
    }

    private static void drawTrailLayer(Matrix4f pose, Vec3 cam, Active active, Trail trail, float t,
                                       float tiltOff, float radOff, float widthMul, float alphaMulLayer, float noiseSeed) {
        float span = Math.max(0.5F, trail.end() - trail.start());
        float head = smooth(Mth.clamp((t - trail.start()) / span, 0.0F, 1.0F));
        float tail = smooth(Mth.clamp((t - TRAIL_LAG - trail.start()) / span, 0.0F, 1.0F));
        if (head - tail < 0.01F || t < trail.start()) {
            return;
        }

        double yaw = Math.toRadians(active.yaw);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));
        Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
        double tilt = Math.toRadians(trail.tilt() + tiltOff);
        Vec3 planeRight = right.scale(Math.cos(tilt)).add(up.scale(Math.sin(tilt)));
        Vec3 center = active.origin.add(0.0D, trail.height(), 0.0D);

        final int samples = 26;
        double[][] radial = new double[samples + 1][3];
        float[] alpha = new float[samples + 1];
        float[] widthF = new float[samples + 1];
        float[] jag = new float[samples + 1];
        for (int i = 0; i <= samples; i++) {
            float u = i / (float) samples;
            float progress = Mth.lerp(u, tail, head);
            double phi = Math.toRadians(Mth.lerp(progress, trail.a0(), trail.a1()));
            Vec3 dir = planeRight.scale(Math.cos(phi)).add(forward.scale(Math.sin(phi)));
            radial[i][0] = dir.x;
            radial[i][1] = dir.y;
            radial[i][2] = dir.z;
            alpha[i] = (float) Math.pow(u, 1.4D) * alphaMulLayer;
            // Ancho y radio irregulares, con dientes: la estela no es un arco limpio.
            float n1 = jagNoise(i * 0.55F + t * 0.7F + noiseSeed);
            float tooth = (float) Math.pow(Math.max(0.0F, Mth.sin(i * 2.3F + t * 1.1F + noiseSeed)), 6.0D);
            widthF[i] = (0.2F + 0.8F * u) * (0.75F + 0.5F * (0.5F + 0.5F * n1)) * widthMul;
            jag[i] = 0.16F * n1 + 0.34F * tooth * u + radOff;
        }

        float[][] colors = trail.tint() == 2
                ? new float[][] {{0.34F, 0.52F, 0.62F}, {0.72F, 0.86F, 0.90F}, {1.0F, 1.0F, 1.0F}}
                : trail.tint() == 1
                ? new float[][] {{1.0F, 0.78F, 0.30F}, {1.0F, 0.92F, 0.60F}, {1.0F, 1.0F, 0.95F}}
                : new float[][] {{0.40F, 0.08F, 0.85F}, {0.72F, 0.30F, 1.00F}, {1.0F, 0.88F, 1.0F}};
        float[] widthScale = {2.4F, 1.1F, 0.38F};
        float[] alphaScale = {0.30F, 0.75F, 1.0F};

        for (int layer = 0; layer < 3; layer++) {
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i < samples; i++) {
                float wA = trail.width() * widthF[i] * widthScale[layer] * 0.5F;
                float wB = trail.width() * widthF[i + 1] * widthScale[layer] * 0.5F;
                float rA = trail.radius() + jag[i];
                float rB = trail.radius() + jag[i + 1];
                float aA = alpha[i] * alphaScale[layer];
                float aB = alpha[i + 1] * alphaScale[layer];
                vert(b, pose, cam, center, radial[i], rA + wA, colors[layer], aA);
                vert(b, pose, cam, center, radial[i], rA - wA, colors[layer], aA);
                vert(b, pose, cam, center, radial[i + 1], rB - wB, colors[layer], aB);
                vert(b, pose, cam, center, radial[i + 1], rB + wB, colors[layer], aB);
            }
            BufferUploader.drawWithShader(b.end());
        }
    }

    private static void vert(BufferBuilder b, Matrix4f pose, Vec3 cam, Vec3 center, double[] dir, double radius,
                             float[] color, float alpha) {
        float x = (float) (center.x + dir[0] * radius - cam.x);
        float y = (float) (center.y + dir[1] * radius - cam.y);
        float z = (float) (center.z + dir[2] * radius - cam.z);
        b.vertex(pose, x, y, z).color(color[0], color[1], color[2], Mth.clamp(alpha, 0.0F, 1.0F)).endVertex();
    }
}
