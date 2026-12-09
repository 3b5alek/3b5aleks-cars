package io.github._3b5alek.cars_3b5alek.road;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.StringUtil;

/**
 * What a road sign shows: a shape, a colour, ring or filled style, a symbol, and up to three lines
 * of text. Kept on the sign item and on the placed sign. Anything read from outside goes through
 * {@link #clean()}, so a sign never holds more text than fits or formatting codes.
 */
public record SignDesign(Shape shape, Colour colour, boolean filled, Symbol symbol, List<String> lines) {
    public static final int LINES = 3;
    public static final int LINE_LENGTH = 20;

    /** The outline, and how many blocks wide and tall the face is. */
    public enum Shape implements StringRepresentable {
        CIRCLE(1, 1), TRIANGLE(1, 1), GIVE_WAY(1, 1), OCTAGON(1, 1), SQUARE(1, 1), DIAMOND(1, 1), BOARD(2, 1),
        BIG_BOARD(3, 2);

        public static final Codec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);
        public final int width;
        public final int height;

        Shape(int width, int height) {
            this.width = width;
            this.height = height;
        }

        /** Iron ingots one sign of this shape costs at the Sign Maker. */
        public int iron() {
            return width * height;
        }

        public boolean board() {
            return this == BOARD || this == BIG_BOARD;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public enum Colour implements StringRepresentable {
        RED(0xFFC81E24, false), BLUE(0xFF1C50AA, false), GREEN(0xFF146E3C, false), YELLOW(0xFFF8C828, true),
        WHITE(0xFFF8F8F4, true), BROWN(0xFF6E4628, false), ORANGE(0xFFF07818, true), BLACK(0xFF202024, false);

        public static final Codec<Colour> CODEC = StringRepresentable.fromEnum(Colour::values);
        public final int argb;
        /** Dark writing reads best on it. */
        public final boolean light;

        Colour(int argb, boolean light) {
            this.argb = argb;
            this.light = light;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** What sits in the middle. NUMBER shows the first line large, as on a speed limit sign. */
    public enum Symbol implements StringRepresentable {
        NONE, NUMBER, ARROW_UP, ARROW_LEFT, ARROW_RIGHT, EXCLAIM, PARKING, CAR, PERSON, BAR;

        public static final Codec<Symbol> CODEC = StringRepresentable.fromEnum(Symbol::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final Codec<SignDesign> CODEC = RecordCodecBuilder.<SignDesign>create(i -> i.group(
            Shape.CODEC.fieldOf("shape").forGetter(SignDesign::shape),
            Colour.CODEC.fieldOf("colour").forGetter(SignDesign::colour),
            Codec.BOOL.optionalFieldOf("filled", false).forGetter(SignDesign::filled),
            Symbol.CODEC.optionalFieldOf("symbol", Symbol.NONE).forGetter(SignDesign::symbol),
            Codec.STRING.listOf().optionalFieldOf("lines", List.of()).forGetter(SignDesign::lines)
    ).apply(i, SignDesign::new)).xmap(SignDesign::clean, d -> d);

    /** Numbers out of range wrap round instead of failing, so a bad packet cannot break anything. */
    private static <E extends Enum<E>> StreamCodec<ByteBuf, E> ordinal(E[] values) {
        return ByteBufCodecs.VAR_INT.map(i -> values[Math.floorMod(i, values.length)], Enum::ordinal);
    }

    public static final StreamCodec<ByteBuf, SignDesign> STREAM_CODEC = StreamCodec.composite(
            ordinal(Shape.values()), SignDesign::shape,
            ordinal(Colour.values()), SignDesign::colour,
            ByteBufCodecs.BOOL, SignDesign::filled,
            ordinal(Symbol.values()), SignDesign::symbol,
            ByteBufCodecs.stringUtf8(LINE_LENGTH * 4).apply(ByteBufCodecs.list(LINES)), SignDesign::lines,
            SignDesign::new).map(SignDesign::clean, d -> d);

    public SignDesign {
        lines = List.copyOf(lines);
    }

    /** Exactly three lines, each short and without formatting codes or control characters. */
    public SignDesign clean() {
        List<String> tidy = new ArrayList<>(LINES);
        for (int i = 0; i < LINES; i++) {
            String line = i < lines.size() ? StringUtil.filterText(lines.get(i)) : "";
            line = line.replace("§", "").strip();
            tidy.add(line.length() > LINE_LENGTH ? line.substring(0, LINE_LENGTH) : line);
        }
        return tidy.equals(lines) ? this : new SignDesign(shape, colour, filled, symbol, tidy);
    }

    public String line(int i) {
        return i < lines.size() ? lines.get(i) : "";
    }

    public SignDesign withShape(Shape value) {
        return new SignDesign(value, colour, filled, symbol, lines);
    }

    public SignDesign withColour(Colour value) {
        return new SignDesign(shape, value, filled, symbol, lines);
    }

    public SignDesign withFilled(boolean value) {
        return new SignDesign(shape, colour, value, symbol, lines);
    }

    public SignDesign withSymbol(Symbol value) {
        return new SignDesign(shape, colour, filled, value, lines);
    }

    public SignDesign withLine(int index, String text) {
        List<String> copy = new ArrayList<>(clean().lines());
        copy.set(index, text);
        return new SignDesign(shape, colour, filled, symbol, copy).clean();
    }

    private static SignDesign of(Shape shape, Colour colour, boolean filled, Symbol symbol, String... lines) {
        return new SignDesign(shape, colour, filled, symbol, List.of(lines)).clean();
    }

    /** A sign that has never been set up: a speed limit of 50. */
    public static final SignDesign DEFAULT = of(Shape.CIRCLE, Colour.RED, false, Symbol.NUMBER, "50");

    /** Ready-made signs in the Sign Maker's Preset list; the key is their name in the language file. */
    public record Preset(String key, SignDesign design) {
    }

    public static final List<Preset> PRESETS = List.of(
            new Preset("speed_30", of(Shape.CIRCLE, Colour.RED, false, Symbol.NUMBER, "30")),
            new Preset("speed_50", DEFAULT),
            new Preset("speed_90", of(Shape.CIRCLE, Colour.RED, false, Symbol.NUMBER, "90")),
            new Preset("speed_120", of(Shape.CIRCLE, Colour.RED, false, Symbol.NUMBER, "120")),
            new Preset("stop", of(Shape.OCTAGON, Colour.RED, true, Symbol.NONE, "STOP")),
            new Preset("give_way", of(Shape.GIVE_WAY, Colour.RED, false, Symbol.NONE)),
            new Preset("no_entry", of(Shape.CIRCLE, Colour.RED, true, Symbol.BAR)),
            new Preset("danger", of(Shape.TRIANGLE, Colour.RED, false, Symbol.EXCLAIM)),
            new Preset("crossing", of(Shape.TRIANGLE, Colour.RED, false, Symbol.PERSON)),
            new Preset("priority", of(Shape.DIAMOND, Colour.YELLOW, true, Symbol.NONE)),
            new Preset("parking", of(Shape.SQUARE, Colour.BLUE, true, Symbol.PARKING)),
            new Preset("ahead", of(Shape.CIRCLE, Colour.BLUE, true, Symbol.ARROW_UP)),
            new Preset("turn_right", of(Shape.CIRCLE, Colour.BLUE, true, Symbol.ARROW_RIGHT)),
            new Preset("direction", of(Shape.BOARD, Colour.GREEN, true, Symbol.ARROW_RIGHT, "Village", "2 km")),
            new Preset("highway", of(Shape.BIG_BOARD, Colour.BLUE, true, Symbol.ARROW_UP, "Highway", "North", "5 km")),
            new Preset("place", of(Shape.BOARD, Colour.YELLOW, true, Symbol.NONE, "Town name")),
            new Preset("sight", of(Shape.BOARD, Colour.BROWN, true, Symbol.NONE, "Old castle", "1 km")));
}
