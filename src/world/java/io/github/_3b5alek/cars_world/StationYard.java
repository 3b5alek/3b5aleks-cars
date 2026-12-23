package io.github._3b5alek.cars_world;

import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.fuel.FuelPipeBlock;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStationBlock;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStationBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.LoadingArmBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.MachineBlock;
import io.github._3b5alek.cars_3b5alek.garage.TwoBlock;
import io.github._3b5alek.cars_3b5alek.fuel.StorageTankBlockEntity;
import io.github._3b5alek.cars_3b5alek.fuel.TankValveBlock;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.road.RoadBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jspecify.annotations.Nullable;

/**
 * A fuel station beside a highway, ready to work: two station pumps under a roof, a shop, and behind them the
 * yard, where a pump on an oil pool and one on a little lava feed a refinery, whose fuel goes into a tank and to
 * the station pumps. The pipes to the pumps run under the ground.
 *
 * <p>The plan is {@link RoadNetwork#YARD} blocks square. {@code a} counts to the right and {@code b} away from the
 * street, seen by someone driving in; heights count from the ground's surface. It is worked out once for each way
 * it can face, and placed column by column, as each chunk of the world is made on its own.
 */
final class StationYard {
    static final int LOWEST = -6;
    static final int HIGHEST = 10;
    private static final int SIZE = RoadNetwork.YARD;
    /** Millibuckets each tank block and each station pump starts with. */
    private static final int TANK_START = 2000;
    private static final int PUMP_START = 10000;

    private static final StationYard[] FACING = new StationYard[4];

    private final BlockState[] blocks = new BlockState[SIZE * SIZE * (HIGHEST - LOWEST + 1)];
    /** Into the lot, away from the street. */
    private final Direction in;
    private final Direction right;

    private StationYard(Direction in) {
        this.in = in;
        this.right = in.getClockWise();
        ground();
        forecourt();
        shop();
        yard();
        joinPipes();
        joinBars();
    }

    /** The plan for a lot that is entered in this direction. */
    static synchronized StationYard entered(Direction in) {
        int index = in.get2DDataValue();
        if (FACING[index] == null) {
            FACING[index] = new StationYard(in);
        }
        return FACING[index];
    }

    /** What belongs here; null is plain ground below the surface and air above it. */
    @Nullable BlockState at(int a, int b, int up) {
        return a < 0 || b < 0 || a >= SIZE || b >= SIZE || up < LOWEST || up > HIGHEST ? null
                : this.blocks[((up - LOWEST) * SIZE + b) * SIZE + a];
    }

    private void set(int a, int b, int up, BlockState state) {
        this.blocks[((up - LOWEST) * SIZE + b) * SIZE + a] = state;
    }

    private void fill(int a0, int b0, int up0, int a1, int b1, int up1, BlockState state) {
        for (int up = up0; up <= up1; up++) {
            for (int b = b0; b <= b1; b++) {
                for (int a = a0; a <= a1; a++) {
                    set(a, b, up, state);
                }
            }
        }
    }

    private void ground() {
        fill(0, 0, 0, SIZE - 1, 13, 0, RoadBuilder.asphalt(0, null));
        fill(1, 14, 0, SIZE - 2, SIZE - 2, 0, Blocks.POLISHED_ANDESITE.defaultBlockState());
    }

    private void forecourt() {
        BlockState white = Blocks.CONCRETE.white().defaultBlockState();
        BlockState red = Blocks.CONCRETE.red().defaultBlockState();
        fill(1, 3, 7, 14, 10, 7, red);
        fill(2, 4, 7, 13, 9, 7, white);
        for (int a : new int[] {4, 11}) {
            fill(a, 4, 0, a, 9, 0, Blocks.SMOOTH_STONE.defaultBlockState());
            fill(a, 4, 1, a, 4, 6, Blocks.CONCRETE.lightGray().defaultBlockState());
            fill(a, 9, 1, a, 9, 6, Blocks.CONCRETE.lightGray().defaultBlockState());
            BlockState pump = ModBlocks.FUEL_STATION.get().defaultBlockState()
                    .setValue(MachineBlock.FACING, this.in.getOpposite()).setValue(FuelStationBlock.LEVEL, 2);
            set(a, 6, 1, pump);
            set(a, 6, 2, pump.setValue(FuelStationBlock.HALF, DoubleBlockHalf.UPPER).setValue(FuelStationBlock.LEVEL, 0));
            for (int up = -1; up <= 1; up++) {
                pipe(a, 7, up);
            }
            if (a == 11) {
                // For tankers: they stop beside the island, and the arm empties them into the station's pipes.
                set(a, 8, 1, ModBlocks.LOADING_ARM.get().defaultBlockState().setValue(MachineBlock.FACING, this.right));
            }
        }
        for (int a : new int[] {2, 7, 8, 13}) {
            set(a, 6, 7, Blocks.SEA_LANTERN.defaultBlockState());
        }
        // The sign that is seen from the highway.
        fill(21, 1, 1, 21, 1, 7, Blocks.CONCRETE.lightGray().defaultBlockState());
        fill(20, 1, 8, 22, 1, 10, red);
        set(21, 1, 9, Blocks.SEA_LANTERN.defaultBlockState());
    }

