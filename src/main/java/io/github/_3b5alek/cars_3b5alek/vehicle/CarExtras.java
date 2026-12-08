package io.github._3b5alek.cars_3b5alek.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a car carries besides its parts. It goes with the car everywhere: on the road, as an item
 * and on the garage holder.
 *
 * @param fuel what is in the tank, in the units of car_stats; {@link #FULL} means as much as fits,
 *             which is what cars from before there was fuel have
 * @param plate the name on the number plate, or empty for none
 */
public record CarExtras(int fuel, String plate) {
    public static final int FULL = -1;
    public static final int PLATE_LENGTH = 10;
    public static final CarExtras NEW = new CarExtras(FULL, "");

    public static final Codec<CarExtras> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("fuel", FULL).forGetter(CarExtras::fuel),
            Codec.STRING.optionalFieldOf("plate", "").forGetter(CarExtras::plate)
    ).apply(i, CarExtras::new));

    public static final StreamCodec<ByteBuf, CarExtras> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CarExtras::fuel, ByteBufCodecs.STRING_UTF8, CarExtras::plate, CarExtras::new);

    public CarExtras {
        fuel = Math.max(FULL, fuel);
        plate = clean(plate);
    }

    /** No formatting codes or control characters, and short enough to fit on a plate. */
    public static String clean(String text) {
        StringBuilder kept = new StringBuilder();
        for (int i = 0; i < text.length() && kept.length() < PLATE_LENGTH; i++) {
            char c = text.charAt(i);
            if (c >= ' ' && c != '§' && c != 127) {
                kept.append(c);
            }
        }
        return kept.toString().strip();
    }

    public CarExtras withPlate(String text) {
        return new CarExtras(fuel, text);
    }

    public CarExtras withFuel(int amount) {
        return new CarExtras(amount, plate);
    }
}
