package com.heavenhell.client.model;

import com.heavenhell.entity.mob.AbyssLocustEntity;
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

/** Langosta: cuerpo alargado, cabeza con ojos, alas que zumban y patas traseras largas. Textura 32x16. */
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

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 7.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 10)
                .addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 20.0F, -3.0F));
        r.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(14, 10)
                .addBox(0.0F, -0.5F, -1.0F, 6.0F, 1.0F, 3.0F), PartPose.offset(1.0F, 18.5F, 0.0F));
        r.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(14, 10)
                .addBox(-6.0F, -0.5F, -1.0F, 6.0F, 1.0F, 3.0F), PartPose.offset(-1.0F, 18.5F, 0.0F));
        r.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(21, 0)
                .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offset(1.2F, 21.0F, 3.0F));
        r.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(21, 0)
                .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offset(-1.2F, 21.0F, 3.0F));
        return LayerDefinition.create(mesh, 32, 16);
    }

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
