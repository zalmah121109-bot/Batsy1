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
    public static final ModelLayerLocation SWAMP_LAYER = new ModelLayerLocation(Platform.id("betsy_swamp"), "main");
    public static final ModelLayerLocation WRECK_LAYER = new ModelLayerLocation(Platform.id("betsy_wreck"), "main");
    private static final ResourceLocation WRECK_TEXTURE = Platform.id("textures/entity/betsy_wreck.png");
    private static final RenderType WRECK_GLOW = RenderType.eyes(Platform.id("textures/entity/betsy_wreck_glow.png"));
    private static final ResourceLocation TEXTURE = Platform.id("textures/entity/betsy.png");
    private static final ResourceLocation SWAMP_TEXTURE = Platform.id("textures/entity/betsy_swamp.png");
    private static final RenderType SWAMP_EYE = RenderType.eyes(Platform.id("textures/entity/betsy_swamp_eye.png"));
    private static final RenderType EYE = RenderType.eyes(Platform.id("textures/entity/betsy_eye.png"));
    private static final RenderType GLOW = RenderType.eyes(Platform.id("textures/entity/betsy_glow.png"));

    private final BetsyModel firstForm, secondForm, wreck;

    public BetsyRenderer(EntityRendererProvider.Context context) {
        super(context, new BetsyModel(context.bakeLayer(LAYER)), 0.5F);
        firstForm = getModel();
        secondForm = new BetsyModel(context.bakeLayer(SWAMP_LAYER));
        wreck = new BetsyModel(context.bakeLayer(WRECK_LAYER));
        // Замена отбитых рук: сняла с другой своей формы
        addLayer(new RenderLayer<BetsyEntity, BetsyModel>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, BetsyEntity entity, float swing,
                               float amount, float partial, float age, float headYaw, float headPitch) {
                if (entity.isInvisible() || entity.part(BetsyEntity.ARM_LEFT) != BetsyEntity.PATCHED && entity.part(BetsyEntity.ARM_RIGHT) != BetsyEntity.PATCHED) return;
                boolean second = entity.isSecondForm();
                (second ? firstForm : secondForm).renderSpare(getParentModel(), entity, pose,
                        buffers.getBuffer(RenderType.entityCutoutNoCull(second ? TEXTURE : SWAMP_TEXTURE)), light, getOverlayCoords(entity, 0.0F));
            }
        });
        addLayer(new RenderLayer<BetsyEntity, BetsyModel>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, BetsyEntity entity, float swing,
                               float amount, float partial, float age, float headYaw, float headPitch) {
                if (!entity.eyeLit()) return;
                // В засаде светится только глаз, трещины и жар в груди гаснут
                RenderType type = entity.isSecondForm() ? SWAMP_EYE : stealth(entity, partial) > 0.5F ? EYE : entity.isWreck() ? WRECK_GLOW : GLOW;
                ClientSetup.drawGlow(getParentModel(), pose, buffers.getBuffer(type));
            }
        });
    }

    @Override
    public void render(BetsyEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model = entity.isWreck() ? wreck : entity.isSecondForm() ? secondForm : firstForm;
        super.render(entity, yaw, partial, pose, buffers, light);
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
        return entity.isWreck() ? WRECK_TEXTURE : entity.isSecondForm() ? SWAMP_TEXTURE : TEXTURE;
    }
}
