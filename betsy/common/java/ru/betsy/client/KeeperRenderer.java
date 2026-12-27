package ru.betsy.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import ru.betsy.Platform;
import ru.betsy.KeeperEntity;

public class KeeperRenderer extends MobRenderer<KeeperEntity, KeeperModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Platform.id("keeper"), "main");
    private static final ResourceLocation TEXTURE = Platform.id("textures/entity/keeper.png");
    private static final RenderType GLOW = RenderType.eyes(Platform.id("textures/entity/keeper_glow.png"));

    public KeeperRenderer(EntityRendererProvider.Context context) {
        super(context, new KeeperModel(context.bakeLayer(LAYER)), 0.0F);
        addLayer(new EyesLayer<KeeperEntity, KeeperModel>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(KeeperEntity entity) {
        return TEXTURE;
    }
}
