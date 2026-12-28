package ru.zubr.ruins.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ColorParticleOption;

/** Метка уровня: висит на грани блока три секунды и светится. */
class MarkParticle extends TextureSheetParticle {
    private MarkParticle(ClientLevel level, double x, double y, double z, ColorParticleOption c, SpriteSet sprites) {
        super(level, x, y, z);
        setColor(c.getRed(), c.getGreen(), c.getBlue());
        hasPhysics = false;
        gravity = 0.0F;
        lifetime = 60;
        quadSize = 0.17F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) remove();
        else if (age > 50) quadSize = 0.17F * (lifetime - age) / 10.0F;
    }

    @Override
    protected int getLightColor(float partial) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption c, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new MarkParticle(level, x, y, z, c, sprites);
        }
    }
}
