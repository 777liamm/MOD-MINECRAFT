package com.heavenhell.client.render.magic;

import com.heavenhell.client.particle.MagicShake;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.entity.ArcaneEntity.Element;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;

/**
 * La magia del Mago, en cuatro tiempos: preparación (círculo bajo los pies y sello delante de la mano), lanzamiento,
 * vuelo o desarrollo, e impacto. Todo son sprites y mallas con textura propia.
 */
public final class MageVfx {

    private static final Map<Element, Vfx.Sheet> CIRCLE = sheets("circle_", 1);
    private static final Map<Element, Vfx.Sheet> HALO = sheets("halo_", 1);
    private static final Map<Element, Vfx.Sheet> SPARK = sheets("spark_", 4);
    private static final Map<Element, Vfx.Sheet> STAR = sheets("star_", 8);
    private static final Map<Element, Vfx.Sheet> ORB = sheets("orb_", 8);

    private static final Vfx.Sheet FLAME = Vfx.Sheet.of("flame", 8);
    private static final Vfx.Sheet TAIL_FIRE = Vfx.Sheet.of("tail_fire", 8);
    private static final Vfx.Sheet TAIL_ARCANE = Vfx.Sheet.of("tail_arcane", 8);
    private static final Vfx.Sheet TAIL_ICE = Vfx.Sheet.of("tail_ice", 8);
    private static final Vfx.Sheet BURST = Vfx.Sheet.of("burst_fire", 10);
    private static final Vfx.Sheet SMOKE = Vfx.Sheet.of("smoke", 8);
    private static final Vfx.Sheet FROST = Vfx.Sheet.of("frost", 8);
    private static final Vfx.Sheet FLAKE = Vfx.Sheet.of("flake", 4);
    private static final Vfx.Sheet CRYSTAL = Vfx.Sheet.of("crystal", 1);
    private static final Vfx.Sheet CRESCENT = Vfx.Sheet.of("crescent", 6);
    private static final Vfx.Sheet STREAK = Vfx.Sheet.of("streak", 1);
    private static final Vfx.Sheet RIBBON = Vfx.Sheet.of("streak_white", 1);
    private static final Vfx.Sheet WATER = Vfx.Sheet.of("water", 8);
    private static final Vfx.Sheet SPLASH = Vfx.Sheet.of("splash", 8);
    private static final Vfx.Sheet ROCK = Vfx.Sheet.of("rock", 1);

    private static final int W = Vfx.WHITE;

    private MageVfx() {
    }

    private static Map<Element, Vfx.Sheet> sheets(String prefix, int frames) {
        Map<Element, Vfx.Sheet> map = new EnumMap<>(Element.class);
        for (Element e : Element.values()) {
            map.put(e, Vfx.Sheet.of(prefix + e.name().toLowerCase(java.util.Locale.ROOT), frames));
        }
        return map;
    }

