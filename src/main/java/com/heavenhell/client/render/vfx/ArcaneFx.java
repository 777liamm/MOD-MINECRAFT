package com.heavenhell.client.render.vfx;

import com.heavenhell.entity.SpellFormEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Formas 3D de la magia con dos lenguajes visuales distintos:
 * demonio = agresivo, irregular, carmesi y negro (espinas, aros rotos, ataduras que tiemblan);
 * sagrado = elegante y controlado (halos, estrellas, plumas, cristales).
 * Cada forma tiene silueta propia en cada tema; no es el mismo efecto con otro color.
 */
public final class ArcaneFx {

    public static final class Theme {
        final ResourceLocation core, shell, ring, trail, star, feather;
        final boolean holy;

        public boolean holy() {
            return holy;
        }

        Theme(boolean holy, String prefix) {
            this.holy = holy;
            this.core = DemonFx.tex(prefix + "_core");
            this.shell = DemonFx.tex(prefix + "_shell");
            this.ring = DemonFx.tex(prefix + "_ring");
            this.trail = DemonFx.tex(prefix + "_trail");
            this.star = DemonFx.tex("holy_star");
            this.feather = DemonFx.tex("holy_feather");
        }
    }

    public static final Theme HOLY = new Theme(true, "holy");
    public static final Theme DEMON = new Theme(false, "demon");
    // los nombres de textura del demonio no siguen el prefijo: se usan las de DemonFx
    private static final ResourceLocation DEMON_RING = DemonFx.RING;
    private static final ResourceLocation DEMON_CORE = DemonFx.CORE;
    private static final ResourceLocation DEMON_SHELL = DemonFx.SHELL;
    private static final ResourceLocation DEMON_TRAIL = DemonFx.TRAIL;

    private ArcaneFx() {
    }

    /** Oscuridad y almas son la facción demoniaca; lo sagrado, la angelical. */
    public static Theme theme(int school) {
        return school == SpellFormEntity.HOLY ? HOLY : DEMON;
    }

    private static ResourceLocation ring(Theme t) {
        return t.holy ? t.ring : DEMON_RING;
    }

    private static ResourceLocation core(Theme t) {
        return t.holy ? t.core : DEMON_CORE;
    }

    private static ResourceLocation shell(Theme t) {
        return t.holy ? t.shell : DEMON_SHELL;
    }

