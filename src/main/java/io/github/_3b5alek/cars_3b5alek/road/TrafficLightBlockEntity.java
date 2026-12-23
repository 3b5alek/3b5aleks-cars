package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** In a traffic light's base: its crossing's plan, the same in every light there, and whether redstone holds it. */
public class TrafficLightBlockEntity extends BlockEntity {
    /**
     * Lights no further apart than this, from one to the next, belong to one crossing. The corners of the widest
     * road, 32 blocks of plain asphalt, are about 36 apart. Too short would be worse than too long: lights that
     * do not know each other can both show green, while two crossings in one only change together.
     */
    public static final int LINK = 40;
    /** Nor may one stand more than this above the next: a bridge has lights of its own. */
    private static final int LINK_UP = 8;
    /** The most lights that are changed together. */
    private static final int MOST = 32;

    private TrafficPlan plan = TrafficPlan.DEFAULT;
    private boolean held;

    public TrafficLightBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRAFFIC_LIGHT.get(), pos, state);
    }

    public TrafficPlan plan() {
        return plan;
    }

    /** Whether a redstone signal holds it on red. */
    public boolean held() {
        return held;
    }

    /** The road this light is for: the arm reaches over it, so the road runs across the arm. */
    public static TrafficPlan.Road road(Direction facing) {
        return facing.getAxis() == Direction.Axis.Z ? TrafficPlan.Road.EAST_WEST : TrafficPlan.Road.NORTH_SOUTH;
    }

    public TrafficPlan.Road road() {
        return road(getBlockState().getValue(ColumnBlock.FACING));
    }

    void setPlan(TrafficPlan plan) {
        if (!plan.equals(this.plan)) {
            this.plan = plan;
            changed();
        }
    }

    void setHeld(boolean held) {
        if (held != this.held) {
            this.held = held;
            changed();
        }
    }

    /** Saves it and tells everyone near. */
    void changed() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * The lights of the crossing this one stands at: those near it, those near these, and so on. So it is the
     * same crossing whichever of its lights is asked. Nearest first, this one included.
     */
    public static List<TrafficLightBlockEntity> crossing(Level level, BlockPos base) {
        List<TrafficLightBlockEntity> found = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(base));
        while (!queue.isEmpty()) {
            for (TrafficLightBlockEntity light : near(level, queue.poll())) {
                if (!found.contains(light) && found.size() < MOST) {
                    found.add(light);
                    queue.add(light.getBlockPos());
                }
            }
        }
        found.sort(Comparator.comparingDouble(light -> light.getBlockPos().distSqr(base)));
        return found;
    }

    private static List<TrafficLightBlockEntity> near(Level level, BlockPos from) {
        List<TrafficLightBlockEntity> found = new ArrayList<>();
        for (int x = from.getX() - LINK >> 4; x <= from.getX() + LINK >> 4; x++) {
            for (int z = from.getZ() - LINK >> 4; z <= from.getZ() + LINK >> 4; z++) {
                if (level.hasChunk(x, z)) {
                    LevelChunk chunk = level.getChunk(x, z);
                    for (BlockEntity there : chunk.getBlockEntities().values()) {
                        BlockPos at = there.getBlockPos();
                        if (there instanceof TrafficLightBlockEntity light && !light.isRemoved()
                                && Math.abs(at.getY() - from.getY()) <= LINK_UP
                                && Math.hypot(at.getX() - from.getX(), at.getZ() - from.getZ()) <= LINK) {
                            found.add(light);
                        }
                    }
                }
            }
        }
        return found;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Mode", plan.mode().ordinal());
        output.putInt("NorthSouth", plan.northSouth());
        output.putInt("EastWest", plan.eastWest());
        output.putInt("Hand", plan.hand().ordinal());
        output.putLong("Start", plan.start());
        output.putInt("Clearing", plan.clearing().ordinal());
        output.putInt("First", plan.first().ordinal());
        output.putBoolean("Held", held);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        TrafficPlan usual = TrafficPlan.DEFAULT;
        plan = new TrafficPlan(TrafficPlan.Mode.values()[Math.clamp(input.getIntOr("Mode", 0), 0, 3)],
                input.getIntOr("NorthSouth", usual.northSouth()), input.getIntOr("EastWest", usual.eastWest()),
                road(input, "Hand"), input.getLongOr("Start", 0), road(input, "Clearing"), road(input, "First"));
        held = input.getBooleanOr("Held", false);
    }

    private static TrafficPlan.Road road(ValueInput input, String key) {
        return TrafficPlan.Road.values()[Math.clamp(input.getIntOr(key, 0), 0, 2)];
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * The game lists what it has to draw in a chunk section only when it builds that section. A light from before
     * lights had settings gets this block entity later, so the section is built again, or the seconds stay dark.
     */
    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        super.onDataPacket(connection, input);
        if (this.level != null && this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
