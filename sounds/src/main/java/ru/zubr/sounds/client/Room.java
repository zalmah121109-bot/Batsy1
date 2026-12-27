package ru.zubr.sounds.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Прощупывает лучами место вокруг игрока: насколько оно закрыто, велико и гулко. */
final class Room {
    private static final int RAYS = 48, PER_TICK = 8;
    private static final double REACH = 40.0D;
    private static final Vec3[] DIR = new Vec3[RAYS];

    static {
        for (int i = 0; i < RAYS; i++) {
            double y = 1.0D - 2.0D * (i + 0.5D) / RAYS, r = Math.sqrt(1.0D - y * y), a = i * 2.399963D;
            DIR[i] = new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
        }
    }

    private final float[] dist = new float[RAYS], hard = new float[RAYS];
    private int next;
    /** Плавные значения от 0 до 1. */
    float closed, size, hardness;

    void tick(ClientLevel level, LocalPlayer p) {
        Vec3 eye = p.getEyePosition();
        for (int k = 0; k < PER_TICK; k++) {
            int i = next;
            next = (next + 1) % RAYS;
            BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(DIR[i].scale(REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hit.getType() == HitResult.Type.MISS) {
                dist[i] = -1.0F;
                continue;
            }
            dist[i] = (float) hit.getLocation().distanceTo(eye);
            hard[i] = hardness(level, hit.getBlockPos());
        }
        float n = 0.0F, sum = 0.0F, h = 0.0F;
        for (int i = 0; i < RAYS; i++) {
            if (dist[i] < 0.0F) continue;
            n++;
            sum += dist[i];
            h += hard[i];
        }
        // Поле тоже закрыто снизу, поэтому половина лучей ещё ничего не значит
        float wantClosed = Mth.clamp((n / RAYS - 0.62F) / 0.36F, 0.0F, 1.0F);
        float wantSize = n == 0.0F ? 0.0F : Mth.clamp((sum / n - 1.5F) / 15.0F, 0.0F, 1.0F);
        float wantHard = n == 0.0F ? 0.0F : h / n;
        closed += (wantClosed - closed) * 0.12F;
        size += (wantSize - size) * 0.10F;
        hardness += (wantHard - hardness) * 0.10F;
    }

    /** Камень звенит, дерево глуше, шерсть и листва гасят звук. */
    private static float hardness(ClientLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        SoundType t = s.getSoundType(level, pos, null);
        if (t == SoundType.WOOL || t == SoundType.GRASS || t == SoundType.SNOW || t == SoundType.MOSS || t == SoundType.MOSS_CARPET || t == SoundType.CHERRY_LEAVES || t == SoundType.AZALEA_LEAVES) return 0.1F;
        if (t == SoundType.WOOD || t == SoundType.GRAVEL || t == SoundType.SAND || t == SoundType.BAMBOO_WOOD || t == SoundType.CHERRY_WOOD || t == SoundType.NETHER_WOOD) return 0.4F;
        return 1.0F;
    }
}
