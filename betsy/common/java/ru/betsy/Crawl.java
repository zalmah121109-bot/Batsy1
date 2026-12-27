package ru.betsy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Поиск пути по поверхностям (пол, стены, потолок) и по воздуху. */
public final class Crawl {
    private static final Direction[] SIDES = Direction.values();

    private Crawl() {}

    /** Клетка и сторона, на которой в ней держится лапами: DOWN это пол, UP это потолок. */
    public record Spot(BlockPos pos, Direction face) {
        public Vec3 point() {
            return Vec3.atBottomCenterOf(pos);
        }
    }

    private record Open(Spot spot, double score) {}

    public static boolean free(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }

    public static boolean solid(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
    }

    /** Держаться можно за целый блок, а над спиной нужен запас: в дырку размером в блок не пролезет. */
    private static boolean holds(ServerLevel level, BlockPos pos, Direction face) {
        return free(level, pos) && solid(level, pos.relative(face)) && free(level, pos.relative(face.getOpposite()));
    }

    /** С чего начать: пол под ногами, иначе любая поверхность рядом. */
    public static Spot start(ServerLevel level, BlockPos pos) {
        if (holds(level, pos, Direction.DOWN)) return new Spot(pos, Direction.DOWN);
        for (Direction d : SIDES) if (holds(level, pos, d)) return new Spot(pos, d);
        return null;
    }

    private static double weight(Direction face, boolean ceiling) {
        if (!ceiling) return 1.0D;
        return face == Direction.UP ? 1.0D : face == Direction.DOWN ? 3.0D : 1.5D;
    }

    /** Путь по поверхностям или null. С ceiling предпочитает потолок. */
    public static List<Spot> path(ServerLevel level, Spot from, BlockPos to, Predicate<Spot> done, boolean ceiling, int range) {
        if (from == null) return null;
        Map<Spot, Spot> back = new HashMap<>();
        Map<Spot, Double> cost = new HashMap<>();
        PriorityQueue<Open> open = new PriorityQueue<>((a, b) -> Double.compare(a.score, b.score));
        open.add(new Open(from, 0));
        cost.put(from, 0.0D);
        int looked = 0;
        while (!open.isEmpty() && looked++ < 3500) {
            Spot at = open.poll().spot;
            if (done.test(at)) {
                List<Spot> path = new ArrayList<>();
                for (Spot s = at; s != null; s = back.get(s)) path.add(s);
                Collections.reverse(path);
                return path;
            }
            double now = cost.get(at);
            for (Direction d : SIDES) {
                if (d == at.face) continue;
                // Внутренний угол: перехватывается на другую сторону той же клетки
                if (holds(level, at.pos, d)) add(open, back, cost, at, new Spot(at.pos, d), now + 0.7D, to);
                if (d == at.face.getOpposite()) continue;
                BlockPos next = at.pos.relative(d);
                if (!free(level, next) || !next.closerThan(from.pos, range)) continue;
                if (holds(level, next, at.face)) {
                    add(open, back, cost, at, new Spot(next, at.face), now + weight(at.face, ceiling), to);
                } else {
                    // Внешний угол: переваливается через край
                    BlockPos over = next.relative(at.face);
                    if (holds(level, over, d.getOpposite())) add(open, back, cost, at, new Spot(over, d.getOpposite()), now + 1.7D * weight(d.getOpposite(), ceiling), to);
                }
            }
        }
        return null;
    }

    private static void add(PriorityQueue<Open> open, Map<Spot, Spot> back, Map<Spot, Double> cost, Spot from, Spot to, double c, BlockPos goal) {
        Double old = cost.get(to);
        if (old != null && old <= c) return;
        cost.put(to, c);
        back.put(to, from);
        open.add(new Open(to, c + to.pos.distManhattan(goal) * 0.9D));
    }

    /** Точки пути: на внешних углах добавлена промежуточная, чтобы не срезать сквозь блок. */
    public static List<Spot> smooth(List<Spot> path) {
        List<Spot> out = new ArrayList<>();
        for (int i = 0; i < path.size(); i++) {
            Spot s = path.get(i);
            if (i > 0) {
                Spot prev = path.get(i - 1);
                if (s.pos.distManhattan(prev.pos) == 2) out.add(new Spot(s.pos.relative(prev.face.getOpposite()), prev.face));
            }
            out.add(s);
        }
        return out;
    }

    private static boolean roomy(ServerLevel level, BlockPos pos) {
        return free(level, pos) && free(level, pos.above()) && free(level, pos.above(2));
    }

    /** Путь по воздуху в обход веток и крыш. Начало и конец не включены в проверку высоты. */
    public static List<BlockPos> fly(ServerLevel level, BlockPos from, BlockPos to) {
        Map<BlockPos, BlockPos> back = new HashMap<>();
        Map<BlockPos, Integer> cost = new HashMap<>();
        PriorityQueue<Map.Entry<BlockPos, Double>> open = new PriorityQueue<>((a, b) -> Double.compare(a.getValue(), b.getValue()));
        open.add(Map.entry(from, 0.0D));
        cost.put(from, 0);
        int looked = 0;
        while (!open.isEmpty() && looked++ < 4000) {
            BlockPos at = open.poll().getKey();
            if (at.distManhattan(to) <= 2) {
                List<BlockPos> path = new ArrayList<>();
                for (BlockPos s = at; s != null; s = back.get(s)) path.add(s);
                Collections.reverse(path);
                return path;
            }
            int c = cost.get(at) + 1;
            for (Direction d : SIDES) {
                BlockPos next = at.relative(d);
                if (!next.closerThan(to, 34) || !roomy(level, next)) continue;
                Integer old = cost.get(next);
                if (old != null && old <= c) continue;
                cost.put(next, c);
                back.put(next, at);
                open.add(Map.entry(next, c + next.distManhattan(to) * 1.3D));
            }
        }
        return null;
    }
}
