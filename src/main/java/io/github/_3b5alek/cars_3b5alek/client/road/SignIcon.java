package io.github._3b5alek.cars_3b5alek.client.road;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.road.SignDesign;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What a road sign item's icon is drawn from: its outline picks the picture (one per shape), and
 * its colour tints it. The face is the sign's colour, or white inside a coloured ring.
 */
public final class SignIcon {
    private SignIcon() {
    }

    static SignDesign design(ItemStack stack) {
        SignDesign design = stack.get(ModDataComponents.SIGN_DESIGN.get());
        return design == null ? SignDesign.DEFAULT : design;
    }

    /** The sign's outline, for choosing the icon. */
    public record Shape() implements SelectItemModelProperty<SignDesign.Shape> {
        public static final SelectItemModelProperty.Type<Shape, SignDesign.Shape> TYPE =
                SelectItemModelProperty.Type.create(MapCodec.unit(new Shape()), SignDesign.Shape.CODEC);

        @Override
        public SignDesign.Shape get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                ItemDisplayContext context) {
            return design(stack).shape();
        }

        @Override
        public SelectItemModelProperty.Type<Shape, SignDesign.Shape> type() {
            return TYPE;
        }

        @Override
        public Codec<SignDesign.Shape> valueCodec() {
            return SignDesign.Shape.CODEC;
        }
    }

    /** The rim ({@code inner} false) is always the sign's colour; the face is too, unless it is a ring sign. */
    public record Colour(boolean inner) implements ItemTintSource {
        public static final MapCodec<Colour> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.BOOL.fieldOf("inner").forGetter(Colour::inner)).apply(i, Colour::new));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            SignDesign design = design(stack);
            return inner && !design.filled() ? 0xFFF4F4F0 : design.colour().argb | 0xFF000000;
        }

        @Override
        public MapCodec<Colour> type() {
            return MAP_CODEC;
        }
    }
}
