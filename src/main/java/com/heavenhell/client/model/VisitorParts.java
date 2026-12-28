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

    public static LayerDefinition light_smith() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightArm = root.getChild("right_arm");
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(64, 10).addBox(-4.0000F, -1.0000F, -3.5000F, 8.0000F, 1.0000F, 7.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p1 = head.addOrReplaceChild("bun", CubeListBuilder.create().texOffs(94, 10).addBox(-2.0000F, -2.0000F, -2.0000F, 4.0000F, 4.0000F, 4.0000F), PartPose.offsetAndRotation(0.0000F, -8.6000F, 3.4000F, -0.3000F, 0.0000F, 0.0000F));
        p1.addOrReplaceChild("pin", CubeListBuilder.create().texOffs(104, 18).addBox(-3.5000F, -0.5000F, -0.5000F, 7.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.3000F));
        head.addOrReplaceChild("goggle_l", CubeListBuilder.create().texOffs(96, 18).addBox(0.6000F, 0.0000F, 0.0000F, 3.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -6.2000F, -5.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("goggle_r", CubeListBuilder.create().texOffs(96, 18).addBox(-3.6000F, 0.0000F, 0.0000F, 3.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -6.2000F, -5.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p5 = body.addOrReplaceChild("braid", CubeListBuilder.create().texOffs(80, 0).addBox(-1.0000F, 0.0000F, 0.0000F, 2.0000F, 8.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.5000F, 2.4000F, 0.1200F, 0.0000F, 0.0000F));
        p5.addOrReplaceChild("tie", CubeListBuilder.create().texOffs(84, 18).addBox(-1.5000F, 8.0000F, -0.5000F, 3.0000F, 1.0000F, 3.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("apron", CubeListBuilder.create().texOffs(64, 0).addBox(-3.5000F, 0.0000F, 0.0000F, 7.0000F, 9.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 11.4000F, -3.2000F, -0.0500F, 0.0000F, 0.0000F));
        PartDefinition p8 = body.addOrReplaceChild("hammer", CubeListBuilder.create().texOffs(108, 0).addBox(-0.5000F, 0.0000F, -0.5000F, 1.0000F, 8.0000F, 1.0000F), PartPose.offsetAndRotation(4.9000F, 9.5000F, 0.0000F, 0.2500F, 0.0000F, -0.1000F));
        p8.addOrReplaceChild("head_", CubeListBuilder.create().texOffs(110, 10).addBox(-1.5000F, 8.0000F, -2.0000F, 3.0000F, 3.0000F, 4.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p10 = leftArm.addOrReplaceChild("glove_l", CubeListBuilder.create().texOffs(88, 0).addBox(-1.5000F, 6.5000F, -2.5000F, 5.0000F, 4.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p10.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(64, 18).addBox(-1.5000F, 6.0000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p12 = rightArm.addOrReplaceChild("glove_r", CubeListBuilder.create().texOffs(88, 0).addBox(-3.5000F, 6.5000F, -2.5000F, 5.0000F, 4.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p12.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(64, 18).addBox(-3.5000F, 6.0000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition light_merchant() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition p0 = head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(64, 0).addBox(-7.0000F, 0.0000F, -7.0000F, 14.0000F, 1.0000F, 14.0000F), PartPose.offsetAndRotation(0.0000F, -8.8000F, 0.0000F, -0.0800F, 0.0000F, 0.0600F));
        PartDefinition p1 = p0.addOrReplaceChild("cup", CubeListBuilder.create().texOffs(90, 15).addBox(-4.0000F, -4.0000F, -4.0000F, 8.0000F, 4.0000F, 8.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p1.addOrReplaceChild("band", CubeListBuilder.create().texOffs(64, 29).addBox(-4.5000F, -1.6000F, -4.5000F, 9.0000F, 1.0000F, 9.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p0.addOrReplaceChild("feather", CubeListBuilder.create().texOffs(120, 29).addBox(-0.5000F, -6.0000F, -0.5000F, 1.0000F, 6.0000F, 2.0000F), PartPose.offsetAndRotation(4.2000F, -1.0000F, 2.0000F, -0.6000F, 0.0000F, 0.3500F));
        PartDefinition p4 = head.addOrReplaceChild("beard", CubeListBuilder.create().texOffs(106, 39).addBox(-2.5000F, 0.0000F, 0.0000F, 5.0000F, 4.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -1.2000F, -4.8000F, 0.0000F, 0.0000F, 0.0000F));
        p4.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(92, 46).addBox(-1.0000F, 4.0000F, 0.0000F, 2.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p6 = body.addOrReplaceChild("satchel", CubeListBuilder.create().texOffs(64, 15).addBox(-4.5000F, 0.0000F, 0.0000F, 9.0000F, 10.0000F, 4.0000F), PartPose.offsetAndRotation(0.0000F, 0.5000F, 2.2000F, 0.0000F, 0.0000F, 0.0000F));
        p6.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(64, 39).addBox(-5.0000F, -2.0000F, -0.5000F, 10.0000F, 2.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p6.addOrReplaceChild("roll", CubeListBuilder.create().texOffs(64, 46).addBox(-6.0000F, -4.0000F, 1.0000F, 12.0000F, 2.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p6.addOrReplaceChild("lamp", CubeListBuilder.create().texOffs(118, 39).addBox(-1.0000F, 0.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(5.4000F, 6.0000F, 3.0000F, 0.0000F, 0.0000F, -0.1000F));
        p6.addOrReplaceChild("pot", CubeListBuilder.create().texOffs(94, 39).addBox(-1.5000F, 0.0000F, -1.5000F, 3.0000F, 3.0000F, 3.0000F), PartPose.offsetAndRotation(-5.4000F, 6.0000F, 2.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p11 = body.addOrReplaceChild("coat_back", CubeListBuilder.create().texOffs(100, 29).addBox(-4.5000F, 0.0000F, 0.0000F, 9.0000F, 8.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 11.5000F, 2.0000F, 0.1000F, 0.0000F, 0.0000F));
        p11.addOrReplaceChild("hem", CubeListBuilder.create().texOffs(98, 46).addBox(-4.5000F, 8.0000F, 0.0000F, 9.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition light_captain() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightArm = root.getChild("right_arm");
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(64, 17).addBox(-4.0000F, -1.0000F, -3.0000F, 8.0000F, 1.0000F, 7.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p1 = head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(86, 0).addBox(-0.5000F, -4.0000F, -3.0000F, 1.0000F, 4.0000F, 7.0000F), PartPose.offsetAndRotation(0.0000F, -8.6000F, 0.0000F, -0.1500F, 0.0000F, 0.0000F));
        p1.addOrReplaceChild("back", CubeListBuilder.create().texOffs(122, 17).addBox(-0.5000F, -2.0000F, 4.0000F, 1.0000F, 6.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("circlet", CubeListBuilder.create().texOffs(86, 32).addBox(-4.5000F, 0.0000F, -0.5000F, 9.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -6.6000F, -4.4000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p4 = body.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(64, 0).addBox(-5.0000F, 0.0000F, 0.0000F, 10.0000F, 16.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.6000F, 2.8000F, 0.1000F, 0.0000F, 0.0000F));
        p4.addOrReplaceChild("hem", CubeListBuilder.create().texOffs(64, 32).addBox(-5.0000F, 16.0000F, 0.0000F, 10.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p6 = body.addOrReplaceChild("gorget", CubeListBuilder.create().texOffs(64, 25).addBox(-4.5000F, 0.0000F, -2.5000F, 9.0000F, 2.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, -0.4000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p6.addOrReplaceChild("gem", CubeListBuilder.create().texOffs(112, 25).addBox(-1.0000F, 0.4000F, -3.0000F, 2.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p8 = body.addOrReplaceChild("wing", CubeListBuilder.create().texOffs(114, 17).addBox(0.0000F, -1.0000F, -0.5000F, 3.0000F, 7.0000F, 1.0000F), PartPose.offsetAndRotation(3.5000F, 1.0000F, 3.6000F, 0.0000F, -0.3500F, -0.5500F));
        p8.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(108, 0).addBox(2.5000F, -3.0000F, -0.5000F, 3.0000F, 8.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, -0.2500F));
        p8.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(102, 0).addBox(5.0000F, -6.0000F, -0.5000F, 2.0000F, 9.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, -0.4500F));
        PartDefinition p11 = leftArm.addOrReplaceChild("pauldron_l", CubeListBuilder.create().texOffs(94, 17).addBox(-1.5000F, -3.0000F, -2.5000F, 5.0000F, 3.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p11.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(92, 25).addBox(-1.5000F, -0.2000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p13 = rightArm.addOrReplaceChild("pauldron_r", CubeListBuilder.create().texOffs(94, 17).addBox(-3.5000F, -3.0000F, -2.5000F, 5.0000F, 3.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p13.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(92, 25).addBox(-3.5000F, -0.2000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition dark_smith() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightArm = root.getChild("right_arm");
        head.addOrReplaceChild("mohawk0", CubeListBuilder.create().texOffs(98, 12).addBox(-1.0000F, -2.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, -3.0000F, -0.1500F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("mohawk1", CubeListBuilder.create().texOffs(98, 12).addBox(-1.0000F, -3.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, -1.0000F, -0.1500F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("mohawk2", CubeListBuilder.create().texOffs(98, 12).addBox(-1.0000F, -2.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, 1.0000F, -0.1500F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("mohawk3", CubeListBuilder.create().texOffs(64, 21).addBox(-1.0000F, -1.0000F, -1.0000F, 2.0000F, 2.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, -8.0000F, 3.0000F, -0.1500F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("tusk_l", CubeListBuilder.create().texOffs(72, 21).addBox(-0.5000F, -3.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(2.2000F, -0.8000F, -4.6000F, -0.2000F, 0.0000F, 0.2000F));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(76, 21).addBox(0.0000F, -1.0000F, -0.5000F, 3.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(3.8000F, -3.6000F, -0.4000F, 0.0000F, -0.4000F, -0.3000F));
        head.addOrReplaceChild("tusk_r", CubeListBuilder.create().texOffs(72, 21).addBox(-0.5000F, -3.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(-2.2000F, -0.8000F, -4.6000F, -0.2000F, 0.0000F, -0.2000F));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(76, 21).addBox(-3.0000F, -1.0000F, -0.5000F, 3.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(-3.8000F, -3.6000F, -0.4000F, 0.0000F, 0.4000F, 0.3000F));
        head.addOrReplaceChild("horn_broken", CubeListBuilder.create().texOffs(106, 12).addBox(-1.0000F, -2.0000F, -1.0000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(3.2000F, -7.6000F, -1.5000F, 0.1000F, 0.0000F, 0.8000F));
        PartDefinition p9 = head.addOrReplaceChild("horn", CubeListBuilder.create().texOffs(90, 12).addBox(-1.0000F, -3.0000F, -1.0000F, 2.0000F, 4.0000F, 2.0000F), PartPose.offsetAndRotation(-3.2000F, -7.6000F, -1.5000F, 0.1500F, 0.0000F, -0.7500F));
        p9.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(72, 21).addBox(-0.5000F, -6.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.2000F, 0.0000F, 0.3000F));
        body.addOrReplaceChild("hump", CubeListBuilder.create().texOffs(64, 12).addBox(-5.0000F, -2.0000F, 0.0000F, 10.0000F, 6.0000F, 3.0000F), PartPose.offsetAndRotation(0.0000F, 1.5000F, 1.2000F, 0.2500F, 0.0000F, 0.0000F));
        PartDefinition p12 = body.addOrReplaceChild("apron", CubeListBuilder.create().texOffs(64, 0).addBox(-4.0000F, 0.0000F, 0.0000F, 8.0000F, 11.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 10.8000F, -3.2000F, -0.0500F, 0.0000F, 0.0000F));
        p12.addOrReplaceChild("plate", CubeListBuilder.create().texOffs(114, 12).addBox(-2.0000F, 3.0000F, -0.6000F, 4.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p14 = rightArm.addOrReplaceChild("bracer_r", CubeListBuilder.create().texOffs(82, 0).addBox(-3.5000F, 3.0000F, -2.5000F, 5.0000F, 6.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p14.addOrReplaceChild("spike", CubeListBuilder.create().texOffs(84, 21).addBox(-4.5000F, 4.0000F, -0.5000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p16 = leftArm.addOrReplaceChild("shoulder_l", CubeListBuilder.create().texOffs(102, 0).addBox(-1.5000F, -3.5000F, -3.0000F, 6.0000F, 4.0000F, 6.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p16.addOrReplaceChild("stud", CubeListBuilder.create().texOffs(84, 21).addBox(1.0000F, -5.0000F, -0.5000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition dark_merchant() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition p0 = head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(96, 15).addBox(-1.0000F, -4.0000F, -1.0000F, 2.0000F, 4.0000F, 2.0000F), PartPose.offsetAndRotation(3.0000F, -7.8000F, 0.0000F, -0.1000F, 0.0000F, 0.5000F));
        PartDefinition p1 = p0.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(104, 15).addBox(-0.5000F, -5.0000F, -0.5000F, 1.0000F, 5.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -3.6000F, 0.0000F, 0.0000F, 0.0000F, -0.8000F));
        p1.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(108, 15).addBox(-0.5000F, -4.0000F, -0.5000F, 1.0000F, 4.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -4.6000F, 0.0000F, 0.0000F, 0.0000F, -0.7000F));
        head.addOrReplaceChild("ring_l", CubeListBuilder.create().texOffs(72, 23).addBox(-0.5000F, 0.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(4.5000F, -3.0000F, -0.5000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("lock_l", CubeListBuilder.create().texOffs(84, 0).addBox(0.0000F, 0.0000F, 0.0000F, 1.0000F, 10.0000F, 2.0000F), PartPose.offsetAndRotation(3.9000F, -7.0000F, -4.6000F, 0.0000F, 0.0000F, -0.0500F));
        PartDefinition p5 = head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(96, 15).addBox(-1.0000F, -4.0000F, -1.0000F, 2.0000F, 4.0000F, 2.0000F), PartPose.offsetAndRotation(-3.0000F, -7.8000F, 0.0000F, -0.1000F, 0.0000F, -0.5000F));
        PartDefinition p6 = p5.addOrReplaceChild("mid", CubeListBuilder.create().texOffs(104, 15).addBox(-0.5000F, -5.0000F, -0.5000F, 1.0000F, 5.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -3.6000F, 0.0000F, 0.0000F, 0.0000F, 0.8000F));
        p6.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(108, 15).addBox(-0.5000F, -4.0000F, -0.5000F, 1.0000F, 4.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -4.6000F, 0.0000F, 0.0000F, 0.0000F, 0.7000F));
        head.addOrReplaceChild("ring_r", CubeListBuilder.create().texOffs(72, 23).addBox(-0.5000F, 0.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(-4.5000F, -3.0000F, -0.5000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("lock_r", CubeListBuilder.create().texOffs(84, 0).addBox(-1.0000F, 0.0000F, 0.0000F, 1.0000F, 10.0000F, 2.0000F), PartPose.offsetAndRotation(-3.9000F, -7.0000F, -4.6000F, 0.0000F, 0.0000F, 0.0500F));
        head.addOrReplaceChild("veil", CubeListBuilder.create().texOffs(64, 0).addBox(-4.5000F, 0.0000F, 0.0000F, 9.0000F, 14.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -7.8000F, 4.1000F, 0.0800F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("third_eye", CubeListBuilder.create().texOffs(90, 23).addBox(-0.5000F, 0.0000F, 0.0000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -6.8000F, -4.7000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p12 = body.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(64, 15).addBox(-5.0000F, -1.0000F, -3.0000F, 10.0000F, 2.0000F, 6.0000F), PartPose.offsetAndRotation(0.0000F, 0.4000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p12.addOrReplaceChild("coins", CubeListBuilder.create().texOffs(76, 23).addBox(-3.0000F, 1.0000F, -3.6000F, 6.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p14 = body.addOrReplaceChild("scale_beam", CubeListBuilder.create().texOffs(64, 27).addBox(-4.0000F, 0.0000F, -0.5000F, 8.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(-5.5000F, 10.0000F, -3.5000F, 0.0000F, 0.0000F, 0.0000F));
        p14.addOrReplaceChild("cord_a", CubeListBuilder.create().texOffs(72, 23).addBox(-4.0000F, 1.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p14.addOrReplaceChild("cord_b", CubeListBuilder.create().texOffs(94, 23).addBox(3.0000F, 1.0000F, -0.5000F, 1.0000F, 2.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p14.addOrReplaceChild("pan_a", CubeListBuilder.create().texOffs(112, 15).addBox(-5.0000F, 4.0000F, -1.5000F, 3.0000F, 1.0000F, 3.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p14.addOrReplaceChild("pan_b", CubeListBuilder.create().texOffs(112, 15).addBox(2.0000F, 3.0000F, -1.5000F, 3.0000F, 1.0000F, 3.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p14.addOrReplaceChild("soul", CubeListBuilder.create().texOffs(64, 23).addBox(-4.5000F, 2.0000F, -1.0000F, 2.0000F, 2.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p20 = body.addOrReplaceChild("tails", CubeListBuilder.create().texOffs(90, 0).addBox(-5.0000F, 0.0000F, 0.0000F, 10.0000F, 10.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 11.5000F, 2.2000F, 0.1200F, 0.0000F, 0.0000F));
        p20.addOrReplaceChild("hem", CubeListBuilder.create().texOffs(98, 23).addBox(-5.0000F, 10.0000F, 0.0000F, 10.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    public static LayerDefinition dark_captain() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.getChild("body");
        PartDefinition head = root.getChild("head");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightArm = root.getChild("right_arm");
        PartDefinition p0 = head.addOrReplaceChild("mask", CubeListBuilder.create().texOffs(112, 25).addBox(-3.5000F, 0.0000F, 0.0000F, 7.0000F, 5.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -5.6000F, -5.0000F, 0.0000F, 0.0000F, 0.0000F));
        p0.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(98, 35).addBox(-1.0000F, 3.0000F, -1.6000F, 2.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.2000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(92, 0).addBox(-4.5000F, 0.0000F, -4.5000F, 9.0000F, 1.0000F, 9.0000F), PartPose.offsetAndRotation(0.0000F, -8.9000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        head.addOrReplaceChild("hood_back", CubeListBuilder.create().texOffs(64, 25).addBox(-4.5000F, 0.0000F, 0.0000F, 9.0000F, 9.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -8.6000F, 4.2000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p4 = head.addOrReplaceChild("antler_l", CubeListBuilder.create().texOffs(84, 35).addBox(-0.5000F, -5.0000F, -0.5000F, 1.0000F, 5.0000F, 1.0000F), PartPose.offsetAndRotation(3.4000F, -8.4000F, -1.0000F, -0.2000F, 0.0000F, 0.6000F));
        p4.addOrReplaceChild("a", CubeListBuilder.create().texOffs(124, 35).addBox(-0.5000F, -3.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -3.0000F, 0.0000F, 0.0000F, 0.0000F, -1.1000F));
        p4.addOrReplaceChild("b", CubeListBuilder.create().texOffs(112, 35).addBox(-0.5000F, -4.0000F, -0.5000F, 1.0000F, 4.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -4.6000F, 0.0000F, 0.3000F, 0.0000F, -0.5000F));
        PartDefinition p7 = leftArm.addOrReplaceChild("pauldron_l", CubeListBuilder.create().texOffs(84, 25).addBox(-1.5000F, -3.0000F, -2.5000F, 5.0000F, 3.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p7.addOrReplaceChild("spike", CubeListBuilder.create().texOffs(124, 35).addBox(0.5000F, -5.5000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p7.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(64, 35).addBox(-1.5000F, -0.2000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p10 = head.addOrReplaceChild("antler_r", CubeListBuilder.create().texOffs(84, 35).addBox(-0.5000F, -5.0000F, -0.5000F, 1.0000F, 5.0000F, 1.0000F), PartPose.offsetAndRotation(-3.4000F, -8.4000F, -1.0000F, -0.2000F, 0.0000F, -0.6000F));
        p10.addOrReplaceChild("a", CubeListBuilder.create().texOffs(124, 35).addBox(-0.5000F, -3.0000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -3.0000F, 0.0000F, 0.0000F, 0.0000F, 1.1000F));
        p10.addOrReplaceChild("b", CubeListBuilder.create().texOffs(112, 35).addBox(-0.5000F, -4.0000F, -0.5000F, 1.0000F, 4.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, -4.6000F, 0.0000F, 0.3000F, 0.0000F, 0.5000F));
        PartDefinition p13 = rightArm.addOrReplaceChild("pauldron_r", CubeListBuilder.create().texOffs(84, 25).addBox(-3.5000F, -3.0000F, -2.5000F, 5.0000F, 3.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p13.addOrReplaceChild("spike", CubeListBuilder.create().texOffs(124, 35).addBox(-1.5000F, -5.5000F, -0.5000F, 1.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p13.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(64, 35).addBox(-3.5000F, -0.2000F, -2.5000F, 5.0000F, 1.0000F, 5.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p16 = body.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(68, 0).addBox(-5.5000F, 0.0000F, 0.0000F, 11.0000F, 15.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.6000F, 2.8000F, 0.1000F, 0.0000F, 0.0000F));
        p16.addOrReplaceChild("rag_a", CubeListBuilder.create().texOffs(116, 35).addBox(-4.5000F, 15.0000F, 0.0000F, 3.0000F, 3.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p16.addOrReplaceChild("rag_b", CubeListBuilder.create().texOffs(106, 35).addBox(1.5000F, 15.0000F, 0.0000F, 2.0000F, 4.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        body.addOrReplaceChild("trophy", CubeListBuilder.create().texOffs(88, 35).addBox(-1.5000F, 0.0000F, -1.0000F, 3.0000F, 3.0000F, 2.0000F), PartPose.offsetAndRotation(-3.0000F, 11.5000F, -3.0000F, 0.0000F, 0.0000F, 0.0000F));
        PartDefinition p20 = body.addOrReplaceChild("glaive", CubeListBuilder.create().texOffs(64, 0).addBox(-0.5000F, -12.0000F, -0.5000F, 1.0000F, 24.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 6.0000F, 4.5000F, 0.0000F, 0.0000F, 0.6000F));
        p20.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(104, 25).addBox(-1.5000F, -19.0000F, -0.5000F, 3.0000F, 7.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        p20.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(64, 41).addBox(-2.5000F, -12.0000F, -0.5000F, 5.0000F, 1.0000F, 1.0000F), PartPose.offsetAndRotation(0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F, 0.0000F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
