package io.github._3b5alek.cars_3b5alek.garage;

import com.mojang.serialization.Codec;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Remembers the car being built on the holder beside one workbench. */
public class GarageBlockEntity extends BlockEntity {
    /** From the bench block's middle to the middle of the floor, along the car-facing axes. */
    private static final Vec3 FLOOR_MIDDLE = new Vec3(2, 0, -1);
    private static final Vec3 LARGE_FLOOR_MIDDLE = new Vec3(3, 0, -1);

    private final Assembly assembly = new Assembly();
    private final GarageParts slots = new GarageParts(this);
    /** The held car's fuel and plate. A car built from loose parts starts with an empty tank. */
    private CarExtras extras = new CarExtras(0, "");

    public CarExtras extras() {
        return extras;
    }

    public void setExtras(CarExtras extras) {
        this.extras = extras;
        sync();
    }

    /** Puts a whole car on the empty holder as its parts. */
    public void hold(CarBuild build, CarExtras with) {
        assembly.takeApart(build);
        extras = with;
        changed();
    }

    public GarageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GARAGE.get(), pos, state);
    }

    public Assembly assembly() {
        return assembly;
    }

    /** The same parts as inventory slots, for the screen. */
    public GarageParts parts() {
        return slots;
    }

    /** The way a car on the holder points. The floor lies on the side the bench faces. */
    public float carYaw() {
        return this.getBlockState().getValue(GarageBenchBlock.FACING).toYRot() + 90.0F;
    }

    /** Where a finished car appears. */
    public Vec3 carPosition() {
        return Vec3.atBottomCenterOf(this.getBlockPos())
                .add((large() ? LARGE_FLOOR_MIDDLE : FLOOR_MIDDLE).yRot((float) -Math.toRadians(carYaw())));
    }

    public boolean large() {
        return this.getBlockState().getBlock() instanceof GarageBenchBlock bench && bench.large;
    }

    /** Whether a body fits on this floor. Lengths and widths are in sixteenths of a block. */
    public boolean takes(CarBody body) {
        return large() || body.length <= 90 && body.width <= 40;
    }

    /** Call after changing the Assembly: brings the slots up to date, then saves and shows it. */
    public void changed() {
        slots.refresh();
        sync();
    }

    /** Saves and shows the change. */
    void sync() {
        // Fuel stays in the tank; a plate stays with the frame.
        if (assembly.count(CarPartKind.Slot.TANK) == 0) {
            extras = extras.withFuel(0);
        }
        if (assembly.isEmpty()) {
            extras = extras.withPlate("");
        }
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        var list = output.list("Parts", Codec.STRING);
        assembly.parts().forEach(part -> list.add(part.id()));
        output.putInt("Fuel", extras.fuel());
        output.putString("Plate", extras.plate());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        assembly.clear();
        for (String id : input.listOrEmpty("Parts", Codec.STRING)) {
            for (CarPartKind part : CarPartKind.values()) {
                if (part.id().equals(id)) {
                    assembly.put(part);
                }
            }
        }
        slots.refresh();
        // A save from before fuel existed counts as a full tank, as cars on the road do.
        extras = new CarExtras(input.getIntOr("Fuel", CarExtras.FULL), input.getStringOr("Plate", ""));
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    /** Breaking the bench gives the parts back. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null) {
            for (CarPartKind part : assembly.parts()) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(),
                        new ItemStack(ModItems.part(part)));
            }
            assembly.clear();
            slots.refresh();
        }
    }
}
