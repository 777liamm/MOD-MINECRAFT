package com.heavenhell.client.model;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.visit.VisitorKind;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.NoSuchElementException;

/** Jugador con piezas propias: la capa, la trenza, la cola y la aureola se mueven solas. */
public class VisitorModel extends PlayerModel<VisitorEntity> {

    private final ModelPart cape;
    private final ModelPart braid;
    private final ModelPart tail;
    private final ModelPart halo;

    public VisitorModel(ModelPart root) {
        super(root, false);
        ModelPart torso = root.getChild("body");
        ModelPart skull = root.getChild("head");
        this.cape = find(torso, "cape", "tails", "coat_back", "veil");
        this.braid = find(torso, "braid");
        this.tail = find(torso, "tail");
        this.halo = find(skull, "halo");
    }

    public static ModelLayerLocation layer(VisitorKind kind) {
        return new ModelLayerLocation(new ResourceLocation(HeavenHellMod.MODID, "visitor_" + kind.id()), "main");
    }

    private static ModelPart find(ModelPart parent, String... names) {
        for (String name : names) {
            try {
                return parent.getChild(name);
            } catch (NoSuchElementException ignored) {
                // este Visitante no tiene esa pieza
            }
        }
        return null;
    }

    @Override
    public void setupAnim(VisitorEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        float walk = Math.min(1.0F, limbSwingAmount);
        float breeze = Mth.sin(age * 0.07F) * 0.03F;
        if (cape != null) {
            cape.xRot = cape.getInitialPose().xRot + walk * 0.55F + breeze;
        }
        if (braid != null) {
            braid.xRot = braid.getInitialPose().xRot + walk * 0.45F + breeze;
            braid.zRot = Mth.sin(age * 0.05F) * 0.04F;
        }
        if (tail != null) {
            tail.yRot = Mth.sin(age * 0.09F) * 0.35F;
        }
        if (halo != null) {
            halo.y = halo.getInitialPose().y + Mth.sin(age * 0.08F) * 0.5F;
        }
    }
}
