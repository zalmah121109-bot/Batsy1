package ru.zubr.sounds.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Бесконечный фон, громкостью которого управляет SoundClient. */
class Ambience extends AbstractTickableSoundInstance {
    private final int which;
    private int quiet;

    Ambience(SoundEvent sound, int which) {
        super(sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.which = which;
        looping = true;
        delay = 0;
        relative = true;
        attenuation = Attenuation.NONE;
        volume = 0.001F;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        float v = which == 0 ? SoundClient.wind : which == 1 ? SoundClient.cave : SoundClient.leaves;
        volume = Math.max(0.001F, Math.min(1.0F, v));
        pitch = which == 0 ? 0.75F + 0.5F * Math.min(1.0F, v) : 1.0F;
        if (v < 0.01F) {
            if (++quiet > 60) stop();
        } else quiet = 0;
    }
}
