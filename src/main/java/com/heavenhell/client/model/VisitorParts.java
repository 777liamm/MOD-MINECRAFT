package com.heavenhell.client.model;

// GENERADO por tools/visitor_models.py: editar allí.

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Modelo de jugador más las piezas 3D de cada Visitante. */
public final class VisitorParts {

    private VisitorParts() {
    }

    public static LayerDefinition vespera() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition p0 = head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(104, 17).addBox(0.0000F, -1.0000F, -0.5000F, 3.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(3.8000F, -3.2000F, -0.6000F, 0.0000F, -0.4500F, -0.3500F));
        p0.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(84, 21).addBox(3.0000F, -1.6000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p2 = head.addOrReplaceChild("lock_l", CubeListBuilder.create().texOffs(114, 0).addBox(0.0000F, 0.0000F, 0.0000F, 1.0000F, 6.0000F, 2.0000F), PartPose.offsetAndRotation(3.9000F, -7.6000F, -4.4000F, 0.0000F, 0.0000F, -0.0800F));
        p2.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(122, 17).addBox(0.0000F, 0.0000F, 0.0000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.4000F, 5.6000F, 0.0000F, 0.0000F, 0.0000F, -0.4500F));
        head.addOrReplaceChild("flick_l", CubeListBuilder.create().texOffs(64, 17).addBox(-1.0000F, 0.0000F, -0.5000F, 2.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(3.6000F, -3.4000F, 4.0000F, 0.6000F, 0.0000F, -0.6000F));
        PartDefinition p5 = head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(104, 17).addBox(-3.0000F, -1.0000F, -0.5000F, 3.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(-3.8000F, -3.2000F, -0.6000F, 0.0000F, 0.4500F, 0.3500F));
        p5.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(84, 21).addBox(-5.0000F, -1.6000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p7 = head.addOrReplaceChild("lock_r", CubeListBuilder.create().texOffs(114, 0).addBox(-1.0000F, 0.0000F, 0.0000F, 1.0000F, 6.0000F, 2.0000F), PartPose.offsetAndRotation(-3.9000F, -7.6000F, -4.4000F, 0.0000F, 0.0000F, 0.0800F));
        p7.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(122, 17).addBox(-1.0000F, 0.0000F, 0.0000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(-0.4000F, 5.6000F, 0.0000F, 0.0000F, 0.0000F, 0.4500F));
        head.addOrReplaceChild("flick_r", CubeListBuilder.create().texOffs(64, 17).addBox(-1.0000F, 0.0000F, -0.5000F, 2.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(-3.6000F, -3.4000F, 4.0000F, 0.6000F, 0.0000F, 0.6000F));
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(84, 0).addBox(-4.0000F, -1.0000F, -3.5000F, 8.0000F, 1.0000F, 7.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("bang_big", CubeListBuilder.create().texOffs(82, 17).addBox(0.0000F, 0.0000F, 0.0000F, 5.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(-4.4000F, -9.0000F, -4.8000F, 0.0000F, 0.0000F, 0.1000F));
        head.addOrReplaceChild("bang_small", CubeListBuilder.create().texOffs(94, 17).addBox(-4.0000F, 0.0000F, 0.0000F, 4.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(4.4000F, -8.8000F, -4.7000F, 0.0000F, 0.0000F, -0.1600F));
        head.addOrReplaceChild("bang_tip", CubeListBuilder.create().texOffs(70, 17).addBox(-0.5000F, 0.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(1.4000F, -7.6000F, -4.4000F, 0.0000F, 0.0000F, -0.3500F));
        head.addOrReplaceChild("nape", CubeListBuilder.create().texOffs(64, 10).addBox(-4.5000F, 0.0000F, 0.0000F, 9.0000F, 6.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -8.2000F, 4.0000F, 0.1000F, 0.0000F, 0.0000F));
        PartDefinition p15 = body.addOrReplaceChild("braid", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0000F, 0.5000F, 2.6000F, 0.1000F, 0.0000F, 0.0000F));
        p15.addOrReplaceChild("a", CubeListBuilder.create().texOffs(92, 10).addBox(-1.5000F, 0.0000F, 0.0000F, 3.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p15.addOrReplaceChild("b", CubeListBuilder.create().texOffs(102, 10).addBox(-1.0000F, 3.0000F, 0.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.6000F, 0.0000F));
        p15.addOrReplaceChild("c", CubeListBuilder.create().texOffs(92, 10).addBox(-1.5000F, 6.0000F, 0.0000F, 3.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p15.addOrReplaceChild("d", CubeListBuilder.create().texOffs(102, 10).addBox(-1.0000F, 9.0000F, 0.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, -0.6000F, 0.0000F));
        p15.addOrReplaceChild("tie", CubeListBuilder.create().texOffs(112, 17).addBox(-1.5000F, 12.0000F, -0.2000F, 3.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p15.addOrReplaceChild("tuft", CubeListBuilder.create().texOffs(64, 17).addBox(-1.0000F, 13.0000F, 0.0000F, 2.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("collar_back", CubeListBuilder.create().texOffs(110, 10).addBox(-4.0000F, -3.0000F, 0.0000F, 8.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.6000F, 2.0000F, -0.2200F, 0.0000F, 0.0000F));
        PartDefinition p23 = body.addOrReplaceChild("collar_l", CubeListBuilder.create().texOffs(84, 10).addBox(0.0000F, -4.0000F, 0.0000F, 1.0000F, 4.0000F, 3.0000F), PartPose.offsetAndRotation(3.6000F, 0.8000F, -0.6000F, 0.0000F, 0.0000F, 0.3500F));
        p23.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(74, 17).addBox(0.0000F, -5.0000F, 0.0000F, 1.0000F, 1.0000F, 3.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p25 = body.addOrReplaceChild("collar_r", CubeListBuilder.create().texOffs(84, 10).addBox(-1.0000F, -4.0000F, 0.0000F, 1.0000F, 4.0000F, 3.0000F), PartPose.offsetAndRotation(-3.6000F, 0.8000F, -0.6000F, 0.0000F, 0.0000F, -0.3500F));
        p25.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(74, 17).addBox(-1.0000F, -5.0000F, 0.0000F, 1.0000F, 1.0000F, 3.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p27 = body.addOrReplaceChild("brooch", CubeListBuilder.create().texOffs(90, 21).addBox(-1.0000F, 0.0000F, 0.0000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 2.0000F, -2.8000F, 0.0000F, 0.0000F, 0.0000F));
        p27.addOrReplaceChild("glass", CubeListBuilder.create().texOffs(96, 21).addBox(-0.5000F, 1.0000F, 0.0000F, 1.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p27.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(90, 21).addBox(-1.0000F, 2.0000F, 0.0000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p30 = body.addOrReplaceChild("tails", CubeListBuilder.create().texOffs(64, 0).addBox(-4.5000F, 0.0000F, 0.0000F, 9.0000F, 9.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 11.5000F, 2.1000F, 0.1200F, 0.0000F, 0.0000F));
        p30.addOrReplaceChild("hem", CubeListBuilder.create().texOffs(64, 21).addBox(-4.5000F, 9.0000F, 0.0000F, 9.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition malakar() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightArm = root.getChild("right_arm");
        PartDefinition p0 = head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(64, 18).addBox(-1.0000F, -2.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(3.2000F, -7.6000F, -1.5000F, 0.1500F, 0.0000F, 0.7500F));
        PartDefinition p1 = p0.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(64, 18).addBox(-1.0000F, -3.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -1.8000F, 0.0000F, 0.2500F, 0.0000F, -0.5500F));
        p1.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(100, 18).addBox(-0.5000F, -3.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -2.8000F, 0.0000F, 0.4500F, 0.0000F, -0.6000F));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(98, 23).addBox(0.0000F, -1.0000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(3.8000F, -3.2000F, -0.4000F, 0.0000F, -0.4000F, -0.4500F));
        head.addOrReplaceChild("brow_l", CubeListBuilder.create().texOffs(98, 23).addBox(-1.5000F, 0.0000F, 0.0000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(2.2000F, -5.3000F, -4.6000F, 0.0000F, 0.0000F, -0.3000F));
        PartDefinition p5 = leftArm.addOrReplaceChild("shoulder_l", CubeListBuilder.create().texOffs(84, 0).addBox(-1.5000F, -3.0000F, -2.5000F, 5.0000F, 2.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p5.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(78, 11).addBox(-1.5000F, -1.0000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p7 = head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(64, 18).addBox(-1.0000F, -2.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(-3.2000F, -7.6000F, -1.5000F, 0.1500F, 0.0000F, -0.7500F));
        PartDefinition p8 = p7.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(64, 18).addBox(-1.0000F, -3.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -1.8000F, 0.0000F, 0.2500F, 0.0000F, 0.5500F));
        p8.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(100, 18).addBox(-0.5000F, -3.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -2.8000F, 0.0000F, 0.4500F, 0.0000F, 0.6000F));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(98, 23).addBox(-3.0000F, -1.0000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-3.8000F, -3.2000F, -0.4000F, 0.0000F, 0.4000F, 0.4500F));
        head.addOrReplaceChild("brow_r", CubeListBuilder.create().texOffs(98, 23).addBox(-1.5000F, 0.0000F, 0.0000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-2.2000F, -5.3000F, -4.6000F, 0.0000F, 0.0000F, 0.3000F));
        PartDefinition p12 = rightArm.addOrReplaceChild("shoulder_r", CubeListBuilder.create().texOffs(84, 0).addBox(-3.5000F, -3.0000F, -2.5000F, 5.0000F, 2.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p12.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(78, 11).addBox(-3.5000F, -1.0000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("beard", CubeListBuilder.create().texOffs(110, 18).addBox(-1.5000F, 0.0000F, 0.0000F, 3.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -0.4000F, -4.6000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("beard_tip", CubeListBuilder.create().texOffs(64, 23).addBox(-0.5000F, 2.0000F, 0.0000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -0.4000F, -4.6000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p16 = body.addOrReplaceChild("satchel", CubeListBuilder.create().texOffs(104, 0).addBox(-2.0000F, 0.0000F, -1.5000F, 4.0000F, 4.0000F, 3.0000F), PartPose.offsetAndRotation(5.2000F, 9.5000F, 0.0000F, 0.0000F, 0.0000F, -0.0800F));
        p16.addOrReplaceChild("flap", CubeListBuilder.create().texOffs(98, 11).addBox(-2.0000F, 0.0000F, -2.0000F, 4.0000F, 2.0000F, 4.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p16.addOrReplaceChild("clasp", CubeListBuilder.create().texOffs(68, 23).addBox(-0.5000F, 1.0000F, -2.4000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p19 = body.addOrReplaceChild("scroll", CubeListBuilder.create().texOffs(82, 18).addBox(-3.5000F, -1.0000F, -1.0000F, 7.0000F, 2.0000F, 2.0000F), PartPose.offsetAndRotation(-1.0000F, 11.0000F, 3.0000F, 0.0000F, 0.0000F, 0.2500F));
        p19.addOrReplaceChild("band", CubeListBuilder.create().texOffs(104, 18).addBox(-0.5000F, -1.2000F, -1.2000F, 1.0000F, 2.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p21 = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(64, 11).addBox(-1.0000F, -1.0000F, 0.0000F, 2.0000F, 2.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 11.0000F, 2.0000F, -0.7500F, 0.0000F, 0.0000F));
        PartDefinition p22 = p21.addOrReplaceChild("b", CubeListBuilder.create().texOffs(114, 11).addBox(-0.5000F, -0.5000F, 0.0000F, 1.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 4.6000F, 0.5500F, 0.0000F, 0.0000F));
        PartDefinition p23 = p22.addOrReplaceChild("c", CubeListBuilder.create().texOffs(72, 18).addBox(-0.5000F, -0.5000F, 0.0000F, 1.0000F, 1.0000F, 4.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 4.6000F, 0.7500F, 0.0000F, 0.0000F));
        p23.addOrReplaceChild("spade", CubeListBuilder.create().texOffs(118, 18).addBox(-1.5000F, -0.5000F, 0.0000F, 3.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 3.6000F, 0.0000F, 0.0000F, 0.0000F));
        p23.addOrReplaceChild("point", CubeListBuilder.create().texOffs(72, 23).addBox(-0.5000F, -0.5000F, 2.0000F, 1.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 3.6000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p26 = body.addOrReplaceChild("coat_back", CubeListBuilder.create().texOffs(64, 0).addBox(-4.5000F, 0.0000F, 0.0000F, 9.0000F, 10.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 11.5000F, 2.0000F, 0.0800F, 0.0000F, 0.0000F));
        p26.addOrReplaceChild("hem", CubeListBuilder.create().texOffs(78, 23).addBox(-4.5000F, 10.0000F, 0.0000F, 9.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition aurelio() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightArm = root.getChild("right_arm");
        PartDefinition p0 = leftArm.addOrReplaceChild("pauldron_l", CubeListBuilder.create().texOffs(64, 18).addBox(-1.5000F, -3.2000F, -2.5000F, 5.0000F, 3.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p0.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(84, 26).addBox(-1.5000F, -0.4000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p0.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(104, 26).addBox(0.0000F, -4.4000F, -2.0000F, 2.0000F, 2.0000F, 4.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("tuft_l", CubeListBuilder.create().texOffs(116, 26).addBox(-1.0000F, 0.0000F, -1.0000F, 2.0000F, 4.0000F, 2.0000F), PartPose.offsetAndRotation(3.8000F, -7.8000F, -2.6000F, 0.0000F, 0.0000F, -0.2500F));
        PartDefinition p4 = rightArm.addOrReplaceChild("pauldron_r", CubeListBuilder.create().texOffs(64, 18).addBox(-3.5000F, -3.2000F, -2.5000F, 5.0000F, 3.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p4.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(84, 26).addBox(-3.5000F, -0.4000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p4.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(104, 26).addBox(-2.0000F, -4.4000F, -2.0000F, 2.0000F, 2.0000F, 4.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("tuft_r", CubeListBuilder.create().texOffs(116, 26).addBox(-1.0000F, 0.0000F, -1.0000F, 2.0000F, 4.0000F, 2.0000F), PartPose.offsetAndRotation(-3.8000F, -7.8000F, -2.6000F, 0.0000F, 0.0000F, 0.2500F));
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(92, 0).addBox(-4.0000F, -1.0000F, -3.0000F, 8.0000F, 1.0000F, 7.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("fringe", CubeListBuilder.create().texOffs(88, 32).addBox(-3.0000F, 0.0000F, 0.0000F, 6.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(-0.8000F, -9.0000F, -4.8000F, 0.0000F, 0.0000F, 0.1400F));
        head.addOrReplaceChild("spike", CubeListBuilder.create().texOffs(76, 32).addBox(-1.0000F, -2.0000F, -1.0000F, 2.0000F, 2.0000F, 2.0000F), PartPose.offsetAndRotation(1.8000F, -8.4000F, -3.0000F, -0.3000F, 0.0000F, 0.5000F));
        head.addOrReplaceChild("nape", CubeListBuilder.create().texOffs(64, 26).addBox(-4.5000F, 0.0000F, 0.0000F, 9.0000F, 5.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, 4.0000F, 0.1200F, 0.0000F, 0.0000F));
        PartDefinition p12 = body.addOrReplaceChild("gorget", CubeListBuilder.create().texOffs(84, 18).addBox(-4.5000F, 0.0000F, -2.5000F, 9.0000F, 2.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, -0.4000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p12.addOrReplaceChild("pin", CubeListBuilder.create().texOffs(102, 32).addBox(-1.0000F, 0.4000F, -3.0000F, 2.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p14 = body.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(64, 0).addBox(-5.0000F, 0.0000F, 0.0000F, 10.0000F, 17.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.6000F, 2.8000F, 0.1000F, 0.0000F, 0.0000F));
        p14.addOrReplaceChild("hem", CubeListBuilder.create().texOffs(64, 38).addBox(-5.0000F, 17.0000F, 0.0000F, 10.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p16 = body.addOrReplaceChild("scabbard", CubeListBuilder.create().texOffs(86, 0).addBox(-0.5000F, 0.0000F, -1.0000F, 1.0000F, 10.0000F, 2.0000F), PartPose.offsetAndRotation(4.8000F, 9.0000F, -0.5000F, 0.4500F, 0.0000F, -0.1000F));
        p16.addOrReplaceChild("chape", CubeListBuilder.create().texOffs(108, 32).addBox(-0.6000F, 10.0000F, -1.0000F, 1.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p16.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(64, 32).addBox(-0.5000F, -1.0000F, -2.5000F, 1.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p16.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(84, 32).addBox(-0.5000F, -4.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p16.addOrReplaceChild("pommel", CubeListBuilder.create().texOffs(108, 32).addBox(-0.5000F, -5.0000F, -1.0000F, 1.0000F, 1.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p21 = body.addOrReplaceChild("tasset", CubeListBuilder.create().texOffs(112, 18).addBox(-2.0000F, 0.0000F, 0.0000F, 4.0000F, 6.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 11.6000F, -3.0000F, -0.0600F, 0.0000F, 0.0000F));
        p21.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(86, 38).addBox(-1.0000F, 6.0000F, 0.0000F, 2.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition ilse() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightArm = root.getChild("right_arm");
        PartDefinition p0 = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0000F, -6.0000F, 6.2000F, 0.0000F, 0.0000F, 0.0000F));
        p0.addOrReplaceChild("h0", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -6.4000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p0.addOrReplaceChild("h1", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(3.2000F, -5.5400F, 0.0000F, 0.0000F, 0.0000F, 0.5236F));
        p0.addOrReplaceChild("h2", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(5.5400F, -3.2000F, 0.0000F, 0.0000F, 0.0000F, 1.0472F));
        p0.addOrReplaceChild("h3", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(6.4000F, -0.0000F, 0.0000F, 0.0000F, 0.0000F, 1.5708F));
        p0.addOrReplaceChild("h4", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(5.5400F, 3.2000F, 0.0000F, 0.0000F, 0.0000F, 2.0944F));
        p0.addOrReplaceChild("h5", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(3.2000F, 5.5400F, 0.0000F, 0.0000F, 0.0000F, 2.6180F));
        p0.addOrReplaceChild("h6", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 6.4000F, 0.0000F, 0.0000F, 0.0000F, 3.1416F));
        p0.addOrReplaceChild("h7", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-3.2000F, 5.5400F, 0.0000F, 0.0000F, 0.0000F, 3.6652F));
        p0.addOrReplaceChild("h8", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-5.5400F, 3.2000F, 0.0000F, 0.0000F, 0.0000F, 4.1888F));
        p0.addOrReplaceChild("h9", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-6.4000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 4.7124F));
        p0.addOrReplaceChild("h10", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-5.5400F, -3.2000F, 0.0000F, 0.0000F, 0.0000F, 5.2360F));
        p0.addOrReplaceChild("h11", CubeListBuilder.create().texOffs(64, 44).addBox(-1.5000F, -0.5000F, -0.5000F, 3.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-3.2000F, -5.5400F, 0.0000F, 0.0000F, 0.0000F, 5.7596F));
        p0.addOrReplaceChild("ray0", CubeListBuilder.create().texOffs(92, 39).addBox(-0.5000F, -2.0000F, -0.5000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -7.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p0.addOrReplaceChild("ray1", CubeListBuilder.create().texOffs(92, 39).addBox(-0.5000F, -2.0000F, -0.5000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(6.0600F, 3.5000F, 0.0000F, 0.0000F, 0.0000F, 2.0944F));
        p0.addOrReplaceChild("ray2", CubeListBuilder.create().texOffs(92, 39).addBox(-0.5000F, -2.0000F, -0.5000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(-6.0600F, 3.5000F, 0.0000F, 0.0000F, 0.0000F, -2.0944F));
        head.addOrReplaceChild("hood_top", CubeListBuilder.create().texOffs(64, 18).addBox(-5.0000F, -1.0000F, -4.5000F, 10.0000F, 1.0000F, 10.0000F), PartPose.offsetAndRotation(0.0000F, -8.4000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("hood_lip", CubeListBuilder.create().texOffs(96, 39).addBox(-5.0000F, 0.0000F, 0.0000F, 10.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -9.2000F, -5.4000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("hood_back", CubeListBuilder.create().texOffs(104, 18).addBox(-5.0000F, 0.0000F, 0.0000F, 10.0000F, 9.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -8.6000F, 4.4000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("hood_peak", CubeListBuilder.create().texOffs(64, 39).addBox(-2.0000F, 0.0000F, 0.0000F, 4.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, 5.0000F, -0.5000F, 0.0000F, 0.0000F));
        PartDefinition p20 = body.addOrReplaceChild("veil", CubeListBuilder.create().texOffs(64, 29).addBox(-3.5000F, 0.0000F, 0.0000F, 7.0000F, 9.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.2000F, 2.4000F, 0.1200F, 0.0000F, 0.0000F));
        p20.addOrReplaceChild("end", CubeListBuilder.create().texOffs(76, 39).addBox(-2.0000F, 9.0000F, 0.0000F, 4.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p22 = body.addOrReplaceChild("stole", CubeListBuilder.create().texOffs(64, 0).addBox(-1.5000F, 0.0000F, 0.0000F, 3.0000F, 17.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 1.5000F, -3.0000F, -0.0400F, 0.0000F, 0.0000F));
        p22.addOrReplaceChild("end", CubeListBuilder.create().texOffs(118, 39).addBox(-2.0000F, 17.0000F, 0.0000F, 4.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("clasp", CubeListBuilder.create().texOffs(86, 39).addBox(-1.0000F, 0.0000F, 0.0000F, 2.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 1.0000F, -3.4000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("hood_l", CubeListBuilder.create().texOffs(72, 0).addBox(0.0000F, 0.0000F, -4.0000F, 1.0000F, 9.0000F, 8.0000F), PartPose.offsetAndRotation(4.2000F, -8.6000F, 0.4000F, 0.0000F, 0.0000F, -0.0600F));
        PartDefinition p26 = leftArm.addOrReplaceChild("sleeve_l", CubeListBuilder.create().texOffs(80, 29).addBox(-1.5000F, 5.0000F, -2.5000F, 5.0000F, 4.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p26.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(100, 29).addBox(-1.5000F, 9.0000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("hood_r", CubeListBuilder.create().texOffs(72, 0).addBox(-1.0000F, 0.0000F, -4.0000F, 1.0000F, 9.0000F, 8.0000F), PartPose.offsetAndRotation(-4.2000F, -8.6000F, 0.4000F, 0.0000F, 0.0000F, 0.0600F));
        PartDefinition p29 = rightArm.addOrReplaceChild("sleeve_r", CubeListBuilder.create().texOffs(80, 29).addBox(-3.5000F, 5.0000F, -2.5000F, 5.0000F, 4.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p29.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(100, 29).addBox(-3.5000F, 9.0000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
