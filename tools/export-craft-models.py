"""
Turns the boat drawings (design/drafts/v4/boats.py) into the model files the game loads,
and makes their item icons.

    python export-craft-models.py
"""
import json
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "design/drafts/v4"))
import boats  # noqa: E402

ASSETS = ROOT / "src/main/resources/assets/cars_3b5alek"
GLASS_ALPHA = 115


# Drawn as part of the boat, but swapped by the engine upgrades in the game.
MOTOR = ("motor", "shaft", "prop")


def export(name, make):
    model = make()[0]
    every = {k: (c[0], GLASS_ALPHA if c[2] else 255) for k, c in model.cells.items()}
    motor = {k: every[k] for k, c in model.cells.items() if c[1] in MOTOR}
    cells = {k: v for k, v in every.items() if k not in motor}
    if motor:
        write(f"{name}_engine1", motor)
    write(name, cells)
    icon(name, every)
    print(name, len(cells), "cubes", len(motor), "in the motor")


def write(name, cells):
    assert all(-64 <= v < 192 for key in cells for v in key), f"{name} leaves the game's grid"
    palette, body, done = [], [], set()
    # Runs along z of one colour, to keep the file small.
    for (x, y, z) in sorted(cells):
        if (x, y, z) in done:
            continue
        (rgb, alpha), length = cells[(x, y, z)], 1
        while cells.get((x, y, z + length)) == (rgb, alpha):
            length += 1
        done.update((x, y, z + i) for i in range(length))
        argb = alpha << 24 | int(rgb[0]) << 16 | int(rgb[1]) << 8 | int(rgb[2])
        if argb not in palette:
            palette.append(argb)
        body += [x, y, z, 1, 1, length, palette.index(argb)]
    (ASSETS / "car_models" / f"{name}.json").write_text(
        json.dumps({"palette": palette, "body": body}, separators=(",", ":")) + "\n", encoding="utf-8", newline="\n")


def icon(name, cells):
    """The side view, nose to the left, shrunk to 16 pixels."""
    zs, ys = [k[2] for k in cells], [k[1] for k in cells]
    first, top = min(zs), max(ys)
    side = Image.new("RGBA", (max(zs) - first + 1, top - min(ys) + 1))
    for (x, y, z), (rgb, alpha) in sorted(cells.items(), reverse=True):
        side.putpixel((z - first, top - y), (int(rgb[0]), int(rgb[1]), int(rgb[2]), 255))
    scale = 16 / max(side.size)
    small = side.resize((max(1, round(side.width * scale)), max(1, round(side.height * scale))), Image.BOX)
    small.putalpha(small.getchannel("A").point(lambda a: 255 if a > 90 else 0))
    picture = Image.new("RGBA", (16, 16))
    picture.paste(small, ((16 - small.width) // 2, (16 - small.height) // 2))
    picture.save(ASSETS / "textures/item" / f"{name}.png")


for name in ("rowboat", "jet_ski", "speedboat", "fishing_boat", "pontoon", "patrol_boat", "cabin_cruiser",
             "tugboat", "yacht"):
    export(name, boats.speedboat if name == "speedboat" else getattr(boats, "tug" if name == "tugboat" else name))
