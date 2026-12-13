package com.heavenhell.client.model;

import com.heavenhell.entity.mob.AbaddonEntity;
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
 * Abadón: ángel alto con túnica, corona de espinas, halo y cuatro alas de plumas oscuras; lleva un báculo
 * con una hoz. Cuando se le rompen las alas quedan colgando y rotas. Textura 128x64.
 */
public class AbaddonModel extends EntityModel<AbaddonEntity> {

    private static final int FEATHERS = 5;
    private static final int[] FEATHER_LEN = {10, 9, 8, 6, 4};

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart armR;
    private final ModelPart armL;
    private final ModelPart legR;
    private final ModelPart legL;
    private final ModelPart halo;
    private final ModelPart[] wings = new ModelPart[4];      // 0 grande izq, 1 grande der, 2 chica izq, 3 chica der
    private final ModelPart[][] feathers = new ModelPart[4][FEATHERS];

    public AbaddonModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.armR = root.getChild("arm_r");
        this.armL = root.getChild("arm_l");
        this.legR = root.getChild("leg_r");
        this.legL = root.getChild("leg_l");
        this.halo = head.getChild("halo");
        String[] names = {"wing_l", "wing_r", "wing2_l", "wing2_r"};
        for (int w = 0; w < 4; w++) {
            wings[w] = body.getChild(names[w]);
            for (int f = 0; f < FEATHERS; f++) {
                feathers[w][f] = wings[w].getChild("feather_" + f);
            }
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();

        PartDefinition head = r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        float[][] spikes = {{-3.0F, -3.0F, 64}, {-1.5F, -3.5F, 68}, {0.0F, -4.0F, 72}, {1.5F, -3.5F, 68}, {3.0F, -3.0F, 64}};
        int[] spikeH = {3, 4, 5, 4, 3};
        for (int i = 0; i < 5; i++) {
            head.addOrReplaceChild("spike_" + i, CubeListBuilder.create().texOffs((int) spikes[i][2], 8)
                    .addBox(-0.5F, -spikeH[i], -0.5F, 1.0F, spikeH[i], 1.0F), PartPose.offset(spikes[i][0], -8.0F, spikes[i][1]));
        }
        PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0.0F, -13.0F, 0.0F));
        halo.addOrReplaceChild("h_front", CubeListBuilder.create().texOffs(84, 0).addBox(-5.0F, 0.0F, -4.5F, 10.0F, 1.0F, 1.0F), PartPose.ZERO);
        halo.addOrReplaceChild("h_back", CubeListBuilder.create().texOffs(84, 0).addBox(-5.0F, 0.0F, 3.5F, 10.0F, 1.0F, 1.0F), PartPose.ZERO);
        halo.addOrReplaceChild("h_left", CubeListBuilder.create().texOffs(84, 4).addBox(4.0F, 0.0F, -3.5F, 1.0F, 1.0F, 7.0F), PartPose.ZERO);
        halo.addOrReplaceChild("h_right", CubeListBuilder.create().texOffs(84, 4).addBox(-5.0F, 0.0F, -3.5F, 1.0F, 1.0F, 7.0F), PartPose.ZERO);

        PartDefinition body = r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(32, 16)
                .addBox(-5.0F, 0.0F, -3.0F, 10.0F, 11.0F, 6.0F), PartPose.offset(0.0F, 10.0F, 0.0F));

        // Alas: hueso + plumas colgando. Grandes (arriba) y chicas (abajo).
        float[][] wingPose = {{3.0F, 2.5F, 2.5F, 1.0F}, {-3.0F, 2.5F, 2.5F, -1.0F}, {3.0F, 6.0F, 2.5F, 1.0F}, {-3.0F, 6.0F, 2.5F, -1.0F}};
        String[] names = {"wing_l", "wing_r", "wing2_l", "wing2_r"};
        for (int w = 0; w < 4; w++) {
            float s = wingPose[w][3];
            PartDefinition wing = body.addOrReplaceChild(names[w], CubeListBuilder.create(),
                    PartPose.offset(wingPose[w][0], wingPose[w][1], wingPose[w][2]));
            wing.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(64, 16)
                    .addBox(s > 0 ? 0.0F : -14.0F, -1.0F, 0.0F, 14.0F, 1.0F, 1.0F), PartPose.ZERO);
            for (int f = 0; f < FEATHERS; f++) {
                float x = s > 0 ? 1.0F + f * 2.6F : -(1.0F + f * 2.6F) - 2.0F;
                wing.addOrReplaceChild("feather_" + f, CubeListBuilder.create().texOffs(64 + f * 7, 20)
                        .addBox(x, 0.0F, 0.0F, 2.0F, FEATHER_LEN[f], 1.0F), PartPose.ZERO);
            }
        }

        PartDefinition armR = r.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-3.0F, -2.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(-4.0F, 2.0F, 0.0F));
        armR.addOrReplaceChild("pad_r", CubeListBuilder.create().texOffs(64, 0)
                .addBox(-3.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.ZERO);
        PartDefinition staff = armR.addOrReplaceChild("staff", CubeListBuilder.create().texOffs(96, 0)
                .addBox(-0.5F, -14.0F, -0.5F, 1.0F, 28.0F, 1.0F), PartPose.offset(-1.5F, 9.0F, -1.5F));
        staff.addOrReplaceChild("hook_a", CubeListBuilder.create().texOffs(100, 0)
                .addBox(-0.5F, -16.0F, -3.0F, 1.0F, 2.0F, 3.0F), PartPose.ZERO);
        staff.addOrReplaceChild("hook_b", CubeListBuilder.create().texOffs(100, 0)
                .addBox(-0.5F, -18.0F, -4.0F, 1.0F, 2.0F, 2.0F), PartPose.ZERO);
        PartDefinition armL = r.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(16, 32)
                .addBox(0.0F, -2.0F, -1.5F, 3.0F, 12.0F, 3.0F), PartPose.offset(4.0F, 2.0F, 0.0F));
        armL.addOrReplaceChild("pad_l", CubeListBuilder.create().texOffs(64, 0)
                .addBox(-1.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.ZERO);

        r.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-1.9F, 12.0F, 0.0F));
        r.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(16, 48)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(AbaddonEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        int phase = e.getPhaseId();
        int action = e.getAction();
        boolean air = phase == AbaddonEntity.PH_INTRO || phase == AbaddonEntity.PH_AIR;
        boolean broken = phase == AbaddonEntity.PH_FALL || phase == AbaddonEntity.PH_GROUND;

        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.7F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.6F;
        halo.yRot = age * 0.04F;
        halo.visible = !broken;

        boolean casting = action == AbaddonEntity.A_LOCUST || action == AbaddonEntity.A_PITS || action == AbaddonEntity.A_DARK
                || action == AbaddonEntity.A_DIVE_WIND || action == AbaddonEntity.A_SLAM_WIND || action == AbaddonEntity.A_CHARGE_WIND
                || action == AbaddonEntity.A_SWEEP;
        boolean diving = action == AbaddonEntity.A_DIVE;
        boolean stunned = action == AbaddonEntity.A_STUN || action == AbaddonEntity.A_PERCH;

        // Alas
        float flap = air ? Mth.sin(age * (casting ? 0.5F : 0.22F)) * 0.45F : 0.0F;
        for (int w = 0; w < 4; w++) {
            float side = (w % 2 == 0) ? -1.0F : 1.0F;       // izquierda: zRot negativo levanta
            float small = w >= 2 ? 0.7F : 1.0F;
            if (broken) {
                wings[w].zRot = -side * -0.95F * small;       // cuelgan hacia abajo
                wings[w].xRot = 0.15F;
            } else if (diving || action == AbaddonEntity.A_PERCH) {
                wings[w].zRot = side * 0.25F * small;         // plegadas hacia atrás
                wings[w].xRot = 0.0F;
            } else {
                wings[w].zRot = side * (0.55F * small + flap * (w >= 2 ? 0.7F : 1.0F));
                wings[w].xRot = 0.0F;
            }
            for (int f = 0; f < FEATHERS; f++) {
                feathers[w][f].visible = !(broken && f >= 2);
                feathers[w][f].xRot = broken ? Mth.sin(age * 0.1F + f) * 0.08F : Mth.sin(age * 0.15F + f * 0.6F + w) * 0.06F;
            }
        }

        // Cuerpo y brazos
        float bob = air ? Mth.sin(age * 0.1F) * 0.05F : 0.0F;
        body.xRot = diving ? 0.9F : (stunned ? 0.35F : bob);
        legR.xRot = air ? 0.12F + Mth.sin(age * 0.1F) * 0.05F : Mth.cos(limbSwing * 0.55F) * 1.1F * limbSwingAmount;
        legL.xRot = air ? 0.12F - Mth.sin(age * 0.1F) * 0.05F : -Mth.cos(limbSwing * 0.55F) * 1.1F * limbSwingAmount;
        armL.xRot = air ? Mth.sin(age * 0.08F) * 0.08F : Mth.cos(limbSwing * 0.55F) * 0.8F * limbSwingAmount;
        armL.zRot = -0.05F;
        if (casting) {
            armR.xRot = -2.4F + Mth.sin(age * 0.4F) * 0.1F;
            armL.xRot = -2.0F + Mth.sin(age * 0.4F + 1.0F) * 0.1F;
        } else if (diving) {
            armR.xRot = -0.4F;
            armL.xRot = -0.4F;
        } else if (stunned) {
            armR.xRot = 0.4F;
            armL.xRot = 0.4F;
        } else {
            armR.xRot = air ? -0.3F + Mth.sin(age * 0.09F) * 0.06F : -0.5F - Mth.cos(limbSwing * 0.55F) * 0.5F * limbSwingAmount;
        }
        armR.zRot = 0.05F;
        head.xRot += stunned ? 0.4F : 0.0F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
