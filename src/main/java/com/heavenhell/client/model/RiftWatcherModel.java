package com.heavenhell.client.model;

import com.heavenhell.entity.mob.RiftWatcherEntity;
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

/** Ojo flotante con aletas y tentáculos colgando. Textura 64x32. */
public class RiftWatcherModel extends EntityModel<RiftWatcherEntity> {

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart finL;
    private final ModelPart finR;
    private final ModelPart[] tentacles = new ModelPart[4];

    public RiftWatcherModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.finL = body.getChild("fin_l");
        this.finR = body.getChild("fin_r");
        for (int i = 0; i < 4; i++) {
            tentacles[i] = body.getChild("tentacle_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        PartDefinition body = r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 15.0F, 0.0F));
        body.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(20, 17)
                .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, -4.0F, 0.0F));
        body.addOrReplaceChild("fin_l", CubeListBuilder.create().texOffs(32, 0)
                .addBox(0.0F, -0.5F, -2.0F, 6.0F, 1.0F, 4.0F), PartPose.offset(4.0F, -1.0F, 0.0F));
        body.addOrReplaceChild("fin_r", CubeListBuilder.create().texOffs(32, 6)
                .addBox(-6.0F, -0.5F, -2.0F, 6.0F, 1.0F, 4.0F), PartPose.offset(-4.0F, -1.0F, 0.0F));
        float[][] pos = {{-2.5F, -2.5F}, {2.5F, -2.5F}, {-2.5F, 2.5F}, {2.5F, 2.5F}};
        for (int i = 0; i < 4; i++) {
            body.addOrReplaceChild("tentacle_" + i, CubeListBuilder.create().texOffs(i * 5, 17)
                    .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offset(pos[i][0], 4.0F, pos[i][1]));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(RiftWatcherEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        body.yRot = netHeadYaw * ((float) Math.PI / 180F);
        body.xRot = headPitch * ((float) Math.PI / 180F);
        body.y = 15.0F + Mth.sin(age * 0.1F) * 1.2F;
        float flap = Mth.sin(age * 0.55F) * 0.5F;
        finL.zRot = flap;
        finR.zRot = -flap;
        for (int i = 0; i < 4; i++) {
            tentacles[i].xRot = Mth.sin(age * 0.15F + i * 1.3F) * 0.25F;
            tentacles[i].zRot = Mth.cos(age * 0.13F + i * 0.9F) * 0.25F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
