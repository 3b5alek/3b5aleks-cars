package io.github._3b5alek.cars_3b5alek.money;

import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.registry.ModMenus;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The dealer's rules. The screen shows the prices the server sent and asks by button number; the server works out
 * the price and checks the goods and the coins itself for everything.
 */
public class DealerMenu extends AbstractContainerMenu {
    /** Button numbers: plus a body's number, a part's, a slot of the player's inventory, or an offer's. */
    public static final int BUY_CAR = 1000;
    public static final int BUY_PART = 2000;
    public static final int SELL_ONE = 3000;
    public static final int SELL_ALL = 4000;
    public static final int TAKE = 5000;
    public static final int DROP = 6000;
    public static final int HAND_IN = 6001;

    public static final int INVENTORY_X = 39;
    public static final int INVENTORY_Y = 117;

    private final PriceList.Goods goods;
    private final ContainerLevelAccess access;
    private List<DealerStatePayload.Row> jobs = List.of();

    /** On the client. */
    public DealerMenu(int id, Inventory inventory, FriendlyByteBuf opening) {
        this(id, inventory, PriceList.Goods.STREAM_CODEC.decode(opening), ContainerLevelAccess.NULL);
    }

    DealerMenu(int id, Inventory inventory, PriceList.Goods goods, ContainerLevelAccess access) {
        super(ModMenus.DEALER.get(), id);
        this.goods = goods;
        this.access = access;
        this.addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
    }

    public PriceList.Goods goods() {
        return this.goods;
    }

    public List<DealerStatePayload.Row> jobs() {
        return this.jobs;
    }

    public void showJobs(List<DealerStatePayload.Row> rows) {
        this.jobs = rows;
    }

    /** The job in hand first if it is from another day, then today's offers, as many as fit. */
    void sendJobs(ServerPlayer player) {
        this.access.execute((level, pos) -> {
            if (!(level instanceof ServerLevel server)) {
                return;
            }
            JobBoard board = JobBoard.get(server);
            Job mine = board.job(player);
            List<DealerStatePayload.Row> rows = new ArrayList<>();
            boolean listed = false;
            for (Job offer : board.offers(server, pos, player)) {
                boolean same = mine != null && mine.day() == offer.day() && mine.number() == offer.number();
                listed |= same;
                rows.add(new DealerStatePayload.Row(same ? mine : offer, same ? DealerStatePayload.State.MINE
                        : board.isDone(server, player, offer.number()) ? DealerStatePayload.State.DONE
                                : DealerStatePayload.State.OPEN));
            }
            if (mine != null && !listed) {
                rows.addFirst(new DealerStatePayload.Row(mine, DealerStatePayload.State.MINE));
            }
            this.jobs = List.copyOf(rows.subList(0, Math.min(JobBoard.OFFERS, rows.size())));
            PacketDistributor.sendToPlayer(player, new DealerStatePayload(this.containerId, this.jobs));
        });
    }

    @Override
    public boolean clickMenuButton(Player who, int id) {
        if (!(who instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level) || player.isSpectator()
                || !stillValid(player)) {
            return false;
        }
        // The prices this screen opened with, on the server's own copy: what the player sees is what they pay.
        PriceList.Goods now = this.goods;
        if (id >= BUY_CAR && id < BUY_CAR + CarBody.values().length) {
            CarBuild build = CarBuild.basic(CarBody.values()[id - BUY_CAR]);
            return buy(level, player, CarItem.stack(build), now.car(build));
        }
        if (id >= BUY_PART && id < BUY_PART + CarPartKind.values().length) {
            CarPartKind kind = CarPartKind.values()[id - BUY_PART];
            return buy(level, player, new ItemStack(ModItems.part(kind)), now.part(kind));
        }
        int slots = player.getInventory().getContainerSize();
        if (id >= SELL_ONE && id < SELL_ONE + slots) {
            return sell(level, player, id - SELL_ONE, false, now);
        }
        if (id >= SELL_ALL && id < SELL_ALL + slots) {
            return sell(level, player, id - SELL_ALL, true, now);
        }
        return this.access.evaluate((where, pos) -> {
            JobBoard board = JobBoard.get(level);
            boolean changed = false;
            if (id >= TAKE && id < TAKE + JobBoard.OFFERS) {
                changed = board.take(level, pos, player, id - TAKE);
            } else if (id == DROP) {
                board.drop(player);
                changed = true;
            } else if (id == HAND_IN) {
                changed = board.handIn(level, player);
            }
            sendJobs(player);
            return changed;
        }, false);
    }

    private static boolean buy(ServerLevel level, ServerPlayer player, ItemStack goods, int price) {
        if (price <= 0 || !player.hasInfiniteMaterials() && !Coins.take(player, price)) {
            return false;
        }
        if (!player.getInventory().add(goods)) {
            player.drop(goods, false, Prediction.PREDICTED);
        }
        ring(level, player);
        return true;
    }

    private static boolean sell(ServerLevel level, ServerPlayer player, int slot, boolean all, PriceList.Goods now) {
        ItemStack stack = player.getInventory().getItem(slot);
        int count = all ? stack.getCount() : 1;
        int coins = stack.isEmpty() ? 0 : now.offer(stack, count);
        if (coins <= 0) {
            return false;
        }
        player.getInventory().removeItem(slot, count);
        Coins.give(player, coins);
        ring(level, player);
        return true;
    }

    private static void ring(ServerLevel level, Player player) {
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 0.8F);
    }

    /** Only the player's own slots: from the pack to the hotbar and back. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!(index < 27 ? this.moveItemStackTo(stack, 27, 36, false) : this.moveItemStackTo(stack, 0, 27, false))) {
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
        return stillValid(this.access, player, ModBlocks.DEALER_DESK.get());
    }
}
