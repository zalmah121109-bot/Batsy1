package ru.betsy.client;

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
