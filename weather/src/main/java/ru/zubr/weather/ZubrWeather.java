package ru.zubr.weather;

import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.zubr.weather.client.WeatherClient;

/** Обычная гроза становится ураганом, метелью или песчаной бурей, смотря где стоит игрок. */
@Mod(ZubrWeather.ID)
public class ZubrWeather {
    public static final String ID = "zubrweather";

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);

    public static final Supplier<SimpleParticleType> SAND = particle("sand"), FLAKE = particle("flake"), LEAF = particle("leaf"), MIST = particle("mist"), FUNNEL = particle("funnel");
    public static final Supplier<SoundEvent> STORM_LOOP = sound("storm"), SAND_LOOP = sound("sandstorm"), BLIZZARD_LOOP = sound("blizzard"), TORNADO_LOOP = sound("tornado");
    public static final Supplier<EntityType<TornadoEntity>> TORNADO = ENTITIES.register("tornado",
            () -> EntityType.Builder.<TornadoEntity>of(TornadoEntity::new, MobCategory.MISC)
                    .sized(3.0F, 8.0F).clientTrackingRange(12).updateInterval(2).fireImmune().noSave().build("tornado"));

    public ZubrWeather(IEventBus bus) {
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        ENTITIES.register(bus);
        NeoForge.EVENT_BUS.addListener(StormServer::levelTick);
        NeoForge.EVENT_BUS.addListener(StormServer::commands);
        if (FMLEnvironment.dist.isClient()) WeatherClient.init(bus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static Supplier<SimpleParticleType> particle(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(true));
    }

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }
}
