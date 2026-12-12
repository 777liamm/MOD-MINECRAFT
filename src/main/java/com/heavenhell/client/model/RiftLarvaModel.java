package com.heavenhell.client.model;

import com.heavenhell.entity.mob.RiftLarvaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Cuerpo segmentado de oruga con mandíbulas. Textura 64x32. */
public class RiftLarvaModel extends EntityModel<RiftLarvaEntity> {

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart seg1;
    private final ModelPart seg2;
    private final ModelPart seg3;
    private final ModelPart jawL;
    private final ModelPart jawR;

    public RiftLarvaModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.seg1 = root.getChild("seg1");
        this.seg2 = root.getChild("seg2");
        this.seg3 = root.getChild("seg3");
        this.jawL = head.getChild("jaw_l");
        this.jawR = head.getChild("jaw_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        PartDefinition head = r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -4.0F, -4.0F, 5.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 24.0F, -3.0F));
        head.addOrReplaceChild("jaw_l", CubeListBuilder.create().texOffs(0, 20)
                .addBox(-0.5F, -1.0F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offset(1.4F, -1.2F, -4.0F));
        head.addOrReplaceChild("jaw_r", CubeListBuilder.create().texOffs(10, 20)
                .addBox(-0.5F, -1.0F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offset(-1.4F, -1.2F, -4.0F));
        r.addOrReplaceChild("seg1", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-3.0F, -5.0F, -3.0F, 6.0F, 5.0F, 6.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        r.addOrReplaceChild("seg2", CubeListBuilder.create().texOffs(24, 8)
                .addBox(-2.5F, -4.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 24.0F, 5.5F));
        r.addOrReplaceChild("seg3", CubeListBuilder.create().texOffs(44, 8)
                .addBox(-2.0F, -3.0F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 24.0F, 10.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(RiftLarvaEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        float wave = Mth.sin(limbSwing * 0.9F) * 0.4F * Math.min(1.0F, limbSwingAmount * 2.0F);
        float idle = Mth.sin(age * 0.12F) * 0.05F;
        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.6F + wave * 0.5F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.5F;
        seg1.yRot = -wave * 0.4F + idle;
        seg2.yRot = wave * 0.8F + idle;
        seg3.yRot = -wave * 1.1F + idle;
        float open = 0.25F + Mth.sin(age * 0.2F) * 0.1F;
        jawL.yRot = -open;
        jawR.yRot = open;
        float swell = e.getFuse() >= 0 ? 1.0F + (1.0F - e.getFuse() / 22.0F) * 0.45F : 1.0F;
        seg1.xScale = seg1.yScale = seg1.zScale = swell;
        seg2.xScale = seg2.yScale = seg2.zScale = swell;
        seg3.xScale = seg3.yScale = seg3.zScale = swell;
        if (e.getFuse() >= 0) {
            float shake = Mth.sin(age * 2.2F) * 0.04F;
            seg1.zRot = shake;
            seg2.zRot = -shake;
            seg3.zRot = shake;
        } else {
            seg1.zRot = seg2.zRot = seg3.zRot = 0.0F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
