package com.heavenhell.client.render;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.client.ClientForms;
import com.heavenhell.client.model.WingModels;
import com.heavenhell.form.Form;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.NoSuchElementException;

/**
 * Alas, cuernos y aureola sobre el jugador transformado. El despliegue y el aleteo repiten las fórmulas de
 * tools/wings.py (pose): si se cambian, cambiar ambas.
 */
public class FormLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private final ModelPart demon = WingModels.demon().bakeRoot();
    private final ModelPart seraph = WingModels.seraph().bakeRoot();

    public FormLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        ClientForms.State state = ClientForms.get(player.getId());
        if (state == null || player.isInvisible()) {
            return;
        }
        long now = player.level().getGameTime();
        float unfurl = state.endedAt >= 0L
                ? Mth.clamp(1.0F - (now - state.endedAt + partialTick) / ClientForms.FOLD_TICKS, 0.0F, 1.0F)
                : ease((now - state.startedAt + partialTick) / 20.0F);
        animate(state, player, age);

        ModelPart root = state.form == Form.SERAPH ? seraph : demon;
        ResourceLocation texture = texture(state.form.id());
        ResourceLocation glow = texture(state.form.id() + "_glow");
        String[] wings = state.form == Form.SERAPH ? new String[]{"wing", "wing_low"} : new String[]{"wing"};

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        for (String name : wings) {
            ModelPart wing = root.getChild(name);
            apply(wing, name, state, unfurl);
            float grow = 0.3F + 0.7F * unfurl;
            wing.xScale = grow;
            wing.yScale = grow;
            wing.zScale = grow;
            for (int side = 0; side < 2; side++) {
                pose.pushPose();
                if (side == 1) {
                    pose.scale(-1.0F, 1.0F, 1.0F);
                }
                draw(wing, pose, buffer, light, texture, glow);
                pose.popPose();
            }
        }
        pose.popPose();

        ModelPart crown = root.getChild("crown");
        if (state.form == Form.SERAPH) {
            crown.getChild("halo").yRot = age * 0.03F;
        }
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        draw(crown, pose, buffer, light, texture, glow);
        pose.popPose();
    }

    private static void draw(ModelPart part, PoseStack pose, MultiBufferSource buffer, int light,
                             ResourceLocation texture, ResourceLocation glow) {
        VertexConsumer solid = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        part.render(pose, solid, light, OverlayTexture.NO_OVERLAY);
        VertexConsumer shine = buffer.getBuffer(RenderType.entityTranslucentEmissive(glow));
        part.render(pose, shine, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    /** En el aire aletean fuerte; en el suelo apenas respiran. */
    private static void animate(ClientForms.State state, AbstractClientPlayer player, float age) {
        float step = state.lastAge < 0.0F ? 0.0F : Mth.clamp(age - state.lastAge, 0.0F, 3.0F);
        state.lastAge = age;
        boolean airborne = !player.onGround() && !player.isInWater();
        float target = airborne ? 0.50F : 0.07F;
        state.amplitude += (target - state.amplitude) * Math.min(1.0F, step * 0.15F);
        float blend = Mth.clamp((state.amplitude - 0.07F) / 0.43F, 0.0F, 1.0F);
        float speed = Mth.lerp(blend, Mth.TWO_PI / 70.0F, Mth.TWO_PI / 16.0F);
        state.phase = (state.phase + speed * step) % (Mth.TWO_PI * 16.0F);
    }

    private static void apply(ModelPart part, String name, ClientForms.State state, float unfurl) {
        float fold = 1.0F - unfurl;
        float phase = state.phase;
        float amp = state.amplitude;
        boolean demonForm = state.form == Form.DEMON;
        float x = 0.0F;
        float y = 0.0F;
        float z = 0.0F;
        switch (name) {
            case "wing", "wing_low" -> {
                float low = name.equals("wing_low") ? -0.7F : 1.0F;
                y = -0.95F * fold - 0.55F * amp * Mth.cos(phase) * low;
                z = amp * Mth.sin(phase) * low;
            }
            case "arm" -> z = -0.30F * fold + 0.25F * amp * Mth.sin(phase - 0.3F);
            case "fore" -> z = 1.70F * fold + 0.55F * amp * Mth.sin(phase - 0.9F);
            case "hand" -> z = (demonForm ? 0.55F : 1.25F) * fold + 0.45F * amp * Mth.sin(phase - 1.6F);
            case "f1" -> z = 0.85F * fold + 0.12F * amp * Mth.sin(phase - 2.0F);
            case "f2" -> z = 0.20F * fold + 0.24F * amp * Mth.sin(phase - 2.0F);
            case "f3" -> z = -0.45F * fold + 0.36F * amp * Mth.sin(phase - 2.0F);
            default -> {
            }
        }
        part.xRot = part.getInitialPose().xRot + x;
        part.yRot = part.getInitialPose().yRot + y;
        part.zRot = part.getInitialPose().zRot + z;
        for (String child : new String[]{"arm", "fore", "hand", "f1", "f2", "f3"}) {
            ModelPart next = find(part, child);
            if (next != null) {
                apply(next, child, state, unfurl);
            }
        }
    }

    private static ModelPart find(ModelPart parent, String name) {
        try {
            return parent.getChild(name);
        } catch (NoSuchElementException ignored) {
            return null;
        }
    }

    private static float ease(float t) {
        float u = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
        return 1.0F + 2.4F * u * u * u + 1.4F * u * u;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(HeavenHellMod.MODID, "textures/entity/form/" + name + ".png");
    }
}
