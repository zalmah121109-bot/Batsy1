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
        l.add(sc("eye", 12, 200, 0, () -> { BetsyEntity e = mk(0, 0, 4, 0); e.setNoAi(true); add(e); cam = at(-.5, 2.55, 2.35); aim = at(.05, 2.5, 4); fov = 50; tp(-6, 0, 0, 0, 0); }, n -> { if (n % 2 == 0) { double a = Math.sin(n * .045) * 7; tp(a, 0, -1, 0, 0); } if (n == 120) one().setAggressive(true); return false; }));
        l.add(sc("eye2", 12, 130, 0, () -> { BetsyEntity e = mk(0, 0, 4, 0); e.setNoAi(true); e.setLeftHanded(true); add(e); cam = at(-.7, 2.9, 2.1); aim = at(0, 2.8, 4); fov = 50; tp(-6, 0, 0, 0, 0); }, n -> { if (n % 2 == 0) { double a = Math.sin(n * .05) * 7; tp(a, 0, -1, 0, 0); } return false; }));
        l.add(sc("peek", 5, 300, 15, () -> { fill(2, 0, 9, 5, 4, 11, plank); fill(-9, 0, 12, -4, 4, 13, plank); aim = at(0, 1.6, 10); fov = 50; for (int k = 0; k < 30 && all().isEmpty(); k++) Director.spawnPeek(p); need(!all().isEmpty(), "no peek"); }, n -> { BetsyEntity e = one(); if (e != null && e.peeking() != 0) sc++; if (sc == 1) { aim = e.position().add(-1.5, 1.9, 0); fov = 24; } if (sc == 45) aim = null; return e == null || n > 200; }));
        l.add(sc("owl", 5, 260, 0, () -> { add(mk(0, 0, 7, 2)); fov = 42; }, n -> { if (one() != null) one().setDeltaMovement(0, 0, 0); return n > 190 || one() == null; }));
        l.add(sc("ceiling", 10, 420, 18, () -> { fill(-9, 6, -6, 9, 6, 26, stone); fill(-9, 0, -6, -9, 5, 26, stone); for (int z = -4; z < 26; z += 3) { set(-8, 0, z, Blocks.LANTERN.defaultBlockState()); set(-3, 0, z, Blocks.LANTERN.defaultBlockState()); set(4, 0, z, Blocks.LANTERN.defaultBlockState()); } BlockPos s = BlockPos.containing(at(1, 5, 13)), g = BlockPos.containing(at(0, 5, 0));
            BetsyEntity e = mk(1, 5, 13, 0); e.crawl(p, Crawl.path(w, new Crawl.Spot(s, Direction.UP), g, q -> q.face() == Direction.UP && q.pos().equals(g), true, 40), g); add(e); tp(0, 0, 0, 180, 0); cam = at(3.6, 2.6, 10); fov = 60; rate = 12; }, n -> { BetsyEntity e = one(); if (e != null) cam = at(3.6, 2.6, Math.max(1.5, e.getZ() - oz - 2.5)); return hits > 0; }));
        l.add(sc("wall", -5, 900, 20, () -> { fill(-2, 0, -2, 2, 9, 2, stone); fill(-3, 9, -3, 3, 9, 3, stone); tp(0, 10, 1, 0, 0); put(0, 13); cam = at(8, 5, 10); fov = 65; sc = 0; }, n -> { BetsyEntity e = one(); if (e != null && e.isFlying()) { e.discard(); put(0, 7); } if (e != null && e.isClimbing() && sc++ == 0) cut("wall"); if (e != null && e.isClimbing()) cam = at(5.5, e.getY() - gy + 1.5, 7); return hits > 0; }));
        l.add(sc("swoop", 40, 400, 18, () -> { put(0, 34); fov = 38; }, n -> { if (n % 4 == 0) tp(0, 0, (n % 8) * .03, 0, 0); if (n == 75) fov = 55; return hits > 0; }));
        l.add(sc("hover", 12, 110, 0, () -> { BetsyEntity e = mk(0, 1.5, 6, 0); e.setNoAi(true); e.setNoGravity(true); e.setAggressive(true); add(e); cam = at(-2.4, 2.4, 2.5); aim = at(0, 2.8, 6); fov = 70; }, n -> false));
        l.add(sc("death", 5, 150, 0, () -> { BetsyEntity e = mk(0, 0, 6, 2); add(e); cam = at(-2.6, 2, 2.2); aim = at(0, 1.2, 6); fov = 60; }, n -> { if (n == 22 && one() != null) one().hurt(w.damageSources().genericKill(), 4000); return false; }));
        l.add(sc("death2", 5, 150, 0, () -> { BetsyEntity e = mk(0, 0, 6, 2); e.setLeftHanded(true); add(e); cam = at(2.6, 2, 2.2); aim = at(0, 1.2, 6); fov = 60; }, n -> { if (n == 22 && one() != null) one().hurt(w.damageSources().genericKill(), 4000); return false; }));
        return l;
    }
}
