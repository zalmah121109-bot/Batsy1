package ru.zubr.ruins.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;

/** Обломки кувыркаются в полёте, каждый по-своему. */
class DebrisRenderer extends FallingBlockRenderer {
    DebrisRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FallingBlockEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        RandomSource r = RandomSource.create(e.getId() * 341873L);
        float t = e.tickCount + partial, k = t * t / (t + 9.0F);
        pose.pushPose();
        pose.translate(0.0D, 0.5D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees((r.nextFloat() - 0.5F) * 17.0F * k));
        pose.mulPose(Axis.ZP.rotationDegrees((r.nextFloat() - 0.5F) * 17.0F * k));
        pose.mulPose(Axis.YP.rotationDegrees((r.nextFloat() - 0.5F) * 9.0F * k));
        pose.translate(0.0D, -0.5D, 0.0D);
        super.render(e, yaw, partial, pose, buffers, light);
        pose.popPose();
    }
}
