package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.fluid.FluidNet;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.fluid.Tank;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

/**
 * Every tank block has a small tank of its own. When blocks form a box the first one (lowest, then
 * smallest coordinates) becomes the controller and holds all the fuel in one big tank; the others
 * point to it. Break a block and its share of the fuel goes with it.
 */
public class StorageTankBlockEntity extends BlockEntity {
    private static final int PER_BLOCK = 8000;
    private static final int MOST_BLOCKS = 5 * 5 * 16;
    private static final int MOST_WIDE = 5;

    /** Fuel or oil, one at a time. */
    private final Tank tank = new Tank(PER_BLOCK, f -> f.isSame(ModFluids.FUEL.get()) || f.isSame(ModFluids.OIL.get()),
            this::setChanged);
    private BlockPos controller;
    private int blocks = 1;
    private boolean complete;

    public StorageTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_TANK.get(), pos, state);
        this.controller = pos;
    }

    public boolean isComplete() {
        return complete;
    }

    private @Nullable StorageTankBlockEntity head() {
        return level != null && level.getBlockEntity(controller) instanceof StorageTankBlockEntity head ? head : null;
    }

    public int groupAmount() {
        StorageTankBlockEntity head = head();
        return head == null ? 0 : head.tank.amount();
    }

    /** The block that holds the whole tank's fuel, the same for every block of one tank. */
    public BlockPos controllerPos() {
        return controller;
    }

    public int groupCapacity() {
        return blocks * PER_BLOCK;
    }

    /** What the whole tank holds; fuel when empty. */
    public net.minecraft.world.level.material.Fluid groupFluid() {
        StorageTankBlockEntity head = head();
        return head == null || head.tank.amount() == 0 ? ModFluids.FUEL.get() : head.tank.fluid();
    }

    /** Pours a whole bucket in; false when it does not fit or is the other fluid. */
    public boolean pourBucket(net.minecraft.world.level.material.Fluid fluid) {
        StorageTankBlockEntity head = complete ? head() : null;
        if (head == null || head.tank.capacity() - head.tank.amount() < 1000
                || head.tank.amount() > 0 && !head.tank.fluid().isSame(fluid)) {
            return false;
        }
        return head.tank.add(fluid, 1000) == 1000;
    }

    /** Takes a whole bucket out; returns its fluid, or null when less than a bucket is left. */
    public net.minecraft.world.level.material.@org.jspecify.annotations.Nullable Fluid takeBucket() {
        StorageTankBlockEntity head = complete ? head() : null;
        if (head == null || head.tank.amount() < 1000) {
            return null;
        }
        net.minecraft.world.level.material.Fluid fluid = head.tank.fluid();
        head.tank.remove(1000);
        return fluid;
    }

    /** The numbers the screen shows, read live from the tank. */
    public net.minecraft.world.inventory.ContainerData screenData() {
        return new net.minecraft.world.inventory.ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> groupAmount() / 100;
                    case 1 -> (complete ? groupCapacity() : PER_BLOCK) / 100;
                    case 2 -> groupAmount() == 0 ? 0 : groupFluid().isSame(ModFluids.OIL.get()) ? 2 : 1;
                    default -> complete ? 1 : 0;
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
    }

    /** The door a pipe uses: only on the valve's own face, and only when the tank is complete. */
    public @Nullable ResourceHandler<FluidResource> handler(@Nullable Direction side) {
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof TankValveBlock) || side != state.getValue(TankValveBlock.FACING) || !complete) {
            return null;
        }
        StorageTankBlockEntity head = head();
        if (head == null) {
            return null;
        }
        // Always both ways: whatever pushes fuel or oil in (pumps, refineries, an arm emptying a trailer) fills
        // the tank, and the tank gives to whatever takes it (stations, refineries, an arm filling a trailer).
        return new Tank.View(head.tank, true, true) {
            @Override
            public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
                int taken = super.insert(index, resource, amount, transaction);
                if (taken > 0) {
                    showWay(false);
                }
                return taken;
            }
        };
    }

    /** A valve gives out by itself; after finding nothing to give to it waits a little before looking again. */
    private long idleUntil;

    /** Placed by the world itself, which tells no block about its neighbours: the first tick joins the tank up. */
    private boolean fresh;

    /** For a tank block that is part of a generated building: what it starts with. */
    public void generated(net.minecraft.world.level.material.Fluid fluid, int amount) {
        tank.fill(fluid, amount);
        fresh = true;
    }

    void tick(Level level, BlockPos pos) {
        if (fresh && level instanceof ServerLevel server) {
            refresh(server, pos);
        }
        BlockState state = getBlockState();
        long time = level.getGameTime();
        if (state.getBlock() instanceof TankValveBlock && complete && time % 5 == 0 && time >= idleUntil) {
            StorageTankBlockEntity head = head();
            if (head != null && head.tank.amount() > 0) {
                int moved = FluidNet.push(level, pos, state.getValue(TankValveBlock.FACING), head.tank.fluid(),
                        Math.min(head.tank.amount(), 500), false,
                        to -> !(level.getBlockEntity(to) instanceof StorageTankBlockEntity));
                if (moved > 0) {
                    head.tank.remove(moved);
                    showWay(true);
                } else {
                    idleUntil = time + 40;
                }
            }
        }
    }

    /** The valve's colour shows the way fluid last went: gold out, blue in. */
    private void showWay(boolean out) {
        BlockState state = getBlockState();
        if (level != null && !level.isClientSide() && state.getBlock() instanceof TankValveBlock
                && state.getValue(TankValveBlock.OUTPUT) != out) {
            level.setBlock(worldPosition, state.setValue(TankValveBlock.OUTPUT, out), 2);
        }
        idleUntil = 0;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        // Its share of the fuel goes: the controller keeps the rest, or hands it to a neighbour.
        if (complete && blocks > 1 && level != null && !level.isClientSide()) {
            StorageTankBlockEntity head = head();
            if (head != null) {
                net.minecraft.world.level.material.Fluid fluid = head.tank.fluid();
                int keep = (int) ((long) head.tank.amount() * (blocks - 1) / blocks);
                if (head == this) {
                    for (Direction side : Direction.values()) {
                        if (level.getBlockEntity(pos.relative(side)) instanceof StorageTankBlockEntity other) {
                            other.tank.fill(fluid, keep);
                            break;
                        }
                    }
                    tank.fill(ModFluids.FUEL.get(), 0);
                } else {
                    head.tank.fill(fluid, keep);
                }
            }
        }
    }

    /** Looks again at the group around pos (after a block was placed). */
    static void refresh(ServerLevel level, BlockPos pos) {
        List<BlockPos> group = flood(level, pos);
        if (group.isEmpty()) {
            return;
        }
        int total = 0;
        // One fluid per tank: when pieces holding different fluids join, the first one found wins.
        net.minecraft.world.level.material.Fluid fluid = null;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos at : group) {
            if (level.getBlockEntity(at) instanceof StorageTankBlockEntity be && be.tank.amount() > 0) {
                if (fluid == null) {
                    fluid = be.tank.fluid();
                }
                if (be.tank.fluid().isSame(fluid)) {
                    total += be.tank.amount();
                }
            }
            minX = Math.min(minX, at.getX());
            minY = Math.min(minY, at.getY());
            minZ = Math.min(minZ, at.getZ());
            maxX = Math.max(maxX, at.getX());
            maxY = Math.max(maxY, at.getY());
            maxZ = Math.max(maxZ, at.getZ());
        }
        int wide = maxX - minX + 1;
        int deep = maxZ - minZ + 1;
        int high = maxY - minY + 1;
        boolean box = wide * deep * high == group.size() && wide == deep && wide <= MOST_WIDE && !group.isEmpty();
        BlockPos head = new BlockPos(minX, minY, minZ);
        net.minecraft.world.level.material.Fluid kept = fluid == null ? ModFluids.FUEL.get() : fluid;
        int share = group.isEmpty() ? 0 : total / group.size();
        for (BlockPos at : group) {
            if (level.getBlockEntity(at) instanceof StorageTankBlockEntity be) {
                be.blocks = group.size();
                be.complete = box;
                be.controller = box ? head : at;
                if (box) {
                    be.tank.setCapacity(at.equals(head) ? PER_BLOCK * group.size() : PER_BLOCK);
                    be.tank.fill(kept, at.equals(head) ? Math.min(total, PER_BLOCK * group.size()) : 0);
                } else {
                    be.tank.setCapacity(PER_BLOCK);
                    be.tank.fill(kept, Math.min(share, PER_BLOCK));
                }
                be.fresh = false;
                be.setChanged();
            }
            level.invalidateCapabilities(at);
            level.updateNeighborsAt(at, level.getBlockState(at).getBlock());
        }
    }

    /** After a block was taken away: the pieces that remain are looked at one by one. */
    static void refreshAround(ServerLevel level, BlockPos removed) {
        Set<BlockPos> done = new HashSet<>();
        for (Direction side : Direction.values()) {
            BlockPos next = removed.relative(side);
            if (!done.contains(next) && level.getBlockEntity(next) instanceof StorageTankBlockEntity) {
                done.addAll(flood(level, next));
                refresh(level, next);
            }
        }
    }

    private static List<BlockPos> flood(ServerLevel level, BlockPos start) {
        List<BlockPos> found = new ArrayList<>();
        if (!(level.getBlockState(start).getBlock() instanceof StorageTankBlock)) {
            return found;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && found.size() <= MOST_BLOCKS) {
            BlockPos at = queue.poll();
            found.add(at);
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (level.getBlockState(next).getBlock() instanceof StorageTankBlock && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        return found;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.serialize(output);
        output.putInt("Controller", controller.getX());
        output.putInt("ControllerY", controller.getY());
        output.putInt("ControllerZ", controller.getZ());
        output.putInt("Blocks", blocks);
        output.putBoolean("Complete", complete);
        if (fresh) {
            output.putBoolean("Fresh", true);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        blocks = input.getIntOr("Blocks", 1);
        complete = input.getBooleanOr("Complete", false);
        fresh = input.getBooleanOr("Fresh", false);
        controller = new BlockPos(input.getIntOr("Controller", worldPosition.getX()),
                input.getIntOr("ControllerY", worldPosition.getY()), input.getIntOr("ControllerZ", worldPosition.getZ()));
        tank.setCapacity(complete && controller.equals(worldPosition) ? PER_BLOCK * blocks : PER_BLOCK);
        tank.deserialize(input);
    }
}
