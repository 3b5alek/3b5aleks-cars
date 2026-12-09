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
    /** Most pool blocks looked at, and how far from the tube. */
    private static final int MOST_POOL = 8192;
    private static final int REACH = 64;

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

    /** Down the tube to the pool, then the source in the whole connected pool that the pump takes next. */
    private static @Nullable BlockPos findSource(Level level, BlockPos pump) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = 1; dy <= DEPTH; dy++) {
            at.set(pump.getX(), pump.getY() - dy, pump.getZ());
            BlockState state = level.getBlockState(at);
            if (isPool(state.getFluidState())) {
                return poolSource(level, at.immutable(), state.getFluidState().getType());
            }
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                return null;
            }
        }
        return null;
    }

    /**
     * Follows every block of the same fluid connected to where the tube enters, however deep or
     * wide the pool is (up to {@link #MOST_POOL} blocks and {@link #REACH} blocks away), and picks the
     * highest source, the furthest one on that layer: like BuildCraft, the pool is drained from the top
     * and from its edges, so it never leaves holes that refill from flowing fluid.
     */
    private static @Nullable BlockPos poolSource(Level level, BlockPos entry, Fluid kind) {
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        queue.add(entry);
        seen.add(entry);
        BlockPos best = null;
        double bestDistance = -1;
        while (!queue.isEmpty() && seen.size() < MOST_POOL) {
            BlockPos here = queue.poll();
            FluidState state = level.getFluidState(here);
            if (state.isSource()) {
                double distance = here.distSqr(entry);
                if (best == null || here.getY() > best.getY()
                        || here.getY() == best.getY() && distance > bestDistance) {
                    best = here;
                    bestDistance = distance;
                }
            }
            for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                BlockPos next = here.relative(side);
                if (Math.abs(next.getX() - entry.getX()) > REACH || Math.abs(next.getZ() - entry.getZ()) > REACH
                        || Math.abs(next.getY() - entry.getY()) > REACH || !level.isLoaded(next)) {
                    continue;
                }
                if (!seen.contains(next) && level.getFluidState(next).getType().isSame(kind)) {
                    seen.add(next);
                    queue.add(next);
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
