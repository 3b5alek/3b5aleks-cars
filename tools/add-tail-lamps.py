"""
Gives rear lamps to the vehicles whose drawings have none, so their brake lights and rear
indicators have something to light:

    python tools/add-tail-lamps.py

export-vehicles.py runs it on each file it writes. A file that has the lamps already is left alone.
"""
import json
from pathlib import Path

MODELS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/cars_3b5alek/car_models"
LIGHTS = 7
RED = (255 << 24) | (196 << 16) | (32 << 8) | 28
# x, y, z, width, height, depth: each touches the vehicle, and left and right mirror each other.
LAMPS = {
    "street_bike": [(5, 14, 41, 4, 3, 1)],
    "electric_bike": [(5, 14, 41, 4, 3, 1)],
    "buggy": [(5, 22, 46, 2, 3, 2), (29, 22, 46, 2, 3, 2)],
    "formula": [(4, 16, 68, 1, 3, 1), (31, 16, 68, 1, 3, 1), (16, 8, 67, 4, 2, 1)],
}


def add_file(path):
    path = Path(path)
    if path.stem not in LAMPS:
        return
    model = json.loads(path.read_text(encoding="utf-8"))
    if any(c == RED and g == LIGHTS for c, g in zip(model["palette"], model["groups"])):
        return
    model["palette"].append(RED)
    model["groups"].append(LIGHTS)
    if "paint" in model:
        model["paint"].append(0)
    for box in LAMPS[path.stem]:
        model["body"] += [*box, len(model["palette"]) - 1]
    path.write_text(json.dumps(model, separators=(",", ":")), encoding="utf-8")
    print(f"{path.stem}: rear lamps added")


if __name__ == "__main__":
    for name in LAMPS:
        add_file(MODELS / f"{name}.json")
