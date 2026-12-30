package ru.zubr.earth;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.zubr.earth.client.EarthClient;

/** Земля живая: трясётся, расходится трещинами и выпускает лаву. */
@Mod(ZubrEarth.ID)
public class ZubrEarth {
    public static final String ID = "zubrearth";

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, ID);

    /** Столб дыма, искры, хлопья пепла и клуб, что стелется по склону. */
    public static final Supplier<SimpleParticleType> PLUME = particle("plume"), EMBER = particle("ember"), FLAKE = particle("flake"), SURGE_CLOUD = particle("surge");
    public static final Supplier<SoundEvent> RUMBLE = sound("rumble"), BOOM = sound("boom"), WHISTLE = sound("whistle"), ROAR = sound("roar"), SPLIT = sound("split");
    public static final Supplier<EntityType<BombEntity>> BOMB = ENTITIES.register("bomb",
            () -> EntityType.Builder.<BombEntity>of(BombEntity::new, MobCategory.MISC).sized(0.9F, 0.9F).clientTrackingRange(12).updateInterval(3).noSave().fireImmune().build("bomb"));
    public static final Supplier<EntityType<SurgeEntity>> SURGE = ENTITIES.register("surge",
            () -> EntityType.Builder.<SurgeEntity>of(SurgeEntity::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(20).noSave().fireImmune().build("surge"));
    public static final Supplier<Block> ASH = BLOCKS.register("ash", AshBlock::new);
    public static final Supplier<Item> ASH_ITEM = ITEMS.register("ash", () -> new BlockItem(ASH.get(), new Item.Properties()));
    public static final Supplier<Item> SEISMOGRAPH = ITEMS.register("seismograph", SeismographItem::new);
    public static final Supplier<StructureType<VolcanoStructure>> VOLCANO = STRUCTURES.register("volcano", () -> new StructureType<VolcanoStructure>() {
        @Override
        public MapCodec<VolcanoStructure> codec() {
            return VolcanoStructure.CODEC;
        }
    });
    public static final Supplier<StructurePieceType> VOLCANO_PIECE = PIECES.register("volcano", () -> VolcanoStructure.Piece::new);
    public static final ResourceKey<Structure> VOLCANO_KEY = ResourceKey.create(Registries.STRUCTURE, id("volcano"));

    public static GameRules.Key<GameRules.BooleanValue> RULE;

    public ZubrEarth(IEventBus bus) {
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        STRUCTURES.register(bus);
        PIECES.register(bus);
        RULE = GameRules.register("zubrDisasters", GameRules.Category.UPDATES, GameRules.BooleanValue.create(true));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(SEISMOGRAPH.get());
            if (e.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) e.accept(ASH_ITEM.get());
        });
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(Shake.TYPE, Shake.CODEC, (p, c) -> c.enqueueWork(() -> EarthClient.shake(p.power()))));
        NeoForge.EVENT_BUS.addListener(Earth::levelTick);
        NeoForge.EVENT_BUS.addListener(Earth::commands);
        if (FMLEnvironment.dist.isClient()) EarthClient.init(bus);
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
