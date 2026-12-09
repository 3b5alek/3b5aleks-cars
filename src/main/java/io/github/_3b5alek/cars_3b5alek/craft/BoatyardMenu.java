package io.github._3b5alek.cars_3b5alek.craft;

import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The boatyard screen's rules: seven part slots and three buttons. The server decides everything. */
public class BoatyardMenu extends AbstractContainerMenu {
    public static final int SLOTS = BoatyardBlockEntity.SLOTS;
    public static final int SLOT_X = 12;
    public static final int SLOT_STEP = 22;
    public static final int SLOT_Y = 20;
    public static final int INVENTORY_Y = 108;

    public static final int LAUNCH = 0;
    public static final int BRING_IN = 1;
    public static final int TAKE_APART = 2;

    /** Numbers for the screen: four bars out of 100, the fuel percent, whether it runs, and a notice. */
    public static final int RATINGS = 4;
    private static final int FUEL = RATINGS;
    private static final int READY = FUEL + 1;
    private static final int NOTICE = READY + 1;
    private static final int NUMBERS = NOTICE + 1;

    private final Container parts;
    private final ContainerData data;
    private final @Nullable BoatyardBlockEntity yard;
    private int notice;

    /** On the client. */
    public BoatyardMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SLOTS), null, new SimpleContainerData(NUMBERS));
    }

    /** On the server. */
    BoatyardMenu(int id, Inventory inventory, BoatyardBlockEntity yard) {
        this(id, inventory, yard, yard, null);
    }

    private BoatyardMenu(int id, Inventory inventory, Container parts, @Nullable BoatyardBlockEntity yard,
            @Nullable ContainerData clientData) {
        super(ModMenus.BOATYARD.get(), id);
        this.parts = parts;
        this.yard = yard;
        this.data = clientData != null ? clientData : serverData();
        for (int i = 0; i < SLOTS; i++) {
            int index = i;
            this.addSlot(new Slot(parts, i, SLOT_X + i * SLOT_STEP, SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return BoatyardBlockEntity.accepts(BoatyardMenu.this.parts, index, stack);
                }

                @Override
                public boolean mayPickup(Player player) {
                    return BoatyardBlockEntity.mayRemove(BoatyardMenu.this.parts, index);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, INVENTORY_Y);
        this.addDataSlots(data);
    }

    private ContainerData serverData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index == NOTICE) {
                    return notice;
                }
                BoatType type = BoatyardBlockEntity.hull(parts);
                if (type == null || yard == null) {
                    return 0;
                }
                BoatStats stats = BoatStatsLoader.current();
                BoatBuild build = BoatyardBlockEntity.build(parts);
                return switch (index) {
                    // Against the best any boat can do.
                    case 0 -> share(stats.topSpeed(type, build), 1.1);
                    case 1 -> share(stats.push(type, build), 0.036);
                    case 2 -> share(stats.turn(type, build), 6.5);
                    case 3 -> share(stats.toughness(build), stats.toughness(new BoatBuild(0, 0, 0, 3, 0, 0)));
                    case FUEL -> build.tank() == 0 ? 0 : stats.percent(build, yard.fuel());
                    case READY -> build.runs(type) ? 1 : 0;
                    default -> 0;
                };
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

    private static int share(double value, double most) {
        return (int) Math.clamp(Math.round(value * 100 / most), 1, 100);
    }

    public int rating(int index) {
        return data.get(index);
    }

    public int fuelPercent() {
        return data.get(FUEL);
    }

    public boolean ready() {
        return data.get(READY) == 1;
    }

    public int notice() {
        return data.get(NOTICE);
    }

    public @Nullable BoatType hull() {
        return BoatyardBlockEntity.hull(parts);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (yard == null || player.isSpectator()) {
            return false;
        }
        switch (button) {
            case LAUNCH -> notice = yard.launch(player.level());
            case BRING_IN -> notice = yard.bringIn(player.level());
            case TAKE_APART -> {
                notice = BoatyardBlockEntity.NOTHING_WRONG;
                // The hull last, though by then nothing minds the order.
                for (int i = SLOTS - 1; i >= 0; i--) {
                    ItemStack stack = parts.removeItemNoUpdate(i);
                    if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                        player.drop(stack, false, Prediction.PREDICTED);
                    }
                }
                parts.setChanged();
            }
            default -> {
                return false;
            }
        }
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < SLOTS ? this.moveItemStackTo(stack, SLOTS, this.slots.size(), true)
                : this.moveItemStackTo(stack, 0, SLOTS, false);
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
        return parts.stillValid(player);
    }
}
