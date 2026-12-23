package ru.betsy.selftest;

import java.util.*;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import ru.betsy.*;

public class SelfTest {
    record Step(String name, int max, Runnable start, IntFunction<String> tick) {}
    static final Deque<String> SHOTS = new java.util.concurrent.ConcurrentLinkedDeque<>();
    static volatile boolean done; static boolean created; static int endWait, warm;
    static List<Step> steps; static int idx = -1, t; static ServerPlayer p; static ServerLevel w;
    static final Set<BlockPos> DIRTY = new HashSet<>();
    static int hits; static float lastDmg; static String extra = ""; static double ox, oz; static int gy;

    static void log(String s) { System.out.println("SELFTEST " + s); }

    public static void clientTick(Consumer<LevelSettings> create) {
        Minecraft mc = Minecraft.getInstance();
        if (!created && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            created = true; log("title screen reached");
            create.accept(new LevelSettings("selftest", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT));
            return;
        }
        if (mc.level != null && mc.screen != null) { if (mc.screen.getClass().getSimpleName().matches("PauseScreen|DeathScreen")) mc.setScreen(null); }
        String s = mc.level == null ? null : SHOTS.poll();
        if (s != null) Screenshot.grab(mc.gameDirectory, s + ".png", mc.getMainRenderTarget(), c -> {});
        if (done && ++endWait > 40) mc.stop();
    }

    static void set(int x, int y, int z, BlockState s) { BlockPos b = new BlockPos((int) Math.floor(ox) + x, gy + y, (int) Math.floor(oz) + z); w.setBlock(b, s, 3); DIRTY.add(b); }
    static void fill(int a, int b, int c, int d, int e, int f, BlockState s) { for (int x = a; x <= d; x++) for (int y = b; y <= e; y++) for (int z = c; z <= f; z++) set(x, y, z, s); }
    static List<BetsyEntity> all() { return w.getEntitiesOfClass(BetsyEntity.class, p.getBoundingBox().inflate(120)); }
    static BetsyEntity one() { List<BetsyEntity> l = all(); return l.isEmpty() ? null : l.get(0); }
    static void tp(double x, double y, double z, float yaw, float pitch) { p.teleportTo(w, ox + x, gy + y, oz + z, yaw, pitch); }
    static void look(Vec3 v) { p.lookAt(EntityAnchorArgument.Anchor.EYES, v); }
    static void lookAway(BetsyEntity e) { look(p.getEyePosition().add(p.position().subtract(e.position()).multiply(1, 0, 1).normalize().scale(5))); }
    static void need(boolean ok, String m) { if (!ok) throw new IllegalStateException(m); }
    static String pos(BetsyEntity e) { return e == null ? "gone" : String.format("dist=%.1f dy=%.1f hide=%b fly=%b hang=%b aggr=%b ground=%b", e.distanceTo(p), e.getY() - p.getY(), e.isHiding(), e.isFlying(), e.isHanging(), e.isAggressive(), e.onGround()); }

