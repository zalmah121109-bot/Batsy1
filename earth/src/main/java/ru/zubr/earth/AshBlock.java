package ru.zubr.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Слой пепла. Ложится как снег, а смывает его дождь. */
public class AshBlock extends SnowLayerBlock {
    AshBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).replaceable().forceSolidOff().randomTicks().strength(0.1F).sound(SoundType.SAND).pushReaction(PushReaction.DESTROY)
                .isViewBlocking((s, l, p) -> s.getValue(LAYERS) >= 8));
    }

    @Override
    protected void randomTick(BlockState s, ServerLevel level, BlockPos p, RandomSource r) {
        if (!level.isRainingAt(p.above()) || r.nextInt(2) == 0) return;
        if (s.getValue(LAYERS) > 1) level.setBlockAndUpdate(p, s.setValue(LAYERS, s.getValue(LAYERS) - 1));
        else level.removeBlock(p, false);
    }

    /** Подсыпает один слой сверху столбца. */
    static void fall(ServerLevel level, BlockPos p, int most) {
        BlockState s = level.getBlockState(p), ash = ZubrEarth.ASH.get().defaultBlockState(), below = level.getBlockState(p.below());
        if (below.is(ZubrEarth.ASH.get())) {
            if (below.getValue(LAYERS) < most) level.setBlock(p.below(), below.setValue(LAYERS, below.getValue(LAYERS) + 1), 2);
        } else if ((s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty()) && ash.canSurvive(level, p)) level.setBlock(p, ash, 2);
    }
}
