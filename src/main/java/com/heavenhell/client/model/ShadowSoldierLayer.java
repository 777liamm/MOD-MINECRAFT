package com.heavenhell.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Capa humanoide de los soldados y caballeros de sombra (usa los nombres de HumanoidModel, así camina y ataca como
 * un humanoide normal). La geometría y las dos texturas (128x128) salen de tools/mobs/shadow.py.
 */
public final class ShadowSoldierLayer {

    private ShadowSoldierLayer() {
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F).texOffs(88, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 4.0F, 9.0F).texOffs(22, 39).addBox(-5.0F, -1.0F, -3.0F, 10.0F, 3.0F, 6.0F).texOffs(8, 16).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 3.0F, 9.0F).texOffs(0, 29).addBox(-4.5F, -5.5F, -4.5F, 9.0F, 1.0F, 9.0F), PartPose.ZERO);
        PartDefinition hornL = head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(106, 49).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(4.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.8F));
        hornL.addOrReplaceChild("horn2_l", CubeListBuilder.create().texOffs(114, 49).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.2F, 0.0F, -0.9F));
        PartDefinition hornR = head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(106, 49).mirror().addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F).mirror(false), PartPose.offsetAndRotation(-4.0F, -7.0F, 0.0F, 0.0F, 0.0F, -0.8F));
        hornR.addOrReplaceChild("horn2_r", CubeListBuilder.create().texOffs(114, 49).mirror().addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F).mirror(false), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.2F, 0.0F, 0.9F));
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(0, 39).addBox(-0.5F, -4.0F, -3.0F, 1.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 3.0F, 0.4F, 0.0F, 0.0F));
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F).texOffs(72, 49).addBox(-4.5F, 8.0F, -2.5F, 9.0F, 2.0F, 5.0F).texOffs(32, 49).addBox(-4.5F, 0.2F, -3.0F, 9.0F, 7.0F, 1.0F).texOffs(100, 49).addBox(-1.0F, 0.6F, -3.5F, 2.0F, 6.0F, 1.0F).texOffs(0, 57).addBox(-4.5F, 7.5F, -2.8F, 9.0F, 3.0F, 1.0F).texOffs(80, 39).addBox(-4.5F, 0.2F, 2.0F, 9.0F, 8.0F, 1.0F).texOffs(0, 49).addBox(-5.0F, -1.0F, -3.0F, 10.0F, 2.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild("rag_0", CubeListBuilder.create().texOffs(14, 39).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 11.0F, 2.2F, 0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("rag_1", CubeListBuilder.create().texOffs(0, 16).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 11.0F, 2.2F, 0.15F, 0.0F, 0.0F));
        body.addOrReplaceChild("rag_2", CubeListBuilder.create().texOffs(98, 16).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(1.5F, 11.0F, 2.2F, 0.18F, 0.0F, 0.0F));
        body.addOrReplaceChild("rag_3", CubeListBuilder.create().texOffs(118, 39).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 11.0F, 2.2F, 0.21F, 0.0F, 0.0F));
        PartDefinition cape = body.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(66, 29).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 1.0F, 3.0F, 0.12F, 0.0F, 0.0F));
        cape.addOrReplaceChild("cape2", CubeListBuilder.create().texOffs(100, 39).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(56, 0).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F).texOffs(52, 49).addBox(-3.5F, 5.0F, -2.5F, 5.0F, 3.0F, 5.0F).texOffs(86, 29).addBox(-3.5F, 4.0F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("pauld_right_arm", CubeListBuilder.create().texOffs(54, 39).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 2.0F, 7.0F).texOffs(36, 29).addBox(-3.5F, -1.6F, -4.0F, 7.0F, 2.0F, 8.0F).texOffs(44, 16).addBox(-4.0F, -0.2F, -4.5F, 8.0F, 2.0F, 9.0F), PartPose.offsetAndRotation(-1.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.3F));
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(56, 0).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F).texOffs(52, 49).addBox(-1.5F, 5.0F, -2.5F, 5.0F, 3.0F, 5.0F).texOffs(86, 29).addBox(-1.5F, 4.0F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("pauld_left_arm", CubeListBuilder.create().texOffs(54, 39).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 2.0F, 7.0F).texOffs(36, 29).addBox(-3.5F, -1.6F, -4.0F, 7.0F, 2.0F, 8.0F).texOffs(44, 16).addBox(-4.0F, -0.2F, -4.5F, 8.0F, 2.0F, 9.0F), PartPose.offsetAndRotation(1.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.3F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(72, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F).texOffs(106, 29).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 5.0F, 5.0F).texOffs(78, 16).addBox(-2.5F, 6.0F, -2.5F, 5.0F, 6.0F, 5.0F).texOffs(20, 57).addBox(-2.5F, 3.0F, -3.0F, 5.0F, 3.0F, 1.0F), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(72, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F).texOffs(106, 29).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 5.0F, 5.0F).texOffs(78, 16).addBox(-2.5F, 6.0F, -2.5F, 5.0F, 6.0F, 5.0F).texOffs(20, 57).addBox(-2.5F, 3.0F, -3.0F, 5.0F, 3.0F, 1.0F), PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
    // </mobkit:layer>
}
