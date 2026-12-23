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
 * @param paint the paint shop's colour: 0 for the factory paint, otherwise a dye's number + 1
 * @param lock which keys fit, and whether it is locked
 */
public record CarExtras(int fuel, String plate, int paint, CarLock lock) {
    public static final int FULL = -1;
    public static final int PLATE_LENGTH = 10;
    public static final CarExtras NEW = new CarExtras(FULL, "", 0);
    /** Factory paint and the 16 dye colours. */
    public static final int PAINTS = 17;

    public static final Codec<CarExtras> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("fuel", FULL).forGetter(CarExtras::fuel),
            Codec.STRING.optionalFieldOf("plate", "").forGetter(CarExtras::plate),
            Codec.INT.optionalFieldOf("paint", 0).forGetter(CarExtras::paint),
            CarLock.CODEC.optionalFieldOf("lock", CarLock.NONE).forGetter(CarExtras::lock)
    ).apply(i, CarExtras::new));

    public static final StreamCodec<ByteBuf, CarExtras> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CarExtras::fuel, ByteBufCodecs.STRING_UTF8, CarExtras::plate,
            ByteBufCodecs.VAR_INT, CarExtras::paint, CarLock.STREAM_CODEC, CarExtras::lock, CarExtras::new);

    /** With no lock fitted. */
    public CarExtras(int fuel, String plate, int paint) {
        this(fuel, plate, paint, CarLock.NONE);
    }

    public CarExtras {
        fuel = Math.max(FULL, fuel);
        plate = clean(plate);
        paint = cleanPaint(paint);
    }

    public static int cleanPaint(int paint) {
        return paint >= 0 && paint < PAINTS ? paint : 0;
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
        return new CarExtras(fuel, text, paint, lock);
    }

    public CarExtras withFuel(int amount) {
        return new CarExtras(amount, plate, paint, lock);
    }

    public CarExtras withPaint(int colour) {
        return new CarExtras(fuel, plate, colour, lock);
    }

    public CarExtras withLock(CarLock other) {
        return new CarExtras(fuel, plate, paint, other);
    }
}
