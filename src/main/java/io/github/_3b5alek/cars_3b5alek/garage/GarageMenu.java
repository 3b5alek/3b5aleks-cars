package io.github._3b5alek.cars_3b5alek.garage;

import java.util.ArrayList;
import java.util.List;

import io.github._3b5alek.cars_3b5alek.fuel.FuelStatsLoader;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import io.github._3b5alek.cars_3b5alek.vehicle.CarStatsLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The workbench screen's rules. The first slots are the car's places in CarPartKind.Slot order,
 * then the player's inventory. The client has no garage: it holds copies of the stacks and the
 * server's numbers, and the server decides everything.
 */
public class GarageMenu extends AbstractContainerMenu {
    /** Where each car slot is on the screen, matched by GarageScreen. */
    private static final int[][] PLACES = {
            {9, 17}, {9, 35}, {9, 53}, {211, 17}, {211, 35}, {211, 53}, {211, 71},
            {9, 71}, {33, 91}, {53, 91}, {73, 91}, {93, 91}};
    /** Frame, engine, gearbox left; tank under them; seats, panels, glass, lights right; the rest below. */
    private static final CarPartKind.Slot[] PLACE_ORDER = {
            CarPartKind.Slot.FRAME, CarPartKind.Slot.ENGINE, CarPartKind.Slot.GEARBOX, CarPartKind.Slot.SEATS,
            CarPartKind.Slot.PANELS, CarPartKind.Slot.GLASS, CarPartKind.Slot.LIGHTS, CarPartKind.Slot.TANK,
            CarPartKind.Slot.WHEEL, CarPartKind.Slot.TURBO, CarPartKind.Slot.SPOILER, CarPartKind.Slot.STORAGE};
    public static final int PART_SLOTS = 12;
    private static final int END = PART_SLOTS + 36;
    public static final int INVENTORY_X = 38;
    public static final int INVENTORY_Y = 163;

    public static final int RELEASE = 0;
    public static final int REMOVE_ALL = 1;
    public static final int BRING_IN = 2;

    /** Numbers sent to the screen: five ratings now, five with the held part, and a notice. */
    public static final int RATINGS = 5;
    public static final int NOTICE = RATINGS * 2;
    private static final int FUEL = NOTICE + 1;
    private static final int NUMBERS = FUEL + 1;
    public static final int NO_ROOM = 1;
    public static final int NO_CAR = 2;
    public static final int HAS_RIDER = 3;
    public static final int BOOT_FULL = 4;
    public static final int TOO_BIG_HERE = 5;
    public static final int LOCKED = 6;

    private final Container parts;
    private final ContainerData data;
    private final @Nullable GarageBlockEntity garage;
    private int notice;
    /** The client's copy of the bench, only read for the plate. */
    private @Nullable GarageBlockEntity seen;
    /** Set when a click was refused, for the screen to explain. */
    private CarPartKind.@Nullable Slot refused;

    /** On the client, which is only told where the bench is. */
    public GarageMenu(int id, Inventory inventory, BlockPos at) {
        this(id, inventory, new SimpleContainer(PART_SLOTS), null, new SimpleContainerData(NUMBERS));
        this.seen = inventory.player.level().getBlockEntity(at) instanceof GarageBlockEntity found ? found : null;
    }

    /** On the server. */
    public GarageMenu(int id, Inventory inventory, GarageBlockEntity garage) {
        this(id, inventory, garage.parts(), garage, null);
    }

    private GarageMenu(int id, Inventory inventory, Container parts, @Nullable GarageBlockEntity garage,
            @Nullable ContainerData clientData) {
        super(ModMenus.GARAGE.get(), id);
        this.parts = parts;
        this.garage = garage;
        this.data = clientData != null ? clientData : serverData();
        CarPartKind.Slot[] kinds = CarPartKind.Slot.values();
        // Slot numbers must equal CarPartKind.Slot ordinals; only their positions are shuffled.
        for (CarPartKind.Slot kind : kinds) {
            int place = List.of(PLACE_ORDER).indexOf(kind);
            this.addSlot(new PartSlot(kind, PLACES[place][0], PLACES[place][1]));
        }
        this.addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
        this.addDataSlots(data);
    }

