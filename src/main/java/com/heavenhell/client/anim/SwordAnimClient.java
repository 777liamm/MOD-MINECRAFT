package com.heavenhell.client.anim;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.anim.SwordAnimDefs.Def;
import com.heavenhell.client.anim.SwordAnimDefs.Trail;
import com.heavenhell.skill.SwordAnim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.multiplayer.ClientLevel;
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
        /** Color de estela pedido por el servidor; -1 deja el del movimiento. */
        final int tint;

        Active(SwordAnim anim, Def def, float start, Vec3 origin, float yaw, int tint) {
            this.tint = tint;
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

    public static void start(int entityId, SwordAnim anim, int tint) {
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
        ACTIVE.put(entityId, new Active(anim, def, level.getGameTime(), entity.position(), entity.getYRot(), tint));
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
            if (((int) t) % 6 != 0) {
                continue;
            }
            int school = a.anim.name().startsWith("KNIGHT") || a.anim.name().startsWith("MANA") ? com.heavenhell.skill.MagicFx.STEEL
                    : window[2] > 0.5F ? com.heavenhell.skill.MagicFx.HOLY : com.heavenhell.skill.MagicFx.UMBRA;
            com.heavenhell.client.particle.MagicFxClient.handle(school, com.heavenhell.skill.MagicFx.GATHER,
                    who.getX(), who.getY() + 1.1D, who.getZ(), 0.0F, 0.0F, 0.0F, 0.2F + 0.5F * t / window[1]);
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

        if (CastPose.has(active.anim)) {        // el giro ya lo hace la pose; aquí solo el avance
            return;
        }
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
        float partial = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Active active : ACTIVE.values()) {
            float t = time(active, partial);
            for (Trail trail : active.def.trails()) {
                pose.pushPose();
                Vec3 center = active.origin.add(0.0D, trail.height(), 0.0D);
                pose.translate(center.x - cam.x, center.y - cam.y, center.z - cam.z);
                drawTrail(pose, buffers, event.getCamera(), active, trail, t);
                pose.popPose();
            }
        }
        buffers.endBatch();
    }

    /** Estela del arma: el arco que barre la hoja, con su textura, y una imagen más chica que la sigue por dentro. */
    private static void drawTrail(PoseStack pose, MultiBufferSource buffers, net.minecraft.client.Camera camera,
                                  Active active, Trail trail, float t) {
        float span = Math.max(0.5F, trail.end() - trail.start());
        float head = smooth(Mth.clamp((t - trail.start()) / span, 0.0F, 1.0F));
        float tail = smooth(Mth.clamp((t - TRAIL_LAG - trail.start()) / span, 0.0F, 1.0F));
        if (head - tail < 0.01F || t < trail.start()) {
            return;
        }
        double yaw = Math.toRadians(active.yaw);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));
        double tilt = Math.toRadians(trail.tilt());
        Vec3 planeRight = right.scale(Math.cos(tilt)).add(0.0D, Math.sin(tilt), 0.0D);

        final int samples = 20;
        float[][] dirs = new float[samples + 1][];
        for (int i = 0; i <= samples; i++) {
            float progress = Mth.lerp(i / (float) samples, tail, head);
            double phi = Math.toRadians(Mth.lerp(progress, trail.a0(), trail.a1()));
            Vec3 dir = planeRight.scale(Math.cos(phi)).add(forward.scale(Math.sin(phi)));
            dirs[i] = new float[]{(float) dir.x, (float) dir.y, (float) dir.z};
        }
        com.heavenhell.client.render.magic.SchoolVfx.swordTrail(pose, buffers, camera, active.tint >= 0 ? active.tint : trail.tint(), dirs,
                trail.radius(), trail.width(), (int) t);
    }
}
