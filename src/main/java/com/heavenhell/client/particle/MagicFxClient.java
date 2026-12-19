package com.heavenhell.client.particle;

import com.heavenhell.registry.ModParticles;
import com.heavenhell.skill.MagicFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Cómo se ve cada efecto de magia según su escuela. Cada escuela tiene su propio vocabulario:
 * <ul>
 *   <li><b>Oscuridad</b>: humo casi negro con borde frío, cuentas de vacío que se tragan la luz, cristales oscuros, llamas índigo.</li>
 *   <li><b>Almas</b>: jirones pálidos con cola, nubes fantasmales, llamas verdosas, cuentas de luz fría.</li>
 *   <li><b>Sagrada</b>: destellos, plumas que caen, llamas doradas, coronas con runas.</li>
 * </ul>
 */
public final class MagicFxClient {

    private MagicFxClient() {
    }

    public static void handle(int school, int kind, double x, double y, double z, float dx, float dy, float dz, float power) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        RandomSource r = level.random;
        float p = Mth.clamp(power, 0.0F, 1.0F);
        Vec3 d = new Vec3(dx, dy, dz);
        switch (kind) {
            case MagicFx.HAND -> hand(level, r, school, x, y, z, p);
            case MagicFx.BURST -> burst(level, r, school, x, y, z, p);
            case MagicFx.PILLAR -> pillar(level, r, school, x, y, z, d.x > 0.1D ? d.x : 2.5D, d.y > 0.1D ? d.y : 2.6D, p);
            case MagicFx.MARK -> mark(level, r, school, x, y, z, d.y > 0.1D ? d.y : 1.8D, p);
            case MagicFx.BEAM -> beam(level, r, school, x, y, z, d, p);
            case MagicFx.GATHER -> gather(level, r, school, x, y, z, d, p);
            case MagicFx.ASCEND -> ascend(level, r, school, x, y, z, d.x > 0.1D ? d.x : 1.2D, p);
            case MagicFx.WAVE -> wave(level, r, school, x, y, z, d.x > 0.1D ? d.x : 4.0D, p);
            case MagicFx.TRAIL -> trail(level, r, school, x, y, z, d, p);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ tipos de efecto

    /** El poder se junta en un punto: cuentas que llegan en espiral, un poco de humo y un par de brasas. */
    private static void hand(ClientLevel level, RandomSource r, int school, double x, double y, double z, float p) {
        int n = 8 + (int) (10 * p);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rad = 0.7D + r.nextDouble() * 0.9D;
            double ox = Math.cos(a) * rad;
            double oy = gauss(r, 0.35D);
            double oz = Math.sin(a) * rad;
            add(level, mote(school), x + ox, y + oy, z + oz, -ox, -oy, -oz);
        }
        for (int i = 0; i < 2; i++) {
            add(level, mist(school), x + gauss(r, 0.1D), y + gauss(r, 0.1D), z + gauss(r, 0.1D), gauss(r, 0.01D), 0.01D, gauss(r, 0.01D));
        }
        for (int i = 0; i < 2 + (int) (3 * p); i++) {
            add(level, drift(school), x + gauss(r, 0.25D), y + gauss(r, 0.25D), z + gauss(r, 0.25D), gauss(r, 0.01D), 0.01D + r.nextDouble() * 0.02D, gauss(r, 0.01D));
        }
    }

