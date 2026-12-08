package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * The engine of one car: silent when nobody is in it, a low hum when standing, higher and louder
 * the faster it goes. A stand-in made from the game's rolling minecart sound.
 */
class CarEngineSound extends AbstractTickableSoundInstance {
    private final CarEntity car;

    CarEngineSound(CarEntity car) {
        super(SoundEvents.MINECART_RIDING, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.car = car;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0F;
        follow();
    }

    private void follow() {
        this.x = this.car.getX();
        this.y = this.car.getY();
        this.z = this.car.getZ();
    }

    @Override
    public boolean canPlaySound() {
        return !this.car.isSilent();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (this.car.isRemoved()) {
            this.stop();
            return;
        }
        follow();
        float speed = (float) Math.min(1.2, Math.hypot(this.car.getX() - this.car.xo, this.car.getZ() - this.car.zo));
        boolean running = this.car.getFirstPassenger() != null && this.car.level().tickRateManager().runsNormally();
        float wanted = running ? 0.18F + speed * 0.45F : 0.0F;
        this.volume = Mth.lerp(0.25F, this.volume, wanted);
        this.pitch = Mth.lerp(0.25F, this.pitch, 0.6F + speed * 1.1F);
    }
}
