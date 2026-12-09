package io.github._3b5alek.cars_3b5alek.client.road;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.road.SignDesign;
import io.github._3b5alek.cars_3b5alek.road.SignDesign.Colour;
import io.github._3b5alek.cars_3b5alek.road.SignDesign.Shape;
import io.github._3b5alek.cars_3b5alek.road.SignDesign.Symbol;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.Identifier;

/**
 * Where everything on a sign's face goes, in face pixels (64 to a block, y down from the top left).
 * The world renderer and the Sign Maker's preview both draw from this, so they always agree.
 * Shapes are white masks (tools/make-street-blocks.py) tinted by colour; text is the game font.
 */
public final class SignLayout {
    public static final int UNIT = 64;
    private static final int INK = 0xFF202024;
    private static final int PAPER = 0xFFF8F8F4;
    private static final int GLYPH = 8;

    /** A tinted texture over a rectangle, turned in quarter turns clockwise. */
    public record Layer(Identifier texture, float x, float y, float w, float h, int argb, int turns) {
    }

    /** One line of text: x is its middle when centred, else its left; y is its top. */
    public record Line(String text, float x, float y, float scale, int argb, boolean centred) {
    }

    public record Face(int width, int height, List<Layer> layers, List<Line> lines) {
    }

    private static final Map<SignDesign, Face> CACHE = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<SignDesign, Face> eldest) {
            return size() > 256;
        }
    };

    private SignLayout() {
    }

    public static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CarsMod.MODID, "textures/entity/road_sign/" + name + ".png");
    }

    /** The plain metal back, the same outline as the face. */
    public static Identifier back(Shape shape) {
        return texture(shape.getSerializedName() + "_outer");
    }

    public static Face of(SignDesign design) {
        return CACHE.computeIfAbsent(design, d -> build(d, Minecraft.getInstance().font));
    }

    private static Face build(SignDesign design, Font font) {
        Shape shape = design.shape();
        int w = shape.width * UNIT;
        int h = shape.height * UNIT;
        Colour colour = design.colour();
        int rim;
        int fill;
        int content;
        if (design.filled()) {
            rim = colour == Colour.WHITE ? INK : PAPER;
            fill = colour.argb;
            content = colour.light ? INK : PAPER;
        } else {
            rim = colour.argb;
            fill = colour == Colour.WHITE ? 0xFFE2E2DC : PAPER;
            content = INK;
        }
        String name = shape.getSerializedName();
        List<Layer> layers = new ArrayList<>();
        List<Line> lines = new ArrayList<>();
        layers.add(new Layer(texture(name + "_outer"), 0, 0, w, h, rim, 0));
        layers.add(new Layer(texture(name + (design.filled() ? "_rim" : "_ring")), 0, 0, w, h, fill, 0));
        List<String> text = design.lines().stream().filter(line -> !line.isEmpty()).toList();
        if (shape.board()) {
            board(design, font, w, h, content, layers, lines, text);
        } else {
            small(design, font, h, content, layers, lines, text);
        }
        return new Face(w, h, List.copyOf(layers), List.copyOf(lines));
    }

    /** The middle and size of the space inside each small shape, as parts of its height. */
    private static float[] inside(Shape shape) {
        return switch (shape) {
            case CIRCLE -> new float[] {0.5F, 0.5F, 0.6F};
            case TRIANGLE -> new float[] {0.5F, 0.63F, 0.42F};
            case GIVE_WAY -> new float[] {0.5F, 0.35F, 0.42F};
            case OCTAGON -> new float[] {0.5F, 0.5F, 0.72F};
            case DIAMOND -> new float[] {0.5F, 0.5F, 0.46F};
            default -> new float[] {0.5F, 0.5F, 0.72F};
        };
    }

    private static void small(SignDesign design, Font font, int h, int content, List<Layer> layers, List<Line> lines,
            List<String> text) {
        float[] in = inside(design.shape());
        float cx = in[0] * h;
        float cy = in[1] * h;
        float size = in[2] * h;
        Symbol symbol = design.symbol();
        switch (symbol) {
            case NUMBER -> {
                String number = design.line(0).isEmpty() ? "?" : design.line(0);
                float scale = Math.min(size * 0.92F / Math.max(1, font.width(number)), size * 0.62F / GLYPH);
                lines.add(new Line(number, cx, cy - GLYPH * scale / 2, scale, content, true));
            }
            case NONE -> stack(font, text, cx, cy, size, size, content, lines, true);
            default -> {
                float box = text.isEmpty() ? size * 0.9F : size * 0.6F;
                float top = text.isEmpty() ? cy - box / 2 : cy - size / 2;
                symbol(font, symbol, cx - box / 2, top, box, content, layers, lines);
                if (!text.isEmpty()) {
                    float rest = size - box;
                    stack(font, text, cx, top + box + rest / 2, size, rest, content, lines, true);
                }
            }
        }
    }

    private static void board(SignDesign design, Font font, int w, int h, int content, List<Layer> layers,
            List<Line> lines, List<String> text) {
        float margin = 0.12F * UNIT;
        float left = margin;
        float areaH = h - 2 * margin;
        Symbol symbol = design.symbol();
        if (symbol != Symbol.NONE && symbol != Symbol.NUMBER) {
            float box = Math.min(areaH, UNIT * 0.8F);
            symbol(font, symbol, left, h / 2.0F - box / 2, box, content, layers, lines);
            left += box + margin * 0.6F;
        }
        float areaW = w - margin - left;
        if (symbol == Symbol.NUMBER && text.isEmpty()) {
            text = List.of("?");
        }
        stack(font, text, left, h / 2.0F, areaW, areaH, content, lines, false);
    }

    /** Lines stacked round a middle height, all at one size that fits the widest. */
    private static void stack(Font font, List<String> text, float x, float middle, float width, float height,
            int content, List<Line> lines, boolean centred) {
        if (text.isEmpty()) {
            return;
        }
        float lineHeight = Math.min(height / text.size(), height * 0.45F);
        float scale = lineHeight * 0.78F / GLYPH;
        for (String line : text) {
            scale = Math.min(scale, width * 0.94F / Math.max(1, font.width(line)));
        }
        float step = GLYPH * scale * 1.3F;
        float top = middle - (step * (text.size() - 1) + GLYPH * scale) / 2;
        for (int i = 0; i < text.size(); i++) {
            lines.add(new Line(text.get(i), x, top + i * step, scale, content, centred));
        }
    }

    private static void symbol(Font font, Symbol symbol, float x, float y, float box, int content, List<Layer> layers,
            List<Line> lines) {
        switch (symbol) {
            case EXCLAIM, PARKING -> {
                String glyph = symbol == Symbol.EXCLAIM ? "!" : "P";
                float scale = box * 0.85F / GLYPH;
                lines.add(new Line(glyph, x + box / 2, y + box / 2 - GLYPH * scale / 2, scale, content, true));
            }
            case ARROW_UP -> layers.add(new Layer(texture("symbol_arrow"), x, y, box, box, content, 0));
            case ARROW_RIGHT -> layers.add(new Layer(texture("symbol_arrow"), x, y, box, box, content, 1));
            case ARROW_LEFT -> layers.add(new Layer(texture("symbol_arrow"), x, y, box, box, content, 3));
            case CAR -> layers.add(new Layer(texture("symbol_car"), x, y, box, box, content, 0));
            case PERSON -> layers.add(new Layer(texture("symbol_person"), x, y, box, box, content, 0));
            case BAR -> layers.add(new Layer(texture("symbol_bar"), x, y, box, box, content, 0));
            default -> {
            }
        }
    }
}
