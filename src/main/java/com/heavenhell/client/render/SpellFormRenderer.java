package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.SpellFormEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import com.heavenhell.client.render.vfx.ArcaneFx;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Dibuja las formas de magia (SpellFormEntity) con geometría propia:
 * <ul>
 *   <li><b>Columna de llamas</b>: tres tubos anidados que ondulan, giran en sentidos distintos y arrastran una textura de
 *       llamas hacia arriba; una pasada con cuerpo y otra aditiva para el brillo.</li>
 *   <li><b>Sello</b>: la figura geométrica de la escuela, dos capas que giran en sentido contrario y un halo.</li>
 *   <li><b>Aros</b>: sellos que suben por el cuerpo del marcado.</li>
 *   <li><b>Cadena</b>: eslabones de oro con peso (cuelgan al salir y se tensan), un collar que se cierra sobre el objetivo.</li>
 * </ul>
 */
public class SpellFormRenderer extends EntityRenderer<SpellFormEntity> {

    private static final String[] NAMES = {"umbra", "soul", "holy"};
    private static final ResourceLocation[] FLAME = new ResourceLocation[3];
    private static final ResourceLocation[] SIGIL = new ResourceLocation[3];
    private static final ResourceLocation CHAIN = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/fx_chain.png");

    static {
        for (int i = 0; i < 3; i++) {
            FLAME[i] = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/fx_flame_" + NAMES[i] + ".png");
            SIGIL[i] = new ResourceLocation(HeavenHellMod.MODID, "textures/entity/fx_sigil_" + NAMES[i] + ".png");
        }
    }

    private static final int LIGHT = LightTexture.FULL_BRIGHT;

