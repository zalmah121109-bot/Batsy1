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
    private final ModelPart root, body, key, head, jaw, ear_l, ear_r, arm_l, fore_l, leg_l, shin_l, foot_l, arm_r, fore_r, leg_r, shin_r, foot_r;

    public BetsyModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        key = root.getChild("body").getChild("key");
        head = root.getChild("body").getChild("head");
        jaw = root.getChild("body").getChild("head").getChild("jaw");
        ear_l = root.getChild("body").getChild("head").getChild("ear_l");
        ear_r = root.getChild("body").getChild("head").getChild("ear_r");
        arm_l = root.getChild("body").getChild("arm_l");
        fore_l = root.getChild("body").getChild("arm_l").getChild("fore_l");
        leg_l = root.getChild("leg_l");
        shin_l = root.getChild("leg_l").getChild("shin_l");
        foot_l = root.getChild("leg_l").getChild("shin_l").getChild("foot_l");
        arm_r = root.getChild("body").getChild("arm_r");
        fore_r = root.getChild("body").getChild("arm_r").getChild("fore_r");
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
                .texOffs(100, 65).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(0, 0).addBox(0.0F, -1.0F, 1.0F, 0.0F, 17.0F, 11.0F)
                .texOffs(82, 28).addBox(-0.5F, -0.5F, 1.5F, 1.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(6.0F, -14.0F, 0.0F, -0.2F, 0.5F, -0.2F));
        PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l", CubeListBuilder.create()
                .texOffs(108, 65).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(70, 28).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(12, 58).addBox(-2.0F, 2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(40, 65).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(22, 0).addBox(0.0F, -3.0F, 1.0F, 0.0F, 14.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.45F, 0.0F, 0.05F));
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
                .texOffs(100, 65).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(0, 0).addBox(0.0F, -1.0F, 1.0F, 0.0F, 17.0F, 11.0F)
                .texOffs(82, 28).addBox(-0.5F, -0.5F, 1.5F, 1.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(-6.0F, -14.0F, 0.0F, -0.2F, -0.5F, 0.2F));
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
        boolean angry = entity.isAggressive();
        key.zRot = age * (angry ? 0.35F : 0.06F);

        float step = Mth.cos(swing * 0.6F) * amount;
        leg_l.xRot += step * 0.5F;
        leg_r.xRot -= step * 0.9F;
        shin_l.xRot += Math.max(0.0F, -step) * 0.6F;
        shin_r.xRot += Math.max(0.0F, step) * 0.6F;
        // Хромает на разбитую ногу
        root.y += Math.abs(step) * 0.8F;
        arm_l.xRot -= step * 0.5F;
        arm_r.xRot += step * 0.5F;

        // Дыхание и мелкая дрожь механизма
        body.xRot += Mth.sin(age * 0.09F) * 0.03F + (angry ? Mth.sin(age * 2.3F) * 0.012F : 0.0F);

        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
        // Резкий наклон головы и подёргивание ушей
        float beat = age % 90.0F;
        if (beat < 26.0F) head.zRot = ((int) (age / 90.0F) % 2 == 0 ? 0.55F : -0.55F) * Math.min(1.0F, beat / 2.0F);
        if (age % 37.0F < 4.0F) ear_l.yRot += 0.6F;
        if (age % 53.0F < 4.0F) ear_r.yRot -= 0.6F;

        if (entity.isHiding()) {
            // Засада: сидит на корточках, уши прижаты
            root.y += 8.6F;
            body.xRot += 0.45F;
            head.xRot -= 0.45F;
            leg_l.xRot = leg_r.xRot = -1.1F;
            shin_l.xRot = shin_r.xRot = 1.9F;
            foot_l.xRot = foot_r.xRot = -0.8F;
            arm_l.xRot = arm_r.xRot = -0.9F;
            fore_l.xRot = fore_r.xRot = -0.7F;
            ear_l.zRot += 0.5F;
            ear_r.zRot -= 0.5F;
        } else if (entity.isHanging()) {
            // Висит вниз головой, руки сложены на груди
            root.zRot = Mth.PI;
            head.yRot = -head.yRot;
            head.xRot = -headPitch * Mth.DEG_TO_RAD * 0.6F;
            body.xRot = 0.0F;
            leg_l.xRot = leg_r.xRot = 0.0F;
            shin_l.xRot = shin_r.xRot = 0.0F;
            arm_l.xRot = arm_r.xRot = -0.7F;
            arm_l.zRot = 0.5F;
            arm_r.zRot = -0.5F;
            fore_l.xRot = fore_r.xRot = -1.7F;
        } else if (angry && !entity.onGround()) {
            // Прыжок: перепонки расправлены
            jaw.xRot += 0.7F;
            arm_l.xRot = arm_r.xRot = 0.0F;
            arm_l.yRot = -1.4F;
            arm_r.yRot = 1.4F;
            arm_l.zRot = -1.35F;
            arm_r.zRot = 1.35F;
            if (entity.isFlying()) {
                float flap = Mth.sin(age * 0.45F) * 0.55F;
                arm_l.zRot -= flap;
                arm_r.zRot += flap;
                body.xRot += 0.25F;
            }
            fore_l.xRot = fore_r.xRot = 0.0F;
            leg_l.xRot = 0.7F;
            leg_r.xRot = 0.4F;
        } else if (angry) {
            // Тянет когти к жертве и дёргает челюстью
            jaw.xRot += 0.45F + Mth.sin(age * 0.9F) * 0.2F;
            arm_l.xRot = -1.8F + Mth.sin(age * 0.5F) * 0.15F;
            arm_r.xRot = -1.5F - Mth.sin(age * 0.5F) * 0.15F;
        }
    }
}
