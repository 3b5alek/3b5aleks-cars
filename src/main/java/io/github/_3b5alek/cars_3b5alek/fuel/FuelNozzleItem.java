package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The station's nozzle, taken in hand (sneak and use the station with an empty hand). Use it on a car to fill
 * the car from the station. It belongs to its station and goes back there when you use it on the station, put
 * it away, drop it, or walk further than the hose reaches. Each game draws its hose (client/fuel/HoseRenderer).
 */
public class FuelNozzleItem extends Item {
    /** How far from the station the hose reaches, in blocks. */
    public static final double REACH = 7;
    /** A car being filled must stay this close to the one filling it, in blocks. */
    private static final double CAR_REACH = 5;
    /** Ticks to fill a whole tank from empty. */
    private static final int FILL_TICKS = 120;
    /** Who is filling which car (entity id). Only the server's; filling stops if the game is left. */
    private static final Map<UUID, Integer> FILLING = new HashMap<>();

    /** Starts filling this car, or stops if it was already being filled. Returns true if it started. */
    static boolean toggleFilling(Player player, Entity car) {
        Integer was = FILLING.remove(player.getUUID());
        if (was != null && was == car.getId()) {
            return false;
        }
        FILLING.put(player.getUUID(), car.getId());
        return true;
    }

    /** One tick of filling, while the nozzle is in hand. */
    private static void fill(ServerLevel level, Player player, BlockPos station) {
        Integer id = FILLING.get(player.getUUID());
        if (id == null) {
            return;
        }
        Entity found = level.getEntity(id);
        if (!(found instanceof Fueled car) || found.isRemoved() || found.distanceTo(player) > CAR_REACH
                || !(level.getBlockEntity(station) instanceof FuelStationBlockEntity tank)) {
            FILLING.remove(player.getUUID());
            return;
        }
        int step = Math.max(1, (car.fuelCapacity() + FILL_TICKS - 1) / FILL_TICKS);
        int used = car.addFuel(Math.min(step, tank.stored()));
        if (used > 0) {
            // The station counts in whole units; a part unit is rounded up.
            tank.take(used + 11);
        }
        long time = level.getGameTime();
        if (used == 0) {
            FILLING.remove(player.getUUID());
            level.playSound(null, found.blockPosition(), tank.stored() > 0 ? SoundEvents.BUCKET_FILL : SoundEvents.DISPENSER_FAIL,
                    SoundSource.PLAYERS, 0.6F, 1.1F);
            player.sendOverlayMessage(tank.stored() > 0
                    ? Component.translatable("station." + CarsMod.MODID + ".filled", car.getFuelPercent(), tank.minutes())
                    : Component.translatable("station." + CarsMod.MODID + ".empty"));
        } else if (time % 10 == 0) {
            level.playSound(null, found.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.25F, 1.4F);
            player.sendOverlayMessage(Component.translatable("station." + CarsMod.MODID + ".filling", car.getFuelPercent()));
        }
    }

    public FuelNozzleItem(Properties properties) {
        super(properties);
    }

    public static ItemStack forStation(BlockPos station) {
        ItemStack stack = new ItemStack(ModItems.FUEL_NOZZLE.get());
        stack.set(ModDataComponents.NOZZLE_STATION.get(), station.immutable());
        return stack;
    }

    public static @Nullable BlockPos station(ItemStack stack) {
        return stack.get(ModDataComponents.NOZZLE_STATION.get());
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        BlockPos station = station(stack);
        boolean held = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
        boolean there = station != null && level.getBlockEntity(station) instanceof FuelStationBlockEntity;
        boolean far = station == null || owner.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(station)) > REACH * REACH;
        if (held && there && !far && owner instanceof Player player) {
            fill(level, player, station);
        }
        if (!held || !there || far) {
            stack.setCount(0);
            FILLING.remove(owner.getUUID());
            level.playSound(null, owner.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.6F, 1.2F);
            if (owner instanceof Player player && held) {
                player.sendOverlayMessage(Component.translatable("station." + CarsMod.MODID + ".nozzle_back"));
            }
        }
    }

    /** Dropped, it springs back to the station. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        entity.discard();
        return true;
    }
}
