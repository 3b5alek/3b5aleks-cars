package io.github._3b5alek.cars_3b5alek.garage;

import com.mojang.serialization.Codec;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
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

    private final Assembly assembly = new Assembly();
    private final GarageParts slots = new GarageParts(this);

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
                .add(FLOOR_MIDDLE.yRot((float) -Math.toRadians(carYaw())));
    }

    /** Call after changing the Assembly: brings the slots up to date, then saves and shows it. */
    public void changed() {
        slots.refresh();
        sync();
    }

    /** Saves and shows the change. */
    void sync() {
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
