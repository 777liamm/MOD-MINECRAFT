package com.heavenhell.client.particle;

import com.heavenhell.entity.BloodLanceEntity;
import com.heavenhell.HeavenHellMod;
import com.heavenhell.registry.ModParticles;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Efectos de sangre del Vampiro, todos hechos de partículas propias (gotas, nubes, esquirlas, manchas y coronas) más
 * una sacudida de cámara. El servidor sólo manda "qué pasó, dónde y con cuánta fuerza" (S2CBloodFxPacket); aquí se
 * decide cómo se ve. Así cada ráfaga es dirigida (sale hacia donde apuntaba la lanza) y no una esfera de puntos.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class BloodFxClient {

    /** La lanza atravesó a un ser vivo: la sangre sale despedida en la dirección del golpe. */
    public static final int HIT = 0;
    /** La lanza chocó contra un bloque: estalla en esquirlas, sangre y una corona en el suelo. */
    public static final int IMPACT = 1;
    /** Estallido de carga completa: corona doble, columna de sangre y esquirlas. */
    public static final int BLAST = 2;
    /** Mordisco: la sangre de la presa viaja en espiral hasta el vampiro (la dirección es el desplazamiento). */
    public static final int BITE = 3;
    /** Paso de sangre: estallido de salida, estela de sangre y estallido de llegada (la dirección es el desplazamiento). */
    public static final int STEP = 4;
    /** La lanza sale de la mano. */
    public static final int RELEASE = 5;
    /** La lanza se agotó en el aire: se deshace en sangre sin corona. */
    public static final int FIZZLE = 6;
    /** Pagar con vida: unas gotas se desprenden del cuerpo del lanzador. */
    public static final int COST = 7;

    private static float shake;

    private BloodFxClient() {
    }

    // ------------------------------------------------------------------ eventos del servidor

    public static void handle(int kind, double x, double y, double z, float dx, float dy, float dz, float power) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        RandomSource r = level.random;
        float p = Mth.clamp(power, 0.0F, 1.0F);
        Vec3 d = new Vec3(dx, dy, dz);
        switch (kind) {
            case HIT -> hit(level, r, x, y, z, norm(d), p);
            case IMPACT -> impact(level, r, x, y, z, p, true);
            case FIZZLE -> impact(level, r, x, y, z, p * 0.7F, false);
            case BLAST -> blast(level, r, x, y, z);
            case BITE -> bite(level, r, x, y, z, d);
            case STEP -> step(level, r, x, y, z, d);
            case RELEASE -> release(level, r, x, y, z, norm(d), p);
            case COST -> cost(level, r, x, y, z);
            default -> {
            }
        }
    }

    private static void hit(ClientLevel level, RandomSource r, double x, double y, double z, Vec3 d, float p) {
        spray(level, r, x, y, z, d, 8 + (int) (14 * p), 0.24D + 0.22D * p, 0.07D);
        spray(level, r, x, y, z, d.scale(-1.0D), 4 + (int) (6 * p), 0.12D, 0.06D);
        for (int i = 0; i < 3 + (int) (3 * p); i++) {
            mist(level, x + gauss(r, 0.18D), y + gauss(r, 0.18D), z + gauss(r, 0.18D),
                    d.x * 0.04D + gauss(r, 0.025D), 0.01D + gauss(r, 0.02D), d.z * 0.04D + gauss(r, 0.025D));
        }
        for (int i = 0; i < 2 + (int) (6 * p); i++) {
            shard(level, x, y, z, d.x * 0.22D + gauss(r, 0.14D), d.y * 0.22D + 0.08D + gauss(r, 0.12D), d.z * 0.22D + gauss(r, 0.14D));
        }
        addShake(x, y, z, 0.25F + 0.40F * p);
    }

    private static void impact(ClientLevel level, RandomSource r, double x, double y, double z, float p, boolean block) {
        burstDrops(level, r, x, y, z, 14 + (int) (18 * p), 0.08D + 0.20D + 0.10D * p, 0.12D, 0.32D);
        for (int i = 0; i < 4 + (int) (8 * p); i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = 0.03D + r.nextDouble() * 0.06D;
            mist(level, x, y + 0.1D, z, Math.cos(a) * s, 0.02D + r.nextDouble() * 0.03D, Math.sin(a) * s);
        }
        for (int i = 0; i < 6 + (int) (14 * p); i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = 0.12D + r.nextDouble() * 0.28D;
            shard(level, x, y + 0.05D, z, Math.cos(a) * s, 0.10D + r.nextDouble() * 0.20D, Math.sin(a) * s);
        }
        if (block) {
            ring(level, x, y, z, 1.3D + 1.2D * p, 12 + (int) (4 * p));
            for (int i = 0; i < 2 + (int) (4 * p); i++) {
                double a = r.nextDouble() * Math.PI * 2.0D;
                double rad = 0.3D + r.nextDouble() * 1.3D;
                splat(level, x + Math.cos(a) * rad, y, z + Math.sin(a) * rad, 0.0D);
            }
        }
        addShake(x, y, z, 0.30F + 0.50F * p);
    }

    private static void blast(ClientLevel level, RandomSource r, double x, double y, double z) {
        ring(level, x, y, z, 4.4D, 18);
        ring(level, x, y, z, 2.6D, 11);
        for (int i = 0; i < 36; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = r.nextDouble() * 0.14D;
            drop(level, x, y + 0.2D, z, Math.cos(a) * s, 0.35D + r.nextDouble() * 0.6D, Math.sin(a) * s);
        }
        for (int i = 0; i < 12; i++) {
            mist(level, x + gauss(r, 0.25D), y + 0.2D + r.nextDouble() * 0.5D, z + gauss(r, 0.25D),
                    gauss(r, 0.05D), 0.05D + r.nextDouble() * 0.08D, gauss(r, 0.05D));
        }
        for (int i = 0; i < 22; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = 0.15D + r.nextDouble() * 0.45D;
            shard(level, x, y + 0.2D, z, Math.cos(a) * s, 0.2D + r.nextDouble() * 0.45D, Math.sin(a) * s);
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI * 2.0D / 8.0D + r.nextDouble() * 0.5D;
            double rad = 1.0D + r.nextDouble() * 2.0D;
            splat(level, x + Math.cos(a) * rad, y, z + Math.sin(a) * rad, 0.0D);
        }
        addShake(x, y, z, 1.1F);
    }

    private static void bite(ClientLevel level, RandomSource r, double x, double y, double z, Vec3 toPlayer) {
        for (int i = 0; i < 16; i++) {
            double sx = gauss(r, 0.22D);
            double sy = gauss(r, 0.22D);
            double sz = gauss(r, 0.22D);
            mote(level, x + sx, y + sy, z + sz, toPlayer.x - sx, toPlayer.y - sy, toPlayer.z - sz);
        }
        Vec3 d = norm(toPlayer);
        spray(level, r, x, y, z, d, 6, 0.12D, 0.06D);
        for (int i = 0; i < 3; i++) {
            mist(level, x + gauss(r, 0.12D), y + gauss(r, 0.12D), z + gauss(r, 0.12D), d.x * 0.03D, 0.01D, d.z * 0.03D);
        }
        addShake(x, y, z, 0.18F);
    }

    private static void step(ClientLevel level, RandomSource r, double x, double y, double z, Vec3 delta) {
        double len = delta.length();
        // salida
        for (int i = 0; i < 6; i++) {
            mist(level, x + gauss(r, 0.25D), y + 0.4D + r.nextDouble() * 1.2D, z + gauss(r, 0.25D), gauss(r, 0.04D), 0.01D, gauss(r, 0.04D));
        }
        burstDrops(level, r, x, y + 0.6D, z, 14, 0.18D, 0.05D, 0.25D);
        splat(level, x, y, z, 0.0D);
        // estela
        int steps = Math.max(2, (int) (len / 0.6D));
        for (int i = 1; i < steps; i++) {
            double f = i / (double) steps;
            double px = x + delta.x * f;
            double py = y + delta.y * f + 0.9D;
            double pz = z + delta.z * f;
            if (r.nextFloat() < 0.6F) {
                mist(level, px + gauss(r, 0.15D), py + gauss(r, 0.3D), pz + gauss(r, 0.15D), gauss(r, 0.015D), 0.005D, gauss(r, 0.015D));
            }
            for (int k = 0; k < 1 + r.nextInt(2); k++) {
                drop(level, px + gauss(r, 0.15D), py + gauss(r, 0.35D), pz + gauss(r, 0.15D), gauss(r, 0.03D), 0.02D, gauss(r, 0.03D));
            }
            if (r.nextFloat() < 0.2F) {
                shard(level, px, py, pz, gauss(r, 0.06D), 0.04D, gauss(r, 0.06D));
            }
        }
        // llegada
        double ex = x + delta.x;
        double ey = y + delta.y;
        double ez = z + delta.z;
        for (int i = 0; i < 6; i++) {
            mist(level, ex + gauss(r, 0.25D), ey + 0.4D + r.nextDouble() * 1.2D, ez + gauss(r, 0.25D), gauss(r, 0.04D), 0.02D, gauss(r, 0.04D));
        }
        for (int i = 0; i < 14; i++) {
            drop(level, ex + gauss(r, 0.2D), ey + 0.2D, ez + gauss(r, 0.2D), gauss(r, 0.05D), 0.2D + r.nextDouble() * 0.25D, gauss(r, 0.05D));
        }
        for (int i = 0; i < 6; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = 0.1D + r.nextDouble() * 0.2D;
            shard(level, ex, ey + 0.3D, ez, Math.cos(a) * s, 0.12D + r.nextDouble() * 0.15D, Math.sin(a) * s);
        }
        ring(level, ex, ey, ez, 1.3D, 10);
        splat(level, ex, ey, ez, 0.0D);
        addShake(ex, ey, ez, 0.2F);
    }

    private static void cost(ClientLevel level, RandomSource r, double x, double y, double z) {
        for (int i = 0; i < 7; i++) {
            drop(level, x + gauss(r, 0.18D), y + gauss(r, 0.3D), z + gauss(r, 0.18D), gauss(r, 0.03D), 0.03D + r.nextDouble() * 0.05D, gauss(r, 0.03D));
        }
        mist(level, x + gauss(r, 0.1D), y, z + gauss(r, 0.1D), gauss(r, 0.01D), 0.01D, gauss(r, 0.01D));
    }

    private static void release(ClientLevel level, RandomSource r, double x, double y, double z, Vec3 d, float p) {
        spray(level, r, x, y, z, d, 6 + (int) (10 * p), 0.30D + 0.30D * p, 0.06D);
        for (int i = 0; i < 3; i++) {
            mist(level, x + gauss(r, 0.1D), y + gauss(r, 0.1D), z + gauss(r, 0.1D), d.x * 0.05D, d.y * 0.05D, d.z * 0.05D);
        }
        addShake(x, y, z, 0.10F + 0.45F * p);
    }

    // ------------------------------------------------------------------ efectos por tick de la lanza

    /** Mientras se carga: la sangre sube desde el suelo en espirales hacia la lanza, gotea y se condensa. */
    public static void chargeTick(BloodLanceEntity e) {
        if (!(e.level() instanceof ClientLevel level)) {
            return;
        }
        RandomSource r = level.random;
        float c = e.getCharge();
        Vec3 p = e.position();
        Entity owner = level.getEntity(e.getOwnerEntityId());
        double ox = owner != null ? owner.getX() : p.x;
        double oy = owner != null ? owner.getY() : p.y - 1.6D;
        double oz = owner != null ? owner.getZ() : p.z;

        int motes = 1 + (c > 0.5F ? 1 : 0) + (r.nextFloat() < c ? 1 : 0);
        for (int i = 0; i < motes; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rad = 1.3D + r.nextDouble() * 1.3D;
            double sx = ox + Math.cos(a) * rad;
            double sy = oy + 0.05D + r.nextDouble() * 0.25D;
            double sz = oz + Math.sin(a) * rad;
            mote(level, sx, sy, sz, p.x - sx, p.y - sy, p.z - sz);
        }
        if (e.tickCount % (c > 0.6F ? 2 : 3) == 0) {
            drop(level, p.x + gauss(r, 0.10D), p.y - 0.15D + gauss(r, 0.1D), p.z + gauss(r, 0.10D), 0.0D, 0.0D, 0.0D);
        }
        if (e.tickCount % 5 == 0 && c > 0.25F) {
            mist(level, p.x + gauss(r, 0.1D), p.y + gauss(r, 0.1D), p.z + gauss(r, 0.1D), gauss(r, 0.012D), 0.01D, gauss(r, 0.012D));
        }
        if (c >= 1.0F && e.tickCount % 6 == 0) {
            drop(level, p.x, p.y, p.z, gauss(r, 0.05D), 0.14D + r.nextDouble() * 0.08D, gauss(r, 0.05D));
            shard(level, p.x, p.y, p.z, gauss(r, 0.08D), 0.10D, gauss(r, 0.08D));
            mist(level, p.x, p.y, p.z, gauss(r, 0.02D), 0.02D, gauss(r, 0.02D));
        }
    }

    /** En vuelo: una nube densa se arrastra detrás, gotas caen del asta y saltan esquirlas. */
    public static void flightTick(BloodLanceEntity e) {
        if (!(e.level() instanceof ClientLevel level)) {
            return;
        }
        RandomSource r = level.random;
        float c = e.getCharge();
        float yr = e.getYRot() * ((float) Math.PI / 180.0F);
        float pr = e.getXRot() * ((float) Math.PI / 180.0F);
        Vec3 back = new Vec3(Mth.sin(yr) * Mth.cos(pr), Mth.sin(pr), -Mth.cos(yr) * Mth.cos(pr));
        Vec3 p = e.position();
        double behind = 0.8D + r.nextDouble() * 0.7D;
        mist(level, p.x + back.x * behind + gauss(r, 0.07D), p.y + back.y * behind + gauss(r, 0.07D), p.z + back.z * behind + gauss(r, 0.07D),
                back.x * 0.02D + gauss(r, 0.012D), back.y * 0.02D + gauss(r, 0.012D), back.z * 0.02D + gauss(r, 0.012D));
        if (c > 0.6F && e.tickCount % 2 == 0) {
            mist(level, p.x + back.x * 1.6D, p.y + back.y * 1.6D, p.z + back.z * 1.6D, gauss(r, 0.015D), gauss(r, 0.015D), gauss(r, 0.015D));
        }
        for (int i = 0; i < 1 + r.nextInt(2); i++) {
            double k = r.nextDouble() * 1.2D;
            drop(level, p.x + back.x * k + gauss(r, 0.08D), p.y + back.y * k + gauss(r, 0.08D), p.z + back.z * k + gauss(r, 0.08D),
                    back.x * 0.04D + gauss(r, 0.03D), 0.02D + gauss(r, 0.02D), back.z * 0.04D + gauss(r, 0.03D));
        }
        if (c > 0.4F && e.tickCount % 3 == 0) {
            shard(level, p.x + back.x * 0.6D, p.y + back.y * 0.6D, p.z + back.z * 0.6D,
                    back.x * 0.10D + gauss(r, 0.06D), back.y * 0.10D + gauss(r, 0.06D), back.z * 0.10D + gauss(r, 0.06D));
        }
    }

    // ------------------------------------------------------------------ piezas

    private static void spray(ClientLevel level, RandomSource r, double x, double y, double z, Vec3 d, int n, double speed, double spread) {
        for (int i = 0; i < n; i++) {
            double s = speed * (0.4D + 0.8D * r.nextDouble());
            drop(level, x + gauss(r, 0.08D), y + gauss(r, 0.08D), z + gauss(r, 0.08D),
                    d.x * s + gauss(r, spread), d.y * s + 0.05D + gauss(r, spread), d.z * s + gauss(r, spread));
        }
    }

    private static void burstDrops(ClientLevel level, RandomSource r, double x, double y, double z, int n, double hSpeed, double upMin, double upMax) {
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = hSpeed * (0.3D + 0.9D * r.nextDouble());
            drop(level, x, y + 0.1D, z, Math.cos(a) * s, upMin + r.nextDouble() * (upMax - upMin), Math.sin(a) * s);
        }
    }

    private static void drop(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        add(level, ModParticles.BLOOD_DROP.get(), x, y, z, vx, vy, vz);
    }

    private static void mist(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        add(level, ModParticles.BLOOD_MIST.get(), x, y, z, vx, vy, vz);
    }

    private static void shard(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        add(level, ModParticles.BLOOD_SHARD.get(), x, y, z, vx, vy, vz);
    }

    private static void mote(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        add(level, ModParticles.BLOOD_MOTE.get(), x, y, z, dx, dy, dz);
    }

    private static void splat(ClientLevel level, double x, double y, double z, double size) {
        add(level, ModParticles.BLOOD_SPLAT.get(), x, y, z, size, 0.0D, 0.0D);
    }

    private static void ring(ClientLevel level, double x, double y, double z, double size, int life) {
        add(level, ModParticles.BLOOD_RING.get(), x, y, z, size, life, 0.0D);
    }

    private static void add(ClientLevel level, ParticleOptions type, double x, double y, double z, double vx, double vy, double vz) {
        level.addParticle(type, true, x, y, z, vx, vy, vz);
    }

    private static double gauss(RandomSource r, double sigma) {
        return r.nextGaussian() * sigma;
    }

    private static Vec3 norm(Vec3 v) {
        return v.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : v.normalize();
    }

    // ------------------------------------------------------------------ sacudida de cámara

    private static void addShake(double x, double y, double z, float amp) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null || mc.gameRenderer.getMainCamera() == null) {
            return;
        }
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        double dist = cam.distanceTo(new Vec3(x, y, z));
        float att = Mth.clamp(1.0F - (float) dist / 26.0F, 0.0F, 1.0F);
        shake = Math.max(shake, amp * att);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            shake *= 0.86F;
            if (shake < 0.01F) {
                shake = 0.0F;
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shake <= 0.0F) {
            return;
        }
        double t = Util.getMillis() / 50.0D;
        event.setRoll(event.getRoll() + (float) (Math.sin(t * 2.7D) * shake * 2.2D));
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 3.3D + 1.0D) * shake * 1.6D));
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 2.1D + 2.0D) * shake * 1.0D));
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (shake > 0.0F) {
            event.setFOV(event.getFOV() * (1.0D + 0.03D * shake));
        }
    }
}
