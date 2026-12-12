package com.heavenhell.client.model;

import com.heavenhell.entity.mob.StoneCreeperEntity;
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

/** Cangrejo de roca: cuerpo plano con púas. Dormido se ve como una piedra plana. Textura 64x32. */
public class StoneCreeperModel extends EntityModel<StoneCreeperEntity> {

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] legs = new ModelPart[4];

    public StoneCreeperModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        for (int i = 0; i < 4; i++) {
            legs[i] = root.getChild("leg_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        PartDefinition body = r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5.0F, -5.0F, -6.0F, 10.0F, 5.0F, 12.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
        for (int i = 0; i < 3; i++) {
            body.addOrReplaceChild("spike_" + i, CubeListBuilder.create().texOffs(20, 17)
                    .addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -5.0F, -3.5F + i * 3.5F));
        }
        body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 17)
                .addBox(-3.0F, -3.0F, -4.0F, 6.0F, 4.0F, 4.0F), PartPose.offset(0.0F, -1.5F, -6.0F));
        float[][] p = {{-5.0F, -3.5F}, {5.0F, -3.5F}, {-5.0F, 3.5F}, {5.0F, 3.5F}};
        for (int i = 0; i < 4; i++) {
            r.addOrReplaceChild("leg_" + i, CubeListBuilder.create().texOffs(30, 17)
                    .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(p[i][0], 20.0F, p[i][1]));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(StoneCreeperEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        boolean dormant = e.isDormant();
        body.y = dormant ? 24.0F : 20.0F;
        head.visible = !dormant;
        for (ModelPart leg : legs) {
            leg.visible = !dormant;
        }
        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.5F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.5F;
        for (int i = 0; i < 4; i++) {
            float phase = (i == 0 || i == 3) ? 0.0F : (float) Math.PI;
            legs[i].xRot = Mth.cos(limbSwing * 0.7F + phase) * 1.2F * limbSwingAmount;
        }
        body.xRot = e.isExposed() ? -0.12F : 0.0F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
