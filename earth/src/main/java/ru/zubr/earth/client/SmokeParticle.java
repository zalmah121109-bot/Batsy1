package ru.zubr.earth.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Клуб извержения. Столб вылетает раскалённым и чернеет, туча стелется по земле. */
class SmokeParticle extends TextureSheetParticle {
    private final boolean column;
    private final float first, full, thick, turn, grey;

    private SmokeParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, boolean column, SpriteSet sprites) {
        super(level, x, y, z);
        this.column = column;
        xd = dx;
        yd = dy;
        zd = dz;
        hasPhysics = false;
        gravity = 0.0F;
        friction = 1.0F;
        double fast = Math.min(1.0D, dy / 0.4D);
        lifetime = column ? 70 + (int) (fast * 130) + random.nextInt(40) : 45 + random.nextInt(35);
        first = column ? 0.7F + (float) fast * 1.9F : 1.4F;
        full = column ? 2.2F + (float) fast * 9.0F + random.nextFloat() * 3.0F : 3.6F + random.nextFloat() * 1.8F;
        thick = column ? 0.80F + (float) fast * 0.15F : 0.80F;
        grey = column ? 0.08F + random.nextFloat() * 0.09F : 0.34F + random.nextFloat() * 0.14F;
        turn = (random.nextFloat() - 0.5F) * 0.025F;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        quadSize = first;
        setColor(grey, grey, grey);
        if (column) heat();
        pickSprite(sprites);
    }

    private void heat() {
        float h = Mth.clamp(1.0F - age / 20.0F, 0.0F, 1.0F);
        setColor(Mth.lerp(h, grey, 1.0F), Mth.lerp(h * h, grey * 0.97F, 0.42F), Mth.lerp(h * h * h, grey * 0.95F, 0.10F));
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        roll += turn;
        float t = (float) age / lifetime;
        move(xd, yd, zd);
        if (column) {
            // Вверху столб теряет силу и сносит ветром
            yd *= 0.985D;
            xd = xd * 0.985D + 0.0011D;
            zd = zd * 0.985D + 0.0005D;
            heat();
        } else {
            xd *= 0.95D;
            yd = yd * 0.96D + 0.0015D;
            zd *= 0.95D;
        }
        quadSize = Mth.lerp(1.0F - (1.0F - t) * (1.0F - t), first, full);
        alpha = thick * Math.min(1.0F, (age + 2) / 5.0F) * Math.min(1.0F, (1.0F - t) * 2.2F);
    }

    @Override
    protected int getLightColor(float partial) {
        return column && age < 14 ? 0xF000F0 : super.getLightColor(partial);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(boolean column, SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new SmokeParticle(level, x, y, z, dx, dy, dz, column, sprites);
        }
    }
}
