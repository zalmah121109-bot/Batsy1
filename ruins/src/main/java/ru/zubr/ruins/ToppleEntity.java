package ru.zubr.ruins;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

/**
 * Падающая целиком башня или дерево. Стоит на ребре опоры и поворачивается вокруг него.
 * Угол считается одинаково на сервере и у игрока, поэтому по сети идут только сами блоки.
 */
public class ToppleEntity extends Entity implements IEntityWithComplexSpawn {
    public BlockPos[] cells = new BlockPos[0];
    public BlockState[] states = new BlockState[0];
    /** Уже отломившиеся. */
    public boolean[] lost = new boolean[0];
    public final Long2IntOpenHashMap index = new Long2IntOpenHashMap();
    public float dirX = 1.0F, dirZ, height = 1.0F;
    public float angle, angleOld;
    private float spin = 0.012F;
    private int left;
    private final Int2IntOpenHashMap struck = new Int2IntOpenHashMap();

    public ToppleEntity(EntityType<? extends ToppleEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        index.defaultReturnValue(-1);
    }

    static void start(ServerLevel level, Vec3 pivot, double dx, double dz, int height, List<BlockPos> cells, List<BlockState> states) {
        ToppleEntity e = new ToppleEntity(ZubrRuins.TOPPLE.get(), level);
        e.setPos(pivot);
        e.dirX = (float) dx;
        e.dirZ = (float) dz;
        e.height = height;
        e.fill(cells.toArray(new BlockPos[0]), states.toArray(new BlockState[0]));
        level.addFreshEntity(e);
    }

    private void fill(BlockPos[] c, BlockState[] s) {
        cells = c;
        states = s;
        lost = new boolean[c.length];
        left = c.length;
        index.clear();
        for (int i = 0; i < c.length; i++) index.put(c[i].asLong(), i);
    }

    /** Где сейчас середина блока. */
    private Vec3 where(int i) {
        double x = cells[i].getX() + 0.5D - getX(), u = cells[i].getY() + 0.5D - getY(), z = cells[i].getZ() + 0.5D - getZ();
        double a = x * dirX + z * dirZ, s = z * dirX - x * dirZ, cos = Mth.cos(angle), sin = Mth.sin(angle);
        double a2 = a * cos + u * sin, u2 = u * cos - a * sin;
        return new Vec3(getX() + dirX * a2 - dirZ * s, getY() + u2, getZ() + dirZ * a2 + dirX * s);
    }

    /** Скорость этой точки от поворота. */
    private Vec3 speed(Vec3 at) {
        double a = (at.x - getX()) * dirX + (at.z - getZ()) * dirZ, u = at.y - getY();
        return new Vec3(dirX * u * spin, -a * spin, dirZ * u * spin);
    }

    @Override
    public void tick() {
        angleOld = angle;
        spin += 0.105F / Math.max(3.0F, height) * Mth.sin(angle + 0.03F);
        angle += spin;
        if (!(level() instanceof ServerLevel level)) {
            // У игрока только прячем то, что ушло в землю
            for (int i = 0; i < cells.length; i++) if (!lost[i] && angle > 0.12F && level().getBlockState(BlockPos.containing(where(i))).blocksMotion()) lost[i] = true;
            return;
        }
        if (cells.length == 0 || tickCount > 260) {
            shatter(level);
            return;
        }
        crush(level);
        boolean slam = angle > 1.52F;
        int smashed = 0;
        for (int i = 0; i < cells.length; i++) {
            if (lost[i]) continue;
            Vec3 at = where(i);
            BlockPos p = BlockPos.containing(at);
            BlockState hit = level.getBlockState(p);
            if (!hit.blocksMotion() || angle < 0.12F && index.containsKey(p.asLong())) continue;
            if (angle < 0.12F && at.distanceToSqr(position()) < 9.0D) continue;
            Vec3 v = speed(at);
            // Чужая стена или крыша на пути: проламывает
            if (Matter.of(hit) > 0 && v.length() > 0.10D && hit.getDestroySpeed(level, p) < 40.0F && smashed < 24) {
                smashed++;
                level.destroyBlock(p, false);
                spin *= 0.985F;
            }
            boolean leaf = states[i].getBlock() instanceof LeavesBlock;
            if (!leaf && at.distanceTo(position()) > height * 0.6D && Matter.of(hit) != Matter.NOTHING) slam = true;
            release(level, i, at, v);
        }
        if (slam || left * 2 < cells.length) shatter(level);
    }

