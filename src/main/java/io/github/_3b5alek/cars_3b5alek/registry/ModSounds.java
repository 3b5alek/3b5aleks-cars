package io.github._3b5alek.cars_3b5alek.registry;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarCategory;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's sounds, made by tools/make-sounds.py; their files are listed in sounds.json. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CarsMod.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE = sound("engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_SMALL = sound("engine_small");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_DIESEL = sound("engine_diesel");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_ELECTRIC = sound("engine_electric");
    public static final DeferredHolder<SoundEvent, SoundEvent> HORN = sound("horn");
    public static final DeferredHolder<SoundEvent, SoundEvent> HORN_BIKE = sound("horn_bike");
    public static final DeferredHolder<SoundEvent, SoundEvent> HORN_TRUCK = sound("horn_truck");
    public static final DeferredHolder<SoundEvent, SoundEvent> INDICATOR = sound("indicator");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRAY = sound("spray");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(CarsMod.MODID, name)));
    }

    private static boolean electric(CarBody body) {
        return body.id.startsWith("electric");
    }

    private static boolean big(CarBody body) {
        return body.category == CarCategory.TRUCK || body == CarBody.MONSTER;
    }

    /** The engine a body sounds like: a motorbike's, a big diesel, an electric hum or an ordinary car's. */
    public static Holder<SoundEvent> engine(CarBody body) {
        if (electric(body)) {
            return ENGINE_ELECTRIC;
        }
        return big(body) ? ENGINE_DIESEL : body.category == CarCategory.MOTORBIKE ? ENGINE_SMALL : ENGINE;
    }

    public static Holder<SoundEvent> horn(CarBody body) {
        return big(body) ? HORN_TRUCK : body.category == CarCategory.MOTORBIKE ? HORN_BIKE : HORN;
    }
}
