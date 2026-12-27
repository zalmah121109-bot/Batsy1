package ru.zubr.weather.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import ru.zubr.weather.Storm;
import ru.zubr.weather.TornadoEntity;
import ru.zubr.weather.ZubrWeather;

/** Буря глазами игрока: туман, летящие песок и снег, звук, толчки ветра. */
public final class WeatherClient {
    /** Плавные силы каждой бури и того, насколько игрок на улице. */
    static float rain, sand, snow, outside, gust = 1.0F, squallNow;
    private static StormLoop rainLoop, sandLoop, snowLoop;

    private WeatherClient() {}

    public static void init(IEventBus bus) {
        bus.addListener(WeatherClient::particles);
        bus.addListener(WeatherClient::renderers);
        NeoForge.EVENT_BUS.addListener(WeatherClient::tick);
        NeoForge.EVENT_BUS.addListener(WeatherClient::fog);
        NeoForge.EVENT_BUS.addListener(WeatherClient::fogColor);
        NeoForge.EVENT_BUS.addListener(WeatherClient::camera);
    }

    private static void particles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ZubrWeather.SAND.get(), s -> new WindParticle.Provider(s, 0));
        e.registerSpriteSet(ZubrWeather.FLAKE.get(), s -> new WindParticle.Provider(s, 1));
        e.registerSpriteSet(ZubrWeather.LEAF.get(), s -> new WindParticle.Provider(s, 2));
        e.registerSpriteSet(ZubrWeather.MIST.get(), s -> new WindParticle.Provider(s, 3));
        e.registerSpriteSet(ZubrWeather.FUNNEL.get(), FunnelParticle.Provider::new);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ZubrWeather.TORNADO.get(), NoopRenderer::new);
    }

    private static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer p = mc.player;
        if (level == null || p == null) {
            rain = sand = snow = 0.0F;
            rainLoop = sandLoop = snowLoop = null;
            return;
        }
        if (mc.isPaused()) return;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        BlockPos at = BlockPos.containing(eye);
        float power = Storm.power(level);
        Storm.Kind kind = power > 0.0F ? Storm.kind(level, at) : Storm.Kind.NONE;
        rain = Mth.approach(rain, kind == Storm.Kind.RAIN ? power : 0.0F, 0.02F);
        sand = Mth.approach(sand, kind == Storm.Kind.SAND ? power : 0.0F, 0.02F);
        snow = Mth.approach(snow, kind == Storm.Kind.SNOW ? power : 0.0F, 0.02F);
        outside = Mth.lerp(0.08F, outside, openness(level, at));
        squallNow = Mth.lerp(0.25F, squallNow, Storm.squall(level));
        gust = Math.min(1.5F, Storm.gust(level, 0.0F) + 0.5F * squallNow);
        float all = Math.max(rain, Math.max(sand, snow));
        if (all <= 0.0F) return;

        rainLoop = keep(mc, rainLoop, ZubrWeather.STORM_LOOP.get(), 0);
        sandLoop = keep(mc, sandLoop, ZubrWeather.SAND_LOOP.get(), 1);
        snowLoop = keep(mc, snowLoop, ZubrWeather.BLIZZARD_LOOP.get(), 2);

        Vec3 wind = Storm.wind(level);
        if (!p.isSpectator() && !p.getAbilities().flying && !p.isPassenger() && !p.isInWater() && Storm.windy(level, p.getEyePosition())) {
            // Сбивает с ног только в прыжке, на земле лишь подталкивает
            double push = (p.onGround() ? 0.0075D : 0.0055D) * all * gust * (rain >= all ? 1.0D : 1.25D);
            // Шквал сбивает с ног: ураган поднимает в воздух и уносит, песок и снег только волокут
            float squall = Storm.squall(level) * all;
            double lift = 0.0D;
            if (squall > 0.25F) {
                push += (rain >= all ? 0.060D : 0.030D) * squall;
                if (rain >= all && !p.isShiftKeyDown()) lift = p.onGround() ? 0.30D * squall : 0.052D * squall;
            }
            // Пригнувшись, можно удержаться; тяжёлая броня тоже помогает
            if (p.isShiftKeyDown()) push *= 0.22D;
            push *= 1.0D - Math.min(0.4D, p.getArmorValue() * 0.02D);
            net.minecraft.world.phys.Vec3 v = p.getDeltaMovement().add(wind.x * push, lift, wind.z * push);
            double h = Math.hypot(v.x, v.z);
            if (h > 0.9D) v = new Vec3(v.x / h * 0.9D, v.y, v.z / h * 0.9D);
            p.setDeltaMovement(v.x, Math.min(v.y, 0.42D), v.z);
        }

        if (at.getY() < level.getMinBuildHeight() + 8 || outside < 0.02F) return;
        int most = switch (mc.options.particles().get()) { case ALL -> 170; case DECREASED -> 80; case MINIMAL -> 25; };
        fly(level, eye, wind, ZubrWeather.SAND.get(), (int) (most * sand * gust), 1.05D, -0.02D);
        fly(level, eye, wind, ZubrWeather.MIST.get(), (int) (most * 0.04F * sand * gust), 0.9D, 0.0D);
        fly(level, eye, wind, ZubrWeather.FLAKE.get(), (int) (most * 1.2F * snow * gust), 0.75D, -0.10D);
        fly(level, eye, wind, ZubrWeather.MIST.get(), (int) (most * 0.05F * Math.max(rain, snow) * gust), 0.7D, 0.0D);
        if (rain > 0.2F && level.random.nextFloat() < 0.45F * rain * gust && level.getBiome(at).value().getBaseTemperature() < 1.5F) fly(level, eye, wind, ZubrWeather.LEAF.get(), 1, 0.6D, 0.02D);
    }

    /** Доля открытого неба вокруг: у порога буря уже видна, в глубине дома нет. */
    private static float openness(ClientLevel level, BlockPos at) {
        int n = 0;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (Storm.open(level, at.offset(x * 3, 0, z * 3))) n++;
        return Storm.open(level, at) ? Math.max(0.6F, n / 9.0F) : n / 12.0F;
    }

    private static StormLoop keep(Minecraft mc, StormLoop loop, SoundEvent sound, int which) {
        float want = which == 0 ? rain : which == 1 ? sand : snow;
        if (want <= 0.01F || loop != null && !loop.isStopped() && mc.getSoundManager().isActive(loop)) return loop;
        StormLoop next = new StormLoop(sound, which);
        mc.getSoundManager().play(next);
        return next;
    }

    private static void fly(ClientLevel level, Vec3 eye, Vec3 wind, ParticleOptions type, int count, double speed, double fall) {
        RandomSource r = level.random;
        double s = speed * (0.7D + 0.6D * gust);
        for (int i = 0; i < count; i++) {
            // Рождаются с наветренной стороны и пролетают мимо глаз
            double x = eye.x + (r.nextDouble() - 0.5D) * 26.0D - wind.x * 9.0D, y = eye.y + (r.nextDouble() - 0.42D) * 13.0D, z = eye.z + (r.nextDouble() - 0.5D) * 26.0D - wind.z * 9.0D;
            if (!Storm.open(level, BlockPos.containing(x, y, z))) continue;
            level.addParticle(type, true, x, y, z, wind.x * s, fall + (r.nextDouble() - 0.5D) * 0.12D, wind.z * s);
        }
    }

    // ---------------------------------------------------------------- туман (без шейдеров; у ZubrShaders свой)

    private static float reach() {
        return Mth.clamp(0.30F + 0.70F * outside, 0.0F, 1.0F);
    }

    private static void fog(ViewportEvent.RenderFog e) {
        if (e.getType() != FogType.NONE) return;
        float k = Math.max(rain * 0.75F, Math.max(sand, snow)) * reach();
        if (k <= 0.01F) return;
        float wantFar = snow >= sand && snow >= rain ? 20.0F : sand >= rain ? 24.0F : 80.0F;
        wantFar *= 1.35F - 0.45F * gust;
        boolean sky = e.getMode() == FogRenderer.FogMode.FOG_SKY;
        e.setNearPlaneDistance(Mth.lerp(k, e.getNearPlaneDistance(), sky ? -8.0F : wantFar * -0.15F));
        e.setFarPlaneDistance(Mth.lerp((float) Math.sqrt(k), e.getFarPlaneDistance(), wantFar));
        e.setCanceled(true);
    }

    private static void fogColor(ViewportEvent.ComputeFogColor e) {
        if (e.getCamera().getFluidInCamera() != FogType.NONE) return;
        float day = Mth.clamp((e.getRed() + e.getGreen() + e.getBlue()) / 3.0F * 2.1F, 0.02F, 1.0F);
        mix(e, sand * reach(), 0.80F * day, 0.60F * day, 0.36F * day);
        mix(e, snow * reach(), 0.80F * day, 0.86F * day, 0.94F * day);
        mix(e, rain * 0.6F * reach(), 0.42F * day, 0.46F * day, 0.52F * day);
    }

    private static void mix(ViewportEvent.ComputeFogColor e, float k, float r, float g, float b) {
        e.setRed(Mth.lerp(k, e.getRed(), r));
        e.setGreen(Mth.lerp(k, e.getGreen(), g));
        e.setBlue(Mth.lerp(k, e.getBlue(), b));
    }

    /** На сильном ветру камеру слегка качает. */
    private static void camera(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        float k = Math.max(rain, Math.max(sand, snow)) * outside * gust;
        if (k < 0.3F || mc.level == null || !mc.options.bobView().get()) return;
        double t = (mc.level.getGameTime() % 24000L + e.getPartialTick()) / 20.0D;
        e.setRoll(e.getRoll() + (float) (Math.sin(t * 3.1D) * 0.5D + Math.sin(t * 7.7D) * 0.25D) * k * 0.7F);
    }

    // ---------------------------------------------------------------- смерч

    public static void tornado(TornadoEntity t) {
        Minecraft mc = Minecraft.getInstance();
        if (!(t.level() instanceof ClientLevel level)) return;
        if (t.tickCount == 2) mc.getSoundManager().play(new TornadoLoop(t));
        int n = switch (mc.options.particles().get()) { case ALL -> 26; case DECREASED -> 15; case MINIMAL -> 9; };
        for (int i = 0; i < n; i++) {
            FunnelParticle p = FunnelParticle.create(level, t);
            if (p != null) mc.particleEngine.add(p);
        }
    }

    static Camera eye() {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
    }
}
