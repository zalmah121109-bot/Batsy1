package ru.zubr.ruins;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/** Из чего блок и как далеко он держится от опоры. */
public final class Matter {
    private Matter() {}

    /** Не участвует в расчёте: воздух, вода, факелы, двери, листва. */
    public static final int NOTHING = 0;
    /** Земля, камень, песок: сами не падают и служат опорой. */
    public static final int GROUND = -1;

    private static final Map<BlockState, Integer> CACHE = new IdentityHashMap<>();
    private static final Set<Block> NATURAL = Set.of(Blocks.CLAY, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.MOSS_BLOCK, Blocks.CALCITE, Blocks.DRIPSTONE_BLOCK, Blocks.SMOOTH_BASALT,
            Blocks.BASALT, Blocks.MAGMA_BLOCK, Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.NETHER_WART_BLOCK, Blocks.WARPED_WART_BLOCK, Blocks.SNOW_BLOCK, Blocks.POWDER_SNOW,
            Blocks.AMETHYST_BLOCK, Blocks.SCULK, Blocks.SCULK_CATALYST, Blocks.MANGROVE_ROOTS, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.FARMLAND, Blocks.DIRT_PATH, Blocks.INFESTED_STONE);

    /** Больше нуля: на сколько блоков вбок от опоры он способен висеть. */
    public static synchronized int of(BlockState s) {
        return CACHE.computeIfAbsent(s, Matter::measure);
    }

    @SuppressWarnings("deprecation")
    private static int measure(BlockState s) {
        Block b = s.getBlock();
        if (s.isAir() || b instanceof LiquidBlock) return NOTHING;
        if (b == Blocks.MOVING_PISTON) return GROUND;
        if (b instanceof LeavesBlock || b instanceof DoorBlock || b instanceof BedBlock || b instanceof SignBlock || b instanceof WallSignBlock || b instanceof AbstractBannerBlock
                || b instanceof ScaffoldingBlock || b instanceof TntBlock || b instanceof BasePressurePlateBlock || b instanceof CactusBlock || b instanceof BambooStalkBlock
                || b instanceof PointedDripstoneBlock || b instanceof ChorusPlantBlock || b instanceof ChorusFlowerBlock || b instanceof CakeBlock || b instanceof LanternBlock
                || b instanceof net.minecraft.world.level.block.piston.PistonBaseBlock || b instanceof net.minecraft.world.level.block.piston.PistonHeadBlock || s.is(BlockTags.FLOWERS) || !s.blocksMotion()) return NOTHING;
        if (b.defaultDestroyTime() < 0.0F || b instanceof FallingBlock || NATURAL.contains(b) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.ICE) || s.is(BlockTags.SNOW) || s.is(BlockTags.NYLIUM) || s.is(BlockTags.CORAL_BLOCKS)
                || s.is(Tags.Blocks.ORES) || s.is(Tags.Blocks.END_STONES) || s.is(Tags.Blocks.GRAVELS)) return GROUND;
        if (glass(s)) return 2;
        if (s.is(BlockTags.LOGS)) return 8;
        SoundType t = s.getSoundType();
        if (t == SoundType.WOOL || t == SoundType.GRASS) return 3;
        if (s.is(BlockTags.PLANKS) || wood(s)) return 6;
        if (t == SoundType.METAL || t == SoundType.NETHERITE_BLOCK || t == SoundType.COPPER || t == SoundType.CHAIN || t == SoundType.LANTERN) return 12;
        String name = b.getDescriptionId();
        if (b.getExplosionResistance() > 1000.0F) return 14;
        if (name.contains("concrete")) return 9;
        if (name.contains("brick") || name.contains("tiles")) return 6;
        return 5;
    }

    public static boolean glass(BlockState s) {
        return s.getSoundType() == SoundType.GLASS;
    }

    public static boolean wood(BlockState s) {
        SoundType t = s.getSoundType();
        return t == SoundType.WOOD || t == SoundType.CHERRY_WOOD || t == SoundType.BAMBOO_WOOD || t == SoundType.NETHER_WOOD || t == SoundType.STEM || t == SoundType.LADDER;
    }

    /** Кладка при падении трескается. */
    public static BlockState rubble(BlockState s, float luck) {
        if (luck > 0.55F) return s;
        if (s.is(Blocks.STONE_BRICKS)) return (luck < 0.2F ? Blocks.COBBLESTONE : Blocks.CRACKED_STONE_BRICKS).defaultBlockState();
        if (s.is(Blocks.DEEPSLATE_BRICKS)) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        if (s.is(Blocks.DEEPSLATE_TILES)) return Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
        if (s.is(Blocks.NETHER_BRICKS)) return Blocks.CRACKED_NETHER_BRICKS.defaultBlockState();
        if (s.is(Blocks.POLISHED_BLACKSTONE_BRICKS)) return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        if (s.is(Blocks.SMOOTH_STONE)) return Blocks.COBBLESTONE.defaultBlockState();
        return s;
    }
}
