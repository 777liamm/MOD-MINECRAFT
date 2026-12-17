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

/** Sabueso de sombra: rápido, de patas largas, con espinas en el lomo y las fauces abiertas al atacar. Textura 64x64 (tools/mobs/shadow_forms.py). */
public class ShadowHoundModel extends EntityModel<ShadowSoldierEntity> {

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart legFR;
    private final ModelPart legFL;
    private final ModelPart legBR;
    private final ModelPart legBL;

    public ShadowHoundModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        this.legFR = root.getChild("leg_fr");
        this.legFL = root.getChild("leg_fl");
        this.legBR = root.getChild("leg_br");
        this.legBL = root.getChild("leg_bl");
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.0F, -6.0F, 7.0F, 6.0F, 12.0F), PartPose.offset(0.0F, 13.0F, 0.0F));
        body.addOrReplaceChild("spike_0", CubeListBuilder.create().texOffs(16, 28).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -3.0F, -4.5F, -0.4F, 0.0F, 0.0F));
        body.addOrReplaceChild("spike_1", CubeListBuilder.create().texOffs(22, 28).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -3.0F, -1.5F, -0.4F, 0.0F, 0.0F));
        body.addOrReplaceChild("spike_2", CubeListBuilder.create().texOffs(16, 28).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 1.5F, -0.4F, 0.0F, 0.0F));
        body.addOrReplaceChild("spike_3", CubeListBuilder.create().texOffs(22, 28).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 4.5F, -0.4F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(38, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 6.0F, 5.0F).texOffs(20, 18).addBox(-2.0F, 0.0F, -8.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, -1.0F, -6.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(44, 18).addBox(-2.0F, 0.0F, -4.0F, 4.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 2.0F, -4.0F));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(28, 28).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(2.0F, -3.0F, 0.0F, 0.5F, 0.0F, 0.3F));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(28, 28).mirror().addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 1.0F).mirror(false), PartPose.offsetAndRotation(-2.0F, -3.0F, 0.0F, 0.5F, 0.0F, -0.3F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -2.0F, 6.0F, 0.8F, 0.0F, 0.0F));
        PartDefinition legFr = root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(8, 18).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(-3.2F, 15.0F, -4.4F));
        legFr.addOrReplaceChild("shin_fr", CubeListBuilder.create().texOffs(36, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F).texOffs(0, 28).addBox(-2.0F, 3.0F, -3.0F, 4.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition legFl = root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(8, 18).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(3.2F, 15.0F, -4.4F));
        legFl.addOrReplaceChild("shin_fl", CubeListBuilder.create().texOffs(36, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F).texOffs(0, 28).addBox(-2.0F, 3.0F, -3.0F, 4.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition legBr = root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(8, 18).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(-3.2F, 15.0F, 4.4F));
        legBr.addOrReplaceChild("shin_br", CubeListBuilder.create().texOffs(36, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F).texOffs(0, 28).addBox(-2.0F, 3.0F, -3.0F, 4.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition legBl = root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(8, 18).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(3.2F, 15.0F, 4.4F));
        legBl.addOrReplaceChild("shin_bl", CubeListBuilder.create().texOffs(36, 18).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F).texOffs(0, 28).addBox(-2.0F, 3.0F, -3.0F, 4.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }
    // </mobkit:layer>

    @Override
    public void setupAnim(ShadowSoldierEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.6F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.6F;
        float stride = 0.66F;
        legFR.xRot = Mth.cos(limbSwing * stride) * 1.3F * limbSwingAmount;
        legBL.xRot = legFR.xRot;
        legFL.xRot = Mth.cos(limbSwing * stride + (float) Math.PI) * 1.3F * limbSwingAmount;
        legBR.xRot = legFL.xRot;
        ModelPart jaw = head.getChild("jaw");
        jaw.xRot = e.isAggressive() ? 0.5F + Mth.sin(age * 0.6F) * 0.08F : 0.05F;
        tail.xRot = 0.8F + Mth.sin(age * 0.18F) * 0.12F - limbSwingAmount * 0.5F;
        tail.yRot = Mth.cos(age * 0.14F) * 0.25F;
        body.xRot = Mth.cos(limbSwing * 0.66F * 2.0F) * 0.04F * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
