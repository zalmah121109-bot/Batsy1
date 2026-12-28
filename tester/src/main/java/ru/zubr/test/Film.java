package ru.zubr.test;

import static ru.zubr.test.ZubrTest.*;

import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Съёмка: часы игры идут от кадра к кадру, поэтому запись плавная при любой скорости отрисовки. */
final class Film {
    static final int FPS = 30;
    static volatile long clock; static volatile double speed = 1;
    /** Камера от времени сцены в секундах: x y z глаза и точка взгляда, всё от центра площадки. */
    static volatile DoubleFunction<double[]> cam;
    static volatile String rec; static volatile int frame, total; static volatile boolean hud, ready;
    static int extra; static volatile int[] heavy = {0, 0};
    static Process ff; static OutputStream pipe;

    static void init() {
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> aim());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> { try { shoot(); } catch (Exception x) { throw new RuntimeException(x); } });
        NeoForge.EVENT_BUS.addListener((PlaySoundSourceEvent e) -> {
            if (rec == null || !ready) return;
            var s = e.getSound(); var c = Minecraft.getInstance().gameRenderer.getMainCamera(); Vec3 d = new Vec3(s.getX(), s.getY(), s.getZ()).subtract(c.getPosition());
            double yaw = Math.toRadians(c.getYRot()); double pan = d.length() < .1 ? 0 : (d.x * -Math.cos(yaw) + d.z * -Math.sin(yaw)) / d.length();
            System.out.println(String.format(Locale.ROOT, "SND %s %d %s %.2f %.2f %.2f %.2f", rec, frame, s.getSound().getLocation(), d.length(), pan, s.getVolume(), s.getPitch()));
        });
    }

    static void aim() {
        Minecraft mc = Minecraft.getInstance();
        if (cam == null || o == null || mc.player == null) return;
        if (clock == 0) { clock = System.nanoTime(); Util.timeSource = () -> clock; }
        double[] c = cam.apply(rec == null ? 0 : (double) frame / FPS);
        double x = o.getX() + .5 + c[0], y = o.getY() + c[1], z = o.getZ() + .5 + c[2], dx = c[3] - c[0], dy = c[4] - c[1], dz = c[5] - c[2];
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        var q = mc.player; y -= q.getEyeHeight();
        q.setPos(x, y, z); q.xo = q.xOld = x; q.yo = q.yOld = y; q.zo = q.zOld = z; q.setDeltaMovement(0, 0, 0);
        q.setYRot(yaw); q.yRotO = yaw; q.setXRot(pitch); q.xRotO = pitch; q.setYHeadRot(yaw); q.yHeadRotO = yaw; q.yBob = q.yBobO = yaw; q.xBob = q.xBobO = pitch;
        mc.options.hideGui = !hud; mc.options.bobView().set(false);
    }

    static void shoot() throws Exception {
        if (clock == 0) return;
        // Во время обвала после каждого тика даём кадры впустую, часы стоят: иначе перерисовка чанков не поспевает
        if (extra > 0) { extra--; return; }
        long was = clock / 50_000_000L; clock += (long) (1e9 / FPS * speed);
        if (rec != null && ready && clock / 50_000_000L != was && frame >= heavy[0] && frame <= heavy[1]) extra = 4;
        if (rec == null || !ready) return;
        Minecraft mc = Minecraft.getInstance();
        var t = mc.getMainRenderTarget(); int W = t.width / 2 * 2, H = t.height / 2 * 2;
        if (pipe == null) {
            ff = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", t.width + "x" + t.height, "-r", "" + FPS, "-i", "-", "-vf", "crop=" + W + ":" + H + ":0:0", "-c:v", "libx264", "-crf", "15", "-preset", "veryfast", "-pix_fmt", "yuv420p", rec + ".mp4").redirectErrorStream(true).redirectOutput(new java.io.File(rec + ".log")).start();
            pipe = ff.getOutputStream();
        }
        try (var img = Screenshot.takeScreenshot(t)) {
            int[] px = img.getPixelsRGBA(); ByteBuffer b = ByteBuffer.allocate(px.length * 4).order(ByteOrder.LITTLE_ENDIAN); b.asIntBuffer().put(px); pipe.write(b.array());
        }
        if (++frame >= total) { pipe.close(); ff.waitFor(); pipe = null; ready = false; log("filmed " + rec + " " + frame); rec = null; }
    }

    static double ease(double t, double a, double b) { double k = Math.max(0, Math.min(1, (t - a) / (b - a))); return k * k * (3 - 2 * k); }
    static double mix(double a, double b, double k) { return a + (b - a) * k; }
    /** Облёт вокруг точки взгляда. */
    static DoubleFunction<double[]> orbit(double r0, double r1, double a0, double a1, double h0, double h1, double look, double sec) {
        return t -> { double k = ease(t, 0, sec), a = Math.toRadians(mix(a0, a1, k)), r = mix(r0, r1, k); return new double[]{Math.cos(a) * r, mix(h0, h1, k), Math.sin(a) * r, 0, look, 0}; };
    }

    static void scene(List<Step> l, String name, double sec, boolean withHud, DoubleFunction<double[]> path, Runnable build, IntConsumer act) {
        l.add(new Step(name + "-build", 30, 12, () -> { cmd("ruin off"); cmd("kill @e[type=!player]"); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); p.getInventory().clearContent(); cam = path; hud = withHud; speed = 1; flat(o, 27); build.run(); }, n -> null));
        l.add(new Step(name + "-wait", 20, 50, () -> { cmd("kill @e[type=!player]"); cmd("ruin on"); }, n -> null));
        l.add(new Step(name, 100000, 0, () -> { heavy = name.equals("s3") ? new int[]{50, 112} : new int[]{28, 90}; frame = 0; total = (int) (sec * FPS); rec = name; ready = true; }, n -> { double[] c = path.apply(Math.min(sec, frame / (double) FPS)); p.setPos(o.getX() + .5 + c[0] * .8, o.getY() + Math.max(1, c[1] - 1.6), o.getZ() + .5 + c[2] * .8); act.accept(n); return rec == null ? "ok" : null; }));
    }

    static void swing() { Minecraft mc = Minecraft.getInstance(); mc.execute(() -> mc.player.swing(InteractionHand.MAIN_HAND)); }
    static void tnt(double x, double z, int fuse) { cmd(String.format(Locale.ROOT, "summon tnt %.2f %.2f %.2f {fuse:%d}", o.getX() + .5 + x, (double) o.getY(), o.getZ() + .5 + z, fuse)); }

    static void tower(BlockPos c, int h, net.minecraft.world.level.block.Block a, net.minecraft.world.level.block.Block roof) {
        for (int y = 0; y < h; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Math.abs(x) == 2 || Math.abs(z) == 2) w.setBlock(c.offset(x, y, z), st(Math.abs(x) == 2 && Math.abs(z) == 2 ? Blocks.COBBLESTONE : y % 5 == 3 && (x == 0 || z == 0) ? Blocks.GLASS : a), 2);
        for (int k = 0; k < 4; k++) for (int x = k - 3; x <= 3 - k; x++) for (int z = k - 3; z <= 3 - k; z++) w.setBlock(c.offset(x, h + k, z), st(roof), 2);
    }

    static List<Step> scenes() {
        List<Step> l = new ArrayList<>();
        l.add(new Step("0-load", 100, 100, () -> { p.setGameMode(GameType.CREATIVE); clear(); w.setDayTime(3300); o = biome("plains"); tp(o.above(6), 0, 0); }, n -> null));
        // 1. Опоры и уровень
        scene(l, "s1", 9.5, false, orbit(15, 13, 28, 48, 4.2, 3.2, 3.6, 8.5), () -> table(o), n -> {
            if (n == 1) p.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(ru("spirit_level")));
            if (n == 16 || n == 76) log("gauge " + p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(o.above(5)), Direction.UP, o.above(5), false)));
            if (n == 64) w.destroyBlock(o.offset(3, 1, 3), false);
            if (n == 118) { w.destroyBlock(o.offset(3, 1, -3), false); w.destroyBlock(o.offset(-3, 1, 3), false); w.destroyBlock(o.offset(-3, 1, -3), false); }
        });
        // 2. Кувалда от первого лица
        scene(l, "s2", 9, true, t -> { double b = ease(t, 3.6, 5.4), y = ease(t, 4.2, 6.0), s = ease(t, 1.1, 1.7) + ease(t, 2.1, 2.7); return new double[]{mix(9.2, 17.5, b), 1.62, mix(3.2 - s * 2.6, 3.5, b), mix(6, 2, b), mix(1.3, 6.5, y), mix(4 - s * 3, 0, b)}; },
            () -> { house(o); cmd("item replace entity @s weapon.mainhand with zubrruins:sledgehammer"); }, n -> {
            for (int k = 0; k < 3; k++) { if (n == 17 + k * 20) swing(); if (n == 20 + k * 20) p.gameMode.destroyBlock(o.offset(6, 1, 4 - k * 3)); }
        });
        // 3. Взрыв
        scene(l, "s3", 6.5, false, orbit(23, 21, 52, 35, 6.5, 4.8, 6.5, 6.5), () -> house(o), n -> {
            if (n == 2) for (double[] q : new double[][]{{7.2, -3}, {7.2, 3}, {3, 6.2}, {-3, 6.2}, {0, 0}, {5, 4}}) tnt(q[0], q[1], 34);
        });
        // 4. Землетрясение
        scene(l, "s4", 10, false, orbit(26, 24, 40, 58, 8.5, 6.5, 5, 10), () -> { house(o); tower(o.offset(3, 0, -14), 14, Blocks.BRICKS, Blocks.DARK_OAK_PLANKS); tower(o.offset(-15, 0, 5), 11, Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS); }, n -> { if (n == 10) cmd("ruin quake 30"); });
        // 5. Полный обвал, без замедления
        scene(l, "s5", 6, false, orbit(18, 21, 35, 52, 2.2, 4.6, 6, 6), () -> house(o), n -> {
            if (n == 20) try { Class.forName("ru.zubr.ruins.Ruins").getMethod("topple", net.minecraft.server.level.ServerLevel.class, BlockPos.class, int.class).invoke(null, w, o.offset(6, 0, 0), 32); } catch (Exception x) { throw new RuntimeException(x); }
        });
        // 6. Кто не спрятался
        scene(l, "s6", 7, false, orbit(13, 12, 24, 44, 2.6, 2.4, 2.4, 7), () -> { table(o); for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) w.setBlock(o.offset(x, 6, z), st(Blocks.STONE_BRICKS), 2); }, n -> {
            if (n == 1) for (int[] q : new int[][]{{0, 0}, {2, 1}, {-2, 1}, {1, -2}, {-1, 2}, {-1, -2}, {2, -1}}) cmd("summon husk " + (o.getX() + q[0] + .5) + " " + o.getY() + " " + (o.getZ() + q[1] + .5) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[-55f,0f]}");
            if (n == 44) for (int x = -3; x <= 3; x += 6) for (int z = -3; z <= 3; z += 6) w.destroyBlock(o.offset(x, 1, z), false);
        });
        l.removeIf(x -> x.name().matches("s[1246](-.*)?"));
        return l;
    }

    static net.minecraft.world.item.Item ru(String id) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("zubrruins", id)); }
}
