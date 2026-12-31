package ru.zubr.earth;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Живой вулкан: растёт, спит, просыпается, извергается и остывает. */
final class Volcano {
    static final int GROWING = 0, ASLEEP = 1, WAKING = 2, ERUPTING = 3, COOLING = 4;
    static final int GROW = 420, WAKE = 260;

    final Cone cone;
    int state, timer, power = 2;
    private int lava;
    /** Разлитая лава и магма, которая ещё остывает. */
    private final LongArrayList hot = new LongArrayList();
    private final List<Flow> flows = new ArrayList<>();
    private List<int[]> columns;

    /** Голова лавовой реки. */
    private static final class Flow {
        int x, y, z, left;
        double dx, dz;
        final LongOpenHashSet seen = new LongOpenHashSet();
    }

    Volcano(Cone cone, int state, int timer) {
        this.cone = cone;
        this.state = state;
        this.timer = timer;
        lava = cone.lake();
    }

    static int nap(RandomSource r) {
        return 20 * 60 * (25 + r.nextInt(40)); // от 25 до 65 минут рядом с игроком
    }

    BlockPos top() {
        return new BlockPos(cone.x(), cone.y() + cone.rim(), cone.z());
    }

    private Vec3 mouth(RandomSource r) {
        double c = cone.crater() * 0.6D;
        return new Vec3(cone.x() + 0.5D + (r.nextDouble() - 0.5D) * c, cone.y() + lava + 1.5D, cone.z() + 0.5D + (r.nextDouble() - 0.5D) * c);
    }

    boolean loaded(ServerLevel level) {
        int r = cone.radius();
        return level.isLoaded(top()) && level.isLoaded(top().offset(r, 0, r)) && level.isLoaded(top().offset(-r, 0, -r)) && level.isLoaded(top().offset(r, 0, -r)) && level.isLoaded(top().offset(-r, 0, r));
    }

    /** true, если что-то поменялось и это стоит сохранить. */
    boolean tick(ServerLevel level) {
        if (!loaded(level)) return false;
        RandomSource r = level.random;
        switch (state) {
            case GROWING -> grow(level, r);
            case ASLEEP -> {
                // Спящий чуть дымит
                if (level.getGameTime() % 9 == 0) Earth.particle(level, ZubrEarth.PLUME.get(), mouth(r), new Vec3(0.02D, 0.10D, 0.0D));
                if (--timer <= 0) wake(1 + r.nextInt(3));
            }
            case WAKING -> waking(level, r);
            case ERUPTING -> erupt(level, r);
            case COOLING -> cool(level, r);
            default -> state = ASLEEP;
        }
        return state != ASLEEP || timer % 1200 == 0;
    }

    void wake(int power) {
        this.power = Mth.clamp(power, 1, 3);
        state = WAKING;
        timer = WAKE;
    }

    void calm() {
        flows.clear();
        state = COOLING;
        timer = 0;
    }

    // ---------------------------------------------------------------- рождение

    private void grow(ServerLevel level, RandomSource r) {
        if (columns == null) {
            columns = new ArrayList<>();
            int c = cone.radius() + 6;
            for (int x = -c; x <= c; x++) for (int z = -c; z <= c; z++) {
                int top = cone.top(cone.x() + x, cone.z() + z);
                if (top < 0) continue;
                BlockPos g = Ground.top(level, cone.x() + x, cone.y() + 40, cone.z() + z);
                columns.add(new int[]{cone.x() + x, cone.z() + z, top, g.getY() - cone.y()});
            }
            java.util.Collections.shuffle(columns, new java.util.Random(cone.seed()));
        }
        double done = 1.0D - (double) timer / GROW, k = done * done * (3.0D - 2.0D * done);
        if (timer % 60 == 0) level.playSound(null, top(), ZubrEarth.RUMBLE.get(), SoundSource.AMBIENT, 7.0F, 0.7F);
        if (timer % 4 == 0) Earth.shake(level, Vec3.atCenterOf(top()), 0.55F, 110.0D);
        // Склон поднимается слоями: сперва середина, потом расползается
        int share = Math.max(1, columns.size() / 10), start = (GROW - timer) % 10 * share;
        for (int i = start; i < Math.min(columns.size(), start + share + (start + share * 2 > columns.size() ? share : 0)); i++) {
            int[] c = columns.get(i);
            double far = cone.away(c[0], c[1]) / cone.radius(), rise = Mth.clamp((k - far * 0.35D) / 0.65D, 0.0D, 1.0D);
            raise(level, c, timer <= 10 ? c[2] : (int) Math.floor(c[2] * rise - 0.2D), timer <= 10);
        }
        Vec3 m = new Vec3(cone.x() + 0.5D, cone.y() + cone.rim() * k + 2.0D, cone.z() + 0.5D);
        for (int i = 0; i < 1 + done * 2; i++) Earth.particle(level, ZubrEarth.PLUME.get(), m.add(r.nextGaussian() * 2.0D, 0.0D, r.nextGaussian() * 2.0D), new Vec3(r.nextGaussian() * 0.03D, 0.25D + done * 0.25D, r.nextGaussian() * 0.03D));
        for (int i = 0; i < 3; i++) Earth.particle(level, ZubrEarth.EMBER.get(), m, new Vec3(r.nextGaussian() * 0.22D, 0.4D + r.nextDouble() * 0.6D, r.nextGaussian() * 0.22D));
        if (--timer <= 0) {
            columns = null;
            wake(power);
        }
    }

