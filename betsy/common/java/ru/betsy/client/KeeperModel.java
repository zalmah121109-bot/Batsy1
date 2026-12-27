package ru.betsy.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import ru.betsy.KeeperEntity;

public class KeeperModel extends HierarchicalModel<KeeperEntity> {
    private final ModelPart root, body, head, arm_l, arm_r, lamp;

    public KeeperModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("body").getChild("head");
        arm_l = root.getChild("body").getChild("arm_l");
        arm_r = root.getChild("body").getChild("arm_r");
        lamp = root.getChild("body").getChild("arm_r").getChild("lamp");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(31, 0).addBox(-4.0F, -16.0F, -2.5F, 8.0F, 14.0F, 5.0F)
                .texOffs(0, 0).addBox(-4.5F, -2.0F, -3.0F, 9.0F, 24.0F, 6.0F)
                .texOffs(82, 31).addBox(-5.5F, -16.5F, -3.0F, 11.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-3.5F, -8.0F, -4.0F, 7.0F, 8.0F, 7.0F)
                .texOffs(0, 46).addBox(-3.0F, -7.6F, -5.0F, 6.0F, 8.0F, 1.0F)
                .texOffs(0, 31).addBox(-6.5F, -8.5F, -7.0F, 13.0F, 1.0F, 13.0F)
                .texOffs(53, 31).addBox(-3.5F, -13.0F, -3.5F, 7.0F, 5.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -16.0F, -0.5F, 0.1745F, 0.0F, 0.0F));
        PartDefinition arm_l = body.addOrReplaceChild("arm_l", CubeListBuilder.create()
                .texOffs(58, 0).addBox(-1.0F, -1.0F, -1.5F, 3.0F, 15.0F, 3.0F)
                .texOffs(28, 46).addBox(-0.6F, 14.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(5.0F, -14.0F, 0.0F, 0.0F, 0.0F, -0.0524F));
        PartDefinition arm_r = body.addOrReplaceChild("arm_r", CubeListBuilder.create()
                .texOffs(71, 0).addBox(-2.0F, -1.0F, -1.5F, 3.0F, 15.0F, 3.0F)
                .texOffs(37, 46).addBox(-1.4F, 14.0F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, -14.0F, 0.0F, -1.0821F, 0.0F, 0.0698F));
        PartDefinition lamp = arm_r.addOrReplaceChild("lamp", CubeListBuilder.create()
                .texOffs(80, 46).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(46, 46).addBox(-2.0F, 3.0F, -2.0F, 4.0F, 1.0F, 4.0F)
                .texOffs(15, 46).addBox(-1.5F, 4.0F, -1.5F, 3.0F, 4.0F, 3.0F)
                .texOffs(63, 46).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(-0.4F, 16.5F, 0.0F, 1.0821F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(KeeperEntity e, float swing, float amount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot += headYaw * Mth.DEG_TO_RAD;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
        head.zRot += Mth.sin(age * 0.021F) * 0.07F;
        body.xRot += Mth.sin(age * 0.04F) * 0.012F;
        arm_l.xRot += Mth.cos(swing * 0.5F) * 0.5F * amount;
        arm_r.xRot += Mth.sin(age * 0.05F) * 0.03F;
        lamp.zRot += Mth.sin(age * 0.07F) * 0.10F;
        lamp.xRot -= Mth.sin(age * 0.05F) * 0.03F;
    }
}
