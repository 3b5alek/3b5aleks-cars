package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.registry.ModSounds;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** A police car's siren, for as long as it is switched on and someone drives. */
class CarSirenSound extends AbstractTickableSoundInstance {
    private final CarEntity car;

    CarSirenSound(CarEntity car) {
        super(ModSounds.SIREN.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.car = car;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.8F;
        follow();
    }

    private void follow() {
        this.x = this.car.getX();
        this.y = this.car.getY() + 1;
        this.z = this.car.getZ();
    }

    @Override
    public void tick() {
        if (this.car.isRemoved() || !this.car.isWailing()) {
            this.stop();
            return;
        }
        follow();
    }
}
