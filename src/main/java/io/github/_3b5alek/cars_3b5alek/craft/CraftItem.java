package io.github._3b5alek.cars_3b5alek.craft;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Places a boat where the player looks, on water or on ground. */
public class CraftItem extends Item {
    private final Supplier<? extends EntityType<? extends CraftEntity>> type;

    public CraftItem(Supplier<? extends EntityType<? extends CraftEntity>> type, Item.Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResult.PASS;
        }
        CraftEntity craft = type.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (craft == null) {
            return InteractionResult.FAIL;
        }
        Vec3 at = hit.getLocation();
        craft.snapTo(at.x, at.y, at.z, player.getYRot(), 0);
        ItemStack held = player.getItemInHand(hand);
        boolean room = level.noCollision(craft, craft.getBoundingBox());
        if (craft instanceof BoatEntity boat) {
            boat.setBuild(BoatBuild.unpack(held.getOrDefault(ModDataComponents.BOAT_BUILD.get(),
                    BoatBuild.stock(boat.boat()).pack())));
            boat.setFuel(held.getOrDefault(ModDataComponents.CAR_EXTRAS.get(), CarExtras.NEW).fuel());
            boat.setCustomName(held.get(DataComponents.CUSTOM_NAME));
            room = boat.boxes(at, boat.getYRot()).stream()
                    .allMatch(box -> level.noCollision(boat, box.deflate(1.0E-5)));
        }
        if (!room) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".no_room"));
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(craft);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
            held.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
