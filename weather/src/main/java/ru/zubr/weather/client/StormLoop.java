package ru.zubr.weather.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Гул бури. В доме он тише и глуше. */
class StormLoop extends AbstractTickableSoundInstance {
    private final int which;

    StormLoop(SoundEvent sound, int which) {
        super(sound, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
        this.which = which;
        looping = true;
        delay = 0;
        relative = true;
        attenuation = Attenuation.NONE;
        volume = 0.01F;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        float power = which == 0 ? WeatherClient.rain : which == 1 ? WeatherClient.sand : WeatherClient.snow;
        if (power <= 0.0F) {
            stop();
            return;
        }
        float want = power * (0.22F + 0.78F * WeatherClient.outside) * (0.45F + 0.37F * WeatherClient.gust);
        volume = Mth.lerp(0.10F, volume, want);
        pitch = 0.80F + 0.12F * WeatherClient.outside + 0.10F * WeatherClient.gust + 0.12F * WeatherClient.squallNow;
    }
}
