package ru.betsy.selftest;

import java.util.*;
import java.util.function.IntFunction;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;
import ru.betsy.*;
import static ru.betsy.selftest.SelfTest.*;

public class Film {
    static volatile Vec3 cam, aim; static volatile boolean fwd, sprint; static volatile int view, fov = 70; static volatile float rate = 5; static volatile boolean track; static boolean sized; static java.lang.reflect.Method setPos; static float ty, tp2; static Vec3 tpos, taim;
    static ArmorStand stand; static float cy, cp; static boolean snap = true; static long lastNs; static double fovNow = 70; static int fpsN; static long fpsT;
    static int endAt;

    static void clear() { cam = null; aim = null; track = false; tpos = null; fwd = sprint = false; view = 0; fov = 70; rate = 5; endAt = 0; snap = true; }

    /** Каждый кадр: плавно ведёт взгляд игрока или внешнюю камеру. */
    static void frame(float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!sized) { sized = true; int W = Integer.getInteger("film.w", 854), H = W == 854 ? 480 : 720; org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), W, H); org.lwjgl.glfw.GLFW.glfwSetWindowPos(mc.getWindow().getWindow(), 0, 0); }
        mc.getToasts().clear(); mc.gui.getChat().clearMessages(false);
        long now = System.nanoTime(); double dt = Math.min(.2, (now - lastNs) / 1e9); lastNs = now;
        fpsN++; if (now - fpsT > 5_000_000_000L) { log("fps " + fpsN / 5); fpsN = 0; fpsT = now; }
        mc.options.keyUp.setDown(fwd); mc.options.keySprint.setDown(sprint);
        fovNow += (fov - fovNow) * Math.min(1, dt * 4); if (Math.abs(mc.options.fov().get() - fovNow) >= 1) mc.options.fov().set((int) Math.round(fovNow));
        Vec3 c = cam, from; Entity who;
        if (c != null) {
            if (stand == null || stand.level() != mc.level) stand = new ArmorStand(mc.level, c.x, c.y, c.z);
            stand.setPos(c.x, c.y - stand.getEyeHeight(), c.z); stand.xo = stand.xOld = c.x; stand.yo = stand.yOld = stand.getY(); stand.zo = stand.zOld = c.z;
            if (mc.getCameraEntity() != stand) { mc.setCameraEntity(stand); snap = true; }
            mc.options.hideGui = true; who = stand; from = c;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        } else {
            if (mc.getCameraEntity() != mc.player) { mc.setCameraEntity(mc.player); snap = true; }
            mc.options.hideGui = track; who = mc.player; from = mc.player.getEyePosition(pt);
            mc.options.setCameraType(track ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
        }
        Vec3 to = aim;
        if (to == null) for (Entity e : mc.level.entitiesForRendering()) if (e instanceof BetsyEntity b) to = b.getPosition(pt).add(0, b.isHanging() ? 1.6 : b.isHiding() ? .8 : 1.6, 0);
        if (to != null) {
            Vec3 d = to.subtract(from); float wy = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90, wp = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
            float k = snap ? 1 : (float) (1 - Math.exp(-dt * rate));
            if (Math.hypot(d.x, d.z) > .6) cy += Mth.wrapDegrees(wy - cy) * k; cp += (Mth.clamp(wp, -80, 80) - cp) * k; snap = false;
        }
        who.setYRot(cy); who.setXRot(cp); who.yRotO = cy; who.xRotO = cp; who.setYHeadRot(cy);
        if (who == stand) { stand.yHeadRotO = cy; stand.yBodyRot = stand.yBodyRotO = cy; }
    }

    /** Камера сбоку едет рядом с бегущим игроком. */
    static float[] trackCamera(net.minecraft.client.Camera c, float pt) {
        if (!track) return null;
        Minecraft mc = Minecraft.getInstance(); Vec3 a = mc.player.getPosition(pt), b = a;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof BetsyEntity) b = e.getPosition(pt);
        Vec3 mid = a.add(b).scale(.5); double gap = Math.min(16, a.distanceTo(b));
        Vec3 pos = new Vec3(ox + 5.5 + gap * .55, mid.y + 2.6 + gap * .12, mid.z - 3.5), look = mid.add(0, 1.0, 0);
        double k = .08; tpos = tpos == null ? pos : new Vec3(pos.x, tpos.y + (pos.y - tpos.y) * k, tpos.z + (pos.z - tpos.z) * .25); taim = taim == null || tpos == pos ? look : new Vec3(look.x, taim.y + (look.y - taim.y) * k, look.z);
        try { if (setPos == null) { setPos = net.minecraft.client.Camera.class.getDeclaredMethod("setPosition", Vec3.class); setPos.setAccessible(true); } setPos.invoke(c, tpos); } catch (Exception x) { throw new RuntimeException(x); }
        Vec3 d = taim.subtract(tpos); return new float[]{(float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90, (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)))};
    }

    static Vec3 at(double x, double y, double z) { return new Vec3(ox + x, gy + y, oz + z); }
    static BetsyEntity mk(double x, double y, double z, int stage) { BetsyEntity e = Platform.entityType().create(w); e.moveTo(ox + x, gy + y, oz + z, 180, 0); e.yBodyRot = e.yHeadRot = 180; if (stage > 0) e.setup(p, stage); return e; }
    static void add(BetsyEntity e) { need(w.addFreshEntity(e), "not added"); }
    static void cut(String n) { log("CUT " + System.currentTimeMillis() + " " + n); }
    /** cutAt — с какого тика сцена идёт в ролик; tail — сколько тиков показать после конца. */
    static Step sc(String name, int cutAt, int max, int tail, Runnable start, IntFunction<Boolean> tick) {
        return new Step(name, max + 200, () -> { clear(); w.setDayTime(13300); start.run(); }, n -> {
            if (n == cutAt) cut(name);
            if (endAt == 0 && (Boolean.TRUE.equals(tick.apply(n)) || n >= max)) { endAt = n + tail; log(name + " finished at " + n + " hits=" + hits + " " + pos(one())); }
            if (endAt > 0 && n >= endAt) { cut("-"); clear(); aim = at(0, 1.6, 10); return "ok"; }
            return null;
        });
    }
    static void door(int x, int z, Block b, Direction f) { BlockState d = b.defaultBlockState().setValue(DoorBlock.FACING, f); set(x, 0, z, d); set(x, 1, z, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER)); }
    static int step(int z) { int k = -z - 8; if (k < 0) return 0; int m = k % 24; return 1 + (m < 12 ? m / 2 : (23 - m) / 2); }

    static List<Step> build() {
        BlockState stone = Blocks.STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState(), plank = Blocks.SPRUCE_PLANKS.defaultBlockState(), log = Blocks.OAK_LOG.defaultBlockState(), glass = Blocks.GLASS.defaultBlockState(),
            leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), dark = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        // Лес вокруг площадки
        Random r = new Random(4);
        for (int i = 0; i < 90; i++) {
            int x = r.nextInt(80) - 40, z = r.nextInt(120) - 70, h = 5 + r.nextInt(4);
            if (Math.abs(x) < 19 && z < 34) continue;
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int y = h - 2; y <= h + 1; y++) if (Math.abs(a) + Math.abs(b) < (y > h - 1 ? 3 : 4)) set(x + a, y, z + b, i % 3 == 0 ? dark : leaf);
            for (int y = 0; y < h; y++) set(x, y, z, log);
        }
        for (int i = 0; i < 260; i++) { int x = r.nextInt(70) - 35, z = r.nextInt(100) - 60; if (Math.abs(x) > 7) set(x, 0, z, Blocks.FERN.defaultBlockState()); }
        DIRTY.clear();
        List<Step> l = new ArrayList<>();
        l.add(sc("peek", 5, 300, 15, () -> { fill(1, 0, 7, 4, 4, 9, plank); fill(-9, 0, 9, -3, 4, 10, plank); aim = at(0, 1.6, 10); fov = 50; for (int k = 0; k < 30 && all().isEmpty(); k++) Director.spawnPeek(p); need(!all().isEmpty(), "no peek"); }, n -> { BetsyEntity e = one(); if (e != null && e.peeking() != 0) sc++; if (sc == 1) { aim = e.position().add(-1.5, 1.9, 0); fov = 34; } if (sc == 45) aim = null; return e == null || n > 200; }));
        l.add(sc("back", 5, 300, 15, () -> { fill(1, 0, 7, 4, 4, 9, plank); fill(-9, 0, 9, -3, 4, 10, plank); fov = 60; hideAt = 0; for (int k = 0; k < 30 && all().isEmpty(); k++) Director.spawnPeek(p); need(!all().isEmpty(), "no peek"); cam = all().get(0).position().add(-3, 2.6, 3.2); }, n -> { BetsyEntity e = one(); return e == null || n > 220; }));
        l.add(sc("walk", 5, 300, 15, () -> { fill(1, 0, 7, 4, 4, 9, plank); fill(-9, 0, 9, -3, 4, 10, plank); aim = at(0, 1.6, 10); fov = 50; for (int k = 0; k < 30 && all().isEmpty(); k++) Director.spawnPeek(p); need(!all().isEmpty(), "no peek"); }, n -> { BetsyEntity e = one(); if (e != null) { aim = e.position().add(0, 1.9, 0); fov = 40; } if (n > 40 && n % 2 == 0) tp(Math.sin((n - 40) * .02) * 2.2, 0, 0, 0, 0); return e == null || n > 260; }));
        return l;
    }
}
