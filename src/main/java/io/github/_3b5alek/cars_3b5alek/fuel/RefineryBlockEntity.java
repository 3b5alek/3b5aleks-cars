package io.github._3b5alek.cars_3b5alek.fuel;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Four slots: what to refine (a can of crude oil, or bamboo), coal, empty cans and finished fuel.
 * What is refined collects in a tank inside; each time that holds a canful, it goes into a can.
 */
public class RefineryBlockEntity extends BaseContainerBlockEntity {
    public static final int INPUT = 0;
    public static final int COAL = 1;
    public static final int CANS = 2;
    public static final int OUTPUT = 3;
    public static final int SLOTS = 4;

    /** Time to refine one can of crude, or one bamboo, and how long one coal burns. */
    private static final int CRUDE_TICKS = 200;
    private static final int BAMBOO_TICKS = 8;
    private static final int COAL_TICKS = 1600;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int burning;
    private int progress;
    private int buffer;

    /** For the screen: coal left, progress and the inner tank, each out of 100. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> burning * 100 / COAL_TICKS;
                case 1 -> progress * 100 / needed();
                default -> (int) Math.min(100, 100L * buffer / FuelStatsLoader.current().canSize());
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public RefineryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REFINERY.get(), pos, state);
    }

    public static boolean isInput(ItemStack stack) {
        return stack.is(ModItems.CRUDE_CAN.get()) || stack.is(Items.BAMBOO);
    }

    public static boolean isCoal(ItemStack stack) {
        return stack.is(Items.COAL) || stack.is(Items.CHARCOAL);
    }

    /** What each slot takes from a player or a hopper. */
    public static boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT -> isInput(stack);
            case COAL -> isCoal(stack);
            case CANS -> stack.is(ModItems.EMPTY_CAN.get());
            default -> false;
        };
    }

    private int needed() {
        return items.get(INPUT).is(Items.BAMBOO) ? BAMBOO_TICKS : CRUDE_TICKS;
    }

    /** Whether the input slot can be worked on right now. */
    private boolean canRefine() {
        ItemStack input = items.get(INPUT);
        // The inner tank takes no more once it holds a canful that has nowhere to go.
        if (!isInput(input) || buffer >= FuelStatsLoader.current().canSize()) {
            return false;
        }
        // A crude can comes out empty, so there has to be room for it.
        ItemStack cans = items.get(CANS);
        return !input.is(ModItems.CRUDE_CAN.get()) || cans.isEmpty()
                || cans.is(ModItems.EMPTY_CAN.get()) && cans.getCount() < cans.getMaxStackSize();
    }

    void tick() {
        boolean changed = false;
        if (canRefine()) {
            if (burning == 0 && isCoal(items.get(COAL))) {
                items.get(COAL).shrink(1);
                burning = COAL_TICKS;
                changed = true;
            }
            if (burning > 0 && ++progress >= needed()) {
                progress = 0;
                refineOne();
                changed = true;
            }
        } else {
            progress = 0;
        }
        if (burning > 0) {
            burning--;
        }
        if (fillCan() || changed) {
            setChanged();
        }
    }

    private void refineOne() {
        FuelStats stats = FuelStatsLoader.current();
        boolean crude = items.get(INPUT).is(ModItems.CRUDE_CAN.get());
        buffer += crude ? stats.crudeYield() : stats.bambooYield();
        items.get(INPUT).shrink(1);
        if (crude) {
            if (items.get(CANS).isEmpty()) {
                items.set(CANS, new ItemStack(ModItems.EMPTY_CAN.get()));
            } else {
                items.get(CANS).grow(1);
            }
        }
    }

    private boolean fillCan() {
        int size = FuelStatsLoader.current().canSize();
        if (buffer < size || !items.get(OUTPUT).isEmpty() || !items.get(CANS).is(ModItems.EMPTY_CAN.get())) {
            return false;
        }
        items.get(CANS).shrink(1);
        items.set(OUTPUT, FuelCanItem.filled(size));
        buffer -= size;
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(slot, stack);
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
        return Component.translatable("block." + CarsMod.MODID + ".refinery");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new RefineryMenu(id, inventory, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Burning", burning);
        output.putInt("Progress", progress);
        output.putInt("Buffer", buffer);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        burning = input.getIntOr("Burning", 0);
        progress = input.getIntOr("Progress", 0);
        buffer = input.getIntOr("Buffer", 0);
    }
}