    static void reset() {
        all().forEach(BetsyEntity::discard);
        if (p.isSleeping()) p.stopSleepInBed(true, true);
        for (BlockPos b : DIRTY) w.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        DIRTY.clear();
        w.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(60)).forEach(ItemEntity::discard);
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); p.removeAllEffects(); p.setHealth(20); p.getFoodData().setFoodLevel(20);
        p.setShiftKeyDown(false); w.setDayTime(18000); tp(0, 0, 0, 0, 0); hits = 0; lastDmg = 0; extra = "";
    }

    static Step photo(String name, Consumer<BetsyEntity> pose) {
        return new Step("photo-" + name, 60, () -> {
            w.setDayTime(6000);
            BetsyEntity e = Platform.entityType().create(w);
            boolean hang = name.equals("hang");
            e.setNoAi(true); pose.accept(e);
            e.moveTo(ox, gy + (hang ? 1 : 0), oz + 4.5, 180, 0); e.yBodyRot = e.yHeadRot = 180;
            if (hang) fill(-3, 4, 2, 3, 4, 7, Blocks.STONE.defaultBlockState());
            need(w.addFreshEntity(e), "not added"); tp(0, 0, 0, 0, 0);
        }, n -> { if (n == 30) SHOTS.add("photo-" + name); return n > 40 ? "ok" : null; });
    }
    static Step scare(int v) {
        return new Step("scare-" + v, 60, () -> Platform.sendScare(p, v), n -> { if (n == 5) SHOTS.add("scare-" + v + "-a"); if (n == 18) SHOTS.add("scare-" + v + "-b"); return n > 40 ? "ok" : null; });
    }

    static void build() {
        steps = new ArrayList<>();
        BlockState stone = Blocks.STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        steps.add(new Step("data", 5, () -> {
            need(w.getServer().getRecipeManager().byKey(Platform.id("keeper_mask")).isPresent(), "recipe missing");
            need(w.getServer().getRecipeManager().byKey(Platform.id("wind_up_toy")).isPresent(), "toy recipe missing");
        }, n -> "ok"));
        steps.add(photo("stand", e -> {})); steps.add(photo("angry", e -> e.setAggressive(true)));
        steps.add(photo("hide", e -> e.setShiftKeyDown(true))); steps.add(photo("hang", e -> e.setNoGravity(true)));
        steps.add(photo("fly", e -> { e.setNoGravity(true); e.setAggressive(true); }));
        for (int v = 0; v < 8; v++) steps.add(scare(v));
        steps.add(photo("2-stand", e -> e.setLeftHanded(true))); steps.add(photo("2-hide", e -> { e.setLeftHanded(true); e.setShiftKeyDown(true); }));
        steps.add(photo("2-fly", e -> { e.setLeftHanded(true); e.setNoGravity(true); e.setAggressive(true); }));
        steps.add(new Step("transform", 200, () -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); put(0, 7); }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL gone";
            if (n == 10 && e.isSecondForm()) return "FAIL changed too early";
            if (n == 14 || n == 20 || n == 24 || n == 30 || n == 38) SHOTS.add("morph-" + n);
            if (n == 39 && !e.isSecondForm()) return "FAIL did not change";
            return hits > 0 ? "ok changed, then hit at " + n : null;
        }));
        // ---- 1.5.0
        steps.add(new Step("mask-learned", 900, () -> { for (int i = 0; i < 4; i++) Memory.learn(p, Memory.MASK); p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BetsyMod.MASK.get())); put(0, 5); }, n -> {
            if (hits > 0) return "FAIL hit through mask"; if (one() == null) return (n > 120 ? "ok" : "FAIL too fast,") + " left at " + n + " memory=" + Memory.get(p, Memory.MASK); return null;
        }));
        steps.add(new Step("memory", 5, () -> {
            Memory.learnShelter(p); need(!Memory.knowsShelter(p), "knows too early"); Memory.learnShelter(p); need(Memory.knowsShelter(p), "does not know shelter");
            for (int i = 0; i < 9; i++) Memory.learn(p, Memory.QUIET); need(Memory.get(p, Memory.QUIET) == 5, "cap"); Memory.forget(p); need(Memory.get(p, Memory.QUIET) == 0 && !Memory.knowsShelter(p), "forget");
        }, n -> "ok"));
        steps.add(new Step("lure", 700, () -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(BetsyMod.TOY.get())); put(0, 16); }, n -> {
            BetsyEntity e = one(); if (e == null) return extra.isEmpty() ? "FAIL gone at " + n : "ok " + extra + ", then lost the silent player at " + n; toys();
            if (hideAt == 0 && !extra.isEmpty()) hideAt = n; if (hideAt > 0 && n > hideAt + 70) tp(0, 0, (n % 4) * 0.2, 0, 0);
            if (n == 25) { tp(0, 0, 0, 60, 0); p.setYHeadRot(60); p.getMainHandItem().use(w, p, net.minecraft.world.InteractionHand.MAIN_HAND); need(toys() == 1, "toy not thrown"); need(p.getMainHandItem().isEmpty(), "toy still in hand"); }
            if (n > 40 && n % 4 == 0) look(toyPos()); if (n == 34 || n == 58 || n == 66) SHOTS.add("lure-" + n);
            if (n > 30 && toys() == 0 && extra.isEmpty()) { if (hits > 0) return "FAIL hit before the toy broke"; extra = "toy broken at " + n + " learned=" + Memory.get(p, Memory.LURE); }
            return hits > 0 ? (extra.isEmpty() ? "FAIL ignored the toy, hit at " + n : "ok " + extra + ", then hit at " + n) : null;
        }));
        steps.add(new Step("lure-ends", 420, () -> { net.minecraft.world.entity.item.ItemEntity i = new net.minecraft.world.entity.item.ItemEntity(w, ox + 3, gy + 1, oz, new ItemStack(BetsyMod.TOY.get())); ToyItem.wind(i); w.addFreshEntity(i); }, n -> {
            if (n == 200) need(ToyItem.nearest(w, p, 20) != null, "stopped early");
            if (n < 330) return null; for (ItemEntity i : w.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20))) return ToyItem.nearest(w, p, 20) == null && i.getItem().getDamageValue() == 1 && !i.hasPickUpDelay() ? "ok can be picked up, wear=1" : "FAIL state"; return "FAIL lost, player at " + String.format("%.1f %.1f", p.getX() - ox, p.getZ() - oz) + " has toy=" + p.getInventory().contains(new ItemStack(BetsyMod.TOY.get())) + " items=" + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList();
        }));
        steps.add(new Step("traces", 200, () -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); p.setYHeadRot(0);
            fill(-5, 0, -5, 5, 2, -5, stone); set(-3, 0, -4, Blocks.CHEST.defaultBlockState()); set(3, 0, -4, Blocks.TORCH.defaultBlockState());
            BlockState d = Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.NORTH);
            set(0, 0, -5, d); set(0, 1, -5, d.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        }, n -> {
            if (n <= 60 && n % 2 == 0) Traces.leave(p);
            if (n == 62) for (int x = -12; x <= 12; x++) for (int y = 0; y < 4; y++) for (int z = -12; z <= 12; z++) { BlockPos b = new BlockPos((int) Math.floor(ox) + x, gy + y, (int) Math.floor(oz) + z); if (w.getBlockState(b).getBlock() instanceof TraceBlock) DIRTY.add(b);
                if (w.getBlockState(b).is(Platform.scratches())) sc++; if (w.getBlockState(b).is(Platform.tracks())) tr++; }
            if (n == 64) tp(0, 0, 1, 180, 22); if (n == 90) SHOTS.add("traces");
            if (n < 100) return null; boolean open = w.getBlockState(BlockPos.containing(ox, gy, oz - 5)).getValue(net.minecraft.world.level.block.DoorBlock.OPEN), torch = !w.getBlockState(BlockPos.containing(ox + 3, gy, oz - 4)).is(Blocks.TORCH);
            String s = "scratches=" + sc + " tracks=" + tr + " door open=" + open + " torch out=" + torch; return (sc > 0 && tr > 2 && open && torch ? "ok " : "FAIL ") + s;
        }));
        steps.add(new Step("bedside", 400, () -> {
            BlockState b = Blocks.RED_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.NORTH); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); 
            set(0, 0, 2, b); set(0, 0, 1, b.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
            BlockPos head = BlockPos.containing(ox, gy, oz + 1); w.setDayTime(14000); String err = p.startSleepInBed(head).left().map(Object::toString).orElse(""); need(p.isSleeping(), "cannot sleep " + err);
        }, n -> {
            if (n == 70) { need(Director.bedside(p), "no place at bed"); need(!p.isSleeping(), "still asleep"); }
            if (n < 71) return null; BetsyEntity e = one();
            if (e == null) return hits == 0 && n > 90 ? "ok stood " + extra + ", vanished at " + n : "FAIL gone at " + n + " hits=" + hits;
            if (n == 72) extra = String.format("%.1f away", e.distanceTo(p));
            if (n > 95) look(e.getEyePosition()); if (n == 118) SHOTS.add("bedside"); return null;
        }));
        for (int rep = 0; rep < 2; rep++) steps.add(new Step("door-lurk", 900, () -> {
            fill(-3, 0, -3, 3, 3, 3, stone); fill(-2, 0, -2, 2, 2, 2, air); BlockState d = Blocks.IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.SOUTH);
            set(0, 0, 3, d); set(0, 1, 3, d.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            Memory.learnShelter(p); Memory.learnShelter(p); need(Director.spawnAtDoor(p), "spawn=false");
        }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL vanished at " + n;
            if (n < 200) return hits > 0 ? "FAIL hit through the door" : !e.isHiding() ? "FAIL left the ambush at " + n : null;
            if (n == 200) { extra = String.format("waited %.1f from the door", Math.sqrt(e.distanceToSqr(ox, gy, oz + 3))); set(0, 0, 3, air); set(0, 1, 3, air); }
            if (n == 215) p.teleportTo(w, e.getX() + (e.getX() > ox ? -1.5 : 1.5), gy, Math.max(e.getZ() + 1.5, oz + 4.6), 0, 0);
            return hits > 0 ? "ok " + extra + ", attacked at " + n : null;
        }));
        steps.add(new Step("swim", 900, () -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); fill(-6, 0, -6, 6, 7, 26, stone); fill(-5, 1, -5, 5, 7, 25, Blocks.WATER.defaultBlockState()); tp(0, 6, 20, 180, 0);
            BetsyEntity e = Platform.entityType().create(w); e.moveTo(ox, gy + 3, oz - 3, 0, 0); e.setup(p, 3); w.addFreshEntity(e); }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL gone at " + n; p.setAirSupply(300);
            if (hits == 0 && p.getY() < gy + 5) p.teleportTo(w, ox, gy + 6, oz + 20, 180, 20);
            if (n == 45) last = e.position(); if (n == 65 && last != null) extra = String.format("%.1f blocks/s", e.position().distanceTo(last)); if (n == 70) { look(e.getEyePosition()); } if (n == 76) SHOTS.add("swim");
            return hits > 0 ? "ok " + extra + " hit at " + n + " damage=" + lastDmg : null;
        }));
        steps.add(new Step("commands", 5, () -> {
            for (String c : List.of("betsy stage 2", "betsy scare", "betsy spawn 1", "betsy memory", "betsy forget", "betsy stage 0")) w.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c);
            need(!all().isEmpty(), "spawn command made nothing");
        }, n -> "ok"));
        steps.add(new Step("watch", 260, () -> need(Director.spawn(p, 1), "spawn=false"), n -> {
            BetsyEntity e = one();
            if (e != null && e.isSecondForm()) return "FAIL second form while watching"; if (n < 60) { if (e == null) return "FAIL vanished early at " + n; if (n % 5 == 0) lookAway(e); return null; }
            if (e == null) return "ok vanished under gaze at " + n;
            look(e.getEyePosition()); return null;
        }));
        steps.add(new Step("stalk", 900, () -> { set(3, 0, 0, Blocks.TORCH.defaultBlockState()); need(Director.spawn(p, 2), "spawn=false"); }, n -> {
            BetsyEntity e = one();
            if (hits > 0) return "ok damage=" + lastDmg + " tick=" + n + " torch=" + w.getBlockState(BlockPos.containing(ox + 3, gy, oz)).getBlock();
            if (e == null) return "FAIL vanished without strike at " + n;
            if (n % 2 == 0) lookAway(e); return null;
        }));
        steps.add(new Step("stalk-freeze", 160, () -> need(Director.spawn(p, 2), "spawn=false"), n -> {
            BetsyEntity e = one(); if (e == null) return n > 100 ? "ok retreated at " + n : "FAIL gone at " + n;
            look(e.getEyePosition());
            if (n == 20) extra = e.getX() + "," + e.getZ();
            if (n == 100) { String s = e.getX() + "," + e.getZ(); return s.equals(extra) ? "ok stood still" : "FAIL moved while watched " + extra + " -> " + s; }
            return null;
        }));
        steps.add(new Step("hunt", 700, () -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); need(Director.spawn(p, 3), "spawn=false"); }, n -> {
            if (n > 48 && n < 100 && n % 6 == 0) SHOTS.add("run-" + n);
            BetsyEntity e = one(); if (e != null && n % 3 == 0) look(e.getEyePosition());
            if (n == 30) SHOTS.add("hunt-bell"); if (e != null && e.distanceTo(p) < 7 && extra.isEmpty()) { extra = "x"; SHOTS.add("hunt-close"); }
            if (hits > 0) return "ok damage=" + lastDmg + " tick=" + n; if (e == null) return "FAIL vanished at " + n; return null;
        }));
        steps.add(new Step("mask", 700, () -> { p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BetsyMod.MASK.get())); need(Director.spawn(p, 3), "spawn=false"); }, n -> {
            if (n == 20) SHOTS.add("mask-visor");
            if (hits > 0) return "FAIL hit through mask"; if (one() == null) return "ok left at " + n + " wear=" + p.getItemBySlot(EquipmentSlot.HEAD).getDamageValue(); return null;
        }));
        steps.add(new Step("silence", 900, () -> { fill(-6, 0, 20, 6, 4, 20, stone); need(Director.spawn(p, 3), "spawn=false"); }, n -> {
            if (n == 45) { tp(0, 0, 28, 0, 0); }
            if (n > 45 && n % 10 == 0) p.setShiftKeyDown(true);
            if (one() == null) return hits == 0 ? "ok gave up at " + n : "ok left after hit"; if (hits > 0) return "INFO found player at " + n; return null;
        }));
        steps.add(new Step("ambush", 1500, () -> { fill(-2, 0, -2, 2, 3, 2, stone); fill(-1, 0, -1, 1, 2, 1, air); fill(-14, 0, 8, -4, 3, 8, stone); tp(0, 0, 0, 0, 0); need(Director.spawn(p, 3), "spawn=false"); }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL vanished at " + n;
            if (hits > 0) return extra.startsWith("open") ? "ok " + extra + " hit at " + n + " damage=" + lastDmg : "FAIL hit through wall at " + n;
            if (e.isHiding() && extra.isEmpty()) { extra = "hid at " + n + " " + pos(e); hideAt = n; }
            if (hideAt > 0 && n == hideAt + 200) { extra = "open(" + extra + "; then " + pos(e) + ")"; fill(-2, 0, 0, -2, 2, 0, air); fill(2, 0, 0, 2, 2, 0, air); }
            return null;
        }));
        steps.add(new Step("fly", 1200, () -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); fill(0, 0, 0, 0, 9, 0, stone); tp(0, 10, 0, 0, 40); need(Director.spawn(p, 3), "spawn=false"); }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL vanished at " + n;
            if (p.getY() < gy + 9 && hits == 0) tp(0, 10, 0, 0, 40);
            if (n % 3 == 0) look(e.getEyePosition());
            if (e.isFlying() && n % 4 == 0) SHOTS.add("air-" + n);
            if (e.isFlying() && extra.isEmpty()) { extra = "took off at " + n; } if (e.isFlying() && e.getY() > gy + 5 && !extra.contains("shot")) { extra += " shot"; SHOTS.add("fly-attack"); }
            return hits > 0 ? (extra.isEmpty() ? "ok climbed instead, hit at " + n : "ok " + extra + " hit at " + n) : null;
        }));
        steps.add(new Step("hang", 700, () -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); fill(-20, 8, -20, 20, 8, 20, stone); need(Director.spawnHanging(p), "spawn=false"); need(one().isHanging(), "not hanging"); }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL vanished at " + n;
            if (n == 1) extra = "y=" + (e.getY() - gy);
            if (n == 20 && Math.abs(e.getY() - gy - 5) > .01) return "FAIL drifted y=" + (e.getY() - gy);
            if (n == 25) look(e.getEyePosition()); if (n == 30) SHOTS.add("hang-cave");
            if (n == 34) { p.teleportTo(w, e.getX(), gy, e.getZ() - 5.2, 0, 0); look(e.position().add(0, 1.6, 0)); } if (n > 41 && n < 60) look(e.position().add(0, 1.6, 0)); if (n == 38 || n == 46 || n == 49 || n == 52) SHOTS.add("cave-" + n);
            if (n == 44) e.hurt(w.damageSources().playerAttack(p), 1);
            if (n > 40 && !e.isHanging() && e.onGround() && !extra.contains("landed")) extra += " landed at " + n;
            return hits > 0 ? "ok " + extra + " hit at " + n : null;
        }));
        steps.add(new Step("tree", 500, () -> { BlockState lv = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); fill(-18, 9, 8, 18, 10, 24, lv); tp(0, 0, 0, 180, 0); p.setYHeadRot(180); need(Director.spawnInTree(p), "spawn=false"); need(one().isHanging(), "not hanging"); }, n -> {
            BetsyEntity e = one();
            if (n < 60) { if (e == null) return "FAIL vanished early at " + n; if (n == 25) look(e.getEyePosition()); if (n == 32) SHOTS.add("tree"); return null; }
            if (n == 60) p.teleportTo(w, e.getX() + 2, gy, e.getZ(), 0, 0);
            return e == null ? (hits == 0 ? "ok vanished when approached at " + n : "FAIL attacked from tree") : null;
        }));
        steps.add(new Step("sun-open", 300, () -> { w.setDayTime(6000); put(0, 14); }, n -> {
            if (n == 25) { look(new Vec3(ox, gy + 1.6, oz + 14)); SHOTS.add("sun"); }
            if (hits > 0) return "FAIL hit in sunlight"; return one() == null ? "ok burned away at " + n : null;
        }));
        steps.add(new Step("sun-shade", 1500, () -> { w.setDayTime(6000); fill(-9, 5, 6, 9, 5, 26, stone); fill(-3, 0, 12, 3, 4, 12, stone); }, n -> {
            if (n < 30) return null; if (n == 30) { put(0, 16); return null; }
            BetsyEntity e = one(); if (e == null) return "FAIL vanished at " + n + " " + extra;
            if (n < 500 && hits > 0) return "FAIL hit in sunlight at " + n;
            if (e.isHiding() && extra.isEmpty()) extra = "waits in shade from " + n;
            if (n == 500) { if (extra.isEmpty()) return "FAIL never hid " + pos(e); extra += " " + pos(e); w.setDayTime(18000); }
            return hits > 0 ? "ok " + extra + "; night hit at " + n : null;
        }));
        for (int d : new int[]{15, 45}) steps.add(new Step("speed-" + d, 260, () -> { put(0, d); last = null; SP.clear(); }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL gone";
            double far = e.distanceTo(p);
            if (last != null && n > 55 && e.onGround() && (d == 15 ? far < 16 : far > 17) && far > 4) SP.add(20 * Math.hypot(e.getX() - last.x, e.getZ() - last.z));
            last = e.position();
            if (hits == 0 && !(d == 45 && far < 16)) return null;
            Collections.sort(SP); return SP.isEmpty() ? "FAIL no samples" : String.format("ok median %.2f blocks/s from %d ticks", SP.get(SP.size() / 2), SP.size());
        }));
        for (boolean run : new boolean[]{false, true}) steps.add(new Step(run ? "hill-chase" : "hill-look", 700, () -> {
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000));
            for (int z = -16; z <= 74; z++) { int h = hill(z); if (h > 0) fill(-5, 0, z, 5, h - 1, z, stone); }
            put(0, -14); BetsyEntity e = one(); if (e != null) e.moveTo(ox, gy + hill(-14), oz - 14, 0, 0); tp(0, hill(0), 0, 180, 0); last = null; airT = back = flips = cnt = 0; dist0 = 0; lookErr = 0;
        }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL gone at " + n;
            double z = run ? Math.max(0, n - 40) * 5.612 / 20 : 0, x = run ? 0 : 0;
            if (run) p.teleportTo(w, ox + x, gy + hill((int) Math.floor(z + .5)), oz + z, 180, 8);
            if (n % 2 == 0) look(e.getEyePosition());
            if (last != null && n > 44) { cnt++; double dz = e.getZ() - last.z; dist0 += dz; if (!e.onGround()) airT++; if (dz < -0.05) back++; if (Math.abs(net.minecraft.util.Mth.wrapDegrees(e.getYRot() - yaw0)) > 60) flips++;
                double want = Math.toDegrees(Math.atan2(p.getZ() - e.getZ(), p.getX() - e.getX())) - 90; lookErr += Math.abs(net.minecraft.util.Mth.wrapDegrees((float) want - e.getYHeadRot())); }
            if (n > 40 && n % 3 == 0 && n < 260) log(String.format("    TR %d z=%.2f x=%.2f y=%.1f yaw=%.0f gap=%.1f gr=%b fly=%b", n, e.getZ() - oz, e.getX() - ox, e.getY() - gy, e.getYRot(), e.distanceTo(p), e.onGround(), e.isFlying()));
            last = e.position(); yaw0 = e.getYRot();
            if (n > 46 && n < 120 && n % 5 == 0) SHOTS.add((run ? "chase-" : "hill-") + n);
            if (hits == 0) return null;
            String s = String.format("hit at %d, %.1f blocks/s forward, airborne %d of %d ticks, back %d, sharp turns %d, head error %.0f deg", n, dist0 * 20 / Math.max(1, cnt), airT, cnt, back, flips, lookErr / Math.max(1, cnt));
            return (back > 3 || flips > 3 || cnt > 0 && lookErr / cnt > 25 ? "FAIL " : "ok ") + s;
        }));
        steps.add(new Step("strafe", 400, () -> { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4000)); put(0, 16); BetsyEntity e = one(); }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL gone"; if (n >= 40) p.teleportTo(w, ox + (n - 40) * 0.28, gy, oz, 0, 0); look(e.getEyePosition());
            if (n > 42 && n < 90 && n % 4 == 0) SHOTS.add("strafe-" + n); return hits > 0 ? "ok hit at " + n : null; }));
        steps.add(new Step("race", 1200, () -> { put(0, -10); }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL lost the player at " + n;
            if (n >= 40) p.teleportTo(w, ox, gy, oz + (n - 40) * 5.612 / 20, 180, 0);
            if (n % 40 == 0) extra += String.format(" %.1f", e.distanceTo(p));
            return hits > 0 && n > 40 ? String.format("ok caught a sprinting player after %.1f s, gaps:%s", (n - 40) / 20.0, extra) : null;
        }));
        for (int rep = 0; rep < 3; rep++) steps.add(new Step("climb", 700, () -> { fill(-2, 0, -2, 2, 9, 2, stone); fill(-3, 9, -3, 3, 9, 3, stone); tp(0, 10, 0, 0, 40); put(0, 14); sc = tr = 0; }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL gone at " + n; if (e.isClimbing()) sc++; if (e.isFlying()) tr++; if (e.isClimbing() && n % 5 == 0) SHOTS.add("climb-" + n);
            return hits > 0 ? "ok hit at " + n + " climbed=" + sc + " flew=" + tr : null; }));
        steps.add(new Step("roofed", 900, () -> { BlockState lv = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); fill(-9, 6, -9, 9, 6, 9, lv); fill(-9, 12, -9, 9, 12, 9, stone); fill(-1, 6, 5, 1, 6, 9, air); tp(0, 7, -5, 0, 0); put(0, 7); sc = tr = 0; }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL gone at " + n; if (e.isClimbing()) sc++; if (e.isFlying()) tr++; if (p.getY() < gy + 6 && hits == 0) tp(0, 7, -5, 0, 0);
            return hits > 0 ? "ok hit at " + n + " climbed=" + sc + " flew=" + tr : null; }));
        steps.add(new Step("ceiling", 900, () -> { fill(-16, 6, -16, 16, 6, 16, stone); need(Director.spawnOnCeiling(p), "spawn=false"); need(one().isClimbing(), "not climbing"); extra = ""; }, n -> {
            BetsyEntity e = one(); if (hits > 0) return "ok dropped and hit at " + n + " damage=" + lastDmg + extra; if (e == null) return "FAIL gone at " + n; if (n % 2 == 0 && e.distanceTo(p) > 1) lookAway(e);
            if (n == 30) extra = String.format(" start %.1f away y=%.1f", e.distanceTo(p), e.getY() - gy); return null; }));
        for (int rep = 0; rep < 2; rep++) steps.add(new Step("peek", 900, () -> { for (int a = 0; a < 6; a++) { int x = (int) Math.round(Math.cos(a) * 11), z = (int) Math.round(Math.sin(a) * 11); fill(x - 1, 0, z - 1, x + 1, 4, z + 1, stone); } need(Director.spawnPeek(p), "spawn=false"); sc = 0; airT = 0; }, n -> {
            BetsyEntity e = one(); if (e == null) return sc > 0 && hits == 0 ? "ok peeked " + sc + " times, left at " + n : "FAIL peeks=" + sc + " hits=" + hits; if (e.peeking() != 0 && airT == 0) sc++; airT = e.peeking();
            if (n > 45) look(e.getEyePosition()); return null; }));
        steps.add(new Step("swoop", 400, () -> { put(0, 38); tr = 0; }, n -> { BetsyEntity e = one(); if (e == null) return "FAIL gone"; if (e.isFlying()) tr++; if (n % 4 == 0) tp(0, 0, (n % 8) * 0.05, 0, 0); return hits > 0 ? (tr > 0 ? "ok" : "FAIL no flight,") + " flew=" + tr + " hit at " + n : null; }));
        for (int part = 0; part < 3; part++) { int q = part; steps.add(new Step("break-" + part, 500, () -> { BetsyEntity e = Platform.entityType().create(w); e.moveTo(ox, gy, oz + 2.6, 180, 0); e.yBodyRot = e.yHeadRot = 180; e.setup(p, 3); w.addFreshEntity(e); sc = 0; extra = ""; }, n -> {
            BetsyEntity e = one(); if (e == null) return "FAIL gone";
            if (e.part(q) != 1) { if (n > 6 && n % 12 == 0) { double x = q == 0 ? 0 : q == 1 ? -0.5 : 0.5; e.teleportTo(ox, gy, oz + 2.6); look(e.position().add(x, q == 0 ? e.isSecondForm() ? 2.9 : 2.6 : 1.8, q == 0 ? -.25 : -.5)); e.hurt(w.damageSources().playerAttack(p), 7); sc++; } for (int i = 0; i < 3; i++) if (i != q && e.part(i) == 1) return "FAIL broke part " + i; return n > 300 ? "FAIL not broken, swings=" + sc : null; }
            if (extra.isEmpty()) { extra = "broken after " + sc + " swings hp=" + e.getHealth(); hits = 0; }
            if (hits == 0) { tp(0, 0, (n % 4) * .2, 0, 0); return n > 420 ? "FAIL no hit after" : null; }
            BetsyEntity f = Platform.entityType().create(w); f.setup(p, 3); return (f.part(q) == 2 ? "ok " : "FAIL not patched ") + extra + ", then dealt " + lastDmg;
        })); }
        steps.add(new Step("one-arm-climb", 700, () -> { fill(-2, 0, -2, 2, 9, 2, stone); fill(-3, 9, -3, 3, 9, 3, stone); tp(0, 10, 0, 0, 40); put(0, 14); one().breakPart(w, 1); tr = 0; }, n -> { BetsyEntity e = one(); if (e == null) return "FAIL gone"; if (e.isFlying()) tr++; return hits > 0 ? (tr == 0 ? "ok climbed, hit at " : "FAIL flew, hit at ") + n + " damage=" + lastDmg : null; }));
        steps.add(new Step("blind", 700, () -> { put(0, 14); one().breakPart(w, 0); }, n -> { if (one() == null) return hits == 0 ? "ok lost the silent player at " + n : "INFO left after hit"; return hits > 0 ? "FAIL found a silent player at " + n : null; }));
        steps.add(new Step("blind-walk", 700, () -> { put(0, 12); one().breakPart(w, 0); }, n -> { tp(0, 0, (n % 10) * .1, 0, 0); return hits > 0 ? "ok heard steps, hit at " + n : one() == null ? "FAIL lost" : null; }));
        steps.add(new Step("death", 160, () -> { need(Director.spawn(p, 3), "spawn=false"); }, n -> {
            BetsyEntity e = one(); if (n == 5) { extra = "hp=" + e.getHealth(); e.hurt(w.damageSources().playerAttack(p), 1000); }
            if (n == 90 && e == null) return "FAIL gone too early"; if (n < 115) return null; int k = 0; for (ItemEntity i : w.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(60))) k += i.getItem().getCount();
            return e == null && k > 0 ? "ok " + extra + " drops=" + k : "FAIL alive=" + (e != null) + " drops=" + k;
        }));
        steps.add(new Step("director", 900, () -> Director.setStage(p, 3), n -> all().isEmpty() ? null : "ok spawned by itself at " + n));
    }
    static int sc, tr, airT, back, flips, cnt; static double dist0, lookErr; static float yaw0;
    static int hill(int z) { int k = Math.floorMod(z, 24); return 1 + (k < 12 ? k / 2 : (23 - k) / 2); }
    static Vec3 toyPos() { ItemEntity i = ToyItem.nearest(w, p, 40); return i == null ? p.getEyePosition().add(0, 0, 1) : i.position(); }
    static int toys() { return ToyItem.nearest(w, p, 40) == null ? 0 : 1; }
    static int hideAt; static Vec3 last; static final List<Double> SP = new ArrayList<>();
    static void put(int x, int z) { BetsyEntity e = Platform.entityType().create(w); e.moveTo(ox + x, gy, oz + z, 180, 0); e.setup(p, 3); w.addFreshEntity(e); }

    public static void serverTick(MinecraftServer s) {
        if (done || s.getPlayerList().getPlayers().isEmpty()) return;
        p = s.getPlayerList().getPlayers().get(0); w = p.serverLevel();
        if (++warm < 160) return;
        try {
            if (steps == null) {
                w.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s); w.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, s);
                w.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s);
                ox = Math.floor(p.getX()) + .5; oz = Math.floor(p.getZ()) + .5; gy = p.getBlockY(); build(); { List<Step> all = steps; steps = new ArrayList<>(); for (int r = 0; r < 4; r++) for (Step s : all) if (s.name().startsWith("lure")) steps.add(s); } log("world ready y=" + gy);
            }
            if (warm % 5 == 0) w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(100), m -> !(m instanceof BetsyEntity)).forEach(net.minecraft.world.entity.Mob::discard);
            float lost = 20 - p.getHealth(); if (lost > 1) { hits++; lastDmg = lost; p.setHealth(20); }
            if (idx < 0 || t < 0) { if (idx < 0) { idx = 0; t = -30; reset(); } if (++t < 0) return; begin(); return; }
            Step st = steps.get(idx); t++;
            if (!st.name.equals("director") && t % 20 == 0) Director.setStage(p, 0);
            if (t % 100 == 0) log("  .. " + st.name + " t=" + t + " " + pos(one()));
            String r = st.tick.apply(t);
            if (r == null && t >= st.max) r = "FAIL timeout " + extra + " " + pos(one());
            if (r != null) finish(st, r);
        } catch (Throwable e) { if (idx >= 0 && steps != null) finish(steps.get(idx), "FAIL " + e); else { log("FATAL " + e); done = true; } if (!(e instanceof IllegalStateException)) e.printStackTrace(); }
    }
    static void begin() { t = 0; sc = tr = 0; Memory.forget(p); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); hideAt = 0; hits = 0; Step st = steps.get(idx); if (!st.name.equals("director")) Director.setStage(p, 0); st.start.run(); }
    static void finish(Step st, String r) {
        log(String.format("%-14s %s", st.name, r)); reset();
        if (++idx >= steps.size()) { log("ALL DONE"); done = true; } else t = -30;
    }
}
