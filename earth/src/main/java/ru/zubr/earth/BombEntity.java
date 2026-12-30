package ru.zubr.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Вулканическая бомба: раскалённый камень, летит по дуге и рвётся при ударе. */
public class BombEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(BombEntity.class, EntityDataSerializers.FLOAT);
    private boolean whistled;

    public BombEntity(EntityType<? extends BombEntity> type, Level level) {
        super(type, level);
    }

    static void launch(ServerLevel level, Vec3 from, Vec3 v, float size) {
        BombEntity b = new BombEntity(ZubrEarth.BOMB.get(), level);
        b.setPos(from);
        b.setDeltaMovement(v);
        b.entityData.set(SIZE, size);
        level.addFreshEntity(b);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement(), at = position(), to = at.add(v);
        if (level() instanceof ServerLevel level) {
            HitResult hit = level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() != HitResult.Type.MISS && tickCount > 6) {
                burst(level, hit.getLocation());
                return;
            }
            if (tickCount > 400 || getY() < level.getMinBuildHeight()) discard();
            if (!whistled && v.y < -0.5D) {
                whistled = true;
                level.playSound(null, blockPosition(), ZubrEarth.WHISTLE.get(), SoundSource.BLOCKS, 2.2F, 0.8F + random.nextFloat() * 0.4F);
            }
        } else for (int i = 0; i < 3; i++) {
            double k = i / 3.0D;
            level().addAlwaysVisibleParticle(i == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : i == 1 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, true, at.x + v.x * k, at.y + 0.4D + v.y * k, at.z + v.z * k, random.nextGaussian() * 0.01D, 0.01D, random.nextGaussian() * 0.01D);
        }
        setPos(to);
        setDeltaMovement(v.scale(0.992D).add(0.0D, -0.045D, 0.0D));
    }

    private void burst(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().move(at.subtract(position())).inflate(1.6D))) {
            e.hurt(damageSources().inFire(), 8.0F * size());
            e.igniteForSeconds(5.0F);
        }
        boolean water = !level.getFluidState(p).isEmpty() || !level.getFluidState(p.above()).isEmpty();
        level.explode(this, at.x, at.y, at.z, 1.1F + size() * 1.3F, !water, Level.ExplosionInteraction.MOB);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5D, at.z, 14, 0.4D, 0.4D, 0.4D, 0.0D);
        // На дне воронки остаётся горячий камень
        BlockPos floor = Ground.top(level, p.getX(), p.getY() + 1, p.getZ());
        if (Ground.natural(level.getBlockState(floor))) for (BlockPos q : BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(1, 0, 1)))
            if (random.nextInt(3) > 0 && Ground.natural(level.getBlockState(q))) level.setBlockAndUpdate(q, Ground.of(random.nextInt(3) == 0 && !water ? Blocks.MAGMA_BLOCK : Blocks.BASALT));
        Earth.shake(level, at, 0.35F * size(), 40.0D);
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 220.0D * 220.0D;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SIZE, 1.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
