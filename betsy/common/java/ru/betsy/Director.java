package ru.betsy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Режиссёр страха: для каждого игрока решает, когда и что произойдёт. */
public final class Director {
    // Секунды игры, после которых начинается стадия
    private static final int STAGE_1 = 3 * 60, STAGE_2 = 30 * 60, STAGE_3 = 60 * 60;
    private static final String KEY = "betsy_seconds";

    private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();
    private static final Map<UUID, UUID> ACTIVE = new HashMap<>();

    private Director() {}

    static CompoundTag data(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG); // сохраняется и после смерти
    }

    public static int stage(ServerPlayer p) {
        int s = data(p).getInt(KEY);
        return s >= STAGE_3 ? 3 : s >= STAGE_2 ? 2 : s >= STAGE_1 ? 1 : 0;
    }

    public static void setStage(ServerPlayer p, int stage) {
        data(p).putInt(KEY, stage >= 3 ? STAGE_3 : stage == 2 ? STAGE_2 : stage == 1 ? STAGE_1 : 0);
        COOLDOWN.put(p.getUUID(), 10);
    }

    /** Вызывается каждый тик игрока на сервере. */
    public static void tick(ServerPlayer p) {
        if (p.isSleeping() && p.getSleepTimer() == 60) troubleSleep(p);
        if (p.tickCount % 20 != 0 || !p.isAlive()) return;

        ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() instanceof MaskItem && !p.isCreative()) Platform.damageMask(head, p);

        if (p.isCreative() || p.isSpectator()) return;
        ServerLevel level = p.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;

        CompoundTag d = data(p);
        d.putInt(KEY, d.getInt(KEY) + 1);
        int stage = stage(p);
        if (stage == 0 || level.getMaxLocalRawBrightness(p.blockPosition()) > 7) return;

        RandomSource r = p.getRandom();
        if (r.nextInt(stage == 1 ? 90 : 60) == 0) mimic(p, r);
        // Следы появляются и тогда, когда её самой нет рядом
        if (r.nextInt(stage == 1 ? 420 : 260) == 0) Traces.leave(p);
        if (stage >= 2 && r.nextInt(stage == 2 ? 2400 : 1800) == 0) Platform.sendScare(p, r.nextInt(stage == 3 ? 8 : 4));

        extras(p, level, stage, r);

        UUID active = ACTIVE.get(p.getUUID());
        if (active != null) {
            if (level.getEntity(active) != null) return;
            ACTIVE.remove(p.getUUID());
        }
        int cd = COOLDOWN.getOrDefault(p.getUUID(), 30) - 1;
        if (cd <= 0) {
            // На поздних стадиях он иногда снова просто следит
            int act = stage > 1 && r.nextInt(3) == 0 ? stage - 1 : stage;
            boolean came = stage > 1 && Memory.knowsShelter(p) && r.nextInt(2) == 0 && spawnAtDoor(p) || level.isNight() && r.nextInt(2) == 0 && spawnInTree(p) || act > 1 && r.nextInt(5) < 2 && spawnHanging(p) || act > 1 && r.nextInt(2) == 0 && spawnOnCeiling(p) || r.nextInt(act == 1 ? 2 : 4) == 0 && spawnPeek(p) || spawn(p, act);
            // Низкий гул: он где-то рядом
            if (came && !(level.getEntity(ACTIVE.get(p.getUUID())) instanceof BetsyEntity b && b.isHiding())) whisper(p, ModSounds.DRONE.get(), p.position(), 0.5F, 0.85F);
            cd = came ? 90 + r.nextInt(150) : 5;
        }
        COOLDOWN.put(p.getUUID(), cd);
    }

    // ---------------------------------------------------------------- 1.8.0: игрушки, смотритель, стук и шкатулка

    /** Приближает следующую встречу: она услышала шум. */
    public static void hurry(ServerPlayer p, int seconds) {
        if (stage(p) > 0) COOLDOWN.merge(p.getUUID(), seconds, Math::min);
    }

    private static void extras(ServerPlayer p, ServerLevel level, int stage, RandomSource r) {
        if (r.nextInt(stage == 1 ? 900 : 520) == 0) knock(p);
        if (stage < 2) return;
        if (r.nextInt(stage == 2 ? 900 : 620) == 0) spawnWinders(p, stage == 2 ? 1 + r.nextInt(2) : 2 + r.nextInt(2));
        if (r.nextInt(1300) == 0) musicBox(p);
        // Смотритель чаще приходит, когда Бэтси уже охотится
        boolean hunted = level.getEntity(ACTIVE.getOrDefault(p.getUUID(), p.getUUID())) instanceof BetsyEntity b && b.isAggressive();
        if (r.nextInt(hunted ? 70 : 1700) == 0) spawnKeeper(p);
    }

    /** Три удара в ближайшую дверь. За ней никого, но иногда остаются следы. */
    public static boolean knock(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos door = Traces.nearestDoor(p, 12);
        if (door == null) return false;
        level.playSound(null, door, ModSounds.KNOCK.get(), SoundSource.HOSTILE, 1.6F, 0.92F + p.getRandom().nextFloat() * 0.1F);
        if (p.getRandom().nextInt(3) == 0) Traces.scratchAt(level, door.relative(Direction.Plane.HORIZONTAL.getRandomDirection(p.getRandom())), p.getRandom());
        return true;
    }

    /** Место на полу в темноте, подальше от глаз. */
    private static BlockPos darkFloor(ServerPlayer p, int min, int spread, boolean hidden) {
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        for (int i = 0; i < 120; i++) {
            double a = r.nextDouble() * Math.PI * 2, dist = min + r.nextInt(spread);
            BlockPos pos = BlockPos.containing(p.getX() + Math.cos(a) * dist, p.getY() + 4, p.getZ() + Math.sin(a) * dist);
            if (!level.isLoaded(pos)) continue;
            for (int k = 0; k < 12 && free(level, pos.below()); k++) pos = pos.below();
            BlockPos under = pos.below();
            if (!free(level, pos) || !free(level, pos.above()) || !level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) continue;
            if (level.getMaxLocalRawBrightness(pos) > 7 || hidden && inView(p, pos)) continue;
            return pos;
        }
        return null;
    }

    /** Заводыши выбегают из темноты за спиной. */
    public static boolean spawnWinders(ServerPlayer p, int count) {
        ServerLevel level = p.serverLevel();
        if (level.getEntitiesOfClass(WinderEntity.class, p.getBoundingBox().inflate(40.0D)).size() >= 4) return false;
        int made = 0;
        for (int i = 0; i < count; i++) {
            BlockPos pos = darkFloor(p, 9, 9, true);
            if (pos != null && winder(p, level, pos, false)) made++;
        }
        return made > 0;
    }

    private static boolean winder(ServerPlayer p, ServerLevel level, BlockPos pos, boolean asleep) {
        WinderEntity e = BetsyMod.WINDER.get().create(level);
        if (e == null) return false;
        e.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, p.getRandom().nextFloat() * 360.0F, 0.0F);
        e.setup(p, asleep);
        return level.addFreshEntity(e);
    }

    /** Вдалеке играет шкатулка. Вокруг неё лежат игрушки, и лежат они не просто так. */
    public static boolean musicBox(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos pos = darkFloor(p, 14, 10, false);
        if (pos == null) return false;
        level.playSound(null, pos, ModSounds.MUSIC_BOX.get(), SoundSource.HOSTILE, 2.4F, 0.94F);
        RandomSource r = p.getRandom();
        for (int i = 0, n = 2 + r.nextInt(2); i < 12 && n > 0; i++) {
            BlockPos at = pos.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
            if (free(level, at) && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) && winder(p, level, at, true)) n--;
        }
        return true;
    }

    /** Смотритель встаёт там, где его можно заметить. */
    public static boolean spawnKeeper(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        if (!level.getEntitiesOfClass(KeeperEntity.class, p.getBoundingBox().inflate(80.0D)).isEmpty()) return false;
        for (int i = 0; i < 40; i++) {
            BlockPos pos = darkFloor(p, 14, 14, false);
            if (pos == null) return false;
            if (!free(level, pos.above(2)) || !sees(level, p, Vec3.atBottomCenterOf(pos).add(0.0D, 2.2D, 0.0D))) continue;
            KeeperEntity e = BetsyMod.KEEPER.get().create(level);
            if (e == null) return false;
            e.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
            e.setup(p);
            return level.addFreshEntity(e);
        }
        return false;
    }

    private static final String BED = "betsy_bed_day";

    /** Изредка сон прерывается: она стоит у кровати. Не чаще раза в четыре игровых дня. */
    private static void troubleSleep(ServerPlayer p) {
        int stage = stage(p);
        if (stage < 2 || p.serverLevel().getDifficulty() == Difficulty.PEACEFUL) return;
        long day = p.serverLevel().getDayTime() / 24000L;
        CompoundTag d = data(p);
        if (d.contains(BED) && day - d.getLong(BED) < 4) return;
        if (p.getRandom().nextInt(stage == 2 ? 7 : 4) == 0 && bedside(p)) d.putLong(BED, day);
    }

    /** Будит игрока и ставит её рядом. Нужны три свободных блока в высоту. */
    public static boolean bedside(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos bed = p.blockPosition(), spot = null;
        for (BlockPos pos : BlockPos.betweenClosed(bed.offset(-3, -1, -3), bed.offset(3, 1, 3))) {
            double dist = Math.sqrt(pos.distSqr(bed));
            if (dist < 1.9D || dist > 3.7D || BetsyEntity.inSun(level, pos.above(2))) continue;
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            if (!free(level, pos) || !free(level, pos.above()) || !free(level, pos.above(2))) continue;
            if (spot == null || p.getRandom().nextInt(3) == 0) spot = pos.immutable();
        }
        if (spot == null) return false;
        if (p.isSleeping()) p.stopSleepInBed(true, true);
        BetsyEntity e = Platform.entityType().create(level);
        if (e == null) return false;
        e.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.0F, 0.0F);
        e.setup(p, BetsyEntity.BEDSIDE);
        if (!level.addFreshEntity(e)) return false;
        ACTIVE.put(p.getUUID(), e.getUUID());
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60));
        return true;
    }

    /** Ждёт у двери места, где игрок прятался уже не раз. */
    public static boolean spawnAtDoor(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos door = Traces.nearestDoor(p, 7);
        if (door == null) return false;
        RandomSource r = p.getRandom();
        for (int i = 0; i < 60; i++) {
            BlockPos pos = door.offset(r.nextInt(9) - 4, r.nextInt(3) - 1, r.nextInt(9) - 4);
            if (pos.distSqr(door) < 2.5D || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            if (!free(level, pos) || !free(level, pos.above()) || !free(level, pos.above(2)) || BetsyEntity.inSun(level, pos.above(2))) continue;
            if (level.clip(new ClipContext(p.getEyePosition(), Vec3.atBottomCenterOf(pos).add(0, 1.5D, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) continue;
            BetsyEntity e = Platform.entityType().create(level);
            if (e == null) return false;
            e.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
            e.lurk(p, pos);
            if (!level.addFreshEntity(e)) return false;
            ACTIVE.put(p.getUUID(), e.getUUID());
            return true;
        }
        return false;
    }

    /** Звуки за спиной, которые слышит только сам игрок. */
    private static void mimic(ServerPlayer p, RandomSource r) {
        Vec3 pos = p.position().subtract(p.getViewVector(1.0F).multiply(5, 0, 5));
        SoundEvent s = switch (r.nextInt(5)) {
            case 0 -> SoundType.STONE.getStepSound();
            case 1 -> SoundEvents.WOODEN_DOOR_OPEN;
            case 2 -> ModSounds.TICKING.get();
            case 3 -> ModSounds.BREATH.get();
            default -> ModSounds.STEP.get();
        };
        whisper(p, s, pos, 0.8F, 0.9F);
    }

    /** Звук, который слышит только этот игрок. */
    private static void whisper(ServerPlayer p, SoundEvent s, Vec3 pos, float volume, float pitch) {
        p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s),
                SoundSource.HOSTILE, pos.x, pos.y, pos.z, volume, pitch, p.getRandom().nextLong()));
    }

    public static boolean spawn(ServerPlayer p, int stage) {
        ServerLevel level = p.serverLevel();
        BlockPos best = null;
        int bestScore = -1;
        for (int i = 0; i < 60; i++) {
            BlockPos pos = candidate(p, level, stage);
            if (pos == null) continue;
            int score = cover(level, pos);
            if (stage != BetsyEntity.WATCH && !inView(p, pos)) score += 5;
            if (score > bestScore) {
                bestScore = score;
                best = pos;
            }
        }
        if (best == null) return false;
        BetsyEntity e = Platform.entityType().create(level);
        if (e == null) return false;
        e.moveTo(best.getX() + 0.5D, best.getY(), best.getZ() + 0.5D, 0.0F, 0.0F);
        e.setup(p, stage);
        if (!level.addFreshEntity(e)) return false;
        ACTIVE.put(p.getUUID(), e.getUUID());
        return true;
    }

    /** Клетка под потолком над головой, если до него от 3 до 9 блоков. */
    static BlockPos ceilingOver(ServerLevel level, BlockPos pos) {
        for (int h = 0; h < 10; h++) {
            BlockPos at = pos.above(h);
            if (h > 0 && !Crawl.free(level, at)) return null;
            if (h >= 3 && Crawl.solid(level, at.above())) return at;
        }
        return null;
    }

    /** В пещере ползёт к игроку по потолку. */
    public static boolean spawnOnCeiling(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos goal = ceilingOver(level, p.blockPosition());
        if (goal == null) return false;
        RandomSource r = p.getRandom();
        for (int i = 0, paths = 0; i < 80 && paths < 6; i++) {
            double angle = r.nextDouble() * Math.PI * 2, dist = 9 + r.nextInt(10);
            BlockPos start = ceilingOver(level, BlockPos.containing(p.getX() + Math.cos(angle) * dist, p.getY(), p.getZ() + Math.sin(angle) * dist));
            if (start == null || inView(p, start)) continue;
            paths++;
            var path = Crawl.path(level, new Crawl.Spot(start, Direction.UP), goal, s -> s.face() == Direction.UP && s.pos().distSqr(goal) <= 1.1D, true, 30);
            if (path == null) continue;
            BetsyEntity e = Platform.entityType().create(level);
            if (e == null) return false;
            e.moveTo(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D, 0.0F, 0.0F);
            e.crawl(p, path, goal);
            if (!level.addFreshEntity(e)) return false;
            ACTIVE.put(p.getUUID(), e.getUUID());
            return true;
        }
        return false;
    }

    /** Ставит её за угол или толстый ствол так, чтобы видно было только высунутую голову. */
    public static boolean spawnPeek(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        Vec3 eye = p.getEyePosition();
        for (int i = 0; i < 160; i++) {
            double angle = r.nextDouble() * Math.PI * 2, dist = 7 + r.nextInt(13);
            BlockPos pos = BlockPos.containing(p.getX() + Math.cos(angle) * dist, p.getY() + 3, p.getZ() + Math.sin(angle) * dist);
            if (!level.isLoaded(pos)) continue;
            for (int k = 0; k < 8 && free(level, pos.below()); k++) pos = pos.below();
            BlockPos under = pos.below();
            if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP) || BetsyEntity.inSun(level, pos.above(2))) continue;
            Vec3 to = eye.subtract(Vec3.atBottomCenterOf(pos)).multiply(1, 0, 1).normalize();
            int first = r.nextBoolean() ? 1 : -1;
            for (int side : new int[]{first, -first}) {
                Vec3 out = new Vec3(-to.z * side, 0, to.x * side);
                for (double t = -0.45D; t <= 0.45D; t += 0.1D) {
                    Vec3 at = Vec3.atBottomCenterOf(pos).add(out.scale(t));
                    if (!level.noCollision(new AABB(at.x - 0.45D, at.y + 0.01D, at.z - 0.45D, at.x + 0.45D, at.y + 2.9D, at.z + 0.45D))) continue;
                    if (sees(level, p, at.add(out.scale(0.6D)).add(0, 0.7D, 0)) || sees(level, p, at.add(out.scale(0.6D)).add(0, 2.4D, 0)) || sees(level, p, at.subtract(out.scale(0.5D)).add(0, 1.6D, 0))) continue;
                    if (!sees(level, p, at.add(out.scale(0.95D)).add(0, 2.0D, 0)) || !level.noCollision(new AABB(at.add(out.scale(0.95D)).add(0, 2.0D, 0), at.add(out.scale(0.95D)).add(0, 2.0D, 0)).inflate(0.3D))) continue;
                    BetsyEntity e = Platform.entityType().create(level);
                    if (e == null) return false;
                    e.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
                    e.peek(p, side, out);
                    if (!level.addFreshEntity(e)) return false;
                    ACTIVE.put(p.getUUID(), e.getUUID());
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean sees(ServerLevel level, ServerPlayer p, Vec3 point) {
        return level.clip(new ClipContext(p.getEyePosition(), point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    /** Подвешивает его под потолком пещеры недалеко от игрока. */
    public static boolean spawnHanging(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        for (int i = 0; i < 80; i++) {
            double angle = r.nextDouble() * Math.PI * 2, dist = 7 + r.nextInt(12);
            BlockPos start = BlockPos.containing(p.getX() + Math.cos(angle) * dist, p.getY(), p.getZ() + Math.sin(angle) * dist);
            if (!level.isLoaded(start) || inView(p, start.above(3)) || !free(level, start)) continue;
            int h = 1;
            while (h < 14 && free(level, start.above(h))) h++;
            BlockPos ceiling = start.above(h);
            // Нужен твёрдый потолок и место, чтобы висеть над головой игрока
            if (h < 5 || h >= 14 || !level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN)) continue;
            return hangAt(p, level, ceiling, BetsyEntity.HUNT);
        }
        return false;
    }

    /** Ночью вешает его под крону высокого дерева: оттуда он только наблюдает. */
    public static boolean spawnInTree(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        BlockPos best = null;
        int bestHeight = 4;
        for (int i = 0; i < 200; i++) {
            double angle = r.nextDouble() * Math.PI * 2, dist = 10 + r.nextInt(19);
            BlockPos top = BlockPos.containing(p.getX() + Math.cos(angle) * dist, p.getY() + 20, p.getZ() + Math.sin(angle) * dist);
            if (!level.isLoaded(top) || inView(p, top.below(14))) continue;
            // Спускаемся сверху и ищем ветку, под которой пусто хотя бы на 5 блоков
            for (int dy = 0; dy < 26; dy++) {
                BlockPos branch = top.below(dy);
                BlockState s = level.getBlockState(branch);
                if (!s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS)) continue;
                int h = 0;
                while (h < 20 && free(level, branch.below(h + 1))) h++;
                if (h > bestHeight && h < 20) {
                    bestHeight = h;
                    best = branch;
                }
            }
        }
        return best != null && hangAt(p, level, best, BetsyEntity.WATCH);
    }

    private static boolean hangAt(ServerPlayer p, ServerLevel level, BlockPos ceiling, int stage) {
        BetsyEntity e = Platform.entityType().create(level);
        if (e == null) return false;
        e.moveTo(ceiling.getX() + 0.5D, ceiling.getY() - 3.0D, ceiling.getZ() + 0.5D, 0.0F, 0.0F);
        e.hang(p, stage);
        if (!level.addFreshEntity(e)) return false;
        ACTIVE.put(p.getUUID(), e.getUUID());
        return true;
    }

    private static BlockPos candidate(ServerPlayer p, ServerLevel level, int stage) {
        RandomSource r = p.getRandom();
        double angle = r.nextDouble() * Math.PI * 2;
        double dist = stage == BetsyEntity.WATCH ? 14 + r.nextInt(18) : 12 + r.nextInt(14);
        BlockPos base = BlockPos.containing(p.getX() + Math.cos(angle) * dist, p.getY() + 6, p.getZ() + Math.sin(angle) * dist);
        if (!level.isLoaded(base)) return null;
        // Игрок может стоять на столбе или крыше: ищем землю глубоко внизу
        for (int dy = 0; dy < 46; dy++) {
            BlockPos pos = base.below(dy);
            BlockPos under = pos.below();
            if (BetsyEntity.inSun(level, pos.above(2))) continue;
            if (level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)
                    && free(level, pos) && free(level, pos.above()) && free(level, pos.above(2))) return pos;
        }
        return null;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }

    /** Чем больше стен и деревьев рядом, тем лучше место, чтобы выглядывать. */
    private static int cover(ServerLevel level, BlockPos pos) {
        int n = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!free(level, pos.relative(d).above())) n++;
        }
        return n;
    }

    private static boolean inView(ServerPlayer p, BlockPos pos) {
        return p.getViewVector(1.0F).dot(Vec3.atCenterOf(pos).subtract(p.getEyePosition()).normalize()) > 0.4D;
    }
}
