package ru.betsy;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/** Следы присутствия: она была здесь, пока игрок не смотрел. */
public final class Traces {
    private Traces() {}

    /** Пробует оставить один случайный след рядом с игроком, вне его поля зрения. */
    public static boolean leave(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return false;
        int first = p.getRandom().nextInt(5);
        for (int i = 0; i < 5; i++) {
            boolean done = switch ((first + i) % 5) {
                case 0 -> snuff(p, level);
                case 1 -> openDoor(p, level);
                case 2 -> openChest(p, level);
                case 3 -> scratch(p, level);
                default -> tracks(p, level);
            };
            if (done) return true;
        }
        return false;
    }

    private static boolean unseen(ServerPlayer p, BlockPos pos) {
        return p.getViewVector(1.0F).dot(Vec3.atCenterOf(pos).subtract(p.getEyePosition()).normalize()) < 0.35D;
    }

    private static BlockPos find(ServerPlayer p, ServerLevel level, int range, java.util.function.Predicate<BlockState> test) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-range, -3, -range), c.offset(range, 4, range))) {
            if (test.test(level.getBlockState(pos)) && unseen(p, pos)) found.add(pos.immutable());
        }
        return found.isEmpty() ? null : found.get(p.getRandom().nextInt(found.size()));
    }

    static boolean snuff(ServerPlayer p, ServerLevel level) {
        BlockPos pos = find(p, level, 9, s -> s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH) || s.is(Blocks.LANTERN));
        return pos != null && level.destroyBlock(pos, true);
    }

    static boolean openDoor(ServerPlayer p, ServerLevel level) {
        BlockPos pos = find(p, level, 10, s -> s.is(BlockTags.WOODEN_DOORS) && s.getBlock() instanceof DoorBlock
                && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && !s.getValue(DoorBlock.OPEN));
        if (pos == null) return false;
        BlockState s = level.getBlockState(pos);
        ((DoorBlock) s.getBlock()).setOpen(null, level, s, pos, true);
        return true;
    }

    /** Крышка остаётся поднятой, пока сундук не откроют и не закроют. */
    static boolean openChest(ServerPlayer p, ServerLevel level) {
        BlockPos pos = find(p, level, 10, s -> s.is(Blocks.CHEST));
        if (pos == null) return false;
        level.blockEvent(pos, Blocks.CHEST, 1, 1);
        level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.4F, 0.7F);
        return true;
    }

    static boolean scratch(ServerPlayer p, ServerLevel level) {
        RandomSource r = p.getRandom();
        for (int i = 0; i < 120; i++) {
            BlockPos pos = p.blockPosition().offset(r.nextInt(17) - 8, r.nextInt(3), r.nextInt(17) - 8);
            if (unseen(p, pos) && scratchAt(level, pos, r)) return true;
        }
        return false;
    }

    /** Царапает стену рядом с точкой. Под царапинами должен быть пол, чтобы они не висели посреди обрыва. */
    static boolean scratchAt(ServerLevel level, BlockPos pos, RandomSource r) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).isAir()) return false;
        if (level.getBlockState(pos.below()).isAir() && level.getBlockState(pos.below(2)).isAir()) return false;
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        for (int i = 0; i < 4; i++, d = d.getClockWise()) {
            BlockState s = Platform.scratches().defaultBlockState().setValue(TraceBlock.FACING, d);
            if (s.canSurvive(level, pos)) return level.setBlock(pos, s, Block.UPDATE_ALL);
        }
        return false;
    }

    /** Цепочка отпечатков, ведущая к игроку и обрывающаяся рядом с ним. */
    static boolean tracks(ServerPlayer p, ServerLevel level) {
        double angle = Math.toRadians(p.getYRot() - 90.0F) + (p.getRandom().nextDouble() - 0.5D) * 1.6D;
        Vec3 dir = new Vec3(Math.cos(angle), 0, Math.sin(angle)); // сторона за спиной
        Direction toPlayer = Direction.getNearest(-dir.x, 0, -dir.z);
        int placed = 0;
        for (int i = 2; i <= 9; i++) {
            BlockPos top = BlockPos.containing(p.position().add(dir.scale(i)).add(0, 2, 0));
            for (int dy = 0; dy < 6; dy++) {
                BlockPos pos = top.below(dy);
                BlockState s = Platform.tracks().defaultBlockState().setValue(TraceBlock.FACING, toPlayer);
                if (!level.getBlockState(pos).isAir() || !s.canSurvive(level, pos)) continue;
                if (level.setBlock(pos, s, Block.UPDATE_ALL)) placed++;
                break;
            }
        }
        return placed > 2;
    }

    /** Ближайшая к игроку дверь, нижняя половина. */
    static BlockPos nearestDoor(ServerPlayer p, int range) {
        BlockPos c = p.blockPosition(), best = null;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-range, -3, -range), c.offset(range, 3, range))) {
            BlockState s = p.serverLevel().getBlockState(pos);
            if (!s.is(BlockTags.DOORS) || !s.hasProperty(DoorBlock.HALF) || s.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
            if (best == null || pos.distSqr(c) < best.distSqr(c)) best = pos.immutable();
        }
        return best;
    }
}
