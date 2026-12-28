package ru.zubr.ruins;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Ищет часть постройки, у которой середина тяжести вышла за опоры, и валит её набок. */
final class Topple {
    private Topple() {}

    private static final int MOST = 1500;

    /** Возвращает то, что повалилось: дальше эти блоки не рассматриваются. */
    static Map<BlockPos, BlockState> find(ServerLevel level, Stress s, Map<BlockPos, BlockState> gone, Vec3 from, float firm, boolean blast) {
        TreeSet<Integer> cuts = new TreeSet<>();
        for (BlockPos p : gone.keySet()) cuts.add(p.getY() + 1);
        int tries = 0;
        for (int cut : cuts.descendingSet()) {
            if (tries++ >= 5) break;
            Map<BlockPos, BlockState> fell = at(level, s, gone, from, firm, blast, cut);
            if (!fell.isEmpty()) return fell;
        }
        return Map.of();
    }

    private static Map<BlockPos, BlockState> at(ServerLevel level, Stress s, Map<BlockPos, BlockState> gone, Vec3 from, float firm, boolean blast, int cut) {
        Set<Integer> seen = new HashSet<>();
        for (BlockPos g : gone.keySet()) {
            if (g.getY() + 1 != cut) continue;
            for (BlockPos q : BlockPos.betweenClosed(g.offset(-1, 1, -1), g.offset(1, 1, 1))) {
                int i = s.find(q);
                if (i < 0 || gone.containsKey(q) || !seen.add(i)) continue;
                IntArrayList part = part(s, gone, i, cut, seen);
                if (part == null) continue;
                Map<BlockPos, BlockState> fell = tip(level, s, gone, from, firm, blast, cut, part);
                if (!fell.isEmpty()) return fell;
            }
        }
        return Map.of();
    }

    /** Всё, что выше среза и держится друг за друга. */
    private static IntArrayList part(Stress s, Map<BlockPos, BlockState> gone, int first, int cut, Set<Integer> seen) {
        IntArrayList out = new IntArrayList();
        out.add(first);
        boolean bad = false;
        for (int k = 0; k < out.size(); k++) {
            int i = out.getInt(k);
            if (s.edge(i)) bad = true;
            BlockPos p = BlockPos.of(s.cells.getLong(i));
            for (int[] d : Stress.LINKS) {
                BlockPos q = p.offset(d[0], d[1], d[2]);
                int j = q.getY() < cut || gone.containsKey(q) ? -1 : s.find(q);
                if (j >= 0 && seen.add(j)) out.add(j);
            }
        }
        return bad || out.size() < 4 || out.size() > MOST ? null : out;
    }

