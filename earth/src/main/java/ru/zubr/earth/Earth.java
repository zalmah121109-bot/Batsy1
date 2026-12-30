package ru.zubr.earth;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Следит за толчками и вулканами мира. */
public final class Earth {
    private Earth() {}

    static final class Data extends SavedData {
        final List<Volcano> volcanoes = new ArrayList<>();
        /** Сколько тиков до следующего землетрясения. */
        int next = -1;

        static Data load(CompoundTag t, HolderLookup.Provider p) {
            Data d = new Data();
            d.next = t.getInt("next");
            for (Tag v : t.getList("volcanoes", Tag.TAG_COMPOUND)) d.volcanoes.add(Volcano.load((CompoundTag) v));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
            t.putInt("next", next);
            ListTag l = new ListTag();
            for (Volcano v : volcanoes) l.add(v.save());
            t.put("volcanoes", l);
            return t;
        }
    }

    private static final Map<ServerLevel, List<Quake>> QUAKES = new WeakHashMap<>();

    static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load), ZubrEarth.ID);
    }

    static boolean on(ServerLevel level) {
        return level.getGameRules().getBoolean(ZubrEarth.RULE);
    }

    static void quake(ServerLevel level, BlockPos at, int power, boolean warned) {
        QUAKES.computeIfAbsent(level, l -> new ArrayList<>()).add(new Quake(level, at, power, warned));
    }

    private static int pause(RandomSource r) {
        return 20 * 60 * (18 + r.nextInt(35)); // раз в 18-52 минуты
    }

    /** Слабые часто, разрушительные редко. */
    private static int strength(RandomSource r) {
        int n = r.nextInt(100);
        return n < 34 ? 1 : n < 64 ? 2 : n < 85 ? 3 : n < 96 ? 4 : 5;
    }

    public static void levelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        List<Quake> quakes = QUAKES.get(level);
        if (!on(level)) {
            if (quakes != null) quakes.clear();
            return;
        }
        Data d = data(level);
        RandomSource r = level.random;
        if (quakes != null) {
            for (Quake q : new ArrayList<>(quakes)) if (q.tick(level)) {
                quakes.remove(q);
                // Повторный толчок послабее
                if (q.power >= 3 && r.nextInt(3) > 0) quake(level, q.center.offset(r.nextInt(21) - 10, 0, r.nextInt(21) - 10), q.power - 2, true);
            }
        }
        for (Volcano v : d.volcanoes) if (v.tick(level)) d.setDirty();
        if (level.players().isEmpty()) return;
        if (d.next < 0) d.next = pause(r);
        if (--d.next == 0) {
            ServerPlayer p = level.players().get(r.nextInt(level.players().size()));
            quake(level, p.blockPosition().offset(r.nextInt(41) - 20, 0, r.nextInt(41) - 20), strength(r), true);
            d.next = pause(r);
        }
        if (level.getGameTime() % 600 == 0) d.setDirty();
        if (level.getGameTime() % 100 == 0) discover(level, d);
    }

    /** Природный вулкан оживает, когда игрок впервые к нему подходит. */
    private static void discover(ServerLevel level, Data d) {
        Structure s = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ZubrEarth.VOLCANO_KEY);
        if (s == null) return;
        for (ServerPlayer p : level.players()) {
            ChunkPos c = p.chunkPosition();
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(c.x + x, c.z + z);
                StructureStart start = chunk == null ? null : chunk.getStartForStructure(s);
                if (start == null || !start.isValid() || !(start.getPieces().get(0) instanceof VolcanoStructure.Piece piece)) continue;
                if (d.volcanoes.stream().anyMatch(v -> v.cone.x() == piece.cone.x() && v.cone.z() == piece.cone.z())) continue;
                d.volcanoes.add(new Volcano(piece.cone, Volcano.ASLEEP, Volcano.nap(level.random)));
                d.setDirty();
            }
        }
    }

    static Optional<Volcano> nearest(ServerLevel level, BlockPos at) {
        return data(level).volcanoes.stream().min(Comparator.comparingDouble(v -> v.cone.away(at.getX(), at.getZ())));
    }

    /** Одна частица с точной скоростью, видна издалека. */
    static void particle(ServerLevel level, ParticleOptions what, Vec3 at, Vec3 v) {
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(at) < 260.0D * 260.0D) level.sendParticles(p, what, true, at.x, at.y, at.z, 0, v.x, v.y, v.z, 1.0D);
    }

    static void shake(ServerLevel level, Vec3 at, float power, double far) {
        for (ServerPlayer p : level.players()) {
            float near = (float) (1.0D - Math.sqrt(p.distanceToSqr(at)) / far) * power;
            if (near > 0.03F) PacketDistributor.sendToPlayer(p, new Shake(near));
        }
    }

    // ---------------------------------------------------------------- команды

    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("quake").requires(c -> c.hasPermission(2)).executes(c -> shakeHere(c.getSource(), 3))
                .then(Commands.argument("power", IntegerArgumentType.integer(1, 5)).executes(c -> shakeHere(c.getSource(), IntegerArgumentType.getInteger(c, "power")))));
        e.getDispatcher().register(Commands.literal("volcano").requires(c -> c.hasPermission(2))
                .then(Commands.literal("grow").executes(c -> grow(c.getSource(), 2)).then(Commands.argument("size", IntegerArgumentType.integer(1, 3)).executes(c -> grow(c.getSource(), IntegerArgumentType.getInteger(c, "size")))))
                .then(Commands.literal("erupt").executes(c -> erupt(c.getSource(), 2)).then(Commands.argument("power", IntegerArgumentType.integer(1, 3)).executes(c -> erupt(c.getSource(), IntegerArgumentType.getInteger(c, "power")))))
                .then(Commands.literal("calm").executes(c -> near(c.getSource(), Volcano::calm, "zubrearth.command.calm"))));
        e.getDispatcher().register(Commands.literal("disasters").requires(c -> c.hasPermission(2))
                .then(Commands.literal("on").executes(c -> toggle(c.getSource(), true))).then(Commands.literal("off").executes(c -> toggle(c.getSource(), false))));
    }

    private static int shakeHere(CommandSourceStack c, int power) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        quake(c.getLevel(), c.getPlayerOrException().blockPosition(), power, false);
        return 1;
    }

    private static int grow(CommandSourceStack c, int size) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getPlayerOrException();
        int radius = 16 + size * 9;
        HitResult hit = p.pick(140.0D, 1.0F, false);
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize(), at = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : p.position().add(look.scale(radius + 25.0D));
        // Не под ногами: иначе смотреть будет некому
        if (at.subtract(p.position()).horizontalDistance() < radius + 12.0D) at = p.position().add(look.scale(radius + 12.0D));
        BlockPos g = Ground.top(c.getLevel(), BlockPos.containing(at).getX(), p.getBlockY() + 40, BlockPos.containing(at).getZ());
        Data d = data(c.getLevel());
        Volcano v = new Volcano(new Cone(g.getX(), g.getY(), g.getZ(), radius, radius - 1 + size * 2, c.getLevel().random.nextLong()), Volcano.GROWING, Volcano.GROW);
        v.power = size;
        d.volcanoes.add(v);
        d.setDirty();
        c.sendSuccess(() -> Component.translatable("zubrearth.command.grow"), false);
        return 1;
    }

    private static int erupt(CommandSourceStack c, int power) {
        return near(c, v -> v.wake(power), "zubrearth.command.erupt");
    }

    private static int near(CommandSourceStack c, java.util.function.Consumer<Volcano> what, String say) {
        Optional<Volcano> v = nearest(c.getLevel(), BlockPos.containing(c.getPosition())).filter(x -> x.loaded(c.getLevel()));
        if (v.isEmpty()) {
            c.sendFailure(Component.translatable("zubrearth.command.none"));
            return 0;
        }
        what.accept(v.get());
        data(c.getLevel()).setDirty();
        c.sendSuccess(() -> Component.translatable(say), false);
        return 1;
    }

    private static int toggle(CommandSourceStack c, boolean on) {
        c.getLevel().getGameRules().getRule(ZubrEarth.RULE).set(on, c.getServer());
        c.sendSuccess(() -> Component.translatable(on ? "zubrearth.command.on" : "zubrearth.command.off"), true);
        return 1;
    }

    /** Для проверок: состояние ближайшего вулкана и сколько лавы ещё остывает. */
    public static String debug(ServerLevel level, BlockPos at) {
        return nearest(level, at).map(v -> v.state + " " + v.timer + " hot " + v.hot() + " cone " + v.cone).orElse("none");
    }
}
