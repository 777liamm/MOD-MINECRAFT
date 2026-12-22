package com.heavenhell.client.model;

// GENERADO por tools/wings.py: editar allí.

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Alas, cuernos y aureola de las dos transformaciones. */
public final class WingModels {

    private WingModels() {
    }

    public static LayerDefinition demon() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition b0 = root.addOrReplaceChild("wing", CubeListBuilder.create(), PartPose.offsetAndRotation(1.5000F, 2.0000F, 2.8000F, 0.0000F, -0.3500F, 0.0000F));
        PartDefinition b1 = b0.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(177, 0).addBox(0.0000F, -1.5000F, -1.0000F, 11.0000F, 3.0000F, 2.0000F).texOffs(213, 0).addBox(10.0000F, -4.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F).texOffs(144, 0).addBox(-4.0000F, 0.0000F, 0.3500F, 16.0000F, 9.0000F, 0.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, -0.7000F));
        PartDefinition b2 = b1.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(218, 0).addBox(0.0000F, -1.0000F, -0.5000F, 13.0000F, 2.0000F, 1.0000F).texOffs(213, 0).addBox(12.0000F, -4.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F).texOffs(247, 0).addBox(13.0000F, -5.0000F, -0.5000F, 1.0000F, 1.0000F, 1.0000F).texOffs(74, 0).addBox(-6.0000F, 0.0000F, 0.3000F, 18.0000F, 10.0000F, 0.0000F), PartPose.offsetAndRotation(11.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.2500F));
        PartDefinition b3 = b2.addOrReplaceChild("hand", CubeListBuilder.create(), PartPose.offsetAndRotation(13.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        b3.addOrReplaceChild("f1", CubeListBuilder.create().texOffs(0, 13).addBox(0.0000F, -0.5000F, -0.5000F, 19.0000F, 1.0000F, 1.0000F).texOffs(41, 13).addBox(19.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F).texOffs(0, 0).addBox(0.0000F, 0.0000F, 0.1500F, 19.0000F, 12.0000F, 0.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, -0.1500F));
        b3.addOrReplaceChild("f2", CubeListBuilder.create().texOffs(48, 13).addBox(0.0000F, -0.5000F, -0.5000F, 17.0000F, 1.0000F, 1.0000F).texOffs(41, 13).addBox(17.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F).texOffs(39, 0).addBox(0.0000F, 0.0000F, 0.1900F, 17.0000F, 11.0000F, 0.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.6000F));
        b3.addOrReplaceChild("f3", CubeListBuilder.create().texOffs(85, 13).addBox(0.0000F, -0.5000F, -0.5000F, 16.0000F, 1.0000F, 1.0000F).texOffs(41, 13).addBox(16.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F).texOffs(111, 0).addBox(0.0000F, 0.0000F, 0.2300F, 16.0000F, 10.0000F, 0.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 1.3500F));
        PartDefinition b7 = root.addOrReplaceChild("crown", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition b8 = b7.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(204, 0).addBox(-1.0000F, -3.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(2.8000F, -7.6000F, -1.5000F, 0.1500F, 0.0000F, 0.7000F));
        PartDefinition b9 = b8.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(204, 0).addBox(-1.0000F, -3.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -2.8000F, 0.0000F, -0.4500F, 0.0000F, -0.4500F));
        b9.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(213, 0).addBox(-0.5000F, -3.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -2.8000F, 0.0000F, -0.5500F, 0.0000F, -0.4500F));
        PartDefinition b11 = b7.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(204, 0).addBox(-1.0000F, -3.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(-2.8000F, -7.6000F, -1.5000F, 0.1500F, 0.0000F, -0.7000F));
        PartDefinition b12 = b11.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(204, 0).addBox(-1.0000F, -3.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -2.8000F, 0.0000F, -0.4500F, 0.0000F, 0.4500F));
        b12.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(213, 0).addBox(-0.5000F, -3.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -2.8000F, 0.0000F, -0.5500F, 0.0000F, 0.4500F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition seraph() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition b0 = root.addOrReplaceChild("wing", CubeListBuilder.create(), PartPose.offsetAndRotation(1.5000F, 2.0000F, 2.8000F, 0.0000F, -0.3000F, 0.0000F));
        PartDefinition b1 = b0.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(0, 0).addBox(0.0000F, -1.5000F, -1.0000F, 8.0000F, 3.0000F, 2.0000F).texOffs(21, 0).addBox(0.0000F, -2.0000F, -1.2000F, 3.0000F, 1.0000F, 3.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, -0.7500F));
        b1.addOrReplaceChild("t0", CubeListBuilder.create().texOffs(34, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 8.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(1.5000F, 0.0000F, 0.2000F, 0.0000F, 0.0000F, 2.4700F));
        b1.addOrReplaceChild("t1", CubeListBuilder.create().texOffs(51, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 9.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(3.3000F, 0.0000F, 0.2600F, 0.0000F, 0.0000F, 2.4100F));
        b1.addOrReplaceChild("t2", CubeListBuilder.create().texOffs(70, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 10.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(5.1000F, 0.0000F, 0.3200F, 0.0000F, 0.0000F, 2.3500F));
        b1.addOrReplaceChild("t3", CubeListBuilder.create().texOffs(91, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 11.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(6.9000F, 0.0000F, 0.3800F, 0.0000F, 0.0000F, 2.3100F));
        b1.addOrReplaceChild("tc0", CubeListBuilder.create().texOffs(144, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 5.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(1.0000F, 0.0000F, 0.8000F, 0.0000F, 0.0000F, 2.4000F));
        b1.addOrReplaceChild("tc1", CubeListBuilder.create().texOffs(155, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 6.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(3.0000F, 0.0000F, 0.8600F, 0.0000F, 0.0000F, 2.3500F));
        b1.addOrReplaceChild("tc2", CubeListBuilder.create().texOffs(155, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 6.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(5.0000F, 0.0000F, 0.9200F, 0.0000F, 0.0000F, 2.2700F));
        b1.addOrReplaceChild("tc3", CubeListBuilder.create().texOffs(168, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 7.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(7.0000F, 0.0000F, 0.9800F, 0.0000F, 0.0000F, 2.2000F));
        PartDefinition b10 = b1.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(183, 6).addBox(0.0000F, -1.0000F, -0.7500F, 10.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(8.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.3500F));
        b10.addOrReplaceChild("s0", CubeListBuilder.create().texOffs(114, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 12.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(1.0000F, 0.0000F, 0.1000F, 0.0000F, 0.0000F, 1.9200F));
        b10.addOrReplaceChild("s1", CubeListBuilder.create().texOffs(114, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 12.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(2.6000F, 0.0000F, 0.1600F, 0.0000F, 0.0000F, 1.8600F));
        b10.addOrReplaceChild("s2", CubeListBuilder.create().texOffs(139, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 13.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(4.2000F, 0.0000F, 0.2200F, 0.0000F, 0.0000F, 1.7900F));
        b10.addOrReplaceChild("s3", CubeListBuilder.create().texOffs(139, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 13.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(5.8000F, 0.0000F, 0.2800F, 0.0000F, 0.0000F, 1.7100F));
        b10.addOrReplaceChild("s4", CubeListBuilder.create().texOffs(166, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 14.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(7.4000F, 0.0000F, 0.3400F, 0.0000F, 0.0000F, 1.6200F));
        b10.addOrReplaceChild("s5", CubeListBuilder.create().texOffs(166, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 14.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(9.0000F, 0.0000F, 0.4000F, 0.0000F, 0.0000F, 1.5400F));
        b10.addOrReplaceChild("sc0", CubeListBuilder.create().texOffs(168, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 7.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(1.0000F, 0.0000F, 0.7000F, 0.0000F, 0.0000F, 1.8500F));
        b10.addOrReplaceChild("sc1", CubeListBuilder.create().texOffs(168, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 7.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(3.0000F, 0.0000F, 0.7600F, 0.0000F, 0.0000F, 1.7800F));
        b10.addOrReplaceChild("sc2", CubeListBuilder.create().texOffs(168, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 7.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(5.0000F, 0.0000F, 0.8200F, 0.0000F, 0.0000F, 1.7000F));
        b10.addOrReplaceChild("sc3", CubeListBuilder.create().texOffs(206, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 8.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(7.0000F, 0.0000F, 0.8800F, 0.0000F, 0.0000F, 1.6200F));
        b10.addOrReplaceChild("sc4", CubeListBuilder.create().texOffs(206, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 8.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(9.0000F, 0.0000F, 0.9400F, 0.0000F, 0.0000F, 1.5200F));
        PartDefinition b22 = b10.addOrReplaceChild("hand", CubeListBuilder.create().texOffs(223, 6).addBox(0.0000F, -1.0000F, -0.5000F, 6.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(10.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.2500F));
        b22.addOrReplaceChild("p0", CubeListBuilder.create().texOffs(195, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 15.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 1.2000F));
        b22.addOrReplaceChild("p1", CubeListBuilder.create().texOffs(0, 6).addBox(-0.5000F, -2.0000F, 0.0000F, 17.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(1.0000F, 0.0000F, 0.0600F, 0.0000F, 0.0000F, 1.0300F));
        b22.addOrReplaceChild("p2", CubeListBuilder.create().texOffs(35, 6).addBox(-0.5000F, -2.0000F, 0.0000F, 18.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(2.0000F, 0.0000F, 0.1200F, 0.0000F, 0.0000F, 0.8500F));
        b22.addOrReplaceChild("p3", CubeListBuilder.create().texOffs(72, 6).addBox(-0.5000F, -2.0000F, 0.0000F, 19.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(3.0000F, 0.0000F, 0.1800F, 0.0000F, 0.0000F, 0.6700F));
        b22.addOrReplaceChild("p4", CubeListBuilder.create().texOffs(35, 6).addBox(-0.5000F, -2.0000F, 0.0000F, 18.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(4.0000F, 0.0000F, 0.2400F, 0.0000F, 0.0000F, 0.4800F));
        b22.addOrReplaceChild("p5", CubeListBuilder.create().texOffs(111, 6).addBox(-0.5000F, -2.0000F, 0.0000F, 16.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(5.0000F, 0.0000F, 0.3000F, 0.0000F, 0.0000F, 0.2900F));
        b22.addOrReplaceChild("p6", CubeListBuilder.create().texOffs(139, 0).addBox(-0.5000F, -2.0000F, 0.0000F, 13.0000F, 4.0000F, 0.0000F), PartPose.offsetAndRotation(6.0000F, 0.0000F, 0.3600F, 0.0000F, 0.0000F, 0.1000F));
        b22.addOrReplaceChild("pc0", CubeListBuilder.create().texOffs(238, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 8.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(1.0000F, 0.0000F, 0.6000F, 0.0000F, 0.0000F, 0.9500F));
        b22.addOrReplaceChild("pc1", CubeListBuilder.create().texOffs(0, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 9.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(3.0000F, 0.0000F, 0.6600F, 0.0000F, 0.0000F, 0.6500F));
        b22.addOrReplaceChild("pc2", CubeListBuilder.create().texOffs(238, 6).addBox(-0.5000F, -1.5000F, 0.0000F, 8.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(5.0000F, 0.0000F, 0.7200F, 0.0000F, 0.0000F, 0.3500F));
        PartDefinition b33 = root.addOrReplaceChild("wing_low", CubeListBuilder.create(), PartPose.offsetAndRotation(1.5000F, 6.5000F, 2.6000F, 0.0000F, -0.4500F, 0.0000F));
        PartDefinition b34 = b33.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(19, 11).addBox(0.0000F, -1.0000F, -0.5000F, 5.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.4500F));
        b34.addOrReplaceChild("s0", CubeListBuilder.create().texOffs(32, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 7.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(1.0000F, 0.0000F, 0.1000F, 0.0000F, 0.0000F, 1.3500F));
        b34.addOrReplaceChild("s1", CubeListBuilder.create().texOffs(47, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 8.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(2.6000F, 0.0000F, 0.1600F, 0.0000F, 0.0000F, 1.2100F));
        b34.addOrReplaceChild("s2", CubeListBuilder.create().texOffs(64, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 9.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(4.2000F, 0.0000F, 0.2200F, 0.0000F, 0.0000F, 1.0500F));
        PartDefinition b38 = b34.addOrReplaceChild("fore", CubeListBuilder.create().texOffs(159, 11).addBox(0.0000F, -0.5000F, -0.5000F, 6.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(5.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, -0.2500F));
        b38.addOrReplaceChild("p0", CubeListBuilder.create().texOffs(83, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 10.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(0.5000F, 0.0000F, 0.1000F, 0.0000F, 0.0000F, 1.1000F));
        b38.addOrReplaceChild("p1", CubeListBuilder.create().texOffs(104, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 11.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(1.8000F, 0.0000F, 0.1600F, 0.0000F, 0.0000F, 0.8800F));
        b38.addOrReplaceChild("p2", CubeListBuilder.create().texOffs(127, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 12.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(3.1000F, 0.0000F, 0.2200F, 0.0000F, 0.0000F, 0.6600F));
        b38.addOrReplaceChild("p3", CubeListBuilder.create().texOffs(127, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 12.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(4.4000F, 0.0000F, 0.2800F, 0.0000F, 0.0000F, 0.4400F));
        b38.addOrReplaceChild("p4", CubeListBuilder.create().texOffs(83, 11).addBox(-0.5000F, -1.5000F, 0.0000F, 10.0000F, 3.0000F, 0.0000F), PartPose.offsetAndRotation(5.7000F, 0.0000F, 0.3400F, 0.0000F, 0.0000F, 0.2200F));
        PartDefinition b44 = root.addOrReplaceChild("crown", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition b45 = b44.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0000F, -11.5000F, 0.5000F, 0.1800F, 0.0000F, 0.0000F));
        b45.addOrReplaceChild("h0", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, -5.0000F, 0.0000F, 0.0000F, 0.0000F));
        b45.addOrReplaceChild("h1", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(1.9130F, 0.0000F, -4.6190F, 0.0000F, -0.3927F, 0.0000F));
        b45.addOrReplaceChild("h2", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(3.5360F, 0.0000F, -3.5360F, 0.0000F, -0.7854F, 0.0000F));
        b45.addOrReplaceChild("h3", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(4.6190F, 0.0000F, -1.9130F, 0.0000F, -1.1781F, 0.0000F));
        b45.addOrReplaceChild("h4", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(5.0000F, 0.0000F, -0.0000F, 0.0000F, -1.5708F, 0.0000F));
        b45.addOrReplaceChild("h5", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(4.6190F, 0.0000F, 1.9130F, 0.0000F, -1.9635F, 0.0000F));
        b45.addOrReplaceChild("h6", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(3.5360F, 0.0000F, 3.5360F, 0.0000F, -2.3562F, 0.0000F));
        b45.addOrReplaceChild("h7", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(1.9130F, 0.0000F, 4.6190F, 0.0000F, -2.7489F, 0.0000F));
        b45.addOrReplaceChild("h8", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 5.0000F, 0.0000F, -3.1416F, 0.0000F));
        b45.addOrReplaceChild("h9", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-1.9130F, 0.0000F, 4.6190F, 0.0000F, -3.5343F, 0.0000F));
        b45.addOrReplaceChild("h10", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-3.5360F, 0.0000F, 3.5360F, 0.0000F, -3.9270F, 0.0000F));
        b45.addOrReplaceChild("h11", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-4.6190F, 0.0000F, 1.9130F, 0.0000F, -4.3197F, 0.0000F));
        b45.addOrReplaceChild("h12", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-5.0000F, 0.0000F, 0.0000F, 0.0000F, -4.7124F, 0.0000F));
        b45.addOrReplaceChild("h13", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-4.6190F, 0.0000F, -1.9130F, 0.0000F, -5.1051F, 0.0000F));
        b45.addOrReplaceChild("h14", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-3.5360F, 0.0000F, -3.5360F, 0.0000F, -5.4978F, 0.0000F));
        b45.addOrReplaceChild("h15", CubeListBuilder.create().texOffs(174, 11).addBox(-1.0000F, -0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-1.9130F, 0.0000F, -4.6190F, 0.0000F, -5.8905F, 0.0000F));
        b45.addOrReplaceChild("r0", CubeListBuilder.create().texOffs(152, 11).addBox(-0.5000F, -0.5000F, -1.0000F, 1.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, -6.4000F, 0.0000F, 0.0000F, 0.0000F));
        b45.addOrReplaceChild("r1", CubeListBuilder.create().texOffs(152, 11).addBox(-0.5000F, -0.5000F, -1.0000F, 1.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(6.4000F, 0.0000F, -0.0000F, 0.0000F, -1.5708F, 0.0000F));
        b45.addOrReplaceChild("r2", CubeListBuilder.create().texOffs(152, 11).addBox(-0.5000F, -0.5000F, -1.0000F, 1.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 6.4000F, 0.0000F, -3.1416F, 0.0000F));
        b45.addOrReplaceChild("r3", CubeListBuilder.create().texOffs(152, 11).addBox(-0.5000F, -0.5000F, -1.0000F, 1.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(-6.4000F, 0.0000F, 0.0000F, 0.0000F, -4.7124F, 0.0000F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
