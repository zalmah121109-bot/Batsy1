package ru.betsy.selftest;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.core.registries.Registries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = "betsy", value = Dist.CLIENT)
public class Glue {
    @SubscribeEvent
    public static void client(ClientTickEvent.Post e) { SelfTest.clientTick(Glue::create); }
    @SubscribeEvent
    public static void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre e) { Film.frame(e.getPartialTick().getGameTimeDeltaPartialTick(false)); }
    @SubscribeEvent
    public static void server(ServerTickEvent.Post e) { SelfTest.serverTick(e.getServer()); }
    static void create(LevelSettings s) {
        Minecraft mc = Minecraft.getInstance();
        mc.createWorldOpenFlows().createFreshLevel("selftest", s, new WorldOptions(1L, false, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
    }
}
