package ru.betsy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import ru.betsy.Platform;
import ru.betsy.BetsyEntity;

public class BetsyRenderer extends MobRenderer<BetsyEntity, BetsyModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Platform.id("betsy"), "main");
    private static final ResourceLocation TEXTURE = Platform.id("textures/entity/betsy.png");
    private static final RenderType EYE = RenderType.eyes(Platform.id("textures/entity/betsy_eye.png"));
    private static final RenderType GLOW = RenderType.eyes(Platform.id("textures/entity/betsy_glow.png"));

    public BetsyRenderer(EntityRendererProvider.Context context) {
        super(context, new BetsyModel(context.bakeLayer(LAYER)), 0.5F);
        addLayer(new RenderLayer<BetsyEntity, BetsyModel>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, BetsyEntity entity, float swing,
                               float amount, float partial, float age, float headYaw, float headPitch) {
                // В засаде светится только глаз, трещины и жар в груди гаснут
                RenderType type = stealth(entity, partial) > 0.5F ? EYE : GLOW;
                ClientSetup.drawGlow(getParentModel(), pose, buffers.getBuffer(type));
            }
        });
    }

    /** 1, когда висит или затаилась, 0 в остальное время. */
    private static float stealth(BetsyEntity entity, float partial) {
        return Math.max(entity.pose(BetsyEntity.POSE_HANG, partial), entity.pose(BetsyEntity.POSE_HIDE, partial));
    }

    // Затаившееся тело не освещается вовсе: в темноте виден один глаз
    @Override
    protected int getBlockLightLevel(BetsyEntity entity, BlockPos pos) {
        return Math.round(super.getBlockLightLevel(entity, pos) * (1.0F - stealth(entity, 1.0F)));
    }

    @Override
    protected int getSkyLightLevel(BetsyEntity entity, BlockPos pos) {
        return Math.round(super.getSkyLightLevel(entity, pos) * (1.0F - stealth(entity, 1.0F)));
    }

    @Override
    public ResourceLocation getTextureLocation(BetsyEntity entity) {
        return TEXTURE;
    }
}
