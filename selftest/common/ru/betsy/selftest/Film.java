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
        l.add(sc("watch", 25, 260, 25, () -> { add(mk(3, 0, 19, 1)); aim = at(-14, 2, -3); rate = 3; }, n -> { if (n == 50) { aim = null; fov = 32; } return n > 55 && one() == null; }));
        l.add(sc("tree", 25, 260, 25, () -> {
            for (int x = -7; x <= 7; x++) for (int z = 9; z <= 23; z++) for (int y = 9; y <= 13; y++) if (Math.hypot(x, z - 16) + (y - 9) * 1.1 < 7.5) set(x, y, z, leaf);
            fill(0, 0, 16, 1, 11, 17, log); BetsyEntity e = mk(-3, 6, 14, 0); e.hang(p, 1); add(e); aim = at(14, 3, 14); rate = 3;
        }, n -> { if (n == 45) { aim = null; fov = 38; } if (n == 95) { fwd = true; fov = 55; } if (one() == null) { fwd = false; return true; } return false; }));
        l.add(sc("stalk", 20, 420, 22, () -> { add(mk(0, 0, 24, 2)); cam = at(1.8, 2.1, -4.2); aim = at(-.4, 1.2, 8); fov = 55; tp(0, 0, 0, 180, 0); }, n -> {
            int m = n % 62; if (m == 40) tp(0, 0, 0, 0, 0); if (m == 0) tp(0, 0, 0, 180, 0); return hits > 0; }));
        l.add(sc("scare", 20, 130, 5, () -> aim = at(6, 1.7, 14), n -> { if (n == 45) Platform.sendScare(p, 2); if (n == 92) Platform.sendScare(p, 5); return false; }));
        l.add(sc("chase", 5, 420, 26, () -> { for (int z = -90; z <= -8; z++) fill(-5, 0, z, 5, step(z) - 1, z, stone); put(0, 21); fov = 40; }, n -> {
            if (n == 40) { fov = 75; aim = at(0, 6, -400); rate = 9; } if (n == 46) { track = true; fwd = sprint = true; } return hits > 0; }));
        l.add(sc("fly", 15, 420, 18, () -> { fill(0, 0, 0, 0, 9, 0, stone); tp(0, 10, 0, 0, 0); put(0, 15); cam = at(13, 7, 1); fov = 75; rate = 4; }, n -> hits > 0));
        l.add(sc("swim", 12, 420, 18, () -> { fill(-6, 0, -6, 6, 8, 26, stone); fill(-5, 1, -5, 5, 8, 25, Blocks.WATER.defaultBlockState()); fill(6, 1, -5, 6, 8, 25, glass); fill(-6, 0, -5, -6, 8, 25, Blocks.SEA_LANTERN.defaultBlockState()); fill(-5, 0, -5, 5, 0, 25, Blocks.SEA_LANTERN.defaultBlockState()); fill(-1, 5, 18, 1, 5, 21, glass);
            tp(0, 6, 20, 180, 0); add(mk(0, 3, -3, 3)); cam = at(4.2, 5.2, 23.5); fov = 75; }, n -> { p.setAirSupply(300); return hits > 0; }));
        l.add(sc("ambush", 12, 600, 18, () -> { fill(-2, 0, -2, 2, 3, 2, plank); fill(-1, 0, -1, 1, 2, 1, air); put(0, 17); cam = at(9, 7, -7); fov = 70; hideAt = 0; }, n -> {
            BetsyEntity e = one(); if (e == null) return true;
            if (e.isHiding() && hideAt == 0) hideAt = n;
            if (hideAt > 0 && n == hideAt + 14) { Vec3 d = e.position().subtract(at(0, 0, 0)).multiply(1, 0, 1).normalize(); cam = e.position().add(d.scale(5)).add(-d.z * 2.5, 2.4, d.x * 2.5); }
            if (hideAt > 0 && n == hideAt + 85) { fill(-2, 0, 0, -2, 2, 0, air); fill(2, 0, 0, 2, 2, 0, air); fill(0, 0, -2, 0, 2, -2, air); fill(0, 0, 2, 0, 2, 2, air); w.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.WOOD_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1); }
            if (hideAt > 0 && n > hideAt + 90 && n % 6 == 0) tp(0, 0, n % 12 == 0 ? .3 : -.3, 0, 0);
            return hits > 0; }));
        l.add(sc("toy", 5, 420, 40, () -> { p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BetsyMod.TOY.get())); put(0, 18); fov = 60; }, n -> {
            if (n == 24) { aim = at(-9, 3, 9); rate = 8; } if (n == 42) { p.getMainHandItem().use(w, p, InteractionHand.MAIN_HAND); p.swing(InteractionHand.MAIN_HAND, true); } if (n == 52) { aim = null; rate = 5; } return n > 60 && toys() == 0; }));
        l.add(sc("mask", 5, 500, 25, () -> { p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BetsyMod.MASK.get())); put(0, 14); fov = 60; }, n -> one() == null));
        l.add(sc("sun", 24, 300, 25, () -> { w.setDayTime(6000); aim = at(0, 1.6, 11); fov = 50; }, n -> { if (n == 30) { put(0, 11); aim = null; } return n > 35 && one() == null; }));
        l.add(sc("cave", 25, 420, 20, () -> { fill(-9, 7, -4, 9, 7, 24, stone); fill(-9, 0, 24, 9, 6, 24, stone); fill(-9, 0, -4, -9, 6, 24, stone); fill(9, 0, -4, 9, 6, 24, stone); for (int z : new int[]{8, 15}) for (int x : new int[]{-5, 5}) set(x, 0, z, Blocks.TORCH.defaultBlockState());
            BetsyEntity e = mk(0, 4, 13, 0); e.hang(p, 3); add(e); aim = at(-5, 1.5, 9); rate = 3; }, n -> { if (n == 45) { aim = null; fov = 45; } if (n == 80) { fwd = true; fov = 65; } BetsyEntity e = one(); if (e != null && !e.isHanging()) fwd = false; return hits > 0; }));
        l.add(sc("door", 12, 400, 18, () -> { fill(-3, 0, -3, 3, 3, 3, plank); fill(-2, 0, -2, 2, 2, 2, air); door(0, 3, Blocks.IRON_DOOR, Direction.SOUTH);
            BetsyEntity e = mk(2.6, 0, 5, 0); e.lurk(p, BlockPos.containing(at(2.6, 0, 5))); add(e); cam = at(-2.8, 2.3, 9); aim = at(1.4, 1, 4.4); fov = 65; tp(0, 0, 1.4, 0, 0); }, n -> {
            if (n == 75) { for (int y = 0; y < 2; y++) { BlockPos b = BlockPos.containing(at(0, y, 3)); w.setBlock(b, w.getBlockState(b).setValue(DoorBlock.OPEN, true), 3); } w.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1); }
            if (n > 82 && n <= 96) tp(0, 0, 1.4 + (n - 82) * .2, 0, 0); return hits > 0; }));
        l.add(sc("bed", 73, 330, 25, () -> { fill(-5, 0, -4, 5, 4, 5, plank); fill(-4, 0, -3, 4, 3, 4, air); set(-4, 0, 4, Blocks.TORCH.defaultBlockState()); set(4, 0, 4, Blocks.TORCH.defaultBlockState());
            BlockState b = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH); set(0, 0, 2, b); set(0, 0, 1, b.setValue(BedBlock.PART, BedPart.HEAD)); w.setDayTime(14000);
            p.startSleepInBed(BlockPos.containing(at(0, 0, 1))); need(p.isSleeping(), "cannot sleep"); aim = at(0, 3, -4); }, n -> {
            if (n == 70) need(Director.bedside(p), "no place at bed"); if (n == 95) { aim = null; rate = 4; } return n > 75 && one() == null; }));
        l.add(sc("traces", 64, 190, 0, () -> { fill(-5, 0, -5, 5, 3, -5, plank); set(-3, 0, -4, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH)); set(3, 0, -4, Blocks.TORCH.defaultBlockState()); door(0, -5, Blocks.OAK_DOOR, Direction.NORTH); aim = at(0, 1.6, 10); }, n -> {
            if (n <= 58 && n % 2 == 0) Traces.leave(p);
            if (n == 60) { for (int x = -12; x <= 12; x++) for (int y = 0; y < 4; y++) for (int z = -12; z <= 12; z++) { BlockPos b = BlockPos.containing(at(x, y, z)); if (w.getBlockState(b).getBlock() instanceof TraceBlock) DIRTY.add(b); } tp(0, 0, 1.5, 180, 0); aim = at(-4, 1, -4); rate = 20; }
            if (n > 66) { rate = 2; aim = at(-4 + Math.min(8, (n - 66) * .08), .9, -4); } return false; }));
        return l;
    }
}
