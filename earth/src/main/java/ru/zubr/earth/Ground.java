package ru.zubr.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/** Что из блоков считать землёй: только её рвёт разлом и прожигает лава. */
final class Ground {
    private Ground() {}

    static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.SNOW) || s.is(Tags.Blocks.GRAVELS)
                || s.is(Tags.Blocks.ORES) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.CALCITE) || s.is(Blocks.DRIPSTONE_BLOCK) || rock(s);
    }

    /** Порода вулкана. */
    static boolean rock(BlockState s) {
        return s.is(Blocks.BASALT) || s.is(Blocks.SMOOTH_BASALT) || s.is(Blocks.BLACKSTONE) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.TUFF) || s.is(Blocks.OBSIDIAN);
    }

    /** Трава, листва, пепел: этому лава и трещина не помеха. */
    static boolean soft(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.getBlock() instanceof LeavesBlock || s.is(ZubrEarth.ASH.get()) || !s.blocksMotion() && s.getFluidState().isEmpty();
    }

    /** Верхний твёрдый блок столбца, не выше from. */
    static BlockPos top(LevelReader level, int x, int from, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, from, z);
        while (p.getY() > level.getMinBuildHeight() + 2 && soft(level.getBlockState(p))) p.move(0, -1, 0);
        return p.immutable();
    }

    static BlockState of(Block b) {
        return b.defaultBlockState();
    }
}
