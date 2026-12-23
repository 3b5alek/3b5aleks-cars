package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModEntities;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

/** Sets a car down on the block that was clicked, facing the way the player faces. */
public class CarItem extends Item {
    public CarItem(Item.Properties properties) {
        super(properties);
    }

    public static ItemStack stack(CarBuild build) {
        return stack(build, CarExtras.NEW);
    }

    public static CarExtras extras(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CAR_EXTRAS.get(), CarExtras.NEW);
    }

    public static ItemStack stack(CarBuild build, CarExtras extras) {
        ItemStack stack = new ItemStack(ModItems.CAR.get());
        stack.set(ModDataComponents.CAR_BUILD.get(), build.pack());
        // Each body has its own icon, marked when the car is one of the ready-made sets.
        CarSet set = CarSet.of(build);
        String icon = "car_" + build.body().id
                + (set == null || set == CarSet.STANDARD ? "" : "_" + set.id());
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(CarsMod.MODID, icon));
        if (!extras.equals(CarExtras.NEW)) {
            stack.set(ModDataComponents.CAR_EXTRAS.get(), extras);
        }
        return stack;
    }

    public static CarBuild build(ItemStack stack) {
        return CarBuild.unpack(stack.getOrDefault(ModDataComponents.CAR_BUILD.get(), 0));
    }

    public static Component name(CarBody body) {
        return Component.translatable("car." + CarsMod.MODID + "." + body.id);
    }

    /** "Sedan", or "Sedan (Speed set)" for one of the ready-made forms. */
    @Override
    public Component getName(ItemStack stack) {
        CarBuild build = build(stack);
        CarSet set = CarSet.of(build);
        return set == null || set == CarSet.STANDARD ? name(build.body())
                : Component.translatable("car_set." + CarsMod.MODID + "." + set.id(), name(build.body()));
    }

    /** Lists the parts, so cars with the same body can be told apart. */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        CarBuild build = build(stack);
        String plate = extras(stack).plate();
        if (!plate.isEmpty()) {
            lines.accept(line("plate", plate));
        }
        int paint = extras(stack).paint();
        if (paint > 0) {
            lines.accept(line("paint", Component.translatable(
                    "color.minecraft." + net.minecraft.world.item.DyeColor.byId(paint - 1).getName())));
        }
        if (extras(stack).lock().id() != 0) {
            lines.accept(line(extras(stack).lock().locked() ? "locked" : "keyed"));
        }
        lines.accept(line("wheels." + build.wheels()));
        if (extras(stack).wear() > 0) {
            lines.accept(line("tread", CarExtras.tread(extras(stack).wear())));
        }
        lines.accept(line("engine", build.engine()));
        if (build.gearbox() > 1) {
            lines.accept(line("gearbox", build.gearbox()));
        }
        if (build.tank() > 1) {
            lines.accept(line("tank", build.tank()));
        }
        if (build.turbo() > 0) {
            lines.accept(line("turbo", build.turbo()));
        }
        if (build.spoiler() > 0) {
            lines.accept(line("spoiler", build.spoiler()));
        }
        if (build.panels() > 0) {
            lines.accept(line("panels", build.panels()));
        }
        if (build.storage() > 0) {
            lines.accept(line("storage", build.storage()));
        }
    }

    private static Component line(String part, Object... level) {
        return Component.translatable("car_part." + CarsMod.MODID + "." + part, level).withStyle(ChatFormatting.GRAY);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        CarEntity car = ModEntities.CAR.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (car == null) {
            return InteractionResult.FAIL;
        }
        car.setBuild(build(context.getItemInHand()));
        car.setExtras(extras(context.getItemInHand()));
        // A name given in an anvil or kept from before.
        car.setCustomName(context.getItemInHand().get(DataComponents.CUSTOM_NAME));
        Vec3 at = context.getClickLocation();
        car.snapTo(at.x, at.y, at.z, context.getRotation(), 0);
        if (!level.noCollision(car, car.getBoundingBox()) || !CarEntity.boxes(car.getBuild(), at, car.getYRot())
                .stream().allMatch(box -> level.noCollision(car, box.deflate(1.0E-5)))) {
            if (context.getPlayer() != null && !level.isClientSide()) {
                context.getPlayer().sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".no_room"));
            }
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(car);
            level.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, at);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }
}
