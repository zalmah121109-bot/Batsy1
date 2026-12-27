package ru.zubr.sounds.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.common.NeoForge;
import ru.zubr.sounds.ZubrSounds;

public final class SoundClient {
    private static final Room ROOM = new Room();
    static volatile float water;
    private static float wet;
    /** Громкость фоновых звуков. */
    static float wind, cave, leaves;
    private static Ambience windLoop, caveLoop, leavesLoop;
    private static int dripIn = 200;

    private SoundClient() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SoundClient::tick);
        NeoForge.EVENT_BUS.addListener(SoundClient::plain);
        NeoForge.EVENT_BUS.addListener(SoundClient::streamed);
    }

    // Эти события приходят из звукового потока, когда источник уже создан
    private static void plain(PlaySoundSourceEvent e) {
        started(e.getSound(), e.getChannel().source);
    }

    private static void streamed(PlayStreamingSourceEvent e) {
        started(e.getSound(), e.getChannel().source);
    }

    private static void started(SoundInstance sound, int source) {
        try {
            boolean music = sound.getSource() == SoundSource.MUSIC || sound.getSource() == SoundSource.RECORDS && sound.isRelative();
            boolean flat = sound.isRelative() || sound.getAttenuation() == SoundInstance.Attenuation.NONE;
            Echo.attach(source, new Echo.Voice(music || flat ? 0.0F : wall(sound), music, flat));
        } catch (RuntimeException ex) {
            Echo.LOG.debug("Звук без эффектов: {}", ex.toString());
        }
    }

    /** Сколько стен между звуком и ухом: 0 — открыто, 1 — глухо. */
    private static float wall(SoundInstance sound) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return 0.0F;
        Vec3 ear = mc.gameRenderer.getMainCamera().getPosition(), from = new Vec3(sound.getX(), sound.getY(), sound.getZ()), d = ear.subtract(from);
        double len = d.length();
        if (len < 1.6D || len > 96.0D) return 0.0F;
        BlockPos self = BlockPos.containing(from), own = BlockPos.containing(ear), last = self;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        float sum = 0.0F;
        int steps = (int) Math.ceil(len * 2.0D);
        for (int i = 1; i < steps && sum < 1.0F; i++) {
            Vec3 at = from.add(d.scale((double) i / steps));
            pos.set(Mth.floor(at.x), Mth.floor(at.y), Mth.floor(at.z));
            if (pos.equals(last) || pos.equals(self) || pos.equals(own)) continue;
            last = pos.immutable();
            BlockState s = level.getBlockState(last);
            if (s.isAir()) continue;
            if (s.is(BlockTags.WOOL)) sum += 0.6F;
            else if (s.isCollisionShapeFullBlock(level, last)) sum += s.is(BlockTags.LEAVES) ? 0.05F : s.is(BlockTags.PLANKS) || s.is(BlockTags.IMPERMEABLE) ? 0.25F : 0.36F;
        }
        return Math.min(1.0F, sum);
    }

    private static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer p = mc.player;
        if (level == null || p == null) {
            wind = cave = leaves = wet = 0.0F;
            windLoop = caveLoop = leavesLoop = null;
            return;
        }
        if (mc.isPaused()) return;
        wet = Mth.approach(wet, p.isEyeInFluid(FluidTags.WATER) || p.isEyeInFluid(FluidTags.LAVA) ? 1.0F : 0.0F, 0.14F);
        ROOM.tick(level, p);
        if (p.tickCount % 2 == 0) Echo.update(ROOM.closed, ROOM.size, ROOM.hardness, wet);
        ambience(mc, level, p);
    }

    private static void ambience(Minecraft mc, ClientLevel level, LocalPlayer p) {
        RandomSource r = level.random;
        BlockPos at = BlockPos.containing(p.getEyePosition());
        boolean sky = level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
        float open = sky ? level.getBrightness(LightLayer.SKY, at) / 15.0F : 0.0F;
        // Выше облаков воет, у земли лишь дышит
        float height = Mth.clamp((float) (p.getEyeY() - 75.0D) / 130.0F, 0.0F, 1.0F);
        float speed = Mth.clamp((float) p.getDeltaMovement().length() - 0.35F, 0.0F, 1.2F);
        float gust = 0.7F + 0.3F * (float) Math.sin(level.getGameTime() % 24000L / 47.0D) * (float) Math.sin(level.getGameTime() % 24000L / 23.0D + 1.0D);
        float windWant = open * open * (0.05F + 0.75F * height + 0.12F * level.getRainLevel(1.0F)) * gust + speed * open * 0.6F;
        boolean deep = sky && p.getEyeY() < level.getHeight(Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ()) - 8;
        float caveWant = deep ? (1.0F - open) * ROOM.closed * (0.25F + 0.75F * ROOM.size) * 0.8F : 0.0F;
        if (p.tickCount % 20 == 0) leafWant = leafiness(level, at) * open;
        float dry = 1.0F - wet * 0.9F;
        wind = Mth.lerp(0.05F, wind, windWant * dry);
        cave = Mth.lerp(0.03F, cave, caveWant * dry);
        leaves = Mth.lerp(0.04F, leaves, leafWant * (0.35F + 0.5F * gust) * dry);

        windLoop = keep(mc, windLoop, ZubrSounds.WIND, 0, wind);
        caveLoop = keep(mc, caveLoop, ZubrSounds.CAVE, 1, cave);
        leavesLoop = keep(mc, leavesLoop, ZubrSounds.LEAVES, 2, leaves);

        // Капли в глубине, с эхом
        if (deep && ROOM.closed > 0.5F && --dripIn <= 0) {
            dripIn = 70 + r.nextInt(320);
            double a = r.nextDouble() * Math.PI * 2.0D, d = 4.0D + r.nextInt(9);
            mc.getSoundManager().play(new SimpleSoundInstance(ZubrSounds.DRIP, SoundSource.AMBIENT, 0.55F, 0.8F + r.nextFloat() * 0.5F, r,
                    p.getX() + Math.cos(a) * d, p.getY() + r.nextDouble() * 2.0D, p.getZ() + Math.sin(a) * d));
        }
    }

    private static float leafWant;

    private static float leafiness(ClientLevel level, BlockPos at) {
        int n = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -8; x <= 8; x += 2) for (int z = -8; z <= 8; z += 2) for (int y = -1; y <= 9; y += 2) {
            if (level.getBlockState(pos.set(at.getX() + x, at.getY() + y, at.getZ() + z)).is(BlockTags.LEAVES)) n++;
        }
        return Mth.clamp(n / 45.0F, 0.0F, 1.0F);
    }

    private static Ambience keep(Minecraft mc, Ambience loop, SoundEvent sound, int which, float level) {
        if (level < 0.015F || loop != null && !loop.isStopped() && mc.getSoundManager().isActive(loop)) return loop;
        Ambience next = new Ambience(sound, which);
        mc.getSoundManager().play(next);
        return next;
    }

    /** Для проверки: что сейчас слышит мод. */
    public static String debug() {
        return String.format(java.util.Locale.ROOT, "efx=%b voices=%d closed=%.2f size=%.2f hard=%.2f water=%.2f wind=%.2f cave=%.2f leaves=%.2f",
                Echo.working(), Echo.voices(), ROOM.closed, ROOM.size, ROOM.hardness, wet, wind, cave, leaves);
    }
}
