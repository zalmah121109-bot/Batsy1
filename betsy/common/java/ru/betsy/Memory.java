package ru.betsy;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Что Бэтси запомнила об игроке. Каждая уловка хранится числом от 0 до 5 и слабеет, если ей не пользоваться. */
public final class Memory {
    public static final String MASK = "betsy_mem_mask", QUIET = "betsy_mem_quiet", LURE = "betsy_mem_lure",
            HIGH = "betsy_mem_high", SHELTER = "betsy_mem_shelter";
    static final String[] ALL = {MASK, QUIET, LURE, HIGH, SHELTER};
    private static final String PLACE = "betsy_mem_place";
    private static final int MAX = 5;

    private Memory() {}

    public static int get(ServerPlayer p, String trick) {
        return Director.data(p).getInt(trick);
    }

    /** Уловка сработала: эту помнит лучше, остальные понемногу забывает. */
    public static void learn(ServerPlayer p, String trick) {
        CompoundTag d = Director.data(p);
        d.putInt(trick, Math.min(MAX, d.getInt(trick) + 1));
        for (String other : ALL) {
            if (!other.equals(trick) && d.getInt(other) > 0 && p.getRandom().nextInt(3) == 0) d.putInt(other, d.getInt(other) - 1);
        }
    }

    /** Запоминает место, где игрок закрылся. Новое место начинает счёт заново. */
    public static void learnShelter(ServerPlayer p) {
        CompoundTag d = Director.data(p);
        if (!nearShelter(p, 12)) {
            d.putInt(SHELTER, 0);
            d.putLong(PLACE, p.blockPosition().asLong());
        }
        learn(p, SHELTER);
    }

    /** Прятался здесь уже дважды: она знает это место. */
    public static boolean knowsShelter(ServerPlayer p) {
        return get(p, SHELTER) >= 2 && nearShelter(p, 16);
    }

    private static boolean nearShelter(ServerPlayer p, int range) {
        CompoundTag d = Director.data(p);
        return d.contains(PLACE) && BlockPos.of(d.getLong(PLACE)).distSqr(p.blockPosition()) < range * range;
    }

    private static final String PATCHES = "betsy_patches";

    /** Какие части она заменила после встреч с этим игроком. */
    public static int patches(ServerPlayer p) {
        return Director.data(p).getInt(PATCHES);
    }

    public static void patch(ServerPlayer p, int part) {
        CompoundTag d = Director.data(p);
        d.putInt(PATCHES, d.getInt(PATCHES) | 1 << part);
    }

    public static void forget(ServerPlayer p) {
        CompoundTag d = Director.data(p);
        d.remove(PATCHES);
        for (String trick : ALL) d.remove(trick);
        d.remove(PLACE);
    }
}
