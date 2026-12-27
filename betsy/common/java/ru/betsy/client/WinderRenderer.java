package ru.betsy.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import ru.betsy.Platform;
import ru.betsy.WinderEntity;

public class WinderRenderer extends MobRenderer<WinderEntity, WinderModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Platform.id("winder"), "main");
    private static final ResourceLocation TEXTURE = Platform.id("textures/entity/winder.png");
    private static final RenderType GLOW = RenderType.eyes(Platform.id("textures/entity/winder_glow.png"));

    public WinderRenderer(EntityRendererProvider.Context context) {
        super(context, new WinderModel(context.bakeLayer(LAYER)), 0.28F);
        addLayer(new EyesLayer<WinderEntity, WinderModel>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(WinderEntity entity) {
        return TEXTURE;
    }
}
