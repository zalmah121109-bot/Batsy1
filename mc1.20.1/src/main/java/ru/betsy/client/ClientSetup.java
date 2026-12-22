package ru.betsy.client;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import ru.betsy.BetsyMod;

public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus bus) {
        bus.addListener(ClientSetup::renderers);
        bus.addListener(ClientSetup::layers);
        MinecraftForge.EVENT_BUS.addListener(ClientSetup::gui);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BetsyMod.SKREZHET.get(), BetsyRenderer::new);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BetsyRenderer.LAYER, BetsyModel::createLayer);
    }

    private static void gui(RenderGuiEvent.Post event) {
        ScareOverlay.render(event.getGuiGraphics());
    }
}