    private void raise(ServerLevel level, int[] c, int to, boolean last) {
        int from = Math.min(c[3] + 1, 0);
        boolean vent = cone.away(c[0], c[1]) < 2.3D;
        if (last && vent) from = -17;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean moved = false;
        for (int h = to; h >= from; h--) {
            p.set(c[0], cone.y() + h, c[1]);
            BlockState want = cone.at(c[0], h, c[1], cone.lake());
            if (!last && (want == null || want.isAir() || want.is(Blocks.LAVA) && !vent)) want = Ground.of(Blocks.BLACKSTONE);
            if (want == null) want = Ground.of(Blocks.TUFF);
            BlockState now = level.getBlockState(p);
            if (now == want || !last && Ground.rock(now) || now.getDestroySpeed(level, p) < 0.0F) continue;
            level.setBlock(p, want, 2);
            moved = true;
        }
        if (!moved || to < 0) return;
        // Кого подняло вместе со склоном, того на склон и ставим
        BlockPos top = new BlockPos(c[0], cone.y() + to, c[1]);
        for (Entity e : level.getEntities((Entity) null, new AABB(top).inflate(0.0D, 2.0D, 0.0D), x -> !x.isSpectator())) if (e.getY() < top.getY() + 1.0D) e.teleportTo(e.getX(), top.getY() + 1.05D, e.getZ());
    }

    // ---------------------------------------------------------------- пробуждение и извержение

    private void waking(ServerLevel level, RandomSource r) {
        double k = 1.0D - (double) timer / WAKE;
        if (timer == WAKE) level.playSound(null, top(), ZubrEarth.RUMBLE.get(), SoundSource.AMBIENT, 8.0F, 0.65F);
        if (timer % 80 == 0) Earth.quake(level, new BlockPos(cone.x(), cone.y(), cone.z()), 1 + (timer < 100 ? 1 : 0), false);
        if (timer % 5 == 0) Earth.shake(level, Vec3.atCenterOf(top()), (float) (0.1D + k * 0.3D), 120.0D);
        // Озеро в кратере поднимается к краю
        int want = cone.lake() + (int) Math.round(k * (cone.rim() - 1 - cone.lake()));
        if (want != lava) fill(level, want);
        if (r.nextDouble() < 0.25D + k) Earth.particle(level, ZubrEarth.PLUME.get(), mouth(r), new Vec3(r.nextGaussian() * 0.02D, 0.18D + k * 0.2D, r.nextGaussian() * 0.02D));
        if (r.nextDouble() < k) Earth.particle(level, ZubrEarth.EMBER.get(), mouth(r), new Vec3(r.nextGaussian() * 0.12D, 0.3D + k * 0.5D, r.nextGaussian() * 0.12D));
        if (--timer <= 0) blast(level, r);
    }

    private void fill(ServerLevel level, int to) {
        int c = cone.crater() + 1;
        for (int h = Math.min(lava, to); h <= Math.max(lava, to); h++) for (int x = -c; x <= c; x++) for (int z = -c; z <= c; z++) {
            BlockState s = cone.at(cone.x() + x, h, cone.z() + z, to);
            if (s == null || !s.is(Blocks.LAVA) && !s.isAir()) continue;
            level.setBlock(new BlockPos(cone.x() + x, cone.y() + h, cone.z() + z), s, 2);
        }
        lava = to;
    }