    public static ResourceLocation trailTex(Theme t) {
        return t.holy ? t.trail : DEMON_TRAIL;
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float fade(float age, float life, float in, float out) {
        return Mth.clamp(age / in, 0.0F, 1.0F) * Mth.clamp((life - age) / out, 0.0F, 1.0F);
    }

    // ------------------------------------------------------------------ sello en capas (area)

    /** Tres capas suspendidas a distintas alturas que giran en sentidos opuestos. */
    public static void sigil(Theme t, ResourceLocation ground, float size, float age, int life, PoseStack pose, MultiBufferSource buffer) {
        float f = fade(age, life, 4.0F, 10.0F);
        if (f <= 0.01F) {
            return;
        }
        VertexConsumer vc;
        // capas que se abren una tras otra: el sello del piso, uno interior al reves y un eco tenue arriba
        float[] scale = {1.0F, 0.52F, 0.78F};
        float[] height = {0.03F, 0.30F, 0.95F};
        float[] bright = {1.0F, 0.75F, 0.30F};
        float[] spin = {1.1F, -2.4F, 0.6F};
        for (int i = 0; i < 3; i++) {
            float local = Mth.clamp((age - i * 3.0F) / 8.0F, 0.0F, 1.0F);
            if (local <= 0.0F) {
                continue;
            }
            // se abre pasandose un poco y vuelve
            float open = 1.0F + 2.4F * (float) Math.pow(local - 1.0F, 3) + 1.4F * (local - 1.0F) * (local - 1.0F);
            // el piso lleva el sello propio de la escuela; las capas de arriba, el aro
            vc = buffer.getBuffer(DemonRenderTypes.additive(i == 0 ? ground : ring(t)));
            pose.pushPose();
            pose.translate(0.0D, height[i] * local + 0.02D, 0.0D);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            // gira rapido al abrirse y despues se asienta, para que las runas se puedan leer
            float turn = spin[i] * (age + 14.0F * (1.0F - (float) Math.exp(-age / 5.0F)) * 3.0F);
            if (!t.holy) {
                turn += 3.0F * Mth.sin(age * 0.9F + i * 2.0F);
            }
            pose.mulPose(Axis.ZP.rotationDegrees(turn));
            DemonFx.quad(vc, pose, size * scale[i] * open, 255, 255, 255, (int) (240 * f * bright[i]));
            pose.popPose();
        }
        if (t.holy) {
            // destello de estrella en el centro, pulsa suave
            VertexConsumer st = buffer.getBuffer(DemonRenderTypes.additive(t.star));
            pose.pushPose();
            pose.translate(0.0D, 0.06D, 0.0D);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(age * 3.0F));
            DemonFx.quad(st, pose, size * (0.30F + 0.05F * Mth.sin(age * 0.2F)), 255, 255, 255, (int) (200 * f));
            pose.popPose();
        } else {
            // esquirlas que se desprenden del borde y suben, cada una a su ritmo
            VertexConsumer sh = buffer.getBuffer(DemonRenderTypes.additive(DEMON_CORE));
            for (int i = 0; i < 7; i++) {
                float h = DemonFx.hash(i * 9 + 1);
                float h2 = DemonFx.hash(i * 5 + 7);
                float rise = (age * (0.035F + 0.03F * h) + h2) % 1.0F;
                float ang = i * 51.4F + h * 40.0F + age * 2.0F;
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(ang));
                pose.translate(0.0D, 0.1D + rise * 1.9D, size * (0.45F + 0.5F * h2));
                pose.mulPose(Axis.XP.rotationDegrees(-90.0F + 15.0F * h));
                DemonFx.shardMesh(sh, pose, 0.03F + 0.035F * h, 0.10F + 0.12F * h2, 255, 190, 150,
                        (int) (230 * f * Mth.sin((float) Math.PI * rise)));
                pose.popPose();
            }
        }
    }

    /** Aros que suben por el cuerpo del objetivo. */
    public static void risingRings(Theme t, float size, float height, float age, int life, PoseStack pose, MultiBufferSource buffer) {
        float f = fade(age, life, 3.0F, 10.0F);
        if (f <= 0.01F) {
            return;
        }
        VertexConsumer vc = buffer.getBuffer(DemonRenderTypes.additive(ring(t)));
        float h = Math.max(1.0F, height);
        for (int i = 0; i < 3; i++) {
            float frac = (age * 0.022F + i / 3.0F) % 1.0F;
            pose.pushPose();
            pose.translate(0.0D, frac * h, 0.0D);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            float dir = i % 2 == 0 ? 1.0F : -1.0F;
            pose.mulPose(Axis.ZP.rotationDegrees(dir * age * (t.holy ? 6.0F : 14.0F) + (t.holy ? 0 : 30.0F * Mth.sin(age * 0.2F + i))));
            float s = size * (1.15F - 0.3F * frac);
            DemonFx.quad(vc, pose, s, 255, 255, 255, (int) (230 * f * Mth.sin((float) Math.PI * frac)));
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ columna

    public static void pillar(Theme t, float size, float height, float age, int life, PoseStack pose, MultiBufferSource buffer) {
        float f = fade(age, life, 2.0F, Math.max(5.0F, life * 0.3F));
        if (f <= 0.01F) {
            return;
        }
        if (t.holy) {
            holyColumn(t, size, height, age, f, pose, buffer);
        } else {
            spikes(size, height, age, life, pose, buffer);
        }
    }

    /** Demonio: espinas que revientan del piso a alturas y ritmos distintos, con grietas en la base. */
    private static void spikes(float size, float height, float age, int life, PoseStack pose, MultiBufferSource buffer) {
        float up = ease(age / 5.0F);
        float down = Mth.clamp((life - age) / 7.0F, 0.0F, 1.0F);
        float k = up * down;
        VertexConsumer dark = buffer.getBuffer(RenderType.entityTranslucent(DEMON_SHELL));
        VertexConsumer glow = buffer.getBuffer(DemonRenderTypes.additive(DEMON_CORE));
        VertexConsumer cracks = buffer.getBuffer(DemonRenderTypes.additive(DEMON_RING));
        int n = 9;
        for (int i = 0; i < n; i++) {
            float h = DemonFx.hash(i * 7 + 1);
            float h2 = DemonFx.hash(i * 11 + 4);
            float h3 = DemonFx.hash(i * 3 + 2);
            float delay = h3 * 0.35F;
            float kk = ease((k - delay) / (1.0F - delay));
            if (kk <= 0.01F) {
                continue;
            }
            float ang = i * (360.0F / n) + h * 30.0F;
            float rad = size * (i == 0 ? 0.0F : 0.25F + 0.7F * h2);
            float tall = height * (0.4F + 0.6F * h2) * kk * (1.0F + 0.04F * Mth.sin(age * 1.3F + i));
            float len = tall / 1.55F;
            float w = (0.10F + 0.11F * h) * size * 0.9F + 0.05F;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(ang));
            pose.translate(0.0D, 0.0D, rad);
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F + 8.0F + 20.0F * h3));
            pose.translate(0.0D, 0.0D, len * 0.55F);
            DemonFx.shardMesh(dark, pose, w * 1.3F, len, 255, 255, 255, 235);
            DemonFx.shardMesh(glow, pose, w * 0.8F, len * 0.98F, 255, 255, 255, 210);
            pose.popPose();
        }
        // grietas de la base
        pose.pushPose();
        pose.translate(0.0D, 0.04D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(age * 5.0F));
        DemonFx.quad(cracks, pose, size * (0.9F + 0.5F * up), 255, 255, 255, (int) (230 * down * Mth.clamp(age / 2.0F, 0.0F, 1.0F)));
        pose.popPose();
    }

    /** Sagrado: columna de halos que suben, con eje de luz y destello en la base. */
    private static void holyColumn(Theme t, float size, float height, float age, float f, PoseStack pose, MultiBufferSource buffer) {
        float grow = ease(age / 4.0F);
        float h = height * (0.3F + 0.7F * grow);
        VertexConsumer rings = buffer.getBuffer(DemonRenderTypes.additive(t.ring));
        for (int i = 0; i < 7; i++) {
            float frac = (i / 7.0F + age * 0.012F) % 1.0F;
            pose.pushPose();
            pose.translate(0.0D, frac * h, 0.0D);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees((i % 2 == 0 ? 1 : -1) * age * 5.0F));
            DemonFx.quad(rings, pose, size * (1.05F - 0.4F * frac), 255, 255, 255, (int) (230 * f * Mth.sin((float) Math.PI * frac)));
            pose.popPose();
        }
        // eje de luz: dos cintas verticales cruzadas
        VertexConsumer beam = buffer.getBuffer(DemonRenderTypes.additive(t.trail));
        for (int c = 0; c < 2; c++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(90.0F * c + age * 2.0F));
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            float hw = size * 0.55F * (0.9F + 0.1F * Mth.sin(age * 0.5F + c));
            int a = (int) (215 * f);
            DemonFx.vtx(beam, m, n, new Vec3(-hw, 0, 0), 0.0F, 0.0F, 255, 255, 255, a);
            DemonFx.vtx(beam, m, n, new Vec3(hw, 0, 0), 0.0F, 1.0F, 255, 255, 255, a);
            DemonFx.vtx(beam, m, n, new Vec3(hw * 0.5F, h, 0), 1.0F, 1.0F, 255, 255, 255, 0);
            DemonFx.vtx(beam, m, n, new Vec3(-hw * 0.5F, h, 0), 1.0F, 0.0F, 255, 255, 255, 0);
            pose.popPose();
        }
        VertexConsumer st = buffer.getBuffer(DemonRenderTypes.additive(t.star));
        pose.pushPose();
        pose.translate(0.0D, 0.08D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(age * 4.0F));
        DemonFx.quad(st, pose, size * 1.4F, 255, 255, 255, (int) (210 * f));
        pose.popPose();
    }

    // ------------------------------------------------------------------ explosion sagrada

    /** Destello de estrella, halos que se expanden y cristales despedidos. */
    public static void holyBlast(float size, float age, int life, PoseStack pose, MultiBufferSource buffer) {
        float t = Mth.clamp(age / life, 0.0F, 1.0F);
        float out = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        float fade = (float) Math.pow(1.0F - t, 1.3F);

        // estrella que mira a la camara: nace grande y se afina
        VertexConsumer st = buffer.getBuffer(DemonRenderTypes.additive(HOLY.star));
        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        pose.mulPose(Axis.ZP.rotationDegrees(age * 6.0F));
        DemonFx.quad(st, pose, size * (0.55F + 1.0F * out), 255, 255, 255, (int) (255 * (1.0F - t * t)));
        pose.popPose();

        // halos: uno horizontal, uno vertical
        VertexConsumer rings = buffer.getBuffer(DemonRenderTypes.additive(HOLY.ring));
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            if (i == 0) {
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(age * 10.0F));
            }
            pose.mulPose(Axis.ZP.rotationDegrees(age * (i == 0 ? 9.0F : -7.0F)));
            DemonFx.quad(rings, pose, size * (0.3F + (1.2F - 0.25F * i) * out), 255, 255, 255, (int) (235 * fade));
            pose.popPose();
        }

        // cristales
        VertexConsumer cr = buffer.getBuffer(DemonRenderTypes.additive(HOLY.core));
        for (int i = 0; i < 10; i++) {
            float h = DemonFx.hash(i * 17 + 2);
            float h2 = DemonFx.hash(i * 29 + 9);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((i * 137.5F + 30.0F * h) % 360.0F));
            pose.mulPose(Axis.XP.rotationDegrees(-5.0F - 60.0F * h2));
            pose.translate(0.0D, 0.0D, size * (0.35F + 1.1F * h) * out);
            pose.mulPose(Axis.ZP.rotationDegrees(age * (25.0F + 30.0F * h2)));
            float k = 1.0F - 0.55F * t;
            DemonFx.shardMesh(cr, pose, (0.03F + 0.04F * h2) * k, (0.10F + 0.16F * h) * k, 255, 255, 255, (int) (240 * fade));
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ atadura (de la mano al objetivo)

    public static void tether(Theme t, SpellFormEntity e, float pt, PoseStack pose, MultiBufferSource buffer, float age, int life) {
        Entity owner = e.level().getEntity(e.getOwnerEntityId());
        Entity target = e.level().getEntity(e.getTargetEntityId());
        if (owner == null || target == null) {
            return;
        }
        Vec3 here = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()));
        Vec3 from = owner.getEyePosition(pt).add(owner.getViewVector(pt).scale(0.55D)).add(0.0D, -0.3D, 0.0D).subtract(here);
        Vec3 tp = new Vec3(Mth.lerp(pt, target.xo, target.getX()), Mth.lerp(pt, target.yo, target.getY()), Mth.lerp(pt, target.zo, target.getZ()));
        Vec3 to = tp.add(0.0D, target.getBbHeight() * 0.55D, 0.0D).subtract(here);

        float f = fade(age, life, 1.0F, 5.0F);
        float reach = ease(age / 3.5F);
        Vec3 end = from.add(to.subtract(from).scale(reach));
        Vec3 axis = end.subtract(from);
        if (axis.lengthSqr() < 1.0E-4D) {
            return;
        }
        Vec3 dir = axis.normalize();
        Vec3 up = Math.abs(dir.y) > 0.95D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 p1 = dir.cross(up).normalize();
        Vec3 p2 = dir.cross(p1).normalize();
        int segs = 14;
        Vec3[] pts = new Vec3[segs + 1];
        int frame = (int) (age * 0.8F);
        for (int i = 0; i <= segs; i++) {
            float u = i / (float) segs;
            Vec3 base = from.add(axis.scale(u));
            float env = Mth.sin((float) Math.PI * u);
            Vec3 off;
            if (t.holy) {
                float amp = 0.07F * env;
                off = p1.scale(amp * Mth.sin(u * 9.0F - age * 0.6F)).add(p2.scale(amp * Mth.cos(u * 9.0F - age * 0.6F)));
            } else {
                float amp = 0.26F * env * (1.0F - 0.6F * reach);
                float a = (DemonFx.hash(i * 17 + frame * 31) - 0.5F) * 2.0F;
                float b = (DemonFx.hash(i * 23 + frame * 13 + 5) - 0.5F) * 2.0F;
                off = p1.scale(amp * a).add(p2.scale(amp * b));
            }
            pts[i] = base.add(off);
        }
        VertexConsumer vc = buffer.getBuffer(DemonRenderTypes.additive(trailTex(t)));
        float w = (t.holy ? 0.10F : 0.13F) * (1.0F - 0.4F * Mth.clamp(age / life, 0.0F, 1.0F));
        ribbon(vc, pose, pts, w, (int) (240 * f), age * (t.holy ? 0.12F : 0.4F));

        // remate en el objetivo
        if (reach > 0.9F) {
            pose.pushPose();
            pose.translate(end.x, end.y, end.z);
            if (t.holy) {
                VertexConsumer st = buffer.getBuffer(DemonRenderTypes.additive(HOLY.star));
                pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
                DemonFx.quad(st, pose, 0.55F + 0.1F * Mth.sin(age), 255, 255, 255, (int) (230 * f));
            } else {
                VertexConsumer rg = buffer.getBuffer(DemonRenderTypes.additive(DEMON_RING));
                pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
                pose.mulPose(Axis.ZP.rotationDegrees(age * 40.0F));
                DemonFx.quad(rg, pose, 0.45F, 255, 255, 255, (int) (230 * f));
            }
            pose.popPose();
        }
    }

    /** Cinta con volumen: dos tiras cruzadas a lo largo de los puntos. */
    static void ribbon(VertexConsumer c, PoseStack pose, Vec3[] pts, float width, int alpha, float scroll) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        int cnt = pts.length;
        for (int i = 0; i < cnt - 1; i++) {
            Vec3 a = pts[i];
            Vec3 b = pts[i + 1];
            Vec3 d = b.subtract(a);
            if (d.lengthSqr() < 1.0E-8D) {
                continue;
            }
            d = d.normalize();
            Vec3 up = Math.abs(d.y) > 0.95D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 q1 = d.cross(up).normalize();
            Vec3 q2 = d.cross(q1).normalize();
            float t0 = i / (float) (cnt - 1);
            float t1 = (i + 1) / (float) (cnt - 1);
            float w0 = width * (0.45F + 0.55F * Mth.sin((float) Math.PI * t0 * 0.999F + 0.05F));
            float w1 = width * (0.45F + 0.55F * Mth.sin((float) Math.PI * t1 * 0.999F + 0.05F));
            float u0 = (t0 * 2.0F + scroll) % 1.0F;
            float u1 = u0 + (t1 - t0) * 2.0F;
            for (Vec3 p : new Vec3[]{q1, q2}) {
                DemonFx.vtx(c, m, n, a.add(p.scale(w0)), u0, 0.0F, 255, 255, 255, alpha);
                DemonFx.vtx(c, m, n, a.subtract(p.scale(w0)), u0, 1.0F, 255, 255, 255, alpha);
                DemonFx.vtx(c, m, n, b.subtract(p.scale(w1)), u1, 1.0F, 255, 255, 255, alpha);
                DemonFx.vtx(c, m, n, b.add(p.scale(w1)), u1, 0.0F, 255, 255, 255, alpha);
            }
        }
    }

    // ------------------------------------------------------------------ alas

    /** Alas de plumas: se despliegan, aletean y siguen al lanzador. */
    public static void wings(SpellFormEntity e, float pt, PoseStack pose, MultiBufferSource buffer, float age, int life) {
        Entity owner = e.level().getEntity(e.getOwnerEntityId());
        if (!(owner instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }
        float f = fade(age, life, 6.0F, 8.0F);
        if (f <= 0.01F) {
            return;
        }
        Vec3 here = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()));
        Vec3 op = new Vec3(Mth.lerp(pt, living.xo, living.getX()), Mth.lerp(pt, living.yo, living.getY()), Mth.lerp(pt, living.zo, living.getZ()));
        float yaw = Mth.rotLerp(pt, living.yBodyRotO, living.yBodyRot);
        float spread = ease(age / 7.0F);
        float flap = 20.0F * Mth.sin(age * 0.8F) * (0.4F + 0.6F * spread);

        pose.pushPose();
        pose.translate(op.x - here.x, op.y - here.y + (living.isCrouching() ? 1.15D : 1.38D), op.z - here.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(0.0D, 0.0D, -0.2D);
        VertexConsumer vc = buffer.getBuffer(DemonRenderTypes.additive(HOLY.feather));
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            if (side < 0) {
                pose.scale(-1.0F, 1.0F, 1.0F);
            }
            pose.mulPose(Axis.ZP.rotationDegrees(24.0F + flap));
            pose.mulPose(Axis.YP.rotationDegrees(16.0F));
            for (int row = 1; row >= 0; row--) {
                int cnt = row == 0 ? 7 : 6;
                for (int k = 0; k < cnt; k++) {
                    float u = k / (float) (cnt - 1);
                    float phi = Mth.lerp(u, 72.0F, -48.0F) * (0.35F + 0.65F * spread) + 3.0F * Mth.sin(age * 0.8F + k + row * 2.0F);
                    float lenBase = 0.55F + 1.15F * Mth.sin((float) Math.PI * (0.12F + 0.72F * u));
                    float len = lenBase * (row == 0 ? 1.0F : 0.55F) * (0.3F + 0.7F * spread);
                    float hw = (0.13F + 0.05F * len) * (row == 0 ? 1.0F : 0.9F);
                    float ph = (float) Math.toRadians(phi + (row == 1 ? 4.0F : 0.0F));
                    Vec3 d = new Vec3(Mth.cos(ph), Mth.sin(ph), 0.0D);
                    Vec3 pr = new Vec3(-Mth.sin(ph), Mth.cos(ph), 0.0D);
                    Vec3 root = new Vec3(0.0D, 0.0D, row == 1 ? 0.02D : 0.0D);
                    Vec3 tip = root.add(d.scale(len)).add(0.0D, 0.0D, -0.12D * len);
                    Matrix4f m = pose.last().pose();
                    Matrix3f n = pose.last().normal();
                    int a = (int) (235 * f * (row == 0 ? 1.0F : 0.85F));
                    DemonFx.vtx(vc, m, n, root.subtract(pr.scale(hw * 0.6D)), 0.0F, 1.0F, 255, 255, 255, a);
                    DemonFx.vtx(vc, m, n, root.add(pr.scale(hw * 0.6D)), 1.0F, 1.0F, 255, 255, 255, a);
                    DemonFx.vtx(vc, m, n, tip.add(pr.scale(hw)), 1.0F, 0.0F, 255, 255, 255, a);
                    DemonFx.vtx(vc, m, n, tip.subtract(pr.scale(hw)), 0.0F, 0.0F, 255, 255, 255, a);
                }
            }
            pose.popPose();
        }
        pose.popPose();
    }
}
