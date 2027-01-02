package com.heavenhell.client;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.render.HHRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.impl.AnimationProcessor;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.impl.IAnimatedPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * Armas y cuerpos encendidos. Se dibujan con las tiras {@code edge_<elemento>} pegadas a la hoja que el jugador tiene
 * en la mano (en primera y en tercera persona) y, para el cuerpo, rodeándolo.
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID, value = Dist.CLIENT)
public final class AuraClient {

    private static final String[] NAMES = {"fire", "ice", "lightning", "wind", "umbra", "holy", "aura"};
    private static final int FRAMES = 8;

    private static final class State {
        int weapon;
        int weaponLeft;
        int body;
        int bodyLeft;
    }

    private static final Map<Integer, State> ACTIVE = new HashMap<>();
    private static int clock;
    private static Object world;

    private AuraClient() {
    }

    public static void set(int entityId, int element, int ticks, boolean body) {
        State s = ACTIVE.computeIfAbsent(entityId, k -> new State());
        int el = Mth.clamp(element, 0, NAMES.length - 1);
        if (body) {
            s.body = el;
            s.bodyLeft = ticks;
        } else {
            s.weapon = el;
            s.weaponLeft = ticks;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) {
            return;
        }
        if (mc.level != world) {
            world = mc.level;
            ACTIVE.clear();
        }
        clock++;
        ACTIVE.values().removeIf(s -> --s.weaponLeft <= 0 & --s.bodyLeft <= 0);
    }

    // ------------------------------------------------------------------ dibujo

    private static VertexConsumer buffer(MultiBufferSource buffers, int element, boolean glow) {
        ResourceLocation tex = new ResourceLocation(HeavenHellMod.MODID, "textures/vfx/edge_" + NAMES[element] + ".png");
        return buffers.getBuffer(glow ? HHRenderTypes.spriteGlow(tex) : RenderType.entityTranslucentEmissive(tex));
    }

    /** Un plano parado en el espacio actual, de `y0` a `y1`, mostrando el cuadro pedido. */
    private static void plane(PoseStack pose, VertexConsumer out, float half, float y0, float y1, int frame, int shade) {
        var last = pose.last();
        float top = Math.floorMod(frame, FRAMES) / (float) FRAMES;
        float bottom = top + 1.0F / FRAMES;
        float[][] v = {{-half, y1, 0, 0, top}, {half, y1, 0, 1, top}, {half, y0, 0, 1, bottom}, {-half, y0, 0, 0, bottom}};
        for (float[] p : v) {
            out.vertex(last.pose(), p[0], p[1], p[2]).color(shade, shade, shade, 255).uv(p[3], p[4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                    .normal(last.normal(), 0.0F, 1.0F, 0.0F).endVertex();
        }
    }

    /**
     * Envuelve la hoja del arma. La pila ya está en el espacio del modelo del ítem (0 a 1). Las armas del mod están
     * modeladas paradas; las de Minecraft y otros mods son una lámina en diagonal.
     */
    private static void blade(PoseStack pose, MultiBufferSource buffers, ItemStack stack, State s) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        boolean upright = id != null && HeavenHellMod.MODID.equals(id.getNamespace());
        pose.pushPose();
        if (upright) {
            pose.translate(0.5F, 0.42F, 0.5F);
        } else {
            pose.translate(0.28F, 0.28F, 0.5F);
            pose.mulPose(Axis.ZP.rotationDegrees(-45.0F));
        }
        float length = upright ? 1.55F : 1.05F;
        float half = upright ? 0.27F : 0.2F;
        int frame = clock / 2;
        VertexConsumer out = buffer(buffers, s.weapon, false);
        plane(pose, out, half, -0.05F, length, frame, 255);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        plane(pose, out, half * 0.7F, -0.05F, length, frame + 3, 255);
        plane(pose, buffer(buffers, s.weapon, true), half * 1.25F, 0.0F, length * 1.06F, frame + 5, 110);
        pose.popPose();
    }

    private static boolean held(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof net.minecraft.world.item.TieredItem
                || stack.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND)
                .containsKey(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getHand() != InteractionHand.MAIN_HAND || !held(event.getItemStack())) {
            return;
        }
        State s = ACTIVE.get(mc.player.getId());
        if (s == null || s.weaponLeft <= 0) {
            return;
        }
        boolean left = mc.player.getMainArm() == HumanoidArm.LEFT;
        int side = left ? -1 : 1;
        float swing = event.getSwingProgress();
        float root = Mth.sqrt(swing);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // los mismos pasos que usa el juego para colocar el arma en primera persona
        pose.translate(side * -0.4F * Mth.sin(root * Mth.PI), 0.2F * Mth.sin(root * Mth.TWO_PI),
                -0.2F * Mth.sin(swing * Mth.PI));
        pose.translate(side * 0.56F, -0.52F + event.getEquipProgress() * -0.6F, -0.72F);
        pose.mulPose(Axis.YP.rotationDegrees(side * (45.0F + Mth.sin(swing * swing * Mth.PI) * -20.0F)));
        float k = Mth.sin(root * Mth.PI);
        pose.mulPose(Axis.ZP.rotationDegrees(side * k * -20.0F));
        pose.mulPose(Axis.XP.rotationDegrees(k * -80.0F));
        pose.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
        BakedModel model = mc.getItemRenderer().getModel(event.getItemStack(), mc.level, mc.player, 0);
        model.applyTransform(left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                pose, left);
        pose.translate(-0.5F, -0.5F, -0.5F);
        blade(pose, event.getMultiBufferSource(), event.getItemStack(), s);
        pose.popPose();
    }

