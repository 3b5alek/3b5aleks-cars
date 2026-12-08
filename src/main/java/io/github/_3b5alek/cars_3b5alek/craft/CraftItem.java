package io.github._3b5alek.cars_3b5alek.craft;

import java.util.function.Supplier;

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

/** Places a boat or plane where the player looks, on water or on ground. */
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
        if (!level.noCollision(craft, craft.getBoundingBox())) {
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
