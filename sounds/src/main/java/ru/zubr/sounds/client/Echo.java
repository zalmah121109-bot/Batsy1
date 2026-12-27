package ru.zubr.sounds.client;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.Mth;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Эхо и приглушение средствами самого OpenAL. Если звуковая карта их не умеет, просто ничего не делает. */
final class Echo {
    static final Logger LOG = LoggerFactory.getLogger("Zubr Sounds");

    /** Что известно о звучащем источнике. */
    record Voice(float wall, boolean music, boolean flat) {}

    private static final Map<Integer, Voice> VOICES = new ConcurrentHashMap<>();
    private static long device;
    private static int slot, effect, direct, send;
    private static boolean broken;

    private Echo() {}

    /** Готовит эффекты. После смены звукового устройства делает это заново. */
    private static boolean ready() {
        if (broken) return false;
        long context = ALC10.alcGetCurrentContext();
        if (context == 0L) return false;
        long now = ALC10.alcGetContextsDevice(context);
        if (now == device && EXTEfx.alIsEffect(effect)) return true;
        VOICES.clear();
        if (!ALC10.alcIsExtensionPresent(now, "ALC_EXT_EFX")) {
            broken = true;
            LOG.warn("Звуковое устройство не поддерживает эффекты, эхо выключено");
            return false;
        }
        AL10.alGetError();
        slot = EXTEfx.alGenAuxiliaryEffectSlots();
        effect = EXTEfx.alGenEffects();
        direct = EXTEfx.alGenFilters();
        send = EXTEfx.alGenFilters();
        EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB);
        EXTEfx.alFilteri(direct, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
        EXTEfx.alFilteri(send, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
        int error = AL10.alGetError();
        if (error != AL10.AL_NO_ERROR) {
            broken = true;
            LOG.warn("Не удалось включить эффекты OpenAL: {}", error);
            return false;
        }
        device = now;
        LOG.info("Эхо включено");
        return true;
    }

    /** Новый источник заиграл. Вызывается из звукового потока. */
    static synchronized void attach(int source, Voice voice) {
        if (!ready()) return;
        VOICES.put(source, voice);
        apply(source, voice);
        check();
    }

    /** Меняет помещение под все звучащие источники. */
    static synchronized void update(float closed, float size, float hardness, float water) {
        if (!ready()) return;
        float wet = closed * (0.25F + 0.75F * hardness);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, Mth.clamp(0.35F + 4.6F * size * (0.35F + 0.65F * hardness) + water * 1.2F, 0.1F, 20.0F));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, Mth.clamp(0.42F * wet + 0.12F * water, 0.0F, 1.0F));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAINHF, Mth.clamp((0.35F + 0.5F * hardness) * (1.0F - 0.8F * water), 0.0F, 1.0F));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DENSITY, 0.6F + 0.4F * hardness);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DIFFUSION, 0.85F);
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, Mth.clamp(0.004F + 0.055F * size, 0.0F, 0.3F));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, Mth.clamp(0.008F + 0.075F * size, 0.0F, 0.1F));
        EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_GAIN, 1.1F + 0.9F * size);
        EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
        SoundClient.water = water;

        for (Iterator<Map.Entry<Integer, Voice>> it = VOICES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Voice> v = it.next();
            int source = v.getKey();
            if (!AL10.alIsSource(source) || AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_STOPPED) it.remove();
            else apply(source, v.getValue());
        }
        check();
    }

    private static void apply(int source, Voice v) {
        float water = v.music ? SoundClient.water * 0.4F : SoundClient.water;
        float wall = v.wall;
        EXTEfx.alFilterf(direct, EXTEfx.AL_LOWPASS_GAIN, (1.0F - 0.45F * wall) * (1.0F - 0.25F * water));
        EXTEfx.alFilterf(direct, EXTEfx.AL_LOWPASS_GAINHF, Mth.clamp((1.0F - 0.94F * wall) * (1.0F - 0.95F * water), 0.01F, 1.0F));
        AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, direct);
        // Музыка, щелчки меню и ветер звучат не в комнате, а «в голове»
        if (v.music || v.flat) {
            org.lwjgl.openal.AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, EXTEfx.AL_EFFECTSLOT_NULL, 0, EXTEfx.AL_FILTER_NULL);
        } else {
            EXTEfx.alFilterf(send, EXTEfx.AL_LOWPASS_GAIN, 1.0F);
            EXTEfx.alFilterf(send, EXTEfx.AL_LOWPASS_GAINHF, Mth.clamp(1.0F - 0.6F * wall, 0.05F, 1.0F));
            org.lwjgl.openal.AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, slot, 0, send);
        }
    }

    private static int errors;

    private static void check() {
        int e = AL10.alGetError();
        if (e != AL10.AL_NO_ERROR && ++errors == 1) LOG.warn("Ошибка OpenAL {}", e);
        if (errors > 200) broken = true;
    }

    static int voices() {
        return VOICES.size();
    }

    static boolean working() {
        return device != 0L && !broken;
    }
}
