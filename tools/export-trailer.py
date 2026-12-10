"""
Writes the voxel model files of the tank trailer (design/drafts/v4/big.py, tank_trailer) and of the
loading arm's upper part (drawn here), in the car model format with only "body" and "palette":

    python tools/export-trailer.py

The arm's lower block is a normal block model, written by make-fuel-blocks.py. Arm grid: the block's
middle is x 8, z 8; the arm reaches toward z below 0, which is the way the block faces.
"""
import importlib.util
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
spec = importlib.util.spec_from_file_location("export_vehicles", ROOT / "tools/export-vehicles.py")
ev = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ev)
import big  # noqa: E402  (on the path through export-vehicles)


YELLOW, DARK, STEEL, BLACK, RED = (214, 170, 40), (58, 58, 64), (140, 144, 154), (30, 30, 34), (184, 40, 36)


def loading_arm():
    """Above the block: the post going on up, the arm out over the trailer and the hose down to its hatch."""
    m = ev.Model()
    m.box("post", 5, 16, 6, 6, 54, 6, YELLOW)
    for y in range(20, 70, 8):
        m.box("post", 5, y, 6, 6, 2, 6, ev.shade(YELLOW, 0.8))
    m.box("joint", 4, 64, 5, 8, 6, 8, DARK)
    m.box("arm", 6, 65, -24, 4, 4, 30, YELLOW)
    m.box("arm", 6, 64, -24, 4, 1, 30, ev.shade(YELLOW, 0.8))
    m.box("brace", 7, 58, 0, 2, 2, 2, DARK)
    for i in range(6):
        m.box("brace", 7, 58 + i, -i, 2, 1, 1, DARK)
    m.box("head", 5, 62, -25, 6, 3, 6, DARK)
    m.box("hose", 7, 58, -23, 2, 4, 2, BLACK)
    m.box("nozzle", 6, 57, -24, 4, 1, 4, STEEL)
    m.box("lamp", 7, 69, -24, 2, 1, 2, RED)
    return m


def write(name, model):
    cells = {k: (*map(int, c[0]), ev.GLASS_ALPHA if c[2] else 255) for k, c in model.cells.items()}
    palette, numbers = [], []
    for *shape, colour in ev.boxes(cells):
        if colour not in palette:
            palette.append(colour)
        numbers += [*shape, palette.index(colour)]
    xs = [x for x, _, _ in cells]
    zs = [z for _, _, z in cells]
    pin = [k for k, c in model.cells.items() if c[1] == "pin"]
    data = {
        "length": max(zs) + 1,
        "width": max(xs) + 1,
        "height": max(y for _, y, _ in cells) + 1,
        "body": numbers,
        "palette": [(a << 24) | (r << 16) | (g << 8) | b for r, g, b, a in palette],
    }
    (ev.MODELS / f"{name}.json").write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")
    ev.close_gaps(ev.MODELS / f"{name}.json")
    if not pin:
        print(name + ":", data["length"], "long,", data["width"], "wide,", data["height"], "high")
        return
    print(name + ":", data["length"], "long,", data["width"], "wide,", data["height"], "high;",
          "pin z", min(z for *_, z in pin), "to", max(z for *_, z in pin), "y", min(y for _, y, _ in pin),
          "to", max(y for _, y, _ in pin), "; x from", min(xs))


def with_bumper(model):
    """A rear bumper bar under the frame's ends, so the number plate hangs from something (no gap behind)."""
    rail = model.cells[(10, 14, 50)]
    for x in range(10, 30):
        for y in range(11, 14):
            for z in range(102, 105):
                model.cells.setdefault((x, y, z), rail)
    return model


def icon():
    """The trailer item's picture: its side, drawn the way the vehicles' icons are."""
    model = with_bumper(big.tank_trailer()[0])
    cells = {k: (*map(int, c[0]), ev.GLASS_ALPHA if c[2] else 255, 0) for k, c in model.cells.items()}
    ev.side_view(cells, ev.OUTLINE).save(ev.ASSETS / "textures/item/tank_trailer.png")


def main():
    write("tank_trailer", with_bumper(big.tank_trailer()[0]))
    icon()
    write("loading_arm", loading_arm())


if __name__ == "__main__":
    main()
