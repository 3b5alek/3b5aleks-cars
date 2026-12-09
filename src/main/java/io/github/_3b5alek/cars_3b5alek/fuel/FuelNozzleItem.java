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
import org.jspecify.annotations.Nullable;

/**
 * The station's nozzle, taken in hand (sneak and use the station with an empty hand). Use it on a car to fill
 * the car from the station. It belongs to its station and goes back there when you use it on the station, put
 * it away, drop it, or walk further than the hose reaches. Each game draws its hose (client/fuel/HoseRenderer).
 */
public class FuelNozzleItem extends Item {
    /** How far from the station the hose reaches, in blocks. */
    public static final double REACH = 7;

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
        if (!held || !there || far) {
            stack.setCount(0);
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