    /** Dibuja el hechizo si es del Mago; devuelve false para que lo dibuje otro. */
    public static boolean render(ArcaneEntity e, float pt, PoseStack pose, MultiBufferSource buffers, Quaternionf facing,
                                 Camera camera) {
        Vfx v = new Vfx(pose, buffers, facing, camera);
        float age = e.tickCount + pt;
        switch (e.getKind()) {
            case CHARGE -> charge(v, e, age, pt);
            case IMPACT -> impact(v, e, age);
            case BLAST -> blast(v, e, age);
            case BOLT -> bolt(v, e, age);
            case FIRE -> fire(v, e, age);
            case ICE -> ice(v, e, age);
            case WIND -> wind(v, e, age);
            case WAVE -> wave(v, e, age);
            case NOVA -> nova(v, age);
            case FLAME_RING -> flameRing(v, e, age);
            case MARK -> mark(v, age);
            case METEOR -> meteor(v, e, age);
            case ICE_SPIKES -> iceSpikes(v, e, age);
            case ICE_FALL -> iceFall(v, e, age);
            case GUST -> gust(v, age);
            case TORNADO -> tornado(v, age);
            case BUBBLE -> bubble(v, age);
            case WHIRLPOOL -> whirlpool(v, age);
            case WARP -> warp(v, age);
            case STORM -> storm(v, age);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** El anillo arcano solo, para otros efectos que lo acompañan. */
    public static void ring(float age, PoseStack pose, MultiBufferSource buffers, Quaternionf facing, Camera camera) {
        nova(new Vfx(pose, buffers, facing, camera), age);
    }

    // ------------------------------------------------------------------ utilidades

    private static float clamp01(float x) {
        return Mth.clamp(x, 0.0F, 1.0F);
    }

    private static float out(float x) {
        float k = 1.0F - clamp01(x);
        return 1.0F - k * k * k;
    }

    /** Entrada y salida suaves. */
    private static float envelope(float age, float life, float in, float fade) {
        return clamp01(age / in) * clamp01((life - age) / fade);
    }

    /** Sube pasándose un poco y vuelve: para cosas que brotan. */
    private static float spring(float x) {
        float k = clamp01(x) - 1.0F;
        return 1.0F + 2.6F * k * k * k + 1.6F * k * k;
    }

    private static float rand(int i, int salt) {
        float s = Mth.sin(i * 12.9898F + salt * 78.233F) * 43758.547F;
        return s - Mth.floor(s);
    }

    private static void halo(Vfx v, Element el, float size, float alpha) {
        v.billboard(HALO.get(el), 0, size, 0, W, alpha, true);
    }

    /** Chispas que salen en todas direcciones y caen. */
    private static void sparks(Vfx v, Element el, int count, float age, float life, float reach, float gravity, int salt) {
        float t = clamp01(age / life);
        for (int i = 0; i < count; i++) {
            float a = rand(i, salt) * Mth.TWO_PI;
            float h = rand(i, salt + 1) * 2.0F - 0.6F;
            float d = reach * (0.45F + 0.55F * rand(i, salt + 2)) * out(t);
            v.push();
            v.move(Mth.cos(a) * d, h * d * 0.7F - gravity * t * t, Mth.sin(a) * d);
            v.billboard(SPARK.get(el), (int) (t * 3.99F), 0.2F, 0, W, 1.0F, false);
            v.pop();
        }
    }

    // ------------------------------------------------------------------ preparación

    private static void charge(Vfx v, ArcaneEntity e, float age, float pt) {
        Entity owner = e.getOwnerEntity();
        if (owner == null) {
            return;
        }
        Element el = e.getElement();
        float span = e.getSpan();
        float p = clamp01(age / span);
        float fade = clamp01((span + 6.0F - age) / 5.0F);
        Vec3 offset = owner.getPosition(pt).subtract(e.getPosition(pt));
        v.push();
        v.move(offset.x, offset.y, offset.z);

        // círculo bajo los pies
        float grow = out(age / 5.0F);
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(CIRCLE.get(el), 0, 1.7F * grow, age * 4.0F, W, 0.95F * fade, false);
        v.move(0, 0.01D, 0);
        v.floor(HALO.get(el), 0, 2.4F * grow, 0, W, 0.8F * fade, true);
        v.pop();
        Minecraft mc = Minecraft.getInstance();
        boolean own = owner == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        // motas que suben del círculo (en primera persona pasarían pegadas a la cámara)
        for (int i = 0; !own && i < 10; i++) {
            float rise = (age * 0.07F + rand(i, 3)) % 1.0F;
            float a = i * 0.628F + age * 0.05F;
            v.push();
            v.move(Mth.cos(a) * 1.4F * grow, rise * 1.7F, Mth.sin(a) * 1.4F * grow);
            v.billboard(SPARK.get(el), (int) (rise * 3.99F), 0.14F, 0, W, fade, false);
            v.pop();
        }

        if (el == Element.STEEL) {      // el acero no dibuja sello: solo el círculo del guerrero
            v.pop();
            return;
        }

        // sello delante de la mano
        Vec3 look = owner.getViewVector(pt);
        Vec3 focus = look.scale(1.25D).add(0.0D, owner.getEyeHeight() - (own ? 0.62D : 0.3D), 0.0D);
        if (own) {      // hacia la mano derecha, para no tapar lo que se apunta
            Vec3 right = Vec3.directionFromRotation(0.0F, owner.getViewYRot(pt) + 90.0F);
            focus = focus.add(right.scale(0.42D));
        }
        v.move(focus.x, focus.y, focus.z);
        float size = own ? 0.24F : 0.75F;
        float flash = age - span;
        v.push();
        v.aim(owner.getViewYRot(pt), owner.getViewXRot(pt));
        v.roll(age * (6.0F + 14.0F * p));
        v.panel(CIRCLE.get(el), 0, size * out(age / 4.0F) * (flash > 0 ? 1.0F + flash * 0.12F : 1.0F), W, fade, false);
        v.pop();
        if (flash < 0) {
            v.billboard(ORB.get(el), (int) age, (own ? 0.08F : 0.14F) + (own ? 0.1F : 0.3F) * p, age * 12.0F, W, 1.0F, false);
            halo(v, el, (own ? 0.3F : 0.7F) * (0.5F + p), 0.9F);
            for (int i = 0; i < 7; i++) {      // energía que se junta en la mano
                float k = 1.0F - (age * 0.11F + i / 7.0F) % 1.0F;
                float a = i * 2.4F + age * 0.3F;
                v.push();
                v.move(Mth.cos(a) * k * size * 1.6F, Mth.sin(a * 1.3F) * k * size * 1.6F, Mth.sin(a) * k * size * 1.6F);
                v.billboard(SPARK.get(el), (int) (k * 3.99F), own ? 0.06F : 0.13F, 0, W, 1.0F, false);
                v.pop();
            }
        } else if (flash < 6.0F) {
            v.billboard(STAR.get(el), (int) (flash * 8.0F / 6.0F), own ? 0.36F : 1.3F, 0, W, 1.0F, false);
            halo(v, el, own ? 0.4F : 1.4F, 1.0F - flash / 6.0F);
        }
        v.pop();
    }

    // ------------------------------------------------------------------ proyectiles

    private static void bolt(Vfx v, ArcaneEntity e, float age) {
        float near = 0.4F + 0.6F * clamp01(age / 4.0F);
        v.billboard(ORB.get(Element.ARCANE), (int) age, 0.55F * near, age * 9.0F, W, 1.0F, false);
        halo(v, Element.ARCANE, 1.1F * near, 0.95F);
        v.aim(e.getYRot(), e.getXRot());
        float len = Math.min(2.6F, age * 0.9F);
        v.tail(TAIL_ARCANE, (int) age, len, 0.34F, W, 1.0F, false);
        v.push();
        v.move(0, 0, -0.25D);
        v.roll(age * 22.0F);
        v.panel(CIRCLE.get(Element.ARCANE), 0, 0.5F, W, 0.8F, false);
        v.pop();
        for (int i = 0; i < 3; i++) {
            float a = age * 0.8F + i * Mth.TWO_PI / 3;
            v.push();
            v.move(Mth.cos(a) * 0.45F, Mth.sin(a) * 0.45F, -0.2F - i * 0.2F);
            v.billboard(SPARK.get(Element.ARCANE), (int) age + i, 0.17F, 0, W, 1.0F, false);
            v.pop();
        }
    }

    private static void fire(Vfx v, ArcaneEntity e, float age) {
        float near = 0.35F + 0.65F * clamp01(age / 4.0F);
        v.billboard(ORB.get(Element.FIRE), (int) age, 0.7F * near, -age * 14.0F, W, 1.0F, false);
        halo(v, Element.FIRE, 1.5F * near, 1.0F);
        v.aim(e.getYRot(), e.getXRot());
        float len = Math.min(3.2F, age);
        v.tail(TAIL_FIRE, (int) age, len, 0.55F, W, 1.0F, false);
        for (int i = 0; i < 8; i++) {
            float k = (age * 0.13F + i / 8.0F) % 1.0F;
            v.push();
            v.move((rand(i, 1) - 0.5F) * k, (rand(i, 2) - 0.3F) * k, -k * len);
            v.billboard(SPARK.get(Element.FIRE), (int) (k * 3.99F), 0.18F * near * near, 0, W, 1.0F, false);
            v.pop();
        }
    }

    private static void ice(Vfx v, ArcaneEntity e, float age) {
        halo(v, Element.ICE, 0.8F, 0.8F);
        v.aim(e.getYRot(), e.getXRot());
        v.tail(TAIL_ICE, (int) age, Math.min(2.0F, age * 0.7F), 0.26F, W, 0.85F, false);
        float grow = out(age / 3.0F);
        v.push();
        v.pitch(90.0F);                      // el cristal crece en +Y: se acuesta hacia adelante
        v.yaw(age * 25.0F);
        v.move(0, -0.55D, 0);
        v.crystal(CRYSTAL, 0.17F * grow, 1.3F * grow, W, 0.95F);
        v.pop();
        for (int i = 0; i < 3; i++) {
            float a = age * 0.5F + i * Mth.TWO_PI / 3;
            v.push();
            v.move(Mth.cos(a) * 0.36F, Mth.sin(a) * 0.36F, -0.3F);
            v.billboard(FLAKE, i, 0.14F, age * 20.0F, W, 1.0F, false);
            v.pop();
        }
    }

    private static void wind(Vfx v, ArcaneEntity e, float age) {
        float grow = 0.45F + 0.55F * out(age / 5.0F);
        float fade = clamp01((ArcaneEntity.Kind.WIND.life - age) / 4.0F);
        v.aim(e.getYRot(), e.getXRot());
        for (int layer = 0; layer < 3; layer++) {
            v.push();
            v.move(0, (layer - 1) * 0.42F, -layer * 0.55F);
            v.roll((layer - 1) * 16.0F + Mth.sin(age + layer) * 6.0F);
            float w = 1.8F * grow * (1.0F - layer * 0.12F);
            // la media luna acostada, con la curva hacia adelante
            v.quad(CRESCENT, (int) age + layer * 2, new float[]{-w, 0, w * 0.5F}, new float[]{w, 0, w * 0.5F},
                    new float[]{w, 0, -w * 0.5F}, new float[]{-w, 0, -w * 0.5F}, 0, 0, 1, 1, W, fade * (1.0F - layer * 0.2F), false);
            v.pop();
        }
        v.pitch(90.0F);
        v.band(STREAK, 0, 0.7F * grow, 0.35F, -0.8F, -0.1F, 3.0F, age * 0.35F, W, 0.7F * fade, false);
    }

    /** Perfil de la ola visto de costado: {z, y}, de la base de atrás al labio que se vuelca. */
    private static final float[][] CURL = {{-1.9F, 0.0F}, {-1.0F, 0.55F}, {-0.4F, 1.35F}, {0.15F, 1.95F}, {0.75F, 2.05F},
            {1.15F, 1.7F}, {1.05F, 1.2F}};

    private static void wave(Vfx v, ArcaneEntity e, float age) {
        float grow = out(age / 5.0F) * clamp01((ArcaneEntity.Kind.WAVE.life - age) / 5.0F);
        v.aim(e.getYRot(), 0.0F);
        int parts = 10;
        for (int i = 0; i < parts; i++) {
            float k0 = i / (float) parts * 2 - 1;
            float k1 = (i + 1) / (float) parts * 2 - 1;
            float h0 = (1.0F - 0.42F * k0 * k0 + 0.07F * Mth.sin(age * 0.9F + i)) * grow;
            float h1 = (1.0F - 0.42F * k1 * k1 + 0.07F * Mth.sin(age * 0.9F + i + 1)) * grow;
            float x0 = k0 * 2.4F;
            float x1 = k1 * 2.4F;
            float b0 = -k0 * k0 * 0.9F;
            float b1 = -k1 * k1 * 0.9F;
            for (int j = 0; j < CURL.length - 1; j++) {
                float[] p = CURL[j];
                float[] q = CURL[j + 1];
                v.quad(WATER, (int) age + j, new float[]{x0, q[1] * h0, b0 + q[0] * h0}, new float[]{x1, q[1] * h1, b1 + q[0] * h1},
                        new float[]{x1, p[1] * h1, b1 + p[0] * h1}, new float[]{x0, p[1] * h0, b0 + p[0] * h0},
                        i * 0.5F, 0, (i + 1) * 0.5F, j >= CURL.length - 3 ? 0.45F : 1.0F, W, 0.93F, false);
            }
            // frente de la ola, hundido bajo el labio
            v.quad(WATER, (int) age + i, new float[]{x0, 1.2F * h0, b0 + 0.45F * h0}, new float[]{x1, 1.2F * h1, b1 + 0.45F * h1},
                    new float[]{x1, 0, b1 + 0.75F * h1}, new float[]{x0, 0, b0 + 0.75F * h0}, i * 0.5F, 0.3F, (i + 1) * 0.5F, 1,
                    0xC8E8FF, 0.85F, false);
        }
        for (int side = -1; side <= 1; side += 2) {      // tapas: de costado se ve el rulo entero
            float h = 0.58F * grow;
            float x = side * 2.4F;
            for (int j = 0; j < CURL.length - 1; j++) {
                float[] p = CURL[j];
                float[] q = CURL[j + 1];
                v.quad(WATER, (int) age + j, new float[]{x, p[1] * h, -0.9F + p[0] * h}, new float[]{x, q[1] * h, -0.9F + q[0] * h},
                        new float[]{x, 0, -0.9F + q[0] * h}, new float[]{x, 0, -0.9F + p[0] * h},
                        j * 0.35F, 0, (j + 1) * 0.35F, 1, 0xE0F4FF, 0.9F, false);
            }
        }
        for (int i = 0; i < 7; i++) {
            float x = -2.1F + i * 0.7F;
            float k = x / 2.4F;
            v.push();
            v.move(x, 0.15F, -k * k * 0.9F + 1.1F * grow);
            v.billboard(SPLASH, (int) (age + i * 3) % 8, 0.7F * grow, 0, W, grow, false);
            v.pop();
            v.push();
            v.move(x, 2.0F * (1.0F - 0.42F * k * k) * grow, -k * k * 0.9F + 1.0F * grow);
            v.billboard(SPARK.get(Element.WATER), (int) (age + i) % 4, 0.22F, 0, W, grow, false);
            v.pop();
        }
    }

    // ------------------------------------------------------------------ impactos

    private static void impact(Vfx v, ArcaneEntity e, float age) {
        Element el = e.getElement();
        if (age < 1.5F) {
            MagicShake.add(e.getX(), e.getY(), e.getZ(), 0.35F);
        }
        float fade = clamp01((ArcaneEntity.Kind.IMPACT.life - age) / 4.0F);
        halo(v, el, 2.0F * out(age / 3.0F), clamp01(1.0F - age / 9.0F));
        switch (el) {
            case ARCANE -> {
                if (age < 12) {
                    v.billboard(STAR.get(el), (int) (age * 8.0F / 12.0F), 1.8F, 0, W, 1.0F, false);
                }
                v.push();
                v.billboard(CIRCLE.get(el), 0, 1.1F * out(age / 6.0F), age * 10.0F, W, 0.8F * fade, false);
                v.pop();
                sparks(v, el, 12, age, 16, 2.0F, 0.4F, 11);
            }
            case FIRE -> {
                if (age < 14) {
                    v.billboard(BURST, (int) (age * 10.0F / 14.0F), 2.3F, 0, W, 1.0F, false);
                }
                for (int i = 0; i < 5; i++) {
                    if (age < 4) {
                        break;
                    }
                    v.push();
                    v.move((rand(i, 5) - 0.5F) * 2.0F, (age - 4) * 0.08F + rand(i, 6), (rand(i, 7) - 0.5F) * 2.0F);
                    v.billboard(SMOKE, (int) ((age - 4) * 0.6F), 0.8F, 0, W, 0.85F * fade, false);
                    v.pop();
                }
                sparks(v, el, 16, age, 16, 2.6F, 1.6F, 21);
            }
            case ICE -> {
                if (age < 14) {
                    v.billboard(FROST, (int) (age * 8.0F / 14.0F), 1.5F, 0, W, 1.0F, false);
                }
                for (int i = 0; i < 7; i++) {
                    v.push();
                    v.yaw(i * 51.4F);
                    v.pitch(30.0F + rand(i, 8) * 110.0F);
                    v.move(0, out(age / 6.0F) * 0.5F, 0);
                    v.crystal(CRYSTAL, 0.11F * fade, 0.75F * out(age / 3.0F) * fade, W, fade);
                    v.pop();
                }
                sparks(v, el, 10, age, 16, 1.8F, 0.9F, 31);
            }
            case WIND -> {
                for (int i = 0; i < 3; i++) {
                    v.push();
                    v.billboard(CRESCENT, (int) age + i, 1.5F * out(age / 7.0F), i * 120.0F + age * 26.0F, W, fade, false);
                    v.pop();
                }
                v.band(STREAK, 0, 0.3F + 1.8F * out(age / 8.0F), 0.2F + 1.5F * out(age / 8.0F), -0.25F, 0.25F, 4.0F,
                        age * 0.25F, W, fade, false);
                sparks(v, el, 8, age, 12, 2.2F, 0.0F, 41);
            }
            case WATER -> {
                if (age < 14) {
                    v.billboard(SPLASH, (int) (age * 8.0F / 14.0F), 1.7F, 0, W, 1.0F, false);
                }
                v.floor(CIRCLE.get(el), 0, 0.4F + 1.8F * out(age / 9.0F), age * 3.0F, W, 0.7F * fade, false);
                sparks(v, el, 14, age, 16, 1.9F, 1.8F, 51);
            }
        }
    }

    /** El estallido del meteoro. */
    private static void blast(Vfx v, ArcaneEntity e, float age) {
        float life = ArcaneEntity.Kind.BLAST.life;
        if (age < 6.0F) {
            MagicShake.add(e.getX(), e.getY(), e.getZ(), 2.2F);
        }
        float fade = clamp01((life - age) / 10.0F);
        float wave = out(age / 12.0F);
        v.push();
        v.move(0, 0.08D, 0);
        v.floor(CIRCLE.get(Element.FIRE), 0, 2.0F + 4.0F * wave, age * 2.0F, W, fade, false);
        v.floor(HALO.get(Element.FIRE), 0, 9.0F * wave, 0, W, fade, true);
        v.pop();
        v.band(RIBBON, 0, 1.0F + 6.5F * wave, 0.8F + 6.0F * wave, 0.0F, 0.4F * fade, 8.0F, age * 0.2F, 0xFFA040, fade, false);
        v.band(RIBBON, 0, 0.6F + 4.0F * wave, 0.4F + 3.2F * wave, 0.0F, 0.9F * fade, 5.0F, -age * 0.3F, 0xFF6020, 0.8F * fade, false);
        v.push();
        v.move(0, 1.4D, 0);
        halo(v, Element.FIRE, 4.2F * out(age / 3.0F), clamp01(1.0F - age / 12.0F));
        if (age < 15) {
            v.billboard(BURST, (int) (age * 10.0F / 15.0F), 3.2F, 0, W, 1.0F, false);
        }
        sparks(v, Element.FIRE, 30, age, 24, 6.5F, 3.5F, 61);
        v.pop();
        for (int i = 0; i < 9; i++) {
            float t = age - 2.0F - i * 0.9F;
            if (t <= 0 || t >= 14) {
                continue;
            }
            float a2 = i * 2.4F;
            float d = 1.4F + 2.4F * rand(i, 40);
            v.push();
            v.move(Mth.cos(a2) * d, 0.5F + 2.2F * rand(i, 41), Mth.sin(a2) * d);
            v.billboard(BURST, (int) (t * 10.0F / 14.0F), 1.4F + 0.7F * rand(i, 42), i * 40.0F, W, 1.0F, false);
            v.pop();
        }
        for (int i = 0; i < 16; i++) {      // llamas que quedan ardiendo
            float a = i * 0.39F;
            float d = 1.4F + 2.8F * rand(i, 9);
            v.push();
            v.move(Mth.cos(a) * d * wave, 0, Mth.sin(a) * d * wave);
            float h = (1.1F + rand(i, 10)) * envelope(age - 3, life - 3, 4, 10);
            v.standing(FLAME, (int) age + i, h * 0.4F, h, W, 1.0F, false);
            v.pop();
        }
        for (int i = 0; i < 10; i++) {      // pedazos de roca
            float a = rand(i, 12) * Mth.TWO_PI;
            float d = (2.0F + 3.5F * rand(i, 13)) * clamp01(age / 20.0F);
            float t = clamp01(age / 20.0F);
            v.push();
            v.move(Mth.cos(a) * d, Math.max(0.0F, 4.5F * t * (1 - t) * (0.6F + rand(i, 14))), Mth.sin(a) * d);
            v.yaw(age * 30.0F + i * 40.0F);
            v.pitch(age * 21.0F);
            v.rock(ROCK, 0.22F * fade, W);
            v.pop();
        }
        for (int i = 0; i < 8; i++) {       // columna de humo
            float t = age - 6 - i;
            if (t <= 0) {
                continue;
            }
            v.push();
            v.move((rand(i, 15) - 0.5F) * 2.6F, 0.8F + t * 0.14F + i * 0.35F, (rand(i, 16) - 0.5F) * 2.6F);
            v.billboard(SMOKE, (int) (t * 0.33F), 1.5F, 0, W, 0.8F * fade, false);
            v.pop();
        }
    }

    // ------------------------------------------------------------------ paso y tormenta

    /** Columna de cintas que se cierra donde desaparece o aparece el mago. */
    private static void warp(Vfx v, float age) {
        float life = ArcaneEntity.Kind.WARP.life;
        float fade = clamp01((life - age) / 5.0F);
        float t = clamp01(age / life);
        Element el = Element.ARCANE;
        v.push();
        v.move(0, 0.06D, 0);
        v.floor(CIRCLE.get(el), 0, 1.5F * out(age / 3.0F), age * 14.0F, W, fade, false);
        v.floor(HALO.get(el), 0, 2.2F, 0, W, fade, true);
        v.pop();
        for (int i = 0; i < 3; i++) {
            float r = 0.95F * (1.0F - out(t)) + 0.15F + i * 0.08F;
            float y = i * 0.55F + age * 0.11F;
            v.band(RIBBON, 0, r, r * 0.8F, y, y + 0.55F * fade, 2.0F, age * 0.4F + i * 0.3F, 0xC4FFF4, fade, false);
        }
        v.push();
        v.move(0, 1.0D, 0);
        if (age < 8) {
            v.billboard(STAR.get(el), (int) age, 1.3F, 0, W, 1.0F, false);
        }
        sparks(v, el, 12, age, life, 1.6F, -1.2F, 91);
        v.pop();
    }

    /** La ventisca: un círculo abajo marca el área y otro arriba del que caen los cristales. */
    private static void storm(Vfx v, float age) {
        float grow = envelope(age, ArcaneEntity.Kind.STORM.life, 10.0F, 14.0F);
        Element el = Element.ICE;
        v.push();
        v.move(0, 0.06D, 0);
        v.floor(CIRCLE.get(el), 0, 6.3F * grow, age * 1.5F, W, 0.85F * grow, false);
        v.floor(HALO.get(el), 0, 7.5F * grow, 0, W, 0.6F * grow, true);
        v.pop();
        v.push();
        v.move(2.5D, 9.2D, 1.0D);
        v.floor(CIRCLE.get(el), 0, 5.5F * grow, -age * 5.0F, W, grow, false);
        v.floor(CIRCLE.get(el), 0, 2.8F * grow, age * 11.0F, W, grow, false);
        v.floor(HALO.get(el), 0, 7.0F * grow, 0, W, 0.8F * grow, true);
        v.pop();
        for (int i = 0; i < 70; i++) {
            float fall = (age * (0.035F + 0.02F * rand(i, 44)) + rand(i, 45)) % 1.0F;
            float a = i * 2.4F + age * 0.02F;
            float d = 6.0F * Mth.sqrt(rand(i, 46));
            v.push();
            v.move(Mth.cos(a) * d + 2.5F * (1 - fall), 9.0F * (1 - fall), Mth.sin(a) * d + 1.0F * (1 - fall));
            v.billboard(FLAKE, i, 0.11F, age * 9.0F + i * 30.0F, W, grow, false);
            v.pop();
        }
    }

    // ------------------------------------------------------------------ arcano de área

    private static void nova(Vfx v, float age) {
        float life = ArcaneEntity.Kind.NOVA.life;
        if (age > life) {
            return;
        }
        float t = out(age / 10.0F);
        float fade = clamp01((life - age) / 6.0F);
        Element el = Element.ARCANE;
        v.push();
        v.move(0, 0.08D, 0);
        v.floor(CIRCLE.get(el), 0, 0.6F + 3.9F * t, age * 7.0F, W, fade, false);
        v.floor(HALO.get(el), 0, 0.8F + 5.0F * t, 0, W, fade, true);
        v.pop();
        v.band(RIBBON, 0, 0.5F + 4.2F * t, 0.3F + 3.8F * t, 0.0F, 0.45F * fade, 7.0F, age * 0.2F, 0x8AF0E4, fade, false);
        for (int i = 0; i < 10; i++) {      // puntas de maná que brotan en el borde
            float up = spring((age - 2 - (i % 3)) / 5.0F) * fade;
            v.push();
            v.yaw(i * 36.0F);
            v.move(0, 0, 3.0D);
            v.pitch(22.0F);
            v.crystal(CRYSTAL, 0.16F * fade, 1.2F * up, 0x58D8D0, fade);
            v.pop();
        }
        v.push();
        v.move(0, 1.0D, 0);
        halo(v, el, 2.2F * t, fade * (1.0F - t * 0.6F));
        sparks(v, el, 16, age, life, 3.6F, -0.6F, 71);
        v.pop();
    }

    // ------------------------------------------------------------------ fuego de área

    private static void flameRing(Vfx v, ArcaneEntity e, float age) {
        float life = ArcaneEntity.Kind.FLAME_RING.life;
        float fade = clamp01((life - age) / 12.0F);
        float erupt = age - 6.0F;
        if (erupt > 0 && erupt < 2) {
            MagicShake.add(e.getX(), e.getY(), e.getZ(), 0.5F);
        }
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(CIRCLE.get(Element.FIRE), 0, 3.6F * out(age / 6.0F), age * 2.5F, W, 0.95F * fade, false);
        v.floor(HALO.get(Element.FIRE), 0, 5.0F * out(age / 6.0F), 0, W, (0.75F + 0.2F * Mth.sin(age * 0.7F)) * fade, true);
        v.pop();
        if (erupt <= 0) {
            return;
        }
        float grow = spring(erupt / 7.0F) * fade;
        for (int ring = 0; ring < 2; ring++) {
            int count = ring == 0 ? 24 : 11;
            float radius = ring == 0 ? 3.3F : 1.5F;
            for (int i = 0; i < count; i++) {
                float a = i * Mth.TWO_PI / count + (ring == 0 ? age * 0.02F : -age * 0.035F);
                float h = (ring == 0 ? 1.5F + 0.7F * rand(i, 17) : 0.8F + 0.5F * rand(i, 18)) * grow
                        * (0.9F + 0.15F * Mth.sin(age * 0.5F + i * 2.1F));
                v.push();
                v.move(Mth.cos(a) * radius, 0, Mth.sin(a) * radius);
                v.standing(FLAME, (int) age + i * 3, h * 0.36F, h, W, 1.0F, false);
                v.pop();
            }
        }
        v.band(RIBBON, 0, 3.45F, 3.2F, 0.05F, 0.55F * grow, 6.0F, age * 0.18F, 0xFFB040, 0.9F * fade, false);
        for (int i = 0; i < 18; i++) {
            float rise = (age * 0.05F + rand(i, 19)) % 1.0F;
            float a = i * 2.4F;
            float d = 3.2F * Mth.sqrt(rand(i, 20));
            v.push();
            v.move(Mth.cos(a) * d, rise * 2.8F, Mth.sin(a) * d);
            v.billboard(SPARK.get(Element.FIRE), (int) (rise * 3.99F), 0.17F, 0, W, fade, false);
            v.pop();
        }
    }

    private static void mark(Vfx v, float age) {
        float fade = envelope(age, ArcaneEntity.Kind.MARK.life, 4.0F, 6.0F);
        float t = clamp01(age / 30.0F);
        v.push();                                    // el portal en el cielo, de donde baja la roca
        v.move(-3.6D, 9.0D, -2.16D);
        v.aim(-59.0F, 0.0F);               // perpendicular a la caída
        v.pitch(-25.0F);
        float sky = out(age / 8.0F) * clamp01((24.0F - age) / 6.0F);
        v.floor(CIRCLE.get(Element.FIRE), 0, 2.8F * sky, age * 9.0F, W, sky, false);
        v.floor(HALO.get(Element.FIRE), 0, 4.0F * sky, 0, W, sky, true);
        v.pop();
        v.move(0, 0.07D, 0);
        v.floor(CIRCLE.get(Element.FIRE), 0, 5.0F * out(age / 7.0F), age * 3.0F, W, fade, false);
        v.floor(CIRCLE.get(Element.FIRE), 0, 5.0F * (1.0F - 0.7F * t), -age * 8.0F, 0xFFD080, 0.85F * fade, false);
        v.floor(HALO.get(Element.FIRE), 0, 7.0F * out(age / 7.0F), 0, W, fade * (0.6F + 0.4F * t), true);
        v.band(RIBBON, 0, 5.0F, 5.0F, 0.0F, 0.25F + 0.3F * t, 8.0F, age * 0.25F, 0xFF8030, 0.7F * fade, false);
        for (int i = 0; i < 14; i++) {
            float rise = (age * 0.09F + rand(i, 22)) % 1.0F;
            float a = i * 2.4F;
            v.push();
            v.move(Mth.cos(a) * 4.5F * rand(i, 23), rise * 2.5F * t, Mth.sin(a) * 4.5F * rand(i, 23));
            v.billboard(SPARK.get(Element.FIRE), (int) (rise * 3.99F), 0.2F, 0, W, fade, false);
            v.pop();
        }
    }

    private static void meteor(Vfx v, ArcaneEntity e, float age) {
        Vec3 dir = e.getDeltaMovement();
        dir = dir.lengthSqr() < 1.0E-4D ? new Vec3(0.31D, -0.93D, 0.19D) : dir.normalize();
        float grow = out(age / 6.0F);
        halo(v, Element.FIRE, 2.4F * grow, 0.7F);
        // cola hacia atrás
        v.push();
        v.aim((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F, (float) (-Math.asin(dir.y) * Mth.RAD_TO_DEG));
        v.tail(TAIL_FIRE, (int) age, 8.0F * grow, 1.7F * grow, W, 1.0F, false);
        v.pop();
        v.push();
        v.yaw(age * 13.0F);
        v.pitch(age * 19.0F);
        v.rock(ROCK, 1.25F * grow, W);
        v.pop();
        for (int i = 0; i < 9; i++) {
            float k = (age * 0.11F + i / 9.0F) % 1.0F;
            v.push();
            v.move(-dir.x * k * 6.0D + (rand(i, 24) - 0.5F) * 1.8F * k, -dir.y * k * 6.0D + (rand(i, 25) - 0.5F),
                    -dir.z * k * 6.0D + (rand(i, 26) - 0.5F) * 1.8F * k);
            if (i % 3 == 0) {
                v.billboard(SMOKE, (int) (k * 7.0F), 0.9F, 0, W, 0.8F * (1 - k), false);
            } else {
                v.billboard(SPARK.get(Element.FIRE), (int) (k * 3.99F), 0.35F, 0, W, 1.0F, false);
            }
            v.pop();
        }
        v.billboard(ORB.get(Element.FIRE), (int) age, 2.2F * grow, age * 11.0F, W, 0.55F, true);
    }

    // ------------------------------------------------------------------ hielo

    private static void iceSpikes(Vfx v, ArcaneEntity e, float age) {
        float life = ArcaneEntity.Kind.ICE_SPIKES.life;
        float fade = clamp01((life - age) / 7.0F);
        if (age < 2) {
            MagicShake.add(e.getX(), e.getY(), e.getZ(), 0.8F);
        }
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(CIRCLE.get(Element.ICE), 0, 3.3F * out(age / 4.0F), age * 1.0F, W, fade, false);
        v.floor(HALO.get(Element.ICE), 0, 4.4F * out(age / 4.0F), 0, W, fade, true);
        if (age < 14) {
            v.move(0, 0.02D, 0);
            v.floor(FROST, (int) (age * 8.0F / 14.0F), 4.0F, 0, W, 1.0F, false);
        }
        v.pop();
        for (int i = 0; i < 26; i++) {
            boolean inner = i < 7;
            int ring = inner ? 7 : 19;
            float radius = inner ? 1.15F : 2.3F + 0.45F * rand(i, 27);
            float delay = inner ? 2.0F : rand(i, 28) * 2.0F;
            float length = (inner ? 2.3F + 0.7F * rand(i, 29) : 0.9F + 1.0F * rand(i, 30)) * spring((age - delay) / 4.0F);
            if (length <= 0.02F) {
                continue;
            }
            v.push();
            v.yaw(i * 360.0F / ring + rand(i, 31) * 14.0F);
            v.move(0, fade * 0.0F - (1.0F - fade) * 1.2F, radius);
            v.pitch(inner ? -14.0F : 18.0F + 16.0F * rand(i, 32));
            v.yaw(rand(i, 33) * 60.0F);
            v.crystal(CRYSTAL, inner ? 0.3F : 0.19F, length, i % 3 == 0 ? 0xFFFFFF : 0xD0EEFF, 0.93F);
            v.pop();
        }
        for (int i = 0; i < 16; i++) {
            float k = (age * 0.04F + rand(i, 34)) % 1.0F;
            float a = i * 2.4F + age * 0.03F;
            v.push();
            v.move(Mth.cos(a) * 3.0F * rand(i, 35), k * 2.4F, Mth.sin(a) * 3.0F * rand(i, 35));
            v.billboard(FLAKE, i, 0.14F, age * 8.0F, W, fade, false);
            v.pop();
        }
    }

    private static void iceFall(Vfx v, ArcaneEntity e, float age) {
        halo(v, Element.ICE, 0.45F, 0.55F);
        v.yaw(e.getId() * 53.0F);
        v.roll(-15.0F);
        v.push();
        v.pitch(180.0F);
        v.move(0, -0.7D, 0);
        v.crystal(CRYSTAL, 0.16F, 1.15F, W, 0.95F);
        v.pop();
        v.push();
        v.pitch(-90.0F);
        v.tail(TAIL_ICE, (int) age, 1.8F, 0.16F, W, 0.7F, false);
        v.pop();
    }

    // ------------------------------------------------------------------ viento

    private static void gust(Vfx v, float age) {
        float life = ArcaneEntity.Kind.GUST.life;
        float fade = envelope(age, life, 2.0F, 6.0F);
        v.push();
        v.move(0, 0.07D, 0);
        v.floor(CIRCLE.get(Element.WIND), 0, 1.0F + 2.6F * out(age / 9.0F), -age * 16.0F, W, fade, false);
        v.pop();
        for (int i = 0; i < 5; i++) {
            float y = i * 0.55F + age * 0.26F;
            float r = 0.8F + 0.3F * i + age * 0.07F;
            v.band(STREAK, 0, r, r * 1.15F, y, y + 0.45F, 3.0F, age * (0.3F + i * 0.05F) + i * 0.37F, W, fade, false);
        }
        for (int i = 0; i < 4; i++) {
            v.push();
            v.yaw(i * 90.0F + age * 30.0F);
            v.move(0, 0.4F + age * 0.3F + i * 0.25F, 1.3D);
            v.panel(CRESCENT, (int) age + i, 0.9F, W, fade, false);
            v.pop();
        }
        sparks(v, Element.WIND, 12, age, life, 2.6F, -2.5F, 81);
    }

    private static void tornado(Vfx v, float age) {
        float life = ArcaneEntity.Kind.TORNADO.life;
        float grow = envelope(age, life, 12.0F, 12.0F);
        v.push();
        v.move(0, 0.06D, 0);
        v.floor(CIRCLE.get(Element.WIND), 0, 3.0F * grow, age * 20.0F, W, 0.8F * grow, false);
        v.pop();
        for (int layer = 0; layer < 13; layer++) {
            float h = layer / 12.0F;
            float r = (0.3F + 2.0F * h * h + 0.35F * h) * grow;
            float sway = 0.35F * Mth.sin(age * 0.18F + layer * 0.45F) * h;
            float y = layer * 0.42F * grow;
            v.push();
            v.move(sway, 0, sway * 0.6F);
            v.band(STREAK, 0, r * 0.85F, r, y, y + 0.62F, 2.0F, age * (0.55F - 0.2F * h) + layer * 0.29F, W,
                    (layer % 2 == 0 ? 0.95F : 0.7F) * grow, false);
            v.pop();
        }
        for (int i = 0; i < 9; i++) {
            float h = (age * 0.025F + i / 9.0F) % 1.0F;
            float r = (0.6F + 2.4F * h) * grow;
            float a = age * 0.45F + i * 0.7F;
            v.push();
            v.move(Mth.cos(a) * r, h * 5.0F, Mth.sin(a) * r);
            if (i % 3 == 0) {
                v.yaw(age * 25.0F);
                v.pitch(age * 17.0F);
                v.rock(ROCK, 0.17F * grow, 0x9A9080);
            } else {
                v.billboard(CRESCENT, (int) age + i, 0.7F * grow, age * 35.0F + i * 80.0F, W, grow, false);
            }
            v.pop();
        }
    }

    // ------------------------------------------------------------------ agua

    private static void bubble(Vfx v, float age) {
        float life = ArcaneEntity.Kind.BUBBLE.life;
        float grow = envelope(age, life, 8.0F, 10.0F);
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(CIRCLE.get(Element.WATER), 0, 2.2F * out(age / 7.0F), age * 2.0F, W, 0.9F * grow, false);
        v.pop();
        v.move(0, 1.0D, 0);
        for (int ring = 0; ring < 3; ring++) {
            v.push();
            v.yaw(age * 4.0F + ring * 60.0F);
            v.pitch(ring * 50.0F - 45.0F);
            float r = (1.25F + 0.08F * Mth.sin(age * 0.3F + ring)) * grow;
            v.band(WATER, (int) age + ring * 2, r, r, -0.13F, 0.13F, 6.0F, age * (0.09F + ring * 0.02F), W, 0.85F * grow, false);
            v.pop();
        }
        halo(v, Element.WATER, 1.7F * grow, 0.55F);
        for (int i = 0; i < 9; i++) {
            float rise = (age * 0.035F + rand(i, 36)) % 1.0F;
            float a = i * 2.4F + age * 0.06F;
            v.push();
            v.move(Mth.cos(a) * 1.1F, -1.0F + rise * 2.4F, Mth.sin(a) * 1.1F);
            v.billboard(ORB.get(Element.WATER), (int) age + i, 0.13F, 0, W, grow * (1 - rise * 0.5F), false);
            v.pop();
        }
    }

    private static void whirlpool(Vfx v, float age) {
        float life = ArcaneEntity.Kind.WHIRLPOOL.life;
        float grow = envelope(age, life, 12.0F, 12.0F);
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(CIRCLE.get(Element.WATER), 0, 4.8F * grow, age * 6.0F, W, grow, false);
        v.pop();
        for (int arm = 0; arm < 4; arm++) {
            int parts = 14;
            float base = arm * Mth.HALF_PI + age * 0.17F;
            for (int i = 0; i < parts; i++) {
                float k0 = i / (float) parts;
                float k1 = (i + 1) / (float) parts;
                float r0 = (0.3F + 4.2F * k0) * grow;
                float r1 = (0.3F + 4.2F * k1) * grow;
                float a0 = base + k0 * 3.6F;
                float a1 = base + k1 * 3.6F;
                float h0 = (0.15F + 0.75F * Mth.sin(k0 * Mth.PI)) * grow;
                float h1 = (0.15F + 0.75F * Mth.sin(k1 * Mth.PI)) * grow;
                v.quad(WATER, (int) age + arm, new float[]{Mth.cos(a0) * r0, h0, Mth.sin(a0) * r0},
                        new float[]{Mth.cos(a1) * r1, h1, Mth.sin(a1) * r1},
                        new float[]{Mth.cos(a1) * r1, 0, Mth.sin(a1) * r1},
                        new float[]{Mth.cos(a0) * r0, 0, Mth.sin(a0) * r0}, i * 0.4F - age * 0.06F, 0,
                        (i + 1) * 0.4F - age * 0.06F, 1, W, 0.9F, false);
            }
        }
        v.band(RIBBON, 0, 1.4F * grow, 1.9F * grow, 0.2F, 1.1F, 3.0F, age * 0.45F, 0x9FE0FF, 0.8F * grow, false);
        for (int i = 0; i < 6; i++) {
            float a = i * 1.047F - age * 0.05F;
            v.push();
            v.move(Mth.cos(a) * 3.0F * grow, 0.45F, Mth.sin(a) * 3.0F * grow);
            v.billboard(SPLASH, (int) (age * 0.6F + i * 3) % 8, 0.6F, 0, W, grow, false);
            v.pop();
        }
    }
}
