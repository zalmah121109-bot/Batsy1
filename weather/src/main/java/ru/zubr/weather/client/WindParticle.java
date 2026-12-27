package ru.zubr.weather.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Песок, снежинка, лист или клочья мглы, летящие по ветру. */
class WindParticle extends TextureSheetParticle {
    private final int kind;
    private final float full, turn;

    WindParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, int kind) {
        super(level, x, y, z);
        this.kind = kind;
        xd = vx;
        yd = vy;
        zd = vz;
        hasPhysics = kind != 3;
        gravity = 0.0F;
        friction = 1.0F;
        lifetime = kind == 3 ? 34 : 22 + random.nextInt(12);
        quadSize = switch (kind) {
            case 0 -> 0.05F + random.nextFloat() * 0.10F;
            case 1 -> 0.045F + random.nextFloat() * 0.07F;
            case 2 -> 0.10F + random.nextFloat() * 0.05F;
            default -> 2.2F + random.nextFloat() * 2.2F;
        };
        full = kind == 3 ? 0.035F + random.nextFloat() * 0.03F : 0.9F;
        turn = (random.nextFloat() - 0.5F) * (kind == 3 ? 0.03F : 0.45F);
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        alpha = 0.0F;
        float v = 0.82F + random.nextFloat() * 0.18F;
        if (kind == 0) setColor(0.90F * v, 0.74F * v, 0.50F * v);
        else if (kind == 2) setColor(0.36F * v, 0.52F * v, 0.20F * v);
        else setColor(v, v, v);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += turn;
        if (kind == 2) yd += Math.sin(age * 0.5D) * 0.02D;
        if (onGround || xd == 0.0D && zd == 0.0D) remove();
        float in = Math.min(1.0F, age / 5.0F), out = Math.min(1.0F, (lifetime - age) / 7.0F);
        alpha = full * Math.max(0.0F, Math.min(in, out));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites, int kind) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new WindParticle(level, x, y, z, vx, vy, vz, sprites, kind);
        }
    }
}
