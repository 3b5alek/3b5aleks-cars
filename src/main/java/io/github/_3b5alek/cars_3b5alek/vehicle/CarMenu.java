package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.fuel.FuelCanItem;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The screen of the car you sit in (E key): a slot to pour a fuel can into the tank, one for the radio's disc,
 * buttons for the lights, doors and radio, and the boot's slots when the car has a boot. Fuel, parts and the rest are
 * read from the car itself, which the client already knows.
 */
public class CarMenu extends AbstractContainerMenu {
    public static final int LIGHTS = 0;
    public static final int DOORS = 1;
    public static final int RADIO = 2;
    /** The can's slot and the radio's come before the boot's. */
    private static final int BOOT = 2;
    /** Height above the boot slots, matched by CarScreen. */
    public static final int HEADER = 117;

    private final @Nullable CarEntity car;
    private final Container boot;
    private final SimpleContainer can = new SimpleContainer(1);
    private final int rows;
    private boolean pouring;
    /**
     * Top speed in tenths of a block a second, and seconds from standing to top speed in tenths. Then the tread left on
     * the tyres in percent. Worked out on the server, which has the part numbers (a data pack may change them), and sent to the screen.
     */
    private final net.minecraft.world.inventory.ContainerData performance = new net.minecraft.world.inventory.SimpleContainerData(3);

    /** On the client: the car comes from the entity id the server sent. */
    public CarMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, inventory.player.level().getEntity(buf.readVarInt()) instanceof CarEntity car ? car : null);
    }

    public CarMenu(int id, Inventory inventory, @Nullable CarEntity car) {
        super(ModMenus.CAR.get(), id);
        this.car = car;
        this.rows = car == null ? 0 : car.bootRows();
        // The client has no boot contents of its own; the server's are synced into these slots.
        this.boot = car != null && !car.level().isClientSide() ? car.bootContainer() : new SimpleContainer(rows * 9);
        this.addSlot(new Slot(can, 0, 152, 28) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.FUEL_CAN.get());
            }
        });
        Container radio = car != null && !car.level().isClientSide() ? car.radio() : new SimpleContainer(1);
        this.addSlot(new Slot(radio, 0, 122, 28) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.has(net.minecraft.core.component.DataComponents.JUKEBOX_PLAYABLE);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(boot, row * 9 + column, 8 + column * 18, HEADER + row * 18));
            }
        }
        this.addStandardInventorySlots(inventory, 8, imageHeight() - 82);
        if (car != null && !car.level().isClientSide()) {
            // On a dry road, with the tyres as they are now.
            CarStats.Tuning tuning = TyreStats.current().on(CarStatsLoader.current().tune(car.getBuild()),
                    car.getBuild().wheels(), TyreStats.Surface.CLEAR, car.getWear());
            performance.set(2, CarExtras.tread(car.getWear()));
            performance.set(0, (int) Math.round(tuning.roadSpeed() * 20 * 10));
            performance.set(1, (int) Math.round(tuning.roadSpeed() / Math.max(1.0E-4, tuning.acceleration()) / 20 * 10));
        }
        this.addDataSlots(performance);
    }

    /** Top speed in blocks a second. */
    public double topSpeed() {
        return performance.get(0) / 10.0;
    }

    /** Seconds from standing to top speed. */
    public double toTopSpeed() {
        return performance.get(1) / 10.0;
    }

    /** Tread left on the tyres, in percent, as it was when the screen opened. */
    public int tread() {
        return performance.get(2);
    }

    public @Nullable CarEntity car() {
        return car;
    }

    public int rows() {
        return rows;
    }

    public int imageHeight() {
        return HEADER + rows * 18 + 97;
    }

    @Override
    public void slotsChanged(Container changed) {
        super.slotsChanged(changed);
        if (changed == can && !pouring && car != null && !car.level().isClientSide()) {
            ItemStack stack = can.getItem(0);
            if (stack.is(ModItems.FUEL_CAN.get())) {
                int used = car.addFuel(FuelCanItem.amount(stack));
                if (used > 0) {
                    pouring = true;
                    can.setItem(0, FuelCanItem.after(stack, used));
                    pouring = false;
                }
            }
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (car == null) {
            return false;
        }
        if (id == LIGHTS) {
            car.toggleLights();
        } else if (id == DOORS) {
            car.toggleDoors();
        } else if (id == RADIO) {
            car.playRadio(car.radioSince() == 0);
        } else {
            return false;
        }
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // An unpoured can goes back to the player.
        if (!player.level().isClientSide() && !can.getItem(0).isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), can.removeItemNoUpdate(0));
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
        int own = BOOT + rows * 9;
        boolean moved = index < own ? this.moveItemStackTo(stack, own, this.slots.size(), true)
                : this.moveItemStackTo(stack, BOOT - 1, own, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return car != null && !car.isRemoved() && player.getVehicle() == car && !car.lockedFor(player);
    }
}
