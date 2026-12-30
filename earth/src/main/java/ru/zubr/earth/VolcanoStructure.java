package ru.zubr.earth;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Спящий вулкан, который появляется вместе с новым миром. */
public class VolcanoStructure extends Structure {
    public static final MapCodec<VolcanoStructure> CODEC = simpleCodec(VolcanoStructure::new);

    public VolcanoStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ(), low = 999;
        for (int[] d : new int[][]{{0, 0}, {20, 0}, {-20, 0}, {0, 20}, {0, -20}}) low = Math.min(low, c.chunkGenerator().getFirstFreeHeight(x + d[0], z + d[1], Heightmap.Types.OCEAN_FLOOR_WG, c.heightAccessor(), c.randomState()));
        if (low < 55 || low > 130) return Optional.empty();
        int radius = 34 + c.random().nextInt(15);
        Cone cone = new Cone(x, low, z, radius, radius - 2 + c.random().nextInt(8), c.random().nextLong());
        return Optional.of(new GenerationStub(new BlockPos(x, low, z), b -> b.addPiece(new Piece(cone))));
    }

    @Override
    public StructureType<?> type() {
        return ZubrEarth.VOLCANO.get();
    }

    public static class Piece extends StructurePiece {
        final Cone cone;

        Piece(Cone c) {
            super(ZubrEarth.VOLCANO_PIECE.get(), 0, new BoundingBox(c.x() - c.radius() - 6, c.y() - 30, c.z() - c.radius() - 6, c.x() + c.radius() + 6, c.y() + c.height() + 4, c.z() + c.radius() + 6));
            cone = c;
        }

        public Piece(StructurePieceSerializationContext context, CompoundTag t) {
            super(ZubrEarth.VOLCANO_PIECE.get(), t);
            cone = new Cone(t.getInt("cx"), t.getInt("cy"), t.getInt("cz"), t.getInt("cr"), t.getInt("ch"), t.getLong("cs"));
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag t) {
            t.putInt("cx", cone.x());
            t.putInt("cy", cone.y());
            t.putInt("cz", cone.z());
            t.putInt("cr", cone.radius());
            t.putInt("ch", cone.height());
            t.putLong("cs", cone.seed());
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos origin) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++)
                for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                    int top = cone.top(x, z);
                    boolean vent = cone.away(x, z) < 2.3D;
                    if (top < 0) continue;
                    // Вниз до земли, чтобы на склоне холма вулкан не висел
                    int hard = 0;
                    for (int h = top; h > -30 && (hard < 3 || vent && h > -18); h--) {
                        p.set(x, cone.y() + h, z);
                        BlockState now = level.getBlockState(p);
                        if (h < 0 && !vent && Ground.natural(now)) hard++;
                        BlockState s = cone.at(x, h, z, cone.lake());
                        if (s == null) s = Ground.of(net.minecraft.world.level.block.Blocks.TUFF);
                        level.setBlock(p, s, 2);
                    }
                }
        }
    }
}
