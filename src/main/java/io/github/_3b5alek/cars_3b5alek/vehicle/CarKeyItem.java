package io.github._3b5alek.cars_3b5alek.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.Comparator;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * A car key. A blank one fits itself to the first car it is used on; from then on it locks and unlocks
 * that car, from beside it or from a little way off. Carrying it is enough to use a locked car.
 */
public class CarKeyItem extends Item {
    /** How far off the key still reaches its car, in blocks. */
    private static final double RANGE = 32;

    /** Which lock a key fits, and the body of the car it was cut for, to tell keys apart. */
    public record Cut(long lock, String body) {
        public static final Codec<Cut> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("lock").forGetter(Cut::lock),
                Codec.STRING.optionalFieldOf("body", "").forGetter(Cut::body)).apply(i, Cut::new));
        public static final StreamCodec<ByteBuf, Cut> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.LONG, Cut::lock, ByteBufCodecs.STRING_UTF8, Cut::body, Cut::new);
    }

    public CarKeyItem(Item.Properties properties) {
        super(properties);
    }

    /** The lock a key fits, or 0 for a blank key or anything else. */
    public static long lockOf(ItemStack stack) {
        Cut cut = stack.is(ModItems.CAR_KEY.get()) ? stack.get(ModDataComponents.KEY_CUT.get()) : null;
        return cut == null ? 0 : cut.lock();
    }

    /** Whether a key for this lock is anywhere on the player. */
    public static boolean carries(Player player, long lock) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (lockOf(inventory.getItem(slot)) == lock) {
                return true;
            }
        }
        return false;
    }

    static ItemStack cutFor(CarEntity car, long lock) {
        ItemStack key = new ItemStack(ModItems.CAR_KEY.get());
        key.set(ModDataComponents.KEY_CUT.get(), new Cut(lock, car.getBuild().body().id));
        return key;
    }

    /** Pressed from afar (or in the driver's seat): the nearest car it fits. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        long lock = lockOf(player.getItemInHand(hand));
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (lock == 0) {
            player.sendOverlayMessage(Component.translatable("key." + CarsMod.MODID + ".car.blank"));
            return InteractionResult.SUCCESS;
        }
        level.getEntitiesOfClass(CarEntity.class, player.getBoundingBox().inflate(RANGE), car -> car.lock().id() == lock)
                .stream().min(Comparator.comparingDouble(player::distanceToSqr))
                .ifPresentOrElse(car -> car.turnKey(player), () -> player.sendOverlayMessage(
                        Component.translatable("key." + CarsMod.MODID + ".car.far")));
        return InteractionResult.SUCCESS;
    }

    /** "Blank Car Key", or "Car Key (Sedan)". */
    @Override
    public Component getName(ItemStack stack) {
        Cut cut = stack.get(ModDataComponents.KEY_CUT.get());
        return cut == null ? Component.translatable("item." + CarsMod.MODID + ".car_key.blank")
                : cut.body().isEmpty() ? super.getName(stack)
                : Component.translatable("item." + CarsMod.MODID + ".car_key.cut",
                        Component.translatable("car." + CarsMod.MODID + "." + RetiredVehicle.renamed(cut.body())));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        String key = stack.has(ModDataComponents.KEY_CUT.get()) ? ".hint" : ".blank.hint";
        lines.accept(Component.translatable("item." + CarsMod.MODID + ".car_key" + key).withStyle(ChatFormatting.GRAY));
    }
}
