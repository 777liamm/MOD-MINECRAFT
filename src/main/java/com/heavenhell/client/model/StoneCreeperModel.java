package com.heavenhell.client.model;

import com.heavenhell.entity.mob.StoneCreeperEntity;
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

/** Cangrejo de roca con placas, pinzas y seis patas. Dormido se ve como una pila de piedra. Textura 64x64 (tools/mobs/creeper.py). */
public class StoneCreeperModel extends EntityModel<StoneCreeperEntity> {

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] legs = new ModelPart[6];
    private final ModelPart clawL;
    private final ModelPart clawR;

    public StoneCreeperModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.clawL = body.getChild("claw_l");
        this.clawR = body.getChild("claw_r");
        for (int i = 0; i < 6; i++) {
            legs[i] = root.getChild("leg_" + i);
        }
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -5.0F, -6.0F, 10.0F, 5.0F, 12.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
        body.addOrReplaceChild("plate_a", CubeListBuilder.create().texOffs(0, 17).addBox(-4.0F, -2.0F, -3.0F, 8.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -5.0F, -2.5F, 0.04F, 0.0F, 0.05F));
        body.addOrReplaceChild("plate_b", CubeListBuilder.create().texOffs(28, 17).addBox(-3.5F, -2.5F, -3.0F, 7.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -5.0F, 3.0F, -0.05F, 0.1F, -0.06F));
        body.addOrReplaceChild("slab_l", CubeListBuilder.create().texOffs(44, 0).addBox(-0.5F, -2.0F, -4.0F, 1.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(5.3F, -2.5F, 0.0F, 0.0F, 0.0F, 0.12F));
        body.addOrReplaceChild("slab_r", CubeListBuilder.create().texOffs(44, 0).addBox(-0.5F, -2.0F, -4.0F, 1.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(-5.3F, -2.5F, 0.0F, 0.0F, 0.0F, -0.12F));
        body.addOrReplaceChild("seam", CubeListBuilder.create().texOffs(38, 33).addBox(-3.0F, 0.0F, -3.8F, 6.0F, 1.0F, 1.0F), PartPose.offset(0.0F, -4.6F, 0.0F));
        PartDefinition spike0 = body.addOrReplaceChild("spike_0", CubeListBuilder.create().texOffs(44, 25).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -7.0F, -3.5F, 0.0F, 0.0F, -0.18F));
        spike0.addOrReplaceChild("spike_0b", CubeListBuilder.create().texOffs(14, 33).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, -0.25F));
        PartDefinition spike1 = body.addOrReplaceChild("spike_1", CubeListBuilder.create().texOffs(44, 25).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(0.0F, -7.0F, 0.0F));
        spike1.addOrReplaceChild("spike_1b", CubeListBuilder.create().texOffs(14, 33).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(0.0F, -4.0F, 0.0F));
        PartDefinition spike2 = body.addOrReplaceChild("spike_2", CubeListBuilder.create().texOffs(44, 25).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -7.0F, 3.5F, 0.0F, 0.0F, 0.18F));
        spike2.addOrReplaceChild("spike_2b", CubeListBuilder.create().texOffs(14, 33).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.25F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 25).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 4.0F, 4.0F).texOffs(18, 33).addBox(-4.0F, -4.0F, -4.6F, 8.0F, 1.0F, 2.0F), PartPose.offset(0.0F, -1.5F, -6.0F));
        head.addOrReplaceChild("mand_l", CubeListBuilder.create().texOffs(8, 33).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(1.3F, 0.5F, -4.0F, 0.0F, -0.3F, 0.0F));
        head.addOrReplaceChild("mand_r", CubeListBuilder.create().texOffs(8, 33).addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-1.3F, 0.5F, -4.0F, 0.0F, 0.3F, 0.0F));
        PartDefinition clawL = body.addOrReplaceChild("claw_l", CubeListBuilder.create().texOffs(20, 25).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(5.0F, -2.0F, -5.0F, 0.0F, -0.5F, 0.0F));
        PartDefinition claw2L = clawL.addOrReplaceChild("claw2_l", CubeListBuilder.create().texOffs(32, 25).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.6F, 0.0F));
        claw2L.addOrReplaceChild("claw_up_l", CubeListBuilder.create().texOffs(0, 33).addBox(-0.5F, -1.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.0F, -0.25F, 0.0F));
        claw2L.addOrReplaceChild("claw_lo_l", CubeListBuilder.create().texOffs(0, 33).addBox(-0.5F, 0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.0F, 0.35F, 0.0F));
        PartDefinition clawR = body.addOrReplaceChild("claw_r", CubeListBuilder.create().texOffs(20, 25).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(-5.0F, -2.0F, -5.0F, 0.0F, 0.5F, 0.0F));
        PartDefinition claw2R = clawR.addOrReplaceChild("claw2_r", CubeListBuilder.create().texOffs(32, 25).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, -0.6F, 0.0F));
        claw2R.addOrReplaceChild("claw_up_r", CubeListBuilder.create().texOffs(0, 33).addBox(-0.5F, -1.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.0F, 0.25F, 0.0F));
        claw2R.addOrReplaceChild("claw_lo_r", CubeListBuilder.create().texOffs(0, 33).addBox(-0.5F, 0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.0F, -0.35F, 0.0F));
        PartDefinition leg0 = root.addOrReplaceChild("leg_0", CubeListBuilder.create().texOffs(52, 25).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, 20.0F, -3.5F, 0.0F, 0.0F, -0.45F));
        leg0.addOrReplaceChild("shin_0", CubeListBuilder.create().texOffs(60, 25).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.9F));
        PartDefinition leg1 = root.addOrReplaceChild("leg_1", CubeListBuilder.create().texOffs(52, 25).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(5.0F, 20.0F, -3.5F, 0.0F, 0.0F, 0.45F));
        leg1.addOrReplaceChild("shin_1", CubeListBuilder.create().texOffs(60, 25).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, -0.9F));
        PartDefinition leg2 = root.addOrReplaceChild("leg_2", CubeListBuilder.create().texOffs(52, 25).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, 20.0F, 0.0F, 0.0F, 0.0F, -0.45F));
        leg2.addOrReplaceChild("shin_2", CubeListBuilder.create().texOffs(60, 25).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.9F));
        PartDefinition leg3 = root.addOrReplaceChild("leg_3", CubeListBuilder.create().texOffs(52, 25).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(5.0F, 20.0F, 0.0F, 0.0F, 0.0F, 0.45F));
        leg3.addOrReplaceChild("shin_3", CubeListBuilder.create().texOffs(60, 25).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, -0.9F));
        PartDefinition leg4 = root.addOrReplaceChild("leg_4", CubeListBuilder.create().texOffs(52, 25).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, 20.0F, 3.5F, 0.0F, 0.0F, -0.45F));
        leg4.addOrReplaceChild("shin_4", CubeListBuilder.create().texOffs(60, 25).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.9F));
        PartDefinition leg5 = root.addOrReplaceChild("leg_5", CubeListBuilder.create().texOffs(52, 25).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(5.0F, 20.0F, 3.5F, 0.0F, 0.0F, 0.45F));
        leg5.addOrReplaceChild("shin_5", CubeListBuilder.create().texOffs(60, 25).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, -0.9F));
        return LayerDefinition.create(mesh, 64, 64);
    }
    // </mobkit:layer>

    @Override
    public void setupAnim(StoneCreeperEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        boolean dormant = e.isDormant();
        body.y = dormant ? 24.0F : 20.0F;
        head.visible = !dormant;
        clawL.visible = !dormant;
        clawR.visible = !dormant;
        for (ModelPart leg : legs) {
            leg.visible = !dormant;
        }
        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.5F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.5F;
        // marcha en trípode: las patas 0, 3 y 4 contra 1, 2 y 5
        for (int i = 0; i < 6; i++) {
            float phase = (i == 0 || i == 3 || i == 4) ? 0.0F : (float) Math.PI;
            legs[i].xRot = Mth.cos(limbSwing * 0.7F + phase) * 0.9F * limbSwingAmount;
        }
        float snap = Mth.sin(age * 0.12F) * 0.08F;
        clawL.yRot = 0.5F * -1.0F + snap;
        clawR.yRot = 0.5F + snap;
        body.xRot = e.isExposed() ? -0.12F : 0.0F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