    private ContainerData serverData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index == NOTICE) {
                    return notice;
                }
                Assembly car = copy();
                if (index == FUEL) {
                    return car.count(CarPartKind.Slot.TANK) == 0 || garage == null ? 0
                            : FuelStatsLoader.current().percent(car.build(), garage.extras().fuel());
                }
                if (index >= RATINGS) {
                    ItemStack held = GarageMenu.this.getCarried();
                    if (held.getItem() instanceof CarPartItem part && mayPlace(part.kind.slot, held)) {
                        int count = part.kind.slot == CarPartKind.Slot.WHEEL
                                ? Math.max(1, car.count(part.kind.slot)) : 1;
                        car.set(part.kind.slot, part.kind, count);
                    }
                }
                return car.isEmpty() ? 0 : CarStatsLoader.current().ratings(car.build())[index % RATINGS];
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return NUMBERS;
            }
        };
    }

    /** The parts in the slots, as a car of its own to ask questions of. */
    public Assembly copy() {
        Assembly car = new Assembly();
        for (CarPartKind.Slot slot : CarPartKind.Slot.values()) {
            ItemStack stack = parts.getItem(slot.ordinal());
            if (!stack.isEmpty() && stack.getItem() instanceof CarPartItem part) {
                car.set(slot, part.kind, stack.getCount());
            }
        }
        return car;
    }

    public int rating(int index) {
        return data.get(index);
    }

    public int fuelPercent() {
        return data.get(FUEL);
    }

    public int notice() {
        return data.get(NOTICE);
    }

    public CarPartKind.@Nullable Slot refused() {
        return refused;
    }

    private boolean holderEmpty() {
        for (int i = 0; i < PART_SLOTS; i++) {
            if (!parts.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private boolean onlyFrame() {
        for (int i = 0; i < PART_SLOTS; i++) {
            if (i != CarPartKind.Slot.FRAME.ordinal() && !parts.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Whether this item may sit in this place with what is in the others. */
    private boolean mayPlace(CarPartKind.Slot slot, ItemStack stack) {
        if (!(stack.getItem() instanceof CarPartItem part) || part.kind.slot != slot) {
            return false;
        }
        if (slot == CarPartKind.Slot.FRAME) {
            return onlyFrame() && takes(CarBody.values()[part.kind.value]);
        }
        ItemStack frame = parts.getItem(CarPartKind.Slot.FRAME.ordinal());
        if (!(frame.getItem() instanceof CarPartItem body)) {
            return false;
        }
        return slot != CarPartKind.Slot.STORAGE || part.kind.value <= CarBody.values()[body.kind.value].maxStorage;
    }

    /** Whether this garage's floor is big enough. */
    private boolean takes(CarBody body) {
        GarageBlockEntity bench = garage != null ? garage : seen;
        return bench == null || bench.takes(body);
    }

    private class PartSlot extends Slot {
        private final CarPartKind.Slot kind;

        PartSlot(CarPartKind.Slot kind, int x, int y) {
            super(parts, kind.ordinal(), x, y);
            this.kind = kind;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return GarageMenu.this.mayPlace(kind, stack);
        }

        /** The frame holds everything else, so it only comes off when it is alone. */
        @Override
        public boolean mayPickup(Player player) {
            return kind != CarPartKind.Slot.FRAME || onlyFrame();
        }

        @Override
        public int getMaxStackSize() {
            return kind == CarPartKind.Slot.WHEEL ? copy().capacity(kind) : kind.count;
        }
    }

    @Override
    public void clicked(int index, int button, ContainerInput input, Player player) {
        refused = null;
        notice = 0;
        if (input == ContainerInput.PICKUP && index >= 0 && index < PART_SLOTS) {
            ItemStack held = this.getCarried();
            ItemStack there = this.slots.get(index).getItem();
            if (index == CarPartKind.Slot.FRAME.ordinal() && held.getItem() instanceof CarItem) {
                takeCarApart(held, player);
                return;
            }
            // Vanilla does nothing when a stack of several meets a different item, which looks broken.
            if (!held.isEmpty() && !there.isEmpty() && !ItemStack.isSameItemSameComponents(there, held)) {
                swap(this.slots.get(index), player);
                return;
            }
        }
        super.clicked(index, button, input, player);
    }

    /** Puts the held part in place of the one there. Wheels change all together. */
    private void swap(Slot slot, Player player) {
        ItemStack held = this.getCarried();
        if (!slot.mayPlace(held)) {
            return;
        }
        CarPartKind.Slot kind = CarPartKind.Slot.values()[slot.getContainerSlot()];
        ItemStack old = slot.getItem().copy();
        int needed = kind == CarPartKind.Slot.WHEEL ? old.getCount() : 1;
        if (held.getCount() < needed) {
            refused = kind;
            return;
        }
        slot.setByPlayer(held.split(needed));
        if (held.isEmpty()) {
            this.setCarried(old);
        } else {
            give(player, old);
        }
    }

    /** A whole car dropped on the frame slot of an empty holder comes apart into the slots. */
    private boolean takeCarApart(ItemStack car, Player player) {
        if (!holderEmpty()) {
            refused = CarPartKind.Slot.FRAME;
            return false;
        }
        // The server does it and the new slots arrive from there.
        if (garage == null || !stillValid(player)) {
            return false;
        }
        CarBuild build = CarItem.build(car);
        CarExtras extras = CarItem.extras(car);
        if (extras.lock().stops(player)) {
            notice = LOCKED;
            return false;
        }
        if (!takes(build.body())) {
            notice = TOO_BIG_HERE;
            return false;
        }
        car.shrink(1);
        garage.hold(build, extras);
        return true;
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !player.level().isClientSide()) {
            player.drop(stack, false, Prediction.PREDICTED);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < PART_SLOTS) {
            if (!this.moveItemStackTo(stack, PART_SLOTS, END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof CarItem) {
            if (!takeCarApart(stack, player)) {
                return ItemStack.EMPTY;
            }
        } else if (!(stack.getItem() instanceof CarPartItem part && slot.hasItem()
                && this.slots.get(part.kind.slot.ordinal()).mayPlace(stack)
                && this.moveItemStackTo(stack, part.kind.slot.ordinal(), part.kind.slot.ordinal() + 1, false))) {
            // Not for the car: between the pack and the hotbar, as everywhere.
            int hotbar = END - 9;
            boolean moved = index < hotbar ? this.moveItemStackTo(stack, hotbar, END, false)
                    : this.moveItemStackTo(stack, PART_SLOTS, hotbar, false);
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        // Reporting nothing stops the game from repeating the move with what is left.
        return index < PART_SLOTS && stack.getCount() != before.getCount() ? before : ItemStack.EMPTY;
    }

    /** A double-click gathers items from the pack, never off the car. */
    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.index >= PART_SLOTS;
    }

    /** Lifts the car standing on the floor onto the holder, so its parts show in the slots. */
    private boolean bringIn(Player player) {
        if (garage == null || !holderEmpty()) {
            return false;
        }
        CarEntity car = GarageBenchBlock.carOnFloor(player.level(), garage);
        notice = car == null ? NO_CAR : car.lockedFor(player) ? LOCKED : !takes(car.getBuild().body()) ? TOO_BIG_HERE
                : !car.getPassengers().isEmpty() ? HAS_RIDER : !car.isBootEmpty() ? BOOT_FULL : 0;
        if (car == null || notice != 0) {
            return false;
        }
        CarBuild build = car.getBuild();
        CarExtras extras = car.getExtras();
        // Gone first, so that it can never be brought in twice.
        car.discard();
        garage.hold(build, extras);
        return true;
    }

    /** What the plate says, for the screen's text box. */
    public String plate() {
        GarageBlockEntity bench = garage != null ? garage : seen;
        return bench == null ? "" : bench.extras().plate();
    }

    /** The held car's paint, for the picture. */
    public int paint() {
        GarageBlockEntity bench = garage != null ? garage : seen;
        return bench == null ? 0 : bench.extras().paint();
    }

    public void setPlate(Player player, String text) {
        if (garage != null && stillValid(player) && !player.isSpectator() && !garage.assembly().isEmpty()) {
            garage.setExtras(garage.extras().withPlate(text));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (garage == null || !stillValid(player) || player.isSpectator()) {
            return false;
        }
        Assembly assembly = garage.assembly();
        notice = 0;
        if (button == BRING_IN) {
            return bringIn(player);
        }
        if (button == RELEASE) {
            if (assembly.isEmpty() || !assembly.missing().isEmpty()) {
                return false;
            }
            if (!GarageBenchBlock.release(player.level(), garage)) {
                notice = NO_ROOM;
                return false;
            }
            if (player instanceof ServerPlayer server) {
                server.closeContainer();
            }
            return true;
        }
        if (button == REMOVE_ALL) {
            List<ItemStack> out = assembly.parts().stream().map(part -> garage.stackOf(part, 1)).toList();
            assembly.clear();
            garage.changed();
            out.forEach(stack -> give(player, stack));
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return garage == null || parts.stillValid(player);
    }

    /** The car in the slots, for the picture. Null while there is no frame. */
    public @Nullable CarBuild picture() {
        Assembly car = copy();
        return car.count(CarPartKind.Slot.FRAME) == 0 ? null : car.build();
    }
}