    /** Tercera persona: sigue al brazo (y a la animación de la habilidad). */
    public static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

        public Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                           float limbSwing, float limbAmount, float pt, float age, float yaw, float pitch) {
            State s = ACTIVE.get(player.getId());
            if (s == null || player.isInvisible()) {
                return;
            }
            if (s.weaponLeft > 0 && held(player.getMainHandItem())) {
                weapon(pose, buffers, player, s);
            }
            if (s.bodyLeft > 0) {
                body(pose, buffers, s);
            }
        }

        private void weapon(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, State s) {
            Minecraft mc = Minecraft.getInstance();
            HumanoidArm arm = player.getMainArm();
            boolean left = arm == HumanoidArm.LEFT;
            ItemStack stack = player.getMainHandItem();
            pose.pushPose();
            getParentModel().translateToHand(arm, pose);
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.translate((left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
            if (player instanceof IAnimatedPlayer animated && animated.playerAnimator_getAnimation().isActive()) {
                AnimationProcessor anim = animated.playerAnimator_getAnimation();
                String part = left ? "leftItem" : "rightItem";
                Vec3f rot = anim.get3DTransform(part, TransformType.ROTATION, Vec3f.ZERO);
                Vec3f at = anim.get3DTransform(part, TransformType.POSITION, Vec3f.ZERO).scale(1 / 16.0F);
                pose.translate(at.getX(), at.getY(), at.getZ());
                pose.mulPose(Axis.ZP.rotation(rot.getZ()));
                pose.mulPose(Axis.YP.rotation(rot.getY()));
                pose.mulPose(Axis.XP.rotation(rot.getX()));
            }
            BakedModel model = mc.getItemRenderer().getModel(stack, player.level(), player, player.getId());
            model.applyTransform(left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, pose, left);
            pose.translate(-0.5F, -0.5F, -0.5F);
            blade(pose, buffers, stack, s);
            pose.popPose();
        }

        private void body(PoseStack pose, MultiBufferSource buffers, State s) {
            VertexConsumer out = buffer(buffers, s.body, false);
            for (int i = 0; i < 5; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(i * 72.0F + clock * 7.0F));
                pose.translate(0.0F, 0.0F, 0.42F);
                // el espacio del modelo tiene la Y hacia abajo: los pies están en 1,5
                pose.translate(0.0F, 1.5F, 0.0F);
                pose.scale(1.0F, -1.0F, 1.0F);
                float lift = (i % 3) * 0.28F;
                plane(pose, out, 0.2F, 0.1F + lift, 1.25F + lift, clock / 2 + i * 3, 255);
                pose.popPose();
            }
        }
    }
}
