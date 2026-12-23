package ru.betsy.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import ru.betsy.MaskItem;
import ru.betsy.ModSounds;
import ru.betsy.Platform;
import ru.betsy.BetsyEntity;

/** Полноэкранный скример и вид изнутри маски. */
public final class ScareOverlay {
    private static final ResourceLocation FACE = Platform.id("textures/gui/scare.png");
    private static final ResourceLocation SWAMP_FACE = Platform.id("textures/gui/scare_swamp.png");
    private static final ResourceLocation VISOR = Platform.id("textures/gui/visor.png");
    private static final ResourceLocation DREAD = Platform.id("textures/gui/dread.png");
    private static long lastBeat, lastDrone;
    private static final long PEEK = 450, TOTAL = 1500;
    private static long start = -TOTAL;
    private static int variant;
    private static boolean swamp;
    private static boolean screamed = true;

    private ScareOverlay() {}

    public static void trigger(int newVariant) {
        if (Util.getMillis() - start < TOTAL) return;
        // 0-3 первая форма, 4-7 вторая
        variant = newVariant % 4;
        swamp = newVariant >= 4;
        start = Util.getMillis();
        screamed = false;
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        g.pose().pushPose();
        // Выше всех слоёв интерфейса: в 1.21.1 каждый слой поднят ещё на 200
        g.pose().translate(0.0F, 0.0F, 8000.0F);
        RenderSystem.enableBlend();
        if (mc.player != null && MaskItem.isWorn(mc.player) && mc.options.getCameraType().isFirstPerson()) {
            g.blit(VISOR, 0, 0, w, h, 0.0F, 0.0F, 256, 256, 256, 256);
        }
        if (mc.player != null && mc.level != null && !mc.isPaused()) dread(g, mc, w, h);
        long t = Util.getMillis() - start;
        if (t < TOTAL) face(g, mc, w, h, t);
        RenderSystem.disableBlend();
        g.pose().popPose();
    }

    /** Чем ближе он, тем темнее края экрана и чаще сердце. Висящего и затаившегося так не заметить. */
    private static void dread(GuiGraphics g, Minecraft mc, int w, int h) {
        float power = 0.0F;
        for (BetsyEntity e : mc.level.getEntitiesOfClass(BetsyEntity.class, mc.player.getBoundingBox().inflate(24.0D))) {
            if (e.isHanging() || e.isHiding()) continue;
            float range = e.isAggressive() ? 24.0F : 10.0F;
            power = Math.max(power, 1.0F - mc.player.distanceTo(e) / range);
        }
        if (power <= 0.0F) return;
        long now = Util.getMillis();
        if (now - lastBeat > 1300 - (long) (850 * power)) {
            lastBeat = now;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HEART.get(), 1.0F, 0.3F + 0.7F * power));
        }
        if (now - lastDrone > 6500) {
            lastDrone = now;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.DRONE.get(), 1.0F, 0.35F + 0.6F * power));
        }
        float pulse = (float) Math.exp(-(now - lastBeat) / 180.0D);
        g.setColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, power * (0.6F + 0.4F * pulse)));
        g.blit(DREAD, 0, 0, w, h, 0.0F, 0.0F, 256, 256, 256, 256);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void face(GuiGraphics g, Minecraft mc, int w, int h, long t) {
        // Вариант 0 бросается сразу, 1 выглядывает сбоку, 2 поднимается снизу,
        // 3 свешивается сверху вниз головой
        long lunge = variant == 0 ? t : t - PEEK;
        float cx = w / 2.0F, cy = h / 2.0F, size;
        if (lunge < 0) {
            float k = Math.min(1.0F, t / 250.0F);
            size = h * 0.6F;
            if (variant == 1) cx = w + size * (0.5F - 0.6F * k);
            else if (variant == 3) cy = -size * (0.5F - 0.75F * k);
            else cy = h + size * (0.5F - 0.6F * k);
        } else {
            if (!screamed) {
                screamed = true;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.SCREAM.get(), 1.0F, 1.0F));
            }
            g.fill(0, 0, w, h, 0xFF050302);
            float k = Math.min(1.0F, lunge / 220.0F);
            size = h * (0.5F + 1.3F * k * k);
            float shake = h * 0.025F;
            cx += (float) Math.sin(t * 0.09D) * shake;
            cy += (float) Math.cos(t * 0.13D) * shake;
        }
        int s = Math.round(size);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0.0F);
        if (variant == 3) g.pose().mulPose(Axis.ZP.rotationDegrees(180.0F));
        g.blit(swamp ? SWAMP_FACE : FACE, -s / 2, -s / 2, s, s, 0.0F, 0.0F, 128, 128, 128, 128);
        g.pose().popPose();
    }
}
