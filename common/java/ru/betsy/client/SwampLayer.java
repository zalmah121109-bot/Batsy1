package ru.betsy.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Геометрия второй, болотной формы. Имена частей те же, что у первой. */
public final class SwampLayer {
    private SwampLayer() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(4, 53).addBox(-3.5F, -3.0F, -2.5F, 7.0F, 3.0F, 5.0F)
                .texOffs(44, 62).addBox(-4.5F, -1.0F, -1.5F, 1.0F, 3.0F, 3.0F)
                .texOffs(44, 62).addBox(3.5F, -1.0F, -1.5F, 1.0F, 3.0F, 3.0F)
                .texOffs(114, 53).addBox(-1.0F, -8.0F, 0.5F, 2.0F, 5.0F, 2.0F)
                .texOffs(92, 69).addBox(-1.5F, -7.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(92, 69).addBox(-1.5F, -5.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(92, 69).addBox(-1.5F, -3.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(10, 28).addBox(-3.5F, -15.0F, -2.5F, 7.0F, 8.0F, 5.0F)
                .texOffs(44, 42).addBox(-5.5F, -17.0F, -3.0F, 11.0F, 2.0F, 7.0F)
                .texOffs(28, 53).addBox(-4.0F, -15.0F, 2.2F, 8.0F, 7.0F, 1.0F)
                .texOffs(46, 53).addBox(-1.0F, -15.0F, -4.0F, 2.0F, 7.0F, 1.0F)
                .texOffs(44, 74).addBox(-4.0F, -14.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(44, 74).addBox(1.0F, -14.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(44, 74).addBox(-4.0F, -12.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(44, 74).addBox(-4.0F, -10.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(44, 74).addBox(1.0F, -10.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(0, 62).addBox(-4.6F, -14.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(0, 62).addBox(3.6F, -14.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(0, 62).addBox(-4.6F, -12.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(0, 62).addBox(3.6F, -12.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(0, 62).addBox(-4.6F, -10.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(0, 62).addBox(3.6F, -10.6F, -3.6F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.34F, 0.0F, 0.0F));
        PartDefinition key = body.addOrReplaceChild("key", CubeListBuilder.create()
                .texOffs(0, 69).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(10, 69).addBox(-3.5F, -2.5F, 4.0F, 7.0F, 5.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, -11.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition coil = body.addOrReplaceChild("coil", CubeListBuilder.create()
                .texOffs(14, 62).addBox(0.0F, 0.0F, 0.0F, 1.0F, 7.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(-2.0F, -7.0F, -1.0F, 0.3F, 0.0F, 0.3F));
        PartDefinition coil2 = body.addOrReplaceChild("coil2", CubeListBuilder.create()
                .texOffs(14, 62).addBox(0.0F, 0.0F, 0.0F, 1.0F, 7.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(2.0F, -7.0F, -1.0F, -0.2F, 0.6F, -0.3F));
        PartDefinition neckb = body.addOrReplaceChild("neckb", CubeListBuilder.create()
                .texOffs(92, 28).addBox(-1.0F, -9.0F, -0.5F, 2.0F, 10.0F, 2.0F)
                .texOffs(52, 74).addBox(-1.5F, -1.6F, 0.7F, 3.0F, 1.0F, 1.0F)
                .texOffs(52, 74).addBox(-1.5F, -3.5F, 0.7F, 3.0F, 1.0F, 1.0F)
                .texOffs(52, 74).addBox(-1.5F, -5.4F, 0.7F, 3.0F, 1.0F, 1.0F)
                .texOffs(52, 74).addBox(-1.5F, -7.3F, 0.7F, 3.0F, 1.0F, 1.0F)
                .texOffs(52, 74).addBox(-1.5F, -9.2F, 0.7F, 3.0F, 1.0F, 1.0F)
                .texOffs(120, 28).addBox(-1.8F, -9.0F, -1.0F, 1.0F, 10.0F, 1.0F)
                .texOffs(120, 28).addBox(0.8F, -9.0F, -1.0F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -16.0F, -1.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(98, 0).addBox(-3.0F, -9.0F, -4.0F, 6.0F, 9.0F, 6.0F)
                .texOffs(24, 69).addBox(-2.5F, -10.0F, -3.0F, 5.0F, 1.0F, 4.0F)
                .texOffs(52, 53).addBox(-3.5F, -7.0F, -1.5F, 1.0F, 5.0F, 3.0F)
                .texOffs(52, 53).addBox(2.5F, -7.0F, -1.5F, 1.0F, 5.0F, 3.0F)
                .texOffs(52, 62).addBox(-2.5F, -0.2F, -3.9F, 5.0F, 2.0F, 4.0F)
                .texOffs(38, 74).addBox(-3.0F, -7.0F, -4.06F, 3.0F, 3.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, -24.0F, -3.0F, -0.28F, 0.0F, 0.0F));
        head.addOrReplaceChild("hole", CubeListBuilder.create()
                .texOffs(108, 120).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 0.0F, BetsyModel.FLAT), PartPose.offset(-1.5F, -5.5F, -4.1F));
        head.addOrReplaceChild("lens", CubeListBuilder.create()
                .texOffs(114, 120).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 0.0F, BetsyModel.FLAT), PartPose.offset(-1.5F, -5.5F, -4.1F));
        head.addOrReplaceChild("pupil", CubeListBuilder.create()
                .texOffs(120, 120).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, java.util.EnumSet.of(net.minecraft.core.Direction.NORTH)), PartPose.offset(-1.5F, -5.5F, -4.14F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(12, 42).addBox(-2.0F, 0.5F, -2.2F, 4.0F, 8.0F, 2.0F)
                .texOffs(60, 53).addBox(-2.5F, 9.0F, -5.5F, 5.0F, 2.0F, 6.0F)
                .texOffs(70, 62).addBox(-2.5F, 7.2F, -5.3F, 5.0F, 2.0F, 4.0F)
                .texOffs(0, 28).addBox(-2.7F, 1.0F, -4.6F, 0.0F, 9.0F, 5.0F, BetsyModel.SHEET)
                .texOffs(0, 28).addBox(2.7F, 1.0F, -4.6F, 0.0F, 9.0F, 5.0F, BetsyModel.SHEET)
                .texOffs(80, 42).addBox(-1.0F, 8.0F, -5.7F, 2.0F, 9.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, -1.5F, 1.0F, 0.3F, 0.0F, 0.06F));
        PartDefinition weedh = head.addOrReplaceChild("weedh", CubeListBuilder.create()
                .texOffs(16, 62).addBox(1.0F, 0.0F, 0.0F, 2.0F, 7.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, -9.6F, -4.2F, -0.04F, 0.0F, 0.0F));
        PartDefinition weedj = jaw.addOrReplaceChild("weedj", CubeListBuilder.create()
                .texOffs(84, 42).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 9.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, 10.8F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mand_l = jaw.addOrReplaceChild("mand_l", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mand_r = jaw.addOrReplaceChild("mand_r", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition mane = body.addOrReplaceChild("mane", CubeListBuilder.create()
                .texOffs(34, 28).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 13.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, -16.0F, 2.6F, 0.3F, 0.0F, 0.0F));
        PartDefinition mane2 = body.addOrReplaceChild("mane2", CubeListBuilder.create()
                .texOffs(96, 42).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 9.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, -15.5F, 3.4F, 0.62F, 0.0F, 0.0F));
        PartDefinition drip = body.addOrReplaceChild("drip", CubeListBuilder.create()
                .texOffs(116, 42).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 9.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, -8.0F, -2.6F, -0.1F, 0.0F, 0.0F));
        PartDefinition spines = body.addOrReplaceChild("spines", CubeListBuilder.create()
                .texOffs(104, 69).addBox(-0.5F, -16.4F, 3.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(42, 69).addBox(-0.5F, -14.0F, 3.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(42, 69).addBox(-0.5F, -9.0F, 3.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(104, 69).addBox(-0.5F, -6.6F, 3.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(104, 69).addBox(-0.5F, -4.4F, 3.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ear_l = head.addOrReplaceChild("ear_l", CubeListBuilder.create()
                .texOffs(52, 69).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 2.0F)
                .texOffs(42, 0).addBox(-5.0F, -17.0F, 0.5F, 14.0F, 17.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(88, 62).addBox(-2.0F, -6.0F, -0.6F, 4.0F, 6.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(2.6F, -7.0F, 0.0F, -0.15F, -0.3F, 0.95F));
        PartDefinition ear_r = head.addOrReplaceChild("ear_r", CubeListBuilder.create()
                .texOffs(52, 69).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 2.0F)
                .texOffs(70, 0).addBox(-9.0F, -17.0F, 0.5F, 14.0F, 17.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(88, 62).addBox(-2.0F, -6.0F, -0.6F, 4.0F, 6.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(-2.6F, -7.0F, 0.0F, 0.1F, 0.35F, -1.25F));
        PartDefinition arm_l = body.addOrReplaceChild("arm_l", CubeListBuilder.create()
                .texOffs(82, 53).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 3.0F, 5.0F)
                .texOffs(112, 69).addBox(-1.5F, -3.2F, -1.5F, 3.0F, 1.0F, 3.0F)
                .texOffs(100, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(0, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(6.0F, -14.0F, 0.0F, -0.2F, 0.5F, -0.2F));
        PartDefinition web_l = arm_l.addOrReplaceChild("web_l", CubeListBuilder.create()
                .texOffs(7, 7).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 4.0F, BetsyModel.SHEET)
                .texOffs(24, 42).addBox(-0.5F, -0.5F, 0.5F, 1.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition web2_l = web_l.addOrReplaceChild("web2_l", CubeListBuilder.create()
                .texOffs(3, 7).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 4.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        web2_l.addOrReplaceChild("web3_l", CubeListBuilder.create()
                .texOffs(0, 8).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 3.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l", CubeListBuilder.create()
                .texOffs(8, 74).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(0, 42).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(20, 62).addBox(-2.0F, 2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(62, 69).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.45F, 0.0F, 0.05F));
        PartDefinition webf_l = fore_l.addOrReplaceChild("webf_l", CubeListBuilder.create()
                .texOffs(28, 6).addBox(0.0F, -3.0F, 0.0F, 0.0F, 14.0F, 4.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition webf2_l = webf_l.addOrReplaceChild("webf2_l", CubeListBuilder.create()
                .texOffs(25, 7).addBox(0.0F, -3.0F, 0.0F, 0.0F, 14.0F, 3.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        webf2_l.addOrReplaceChild("webf3_l", CubeListBuilder.create()
                .texOffs(22, 7).addBox(0.0F, -3.0F, 0.0F, 0.0F, 14.0F, 3.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition hand_l = fore_l.addOrReplaceChild("hand_l", CubeListBuilder.create()
                .texOffs(16, 74).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.15F, 0.0F, 0.0F));
        PartDefinition fing0_l = hand_l.addOrReplaceChild("fing0_l", CubeListBuilder.create()
                .texOffs(26, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 1.8F, -0.6F, -0.2F, 0.0F, 0.16F));
        PartDefinition claw0_l = fing0_l.addOrReplaceChild("claw0_l", CubeListBuilder.create()
                .texOffs(70, 69).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(96, 62).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing1_l = hand_l.addOrReplaceChild("fing1_l", CubeListBuilder.create()
                .texOffs(26, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, -0.8F, -0.25F, 0.0F, 0.0F));
        PartDefinition claw1_l = fing1_l.addOrReplaceChild("claw1_l", CubeListBuilder.create()
                .texOffs(70, 69).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(96, 62).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition fing2_l = hand_l.addOrReplaceChild("fing2_l", CubeListBuilder.create()
                .texOffs(26, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 1.8F, -0.6F, -0.2F, 0.0F, -0.16F));
        PartDefinition claw2_l = fing2_l.addOrReplaceChild("claw2_l", CubeListBuilder.create()
                .texOffs(70, 69).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(96, 62).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing3_l = hand_l.addOrReplaceChild("fing3_l", CubeListBuilder.create()
                .texOffs(26, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, 0.8F, 0.45F, 0.0F, 0.0F));
        PartDefinition claw3_l = fing3_l.addOrReplaceChild("claw3_l", CubeListBuilder.create()
                .texOffs(70, 69).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(96, 62).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, -0.72F, 0.0F, 0.0F));
        PartDefinition leg_l = root.addOrReplaceChild("leg_l", CubeListBuilder.create()
                .texOffs(58, 28).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 9.0F, 4.0F)
                .texOffs(100, 53).addBox(-2.0F, 1.0F, -2.5F, 4.0F, 5.0F, 3.0F)
                .texOffs(30, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(2.6F, 0.7F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition shin_l = leg_l.addOrReplaceChild("shin_l", CubeListBuilder.create()
                .texOffs(72, 69).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(112, 28).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F)
                .texOffs(0, 53).addBox(-0.5F, 1.0F, 0.8F, 1.0F, 8.0F, 1.0F)
                .texOffs(98, 62).addBox(-1.5F, 7.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition foot_l = shin_l.addOrReplaceChild("foot_l", CubeListBuilder.create()
                .texOffs(110, 62).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(82, 69).addBox(-2.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(82, 69).addBox(-0.5F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(82, 69).addBox(1.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition arm_r = body.addOrReplaceChild("arm_r", CubeListBuilder.create()
                .texOffs(82, 53).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 3.0F, 5.0F)
                .texOffs(112, 69).addBox(-1.5F, -3.2F, -1.5F, 3.0F, 1.0F, 3.0F)
                .texOffs(100, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(0, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-6.0F, -14.0F, 0.0F, -0.2F, -0.5F, 0.2F));
        PartDefinition web_r = arm_r.addOrReplaceChild("web_r", CubeListBuilder.create()
                .texOffs(7, 7).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 4.0F, BetsyModel.SHEET)
                .texOffs(24, 42).addBox(-0.5F, -0.5F, 0.5F, 1.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition web2_r = web_r.addOrReplaceChild("web2_r", CubeListBuilder.create()
                .texOffs(3, 7).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 4.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        web2_r.addOrReplaceChild("web3_r", CubeListBuilder.create()
                .texOffs(0, 8).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 3.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition fore_r = arm_r.addOrReplaceChild("fore_r", CubeListBuilder.create()
                .texOffs(8, 74).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(116, 28).addBox(-0.5F, 1.0F, -0.5F, 1.0F, 11.0F, 1.0F)
                .texOffs(0, 53).addBox(-1.7F, 2.0F, 0.4F, 1.0F, 8.0F, 1.0F)
                .texOffs(0, 53).addBox(0.7F, 2.0F, 0.4F, 1.0F, 8.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.45F, 0.0F, -0.05F));
        PartDefinition hand_r = fore_r.addOrReplaceChild("hand_r", CubeListBuilder.create()
                .texOffs(16, 74).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.15F, 0.0F, 0.0F));
        PartDefinition fing0_r = hand_r.addOrReplaceChild("fing0_r", CubeListBuilder.create()
                .texOffs(26, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 1.8F, -0.6F, -0.2F, 0.0F, 0.16F));
        PartDefinition claw0_r = fing0_r.addOrReplaceChild("claw0_r", CubeListBuilder.create()
                .texOffs(70, 69).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(96, 62).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing1_r = hand_r.addOrReplaceChild("fing1_r", CubeListBuilder.create()
                .texOffs(26, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, -0.8F, -0.25F, 0.0F, 0.0F));
        PartDefinition claw1_r = fing1_r.addOrReplaceChild("claw1_r", CubeListBuilder.create()
                .texOffs(70, 69).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(96, 62).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition fing2_r = hand_r.addOrReplaceChild("fing2_r", CubeListBuilder.create()
                .texOffs(26, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 1.8F, -0.6F, -0.2F, 0.0F, -0.16F));
        PartDefinition claw2_r = fing2_r.addOrReplaceChild("claw2_r", CubeListBuilder.create()
                .texOffs(70, 69).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, BetsyModel.FLAT)
                .texOffs(96, 62).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition leg_r = root.addOrReplaceChild("leg_r", CubeListBuilder.create()
                .texOffs(58, 28).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 9.0F, 4.0F)
                .texOffs(100, 53).addBox(-2.0F, 1.0F, -2.5F, 4.0F, 5.0F, 3.0F)
                .texOffs(30, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-2.6F, 0.7F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition shin_r = leg_r.addOrReplaceChild("shin_r", CubeListBuilder.create()
                .texOffs(72, 69).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(72, 28).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(36, 62).addBox(-1.0F, 2.0F, 0.5F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition foot_r = shin_r.addOrReplaceChild("foot_r", CubeListBuilder.create()
                .texOffs(110, 62).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(82, 69).addBox(-2.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(82, 69).addBox(-0.5F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(82, 69).addBox(1.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition weedl = arm_l.addOrReplaceChild("weedl", CubeListBuilder.create()
                .texOffs(84, 28).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 13.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, 2.0F, -1.7F, 0.1F, 0.0F, 0.0F));
        PartDefinition weedr = arm_r.addOrReplaceChild("weedr", CubeListBuilder.create()
                .texOffs(84, 28).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 13.0F, 0.0F, BetsyModel.FLAT),
                PartPose.offsetAndRotation(0.0F, 2.0F, -1.7F, 0.1F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
