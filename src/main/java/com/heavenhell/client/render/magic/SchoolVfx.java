package com.heavenhell.client.render.magic;

import com.heavenhell.entity.ArcaneEntity.Element;
import com.heavenhell.entity.AuraSlashEntity;
import com.heavenhell.entity.SpellBoltEntity;
import com.heavenhell.entity.SpellFormEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.List;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Las piezas que comparten todas las escuelas (sagrada, abisal, almas, sangre y acero): cortes, proyectiles, formas
 * sobre el terreno y destellos sueltos. Todo con sprites propios; cada escuela tiene su paleta y su figura.
 */
public final class SchoolVfx {

    private static final Map<Element, Vfx.Sheet> CIRCLE = sheets("circle_", 1);
    private static final Map<Element, Vfx.Sheet> HALO = sheets("halo_", 1);
    private static final Map<Element, Vfx.Sheet> SPARK = sheets("spark_", 4);
    private static final Map<Element, Vfx.Sheet> STAR = sheets("star_", 8);
    private static final Map<Element, Vfx.Sheet> ORB = sheets("orb_", 8);
    private static final Map<Element, Vfx.Sheet> FLAME = school("flame_", 8);
    private static final Map<Element, Vfx.Sheet> BURST = school("burst_", 10);
    private static final Map<Element, Vfx.Sheet> TAIL = school("tail_", 8);
    private static final Map<Element, Vfx.Sheet> SLASH = school("slash_", 6);
    private static final Map<Element, Vfx.Sheet> PILLAR = school("pillar_", 8);
    private static final Map<Element, Vfx.Sheet> LINK = school("link_", 1);
    private static final Map<Element, Vfx.Sheet> TRAIL = school("trail_", 4);
    private static final Vfx.Sheet RIBBON = Vfx.Sheet.of("streak_white", 1);
    private static final Vfx.Sheet SOLID = Vfx.Sheet.of("solid", 1);
    private static final Vfx.Sheet SHARD = Vfx.Sheet.of("crystal_white", 1);
    private static final Vfx.Sheet TALISMAN = Vfx.Sheet.of("talisman", 1);
    private static final Vfx.Sheet FEATHER = Vfx.Sheet.of("feather_abyss", 1);
    private static final Vfx.Sheet CHEVRON = Vfx.Sheet.of("chevron_abyss", 1);
    private static final Vfx.Sheet CRACK = Vfx.Sheet.of("crack_abyss", 1);
    private static final Vfx.Sheet DISC = Vfx.Sheet.of("disc_abyss", 1);

    private static final int W = Vfx.WHITE;

    private SchoolVfx() {
    }

    private static Map<Element, Vfx.Sheet> sheets(String prefix, int frames) {
        Map<Element, Vfx.Sheet> map = new EnumMap<>(Element.class);
        for (Element e : Element.values()) {
            map.put(e, Vfx.Sheet.of(prefix + e.name().toLowerCase(Locale.ROOT), frames));
        }
        return map;
    }

    private static Map<Element, Vfx.Sheet> school(String prefix, int frames) {
        Map<Element, Vfx.Sheet> map = new EnumMap<>(Element.class);
        for (Element e : Element.values()) {
            map.put(e, Vfx.Sheet.of(prefix + e.name().toLowerCase(Locale.ROOT), frames));
        }
        return map;
    }

    /** Color principal de la escuela, para cintas y filos teñidos. */
    private static int tint(Element el) {
        return switch (el) {
            case HOLY -> 0xFFD85A;
            case UMBRA -> 0xC02C7C;
            case SOUL -> 0x35D09A;
            case BLOOD -> 0xD01828;
            case ABYSS -> 0x8A58F0;
            case AURA -> 0xFFAA48;
            case LIGHTNING -> 0x4FD8FF;
            case FIRE -> 0xFF6A18;
            case WIND -> 0x8AE8B8;
            case ICE -> 0x9AE0FF;
            case WATER -> 0x2EA0EA;
            case ARCANE -> 0x58E0D8;
            default -> 0xA8D0F0;
        };
    }

    /** Las formas y los efectos sueltos usan su propia numeración de escuelas. */
    private static Element formSchool(int school) {
        return school == SpellFormEntity.HOLY ? Element.HOLY : school == SpellFormEntity.SOUL ? Element.SOUL : Element.UMBRA;
    }

    // ------------------------------------------------------------------ utilidades

    private static float clamp01(float x) {
        return Mth.clamp(x, 0.0F, 1.0F);
    }

    private static float out(float x) {
        float k = 1.0F - clamp01(x);
        return 1.0F - k * k * k;
    }

    private static float rand(int i, int salt) {
        float s = Mth.sin(i * 12.9898F + salt * 78.233F) * 43758.547F;
        return s - Mth.floor(s);
    }

