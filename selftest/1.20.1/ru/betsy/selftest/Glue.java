package ru.betsy.selftest;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "betsy", value = Dist.CLIENT)
public class Glue {
    @SubscribeEvent
    public static void client(TickEvent.ClientTickEvent e) { if (e.phase == TickEvent.Phase.END) SelfTest.clientTick(Glue::create); }
    @SubscribeEvent
    public static void server(TickEvent.ServerTickEvent e) { if (e.phase == TickEvent.Phase.END) SelfTest.serverTick(e.getServer()); }
    static void create(LevelSettings s) {
        Minecraft.getInstance().createWorldOpenFlows().createFreshLevel("selftest", s, new WorldOptions(1L, false, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }
}
