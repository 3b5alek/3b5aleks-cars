package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fluid.FluidNet;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.fluid.Tank;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.vehicle.TankTrailerEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

/**
 * Fill: fuel coming through the pipe at the back goes through a one-bucket buffer into the trailer under
 * the arm, until the trailer is as full as asked. Empty: fuel comes out of the trailer, down to the share
 * asked, and is pushed into the pipes. The share is a percent of a full trailer: 100 is "all" when filling,
 * 0 is "all" when emptying.
 */
public class LoadingArmBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FILL = 0;
    public static final int EMPTY = 1;
    /** Button ids: FILL, EMPTY, or this plus a percent to set the share. */
    public static final int SHARE = 100;
    /** Millibuckets a tick: two buckets a second. */
    private static final int RATE = 100;
    /** The hose hangs this far in front of the block's middle, in blocks. */
    public static final double HOSE_AHEAD = (8 + 23) / 16.0;

    /** 0 no trailer, 1 moving fuel, 2 done (as full or as empty as asked), 3 waiting (no fuel / no room in the pipes). */
    public static final int NO_TRAILER = 0;
    public static final int MOVING = 1;
    public static final int DONE = 2;
    public static final int WAITING = 3;

    private final Tank buffer = new Tank(1000, TankTrailerEntity::carries, this::setChanged);
    private final ResourceHandler<FluidResource> inlet = buffer.view(true, false);
    private final ResourceHandler<FluidResource> outlet = buffer.view(false, true);
    private int mode = FILL;
    private int share = 100;
    private int state = NO_TRAILER;
    private @Nullable TankTrailerEntity trailer;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            TankTrailerEntity under = trailer;
            return switch (index) {
                // Hundredths of a bucket: data slots travel as shorts.
                case 0 -> under == null ? -1 : under.fuel() / 10;
                case 1 -> TankTrailerEntity.CAPACITY / 10;
                case 2 -> mode;
                case 3 -> share;
                case 4 -> buffer.amount();
                default -> state;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    public LoadingArmBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LOADING_ARM.get(), pos, state);
    }

    private Direction front() {
        return getBlockState().getValue(MachineBlock.FACING);
    }

    /** A pipe joins at the back or either side: in when filling, out when emptying. */
    public @Nullable ResourceHandler<FluidResource> handler(@Nullable Direction side) {
        if (side == null || side.getAxis().isVertical() || side == front()) {
            return null;
        }
        return mode == FILL ? inlet : outlet;
    }

    /** The arm swings round to a trailer parked on any side, as long as the hose comes down over its tank. */
    public static final double ARM_NEAREST = 0.9;
    public static final double ARM_FURTHEST = 3.0;
    /** The tank runs this far either way of the trailer's middle, in blocks. */
    private static final double TANK_HALF = 3.0;

    /** The point on the trailer's tank line nearest the post, or null if the arm cannot swing over it. */
    static @Nullable Vec3 spot(TankTrailerEntity trailer, Vec3 post) {
        Vec3 along = TankTrailerEntity.ahead(trailer.getYRot());
        Vec3 middle = trailer.position();
        double t = Math.clamp((post.x - middle.x) * along.x + (post.z - middle.z) * along.z, -TANK_HALF, TANK_HALF);
        Vec3 spot = middle.add(along.scale(t));
        double distance = Math.hypot(spot.x - post.x, spot.z - post.z);
        boolean level = Math.abs(trailer.getY() - post.y) < 1.5;
        return level && distance >= ARM_NEAREST && distance <= ARM_FURTHEST ? spot : null;
    }

    /** The trailer the arm reaches best (the hose nearest the middle of the tank), or null. */
    public static @Nullable TankTrailerEntity findTrailer(Level level, BlockPos pos) {
        Vec3 post = Vec3.atBottomCenterOf(pos);
        TankTrailerEntity best = null;
        double bestMiss = Double.MAX_VALUE;
        for (TankTrailerEntity found : level.getEntitiesOfClass(TankTrailerEntity.class, new AABB(pos).inflate(7, 2, 7))) {
            Vec3 spot = spot(found, post);
            if (spot != null) {
                double miss = Math.abs(Math.hypot(spot.x - post.x, spot.z - post.z) - HOSE_AHEAD);
                if (miss < bestMiss) {
                    best = found;
                    bestMiss = miss;
                }
            }
        }
        return best;
    }

    /** Which way the arm points (a heading, as the cars'): at the trailer it reaches, else its front. */
    public static float aim(Level level, BlockPos pos, float front) {
        TankTrailerEntity trailer = findTrailer(level, pos);
        if (trailer == null) {
            return front;
        }
        Vec3 spot = spot(trailer, Vec3.atBottomCenterOf(pos));
        double dx = spot.x - (pos.getX() + 0.5);
        double dz = spot.z - (pos.getZ() + 0.5);
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    void tick(Level level, BlockPos pos) {
        if (trailer == null || trailer.isRemoved() || level.getGameTime() % 10 == 0) {
            trailer = findTrailer(level, pos);
        }
        int goal = TankTrailerEntity.CAPACITY / 100 * share;
        int before = state;
        if (trailer == null) {
            state = NO_TRAILER;
        } else if (mode == FILL) {
            int wanted = goal - trailer.fuel();
            if (wanted <= 0) {
                state = DONE;
            } else if (buffer.amount() == 0) {
                state = WAITING;
            } else {
                int moved = trailer.addFuel(Math.min(Math.min(RATE, wanted), buffer.amount()));
                buffer.remove(moved);
                count(level, pos, -moved);
                state = moved > 0 ? MOVING : WAITING;
            }
        } else {
            int spare = trailer.fuel() - goal;
            int room = buffer.capacity() - buffer.amount();
            if (spare <= 0 && buffer.amount() == 0) {
                state = DONE;
            } else if (spare > 0 && room > 0) {
                int moved = trailer.takeFuel(Math.min(Math.min(RATE, spare), room));
                buffer.add(ModFluids.FUEL.get(), moved);
                count(level, pos, moved);
                state = MOVING;
            }
        }
        if (mode == EMPTY && buffer.amount() > 0) {
            int pushed = 0;
            for (Direction side : new Direction[] {front().getOpposite(), front().getClockWise(), front().getCounterClockWise()}) {
                int moved = FluidNet.push(level, pos, side, ModFluids.FUEL.get(), Math.min(buffer.amount(), RATE * 2), false);
                buffer.remove(moved);
                pushed += moved;
            }
            if (pushed == 0 && buffer.amount() >= buffer.capacity()) {
                state = WAITING;
            }
        }
        if (state != before) {
            setChanged();
        }
    }

    /** Tells the job board what came out of a trailer here, or (below 0) went into one. */
    private static void count(Level level, BlockPos pos, int moved) {
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            io.github._3b5alek.cars_3b5alek.money.JobBoard.unloaded(server, pos, moved);
        }
    }

    /** For an arm that is part of a generated station: it takes the fuel out of trailers. */
    public void generated() {
        mode = EMPTY;
        share = 0;
    }

    /** A screen button: the way fuel goes, or the share. */
    boolean press(int id) {
        Level level = getLevel();
        if (id == FILL || id == EMPTY) {
            if (mode != id) {
                mode = id;
                // "All" is the other end for the other way.
                share = id == FILL ? (share == 0 ? 100 : share) : (share == 100 ? 0 : share);
                if (level != null) {
                    level.invalidateCapabilities(worldPosition);
                    level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
                }
            }
        } else if (id >= SHARE && id <= SHARE + 100) {
            share = id - SHARE;
        } else {
            return false;
        }
        setChanged();
        return true;
    }

    /** Taken out of the block when it is broken, with the rest of what it held lost like any machine's. */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        buffer.serialize(output);
        output.putInt("Mode", mode);
        output.putInt("Share", share);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        buffer.deserialize(input);
        mode = input.getIntOr("Mode", FILL);
        share = input.getIntOr("Share", 100);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block." + CarsMod.MODID + ".loading_arm");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new LoadingArmMenu(id, data, this::press, user -> !isRemoved() && user.distanceToSqr(
                worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) < 64);
    }
}
