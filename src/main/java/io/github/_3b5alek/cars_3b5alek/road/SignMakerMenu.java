package io.github._3b5alek.cars_3b5alek.road;

import org.jspecify.annotations.Nullable;

import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Sign Maker's screen, server side. Two uses: at the Sign Maker block (iron in, a sign to copy,
 * the new sign out), and editing a sign already standing (no slots). The client only ever sends a
 * design ({@link SignDesignPayload}); what it costs and what comes out is decided here.
 */
public class SignMakerMenu extends AbstractContainerMenu {
    public static final int IRON = 0;
    public static final int COPY = 1;
    public static final int OUT = 2;
    /** Matched by SignMakerScreen. */
    public static final int[][] PLACES = {{136, 124}, {136, 148}, {216, 136}};
    public static final int INVENTORY_Y = 174;

    private final ContainerLevelAccess access;
    private final Container items;
    /** The standing sign being changed, or null at the Sign Maker. */
    private final @Nullable BlockPos sign;
    private final SignDesign start;

    private SignMakerMenu(int id, Inventory inventory, ContainerLevelAccess access, @Nullable BlockPos sign,
            SignDesign start) {
        super(ModMenus.SIGN_MAKER.get(), id);
        this.access = access;
        this.sign = sign;
        this.start = start;
        this.items = new SimpleContainer(3) {
            @Override
            public void setChanged() {
                super.setChanged();
                SignMakerMenu.this.slotsChanged(this);
            }
        };
        if (sign == null) {
            this.addSlot(new Slot(items, IRON, PLACES[IRON][0], PLACES[IRON][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(Items.IRON_INGOT);
                }
            });
            this.addSlot(new Slot(items, COPY, PLACES[COPY][0], PLACES[COPY][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModItems.ROAD_SIGN.get());
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
            this.addSlot(new Slot(items, OUT, PLACES[OUT][0], PLACES[OUT][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
            this.addStandardInventorySlots(inventory, 8, INVENTORY_Y);
        }
    }

    /** At the Sign Maker block. */
    public static SignMakerMenu maker(int id, Inventory inventory, ContainerLevelAccess access) {
        return new SignMakerMenu(id, inventory, access, null, SignDesign.DEFAULT);
    }

    /** Changing the standing sign at {@code sign}. */
    public static SignMakerMenu editor(int id, Inventory inventory, BlockPos sign, SignDesign design) {
        return new SignMakerMenu(id, inventory, ContainerLevelAccess.NULL, sign, design);
    }

    /** What the client is told on opening: which of the two, and the design to start from. */
    public static void writeOpening(RegistryFriendlyByteBuf buf, @Nullable BlockPos sign, SignDesign design) {
        buf.writeBoolean(sign != null);
        if (sign != null) {
            buf.writeBlockPos(sign);
        }
        SignDesign.STREAM_CODEC.encode(buf, design);
    }

    /** The client's copy of the menu. */
    public static SignMakerMenu fromNetwork(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        BlockPos sign = buf.readBoolean() ? buf.readBlockPos() : null;
        SignDesign design = SignDesign.STREAM_CODEC.decode(buf);
        return new SignMakerMenu(id, inventory, ContainerLevelAccess.NULL, sign, design);
    }

    public boolean editing() {
        return sign != null;
    }

    public SignDesign start() {
        return start;
    }

    /** The design of the sign in the copy slot, if one is there. */
    public @Nullable SignDesign copied() {
        if (editing()) {
            return null;
        }
        return this.slots.get(COPY).getItem().get(ModDataComponents.SIGN_DESIGN.get());
    }

    /** The client asked for this design: make a sign of it, or put it on the standing sign. */
    void apply(ServerPlayer player, SignDesign design) {
        if (!stillValid(player) || player.isSpectator()) {
            return;
        }
        design = design.clean();
        if (sign != null) {
            if (player.level().getBlockEntity(sign) instanceof RoadSignBlockEntity standing
                    && player.level().mayInteract(player, sign)) {
                standing.setDesign(design);
                player.level().playSound(null, sign, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            player.closeContainer();
            return;
        }
        ItemStack iron = items.getItem(IRON);
        int cost = design.shape().iron();
        boolean free = player.hasInfiniteMaterials();
        if (!items.getItem(OUT).isEmpty() || (!free && iron.getCount() < cost)) {
            return;
        }
        if (!free) {
            iron.shrink(cost);
        }
        items.setItem(OUT, RoadSignItem.of(design));
        access.execute((level, pos) -> level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS,
                0.8F, 1.1F));
        broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        if (sign != null) {
            return player.level().getBlockEntity(sign) instanceof RoadSignBlockEntity
                    && player.isWithinBlockInteractionRange(sign, 4.0);
        }
        return stillValid(access, player, ModBlocks.SIGN_MAKER.get());
    }

    /** Like a crafting table, the Sign Maker keeps nothing: what is left goes back to the player. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        if (sign == null) {
            access.execute((level, pos) -> this.clearContainer(player, items));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (editing()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int end = OUT + 1;
        boolean moved;
        if (index < end) {
            moved = this.moveItemStackTo(stack, end, this.slots.size(), true);
        } else if (stack.is(Items.IRON_INGOT)) {
            moved = this.moveItemStackTo(stack, IRON, IRON + 1, false);
        } else if (stack.is(ModItems.ROAD_SIGN.get())) {
            moved = this.moveItemStackTo(stack, COPY, COPY + 1, false);
        } else {
            moved = false;
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }
}