    private void blast(ServerLevel level, RandomSource r) {
        state = ERUPTING;
        timer = 500 + power * 350;
        Vec3 m = Vec3.atCenterOf(top());
        level.playSound(null, top(), ZubrEarth.BOOM.get(), SoundSource.BLOCKS, 16.0F, 0.75F);
        Earth.shake(level, m, 1.3F, 200.0D);
        for (int i = 0; i < 70; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D, o = r.nextDouble() * 0.5D;
            Earth.particle(level, ZubrEarth.PLUME.get(), mouth(r), new Vec3(Math.cos(a) * o, 0.35D + r.nextDouble() * 0.9D, Math.sin(a) * o));
            Earth.particle(level, ZubrEarth.EMBER.get(), mouth(r), new Vec3(Math.cos(a) * o * 1.6D, 0.5D + r.nextDouble() * 1.1D, Math.sin(a) * o * 1.6D));
        }
        for (int i = 0; i < 5 + power * 4; i++) bomb(level, r, 1.25D);
        RuinsLink.tremor(level, new BlockPos(cone.x(), cone.y(), cone.z()), cone.radius() + 30, 60 * power);
        double a0 = r.nextDouble() * Math.PI * 2.0D;
        // Первая река всегда идёт к ближайшему зрителю: на неё он и пришёл посмотреть
        ServerPlayer near = (ServerPlayer) level.getNearestPlayer(cone.x(), cone.y(), cone.z(), 160.0D, false);
        if (near != null) a0 = Math.atan2(near.getZ() - cone.z(), near.getX() - cone.x()) + (r.nextDouble() - 0.5D) * 0.7D;
        for (int i = 0; i < 1 + power; i++) breach(level, a0 + i * Math.PI * 2.0D / (1 + power) + (r.nextDouble() - 0.5D) * 0.6D);
        if (power >= 2) SurgeEntity.release(level, m, a0 + 1.0D + r.nextDouble() * 1.5D, 110 + power * 20);
    }

    private void bomb(ServerLevel level, RandomSource r, double k) {
        double a = r.nextDouble() * Math.PI * 2.0D, out = (0.35D + r.nextDouble() * 0.75D) * k, up = (0.95D + r.nextDouble() * 0.7D) * k;
        BombEntity.launch(level, mouth(r).add(0.0D, 2.0D, 0.0D), new Vec3(Math.cos(a) * out, up, Math.sin(a) * out), 0.6F + r.nextFloat() * (0.5F + power * 0.3F));
    }

    /** Прорывает край кратера и пускает реку. */
    private void breach(ServerLevel level, double a) {
        int out = cone.crater() + 2;
        for (int i = 1; i <= out; i++) for (int w = -1; w <= 1; w++) {
            int x = Mth.floor(cone.x() + 0.5D + Math.cos(a) * i - Math.sin(a) * w), z = Mth.floor(cone.z() + 0.5D + Math.sin(a) * i + Math.cos(a) * w);
            for (int h = lava + 5; h >= lava; h--) {
                BlockPos p = new BlockPos(x, cone.y() + h, z);
                if (h > lava) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                else melt(level, p);
            }
        }
        Flow f = new Flow();
        f.x = Mth.floor(cone.x() + 0.5D + Math.cos(a) * out);
        f.z = Mth.floor(cone.z() + 0.5D + Math.sin(a) * out);
        f.y = cone.y() + lava;
        f.dx = Math.cos(a);
        f.dz = Math.sin(a);
        f.left = cone.radius() + 25 + power * 20;
        flows.add(f);
    }

    private void erupt(ServerLevel level, RandomSource r) {
        int all = 500 + power * 350;
        double k = Math.min(1.0D, timer / (all * 0.35D)); // под конец слабеет
        for (int i = 0; i < 4; i++) if (r.nextDouble() < 0.35D + k * 0.65D) Earth.particle(level, ZubrEarth.PLUME.get(), mouth(r), new Vec3(r.nextGaussian() * 0.06D, 0.30D + r.nextDouble() * 0.35D * k, r.nextGaussian() * 0.05D));
        for (int i = 0; i < 5 * k; i++) Earth.particle(level, ZubrEarth.EMBER.get(), mouth(r), new Vec3(r.nextGaussian() * 0.17D, 0.5D + r.nextDouble() * 0.8D * (0.5D + k), r.nextGaussian() * 0.17D));
        if (timer % 4 == 0) Earth.shake(level, Vec3.atCenterOf(top()), (float) (0.12D + 0.22D * k), 110.0D);
        if (timer % 90 == 0) level.playSound(null, top(), ZubrEarth.ROAR.get(), SoundSource.BLOCKS, (float) (4.0D + 5.0D * k), 0.8F + r.nextFloat() * 0.2F);
        if (r.nextInt(Math.max(4, (int) (34 / power / Math.max(0.3D, k)))) == 0) bomb(level, r, 0.75D + r.nextDouble() * 0.4D);
        if (r.nextInt(190) == 0) {
            level.playSound(null, top(), ZubrEarth.BOOM.get(), SoundSource.BLOCKS, 9.0F, 1.0F + r.nextFloat() * 0.2F);
            Earth.shake(level, Vec3.atCenterOf(top()), 0.8F, 150.0D);
            for (int i = 0; i < 3 + power * 2; i++) bomb(level, r, 1.1D);
        }
        // Молнии бьют в столбе пепла
        if (r.nextInt(75) == 0) {
            LightningBolt b = EntityType.LIGHTNING_BOLT.create(level);
            if (b != null) {
                b.setVisualOnly(true);
                b.moveTo(cone.x() + r.nextGaussian() * 6.0D, cone.y() + lava + 6.0D + r.nextInt(12), cone.z() + r.nextGaussian() * 6.0D);
                level.addFreshEntity(b);
            }
        }
        if (timer % 4 == 0) for (int i = flows.size() - 1; i >= 0; i--) if (!advance(level, r, flows.get(i))) flows.remove(i);
        ash(level, r, k);
        if (--timer <= 0) {
            state = COOLING;
            timer = 0;
            flows.clear();
        }
    }

