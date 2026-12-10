package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/** Puts a tank trailer down where it is used, pointing away from the player; it keeps the fuel it had. */
public class TankTrailerItem extends Item {
    public TankTrailerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        TankTrailerEntity trailer = ModEntities.TANK_TRAILER.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (trailer == null) {
            return InteractionResult.FAIL;
        }
        Vec3 at = context.getClickLocation();
        trailer.snapTo(at.x, at.y, at.z, context.getRotation(), 0);
        trailer.setFuel(context.getItemInHand().getOrDefault(ModDataComponents.TRAILER_FUEL.get(), 0));
        boolean room = level.noCollision(trailer, trailer.getBoundingBox());
        for (int i = 0; i < TankTrailerEntity.BOXES && room; i++) {
            double[] offset = TankTrailerEntity.offset(i, trailer.getYRot());
            double half = TankTrailerEntity.SIDE / 2;
            room = level.noCollision(trailer, new net.minecraft.world.phys.AABB(at.x + offset[0] - half, at.y,
                    at.z + offset[1] - half, at.x + offset[0] + half, at.y + TankTrailerEntity.HEIGHT / 16.0,
                    at.z + offset[1] + half).deflate(1.0E-5));
        }
        if (!room) {
            if (context.getPlayer() != null && !level.isClientSide()) {
                context.getPlayer().sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".no_room"));
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(trailer);
            level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, at);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        int fuel = stack.getOrDefault(ModDataComponents.TRAILER_FUEL.get(), 0);
        lines.accept(Component.translatable("trailer." + CarsMod.MODID + ".holds", fuel / 1000,
                TankTrailerEntity.CAPACITY / 1000).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("trailer." + CarsMod.MODID + ".hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
