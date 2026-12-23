package io.github._3b5alek.cars_3b5alek.garage;

import com.mojang.serialization.Codec;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import io.github._3b5alek.cars_3b5alek.vehicle.CarLock;
import io.github._3b5alek.cars_3b5alek.vehicle.RetiredVehicle;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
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
    private final Assembly assembly = new Assembly();
    private final GarageParts slots = new GarageParts(this);
    /** The held car's fuel, plate, paint and lock. A car built from loose parts starts with an empty tank. */
    private CarExtras extras = new CarExtras(0, "", 0);

    public CarExtras extras() {
        return extras;
    }

    /** The wheels in the slot say how worn they are. */
    void setWear(int wear) {
        extras = extras.withWear(wear);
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

    /** A part from the holder as an item. Wheels keep their wear, so taking them off and on does not renew them. */
    ItemStack stackOf(CarPartKind part, int count) {
        ItemStack stack = new ItemStack(ModItems.part(part), count);
        if (part.slot == CarPartKind.Slot.WHEEL && extras.wear() > 0) {
            stack.set(ModDataComponents.TYRE_WEAR.get(), extras.wear());
        }
        return stack;
    }

    /** The same parts as inventory slots, for the screen. */
    public GarageParts parts() {
        return slots;
    }

    /** The way a car on the holder points. The floor lies on the side the bench faces. */
    public float carYaw() {
        return BenchBlock.carYaw(this.getBlockState());
    }

    /** Where a finished car appears. */
    public Vec3 carPosition() {
        return BenchBlock.floorMiddle(this.getBlockPos(), this.getBlockState());
    }

    /** Whether a body fits on this floor. Lengths and widths are in sixteenths of a block. */
    public boolean takes(CarBody body) {
        return body.length <= 94 && body.width <= 48;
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
        if (assembly.count(CarPartKind.Slot.WHEEL) == 0) {
            extras = extras.withWear(0);
        }
        if (assembly.isEmpty()) {
            extras = extras.withPlate("").withPaint(0).withLock(CarLock.NONE);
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
        output.putInt("Paint", extras.paint());
        output.putInt("TyreWear", extras.wear());
        if (extras.lock().id() != 0) {
            output.store("Lock", CarLock.CODEC, extras.lock());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        assembly.clear();
        for (String id : input.listOrEmpty("Parts", Codec.STRING)) {
            for (CarPartKind part : CarPartKind.values()) {
                if (part.id().equals(RetiredVehicle.renamed(id))) {
                    assembly.put(part);
                }
            }
        }
        // A save from before fuel existed counts as a full tank, as cars on the road do.
        extras = new CarExtras(input.getIntOr("Fuel", CarExtras.FULL), input.getStringOr("Plate", ""),
                input.getIntOr("Paint", 0), input.read("Lock", CarLock.CODEC).orElse(CarLock.NONE),
                input.getIntOr("TyreWear", 0));
        slots.refresh();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    /** Breaking the bench gives the parts back, or the whole car if it is locked. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null && extras.lock().locked() && assembly.missing().isEmpty()) {
            // Blown up or broken in creative: a locked car comes off whole, still locked.
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), CarItem.stack(assembly.build(), extras));
            assembly.clear();
        }
        if (this.level != null) {
            for (CarPartKind part : assembly.parts()) {
                Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(),
                        stackOf(part, 1));
            }
            assembly.clear();
            slots.refresh();
        }
    }
}
