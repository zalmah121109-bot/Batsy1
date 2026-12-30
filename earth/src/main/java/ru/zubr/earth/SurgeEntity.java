package ru.zubr.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Раскалённая туча: скатывается по склону и сжигает всё живое. Убежать трудно, а стены и вода спасают. */
public class SurgeEntity extends Entity {
    private double dx = 1.0D, dz;
    private int life = 130;

    public SurgeEntity(EntityType<? extends SurgeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static void release(ServerLevel level, Vec3 from, double angle, int life) {
        SurgeEntity s = new SurgeEntity(ZubrEarth.SURGE.get(), level);
        s.setPos(from);
        s.dx = Math.cos(angle);
        s.dz = Math.sin(angle);
        s.life = life;
        level.addFreshEntity(s);
        level.playSound(null, from.x, from.y, from.z, ZubrEarth.ROAR.get(), SoundSource.BLOCKS, 8.0F, 0.7F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        double fast = 0.62D * Math.min(1.0D, (life - tickCount) / 40.0D + 0.25D), x = getX() + dx * fast, z = getZ() + dz * fast;
        BlockPos g = BlockPos.containing(x, getY() + 3.0D, z);
        if (tickCount > life || !level.isLoaded(g)) {
            discard();
            return;
        }
        double y = Ground.top(level, g.getX(), g.getY(), g.getZ()).getY() + 1.0D;
        setPos(x, Math.max(y, getY() - 1.3D), z);
        double wide = 2.5D + tickCount * 0.035D, side = random.nextGaussian() * wide * 0.6D;
        for (int i = 0; i < 4; i++) Earth.particle(level, ZubrEarth.SURGE_CLOUD.get(), new Vec3(getX() - dz * side + random.nextGaussian() * wide * 0.5D, getY() + random.nextDouble() * 2.5D, getZ() + dx * side + random.nextGaussian() * wide * 0.5D), new Vec3(dx * fast * 0.7D, 0.04D + random.nextDouble() * 0.05D, dz * fast * 0.7D));
        if (tickCount % 5 == 0) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(wide, 3.0D, wide))) {
            // За стеной и под водой не достанет
            if (e.isInWater() || !e.hasLineOfSight(this)) continue;
            e.hurt(damageSources().inFire(), 7.0F);
            e.igniteForSeconds(4.0F);
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        for (int i = 0; i < 26; i++) {
            BlockPos p = BlockPos.containing(getX() + random.nextGaussian() * wide * 0.7D, getY() - 1.0D + random.nextInt(7), getZ() + random.nextGaussian() * wide * 0.7D);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof LeavesBlock) level.removeBlock(p, false);
            else if (s.is(Blocks.GRASS_BLOCK)) level.setBlock(p, Ground.of(Blocks.COARSE_DIRT), 2);
            else if (s.getSoundType() == SoundType.GLASS && random.nextInt(4) == 0) level.destroyBlock(p, false);
            else if (s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty()) {
                if (random.nextInt(50) == 0 && Blocks.FIRE.defaultBlockState().canSurvive(level, p)) level.setBlockAndUpdate(p, Ground.of(Blocks.FIRE));
                else AshBlock.fall(level, p, 2);
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
