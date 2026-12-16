package com.heavenhell.client.model;

import com.heavenhell.entity.mob.AbaddonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Abadón, el ángel de la destrucción: esqueleto con costillas a la vista, túnica hecha jirones, corona de espinas,
 * halo roto, cuatro alas desgarradas y un báculo con guadaña. Cuando se le rompen las alas quedan colgando.
 * La geometría y la textura (128x128) salen de tools/mobs/abaddon.py; el bloque marcado se regenera solo.
 */
public class AbaddonModel extends EntityModel<AbaddonEntity> {

    private static final int FEATHERS = 5;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart armR;
    private final ModelPart armL;
    private final ModelPart legR;
    private final ModelPart legL;
    private final ModelPart shinR;
    private final ModelPart shinL;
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
        this.shinR = legR.getChild("shin_r");
        this.shinL = legL.getChild("shin_l");
        this.halo = head.getChild("halo");
        String[] names = {"wing_l", "wing_r", "wing2_l", "wing2_r"};
        for (int w = 0; w < 4; w++) {
            wings[w] = body.getChild(names[w]);
            for (int f = 0; f < FEATHERS; f++) {
                feathers[w][f] = wings[w].getChild("feather_" + f);
            }
        }
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(60, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F).texOffs(68, 76).addBox(-3.0F, -2.0F, -4.2F, 6.0F, 2.0F, 1.0F).texOffs(46, 76).addBox(-4.5F, -5.6F, -4.4F, 9.0F, 1.0F, 2.0F).texOffs(104, 76).addBox(-4.5F, -3.4F, -4.4F, 2.0F, 2.0F, 1.0F).texOffs(104, 76).addBox(2.5F, -3.4F, -4.4F, 2.0F, 2.0F, 1.0F).texOffs(88, 37).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 1.0F, 9.0F), PartPose.ZERO);
        head.addOrReplaceChild("thorn_0", CubeListBuilder.create().texOffs(46, 70).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, -9.0F, -3.5F, -0.25F, 0.0F, 0.25F));
        head.addOrReplaceChild("thorn_1", CubeListBuilder.create().texOffs(98, 63).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -4.0F, -0.3F, 0.0F, 0.0F));
        head.addOrReplaceChild("thorn_2", CubeListBuilder.create().texOffs(46, 70).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(3.5F, -9.0F, -3.5F, -0.25F, 0.0F, -0.25F));
        head.addOrReplaceChild("thorn_3", CubeListBuilder.create().texOffs(22, 70).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, -9.0F, 0.0F, 0.0F, 0.0F, 0.35F));
        head.addOrReplaceChild("thorn_4", CubeListBuilder.create().texOffs(22, 70).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(4.0F, -9.0F, 0.0F, 0.0F, 0.0F, -0.35F));
        head.addOrReplaceChild("thorn_5", CubeListBuilder.create().texOffs(46, 70).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -9.0F, 3.5F, 0.25F, 0.0F, 0.2F));
        head.addOrReplaceChild("thorn_6", CubeListBuilder.create().texOffs(98, 63).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 4.0F, 0.3F, 0.0F, 0.0F));
        head.addOrReplaceChild("thorn_7", CubeListBuilder.create().texOffs(46, 70).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -9.0F, 3.5F, 0.25F, 0.0F, -0.2F));
        PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.12F, 0.0F, 0.0F));
        halo.addOrReplaceChild("halo_0", CubeListBuilder.create().texOffs(82, 76).addBox(-2.5F, 0.0F, 5.4F, 5.0F, 1.0F, 2.0F), PartPose.ZERO);
        halo.addOrReplaceChild("halo_1", CubeListBuilder.create().texOffs(82, 76).addBox(-2.5F, 0.0F, 5.4F, 5.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.7854F, 0.0F));
        halo.addOrReplaceChild("halo_2", CubeListBuilder.create().texOffs(82, 76).addBox(-2.5F, 0.0F, 5.4F, 5.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        halo.addOrReplaceChild("halo_4", CubeListBuilder.create().texOffs(82, 76).addBox(-2.5F, 0.0F, 5.4F, 5.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.1416F, 0.0F));
        halo.addOrReplaceChild("halo_5", CubeListBuilder.create().texOffs(82, 76).addBox(-2.5F, 0.0F, 5.4F, 5.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.927F, 0.0F));
        halo.addOrReplaceChild("halo_7", CubeListBuilder.create().texOffs(82, 76).addBox(-2.5F, 0.0F, 5.4F, 5.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 5.4978F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(92, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.ZERO);
        body.addOrReplaceChild("ribs", CubeListBuilder.create().texOffs(22, 76).addBox(-5.0F, -0.5F, -1.5F, 10.0F, 1.0F, 2.0F).texOffs(110, 76).addBox(-3.5F, 1.8F, -2.7F, 7.0F, 1.0F, 1.0F).texOffs(110, 76).addBox(-3.5F, 3.7F, -2.65F, 7.0F, 1.0F, 1.0F).texOffs(110, 76).addBox(-3.5F, 5.6F, -2.6F, 7.0F, 1.0F, 1.0F).texOffs(0, 80).addBox(-3.5F, 7.5F, -2.55F, 6.0F, 1.0F, 1.0F).texOffs(72, 53).addBox(-0.5F, 1.5F, -2.9F, 1.0F, 8.0F, 1.0F).texOffs(14, 80).addBox(-0.5F, 0.5F, 2.1F, 1.0F, 1.0F, 1.0F).texOffs(14, 80).addBox(-0.5F, 2.5F, 2.1F, 1.0F, 1.0F, 1.0F).texOffs(14, 80).addBox(-0.5F, 4.5F, 2.1F, 1.0F, 1.0F, 1.0F).texOffs(14, 80).addBox(-0.5F, 6.5F, 2.1F, 1.0F, 1.0F, 1.0F).texOffs(14, 80).addBox(-0.5F, 8.5F, 2.1F, 1.0F, 1.0F, 1.0F).texOffs(0, 53).addBox(-3.0F, 0.0F, 2.0F, 6.0F, 9.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(0, 63).addBox(-4.5F, 10.0F, -2.5F, 9.0F, 2.0F, 5.0F), PartPose.ZERO);
        PartDefinition robe = body.addOrReplaceChild("robe", CubeListBuilder.create().texOffs(28, 0).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 11.0F, 6.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        robe.addOrReplaceChild("tatter_0", CubeListBuilder.create().texOffs(24, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 7.0F, -3.6F, -0.1F, 0.0F, 0.05F));
        robe.addOrReplaceChild("tatter_1", CubeListBuilder.create().texOffs(8, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 7.0F, -3.8F, -0.12F, 0.0F, 0.0F));
        robe.addOrReplaceChild("tatter_2", CubeListBuilder.create().texOffs(40, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 7.0F, -3.6F, -0.1F, 0.0F, -0.05F));
        robe.addOrReplaceChild("tatter_3", CubeListBuilder.create().texOffs(24, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 7.0F, 3.4F, 0.12F, 0.0F, 0.0F));
        robe.addOrReplaceChild("tatter_4", CubeListBuilder.create().texOffs(8, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(0.5F, 7.0F, 3.6F, 0.14F, 0.0F, 0.0F));
        robe.addOrReplaceChild("tatter_5", CubeListBuilder.create().texOffs(40, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 7.0F, 3.4F, 0.12F, 0.0F, 0.0F));
        robe.addOrReplaceChild("tatter_6", CubeListBuilder.create().texOffs(64, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(-5.4F, 7.0F, 0.0F, 0.0F, 0.0F, 0.12F));
        robe.addOrReplaceChild("tatter_7", CubeListBuilder.create().texOffs(64, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(5.4F, 7.0F, 0.0F, 0.0F, 0.0F, -0.12F));
        PartDefinition wingL = body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(50, 70).addBox(0.0F, -1.0F, -1.0F, 10.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(3.0F, 2.5F, 2.5F, 0.0F, 0.4F, -0.55F));
        wingL.addOrReplaceChild("feather_0", CubeListBuilder.create().texOffs(48, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(1.2F, 1.0F, 0.0F, 0.0F, 0.0F, 0.65F));
        wingL.addOrReplaceChild("feather_1", CubeListBuilder.create().texOffs(16, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(3.1F, 1.0F, 0.0F, 0.0F, 0.0F, 0.5F));
        wingL.addOrReplaceChild("feather_2", CubeListBuilder.create().texOffs(12, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 17.0F, 1.0F), PartPose.offsetAndRotation(5.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.35F));
        wingL.addOrReplaceChild("feather_3", CubeListBuilder.create().texOffs(116, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 15.0F, 1.0F), PartPose.offsetAndRotation(6.9F, 1.0F, 0.0F, 0.0F, 0.0F, 0.2F));
        wingL.addOrReplaceChild("feather_4", CubeListBuilder.create().texOffs(56, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(8.8F, 1.0F, 0.0F, 0.0F, 0.0F, 0.05F));
        wingL.addOrReplaceChild("cov_0", CubeListBuilder.create().texOffs(90, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(2.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.65F));
        wingL.addOrReplaceChild("cov_1", CubeListBuilder.create().texOffs(90, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(4.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.5F));
        wingL.addOrReplaceChild("cov_2", CubeListBuilder.create().texOffs(90, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(6.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.35F));
        wingL.addOrReplaceChild("cov_3", CubeListBuilder.create().texOffs(90, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(8.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.2F));
        PartDefinition wingLTip = wingL.addOrReplaceChild("wing_l_tip", CubeListBuilder.create().texOffs(0, 70).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F).texOffs(92, 70).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(10.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5F));
        wingLTip.addOrReplaceChild("wing_l_pf0", CubeListBuilder.create().texOffs(20, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 17.0F, 1.0F), PartPose.offsetAndRotation(1.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.55F));
        wingLTip.addOrReplaceChild("wing_l_pf1", CubeListBuilder.create().texOffs(4, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 19.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.7F));
        wingLTip.addOrReplaceChild("wing_l_pf2", CubeListBuilder.create().texOffs(0, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 15.0F, 1.0F), PartPose.offsetAndRotation(5.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.85F));
        PartDefinition wingR = body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(50, 70).mirror().addBox(-10.0F, -1.0F, -1.0F, 10.0F, 2.0F, 2.0F).mirror(false), PartPose.offsetAndRotation(-3.0F, 2.5F, 2.5F, 0.0F, -0.4F, 0.55F));
        wingR.addOrReplaceChild("feather_0", CubeListBuilder.create().texOffs(48, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-1.2F, 1.0F, 0.0F, 0.0F, 0.0F, -0.65F));
        wingR.addOrReplaceChild("feather_1", CubeListBuilder.create().texOffs(16, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(-3.1F, 1.0F, 0.0F, 0.0F, 0.0F, -0.5F));
        wingR.addOrReplaceChild("feather_2", CubeListBuilder.create().texOffs(12, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 17.0F, 1.0F), PartPose.offsetAndRotation(-5.0F, 1.0F, 0.0F, 0.0F, 0.0F, -0.35F));
        wingR.addOrReplaceChild("feather_3", CubeListBuilder.create().texOffs(116, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 15.0F, 1.0F), PartPose.offsetAndRotation(-6.9F, 1.0F, 0.0F, 0.0F, 0.0F, -0.2F));
        wingR.addOrReplaceChild("feather_4", CubeListBuilder.create().texOffs(56, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-8.8F, 1.0F, 0.0F, 0.0F, 0.0F, -0.05F));
        wingR.addOrReplaceChild("cov_0", CubeListBuilder.create().texOffs(90, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-2.0F, 1.0F, 1.0F, 0.0F, 0.0F, -0.65F));
        wingR.addOrReplaceChild("cov_1", CubeListBuilder.create().texOffs(90, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 1.0F, 1.0F, 0.0F, 0.0F, -0.5F));
        wingR.addOrReplaceChild("cov_2", CubeListBuilder.create().texOffs(90, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-6.0F, 1.0F, 1.0F, 0.0F, 0.0F, -0.35F));
        wingR.addOrReplaceChild("cov_3", CubeListBuilder.create().texOffs(90, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-8.0F, 1.0F, 1.0F, 0.0F, 0.0F, -0.2F));
        PartDefinition wingRTip = wingR.addOrReplaceChild("wing_r_tip", CubeListBuilder.create().texOffs(0, 70).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F).texOffs(92, 70).mirror().addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F).mirror(false), PartPose.offsetAndRotation(-10.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.5F));
        wingRTip.addOrReplaceChild("wing_r_pf0", CubeListBuilder.create().texOffs(20, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 17.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.55F));
        wingRTip.addOrReplaceChild("wing_r_pf1", CubeListBuilder.create().texOffs(4, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 19.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.7F));
        wingRTip.addOrReplaceChild("wing_r_pf2", CubeListBuilder.create().texOffs(0, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 15.0F, 1.0F), PartPose.offsetAndRotation(-5.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.85F));
        PartDefinition wing2L = body.addOrReplaceChild("wing2_l", CubeListBuilder.create().texOffs(74, 70).addBox(0.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(3.0F, 6.0F, 2.5F, 0.0F, 0.4F, -0.385F));
        wing2L.addOrReplaceChild("feather_0", CubeListBuilder.create().texOffs(64, 53).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.84F, 1.0F, 0.0F, 0.0F, 0.0F, 0.485F));
        wing2L.addOrReplaceChild("feather_1", CubeListBuilder.create().texOffs(72, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(2.17F, 1.0F, 0.0F, 0.0F, 0.0F, 0.335F));
        wing2L.addOrReplaceChild("feather_2", CubeListBuilder.create().texOffs(32, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.185F));
        wing2L.addOrReplaceChild("feather_3", CubeListBuilder.create().texOffs(80, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(4.83F, 1.0F, 0.0F, 0.0F, 0.0F, 0.035F));
        wing2L.addOrReplaceChild("feather_4", CubeListBuilder.create().texOffs(112, 53).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(6.16F, 1.0F, 0.0F, 0.0F, 0.0F, -0.115F));
        wing2L.addOrReplaceChild("cov_0", CubeListBuilder.create().texOffs(38, 70).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(1.4F, 1.0F, 1.0F, 0.0F, 0.0F, 0.485F));
        wing2L.addOrReplaceChild("cov_1", CubeListBuilder.create().texOffs(38, 70).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(2.8F, 1.0F, 1.0F, 0.0F, 0.0F, 0.335F));
        wing2L.addOrReplaceChild("cov_2", CubeListBuilder.create().texOffs(38, 70).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(4.2F, 1.0F, 1.0F, 0.0F, 0.0F, 0.185F));
        wing2L.addOrReplaceChild("cov_3", CubeListBuilder.create().texOffs(38, 70).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(5.6F, 1.0F, 1.0F, 0.0F, 0.0F, 0.035F));
        PartDefinition wing2R = body.addOrReplaceChild("wing2_r", CubeListBuilder.create().texOffs(74, 70).mirror().addBox(-7.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F).mirror(false), PartPose.offsetAndRotation(-3.0F, 6.0F, 2.5F, 0.0F, -0.4F, 0.385F));
        wing2R.addOrReplaceChild("feather_0", CubeListBuilder.create().texOffs(64, 53).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-0.84F, 1.0F, 0.0F, 0.0F, 0.0F, -0.485F));
        wing2R.addOrReplaceChild("feather_1", CubeListBuilder.create().texOffs(72, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(-2.17F, 1.0F, 0.0F, 0.0F, 0.0F, -0.335F));
        wing2R.addOrReplaceChild("feather_2", CubeListBuilder.create().texOffs(32, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.185F));
        wing2R.addOrReplaceChild("feather_3", CubeListBuilder.create().texOffs(80, 37).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(-4.83F, 1.0F, 0.0F, 0.0F, 0.0F, -0.035F));
        wing2R.addOrReplaceChild("feather_4", CubeListBuilder.create().texOffs(112, 53).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(-6.16F, 1.0F, 0.0F, 0.0F, 0.0F, 0.115F));
        wing2R.addOrReplaceChild("cov_0", CubeListBuilder.create().texOffs(38, 70).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-1.4F, 1.0F, 1.0F, 0.0F, 0.0F, -0.485F));
        wing2R.addOrReplaceChild("cov_1", CubeListBuilder.create().texOffs(38, 70).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-2.8F, 1.0F, 1.0F, 0.0F, 0.0F, -0.335F));
        wing2R.addOrReplaceChild("cov_2", CubeListBuilder.create().texOffs(38, 70).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-4.2F, 1.0F, 1.0F, 0.0F, 0.0F, -0.185F));
        wing2R.addOrReplaceChild("cov_3", CubeListBuilder.create().texOffs(38, 70).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-5.6F, 1.0F, 1.0F, 0.0F, 0.0F, -0.035F));
        PartDefinition armR = root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(14, 53).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition pauldR = armR.addOrReplaceChild("pauld_r", CubeListBuilder.create().texOffs(76, 53).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-0.5F, -2.0F, 0.0F, 0.0F, 0.0F, -0.35F));
        pauldR.addOrReplaceChild("pspike_r0", CubeListBuilder.create().texOffs(14, 76).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(-1.5F, -1.0F, 0.0F));
        pauldR.addOrReplaceChild("pspike_r1", CubeListBuilder.create().texOffs(14, 76).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(1.5F, -1.0F, 0.0F));
        PartDefinition forearmR = armR.addOrReplaceChild("forearm_r", CubeListBuilder.create().texOffs(40, 53).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F).texOffs(46, 63).addBox(-2.0F, 0.5F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        forearmR.addOrReplaceChild("espike_r", CubeListBuilder.create().texOffs(108, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 1.5F, 0.6F, 0.0F, 0.0F));
        PartDefinition handR = forearmR.addOrReplaceChild("hand_r", CubeListBuilder.create().texOffs(26, 70).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        handR.addOrReplaceChild("finger_r0", CubeListBuilder.create().texOffs(18, 76).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 2.0F, -1.2F, -0.35F, 0.0F, 0.0F));
        handR.addOrReplaceChild("finger_r1", CubeListBuilder.create().texOffs(18, 76).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 2.0F, -1.2F, -0.35F, 0.0F, 0.0F));
        handR.addOrReplaceChild("finger_r2", CubeListBuilder.create().texOffs(18, 76).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.0F, 2.0F, -1.2F, -0.35F, 0.0F, 0.0F));
        PartDefinition staff = handR.addOrReplaceChild("staff", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -26.0F, -0.5F, 1.0F, 36.0F, 1.0F).texOffs(116, 70).addBox(-1.0F, -27.0F, -1.0F, 2.0F, 2.0F, 2.0F).texOffs(96, 76).addBox(-1.0F, -9.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 1.0F, 0.0F));
        PartDefinition scythe = staff.addOrReplaceChild("scythe", CubeListBuilder.create().texOffs(26, 53).addBox(-0.5F, -1.5F, -6.0F, 1.0F, 3.0F, 6.0F), PartPose.offset(0.0F, -27.0F, 0.0F));
        PartDefinition scythe2 = scythe.addOrReplaceChild("scythe2", CubeListBuilder.create().texOffs(100, 53).addBox(-0.5F, -1.25F, -5.0F, 1.0F, 3.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.55F, 0.0F, 0.0F));
        PartDefinition scythe3 = scythe2.addOrReplaceChild("scythe3", CubeListBuilder.create().texOffs(12, 70).addBox(-0.5F, -1.0F, -4.0F, 1.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.6F, 0.0F, 0.0F));
        scythe3.addOrReplaceChild("scythe4", CubeListBuilder.create().texOffs(0, 76).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.7F, 0.0F, 0.0F));
        PartDefinition armL = root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(14, 53).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition pauldL = armL.addOrReplaceChild("pauld_l", CubeListBuilder.create().texOffs(76, 53).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.5F, -2.0F, 0.0F, 0.0F, 0.0F, 0.35F));
        pauldL.addOrReplaceChild("pspike_l0", CubeListBuilder.create().texOffs(14, 76).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(-1.5F, -1.0F, 0.0F));
        pauldL.addOrReplaceChild("pspike_l1", CubeListBuilder.create().texOffs(14, 76).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(1.5F, -1.0F, 0.0F));
        PartDefinition forearmL = armL.addOrReplaceChild("forearm_l", CubeListBuilder.create().texOffs(40, 53).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F).texOffs(46, 63).addBox(-2.0F, 0.5F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        forearmL.addOrReplaceChild("espike_l", CubeListBuilder.create().texOffs(108, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 1.5F, 0.6F, 0.0F, 0.0F));
        PartDefinition handL = forearmL.addOrReplaceChild("hand_l", CubeListBuilder.create().texOffs(26, 70).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        handL.addOrReplaceChild("finger_l0", CubeListBuilder.create().texOffs(18, 76).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 2.0F, -1.2F, -0.35F, 0.0F, 0.0F));
        handL.addOrReplaceChild("finger_l1", CubeListBuilder.create().texOffs(18, 76).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 2.0F, -1.2F, -0.35F, 0.0F, 0.0F));
        handL.addOrReplaceChild("finger_l2", CubeListBuilder.create().texOffs(18, 76).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.0F, 2.0F, -1.2F, -0.35F, 0.0F, 0.0F));
        PartDefinition legR = root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(52, 53).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F).texOffs(62, 63).addBox(-2.0F, 0.5F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition shinR = legR.addOrReplaceChild("shin_r", CubeListBuilder.create().texOffs(78, 63).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F).texOffs(102, 63).addBox(-2.0F, 0.5F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition footR = shinR.addOrReplaceChild("foot_r", CubeListBuilder.create().texOffs(28, 63).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        footR.addOrReplaceChild("toe_r0", CubeListBuilder.create().texOffs(8, 76).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F), PartPose.offset(-1.5F, 0.0F, -2.5F));
        footR.addOrReplaceChild("toe_r1", CubeListBuilder.create().texOffs(8, 76).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, -2.5F));
        footR.addOrReplaceChild("toe_r2", CubeListBuilder.create().texOffs(8, 76).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F), PartPose.offset(1.5F, 0.0F, -2.5F));
        PartDefinition legL = root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(52, 53).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F).texOffs(62, 63).addBox(-2.0F, 0.5F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(1.9F, 12.0F, 0.0F));
        PartDefinition shinL = legL.addOrReplaceChild("shin_l", CubeListBuilder.create().texOffs(78, 63).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F).texOffs(102, 63).addBox(-2.0F, 0.5F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition footL = shinL.addOrReplaceChild("foot_l", CubeListBuilder.create().texOffs(28, 63).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        footL.addOrReplaceChild("toe_l0", CubeListBuilder.create().texOffs(8, 76).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F), PartPose.offset(-1.5F, 0.0F, -2.5F));
        footL.addOrReplaceChild("toe_l1", CubeListBuilder.create().texOffs(8, 76).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, -2.5F));
        footL.addOrReplaceChild("toe_l2", CubeListBuilder.create().texOffs(8, 76).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F), PartPose.offset(1.5F, 0.0F, -2.5F));
        return LayerDefinition.create(mesh, 128, 128);
    }
    // </mobkit:layer>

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
                wings[w].zRot = -side * 0.9F * small;          // cuelgan hacia abajo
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
        shinR.xRot = Math.max(0.0F, legR.xRot) * 0.9F;
        shinL.xRot = Math.max(0.0F, legL.xRot) * 0.9F;
        head.xRot += stunned ? 0.4F : 0.0F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
