package com.heavenhell.client.model;

import com.heavenhell.entity.mob.AbyssLocustEntity;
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

/** Langosta: cuerpo alargado, cabeza con ojos, alas que zumban y patas traseras largas. Textura 64x64 (tools/mobs/rift_small.py). */
public class AbyssLocustModel extends EntityModel<AbyssLocustEntity> {

    private final ModelPart root;
    private final ModelPart wingL;
    private final ModelPart wingR;
    private final ModelPart legL;
    private final ModelPart legR;

    public AbyssLocustModel(ModelPart root) {
        this.root = root;
        this.wingL = root.getChild("wing_l");
        this.wingR = root.getChild("wing_r");
        this.legL = root.getChild("leg_l");
        this.legR = root.getChild("leg_r");
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 5.0F).texOffs(0, 15).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 19.0F, 0.0F));
        PartDefinition abd1 = body.addOrReplaceChild("abd1", CubeListBuilder.create().texOffs(46, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition abd2 = abd1.addOrReplaceChild("abd2", CubeListBuilder.create().texOffs(0, 9).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, -0.15F, 0.0F, 0.0F));
        abd2.addOrReplaceChild("abd3", CubeListBuilder.create().texOffs(18, 15).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F).texOffs(54, 15).addBox(-0.5F, -0.5F, 2.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(12, 9).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F).texOffs(26, 15).addBox(1.5F, -2.0F, -2.5F, 1.0F, 2.0F, 2.0F).texOffs(32, 15).addBox(-2.5F, -2.0F, -2.5F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 19.0F, -2.0F));
        head.addOrReplaceChild("mand_l", CubeListBuilder.create().texOffs(0, 20).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.6F, 1.0F, -3.0F, 0.0F, -0.35F, 0.0F));
        PartDefinition antL = head.addOrReplaceChild("ant_l", CubeListBuilder.create().texOffs(38, 15).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.8F, -1.2F, -2.8F, -0.6F, 0.25F, 0.0F));
        antL.addOrReplaceChild("ant2_l", CubeListBuilder.create().texOffs(42, 15).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        head.addOrReplaceChild("mand_r", CubeListBuilder.create().texOffs(0, 20).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-0.6F, 1.0F, -3.0F, 0.0F, 0.35F, 0.0F));
        PartDefinition antR = head.addOrReplaceChild("ant_r", CubeListBuilder.create().texOffs(38, 15).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-0.8F, -1.2F, -2.8F, -0.6F, -0.25F, 0.0F));
        antR.addOrReplaceChild("ant2_r", CubeListBuilder.create().texOffs(42, 15).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition wingL = root.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(36, 9).addBox(0.0F, -0.5F, 0.0F, 7.0F, 1.0F, 4.0F), PartPose.offset(1.2F, 17.2F, -1.0F));
        wingL.addOrReplaceChild("wing_l2", CubeListBuilder.create().texOffs(18, 0).addBox(0.0F, -0.5F, -1.0F, 9.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 0.4F, 0.5F));
        PartDefinition wingR = root.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(36, 9).mirror().addBox(-7.0F, -0.5F, 0.0F, 7.0F, 1.0F, 4.0F).mirror(false), PartPose.offset(-1.2F, 17.2F, -1.0F));
        wingR.addOrReplaceChild("wing_r2", CubeListBuilder.create().texOffs(18, 0).mirror().addBox(-9.0F, -0.5F, -1.0F, 9.0F, 1.0F, 5.0F).mirror(false), PartPose.offset(0.0F, 0.4F, 0.5F));
        PartDefinition legL = root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(24, 9).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(1.4F, 20.5F, 2.5F, 0.7F, 0.0F, 0.0F));
        PartDefinition tibiaL = legL.addOrReplaceChild("tibia_l", CubeListBuilder.create().texOffs(32, 9).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F).texOffs(10, 20).addBox(-0.5F, 1.5F, 0.5F, 1.0F, 1.0F, 1.0F).texOffs(10, 20).addBox(-0.5F, 3.0F, 0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -1.3F, 0.0F, 0.0F));
        tibiaL.addOrReplaceChild("tarsus_l", CubeListBuilder.create().texOffs(6, 20).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.9F, 0.0F, 0.0F));
        PartDefinition legR = root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(24, 9).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-1.4F, 20.5F, 2.5F, 0.7F, 0.0F, 0.0F));
        PartDefinition tibiaR = legR.addOrReplaceChild("tibia_r", CubeListBuilder.create().texOffs(32, 9).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F).texOffs(10, 20).addBox(-0.5F, 1.5F, 0.5F, 1.0F, 1.0F, 1.0F).texOffs(10, 20).addBox(-0.5F, 3.0F, 0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -1.3F, 0.0F, 0.0F));
        tibiaR.addOrReplaceChild("tarsus_r", CubeListBuilder.create().texOffs(6, 20).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.9F, 0.0F, 0.0F));
        PartDefinition smalllegL0 = root.addOrReplaceChild("smallleg_l0", CubeListBuilder.create().texOffs(46, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.4F, 20.5F, -1.5F, 0.5F, 0.0F, 0.3F));
        smalllegL0.addOrReplaceChild("smallleg2_l0", CubeListBuilder.create().texOffs(50, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, -0.5F));
        PartDefinition smalllegR0 = root.addOrReplaceChild("smallleg_r0", CubeListBuilder.create().texOffs(46, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.4F, 20.5F, -1.5F, 0.5F, 0.0F, -0.3F));
        smalllegR0.addOrReplaceChild("smallleg2_r0", CubeListBuilder.create().texOffs(50, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.5F));
        PartDefinition smalllegL1 = root.addOrReplaceChild("smallleg_l1", CubeListBuilder.create().texOffs(46, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.4F, 20.5F, 0.5F, 0.0F, 0.0F, 0.3F));
        smalllegL1.addOrReplaceChild("smallleg2_l1", CubeListBuilder.create().texOffs(50, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, -0.5F));
        PartDefinition smalllegR1 = root.addOrReplaceChild("smallleg_r1", CubeListBuilder.create().texOffs(46, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.4F, 20.5F, 0.5F, 0.0F, 0.0F, -0.3F));
        smalllegR1.addOrReplaceChild("smallleg2_r1", CubeListBuilder.create().texOffs(50, 15).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }
    // </mobkit:layer>

    @Override
    public void setupAnim(AbyssLocustEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        float buzz = Mth.sin(age * 2.2F) * 0.9F;
        wingL.zRot = -0.3F + buzz;
        wingR.zRot = 0.3F - buzz;
        legL.xRot = 0.7F + Mth.sin(age * 0.4F) * 0.1F;
        legR.xRot = 0.7F + Mth.sin(age * 0.4F + 1.0F) * 0.1F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
