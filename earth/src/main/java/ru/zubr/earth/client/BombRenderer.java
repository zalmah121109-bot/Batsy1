package ru.zubr.earth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import ru.zubr.earth.BombEntity;

/** Раскалённый камень в полёте: магма в корке, крутится и светится. */
class BombRenderer extends EntityRenderer<BombEntity> {
    private final BlockRenderDispatcher blocks;

    BombRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(BombEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.tickCount + partial, s = e.size();
        pose.pushPose();
        pose.translate(0.0D, 0.45D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(t * (9.0F + e.getId() % 7)));
        pose.mulPose(Axis.ZP.rotationDegrees(t * (6.0F + e.getId() % 5)));
        pose.scale(s, s * 0.8F, s);
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            if (i == 1) {
                pose.mulPose(Axis.YP.rotationDegrees(45.0F));
                pose.mulPose(Axis.XP.rotationDegrees(40.0F));
                pose.scale(0.82F, 0.82F, 0.82F);
            }
            pose.translate(-0.5D, -0.5D, -0.5D);
            blocks.renderSingleBlock(Blocks.MAGMA_BLOCK.defaultBlockState(), pose, buffers, 0xF000F0, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BombEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
