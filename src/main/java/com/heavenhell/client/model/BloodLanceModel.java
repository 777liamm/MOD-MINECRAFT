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

/** Lanza de sangre: asta de hueso lacado, collar de hierro con púas, hoja de cristal y tres cintas de sangre. Punta hacia -Z. Textura 128x128. */
public class BloodLanceModel extends EntityModel<BloodLanceEntity> {

    private final ModelPart root;
    private final ModelPart lance;
    private final ModelPart[][] ribbons = new ModelPart[3][3];

    public BloodLanceModel(ModelPart root) {
        this.root = root;
        this.lance = root.getChild("lance");
        String[] suffix = {"", "b", "c"};
        for (int k = 0; k < 3; k++) {
            ModelPart a = lance.getChild("rib_" + k);
            ribbons[k][0] = a;
            ribbons[k][1] = a.getChild("rib_" + k + "b");
            ribbons[k][2] = ribbons[k][1].getChild("rib_" + k + "c");
        }
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition lance = root.addOrReplaceChild("lance", CubeListBuilder.create(), PartPose.ZERO);
        lance.addOrReplaceChild("shaft_a", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -14.0F, 2.0F, 2.0F, 34.0F), PartPose.ZERO);
        lance.addOrReplaceChild("shaft_b", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -14.0F, 2.0F, 2.0F, 34.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        lance.addOrReplaceChild("band_0a", CubeListBuilder.create().texOffs(52, 44).addBox(-1.6F, -1.6F, 6.0F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
        lance.addOrReplaceChild("band_0b", CubeListBuilder.create().texOffs(52, 44).addBox(-1.6F, -1.6F, 6.0F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        lance.addOrReplaceChild("band_1a", CubeListBuilder.create().texOffs(52, 44).addBox(-1.6F, -1.6F, 10.0F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
        lance.addOrReplaceChild("band_1b", CubeListBuilder.create().texOffs(52, 44).addBox(-1.6F, -1.6F, 10.0F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        lance.addOrReplaceChild("band_2a", CubeListBuilder.create().texOffs(52, 44).addBox(-1.6F, -1.6F, 14.0F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
        lance.addOrReplaceChild("band_2b", CubeListBuilder.create().texOffs(52, 44).addBox(-1.6F, -1.6F, 14.0F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        lance.addOrReplaceChild("band_3a", CubeListBuilder.create().texOffs(52, 44).addBox(-1.6F, -1.6F, 18.0F, 3.0F, 3.0F, 1.0F), PartPose.ZERO);
        lance.addOrReplaceChild("band_3b", CubeListBuilder.create().texOffs(52, 44).addBox(-1.6F, -1.6F, 18.0F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        lance.addOrReplaceChild("pommel_a", CubeListBuilder.create().texOffs(72, 0).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 22.0F, 0.785F, 0.785F, 0.0F));
        lance.addOrReplaceChild("pommel_b", CubeListBuilder.create().texOffs(30, 36).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 22.0F, 0.0F, 0.785F, 0.785F));
        lance.addOrReplaceChild("collar_a", CubeListBuilder.create().texOffs(88, 0).addBox(-2.5F, -2.5F, -16.0F, 5.0F, 5.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("collar_b", CubeListBuilder.create().texOffs(88, 0).addBox(-2.5F, -2.5F, -16.0F, 5.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition thorn0 = lance.addOrReplaceChild("thorn_0", CubeListBuilder.create().texOffs(84, 44).addBox(2.0F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, -14.0F));
        thorn0.addOrReplaceChild("thorn_0b", CubeListBuilder.create().texOffs(74, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(2.5F, 0.0F, 2.0F, 0.0F, 0.55F, 0.0F));
        PartDefinition thorn1 = lance.addOrReplaceChild("thorn_1", CubeListBuilder.create().texOffs(84, 44).addBox(2.0F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -14.0F, 0.0F, 0.0F, 1.5708F));
        thorn1.addOrReplaceChild("thorn_1b", CubeListBuilder.create().texOffs(74, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(2.5F, 0.0F, 2.0F, 0.0F, 0.55F, 0.0F));
        PartDefinition thorn2 = lance.addOrReplaceChild("thorn_2", CubeListBuilder.create().texOffs(84, 44).addBox(2.0F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -14.0F, 0.0F, 0.0F, 3.1416F));
        thorn2.addOrReplaceChild("thorn_2b", CubeListBuilder.create().texOffs(74, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(2.5F, 0.0F, 2.0F, 0.0F, 0.55F, 0.0F));
        PartDefinition thorn3 = lance.addOrReplaceChild("thorn_3", CubeListBuilder.create().texOffs(84, 44).addBox(2.0F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -14.0F, 0.0F, 0.0F, 4.7124F));
        thorn3.addOrReplaceChild("thorn_3b", CubeListBuilder.create().texOffs(74, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(2.5F, 0.0F, 2.0F, 0.0F, 0.55F, 0.0F));
        lance.addOrReplaceChild("blade_h0", CubeListBuilder.create().texOffs(100, 36).addBox(-3.0F, -0.5F, -17.0F, 6.0F, 1.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_v0", CubeListBuilder.create().texOffs(14, 36).addBox(-0.5F, -2.0F, -17.0F, 1.0F, 4.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_h1", CubeListBuilder.create().texOffs(0, 44).addBox(-2.5F, -0.5F, -20.0F, 5.0F, 1.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_v1", CubeListBuilder.create().texOffs(22, 36).addBox(-0.5F, -2.0F, -20.0F, 1.0F, 4.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_h2", CubeListBuilder.create().texOffs(16, 44).addBox(-2.0F, -0.5F, -23.0F, 4.0F, 1.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_v2", CubeListBuilder.create().texOffs(66, 36).addBox(-0.5F, -1.5F, -23.0F, 1.0F, 3.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_h3", CubeListBuilder.create().texOffs(30, 44).addBox(-1.5F, -0.5F, -26.0F, 3.0F, 1.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_v3", CubeListBuilder.create().texOffs(84, 36).addBox(-0.5F, -1.0F, -26.0F, 1.0F, 2.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_h4", CubeListBuilder.create().texOffs(42, 44).addBox(-1.0F, -0.5F, -29.0F, 2.0F, 1.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_v4", CubeListBuilder.create().texOffs(92, 36).addBox(-0.5F, -1.0F, -29.0F, 1.0F, 2.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_h5", CubeListBuilder.create().texOffs(60, 44).addBox(-0.5F, -0.5F, -32.0F, 1.0F, 1.0F, 3.0F), PartPose.ZERO);
        lance.addOrReplaceChild("blade_v5", CubeListBuilder.create().texOffs(68, 44).addBox(-0.5F, -0.5F, -32.0F, 1.0F, 1.0F, 3.0F), PartPose.ZERO);
        PartDefinition barbL = lance.addOrReplaceChild("barb_l", CubeListBuilder.create().texOffs(42, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(2.6F, 0.0F, -16.5F, 0.0F, -0.45F, 0.0F));
        barbL.addOrReplaceChild("barb2_l", CubeListBuilder.create().texOffs(76, 44).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, 0.0F, 0.7F, 0.0F));
        PartDefinition barbR = lance.addOrReplaceChild("barb_r", CubeListBuilder.create().texOffs(42, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(-2.6F, 0.0F, -16.5F, 0.0F, 0.45F, 0.0F));
        barbR.addOrReplaceChild("barb2_r", CubeListBuilder.create().texOffs(76, 44).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, 0.0F, -0.7F, 0.0F));
        PartDefinition rib0 = lance.addOrReplaceChild("rib_0", CubeListBuilder.create().texOffs(104, 0).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offset(1.6F, 0.0F, -12.0F));
        PartDefinition rib0b = rib0.addOrReplaceChild("rib_0b", CubeListBuilder.create().texOffs(0, 36).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        rib0b.addOrReplaceChild("rib_0c", CubeListBuilder.create().texOffs(54, 36).addBox(0.0F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        PartDefinition rib1 = lance.addOrReplaceChild("rib_1", CubeListBuilder.create().texOffs(104, 0).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-0.8F, 1.3856F, -12.0F, 0.0F, 0.0F, 2.0944F));
        PartDefinition rib1b = rib1.addOrReplaceChild("rib_1b", CubeListBuilder.create().texOffs(0, 36).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        rib1b.addOrReplaceChild("rib_1c", CubeListBuilder.create().texOffs(54, 36).addBox(0.0F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        PartDefinition rib2 = lance.addOrReplaceChild("rib_2", CubeListBuilder.create().texOffs(104, 0).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-0.8F, -1.3856F, -12.0F, 0.0F, 0.0F, 4.1888F));
        PartDefinition rib2b = rib2.addOrReplaceChild("rib_2b", CubeListBuilder.create().texOffs(0, 36).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        rib2b.addOrReplaceChild("rib_2c", CubeListBuilder.create().texOffs(54, 36).addBox(0.0F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
    // </mobkit:layer>

    /** Las cintas ondean con la edad y se estiran hacia atrás cuanto más rápido vuela. */
    @Override
    public void setupAnim(BloodLanceEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        float speed = limbSwingAmount;
        for (int k = 0; k < 3; k++) {
            float ph = k * 2.1F;
            ribbons[k][0].yRot = Mth.sin(age * 0.35F + ph) * (0.25F - 0.15F * speed);
            ribbons[k][0].xRot = Mth.cos(age * 0.29F + ph) * (0.2F - 0.1F * speed);
            ribbons[k][1].yRot = Mth.sin(age * 0.42F + ph + 1.0F) * (0.45F - 0.25F * speed);
            ribbons[k][1].xRot = Mth.cos(age * 0.33F + ph + 0.6F) * (0.35F - 0.2F * speed);
            ribbons[k][2].yRot = Mth.sin(age * 0.5F + ph + 2.0F) * (0.6F - 0.3F * speed);
            ribbons[k][2].xRot = Mth.cos(age * 0.4F + ph + 1.4F) * (0.5F - 0.3F * speed);
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
