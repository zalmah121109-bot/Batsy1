package ru.betsy.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import ru.betsy.Platform;
import ru.betsy.BetsyEntity;

public class BetsyRenderer extends MobRenderer<BetsyEntity, BetsyModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Platform.id("betsy"), "main");
    private static final ResourceLocation TEXTURE = Platform.id("textures/entity/betsy.png");
    private static final RenderType GLOW = RenderType.eyes(Platform.id("textures/entity/betsy_glow.png"));

    public BetsyRenderer(EntityRendererProvider.Context context) {
        super(context, new BetsyModel(context.bakeLayer(LAYER)), 0.5F);
        addLayer(new EyesLayer<BetsyEntity, BetsyModel>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(BetsyEntity entity) {
        return TEXTURE;
    }
}
