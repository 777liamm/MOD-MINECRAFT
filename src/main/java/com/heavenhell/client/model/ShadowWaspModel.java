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

/** Avispa de sombra: exploradora voladora de cuerpo segmentado, alas que baten y aguijón. Textura 64x64 (tools/mobs/shadow_forms.py). */
public class ShadowWaspModel extends EntityModel<ShadowSoldierEntity> {

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart abdomen;
    private final ModelPart wingL;
    private final ModelPart wingR;
    private final ModelPart wing2L;
    private final ModelPart wing2R;

    public ShadowWaspModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.abdomen = body.getChild("abdomen");
        this.wingL = body.getChild("wing_l");
        this.wingR = body.getChild("wing_r");
        this.wing2L = body.getChild("wing2_l");
        this.wing2R = body.getChild("wing2_r");
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 5.0F, 6.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition abdomen = body.addOrReplaceChild("abdomen", CubeListBuilder.create().texOffs(22, 0).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition tail = abdomen.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(44, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, 0.45F, 0.0F, 0.0F));
        tail.addOrReplaceChild("stinger", CubeListBuilder.create().texOffs(46, 11).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 11).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(0.0F, -0.5F, -3.0F));
        head.addOrReplaceChild("mand_l", CubeListBuilder.create().texOffs(30, 19).addBox(-0.5F, 0.0F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(1.0F, 1.5F, -4.0F, 0.0F, -0.5F, 0.0F));
        head.addOrReplaceChild("antenna_l", CubeListBuilder.create().texOffs(58, 11).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(1.0F, -2.0F, -3.0F, -0.9F, 0.0F, 0.3F));
        head.addOrReplaceChild("mand_r", CubeListBuilder.create().texOffs(30, 19).addBox(-0.5F, 0.0F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-1.0F, 1.5F, -4.0F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("antenna_r", CubeListBuilder.create().texOffs(58, 11).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, -2.0F, -3.0F, -0.9F, 0.0F, -0.3F));
        body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(16, 11).addBox(0.0F, -0.5F, -1.5F, 10.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(2.0F, -2.5F, -1.0F, 0.0F, 0.0F, -0.5F));
        body.addOrReplaceChild("wing2_l", CubeListBuilder.create().texOffs(4, 19).addBox(0.0F, -0.5F, -1.0F, 7.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(2.0F, -2.2F, 1.5F, 0.0F, 0.0F, -0.4F));
        body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(16, 11).mirror().addBox(-10.0F, -0.5F, -1.5F, 10.0F, 1.0F, 5.0F).mirror(false), PartPose.offsetAndRotation(-2.0F, -2.5F, -1.0F, 0.0F, 0.0F, 0.5F));
        body.addOrReplaceChild("wing2_r", CubeListBuilder.create().texOffs(4, 19).mirror().addBox(-7.0F, -0.5F, -1.0F, 7.0F, 1.0F, 4.0F).mirror(false), PartPose.offsetAndRotation(-2.0F, -2.2F, 1.5F, 0.0F, 0.0F, 0.4F));
        PartDefinition legFr = body.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(0, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-2.0F, 2.5F, -1.5F, 0.4F, 0.0F, -0.5F));
        legFr.addOrReplaceChild("shin_fr", CubeListBuilder.create().texOffs(26, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.9F));
        PartDefinition legFl = body.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(0, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(2.0F, 2.5F, -1.5F, 0.4F, 0.0F, 0.5F));
        legFl.addOrReplaceChild("shin_fl", CubeListBuilder.create().texOffs(26, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, -0.9F));
        PartDefinition legBr = body.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(0, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-2.0F, 2.5F, 1.5F, -0.2F, 0.0F, -0.5F));
        legBr.addOrReplaceChild("shin_br", CubeListBuilder.create().texOffs(26, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.9F));
        PartDefinition legBl = body.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(0, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(2.0F, 2.5F, 1.5F, -0.2F, 0.0F, 0.5F));
        legBl.addOrReplaceChild("shin_bl", CubeListBuilder.create().texOffs(26, 19).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, -0.9F));
        return LayerDefinition.create(mesh, 64, 64);
    }
    // </mobkit:layer>

    @Override
    public void setupAnim(ShadowSoldierEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.5F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.5F;
        float flap = Mth.sin(age * 1.9F) * 0.65F;
        wingL.zRot = -0.5F - flap;
        wingR.zRot = 0.5F + flap;
        wing2L.zRot = -0.4F - flap * 0.9F;
        wing2R.zRot = 0.4F + flap * 0.9F;
        // el abdomen se curva hacia delante para picar cuando ataca
        abdomen.xRot = e.isAggressive() ? 0.1F + Mth.sin(age * 0.5F) * 0.25F : 0.5F + Mth.sin(age * 0.2F) * 0.06F;
        body.xRot = 0.15F + limbSwingAmount * 0.35F;
        body.y = 12.0F + Mth.sin(age * 0.17F) * 0.8F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