    private void release(ServerLevel level, int i, Vec3 at, Vec3 v) {
        lost[i] = true;
        left--;
        Ruins.scatter(level, states[i], at, v);
    }

    private void shatter(ServerLevel level) {
        Vec3 tip = position().add(dirX * height * Mth.sin(angle) * 0.6D, 0.5D, dirZ * height * Mth.sin(angle) * 0.6D);
        int n = left;
        for (int i = 0; i < cells.length; i++) if (!lost[i]) {
            Vec3 at = where(i);
            release(level, i, at, speed(at));
        }
        boolean tree = cells.length > 0 && Matter.wood(states[0]);
        level.playSound(null, tip.x, tip.y, tip.z, ZubrRuins.COLLAPSE.get(), SoundSource.BLOCKS, Math.min(4.0F, 1.2F + n / 60.0F), tree ? 1.25F : 0.8F);
        level.playSound(null, tip.x, tip.y, tip.z, ZubrRuins.THUD.get(), SoundSource.BLOCKS, 2.5F, 0.6F);
        Ruins.shake(level, tip, Math.min(1.2F, 0.35F + n / 160.0F));
        discard();
    }

    /** Бьёт тех, кого задевает падающая громада. */
    private void crush(ServerLevel level) {
        if (angle < 0.10F) return;
        double h = height + 2.0D, cos = Mth.cos(angle), sin = Mth.sin(angle);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(h, h, h), x -> x.isAlive() && !x.isSpectator())) {
            if (tickCount - struck.getOrDefault(e.getId(), -20) < 8) continue;
            for (double up = 0.1D; up < e.getBbHeight() + 0.5D; up += 0.45D) {
                double x = e.getX() - getX(), u = e.getY() + up - getY(), z = e.getZ() - getZ(), a2 = x * dirX + z * dirZ, s = z * dirX - x * dirZ;
                double a = a2 * cos - u * sin, u0 = u * cos + a2 * sin; // обратно в стоячее положение
                int i = index.get(BlockPos.containing(getX() + dirX * a - dirZ * s, getY() + u0, getZ() + dirZ * a + dirX * s).asLong());
                if (i < 0 || lost[i] || states[i].getBlock() instanceof LeavesBlock) continue;
                struck.put(e.getId(), tickCount);
                e.invulnerableTime = 0;
                e.hurt(damageSources().source(net.minecraft.world.damagesource.DamageTypes.FALLING_BLOCK, this), (float) Math.min(80.0D, 10.0D + 70.0D * spin * Math.hypot(a, u0)));
                e.push(dirX * 0.5D, 0.1D, dirZ * 0.5D);
                break;
            }
        }
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf b) {
        b.writeFloat(dirX);
        b.writeFloat(dirZ);
        b.writeFloat(height);
        b.writeFloat(angle);
        b.writeFloat(spin);
        b.writeVarInt(cells.length);
        BlockPos base = blockPosition();
        for (int i = 0; i < cells.length; i++) {
            b.writeByte(cells[i].getX() - base.getX());
            b.writeByte(cells[i].getY() - base.getY());
            b.writeByte(cells[i].getZ() - base.getZ());
            b.writeVarInt(lost[i] ? 0 : Block.getId(states[i]));
        }
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf b) {
        dirX = b.readFloat();
        dirZ = b.readFloat();
        height = b.readFloat();
        angle = angleOld = b.readFloat();
        spin = b.readFloat();
        BlockPos[] c = new BlockPos[b.readVarInt()];
        BlockState[] s = new BlockState[c.length];
        BlockPos base = blockPosition();
        for (int i = 0; i < c.length; i++) {
            c[i] = base.offset(b.readByte(), b.readByte(), b.readByte());
            s[i] = Block.stateById(b.readVarInt());
        }
        fill(c, s);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160.0D * 160.0D;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
