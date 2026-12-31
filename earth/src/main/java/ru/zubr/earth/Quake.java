package ru.zubr.earth;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Одно землетрясение: животные чуют его заранее, потом главный толчок, потом слабые повторные. */
final class Quake {
    private static final int WARN = 90;

    final BlockPos center;
    final int power, length;
    private final boolean warned;
    private int age;
    /** Разлом: столбцы от середины к концам. */
    private final List<int[]> crack = new ArrayList<>();
    private int opened;

    Quake(ServerLevel level, BlockPos center, int power, boolean warned) {
        this.center = center;
        this.power = power;
        this.warned = warned;
        length = 100 + power * 55;
        if (!warned) age = WARN;
        if (power >= 4) plan(level.random);
    }

    float radius() {
        return 40.0F + power * 16.0F;
    }

    /** Ломаная линия, посередине шире и глубже. */
    private void plan(RandomSource r) {
        double a = r.nextDouble() * Math.PI * 2.0D, off = 7.0D + r.nextInt(8);
        double x0 = center.getX() + Math.cos(a) * off, z0 = center.getZ() + Math.sin(a) * off, way = a + Math.PI / 2.0D + (r.nextDouble() - 0.5D) * 0.5D;
        int half = power * 7;
        for (int s = -1; s <= 1; s += 2) {
            double x = x0, z = z0, b = way + (s < 0 ? Math.PI : 0.0D);
            for (int i = 0; i < half; i++) {
                b += (r.nextDouble() - 0.5D) * 0.7D;
                b = Mth.lerp(0.15D, b, way + (s < 0 ? Math.PI : 0.0D));
                double k = 1.0D - (double) i / half, wide = 0.4D + k * (power - 2.6D);
                int deep = (int) (3 + k * (power == 5 ? 24 : 13) + r.nextInt(3));
                for (double w = -wide; w <= wide; w += 0.7D) crack.add(new int[]{Mth.floor(x - Math.sin(b) * w), Mth.floor(z + Math.cos(b) * w), (int) (deep * (1.0D - 0.55D * Math.abs(w) / (wide + 0.3D))), i});
                x += Math.cos(b);
                z += Math.sin(b);
            }
        }
        crack.sort((p, q) -> Integer.compare(p[3], q[3]));
    }

    /** true, когда всё утихло. */
    boolean tick(ServerLevel level) {
        RandomSource r = level.random;
        Vec3 mid = Vec3.atCenterOf(center);
        if (age < WARN) {
            if (age == 0) level.playSound(null, center, ZubrEarth.RUMBLE.get(), SoundSource.AMBIENT, 1.2F, 0.6F);
            if (age % 25 == 0) for (Animal a : level.getEntitiesOfClass(Animal.class, new AABB(center).inflate(48.0D))) bolt(a, r);
            age++;
            return false;
        }
        int t = age - WARN;
        age++;
        if (t > length) return true;
        float force = Math.min(1.0F, t / 12.0F) * Math.min(1.0F, (length - t) / 35.0F);
        if (t % 70 == 0) level.playSound(null, center, ZubrEarth.RUMBLE.get(), SoundSource.AMBIENT, 2.0F + power, 1.05F - power * 0.06F);
        if (t % 3 == 0) Earth.shake(level, mid, (0.18F + power * 0.20F) * force, radius());
        if (power >= 2) RuinsLink.tremor(level, center, 20 + power * 5, (int) (force * (power - 1) * (power - 1) * (power >= 4 ? 14 : 7)));
        stumble(level, r, force);
        if (t % 2 == 0) dust(level, r, force);
        if (t > 14 && opened < crack.size()) {
            if (opened == 0) level.playSound(null, center, ZubrEarth.SPLIT.get(), SoundSource.BLOCKS, 5.0F, 0.8F);
            int until = Math.min(crack.size(), (int) (crack.size() * (t - 14.0D) / (length * 0.45D)) + 1);
            while (opened < until) split(level, crack.get(opened++), r);
        }
        return false;
    }

    private static void bolt(PathfinderMob a, RandomSource r) {
        a.getNavigation().moveTo(a.getX() + r.nextGaussian() * 10.0D, a.getY(), a.getZ() + r.nextGaussian() * 10.0D, 1.9D);
    }

    /** Сбивает с ног. Крадучись держишься вдвое лучше. */
    private void stumble(ServerLevel level, RandomSource r, float force) {
        if (power < 2) return;
        double push = (power - 1) * 0.055D * force;
        for (Entity e : level.getEntities((Entity) null, new AABB(center).inflate(radius(), 60.0D, radius()), x -> x.onGround() && !x.isSpectator())) {
            if (r.nextInt(6) != 0) continue;
            if (e instanceof ServerPlayer p && p.getAbilities().flying) continue;
            double k = push * (1.0D - e.position().distanceTo(Vec3.atCenterOf(center)) / (radius() * 1.5D)) * (e.isShiftKeyDown() ? 0.5D : 1.0D);
            if (k <= 0.0D) continue;
            e.push(r.nextGaussian() * k, power >= 4 && e instanceof LivingEntity ? 0.12D * force : 0.0D, r.nextGaussian() * k);
            e.hurtMarked = true;
        }
    }

    private void dust(ServerLevel level, RandomSource r, float force) {
        for (int i = 0; i < 3 * power * force; i++) {
            BlockPos p = center.offset((int) (r.nextGaussian() * 14.0D), 0, (int) (r.nextGaussian() * 14.0D));
            if (!level.isLoaded(p)) continue;
            BlockPos g = Ground.top(level, p.getX(), p.getY() + 14, p.getZ());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(g)), g.getX() + 0.5D, g.getY() + 1.1D, g.getZ() + 0.5D, 5, 0.4D, 0.1D, 0.4D, 0.1D);
        }
    }

    private void split(ServerLevel level, int[] c, RandomSource r) {
        BlockPos at = new BlockPos(c[0], center.getY(), c[1]);
        if (!level.isLoaded(at)) return;
        BlockPos top = Ground.top(level, c[0], center.getY() + 18, c[1]);
        if (!Ground.natural(level.getBlockState(top))) return; // под домом и водой не рвёт, но рядом подмоет
        for (int y = 3; y >= 1; y--) if (!level.getBlockState(top.above(y)).isAir() && Ground.soft(level.getBlockState(top.above(y)))) level.removeBlock(top.above(y), false);
        if (r.nextInt(3) == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(top)), top.getX() + 0.5D, top.getY() + 1.2D, top.getZ() + 0.5D, 12, 0.5D, 0.3D, 0.5D, 0.15D);
            Earth.particle(level, ZubrEarth.SURGE_CLOUD.get(), Vec3.atCenterOf(top), new Vec3(0.0D, 0.06D, 0.0D));
        }
        int d = 0;
        for (; d < c[2]; d++) {
            BlockPos p = top.below(d);
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && !Ground.natural(s)) break;
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
        BlockPos floor = top.below(d);
        if (power == 5 && d > 14 && Ground.natural(level.getBlockState(floor))) level.setBlock(floor, Ground.of(r.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : Blocks.LAVA), 3);
    }
}
