package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.render.magic.MageVfx;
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

/** Hechizos de los despertados: los del Mago van a {@link MageVfx}; acá quedan el panel y las armas de maná. */
public class ArcaneRenderer extends EntityRenderer<ArcaneEntity> {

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
        return PANEL;
    }

    @Override
    public boolean shouldRender(ArcaneEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ArcaneEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt;
        pose.pushPose();
        if (MageVfx.render(e, pt, pose, buffers, this.entityRenderDispatcher.cameraOrientation(),
                this.entityRenderDispatcher.camera)) {
            pose.popPose();
            return;
        }
        switch (e.getKind()) {
            case PANEL -> panel(e, age, pose, buffers);
            case SWING -> swing(e, age, pt, pose, buffers);
            case THRUST -> thrust(e, age, pt, pose, buffers);
            case SLAM -> slam(e, age, pt, pose, buffers);
            case RAIN_SWORD -> rain(e, ModItems.MANA_SWORD.get(), age, pose, buffers);
            case RAIN_SPEAR -> rain(e, ModItems.MANA_SPEAR.get(), age, pose, buffers);
            case RAIN_HAMMER -> rain(e, ModItems.MANA_HAMMER.get(), age, pose, buffers);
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
                MageVfx.ring(age, pose, buffers, this.entityRenderDispatcher.cameraOrientation(),
                        this.entityRenderDispatcher.camera);
            }
            default -> {
            }
        }
        pose.popPose();
    }

    /** Deja el eje +Z apuntando hacia donde va. */
    private static void aim(PoseStack pose, float yRot, float xRot) {
        pose.mulPose(Axis.YP.rotationDegrees(-yRot));
        pose.mulPose(Axis.XP.rotationDegrees(xRot));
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
        // el arco que deja la hoja
        float now = Mth.clamp(age / 6.0F, 0.0F, 1.0F);
        float head = -115.0F + 230.0F * (1.0F - (1.0F - now) * (1.0F - now) * (1.0F - now));
        float late = Mth.clamp((age - 3.0F) / 6.0F, 0.0F, 1.0F);
        float tail = -115.0F + 230.0F * late * late;
        if (head - tail > 8.0F) {
            float[][] dirs = new float[17][];
            for (int i = 0; i <= 16; i++) {
                float a = Mth.lerp(i / 16.0F, tail, head) * Mth.DEG_TO_RAD;
                dirs[i] = new float[]{Mth.sin(a), 0.0F, Mth.cos(a)};
            }
            com.heavenhell.client.render.magic.SchoolVfx.swordTrail(pose, buffers, this.entityRenderDispatcher.camera, 2,
                    dirs, 1.85F, 0.8F, (int) age);
        }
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
