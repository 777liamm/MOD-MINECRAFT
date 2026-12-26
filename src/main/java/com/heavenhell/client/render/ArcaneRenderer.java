package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.ArcaneEntity;
import com.heavenhell.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Elementos hechos de cubos (fuego, hielo, viento, agua, panel) y las armas de maná en movimiento. */
public class ArcaneRenderer extends EntityRenderer<ArcaneEntity> {

    private static final ResourceLocation FIRE = tex("elem_fire");
    private static final ResourceLocation ICE = tex("elem_ice");
    private static final ResourceLocation WIND = tex("elem_wind");
    private static final ResourceLocation WATER = tex("elem_water");
    private static final ResourceLocation PANEL = tex("barrier");
    private static final ResourceLocation EDGE = tex("barrier_edge");

    private final ItemRenderer items;

    public ArcaneRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(ArcaneEntity entity) {
        return FIRE;
    }

    @Override
    public boolean shouldRender(ArcaneEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ArcaneEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt;
        pose.pushPose();
        switch (e.getKind()) {
            case FIRE -> fire(e, age, pose, buffers);
            case ICE -> ice(e, pose, buffers);
            case WIND -> wind(e, age, pose, buffers);
            case WAVE -> wave(e, age, pose, buffers);
            case PANEL -> panel(e, age, pose, buffers);
            case SWING -> swing(e, age, pt, pose, buffers);
            case THRUST -> thrust(e, age, pt, pose, buffers);
            case SLAM -> slam(e, age, pt, pose, buffers);
            case RAIN_SWORD -> rain(e, ModItems.MANA_SWORD.get(), age, pose, buffers);
            case RAIN_SPEAR -> rain(e, ModItems.MANA_SPEAR.get(), age, pose, buffers);
            case RAIN_HAMMER -> rain(e, ModItems.MANA_HAMMER.get(), age, pose, buffers);
            case BOLT -> ArcaneZones.bolt(e, age, pose, buffers);
            case NOVA -> ArcaneZones.nova(age, pose, buffers);
            case FLAME_RING -> ArcaneZones.flameRing(age, pose, buffers);
            case MARK -> ArcaneZones.mark(age, pose, buffers);
            case METEOR -> ArcaneZones.meteor(age, pose, buffers);
            case ICE_SPIKES -> ArcaneZones.iceSpikes(age, pose, buffers);
            case ICE_FALL -> ArcaneZones.iceFall(e, pose, buffers);
            case GUST -> ArcaneZones.gust(age, pose, buffers);
            case TORNADO -> ArcaneZones.tornado(age, pose, buffers);
            case BUBBLE -> ArcaneZones.bubble(age, pose, buffers);
            case WHIRLPOOL -> ArcaneZones.whirlpool(age, pose, buffers);
            case BLADE_RING -> {
                for (int i = 0; i < 10; i++) {
                    // hojas de maná que brotan del suelo en círculo, inclinadas hacia afuera
                    float rise = Mth.clamp((age - (i % 3)) / 4.0F, 0.0F, 1.0F) * Mth.clamp((34.0F - age) / 6.0F, 0.0F, 1.0F);
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(i * 36.0F));
                    pose.translate(0.0F, -1.3F + 2.2F * rise, 3.2F);
                    pose.mulPose(Axis.XP.rotationDegrees(14.0F));
                    weapon(ModItems.MANA_SWORD.get(), e, 0.7F, pose, buffers);
                    pose.popPose();
                }
                ArcaneZones.nova(age, pose, buffers);
            }
        }
        pose.popPose();
    }

    /** Deja el eje +Z apuntando hacia donde va. */
    private static void aim(PoseStack pose, float yRot, float xRot) {
        pose.mulPose(Axis.YP.rotationDegrees(-yRot));
        pose.mulPose(Axis.XP.rotationDegrees(xRot));
    }

    private static void fire(ArcaneEntity e, float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(FIRE));
        aim(pose, e.getYRot(), e.getXRot());
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(age * 37.0F));
        pose.mulPose(Axis.XP.rotationDegrees(age * 23.0F));
        Cubes.box(pose, solid, 0.17F, 0.17F, 0.17F, 0xFFFFFF, 1.0F);
        pose.popPose();
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(FIRE));
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(-age * 21.0F));
        pose.mulPose(Axis.YP.rotationDegrees(45.0F));
        Cubes.box(pose, glow, 0.25F, 0.25F, 0.25F, 0xFFB060, 0.45F);
        pose.popPose();
        for (int i = 1; i <= 5; i++) {
            pose.pushPose();
            float wobble = 0.09F * Mth.sin(age * 1.7F + i * 2.0F);
            pose.translate(wobble, 0.09F * Mth.cos(age * 1.3F + i), -0.24F * i);
            pose.mulPose(Axis.ZP.rotationDegrees(age * 40.0F + i * 55.0F));
            float s = 0.14F * (1.0F - i / 6.5F);
            Cubes.box(pose, glow, s, s, s, i > 3 ? 0xC04020 : 0xFFFFFF, 0.85F - i * 0.12F);
            pose.popPose();
        }
    }

    private static void ice(ArcaneEntity e, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(ICE));
        aim(pose, e.getYRot(), e.getXRot());
        pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
        // punta escalonada: cada tramo más fino que el anterior
        float[][] parts = {{-0.34F, 0.05F}, {-0.2F, 0.09F}, {-0.04F, 0.12F}, {0.14F, 0.085F}, {0.3F, 0.05F}, {0.42F, 0.022F}};
        for (float[] part : parts) {
            pose.pushPose();
            pose.translate(0.0F, 0.0F, part[0]);
            Cubes.box(pose, solid, part[1], part[1], 0.085F, 0xFFFFFF, 1.0F);
            pose.popPose();
        }
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(0.13F * s, 0.0F, -0.14F);
            pose.mulPose(Axis.YP.rotationDegrees(-24.0F * s));
            Cubes.box(pose, solid, 0.035F, 0.035F, 0.16F, 0xD0F0FF, 1.0F);
            pose.popPose();
        }
    }

    private static void wind(ArcaneEntity e, float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WIND));
        aim(pose, e.getYRot(), e.getXRot());
        float grow = Math.min(1.0F, 0.35F + age / 5.0F);
        float fade = Mth.clamp((10.0F - age) / 4.0F, 0.0F, 1.0F);
        for (int layer = 0; layer < 3; layer++) {
            pose.pushPose();
            pose.translate(0.0F, (layer - 1) * 0.28F, -layer * 0.3F);
            pose.mulPose(Axis.ZP.rotationDegrees((layer - 1) * 14.0F + Mth.sin(age + layer) * 6.0F));
            for (int i = -6; i <= 6; i++) {
                float k = i / 6.0F;
                pose.pushPose();
                pose.translate(k * 1.2F * grow, 0.0F, (1.0F - k * k) * 0.55F);
                pose.mulPose(Axis.YP.rotationDegrees(k * 42.0F));
                Cubes.box(pose, glow, 0.13F * grow, 0.015F + 0.04F * (1.0F - k * k), 0.03F, 0xFFFFFF, fade * (0.8F - layer * 0.18F));
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private static void wave(ArcaneEntity e, float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucent(WATER));
        aim(pose, e.getYRot(), 0.0F);
        float grow = Math.min(1.0F, age / 4.0F) * Mth.clamp((18.0F - age) / 5.0F, 0.0F, 1.0F);
        for (int i = -5; i <= 5; i++) {
            float k = i / 5.0F;
            float height = (1.55F - 0.7F * k * k + 0.18F * Mth.sin(age * 0.9F + i * 1.3F)) * grow;
            pose.pushPose();
            pose.translate(i * 0.36F, height * 0.5F, -k * k * 0.7F);
            Cubes.box(pose, body, 0.185F, height * 0.5F, 0.22F, 0xFFFFFF, 0.78F);
            // cresta que se vuelca hacia adelante, con espuma
            pose.translate(0.0F, height * 0.5F, 0.24F);
            Cubes.box(pose, body, 0.185F, 0.13F * grow, 0.26F, 0xD8F4FF, 0.9F);
            pose.translate(0.0F, -0.14F, 0.26F);
            Cubes.box(pose, body, 0.12F, 0.08F * grow, 0.08F, 0xFFFFFF, 0.85F);
            pose.popPose();
        }
    }

    private static void panel(ArcaneEntity e, float age, PoseStack pose, MultiBufferSource buffers) {
        aim(pose, e.getYRot(), e.getXRot());
        float grow = Math.min(1.0F, age / 3.0F);
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(PANEL));
        float s = 0.55F * grow;
        Cubes.quad(pose, glow, new float[][]{{-s, s, 0}, {s, s, 0}, {s, -s, 0}, {-s, -s, 0}}, 1.0F, 1.0F, 0x8AF0E0, 0.95F);
        VertexConsumer edge = buffers.getBuffer(RenderType.entityTranslucentEmissive(EDGE));
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 90.0F));
            pose.translate(0.0F, s, 0.0F);
            Cubes.box(pose, edge, s, 0.025F, 0.035F, 0xBFFFF2, 0.95F);
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ armas

    /** Dibuja el arma con la punta hacia +Y, a la escala pedida (1 = un bloque). */
    private void weapon(Item item, Entity e, float scale, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.scale(scale, scale, scale);
        items.renderStatic(new ItemStack(item), ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                pose, buffers, e.level(), e.getId());
        pose.popPose();
    }

    private static float ownerYaw(ArcaneEntity e, float pt) {
        Entity owner = e.getOwnerEntity();
        return owner == null ? e.getYRot() : owner.getViewYRot(pt);
    }

    private void swing(ArcaneEntity e, float age, float pt, PoseStack pose, MultiBufferSource buffers) {
        aim(pose, ownerYaw(e, pt), 0.0F);
        pose.translate(0.0F, 1.05F, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(-18.0F));
        // tajo horizontal de un lado al otro, con dos imágenes rezagadas
        for (int ghost = 2; ghost >= 0; ghost--) {
            float t = Mth.clamp((age - ghost * 0.7F) / 6.0F, 0.0F, 1.0F);
            float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-115.0F + 230.0F * eased));
            pose.translate(0.0F, 0.0F, 1.35F);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
            weapon(ModItems.MANA_SWORD.get(), e, 0.85F * (1.0F - ghost * 0.14F), pose, buffers);
            pose.popPose();
        }
    }

    private void thrust(ArcaneEntity e, float age, float pt, PoseStack pose, MultiBufferSource buffers) {
        Entity owner = e.getOwnerEntity();
        aim(pose, ownerYaw(e, pt), 0.0F);
        pose.translate(-0.35F, 1.05F, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(owner == null ? 0.0F : owner.getViewXRot(pt)));
        pose.translate(0.0F, 0.0F, Math.min(1.0F, age / 3.0F) * 1.5F);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        weapon(ModItems.MANA_SPEAR.get(), e, 1.05F, pose, buffers);
    }

    private void slam(ArcaneEntity e, float age, float pt, PoseStack pose, MultiBufferSource buffers) {
        aim(pose, ownerYaw(e, pt), 0.0F);
        pose.translate(0.0F, 1.2F, 0.3F);
        float t = Mth.clamp((age - 2.0F) / 6.0F, 0.0F, 1.0F);
        // sube por detrás y cae con aceleración hasta el suelo
        pose.mulPose(Axis.XP.rotationDegrees(-55.0F + 165.0F * t * t * t));
        float scale = 1.25F * Math.min(1.0F, age / 3.0F) * Mth.clamp((16.0F - age) / 3.0F, 0.0F, 1.0F);
        pose.translate(0.0F, scale * 1.2F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        weapon(ModItems.MANA_HAMMER.get(), e, scale, pose, buffers);
    }

    private void rain(ArcaneEntity e, Item item, float age, PoseStack pose, MultiBufferSource buffers) {
        pose.translate(0.0F, 0.6F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(e.getId() * 47.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F + (e.getId() % 3 - 1) * 9.0F));
        weapon(item, e, 0.75F * Mth.clamp((34.0F - age) / 5.0F, 0.0F, 1.0F), pose, buffers);
    }
}
