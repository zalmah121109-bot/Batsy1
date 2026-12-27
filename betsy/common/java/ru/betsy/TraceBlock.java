package ru.betsy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** След Бэтси: царапины на стене (FACING смотрит на стену) или грязные отпечатки на полу. Со временем исчезает. */
public class TraceBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape FLOOR = Block.box(0, 0, 0, 16, 1, 16);
    private static final VoxelShape NORTH = Block.box(0, 0, 0, 16, 16, 1), SOUTH = Block.box(0, 0, 15, 16, 16, 16),
            WEST = Block.box(0, 0, 0, 1, 16, 16), EAST = Block.box(15, 0, 0, 16, 16, 16);
    private final boolean floor;

    public TraceBlock(boolean floor) {
        super(BlockBehaviour.Properties.of().noCollission().instabreak().noLootTable().replaceable().randomTicks()
                .pushReaction(PushReaction.DESTROY).sound(floor ? SoundType.MUD : SoundType.WOOD));
        this.floor = floor;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (floor) return FLOOR;
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction to = floor ? Direction.DOWN : state.getValue(FACING);
        BlockPos support = pos.relative(to);
        return level.getBlockState(support).isFaceSturdy(level, support, to.getOpposite());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(12) == 0) level.removeBlock(pos, false);
    }
}
