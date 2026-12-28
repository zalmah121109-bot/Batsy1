package ru.zubr.ruins.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaternionf;
import ru.zubr.ruins.ToppleEntity;

/** Рисует падающую громаду, как будто она ещё стоит, и наклоняет её целиком. */
class ToppleRenderer extends EntityRenderer<ToppleEntity> {
    private final BlockRenderDispatcher blocks;
    /** Блоки, у которых видна хоть одна грань. */
    private final WeakHashMap<ToppleEntity, int[]> shell = new WeakHashMap<>();

    ToppleRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(ToppleEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (e.cells.length == 0) return;
        Piece view = new Piece(e);
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationAxis(Mth.lerp(partial, e.angleOld, e.angle), e.dirZ, 0.0F, -e.dirX));
        RandomSource random = RandomSource.create();
        for (int i : shell.computeIfAbsent(e, ToppleRenderer::shell)) {
            if (e.lost[i]) continue;
            BlockState s = e.states[i];
            BlockPos p = e.cells[i];
            if (s.getRenderShape() != RenderShape.MODEL) continue;
            BakedModel model = blocks.getBlockModel(s);
            long seed = s.getSeed(p);
            pose.pushPose();
            pose.translate(p.getX() - e.getX(), p.getY() - e.getY(), p.getZ() - e.getZ());
            for (RenderType type : model.getRenderTypes(s, RandomSource.create(seed), ModelData.EMPTY))
                blocks.getModelRenderer().tesselateBlock(view, model, s, p, pose, buffers.getBuffer(RenderTypeHelper.getMovingBlockRenderType(type)), true, random, seed, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, type);
            pose.popPose();
        }
        pose.popPose();
    }

    private static int[] shell(ToppleEntity e) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int i = 0; i < e.cells.length; i++) {
            boolean seen = false;
            for (Direction d : Direction.values()) {
                int j = e.index.get(e.cells[i].relative(d).asLong());
                seen |= j < 0 || !e.states[j].canOcclude();
            }
            if (seen) out.add(i);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override
    public ResourceLocation getTextureLocation(ToppleEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    /** Мир из одних только блоков громады: по нему отсекаются внутренние грани и считаются углы. */
    private record Piece(ToppleEntity e) implements BlockAndTintGetter {
        @Override
        public float getShade(Direction d, boolean shade) {
            return e.level().getShade(d, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return e.level().getLightEngine();
        }

        @Override
        public int getBlockTint(BlockPos p, ColorResolver c) {
            return e.level().getBlockTint(p, c);
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos p) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos p) {
            int i = e.index.get(p.asLong());
            return i < 0 || e.lost[i] ? Blocks.AIR.defaultBlockState() : e.states[i];
        }

        @Override
        public FluidState getFluidState(BlockPos p) {
            return Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public int getHeight() {
            return e.level().getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return e.level().getMinBuildHeight();
        }
    }
}
