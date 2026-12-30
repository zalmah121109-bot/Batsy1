package ru.zubr.ruins;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Следит за сломанными блоками, ищет потерявшее опору и роняет его. */
public final class Ruins {
    private Ruins() {}

    /** Больше стольких обломков сразу в воздухе не держим: остальное крошится на месте. */
    private static final int MOST = 700;

    private record Piece(BlockState state, long due, Vec3 from, double push, boolean big) {}

    private static final class Site {
        final Map<BlockPos, BlockState> gone = new LinkedHashMap<>();
        final Set<BlockPos> careful = new HashSet<>();
        final Map<BlockPos, Piece> queue = new HashMap<>();
        final Map<BlockPos, Long> landed = new HashMap<>();
        int flying, dust, sounds, chain, quake, wave;
        /** Что упало в этом обвале: по нему ищется вторая волна. */
        final Map<BlockPos, BlockState> fallen = new LinkedHashMap<>();
        BlockPos center = BlockPos.ZERO;
        /** Когда здесь в последний раз взорвалось. */
        long blast = Long.MIN_VALUE / 2;
        /** Следующая проверка идёт после падения набок: пень оно не расшатывает. */
        boolean calm;
        long tremor = Long.MIN_VALUE / 2;
    }

    private static final Map<ServerLevel, Site> SITES = new WeakHashMap<>();
    private static boolean busy, hammering;

    private static Site site(ServerLevel level) {
        return SITES.computeIfAbsent(level, l -> new Site());
    }

    // ---------------------------------------------------------------- что сломали

    public static void changed(ServerLevel level, BlockPos pos, BlockState old, BlockState now) {
        if (busy || !level.getServer().isSameThread() || !level.getGameRules().getBoolean(ZubrRuins.RULE)) return;
        int was = Matter.of(old);
        if (was == Matter.NOTHING || Matter.of(now) != Matter.NOTHING) return;
        Site s = site(level);
        if (s.careful.remove(pos) || s.gone.size() > 4000) return;
        if (was == Matter.GROUND) {
            // Подкоп важен, только если на этой земле что-то стоит
            boolean carries = false;
            for (Direction d : Direction.values()) carries |= Matter.of(level.getBlockState(pos.relative(d))) > 0;
            if (!carries) return;
        }
        s.gone.putIfAbsent(pos.immutable(), old);
    }

