package ru.zubr.ruins;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.zubr.ruins.client.RuinsClient;

/** Постройки держатся на опорах. Подруби их, и всё, что на них стояло, рухнет. */
@Mod(ZubrRuins.ID)
public class ZubrRuins {
    public static final String ID = "zubrruins";

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);

    public static final Supplier<ParticleType<ColorParticleOption>> DUST = colored("dust"), MARK = colored("mark");
    public static final Supplier<SoundEvent> CREAK = sound("creak"), CRACK = sound("crack"), COLLAPSE = sound("collapse"), THUD = sound("thud"), QUAKE = sound("quake");
    public static final Supplier<EntityType<DebrisEntity>> DEBRIS = ENTITIES.register("debris",
            () -> EntityType.Builder.<DebrisEntity>of(DebrisEntity::new, MobCategory.MISC).sized(0.96F, 0.96F).clientTrackingRange(8).updateInterval(10).build("debris"));
    public static final Supplier<EntityType<ToppleEntity>> TOPPLE = ENTITIES.register("topple",
            () -> EntityType.Builder.<ToppleEntity>of(ToppleEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(200).noSave().fireImmune().build("topple"));
    public static final Supplier<Item> HAMMER = ITEMS.register("sledgehammer", HammerItem::new), GAUGE = ITEMS.register("spirit_level", GaugeItem::new);

    public static GameRules.Key<GameRules.BooleanValue> RULE;

    public ZubrRuins(IEventBus bus) {
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        ENTITIES.register(bus);
        ITEMS.register(bus);
        RULE = GameRules.register("zubrRuins", GameRules.Category.UPDATES, GameRules.BooleanValue.create(true));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(HAMMER.get());
                e.accept(GAUGE.get());
            }
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(Shake.TYPE, Shake.CODEC, (p, c) -> c.enqueueWork(() -> RuinsClient.shake(p.power()))));
        NeoForge.EVENT_BUS.addListener(Ruins::levelTick);
        NeoForge.EVENT_BUS.addListener(Ruins::breaking);
        NeoForge.EVENT_BUS.addListener(Ruins::exploded);
        NeoForge.EVENT_BUS.addListener(Ruins::commands);
        if (FMLEnvironment.dist.isClient()) RuinsClient.init(bus);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static Supplier<ParticleType<ColorParticleOption>> colored(String name) {
        return PARTICLES.register(name, () -> new ParticleType<ColorParticleOption>(true) {
            @Override
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        });
    }

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }
}
