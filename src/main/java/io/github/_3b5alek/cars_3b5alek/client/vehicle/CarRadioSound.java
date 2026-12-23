package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.JukeboxSong;

/** The car radio's song, as loud as a jukebox and moving with the car, until the radio is switched off or on again. */
class CarRadioSound extends AbstractTickableSoundInstance {
    private final CarEntity car;
    private final long since;

    CarRadioSound(CarEntity car, JukeboxSong song) {
        super(song.soundEvent().value(), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.car = car;
        this.since = car.radioSince();
        this.volume = 4.0F;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        follow();
    }

    private void follow() {
        this.x = this.car.getX();
        this.y = this.car.getY() + 1;
        this.z = this.car.getZ();
    }

    @Override
    public void tick() {
        if (this.car.isRemoved() || this.car.radioSince() != this.since) {
            this.stop();
            return;
        }
        follow();
    }
}