    /** Estallido: cristales en todas direcciones, bocanadas de humo, corona de runas en el suelo y mucho vuelo de partículas propias. */
    private static void burst(ClientLevel level, RandomSource r, int school, double x, double y, double z, float p) {
        int shards = 6 + (int) (14 * p);
        for (int i = 0; i < shards; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = 0.12D + r.nextDouble() * (0.18D + 0.25D * p);
            add(level, shard(school), x, y + 0.1D, z, Math.cos(a) * s, 0.08D + r.nextDouble() * 0.22D, Math.sin(a) * s);
        }
        for (int i = 0; i < 4 + (int) (8 * p); i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = 0.02D + r.nextDouble() * 0.07D;
            add(level, mist(school), x + gauss(r, 0.1D), y + 0.1D + r.nextDouble() * 0.3D, z + gauss(r, 0.1D), Math.cos(a) * s, 0.02D + r.nextDouble() * 0.04D, Math.sin(a) * s);
        }
        for (int i = 0; i < 6 + (int) (10 * p); i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double s = 0.04D + r.nextDouble() * 0.12D;
            add(level, drift(school), x, y + 0.2D, z, Math.cos(a) * s, 0.04D + r.nextDouble() * 0.10D, Math.sin(a) * s);
        }
        for (int i = 0; i < 2 + (int) (4 * p); i++) {
            add(level, flame(school), x + gauss(r, 0.3D), y, z + gauss(r, 0.3D), gauss(r, 0.02D), 0.05D + r.nextDouble() * 0.05D, gauss(r, 0.02D));
        }
        addRing(level, school, x, y, z, 1.6D + 2.2D * p, 14);
        MagicShake.add(x, y, z, 0.18F + 0.45F * p);
    }