    public SpellFormRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellFormEntity entity) {
        return FLAME[Mth.clamp(entity.getSchool(), 0, 2)];
    }

    @Override
    public boolean shouldRender(SpellFormEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(SpellFormEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        float age = e.tickCount + pt;
        float life = e.getLife();
        int school = Mth.clamp(e.getSchool(), 0, 2);
        switch (e.getKind()) {
            case SpellFormEntity.FLAME -> ArcaneFx.pillar(ArcaneFx.theme(school), e.getSize(), e.getHeight2(), age, (int) life, pose, buffer);
            case SpellFormEntity.CIRCLE -> ArcaneFx.sigil(ArcaneFx.theme(school), e.getSize(), age, (int) life, pose, buffer);
            case SpellFormEntity.RINGS -> ArcaneFx.risingRings(ArcaneFx.theme(school), e.getSize(), e.getHeight2(), age, (int) life, pose, buffer);
            case SpellFormEntity.CHAIN -> chain(e, school, age, life, pt, pose, buffer);
            case SpellFormEntity.BLAST -> {
                if (ArcaneFx.theme(school).holy()) {
                    ArcaneFx.holyBlast(e.getSize(), age, (int) life, pose, buffer);
                } else {
                    com.heavenhell.client.render.vfx.DemonFx.blast(e.getSize(), age, (int) life, pose, buffer);
                }
            }
            case SpellFormEntity.TETHER -> ArcaneFx.tether(ArcaneFx.theme(school), e, pt, pose, buffer, age, (int) life);
            case SpellFormEntity.WINGS -> ArcaneFx.wings(e, pt, pose, buffer, age, (int) life);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ columna de llamas

    private void flame(SpellFormEntity e, int school, float age, float life, PoseStack pose, MultiBufferSource buffer) {
        float size = e.getSize();
        float height = e.getHeight2();
        float grow = ease(Mth.clamp(age / 5.0F, 0.0F, 1.0F));
        float h = height * (0.25F + 0.75F * grow);
        float a0 = Mth.clamp((life - age) / Math.max(5.0F, life * 0.3F), 0.0F, 1.0F) * Mth.clamp(age / 2.0F, 0.0F, 1.0F);
        if (a0 <= 0.01F) {
            return;
        }
        float[] rf = {1.0F, 0.68F, 0.42F};
        float[] sp = {0.016F, 0.025F, 0.037F};
        float[] rot = {1.0F, -1.35F, 1.9F};
        float[] al = {0.80F, 0.72F, 0.66F};
        ResourceLocation tex = FLAME[school];
        for (int layer = 0; layer < 3; layer++) {
            for (int pass = 0; pass < 2; pass++) {
                VertexConsumer vc = buffer.getBuffer(pass == 0 ? RenderType.entityTranslucent(tex) : RenderType.energySwirl(tex, 0.0F, 0.0F));
                tube(vc, pose.last(), size * rf[layer], h * (1.0F - 0.07F * layer), age, sp[layer], rot[layer] * age * 0.05F,
                        al[layer] * a0 * (pass == 0 ? 1.0F : 0.65F), layer);
            }
        }
    }

    private void tube(VertexConsumer vc, PoseStack.Pose pose, float r0, float h, float age, float scroll, float rotation, float alpha, int layer) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        final int seg = 14;
        final int rings = 7;
        for (int j = 0; j < rings; j++) {
            float t0 = j / (float) rings;
            float t1 = (j + 1) / (float) rings;
            for (int i = 0; i < seg; i++) {
                float a0 = i / (float) seg;
                float a1 = (i + 1) / (float) seg;
                float[] p00 = tubePoint(r0, h, a0, t0, age, rotation, layer);
                float[] p10 = tubePoint(r0, h, a1, t0, age, rotation, layer);
                float[] p11 = tubePoint(r0, h, a1, t1, age, rotation, layer);
                float[] p01 = tubePoint(r0, h, a0, t1, age, rotation, layer);
                float v0 = (1.0F - t0) * 0.9F + age * scroll;
                float v1 = (1.0F - t1) * 0.9F + age * scroll;
                float u0 = a0 * 1.0F + layer * 0.31F;
                float u1 = a1 * 1.0F + layer * 0.31F;
                float al0 = alphaAt(t0) * alpha;
                float al1 = alphaAt(t1) * alpha;
                float b0 = 1.0F - 0.30F * t0;
                float b1 = 1.0F - 0.30F * t1;
                vtx(vc, m, n, p00, u0, v0, b0, b0, b0, al0, 0, 1, 0);
                vtx(vc, m, n, p10, u1, v0, b0, b0, b0, al0, 0, 1, 0);
                vtx(vc, m, n, p11, u1, v1, b1, b1, b1, al1, 0, 1, 0);
                vtx(vc, m, n, p01, u0, v1, b1, b1, b1, al1, 0, 1, 0);
            }
        }
    }

    private static float alphaAt(float t) {
        return (1.0F - (float) Math.pow(t, 1.7D)) * Mth.clamp(0.35F + t * 8.0F, 0.0F, 1.0F);
    }

    private static float[] tubePoint(float r0, float h, float a01, float t, float age, float rotation, int layer) {
        float a = a01 * Mth.TWO_PI + rotation;
        float rad = Mth.lerp((float) Math.pow(t, 0.75D), r0, r0 * 0.40F);
        rad *= 1.0F + 0.14F * Mth.sin(a * 3.0F + t * 5.0F + age * 0.30F + layer) + 0.07F * Mth.sin(a * 5.0F - age * 0.21F + t * 3.0F);
        return new float[]{Mth.cos(a) * rad, t * h, Mth.sin(a) * rad};
    }

    // ------------------------------------------------------------------ sello

    private void circle(SpellFormEntity e, int school, float age, float life, PoseStack pose, MultiBufferSource buffer) {
        float reveal = ease(Mth.clamp(age / 6.0F, 0.0F, 1.0F));
        float fade = Mth.clamp((life - age) / 8.0F, 0.0F, 1.0F);
        if (fade <= 0.01F) {
            return;
        }
        float s = e.getSize() * (0.35F + 0.65F * reveal);
        VertexConsumer vc = buffer.getBuffer(RenderType.energySwirl(SIGIL[school], 0.0F, 0.0F));
        flatSigil(vc, pose, s, age * 1.6F, 0.03F, 0.95F * fade * reveal);
        flatSigil(vc, pose, s * 0.64F, -age * 2.4F, 0.035F, 0.80F * fade * reveal);
        flatSigil(vc, pose, s * 1.22F, age * 0.5F, 0.025F, 0.30F * fade * reveal);
    }

    private void rings(SpellFormEntity e, int school, float age, float life, PoseStack pose, MultiBufferSource buffer) {
        float fade = Mth.clamp((life - age) / 8.0F, 0.0F, 1.0F) * Mth.clamp(age / 3.0F, 0.0F, 1.0F);
        if (fade <= 0.01F) {
            return;
        }
        VertexConsumer vc = buffer.getBuffer(RenderType.energySwirl(SIGIL[school], 0.0F, 0.0F));
        float h = e.getHeight2();
        float r = e.getSize();
        for (int k = 0; k < 3; k++) {
            float phase = (age * 0.045F + k / 3.0F) % 1.0F;
            float y = h * phase + 0.04F;
            float a = Mth.sin(phase * Mth.PI) * fade;
            flatSigil(vc, pose, r * (0.9F + 0.25F * Mth.sin(age * 0.2F + k)), age * (4.0F + k * 1.5F) * (k % 2 == 0 ? 1.0F : -1.0F), y, 0.85F * a);
        }
    }

    private void flatSigil(VertexConsumer vc, PoseStack pose, float s, float degrees, float y, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(degrees));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f n = last.normal();
        vtx(vc, m, n, new float[]{-s, y, -s}, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, alpha, 0, 1, 0);
        vtx(vc, m, n, new float[]{-s, y, s}, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, alpha, 0, 1, 0);
        vtx(vc, m, n, new float[]{s, y, s}, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, alpha, 0, 1, 0);
        vtx(vc, m, n, new float[]{s, y, -s}, 1.0F, 0.0F, 1.0F, 1.0F, 1.0F, alpha, 0, 1, 0);
        pose.popPose();
    }

    // ------------------------------------------------------------------ cadena

    private void chain(SpellFormEntity e, int school, float age, float life, float pt, PoseStack pose, MultiBufferSource buffer) {
        Entity owner = e.level().getEntity(e.getOwnerEntityId());
        Entity target = e.level().getEntity(e.getTargetEntityId());
        if (owner == null || target == null) {
            return;
        }
        Vec3 base = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()));
        Vec3 hand = handPos(owner, pt).subtract(base);
        double ty = Mth.lerp(pt, target.yo, target.getY());
        Vec3 chest = new Vec3(Mth.lerp(pt, target.xo, target.getX()), ty + target.getBbHeight() * 0.5D, Mth.lerp(pt, target.zo, target.getZ())).subtract(base);
        float reach = ease(Mth.clamp(age / 5.0F, 0.0F, 1.0F));
        float fade = Mth.clamp((life - age) / 6.0F, 0.0F, 1.0F);
        if (fade <= 0.01F) {
            return;
        }
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(CHAIN));
        Vec3 end = hand.add(chest.subtract(hand).scale(reach));
        Vec3 span = end.subtract(hand);
        double len = span.length();
        if (len > 0.2D) {
            int n = Math.max(2, (int) Math.ceil(len / 0.30D));
            float sagAmt = (float) ((1.0F - reach * 0.72F) * Math.min(0.5D, len * 0.12D) + 0.03D * Math.sin(age * 0.5F));
            Vec3 dirN = span.normalize();
            for (int i = 0; i < n; i++) {
                double f = (i + 0.5D) / n;
                double sag = Math.sin(Math.PI * f) * sagAmt;
                Vec3 p = hand.add(span.scale(f)).add(0.0D, -sag, 0.0D);
                double slope = -Math.PI / Math.max(len, 0.1D) * Math.cos(Math.PI * f) * sagAmt;
                Vec3 tangent = dirN.add(0.0D, slope, 0.0D).normalize();
                link(vc, pose, p, tangent, (i & 1) == 0 ? 0.0F : 90.0F, fade);
            }
        }
        // collar: se cierra sobre el objetivo y vibra al apretar
        float tight = 1.0F - ease(Mth.clamp((age - 4.0F) / 6.0F, 0.0F, 1.0F));
        float rad = target.getBbWidth() * 0.75F + 0.1F;
        for (int ring = 0; ring < 2; ring++) {
            float hy = ring == 0 ? 0.55F : 0.22F;
            float rr = rad * (ring == 0 ? 1.0F : 0.85F) * (1.0F + 0.5F * tight) * (1.0F + 0.02F * Mth.sin(age * 1.7F));
            Vec3 c = new Vec3(chest.x, chest.y - target.getBbHeight() * 0.5D + target.getBbHeight() * hy, chest.z);
            int m = 11;
            for (int j = 0; j < m; j++) {
                float a = j / (float) m * Mth.TWO_PI + age * 0.04F * (ring == 0 ? 1.0F : -1.0F);
                Vec3 p = c.add(Mth.cos(a) * rr, Mth.sin(a * 2.0F + ring) * 0.035D, Mth.sin(a) * rr);
                Vec3 tangent = new Vec3(-Mth.sin(a), 0.0D, Mth.cos(a));
                link(vc, pose, p, tangent, (j & 1) == 0 ? 0.0F : 90.0F, fade * reach);
            }
        }
    }

    private static Vec3 handPos(Entity owner, float pt) {
        Vec3 look = owner.getViewVector(pt);
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        right = right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        return owner.getEyePosition(pt).add(look.scale(0.6D)).add(right.scale(0.28D)).add(0.0D, -0.36D, 0.0D);
    }

    private void link(VertexConsumer vc, PoseStack pose, Vec3 p, Vec3 tangent, float roll, float scale) {
        if (scale <= 0.02F) {
            return;
        }
        pose.pushPose();
        pose.translate(p.x, p.y, p.z);
        pose.mulPose(new Quaternionf().rotationTo(1.0F, 0.0F, 0.0F, (float) tangent.x, (float) tangent.y, (float) tangent.z));
        pose.mulPose(Axis.XP.rotationDegrees(roll));
        pose.scale(scale, scale, scale);
        PoseStack.Pose last = pose.last();
        final float L = 0.20F;
        final float W = 0.12F;
        final float T = 0.036F;
        box(vc, last, -L / 2, -T / 2, W / 2 - T, L / 2, T / 2, W / 2);
        box(vc, last, -L / 2, -T / 2, -W / 2, L / 2, T / 2, -W / 2 + T);
        box(vc, last, L / 2 - T, -T / 2, -W / 2 + T, L / 2, T / 2, W / 2 - T);
        box(vc, last, -L / 2, -T / 2, -W / 2 + T, -L / 2 + T, T / 2, W / 2 - T);
        pose.popPose();
    }

    /** Caja con el tono de cada cara tomado de una banda de la textura: arriba clara, costados medios, abajo oscura. */
    private void box(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        float top = bandV(5);
        float up = bandV(4);
        float side = bandV(3);
        float end = bandV(2);
        float down = bandV(1);
        face(vc, m, n, new float[]{x0, y1, z0}, new float[]{x0, y1, z1}, new float[]{x1, y1, z1}, new float[]{x1, y1, z0}, top, 0, 1, 0);
        face(vc, m, n, new float[]{x0, y0, z0}, new float[]{x1, y0, z0}, new float[]{x1, y0, z1}, new float[]{x0, y0, z1}, down, 0, -1, 0);
        face(vc, m, n, new float[]{x0, y0, z1}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x0, y1, z1}, up, 0, 0, 1);
        face(vc, m, n, new float[]{x1, y0, z0}, new float[]{x0, y0, z0}, new float[]{x0, y1, z0}, new float[]{x1, y1, z0}, side, 0, 0, -1);
        face(vc, m, n, new float[]{x1, y0, z1}, new float[]{x1, y0, z0}, new float[]{x1, y1, z0}, new float[]{x1, y1, z1}, end, 1, 0, 0);
        face(vc, m, n, new float[]{x0, y0, z0}, new float[]{x0, y0, z1}, new float[]{x0, y1, z1}, new float[]{x0, y1, z0}, end, -1, 0, 0);
    }

    private static float bandV(int band) {
        return (band * 2 + 1) / 16.0F;
    }

    private void face(VertexConsumer vc, Matrix4f m, Matrix3f n, float[] a, float[] b, float[] c, float[] d, float v, float nx, float ny, float nz) {
        vtx(vc, m, n, a, 0.25F, v, 1.0F, 1.0F, 1.0F, 1.0F, nx, ny, nz);
        vtx(vc, m, n, b, 0.75F, v, 1.0F, 1.0F, 1.0F, 1.0F, nx, ny, nz);
        vtx(vc, m, n, c, 0.75F, v, 1.0F, 1.0F, 1.0F, 1.0F, nx, ny, nz);
        vtx(vc, m, n, d, 0.25F, v, 1.0F, 1.0F, 1.0F, 1.0F, nx, ny, nz);
    }

    // ------------------------------------------------------------------ utilidades

    private static void vtx(VertexConsumer vc, Matrix4f m, Matrix3f n, float[] p, float u, float v,
                            float r, float g, float b, float a, float nx, float ny, float nz) {
        vc.vertex(m, p[0], p[1], p[2]).color(r, g, b, Mth.clamp(a, 0.0F, 1.0F)).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LIGHT).normal(n, nx, ny, nz).endVertex();
    }

    private static float ease(float t) {
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }
}
