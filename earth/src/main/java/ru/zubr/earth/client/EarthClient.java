package ru.zubr.earth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import ru.zubr.earth.ZubrEarth;

public final class EarthClient {
    private EarthClient() {}

    private static float power, old;

    public static void init(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(ZubrEarth.BOMB.get(), BombRenderer::new);
            e.registerEntityRenderer(ZubrEarth.SURGE.get(), NoopRenderer::new);
        });
        bus.addListener((RegisterParticleProvidersEvent e) -> {
            e.registerSpriteSet(ZubrEarth.PLUME.get(), s -> new SmokeParticle.Provider(true, s));
            e.registerSpriteSet(ZubrEarth.SURGE_CLOUD.get(), s -> new SmokeParticle.Provider(false, s));
            e.registerSpriteSet(ZubrEarth.EMBER.get(), s -> new SparkParticle.Provider(true, s));
            e.registerSpriteSet(ZubrEarth.FLAKE.get(), s -> new SparkParticle.Provider(false, s));
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            old = power;
            power = power < 0.01F ? 0.0F : power * 0.90F;
        });
        NeoForge.EVENT_BUS.addListener(EarthClient::camera);
    }

    public static void shake(float strength) {
        power = Math.min(1.2F, Math.max(power, strength));
    }

    private static void camera(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || power <= 0.0F && old <= 0.0F) return;
        // Размер тряски слушается игровой настройки «Искажения»
        float k = Mth.lerp((float) e.getPartialTick(), old, power) * mc.options.screenEffectScale().get().floatValue();
        double t = mc.player.tickCount + e.getPartialTick();
        e.setPitch(e.getPitch() + (float) (Math.sin(t * 2.3D) + Math.sin(t * 3.7D + 1.0D)) * 0.9F * k);
        e.setYaw(e.getYaw() + (float) (Math.sin(t * 2.0D + 2.0D) + Math.sin(t * 3.1D)) * 0.7F * k);
        e.setRoll(e.getRoll() + (float) Math.sin(t * 2.6D + 0.5D) * 1.3F * k);
    }
}
