package ru.zubr.ruins;

import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Насколько далеко каждый блок постройки от опоры. Столб снизу вверх держит без потерь,
 * а каждый шаг вбок или вниз прибавляет единицу. Блок стоит, пока это число не больше его запаса.
 */
final class Stress {
    static final int LIMIT = 9000, FAR = 1000;
    /** Соседи по граням, затем по рёбрам со сдвигом по высоте: так держатся ступенчатые крыши. */
    static final int[][] LINKS = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
            {1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1}, {1, -1, 0}, {-1, -1, 0}, {0, -1, 1}, {0, -1, -1}};

    final LongArrayList cells = new LongArrayList();
    private final Long2IntOpenHashMap index = new Long2IntOpenHashMap();
    private final ServerLevel level;
    /** Чего только что не стало. */
    private final Map<BlockPos, BlockState> gone;
    int[] reach = new int[256];
    private boolean[] edge = new boolean[256];
    int[] before, after;

    Stress(ServerLevel level, Map<BlockPos, BlockState> gone, Collection<BlockPos> seeds) {
        this.level = level;
        this.gone = gone;
        index.defaultReturnValue(-1);
        for (BlockPos p : seeds) add(p);
        for (int i = 0; i < cells.size(); i++) {
            BlockPos p = BlockPos.of(cells.getLong(i));
            if (cells.size() >= LIMIT || !level.isLoaded(p.offset(1, 0, 1)) || !level.isLoaded(p.offset(-1, 0, -1))) {
                edge[i] = true; // дальше не считаем и верим, что там крепко
                continue;
            }
            for (int[] d : LINKS) add(p.offset(d[0], d[1], d[2]));
        }
    }

    private void add(BlockPos p) {
        long key = p.asLong();
        if (index.containsKey(key) || !level.isLoaded(p)) return;
        BlockState was = gone.get(p);
        int r = Matter.of(was != null ? was : level.getBlockState(p));
        if (r <= 0) return;
        int i = cells.size();
        cells.add(key);
        index.put(key, i);
        if (i >= reach.length) {
            reach = Arrays.copyOf(reach, i * 2);
            edge = Arrays.copyOf(edge, i * 2);
        }
        reach[i] = r;
    }

    void solve() {
        solve(1.0F);
    }

    /** firm меньше единицы: удар расшатал кладку, и держит она хуже. */
    void solve(float firm) {
        this.firm = 1.0F;
        before = run(true);
        this.firm = firm;
        after = gone.isEmpty() && firm == 1.0F ? before : run(false);
    }

    private float firm = 1.0F;

    int limit(int i) {
        return firm == 1.0F ? reach[i] : Math.max(1, Math.round(reach[i] * firm));
    }

    /** Лишняя нагрузка: сколько кладки стоит прямо над блоком, который сам висит сбоку. */
    private int weight(int i, int cost) {
        if (cost == 0 || cost >= FAR || reach[i] <= 3) return 0;
        long c = cells.getLong(i);
        int h = 0;
        while (h < 28) {
            c = BlockPos.offset(c, 0, 1, 0);
            if (index.get(c) < 0 || gone.containsKey(BlockPos.of(c))) break;
            h++;
        }
        return firm == 1.0F ? Math.max(0, h - 8) / 6 : h / 4; // расшатанная кладка веса не прощает
    }

    boolean edge(int i) {
        return edge[i];
    }

    boolean ground(BlockPos p, boolean past) {
        BlockState was = gone.get(p);
        if (was != null) return past && Matter.of(was) == Matter.GROUND;
        return Matter.of(level.getBlockState(p)) == Matter.GROUND;
    }

    private int[] run(boolean past) {
        int n = cells.size();
        int[] cost = new int[n];
        Arrays.fill(cost, FAR);
        // Стоимости малы, поэтому хватает корзин вместо кучи
        List<IntArrayFIFOQueue> rings = new ArrayList<>();
        for (int i = 0; i < 18; i++) rings.add(new IntArrayFIFOQueue());
        for (int i = 0; i < n; i++) {
            BlockPos p = BlockPos.of(cells.getLong(i));
            if (!past && gone.containsKey(p)) continue;
            int c = edge[i] || ground(p.below(), past) ? 0 : ground(p.north(), past) || ground(p.south(), past) || ground(p.east(), past) || ground(p.west(), past) || ground(p.above(), past) ? 1 : FAR;
            if (c == FAR) continue;
            cost[i] = c;
            rings.get(c).enqueue(i);
        }
        for (int ring = 0; ring < 17; ring++) {
            IntArrayFIFOQueue q = rings.get(ring);
            while (!q.isEmpty()) {
                int i = q.dequeueInt();
                if (cost[i] != ring || ring > limit(i)) continue; // сам падает, значит, и других не держит
                BlockPos p = BlockPos.of(cells.getLong(i));
                for (int k = 0; k < LINKS.length; k++) {
                    int j = index.get(BlockPos.asLong(p.getX() + LINKS[k][0], p.getY() + LINKS[k][1], p.getZ() + LINKS[k][2]));
                    if (j < 0) continue;
                    int c = ring + (k == 0 ? 0 : 1);
                    if (c >= cost[j] || !past && gone.containsKey(BlockPos.of(cells.getLong(j)))) continue;
                    cost[j] = c;
                    rings.get(Math.min(c, 17)).enqueue(j);
                }
            }
        }
        return cost;
    }

    /** Что стояло раньше и больше не может. Криво построенное и парящее не трогаем. */
    List<BlockPos> failing() {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < cells.size(); i++) {
            if (before[i] > reach[i] || after[i] <= before[i] || after[i] + weight(i, after[i]) <= limit(i)) continue;
            BlockPos p = BlockPos.of(cells.getLong(i));
            if (!gone.containsKey(p)) out.add(p);
        }
        return out;
    }

    int find(BlockPos p) {
        return index.get(p.asLong());
    }
}
