package ru.zubr.weather;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Состояние бури. Считается одинаково на сервере и у игрока из времени мира и силы грозы,
 * поэтому передавать по сети ничего не нужно.
 */
public final class Storm {
    public enum Kind { NONE, RAIN, SAND, SNOW }

    private Storm() {}

    public static Kind kind(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) return Kind.NONE;
        Holder<Biome> biome = level.getBiome(pos);
        // Там, где не бывает дождя, ветер поднимает песок и пыль
        if (!biome.value().hasPrecipitation()) return Kind.SAND;
        return biome.value().coldEnoughToSnow(pos) ? Kind.SNOW : Kind.RAIN;
    }

    /** Сила бури от 0 до 1. Растёт и стихает вместе с грозой. */
    public static float power(Level level) {
        return level.getThunderLevel(1.0F);
    }

    /** Порывы: от 0.45 до 1. */
    public static float gust(Level level, float partial) {
        double t = (level.getGameTime() % 1728000L + partial) / 20.0D;
        double g = Math.sin(t * 0.43D) * 0.5D + Math.sin(t * 0.97D + 1.3D) * 0.3D + Math.sin(t * 2.3D + 0.7D) * 0.2D;
        return (float) (0.725D + 0.275D * g);
    }

    /** Шквал: раз в полминуты ветер на пару секунд бьёт в полную силу. 0 — тихо, 1 — пик. */
    public static float squall(Level level) {
        long t = level.getGameTime() % 1728000L, n = t / 560L;
        long start = 120L + Math.floorMod(n * 7919L, 300L); // каждый раз в другой момент
        long in = t % 560L - start;
        return in < 0L || in > 56L ? 0.0F : (float) Math.sin(Math.PI * in / 56.0D);
    }

    /** Куда дует ветер. Направление медленно меняется. */
    public static Vec3 wind(Level level) {
        double t = (level.getGameTime() % 1728000L) / 20.0D;
        double a = 0.6D + Math.sin(t / 97.0D) * 1.1D + Math.sin(t / 41.0D) * 0.35D;
        return new Vec3(Math.cos(a), 0.0D, Math.sin(a));
    }

    /** Точка под открытым небом: листва и стекло не в счёт, это крыша. */
    public static boolean open(Level level, BlockPos pos) {
        return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }

    /** Ветер достаёт до точки, если с наветренной стороны нет стены. */
    public static boolean windy(Level level, Vec3 at) {
        if (!open(level, BlockPos.containing(at))) return false;
        Vec3 back = wind(level).scale(-1.0D);
        for (int i = 1; i <= 3; i++) {
            BlockPos p = BlockPos.containing(at.add(back.scale(i)));
            if (level.getBlockState(p).isCollisionShapeFullBlock(level, p)) return false;
        }
        return true;
    }
}
