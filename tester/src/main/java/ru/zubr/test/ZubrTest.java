package ru.zubr.test;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.function.IntFunction;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Прогоняет моды в настоящей игре и снимает кадры. В готовые моды не входит. */
@Mod(value = "zubrtest", dist = Dist.CLIENT)
public class ZubrTest {
    record Step(String name, int ticks, int frames, Runnable start, IntFunction<String> tick) {}
    static final boolean LAVA = System.getProperty("zubr.mode", "").startsWith("lava"), LOOK = LAVA || "look".equals(System.getProperty("zubr.mode"));
    static final boolean VIDEO = "video".equals(System.getProperty("zubr.mode"));
    static final Deque<String> SHOTS = new ConcurrentLinkedDeque<>();
    static volatile int frames; static int from; static long f0; static int fn;
    static boolean created; static volatile boolean done; static int endWait, warm, idx = -1, t; static List<Step> steps;
    static ServerPlayer p; static ServerLevel w;

    public ZubrTest() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> client());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> { frames++; fn++; long n = System.nanoTime(); if (n - f0 > 20_000_000_000L) { log(String.format("fps %.2f", fn / ((n - f0) / 1e9))); f0 = n; fn = 0; } });
        if (VIDEO) Film.init();
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { try { server(e); } catch (Throwable x) { log("FAIL " + (idx >= 0 && idx < steps.size() ? steps.get(idx).name : "?") + " " + x); x.printStackTrace(System.out); next(); } });
    }
    static void log(String s) { System.out.println("SELFTEST " + s); }

    static void client() {
        Minecraft mc = Minecraft.getInstance();
        if (!created && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            created = true; log("title; GL " + org.lwjgl.opengl.GL11.glGetString(org.lwjgl.opengl.GL11.GL_VERSION));
            mc.createWorldOpenFlows().createFreshLevel("zubr", new LevelSettings("zubr", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(8L, true, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.screen);
            return;
        }
        if (mc.level != null && mc.screen != null && mc.screen.getClass().getSimpleName().matches("PauseScreen|DeathScreen")) { if (mc.player != null && mc.player.isDeadOrDying()) mc.player.respawn(); mc.setScreen(null); }
        mc.getToasts().clear();
        String s = mc.level == null ? null : SHOTS.poll();
        if (s != null) Screenshot.grab(mc.gameDirectory, s + ".png", mc.getMainRenderTarget(), c -> log("shot " + s));
        if (done && ++endWait > 40) mc.stop();
    }

    static void cmd(String c) { w.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c); }
    static void need(boolean ok, String m) { if (!ok) throw new IllegalStateException(m); }
    static void next() { idx++; t = 0; from = frames; }

    static void server(ServerTickEvent.Post e) {
        if (done) return;
        if (p == null || p.isRemoved()) { var l = e.getServer().getPlayerList().getPlayers(); if (l.isEmpty()) return; p = l.get(0); w = p.serverLevel(); }
        if (++warm < 60) return;
        if (steps == null) { steps = VIDEO ? Film.scenes() : LAVA ? lava() : LOOK ? ruinLook() : earth(); cmd("gamerule doMobSpawning false"); cmd("gamerule doDaylightCycle false"); cmd("gamerule doWeatherCycle false"); cmd("gamerule sendCommandFeedback false"); cmd("gamerule doImmediateRespawn true"); log("world ready"); next(); }
        if (idx >= steps.size()) { log("ALL DONE"); done = true; return; }
        Step s = steps.get(idx); w = p.serverLevel();
        if (t == 0) { p.setHealth(20); p.getFoodData().setFoodLevel(20); s.start.run(); from = frames; }
        t++;
        String r = s.tick.apply(t);
        if (r == null && t >= s.ticks && frames - from >= s.frames) r = "end";
        if (r != null) { if (LOOK) SHOTS.add(s.name); log(s.name + " " + r + " (" + t + " ticks, " + (frames - from) + " frames)"); next(); }
    }

    static BlockPos ground(int x, int z) { w.getChunk(x >> 4, z >> 4); return w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z)); }
    static BlockPos biome(String id) {
        ResourceKey<Biome> k = ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(id));
        Pair<BlockPos, Holder<Biome>> f = w.findClosestBiome3d(h -> h.is(k), new BlockPos(0, 70, 0), 6400, 32, 64);
        need(f != null, "no biome " + id); BlockPos c = f.getFirst(), any = null;
        // Ищем ровную сушу внутри этого биома, а не реку на краю
        boolean wet = id.contains("ocean") || id.contains("river");
        for (int r = 0; r <= 160; r += 16) for (int a = 0; a < 8; a++) {
            BlockPos g = ground(c.getX() + (int) (Math.cos(a * .785) * r), c.getZ() + (int) (Math.sin(a * .785) * r));
            if (!w.getBiome(g).is(k)) continue; if (any == null) any = g;
            if (!wet && !w.getFluidState(g.below()).isEmpty()) continue;
            if (wet) { if (!w.getFluidState(g.below()).isEmpty() || id.contains("frozen")) return g; continue; }
            int lo = 999, hi = -999; for (int x = -8; x <= 8; x += 4) for (int z = -8; z <= 8; z += 4) { BlockPos q = ground(g.getX() + x, g.getZ() + z); int y = q.getY(); if (!w.getFluidState(q.below()).isEmpty()) y = 500; lo = Math.min(lo, y); hi = Math.max(hi, y); }
            if (hi - lo <= 3) return g;
        }
        log("no flat land in " + id); return any == null ? ground(c.getX(), c.getZ()) : any;
    }
    static void tp(BlockPos b, float yaw, float pitch) { p.teleportTo(w, b.getX() + .5, b.getY(), b.getZ() + .5, yaw, pitch); }
    static void clear() { cmd("weather clear"); cmd("kill @e[type=!player]"); p.removeAllEffects(); p.setTicksFrozen(0); }
    static String dbg() { try { return (String) Class.forName("ru.zubr.sounds.client.SoundClient").getMethod("debug").invoke(null); } catch (Exception x) { return x.toString(); } }
    static BlockState st(net.minecraft.world.level.block.Block b) { return b.defaultBlockState(); }
    static void box(BlockPos c, int r, int h, BlockState wall) { for (int x = -r - 1; x <= r + 1; x++) for (int y = -1; y <= h; y++) for (int z = -r - 1; z <= r + 1; z++) w.setBlock(c.offset(x, y, z), Math.abs(x) > r || Math.abs(z) > r || y < 0 || y == h ? wall : st(Blocks.AIR), 2); }
    static Step shot(String n, Runnable s) { return new Step(n, 140, 90, s, k -> null); }
    static Vec3 start;

    // ---------------------------------------------------------------- кадры с шейдером
    static List<Step> look() {
        List<Step> l = new ArrayList<>();
        l.add(new Step("0-load", 100, 150, () -> { p.setGameMode(GameType.CREATIVE); clear(); w.setDayTime(1500); tp(biome("forest"), -90, 4); }, n -> null));
        l.add(shot("1-forest-dawn", () -> { w.setDayTime(900); }));
        l.add(shot("2-forest-noon", () -> { w.setDayTime(4000); p.connection.teleport(p.getX(), p.getY(), p.getZ(), 60, 6); }));
        l.add(shot("3-sea", () -> { BlockPos b = biome("ocean"); w.setDayTime(2500); p.getAbilities().flying = true; p.onUpdateAbilities(); tp(b.above(2), -75, 16); }));
        l.add(shot("4-sea-down", () -> p.connection.teleport(p.getX(), p.getY() + 5, p.getZ(), -20, 48)));
        l.add(shot("5-underwater", () -> { w.setDayTime(5000); p.connection.teleport(p.getX(), 58, p.getZ(), -90, -8); }));
        l.add(shot("6-ice", () -> { BlockPos b = biome("frozen_river"); w.setDayTime(3000); tp(b.above(2), 30, 40); }));
        l.add(shot("7-blizzard", () -> { BlockPos b = biome("snowy_plains"); p.getAbilities().flying = false; p.onUpdateAbilities(); w.setDayTime(5000); tp(b, 0, 0); cmd("storm start"); }));
        l.add(new Step("8-sandstorm", 260, 90, () -> { tp(biome("desert"), 0, 0); }, n -> null));
        l.add(new Step("9-tornado", 320, 70, () -> { tp(biome("plains"), 0, 0); p.getAbilities().flying = true; p.onUpdateAbilities(); }, n -> { if (n == 60) cmd("storm tornado"); if (n > 60) for (Entity e : w.getAllEntities()) if (e.getType().toString().contains("tornado")) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.position().add(0, 12, 0)); return null; }));
        l.add(shot("a-night-mobs", () -> { p.getAbilities().flying = false; p.onUpdateAbilities(); clear(); w.setDayTime(18000); BlockPos b = biome("plains"); p.connection.teleport(b.getX() + .5, ground(b.getX(), b.getZ()).getY(), b.getZ() + .5, 0, 8);
            for (String s : List.of("betsy:winder ~1 ~ ~3.2 {NoAI:1b,Rotation:[180f,0f]}", "betsy:winder ~2.2 ~ ~4.4 {NoAI:1b,Rotation:[150f,0f]}", "betsy:keeper ~-1.4 ~ ~5 {NoAI:1b,Rotation:[180f,0f]}")) cmd("summon " + s);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH)); }));
        l.add(shot("b-sword", () -> { cmd("item replace entity @s weapon.mainhand with diamond_sword[enchantments={levels:{\"minecraft:sharpness\":5}}]"); p.getInventory().setChanged(); }));
        l.add(shot("c-village-blocks", () -> { clear(); w.setDayTime(2200); BlockPos c = p.blockPosition();
            net.minecraft.world.level.block.Block[] a = {Blocks.STONE_BRICKS, Blocks.BRICKS, Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.DIAMOND_ORE, Blocks.GOLD_ORE, Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.GLOWSTONE, Blocks.RED_WOOL, Blocks.DEEPSLATE_BRICKS, Blocks.PACKED_ICE};
            for (int i = 0; i < a.length; i++) w.setBlock(c.offset(-3 + i % 7, i / 7, 4), st(a[i]), 3); p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 10); }));
        l.add(shot("d-wreck-day", () -> { clear(); p.getInventory().clearContent(); w.setDayTime(2500); BlockPos b = biome("plains"); tp(b, 0, 0);
            cmd("summon betsy:betsy ~2.2 ~ ~4.6 {NoAI:1b,Rotation:[165f,0f]}"); cmd("summon betsy:betsy ~-1.4 ~ ~4 {NoAI:1b,Rotation:[195f,0f],ArmorItems:[{id:\"minecraft:stick\",count:28},{},{},{}]}"); }));
        l.add(shot("e-wreck-night", () -> { clear(); w.setDayTime(18000); tp(p.blockPosition(), 0, -4); cmd("summon betsy:betsy ~0 ~ ~3.4 {NoAI:1b,Rotation:[200f,0f],ArmorItems:[{id:\"minecraft:stick\",count:28},{},{},{}]}"); }));
        l.add(shot("f-wreck-back", () -> { clear(); w.setDayTime(3000); cmd("summon betsy:betsy ~0 ~ ~3.8 {NoAI:1b,Rotation:[20f,0f],ArmorItems:[{id:\"minecraft:stick\",count:28},{},{},{}]}"); }));
        l.removeIf(x -> !x.toString().contains("0-load") && !x.toString().contains("wreck"));
        return l;
    }

    // ---------------------------------------------------------------- проверка поведения без шейдера
    static float hp; static double far, high; static int hits;
    static List<Step> logic() {
        List<Step> l = new ArrayList<>();
        l.add(new Step("sound-open", 160, 0, () -> { clear(); w.setDayTime(6000); BlockPos b = biome("plains"); tp(b, 0, 0); }, n -> n == 159 ? dbg() : null));
        l.add(new Step("sound-hall", 200, 0, () -> { BlockPos b = p.blockPosition().atY(-20); box(b, 11, 14, st(Blocks.STONE)); tp(b, 0, 0); }, n -> { if (n % 12 == 0) w.playSound(null, p.blockPosition().offset(5, 1, 3), net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.BLOCKS, .5F, 1); if (n < 190) return null; String d = dbg(); return (d.contains("efx=true") ? "ok " : "FAIL ") + d; }));
        l.add(new Step("sound-wool-room", 200, 0, () -> { BlockPos b = p.blockPosition(); box(b, 2, 4, st(Blocks.WHITE_WOOL)); }, n -> n == 190 ? dbg() : null));
        l.add(new Step("sound-water", 120, 0, () -> { BlockPos b = p.blockPosition(); for (int x = -1; x <= 1; x++) for (int y = 0; y < 4; y++) for (int z = -1; z <= 1; z++) w.setBlock(b.offset(x, y, z), st(Blocks.WATER), 2); }, n -> n == 70 ? dbg() : null));
        l.add(new Step("sound-mountain", 200, 0, () -> { p.setGameMode(GameType.CREATIVE); BlockPos b = ground(p.getBlockX(), p.getBlockZ()).atY(210); w.setBlock(b.below(), st(Blocks.STONE), 2); tp(b, 0, 0); }, n -> n == 190 ? dbg() : null));

        l.add(new Step("hurricane-carry", 1500, 0, () -> { p.setGameMode(GameType.SURVIVAL); tp(biome("plains"), 0, 0); cmd("storm start 300"); far = high = 0; start = null; }, n -> {
            if (n < 130) return null; if (start == null) { start = p.position(); need(w.getThunderLevel(1) > .9, "no storm " + w.getThunderLevel(1)); }
            p.setHealth(20); far = Math.max(far, Math.hypot(p.getX() - start.x, p.getZ() - start.z)); high = Math.max(high, p.getY() - ground(p.getBlockX(), p.getBlockZ()).getY());
            if (n == 400 || n == 700) SHOTS.add("logic-hurricane-" + n); return n < 1450 ? null : String.format(Locale.ROOT, "%s carried %.1f blocks, up to %.1f high", far > 15 && high > 2 ? "ok" : "FAIL", far, high); }));
        l.add(new Step("hurricane-shelter", 700, 0, () -> { BlockPos b = ground(p.getBlockX(), p.getBlockZ()); box(b, 2, 4, st(Blocks.OAK_PLANKS)); tp(b, 0, 0); far = 0; }, n -> { if (n <= 40) { start = p.position(); return null; } far = Math.max(far, p.position().distanceTo(start)); return n < 690 ? null : String.format(Locale.ROOT, "%s moved %.2f indoors", far < .5 ? "ok" : "FAIL", far); }));
        l.add(new Step("blizzard", 700, 0, () -> { p.setHealth(20); tp(biome("snowy_plains"), 0, 0); hp = 20; far = 0; }, n -> { far = Math.max(far, p.getTicksFrozen()); hp = Math.min(hp, p.getHealth()); if (n == 300) SHOTS.add("logic-blizzard"); return n < 690 ? null : (hp < 20 && far >= 138 ? "ok" : "FAIL") + " frozen=" + far + " lowest health=" + hp; }));
        l.add(new Step("blizzard-fire", 400, 0, () -> { p.setTicksFrozen(0); p.setHealth(20); BlockPos b = p.blockPosition(); w.setBlock(b.offset(2, 0, 0), st(Blocks.CAMPFIRE), 3); far = 0; start = p.position(); }, n -> { p.teleportTo(start.x, start.y, start.z); if (n > 60) far = Math.max(far, p.getTicksFrozen()); return n < 390 ? null : (far < 40 ? "ok" : "FAIL") + " frozen by the fire=" + far; }));
        l.add(new Step("sandstorm", 500, 0, () -> { p.setTicksFrozen(0); p.setHealth(20); tp(biome("desert"), 0, 0); hp = 20; far = 0; }, n -> { hp = Math.min(hp, p.getHealth()); if (p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)) far++; if (n == 300) SHOTS.add("logic-sandstorm"); return n < 490 ? null : (hp < 20 && far > 50 ? "ok" : "FAIL") + " slowed ticks=" + far + " lowest health=" + hp; }));
        l.add(new Step("tornado", 900, 0, () -> { p.setHealth(20); tp(biome("plains"), 0, 0); far = high = 0; start = null; }, n -> {
            if (n == 60) { cmd("storm tornado"); }
            Entity to = null; for (Entity e : w.getAllEntities()) if (e.getType().toString().contains("tornado")) to = e;
            if (n < 65) return null; if (n == 66) need(to != null, "no tornado"); p.setHealth(20);
            if (n == 180) SHOTS.add("logic-tornado-far"); if (n < 180) { if (to != null) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, to.position().add(0, 10, 0)); return null; }
            if (n == 200 && to != null) { p.teleportTo(to.getX() + 6, ground(to.getBlockX() + 6, to.getBlockZ()).getY(), to.getZ()); }
            if (n > 210) high = Math.max(high, p.getY() - ground(p.getBlockX(), p.getBlockZ()).getY()); if (n == 260) SHOTS.add("logic-tornado-in");
            return n < 600 ? null : String.format(Locale.ROOT, "%s lifted %.1f", high > 3 ? "ok" : "FAIL", high); }));

        l.add(new Step("betsy-winder-freeze", 200, 0, () -> { clear(); w.setDayTime(18000); BlockPos b = p.blockPosition().atY(-20); box(b, 14, 6, st(Blocks.STONE)); tp(b, 0, 0); cmd("summon betsy:winder ~ ~ ~9"); start = null; }, n -> {
            Entity e = one("winder"); if (e == null) return "FAIL gone at " + n; if (n == 40) start = e.position(); if (n == 60) SHOTS.add("logic-winder"); p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 0);
            return n < 190 ? null : (e.position().distanceTo(start) < .3 ? "ok stood while watched" : "FAIL moved " + e.position().distanceTo(start)); }));
        l.add(new Step("betsy-winder-attack", 400, 0, () -> { hp = 20; p.setHealth(20); }, n -> { if (n % 3 == 0) p.connection.teleport(p.getX(), p.getY(), p.getZ(), 180, 0); return p.getHealth() < 20 ? "ok bit at " + n + " health=" + p.getHealth() : n > 390 ? "FAIL never attacked, " + one("winder") : null; }));
        l.add(new Step("betsy-toys", 60, 0, () -> { cmd("kill @e[type=!player]"); p.setHealth(20); p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 0); cmd("betsy toys"); }, n -> n == 5 ? count("winder") > 0 ? "ok " + count("winder") : "FAIL none" : null));
        l.add(new Step("betsy-music", 60, 0, () -> { cmd("kill @e[type=!player]"); cmd("betsy music"); }, n -> n == 5 ? count("winder") > 0 ? "ok " + count("winder") : "FAIL none" : null));
        l.add(new Step("betsy-keeper-mask", 700, 0, () -> { cmd("kill @e[type=!player]"); cmd("item replace entity @s armor.head with betsy:keeper_mask"); cmd("summon betsy:keeper ~ ~ ~10"); }, n -> { if (n == 70) SHOTS.add("logic-keeper"); boolean m = !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty(); return !m ? "ok took the mask at " + n + (one("keeper") == null ? " and left" : "") : n > 690 ? "FAIL still worn, keeper=" + one("keeper") : null; }));
        l.add(new Step("betsy-keeper-near", 300, 0, () -> { cmd("kill @e[type=!player]"); cmd("item replace entity @s armor.head with air"); cmd("betsy keeper"); }, n -> { Entity e = one("keeper"); if (n == 5) need(e != null, "did not come"); if (n == 60) p.teleportTo(e.getX(), e.getY(), e.getZ() - 4); return n > 60 && e == null ? "ok vanished when approached" : n > 290 ? "FAIL stayed" : null; }));
        l.add(new Step("betsy-commands", 10, 0, () -> { for (String c : List.of("betsy stage 3", "betsy scare", "betsy knock", "betsy spawn 3")) cmd(c); }, n -> n == 8 ? "ok betsy=" + count("betsy.betsy") : null));
        l.add(new Step("betsy-wreck", 420, 0, () -> { clear(); w.setDayTime(18000); BlockPos b = biome("plains"); tp(b, 0, 0); cmd("effect give @s minecraft:resistance 1000 5 true"); cmd("betsy stage 3"); far = 0; start = null; },
            n -> { if (n == 10) { it = null; cmd("betsy wreck"); for (Entity x : w.getAllEntities()) if (x.getType().toString().contains("betsy.betsy") && x.isAlive()) it = x; } Entity e = it; if (n < 20) return null;  need(e != null && e.isAlive(), "gone at " + n); need(wreck(e), "not a wreck"); if (start != null) far += e.position().distanceTo(start); start = e.position(); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.getEyePosition()); if (n == 70 || n == 130) SHOTS.add("logic-wreck-" + n); return n > 400 ? far > 4 ? "ok walked " + far + " dist " + e.distanceTo(p) : "FAIL stuck " + far : null; }));
        l.add(new Step("betsy-wreck-water", 300, 0, () -> { Entity e = it; hp = ((net.minecraft.world.entity.LivingEntity) e).getHealth(); BlockPos b = p.blockPosition().atY(-20); box(b, 5, 6, st(Blocks.STONE)); for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 0; y < 3; y++) w.setBlock(b.offset(x, y, z), st(Blocks.WATER), 2); tp(b, 0, 0); e.teleportTo(b.getX() + 3, b.getY(), b.getZ() + 3); },
            n -> { Entity e = it; if (n < 120) return null; float h = e == null ? 0 : ((net.minecraft.world.entity.LivingEntity) e).getHealth(); return h < hp - 5 ? "ok " + hp + " -> " + h : "FAIL no damage " + h; }));
        l.add(new Step("betsy-tear-by-damage", 260, 0, () -> { clear(); BlockPos b = biome("plains"); tp(b, 0, 0); cmd("effect give @s minecraft:resistance 1000 5 true"); },
            n -> { if (n == 20) { cmd("betsy spawn 3"); it = null; for (Entity x : w.getAllEntities()) if (x.getType().toString().contains("betsy.betsy") && x.isAlive()) it = x; } Entity e = it; if (n < 100) return null; need(e != null && e.isAlive(), "gone"); if (n == 100) { need(!wreck(e), "already"); e.hurt(w.damageSources().playerAttack(p), 140); return null; } return n < 110 ? null : wreck(e) ? "ok health " + ((net.minecraft.world.entity.LivingEntity) e).getHealth() : "FAIL whole, health " + ((net.minecraft.world.entity.LivingEntity) e).getHealth(); }));
        l.add(new Step("betsy-wreck-dies", 300, 0, () -> { Entity e = it; e.hurt(w.damageSources().playerAttack(p), 900); }, n -> n > 200 ? it.isRemoved() ? "ok fell apart" : "FAIL still here" : null));
        return l;
    }
    // ---------------------------------------------------------------- разрушения
    static BlockPos o; static int whole; static long worst;
    static int solid(BlockPos c, int r, int y0, int y1) { int k = 0; for (int x = -r; x <= r; x++) for (int y = y0; y <= y1; y++) for (int z = -r; z <= r; z++) if (!w.getBlockState(c.offset(x, y, z)).isAir()) k++; return k; }
    static void flat(BlockPos c, int r) { for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -4; y <= 22; y++) w.setBlock(c.offset(x, y, z), st(y < -1 ? Blocks.DIRT : y < 0 ? Blocks.GRASS_BLOCK : Blocks.AIR), 2); }
    static void table(BlockPos c) { for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) w.setBlock(c.offset(x, 5, z), st(Blocks.OAK_PLANKS), 2); for (int x = -3; x <= 3; x += 6) for (int z = -3; z <= 3; z += 6) for (int y = 0; y < 5; y++) w.setBlock(c.offset(x, y, z), st(Blocks.OAK_LOG), 2); }
    /** Двухэтажный дом: каменный низ, деревянный верх, ступенчатая крыша. */
    static void house(BlockPos c) {
        for (int x = -6; x <= 6; x++) for (int z = -5; z <= 5; z++) { boolean wall = Math.abs(x) == 6 || Math.abs(z) == 5, post = Math.abs(x) == 6 && Math.abs(z) == 5 || wall && x % 3 == 0 && Math.abs(z) == 5;
            for (int y = 0; y <= 9; y++) { net.minecraft.world.level.block.Block b = y == 0 || y == 5 ? (wall ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS) : post ? (y < 5 ? Blocks.COBBLESTONE : Blocks.OAK_LOG) : !wall ? Blocks.AIR : (y % 5 == 2 || y % 5 == 3) && (x + z) % 2 == 0 ? Blocks.GLASS : y < 5 ? Blocks.STONE_BRICKS : Blocks.OAK_PLANKS; w.setBlock(c.offset(x, y, z), st(b), 2); } }
        for (int k = 0; k <= 6; k++) for (int x = -7; x <= 7; x++) for (int s = -1; s <= 1; s += 2) w.setBlock(c.offset(x, 10 + k, s * (6 - k)), st(Blocks.DARK_OAK_PLANKS), 2);
        for (int k = 0; k < 6; k++) for (int z = -(5 - k); z <= 5 - k; z++) for (int x = -6; x <= 6; x += 12) w.setBlock(c.offset(x, 10 + k, z), st(Blocks.OAK_PLANKS), 2);
    }
    static List<Step> ruins() {
        List<Step> l = new ArrayList<>();
        l.add(new Step("ruin-nature", 120, 0, () -> { p.setGameMode(GameType.CREATIVE); clear(); w.setDayTime(3000); o = biome("plains"); tp(o.offset(0, 0, -14), 0, 0); for (int x = 0; x < 6; x++) for (int y = 1; y < 9; y++) for (int z = 0; z < 6; z++) w.destroyBlock(o.offset(x, -y, z), false); }, n -> n > 100 ? count("debris") == 0 ? "ok nothing fell" : "FAIL " + count("debris") : null));
        l.add(new Step("ruin-table-one", 160, 0, () -> { flat(o, 16); table(o); whole = solid(o, 6, 5, 5); w.destroyBlock(o.offset(3, 0, 3), false); }, n -> { if (n < 150) return null; int k = solid(o, 6, 5, 5); return k < whole && k > whole / 3 ? "ok " + whole + " -> " + k : "FAIL " + whole + " -> " + k; }));
        l.add(new Step("ruin-table-all", 200, 0, () -> { for (int x = -3; x <= 3; x += 6) for (int z = -3; z <= 3; z += 6) w.destroyBlock(o.offset(x, 1, z), false); }, n -> { if (n < 180) return null; int k = solid(o, 6, 5, 5); return k == 0 && count("debris") == 0 ? "ok all down, rubble " + solid(o, 8, 0, 4) : "FAIL left " + k + " flying " + count("debris"); }));
        l.add(new Step("ruin-floating", 80, 0, () -> { flat(o, 16); for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) w.setBlock(o.offset(x, 8, z), st(Blocks.OAK_PLANKS), 2); w.destroyBlock(o.above(8), false); }, n -> n < 70 ? null : solid(o, 4, 8, 8) == 48 ? "ok stays" : "FAIL " + solid(o, 4, 8, 8)));
        l.add(new Step("ruin-careful", 80, 0, () -> { flat(o, 16); table(o); whole = solid(o, 6, 5, 5); p.setShiftKeyDown(true); p.gameMode.destroyBlock(o.offset(3, 0, 3)); p.setShiftKeyDown(false); }, n -> n < 70 ? null : solid(o, 6, 5, 5) == whole ? "ok stands" : "FAIL " + solid(o, 6, 5, 5)));
        l.add(new Step("ruin-undermine", 160, 0, () -> { flat(o, 16); for (int y = 0; y < 7; y++) w.setBlock(o.above(y), st(Blocks.STONE_BRICKS), 2); w.destroyBlock(o.below(), false); }, n -> n < 80 ? null : w.getBlockState(o.above(6)).isAir() ? "ok sank" : "FAIL hangs"));
        l.add(new Step("ruin-tree", 160, 0, () -> { flat(o, 16); for (int y = 0; y < 8; y++) w.setBlock(o.above(y), st(Blocks.OAK_LOG), 2); w.destroyBlock(o, false); }, n -> n < 90 ? null : w.getBlockState(o.above(7)).isAir() ? "ok felled" : "FAIL hangs"));
        l.add(new Step("ruin-hammer", 120, 0, () -> { flat(o, 16); for (int x = -4; x <= 4; x++) for (int y = 0; y < 5; y++) w.setBlock(o.offset(x, y, 0), st(Blocks.BRICKS), 2); cmd("item replace entity @s weapon.mainhand with zubrruins:sledgehammer"); p.connection.teleport(o.getX() + .5, o.getY(), o.getZ() - 2.5, 0, 0); }, n -> { if (n == 10) p.gameMode.destroyBlock(o.above(2)); if (n < 14) return null; int k = 0; for (int x = -1; x <= 1; x++) for (int y = 1; y <= 3; y++) if (w.getBlockState(o.offset(x, y, 0)).isAir()) k++; return k == 9 ? "ok 3x3" : "FAIL " + k; }));
        l.add(new Step("ruin-clean", 60, 0, () -> { flat(o, 18); cmd("kill @e[type=!player]"); tp(o.offset(0, 0, -17), 0, -8); }, n -> null));
        l.add(new Step("ruin-house-built", 60, 0, () -> { house(o); whole = solid(o, 8, 0, 17); }, n -> n < 50 ? null : solid(o, 8, 0, 17) == whole ? "ok stands " + whole : "FAIL " + solid(o, 8, 0, 17)));
        for (int[] q : new int[][]{{1, 1, 5}, {6, 0, 0}, {-6, 3, -5}, {0, 5, 0}, {0, 16, 0}}) l.add(new Step("ruin-one-block", 70, 0, () -> { whole = solid(o, 8, 0, 17); w.destroyBlock(o.offset(q[0], q[1], q[2]), false); }, n -> n < 60 ? null : (solid(o, 8, 0, 17) >= whole - 3 ? "ok " : "FAIL ") + whole + " -> " + solid(o, 8, 0, 17)));
        l.add(new Step("ruin-house-tnt", 320, 0, () -> { worst = 0; w.explode(null, o.getX() - 5, o.getY() + 1.5, o.getZ() - 4, 7F, net.minecraft.world.level.Level.ExplosionInteraction.TNT); }, n -> { worst = Math.max(worst, w.getServer().getAverageTickTimeNanos() / 1000000); if (n == 34 || n == 300) SHOTS.add("logic-house-" + n); return n > 305 ? solid(o, 8, 6, 17) < whole * .45 ? "ok upper part left " + solid(o, 8, 6, 17) + " of " + whole + ", tick " + worst + " ms" : "partly " + solid(o, 8, 6, 17) + " of " + whole + ", tick " + worst + " ms" : null; }));
        for (String m : List.of("husk", "iron_golem", "pig")) l.add(new Step("ruin-crush-" + m, 90, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 16); }, n -> {
            if (n == 5) { table(o); for (int k = -1; k <= 1; k++) cmd("summon " + m + " " + (o.getX() + k * 2 + .5) + " " + o.getY() + " " + (o.getZ() + .5) + " {NoAI:1b,PersistenceRequired:1b}"); }
            if (n == 20) for (int x = -3; x <= 3; x += 6) for (int z = -3; z <= 3; z += 6) w.destroyBlock(o.offset(x, 1, z), false);
            if (n < 80) return null; StringBuilder b = new StringBuilder(); int left = 0; float lost = 0; for (Entity e : w.getAllEntities()) if (e.getType().toString().endsWith(m) && e instanceof LivingEntity v && e.distanceToSqr(Vec3.atCenterOf(o)) < 200) { if (v.isAlive()) left++; lost += v.getMaxHealth() - v.getHealth(); }
            return (left < 3 || lost > 30 ? "ok" : "FAIL") + " alive " + left + " of 3, damage on the living " + lost; }));
        l.add(new Step("ruin-player-crush", 90, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 16); p.setGameMode(GameType.SURVIVAL); p.setHealth(20); hp = 20; }, n -> { if (n == 5) table(o); if (n == 8) p.connection.teleport(o.getX() + .5, o.getY(), o.getZ() + .5, 0, 0); if (n == 24) for (int x = -3; x <= 3; x += 6) for (int z = -3; z <= 3; z += 6) w.destroyBlock(o.offset(x, 1, z), false); hp = Math.min(hp, p.getHealth()); if (n < 80) return null; p.setHealth(20); p.setGameMode(GameType.CREATIVE); return hp < 14 ? "ok lowest health " + hp : "FAIL lowest " + hp; }));
        l.add(new Step("ruin-delay", 120, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 18); worst = 0; }, n -> { if (n == 2) tp(o.offset(0, 0, -18), 0, 0); if (n == 10) house(o); if (n == 30) w.explode(null, o.getX() - 5, o.getY() + 1.5, o.getZ() - 4, 7F, net.minecraft.world.level.Level.ExplosionInteraction.TNT); if (n > 30 && worst == 0 && count("debris") > 0) worst = n - 30; return n < 110 ? null : worst > 0 && worst <= 2 ? "ok first debris after " + worst + " ticks" : "FAIL " + worst; }));
        l.add(new Step("ruin-topple-clean", 40, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 26); tp(o.offset(0, 0, -20), 0, -8); }, n -> null));
        l.add(new Step("ruin-topple", 260, 0, () -> { Film.tower(o, 16, Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS); for (int k = 5; k < 14; k += 2) cmd("summon husk " + (o.getX() + k) + " " + o.getY() + " " + o.getZ() + " {NoAI:1b,PersistenceRequired:1b}"); }, n -> {
            if (n == 20) for (int x = -1; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y < 2; y++) if (!w.getBlockState(o.offset(x, y, z)).isAir()) w.destroyBlock(o.offset(x, y, z), false);
            if (n == 23) { log("topple entity " + count("topple")); need(count("topple") == 1, "no topple"); } if (n == 50 || n == 62 || n == 240) SHOTS.add("logic-topple-" + n);
            if (n < 245) return null; int k = 0, back = 0; for (int x = 5; x <= 22; x++) for (int z = -6; z <= 6; z++) for (int y = 0; y < 5; y++) { if (!w.getBlockState(o.offset(x, y, z)).isAir()) k++; if (!w.getBlockState(o.offset(-x, y, z)).isAir()) back++; }
            return (k > 40 && k > back * 4 ? "ok" : "FAIL") + " in front " + k + " behind " + back + " husks left " + count("husk"); }));
        l.add(new Step("ruin-tree-real", 200, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 16); }, n -> { if (n == 10) cmd("place feature minecraft:oak " + o.getX() + " " + o.getY() + " " + o.getZ()); if (n == 11) { whole = solid(o, 6, 0, 14); p.connection.teleport(o.getX() - 3.5, o.getY(), o.getZ() + .5, -90, 0); } if (n == 25) w.destroyBlock(o, false);
            if (n < 190) return null; int k = solid(o, 6, 2, 14); return whole > 20 && k < 4 ? "ok " + whole + " blocks, standing " + k : "FAIL " + whole + " -> " + k; }));
        l.add(new Step("ruin-lean-stays", 100, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 16); }, n -> { if (n == 10) Film.tower(o, 16, Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS); if (n == 30) for (int z = -1; z <= 1; z++) w.destroyBlock(o.offset(2, 0, z), false); return n < 90 ? null : count("topple") == 0 && !w.getBlockState(o.offset(0, 17, 0)).isAir() ? "ok tower with a door stands" : "FAIL fell"; }));
        l.add(new Step("ruin-tornado", 700, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 24); tp(o.offset(0, 0, -22), 0, -10); cmd("storm start"); }, n -> { if (n == 10) { house(o); whole = solid(o, 8, 0, 17); } if (n == 220) cmd("summon zubrweather:tornado " + (o.getX() - 8) + " " + o.getY() + " " + o.getZ()); worst = Math.max(worst, w.getServer().getAverageTickTimeNanos() / 1000000); if (n == 330 || n == 420) SHOTS.add("logic-tornado-house-" + n); return n < 690 ? null : solid(o, 8, 0, 17) < whole * .8 ? "ok " + whole + " -> " + solid(o, 8, 0, 17) + " tick " + worst : "FAIL " + whole + " -> " + solid(o, 8, 0, 17); }));
        l.add(new Step("ruin-hurricane", 1300, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 24); }, n -> { if (n == 10) { house(o); whole = solid(o, 8, 10, 17); } if (n > 1290) cmd("weather clear"); return n < 1295 ? null : solid(o, 8, 10, 17) < whole - 8 ? "ok roof " + whole + " -> " + solid(o, 8, 10, 17) : "FAIL " + whole + " -> " + solid(o, 8, 10, 17); }));
        l.add(new Step("ruin-command", 300, 0, () -> { flat(o, 18); house(o); p.connection.teleport(o.getX() + .5, o.getY(), o.getZ() - 15, 0, -10); }, n -> { if (n == 10) { cmd("ruin here"); worst = 0; } worst = Math.max(worst, w.getServer().getAverageTickTimeNanos() / 1000000); if (n == 50 || n == 62 || n == 270) SHOTS.add("logic-here-" + n); return n < 280 ? null : solid(o, 8, 7, 17) < 30 ? "ok flattened, tick " + worst + " ms, heap " + solid(o, 14, 0, 6) : "FAIL " + solid(o, 8, 7, 17); }));
        l.add(new Step("ruin-quake", 420, 0, () -> { flat(o, 18); house(o); whole = solid(o, 8, 0, 17); p.connection.teleport(o.getX() + .5, o.getY(), o.getZ() - 12, 0, -10); cmd("ruin quake 12"); }, n -> n < 400 ? null : solid(o, 8, 0, 17) < whole ? "ok " + whole + " -> " + solid(o, 8, 0, 17) : "FAIL untouched"));
        return l;
    }
    static List<Step> ruinLook() {
        List<Step> l = new ArrayList<>();
        l.add(new Step("0-load", 100, 150, () -> { p.setGameMode(GameType.CREATIVE); clear(); w.setDayTime(2200); o = biome("plains"); flat(o, 18); house(o); tp(o.offset(-13, 1, -17), -36, -8); }, n -> null));
        l.add(shot("h-house", () -> cmd("kill @e[type=!player]")));
        l.add(new Step("i-crack", 60, 60, () -> { for (int k = 0; k < 2; k++) w.explode(null, o.getX() - 5 + k * 5, o.getY() + 1.5, o.getZ() - 5, 6F, net.minecraft.world.level.Level.ExplosionInteraction.TNT); }, n -> { if (n == 34) SHOTS.add("i-crack-34"); return null; }));
        l.add(new Step("l-ruins", 160, 90, () -> cmd("tick unfreeze"), n -> null));
        l.add(new Step("m-here", 60, 60, () -> { flat(o, 18); house(o); tp(o.offset(-13, 1, -17), -36, -8); }, n -> { if (n == 20) cmd("ruin here"); if (n == 54 || n == 66 || n == 80) SHOTS.add("m-here-" + n); return null; }));
        l.add(new Step("n-heap", 200, 90, () -> cmd("tick unfreeze"), n -> null));
        return l;
    }

    static List<Step> lava() {
        List<Step> l = new ArrayList<>();
        l.add(new Step("0-load", 100, 100, () -> { p.setGameMode(GameType.CREATIVE); clear(); w.setDayTime(4000); o = biome("plains"); flat(o, 16); p.getAbilities().flying = true; p.onUpdateAbilities(); tp(o.offset(0, 5, -8), 0, 35); }, n -> null));
        l.add(shot("1-" + System.getProperty("zubr.mode"), () -> {
            for (int x = -7; x <= -4; x++) for (int z = 0; z <= 3; z++) { w.setBlock(o.offset(x, -1, z), st(Blocks.LAVA), 3); w.setBlock(o.offset(x, -2, z), st(Blocks.STONE), 3); }
            for (int x = -1; x <= 1; x++) for (int z = 0; z <= 3; z++) w.setBlock(o.offset(x, -1, z), st(Blocks.MAGMA_BLOCK), 3);
            w.setBlock(o.offset(5, 2, 2), st(Blocks.STONE), 3); w.setBlock(o.offset(5, 3, 2), st(Blocks.LAVA), 3);
            for (int x = 7; x <= 9; x++) w.setBlock(o.offset(x, 0, -1), st(Blocks.GLASS), 3);
        }));
        String m = System.getProperty("zubr.mode");
        l.add(new Step("2-near-" + m, 200, 60, () -> { w.setBlock(o.offset(5, 3, 2), st(Blocks.AIR), 3); for (int z : new int[]{8, 20, 35, 55}) for (int x = -3; x <= 3; x++) for (int d = 0; d < 4; d++) { BlockPos g = ground(o.getX() + x, o.getZ() + z + d).below(); w.setBlock(g, st(Blocks.LAVA), 3); w.setBlock(g.below(), st(Blocks.STONE), 3); } p.connection.teleport(o.getX() + .5, o.getY() + 14, o.getZ() - 6, 0, 25); }, n -> null));
        l.add(new Step("3-grow-" + m, 700, 60, () -> { p.connection.teleport(o.getX() + .5, o.getY() + 14, o.getZ() - 6, 0, 5); p.setXRot(-10); p.setYRot(0); cmd("volcano grow 1"); }, n -> null));
        l.add(new Step("4-erupt-" + m, 260, 60, () -> {}, n -> null));
        l.add(new Step("5-erupt-" + m, 300, 60, () -> p.connection.teleport(o.getX() + 14, o.getY() + 12, o.getZ() + 4, 20, 25), n -> null));
        return l;
    }
    static String volcano() { try { return (String) Class.forName("ru.zubr.earth.Earth").getMethod("debug", ServerLevel.class, BlockPos.class).invoke(null, w, p.blockPosition()); } catch (Exception x) { throw new RuntimeException(x); } }
    static int kinds(BlockPos c, int r, int y0, int y1, net.minecraft.world.level.block.Block... b) { int k = 0; List<net.minecraft.world.level.block.Block> l = List.of(b); for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = y0; y <= y1; y++) if (l.contains(w.getBlockState(c.offset(x, y, z)).getBlock())) k++; return k; }
    static net.minecraft.world.level.block.Block ash() { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("zubrearth", "ash")); }
    static double walk;
    static List<Step> earth() {
        List<Step> l = new ArrayList<>();
        l.add(new Step("q-prepare", 100, 0, () -> { p.setGameMode(GameType.CREATIVE); clear(); w.setDayTime(3000); o = biome("plains"); flat(o, 24); tp(o.offset(0, 0, -17), 0, -8); }, n -> null));
        l.add(new Step("quake-1", 260, 0, () -> { house(o); whole = solid(o, 8, 0, 17); cmd("quake 1"); }, n -> n < 240 ? null : solid(o, 8, 0, 17) == whole ? "ok house intact" : "FAIL " + whole + " -> " + solid(o, 8, 0, 17)));
        l.add(new Step("quake-3", 420, 0, () -> { p.getAbilities().flying = false; p.onUpdateAbilities(); start = p.position(); far = 0; cmd("quake 3"); }, n -> { far = Math.max(far, p.position().distanceTo(start)); return n < 400 ? null : (solid(o, 8, 0, 17) < whole && far > .3 ? "ok " : "FAIL ") + "house " + whole + " -> " + solid(o, 8, 0, 17) + " pushed " + far; }));
        l.add(new Step("quake-5", 520, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 24); p.connection.teleport(o.getX() + .5, o.getY(), o.getZ() + .5, 0, 20); }, n -> { if (n == 20) { house(o.offset(0, 0, 14)); whole = solid(o.offset(0, 0, 14), 8, 0, 17); cmd("quake 5"); } worst = Math.max(worst, w.getServer().getAverageTickTimeNanos() / 1000000); if (n == 200 || n == 420) SHOTS.add("logic-quake5-" + n);
            if (n < 500) return null; int k = kinds(o, 24, -6, -2, Blocks.AIR, Blocks.CAVE_AIR), lava = kinds(o, 24, -34, -8, Blocks.LAVA, Blocks.MAGMA_BLOCK); return (k > 150 ? "ok" : "FAIL") + " crack " + k + " glowing floor " + lava + " house " + whole + " -> " + solid(o.offset(0, 0, 14), 8, 0, 17) + " tick " + worst; }));
        l.add(new Step("volcano-grow", 460, 0, () -> { cmd("kill @e[type=!player]"); flat(o, 24); p.connection.teleport(o.getX() + .5, o.getY(), o.getZ() + .5, 0, -5); worst = 0; }, n -> { if (n == 10) cmd("volcano grow 1"); worst = Math.max(worst, w.getServer().getAverageTickTimeNanos() / 1000000); if (n == 150 || n == 300 || n == 440) SHOTS.add("logic-grow-" + n); if (n % 100 == 0) log("volcano " + n + " " + volcano()); return n > 445 ? volcano().startsWith("2") ? "ok " + volcano() + " tick " + worst : "FAIL " + volcano() : null; }));
        l.add(new Step("volcano-erupt", 760, 0, () -> { far = 0; worst = 0; }, n -> { far = Math.max(far, count("zubrearth.bomb")); worst = Math.max(worst, w.getServer().getAverageTickTimeNanos() / 1000000); if (n == 270 || n == 330 || n == 450 || n == 740) SHOTS.add("logic-erupt-" + n); if (n % 150 == 0) log("volcano " + n + " " + volcano()); if (n < 750) return null;
            int a = kinds(p.blockPosition(), 30, -4, 12, ash()); return (volcano().startsWith("3") && far > 2 && a > 20 && !volcano().contains("hot 0 ") ? "ok " : "FAIL ") + volcano() + " bombs " + far + " ash " + a + " tick " + worst; }));
        l.add(new Step("volcano-cool", 2400, 0, () -> cmd("volcano calm"), n -> { if (n % 400 == 0) log("volcano " + n + " " + volcano()); return volcano().startsWith("1 ") ? "ok cooled after " + n : n > 2380 ? "FAIL " + volcano() : null; }));
        l.add(new Step("seismograph", 40, 0, () -> { p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("zubrearth", "seismograph")))); log("seismo " + p.gameMode.useItem(p, w, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND)); SHOTS.add("logic-seismo"); }, n -> null));
        l.add(new Step("volcano-natural", 700, 0, () -> { long a = System.nanoTime(); BlockPos v = w.findNearestMapStructure(net.minecraft.tags.TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("zubrearth", "volcanoes")), p.blockPosition(), 60, false); log("natural " + v + " in " + (System.nanoTime() - a) / 1000000 + " ms"); need(v != null, "none"); o = v; p.connection.teleport(v.getX() + 62, 110, v.getZ() + 10, 100, 12); p.getAbilities().flying = true; p.onUpdateAbilities(); },
            n -> { if (n == 600) SHOTS.add("logic-natural"); if (n < 690) return null; int k = kinds(new BlockPos(o.getX(), 90, o.getZ()), 30, -30, 60, Blocks.SMOOTH_BASALT, Blocks.BASALT, Blocks.BLACKSTONE); return k > 3000 && volcano().startsWith("1 ") ? "ok rock " + k + " " + volcano() : "FAIL rock " + k + " " + volcano(); }));
        l.add(new Step("quake-far-ruins", 60, 0, () -> { cmd("disasters off"); cmd("quake 5"); }, n -> null));
        return l;
    }
    static Entity it;
    static boolean wreck(Entity e) { try { return (boolean) e.getClass().getMethod("isWreck").invoke(e); } catch (Exception x) { throw new RuntimeException(x); } }
    static Entity one(String n) { for (Entity e : w.getAllEntities()) if (e.getType().toString().contains(n)) return e; return null; }
    static int count(String n) { int k = 0; for (Entity e : w.getAllEntities()) if (e.getType().toString().contains(n)) k++; return k; }
}
