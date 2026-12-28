package ru.betsy.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Третья форма: обшивка сорвана, виден механизм. Меняет только часть деталей первой формы. */
public final class WreckLayer {
    private WreckLayer() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = BetsyModel.mesh();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 51).addBox(-3.5F, -3.0F, -2.5F, 7.0F, 3.0F, 5.0F)
                .texOffs(112, 60).addBox(3.5F, -1.0F, -1.5F, 1.0F, 3.0F, 3.0F)
                .texOffs(14, 60).addBox(-1.0F, -8.0F, 0.5F, 2.0F, 5.0F, 2.0F)
                .texOffs(14, 60).addBox(-1.0F, -13.0F, 0.9F, 2.0F, 5.0F, 2.0F)
                .texOffs(14, 60).addBox(-1.0F, -17.0F, 0.9F, 2.0F, 4.0F, 2.0F)
                .texOffs(0, 74).addBox(-1.5F, -7.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(0, 74).addBox(-1.5F, -5.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(0, 74).addBox(-1.5F, -3.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(0, 92).addBox(-5.5F, -16.4F, -0.5F, 11.0F, 1.0F, 1.0F)
                .texOffs(0, 92).addBox(-5.5F, -14.8F, -0.2F, 11.0F, 1.0F, 1.0F)
                .texOffs(0, 80).addBox(-2.0F, -13.2F, -1.8F, 4.0F, 5.0F, 3.0F)
                .texOffs(18, 80).addBox(-4.6F, -9.6F, 0.8F, 7.0F, 7.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(18, 80).addBox(-1.0F, -16.0F, 0.6F, 7.0F, 7.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(106, 80).addBox(-3.0F, -8.4F, -1.6F, 6.0F, 10.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.34F, 0.0F, 0.0F));
        PartDefinition key = body.addOrReplaceChild("key", CubeListBuilder.create()
                .texOffs(30, 68).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(40, 68).addBox(-3.5F, -2.5F, 4.0F, 7.0F, 5.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, -11.0F, 2.6F, -0.35F, 0.3F, 0.0F));
        PartDefinition rib0 = body.addOrReplaceChild("rib0", CubeListBuilder.create()
                .texOffs(92, 80).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(2.6F, -13.8F, 1.8F, 0.05F, -0.45F, 0.0F));
        PartDefinition rib0b = rib0.addOrReplaceChild("rib0b", CubeListBuilder.create()
                .texOffs(92, 88).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -5.6F, 0.1F, 1.35F, 0.0F));
        PartDefinition rib1 = body.addOrReplaceChild("rib1", CubeListBuilder.create()
                .texOffs(92, 80).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(2.6F, -11.4F, 1.8F, 0.1F, -0.7F, 0.0F));
        PartDefinition rib1b = rib1.addOrReplaceChild("rib1b", CubeListBuilder.create()
                .texOffs(92, 88).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.2F, 0.35F, 0.0F));
        PartDefinition rib2 = body.addOrReplaceChild("rib2", CubeListBuilder.create()
                .texOffs(92, 80).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(2.6F, -9.0F, 1.8F, 0.3F, -0.45F, 0.0F));
        PartDefinition rib3 = body.addOrReplaceChild("rib3", CubeListBuilder.create()
                .texOffs(92, 80).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(-2.6F, -13.8F, 1.8F, 0.05F, 0.4F, 0.0F));
        PartDefinition rib3b = rib3.addOrReplaceChild("rib3b", CubeListBuilder.create()
                .texOffs(92, 88).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -5.6F, 0.05F, -1.35F, 0.0F));
        PartDefinition rib4 = body.addOrReplaceChild("rib4", CubeListBuilder.create()
                .texOffs(92, 88).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(-2.6F, -11.4F, 1.8F, 0.2F, 0.7F, 0.0F));
        PartDefinition rib5 = body.addOrReplaceChild("rib5", CubeListBuilder.create()
                .texOffs(92, 80).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(-2.6F, -9.0F, 1.8F, 0.05F, 0.45F, 0.0F));
        PartDefinition plate0 = body.addOrReplaceChild("plate0", CubeListBuilder.create()
                .texOffs(54, 80).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(-3.6F, -15.0F, -3.4F, -0.5F, 0.35F, 0.25F));
        PartDefinition plate1 = body.addOrReplaceChild("plate1", CubeListBuilder.create()
                .texOffs(54, 80).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(2.6F, -15.2F, 3.0F, 0.4F, -0.2F, -0.3F));
        PartDefinition spring = body.addOrReplaceChild("spring", CubeListBuilder.create()
                .texOffs(84, 80).addBox(-1.5F, -8.0F, 0.0F, 3.0F, 8.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(3.4F, -15.6F, 1.0F, -0.3F, 0.4F, 0.55F));
        PartDefinition cable0 = body.addOrReplaceChild("cable0", CubeListBuilder.create()
                .texOffs(34, 80).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, -1.0F, 2.0F, 0.2F, 0.0F, 0.15F));
        PartDefinition cable0b = cable0.addOrReplaceChild("cable0b", CubeListBuilder.create()
                .texOffs(34, 80).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 4.8F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition cable0c = cable0b.addOrReplaceChild("cable0c", CubeListBuilder.create()
                .texOffs(34, 88).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 4.8F, 0.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition cable1 = body.addOrReplaceChild("cable1", CubeListBuilder.create()
                .texOffs(34, 80).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(1.6F, -1.0F, 2.2F, 0.35F, 0.0F, -0.1F));
        PartDefinition cable1b = cable1.addOrReplaceChild("cable1b", CubeListBuilder.create()
                .texOffs(34, 88).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 4.8F, 0.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition head = body.getChild("head");
        PartDefinition ear_r = head.addOrReplaceChild("ear_r", CubeListBuilder.create()
                .texOffs(82, 68).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 2.0F)
                .texOffs(66, 80).addBox(-5.0F, -6.0F, 0.6F, 8.0F, 6.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(86, 28).addBox(-0.5F, -11.0F, 0.0F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(-3.0F, -9.0F, -1.0F, 0.15F, 0.25F, -0.7F));
        PartDefinition strut0 = ear_r.addOrReplaceChild("strut0", CubeListBuilder.create()
                .texOffs(86, 28).addBox(-0.5F, -9.0F, 0.0F, 1.0F, 9.0F, 1.0F),
                PartPose.offsetAndRotation(-1.0F, -1.0F, 0.0F, 0.0F, 0.0F, -0.55F));
        PartDefinition strut1 = ear_r.addOrReplaceChild("strut1", CubeListBuilder.create()
                .texOffs(86, 28).addBox(-0.5F, -6.0F, 0.0F, 1.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(1.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.5F));
        PartDefinition inside = head.addOrReplaceChild("inside", CubeListBuilder.create()
                .texOffs(40, 80).addBox(-1.0F, -9.6F, -2.6F, 3.0F, 3.0F, 3.0F)
                .texOffs(18, 80).addBox(-2.6F, -11.6F, -0.6F, 7.0F, 7.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(14, 60).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition eye0 = head.addOrReplaceChild("eye0", CubeListBuilder.create()
                .texOffs(34, 80).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(2.4F, -7.6F, -4.6F, 0.05F, 0.0F, -0.35F));
        PartDefinition eye1 = eye0.addOrReplaceChild("eye1", CubeListBuilder.create()
                .texOffs(40, 88).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 4.8F, 0.0F, 0.2F, 0.4F, 0.2F));
        PartDefinition jaw = head.getChild("jaw");
        PartDefinition mand_l = jaw.addOrReplaceChild("mand_l", CubeListBuilder.create()
                .texOffs(66, 74).addBox(-1.5F, -0.5F, -2.0F, 3.0F, 2.0F, 2.0F)
                .texOffs(92, 88).addBox(-0.5F, 0.0F, -5.5F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(3.0F, 0.0F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition arm_l = body.getChild("arm_l");
        PartDefinition bone0 = arm_l.addOrReplaceChild("bone0", CubeListBuilder.create()
                .texOffs(90, 28).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l", CubeListBuilder.create()
                .texOffs(58, 74).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(90, 28).addBox(-0.5F, 1.0F, -0.5F, 1.0F, 11.0F, 1.0F)
                .texOffs(12, 51).addBox(-1.7F, 2.0F, 0.4F, 1.0F, 8.0F, 1.0F)
                .texOffs(88, 60).addBox(-2.0F, 2.0F, -2.0F, 4.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.45F, 0.0F, 0.05F));
        PartDefinition plate2 = fore_l.addOrReplaceChild("plate2", CubeListBuilder.create()
                .texOffs(54, 80).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(1.4F, 5.0F, -0.8F, -0.3F, 1.2F, -0.45F));
        PartDefinition arm_r = body.getChild("arm_r");
        PartDefinition bone1 = arm_r.addOrReplaceChild("bone1", CubeListBuilder.create()
                .texOffs(90, 28).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leg_l = root.addOrReplaceChild("leg_l", CubeListBuilder.create()
                .texOffs(90, 28).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F)
                .texOffs(12, 51).addBox(-1.6F, 1.0F, 0.4F, 1.0F, 8.0F, 1.0F)
                .texOffs(0, 60).addBox(-2.0F, 1.0F, -2.5F, 4.0F, 5.0F, 3.0F)
                .texOffs(80, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(2.6F, 0.7F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition leg_r = root.getChild("leg_r");
        PartDefinition bone2 = leg_r.addOrReplaceChild("bone2", CubeListBuilder.create()
                .texOffs(90, 28).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
