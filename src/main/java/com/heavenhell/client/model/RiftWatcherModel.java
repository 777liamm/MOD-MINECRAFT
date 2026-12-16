package com.heavenhell.client.model;

import com.heavenhell.entity.mob.RiftWatcherEntity;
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

/** Ojo flotante con párpados, espinas y aletas; seis tentáculos de tres tramos. Textura 64x96 (tools/mobs/rift_small.py). */
public class RiftWatcherModel extends EntityModel<RiftWatcherEntity> {

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart finL;
    private final ModelPart finR;
    private final ModelPart[] tentacles = new ModelPart[6];
    private final ModelPart[] tentacles2 = new ModelPart[6];
    private final ModelPart[] tentacles3 = new ModelPart[6];

    public RiftWatcherModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.finL = body.getChild("fin_l");
        this.finR = body.getChild("fin_r");
        for (int i = 0; i < 6; i++) {
            tentacles[i] = body.getChild("tentacle_" + i);
            tentacles2[i] = tentacles[i].getChild("tentacle_" + i + "b");
            tentacles3[i] = tentacles2[i].getChild("tentacle_" + i + "c");
        }
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 40).addBox(-6.0F, -4.0F, -4.0F, 12.0F, 8.0F, 8.0F).texOffs(0, 20).addBox(-4.0F, -6.0F, -4.0F, 8.0F, 12.0F, 8.0F).texOffs(0, 0).addBox(-4.0F, -4.0F, -6.0F, 8.0F, 8.0F, 12.0F), PartPose.offset(0.0F, 15.0F, 0.0F));
        body.addOrReplaceChild("lids", CubeListBuilder.create().texOffs(36, 64).addBox(-5.0F, -5.0F, -6.6F, 10.0F, 2.0F, 1.0F).texOffs(0, 70).addBox(-5.0F, 3.0F, -6.6F, 10.0F, 2.0F, 1.0F).texOffs(52, 56).addBox(-5.6F, -3.0F, -6.6F, 1.0F, 6.0F, 1.0F).texOffs(52, 56).addBox(4.6F, -3.0F, -6.6F, 1.0F, 6.0F, 1.0F), PartPose.ZERO);
        PartDefinition crest = body.addOrReplaceChild("crest", CubeListBuilder.create(), PartPose.offset(0.0F, -6.0F, 1.0F));
        crest.addOrReplaceChild("spine_0", CubeListBuilder.create().texOffs(32, 64).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 0.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        crest.addOrReplaceChild("spine_1", CubeListBuilder.create().texOffs(24, 64).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.4F, -0.35F, 0.0F, 0.0F));
        crest.addOrReplaceChild("spine_2", CubeListBuilder.create().texOffs(32, 64).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(2.5F, 0.0F, 0.8F, -0.2F, 0.0F, 0.0F));
        crest.addOrReplaceChild("spine_3", CubeListBuilder.create().texOffs(32, 64).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.2F, 0.0F, 1.2F, -0.5F, 0.0F, 0.0F));
        crest.addOrReplaceChild("spine_4", CubeListBuilder.create().texOffs(32, 64).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.2F, 0.0F, 1.6F, -0.5F, 0.0F, 0.0F));
        PartDefinition finL = body.addOrReplaceChild("fin_l", CubeListBuilder.create().texOffs(38, 70).addBox(0.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F).texOffs(0, 56).addBox(1.0F, -0.5F, -3.0F, 9.0F, 1.0F, 7.0F), PartPose.offset(6.0F, -1.0F, 0.0F));
        finL.addOrReplaceChild("fin2_l", CubeListBuilder.create().texOffs(0, 64).addBox(0.0F, -0.5F, -2.5F, 7.0F, 1.0F, 5.0F).texOffs(22, 70).addBox(0.0F, -0.5F, -3.0F, 7.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(9.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F));
        PartDefinition finR = body.addOrReplaceChild("fin_r", CubeListBuilder.create().texOffs(38, 70).mirror().addBox(-2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F).mirror(false).texOffs(0, 56).mirror().addBox(-10.0F, -0.5F, -3.0F, 9.0F, 1.0F, 7.0F).mirror(false), PartPose.offset(-6.0F, -1.0F, 0.0F));
        finR.addOrReplaceChild("fin2_r", CubeListBuilder.create().texOffs(0, 64).mirror().addBox(-7.0F, -0.5F, -2.5F, 7.0F, 1.0F, 5.0F).mirror(false).texOffs(22, 70).mirror().addBox(-7.0F, -0.5F, -3.0F, 7.0F, 1.0F, 1.0F).mirror(false), PartPose.offsetAndRotation(-9.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.35F));
        PartDefinition tentacle0 = body.addOrReplaceChild("tentacle_0", CubeListBuilder.create().texOffs(32, 56).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(-3.0F, 5.0F, -3.0F));
        PartDefinition tentacle0b = tentacle0.addOrReplaceChild("tentacle_0b", CubeListBuilder.create().texOffs(44, 56).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.25F, 0.0F, 0.0F));
        tentacle0b.addOrReplaceChild("tentacle_0c", CubeListBuilder.create().texOffs(28, 64).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition tentacle1 = body.addOrReplaceChild("tentacle_1", CubeListBuilder.create().texOffs(32, 56).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(3.0F, 5.0F, -3.0F));
        PartDefinition tentacle1b = tentacle1.addOrReplaceChild("tentacle_1b", CubeListBuilder.create().texOffs(44, 56).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.25F, 0.0F, 0.0F));
        tentacle1b.addOrReplaceChild("tentacle_1c", CubeListBuilder.create().texOffs(28, 64).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition tentacle2 = body.addOrReplaceChild("tentacle_2", CubeListBuilder.create().texOffs(32, 56).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(-3.0F, 5.0F, 3.0F));
        PartDefinition tentacle2b = tentacle2.addOrReplaceChild("tentacle_2b", CubeListBuilder.create().texOffs(44, 56).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.25F, 0.0F, 0.0F));
        tentacle2b.addOrReplaceChild("tentacle_2c", CubeListBuilder.create().texOffs(28, 64).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition tentacle3 = body.addOrReplaceChild("tentacle_3", CubeListBuilder.create().texOffs(32, 56).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(3.0F, 5.0F, 3.0F));
        PartDefinition tentacle3b = tentacle3.addOrReplaceChild("tentacle_3b", CubeListBuilder.create().texOffs(44, 56).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.25F, 0.0F, 0.0F));
        tentacle3b.addOrReplaceChild("tentacle_3c", CubeListBuilder.create().texOffs(28, 64).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition tentacle4 = body.addOrReplaceChild("tentacle_4", CubeListBuilder.create().texOffs(32, 56).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(0.0F, 5.0F, -3.5F));
        PartDefinition tentacle4b = tentacle4.addOrReplaceChild("tentacle_4b", CubeListBuilder.create().texOffs(44, 56).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.25F, 0.0F, 0.0F));
        tentacle4b.addOrReplaceChild("tentacle_4c", CubeListBuilder.create().texOffs(28, 64).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        PartDefinition tentacle5 = body.addOrReplaceChild("tentacle_5", CubeListBuilder.create().texOffs(32, 56).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(0.0F, 5.0F, 3.5F));
        PartDefinition tentacle5b = tentacle5.addOrReplaceChild("tentacle_5b", CubeListBuilder.create().texOffs(44, 56).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.25F, 0.0F, 0.0F));
        tentacle5b.addOrReplaceChild("tentacle_5c", CubeListBuilder.create().texOffs(28, 64).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 96);
    }
    // </mobkit:layer>

    @Override
    public void setupAnim(RiftWatcherEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        body.yRot = netHeadYaw * ((float) Math.PI / 180F);
        body.xRot = headPitch * ((float) Math.PI / 180F);
        body.y = 15.0F + Mth.sin(age * 0.1F) * 1.2F;
        float flap = Mth.sin(age * 0.55F) * 0.5F;
        finL.zRot = flap;
        finR.zRot = -flap;
        for (int i = 0; i < 6; i++) {
            float ph = age * 0.15F + i * 1.3F;
            tentacles[i].xRot = Mth.sin(ph) * 0.2F;
            tentacles[i].zRot = Mth.cos(age * 0.13F + i * 0.9F) * 0.2F;
            tentacles2[i].xRot = 0.25F + Mth.sin(ph - 0.8F) * 0.3F;
            tentacles3[i].xRot = 0.3F + Mth.sin(ph - 1.6F) * 0.4F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
