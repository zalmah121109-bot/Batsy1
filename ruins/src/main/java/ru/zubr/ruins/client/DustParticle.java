package ru.zubr.ruins.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;

/** Клуб пыли: быстро раздувается, расползается по земле и медленно тает. */
class DustParticle extends TextureSheetParticle {
    private final float full, thick, turn;

    private DustParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, ColorParticleOption c, SpriteSet sprites) {
        super(level, x, y, z);
        float v = 0.82F + random.nextFloat() * 0.25F;
        setColor(Math.min(1.0F, c.getRed() * v), Math.min(1.0F, c.getGreen() * v), Math.min(1.0F, c.getBlue() * v));
        xd = dx * 2.0D + random.nextGaussian() * 0.05D;
        yd = 0.01D + random.nextDouble() * 0.04D;
        zd = dz * 2.0D + random.nextGaussian() * 0.05D;
        friction = 0.93F;
        gravity = 0.0F;
        lifetime = 50 + random.nextInt(60);
        full = 1.5F + random.nextFloat() * 1.7F;
        thick = 0.50F + random.nextFloat() * 0.25F;
        turn = (random.nextFloat() - 0.5F) * 0.03F;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        quadSize = 0.6F;
        alpha = 0.1F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += turn;
        float t = (float) age / lifetime;
        quadSize = full * (1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t) * 0.75F);
        alpha = thick * Math.min(1.0F, (age + 1) / 4.0F) * (1.0F - t) * (1.0F - t * 0.3F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption c, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new DustParticle(level, x, y, z, dx, dy, dz, c, sprites);
        }
    }
}
