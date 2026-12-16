package com.heavenhell.client.model;

import com.heavenhell.entity.mob.HeraldEntity;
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

/**
 * Heraldo de la vanguardia (Aurora u Ocaso): armadura por capas, alas arqueadas de tres tramos con plumas en abanico y,
 * según el bando, halo octogonal con lanza (Luz) o cuernos curvos con una hoja y capa rota (Oscuridad).
 * La geometría y las texturas (128x128) salen de tools/mobs/herald.py; el bloque marcado se regenera solo.
 */
public class HeraldModel extends EntityModel<HeraldEntity> {

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart armR;
    private final ModelPart armL;
    private final ModelPart foreR;
    private final ModelPart foreL;
    private final ModelPart legR;
    private final ModelPart legL;
    private final ModelPart shinR;
    private final ModelPart shinL;
    private final ModelPart halo;
    private final ModelPart plume;
    private final ModelPart tabard;
    private final ModelPart cape1;
    private final ModelPart[] lightOnly;
    private final ModelPart[] darkOnly;
    private final ModelPart[][] seg = new ModelPart[2][3];

    public HeraldModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.armR = root.getChild("arm_r");
        this.armL = root.getChild("arm_l");
        this.foreR = armR.getChild("forearm_r");
        this.foreL = armL.getChild("forearm_l");
        this.legR = root.getChild("leg_r");
        this.legL = root.getChild("leg_l");
        this.shinR = legR.getChild("shin_r");
        this.shinL = legL.getChild("shin_l");
        this.halo = head.getChild("halo");
        this.plume = head.getChild("plume");
        this.tabard = body.getChild("tabard");
        this.cape1 = body.getChild("cape1");
        ModelPart handR = foreR.getChild("hand_r");
        this.lightOnly = new ModelPart[]{halo, plume, head.getChild("helmwing_l"), head.getChild("helmwing_r"), tabard,
                handR.getChild("spear")};
        this.darkOnly = new ModelPart[]{head.getChild("horn_l"), head.getChild("horn_r"), head.getChild("shard_0"),
                head.getChild("shard_1"), head.getChild("shard_2"), cape1, handR.getChild("blade")};
        String[] sides = {"l", "r"};
        for (int w = 0; w < 2; w++) {
            seg[w][0] = body.getChild("wing_" + sides[w]);
            seg[w][1] = seg[w][0].getChild("wing_" + sides[w] + "1");
            seg[w][2] = seg[w][1].getChild("wing_" + sides[w] + "2");
        }
    }

    // <mobkit:layer>
    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(36, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F).texOffs(36, 31).addBox(-4.5F, -5.5F, -4.5F, 9.0F, 1.0F, 9.0F).texOffs(16, 78).addBox(-3.0F, -9.0F, -2.5F, 6.0F, 1.0F, 5.0F), PartPose.ZERO);
        PartDefinition plume = head.addOrReplaceChild("plume", CubeListBuilder.create().texOffs(40, 63).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 1.0F, 0.55F, 0.0F, 0.0F));
        plume.addOrReplaceChild("plume2", CubeListBuilder.create().texOffs(88, 71).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.55F, 0.0F, 0.0F));
        PartDefinition helmwingL = head.addOrReplaceChild("helmwing_l", CubeListBuilder.create(), PartPose.offsetAndRotation(4.0F, -5.0F, 0.0F, 0.0F, 0.25F, -0.35F));
        helmwingL.addOrReplaceChild("hwf_l0", CubeListBuilder.create().texOffs(86, 90).addBox(0.0F, 0.0F, -0.5F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, -0.15F));
        helmwingL.addOrReplaceChild("hwf_l1", CubeListBuilder.create().texOffs(110, 90).addBox(0.0F, 0.0F, -0.5F, 4.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, -0.35F));
        helmwingL.addOrReplaceChild("hwf_l2", CubeListBuilder.create().texOffs(120, 90).addBox(0.0F, 0.0F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, -0.55F));
        PartDefinition helmwingR = head.addOrReplaceChild("helmwing_r", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.0F, -5.0F, 0.0F, 0.0F, -0.25F, 0.35F));
        helmwingR.addOrReplaceChild("hwf_r0", CubeListBuilder.create().texOffs(86, 90).mirror().addBox(-5.0F, 0.0F, -0.5F, 5.0F, 1.0F, 1.0F).mirror(false), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.15F));
        helmwingR.addOrReplaceChild("hwf_r1", CubeListBuilder.create().texOffs(110, 90).mirror().addBox(-4.0F, 0.0F, -0.5F, 4.0F, 1.0F, 1.0F).mirror(false), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.35F));
        helmwingR.addOrReplaceChild("hwf_r2", CubeListBuilder.create().texOffs(120, 90).mirror().addBox(-3.0F, 0.0F, -0.5F, 3.0F, 1.0F, 1.0F).mirror(false), PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.55F));
        PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0.0F, -13.0F, 0.0F));
        halo.addOrReplaceChild("halo_0", CubeListBuilder.create().texOffs(98, 90).addBox(-2.5F, 0.0F, 5.6F, 5.0F, 1.0F, 1.0F), PartPose.ZERO);
        halo.addOrReplaceChild("halo_1", CubeListBuilder.create().texOffs(98, 90).addBox(-2.5F, 0.0F, 5.6F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.7854F, 0.0F));
        halo.addOrReplaceChild("halo_2", CubeListBuilder.create().texOffs(98, 90).addBox(-2.5F, 0.0F, 5.6F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        halo.addOrReplaceChild("halo_3", CubeListBuilder.create().texOffs(98, 90).addBox(-2.5F, 0.0F, 5.6F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 2.3562F, 0.0F));
        halo.addOrReplaceChild("halo_4", CubeListBuilder.create().texOffs(98, 90).addBox(-2.5F, 0.0F, 5.6F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.1416F, 0.0F));
        halo.addOrReplaceChild("halo_5", CubeListBuilder.create().texOffs(98, 90).addBox(-2.5F, 0.0F, 5.6F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.927F, 0.0F));
        halo.addOrReplaceChild("halo_6", CubeListBuilder.create().texOffs(98, 90).addBox(-2.5F, 0.0F, 5.6F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 4.7124F, 0.0F));
        halo.addOrReplaceChild("halo_7", CubeListBuilder.create().texOffs(98, 90).addBox(-2.5F, 0.0F, 5.6F, 5.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 5.4978F, 0.0F));
        PartDefinition hornL = head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(102, 71).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offsetAndRotation(3.5F, -6.5F, 0.0F, 0.0F, 0.0F, 0.75F));
        PartDefinition horn2L = hornL.addOrReplaceChild("horn2_l", CubeListBuilder.create().texOffs(76, 78).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.15F, 0.0F, -0.75F));
        horn2L.addOrReplaceChild("horn3_l", CubeListBuilder.create().texOffs(6, 85).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.3F, 0.0F, -0.65F));
        PartDefinition hornR = head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(102, 71).mirror().addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F).mirror(false), PartPose.offsetAndRotation(-3.5F, -6.5F, 0.0F, 0.0F, 0.0F, -0.75F));
        PartDefinition horn2R = hornR.addOrReplaceChild("horn2_r", CubeListBuilder.create().texOffs(76, 78).mirror().addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F).mirror(false), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.15F, 0.0F, 0.75F));
        horn2R.addOrReplaceChild("horn3_r", CubeListBuilder.create().texOffs(6, 85).mirror().addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F).mirror(false), PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.3F, 0.0F, 0.65F));
        head.addOrReplaceChild("shard_0", CubeListBuilder.create().texOffs(68, 85).addBox(-0.5F, -2.0F, -1.0F, 1.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -2.0F, 0.2F, 0.0F, 0.0F));
        head.addOrReplaceChild("shard_1", CubeListBuilder.create().texOffs(0, 85).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.3F, 0.0F, 0.0F));
        head.addOrReplaceChild("shard_2", CubeListBuilder.create().texOffs(74, 85).addBox(-0.5F, -2.0F, -1.0F, 1.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 2.0F, 0.45F, 0.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(68, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.ZERO);
        body.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(50, 71).addBox(-4.5F, 0.2F, -3.0F, 9.0F, 6.0F, 1.0F).texOffs(100, 78).addBox(-1.0F, 0.6F, -3.6F, 2.0F, 5.0F, 1.0F).texOffs(0, 90).addBox(-4.0F, 6.2F, -2.8F, 8.0F, 2.0F, 1.0F).texOffs(18, 90).addBox(-4.0F, 7.6F, -2.7F, 8.0F, 2.0F, 1.0F).texOffs(36, 90).addBox(-4.0F, 9.0F, -2.6F, 8.0F, 2.0F, 1.0F).texOffs(70, 44).addBox(-4.5F, 0.2F, 2.0F, 9.0F, 8.0F, 1.0F).texOffs(36, 44).addBox(-5.0F, -1.0F, -3.5F, 10.0F, 2.0F, 7.0F), PartPose.ZERO);
        body.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(0, 71).addBox(-4.5F, 10.0F, -2.5F, 9.0F, 2.0F, 5.0F).texOffs(54, 90).addBox(-1.5F, 9.6F, -3.2F, 3.0F, 2.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild("tasset_l", CubeListBuilder.create().texOffs(16, 44).addBox(-0.5F, 0.0F, -2.5F, 1.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(4.2F, 11.2F, 0.0F, 0.0F, 0.0F, -0.14F));
        body.addOrReplaceChild("tasset_r", CubeListBuilder.create().texOffs(16, 44).addBox(-0.5F, 0.0F, -2.5F, 1.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(-4.2F, 11.2F, 0.0F, 0.0F, 0.0F, 0.14F));
        body.addOrReplaceChild("tasset_f", CubeListBuilder.create().texOffs(38, 78).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.4F, -2.4F, 0.1F, 0.0F, 0.0F));
        body.addOrReplaceChild("tabard", CubeListBuilder.create().texOffs(24, 31).addBox(-2.0F, 0.0F, -0.5F, 5.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.5F, -2.9F, 0.05F, 0.0F, 0.0F));
        PartDefinition cape1 = body.addOrReplaceChild("cape1", CubeListBuilder.create().texOffs(92, 54).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.5F, 2.8F, 0.1F, 0.0F, 0.0F));
        PartDefinition cape2 = cape1.addOrReplaceChild("cape2", CubeListBuilder.create().texOffs(70, 71).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.1F, 0.0F, 0.0F));
        cape2.addOrReplaceChild("cape3", CubeListBuilder.create().texOffs(84, 78).addBox(-4.0F, 0.0F, 0.0F, 3.0F, 5.0F, 1.0F).texOffs(96, 63).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 7.0F, 1.0F).texOffs(120, 78).addBox(1.0F, 0.0F, 0.0F, 3.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition wingL = body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(10, 85).addBox(0.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(3.0F, 1.5F, 2.5F, 0.0F, 0.45F, -0.9F));
        wingL.addOrReplaceChild("fa_l0", CubeListBuilder.create().texOffs(28, 44).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(1.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.95F));
        wingL.addOrReplaceChild("fa_l1", CubeListBuilder.create().texOffs(16, 31).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.8F));
        wingL.addOrReplaceChild("fa_l2", CubeListBuilder.create().texOffs(0, 31).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(5.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.62F));
        wingL.addOrReplaceChild("fb_l0", CubeListBuilder.create().texOffs(92, 78).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(2.5F, 1.0F, 1.0F, 0.0F, 0.0F, 0.95F));
        wingL.addOrReplaceChild("fb_l1", CubeListBuilder.create().texOffs(114, 71).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(4.5F, 1.0F, 1.0F, 0.0F, 0.0F, 0.75F));
        PartDefinition wingL1 = wingL.addOrReplaceChild("wing_l1", CubeListBuilder.create().texOffs(52, 78).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F).texOffs(28, 85).addBox(0.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(7.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.55F));
        wingL1.addOrReplaceChild("fc_l0", CubeListBuilder.create().texOffs(8, 31).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(1.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.15F));
        wingL1.addOrReplaceChild("fc_l1", CubeListBuilder.create().texOffs(100, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.3F));
        wingL1.addOrReplaceChild("fc_l2", CubeListBuilder.create().texOffs(92, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 15.0F, 1.0F), PartPose.offsetAndRotation(5.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.45F));
        wingL1.addOrReplaceChild("fc_l3", CubeListBuilder.create().texOffs(116, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 13.0F, 1.0F), PartPose.offsetAndRotation(7.0F, 1.0F, 0.0F, 0.0F, 0.0F, -0.6F));
        wingL1.addOrReplaceChild("fd_l0", CubeListBuilder.create().texOffs(0, 78).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(2.5F, 1.0F, 1.0F, 0.0F, 0.0F, -0.1F));
        wingL1.addOrReplaceChild("fd_l1", CubeListBuilder.create().texOffs(72, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(4.5F, 1.0F, 1.0F, 0.0F, 0.0F, -0.3F));
        wingL1.addOrReplaceChild("fd_l2", CubeListBuilder.create().texOffs(8, 78).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(6.5F, 1.0F, 1.0F, 0.0F, 0.0F, -0.5F));
        PartDefinition wingL2 = wingL1.addOrReplaceChild("wing_l2", CubeListBuilder.create().texOffs(46, 85).addBox(0.0F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(7.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5F));
        wingL2.addOrReplaceChild("fe_l0", CubeListBuilder.create().texOffs(28, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 16.0F, 1.0F), PartPose.offsetAndRotation(1.0F, 1.0F, 0.0F, 0.0F, 0.0F, -0.7F));
        wingL2.addOrReplaceChild("fe_l1", CubeListBuilder.create().texOffs(12, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 18.0F, 1.0F), PartPose.offsetAndRotation(2.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.85F));
        wingL2.addOrReplaceChild("fe_l2", CubeListBuilder.create().texOffs(20, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 17.0F, 1.0F), PartPose.offsetAndRotation(4.0F, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F));
        wingL2.addOrReplaceChild("fe_l3", CubeListBuilder.create().texOffs(108, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(5.5F, 1.0F, 0.0F, 0.0F, 0.0F, -1.15F));
        wingL2.addOrReplaceChild("ff_l0", CubeListBuilder.create().texOffs(80, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(1.5F, 1.0F, 1.0F, 0.0F, 0.0F, -0.6F));
        wingL2.addOrReplaceChild("ff_l1", CubeListBuilder.create().texOffs(36, 54).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.0F, 1.0F, 0.0F, 0.0F, -0.85F));
        PartDefinition wingR = body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(10, 85).mirror().addBox(-7.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F).mirror(false), PartPose.offsetAndRotation(-3.0F, 1.5F, 2.5F, 0.0F, -0.45F, 0.9F));
        wingR.addOrReplaceChild("fa_r0", CubeListBuilder.create().texOffs(28, 44).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.95F));
        wingR.addOrReplaceChild("fa_r1", CubeListBuilder.create().texOffs(16, 31).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.8F));
        wingR.addOrReplaceChild("fa_r2", CubeListBuilder.create().texOffs(0, 31).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-5.5F, 1.0F, 0.0F, 0.0F, 0.0F, -0.62F));
        wingR.addOrReplaceChild("fb_r0", CubeListBuilder.create().texOffs(92, 78).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 1.0F, 1.0F, 0.0F, 0.0F, -0.95F));
        wingR.addOrReplaceChild("fb_r1", CubeListBuilder.create().texOffs(114, 71).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-4.5F, 1.0F, 1.0F, 0.0F, 0.0F, -0.75F));
        PartDefinition wingR1 = wingR.addOrReplaceChild("wing_r1", CubeListBuilder.create().texOffs(52, 78).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F).texOffs(28, 85).mirror().addBox(-7.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F).mirror(false), PartPose.offsetAndRotation(-7.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.55F));
        wingR1.addOrReplaceChild("fc_r0", CubeListBuilder.create().texOffs(8, 31).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.15F));
        wingR1.addOrReplaceChild("fc_r1", CubeListBuilder.create().texOffs(100, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.3F));
        wingR1.addOrReplaceChild("fc_r2", CubeListBuilder.create().texOffs(92, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 15.0F, 1.0F), PartPose.offsetAndRotation(-5.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.45F));
        wingR1.addOrReplaceChild("fc_r3", CubeListBuilder.create().texOffs(116, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 13.0F, 1.0F), PartPose.offsetAndRotation(-7.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.6F));
        wingR1.addOrReplaceChild("fd_r0", CubeListBuilder.create().texOffs(0, 78).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 1.0F, 1.0F, 0.0F, 0.0F, 0.1F));
        wingR1.addOrReplaceChild("fd_r1", CubeListBuilder.create().texOffs(72, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(-4.5F, 1.0F, 1.0F, 0.0F, 0.0F, 0.3F));
        wingR1.addOrReplaceChild("fd_r2", CubeListBuilder.create().texOffs(8, 78).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-6.5F, 1.0F, 1.0F, 0.0F, 0.0F, 0.5F));
        PartDefinition wingR2 = wingR1.addOrReplaceChild("wing_r2", CubeListBuilder.create().texOffs(46, 85).mirror().addBox(-5.0F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F).mirror(false), PartPose.offsetAndRotation(-7.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.5F));
        wingR2.addOrReplaceChild("fe_r0", CubeListBuilder.create().texOffs(28, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 16.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.7F));
        wingR2.addOrReplaceChild("fe_r1", CubeListBuilder.create().texOffs(12, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 18.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.85F));
        wingR2.addOrReplaceChild("fe_r2", CubeListBuilder.create().texOffs(20, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 17.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F));
        wingR2.addOrReplaceChild("fe_r3", CubeListBuilder.create().texOffs(108, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(-5.5F, 1.0F, 0.0F, 0.0F, 0.0F, 1.15F));
        wingR2.addOrReplaceChild("ff_r0", CubeListBuilder.create().texOffs(80, 63).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, 1.0F, 1.0F, 0.0F, 0.0F, 0.6F));
        wingR2.addOrReplaceChild("ff_r1", CubeListBuilder.create().texOffs(36, 54).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.0F, 1.0F, 0.0F, 0.0F, 0.85F));
        PartDefinition armR = root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(102, 31).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        armR.addOrReplaceChild("pauld_r0", CubeListBuilder.create().texOffs(28, 71).addBox(-2.5F, -1.9F, -3.0F, 5.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(-0.5F, -2.0F, 0.0F, 0.0F, 0.0F, -0.32F));
        armR.addOrReplaceChild("pauld_r1", CubeListBuilder.create().texOffs(44, 54).addBox(-3.0F, -0.6F, -3.5F, 6.0F, 1.0F, 7.0F), PartPose.offsetAndRotation(-0.5F, -2.0F, 0.0F, 0.0F, 0.0F, -0.32F));
        armR.addOrReplaceChild("pauld_r2", CubeListBuilder.create().texOffs(72, 31).addBox(-3.5F, 0.7F, -4.0F, 7.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(-0.5F, -2.0F, 0.0F, 0.0F, 0.0F, -0.32F));
        PartDefinition forearmR = armR.addOrReplaceChild("forearm_r", CubeListBuilder.create().texOffs(20, 54).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F).texOffs(0, 63).addBox(-2.5F, -1.5F, -2.5F, 5.0F, 3.0F, 5.0F).texOffs(90, 44).addBox(-2.5F, 1.5F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition handR = forearmR.addOrReplaceChild("hand_r", CubeListBuilder.create().texOffs(64, 78).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        handR.addOrReplaceChild("spear", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -22.0F, -0.5F, 1.0F, 30.0F, 1.0F).texOffs(62, 90).addBox(-1.0F, -23.0F, -1.0F, 2.0F, 1.0F, 2.0F).texOffs(88, 63).addBox(-1.5F, -30.0F, -0.5F, 3.0F, 7.0F, 1.0F).texOffs(86, 85).addBox(-0.5F, -33.0F, -0.5F, 1.0F, 3.0F, 1.0F).texOffs(70, 90).addBox(-3.5F, -24.0F, -0.5F, 7.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 1.5F, 0.0F));
        handR.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(4, 0).addBox(-1.5F, -26.0F, -0.5F, 3.0F, 22.0F, 1.0F).texOffs(80, 85).addBox(-1.0F, -29.0F, -0.5F, 2.0F, 3.0F, 1.0F).texOffs(90, 85).addBox(-4.5F, -4.0F, -1.0F, 9.0F, 1.0F, 2.0F).texOffs(102, 63).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 7.0F, 1.0F).texOffs(60, 85).addBox(-1.0F, 4.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 1.5F, 0.0F));
        PartDefinition armL = root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(102, 31).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
        armL.addOrReplaceChild("pauld_l0", CubeListBuilder.create().texOffs(28, 71).addBox(-2.5F, -1.9F, -3.0F, 5.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.5F, -2.0F, 0.0F, 0.0F, 0.0F, 0.32F));
        armL.addOrReplaceChild("pauld_l1", CubeListBuilder.create().texOffs(44, 54).addBox(-3.0F, -0.6F, -3.5F, 6.0F, 1.0F, 7.0F), PartPose.offsetAndRotation(0.5F, -2.0F, 0.0F, 0.0F, 0.0F, 0.32F));
        armL.addOrReplaceChild("pauld_l2", CubeListBuilder.create().texOffs(72, 31).addBox(-3.5F, 0.7F, -4.0F, 7.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(0.5F, -2.0F, 0.0F, 0.0F, 0.0F, 0.32F));
        PartDefinition forearmL = armL.addOrReplaceChild("forearm_l", CubeListBuilder.create().texOffs(20, 54).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F).texOffs(0, 63).addBox(-2.5F, -1.5F, -2.5F, 5.0F, 3.0F, 5.0F).texOffs(90, 44).addBox(-2.5F, 1.5F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        forearmL.addOrReplaceChild("hand_l", CubeListBuilder.create().texOffs(64, 78).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition legR = root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(0, 44).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F).texOffs(0, 54).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition shinR = legR.addOrReplaceChild("shin_r", CubeListBuilder.create().texOffs(106, 78).addBox(-2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 2.0F).texOffs(56, 63).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F).texOffs(20, 63).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        shinR.addOrReplaceChild("boot_r", CubeListBuilder.create().texOffs(70, 54).addBox(-2.5F, 0.0F, -3.5F, 5.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition legL = root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(0, 44).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F).texOffs(0, 54).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(1.9F, 12.0F, 0.0F));
        PartDefinition shinL = legL.addOrReplaceChild("shin_l", CubeListBuilder.create().texOffs(106, 78).addBox(-2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 2.0F).texOffs(56, 63).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F).texOffs(20, 63).addBox(-2.5F, 0.5F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        shinL.addOrReplaceChild("boot_l", CubeListBuilder.create().texOffs(70, 54).addBox(-2.5F, 0.0F, -3.5F, 5.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
    // </mobkit:layer>

    @Override
    public void setupAnim(HeraldEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        boolean light = e.isLight();
        int action = e.getAction();
        int wings = e.getWings();

        for (ModelPart p : lightOnly) {
            p.visible = light;
        }
        for (ModelPart p : darkOnly) {
            p.visible = !light;
        }
        halo.visible = light && e.isHaloOn();

        head.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.8F;
        head.xRot = headPitch * ((float) Math.PI / 180F) * 0.7F;
        halo.yRot = age * 0.05F;
        plume.xRot = 0.55F + Mth.sin(age * 0.08F) * 0.05F;

        // Alas: tres tramos si está entero, dos con una rota y solo el arranque con las dos rotas.
        boolean strike = action == HeraldEntity.A_SWEEP || action == HeraldEntity.A_BLINK;
        for (int w = 0; w < 2; w++) {
            float s = w == 0 ? 1.0F : -1.0F;
            seg[w][1].visible = wings >= 1;
            seg[w][2].visible = wings >= 2;
            float flap = Mth.sin(age * 0.09F + w * 0.3F) * 0.08F;
            seg[w][0].zRot = -s * (wings == 0 ? 0.4F : 0.9F + flap + (strike ? 0.3F : 0.0F));
            seg[w][0].yRot = s * (strike ? 0.9F : 0.45F);
            seg[w][1].zRot = s * (0.55F - flap * 0.8F);
            seg[w][2].zRot = s * (0.5F - flap * 1.2F);
        }

        float swing = limbSwing * 0.6662F;
        legR.xRot = Mth.cos(swing) * 1.2F * limbSwingAmount;
        legL.xRot = Mth.cos(swing + (float) Math.PI) * 1.2F * limbSwingAmount;
        shinR.xRot = Math.max(0.0F, legR.xRot) * 0.9F;
        shinL.xRot = Math.max(0.0F, legL.xRot) * 0.9F;
        tabard.xRot = 0.05F + Math.min(0.0F, Math.min(legR.xRot, legL.xRot)) * 0.9F;
        cape1.xRot = 0.1F + limbSwingAmount * 0.35F + Mth.sin(age * 0.07F) * 0.03F;

        armL.xRot = Mth.cos(swing) * 0.9F * limbSwingAmount;
        armL.zRot = -0.06F;
        foreL.xRot = -0.25F;
        armR.xRot = -0.4F - Mth.cos(swing) * 0.5F * limbSwingAmount;
        armR.zRot = 0.06F;
        foreR.xRot = -0.35F;
        body.yRot = 0.0F;

        boolean cast = action == HeraldEntity.A_RAY || action == HeraldEntity.A_FLARE || action == HeraldEntity.A_PILLARS
                || action == HeraldEntity.A_PULSE || action == HeraldEntity.A_TENDRILS;
        if (cast) {
            armR.xRot = -2.5F + Mth.sin(age * 0.5F) * 0.05F;
            armL.xRot = -2.1F + Mth.sin(age * 0.5F + 1.0F) * 0.05F;
            foreR.xRot = -0.15F;
            foreL.xRot = -0.15F;
        } else if (action == HeraldEntity.A_SLASH) {
            armR.xRot = -2.9F;
            armR.zRot = 0.5F;
            armL.xRot = -0.6F;
            foreR.xRot = -0.1F;
        } else if (action == HeraldEntity.A_SWEEP) {
            body.yRot = -0.7F;
            armR.xRot = -1.4F;
            armR.yRot = 0.9F;
            armL.xRot = -0.3F;
        } else if (action == HeraldEntity.A_BLINK) {
            armR.xRot = -1.0F;
            body.yRot = 0.5F;
        } else if (action == HeraldEntity.A_STUN) {
            head.xRot += 0.5F;
            armR.xRot = 0.3F;
            armL.xRot = 0.3F;
        }
        if (action != HeraldEntity.A_SWEEP) {
            armR.yRot = 0.0F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