    public static void breaking(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !(e.getPlayer() instanceof ServerPlayer p) || e.isCanceled()) return;
        if (p.isShiftKeyDown()) {
            site(level).careful.add(e.getPos().immutable()); // разбирает аккуратно, подпирая
            return;
        }
        if (hammering || !(p.getMainHandItem().getItem() instanceof HammerItem) || Matter.of(e.getState()) == Matter.NOTHING) return;
        Vec3 look = p.getLookAngle();
        Direction face = Direction.getNearest(look.x, look.y, look.z);
        BlockPos at = e.getPos();
        level.playSound(null, at, ZubrRuins.THUD.get(), SoundSource.BLOCKS, 0.8F, 1.2F);
        hammering = true;
        try {
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                BlockPos q = switch (face.getAxis()) {
                    case X -> at.offset(0, a, b);
                    case Y -> at.offset(a, 0, b);
                    default -> at.offset(a, b, 0);
                };
                BlockState st = level.getBlockState(q);
                if (Matter.of(st) != Matter.NOTHING && st.getDestroySpeed(level, q) >= 0.0F && st.getDestroySpeed(level, q) < 40.0F) p.gameMode.destroyBlock(q);
            }
        } finally {
            hammering = false;
        }
    }

    public static void exploded(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate e) {
        if (e.getLevel() instanceof ServerLevel level) site(level).blast = level.getGameTime();
    }

    // ---------------------------------------------------------------- каждый тик

    public static void levelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        Site s = SITES.get(level);
        if (s == null) return;
        long now = level.getGameTime();
        s.dust = s.sounds = 0;
        if (now % 200 == 0) {
            s.chain = 0;
            s.landed.values().removeIf(t -> now - t > 400);
        }
        if (now % 20 == 0) s.flying = level.getEntities(ZubrRuins.DEBRIS.get(), x -> true).size();
        if (s.quake > 0) quake(level, s);
        if (!s.gone.isEmpty()) {
            Map<BlockPos, BlockState> gone = new LinkedHashMap<>(s.gone);
            s.gone.clear();
            boolean calm = s.calm;
            s.calm = false;
            int n = gone.size();
            check(level, s, gone, now, calm ? 1.0F : s.quake > 0 || now - s.tremor <= 2 ? 0.4F : n < 3 ? 1.0F : Math.max(0.36F, 1.0F - n * 0.06F));
        }
        s.careful.clear();
        if (!s.landed.isEmpty()) settle(level, s, now);
        if (!s.queue.isEmpty()) fall(level, s, now);
        else if (!s.fallen.isEmpty()) {
            // Обвал утих: проверяем, что устояло без упавшего
            Map<BlockPos, BlockState> fallen = new LinkedHashMap<>(s.fallen);
            s.fallen.clear();
            if (fallen.size() >= 10 && s.wave < 3) {
                s.wave++;
                check(level, s, fallen, now, 0.55F);
            }
            if (s.queue.isEmpty()) s.wave = 0;
        }
    }

    private static void check(ServerLevel level, Site s, Map<BlockPos, BlockState> gone, long now, float firm) {
        // Блок могли сразу поставить обратно
        gone.keySet().removeIf(p -> Matter.of(level.getBlockState(p)) != Matter.NOTHING);
        if (gone.isEmpty()) return;
        Set<BlockPos> seeds = new LinkedHashSet<>();
        double x = 0, y = 0, z = 0;
        for (BlockPos p : gone.keySet()) {
            x += p.getX() + 0.5D;
            y += p.getY() + 0.5D;
            z += p.getZ() + 0.5D;
            seeds.add(p);
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) seeds.add(q.immutable());
        }
        Stress stress = new Stress(level, gone, seeds);
        stress.solve(firm);
        List<BlockPos> fail = stress.failing();
        fail.removeIf(s.queue::containsKey);
        Vec3 from = new Vec3(x, y, z).scale(1.0D / gone.size());
        Map<BlockPos, BlockState> fell = Topple.find(level, stress, gone, from, firm, now - s.blast <= 2);
        if (!fell.isEmpty()) {
            fail.removeAll(fell.keySet());
            fell.keySet().forEach(s.queue::remove);
            s.gone.putAll(fell); // что держалось за упавшее, проверим следующим тиком
            s.calm = true;
            level.playSound(null, BlockPos.containing(from), ZubrRuins.CREAK.get(), SoundSource.BLOCKS, 3.0F, fell.size() > 60 ? 0.7F : 1.05F);
            shake(level, from, 0.2F);
        }
        cracks(level, s, stress, gone, fell, new HashSet<>(fail), firm);
        if (!fail.isEmpty()) collapse(level, s, fail, from, now);
    }

    // ---------------------------------------------------------------- трещины

    /** Трещины ползут туда, где кладка держится из последних сил, и по краю пролома. */
    private static void cracks(ServerLevel level, Site s, Stress stress, Map<BlockPos, BlockState> gone, Map<BlockPos, BlockState> fell, Set<BlockPos> fail, float firm) {
        RandomSource r = level.random;
        int shown = 0, tense = 0;
        for (int i = 0; i < stress.cells.size() && shown < 260; i++) {
            int cost = stress.after[i], limit = stress.limit(i);
            BlockPos p = BlockPos.of(stress.cells.getLong(i));
            if (gone.containsKey(p) || fell.containsKey(p)) continue;
            if (fail.contains(p)) {
                if (r.nextInt(2) == 0) shown += crack(level, p, 6 + r.nextInt(4));
                continue;
            }
            float strain = cost >= Stress.FAR || cost <= stress.before[i] ? 0.0F : (float) cost / limit;
            if (strain >= 0.6F) {
                shown += crack(level, p, Mth.clamp((int) (2 + (strain - 0.6F) * 14.0F), 2, 8));
                if (tense++ % 6 == 0) puff(level, s, p, 1, 0.2D, -0.5D);
            } else if (firm < 1.0F && r.nextInt(3) > 0 && gone.keySet().stream().limit(40).anyMatch(g -> g.distSqr(p) <= 6.0D)) shown += crack(level, p, 2 + r.nextInt(5));
        }
        if (tense >= 3 && fail.size() < 8 && fell.isEmpty()) sound(level, s, Vec3.atCenterOf(gone.keySet().iterator().next()), ZubrRuins.CREAK.get(), 0.9F, 1.15F + r.nextFloat() * 0.2F);
    }

    private static int crack(ServerLevel level, BlockPos p, int stage) {
        // Номер зависит от места, чтобы новые трещины сменяли старые. Пропадают сами секунд через двадцать
        level.destroyBlockProgress(-1_000_000 - (int) (p.asLong() * 31L % 900_000L + 900_000L), p, stage);
        return 1;
    }

    /** Меняет блоки без нового расчёта опор. */
    static void quietly(Runnable job) {
        boolean was = busy;
        busy = true;
        try {
            job.run();
        } finally {
            busy = was;
        }
    }

    /** Кусок упавшей громады: треть в пыль, остальное летит обломками. */
    static void scatter(ServerLevel level, BlockState st, Vec3 at, Vec3 v) {
        Site s = site(level);
        RandomSource r = level.random;
        BlockPos p = BlockPos.containing(at);
        if (st.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) {
            if (r.nextInt(3) == 0) level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, st), at.x, at.y, at.z, 6, 0.4D, 0.3D, 0.4D, 0.05D);
            if (r.nextInt(14) == 0) net.minecraft.world.level.block.Block.dropResources(st, level, p);
            return;
        }
        for (int k = 0; k < 3 && level.getBlockState(p).blocksMotion(); k++) p = p.above();
        if (r.nextInt(2) == 0) puff(level, s, p, 2, 0.6D, 0.0D);
        boolean log = st.is(net.minecraft.tags.BlockTags.LOGS);
        if (Matter.glass(st) || s.flying >= MOST || !log && r.nextInt(100) < 30 || level.getBlockState(p).blocksMotion()) return;
        s.flying++;
        Vec3 spot = p.equals(BlockPos.containing(at)) ? at.add(0.0D, -0.48D, 0.0D) : Vec3.atBottomCenterOf(p);
        DebrisEntity.drop(level, spot, Matter.rubble(st, r.nextFloat()), new Vec3(Mth.clamp(v.x, -0.6D, 0.6D) * 0.6D + r.nextGaussian() * 0.03D, Mth.clamp(v.y, -0.8D, 0.2D), Mth.clamp(v.z, -0.6D, 0.6D) * 0.6D + r.nextGaussian() * 0.03D));
    }

    // ---------------------------------------------------------------- для бури

    /** Вырывает один блок и бросает с этой скоростью. force от 0 до 1: чего хватит, чтобы сорвать. */
    public static boolean rip(ServerLevel level, BlockPos p, Vec3 v, float force) {
        if (!level.isLoaded(p) || !level.getGameRules().getBoolean(ZubrRuins.RULE)) return false;
        BlockState st = level.getBlockState(p);
        int m = Matter.of(st);
        if (m <= 0) return false;
        Site s = site(level);
        float need = Matter.glass(st) || m <= 3 ? 0.2F : st.is(net.minecraft.tags.BlockTags.LOGS) ? 0.68F : Matter.wood(st) ? 0.45F : m >= 12 ? 1.5F : 0.85F;
        if (force * (0.8F + level.random.nextFloat() * 0.4F) < need || s.flying > 320 || s.queue.containsKey(p)) return false;
        if (st.hasBlockEntity() || Matter.glass(st)) return level.destroyBlock(p, st.hasBlockEntity());
        level.setBlock(p, level.getFluidState(p).createLegacyBlock(), 3);
        DebrisEntity.drop(level, p, st, v);
        s.flying++;
        if (level.random.nextInt(3) == 0) {
            puff(level, s, p, 1, 0.3D, 0.0D);
            sound(level, s, Vec3.atCenterOf(p), ZubrRuins.CRACK.get(), 0.8F, 0.9F + level.random.nextFloat() * 0.4F);
        }
        return true;
    }

    /** Порыв ветра поддевает край крыши и срывает лист в несколько блоков. */
    public static int gale(ServerLevel level, BlockPos p, Vec3 wind, float force) {
        BlockPos up = BlockPos.containing(Vec3.atCenterOf(p).subtract(wind));
        if (Matter.of(level.getBlockState(p)) <= 0 || Matter.of(level.getBlockState(up)) > 0 || Matter.of(level.getBlockState(p.below())) == Matter.GROUND) return 0;
        RandomSource r = level.random;
        List<BlockPos> sheet = new ArrayList<>(List.of(p));
        int size = 2 + r.nextInt(7), torn = 0;
        for (int i = 0; i < sheet.size() && sheet.size() < size; i++) for (BlockPos q : BlockPos.betweenClosed(sheet.get(i).offset(-1, -1, -1), sheet.get(i).offset(1, 1, 1))) {
            if (sheet.size() >= size || sheet.contains(q) || Matter.of(level.getBlockState(q)) <= 0 || Matter.of(level.getBlockState(q.above())) != Matter.NOTHING) continue;
            sheet.add(q.immutable());
        }
        double fast = 0.45D + r.nextDouble() * 0.35D, lift = 0.28D + r.nextDouble() * 0.22D;
        for (BlockPos q : sheet) if (rip(level, q, new Vec3(wind.x * fast + r.nextGaussian() * 0.04D, lift + r.nextGaussian() * 0.03D, wind.z * fast + r.nextGaussian() * 0.04D), force)) torn++;
        return torn;
    }

    /** Срывается почти сразу. После взрыва без всякой паузы, иначе с коротким треском. */
    private static void collapse(ServerLevel level, Site s, List<BlockPos> fail, Vec3 from, long now) {
        RandomSource r = level.random;
        int n = fail.size();
        fail.sort(Comparator.comparingInt(BlockPos::getY));
        boolean big = n >= 8;
        boolean blast = now - s.blast <= 2;
        int wait = blast ? 0 : big ? 3 : 1, timber = 0;
        Map<BlockPos, Long> due = new HashMap<>();
        for (BlockPos p : fail) {
            BlockState st = level.getBlockState(p);
            if (Matter.wood(st)) timber++;
            double d = Math.sqrt(p.distToCenterSqr(from));
            long t = now + wait + (long) (Math.min(d, 24.0D) * (blast ? 0.12D : 0.28D)) + r.nextInt(2);
            t = Math.max(t, due.getOrDefault(p.below(), 0L)); // не раньше того, что под ним
            due.put(p, t);
            s.queue.put(p, new Piece(st, t, from, 0.045D, false));
        }
        if (n >= 24) {
            // Большое разваливается наружу от своей середины, и чем выше, тем дальше
            Vec3 mid = Vec3.ZERO;
            for (BlockPos p : fail) mid = mid.add(Vec3.atCenterOf(p));
            mid = mid.scale(1.0D / n);
            int low = fail.get(0).getY();
            for (BlockPos p : fail) {
                Piece q = s.queue.get(p);
                s.queue.put(p, new Piece(q.state, q.due, mid, 0.05D + Math.min(0.15D, (p.getY() - low) * 0.012D), true));
            }
        }
        BlockPos at = BlockPos.containing(from);
        if (big) {
            level.playSound(null, at, timber * 2 > n ? ZubrRuins.CREAK.get() : ZubrRuins.CRACK.get(), SoundSource.BLOCKS, 2.0F, 0.85F + r.nextFloat() * 0.25F);
            for (int i = 0; i < Math.min(30, n / 3); i++) puff(level, s, fail.get(r.nextInt(n)), 1, 0.25D, -0.4D);
            shake(level, from, 0.25F);
        } else level.playSound(null, at, ZubrRuins.CRACK.get(), SoundSource.BLOCKS, 0.6F, 1.2F + r.nextFloat() * 0.3F);
        s.center = at;
    }

    private static void fall(ServerLevel level, Site s, long now) {
        List<Map.Entry<BlockPos, Piece>> ready = new ArrayList<>();
        for (Iterator<Map.Entry<BlockPos, Piece>> it = s.queue.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Piece> en = it.next();
            if (en.getValue().due > now) continue;
            ready.add(Map.entry(en.getKey(), en.getValue()));
            it.remove();
        }
        if (ready.isEmpty()) return;
        ready.sort(Comparator.comparingInt(en -> en.getKey().getY()));
        RandomSource r = level.random;
        int count = 0;
        Vec3 mid = Vec3.ZERO;
        busy = true;
        try {
            for (Map.Entry<BlockPos, Piece> en : ready) {
                BlockPos p = en.getKey();
                Piece piece = en.getValue();
                if (!level.isLoaded(p)) continue;
                BlockState st = level.getBlockState(p);
                boolean stray = s.landed.remove(p) != null; // сюда успел лечь чужой обломок
                if (Matter.of(st) <= 0 || !stray && st.getBlock() != piece.state.getBlock()) continue;
                if (s.fallen.size() < 2500) s.fallen.put(p, st);
                count++;
                mid = mid.add(Vec3.atCenterOf(p));
                if (st.hasBlockEntity()) level.destroyBlock(p, true); // сундук высыпает вещи
                else if (piece.big && r.nextInt(100) < 34) {
                    level.setBlock(p, level.getFluidState(p).createLegacyBlock(), 3); // стёрлось в пыль
                    puff(level, s, p, 2, 0.5D, 0.0D);
                } else if (Matter.glass(st) || s.flying >= MOST || level.getBlockState(p.below()).liquid() && r.nextBoolean()) level.destroyBlock(p, false);
                else {
                    level.setBlock(p, level.getFluidState(p).createLegacyBlock(), 3);
                    Vec3 away = Vec3.atCenterOf(p).subtract(piece.from).multiply(1, 0, 1);
                    double l = away.length();
                    away = l < 0.1D ? Vec3.ZERO : away.scale(piece.push * (0.6D + r.nextDouble() * 0.8D) / l);
                    DebrisEntity.drop(level, p, Matter.rubble(st, r.nextFloat()), new Vec3(away.x + r.nextGaussian() * 0.018D, piece.big ? -0.16D : -0.08D, away.z + r.nextGaussian() * 0.018D));
                    s.flying++;
                }
                if (r.nextInt(2) == 0) puff(level, s, p, 1, 0.4D, 0.0D);
                // То, что успело упасть сверху, летит следом
                BlockPos up = p.above();
                if (s.landed.remove(up) != null && !s.queue.containsKey(up)) s.queue.put(up, new Piece(level.getBlockState(up), now + 1, piece.from, piece.push, false));
            }
        } finally {
            busy = false;
        }
        if (count >= 6) {
            mid = mid.scale(1.0D / count);
            if (now % 4 == 0) sound(level, s, mid, ZubrRuins.COLLAPSE.get(), Math.min(3.0F, 1.0F + count / 25.0F), 0.8F + r.nextFloat() * 0.3F);
            shake(level, mid, Math.min(1.0F, 0.25F + count / 60.0F));
        }
    }

    /** Груда оползает: верхний обломок скатывается туда, где рядом обрыв хотя бы в два блока. */
    private static void settle(ServerLevel level, Site s, long now) {
        RandomSource r = level.random;
        List<BlockPos> slide = null;
        for (Map.Entry<BlockPos, Long> en : s.landed.entrySet()) {
            if (now - en.getValue() > 160 || (en.getKey().hashCode() + now) % 5 != 0) continue;
            if (slide == null) slide = new ArrayList<>();
            slide.add(en.getKey());
            if (slide.size() >= 60) break;
        }
        if (slide == null) return;
        busy = true;
        try {
            for (BlockPos p : slide) {
                BlockState st = level.getBlockState(p);
                if (Matter.of(st) <= 0 || st.hasBlockEntity()) {
                    s.landed.remove(p);
                    continue;
                }
                if (Matter.of(level.getBlockState(p.above())) > 0) continue;
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                for (int k = 0; k < 4; k++, d = d.getClockWise()) {
                    BlockPos q = p.relative(d);
                    if (!free(level, q) || !free(level, q.below()) || !free(level, q.below(2))) continue;
                    s.landed.remove(p);
                    level.setBlock(p, level.getFluidState(p).createLegacyBlock(), 3);
                    DebrisEntity.drop(level, p, st, new Vec3(d.getStepX() * 0.20D + r.nextGaussian() * 0.02D, 0.10D, d.getStepZ() * 0.20D + r.nextGaussian() * 0.02D));
                    s.flying++;
                    break;
                }
            }
        } finally {
            busy = false;
        }
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).canBeReplaced();
    }

    static void landed(ServerLevel level, DebrisEntity e, double height) {
        Site s = site(level);
        if (s.flying > 0) s.flying--;
        BlockPos p = e.blockPosition();
        s.landed.put(p.immutable(), level.getGameTime());
        RandomSource r = level.random;
        if (height < 0.6D) return;
        puff(level, s, p, height > 3.0D ? 3 : 1, 0.6D, 0.0D);
        if (r.nextInt(3) == 0) sound(level, s, e.position(), ZubrRuins.THUD.get(), (float) Math.min(1.6D, 0.4D + height * 0.12D), (Matter.wood(e.getBlockState()) ? 1.35F : 0.85F) + r.nextFloat() * 0.2F);
        // Тяжёлое пробивает перекрытие под собой, и оно может потянуть за собой остальное
        BlockPos b = p.below();
        BlockState under = level.getBlockState(b);
        int kind = Matter.of(under);
        if (kind <= 0 || height < 3.5D || s.landed.containsKey(b) || s.chain >= 60) return;
        double chance = Matter.glass(under) ? 1.0D : (Matter.wood(under) ? 0.26D : 0.10D) * Math.min(2.5D, height / 5.0D) * (Matter.wood(e.getBlockState()) ? 0.5D : 1.0D);
        if (r.nextDouble() < chance) {
            s.chain++;
            level.destroyBlock(b, false);
        }
    }

    // ---------------------------------------------------------------- пыль, звук, тряска

    private static void puff(ServerLevel level, Site s, BlockPos p, int count, double spread, double dy) {
        if (s.dust++ > 70) return;
        BlockState st = level.getBlockState(p);
        if (st.isAir()) st = level.getBlockState(p.below());
        int c = st.getMapColor(level, p).col;
        // Пыль светлее и серее самого блока
        int red = Mth.lerpInt(0.55F, c >> 16 & 255, 176), green = Mth.lerpInt(0.55F, c >> 8 & 255, 168), blue = Mth.lerpInt(0.55F, c & 255, 156);
        level.sendParticles(ColorParticleOption.create(ZubrRuins.DUST.get(), 0xFF000000 | red << 16 | green << 8 | blue), p.getX() + 0.5D, p.getY() + 0.5D + dy, p.getZ() + 0.5D, count, spread, 0.2D, spread, 0.02D);
    }

    private static void sound(ServerLevel level, Site s, Vec3 at, SoundEvent what, float volume, float pitch) {
        if (s.sounds++ < 3) level.playSound(null, at.x, at.y, at.z, what, SoundSource.BLOCKS, volume, pitch);
    }

    static void shake(ServerLevel level, Vec3 at, float power) {
        for (ServerPlayer p : level.players()) {
            float near = (float) (1.0D - Math.sqrt(p.distanceToSqr(at)) / 44.0D) * power;
            if (near > 0.03F) PacketDistributor.sendToPlayer(p, new Shake(near));
        }
    }

    // ---------------------------------------------------------------- землетрясение и команды

    private static void quake(ServerLevel level, Site s) {
        s.quake--;
        RandomSource r = level.random;
        Vec3 mid = Vec3.atCenterOf(s.center);
        if (s.quake % 60 == 0) level.playSound(null, s.center, ZubrRuins.QUAKE.get(), SoundSource.AMBIENT, 4.0F, 0.9F + r.nextFloat() * 0.2F);
        if (s.quake % 4 == 0) shake(level, mid, 0.55F);
        for (int i = 0; i < 45; i++) {
            BlockPos p = s.center.offset(r.nextInt(57) - 28, -8, r.nextInt(57) - 28);
            knock(level, r, p);
        }
    }

    /** Поднимается от p и выбивает первый нижний блок стены или столба. */
    private static void knock(ServerLevel level, RandomSource r, BlockPos p) {
        if (!level.isLoaded(p)) return;
        for (int y = 0; y < 30; y++, p = p.above()) {
            BlockState st = level.getBlockState(p);
            if (Matter.of(st) <= 0 || Matter.of(level.getBlockState(p.below())) != Matter.GROUND || Matter.of(level.getBlockState(p.above())) <= 0) continue;
            if (r.nextInt(4) == 0) for (int k = 0; k <= r.nextInt(3); k++) level.destroyBlock(p.above(k), false);
            return;
        }
    }

    /** Рушит всё, что связано с этим блоком, но не дальше radius. Возвращает число блоков. */
    public static int topple(ServerLevel level, BlockPos at, int radius) {
        if (Matter.of(level.getBlockState(at)) <= 0) return 0;
        Site s = site(level);
        Stress stress = new Stress(level, Map.of(), List.of(at));
        List<BlockPos> all = new ArrayList<>();
        int low = Integer.MAX_VALUE;
        for (int i = 0; i < stress.cells.size(); i++) {
            BlockPos p = BlockPos.of(stress.cells.getLong(i));
            if (p.distSqr(at) > radius * radius || s.queue.containsKey(p)) continue;
            all.add(p);
            low = Math.min(low, p.getY());
        }
        if (!all.isEmpty()) collapse(level, s, all, new Vec3(at.getX() + 0.5D, low, at.getZ() + 0.5D), level.getGameTime());
        return all.size();
    }

    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("ruin").requires(c -> c.hasPermission(2))
                .then(Commands.literal("here").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    HitResult hit = p.pick(96.0D, 1.0F, false);
                    int n = hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK ? topple(p.serverLevel(), b.getBlockPos(), 32) : 0;
                    if (n == 0) c.getSource().sendFailure(Component.translatable("zubrruins.command.nothing"));
                    else c.getSource().sendSuccess(() -> Component.translatable("zubrruins.command.here", n), false);
                    return n;
                }))
                .then(Commands.literal("quake").executes(c -> startQuake(c.getSource().getPlayerOrException(), 12))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 120)).executes(c -> startQuake(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "seconds")))))
                .then(Commands.literal("on").executes(c -> toggle(c.getSource(), true)))
                .then(Commands.literal("off").executes(c -> toggle(c.getSource(), false))));
    }

    /** Толчок со стороны: tries раз ищет опору рядом с at и выбивает её. */
    public static void tremor(ServerLevel level, BlockPos at, int radius, int tries) {
        if (!level.getGameRules().getBoolean(ZubrRuins.RULE)) return;
        RandomSource r = level.random;
        site(level).tremor = level.getGameTime();
        for (int i = 0; i < tries; i++) knock(level, r, at.offset(r.nextInt(radius * 2 + 1) - radius, -10, r.nextInt(radius * 2 + 1) - radius));
    }

    private static int startQuake(ServerPlayer p, int seconds) {
        Site s = site(p.serverLevel());
        s.quake = seconds * 20;
        s.center = p.blockPosition();
        return 1;
    }

    private static int toggle(net.minecraft.commands.CommandSourceStack c, boolean on) {
        c.getLevel().getGameRules().getRule(ZubrRuins.RULE).set(on, c.getServer());
        c.sendSuccess(() -> Component.translatable(on ? "zubrruins.command.on" : "zubrruins.command.off"), true);
        return 1;
    }
}
