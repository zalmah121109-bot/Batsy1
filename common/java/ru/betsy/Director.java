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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Режиссёр страха: для каждого игрока решает, когда и что произойдёт. */
public final class Director {
    // Секунды игры, после которых начинается стадия
    private static final int STAGE_1 = 3 * 60, STAGE_2 = 30 * 60, STAGE_3 = 60 * 60;
    private static final String KEY = "betsy_seconds";

    private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();
    private static final Map<UUID, UUID> ACTIVE = new HashMap<>();

    private Director() {}

    private static CompoundTag data(ServerPlayer p) {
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
        if (stage >= 2 && r.nextInt(stage == 2 ? 900 : 600) == 0) Platform.sendScare(p, r.nextInt(stage == 3 ? 8 : 4));

        UUID active = ACTIVE.get(p.getUUID());
        if (active != null) {
            if (level.getEntity(active) != null) return;
            ACTIVE.remove(p.getUUID());
        }
        int cd = COOLDOWN.getOrDefault(p.getUUID(), 30) - 1;
        if (cd <= 0) {
            // На поздних стадиях он иногда снова просто следит
            int act = stage > 1 && r.nextInt(3) == 0 ? stage - 1 : stage;
            boolean came = level.isNight() && r.nextInt(2) == 0 && spawnInTree(p) || act > 1 && r.nextInt(5) < 2 && spawnHanging(p) || spawn(p, act);
            // Низкий гул: он где-то рядом
            if (came) whisper(p, ModSounds.DRONE.get(), p.position(), 0.5F, 0.85F);
            cd = came ? 90 + r.nextInt(150) : 5;
        }
        COOLDOWN.put(p.getUUID(), cd);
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
