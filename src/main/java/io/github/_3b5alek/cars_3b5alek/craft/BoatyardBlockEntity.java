package io.github._3b5alek.cars_3b5alek.craft;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The boat being built: one slot for each of BoatPartKind.Slot, and the fuel it came in with. A
 * boat put together from new parts has an empty tank, as a car from the garage does.
 */
public class BoatyardBlockEntity extends BaseContainerBlockEntity {
    public static final int SLOTS = BoatPartKind.Slot.values().length;
    /** How far in front a boat is launched or fetched from, in blocks. */
    private static final int REACH = 16;

    /** Why a button did nothing, for the screen. */
    public static final int NOTHING_WRONG = 0;
    public static final int NO_WATER = 1;
    public static final int NO_BOAT = 2;
    public static final int HAS_RIDER = 3;
    public static final int HOLD_FULL = 4;
    public static final int YARD_IN_USE = 5;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int fuel;

    public BoatyardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOATYARD.get(), pos, state);
    }

    /** The boat whose hull is in place, or null. */
    public static @Nullable BoatType hull(Container parts) {
        ItemStack stack = parts.getItem(BoatPartKind.Slot.HULL.ordinal());
        return stack.getItem() instanceof BoatPartItem part ? part.kind.hull : null;
    }

    /** The levels of the parts in the slots. */
    public static BoatBuild build(Container parts) {
        int[] level = new int[SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            if (parts.getItem(i).getItem() instanceof BoatPartItem part) {
                level[i] = part.kind.level;
            }
        }
        return new BoatBuild(level[1], level[2], level[3], level[4], level[5], level[6]);
    }

    /** What each slot takes. */
    public static boolean accepts(Container parts, int slot, ItemStack stack) {
        if (!(stack.getItem() instanceof BoatPartItem part) || part.kind.slot.ordinal() != slot) {
            return false;
        }
        if (part.kind.slot == BoatPartKind.Slot.HULL) {
            return true;
        }
        BoatType type = hull(parts);
        return type != null && part.kind.fits(type);
    }

    /** The hull stays until everything on it is off. */
    public static boolean mayRemove(Container parts, int slot) {
        if (slot != BoatPartKind.Slot.HULL.ordinal()) {
            return true;
        }
        for (int i = 0; i < SLOTS; i++) {
            if (i != slot && !parts.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public int fuel() {
        return fuel;
    }

    private Direction facing() {
        return this.getBlockState().getValue(BoatyardBlock.FACING);
    }

    /** Where a boat of this kind would float in front, or null if there is no water with room. */
    private @Nullable Vec3 berth(Level level, BoatEntity boat) {
        Direction facing = facing();
        BoatType type = boat.boat();
        Vec3 from = Vec3.atBottomCenterOf(this.getBlockPos());
        for (int far = (int) Math.ceil(type.length() / 2) + 1; far <= REACH; far++) {
            Vec3 at = from.add(facing.getStepX() * far, 0, facing.getStepZ() * far);
            double surface = surface(level, at);
            if (Double.isNaN(surface)) {
                continue;
            }
            Vec3 floating = new Vec3(at.x, surface - type.draft, at.z);
            boolean room = boat.boxes(floating, facing.toYRot()).stream().allMatch(box ->
                    level.noCollision(boat, box.deflate(1.0E-5))
                            && !Double.isNaN(surface(level, box.getCenter())));
            if (room) {
                return floating;
            }
        }
        return null;
    }

    /** The top of the water at this spot, from the yard's height down to a few blocks below it. */
    private double surface(Level level, Vec3 at) {
        int top = this.getBlockPos().getY();
        for (int y = top; y >= top - 4; y--) {
            BlockPos pos = BlockPos.containing(at.x, y, at.z);
            FluidState fluid = level.getFluidState(pos);
            if (fluid.is(FluidTags.WATER)) {
                return y + fluid.getHeight(level, pos);
            }
        }
        return Double.NaN;
    }

    /** Puts the finished boat in the water. */
    public int launch(Level level) {
        BoatType type = hull(this);
        BoatBuild build = build(this);
        if (type == null || !build.runs(type)) {
            return NOTHING_WRONG;
        }
        BoatEntity boat = ModEntities.BOATS.get(type).get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (boat == null) {
            return NOTHING_WRONG;
        }
        Vec3 at = berth(level, boat);
        if (at == null) {
            return NO_WATER;
        }
        boat.snapTo(at.x, at.y, at.z, facing().toYRot(), 0);
        boat.setBuild(build);
        boat.setFuel(fuel);
        level.addFreshEntity(boat);
        clearContent();
        fuel = 0;
        setChanged();
        return NOTHING_WRONG;
    }

    /** Takes the nearest boat in front apart into the slots. */
    public int bringIn(Level level) {
        if (!isEmpty()) {
            return YARD_IN_USE;
        }
        Vec3 middle = Vec3.atCenterOf(this.getBlockPos());
        BoatEntity boat = level.getEntitiesOfClass(BoatEntity.class, new AABB(middle, middle).inflate(REACH),
                        found -> !found.isRemoved() && found.distanceFromHose(middle) <= REACH * 0.75)
                .stream().min(Comparator.comparingDouble(found -> found.distanceFromHose(middle))).orElse(null);
        if (boat == null) {
            return NO_BOAT;
        }
        if (boat.isVehicle()) {
            return HAS_RIDER;
        }
        if (!boat.holdEmpty()) {
            return HOLD_FULL;
        }
        BoatType type = boat.boat();
        BoatBuild build = boat.getBuild();
        for (BoatPartKind.Slot slot : BoatPartKind.Slot.values()) {
            BoatPartKind kind = BoatPartKind.of(type, slot, build.level(slot));
            setItem(slot.ordinal(), kind == null ? ItemStack.EMPTY : new ItemStack(ModItems.BOAT_PARTS.get(kind).get()));
        }
        fuel = type.rowed() ? 0 : BoatStatsLoader.current().level(build, boat.fuel());
        boat.discard();
        setChanged();
        return NOTHING_WRONG;
    }

    @Override
    public void setChanged() {
        // A tank taken off takes its fuel with it.
        if (items.get(BoatPartKind.Slot.TANK.ordinal()).isEmpty()) {
            fuel = 0;
        }
        super.setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return items.get(slot).isEmpty() && accepts(this, slot, stack);
    }

    /** Hoppers take nothing out: pulling the hull from under its parts would break the rules above. */
    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return false;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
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
        return Component.translatable("block." + CarsMod.MODID + ".boatyard");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new BoatyardMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Fuel", fuel);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        fuel = input.getIntOr("Fuel", 0);
    }
}
