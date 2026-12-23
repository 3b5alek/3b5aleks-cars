"""
Marks which colours of each vehicle model are its paint, so the paint shop can give the car a new
colour and keep the light and dark shades of the old one.

    python tools/mark-paint.py           # writes "paint" into every vehicle model
    python tools/mark-paint.py --check   # only prints what it would mark

Each model gets "paint": one number per palette entry, 0 for "not paint" and otherwise how bright
that entry is against the factory paint, in percent (100 = the paint itself, 60 = a shadow line).
The factory paint is the colour most of the painted parts are drawn in. An entry counts as paint
when it is exactly a shade of it (every channel within 2) on a part that is painted at the factory:
the panels, the frame, doors, spoiler, boot and the tank shell. Wheels, glass, seats, lamps and the
engine never change colour, and neither do grey parts such as bumpers, which on a grey car would
otherwise look like shades of the paint.
"""
import json
import sys
from pathlib import Path

MODELS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/cars_3b5alek/car_models"
NOT_VEHICLES = {"garage", "barrier_arm", "loading_arm", "tank_trailer", "paint_shop"}
# CarShape's groups: frame, tank, panels, spoiler, storage, left and right door.
PAINTED_GROUPS = {0, 3, 5, 13, 14, 17, 18}
# The kit's grey and black parts; a shade of a grey paint that lands on one of these stays as it is.
NEUTRALS = {(150, 154, 162), (210, 214, 222), (58, 58, 64), (30, 30, 34), (36, 36, 40), (24, 24, 27), (118, 120, 126),
            (42, 44, 50), (70, 72, 80), (40, 42, 48), (62, 64, 72), (238, 238, 228), (189, 193, 200), (66, 66, 72),
            (26, 26, 30), (70, 70, 76), (24, 24, 28), (60, 60, 66)}


def colour(argb):
    return argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >> 24 & 255


def boxes(numbers):
    for i in range(0, len(numbers), 7):
        x, y, z, w, h, d, p = numbers[i:i + 7]
        yield w * h * d, p


def factory_paint(model):
    """The opaque colour drawn on most of the painted parts, by volume."""
    groups = model["groups"]
    counts = {}
    lists = [model["body"]] + [patch.get("set", []) for patch in model["patches"].values()]
    for numbers in lists:
        for size, p in boxes(numbers):
            r, g, b, a = colour(model["palette"][p])
            if a == 255 and groups[p] in (0, 5, 17, 18) and (r, g, b) not in NEUTRALS:
                counts[(r, g, b)] = counts.get((r, g, b), 0) + size
    return max(counts, key=counts.get) if counts else None


def shade_of(c, paint):
    """How bright c is against the paint, in percent, if c is that paint made lighter or darker."""
    best, error = 0, 3
    for percent in range(40, 131):
        worst = max(abs(round(paint[i] * percent / 100) - c[i]) for i in range(3))
        if worst < error or worst == error and best and abs(percent - 100) < abs(best - 100):
            best, error = percent, worst
    return best


def mark(model):
    paint = factory_paint(model)
    marks = []
    for p, argb in enumerate(model["palette"]):
        r, g, b, a = colour(argb)
        ok = paint is not None and a == 255 and model["groups"][p] in PAINTED_GROUPS and (r, g, b) not in NEUTRALS
        marks.append(shade_of((r, g, b), paint) if ok else 0)
    return paint, marks


def mark_file(path, check=False):
    model = json.loads(path.read_text(encoding="utf-8"))
    paint, marks = mark(model)
    shades = sorted({m for m in marks if m})
    print(f"{path.stem:16} paint {paint}  {sum(1 for m in marks if m)} entries, shades {shades}")
    if not check:
        model["paint"] = marks
        path.write_text(json.dumps(model, separators=(",", ":")), encoding="utf-8")


def main():
    for path in sorted(MODELS.glob("*.json")):
        if path.stem not in NOT_VEHICLES:
            mark_file(path, "--check" in sys.argv)


if __name__ == "__main__":
    main()
