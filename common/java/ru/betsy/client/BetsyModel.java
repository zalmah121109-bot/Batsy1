package ru.betsy.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import ru.betsy.BetsyEntity;

public class BetsyModel extends HierarchicalModel<BetsyEntity> {
    private final ModelPart root, body, key, head, jaw, ear_l, ear_r, arm_l, web_l, fore_l, webf_l, hand_l, leg_l, shin_l, foot_l, arm_r, web_r, fore_r, hand_r, leg_r, shin_r, foot_r;

    public BetsyModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        key = root.getChild("body").getChild("key");
        head = root.getChild("body").getChild("head");
        jaw = root.getChild("body").getChild("head").getChild("jaw");
        ear_l = root.getChild("body").getChild("head").getChild("ear_l");
        ear_r = root.getChild("body").getChild("head").getChild("ear_r");
        arm_l = root.getChild("body").getChild("arm_l");
        web_l = root.getChild("body").getChild("arm_l").getChild("web_l");
        fore_l = root.getChild("body").getChild("arm_l").getChild("fore_l");
        webf_l = root.getChild("body").getChild("arm_l").getChild("fore_l").getChild("webf_l");
        hand_l = root.getChild("body").getChild("arm_l").getChild("fore_l").getChild("hand_l");
        leg_l = root.getChild("leg_l");
        shin_l = root.getChild("leg_l").getChild("shin_l");
        foot_l = root.getChild("leg_l").getChild("shin_l").getChild("foot_l");
        arm_r = root.getChild("body").getChild("arm_r");
        web_r = root.getChild("body").getChild("arm_r").getChild("web_r");
        fore_r = root.getChild("body").getChild("arm_r").getChild("fore_r");
        hand_r = root.getChild("body").getChild("arm_r").getChild("fore_r").getChild("hand_r");
        leg_r = root.getChild("leg_r");
        shin_r = root.getChild("leg_r").getChild("shin_r");
        foot_r = root.getChild("leg_r").getChild("shin_r").getChild("foot_r");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(94, 41).addBox(-3.5F, -3.0F, -2.5F, 7.0F, 3.0F, 5.0F)
                .texOffs(36, 58).addBox(-4.5F, -1.0F, -1.5F, 1.0F, 3.0F, 3.0F)
                .texOffs(36, 58).addBox(3.5F, -1.0F, -1.5F, 1.0F, 3.0F, 3.0F)
                .texOffs(96, 50).addBox(-1.0F, -8.0F, 0.5F, 2.0F, 5.0F, 2.0F)
                .texOffs(70, 65).addBox(-1.5F, -7.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(70, 65).addBox(-1.5F, -5.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(70, 65).addBox(-1.5F, -3.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(0, 28).addBox(-3.5F, -15.0F, -2.5F, 7.0F, 8.0F, 5.0F)
                .texOffs(0, 41).addBox(-5.5F, -17.0F, -3.0F, 11.0F, 2.0F, 7.0F)
                .texOffs(0, 50).addBox(-4.0F, -15.0F, 2.2F, 8.0F, 7.0F, 1.0F)
                .texOffs(18, 50).addBox(-1.0F, -15.0F, -4.0F, 2.0F, 7.0F, 1.0F)
                .texOffs(44, 70).addBox(-4.0F, -14.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(44, 70).addBox(1.0F, -14.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(44, 70).addBox(-4.0F, -12.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(44, 70).addBox(-4.0F, -10.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(44, 70).addBox(1.0F, -10.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(104, 50).addBox(-4.6F, -14.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(104, 50).addBox(3.6F, -14.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(104, 50).addBox(-4.6F, -12.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(104, 50).addBox(3.6F, -12.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(104, 50).addBox(-4.6F, -10.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(104, 50).addBox(3.6F, -10.6F, -3.6F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.34F, 0.0F, 0.0F));
        PartDefinition key = body.addOrReplaceChild("key", CubeListBuilder.create()
                .texOffs(118, 58).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(0, 65).addBox(-3.5F, -2.5F, 4.0F, 7.0F, 5.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -11.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition coil = body.addOrReplaceChild("coil", CubeListBuilder.create()
                .texOffs(118, 50).addBox(0.0F, 0.0F, 0.0F, 1.0F, 7.0F, 0.0F),
                PartPose.offsetAndRotation(-2.0F, -7.0F, -1.0F, 0.3F, 0.0F, 0.3F));
        PartDefinition coil2 = body.addOrReplaceChild("coil2", CubeListBuilder.create()
                .texOffs(118, 50).addBox(0.0F, 0.0F, 0.0F, 1.0F, 7.0F, 0.0F),
                PartPose.offsetAndRotation(2.0F, -7.0F, -1.0F, -0.2F, 0.6F, -0.3F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 58).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 4.0F, 3.0F)
                .texOffs(42, 0).addBox(-4.0F, -10.0F, -5.0F, 8.0F, 7.0F, 7.0F)
                .texOffs(44, 58).addBox(-3.0F, -11.0F, -4.0F, 6.0F, 1.0F, 5.0F)
                .texOffs(24, 50).addBox(-4.6F, -6.0F, -4.6F, 1.0F, 3.0F, 5.0F)
                .texOffs(24, 50).addBox(3.6F, -6.0F, -4.6F, 1.0F, 3.0F, 5.0F)
                .texOffs(14, 70).addBox(-1.0F, -9.4F, -6.0F, 2.0F, 2.0F, 1.0F)
                .texOffs(66, 58).addBox(-2.5F, -6.0F, -7.5F, 5.0F, 3.0F, 3.0F)
                .texOffs(82, 65).addBox(-1.5F, -9.0F, -7.6F, 3.0F, 4.0F, 0.0F)
                .texOffs(36, 41).addBox(-3.0F, -3.0F, -7.0F, 6.0F, 3.0F, 6.0F)
                .texOffs(20, 70).addBox(-3.8F, -8.7F, -5.15F, 3.0F, 3.0F, 0.0F)
                .texOffs(26, 70).addBox(0.8F, -8.7F, -5.15F, 3.0F, 3.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -16.0F, -2.0F, -0.28F, 0.0F, 0.0F));
        PartDefinition brow_l = head.addOrReplaceChild("brow_l", CubeListBuilder.create()
                .texOffs(32, 70).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(2.6F, -9.0F, -5.3F, 0.0F, 0.0F, -0.32F));
        PartDefinition brow_r = head.addOrReplaceChild("brow_r", CubeListBuilder.create()
                .texOffs(32, 70).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(-2.6F, -9.0F, -5.3F, 0.0F, 0.0F, 0.32F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(36, 50).addBox(-3.5F, 0.0F, -6.5F, 7.0F, 1.0F, 7.0F)
                .texOffs(14, 65).addBox(-2.0F, 1.0F, -6.0F, 4.0F, 1.0F, 4.0F)
                .texOffs(60, 41).addBox(-3.0F, -3.0F, -6.2F, 6.0F, 3.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, 0.0F, 0.42F, 0.0F, 0.1F));
        PartDefinition ear_l = head.addOrReplaceChild("ear_l", CubeListBuilder.create()
                .texOffs(30, 65).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 2.0F)
                .texOffs(72, 0).addBox(-5.0F, -15.0F, 0.5F, 12.0F, 14.0F, 0.0F)
                .texOffs(82, 58).addBox(-2.0F, -6.0F, -0.6F, 4.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(3.0F, -9.0F, -1.0F, -0.1F, -0.25F, 0.5F));
        PartDefinition ear_r = head.addOrReplaceChild("ear_r", CubeListBuilder.create()
                .texOffs(30, 65).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 2.0F)
                .texOffs(96, 0).addBox(-7.0F, -15.0F, 0.5F, 12.0F, 14.0F, 0.0F)
                .texOffs(82, 58).addBox(-2.0F, -6.0F, -0.6F, 4.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(-3.0F, -9.0F, -1.0F, 0.15F, 0.25F, -0.7F));
        PartDefinition fold_l = ear_l.addOrReplaceChild("fold_l", CubeListBuilder.create()
                .texOffs(84, 41).addBox(-2.0F, -9.0F, 0.0F, 3.0F, 9.0F, 0.0F),
                PartPose.offsetAndRotation(-4.0F, -1.0F, 0.5F, 0.0F, -0.9F, 0.12F));
        PartDefinition fold_r = ear_r.addOrReplaceChild("fold_r", CubeListBuilder.create()
                .texOffs(84, 41).addBox(-1.0F, -9.0F, 0.0F, 3.0F, 9.0F, 0.0F),
                PartPose.offsetAndRotation(4.0F, -1.0F, 0.5F, 0.0F, 0.9F, -0.12F));
        PartDefinition arm_l = body.addOrReplaceChild("arm_l", CubeListBuilder.create()
                .texOffs(64, 50).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 3.0F, 5.0F)
                .texOffs(88, 65).addBox(-1.5F, -3.2F, -1.5F, 3.0F, 1.0F, 3.0F)
                .texOffs(50, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(100, 65).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(6.0F, -14.0F, 0.0F, -0.2F, 0.5F, -0.2F));
        PartDefinition web_l = arm_l.addOrReplaceChild("web_l", CubeListBuilder.create()
                .texOffs(0, 0).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 11.0F)
                .texOffs(82, 28).addBox(-0.5F, -0.5F, 0.5F, 1.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l", CubeListBuilder.create()
                .texOffs(108, 65).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(70, 28).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(12, 58).addBox(-2.0F, 2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(40, 65).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.45F, 0.0F, 0.05F));
        PartDefinition webf_l = fore_l.addOrReplaceChild("webf_l", CubeListBuilder.create()
                .texOffs(22, 0).addBox(0.0F, -3.0F, 0.0F, 0.0F, 14.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition hand_l = fore_l.addOrReplaceChild("hand_l", CubeListBuilder.create()
                .texOffs(116, 65).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.15F, 0.0F, 0.0F));
        PartDefinition fing0_l = hand_l.addOrReplaceChild("fing0_l", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 1.8F, -0.6F, -0.2F, 0.0F, 0.16F));
        PartDefinition claw0_l = fing0_l.addOrReplaceChild("claw0_l", CubeListBuilder.create()
                .texOffs(4, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 4.0F, 0.0F)
                .texOffs(48, 65).addBox(0.0F, 0.0F, -0.5F, 0.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing1_l = hand_l.addOrReplaceChild("fing1_l", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, -0.8F, -0.25F, 0.0F, 0.0F));
        PartDefinition claw1_l = fing1_l.addOrReplaceChild("claw1_l", CubeListBuilder.create()
                .texOffs(4, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 4.0F, 0.0F)
                .texOffs(48, 65).addBox(0.0F, 0.0F, -0.5F, 0.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition fing2_l = hand_l.addOrReplaceChild("fing2_l", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 1.8F, -0.6F, -0.2F, 0.0F, -0.16F));
        PartDefinition claw2_l = fing2_l.addOrReplaceChild("claw2_l", CubeListBuilder.create()
                .texOffs(4, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 4.0F, 0.0F)
                .texOffs(48, 65).addBox(0.0F, 0.0F, -0.5F, 0.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing3_l = hand_l.addOrReplaceChild("fing3_l", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, 0.8F, 0.45F, 0.0F, 0.0F));
        PartDefinition claw3_l = fing3_l.addOrReplaceChild("claw3_l", CubeListBuilder.create()
                .texOffs(4, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 4.0F, 0.0F)
                .texOffs(48, 65).addBox(0.0F, 0.0F, -0.5F, 0.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, -0.72F, 0.0F, 0.0F));
        PartDefinition leg_l = root.addOrReplaceChild("leg_l", CubeListBuilder.create()
                .texOffs(24, 28).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 9.0F, 4.0F)
                .texOffs(82, 50).addBox(-2.0F, 1.0F, -2.5F, 4.0F, 5.0F, 3.0F)
                .texOffs(6, 70).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(2.6F, 0.7F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition shin_l = leg_l.addOrReplaceChild("shin_l", CubeListBuilder.create()
                .texOffs(50, 65).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(62, 28).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F)
                .texOffs(90, 41).addBox(-0.5F, 1.0F, 0.8F, 1.0F, 8.0F, 1.0F)
                .texOffs(90, 58).addBox(-1.5F, 7.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition foot_l = shin_l.addOrReplaceChild("foot_l", CubeListBuilder.create()
                .texOffs(102, 58).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(60, 65).addBox(-2.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(60, 65).addBox(-0.5F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(60, 65).addBox(1.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition arm_r = body.addOrReplaceChild("arm_r", CubeListBuilder.create()
                .texOffs(64, 50).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 3.0F, 5.0F)
                .texOffs(88, 65).addBox(-1.5F, -3.2F, -1.5F, 3.0F, 1.0F, 3.0F)
                .texOffs(50, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(100, 65).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-6.0F, -14.0F, 0.0F, -0.2F, -0.5F, 0.2F));
        PartDefinition web_r = arm_r.addOrReplaceChild("web_r", CubeListBuilder.create()
                .texOffs(0, 0).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 11.0F)
                .texOffs(82, 28).addBox(-0.5F, -0.5F, 0.5F, 1.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition fore_r = arm_r.addOrReplaceChild("fore_r", CubeListBuilder.create()
                .texOffs(108, 65).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(66, 28).addBox(-0.5F, 1.0F, -0.5F, 1.0F, 11.0F, 1.0F)
                .texOffs(90, 41).addBox(-1.7F, 2.0F, 0.4F, 1.0F, 8.0F, 1.0F)
                .texOffs(90, 41).addBox(0.7F, 2.0F, 0.4F, 1.0F, 8.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.45F, 0.0F, -0.05F));
        PartDefinition hand_r = fore_r.addOrReplaceChild("hand_r", CubeListBuilder.create()
                .texOffs(116, 65).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.15F, 0.0F, 0.0F));
        PartDefinition fing0_r = hand_r.addOrReplaceChild("fing0_r", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 1.8F, -0.6F, -0.2F, 0.0F, 0.16F));
        PartDefinition claw0_r = fing0_r.addOrReplaceChild("claw0_r", CubeListBuilder.create()
                .texOffs(4, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 4.0F, 0.0F)
                .texOffs(48, 65).addBox(0.0F, 0.0F, -0.5F, 0.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing1_r = hand_r.addOrReplaceChild("fing1_r", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, -0.8F, -0.25F, 0.0F, 0.0F));
        PartDefinition claw1_r = fing1_r.addOrReplaceChild("claw1_r", CubeListBuilder.create()
                .texOffs(4, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 4.0F, 0.0F)
                .texOffs(48, 65).addBox(0.0F, 0.0F, -0.5F, 0.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition fing2_r = hand_r.addOrReplaceChild("fing2_r", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 1.8F, -0.6F, -0.2F, 0.0F, -0.16F));
        PartDefinition claw2_r = fing2_r.addOrReplaceChild("claw2_r", CubeListBuilder.create()
                .texOffs(4, 70).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 4.0F, 0.0F)
                .texOffs(48, 65).addBox(0.0F, 0.0F, -0.5F, 0.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition leg_r = root.addOrReplaceChild("leg_r", CubeListBuilder.create()
                .texOffs(24, 28).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 9.0F, 4.0F)
                .texOffs(82, 50).addBox(-2.0F, 1.0F, -2.5F, 4.0F, 5.0F, 3.0F)
                .texOffs(6, 70).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-2.6F, 0.7F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition shin_r = leg_r.addOrReplaceChild("shin_r", CubeListBuilder.create()
                .texOffs(50, 65).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(38, 28).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(28, 58).addBox(-1.0F, 2.0F, 0.5F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition foot_r = shin_r.addOrReplaceChild("foot_r", CubeListBuilder.create()
                .texOffs(102, 58).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(60, 65).addBox(-2.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(60, 65).addBox(-0.5F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(60, 65).addBox(1.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BetsyEntity entity, float swing, float amount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = Mth.clamp(age - entity.tickCount, 0.0F, 1.0F);
        float hang = entity.pose(BetsyEntity.POSE_HANG, partial);
        float hide = entity.pose(BetsyEntity.POSE_HIDE, partial);
        float air = entity.pose(BetsyEntity.POSE_AIR, partial);
        float flap = entity.pose(BetsyEntity.POSE_FLAP, partial);
        float angry = entity.pose(BetsyEntity.POSE_ANGRY, partial);
        float spd = entity.pose(BetsyEntity.POSE_SPEED, partial);

        key.zRot = age * (entity.isAggressive() ? 0.35F : 0.06F);
        float ph = swing * 0.72F, fp = age * 0.449F, amt = Math.min(1.0F, amount);
        float hy = headYaw * Mth.DEG_TO_RAD, hp = headPitch * Mth.DEG_TO_RAD * 0.6F;
        // Резкий наклон головы раз в несколько секунд
        float beat = age % 90.0F, tilt = 0.0F;
        if (beat < 26.0F) tilt = ((int) (age / 90.0F) % 2 == 0 ? 0.55F : -0.55F) * Math.min(1.0F, Math.min(beat / 2.0F, (26.0F - beat) / 4.0F));

        // Стойка и шаг
        leg_l.xRot = -0.3F + Mth.sin(ph) * amt * 0.5F;
        leg_r.xRot = -0.3F - Mth.sin(ph) * amt * 0.75F;
        shin_l.xRot = 0.5F + Math.max(0.0F, Mth.cos(ph)) * amt * 0.6F;
        shin_r.xRot = 0.5F + Math.max(0.0F, -Mth.cos(ph)) * amt * 0.8F;
        foot_l.xRot = -0.2F - Mth.sin(ph) * amt * 0.25F;
        foot_r.xRot = -0.2F + Mth.sin(ph) * amt * 0.35F;
        root.y = Math.abs(Mth.sin(ph)) * amt * 0.9F;
        body.xRot = 0.34F + Mth.sin(age * 0.09F) * 0.03F + amt * 0.1F;
        body.yRot = Mth.sin(ph) * amt * 0.14F;
        body.zRot = Mth.cos(ph) * amt * 0.06F;
        arm_l.xRot = -0.2F - Mth.sin(ph) * amt * 0.45F + Mth.sin(age * 0.07F) * 0.03F;
        arm_r.xRot = -0.2F + Mth.sin(ph) * amt * 0.45F - Mth.sin(age * 0.07F) * 0.03F;
        arm_l.zRot = -0.34F - amt * 0.06F;
        arm_r.zRot = 0.34F + amt * 0.06F;
        head.xRot = -0.28F - amt * 0.1F + hp;
        head.yRot = hy;
        head.zRot = tilt;
        web_l.zScale = 0.45F;
        web_r.zScale = 0.45F;
        webf_l.zScale = 0.4F;

        // Тянет когти к жертве
        float reach = angry * (1.0F - air);
        jaw.xRot = Mth.lerp(reach, jaw.xRot, 0.95F + Mth.sin(age * 0.9F) * 0.2F);
        arm_l.xRot = Mth.lerp(reach, arm_l.xRot, -1.8F + Mth.sin(age * 0.5F) * 0.15F);
        arm_r.xRot = Mth.lerp(reach, arm_r.xRot, -1.5F - Mth.sin(age * 0.5F) * 0.15F);
        arm_l.yRot = Mth.lerp(reach, arm_l.yRot, 0.1F);
        arm_r.yRot = Mth.lerp(reach, arm_r.yRot, -0.1F);
        arm_l.zRot = Mth.lerp(reach, arm_l.zRot, -0.3F);
        arm_r.zRot = Mth.lerp(reach, arm_r.zRot, 0.3F);
        web_l.zScale = Mth.lerp(reach, web_l.zScale, 0.35F);
        web_r.zScale = Mth.lerp(reach, web_r.zScale, 0.35F);
        webf_l.zScale = Mth.lerp(reach, webf_l.zScale, 0.3F);
        fore_l.xRot = Mth.lerp(reach, fore_l.xRot, -0.35F + Mth.sin(age * 0.4F) * 0.12F);
        fore_r.xRot = Mth.lerp(reach, fore_r.xRot, -0.3F - Mth.sin(age * 0.43F) * 0.12F);
        body.xRot = Mth.lerp(reach, body.xRot, 0.5F + Mth.sin(age * 2.3F) * 0.012F);

        // Погоня: галоп на четвереньках
        float run = angry * (1.0F - air) * Mth.clamp((amt - 0.25F) * 2.5F, 0.0F, 1.0F);
        root.y = Mth.lerp(run, root.y, 9.6F + 0.9F * Mth.sin(ph) + 0.4F * Mth.cos(ph));
        root.z = Mth.lerp(run, root.z, 7.0F);
        body.xRot = Mth.lerp(run, body.xRot, 1.45F + 0.06F * Mth.sin(ph) + 0.05F * Mth.cos(ph));
        body.yRot = Mth.lerp(run, body.yRot, 0.0F);
        body.zRot = Mth.lerp(run, body.zRot, 0.0F);
        head.xRot = Mth.lerp(run, head.xRot, -1.27F - 0.06F * Mth.sin(ph) - 0.05F * Mth.cos(ph) + hp);
        head.zRot = Mth.lerp(run, head.zRot, 0.0F);
        jaw.xRot = Mth.lerp(run, jaw.xRot, 0.85F + 0.25F * Mth.sin(ph));
        ear_l.xRot = Mth.lerp(run, ear_l.xRot, -0.95F - Mth.sin(ph) * 0.12F);
        ear_r.xRot = Mth.lerp(run, ear_r.xRot, -0.8F - Mth.sin(ph) * 0.12F);
        ear_l.zRot = Mth.lerp(run, ear_l.zRot, 0.35F);
        ear_r.zRot = Mth.lerp(run, ear_r.zRot, -0.45F);
        arm_l.xRot = Mth.lerp(run, arm_l.xRot, -0.701F + 0.16F * Mth.sin(ph) - 0.205F * Mth.cos(ph) - 0.087F * Mth.sin(ph * 2.0F) - 0.095F * Mth.cos(ph * 2.0F));
        arm_l.yRot = Mth.lerp(run, arm_l.yRot, 0.084F - 0.981F * Mth.sin(ph) - 0.628F * Mth.cos(ph) + 0.251F * Mth.sin(ph * 2.0F) - 0.048F * Mth.cos(ph * 2.0F));
        arm_l.zRot = Mth.lerp(run, arm_l.zRot, -1.496F + 0.321F * Mth.sin(ph) + 0.403F * Mth.cos(ph) + 0.043F * Mth.sin(ph * 2.0F) - 0.012F * Mth.cos(ph * 2.0F));
        fore_l.xRot = Mth.lerp(run, fore_l.xRot, -2.045F + 1.342F * Mth.sin(ph) - 0.125F * Mth.cos(ph) - 0.16F * Mth.sin(ph * 2.0F) + 0.167F * Mth.cos(ph * 2.0F));
        fore_l.zRot = Mth.lerp(run, fore_l.zRot, 1.656F + 0.741F * Mth.sin(ph) + 0.312F * Mth.cos(ph) - 0.024F * Mth.sin(ph * 2.0F) + 0.102F * Mth.cos(ph * 2.0F));
        hand_l.xRot = Mth.lerp(run, hand_l.xRot, -0.802F - 0.408F * Mth.sin(ph) + 0.891F * Mth.cos(ph) - 0.141F * Mth.sin(ph * 2.0F) - 0.285F * Mth.cos(ph * 2.0F));
        leg_l.xRot = Mth.lerp(run, leg_l.xRot, -0.881F - 0.393F * Mth.sin(ph) + 0.707F * Mth.cos(ph) + 0.065F * Mth.sin(ph * 2.0F) + 0.041F * Mth.cos(ph * 2.0F));
        leg_l.yRot = Mth.lerp(run, leg_l.yRot, -0.493F - 0.095F * Mth.sin(ph) + 0.389F * Mth.cos(ph) - 0.157F * Mth.sin(ph * 2.0F) - 0.092F * Mth.cos(ph * 2.0F));
        leg_l.zRot = Mth.lerp(run, leg_l.zRot, -0.466F - 0.136F * Mth.sin(ph) - 0.48F * Mth.cos(ph) - 0.264F * Mth.sin(ph * 2.0F) + 0.136F * Mth.cos(ph * 2.0F));
        shin_l.xRot = Mth.lerp(run, shin_l.xRot, 1.994F + 0.346F * Mth.sin(ph) + 0.072F * Mth.cos(ph) + 0.176F * Mth.sin(ph * 2.0F) - 0.155F * Mth.cos(ph * 2.0F));
        foot_l.xRot = Mth.lerp(run, foot_l.xRot, -0.793F + 0.255F * Mth.sin(ph) - 0.365F * Mth.cos(ph) + 0.117F * Mth.sin(ph * 2.0F) + 0.124F * Mth.cos(ph * 2.0F));
        arm_r.xRot = Mth.lerp(run, arm_r.xRot, -0.701F - 0.098F * Mth.sin(ph) - 0.241F * Mth.cos(ph) - 0.038F * Mth.sin(ph * 2.0F) + 0.123F * Mth.cos(ph * 2.0F));
        arm_r.yRot = Mth.lerp(run, arm_r.yRot, -0.084F + 1.033F * Mth.sin(ph) - 0.539F * Mth.cos(ph) + 0.168F * Mth.sin(ph * 2.0F) + 0.192F * Mth.cos(ph * 2.0F));
        arm_r.zRot = Mth.lerp(run, arm_r.zRot, 1.496F - 0.51F * Mth.sin(ph) + 0.078F * Mth.cos(ph) + 0.032F * Mth.sin(ph * 2.0F) + 0.031F * Mth.cos(ph * 2.0F));
        fore_r.xRot = Mth.lerp(run, fore_r.xRot, -2.045F + 0.559F * Mth.sin(ph) - 1.226F * Mth.cos(ph) + 0.225F * Mth.sin(ph * 2.0F) + 0.054F * Mth.cos(ph * 2.0F));
        fore_r.zRot = Mth.lerp(run, fore_r.zRot, -1.656F - 0.64F * Mth.sin(ph) + 0.487F * Mth.cos(ph) - 0.1F * Mth.sin(ph * 2.0F) + 0.03F * Mth.cos(ph * 2.0F));
        hand_r.xRot = Mth.lerp(run, hand_r.xRot, -0.802F + 0.57F * Mth.sin(ph) + 0.797F * Mth.cos(ph) - 0.175F * Mth.sin(ph * 2.0F) + 0.266F * Mth.cos(ph * 2.0F));
        leg_r.xRot = Mth.lerp(run, leg_r.xRot, -0.881F + 0.304F * Mth.sin(ph) + 0.749F * Mth.cos(ph) + 0.026F * Mth.sin(ph * 2.0F) - 0.072F * Mth.cos(ph * 2.0F));
        leg_r.yRot = Mth.lerp(run, leg_r.yRot, 0.493F - 0.244F * Mth.sin(ph) - 0.318F * Mth.cos(ph) + 0.057F * Mth.sin(ph * 2.0F) - 0.173F * Mth.cos(ph * 2.0F));
        leg_r.zRot = Mth.lerp(run, leg_r.zRot, 0.466F + 0.459F * Mth.sin(ph) + 0.195F * Mth.cos(ph) - 0.189F * Mth.sin(ph * 2.0F) - 0.229F * Mth.cos(ph * 2.0F));
        shin_r.xRot = Mth.lerp(run, shin_r.xRot, 1.994F + 0.273F * Mth.sin(ph) - 0.224F * Mth.cos(ph) - 0.189F * Mth.sin(ph * 2.0F) - 0.139F * Mth.cos(ph * 2.0F));
        foot_r.xRot = Mth.lerp(run, foot_r.xRot, -0.793F - 0.124F * Mth.sin(ph) - 0.428F * Mth.cos(ph) + 0.096F * Mth.sin(ph * 2.0F) - 0.141F * Mth.cos(ph * 2.0F));
        web_l.zScale = Mth.lerp(run, web_l.zScale, 0.42F);
        web_r.zScale = Mth.lerp(run, web_r.zScale, 0.42F);
        webf_l.zScale = Mth.lerp(run, webf_l.zScale, 0.35F);

        // Прыжок и полёт: ложится на крыло, чем быстрее, тем ниже к горизонту
        web_l.zScale = Mth.lerp(air, web_l.zScale, 1.0F);
        web_r.zScale = Mth.lerp(air, web_r.zScale, 1.0F);
        webf_l.zScale = Mth.lerp(air, webf_l.zScale, 1.0F);
        root.y = Mth.lerp(air, root.y, 0.0F - Mth.cos(fp) * 2.4F * flap);
        body.xRot = Mth.lerp(air, body.xRot, 0.35F + spd * 0.85F + Mth.sin(fp) * 0.06F * flap);
        body.yRot = Mth.lerp(air, body.yRot, 0.0F);
        body.zRot = Mth.lerp(air, body.zRot, Mth.sin(age * 0.11F) * 0.09F * flap);
        head.xRot = Mth.lerp(air, head.xRot, -0.2F - spd * 0.75F - Mth.sin(fp) * 0.06F * flap + hp);
        jaw.xRot = Mth.lerp(air, jaw.xRot, 0.8F + Mth.sin(age * 0.5F) * 0.15F);
        ear_l.xRot = Mth.lerp(air, ear_l.xRot, -0.35F - spd * 0.4F);
        ear_r.xRot = Mth.lerp(air, ear_r.xRot, -0.25F - spd * 0.4F);
        arm_l.xRot = Mth.lerp(air, arm_l.xRot, 0.0F);
        arm_r.xRot = Mth.lerp(air, arm_r.xRot, 0.0F);
        arm_l.yRot = Mth.lerp(air, arm_l.yRot, -1.4F - Mth.cos(fp) * 0.3F * flap);
        arm_r.yRot = Mth.lerp(air, arm_r.yRot, 1.4F + Mth.cos(fp) * 0.3F * flap);
        arm_l.zRot = Mth.lerp(air, arm_l.zRot, -1.5F - Mth.sin(fp) * 0.75F * flap);
        arm_r.zRot = Mth.lerp(air, arm_r.zRot, 1.5F + Mth.sin(fp) * 0.75F * flap);
        fore_l.xRot = Mth.lerp(air, fore_l.xRot, 0.0F);
        fore_r.xRot = Mth.lerp(air, fore_r.xRot, 0.0F);
        fore_l.zRot = Mth.lerp(air, fore_l.zRot, 0.12F + Mth.sin(fp - 1.1F) * 0.55F * flap - Math.max(0.0F, Mth.cos(fp)) * 0.3F * flap);
        fore_r.zRot = Mth.lerp(air, fore_r.zRot, -0.12F - Mth.sin(fp - 1.1F) * 0.55F * flap + Math.max(0.0F, Mth.cos(fp)) * 0.3F * flap);
        hand_l.zRot = Mth.lerp(air, hand_l.zRot, Mth.sin(fp - 1.8F) * 0.4F * flap);
        hand_r.zRot = Mth.lerp(air, hand_r.zRot, -Mth.sin(fp - 1.8F) * 0.4F * flap);
        leg_l.xRot = Mth.lerp(air, leg_l.xRot, 0.25F + spd * 0.85F + Mth.sin(fp - 0.8F) * 0.12F * flap);
        leg_r.xRot = Mth.lerp(air, leg_r.xRot, 0.05F + spd * 0.85F + Mth.sin(fp - 1.2F) * 0.12F * flap);
        shin_l.xRot = Mth.lerp(air, shin_l.xRot, 0.55F + Mth.sin(fp - 1.6F) * 0.18F * flap);
        shin_r.xRot = Mth.lerp(air, shin_r.xRot, 0.75F + Mth.sin(fp - 2.0F) * 0.18F * flap);
        foot_l.xRot = Mth.lerp(air, foot_l.xRot, 0.6F);
        foot_r.xRot = Mth.lerp(air, foot_r.xRot, 0.6F);

        // Засада на корточках
        root.y = Mth.lerp(hide, root.y, 8.6F);
        body.xRot = Mth.lerp(hide, body.xRot, 0.8F + Mth.sin(age * 0.06F) * 0.03F);
        head.xRot = Mth.lerp(hide, head.xRot, -0.73F + hp);
        leg_l.xRot = Mth.lerp(hide, leg_l.xRot, -1.1F);
        leg_r.xRot = Mth.lerp(hide, leg_r.xRot, -1.1F);
        shin_l.xRot = Mth.lerp(hide, shin_l.xRot, 1.9F);
        shin_r.xRot = Mth.lerp(hide, shin_r.xRot, 1.9F);
        foot_l.xRot = Mth.lerp(hide, foot_l.xRot, -0.8F);
        foot_r.xRot = Mth.lerp(hide, foot_r.xRot, -0.8F);
        arm_l.xRot = Mth.lerp(hide, arm_l.xRot, -0.274F);
        arm_l.yRot = Mth.lerp(hide, arm_l.yRot, 0.142F);
        arm_l.zRot = Mth.lerp(hide, arm_l.zRot, -0.337F);
        fore_l.xRot = Mth.lerp(hide, fore_l.xRot, -1.093F);
        fore_l.zRot = Mth.lerp(hide, fore_l.zRot, 0.088F);
        hand_l.xRot = Mth.lerp(hide, hand_l.xRot, -0.505F);
        arm_r.xRot = Mth.lerp(hide, arm_r.xRot, -0.274F);
        arm_r.yRot = Mth.lerp(hide, arm_r.yRot, -0.163F);
        arm_r.zRot = Mth.lerp(hide, arm_r.zRot, 0.339F);
        fore_r.xRot = Mth.lerp(hide, fore_r.xRot, -1.093F);
        fore_r.zRot = Mth.lerp(hide, fore_r.zRot, -0.019F);
        hand_r.xRot = Mth.lerp(hide, hand_r.xRot, -0.508F);
        leg_l.zRot = Mth.lerp(hide, leg_l.zRot, -0.108F);
        leg_r.zRot = Mth.lerp(hide, leg_r.zRot, 0.2F);
        leg_l.yRot = Mth.lerp(hide, leg_l.yRot, -0.146F);
        leg_r.yRot = Mth.lerp(hide, leg_r.yRot, 0.2F);
        ear_l.zRot = Mth.lerp(hide, ear_l.zRot, 1.0F);
        ear_r.zRot = Mth.lerp(hide, ear_r.zRot, -1.2F);

        // Под потолком: поджала ноги и завернулась в перепонки
        root.zRot = Mth.lerp(hang, root.zRot, 3.14159F);
        root.y = Mth.lerp(hang, root.y, -14.259F);
        root.z = Mth.lerp(hang, root.z, 2.0F);
        body.xRot = Mth.lerp(hang, body.xRot, 0.244F + Mth.sin(age * 0.05F) * 0.025F);
        body.yRot = Mth.lerp(hang, body.yRot, 0.0F);
        body.zRot = Mth.lerp(hang, body.zRot, Mth.sin(age * 0.031F) * 0.03F);
        head.xRot = Mth.lerp(hang, head.xRot, -0.294F - hp);
        head.yRot = Mth.lerp(hang, head.yRot, -hy);
        jaw.xRot = Mth.lerp(hang, jaw.xRot, 0.24F);
        ear_l.xRot = Mth.lerp(hang, ear_l.xRot, -0.5F);
        ear_r.xRot = Mth.lerp(hang, ear_r.xRot, -0.4F);
        ear_l.zRot = Mth.lerp(hang, ear_l.zRot, 0.32F);
        ear_r.zRot = Mth.lerp(hang, ear_r.zRot, -0.45F);
        leg_l.xRot = Mth.lerp(hang, leg_l.xRot, -1.532F);
        leg_l.yRot = Mth.lerp(hang, leg_l.yRot, 0.0F);
        leg_l.zRot = Mth.lerp(hang, leg_l.zRot, -0.16F);
        leg_r.xRot = Mth.lerp(hang, leg_r.xRot, -1.532F);
        leg_r.yRot = Mth.lerp(hang, leg_r.yRot, 0.0F);
        leg_r.zRot = Mth.lerp(hang, leg_r.zRot, 0.16F);
        shin_l.xRot = Mth.lerp(hang, shin_l.xRot, 2.447F);
        shin_r.xRot = Mth.lerp(hang, shin_r.xRot, 2.447F);
        foot_l.xRot = Mth.lerp(hang, foot_l.xRot, -0.915F);
        foot_r.xRot = Mth.lerp(hang, foot_r.xRot, -0.915F);
        arm_l.xRot = Mth.lerp(hang, arm_l.xRot, -0.355F);
        arm_l.yRot = Mth.lerp(hang, arm_l.yRot, -0.43F);
        arm_l.zRot = Mth.lerp(hang, arm_l.zRot, -0.348F);
        arm_r.xRot = Mth.lerp(hang, arm_r.xRot, -0.592F);
        arm_r.yRot = Mth.lerp(hang, arm_r.yRot, 0.341F);
        arm_r.zRot = Mth.lerp(hang, arm_r.zRot, 0.251F);
        fore_l.xRot = Mth.lerp(hang, fore_l.xRot, -1.14F);
        fore_l.yRot = Mth.lerp(hang, fore_l.yRot, 1.318F);
        fore_l.zRot = Mth.lerp(hang, fore_l.zRot, 1.199F);
        fore_r.xRot = Mth.lerp(hang, fore_r.xRot, -1.326F);
        fore_r.yRot = Mth.lerp(hang, fore_r.yRot, -1.22F);
        fore_r.zRot = Mth.lerp(hang, fore_r.zRot, -1.2F);
        hand_l.xRot = Mth.lerp(hang, hand_l.xRot, 1.0F);
        hand_l.yRot = Mth.lerp(hang, hand_l.yRot, 0.0F);
        hand_l.zRot = Mth.lerp(hang, hand_l.zRot, 0.5F);
        hand_r.xRot = Mth.lerp(hang, hand_r.xRot, 1.0F);
        hand_r.yRot = Mth.lerp(hang, hand_r.yRot, 0.0F);
        hand_r.zRot = Mth.lerp(hang, hand_r.zRot, -0.5F);
        web_l.zScale = Mth.lerp(hang, web_l.zScale, 0.631F);
        web_r.zScale = Mth.lerp(hang, web_r.zScale, 0.631F);
        webf_l.zScale = Mth.lerp(hang, webf_l.zScale, 0.343F);

        if (age % 37.0F < 4.0F) ear_l.yRot += 0.6F;
        if (age % 53.0F < 4.0F) ear_r.yRot -= 0.6F;
    }
}