    private void shop() {
        BlockState wall = Blocks.CONCRETE.white().defaultBlockState();
        BlockState dark = Blocks.CONCRETE.gray().defaultBlockState();
        BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
        fill(16, 4, 0, 22, 10, 0, Blocks.SMOOTH_STONE.defaultBlockState());
        fill(16, 4, 1, 22, 10, 4, wall);
        fill(17, 5, 1, 21, 9, 4, null);
        fill(16, 4, 5, 22, 10, 5, dark);
        set(19, 7, 5, Blocks.SEA_LANTERN.defaultBlockState());
        fill(18, 4, 2, 20, 4, 3, pane);
        fill(16, 6, 2, 16, 8, 3, pane);
        fill(22, 6, 2, 22, 8, 3, pane);
        // An open doorway towards the street.
        fill(17, 4, 1, 17, 4, 3, null);
        fill(18, 9, 1, 20, 9, 1, Blocks.BARREL.defaultBlockState());
        // The dealer's desk, seen from the door: the car half, and the screen half counter-clockwise from it.
        BlockState desk = ModBlocks.DEALER_DESK.get().defaultBlockState().setValue(TwoBlock.FACING, this.in.getOpposite());
        set(19, 7, 1, desk);
        set(20, 7, 1, desk.setValue(TwoBlock.SIDE, true));
    }

    private void yard() {
        BlockState lining = Blocks.STONE_BRICKS.defaultBlockState();
        // The pools in their stone boxes, and a view of them through a grate.
        fill(1, 15, -6, 9, 22, -1, lining);
        fill(2, 16, -5, 8, 21, -3, ModBlocks.OIL.get().defaultBlockState());
        fill(4, 16, -2, 6, 17, -1, Blocks.AIR.defaultBlockState());
        fill(4, 16, 0, 6, 17, 0, grate());
        fill(15, 16, -6, 19, 19, -1, lining);
        fill(16, 17, -5, 18, 18, -4, Blocks.LAVA.defaultBlockState());
        fill(16, 17, -3, 18, 17, -1, Blocks.AIR.defaultBlockState());
        fill(16, 17, 0, 18, 17, 0, grate());
        // A pump over each, with its tube's way down.
        for (int a : new int[] {5, 17}) {
            fill(a, 18, a == 5 ? -2 : -3, a, 18, 0, Blocks.AIR.defaultBlockState());
            set(a, 18, 1, machine(ModBlocks.FLUID_PUMP.get()));
        }
        set(11, 18, 1, machine(ModBlocks.FUEL_REFINERY.get()));
        for (int a = 6; a <= 10; a++) {
            pipe(a, 18, 1);
        }
        for (int a = 12; a <= 16; a++) {
            pipe(a, 18, 1);
        }
        // Fuel: out of the refinery's back, into the tank, and under the ground to the station pumps.
        fill(13, 20, 1, 15, 22, 3, ModBlocks.STORAGE_TANK.get().defaultBlockState());
        set(13, 21, 1, ModBlocks.TANK_VALVE.get().defaultBlockState()
                .setValue(TankValveBlock.FACING, this.right.getOpposite()));
        for (int b = 19; b <= 21; b++) {
            pipe(11, b, 1);
        }
        pipe(12, 21, 1);
        pipe(11, 21, 0);
        for (int b = 7; b <= 21; b++) {
            pipe(11, b, -1);
        }
        for (int a = 4; a <= 11; a++) {
            pipe(a, 7, -1);
        }
        // The fence, with a way in from the forecourt.
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        fill(1, 14, 1, 1, 22, 2, bars);
        fill(22, 14, 1, 22, 22, 2, bars);
        fill(1, 22, 1, 12, 22, 2, bars);
        fill(16, 22, 1, 22, 22, 2, bars);
        fill(1, 14, 1, 8, 14, 2, bars);
        fill(14, 14, 1, 22, 14, 2, bars);
        for (int a : new int[] {8, 14}) {
            fill(a, 14, 1, a, 14, 2, Blocks.STONE_BRICKS.defaultBlockState());
            set(a, 14, 3, Blocks.SEA_LANTERN.defaultBlockState());
        }
        set(20, 20, 1, Blocks.STONE_BRICKS.defaultBlockState());
        set(20, 20, 2, Blocks.SEA_LANTERN.defaultBlockState());
    }

