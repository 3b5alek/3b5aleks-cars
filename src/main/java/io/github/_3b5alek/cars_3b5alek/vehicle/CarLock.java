package io.github._3b5alek.cars_3b5alek.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * A car's lock. It goes with the car as an item and through the garage, until the car is taken apart.
 *
 * @param id which keys fit: a key carries the same number; 0 for a car nobody has fitted a key to
 * @param locked only players carrying a fitting key can use or hurt the car
 * @param owner who fitted the first key, and so may cut a new one after losing it
 */
public record CarLock(long id, boolean locked, Optional<UUID> owner) {
    public static final CarLock NONE = new CarLock(0, false, Optional.empty());

    public static final Codec<CarLock> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.optionalFieldOf("id", 0L).forGetter(CarLock::id),
            Codec.BOOL.optionalFieldOf("locked", false).forGetter(CarLock::locked),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(CarLock::owner)
    ).apply(i, CarLock::new));

    public static final StreamCodec<ByteBuf, CarLock> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.LONG, CarLock::id, ByteBufCodecs.BOOL, CarLock::locked,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), CarLock::owner, CarLock::new);

    /** Whether the lock keeps this player out. */
    public boolean stops(Player player) {
        return locked && id != 0 && !CarKeyItem.carries(player, id);
    }
}