    private static Map<BlockPos, BlockState> tip(ServerLevel level, Stress s, Map<BlockPos, BlockState> gone, Vec3 from, float firm, boolean blast, int cut, IntArrayList part) {
        double cx = 0, cz = 0;
        int top = cut;
        List<BlockPos> now = new ArrayList<>(), was = new ArrayList<>(), all = new ArrayList<>();
        for (int k = 0; k < part.size(); k++) {
            BlockPos p = BlockPos.of(s.cells.getLong(part.getInt(k)));
            all.add(p);
            cx += p.getX() + 0.5D;
            cz += p.getZ() + 0.5D;
            top = Math.max(top, p.getY());
            boolean side = false;
            for (Direction d : Direction.Plane.HORIZONTAL) side |= s.ground(p.relative(d), false);
            boolean below = p.getY() == cut && s.find(p.below()) >= 0;
            if (side || s.ground(p.below(), false) || below && !gone.containsKey(p.below())) now.add(p);
            if (side || s.ground(p.below(), true) || below) was.add(p);
        }
        int n = all.size(), height = top - cut + 1;
        if (height < 4 || was.isEmpty()) return Map.of();
        cx /= n;
        cz /= n;
        double dx = 0, dz = 0, edge = 0;
        if (now.isEmpty()) {
            // Опоры не осталось совсем: набок падает только высокое и узкое
            if (height < 1.7D * Math.max(width(all, 1, 0), width(all, 0, 1))) return Map.of();
            Vec3 away = new Vec3(cx - from.x, 0, cz - from.z);
            if (!blast || away.length() < 0.4D) {
                Player near = level.getNearestPlayer(cx, cut, cz, 12.0D, false);
                away = near == null ? new Vec3(level.random.nextGaussian(), 0, level.random.nextGaussian()) : new Vec3(cx - near.getX(), 0, cz - near.getZ());
            }
            if (away.length() < 0.05D) away = new Vec3(1, 0, 0);
            away = away.normalize();
            dx = away.x;
            dz = away.z;
            List<BlockPos> foot = all.stream().filter(p -> p.getY() == cut).toList();
            edge = reach(foot, dx, dz);
        } else {
            double best = -Double.MAX_VALUE, margin = firm < 1.0F ? 0.35D : 0.1D;
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8.0D, x = Math.cos(a), z = Math.sin(a), c = cx * x + cz * z;
                double over = c - reach(now, x, z) + (k % 4 == 0 ? 0.06D : 0.0D);
                if (over < best || c - reach(was, x, z) > -margin) continue; // и раньше так стояло
                best = over;
                dx = x;
                dz = z;
            }
            if (best < -margin || height < 1.15D * width(all, dx, dz)) return Map.of();
            edge = reach(now, dx, dz);
        }
        double c = cx * dx + cz * dz;
        Vec3 pivot = new Vec3(cx + dx * (edge - c), cut, cz + dz * (edge - c));
        return fell(level, all, pivot, dx, dz, height);
    }

    private static double reach(List<BlockPos> list, double x, double z) {
        double m = -Double.MAX_VALUE, half = 0.5D * Math.max(Math.abs(x), Math.abs(z));
        for (BlockPos p : list) m = Math.max(m, (p.getX() + 0.5D) * x + (p.getZ() + 0.5D) * z);
        return m + half;
    }

    private static double width(List<BlockPos> list, double x, double z) {
        return reach(list, x, z) + reach(list, -x, -z);
    }

    private static Map<BlockPos, BlockState> fell(ServerLevel level, List<BlockPos> all, Vec3 pivot, double dx, double dz, int height) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        List<BlockPos> cells = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        boolean tree = false;
        for (BlockPos p : all) {
            BlockState st = level.getBlockState(p);
            if (Matter.of(st) <= 0) continue;
            tree |= st.is(BlockTags.LOGS);
            out.put(p, st);
            if (st.hasBlockEntity()) continue;
            cells.add(p);
            states.add(st);
        }
        if (tree) crown(level, out, cells, states);
        Ruins.quietly(() -> {
            for (Map.Entry<BlockPos, BlockState> en : out.entrySet()) {
                BlockPos p = en.getKey();
                if (en.getValue().hasBlockEntity()) level.destroyBlock(p, true);
                else level.setBlock(p, level.getFluidState(p).createLegacyBlock(), 3);
            }
        });
        ToppleEntity.start(level, pivot, dx, dz, height, cells, states);
        out.values().removeIf(st -> Matter.of(st) <= 0);
        return out;
    }

    /** Листва уходит вместе со стволом, если до чужого ствола ей дальше. */
    private static void crown(ServerLevel level, Map<BlockPos, BlockState> out, List<BlockPos> cells, List<BlockState> states) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Map<BlockPos, Integer> far = new HashMap<>();
        for (int i = 0; i < cells.size(); i++) if (states.get(i).is(BlockTags.LOGS)) {
            queue.add(cells.get(i));
            far.put(cells.get(i), 0);
        }
        while (!queue.isEmpty() && cells.size() < MOST) {
            BlockPos p = queue.poll();
            int d = far.get(p);
            if (d >= 6) continue;
            for (Direction dir : Direction.values()) {
                BlockPos q = p.relative(dir);
                if (far.containsKey(q)) continue;
                BlockState st = level.getBlockState(q);
                if (!(st.getBlock() instanceof LeavesBlock) || st.getValue(LeavesBlock.PERSISTENT) || st.getValue(LeavesBlock.DISTANCE) < d) continue;
                far.put(q, d + 1);
                queue.add(q);
                out.put(q, st);
                cells.add(q);
                states.add(st);
            }
        }
    }
}
