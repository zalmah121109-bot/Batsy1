package ru.zubr.earth.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Брызги лавы над кратером и медленные хлопья пепла. */
class SparkParticle extends TextureSheetParticle {
    private final boolean hot;
    private final float full;

    private SparkParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, boolean hot, SpriteSet sprites) {
        super(level, x, y, z);
        this.hot = hot;
        xd = hot ? dx : 0.01D + random.nextGaussian() * 0.01D;
        yd = hot ? dy : -0.04D - random.nextDouble() * 0.03D;
        zd = hot ? dz : random.nextGaussian() * 0.01D;
        friction = hot ? 0.99F : 1.0F;
        gravity = hot ? 0.9F : 0.0F;
        lifetime = hot ? 60 + random.nextInt(40) : 160;
        full = hot ? 0.14F + random.nextFloat() * 0.30F : 0.03F + random.nextFloat() * 0.05F;
        quadSize = full;
        float g = 0.30F + random.nextFloat() * 0.25F;
        if (hot) setColor(1.0F, 0.62F, 0.16F);
        else setColor(g, g, g);
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (onGround) age += hot ? 4 : 10;
        if (!hot) {
            oRoll = roll;
            roll += 0.05F;
            xd += Math.sin(age * 0.1D) * 0.0008D;
            return;
        }
        float t = Math.min(1.0F, (float) age / lifetime);
        setColor(1.0F, 0.66F - t * 0.5F, 0.20F - t * 0.18F);
        quadSize = full * (1.0F - t * 0.7F);
    }

    @Override
    protected int getLightColor(float partial) {
        return hot ? 0xF000F0 : super.getLightColor(partial);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    record Provider(boolean hot, SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new SparkParticle(level, x, y, z, dx, dy, dz, hot, sprites);
        }
    }
}
