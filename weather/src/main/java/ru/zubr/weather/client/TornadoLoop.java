package ru.zubr.weather.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import ru.zubr.weather.TornadoEntity;
import ru.zubr.weather.ZubrWeather;

class TornadoLoop extends AbstractTickableSoundInstance {
    private final TornadoEntity owner;

    TornadoLoop(TornadoEntity owner) {
        super(ZubrWeather.TORNADO_LOOP.get(), SoundSource.WEATHER, SoundInstance.createUnseededRandom());
        this.owner = owner;
        looping = true;
        delay = 0;
        volume = 0.01F;
        pitch = 0.9F;
        x = owner.getX();
        y = owner.getY() + 3.0D;
        z = owner.getZ();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (owner.isRemoved()) {
            stop();
            return;
        }
        x = owner.getX();
        y = owner.getY() + 3.0D;
        z = owner.getZ();
        volume = Math.min(5.0F, volume + 0.05F); // слышно примерно за 80 блоков
    }
}
