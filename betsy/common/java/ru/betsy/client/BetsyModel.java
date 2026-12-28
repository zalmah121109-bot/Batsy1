package ru.betsy.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import ru.betsy.BetsyEntity;

public class BetsyModel extends HierarchicalModel<BetsyEntity> {
    /** Плоские детали рисуются одной стороной: вторая лежала бы в той же плоскости и рябила. */
    static final java.util.Set<net.minecraft.core.Direction> SHEET = java.util.EnumSet.of(net.minecraft.core.Direction.WEST);
    static final java.util.Set<net.minecraft.core.Direction> FLAT = java.util.EnumSet.of(net.minecraft.core.Direction.NORTH);
    private final ModelPart pupil, hole, lens;
    /** Полосы перепонок от кости к краю. */
    private final ModelPart[] sheets;
    /** Есть только у второй формы. */
    private final ModelPart neck;
    /** Есть только у остова: провода и выбитый глаз на кабеле. */
    private final ModelPart[] dangling;
    private final ModelPart root, body, key, head, jaw, mand_l, mand_r, ear_l, ear_r, arm_l, web_l, fore_l, webf_l, hand_l, leg_l, shin_l, foot_l, arm_r, web_r, fore_r, hand_r, leg_r, shin_r, foot_r;

    public BetsyModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        key = root.getChild("body").getChild("key");
        head = root.getChild("body").getChild("head");
        jaw = root.getChild("body").getChild("head").getChild("jaw");
        mand_l = root.getChild("body").getChild("head").getChild("jaw").getChild("mand_l");
        mand_r = root.getChild("body").getChild("head").getChild("jaw").getChild("mand_r");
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
        pupil = head.getChild("pupil");
        hole = head.getChild("hole");
        lens = head.getChild("lens");
        ModelPart l2 = web_l.getChild("web2_l"), r2 = web_r.getChild("web2_r"), f2 = webf_l.getChild("webf2_l");
        sheets = new ModelPart[]{l2, l2.getChild("web3_l"), r2, r2.getChild("web3_r"), f2, f2.getChild("webf3_l")};
        if (body.hasChild("cable0")) {
            ModelPart c0 = body.getChild("cable0"), c0b = c0.getChild("cable0b"), c1 = body.getChild("cable1"), e0 = head.getChild("eye0");
            dangling = new ModelPart[]{c0, c0b, c0b.getChild("cable0c"), c1, c1.getChild("cable1b"), e0, e0.getChild("eye1"), body.getChild("plate0"), body.getChild("plate1"), fore_l.getChild("plate2"), body.getChild("spring")};
        } else dangling = null;
        neck = body.hasChild("neckb") ? body.getChild("neckb") : null;
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(mesh(), 128, 128);
    }

    /** Общая заготовка: остов заменяет в ней часть деталей. */
    static MeshDefinition mesh() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 51).addBox(-3.5F, -3.0F, -2.5F, 7.0F, 3.0F, 5.0F)
                .texOffs(112, 60).addBox(-4.5F, -1.0F, -1.5F, 1.0F, 3.0F, 3.0F)
                .texOffs(112, 60).addBox(3.5F, -1.0F, -1.5F, 1.0F, 3.0F, 3.0F)
                .texOffs(14, 60).addBox(-1.0F, -8.0F, 0.5F, 2.0F, 5.0F, 2.0F)
                .texOffs(0, 74).addBox(-1.5F, -7.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(0, 74).addBox(-1.5F, -5.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(0, 74).addBox(-1.5F, -3.5F, 0.2F, 3.0F, 1.0F, 3.0F)
                .texOffs(0, 28).addBox(-3.5F, -15.0F, -2.5F, 7.0F, 8.0F, 5.0F)
                .texOffs(44, 41).addBox(-5.5F, -17.0F, -3.0F, 11.0F, 2.0F, 7.0F)
                .texOffs(40, 51).addBox(-4.0F, -15.0F, 2.2F, 8.0F, 7.0F, 1.0F)
                .texOffs(58, 51).addBox(-1.0F, -15.0F, -4.0F, 2.0F, 7.0F, 1.0F)
                .texOffs(112, 74).addBox(-4.0F, -14.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(112, 74).addBox(1.0F, -14.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(112, 74).addBox(-4.0F, -12.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(112, 74).addBox(-4.0F, -10.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(112, 74).addBox(1.0F, -10.4F, -3.8F, 3.0F, 1.0F, 1.0F)
                .texOffs(22, 60).addBox(-4.6F, -14.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(22, 60).addBox(3.6F, -14.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(22, 60).addBox(-4.6F, -12.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(22, 60).addBox(3.6F, -12.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(22, 60).addBox(-4.6F, -10.6F, -3.6F, 1.0F, 1.0F, 6.0F)
                .texOffs(22, 60).addBox(3.6F, -10.6F, -3.6F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.34F, 0.0F, 0.0F));
        PartDefinition key = body.addOrReplaceChild("key", CubeListBuilder.create()
                .texOffs(30, 68).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(40, 68).addBox(-3.5F, -2.5F, 4.0F, 7.0F, 5.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(0.0F, -11.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition coil = body.addOrReplaceChild("coil", CubeListBuilder.create()
                .texOffs(36, 60).addBox(0.0F, 0.0F, 0.0F, 1.0F, 7.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(-2.0F, -7.0F, -1.0F, 0.3F, 0.0F, 0.3F));
        PartDefinition coil2 = body.addOrReplaceChild("coil2", CubeListBuilder.create()
                .texOffs(36, 60).addBox(0.0F, 0.0F, 0.0F, 1.0F, 7.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(2.0F, -7.0F, -1.0F, -0.2F, 0.6F, -0.3F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(38, 60).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 4.0F, 3.0F)
                .texOffs(98, 0).addBox(-3.5F, -11.0F, -4.0F, 7.0F, 8.0F, 6.0F)
                .texOffs(54, 68).addBox(-2.5F, -12.0F, -3.0F, 5.0F, 1.0F, 4.0F)
                .texOffs(50, 60).addBox(-4.4F, -6.2F, -6.0F, 1.0F, 1.0F, 6.0F)
                .texOffs(50, 60).addBox(3.4F, -6.2F, -6.0F, 1.0F, 1.0F, 6.0F)
                .texOffs(64, 60).addBox(-4.0F, -10.0F, -1.5F, 1.0F, 4.0F, 3.0F)
                .texOffs(64, 60).addBox(3.0F, -10.0F, -1.5F, 1.0F, 4.0F, 3.0F)
                .texOffs(64, 51).addBox(-3.0F, -4.0F, -6.8F, 6.0F, 1.0F, 7.0F)
                .texOffs(0, 41).addBox(-3.0F, -3.2F, -7.1F, 6.0F, 4.0F, 6.0F)
                .texOffs(88, 74).addBox(-3.8F, -9.4F, -4.15F, 3.0F, 3.0F, 0.0F, FLAT)
                .texOffs(94, 74).addBox(0.8F, -9.4F, -4.15F, 3.0F, 3.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(0.0F, -16.0F, -2.0F, -0.28F, 0.0F, 0.0F));
        PartDefinition brow_l = head.addOrReplaceChild("brow_l", CubeListBuilder.create()
                .texOffs(100, 74).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(2.4F, -9.6F, -4.5F, 0.0F, 0.0F, -0.32F));
        PartDefinition brow_r = head.addOrReplaceChild("brow_r", CubeListBuilder.create()
                .texOffs(100, 74).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(-2.4F, -9.6F, -4.5F, 0.0F, 0.0F, 0.32F));
        head.addOrReplaceChild("hole", CubeListBuilder.create()
                .texOffs(108, 120).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 0.0F, FLAT), PartPose.offset(-2.3F, -7.9F, -4.17F));
        head.addOrReplaceChild("lens", CubeListBuilder.create()
                .texOffs(114, 120).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 0.0F, FLAT), PartPose.offset(-2.3F, -7.9F, -4.17F));
        head.addOrReplaceChild("pupil", CubeListBuilder.create()
                .texOffs(120, 120).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, java.util.EnumSet.of(net.minecraft.core.Direction.NORTH)), PartPose.offset(-2.3F, -7.9F, -4.2F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(12, 74).addBox(-3.5F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F)
                .texOffs(72, 60).addBox(-1.0F, -0.6F, -6.0F, 2.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, 0.0F, 0.42F, 0.0F, 0.0F));
        PartDefinition mand_l = jaw.addOrReplaceChild("mand_l", CubeListBuilder.create()
                .texOffs(90, 51).addBox(-2.6F, 0.0F, -7.0F, 3.0F, 1.0F, 7.0F)
                .texOffs(80, 41).addBox(-2.4F, -3.0F, -6.7F, 3.0F, 3.0F, 6.0F),
                PartPose.offsetAndRotation(3.0F, 0.0F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition mand_r = jaw.addOrReplaceChild("mand_r", CubeListBuilder.create()
                .texOffs(90, 51).addBox(-0.4F, 0.0F, -7.0F, 3.0F, 1.0F, 7.0F)
                .texOffs(80, 41).addBox(-0.6F, -3.0F, -6.7F, 3.0F, 3.0F, 6.0F),
                PartPose.offsetAndRotation(-3.0F, 0.0F, -0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition mane = body.addOrReplaceChild("mane", CubeListBuilder.create()
                .texOffs(24, 28).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 13.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(0.0F, -16.0F, 2.6F, 0.3F, 0.0F, 0.0F));
        PartDefinition mane2 = body.addOrReplaceChild("mane2", CubeListBuilder.create()
                .texOffs(98, 41).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 9.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(0.0F, -15.5F, 3.4F, 0.62F, 0.0F, 0.0F));
        PartDefinition drip = body.addOrReplaceChild("drip", CubeListBuilder.create()
                .texOffs(0, 51).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 9.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(0.0F, -8.0F, -2.6F, -0.1F, 0.0F, 0.0F));
        PartDefinition spines = body.addOrReplaceChild("spines", CubeListBuilder.create()
                .texOffs(30, 74).addBox(-0.5F, -16.4F, 3.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(72, 68).addBox(-0.5F, -14.0F, 3.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(72, 68).addBox(-0.5F, -9.0F, 3.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(30, 74).addBox(-0.5F, -6.6F, 3.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(30, 74).addBox(-0.5F, -4.4F, 3.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ear_l = head.addOrReplaceChild("ear_l", CubeListBuilder.create()
                .texOffs(82, 68).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 2.0F)
                .texOffs(42, 0).addBox(-5.0F, -17.0F, 0.5F, 14.0F, 17.0F, 0.0F, FLAT)
                .texOffs(120, 60).addBox(-2.0F, -6.0F, -0.6F, 4.0F, 6.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(3.0F, -9.0F, -1.0F, -0.1F, -0.25F, 0.5F));
        PartDefinition ear_r = head.addOrReplaceChild("ear_r", CubeListBuilder.create()
                .texOffs(82, 68).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 2.0F)
                .texOffs(70, 0).addBox(-9.0F, -17.0F, 0.5F, 14.0F, 17.0F, 0.0F, FLAT)
                .texOffs(120, 60).addBox(-2.0F, -6.0F, -0.6F, 4.0F, 6.0F, 0.0F, FLAT),
                PartPose.offsetAndRotation(-3.0F, -9.0F, -1.0F, 0.15F, 0.25F, -0.7F));
        PartDefinition arm_l = body.addOrReplaceChild("arm_l", CubeListBuilder.create()
                .texOffs(110, 51).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 3.0F, 5.0F)
                .texOffs(38, 74).addBox(-1.5F, -3.2F, -1.5F, 3.0F, 1.0F, 3.0F)
                .texOffs(74, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(50, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(6.0F, -14.0F, 0.0F, -0.2F, 0.5F, -0.2F));
        PartDefinition web_l = arm_l.addOrReplaceChild("web_l", CubeListBuilder.create()
                .texOffs(7, 7).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 4.0F, BetsyModel.SHEET)
                .texOffs(24, 41).addBox(-0.5F, -0.5F, 0.5F, 1.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition web2_l = web_l.addOrReplaceChild("web2_l", CubeListBuilder.create()
                .texOffs(3, 7).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 4.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        web2_l.addOrReplaceChild("web3_l", CubeListBuilder.create()
                .texOffs(0, 8).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 3.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l", CubeListBuilder.create()
                .texOffs(58, 74).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(94, 28).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(88, 60).addBox(-2.0F, 2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(92, 68).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.45F, 0.0F, 0.05F));
        PartDefinition webf_l = fore_l.addOrReplaceChild("webf_l", CubeListBuilder.create()
                .texOffs(28, 6).addBox(0.0F, -3.0F, 0.0F, 0.0F, 14.0F, 4.0F, BetsyModel.SHEET),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition webf2_l = webf_l.addOrReplaceChild("webf2_l", CubeListBuilder.create()
                .texOffs(25, 7).addBox(0.0F, -3.0F, 0.0F, 0.0F, 14.0F, 3.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        webf2_l.addOrReplaceChild("webf3_l", CubeListBuilder.create()
                .texOffs(22, 7).addBox(0.0F, -3.0F, 0.0F, 0.0F, 14.0F, 3.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 3.0F));
        PartDefinition hand_l = fore_l.addOrReplaceChild("hand_l", CubeListBuilder.create()
                .texOffs(66, 74).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.15F, 0.0F, 0.0F));
        PartDefinition fing0_l = hand_l.addOrReplaceChild("fing0_l", CubeListBuilder.create()
                .texOffs(76, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 1.8F, -0.6F, -0.2F, 0.0F, 0.16F));
        PartDefinition claw0_l = fing0_l.addOrReplaceChild("claw0_l", CubeListBuilder.create()
                .texOffs(100, 68).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, FLAT)
                .texOffs(0, 68).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing1_l = hand_l.addOrReplaceChild("fing1_l", CubeListBuilder.create()
                .texOffs(76, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, -0.8F, -0.25F, 0.0F, 0.0F));
        PartDefinition claw1_l = fing1_l.addOrReplaceChild("claw1_l", CubeListBuilder.create()
                .texOffs(100, 68).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, FLAT)
                .texOffs(0, 68).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition fing2_l = hand_l.addOrReplaceChild("fing2_l", CubeListBuilder.create()
                .texOffs(76, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 1.8F, -0.6F, -0.2F, 0.0F, -0.16F));
        PartDefinition claw2_l = fing2_l.addOrReplaceChild("claw2_l", CubeListBuilder.create()
                .texOffs(100, 68).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, FLAT)
                .texOffs(0, 68).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing3_l = hand_l.addOrReplaceChild("fing3_l", CubeListBuilder.create()
                .texOffs(76, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, 0.8F, 0.45F, 0.0F, 0.0F));
        PartDefinition claw3_l = fing3_l.addOrReplaceChild("claw3_l", CubeListBuilder.create()
                .texOffs(100, 68).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, FLAT)
                .texOffs(0, 68).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, -0.72F, 0.0F, 0.0F));
        PartDefinition leg_l = root.addOrReplaceChild("leg_l", CubeListBuilder.create()
                .texOffs(48, 28).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 9.0F, 4.0F)
                .texOffs(0, 60).addBox(-2.0F, 1.0F, -2.5F, 4.0F, 5.0F, 3.0F)
                .texOffs(80, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(2.6F, 0.7F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition shin_l = leg_l.addOrReplaceChild("shin_l", CubeListBuilder.create()
                .texOffs(102, 68).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(86, 28).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F)
                .texOffs(12, 51).addBox(-0.5F, 1.0F, 0.8F, 1.0F, 8.0F, 1.0F)
                .texOffs(2, 68).addBox(-1.5F, 7.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition foot_l = shin_l.addOrReplaceChild("foot_l", CubeListBuilder.create()
                .texOffs(14, 68).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(112, 68).addBox(-2.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(112, 68).addBox(-0.5F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(112, 68).addBox(1.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition arm_r = body.addOrReplaceChild("arm_r", CubeListBuilder.create()
                .texOffs(110, 51).addBox(-2.0F, -2.5F, -2.5F, 4.0F, 3.0F, 5.0F)
                .texOffs(38, 74).addBox(-1.5F, -3.2F, -1.5F, 3.0F, 1.0F, 3.0F)
                .texOffs(74, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(50, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-6.0F, -14.0F, 0.0F, -0.2F, -0.5F, 0.2F));
        PartDefinition web_r = arm_r.addOrReplaceChild("web_r", CubeListBuilder.create()
                .texOffs(7, 7).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 4.0F, BetsyModel.SHEET)
                .texOffs(24, 41).addBox(-0.5F, -0.5F, 0.5F, 1.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition web2_r = web_r.addOrReplaceChild("web2_r", CubeListBuilder.create()
                .texOffs(3, 7).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 4.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        web2_r.addOrReplaceChild("web3_r", CubeListBuilder.create()
                .texOffs(0, 8).addBox(0.0F, -1.0F, 0.0F, 0.0F, 17.0F, 3.0F, BetsyModel.SHEET), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition fore_r = arm_r.addOrReplaceChild("fore_r", CubeListBuilder.create()
                .texOffs(58, 74).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(90, 28).addBox(-0.5F, 1.0F, -0.5F, 1.0F, 11.0F, 1.0F)
                .texOffs(12, 51).addBox(-1.7F, 2.0F, 0.4F, 1.0F, 8.0F, 1.0F)
                .texOffs(12, 51).addBox(0.7F, 2.0F, 0.4F, 1.0F, 8.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.45F, 0.0F, -0.05F));
        PartDefinition hand_r = fore_r.addOrReplaceChild("hand_r", CubeListBuilder.create()
                .texOffs(66, 74).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.15F, 0.0F, 0.0F));
        PartDefinition fing0_r = hand_r.addOrReplaceChild("fing0_r", CubeListBuilder.create()
                .texOffs(76, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-1.3F, 1.8F, -0.6F, -0.2F, 0.0F, 0.16F));
        PartDefinition claw0_r = fing0_r.addOrReplaceChild("claw0_r", CubeListBuilder.create()
                .texOffs(100, 68).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, FLAT)
                .texOffs(0, 68).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition fing1_r = hand_r.addOrReplaceChild("fing1_r", CubeListBuilder.create()
                .texOffs(76, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 1.8F, -0.8F, -0.25F, 0.0F, 0.0F));
        PartDefinition claw1_r = fing1_r.addOrReplaceChild("claw1_r", CubeListBuilder.create()
                .texOffs(100, 68).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, FLAT)
                .texOffs(0, 68).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.4F, 0.0F, 0.0F));
        PartDefinition fing2_r = hand_r.addOrReplaceChild("fing2_r", CubeListBuilder.create()
                .texOffs(76, 74).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(1.3F, 1.8F, -0.6F, -0.2F, 0.0F, -0.16F));
        PartDefinition claw2_r = fing2_r.addOrReplaceChild("claw2_r", CubeListBuilder.create()
                .texOffs(100, 68).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 5.0F, 0.0F, FLAT)
                .texOffs(0, 68).addBox(0.0F, 0.0F, -0.5F, 0.0F, 5.0F, 1.0F, SHEET),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.32F, 0.0F, 0.0F));
        PartDefinition leg_r = root.addOrReplaceChild("leg_r", CubeListBuilder.create()
                .texOffs(48, 28).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 9.0F, 4.0F)
                .texOffs(0, 60).addBox(-2.0F, 1.0F, -2.5F, 4.0F, 5.0F, 3.0F)
                .texOffs(80, 74).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-2.6F, 0.7F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition shin_r = leg_r.addOrReplaceChild("shin_r", CubeListBuilder.create()
                .texOffs(102, 68).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(62, 28).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(104, 60).addBox(-1.0F, 2.0F, 0.5F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition foot_r = shin_r.addOrReplaceChild("foot_r", CubeListBuilder.create()
                .texOffs(14, 68).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(112, 68).addBox(-2.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(112, 68).addBox(-0.5F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(112, 68).addBox(1.0F, 1.0F, -6.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        return mesh;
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
        float ph = swing * 0.9F, fp = age * 0.449F, amt = Math.min(1.0F, amount);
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
        float climb = entity.pose(BetsyEntity.POSE_CLIMB, partial);
        float run = Math.max(climb, angry * (1.0F - air) * Mth.clamp((amt - 0.25F) * 2.5F, 0.0F, 1.0F));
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

        // Выглядывает: корпус перевешивается за угол, лапа держится за край
        float peek = entity.pose(BetsyEntity.POSE_PEEK, partial), lean = Math.abs(peek);
        if (lean > 0.001F) {
            lean = lean * lean * (3.0F - 2.0F * lean);
            float m = -Math.signum(peek), sway = Mth.sin(age * 0.07F) * 0.03F;
            root.x += 8.0F * m * lean;
            root.zRot += (0.34F + sway) * m * lean;
            body.zRot += (0.26F + sway) * m * lean;
            body.xRot = Mth.lerp(lean, body.xRot, 0.42F);
            head.zRot += 0.45F * m * lean;
            ModelPart arm = m > 0 ? arm_l : arm_r, fore = m > 0 ? fore_l : fore_r, hand = m > 0 ? hand_l : hand_r, other = m > 0 ? arm_r : arm_l;
            arm.xRot = Mth.lerp(lean, arm.xRot, -1.75F);
            arm.yRot = Mth.lerp(lean, arm.yRot, 0.75F * m);
            arm.zRot = Mth.lerp(lean, arm.zRot, 0.1F * m);
            fore.xRot = Mth.lerp(lean, fore.xRot, -0.95F);
            hand.xRot = Mth.lerp(lean, hand.xRot, 0.9F + Math.max(0.0F, Mth.sin(age * 0.6F)) * (age % 70.0F < 22.0F ? 0.4F : 0.0F)); // постукивает когтями
            other.xRot = Mth.lerp(lean, other.xRot, -0.5F);
        }

        // Спряталась за углом: уши складываются веером за спину, лапы прижаты к бокам
        float tuck = entity.pose(BetsyEntity.POSE_TUCK, partial);
        if (tuck > 0.001F) {
            tuck = tuck * tuck * (3.0F - 2.0F * tuck);
            ear_l.xScale = ear_r.xScale = Mth.lerp(tuck, 1.0F, 0.26F);
            ear_l.xRot = Mth.lerp(tuck, ear_l.xRot, -1.95F);
            ear_r.xRot = Mth.lerp(tuck, ear_r.xRot, -1.85F);
            ear_l.yRot = Mth.lerp(tuck, ear_l.yRot, 0.0F);
            ear_r.yRot = Mth.lerp(tuck, ear_r.yRot, 0.0F);
            ear_l.zRot = Mth.lerp(tuck, ear_l.zRot, -0.12F);
            ear_r.zRot = Mth.lerp(tuck, ear_r.zRot, 0.12F);
            head.zRot *= 1.0F - tuck;
            arm_l.zRot = Mth.lerp(tuck, arm_l.zRot, 0.16F);
            arm_r.zRot = Mth.lerp(tuck, arm_r.zRot, -0.16F);
            arm_l.yRot = Mth.lerp(tuck, arm_l.yRot, 0.0F);
            arm_r.yRot = Mth.lerp(tuck, arm_r.yRot, 0.0F);
            arm_l.xRot = Mth.lerp(tuck, arm_l.xRot, -0.45F);
            arm_r.xRot = Mth.lerp(tuck, arm_r.xRot, -0.45F);
            fore_l.xRot = Mth.lerp(tuck, fore_l.xRot, -1.1F);
            fore_r.xRot = Mth.lerp(tuck, fore_r.xRot, -1.1F);
        }

        if (neck != null) {
            // Вторая форма: шея вытягивается, челюсть отвисает, голова свёрнута набок
            float grow = entity.pose(BetsyEntity.POSE_FORM, partial);
            float upright = (1.0F - run) * (1.0F - air) * (1.0F - hide) * (1.0F - hang);
            neck.yScale = Mth.lerp(grow, 0.25F, 1.0F);
            head.y = Mth.lerp(grow, -17.5F, -24.0F);
            jaw.xRot = 0.05F + jaw.xRot * 0.28F * grow;
            jaw.zRot = 0.06F;
            head.zRot += 0.36F * grow * (1.0F - air * 0.7F);
            body.xRot += 0.28F * upright;
            head.xRot -= 0.28F * upright;
            // Судороги во время превращения
            float spasm = grow * (1.0F - grow) * 4.0F;
            root.zRot += Mth.sin(age * 2.9F) * 0.09F * spasm;
            head.yRot += Mth.sin(age * 3.7F) * 0.5F * spasm;
        }

        if (dangling != null) wreck(age, ph, amt, reach, (1.0F - air) * (1.0F - hide) * (1.0F - hang) * (1.0F - climb), run);

        // На склоне корпус наклоняется вместе с землёй, резкие развороты сглажены
        float dead = entity.dying(partial);
        if (dead > 0.0F) collapse(dead);
        root.xRot -= entity.pose(BetsyEntity.POSE_SLOPE, partial) * 0.5F * (1.0F - hang) * (1.0F - air) * (1.0F - hide);
        root.yRot += entity.turnLag(partial) * Mth.DEG_TO_RAD * (1.0F - hang) * (1.0F - climb);
        Quaternionf crawl = cling(entity, partial);

        // Взгляд: голова наводится на цель при любом наклоне спины, в том числе на бегу
        Quaternionf parent = new Quaternionf().rotationZYX(root.zRot, root.yRot, root.xRot)
                .mul(new Quaternionf().rotationZYX(body.zRot, body.yRot, body.xRot));
        Quaternionf aim = new Quaternionf().rotationY(hy).rotateX(headPitch * Mth.DEG_TO_RAD).rotateZ(head.zRot);
        if (crawl != null) {
            // На стене и потолке макушка смотрит туда, где голове есть место
            Vector3f look = new Vector3f(0, 0, -1).rotate(aim), up = new Vector3f(0, -1, 0).rotate(crawl), ahead = new Vector3f(0, 0, -1).rotate(crawl);
            Vector3f crown = new Vector3f(up).mul(Math.max(0.15F, look.dot(ahead) + 0.6F)).add(new Vector3f(ahead).mul(Math.max(0.0F, look.dot(up))));
            Vector3f side = new Vector3f(crown).cross(look);
            if (side.length() > 0.05F) aim.slerp(basis(look, side.normalize()), climb);
        }
        Quaternionf turned = new Quaternionf().rotationZYX(head.zRot, head.yRot, head.xRot)
                .slerp(parent.conjugate().mul(aim), (1.0F - hang) * (1.0F - Mth.clamp((dead - 24.0F) / 10.0F, 0.0F, 1.0F)));
        Vector3f angles = euler(turned);
        head.setRotation(angles.x, angles.y, angles.z);
        if (dead > 0.0F) fallApart(dead);
        parts(entity, partial);
        sheetsAndEye(entity, partial, age, fp, flap, air, hang, run, ph);

        // Расколотая челюсть: чем шире пасть, тем дальше расходятся половины
        float split = Math.max(0.0F, jaw.xRot - 0.42F);
        mand_l.yRot = -0.35F * split;
        mand_r.yRot = 0.35F * split;
        mand_l.zRot = -0.5F * split;
        mand_r.zRot = 0.5F * split;

        if (tuck < 0.5F && age % 37.0F < 4.0F) ear_l.yRot += 0.6F;
        if (tuck < 0.5F && age % 53.0F < 4.0F) ear_r.yRot -= 0.6F;
    }

    /** Остов: перекошен, волочит ногу, голову дёргает, провода болтаются. */
    private void wreck(float age, float ph, float amt, float reach, float free, float run) {
        float up = free * (1.0F - run);
        body.zRot += (0.17F + Mth.sin(ph) * 0.12F * amt) * up;
        body.yRot += 0.16F * up;
        root.y += Math.max(0.0F, Mth.sin(ph)) * 1.1F * amt * up;
        // Левая нога почти не гнётся
        leg_l.xRot = Mth.lerp(0.65F * up, leg_l.xRot, -0.12F);
        shin_l.xRot = Mth.lerp(0.65F * up, shin_l.xRot, 0.3F);
        leg_l.zRot -= 0.12F * up;
        // Левая рука висит, пока не тянется к жертве
        float limp = up * (1.0F - reach);
        arm_l.xRot = Mth.lerp(limp, arm_l.xRot, -0.42F + Mth.sin(ph + 0.8F) * 0.2F * amt);
        arm_l.zRot = Mth.lerp(limp, arm_l.zRot, -0.05F);
        fore_l.xRot = Mth.lerp(limp, fore_l.xRot, -0.08F + Mth.sin(age * 0.21F) * 0.06F);
        // Короткие рывки головы, каждый раз в другую сторону
        int step = (int) (age / 2.0F), seed = step / 9 * 7919 % 13;
        float jerk = step % 9 < 3 && seed > 3 ? (seed - 8) * 0.09F * (step % 9 == 1 ? 1.0F : 0.6F) : 0.0F;
        head.zRot += (0.26F + jerk) * free;
        jaw.xRot += 0.18F + Math.max(0.0F, Mth.sin(age * 1.9F)) * (age % 47.0F < 14.0F ? 0.22F : 0.03F);
        jaw.zRot = 0.2F;
        key.zRot = age % 62.0F < 11.0F ? Mth.sin(age * 3.0F) * 0.15F : age * 0.5F; // ключ то клинит, то крутится
        for (int i = 0; i < dangling.length; i++) {
            float w = Mth.sin(age * (0.11F + 0.013F * i) + i * 1.7F) * 0.09F + Mth.sin(ph * 1.0F - i * 0.9F) * 0.3F * amt;
            dangling[i].xRot += w * (i < 7 ? 1.0F : 0.4F);
            dangling[i].zRot += Mth.cos(age * 0.09F + i * 2.3F) * 0.08F + Mth.sin(ph + i) * 0.12F * amt;
        }
    }

    /** Взгляд вдоль look, side это направление вправо-влево модели. */
    private static Quaternionf basis(Vector3f look, Vector3f side) {
        Vector3f z = new Vector3f(look).negate(), y = new Vector3f(z).cross(side);
        return new org.joml.Matrix3f(new Vector3f(side), y, z).getNormalizedRotation(new Quaternionf());
    }

    /** Углы для ModelPart. Свой расчёт: библиотечный в версии игры врёт при поворотах больше 90 градусов. */
    private static Vector3f euler(Quaternionf q) {
        q.normalize();
        return new Vector3f((float) Math.atan2(2.0F * (q.w * q.x + q.y * q.z), 1.0F - 2.0F * (q.x * q.x + q.y * q.y)),
                (float) Math.asin(Mth.clamp(2.0F * (q.w * q.y - q.z * q.x), -1.0F, 1.0F)),
                (float) Math.atan2(2.0F * (q.w * q.z + q.x * q.y), 1.0F - 2.0F * (q.y * q.y + q.z * q.z)));
    }

    /** Кладёт корпус на стену или потолок. Возвращает поворот или null, если она на полу. */
    private Quaternionf cling(BetsyEntity entity, float partial) {
        Quaternionf world = entity.surface(partial);
        if (world == null) return null;
        Vector3f up = new Vector3f(0, 1, 0).rotate(world);
        Vector3f shift = new Vector3f(0, 0.5F, 0).sub(new Vector3f(up).mul(0.5F));
        // Из мира в оси модели: поворот корпуса, затем переворот осей x и y
        Quaternionf body = new Quaternionf().rotationY((180.0F - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot)) * Mth.DEG_TO_RAD).conjugate();
        shift.rotate(body).mul(-16.0F, -16.0F, 16.0F);
        Quaternionf q = body.mul(world);
        q.set(-q.x, -q.y, q.z, q.w);
        Vector3f at = new Vector3f(root.x, root.y - 24.0F, root.z).rotate(q).add(shift);
        root.x = at.x;
        root.y = at.y + 24.0F;
        root.z = at.z;
        Vector3f a = euler(new Quaternionf(q).mul(new Quaternionf().rotationZYX(root.zRot, root.yRot, root.xRot)));
        root.setRotation(a.x, a.y, a.z);
        return q;
    }

    private static float ramp(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    /** Смерть: судороги, потом колени подгибаются и корпус валится вперёд. */
    private void collapse(float t) {
        float jerk = 1.0F - ramp(t, 14.0F, 28.0F), knees = ramp(t, 16.0F, 30.0F), down = ramp(t, 66.0F, 76.0F);
        body.zRot += Mth.sin(t * 2.7F) * 0.3F * jerk;
        body.xRot += Mth.sin(t * 1.9F) * 0.2F * jerk;
        arm_l.zRot -= (0.6F + Mth.sin(t * 3.1F) * 0.5F) * jerk;
        arm_r.zRot += (0.6F + Mth.sin(t * 2.3F) * 0.5F) * jerk;
        head.zRot += Mth.sin(t * 3.7F) * 0.6F * jerk;
        jaw.xRot = Mth.lerp(knees, jaw.xRot, 0.9F);
        root.x = Mth.lerp(knees, root.x, 0.0F);
        root.z = Mth.lerp(knees, root.z, 0.0F);
        root.y = Mth.lerp(knees, root.y, 10.5F + down * 9.0F);
        body.xRot = Mth.lerp(knees, body.xRot, 0.75F + down * 0.75F + Mth.sin(t * 0.5F) * 0.03F * (1.0F - down));
        body.yRot *= 1.0F - knees;
        body.zRot = Mth.lerp(knees, body.zRot, 0.08F);
        for (ModelPart leg : new ModelPart[]{leg_l, leg_r}) {
            leg.xRot = Mth.lerp(knees, leg.xRot, -0.55F - down * 0.95F);
            leg.yRot = Mth.lerp(knees, leg.yRot, 0.0F);
            leg.zRot = Mth.lerp(knees, leg.zRot, leg == leg_l ? -0.25F : 0.25F);
        }
        shin_l.xRot = Mth.lerp(knees, shin_l.xRot, 2.05F + down * 0.9F);
        shin_r.xRot = Mth.lerp(knees, shin_r.xRot, 2.05F + down * 0.9F);
        foot_l.xRot = Mth.lerp(knees, foot_l.xRot, 0.5F);
        foot_r.xRot = Mth.lerp(knees, foot_r.xRot, 0.5F);
        for (ModelPart arm : new ModelPart[]{arm_l, arm_r}) {
            arm.xRot = Mth.lerp(knees, arm.xRot, -0.75F);
            arm.yRot = Mth.lerp(knees, arm.yRot, 0.0F);
            arm.zRot = Mth.lerp(knees, arm.zRot, arm == arm_l ? -0.12F : 0.12F);
        }
        fore_l.xRot = Mth.lerp(knees, fore_l.xRot, -0.15F);
        fore_r.xRot = Mth.lerp(knees, fore_r.xRot, -0.15F);
        fore_l.zRot *= 1.0F - knees;
        fore_r.zRot *= 1.0F - knees;
        key.zRot = t < 26.0F ? t * t * 0.03F : 20.0F;
        head.xRot = Mth.lerp(knees, head.xRot, 0.15F);
    }

    /** По очереди отваливаются правая рука, голова и левая рука. */
    private void fallApart(float t) {
        drop(arm_r, t - 34.0F, -5.0F, 22.0F, new Quaternionf().rotationZYX(-0.35F, 0.4F, -1.5F));
        drop(head, t - 45.0F, 3.0F, 19.0F, new Quaternionf().rotationZYX(2.0F, 0.7F, 0.25F));
        drop(arm_l, t - 54.0F, 5.0F, 22.0F, new Quaternionf().rotationZYX(0.4F, -0.5F, -1.45F));
    }

    /** Падение части тела: до floor (высота центра над полом 24) с одним отскоком, rest это как она лежит. */
    private void drop(ModelPart part, float t, float side, float floor, Quaternionf rest) {
        if (t <= 0.0F) return;
        Quaternionf torso = new Quaternionf().rotationZYX(root.zRot, root.yRot, root.xRot).mul(new Quaternionf().rotationZYX(body.zRot, body.yRot, body.xRot));
        Vector3f from = new Vector3f(body.x, body.y, body.z).rotate(new Quaternionf().rotationZYX(root.zRot, root.yRot, root.xRot)).add(root.x, root.y, root.z);
        Vector3f at = new Vector3f(part.x, part.y, part.z).rotate(torso).add(from);
        float fall = Math.max(0.1F, floor - at.y), land = Mth.sqrt(2.0F * fall / 0.75F), y;
        if (t < land) y = at.y + 0.375F * t * t;
        else {
            float b = (t - land) / 7.0F;
            y = floor - (b < 1.0F ? 4.0F * b * (1.0F - b) * fall * 0.16F : 0.0F);
        }
        float slide = Math.min(1.0F, t / (land + 7.0F));
        Vector3f now = new Vector3f(at.x + side * slide, y, at.z - 3.0F * slide);
        Quaternionf back = new Quaternionf(torso).conjugate();
        Vector3f local = now.sub(from).rotate(back);
        part.setPos(local.x, local.y, local.z);
        Quaternionf turn = new Quaternionf(torso).mul(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot)).slerp(rest, Math.min(1.0F, t / land));
        Vector3f a = euler(back.mul(turn));
        part.setRotation(a.x, a.y, a.z);
    }

    /** Сломанные и заменённые части. */
    private void parts(BetsyEntity entity, float partial) {
        int eye = entity.part(BetsyEntity.EYE);
        hole.visible = eye == BetsyEntity.BROKEN;
        lens.visible = eye == BetsyEntity.PATCHED;
        pupil.visible = eye != BetsyEntity.BROKEN && (eye == BetsyEntity.WHOLE || neck == null);
        arm(entity, partial, BetsyEntity.ARM_LEFT, arm_l, 1.0F);
        arm(entity, partial, BetsyEntity.ARM_RIGHT, arm_r, -1.0F);
    }

    /** Чужую руку рисует отдельный слой, а отбитая ещё секунды три лежит там, где упала. */
    private void arm(BetsyEntity entity, float partial, int part, ModelPart arm, float side) {
        int state = entity.part(part);
        float t = entity.sinceBroken(part, partial);
        arm.visible = state == BetsyEntity.WHOLE || state == BetsyEntity.BROKEN && t < 70.0F;
        if (state != BetsyEntity.BROKEN || !arm.visible || entity.brokePos(part) == null) return;
        // Из осей корпуса в миг удара в нынешние
        float yaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        Quaternionf turn = new Quaternionf().rotationY((entity.brokeYaw(part) - yaw) * -Mth.DEG_TO_RAD);
        turn.set(-turn.x, -turn.y, turn.z, turn.w);
        net.minecraft.world.phys.Vec3 from = entity.brokePos(part).subtract(entity.getPosition(partial));
        Vector3f shift = new Vector3f((float) from.x, (float) from.y, (float) from.z)
                .rotate(new Quaternionf().rotationY((180.0F - yaw) * Mth.DEG_TO_RAD).conjugate()).mul(-16.0F, -16.0F, 16.0F);
        float land = 8.0F, k = Math.min(1.0F, t / land), b = (t - land) / 7.0F, slide = Math.min(1.0F, t / 15.0F);
        float y = t < land ? Mth.lerp(k * k, 1.0F, 22.0F) : 22.0F - (b < 1.0F ? 4.0F * b * (1.0F - b) * 4.0F : 0.0F);
        Vector3f at = new Vector3f(side * (6.0F + 9.0F * slide), y - 24.0F, -5.0F + 4.0F * slide).rotate(turn).add(shift).add(0, 24.0F, 0);
        if (t > 60.0F) at.y += (t - 60.0F) * 0.4F; // уходит под землю
        Quaternionf rootTurn = new Quaternionf().rotationZYX(root.zRot, root.yRot, root.xRot);
        Quaternionf torso = new Quaternionf(rootTurn).mul(new Quaternionf().rotationZYX(body.zRot, body.yRot, body.xRot));
        Vector3f base = new Vector3f(body.x, body.y, body.z).rotate(rootTurn).add(root.x, root.y, root.z);
        Quaternionf back = torso.conjugate();
        Vector3f local = at.sub(base).rotate(back);
        arm.setPos(local.x, local.y, local.z);
        Quaternionf lie = turn.mul(new Quaternionf().rotationZYX(-1.5F * side * k, 0.5F * side + k * 0.6F, -0.4F * (1.0F - k)));
        Vector3f a = euler(back.mul(lie));
        arm.setRotation(a.x, a.y, a.z);
    }

    /** Рисует руки другой формы вместо отбитых: this это модель, чьи руки пошли на замену. */
    void renderSpare(BetsyModel owner, BetsyEntity entity, com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay) {
        ModelPart[] mine = {arm_l, web_l, sheets[0], sheets[1], fore_l, webf_l, sheets[4], sheets[5], hand_l, arm_r, web_r, sheets[2], sheets[3], fore_r, hand_r};
        ModelPart[] his = {owner.arm_l, owner.web_l, owner.sheets[0], owner.sheets[1], owner.fore_l, owner.webf_l, owner.sheets[4], owner.sheets[5], owner.hand_l,
                owner.arm_r, owner.web_r, owner.sheets[2], owner.sheets[3], owner.fore_r, owner.hand_r};
        for (int i = 0; i < mine.length; i++) mine[i].copyFrom(his[i]);
        pose.pushPose();
        owner.root.translateAndRotate(pose);
        owner.body.translateAndRotate(pose);
        for (int side = 0; side < 2; side++) {
            if (entity.part(BetsyEntity.ARM_LEFT + side) != BetsyEntity.PATCHED) continue;
            ModelPart arm = side == 0 ? arm_l : arm_r;
            arm.visible = true;
            arm.render(pose, buffer, light, overlay);
        }
        pose.popPose();
    }

    /** Перепонки колышутся волной от кости к краю, зрачок живёт сам по себе. */
    private void sheetsAndEye(BetsyEntity entity, float partial, float age, float fp, float flap, float air, float hang, float run, float ph) {
        float calm = 0.10F + 0.10F * hang, rush = 0.30F * run + 0.16F * air * (1.0F - flap);
        for (int i = 0; i < sheets.length; i++) {
            float side = i == 2 || i == 3 ? -1.0F : 1.0F, lag = 0.9F * (i % 2) + 0.4F * (i / 2);
            float wave = Mth.sin(age * 0.08F - lag) * calm + Mth.sin(ph * 2.0F - lag * 1.3F) * rush + Mth.sin(age * 1.3F - lag * 1.6F) * 0.10F * Math.max(air, run);
            // На взмахе ткань выгибается против движения крыла
            wave += side * Mth.cos(fp - 0.5F - lag * 0.6F) * 0.42F * flap;
            sheets[i].yRot = wave;
            sheets[i].xRot = Mth.sin(age * 0.11F - lag * 2.0F) * 0.04F;
        }
        float size = entity.eye(2, partial);
        boolean swamp = neck != null;
        pupil.x += entity.eye(0, partial) * (swamp ? 0.75F : 0.62F);
        pupil.y += entity.eye(1, partial) * (swamp ? 0.75F : 0.55F);
        pupil.xScale = swamp ? 0.42F + 0.2F * (1.6F - size) : 0.34F * size;
        pupil.yScale = swamp ? pupil.xScale : 0.34F * size + (entity.isAggressive() ? 0.35F : 0.06F); // в погоне зрачок вертикальный
    }
}
