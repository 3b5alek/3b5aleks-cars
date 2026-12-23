package io.github._3b5alek.cars_3b5alek.money;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;

/**
 * Something to do for coins: bring some of an item to a dealer desk, or that many buckets of fuel to a station.
 *
 * @param day the day it was offered, and {@code number} which of that day's offers it was
 * @param station for fuel, a pump of the station it goes to
 * @param delivered millibuckets of fuel already unloaded there
 */
public record Job(long day, int number, Item item, int count, int pay, Optional<BlockPos> station, int delivered) {
    public static final Codec<Job> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("day").forGetter(Job::day), Codec.INT.fieldOf("number").forGetter(Job::number),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Job::item),
            Codec.INT.fieldOf("count").forGetter(Job::count), Codec.INT.fieldOf("pay").forGetter(Job::pay),
            BlockPos.CODEC.optionalFieldOf("station").forGetter(Job::station),
            Codec.INT.optionalFieldOf("delivered", 0).forGetter(Job::delivered)).apply(i, Job::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Job> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, Job::day, ByteBufCodecs.VAR_INT, Job::number,
            ByteBufCodecs.registry(Registries.ITEM), Job::item, ByteBufCodecs.VAR_INT, Job::count,
            ByteBufCodecs.VAR_INT, Job::pay, ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Job::station,
            ByteBufCodecs.VAR_INT, Job::delivered, Job::new);

    public boolean isFuel() {
        return station.isPresent();
    }

    /** Whole buckets unloaded so far. */
    public int buckets() {
        return Math.clamp(delivered / 1000, 0, count);
    }

    Job withDelivered(int amount) {
        return new Job(day, number, item, count, pay, station, amount);
    }
}
