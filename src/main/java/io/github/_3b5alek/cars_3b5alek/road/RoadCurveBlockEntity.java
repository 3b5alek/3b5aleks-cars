package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;

/** What one curved road block remembers: what to draw, and where the road runs. */
public class RoadCurveBlockEntity extends BlockEntity {
    /** Hands the shapes to the client's block model. See {@link RoadCurve.Cell#shapes()}. */
    public static final ModelProperty<int[]> SHAPES = new ModelProperty<>();

    private int[] shapes = new int[0];
    private int heading;
    private int offset;

    public RoadCurveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROAD_CURVE.get(), pos, state);
    }

    /** Direction of the road here, as a view angle in degrees. */
    public int heading() {
        return this.heading;
    }

    /** How far this block is to the right of the road's centre line, in 256ths of a block. */
    public int offset() {
        return this.offset;
    }

    /** Server side: remember the slice and send it to the players. */
    void set(RoadCurve.Cell cell) {
        this.shapes = cell.shapes();
        this.heading = cell.heading();
        this.offset = cell.offset();
        setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putIntArray("shapes", this.shapes);
        output.putInt("heading", this.heading);
        output.putInt("offset", this.offset);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.shapes = input.getIntArray("shapes").orElse(new int[0]);
        this.heading = input.getIntOr("heading", 0);
        this.offset = input.getIntOr("offset", 0);
        if (this.level != null && this.level.isClientSide()) {
            // New data arrived for a block already on screen: redraw it.
            requestModelDataUpdate();
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(SHAPES, this.shapes).build();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