    /** Columna de fuego en un disco: llamas que suben desde el suelo, brasas, humo en la base y un pulso de corona. */
    private static void pillar(ClientLevel level, RandomSource r, int school, double x, double y, double z, double radius, double height, float p) {
        int n = 7 + (int) (9 * p);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rad = Math.sqrt(r.nextDouble()) * radius;
            add(level, flame(school), x + Math.cos(a) * rad, y + 0.05D, z + Math.sin(a) * rad, gauss(r, 0.01D), (height / 22.0D) * (0.7D + r.nextDouble() * 0.7D), gauss(r, 0.01D));
        }
        for (int i = 0; i < 4; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rad = Math.sqrt(r.nextDouble()) * radius;
            add(level, drift(school), x + Math.cos(a) * rad, y + 0.2D, z + Math.sin(a) * rad, gauss(r, 0.01D), 0.05D + r.nextDouble() * 0.05D, gauss(r, 0.01D));
        }
        if (r.nextFloat() < 0.5F) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rad = Math.sqrt(r.nextDouble()) * radius;
            add(level, mist(school), x + Math.cos(a) * rad, y + 0.15D, z + Math.sin(a) * rad, gauss(r, 0.01D), 0.03D, gauss(r, 0.01D));
        }
        if (r.nextFloat() < 0.35F) {
            addRing(level, school, x, y, z, radius * 1.05D, 10);
        }
    }

    /** Marca sobre un ser: una hélice de cuentas que se cierra sobre su cuerpo y una corona a sus pies. */
    private static void mark(ClientLevel level, RandomSource r, int school, double x, double y, double z, double height, float p) {
        int n = 12 + (int) (6 * p);
        for (int i = 0; i < n; i++) {
            double f = i / (double) n;
            double a = f * Math.PI * 3.0D;
            double rad = 0.85D;
            double ox = Math.cos(a) * rad;
            double oz = Math.sin(a) * rad;
            double py = y + f * height;
            add(level, mote(school), x + ox, py, z + oz, -ox, 0.25D, -oz);
        }
        addRing(level, school, x, y, z, 1.4D, 16);
        for (int i = 0; i < 3; i++) {
            add(level, drift(school), x + gauss(r, 0.4D), y + 0.2D, z + gauss(r, 0.4D), 0.0D, 0.05D + r.nextDouble() * 0.04D, 0.0D);
        }
    }

    /** Hilo entre dos puntos: partículas que quedan flotando a lo largo, con algo de temblor. */
    private static void beam(ClientLevel level, RandomSource r, int school, double x, double y, double z, Vec3 d, float p) {
        double len = d.length();
        int steps = Math.max(3, (int) (len / 0.35D));
        for (int i = 0; i <= steps; i++) {
            double f = i / (double) steps;
            double jitter = Math.sin(f * Math.PI) * 0.12D;
            double px = x + d.x * f + gauss(r, jitter);
            double py = y + d.y * f + gauss(r, jitter);
            double pz = z + d.z * f + gauss(r, jitter);
            if (r.nextFloat() < 0.7F) {
                add(level, drift(school), px, py, pz, gauss(r, 0.004D), 0.004D + r.nextDouble() * 0.01D, gauss(r, 0.004D));
            }
            if (i % 4 == 0) {
                add(level, mist(school), px, py, pz, gauss(r, 0.004D), 0.004D, gauss(r, 0.004D));
            }
        }
    }

    /** Partículas de alrededor viajan hacia un punto (d = desplazamiento al destino). */
    private static void gather(ClientLevel level, RandomSource r, int school, double x, double y, double z, Vec3 d, float p) {
        int n = 10 + (int) (22 * p);
        for (int i = 0; i < n; i++) {
            double ox = gauss(r, 1.1D);
            double oy = gauss(r, 0.8D);
            double oz = gauss(r, 1.1D);
            add(level, mote(school), x + ox, y + oy, z + oz, d.x - ox, d.y - oy, d.z - oz);
        }
        for (int i = 0; i < 3; i++) {
            add(level, mist(school), x + gauss(r, 0.5D), y + gauss(r, 0.4D), z + gauss(r, 0.5D), d.x * 0.03D, d.y * 0.03D, d.z * 0.03D);
        }
    }

    /** Espiral que sube desde el suelo alrededor del punto: curar, bendecir, absorber. */
    private static void ascend(ClientLevel level, RandomSource r, int school, double x, double y, double z, double radius, float p) {
        int n = 8 + (int) (8 * p);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double rad = radius * (0.5D + 0.6D * r.nextDouble());
            add(level, drift(school), x + Math.cos(a) * rad, y + 0.1D + r.nextDouble() * 0.5D, z + Math.sin(a) * rad,
                    -Math.sin(a) * 0.02D, 0.05D + r.nextDouble() * 0.06D, Math.cos(a) * 0.02D);
        }
        if (school == MagicFx.HOLY) {
            for (int i = 0; i < 2; i++) {
                add(level, ModParticles.HOLY_FEATHER.get(), x + gauss(r, radius * 0.5D), y + 2.2D + r.nextDouble(), z + gauss(r, radius * 0.5D), 0.0D, -0.01D, 0.0D);
            }
        }
        addRing(level, school, x, y, z, radius * 1.2D, 14);
    }

    /** Onda al ras del suelo: corona que se abre y llamas, humo o esquirlas que salen disparadas hacia afuera. */
    private static void wave(ClientLevel level, RandomSource r, int school, double x, double y, double z, double radius, float p) {
        addRing(level, school, x, y, z, radius, 14);
        addRing(level, school, x, y, z, radius * 0.6D, 10);
        int n = 18 + (int) (14 * p);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2.0D / n + r.nextDouble() * 0.2D;
            double s = radius / 9.0D * (0.7D + r.nextDouble() * 0.6D);
            add(level, mist(school), x + Math.cos(a) * 0.6D, y + 0.15D, z + Math.sin(a) * 0.6D, Math.cos(a) * s, 0.02D, Math.sin(a) * s);
            if (i % 2 == 0) {
                add(level, flame(school), x + Math.cos(a) * 0.8D, y + 0.1D, z + Math.sin(a) * 0.8D, Math.cos(a) * s * 0.8D, 0.04D, Math.sin(a) * s * 0.8D);
            } else {
                add(level, shard(school), x, y + 0.2D, z, Math.cos(a) * s * 1.4D, 0.12D + r.nextDouble() * 0.12D, Math.sin(a) * s * 1.4D);
            }
        }
        MagicShake.add(x, y, z, 0.30F + 0.60F * p);
    }

    /** Estela corta detrás de algo que se mueve en la dirección d. */
    private static void trail(ClientLevel level, RandomSource r, int school, double x, double y, double z, Vec3 d, float p) {
        Vec3 back = d.lengthSqr() < 1.0E-6D ? Vec3.ZERO : d.normalize().scale(-1.0D);
        for (int i = 0; i < 2; i++) {
            double k = r.nextDouble() * 0.9D;
            add(level, mist(school), x + back.x * k + gauss(r, 0.05D), y + back.y * k + gauss(r, 0.05D), z + back.z * k + gauss(r, 0.05D),
                    back.x * 0.015D + gauss(r, 0.008D), back.y * 0.015D + gauss(r, 0.008D), back.z * 0.015D + gauss(r, 0.008D));
        }
        add(level, drift(school), x + back.x * 0.4D + gauss(r, 0.1D), y + back.y * 0.4D + gauss(r, 0.1D), z + back.z * 0.4D + gauss(r, 0.1D),
                gauss(r, 0.01D), 0.01D + r.nextDouble() * 0.02D, gauss(r, 0.01D));
        if (r.nextFloat() < 0.3F + 0.3F * p) {
            add(level, flame(school), x + back.x * 0.3D, y + back.y * 0.3D, z + back.z * 0.3D, gauss(r, 0.01D), 0.01D, gauss(r, 0.01D));
        }
        if (school == MagicFx.HOLY && r.nextFloat() < 0.22F) {
            add(level, ModParticles.HOLY_FEATHER.get(), x + back.x * 0.5D, y + back.y * 0.5D, z + back.z * 0.5D, gauss(r, 0.01D), 0.0D, gauss(r, 0.01D));
        }
    }

    // ------------------------------------------------------------------ vocabulario por escuela

    private static ParticleOptions mist(int s) {
        return s == MagicFx.SOUL ? ModParticles.SOUL_MIST.get() : s == MagicFx.HOLY ? ModParticles.HOLY_MIST.get() : ModParticles.UMBRA_MIST.get();
    }

    private static ParticleOptions shard(int s) {
        return s == MagicFx.SOUL ? ModParticles.SOUL_SHARD.get() : s == MagicFx.HOLY ? ModParticles.HOLY_SHARD.get() : ModParticles.UMBRA_SHARD.get();
    }

    private static ParticleOptions mote(int s) {
        return s == MagicFx.SOUL ? ModParticles.SOUL_MOTE.get() : s == MagicFx.HOLY ? ModParticles.HOLY_MOTE.get() : ModParticles.UMBRA_MOTE.get();
    }

    private static ParticleOptions ring(int s) {
        return s == MagicFx.SOUL ? ModParticles.SOUL_RING.get() : s == MagicFx.HOLY ? ModParticles.HOLY_RING.get() : ModParticles.UMBRA_RING.get();
    }

    private static ParticleOptions flame(int s) {
        return s == MagicFx.SOUL ? ModParticles.SOUL_FLAME.get() : s == MagicFx.HOLY ? ModParticles.HOLY_FLAME.get() : ModParticles.UMBRA_FLAME.get();
    }

    /** La partícula a la deriva propia de cada escuela: brasa, jirón o destello. */
    private static ParticleOptions drift(int s) {
        return s == MagicFx.SOUL ? ModParticles.SOUL_WISP.get() : s == MagicFx.HOLY ? ModParticles.HOLY_SPARK.get() : ModParticles.UMBRA_EMBER.get();
    }

    /** Corona de suelo: la velocidad X lleva el tamaño y la Y la duración (así lo lee BloodFlatParticle). */
    private static void addRing(ClientLevel level, int school, double x, double y, double z, double size, int life) {
        level.addParticle(ring(school), true, x, y, z, size, life, 0.0D);
    }

    private static void add(ClientLevel level, ParticleOptions type, double x, double y, double z, double vx, double vy, double vz) {
        level.addParticle(type, true, x, y, z, vx, vy, vz);
    }

    private static double gauss(RandomSource r, double sigma) {
        return r.nextGaussian() * sigma;
    }
}