    // ---------------------------------------------------------------- лава

    private boolean melt(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.is(Blocks.LAVA) && s.getFluidState().isSource()) return true;
        if (s.getDestroySpeed(level, p) < 0.0F || !s.getFluidState().isEmpty() && !s.is(Blocks.LAVA)) return false;
        level.setBlock(p, Ground.of(Blocks.LAVA), 3);
        if (hot.size() < 6000) hot.add(p.asLong());
        return true;
    }

    /** Лава идёт туда, где ниже, но помнит, куда текла. Каменную стену обходит, деревянную жжёт. */
    private boolean advance(ServerLevel level, RandomSource r, Flow f) {
        if (f.left-- <= 0) return false;
        f.seen.add(BlockPos.asLong(f.x, 0, f.z));
        double best = 1.0E9D;
        BlockPos next = null;
        Direction way = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = f.x + d.getStepX(), z = f.z + d.getStepZ();
            if (f.seen.contains(BlockPos.asLong(x, 0, z)) || !level.isLoaded(new BlockPos(x, f.y, z))) continue;
            BlockPos g = Ground.top(level, x, f.y + 2, z);
            BlockState s = level.getBlockState(g);
            if (!s.getFluidState().isEmpty() && !s.is(Blocks.LAVA)) {
                // Дошла до воды: шипит и каменеет
                level.setBlock(new BlockPos(x, g.getY(), z), Ground.of(Blocks.OBSIDIAN), 3);
                level.levelEvent(1501, g.above(), 0);
                return r.nextInt(3) > 0;
            }
            boolean burns = s.isFlammable(level, g, Direction.UP);
            if (g.getY() > f.y + 1 || !Ground.natural(s) && !burns && !s.is(Blocks.LAVA)) continue;
            double cost = (g.getY() - f.y) * 1.0D - (d.getStepX() * f.dx + d.getStepZ() * f.dz) * 0.75D + r.nextDouble() * 0.35D;
            if (cost < best) {
                best = cost;
                next = g;
                way = d;
            }
        }
        if (next == null) return false;
        f.x = next.getX();
        f.y = next.getY();
        f.z = next.getZ();
        f.dx = f.dx * 0.8D + way.getStepX() * 0.2D;
        f.dz = f.dz * 0.8D + way.getStepZ() * 0.2D;
        for (int y = 1; y <= 3; y++) if (Ground.soft(level.getBlockState(next.above(y))) && !level.getBlockState(next.above(y)).isAir() && level.getFluidState(next.above(y)).isEmpty()) level.removeBlock(next.above(y), false);
        melt(level, next);
        // Берега: то шире, то уже
        for (Direction side : new Direction[]{way.getClockWise(), way.getCounterClockWise()}) {
            BlockPos q = Ground.top(level, next.getX() + side.getStepX(), next.getY() + 1, next.getZ() + side.getStepZ());
            if (q.getY() > next.getY() || !Ground.natural(level.getBlockState(q))) continue;
            f.seen.add(BlockPos.asLong(q.getX(), 0, q.getZ()));
            if (r.nextInt(10) < 7) melt(level, q);
            else level.setBlock(q, Ground.of(Blocks.MAGMA_BLOCK), 2);
            BlockPos u = q.above();
            if (Ground.soft(level.getBlockState(u)) && !level.getBlockState(u).isAir() && level.getFluidState(u).isEmpty()) level.removeBlock(u, false);
        }
        // Поджигает, что рядом
        BlockPos fire = next.offset(r.nextInt(7) - 3, 1 + r.nextInt(2), r.nextInt(7) - 3);
        if (level.getBlockState(fire).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(level, fire) && r.nextInt(3) == 0) level.setBlockAndUpdate(fire, Ground.of(Blocks.FIRE));
        if (r.nextInt(3) == 0) Earth.particle(level, ParticleTypes.LAVA, Vec3.atCenterOf(next.above()), Vec3.ZERO);
        if (r.nextInt(4) == 0) Earth.particle(level, ZubrEarth.PLUME.get(), Vec3.atCenterOf(next.above()), new Vec3(0.0D, 0.06D, 0.0D));
        return true;
    }

    private void ash(ServerLevel level, RandomSource r, double k) {
        for (ServerPlayer p : level.players()) {
            double d = Math.hypot(p.getX() - cone.x(), p.getZ() - cone.z());
            if (d > 130.0D) continue;
            for (int i = 0; i < 9; i++) {
                int x = p.getBlockX() + r.nextInt(65) - 32, z = p.getBlockZ() + r.nextInt(65) - 32;
                double c = Math.hypot(x - cone.x(), z - cone.z());
                if (c < cone.crater() + 3 || !level.isLoaded(new BlockPos(x, 0, z))) continue;
                AshBlock.fall(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z)), c < cone.radius() + 20 ? 4 : 2);
            }
            if (level.canSeeSky(p.blockPosition().above())) for (int i = 0; i < 5 * k; i++)
                level.sendParticles(p, ZubrEarth.FLAKE.get(), true, p.getX() + r.nextGaussian() * 12.0D, p.getY() + 4.0D + r.nextDouble() * 9.0D, p.getZ() + r.nextGaussian() * 12.0D, 1, 0, 0, 0, 0);
        }
    }

    /** Лава темнеет до магмы, магма до камня. Изредка в камне остаётся руда. */
    private void cool(ServerLevel level, RandomSource r) {
        timer++;
        if (timer % 30 == 0 && lava > cone.lake()) fill(level, lava - 1);
        if (r.nextInt(6) == 0) Earth.particle(level, ZubrEarth.PLUME.get(), mouth(r), new Vec3(0.02D, 0.14D, 0.0D));
        for (int i = 0; i < 1 + hot.size() / 700 && timer > 60 && !hot.isEmpty(); i++) {
            int at = r.nextInt(hot.size());
            BlockPos p = BlockPos.of(hot.getLong(at));
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.LAVA)) {
                level.setBlock(p, Ground.of(Blocks.MAGMA_BLOCK), 3);
                if (r.nextInt(8) == 0) level.levelEvent(1501, p.above(), 0);
                continue;
            }
            if (s.is(Blocks.MAGMA_BLOCK)) {
                int n = r.nextInt(1000);
                Block b = n < 6 ? Blocks.DIAMOND_ORE : n < 20 ? Blocks.GOLD_ORE : n < 45 ? Blocks.IRON_ORE : n < 95 ? Blocks.OBSIDIAN : n < 180 ? Blocks.MAGMA_BLOCK : n < 600 ? Blocks.BASALT : Blocks.SMOOTH_BASALT;
                level.setBlock(p, Ground.of(b), 3);
            }
            hot.set(at, hot.getLong(hot.size() - 1));
            hot.removeLong(hot.size() - 1);
        }
        if (hot.isEmpty() && lava <= cone.lake() && timer > 100) {
            state = ASLEEP;
            timer = nap(r);
        }
    }

    int hot() {
        return hot.size();
    }

    // ---------------------------------------------------------------- сохранение

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putIntArray("cone", new int[]{cone.x(), cone.y(), cone.z(), cone.radius(), cone.height()});
        t.putLong("seed", cone.seed());
        // Растущий и просыпающийся после загрузки продолжит, а прерванные реки сразу остынут
        t.putInt("state", state == ERUPTING && flows.isEmpty() && timer < 60 ? COOLING : state);
        t.putInt("timer", timer);
        t.putInt("power", power);
        t.putInt("lava", lava);
        t.put("hot", new LongArrayTag(hot.toLongArray()));
        return t;
    }

    static Volcano load(CompoundTag t) {
        int[] c = t.getIntArray("cone");
        Volcano v = new Volcano(new Cone(c[0], c[1], c[2], c[3], c[4], t.getLong("seed")), t.getInt("state"), t.getInt("timer"));
        v.power = t.getInt("power");
        v.lava = t.getInt("lava");
        for (long p : t.getLongArray("hot")) v.hot.add(p);
        return v;
    }
}
