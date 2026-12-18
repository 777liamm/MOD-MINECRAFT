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
        PartDefinition sh0 = lance.addOrReplaceChild("sh0", CubeListBuilder.create().texOffs(102, 0).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 17.0F));
        PartDefinition sh1 = sh0.addOrReplaceChild("sh1", CubeListBuilder.create().texOffs(0, 10).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.05F, -0.07F, 0.0F));
        PartDefinition sh2 = sh1.addOrReplaceChild("sh2", CubeListBuilder.create().texOffs(18, 10).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, -0.04F, 0.08F, 0.0F));
        PartDefinition sh3 = sh2.addOrReplaceChild("sh3", CubeListBuilder.create().texOffs(36, 10).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.06F, -0.05F, 0.0F));
        PartDefinition sh4 = sh3.addOrReplaceChild("sh4", CubeListBuilder.create().texOffs(90, 10).addBox(-1.0F, -1.5F, -6.0F, 2.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, -0.05F, 0.06F, 0.0F));
        PartDefinition sh5 = sh4.addOrReplaceChild("sh5", CubeListBuilder.create().texOffs(54, 10).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.04F, -0.04F, 0.0F));
        sh5.addOrReplaceChild("thorn_8", CubeListBuilder.create().texOffs(74, 27).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(-1.3825F, -0.2208F, -2.5F, 0.0946F, -0.5925F, 0.0F));
        PartDefinition bl0 = sh5.addOrReplaceChild("bl0", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -1.5F, -7.0F, 8.0F, 3.0F, 7.0F), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition bl1 = bl0.addOrReplaceChild("bl1", CubeListBuilder.create().texOffs(54, 0).addBox(-3.0F, -1.5F, -6.0F, 7.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.02F, 0.05F, 0.0F));
        PartDefinition bl2 = bl1.addOrReplaceChild("bl2", CubeListBuilder.create().texOffs(0, 19).addBox(-2.7F, -1.0F, -6.0F, 6.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, -0.03F, -0.04F, 0.0F));
        PartDefinition bl3 = bl2.addOrReplaceChild("bl3", CubeListBuilder.create().texOffs(38, 19).addBox(-1.6F, -1.0F, -5.0F, 4.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.03F, 0.05F, 0.0F));
        PartDefinition bl4 = bl3.addOrReplaceChild("bl4", CubeListBuilder.create().texOffs(34, 27).addBox(-1.4F, -0.5F, -4.0F, 3.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.02F, -0.04F, 0.0F));
        bl4.addOrReplaceChild("bl5", CubeListBuilder.create().texOffs(104, 27).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.01F, 0.02F, 0.0F));
        PartDefinition shard4 = bl2.addOrReplaceChild("shard_4", CubeListBuilder.create().texOffs(48, 27).addBox(-1.5F, -0.5F, -4.0F, 3.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(-2.5F, 0.0F, -2.0F, 0.0F, 0.8F, 0.0F));
        shard4.addOrReplaceChild("shard_4b", CubeListBuilder.create().texOffs(112, 27).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, -0.25F, 0.0F));
        PartDefinition shard2 = bl1.addOrReplaceChild("shard_2", CubeListBuilder.create().texOffs(100, 19).addBox(-1.5F, -0.5F, -5.0F, 3.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(3.0F, 0.0F, -2.0F, 0.0F, -0.65F, 0.0F));
        shard2.addOrReplaceChild("shard_2b", CubeListBuilder.create().texOffs(120, 27).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.25F, 0.0F));
        PartDefinition shard3 = bl1.addOrReplaceChild("shard_3", CubeListBuilder.create().texOffs(80, 0).addBox(-1.5F, -0.5F, -8.0F, 3.0F, 1.0F, 8.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, -2.0F, 0.0F, 0.5F, 0.0F));
        shard3.addOrReplaceChild("shard_3b", CubeListBuilder.create().texOffs(0, 33).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, -0.25F, 0.0F));
        PartDefinition shard0 = bl0.addOrReplaceChild("shard_0", CubeListBuilder.create().texOffs(30, 0).addBox(-1.5F, -0.5F, -9.0F, 3.0F, 1.0F, 9.0F), PartPose.offsetAndRotation(3.5F, 0.0F, -2.0F, 0.0F, -0.55F, 0.0F));
        shard0.addOrReplaceChild("shard_0b", CubeListBuilder.create().texOffs(8, 33).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.0F, 0.25F, 0.0F));
        PartDefinition shard1 = bl0.addOrReplaceChild("shard_1", CubeListBuilder.create().texOffs(56, 19).addBox(-1.5F, -0.5F, -6.0F, 3.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(-3.5F, 0.0F, -2.0F, 0.0F, 0.75F, 0.0F));
        shard1.addOrReplaceChild("shard_1b", CubeListBuilder.create().texOffs(16, 33).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, -0.25F, 0.0F));
        PartDefinition fang0 = sh5.addOrReplaceChild("fang_0", CubeListBuilder.create().texOffs(116, 19).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(1.6F, 0.0F, -1.0F, 0.0F, -0.85F, 0.0F));
        fang0.addOrReplaceChild("fang_0b", CubeListBuilder.create().texOffs(24, 33).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 1.5F, 0.0F));
        PartDefinition fang1 = sh5.addOrReplaceChild("fang_1", CubeListBuilder.create().texOffs(84, 27).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(-1.6F, 0.0F, -1.0F, 0.0F, 0.95F, 0.0F));
        fang1.addOrReplaceChild("fang_1b", CubeListBuilder.create().texOffs(32, 33).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, -1.5F, 0.0F));
        PartDefinition fang2 = sh5.addOrReplaceChild("fang_2", CubeListBuilder.create().texOffs(116, 19).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -1.6F, -1.0F, -0.75F, 0.0F, 0.0F));
        fang2.addOrReplaceChild("fang_2b", CubeListBuilder.create().texOffs(40, 33).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 1.5F, 0.0F, 0.0F));
        PartDefinition thorn7 = sh4.addOrReplaceChild("thorn_7", CubeListBuilder.create().texOffs(0, 27).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(1.3721F, 0.2781F, -3.0F, -0.0993F, 0.49F, 0.0F));
        thorn7.addOrReplaceChild("thorn_7b", CubeListBuilder.create().texOffs(56, 33).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, -0.0695F, 0.343F, 0.0F));
        PartDefinition thorn5 = sh3.addOrReplaceChild("thorn_5", CubeListBuilder.create().texOffs(74, 19).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.8886F, -1.0819F, -3.5F, 0.3477F, 0.2856F, 0.0F));
        thorn5.addOrReplaceChild("thorn_5b", CubeListBuilder.create().texOffs(56, 33).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.2705F, 0.2221F, 0.0F));
        sh3.addOrReplaceChild("thorn_6", CubeListBuilder.create().texOffs(74, 27).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(-0.7068F, 1.2085F, -1.0F, -0.5611F, -0.3281F, 0.0F));
        PartDefinition thorn3 = sh2.addOrReplaceChild("thorn_3", CubeListBuilder.create().texOffs(0, 27).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.238F, 1.3796F, -4.0F, -0.542F, 0.0935F, 0.0F));
        thorn3.addOrReplaceChild("thorn_3b", CubeListBuilder.create().texOffs(56, 33).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, -0.3449F, 0.0595F, 0.0F));
        sh2.addOrReplaceChild("thorn_4", CubeListBuilder.create().texOffs(48, 33).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-1.1873F, -0.7418F, -1.5F, 0.3709F, -0.5937F, 0.0F));
        sh1.addOrReplaceChild("thorn_1", CubeListBuilder.create().texOffs(74, 27).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(-1.1996F, 0.7217F, -3.5F, -0.3093F, -0.5141F, 0.0F));
        PartDefinition thorn2 = sh1.addOrReplaceChild("thorn_2", CubeListBuilder.create().texOffs(74, 19).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(-0.2951F, -1.3685F, -1.5F, 0.391F, -0.0843F, 0.0F));
        thorn2.addOrReplaceChild("thorn_2b", CubeListBuilder.create().texOffs(56, 33).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.3421F, -0.0738F, 0.0F));
        PartDefinition thorn0 = sh0.addOrReplaceChild("thorn_0", CubeListBuilder.create().texOffs(0, 27).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(1.1555F, 0.7905F, -2.0F, -0.2823F, 0.4127F, 0.0F));
        thorn0.addOrReplaceChild("thorn_0b", CubeListBuilder.create().texOffs(56, 33).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, -0.1976F, 0.2889F, 0.0F));
        lance.addOrReplaceChild("clot_0", CubeListBuilder.create().texOffs(72, 10).addBox(-2.5F, -2.5F, -2.0F, 5.0F, 5.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 19.0F, 0.5F, 0.7F, 0.2F));
        lance.addOrReplaceChild("clot_1", CubeListBuilder.create().texOffs(12, 27).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(1.2F, -0.8F, 21.5F, 0.9F, 0.2F, 0.6F));
        lance.addOrReplaceChild("clot_2", CubeListBuilder.create().texOffs(62, 27).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(-1.0F, 1.0F, 22.5F, 0.2F, 0.9F, 0.4F));
        lance.addOrReplaceChild("clot_3", CubeListBuilder.create().texOffs(24, 27).addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.4F, 1.4F, 20.5F, 0.6F, 0.3F, 0.8F));
        PartDefinition rib0 = lance.addOrReplaceChild("rib_0", CubeListBuilder.create().texOffs(24, 19).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(1.6579F, 0.701F, 20.0F, 0.0F, 0.0F, 0.4F));
        PartDefinition rib0b = rib0.addOrReplaceChild("rib_0b", CubeListBuilder.create().texOffs(88, 19).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        rib0b.addOrReplaceChild("rib_0c", CubeListBuilder.create().texOffs(94, 27).addBox(0.0F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition rib1 = lance.addOrReplaceChild("rib_1", CubeListBuilder.create().texOffs(24, 19).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-1.436F, 1.0853F, 20.0F, 0.0F, 0.0F, 2.4944F));
        PartDefinition rib1b = rib1.addOrReplaceChild("rib_1b", CubeListBuilder.create().texOffs(88, 19).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        rib1b.addOrReplaceChild("rib_1c", CubeListBuilder.create().texOffs(94, 27).addBox(0.0F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition rib2 = lance.addOrReplaceChild("rib_2", CubeListBuilder.create().texOffs(24, 19).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-0.2219F, -1.7863F, 20.0F, 0.0F, 0.0F, 4.5888F));
        PartDefinition rib2b = rib2.addOrReplaceChild("rib_2b", CubeListBuilder.create().texOffs(88, 19).addBox(0.0F, -1.0F, 0.0F, 1.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        rib2b.addOrReplaceChild("rib_2c", CubeListBuilder.create().texOffs(94, 27).addBox(0.0F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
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
