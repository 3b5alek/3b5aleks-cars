package io.github._3b5alek.cars_3b5alek.gate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarKeyItem;
import io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Whom a garage door or barrier opens for, and how it notices them coming.
 *
 * @param owner who placed it: only they can add a key
 * @param keys the locks of the car keys it knows (see CarLock)
 */
public record GateAccess(Optional<UUID> owner, List<Long> keys) {
    public static final GateAccess NOBODY = new GateAccess(Optional.empty(), List.of());
    private static final int MOST_KEYS = 16;
    /** The furthest a gate looks for someone driving up to it, in blocks. */
    private static final double FURTHEST = 128;

    public static final Codec<GateAccess> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(GateAccess::owner),
            Codec.LONG.listOf().optionalFieldOf("keys", List.of()).forGetter(GateAccess::keys)
    ).apply(i, GateAccess::new));

    public GateAccess {
        keys = List.copyOf(keys);
    }

    static GateAccess of(Player player) {
        return new GateAccess(Optional.of(player.getUUID()), List.of());
    }

    static Component text(String key, Object... args) {
        return Component.translatable("gate." + CarsMod.MODID + "." + key, args);
    }

    public boolean isOwner(Player player) {
        return owner.isPresent() && owner.get().equals(player.getUUID());
    }

    public boolean opensFor(Player player) {
        return keys.stream().anyMatch(key -> CarKeyItem.carries(player, key));
    }

    /** What it knows after this player used this key on it. Tells them what happened. */
    GateAccess pair(Player player, ItemStack key) {
        long lock = CarKeyItem.lockOf(key);
        // One set by a command has no owner yet: whoever brings the first key becomes it.
        boolean allowed = owner.isEmpty() || isOwner(player);
        String answer = !allowed ? "not_yours" : lock == 0 ? "blank_key" : keys.contains(lock) ? "known_key"
                : keys.size() >= MOST_KEYS ? "too_many_keys" : "paired";
        player.sendOverlayMessage(text(answer));
        if (!answer.equals("paired")) {
            return this;
        }
        List<Long> more = new ArrayList<>(keys);
        more.add(lock);
        return new GateAccess(Optional.of(owner.orElse(player.getUUID())), more);
    }

    /**
     * Whether this player is close to the opening, or will reach it within {@code ticks} the way they are
     * going. The fastest car covers over four blocks a tick, so a fixed distance would open too late for it.
     */
    static boolean coming(Player player, AABB opening, double near, int ticks) {
        Entity whole = player.getRootVehicle();
        Vec3 at = whole.position();
        return !player.isSpectator() && player.isAlive() && (opening.inflate(near, 3, near).contains(at)
                || crosses(at, whole.getDeltaMovement().scale(ticks), opening.inflate(1, 6, 1)));
    }

    /** Whether going {@code way} from {@code at} leads through the opening. */
    static boolean crosses(Vec3 at, Vec3 way, AABB opening) {
        double length = way.horizontalDistance();
        if (length < 0.5) {
            return false;
        }
        double scale = Math.min(1, FURTHEST / length);
        return opening.contains(at) || opening.clip(at, at.add(way.x * scale, 0, way.z * scale)).isPresent();
    }

    /** Whether anyone, or any part of a car or trailer, is in the opening: then it must not close. */
    static boolean occupied(Level level, AABB opening) {
        if (!level.getEntitiesOfClass(LivingEntity.class, opening, Entity::isAlive).isEmpty()) {
            return true;
        }
        // Longer than their own box, which is only the middle.
        AABB around = opening.inflate(8, 2, 8);
        for (CarEntity car : level.getEntitiesOfClass(CarEntity.class, around)) {
            if (CarEntity.boxes(car.getBuild(), car.position(), car.getYRot()).stream().anyMatch(opening::intersects)) {
                return true;
            }
        }
        for (TankTrailerEntity trailer : level.getEntitiesOfClass(TankTrailerEntity.class, around)) {
            for (PartEntity<?> part : trailer.getParts()) {
                if (opening.intersects(part.getBoundingBox())) {
                    return true;
                }
            }
        }
        return false;
    }
}