    private static BlockState grate() {
        return Blocks.COPPER_GRATE.waxed().unaffected().defaultBlockState();
    }

    /** A machine seen from the street: its front this way, its sides left and right. */
    private BlockState machine(Block block) {
        return block.defaultBlockState().setValue(MachineBlock.FACING, this.in.getOpposite());
    }

    private void pipe(int a, int b, int up) {
        set(a, b, up, ModBlocks.FUEL_PIPE.get().defaultBlockState());
    }

    /** Nobody places these pipes by hand, so what each one joins to is worked out here. */
    private void joinPipes() {
        for (int up = -1; up <= 1; up++) {
            for (int b = 0; b < SIZE; b++) {
                for (int a = 0; a < SIZE; a++) {
                    BlockState pipe = at(a, b, up);
                    if (pipe == null || !(pipe.getBlock() instanceof FuelPipeBlock)) {
                        continue;
                    }
                    for (Direction side : Direction.values()) {
                        BlockState next = beside(a, b, up, side);
                        pipe = pipe.setValue(FuelPipeBlock.ARMS.get(side), next != null && opens(next, side.getOpposite()));
                    }
                    set(a, b, up, pipe);
                }
            }
        }
    }

    private void joinBars() {
        for (int up = 1; up <= 3; up++) {
            for (int b = 0; b < SIZE; b++) {
                for (int a = 0; a < SIZE; a++) {
                    BlockState bars = at(a, b, up);
                    if (bars == null || !(bars.getBlock() instanceof IronBarsBlock)) {
                        continue;
                    }
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        BlockState next = beside(a, b, up, side);
                        boolean joins = next != null
                                && (next.getBlock() instanceof IronBarsBlock || next.isSolidRender());
                        bars = bars.setValue(switch (side) {
                            case NORTH -> BlockStateProperties.NORTH;
                            case EAST -> BlockStateProperties.EAST;
                            case SOUTH -> BlockStateProperties.SOUTH;
                            default -> BlockStateProperties.WEST;
                        }, joins);
                    }
                    set(a, b, up, bars);
                }
            }
        }
    }

    private @Nullable BlockState beside(int a, int b, int up, Direction side) {
        int da = side.getStepX() * this.right.getStepX() + side.getStepZ() * this.right.getStepZ();
        int db = side.getStepX() * this.in.getStepX() + side.getStepZ() * this.in.getStepZ();
        return at(a + da, b + db, up + side.getStepY());
    }

    /** Whether a pipe can join this block at that face. */
    private static boolean opens(BlockState state, Direction face) {
        Block block = state.getBlock();
        if (block instanceof FuelPipeBlock) {
            return true;
        }
        if (block instanceof TankValveBlock) {
            return face == state.getValue(TankValveBlock.FACING);
        }
        return block instanceof MachineBlock && face.getAxis().isHorizontal()
                && face != state.getValue(MachineBlock.FACING)
                && !(block instanceof FuelStationBlock && state.getValue(FuelStationBlock.HALF) == DoubleBlockHalf.UPPER);
    }

    /** What a machine holds when the station is new. Called once, right after its block was placed. */
    static void stock(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (state.is(ModBlocks.FUEL_STATION.get()) && state.getValue(FuelStationBlock.HALF) == DoubleBlockHalf.UPPER) {
            // The upper half keeps nothing; without this the game goes looking for what it holds, and warns.
            level.getChunk(pos).removeBlockEntity(pos);
            return;
        }
        if (!state.hasBlockEntity()) {
            return;
        }
        switch (level.getBlockEntity(pos)) {
            case StorageTankBlockEntity tank -> tank.generated(ModFluids.FUEL.get(), TANK_START);
            case LoadingArmBlockEntity arm -> arm.generated();
            case FuelStationBlockEntity pump -> pump.addMilli(PUMP_START);
            case null, default -> { }
        }
    }
}
