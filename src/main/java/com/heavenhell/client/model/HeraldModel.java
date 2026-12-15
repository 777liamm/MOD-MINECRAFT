package com.heavenhell.client.model;

import com.heavenhell.entity.mob.HeraldEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Heraldo de la vanguardia (Aurora u Ocaso): humanoide alto de armadura con hombreras, dos alas de tres tramos
 * con plumas que cuelgan y, según el bando, un halo con lanza (Luz) o dos cuernos con una hoja larga (Oscuridad).
 * Cuando se le rompen las alas desaparecen los tramos de afuera. Textura 128x64.
 */
public class HeraldModel extends EntityModel<HeraldEntity> {

    private static final int[][] FEATHER_LEN = {{12, 11, 10}, {11, 10, 8}, {9, 7, 5}};

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart armR;
    private final ModelPart armL;
    private final ModelPart legR;
    private final ModelPart legL;
    private final ModelPart halo;
    private final ModelPart horns;
    private final ModelPart spear;
    private final ModelPart blade;
    private final ModelPart[] wing = new ModelPart[2];
    private final ModelPart[][] seg = new ModelPart[2][3];

    public HeraldModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.armR = root.getChild("arm_r");
        this.armL = root.getChild("arm_l");
        this.legR = root.getChild("leg_r");
        this.legL = root.getChild("leg_l");
        this.halo = head.getChild("halo");
        this.horns = head.getChild("horns");
        this.spear = armR.getChild("spear");
        this.blade = armR.getChild("blade");
        String[] names = {"wing_l", "wing_r"};
        for (int w = 0; w < 2; w++) {
            wing[w] = body.getChild(names[w]);
            seg[w][0] = wing[w];
            seg[w][1] = wing[w].getChild("seg1");
            seg[w][2] = seg[w][1].getChild("seg2");
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();

        PartDefinition head = r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
        PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0.0F, -12.0F, 0.0F));
        halo.addOrReplaceChild("h_front", CubeListBuilder.create().texOffs(64, 48).addBox(-5.0F, 0.0F, -4.5F, 10.0F, 1.0F, 1.0F), PartPose.ZERO);
        halo.addOrReplaceChild("h_back", CubeListBuilder.create().texOffs(64, 48).addBox(-5.0F, 0.0F, 3.5F, 10.0F, 1.0F, 1.0F), PartPose.ZERO);
        halo.addOrReplaceChild("h_left", CubeListBuilder.create().texOffs(64, 52).addBox(4.0F, 0.0F, -3.5F, 1.0F, 1.0F, 7.0F), PartPose.ZERO);
        halo.addOrReplaceChild("h_right", CubeListBuilder.create().texOffs(64, 52).addBox(-5.0F, 0.0F, -3.5F, 1.0F, 1.0F, 7.0F), PartPose.ZERO);
        PartDefinition horns = head.addOrReplaceChild("horns", CubeListBuilder.create(), PartPose.ZERO);
        horns.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(64, 0).addBox(0.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offsetAndRotation(3.0F, -7.0F, 0.0F, -0.15F, 0.0F, -0.45F));
        horns.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(64, 0).mirror().addBox(-2.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offsetAndRotation(-3.0F, -7.0F, 0.0F, -0.15F, 0.0F, 0.45F));

        PartDefinition body = r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.ZERO);
        body.addOrReplaceChild("tabard", CubeListBuilder.create().texOffs(32, 16)
                .addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 1.0F), PartPose.offset(0.0F, 8.0F, 0.5F));
        body.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(32, 32)
                .addBox(-4.0F, 0.0F, 2.2F, 8.0F, 18.0F, 1.0F), PartPose.offset(0.0F, 0.5F, 0.0F));

        String[] names = {"wing_l", "wing_r"};
        float[] sides = {1.0F, -1.0F};
        for (int w = 0; w < 2; w++) {
            float s = sides[w];
            PartDefinition w0 = body.addOrReplaceChild(names[w], CubeListBuilder.create(), PartPose.offset(3.0F * s, 2.5F, 2.5F));
            addSegment(w0, s, 0);
            PartDefinition w1 = w0.addOrReplaceChild("seg1", CubeListBuilder.create(), PartPose.offset(10.0F * s, 0.0F, 0.0F));
            addSegment(w1, s, 1);
            PartDefinition w2 = w1.addOrReplaceChild("seg2", CubeListBuilder.create(), PartPose.offset(10.0F * s, 0.0F, 0.0F));
            addSegment(w2, s, 2);
        }

        PartDefinition armR = r.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-3.0F, -2.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(-4.0F, 2.0F, 0.0F));
        armR.addOrReplaceChild("pad_r", CubeListBuilder.create().texOffs(64, 40)
                .addBox(-3.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.ZERO);
        PartDefinition spear = armR.addOrReplaceChild("spear", CubeListBuilder.create().texOffs(96, 0)
                .addBox(-0.5F, -14.0F, -0.5F, 1.0F, 28.0F, 1.0F), PartPose.offset(-1.5F, 9.0F, -1.5F));
        spear.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(104, 0)
                .addBox(-1.0F, -20.0F, -0.5F, 2.0F, 6.0F, 1.0F), PartPose.ZERO);
        PartDefinition blade = armR.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(112, 0)
                .addBox(-1.0F, -24.0F, -0.5F, 2.0F, 22.0F, 1.0F), PartPose.offset(-1.5F, 9.0F, -1.5F));
        blade.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(112, 24)
                .addBox(-3.0F, -2.5F, -1.0F, 6.0F, 1.0F, 2.0F), PartPose.ZERO);
        blade.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(96, 0)
                .addBox(-0.5F, -2.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.ZERO);
        PartDefinition armL = r.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(16, 32)
                .addBox(0.0F, -2.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(4.0F, 2.0F, 0.0F));
        armL.addOrReplaceChild("pad_l", CubeListBuilder.create().texOffs(64, 40)
                .addBox(-1.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.ZERO);

        r.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-1.9F, 12.0F, 0.0F));
        r.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(16, 48)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void addSegment(PartDefinition seg, float s, int index) {
        seg.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(64, 16)
                .addBox(s > 0 ? 0.0F : -10.0F, -1.0F, 0.0F, 10.0F, 1.0F, 1.0F), PartPose.ZERO);
        for (int f = 0; f < 3; f++) {
            float x = s > 0 ? 1.0F + f * 3.0F : -(1.0F + f * 3.0F) - 2.0F;
            seg.addOrReplaceChild("feather_" + f, CubeListBuilder.create().texOffs(64 + f * 7, 20)
                    .addBox(x, 0.0F, 0.0F, 2.0F, FEATHER_LEN[index][f], 1.0F), PartPose.ZERO);
        }
    }

    @Override
    public void setupAnim(HeraldEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        boolean light = e.isLight();
        int action = e.getAction();
        int wings = e.getWings();

        halo.visible = light && e.isHaloOn();
        horns.visible = !light;
        spear.visible = light;
        blade.visible = !light;
        body.getChild("cape").visible = !light;
        body.getChild("tabard").visible = light;

        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.8F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.7F;
        halo.yRot = age * 0.05F;

        // Alas: tres tramos si está entero, dos con una rota y solo el muñón con las dos rotas.
        for (int w = 0; w < 2; w++) {
            float s = w == 0 ? 1.0F : -1.0F;
            seg[w][1].visible = wings >= 1;
            seg[w][2].visible = wings >= 2;
            float flap = Mth.sin(age * 0.09F + w * 0.3F) * 0.10F;
            float raise = wings == 0 ? -0.35F : 0.38F;
            boolean strike = action == HeraldEntity.A_SWEEP || action == HeraldEntity.A_BLINK;
            wing[w].zRot = -s * (raise + flap + (strike ? 0.35F : 0.0F));
            wing[w].yRot = s * (strike ? 0.9F : 0.45F);
            seg[w][1].zRot = -s * 0.16F;
            seg[w][2].zRot = -s * 0.22F;
        }

        legR.xRot = Mth.cos(limbSwing * 0.6662F) * 1.2F * limbSwingAmount;
        legL.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.2F * limbSwingAmount;
        armL.xRot = Mth.cos(limbSwing * 0.6662F) * 0.9F * limbSwingAmount;
        armL.zRot = -0.06F;
        armR.xRot = -0.4F - Mth.cos(limbSwing * 0.6662F) * 0.5F * limbSwingAmount;
        armR.zRot = 0.06F;
        body.yRot = 0.0F;

        boolean cast = action == HeraldEntity.A_RAY || action == HeraldEntity.A_FLARE || action == HeraldEntity.A_PILLARS
                || action == HeraldEntity.A_PULSE || action == HeraldEntity.A_TENDRILS;
        if (cast) {
            armR.xRot = -2.5F + Mth.sin(age * 0.5F) * 0.05F;
            armL.xRot = -2.1F + Mth.sin(age * 0.5F + 1.0F) * 0.05F;
        } else if (action == HeraldEntity.A_SLASH) {
            armR.xRot = -2.9F;
            armR.zRot = 0.5F;
            armL.xRot = -0.6F;
        } else if (action == HeraldEntity.A_SWEEP) {
            body.yRot = -0.7F;
            armR.xRot = -1.4F;
            armR.yRot = 0.9F;
            armL.xRot = -0.3F;
        } else if (action == HeraldEntity.A_BLINK) {
            armR.xRot = -1.0F;
            body.yRot = 0.5F;
        } else if (action == HeraldEntity.A_STUN) {
            head.xRot += 0.5F;
            armR.xRot = 0.3F;
            armL.xRot = 0.3F;
        }
        if (action != HeraldEntity.A_SWEEP) {
            armR.yRot = 0.0F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