    private static void sparks(Vfx v, Element el, int count, float age, float life, float reach, float gravity, int salt) {
        float t = clamp01(age / life);
        if (t >= 1.0F) {
            return;
        }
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

    /** Chispas que llegan de todas partes al origen. */
    private static void inward(Vfx v, Element el, int count, float age, float reach, float size, int salt) {
        for (int i = 0; i < count; i++) {
            float k = 1.0F - (age * 0.09F + rand(i, salt)) % 1.0F;
            float a = rand(i, salt + 1) * Mth.TWO_PI + age * 0.12F;
            float h = rand(i, salt + 2) * 2.0F - 1.0F;
            v.push();
            v.move(Mth.cos(a) * reach * k, h * reach * k * 0.6F, Mth.sin(a) * reach * k);
            v.billboard(SPARK.get(el), (int) (k * 3.99F), size, 0, W, 1.0F, false);
            v.pop();
        }
    }

    /** Segmento de cinta entre dos puntos, en dos planos cruzados. */
    private static void ribbon(Vfx v, Vfx.Sheet sheet, int frame, Vec3 a, Vec3 b, float half, float u0, float u1,
                               int color, float alpha, boolean glow) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-6D) {
            return;
        }
        dir = dir.normalize();
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.9D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        for (Vec3 n : new Vec3[]{side, up}) {
            Vec3 o = n.scale(half);
            v.quad(sheet, frame, p(a.add(o)), p(b.add(o)), p(b.subtract(o)), p(a.subtract(o)), u0, 0, u1, 1, color, alpha, glow);
        }
    }

    private static float[] p(Vec3 v) {
        return new float[]{(float) v.x, (float) v.y, (float) v.z};
    }

    // ------------------------------------------------------------------ estallido

    /** Estallido de escuela centrado en el origen. */
    private static void burst(Vfx v, Element el, float age, float life, float radius, int salt) {
        float frames = Math.min(life, 16.0F);
        if (age < 6) {
            v.billboard(STAR.get(el), (int) (age * 8.0F / 6.0F), Math.min(1.5F, radius * 1.15F), 0, W, 1.0F, false);
        }
        v.billboard(HALO.get(el), 0, radius * 1.3F * out(age / 3.0F), 0, W, clamp01(1.0F - age / frames), true);
        if (radius <= 2.2F) {
            if (age < frames) {
                v.billboard(BURST.get(el), (int) (age * 10.0F / frames), radius * 0.9F, rand(salt, 2) * 360.0F, W, 1.0F, false);
            }
        } else {    // los grandes son varios estallidos medianos escalonados: el píxel no se agranda
            for (int i = 0; i < 9; i++) {
                float t = age - rand(i, salt) * 5.0F;
                if (t < 0 || t >= frames) {
                    continue;
                }
                float a = i * 0.7F + rand(i, salt + 1);
                float d = i == 0 ? 0.0F : radius * (0.35F + 0.4F * rand(i, salt + 3));
                v.push();
                v.move(Mth.cos(a) * d, (rand(i, salt + 4) - 0.35F) * radius * 0.6F, Mth.sin(a) * d);
                v.billboard(BURST.get(el), (int) (t * 10.0F / frames), Math.min(1.05F, radius * 0.3F), i * 57.0F, W, 1.0F, false);
                v.pop();
            }
        }
        sparks(v, el, Math.min(26, 8 + (int) (radius * 5.0F)), age, frames, radius * 1.3F, 0.5F, salt + 5);
    }

    // ------------------------------------------------------------------ formas (SpellFormEntity)

    public static void form(SpellFormEntity e, float pt, PoseStack pose, MultiBufferSource buffers, Quaternionf facing,
                            Camera camera) {
        Vfx v = new Vfx(pose, buffers, facing, camera);
        Element el = formSchool(e.getSchool());
        float age = e.tickCount + pt;
        float life = e.getLife();
        float size = e.getSize();
        float fade = clamp01((life - age) / 6.0F);
        switch (e.getKind()) {
            case SpellFormEntity.FLAME -> column(v, el, age, size, e.getHeight2(), fade, e.getId());
            case SpellFormEntity.CIRCLE -> {
                float grow = out(age / 6.0F);
                v.push();
                v.move(0, 0.06D, 0);
                v.floor(CIRCLE.get(el), 0, size * grow, age * 2.2F, W, fade, false);
                v.move(0, 0.01D, 0);
                v.floor(CIRCLE.get(el), 0, size * 0.55F * grow, -age * 4.0F, W, 0.8F * fade, false);
                v.floor(HALO.get(el), 0, size * 1.25F * grow, 0, W, (0.55F + 0.2F * Mth.sin(age * 0.4F)) * fade, true);
                v.pop();
                int motes = Math.min(18, (int) (size * 4.0F));
                for (int i = 0; i < motes; i++) {
                    float rise = (age * 0.05F + rand(i, 7)) % 1.0F;
                    float a = i * Mth.TWO_PI / motes + age * 0.02F;
                    v.push();
                    v.move(Mth.cos(a) * size * 0.9F * grow, rise * 1.5F, Mth.sin(a) * size * 0.9F * grow);
                    v.billboard(SPARK.get(el), (int) (rise * 3.99F), 0.15F, 0, W, fade, false);
                    v.pop();
                }
            }
            case SpellFormEntity.RINGS -> {
                float height = Math.max(1.0F, e.getHeight2());
                for (int i = 0; i < 3; i++) {
                    float k = (age * 0.06F + i / 3.0F) % 1.0F;
                    float r = size * (1.15F - 0.3F * k);
                    float a = fade * Mth.sin(k * Mth.PI);
                    v.band(RIBBON, 0, r, r, k * height, k * height + 0.16F, 3.0F, age * 0.09F + i, tint(el), a, false);
                    v.push();
                    float ang = age * 0.3F + i * 2.1F;
                    v.move(Mth.cos(ang) * r, k * height + 0.08F, Mth.sin(ang) * r);
                    v.billboard(SPARK.get(el), (int) age + i, 0.22F, 0, W, fade, false);
                    v.pop();
                }
                v.push();
                v.move(0, 0.05D, 0);
                v.floor(CIRCLE.get(el), 0, size * 1.1F * out(age / 5.0F), age * 6.0F, W, 0.9F * fade, false);
                v.pop();
            }
            case SpellFormEntity.BLAST -> {
                burst(v, el, age, life, size, e.getId());
                if (size >= 1.4F) {
                    float wave = out(age / 8.0F);
                    v.push();
                    v.move(0, -Math.min(0.9D, size * 0.4D), 0);
                    v.floor(CIRCLE.get(el), 0, size * 1.5F * wave, age * 3.0F, W, fade * (1.0F - 0.4F * wave), false);
                    v.pop();
                }
            }
            case SpellFormEntity.TETHER -> tether(v, el, e, age, pt, fade);
            case SpellFormEntity.CHAIN -> chain(v, el, e, age, life, pt);
            default -> {
            }
        }
    }

    /** Columna que brota del suelo: hilos de luz que suben, lenguas al pie y el disco que la enmarca. */
    private static void column(Vfx v, Element el, float age, float radius, float height, float fade, int salt) {
        float grow = out(age / 4.0F);
        boolean holy = el == Element.HOLY;
        float h = height * grow;
        float bottom = 0.0F;
        if (holy && height >= 5.0F) {   // la luz alta no brota: cae del cielo
            h = height;
            bottom = height * (1.0F - grow);
        }
        float scroll = age * 0.02F;
        float around = Math.max(1.0F, Math.round(Mth.TWO_PI * radius / 1.5F));   // el píxel mide lo mismo en toda columna
        if (radius <= 1.3F) {
            v.band(PILLAR.get(el), (int) age, radius * 0.9F, radius * 0.7F, bottom, h, around, scroll, W, fade * 0.9F, false);
            if (holy) {
                v.band(RIBBON, 0, radius * 0.16F, radius * 0.16F, bottom, h * 1.1F, 1.0F, age * 0.2F, 0xFFF4C8, fade * 0.8F, true);
            }
        }
        // hebras sueltas repartidas dentro del disco, cada una a su ritmo
        int rays = Mth.clamp((int) (radius * radius * 3.0F) + 4, 5, 22);
        for (int i = 0; i < rays; i++) {
            float k = (age * 0.045F + rand(i, salt + 3)) % 1.0F;
            float a = i * 2.39996F;
            float d = radius * Mth.sqrt((i + 0.5F) / rays) * 0.92F;
            float tall = height * (0.3F + 0.45F * rand(i, salt + 4));
            v.push();
            v.move(Mth.cos(a) * d, bottom + k * height * 0.6F * grow, Mth.sin(a) * d);
            v.standing(PILLAR.get(el), (int) age + i, 0.24F, tall * grow, W, fade * Mth.sin(k * Mth.PI), false);
            v.pop();
        }
        v.push();
        v.move(0, 0.06D, 0);
        v.floor(CIRCLE.get(el), 0, radius * 1.3F * grow, age * 5.0F, W, fade, false);
        v.move(0, 0.01D, 0);
        v.floor(HALO.get(el), 0, radius * 1.8F * grow, 0, W, 0.5F * fade, true);
        v.pop();
        int tongues = Mth.clamp((int) (radius * 5.0F), 4, 11);
        for (int i = 0; i < tongues; i++) {
            float a = i * Mth.TWO_PI / tongues + rand(i, salt);
            float tall = Math.min(1.5F, 0.55F + radius * 0.4F) * (0.6F + 0.7F * rand(i, salt + 1)) * grow * fade;
            v.push();
            v.move(Mth.cos(a) * radius * 0.85F, 0, Mth.sin(a) * radius * 0.85F);
            v.standing(FLAME.get(el), (int) age + i * 3, tall * 0.3F, tall, W, 1.0F, false);
            v.pop();
        }
        for (int i = 0; i < 8; i++) {
            float rise = (age * 0.08F + rand(i, salt + 2)) % 1.0F;
            float a = i * 0.8F + age * 0.15F;
            v.push();
            v.move(Mth.cos(a) * radius * 1.05F, rise * height * 0.8F, Mth.sin(a) * radius * 1.05F);
            v.billboard(SPARK.get(el), (int) (rise * 3.99F), 0.16F, 0, W, fade, false);
            v.pop();
        }
    }

    /** Lazo entre quien lanza y su objetivo: dos hebras trenzadas y cuentas que viajan hacia la mano. */
    private static void tether(Vfx v, Element el, SpellFormEntity e, float age, float pt, float fade) {
        Entity owner = e.level().getEntity(e.getOwnerEntityId());
        Entity target = e.level().getEntity(e.getTargetEntityId());
        if (owner == null || target == null) {
            return;
        }
        Vec3 base = e.getPosition(pt);
        Vec3 from = hand(owner, pt).subtract(base);
        Vec3 to = target.getPosition(pt).add(0.0D, target.getBbHeight() * 0.55D, 0.0D).subtract(base);
        float reach = out(age / 4.0F);
        strands(v, el, from, from.lerp(to, reach), age, fade);
        for (int i = 0; i < 4; i++) {
            float k = 1.0F - (age * 0.11F + i / 4.0F) % 1.0F;
            Vec3 at = from.lerp(to, k * reach);
            v.push();
            v.move(at.x, at.y, at.z);
            v.billboard(ORB.get(el), (int) age + i, 0.16F, age * 14.0F, W, fade, false);
            v.pop();
        }
        v.push();
        v.move(to.x, to.y, to.z);
        v.billboard(HALO.get(el), 0, 0.9F, 0, W, fade * reach, true);
        v.billboard(CIRCLE.get(el), 0, 0.55F * reach, age * 11.0F, W, fade, false);
        v.pop();
    }

    private static void strands(Vfx v, Element el, Vec3 from, Vec3 to, float age, float fade) {
        Vec3 span = to.subtract(from);
        double len = span.length();
        if (len < 0.2D) {
            return;
        }
        Vec3 dir = span.scale(1.0D / len);
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.9D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(dir).normalize();
        int steps = Mth.clamp((int) (len * 3.0D), 6, 40);
        for (int s = 0; s < 2; s++) {
            Vec3 last = from;
            for (int i = 1; i <= steps; i++) {
                double f = i / (double) steps;
                double swing = Math.sin(Math.PI * f) * 0.22D;
                double a = f * len * 2.2D - age * 0.5D + s * Math.PI;
                Vec3 at = from.add(span.scale(f)).add(side.scale(Math.cos(a) * swing)).add(up.scale(Math.sin(a) * swing));
                ribbon(v, RIBBON, 0, last, at, s == 0 ? 0.075F : 0.05F, (float) i / steps - age * 0.08F,
                        (float) (i + 1) / steps - age * 0.08F, s == 0 ? tint(el) : 0xFFFFFF, fade * 0.95F, s == 1);
                last = at;
            }
        }
    }

    private static void chain(Vfx v, Element el, SpellFormEntity e, float age, float life, float pt) {
        Entity owner = e.level().getEntity(e.getOwnerEntityId());
        Entity target = e.level().getEntity(e.getTargetEntityId());
        if (owner == null || target == null) {
            return;
        }
        float fade = clamp01((life - age) / 6.0F);
        float reach = out(age / 5.0F);
        Vec3 base = e.getPosition(pt);
        Vec3 from = hand(owner, pt).subtract(base);
        Vec3 chest = target.getPosition(pt).add(0.0D, target.getBbHeight() * 0.5D, 0.0D).subtract(base);
        Vec3 end = from.lerp(chest, reach);
        double sag = (1.0F - reach * 0.72F) * Math.min(0.5D, end.distanceTo(from) * 0.12D);
        int n = Mth.clamp((int) Math.ceil(end.distanceTo(from) / 0.24D), 2, 60);
        Vec3 last = from;
        for (int i = 1; i <= n; i++) {
            double f = i / (double) n;
            Vec3 at = from.lerp(end, f).add(0.0D, -Math.sin(Math.PI * f) * sag, 0.0D);
            link(v, el, last, at, i, fade);
            last = at;
        }
        // grilletes: dos vueltas de eslabones que se cierran sobre el objetivo
        float tight = 1.0F - out((age - 4.0F) / 6.0F);
        float rad = target.getBbWidth() * 0.75F + 0.12F;
        for (int ring = 0; ring < 2; ring++) {
            float rr = rad * (ring == 0 ? 1.0F : 0.85F) * (1.0F + 0.5F * tight);
            double y = chest.y + target.getBbHeight() * (ring == 0 ? 0.05D : -0.28D);
            int m = Mth.clamp((int) (rr * 24.0F), 10, 30);
            Vec3 prev = null;
            for (int j = 0; j <= m; j++) {
                float a = j / (float) m * Mth.TWO_PI + age * 0.04F * (ring == 0 ? 1.0F : -1.0F);
                Vec3 at = new Vec3(chest.x + Mth.cos(a) * rr, y, chest.z + Mth.sin(a) * rr);
                if (prev != null) {
                    link(v, el, prev, at, j, fade * reach);
                }
                prev = at;
            }
        }
        v.push();
        v.move(chest.x, chest.y - target.getBbHeight() * 0.5D + 0.06D, chest.z);
        v.floor(CIRCLE.get(el), 0, (rad + 0.7F) * reach, age * 3.0F, W, fade, false);
        v.pop();
    }

    /** Un eslabón: el plano se alterna de canto y de frente, como en una cadena de verdad. */
    private static void link(Vfx v, Element el, Vec3 a, Vec3 b, int index, float alpha) {
        Vec3 dir = b.subtract(a);
        if (dir.lengthSqr() < 1.0E-6D) {
            return;
        }
        Vec3 mid = a.add(b).scale(0.5D);
        dir = dir.normalize();
        Vec3 side = dir.cross(Math.abs(dir.y) > 0.9D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        if ((index & 1) == 1) {
            side = side.cross(dir).normalize();
        }
        Vec3 h = dir.scale(0.17D);
        Vec3 w = side.scale(0.1D);
        v.quad(LINK.get(el), 0, p(mid.subtract(h).subtract(w)), p(mid.subtract(h).add(w)), p(mid.add(h).add(w)),
                p(mid.add(h).subtract(w)), 0, 0, 1, 1, W, alpha, false);
    }

    private static Vec3 hand(Entity owner, float pt) {
        Vec3 look = owner.getViewVector(pt);
        Vec3 right = Vec3.directionFromRotation(0.0F, owner.getViewYRot(pt) + 90.0F);
        return owner.getEyePosition(pt).add(look.scale(0.6D)).add(right.scale(0.28D)).add(0.0D, -0.36D, 0.0D);
    }

    // ------------------------------------------------------------------ estela del arma

    /**
     * @param tint 0 abisal, 1 sagrada, 2 acero, 3 viento, 4 rayo, 5 fuego
     * @param dirs direcciones desde el centro del arco, de la cola a la punta
     */
    public static void swordTrail(PoseStack pose, MultiBufferSource buffers, Camera camera, int tint, float[][] dirs,
                                  float radius, float width, int frame) {
        Vfx v = new Vfx(pose, buffers, camera.rotation(), camera);
        Element el = switch (tint) {
            case 1 -> Element.HOLY;
            case 2 -> Element.STEEL;
            case 3 -> Element.WIND;
            case 4 -> Element.LIGHTNING;
            case 5 -> Element.FIRE;
            case 6 -> Element.ICE;
            default -> Element.UMBRA;
        };
        arc(v, TRAIL.get(el), frame, dirs, radius + width * 0.45F, width * 1.25F, 1.0F, false);
        arc(v, TRAIL.get(el), frame, dirs, radius + width * 0.5F, width * 0.9F, 0.55F, true);
        arc(v, TRAIL.get(el), frame + 2, dirs, radius - width * 0.75F, width * 0.5F, 0.6F, false);
    }

    private static void arc(Vfx v, Vfx.Sheet sheet, int frame, float[][] dirs, float outer, float width, float alpha, boolean glow) {
        int n = dirs.length - 1;
        for (int i = 0; i < n; i++) {
            float u0 = i / (float) n;
            float u1 = (i + 1) / (float) n;
            float in0 = outer - width * Mth.sin(Mth.HALF_PI * (0.15F + 0.85F * u0));
            float in1 = outer - width * Mth.sin(Mth.HALF_PI * (0.15F + 0.85F * u1));
            v.quad(sheet, frame, scaled(dirs[i], outer), scaled(dirs[i + 1], outer), scaled(dirs[i + 1], in1),
                    scaled(dirs[i], in0), u0, 0, u1, 1, W, alpha, glow);
        }
    }

    private static float[] scaled(float[] d, float k) {
        return new float[]{d[0] * k, d[1] * k, d[2] * k};
    }

    // ------------------------------------------------------------------ cortes

    public static void slash(AuraSlashEntity e, float pt, PoseStack pose, MultiBufferSource buffers, Quaternionf facing,
                             Camera camera) {
        Vfx v = new Vfx(pose, buffers, facing, camera);
        int variant = e.getVariant();
        Element el = switch (variant) {
            case AuraSlashEntity.DARK -> Element.UMBRA;
            case AuraSlashEntity.LIGHT -> Element.HOLY;
            case AuraSlashEntity.AURA -> Element.AURA;
            case AuraSlashEntity.WIND -> Element.WIND;
            case AuraSlashEntity.STORM -> Element.LIGHTNING;
            case AuraSlashEntity.FLAME -> Element.FIRE;
            default -> Element.STEEL;
        };
        float age = e.tickCount + pt;
        float travel = Math.max(1.0F, e.getLifeTicks());
        float progress = clamp01(age / travel);
        float gone = e.getDissolve(pt);                 // 0 mientras viaja; 0..1 mientras se deshace
        float scale = e.getBaseScale() * (0.75F + 0.85F * progress);
        float open = 0.35F + 0.65F * out(age / 3.0F);
        float yRot = Mth.rotLerp(pt, e.yRotO, e.getYRot());
        float xRot = Mth.lerp(pt, e.xRotO, e.getXRot());

        if (variant == AuraSlashEntity.AURA) {
            fissure(v, el, age, gone, scale, yRot, e.getId());
            return;
        }

        v.push();
        v.aim(yRot, xRot);
        v.roll(e.getRoll());
        int frame = gone > 0.0F ? 2 + (int) (gone * 3.99F) : Math.min(2, (int) (progress * progress * 3.0F));
        float half = 2.6F * scale * open;
        if (gone <= 0.0F) {
            for (int ghost = 3; ghost >= 1; ghost--) {      // imágenes que quedan atrás: dan la velocidad
                float k = 1.0F - ghost * 0.12F;
                v.push();
                v.move(0, -ghost * 0.1F * scale, -ghost * 0.95F * scale);
                curve(v, SLASH.get(el), Math.min(5, frame + ghost), half * k, scale * k, 0.75F - ghost * 0.18F, false);
                v.pop();
            }
            curve(v, SLASH.get(el), frame, half, scale, 1.0F, false);
            curve(v, SLASH.get(el), frame, half * 1.04F, scale * 1.08F, 0.6F, true);
            if (variant == AuraSlashEntity.STORM) {
                jagged(v, el, new Vec3(-half, 0, -1.2F * scale), new Vec3(half, 0, -1.2F * scale), 0.5F * scale,
                        0.09F * scale, 1.0F, (int) age + e.getId(), 1.0F);
            } else if (variant == AuraSlashEntity.WIND) {
                curve(v, SLASH.get(el), 2, half * 0.7F, scale * 0.55F, 0.8F, true);
            } else if (variant == AuraSlashEntity.FLAME) {
                for (int i = 0; i < 7; i++) {
                    float s = i / 3.0F - 1.0F;
                    v.push();
                    v.move(s * half * 0.8F, 0, -1.3F * scale * s * s);
                    v.billboard(FLAME.get(el), (int) age + i * 3, 0.55F * scale, 0, W, 0.9F, false);
                    v.pop();
                }
            }
        } else {
            shatter(v, SLASH.get(el), frame, half, scale, gone, e.getId());
        }
        v.pop();

        // chispas que se desprenden del filo y quedan en el camino; al deshacerse salen despedidas
        int count = gone > 0.0F ? 30 : 14;
        for (int i = 0; i < count; i++) {
            float k = gone > 0.0F ? clamp01(gone + rand(i, e.getId() + 3) * 0.2F) : (age * 0.1F + rand(i, e.getId())) % 1.0F;
            float s = rand(i, e.getId() + 1) * 2.0F - 1.0F;
            float spray = gone > 0.0F ? out(k) * 1.8F * scale : 0.0F;
            v.push();
            v.aim(yRot, xRot);
            v.roll(e.getRoll());
            v.move(s * 2.3F * scale + s * spray * 0.5F,
                    (rand(i, e.getId() + 2) - 0.5F) * (scale + spray * 1.6F) - k * 0.3F,
                    gone > 0.0F ? (rand(i, e.getId() + 4) - 0.2F) * spray - s * s * scale : -k * 3.5F * scale - s * s * scale);
            v.billboard(SPARK.get(el), (int) (k * 3.99F), 0.17F * scale + 0.06F, 0, W, 1.0F - k * k, false);
            v.pop();
        }
    }

    /** El tajo no se apaga: se parte en astillas que se separan, se achican y se van. */
    private static void shatter(Vfx v, Vfx.Sheet sheet, int frame, float half, float scale, float gone, int salt) {
        final int cols = 9;
        float tall = half * 0.5F * (1.0F - 0.65F * gone);
        float fade = clamp01((1.0F - gone) * 1.6F);
        for (int i = 0; i < cols; i++) {
            float u0 = i / (float) cols;
            float u1 = (i + 1) / (float) cols;
            float s0 = u0 * 2.0F - 1.0F;
            float s1 = u1 * 2.0F - 1.0F;
            float sm = (s0 + s1) * 0.5F;
            float z0 = -1.3F * scale * s0 * s0;
            float z1 = -1.3F * scale * s1 * s1;
            float spread = out(gone) * scale;
            v.push();
            v.move(sm * spread * 1.1F, (rand(i, salt) - 0.5F) * spread * 1.6F, (rand(i, salt + 1) - 0.35F) * spread * 1.8F);
            v.quad(sheet, frame,
                    new float[]{s0 * half, tall * 0.62F, z0}, new float[]{s1 * half, tall * 0.62F, z1},
                    new float[]{s1 * half, -tall * 0.38F, z1}, new float[]{s0 * half, -tall * 0.38F, z0},
                    u0, 0, u1, 1, W, fade, false);
            v.pop();
        }
    }

    /** El corte del caballero de aura: la presión de la espada abre el suelo y levanta una hoja de piedra y aura. */
    private static void fissure(Vfx v, Element el, float age, float gone, float scale, float yRot, int salt) {
        float live = 1.0F - gone;
        float height = 1.9F * scale * out(age / 3.0F) * (0.35F + 0.65F * live);
        v.push();
        v.yaw(-yRot);
        // la aleta del frente: un creciente parado, de perfil al avance
        v.push();
        v.move(0, height * 0.55F, 0);
        v.pitch(0.0F);
        v.yaw(90.0F);
        v.roll(90.0F);
        curve(v, SLASH.get(el), gone > 0 ? 2 + (int) (gone * 3.99F) : (int) age % 2, height * 0.9F, height * 0.42F, live, false);
        curve(v, SLASH.get(el), gone > 0 ? 2 + (int) (gone * 3.99F) : 1, height * 1.0F, height * 0.5F, 0.55F * live, true);
        v.pop();
        // la estela: astillas de roca y lenguas de aura que brotan detrás y se hunden
        int trail = 9;
        for (int i = 0; i < trail; i++) {
            float back = 0.9F + i * 0.95F;
            if (back > age * 1.7F) {
                break;
            }
            float k = i / (float) trail;
            float side = (i % 2 == 0 ? 1 : -1) * (0.25F + 0.35F * rand(i, salt));
            v.push();
            v.move(side * scale, 0, -back);
            v.standing(FLAME.get(el), (int) age + i * 3, 0.3F * scale * (1.0F - k * 0.5F), height * (0.85F - 0.6F * k), W,
                    (1.0F - k) * live, false);
            v.yaw(side * 60.0F);
            v.roll(-side * 50.0F);
            v.crystal(SHARD, 0.11F * scale * (1.0F - k * 0.4F), 0.7F * scale * (1.0F - k) * live, 0x8A6A50, live);
            v.pop();
        }
        v.push();
        v.move(0, 0.08D, -0.5D);
        v.floor(HALO.get(el), 0, 1.5F * scale, 0, W, 0.8F * live, true);
        v.pop();
        v.pop();
        for (int i = 0; i < 12; i++) {
            float k = (age * 0.09F + rand(i, salt + 5)) % 1.0F;
            v.push();
            v.yaw(-yRot);
            v.move((rand(i, salt + 6) - 0.5F) * 1.6F * scale, k * height * 1.3F, -rand(i, salt + 7) * 4.0F);
            v.billboard(SPARK.get(el), (int) (k * 3.99F), 0.12F * scale + 0.04F, 0, W, (1.0F - k) * live, false);
            v.pop();
        }
    }

    /** El golpe de un tajo sobre alguien: dos marcas cruzadas que se abren, fogonazo y esquirlas hacia donde iba. */
    private static void cleave(Vfx v, Element el, float age, float life, float power, Vec3 dir, int salt) {
        float t = age / life;
        float size = 1.2F + 1.8F * power;
        float open = out(age / 3.0F);
        float fade = clamp01((1.0F - t) * 2.0F);
        float tilt = rand(salt, 1) * 30.0F - 15.0F;
        int frame = Math.min(5, (int) (t * 6.0F));
        for (int i = 0; i < 2; i++) {
            float roll = (i == 0 ? 38.0F : -38.0F) + tilt;
            v.card(SLASH.get(el), frame, size * open, size * 0.34F * (1.0F - 0.5F * t), roll, W, fade, false);
            v.card(SLASH.get(el), frame, size * 1.15F * open, size * 0.42F * (1.0F - 0.5F * t), roll, W, 0.6F * fade, true);
        }
        if (age < 7) {
            v.billboard(STAR.get(el), (int) (age * 8.0F / 7.0F), size * 0.75F, tilt, W, 1.0F, false);
        }
        v.billboard(HALO.get(el), 0, size * 1.1F * open, 0, W, clamp01(1.0F - age / 7.0F), true);
        Vec3 ahead = dir.lengthSqr() < 1.0E-6D ? Vec3.ZERO : dir.normalize();
        for (int i = 0; i < 16; i++) {
            float reach = out(t) * size * (0.6F + 1.3F * rand(i, salt + 2));
            v.push();
            v.move(ahead.x * reach + (rand(i, salt + 3) - 0.5F) * reach,
                    ahead.y * reach + (rand(i, salt + 4) - 0.35F) * reach - t * t * 0.8F,
                    ahead.z * reach + (rand(i, salt + 5) - 0.5F) * reach);
            v.billboard(SPARK.get(el), (int) (t * 3.99F), 0.2F * (1.0F - 0.5F * t), 0, W, fade, false);
            v.pop();
        }
    }

    /**
     * Un rayo entre el origen y dir: grueso y quebrado en ángulos, blanco por dentro y celeste por fuera. La punta viaja
     * en un par de ticks, el trazo cambia de forma, suelta ramas y se apaga afinándose.
     */
    private static void arcBolt(Vfx v, Element el, float age, float life, Vec3 dir, int salt) {
        float reach = clamp01((age + 0.5F) / 3.0F);
        float fade = clamp01((life - age) / 7.0F);
        int seed = salt + (int) (age / 3.0F) * 31;
        Vec3 tip = dir.scale(reach);
        float thick = 0.35F + 0.65F * fade;
        List<Vec3> trunk = jagged(v, el, Vec3.ZERO, tip, 0.5F, 0.17F * thick, 0.8F, seed, fade);
        double length = dir.length();
        for (int i = 0; i < 4; i++) {
            int at = (int) (trunk.size() * (0.15F + i * 0.2F));
            if (at >= trunk.size() - 1) {
                break;
            }
            Vec3 root = trunk.get(at);
            Vec3 side = new Vec3(rand(i, seed + 3) - 0.5F, rand(i, seed + 4) - 0.35F, rand(i, seed + 5) - 0.5F)
                    .normalize().scale(Math.min(2.6D, 0.8D + length * 0.18D));
            jagged(v, el, root, root.add(side).add(dir.normalize().scale(0.7D)), 0.3F, 0.085F * thick, 0.0F,
                    seed + 11 + i, fade);
        }
        for (Vec3 at : new Vec3[]{Vec3.ZERO, tip}) {
            v.push();
            v.move(at.x, at.y, at.z);
            v.billboard(STAR.get(el), (int) age, 0.75F, 0, W, fade, false);
            v.billboard(HALO.get(el), 0, 1.2F, 0, W, 0.8F * fade, true);
            v.pop();
        }
    }

    /**
     * Trazo de rayo. taper dice cuánto de su grosor conserva la punta (0 termina en aguja). Devuelve los quiebres, para
     * que las ramas salgan de ahí.
     */
    private static List<Vec3> jagged(Vfx v, Element el, Vec3 from, Vec3 to, float wobble, float width, float taper,
                                     int seed, float alpha) {
        Vec3 line = to.subtract(from);
        List<Vec3> points = new ArrayList<>();
        points.add(from);
        if (line.lengthSqr() < 1.0E-4D) {
            return points;
        }
        Vec3 along = line.normalize();
        Vec3 side = along.cross(Math.abs(along.y) > 0.9D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 over = side.cross(along).normalize();
        int steps = Mth.clamp((int) (line.length() * 1.1D) + 2, 3, 20);
        for (int i = 1; i <= steps; i++) {
            Vec3 point = from.add(line.scale(i / (double) steps));
            if (i < steps) {
                // zigzag: cada quiebre cae del lado contrario al anterior
                double zig = (i % 2 == 0 ? 1.0D : -1.0D) * wobble * (0.25D + 0.75D * rand(i, seed));
                point = point.add(side.scale(zig)).add(over.scale((rand(i, seed + 1) - 0.5F) * wobble))
                        .add(along.scale((rand(i, seed + 2) - 0.5F) * 0.35D));
            }
            points.add(point);
        }
        for (int i = 0; i < steps; i++) {
            float w0 = width * Mth.lerp(i / (float) steps, 1.0F, taper);
            float w1 = width * Mth.lerp((i + 1) / (float) steps, 1.0F, taper);
            Vec3 a = points.get(i);
            Vec3 b = points.get(i + 1);
            v.beam(RIBBON, a, b, w0 * 2.8F, w1 * 2.8F, 0.0F, tint(el), alpha * 0.5F, true);
            v.beam(SOLID, a, b, w0, w1, 0.012F, tint(el), alpha, false);
            v.beam(SOLID, a, b, w0 * 0.5F, w1 * 0.5F, 0.024F, 0xFFFFFF, alpha, false);
        }
        return points;
    }

    /** Un brote de la escuela que sale del suelo y se apaga; varios seguidos arman un muro. */
    private static void wisp(Vfx v, Element el, float age, float life, float radius, float height, int salt) {
        if (v.cameraInside(radius + 0.3F, height)) {
            return;
        }
        float fade = clamp01((life - age) / 5.0F);
        float grow = out(age / 4.0F);
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(HALO.get(el), 0, radius * 1.5F, salt * 31.0F, W, 0.55F * fade, true);
        v.pop();
        for (int i = 0; i < 3; i++) {
            float a = i * 2.1F + salt;
            float tall = height * (i == 0 ? 1.0F : 0.55F + 0.25F * rand(i, salt)) * grow;
            v.push();
            v.move(Mth.cos(a) * radius * 0.45F * i * 0.5F, 0, Mth.sin(a) * radius * 0.45F * i * 0.5F);
            v.standing(FLAME.get(el), (int) age + i * 3 + salt, radius * 0.4F + 0.14F, tall * fade, W, 1.0F, false);
            v.pop();
        }
        sparks(v, el, 4, age, life, height * 0.6F, -0.4F, salt + 5);
    }

    private static void bar(Vfx v, Element el, float age, float life, Vec3 dir) {
        float fade = clamp01((life - age) / 3.0F);
        Vec3 to = dir.scale(out((age + 1.0F) / 3.0F));
        v.beam(RIBBON, Vec3.ZERO, to, 0.2F, 0.2F, 0.0F, tint(el), 0.6F * fade, true);
        v.beam(SOLID, Vec3.ZERO, to, 0.06F, 0.06F, 0.012F, tint(el), fade, false);
        v.beam(SOLID, Vec3.ZERO, to, 0.025F, 0.025F, 0.024F, 0xFFFFFF, fade, false);
    }

    /** El sprite del tajo doblado: las puntas quedan atrás y el filo se adelanta un poco. */
    private static void curve(Vfx v, Vfx.Sheet sheet, int frame, float half, float scale, float alpha, boolean glow) {
        final int cols = 10;
        float tall = half * 0.5F;
        for (int i = 0; i < cols; i++) {
            float u0 = i / (float) cols;
            float u1 = (i + 1) / (float) cols;
            float s0 = u0 * 2.0F - 1.0F;
            float s1 = u1 * 2.0F - 1.0F;
            float z0 = -1.3F * scale * s0 * s0;
            float z1 = -1.3F * scale * s1 * s1;
            float lift = 0.35F * scale;
            v.quad(sheet, frame,
                    new float[]{s0 * half, tall * 0.62F, z0 + lift}, new float[]{s1 * half, tall * 0.62F, z1 + lift},
                    new float[]{s1 * half, -tall * 0.38F, z1 - lift}, new float[]{s0 * half, -tall * 0.38F, z0 - lift},
                    u0, 0, u1, 1, W, alpha, glow);
        }
    }

    // ------------------------------------------------------------------ proyectiles

    public static void bolt(SpellBoltEntity e, float pt, PoseStack pose, MultiBufferSource buffers, Quaternionf facing,
                            Camera camera) {
        Vfx v = new Vfx(pose, buffers, facing, camera);
        float age = e.tickCount + pt;
        float form = e.isFlying() || e.getFormTicks() <= 0 ? 1.0F : clamp01(age / e.getFormTicks());
        float k = form * form * (3.0F - 2.0F * form);
        int variant = e.getVariant();
        Element el = variant == SpellBoltEntity.SHADOW_ORB ? Element.UMBRA : Element.HOLY;
        float yRot = Mth.rotLerp(pt, e.yRotO, e.getYRot());
        float xRot = Mth.lerp(pt, e.xRotO, e.getXRot());

        if (!e.isFlying()) {
            inward(v, el, 9, age, 1.4F * (1.0F - 0.5F * form), 0.13F, e.getId());
        }
        switch (variant) {
            case SpellBoltEntity.SHADOW_ORB -> {
                v.billboard(HALO.get(el), 0, 1.3F * k, 0, W, 0.9F, true);
                v.billboard(ORB.get(el), (int) age, 0.75F * (0.3F + 0.7F * k), age * 6.0F, W, 1.0F, false);
                v.push();
                v.billboard(CIRCLE.get(el), 0, 0.85F * k, -age * 9.0F, W, 0.55F, false);
                v.pop();
                if (e.isFlying()) {
                    v.push();
                    v.aim(yRot, xRot);
                    v.tail(TAIL.get(el), (int) age, Math.min(2.6F, 0.3F + age * 0.2F), 0.5F, W, 1.0F, false);
                    v.pop();
                }
            }
            case SpellBoltEntity.TALISMAN -> {
                v.billboard(HALO.get(el), 0, 0.7F * k, 0, W, 0.8F, true);
                v.push();
                v.aim(yRot, xRot);
                if (e.isFlying()) {
                    v.tail(TAIL.get(el), (int) age, 1.5F, 0.22F, W, 0.9F, false);
                }
                v.push();
                v.roll(age * 4.0F);
                v.panel(CIRCLE.get(el), 0, 0.55F * k, W, 0.9F, false);
                v.pop();
                // el papel vuela de punta, rolando sobre sí mismo
                v.roll(age * 24.0F);
                float s = 0.35F + 0.65F * k;
                v.quad(TALISMAN, 0, new float[]{-0.14F * s, 0, 0.36F * s}, new float[]{0.14F * s, 0, 0.36F * s},
                        new float[]{0.14F * s, 0, -0.36F * s}, new float[]{-0.14F * s, 0, -0.36F * s}, 0, 0, 1, 1, W, 1.0F, false);
                v.pop();
            }
            default -> {
                boolean spear = variant == SpellBoltEntity.CELESTIAL_SPEAR;
                float length = (spear ? 3.0F : 2.1F) * (0.3F + 0.7F * k);
                float radius = (spear ? 0.17F : 0.11F) * (0.4F + 0.6F * k);
                v.push();
                v.aim(yRot, xRot);
                if (e.isFlying()) {
                    v.tail(TAIL.get(el), (int) age, Math.min(spear ? 4.0F : 2.8F, 0.4F + age * 0.4F), spear ? 0.5F : 0.32F, W, 1.0F, false);
                }
                v.push();
                v.move(0, 0, -length * 0.45F);
                v.pitch(90.0F);          // el cristal nace en +Y: se acuesta hacia +Z
                v.yaw(age * 14.0F);
                v.crystal(SHARD, radius, length, 0xFFE08A, 1.0F);
                v.pop();
                if (spear) {             // dos hojas menores que la escoltan girando
                    for (int i = 0; i < 2; i++) {
                        float a = age * 0.25F + i * Mth.PI;
                        v.push();
                        v.move(Mth.cos(a) * 0.5F * k, Mth.sin(a) * 0.5F * k, -length * 0.3F);
                        v.pitch(90.0F);
                        v.crystal(SHARD, radius * 0.45F, length * 0.45F, 0xFFF2C4, 1.0F);
                        v.pop();
                    }
                }
                v.push();                // corona de sellos que la lanza atraviesa
                v.move(0, 0, length * 0.15F);
                v.roll(-age * 9.0F);
                v.panel(CIRCLE.get(el), 0, (spear ? 0.8F : 0.55F) * k, W, 0.95F, false);
                v.pop();
                v.pop();
                Vec3 tip = Vec3.directionFromRotation(xRot, yRot).scale(length * 0.55F);
                v.push();
                v.move(tip.x, tip.y, tip.z);
                v.billboard(STAR.get(el), 1, (spear ? 0.6F : 0.4F) * k, age * 5.0F, W, 1.0F, false);
                v.billboard(HALO.get(el), 0, (spear ? 1.1F : 0.75F) * k, 0, W, 0.8F, true);
                v.pop();
            }
        }
    }

    // ------------------------------------------------------------------ efectos sueltos (MagicFx)

    /**
     * Efecto sin entidad. El origen ya está puesto en el punto del efecto.
     *
     * @param kind uno de los tipos de {@code MagicFx}
     * @param dir  desplazamiento o medidas, según el tipo
     */
    public static void loose(int school, int kind, float age, float life, float power, Vec3 dir, int salt, PoseStack pose,
                             MultiBufferSource buffers, Quaternionf facing, Camera camera) {
        Vfx v = new Vfx(pose, buffers, facing, camera);
        Element el = switch (school) {
            case com.heavenhell.skill.MagicFx.HOLY -> Element.HOLY;
            case com.heavenhell.skill.MagicFx.SOUL -> Element.SOUL;
            case com.heavenhell.skill.MagicFx.STEEL -> Element.STEEL;
            case com.heavenhell.skill.MagicFx.BLOOD -> Element.BLOOD;
            case com.heavenhell.skill.MagicFx.ABYSS -> Element.ABYSS;
            case com.heavenhell.skill.MagicFx.AURA -> Element.AURA;
            case com.heavenhell.skill.MagicFx.WIND -> Element.WIND;
            case com.heavenhell.skill.MagicFx.STORM -> Element.LIGHTNING;
            case com.heavenhell.skill.MagicFx.FLAME -> Element.FIRE;
            case com.heavenhell.skill.MagicFx.ARCANE -> Element.ARCANE;
            case com.heavenhell.skill.MagicFx.FROST -> Element.ICE;
            case com.heavenhell.skill.MagicFx.TIDE -> Element.WATER;
            default -> Element.UMBRA;
        };
        float fade = clamp01((life - age) / 5.0F);
        switch (kind) {
            case com.heavenhell.skill.MagicFx.BURST -> burst(v, el, age, life, 0.5F + 1.5F * power, salt);
            case com.heavenhell.skill.MagicFx.ASCEND -> {
                float radius = dir.x > 0.1D ? (float) dir.x : 1.2F;
                v.push();
                v.move(0, 0.06D, 0);
                v.floor(CIRCLE.get(el), 0, radius * 1.3F * out(age / 5.0F), age * 5.0F, W, fade, false);
                v.floor(HALO.get(el), 0, radius * 1.8F * out(age / 5.0F), 0, W, 0.6F * fade, true);
                v.pop();
                if (v.cameraInside(radius + 0.4F, 3.0F)) {
                    return;     // en primera persona basta con el círculo del piso
                }
                v.band(PILLAR.get(el), (int) age, radius, radius * 0.8F, 0.0F, 2.0F * out(age / 6.0F),
                        Math.max(1.0F, Math.round(Mth.TWO_PI * radius / 1.5F)), age * 0.02F, W, 0.8F * fade, false);
                for (int i = 0; i < 14; i++) {
                    float rise = (age * 0.06F + i / 14.0F) % 1.0F;
                    float a = i * 1.3F + age * 0.18F;
                    v.push();
                    v.move(Mth.cos(a) * radius * 0.9F, rise * 2.5F, Mth.sin(a) * radius * 0.9F);
                    v.billboard(SPARK.get(el), (int) (rise * 3.99F), 0.18F, 0, W, fade, false);
                    v.pop();
                }
            }
            case com.heavenhell.skill.MagicFx.WAVE -> {
                float radius = dir.x > 0.1D ? (float) dir.x : 4.0F;
                float r = radius * out(age / (life * 0.7F));
                v.push();
                v.move(0, 0.08D, 0);
                v.floor(CIRCLE.get(el), 0, r, age * 4.0F, W, fade, false);
                v.pop();
                v.band(RIBBON, 0, r, r * 1.04F, 0.0F, 0.35F * fade, Math.max(2.0F, Math.round(radius)), age * 0.1F, tint(el), fade, false);
                int count = Mth.clamp((int) (radius * 5.0F), 10, 36);
                for (int i = 0; i < count; i++) {
                    float a = i * Mth.TWO_PI / count;
                    v.push();
                    v.move(Mth.cos(a) * r, 0.2F + rand(i, salt) * 0.7F * age / life, Mth.sin(a) * r);
                    v.billboard(SPARK.get(el), (int) age + i, 0.2F, 0, W, fade, false);
                    v.pop();
                }
            }
            case com.heavenhell.skill.MagicFx.GATHER -> {
                float t = out(age / life);
                Vec3 at = dir.scale(t);
                if (dir.lengthSqr() > 0.3D) {   // algo que viaja: orbe con su estela hacia el destino
                    Vec3 back = dir.scale(out((age - 3.0F) / life));
                    ribbon(v, RIBBON, 0, back, at, 0.08F, 0, 1, tint(el), fade, false);
                    v.push();
                    v.move(at.x, at.y, at.z);
                    v.billboard(ORB.get(el), (int) age, 0.24F + 0.2F * power, age * 15.0F, W, 1.0F, false);
                    v.billboard(HALO.get(el), 0, 0.6F, 0, W, 0.8F, true);
                    v.pop();
                } else {
                    inward(v, el, 8 + (int) (10 * power), age, 2.0F, 0.15F, salt);
                    v.billboard(ORB.get(el), (int) age, (0.1F + 0.35F * power) * t, age * 12.0F, W, fade, false);
                    v.billboard(HALO.get(el), 0, 1.2F * t * (0.4F + power), 0, W, fade, true);
                }
            }
            case com.heavenhell.skill.MagicFx.MARK -> {
                float height = dir.y > 0.1D ? (float) dir.y : 1.8F;
                float y = height * (1.0F - out(age / 10.0F));
                v.push();
                v.move(0, 0.06D + y, 0);
                v.floor(CIRCLE.get(el), 0, 1.1F, age * 8.0F, W, fade, false);
                v.pop();
                v.push();
                v.move(0, height + 0.5D, 0);
                if (age < 8) {
                    v.billboard(STAR.get(el), (int) age, 0.8F, 0, W, 1.0F, false);
                }
                v.pop();
            }
            case com.heavenhell.skill.MagicFx.BEAM -> strands(v, el, Vec3.ZERO, dir.scale(out(age / 3.0F)), age, fade);
            case com.heavenhell.skill.MagicFx.TRAIL -> {
                Vec3 back = dir.lengthSqr() < 1.0E-6D ? new Vec3(0, 1, 0) : dir.normalize().scale(-1.0D);
                ribbon(v, RIBBON, 0, back.scale(1.8D * fade), Vec3.ZERO, 0.18F, 0, 1, tint(el), fade, true);
                v.billboard(SPARK.get(el), (int) age, 0.3F, 0, W, fade, false);
            }
            case com.heavenhell.skill.MagicFx.SIGIL -> sigil(v, el, age, (float) dir.x, (float) dir.y, salt);
            case com.heavenhell.skill.MagicFx.ERUPT -> erupt(v, el, age, life, (float) dir.x, (float) dir.y, salt);
            case com.heavenhell.skill.MagicFx.SHOCK -> shock(v, el, age, life, (float) dir.x, salt);
            case com.heavenhell.skill.MagicFx.SWEEP -> sweep(v, el, age, life, (float) dir.x);
            case com.heavenhell.skill.MagicFx.LANE -> lane(v, el, age, life, dir);
            case com.heavenhell.skill.MagicFx.CLEAVE -> cleave(v, el, age, life, power, dir, salt);
            case com.heavenhell.skill.MagicFx.ARC -> arcBolt(v, el, age, life, dir, salt);
            case com.heavenhell.skill.MagicFx.PILLAR -> wisp(v, el, age, life, (float) dir.x, (float) dir.y, salt);
            case com.heavenhell.skill.MagicFx.BAR -> bar(v, el, age, life, dir);
            case com.heavenhell.skill.MagicFx.FEATHERS -> feathers(v, age, life, (float) dir.x, power, salt);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ ataques de jefe

    /** Aviso en el suelo: el sello marca el borde y un disco crece desde el centro; cuando lo llena, golpea. */
    private static void sigil(Vfx v, Element el, float age, float radius, float ticks, int salt) {
        float charge = clamp01(age / Math.max(1.0F, ticks));
        float fade = clamp01((ticks + 6.0F - age) / 6.0F);
        float appear = out(age / 6.0F);
        float blink = charge > 0.75F && ((int) age & 2) == 0 ? 1.0F : 0.0F;
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(DISC, 0, radius * charge, 0, W, 0.85F * fade, false);
        v.move(0, 0.01D, 0);
        v.floor(CIRCLE.get(el), 0, radius * 1.04F * appear, age * (1.0F + 5.0F * charge), W, fade, false);
        v.move(0, 0.01D, 0);
        v.floor(HALO.get(el), 0, radius * 1.4F, 0, W, (0.25F + 0.45F * charge + 0.3F * blink) * fade, true);
        v.pop();
        int motes = Mth.clamp((int) (radius * 4.0F), 8, 24);
        for (int i = 0; i < motes; i++) {
            float rise = (age * (0.03F + 0.08F * charge) + rand(i, salt)) % 1.0F;
            float a = i * Mth.TWO_PI / motes - age * 0.03F;
            v.push();
            v.move(Mth.cos(a) * radius * 0.92F, 0.1F + rise * (0.5F + 1.2F * charge), Mth.sin(a) * radius * 0.92F);
            v.billboard(SPARK.get(el), (int) (rise * 3.99F), 0.13F, 0, W, fade * (1.0F - rise), false);
            v.pop();
        }
    }

    /** Lo que sale del sello: columna alta, grietas en el piso y lenguas que se apagan. */
    private static void erupt(Vfx v, Element el, float age, float life, float radius, float height, int salt) {
        float fade = clamp01((life - age) / 7.0F);
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(CRACK, 0, radius * 1.35F, salt * 47.0F, W, clamp01((life - age) / 5.0F), false);
        v.pop();
        if (v.cameraInside(radius + 0.4F, height)) {
            return;
        }
        column(v, el, age, radius * 0.6F, height, fade, salt);
        for (int i = 0; i < 3; i++) {
            float a = i * 2.1F + salt;
            float tall = height * (0.55F - 0.1F * i) * out(age / 3.0F) * fade;
            v.push();
            v.move(Mth.cos(a) * 0.25F * i, 0, Mth.sin(a) * 0.25F * i);
            v.standing(FLAME.get(el), (int) age + i * 3, tall * 0.26F, tall, W, 1.0F, false);
            v.pop();
        }
        if (age < 10) {
            v.push();
            v.move(0, 0.5D, 0);
            v.billboard(BURST.get(el), (int) age, Math.min(1.5F, radius), rand(salt, 3) * 360.0F, W, 1.0F, false);
            v.pop();
        }
        sparks(v, el, 14, age, life, radius * 1.6F, 0.8F, salt + 9);
    }

    /** Golpe contra el suelo: grietas, anillo de lenguas que corre hacia afuera y un muro bajo de energía. */
    private static void shock(Vfx v, Element el, float age, float life, float radius, int salt) {
        float run = out(age / (life * 0.6F));
        float r = radius * run;
        float fade = clamp01((life - age) / 7.0F);
        v.push();
        v.move(0, 0.05D, 0);
        v.floor(CRACK, 0, Math.min(radius, 6.0F) * out(age / 3.0F), salt * 31.0F, W, fade, false);
        v.move(0, 0.02D, 0);
        v.floor(CIRCLE.get(el), 0, r, age * 3.0F, W, fade, false);
        v.floor(HALO.get(el), 0, r * 1.3F, 0, W, 0.7F * fade, true);
        v.pop();
        v.band(RIBBON, 0, r, r * 1.08F, 0.0F, 0.7F * fade, Math.max(3.0F, Math.round(radius)), age * 0.15F, tint(el), fade, false);
        int tongues = Mth.clamp((int) (radius * 6.0F), 14, 44);
        for (int i = 0; i < tongues; i++) {
            float a = i * Mth.TWO_PI / tongues + rand(i, salt) * 0.2F;
            float d = r * (0.93F + 0.12F * rand(i, salt + 1));
            float tall = (0.7F + 1.1F * rand(i, salt + 2)) * fade;
            v.push();
            v.move(Mth.cos(a) * d, 0, Mth.sin(a) * d);
            v.standing(FLAME.get(el), (int) age + i * 3, tall * 0.3F, tall, W, 1.0F, false);
            v.pop();
        }
        if (age < 8) {
            v.push();
            v.move(0, 0.8D, 0);
            v.billboard(STAR.get(el), (int) age, 2.0F, 0, W, 1.0F, false);
            v.pop();
        }
    }

    /** Tajo que da la vuelta entera alrededor del que ataca. */
    private static void sweep(Vfx v, Element el, float age, float life, float radius) {
        float head = out(age / (life * 0.65F)) * 1.15F;
        float fade = clamp01((life - age) / 4.0F);
        final int cols = 36;
        v.push();
        v.roll(9.0F);
        for (int layer = 0; layer < 2; layer++) {
            float outer = radius * (1.0F - layer * 0.22F);
            float width = radius * (layer == 0 ? 0.42F : 0.2F);
            float y = layer == 0 ? 0.0F : -0.35F;
            for (int i = 0; i < cols; i++) {
                float k0 = i / (float) cols;
                float k1 = (i + 1) / (float) cols;
                if (k0 > head) {
                    break;
                }
                float u0 = clamp01(1.0F - (head - k0) / 0.75F);
                float u1 = clamp01(1.0F - (head - k1) / 0.75F);
                if (u1 <= 0.0F) {
                    continue;
                }
                float a0 = k0 * Mth.TWO_PI;
                float a1 = k1 * Mth.TWO_PI;
                float in0 = outer - width * u0;
                float in1 = outer - width * u1;
                v.quad(TRAIL.get(el), (int) age + layer * 2, new float[]{Mth.cos(a0) * outer, y, Mth.sin(a0) * outer},
                        new float[]{Mth.cos(a1) * outer, y, Mth.sin(a1) * outer}, new float[]{Mth.cos(a1) * in1, y, Mth.sin(a1) * in1},
                        new float[]{Mth.cos(a0) * in0, y, Mth.sin(a0) * in0}, u0, 0, u1, 1, W, fade, false);
                v.quad(TRAIL.get(el), (int) age + layer * 2, new float[]{Mth.cos(a0) * outer, y + width * 0.55F * u0, Mth.sin(a0) * outer},
                        new float[]{Mth.cos(a1) * outer, y + width * 0.55F * u1, Mth.sin(a1) * outer},
                        new float[]{Mth.cos(a1) * outer, y - width * 0.1F, Mth.sin(a1) * outer},
                        new float[]{Mth.cos(a0) * outer, y - width * 0.1F, Mth.sin(a0) * outer}, u0, 0, u1, 1, W, fade, false);
            }
        }
        float a = Math.min(1.0F, head) * Mth.TWO_PI;
        v.push();
        v.move(Mth.cos(a) * radius * 0.85F, 0, Mth.sin(a) * radius * 0.85F);
        v.billboard(STAR.get(el), (int) age, 0.7F, 0, W, fade, false);
        v.pop();
        v.pop();
    }

    /** Carril en el suelo con flechas que corren hacia donde va a pasar. */
    private static void lane(Vfx v, Element el, float age, float life, Vec3 span) {
        float length = (float) Math.sqrt(span.x * span.x + span.z * span.z);
        if (length < 0.5F) {
            return;
        }
        float fade = clamp01((life - age) / 3.0F);
        v.push();
        v.move(0, 0.06D, 0);
        v.yaw((float) (Mth.atan2(span.x, span.z) * Mth.RAD_TO_DEG));
        float half = 1.1F;
        for (float side : new float[]{-half, half}) {
            v.quad(RIBBON, 0, new float[]{side - 0.13F, 0, 0}, new float[]{side - 0.13F, 0, length},
                    new float[]{side + 0.13F, 0, length}, new float[]{side + 0.13F, 0, 0}, 0, 0, length * 0.5F, 1, tint(el), fade, false);
        }
        float scroll = (age * 0.22F) % 1.6F;
        for (float z = scroll; z < length - 0.6F; z += 1.6F) {
            float a = fade * clamp01(z / 1.5F) * 0.95F;
            v.quad(CHEVRON, 0, new float[]{-half * 0.75F, 0.01F, z + 0.9F}, new float[]{half * 0.75F, 0.01F, z + 0.9F},
                    new float[]{half * 0.75F, 0.01F, z}, new float[]{-half * 0.75F, 0.01F, z}, 0, 0, 1, 1, W, a, false);
        }
        v.push();
        v.move(0, 0.02D, length);
        v.floor(CIRCLE.get(el), 0, 1.3F, age * 9.0F, W, fade, false);
        v.pop();
        v.pop();
    }

    /** Plumas que salen disparadas, frenan y bajan meciéndose. */
    private static void feathers(Vfx v, float age, float life, float radius, float amount, int salt) {
        int count = 8 + (int) (40.0F * amount);
        float fade = clamp01((life - age) / 10.0F);
        for (int i = 0; i < count; i++) {
            float a = rand(i, salt) * Mth.TWO_PI;
            float d = radius * (0.25F + 0.75F * rand(i, salt + 1)) * out(age / 12.0F);
            float y = (rand(i, salt + 2) - 0.2F) * radius * out(age / 8.0F) - 0.0016F * age * age * (0.6F + rand(i, salt + 3));
            float sway = Mth.sin(age * 0.2F + i) * 0.35F;
            v.push();
            v.move(Mth.cos(a) * d + sway, y, Mth.sin(a) * d);
            float big = 0.34F + 0.22F * rand(i, salt + 4);
            v.card(FEATHER, 0, big * 0.43F, big, sway * 90.0F + rand(i, salt + 5) * 360.0F, W, fade, false);
            v.pop();
        }
    }
}
