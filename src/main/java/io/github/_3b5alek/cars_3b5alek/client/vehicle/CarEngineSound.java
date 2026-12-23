package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import io.github._3b5alek.cars_3b5alek.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * The engine of one car: silent when nobody is in it, a low idle when standing, higher and louder
 * the faster it goes. It also drops a little at each gear change.
 * Each kind of vehicle has its own sound (see ModSounds.engine).
 */
class CarEngineSound extends AbstractTickableSoundInstance {
    private final CarEntity car;
    private final Holder<SoundEvent> sound;
    /** Started by this one, which every car has, once its siren is on. */
    private @org.jspecify.annotations.Nullable CarSirenSound siren;
    /** Blocks a tick at which the sound is highest: about the best supercar's top speed. */
    private static final float TOP = 3.0F;
    /** How much speed each gear covers before the next. */
    private static final float GEAR = 0.6F;

    CarEngineSound(CarEntity car) {
        this(car, ModSounds.engine(car.getBuild().body()));
    }

    private CarEngineSound(CarEntity car, Holder<SoundEvent> sound) {
        super(sound.value(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.sound = sound;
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
        // The game goes on ticking a stopped sound for a second; it must not start its successor again.
        if (this.isStopped()) {
            return;
        }
        if (this.car.isRemoved()) {
            this.stop();
            return;
        }
        // A car can show up before its body is known; once it is, a motorbike or a truck gets its own sound.
        if (!ModSounds.engine(this.car.getBuild().body()).equals(this.sound)) {
            this.stop();
            // Queued, not played: the sound engine is going through its list of sounds right now.
            Minecraft.getInstance().getSoundManager().queueTickingSound(new CarEngineSound(this.car));
            return;
        }
        if (this.car.isWailing() && (this.siren == null || this.siren.isStopped())) {
            this.siren = new CarSirenSound(this.car);
            Minecraft.getInstance().getSoundManager().queueTickingSound(this.siren);
        }
        follow();
        float speed = (float) Math.min(TOP, Math.hypot(this.car.getX() - this.car.xo, this.car.getZ() - this.car.zo));
        boolean running = this.car.getDriver() != null && this.car.level().tickRateManager().runsNormally();
        float wanted = running ? 0.22F + speed / TOP * 0.6F : 0.0F;
        float high = (float) Math.sqrt(speed / TOP);
        // Within each gear the note climbs, then falls back a little as the next gear takes over.
        float inGear = speed < GEAR * 4 ? speed % GEAR / GEAR : 1.0F;
        float pitch = 0.6F + 1.05F * high + 0.25F * inGear;
        this.volume = Mth.lerp(0.25F, this.volume, wanted);
        this.pitch = Mth.clamp(Mth.lerp(0.3F, this.pitch, pitch), 0.5F, 2.0F);
    }
}
