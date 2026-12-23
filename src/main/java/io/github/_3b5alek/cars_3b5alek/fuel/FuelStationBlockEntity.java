package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.fluid.Tank;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

/** The station's own tank: 20 buckets, filled through its back or sides, by bucket, or from cans. */
public class FuelStationBlockEntity extends BaseContainerBlockEntity {
    /** Millibuckets: twenty buckets. */
    public static final int CAPACITY = 20000;
    /** One millibucket is this many units of fuel (a bucket is ten minutes of driving). */
    private static final int UNITS = 12;

    public static final int BUCKET_IN = 0;
    public static final int BUCKET_OUT = 1;
    public static final int CAN_IN = 2;
    public static final int CAN_OUT = 3;
    public static final int SLOTS = 4;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** Percent of the nearest car's tank, or -1 with no car in reach. */
    private int carPercent = -1;
    /** Buckets in the storage tanks piped to it, and what they hold in all; -1 with none. */
    private int storedBuckets = -1;
    private int storageBuckets = 0;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> tank.amount();
                case 1 -> CAPACITY;
                case 2 -> carPercent;
                case 3 -> storedBuckets;
                default -> storageBuckets;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 5;
        }
    };
    private final Tank tank = new Tank(CAPACITY, f -> f.isSame(ModFluids.FUEL.get()), this::changed);
    private final ResourceHandler<FluidResource> inlet = tank.view(true, false);

    public FuelStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_STATION.get(), pos, state);
    }

    /**
     * Follows the pipes from the station's back and sides to every storage tank they reach (or a tank right
     * behind it) and adds up what those tanks hold, for the screen.
     */
    private void readStorage(Level level, BlockPos pos) {
        Direction front = getBlockState().getValue(MachineBlock.FACING);
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.Set<BlockPos> tanks = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        queue.add(pos.relative(front.getOpposite()));
        queue.add(pos.relative(front.getClockWise()));
        queue.add(pos.relative(front.getCounterClockWise()));
        seen.add(pos);
        long stored = 0;
        long room = 0;
        while (!queue.isEmpty() && seen.size() < 520) {
            BlockPos at = queue.poll();
            if (!seen.add(at) || !level.isLoaded(at)) {
                continue;
            }
            if (level.getBlockEntity(at) instanceof StorageTankBlockEntity tank) {
                if (tanks.add(tank.controllerPos())) {
                    stored += tank.groupAmount();
                    room += tank.groupCapacity();
                }
            } else if (level.getBlockState(at).getBlock() instanceof FuelPipeBlock) {
                for (Direction side : Direction.values()) {
                    queue.add(at.relative(side));
                }
            }
        }
        storedBuckets = tanks.isEmpty() ? -1 : (int) Math.min(30000, stored / 1000);
        storageBuckets = (int) Math.min(30000, room / 1000);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            // So that the job board can send fuel here.
            io.github._3b5alek.cars_3b5alek.money.FuelStops.get(server).seen(pos,
                    (int) Math.min(Integer.MAX_VALUE, room - stored + CAPACITY - tank.amount()));
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            io.github._3b5alek.cars_3b5alek.money.FuelStops.get(server).gone(pos);
        }
    }

    /** A pipe joins at the back or either side; the front is where people stand. */
    public @Nullable ResourceHandler<FluidResource> handler(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() && side != getBlockState().getValue(MachineBlock.FACING)
                ? inlet : null;
    }

    /** Fuel held, in the cars' units. */
    public int stored() {
        return tank.amount() * UNITS;
    }

    /** Minutes of plain driving held, for messages. */
    public int minutes() {
        return Math.round(tank.amount() / 100.0F);
    }

    /** Millibuckets in, from a bucket; returns how much fitted. */
    public int addMilli(int amount) {
        return tank.add(ModFluids.FUEL.get(), amount);
    }

    /** Units of fuel in (from a can); returns how many fitted. */
    public int add(int units) {
        return tank.add(ModFluids.FUEL.get(), units / UNITS) * UNITS;
    }

    /** Units out; returns how many came. */
    public int take(int units) {
        return tank.remove(units / UNITS) * UNITS;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            int shown = Math.min(4, (int) Math.ceil(tank.amount() * 4.0 / CAPACITY));
            BlockState now = getBlockState();
            if (now.hasProperty(FuelStationBlock.LEVEL) && now.getValue(FuelStationBlock.LEVEL) != shown) {
                level.setBlock(worldPosition, now.setValue(FuelStationBlock.LEVEL, shown), 3);
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.serialize(output.child("Tank"));
        ContainerHelper.saveAllItems(output, items);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.child("Tank").ifPresent(tank::deserialize);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }

    void tick(Level level, BlockPos pos) {
        // A bucket of fuel in the top slot is poured in; the empty bucket comes out below.
        ItemStack bucket = items.get(BUCKET_IN);
        if (bucket.is(ModItems.FUEL_BUCKET.get()) && items.get(BUCKET_OUT).isEmpty()
                && tank.capacity() - tank.amount() >= 1000) {
            bucket.shrink(1);
            tank.add(ModFluids.FUEL.get(), 1000);
            items.set(BUCKET_OUT, new ItemStack(Items.BUCKET));
        }
        // An empty can is filled from the tank.
        ItemStack can = items.get(CAN_IN);
        if (can.is(ModItems.EMPTY_CAN.get()) && items.get(CAN_OUT).isEmpty() && tank.amount() > 0) {
            int moved = take(FuelStatsLoader.current().canSize());
            if (moved > 0) {
                can.shrink(1);
                items.set(CAN_OUT, FuelCanItem.filled(moved));
            }
        }
        if (level.getGameTime() % 10 == 0) {
            Fueled car = FuelStationBlock.nearest(level, Vec3.atCenterOf(pos));
            carPercent = car == null ? -1 : car.getFuelPercent();
        }
        if (level.getGameTime() % 20 == 0) {
            readStorage(level, pos);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == BUCKET_IN ? stack.is(ModItems.FUEL_BUCKET.get())
                : slot == CAN_IN && stack.is(ModItems.EMPTY_CAN.get());
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block." + CarsMod.MODID + ".fuel_station");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new FuelStationMenu(id, inventory, this, data, net.minecraft.world.inventory.ContainerLevelAccess
                .create(level, worldPosition));
    }
}
