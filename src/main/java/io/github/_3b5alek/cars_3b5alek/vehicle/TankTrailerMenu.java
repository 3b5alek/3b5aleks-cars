package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** No slots: the tank trailer's screen shows how much fuel it holds and lets go of the truck. */
public class TankTrailerMenu extends AbstractContainerMenu {
    public static final int UNHITCH = 0;

    private final @Nullable TankTrailerEntity trailer;
    private final ContainerData data;

    /** On the client. */
    public TankTrailerMenu(int id, Inventory inventory) {
        super(ModMenus.TANK_TRAILER.get(), id);
        this.trailer = null;
        this.data = new SimpleContainerData(3);
        this.addDataSlots(this.data);
    }

    TankTrailerMenu(int id, TankTrailerEntity trailer) {
        super(ModMenus.TANK_TRAILER.get(), id);
        this.trailer = trailer;
        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    // Hundredths of a bucket: data slots travel as shorts.
                    case 0 -> trailer.fuel() / 10;
                    case 1 -> TankTrailerEntity.CAPACITY / 10;
                    default -> trailer.isHitched() ? 1 : 0;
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
        this.addDataSlots(this.data);
    }

    /** Millibuckets held. */
    public int fuel() {
        return this.data.get(0) * 10;
    }

    public int capacity() {
        return this.data.get(1) * 10;
    }

    public boolean hitched() {
        return this.data.get(2) == 1;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == UNHITCH && this.trailer != null) {
            this.trailer.unhitch();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.trailer == null || !this.trailer.isRemoved() && player.distanceToSqr(this.trailer) < 100;
    }
}
