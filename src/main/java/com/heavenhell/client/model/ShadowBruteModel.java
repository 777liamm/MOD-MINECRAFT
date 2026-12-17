package com.heavenhell.client.model;

import com.heavenhell.entity.mob.ShadowSoldierEntity;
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

/** Coloso de sombra: bestia pesada de hombros enormes, avanza con paso lento y brazos que golpean. Textura 128x128 (tools/mobs/shadow_forms.py). */
public class ShadowBruteModel extends EntityModel<ShadowSoldierEntity> {

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart hump;
    private final ModelPart legFR;
    private final ModelPart legFL;
    private final ModelPart legBR;
    private final ModelPart legBL;

    public ShadowBruteModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.hump = body.getChild("hump");
        this.legFR = root.getChild("leg_fr");
        this.legFL = root.getChild("leg_fl");
        this.legBR = root.getChild("leg_br");
        this.legBL = root.getChild("leg_bl");
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -6.0F, -7.0F, 12.0F, 11.0F, 14.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        body.addOrReplaceChild("hump", CubeListBuilder.create().texOffs(0, 25).addBox(-7.0F, -4.0F, -4.0F, 14.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(0.0F, -6.0F, -3.0F, 0.1F, 0.0F, 0.0F));
        body.addOrReplaceChild("plate_0", CubeListBuilder.create().texOffs(18, 38).addBox(-5.5F, -2.0F, -2.0F, 11.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -7.0F, -3.0F, -0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("plate_1", CubeListBuilder.create().texOffs(48, 38).addBox(-5.0F, -2.0F, -2.0F, 10.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -7.0F, 1.0F, -0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("plate_2", CubeListBuilder.create().texOffs(76, 38).addBox(-4.5F, -2.0F, -2.0F, 9.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -7.0F, 5.0F, -0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("shspike_l0", CubeListBuilder.create().texOffs(102, 38).addBox(-0.5F, -4.0F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(6.5F, -6.0F, -4.0F, 0.0F, 0.0F, 0.6F));
        body.addOrReplaceChild("shspike_l1", CubeListBuilder.create().texOffs(102, 38).addBox(-0.5F, -4.0F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(6.5F, -3.0F, -4.0F, 0.0F, 0.0F, 0.6F));
        body.addOrReplaceChild("shspike_r0", CubeListBuilder.create().texOffs(102, 38).addBox(-0.5F, -4.0F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-6.5F, -6.0F, -4.0F, 0.0F, 0.0F, -0.6F));
        body.addOrReplaceChild("shspike_r1", CubeListBuilder.create().texOffs(102, 38).addBox(-0.5F, -4.0F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-6.5F, -3.0F, -4.0F, 0.0F, 0.0F, -0.6F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(44, 25).addBox(-4.0F, -4.0F, -5.0F, 8.0F, 7.0F, 6.0F).texOffs(0, 38).addBox(-2.5F, 0.0F, -9.0F, 5.0F, 3.0F, 4.0F), PartPose.offset(0.0F, -3.0F, -8.0F));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(108, 38).addBox(-1.5F, -2.0F, -1.0F, 3.0F, 2.0F, 2.0F), PartPose.offset(4.0F, -4.0F, -1.0F));
        head.addOrReplaceChild("tusk_l", CubeListBuilder.create().texOffs(124, 38).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(2.0F, 3.0F, -8.0F, -0.5F, 0.0F, 0.1F));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(108, 38).addBox(-1.5F, -2.0F, -1.0F, 3.0F, 2.0F, 2.0F), PartPose.offset(-4.0F, -4.0F, -1.0F));
        head.addOrReplaceChild("tusk_r", CubeListBuilder.create().texOffs(124, 38).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-2.0F, 3.0F, -8.0F, -0.5F, 0.0F, -0.1F));
        PartDefinition legFr = root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(52, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F), PartPose.offset(-7.5F, 6.0F, -5.5F));
        legFr.addOrReplaceChild("shin_fr", CubeListBuilder.create().texOffs(72, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F).texOffs(118, 38).addBox(-2.0F, 7.0F, -3.5F, 1.0F, 2.0F, 2.0F).texOffs(118, 38).addBox(-0.5F, 7.0F, -3.5F, 1.0F, 2.0F, 2.0F).texOffs(118, 38).addBox(1.0F, 7.0F, -3.5F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition legFl = root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(52, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F), PartPose.offset(7.5F, 6.0F, -5.5F));
        legFl.addOrReplaceChild("shin_fl", CubeListBuilder.create().texOffs(72, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F).texOffs(118, 38).addBox(-2.0F, 7.0F, -3.5F, 1.0F, 2.0F, 2.0F).texOffs(118, 38).addBox(-0.5F, 7.0F, -3.5F, 1.0F, 2.0F, 2.0F).texOffs(118, 38).addBox(1.0F, 7.0F, -3.5F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition legBr = root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(72, 25).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offset(-5.5F, 12.0F, 5.5F));
        legBr.addOrReplaceChild("shin_br", CubeListBuilder.create().texOffs(96, 25).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 6.0F, 5.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition legBl = root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(72, 25).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offset(5.5F, 12.0F, 5.5F));
        legBl.addOrReplaceChild("shin_bl", CubeListBuilder.create().texOffs(96, 25).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 6.0F, 5.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
    // </mobkit:layer>

    @Override
    public void setupAnim(ShadowSoldierEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.6F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.6F;
        float stride = 0.5F;
        legFR.xRot = Mth.cos(limbSwing * stride) * 0.9F * limbSwingAmount;
        legBL.xRot = legFR.xRot;
        legFL.xRot = Mth.cos(limbSwing * stride + (float) Math.PI) * 0.9F * limbSwingAmount;
        legBR.xRot = legFL.xRot;
        // respira con los hombros; al atacar levanta las patas delanteras y las deja caer
        hump.xRot = 0.1F + Mth.sin(age * 0.09F) * 0.03F;
        if (e.isAggressive()) {
            float swing = Mth.sin(age * 0.45F);
            legFR.xRot = -1.1F + swing * 0.7F;
            legFL.xRot = -1.1F - swing * 0.7F;
            head.xRot += 0.25F;
        }
        body.xRot = Mth.cos(limbSwing * 0.5F * 2.0F) * 0.03F * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
