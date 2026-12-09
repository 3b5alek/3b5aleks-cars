package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.fluid.FluidNet;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.fluid.Tank;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

/**
 * Like BuildCraft's pump: it lowers a tube to a pool of oil or lava and draws one source block
 * every five seconds, but only when something connected can take the whole bucket (so a pump with
 * no pipe, or a full pipeline, leaves the pool alone), and not while a redstone signal is on. It
 * holds one bucket and pushes it out of its left, right and back faces; the pool does not refill.
 */
public class FluidPumpBlockEntity extends BlockEntity implements MenuProvider {
    private static final int TICKS_PER_BUCKET = 100;
    private static final int BUCKET = 1000;
    /** How far down the tube reaches, and how far around the pool it looks for a source. */
    private static final int DEPTH = 40;
    private static final int AROUND = 4;

    private final Tank tank = new Tank(BUCKET, fluid -> fluid.isSame(ModFluids.OIL.get()) || fluid.isSame(Fluids.LAVA),
            this::setChanged);
    private final ResourceHandler<FluidResource> out = tank.view(false, true);
    private boolean source;
    private boolean blocked;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> tank.amount();
                case 1 -> source ? 1 : 0;
                case 2 -> blocked ? 1 : 0;
                default -> tank.amount() == 0 ? 0 : tank.fluid().isSame(Fluids.LAVA) ? 2 : 1;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public FluidPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_PUMP.get(), pos, state);
    }

    public int amount() {
        return tank.amount();
    }

    public boolean hasSource() {
        return source;
    }

    /** Left, right and back of the front, where the pump shows its pipe stubs. */
    public @Nullable ResourceHandler<FluidResource> handler(@Nullable Direction side) {
        if (side == null || side.getAxis().isVertical()) {
            return null;
        }
        Direction front = getBlockState().getValue(MachineBlock.FACING);
        return side == front ? null : out;
    }

    void tick(Level level, BlockPos pos) {
        long time = level.getGameTime();
        blocked = level.hasNeighborSignal(pos);
        if (tank.amount() == 0 && time % TICKS_PER_BUCKET == 0 && !level.hasNeighborSignal(pos)) {
            BlockPos found = findSource(level, pos);
            source = found != null;
            if (found != null) {
                Fluid taken = level.getFluidState(found).getType();
                Fluid kind = taken.isSame(Fluids.LAVA) ? Fluids.LAVA : ModFluids.OIL.get();
                if (flow(level, pos, kind, BUCKET, true) >= BUCKET) {
                    level.setBlock(found, Blocks.AIR.defaultBlockState(), 3);
                    tank.add(kind, BUCKET);
                }
            }
        }
        if (tank.amount() > 0 && time % 4 == 0) {
            int moved = flow(level, pos, tank.fluid(), Math.min(tank.amount(), 400), false);
            if (moved > 0) {
                tank.remove(moved);
            }
        }
    }

    /** Pushes out of the three faces; with simulate, only says how much would be taken. */
    private int flow(Level level, BlockPos pos, Fluid fluid, int amount, boolean simulate) {
        Direction front = getBlockState().getValue(MachineBlock.FACING);
        int moved = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (side != front && moved < amount) {
                moved += FluidNet.push(level, pos, side, fluid, amount - moved, simulate);
            }
        }
        return moved;
    }

    private static boolean isPool(FluidState state) {
        return state.getType().isSame(ModFluids.OIL.get()) || state.getType().isSame(Fluids.LAVA);
    }

    /** Down the tube to the pool, then the nearest source block around the spot where it enters. */
    private static @Nullable BlockPos findSource(Level level, BlockPos pump) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = 1; dy <= DEPTH; dy++) {
            at.set(pump.getX(), pump.getY() - dy, pump.getZ());
            BlockState state = level.getBlockState(at);
            if (isPool(state.getFluidState())) {
                return nearestSource(level, at.immutable());
            }
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                return null;
            }
        }
        return null;
    }

    private static @Nullable BlockPos nearestSource(Level level, BlockPos entry) {
        BlockPos best = null;
        double closest = Double.MAX_VALUE;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y >= -3; y--) {
            for (int x = -AROUND; x <= AROUND; x++) {
                for (int z = -AROUND; z <= AROUND; z++) {
                    at.set(entry.getX() + x, entry.getY() + y, entry.getZ() + z);
                    FluidState state = level.getFluidState(at);
                    if (state.isSource() && isPool(state)) {
                        double distance = at.distSqr(entry);
                        if (distance < closest) {
                            closest = distance;
                            best = at.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.serialize(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tank.deserialize(input);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block." + CarsMod.MODID + ".fluid_pump");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FluidPumpMenu(id, data, user -> !isRemoved() && user.distanceToSqr(
                worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) < 64);
    }
}
