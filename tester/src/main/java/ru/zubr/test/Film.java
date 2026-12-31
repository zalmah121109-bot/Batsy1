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
    static int extra, stale; static boolean level = true; static volatile int[] heavy = {0, 0};
    static Process ff; static OutputStream pipe;

    static void init() {
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> aim());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> { try { shoot(); } catch (Throwable x) { x.printStackTrace(System.out); log("FAIL film " + x); System.out.flush(); Runtime.getRuntime().halt(1); } });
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
        if (rec != null && ready) drain();
        if (extra > 0) { extra--; return; }
        long was = clock / 50_000_000L; clock += (long) (1e9 / FPS * speed);
        if (rec != null && ready && clock / 50_000_000L != was) extra = lag() ? 3 : 2;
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

    static Object manager; static java.lang.reflect.Method update, upload; static boolean looked;
    /** Перестраивает все изменённые куски мира сразу, не растягивая на много кадров. */
    static void drain() throws Exception {
        if (!looked) {
            looked = true;
            Class<?> c = Class.forName("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer"); Object r = c.getMethod("instance").invoke(null);
            for (var f : c.getDeclaredFields()) if (f.getType().getSimpleName().equals("RenderSectionManager")) { f.setAccessible(true); manager = f.get(r); }
            for (var m : manager.getClass().getMethods()) { if (m.getName().equals("updateChunks") && m.getParameterCount() == 1) update = m; if (m.getName().equals("uploadChunks") && m.getParameterCount() == 0) upload = m; }
            log("drain " + update + " " + upload);
        }
        Class<?> dev = Class.forName("net.caffeinemc.mods.sodium.client.gl.device.RenderDevice"); dev.getMethod("enterManagedCode").invoke(null);
        try { update.invoke(manager, true); upload.invoke(manager); } finally { dev.getMethod("exitManagedCode").invoke(null); }
    }

    static boolean lag() { for (int i = 0; i + 1 < heavy.length; i += 2) if (frame >= heavy[i] && frame <= heavy[i + 1]) return true; return false; }
    static final Map<String, int[]> HEAVY = Map.of("v0", new int[]{95, 165}, "v1", new int[]{28, 40, 88, 130}, "v2", new int[]{24, 34, 62, 92}, "v3", new int[]{20, 120}, "v4", new int[]{60, 100, 130, 170, 200, 240});
    static double ease(double t, double a, double b) { double k = Math.max(0, Math.min(1, (t - a) / (b - a))); return k * k * (3 - 2 * k); }
    static double mix(double a, double b, double k) { return a + (b - a) * k; }
    /** Облёт вокруг точки взгляда. */
    static DoubleFunction<double[]> orbit(double r0, double r1, double a0, double a1, double h0, double h1, double look, double sec) {
        return t -> { double k = ease(t, 0, sec), a = Math.toRadians(mix(a0, a1, k)), r = mix(r0, r1, k); return new double[]{Math.cos(a) * r, mix(h0, h1, k), Math.sin(a) * r, 0, look, 0}; };
    }

    static void scene(List<Step> l, String name, double sec, boolean withHud, DoubleFunction<double[]> path, Runnable build, IntConsumer act) {
        l.add(new Step(name + "-build", 30, 12, () -> { cmd("ruin off"); cmd("kill @e[type=!player]"); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); p.getInventory().clearContent(); cam = path; hud = withHud; speed = 1; if (level) flat(o, 27); build.run(); }, n -> null));
        l.add(new Step(name + "-wait", 20, 50, () -> { cmd("kill @e[type=!player]"); cmd("ruin on"); }, n -> null));
        l.add(new Step(name, 100000, 0, () -> { heavy = HEAVY.getOrDefault(name, new int[0]); frame = 0; total = (int) (sec * FPS); rec = name; ready = true; }, n -> { double[] c = path.apply(Math.min(sec, frame / (double) FPS)); p.setPos(o.getX() + .5 + c[0] * .8, o.getY() + Math.max(1, c[1] - 1.6), o.getZ() + .5 + c[2] * .8); act.accept(n); return rec == null ? "ok" : null; }));
    }

    static void storm() {
        cmd("weather thunder 6000"); w.setRainLevel(1); w.setThunderLevel(1);
        Minecraft mc = Minecraft.getInstance(); mc.execute(() -> { mc.level.setRainLevel(1); mc.level.setThunderLevel(1); });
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
        l.removeIf(x -> x.name().startsWith("s"));
        scene(l, "v0", 6.5, false, t -> { double k = ease(t, 2.6, 4.6); return new double[]{mix(11, 17, k), mix(2.2, 3.4, k), mix(7, 11, k), mix(5, 2, k), mix(2.6, 6, k), mix(0, 0, k)}; }, () -> house(o), n -> {
            if (n >= 12 && n < 72 && n % 6 == 0) { int z = 4 - (n - 12) / 6; for (int y = 0; y < 2; y++) w.destroyBlock(o.offset(6, y, z), false); }
        });
        scene(l, "v1", 7, false, t -> new double[]{mix(4, 9, ease(t, 0, 7)), 4.2, 25, mix(3, 8, ease(t, 1, 5)), mix(8, 5, ease(t, 2, 5)), 0}, () -> tower(o, 17, Blocks.STONE_BRICKS, Blocks.DARK_OAK_PLANKS), n -> {
            if (n == 1) for (int k = 6; k < 17; k += 2) cmd("summon husk " + (o.getX() + k + .5) + " " + o.getY() + " " + (o.getZ() + (k % 4 == 0 ? 1.5 : -.5)) + " {NoAI:1b,PersistenceRequired:1b,Rotation:[-10f,0f]}");
            if (n == 20) for (int x = -1; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y < 2; y++) if (!w.getBlockState(o.offset(x, y, z)).isAir()) w.destroyBlock(o.offset(x, y, z), false);
        });
        scene(l, "v2", 5.5, true, t -> new double[]{-4.2 - ease(t, 1.6, 3), 1.62, 1.2, mix(0, 3, ease(t, 1.4, 2.8)), mix(2.4, 2.2, ease(t, 1, 3)), 0}, () -> {
            for (int[] q : new int[][]{{0, 0}, {9, -9}, {13, 7}, {-2, 12}, {20, -2}}) cmd("place feature minecraft:" + (q[0] == 13 ? "fancy_oak" : "oak") + " " + (o.getX() + q[0]) + " " + o.getY() + " " + (o.getZ() + q[1]));
            cmd("item replace entity @s weapon.mainhand with diamond_axe"); }, n -> { if (n == 14 || n == 6) swing(); if (n == 17) p.gameMode.destroyBlock(o.above()); });
        scene(l, "v3", 6.5, false, orbit(22, 20, 50, 38, 9, 8, 9, 6.5), () -> { house(o); storm(); }, n -> {
            if (n == 1) { long g = w.getGameTime() / 560 + 1; ((net.minecraft.world.level.storage.ServerLevelData) w.getLevelData()).setGameTime(g * 560 + 120 + Math.floorMod(g * 7919L, 300L) - 14); }
        });
        scene(l, "v4", 10, false, orbit(25, 23, 58, 44, 4, 5, 9, 10), () -> { house(o); storm(); }, n -> {
            if (n == 1) { cmd("summon zubrweather:tornado " + (o.getX() - 15) + " " + o.getY() + " " + (o.getZ() + 2)); }
            if (n % 20 == 2) for (var e : w.getAllEntities()) if (e.getType().toString().contains("tornado")) try { e.getClass().getMethod("aim", Vec3.class).invoke(e, Vec3.atCenterOf(o.offset(n > 110 ? 20 : 0, 0, 0))); } catch (Exception x) { throw new RuntimeException(x); }
        });
        l.removeIf(x -> x.name().startsWith("v"));
        // Стихии: толчок с разломом, рождение вулкана, извержение, лава, ночь
        scene(l, "e0", 11, false, orbit(30, 27, 40, 58, 15, 12, 3, 11), () -> { house(o.offset(-8, 0, -6)); tower(o.offset(9, 0, -12), 14, Blocks.BRICKS, Blocks.DARK_OAK_PLANKS); tower(o.offset(-14, 0, 12), 11, Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS); }, n -> { if (n == 8) { p.setPos(o.getX() + .5, o.getY(), o.getZ() + .5); cmd("quake 5"); } });
        DoubleFunction<double[]> far = t -> new double[]{mix(-14, -4, ease(t, 0, 8)), 9, -4, 0, 17, -71};
        scene(l, "e1", 8, false, far, () -> house(o.offset(14, 0, -8)), n -> { if (n == 1) speed = 2.7; if (n == 2) { p.setPos(o.getX() + .5, o.getY() + 1, o.getZ() - 11.5); p.setYRot(180); p.setXRot(-15); cmd("volcano grow 2"); } if (n % 100 == 0) log("volcano " + volcano()); });
        l.add(new Step("e-skip", 100000, 0, () -> { level = false; speed = 6; }, n -> { String[] v = volcano().split(" "); return v[0].equals("3") || v[0].equals("2") && Integer.parseInt(v[1]) <= 90 ? "ok " + volcano() : null; }));
        scene(l, "e2", 10, false, t -> new double[]{mix(-10, -4, ease(t, 0, 10)), mix(8, 10, ease(t, 0, 10)), mix(-12, 0, ease(t, 1, 5)), 0, mix(28, 38, ease(t, 1, 5)), -71}, () -> {}, n -> { if (n % 60 == 0) log("volcano " + volcano()); });
        scene(l, "e3", 9, false, t -> new double[]{mix(-26, -20, ease(t, 0, 9)), mix(17, 13, ease(t, 0, 9)), -16, 2, 9, -42}, () -> {}, n -> { if (n % 60 == 0) log("volcano " + volcano()); });
        scene(l, "e4", 8, false, t -> new double[]{mix(-16, -8, ease(t, 0, 8)), 9, -6, 0, 28, -71}, () -> w.setDayTime(14200), n -> { if (n % 60 == 0) log("volcano " + volcano()); });
        return l;
    }

    static net.minecraft.world.item.Item ru(String id) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("zubrruins", id)); }
}
