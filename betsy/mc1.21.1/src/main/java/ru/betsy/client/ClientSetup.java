package ru.betsy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import ru.betsy.BetsyMod;

public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus bus) {
        bus.addListener(ClientSetup::renderers);
        bus.addListener(ClientSetup::layers);
        NeoForge.EVENT_BUS.addListener(ClientSetup::gui);
    }

    public static void drawGlow(BetsyModel model, PoseStack pose, VertexConsumer buffer) {
        model.renderToBuffer(pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BetsyMod.SKREZHET.get(), BetsyRenderer::new);
        event.registerEntityRenderer(BetsyMod.WINDER.get(), WinderRenderer::new);
        event.registerEntityRenderer(BetsyMod.KEEPER.get(), KeeperRenderer::new);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BetsyRenderer.LAYER, BetsyModel::createLayer);
        event.registerLayerDefinition(BetsyRenderer.WRECK_LAYER, WreckLayer::create);
        event.registerLayerDefinition(BetsyRenderer.SWAMP_LAYER, SwampLayer::create);
        event.registerLayerDefinition(WinderRenderer.LAYER, WinderModel::createLayer);
        event.registerLayerDefinition(KeeperRenderer.LAYER, KeeperModel::createLayer);
    }

    private static void gui(RenderGuiEvent.Post event) {
        ScareOverlay.render(event.getGuiGraphics());
    }
}
