package io.github._3b5alek.cars_3b5alek.garage;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The red toolbox workbench, two blocks long. Using it opens the garage screen, and the car in the
 * screen's slots stands on the 3 by 5 floor on the side the bench faces. Using a broken part on it
 * mends the part; using a car item on an empty holder takes that car apart on it.
 */
public class GarageBenchBlock extends BenchBlock {
    public GarageBenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(SIDE) ? null : new GarageBlockEntity(pos, state);
    }

    private static @Nullable GarageBlockEntity garage(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(mainHalf(pos, state)) instanceof GarageBlockEntity found ? found : null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof BrokenPartItem broken) {
            if (!level.isClientSide()) {
                repair(stack, broken.kind, level, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
        // A worn wheel gets new tread for the same material as a broken one.
        if (stack.getItem() instanceof CarPartItem wheel && CarPartItem.wear(stack) > 0) {
            if (!level.isClientSide()) {
                repair(stack, wheel.kind, level, pos, player);
            }
            return InteractionResult.SUCCESS;
        }
        GarageBlockEntity garage = garage(level, pos, state);
        if (!level.isClientSide() && stack.getItem() instanceof CarItem && CarItem.extras(stack).lock().stops(player)) {
            player.sendOverlayMessage(text("locked"));
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide() && garage != null && stack.getItem() instanceof CarItem
                && !garage.takes(CarItem.build(stack).body())) {
            player.sendOverlayMessage(text("too_big"));
            return InteractionResult.SUCCESS;
        }
        // A whole car in the hand goes straight onto an empty holder, then the screen shows it.
        if (!level.isClientSide() && garage != null && stack.getItem() instanceof CarItem
                && garage.assembly().isEmpty()) {
            garage.hold(CarItem.build(stack), CarItem.extras(stack));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.3F, 1.6F);
        }
        return open(level, garage, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return open(level, garage(level, pos, state), player);
    }

    /** Nobody breaks a bench to get at a locked car on it, unless they carry its key. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(mainHalf(pos, state)) instanceof GarageBlockEntity garage
                && garage.extras().lock().stops(player) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    private static InteractionResult open(Level level, @Nullable GarageBlockEntity garage, Player player) {
        if (!level.isClientSide() && garage != null && garage.extras().lock().stops(player)) {
            player.sendOverlayMessage(text("locked"));
        } else if (!level.isClientSide() && garage != null) {
            player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new GarageMenu(id, inventory, garage),
                    text("title")), garage.getBlockPos());
        }
        return InteractionResult.SUCCESS;
    }

    /** Mends one broken part in the player's hand, taking the material out of their inventory. */
    private static void repair(ItemStack stack, CarPartKind kind, Level level, BlockPos pos, Player player) {
        RepairCosts.Cost cost = RepairCosts.of(kind);
        if (cost == null) {
            player.sendOverlayMessage(text("cannot_repair"));
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            Inventory inventory = player.getInventory();
            if (inventory.countItem(cost.item()) < cost.count()) {
                player.sendOverlayMessage(text("repair_needs", cost.count(), new ItemStack(cost.item()).getHoverName()));
                return;
            }
            int left = cost.count();
            for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
                ItemStack there = inventory.getItem(slot);
                if (there.is(cost.item())) {
                    left -= there.split(Math.min(left, there.getCount())).getCount();
                }
            }
        }
        stack.consume(1, player);
        give(level, player, kind);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.4F, 1.4F);
        player.sendOverlayMessage(text("repaired"));
    }

    private static void give(Level level, Player player, CarPartKind part) {
        ItemStack stack = new ItemStack(ModItems.part(part));
        if (!player.getInventory().add(stack)) {
            Containers.dropItemStack(level, player.getX(), player.getY(), player.getZ(), stack);
        }
    }

    /** Takes the finished car off the holder and makes it real. False if something is in the way. */
    static boolean release(Level level, GarageBlockEntity garage) {
        CarEntity car = ModEntities.CAR.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (car == null) {
            return false;
        }
        car.setBuild(garage.assembly().build());
        car.setExtras(garage.extras());
        Vec3 at = garage.carPosition();
        car.snapTo(at.x, at.y, at.z, garage.carYaw(), 0);
        if (!CarEntity.boxes(car.getBuild(), at, car.getYRot()).stream()
                .allMatch(box -> level.noCollision(car, box.deflate(1.0E-5)))) {
            return false;
        }
        level.addFreshEntity(car);
        garage.assembly().clear();
        garage.changed();
        return true;
    }

    /** The car standing on this bench's floor, if one is. */
    static @Nullable CarEntity carOnFloor(Level level, GarageBlockEntity garage) {
        return carOnFloor(level, garage.getBlockPos(), garage.getBlockState());
    }

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("garage." + CarsMod.MODID + "." + key, values);
    }
}
