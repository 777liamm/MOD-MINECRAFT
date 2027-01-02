package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.SpiritBladeEntity;
import com.heavenhell.item.ConjuredBladeItem;
import com.heavenhell.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** La espada flotante: parada y girando despacio a un costado; al atacar, con la punta por delante. */
public class SpiritBladeRenderer extends EntityRenderer<SpiritBladeEntity> {

    private final ItemRenderer items;

    public SpiritBladeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritBladeEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(SpiritBladeEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt;
        float grow = Math.min(1.0F, age / 8.0F);
        pose.pushPose();
        Vec3 motion = e.getDeltaMovement();
        if (e.isStriking() && motion.lengthSqr() > 0.01D) {
            float heading = (float) Math.toDegrees(Mth.atan2(motion.x, motion.z));
            float dip = (float) Math.toDegrees(Math.acos(Mth.clamp(motion.y / motion.length(), -1.0D, 1.0D)));
            pose.mulPose(Axis.YP.rotationDegrees(heading));
            pose.mulPose(Axis.XP.rotationDegrees(dip));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(age * 2.5F));
            pose.mulPose(Axis.ZP.rotationDegrees(6.0F * Mth.sin(age * 0.07F)));
        }
        pose.scale(0.62F * grow, 0.62F * grow, 0.62F * grow);
        ItemStack stack = new ItemStack(ModItems.CONJURED_BLADE.get());
        stack.getOrCreateTag().putInt("Element", ConjuredBladeItem.ICE);
        items.renderStatic(stack, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                pose, buffers, e.level(), e.getId());
        pose.popPose();
        super.render(e, yaw, pt, pose, buffers, light);
    }
}
