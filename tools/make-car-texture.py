"""Writes the stand-in car textures. The offsets match CarModel.java."""
from pathlib import Path
from PIL import Image, ImageDraw

ASSETS = Path(__file__).parent.parent / "src/main/resources/assets/cars_3b5alek/textures"
RED, DARK, FLOOR = (176, 46, 38), (36, 36, 40), (70, 70, 76)
TYRE, SEAT, CHROME = (28, 28, 30), (112, 78, 52), (160, 164, 170)
LIGHT, TAIL = (255, 236, 160), (230, 40, 30)

# name: (u, v, width, height, depth, colour)
BOXES = {
    "floor": (0, 0, 26, 3, 44, FLOOR),
    "hood": (0, 48, 26, 7, 14, RED),
    "trunk": (84, 48, 26, 7, 10, RED),
    "door": (0, 72, 3, 7, 20, RED),
    "seat_back": (80, 72, 20, 9, 3, SEAT),
    "windshield_bar": (128, 72, 26, 1, 2, CHROME),
    "post": (188, 72, 2, 5, 2, CHROME),
    "headlight": (200, 72, 4, 3, 1, LIGHT),
    "taillight": (212, 72, 4, 3, 1, TAIL),
    "wheel": (50, 72, 4, 10, 10, TYRE),
}


def shade(colour, by):
    return tuple(max(0, min(255, c + by)) for c in colour) + (255,)


def faces(u, v, w, h, d):
    """The six rectangles one box uses, as Minecraft unwraps it, each with its brightness."""
    return [((u + d, v), (w, d), 14), ((u + d + w, v), (w, d), -30),
            ((u, v + d), (d, h), -8), ((u + d, v + d), (w, h), 0),
            ((u + d + w, v + d), (d, h), -8), ((u + 2 * d + w, v + d), (w, h), -4)]


def main():
    sheet = Image.new("RGBA", (256, 128), (0, 0, 0, 0))
    draw = ImageDraw.Draw(sheet)
    for name, (u, v, w, h, d, colour) in BOXES.items():
        for (x, y), (fw, fh), light in faces(u, v, w, h, d):
            draw.rectangle([x, y, x + fw - 1, y + fh - 1], fill=shade(colour, light))
            if fw > 2 and fh > 2:
                draw.rectangle([x, y, x + fw - 1, y + fh - 1], outline=shade(colour, light - 22))
        if name == "wheel":
            for x in (u, u + d + w):  # a hubcap on both outer sides
                draw.rectangle([x + 3, v + d + 3, x + 6, v + d + 6], fill=CHROME + (255,))
    (ASSETS / "entity").mkdir(parents=True, exist_ok=True)
    sheet.save(ASSETS / "entity/car.png")

    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(icon)
    draw.rectangle([1, 8, 14, 11], fill=shade(RED, 0))
    draw.rectangle([5, 5, 5, 7], fill=shade(CHROME, 0))
    draw.rectangle([10, 6, 11, 7], fill=shade(SEAT, 0))
    for x in (2, 10):
        draw.rectangle([x, 10, x + 3, 13], fill=shade(TYRE, 0))
        draw.rectangle([x + 1, 11, x + 2, 12], fill=shade(CHROME, 0))
    draw.point((1, 9), fill=shade(LIGHT, 0))
    draw.point((14, 9), fill=shade(TAIL, 0))
    icon.save(ASSETS / "item/car.png")


if __name__ == "__main__":
    main()
