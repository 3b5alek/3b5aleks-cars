package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps a placed sign's design, takes it from the item, and gives it back to the dropped item. */
public class RoadSignBlockEntity extends BlockEntity {
    private SignDesign design = SignDesign.DEFAULT;

    public RoadSignBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROAD_SIGN.get(), pos, state);
    }

    public SignDesign design() {
        return design;
    }

    public void setDesign(SignDesign design) {
        this.design = design.clean();
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Design", SignDesign.CODEC, design);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        design = input.read("Design", SignDesign.CODEC).orElse(SignDesign.DEFAULT);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        design = components.getOrDefault(ModDataComponents.SIGN_DESIGN.get(), SignDesign.DEFAULT).clean();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModDataComponents.SIGN_DESIGN.get(), design);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
