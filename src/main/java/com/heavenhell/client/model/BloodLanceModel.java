package com.heavenhell.client.model;

import com.heavenhell.entity.BloodLanceEntity;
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

/** Lanza de sangre: asta recta de sangre coagulada, aletas curvas hacia adelante, hoja de cristal en forma de hoja y tres gotas que orbitan su base. Punta hacia -Z. Textura 128x128. */
public class BloodLanceModel extends EntityModel<BloodLanceEntity> {

    private final ModelPart root;
    private final ModelPart lance;
    private final ModelPart[] orbits = new ModelPart[3];

    public BloodLanceModel(ModelPart root) {
        this.root = root;
        this.lance = root.getChild("lance");
        for (int k = 0; k < 3; k++) {
            orbits[k] = lance.getChild("orbit_" + k);
        }
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition lance = root.addOrReplaceChild("lance", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition sh0 = lance.addOrReplaceChild("sh0", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 22.0F));
        PartDefinition sh1 = sh0.addOrReplaceChild("sh1", CubeListBuilder.create().texOffs(18, 0).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, -6.0F));
        PartDefinition sh2 = sh1.addOrReplaceChild("sh2", CubeListBuilder.create().texOffs(36, 0).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, -6.0F));
        PartDefinition sh3 = sh2.addOrReplaceChild("sh3", CubeListBuilder.create().texOffs(54, 0).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, -6.0F));
        PartDefinition sh4 = sh3.addOrReplaceChild("sh4", CubeListBuilder.create().texOffs(20, 9).addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -6.0F));
        PartDefinition finR0 = sh4.addOrReplaceChild("fin_r0", CubeListBuilder.create().texOffs(42, 16).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(1.0F, 0.0F, -1.5F, 0.0F, 0.25F, 0.0F));
        PartDefinition finR1 = finR0.addOrReplaceChild("fin_r1", CubeListBuilder.create().texOffs(58, 16).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(6.0F, 0.0F, 0.0F, 0.0F, 0.55F, 0.0F));
        PartDefinition finR2 = finR1.addOrReplaceChild("fin_r2", CubeListBuilder.create().texOffs(90, 16).addBox(0.0F, -0.5F, -1.0F, 5.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(6.0F, 0.0F, 0.0F, 0.0F, 0.6F, 0.0F));
        finR2.addOrReplaceChild("fin_r3", CubeListBuilder.create().texOffs(116, 16).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(5.0F, 0.0F, 0.0F, 0.0F, 0.7F, 0.0F));
        PartDefinition finL0 = sh4.addOrReplaceChild("fin_l0", CubeListBuilder.create().texOffs(42, 16).addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-1.0F, 0.0F, -1.5F, 0.0F, -0.25F, 0.0F));
        PartDefinition finL1 = finL0.addOrReplaceChild("fin_l1", CubeListBuilder.create().texOffs(58, 16).addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-6.0F, 0.0F, 0.0F, 0.0F, -0.55F, 0.0F));
        PartDefinition finL2 = finL1.addOrReplaceChild("fin_l2", CubeListBuilder.create().texOffs(90, 16).addBox(-5.0F, -0.5F, -1.0F, 5.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-6.0F, 0.0F, 0.0F, 0.0F, -0.6F, 0.0F));
        finL2.addOrReplaceChild("fin_l3", CubeListBuilder.create().texOffs(116, 16).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-5.0F, 0.0F, 0.0F, 0.0F, -0.7F, 0.0F));
        PartDefinition bl0 = sh4.addOrReplaceChild("bl0", CubeListBuilder.create().texOffs(90, 9).addBox(-1.5F, -1.0F, -4.0F, 3.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        PartDefinition bl1 = bl0.addOrReplaceChild("bl1", CubeListBuilder.create().texOffs(56, 9).addBox(-2.5F, -1.0F, -4.0F, 5.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        PartDefinition bl2 = bl1.addOrReplaceChild("bl2", CubeListBuilder.create().texOffs(34, 9).addBox(-3.5F, -1.0F, -4.0F, 7.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        PartDefinition bl3 = bl2.addOrReplaceChild("bl3", CubeListBuilder.create().texOffs(72, 0).addBox(-3.5F, -1.0F, -5.0F, 7.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        PartDefinition bl4 = bl3.addOrReplaceChild("bl4", CubeListBuilder.create().texOffs(96, 0).addBox(-3.0F, -1.0F, -5.0F, 6.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition bl5 = bl4.addOrReplaceChild("bl5", CubeListBuilder.create().texOffs(0, 9).addBox(-2.5F, -1.0F, -5.0F, 5.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition bl6 = bl5.addOrReplaceChild("bl6", CubeListBuilder.create().texOffs(74, 9).addBox(-2.0F, -1.0F, -4.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition bl7 = bl6.addOrReplaceChild("bl7", CubeListBuilder.create().texOffs(104, 9).addBox(-1.5F, -1.0F, -4.0F, 3.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        PartDefinition bl8 = bl7.addOrReplaceChild("bl8", CubeListBuilder.create().texOffs(0, 16).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        bl8.addOrReplaceChild("bl9", CubeListBuilder.create().texOffs(12, 16).addBox(-0.5F, -1.0F, -4.0F, 1.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -4.0F));
        sh3.addOrReplaceChild("band_3", CubeListBuilder.create().texOffs(22, 16).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -2.5F));
        sh1.addOrReplaceChild("band_1", CubeListBuilder.create().texOffs(22, 16).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -1.5F));
        PartDefinition pommel = lance.addOrReplaceChild("pommel", CubeListBuilder.create().texOffs(32, 16).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 22.0F));
        PartDefinition pommelTip = pommel.addOrReplaceChild("pommel_tip", CubeListBuilder.create().texOffs(74, 16).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 2.0F));
        pommelTip.addOrReplaceChild("pommel_pt", CubeListBuilder.create().texOffs(104, 16).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 2.0F));
        PartDefinition orbit0 = lance.addOrReplaceChild("orbit_0", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, -6.0F));
        PartDefinition drop0 = orbit0.addOrReplaceChild("drop_0", CubeListBuilder.create().texOffs(82, 16).addBox(4.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        drop0.addOrReplaceChild("drop_0t", CubeListBuilder.create().texOffs(110, 16).addBox(4.5F, -0.5F, 1.0F, 1.0F, 1.0F, 2.0F), PartPose.ZERO);
        PartDefinition orbit1 = lance.addOrReplaceChild("orbit_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, 0.0F, 2.0944F));
        PartDefinition drop1 = orbit1.addOrReplaceChild("drop_1", CubeListBuilder.create().texOffs(82, 16).addBox(4.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        drop1.addOrReplaceChild("drop_1t", CubeListBuilder.create().texOffs(110, 16).addBox(4.5F, -0.5F, 1.0F, 1.0F, 1.0F, 2.0F), PartPose.ZERO);
        PartDefinition orbit2 = lance.addOrReplaceChild("orbit_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, 0.0F, 4.1888F));
        PartDefinition drop2 = orbit2.addOrReplaceChild("drop_2", CubeListBuilder.create().texOffs(82, 16).addBox(4.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        drop2.addOrReplaceChild("drop_2t", CubeListBuilder.create().texOffs(110, 16).addBox(4.5F, -0.5F, 1.0F, 1.0F, 1.0F, 2.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }
    // </mobkit:layer>

    /** Las tres gotas giran alrededor de la base de la hoja; mas rapido cuanto mas rapido vuela. */
    @Override
    public void setupAnim(BloodLanceEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        float speed = limbSwingAmount;
        for (int k = 0; k < 3; k++) {
            orbits[k].zRot = k * 2.0944F + age * (0.16F + 0.05F * k + 0.12F * speed);
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
