package ru.zubr.weather.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import ru.zubr.weather.Storm;
import ru.zubr.weather.TornadoEntity;

/** Клуб пыли, который кружит вокруг оси смерча и поднимается по воронке. */
class FunnelParticle extends TextureSheetParticle {
    private static final float TOP = 46.0F;
    private static SpriteSet sprites;
    private final TornadoEntity owner;
    private final boolean dust;
    private double angle, height;
    private final double rise, full;

    private FunnelParticle(ClientLevel level, TornadoEntity owner) {
        super(level, owner.getX(), owner.getY(), owner.getZ());
        this.owner = owner;
        dust = random.nextInt(4) == 0; // пыльная юбка у земли
        angle = random.nextDouble() * Math.PI * 2.0D;
        height = dust ? random.nextDouble() * 2.0D : Math.pow(random.nextDouble(), 1.2D) * TOP * 0.8D;
        rise = dust ? 0.03D : 0.18D + random.nextDouble() * 0.22D;
        lifetime = 40 + random.nextInt(30);
        hasPhysics = false;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        boolean sandy = Storm.kind(level, owner.blockPosition()) == Storm.Kind.SAND;
        float v = 0.30F + random.nextFloat() * 0.22F;
        if (sandy) setColor(v * 1.75F, v * 1.38F, v * 0.92F);
        else if (dust) setColor(v * 1.05F, v * 0.92F, v * 0.78F);
        else setColor(v, v * 1.02F, v * 1.08F);
        full = dust ? 0.40D : 0.55D;
        alpha = 0.0F;
        pickSprite(sprites);
        place();
        xo = x;
        yo = y;
        zo = z;
    }

    static FunnelParticle create(ClientLevel level, TornadoEntity t) {
        return sprites == null ? null : new FunnelParticle(level, t);
    }

    private double radius() {
        if (dust) return 4.0D + Math.sin(angle * 3.0D) * 1.2D + age * 0.08D;
        double h = height / TOP;
        return 1.1D + 3.2D * h + 9.5D * h * h * h;
    }

    private void place() {
        // Воронка изгибается, верх отстаёт от низа
        double h = height / TOP, t = (owner.tickCount + age) * 0.03D;
        double bx = Math.sin(t + h * 2.6D) * 3.4D * h, bz = Math.cos(t * 0.8D + h * 2.1D) * 3.4D * h, r = radius();
        quadSize = (float) (dust ? 1.3D + age * 0.03D : 1.1D + 3.4D * h);
        setPos(owner.getX() + bx + Math.cos(angle) * r, owner.getY() + height + (dust ? 0.6D : 0.4D), owner.getZ() + bz + Math.sin(angle) * r);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime || owner.isRemoved()) {
            if (alpha <= 0.02F || age > lifetime) {
                remove();
                return;
            }
        }
        angle += 0.9D / Math.sqrt(radius());
        height = Math.min(TOP, height + rise);
        roll += 0.05F;
        place();
        double in = Math.min(1.0D, age / 8.0D), out = Math.min(1.0D, (lifetime - age) / 12.0D), born = Math.min(1.0D, owner.tickCount / 60.0D);
        double fade = 1.0D - Mth.clamp((owner.tickCount - 1220) / 80.0D, 0.0D, 1.0D);
        alpha = (float) (full * Math.max(0.0D, Math.min(in, out)) * born * fade * (owner.isRemoved() ? 0.3D : 1.0D));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    static class Provider implements ParticleProvider<SimpleParticleType> {
        Provider(SpriteSet set) {
            sprites = set;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return null; // создаются только вместе со смерчем
        }
    }
}
