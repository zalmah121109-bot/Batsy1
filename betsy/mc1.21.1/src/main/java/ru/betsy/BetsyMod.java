package ru.betsy;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.betsy.client.ClientSetup;
import ru.betsy.client.ScareOverlay;

@Mod(BetsyMod.ID)
public class BetsyMod {
    public static final String ID = "betsy";

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);

    public static final Supplier<EntityType<BetsyEntity>> SKREZHET = ENTITIES.register("betsy",
            () -> EntityType.Builder.of(BetsyEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.9F).clientTrackingRange(10).noSave().build("betsy"));
    public static final Supplier<EntityType<WinderEntity>> WINDER = ENTITIES.register("winder",
            () -> EntityType.Builder.of(WinderEntity::new, MobCategory.MONSTER)
                    .sized(0.55F, 0.95F).clientTrackingRange(8).noSave().build("winder"));
    public static final Supplier<EntityType<KeeperEntity>> KEEPER = ENTITIES.register("keeper",
            () -> EntityType.Builder.of(KeeperEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.75F).clientTrackingRange(10).noSave().build("keeper"));
    public static final Supplier<Item> MASK = ITEMS.register("keeper_mask",
            () -> new MaskItem(new Item.Properties().durability(300)));
    public static final Supplier<Item> TOY = ITEMS.register("wind_up_toy",
            () -> new ToyItem(new Item.Properties().durability(6)));
    public static final Supplier<Block> SCRATCHES = BLOCKS.register("scratches", () -> new TraceBlock(false));
    public static final Supplier<Block> TRACKS = BLOCKS.register("muddy_tracks", () -> new TraceBlock(true));
    public static final Supplier<Item> EGG = ITEMS.register("betsy_spawn_egg",
            () -> new DeferredSpawnEggItem(SKREZHET, 0x32293A, 0xFF8A2A, new Item.Properties()));

    public static final Supplier<Item> WINDER_EGG = ITEMS.register("winder_spawn_egg",
            () -> new DeferredSpawnEggItem(WINDER, 0x6B4A32, 0xE8C46A, new Item.Properties()));

    public BetsyMod(IEventBus bus) {
        ModSounds.STEP = sound("step");
        ModSounds.TICKING = sound("ticking");
        ModSounds.BELL = sound("bell");
        ModSounds.VANISH = sound("vanish");
        ModSounds.SCREAM = sound("scream");
        ModSounds.ECHO = sound("echo");
        ModSounds.FLAP = sound("flap");
        ModSounds.HEART = sound("heart");
        ModSounds.BREATH = sound("breath");
        ModSounds.DRONE = sound("drone");
        ModSounds.MORPH = sound("morph");
        ModSounds.KNOCK = sound("knock");
        ModSounds.MUSIC_BOX = sound("music_box");
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        SOUNDS.register(bus);

        bus.addListener(BetsyMod::attributes);
        bus.addListener(BetsyMod::creativeTab);
        bus.addListener(BetsyMod::payloads);
        NeoForge.EVENT_BUS.addListener(BetsyMod::playerTick);
        NeoForge.EVENT_BUS.addListener(BetsyMod::commands);
        if (FMLEnvironment.dist.isClient()) ClientSetup.init(bus);
    }

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Platform.id(name)));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(SKREZHET.get(), BetsyEntity.attributes().build());
        event.put(WINDER.get(), WinderEntity.attributes().build());
        event.put(KEEPER.get(), KeeperEntity.attributes().build());
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(MASK.get());
            event.accept(TOY.get());
        }
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(EGG.get());
            event.accept(WINDER_EGG.get());
        }
    }

    private static void payloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(ScarePayload.TYPE, ScarePayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> ScareOverlay.trigger(payload.variant())));
    }

    private static void playerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) Director.tick(player);
    }

    private static void commands(RegisterCommandsEvent event) {
        ModCommands.register(event.getDispatcher());
    }
}
