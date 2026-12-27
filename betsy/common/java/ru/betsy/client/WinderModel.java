package ru.betsy.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import ru.betsy.WinderEntity;

public class WinderModel extends HierarchicalModel<WinderEntity> {
    private final ModelPart root, body, key, head, ear_l, ear_r, arm_l, arm_r, leg_l, leg_r;

    public WinderModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        key = root.getChild("body").getChild("key");
        head = root.getChild("body").getChild("head");
        ear_l = root.getChild("body").getChild("head").getChild("ear_l");
        ear_r = root.getChild("body").getChild("head").getChild("ear_r");
        arm_l = root.getChild("body").getChild("arm_l");
        arm_r = root.getChild("body").getChild("arm_r");
        leg_l = root.getChild("leg_l");
        leg_r = root.getChild("leg_r");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(29, 0).addBox(-3.0F, -6.0F, -2.5F, 6.0F, 6.0F, 5.0F)
                .texOffs(88, 0).addBox(-3.5F, -1.0F, -3.0F, 7.0F, 1.0F, 6.0F)
                .texOffs(39, 14).addBox(-1.5F, -5.0F, -3.0F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 17.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition key = body.addOrReplaceChild("key", CubeListBuilder.create()
                .texOffs(48, 14).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(57, 14).addBox(-2.5F, -1.0F, 3.0F, 5.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.5F, 2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -6.0F, -3.5F, 7.0F, 6.0F, 7.0F)
                .texOffs(70, 14).addBox(-1.5F, -2.6F, -4.5F, 3.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition ear_l = head.addOrReplaceChild("ear_l", CubeListBuilder.create()
                .texOffs(115, 0).addBox(-1.5F, -5.0F, -0.5F, 3.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(2.6F, -5.0F, 0.0F, 0.0F, -0.2094F, 0.4189F));
        PartDefinition ear_r = head.addOrReplaceChild("ear_r", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-1.5F, -5.0F, -0.5F, 3.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-2.6F, -5.0F, 0.0F, 0.0F, 0.2094F, -0.4189F));
        PartDefinition arm_l = body.addOrReplaceChild("arm_l", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-0.5F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(3.5F, -5.0F, 0.0F, 0.0F, 0.0F, -0.1396F));
        PartDefinition arm_r = body.addOrReplaceChild("arm_r", CubeListBuilder.create()
                .texOffs(61, 0).addBox(-1.5F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(-3.5F, -5.0F, 0.0F, 0.0F, 0.0F, 0.1396F));
        PartDefinition leg_l = root.addOrReplaceChild("leg_l", CubeListBuilder.create()
                .texOffs(70, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                .texOffs(9, 14).addBox(-1.3F, 6.0F, -2.2F, 2.6F, 1.0F, 4.0F), PartPose.offsetAndRotation(1.6F, 17.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leg_r = root.addOrReplaceChild("leg_r", CubeListBuilder.create()
                .texOffs(79, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                .texOffs(24, 14).addBox(-1.3F, 6.0F, -2.2F, 2.6F, 1.0F, 4.0F), PartPose.offsetAndRotation(-1.6F, 17.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WinderEntity e, float swing, float amount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot += headYaw * Mth.DEG_TO_RAD * 0.7F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        float walk = swing * 1.6F;
        leg_l.xRot = Mth.cos(walk) * 1.3F * amount;
        leg_r.xRot = -leg_l.xRot;
        // На бегу тянет лапы вперёд
        arm_l.xRot = -1.5F * Math.min(1.0F, amount * 1.6F) + Mth.sin(walk) * 0.25F * amount;
        arm_r.xRot = -1.5F * Math.min(1.0F, amount * 1.6F) - Mth.sin(walk) * 0.25F * amount;
        body.zRot = Mth.sin(walk) * 0.12F * amount;
        key.zRot = swing * 1.1F; // ключ крутится, только когда она идёт
        if (attackTime > 0.0F) head.xRot -= Mth.sin(attackTime * Mth.PI) * 0.6F;
    }
}
