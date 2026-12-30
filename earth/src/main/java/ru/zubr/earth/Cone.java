package ru.zubr.earth;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Форма вулкана: одна и та же для природного и для того, что вырос на глазах. */
record Cone(int x, int y, int z, int radius, int height, long seed) {
    /** Радиус кратера по краю. */
    int crater() {
        return Math.max(4, radius / 6);
    }

    /** Край кратера и обычный уровень лавы в нём, считая от подножия. */
    int rim() {
        return Mth.floor(slope(crater(), 0.0D));
    }

    int lake() {
        return rim() - 5;
    }

    static double noise(long seed, int x, int y, int z) {
        long h = seed ^ x * 341873128712L ^ z * 132897987541L ^ y * 42317861L;
        h = (h ^ h >>> 29) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 32) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) & 0xFFFFFFL) / (double) 0xFFFFFFL;
    }

    private double slope(double r, double a) {
        double k = 1.0D - r / radius;
        return k <= 0.0D ? -1.0D : height * Math.pow(k, 1.55D);
    }

    /** Высота склона над подножием в этом столбце. Меньше нуля: вулкана тут нет. */
    int top(int px, int pz) {
        double dx = px - x, dz = pz - z, r = Math.sqrt(dx * dx + dz * dz), a = Math.atan2(dz, dx), s = (seed & 1023) * 0.0061D;
        // Рёбра и промоины: без них конус как из-под циркуля
        double wave = 0.07D * Math.sin(a * 5.0D + s) + 0.05D * Math.sin(a * 11.0D - s * 3.0D) + 0.03D * Math.sin(a * 23.0D + s * 7.0D), out = Mth.clamp((r - crater()) / (radius * 0.4D), 0.0D, 1.0D);
        double h = slope(r * (1.0D + wave * out), a);
        if (h < 0.0D) return -1;
        return Mth.floor(Math.min(h, slope(crater(), a) + 0.7D) + noise(seed, px, 7, pz) * 1.1D);
    }

    double away(int px, int pz) {
        return Math.sqrt((px - x) * (double) (px - x) + (pz - z) * (double) (pz - z));
    }

    /** Блок вулкана на высоте h над подножием, null вне его. level: уровень лавы в кратере. */
    BlockState at(int px, int h, int pz, int level) {
        double r = away(px, pz);
        int c = crater();
        // Жерло уходит вниз, в очаг
        if (h < 0) return r < 2.3D && h > -18 ? Ground.of(Blocks.LAVA) : null;
        double bowl = c - 0.6D - Math.max(0, rim() - h) * 0.42D;
        if (r <= Math.max(2.3D, bowl) && h >= rim() - 9 || r < 2.3D) return h <= level ? Ground.of(Blocks.LAVA) : Ground.of(Blocks.AIR);
        if (h > top(px, pz)) return null;
        double n = noise(seed, px, h, pz), hot = 1.0D - Mth.clamp((r - bowl) / 5.0D, 0.0D, 1.0D), up = (double) h / height;
        if (h >= rim() - 10 && n < hot * 0.30D) return Ground.of(Blocks.MAGMA_BLOCK);
        double m = noise(seed + 5, px >> 1, h >> 1, pz >> 1);
        if (up < 0.12D && m < 0.35D) return Ground.of(n < 0.5D ? Blocks.COARSE_DIRT : Blocks.ANDESITE);
        return Ground.of(m < 0.40D ? Blocks.SMOOTH_BASALT : m < 0.62D ? Blocks.BASALT : m < 0.80D ? Blocks.BLACKSTONE : m < 0.94D ? Blocks.TUFF : Blocks.GRAVEL);
    }
}
