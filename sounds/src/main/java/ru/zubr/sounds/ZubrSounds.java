package ru.zubr.sounds;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import ru.zubr.sounds.client.SoundClient;

/** Мод только для игрока: на сервер ставить не нужно. */
@Mod(value = ZubrSounds.ID, dist = Dist.CLIENT)
public class ZubrSounds {
    public static final String ID = "zubrsounds";

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    // Не регистрируются в игре, иначе мод потребовался бы и серверу
    public static final SoundEvent WIND = SoundEvent.createVariableRangeEvent(id("wind"));
    public static final SoundEvent CAVE = SoundEvent.createVariableRangeEvent(id("cave"));
    public static final SoundEvent LEAVES = SoundEvent.createVariableRangeEvent(id("leaves"));
    public static final SoundEvent DRIP = SoundEvent.createVariableRangeEvent(id("drip"));

    public ZubrSounds(IEventBus bus) {
        SoundClient.init();
    }
}
