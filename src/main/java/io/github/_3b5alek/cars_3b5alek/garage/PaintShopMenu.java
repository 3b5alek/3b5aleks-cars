package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import io.github._3b5alek.cars_3b5alek.registry.ModSounds;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The paint shop's rules: a slot for dye, and the car on the floor. A button's number is the paint
 * asked for (0 for the factory paint, else a dye's number + 1); the server checks everything again.
 */
public class PaintShopMenu extends AbstractContainerMenu {
    /** Dye for one coat. */
    public static final int COAT = 2;
    public static final int SLOT_X = 11;
    public static final int SLOT_Y = 68;
    public static final int INVENTORY_X = 38;
    public static final int INVENTORY_Y = 126;

    private final Container dye = new SimpleContainer(1);
    private final ContainerLevelAccess access;
    private final BlockPos bench;
    private final Level level;

    /** On the client, which is only told where the bench is. */
    public PaintShopMenu(int id, Inventory inventory, BlockPos bench) {
        this(id, inventory, bench, ContainerLevelAccess.NULL);
    }

    PaintShopMenu(int id, Inventory inventory, BlockPos bench, ContainerLevelAccess access) {
        super(ModMenus.PAINT_SHOP.get(), id);
        this.access = access;
        this.bench = bench;
        this.level = inventory.player.level();
        this.addSlot(new Slot(this.dye, 0, SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.has(DataComponents.DYE);
            }
        });
        this.addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
    }

    /** The car on the floor, if there is one. Works on the client too, for the picture. */
    public @Nullable CarEntity car() {
        BlockState state = this.level.getBlockState(this.bench);
        return state.is(ModBlocks.PAINT_SHOP.get()) ? BenchBlock.carOnFloor(this.level, this.bench, state) : null;
    }

    /** The paint the dye in the slot makes, or 0 with none. */
    public int dyePaint() {
        DyeColor colour = this.dye.getItem(0).get(DataComponents.DYE);
        return colour == null ? 0 : colour.getId() + 1;
    }

    /** Whether there is dye for a coat of this paint. The factory paint is free, and so is all of it in creative. */
    public boolean canPay(Player player, int paint) {
        return paint == 0 || player.hasInfiniteMaterials()
                || dyePaint() == paint && this.dye.getItem(0).getCount() >= COAT;
    }

    @Override
    public boolean clickMenuButton(Player player, int paint) {
        if (paint < 0 || paint >= CarExtras.PAINTS || !(player.level() instanceof ServerLevel server)
                || player.isSpectator() || !stillValid(player) || !canPay(player, paint)) {
            return false;
        }
        CarEntity car = car();
        if (car == null || car.lockedFor(player) || car.getPaint() == paint) {
            return false;
        }
        if (paint != 0 && !player.hasInfiniteMaterials()) {
            this.dye.removeItem(0, COAT);
        }
        car.setPaint(paint);
        server.playSound(null, car.blockPosition(), ModSounds.SPRAY.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        int mist = paint == 0 ? 0xE8E8E8 : DyeColor.byId(paint - 1).getTextureDiffuseColor() & 0xFFFFFF;
        server.sendParticles(new DustParticleOptions(mist, 1.6F), car.getX(), car.getY() + 1.0, car.getZ(), 70,
                1.1, 0.5, 1.1, 0.02);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index == 0 ? this.moveItemStackTo(stack, 1, this.slots.size(), true)
                : this.moveItemStackTo(stack, 0, 1, false);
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
        return stillValid(this.access, player, ModBlocks.PAINT_SHOP.get());
    }

    /** Gives the dye back. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((where, pos) -> this.clearContainer(player, this.dye));
    }
}
