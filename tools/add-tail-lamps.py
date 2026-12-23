"""
Gives rear lamps to the vehicles whose drawings have none, so their brake lights and rear
indicators have something to light:

    python tools/add-tail-lamps.py

export-vehicles.py runs it on each file it writes. Lamps it added before are
replaced, so it can run again after a change to the list.
"""
import json
from pathlib import Path

MODELS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/cars_3b5alek/car_models"
LIGHTS = 7
RED = (255 << 24) | (196 << 16) | (32 << 8) | 28
# x, y, z, width, height, depth: each touches the vehicle, and left and right mirror each other, and no
# wheel, spoiler or other part of any build hides it.
LAMPS = {
    "street_bike": [(5, 15, 41, 4, 2, 1)],
    "electric_bike": [(5, 15, 41, 4, 2, 1)],
    "buggy": [(5, 27, 44, 2, 2, 2), (29, 27, 44, 2, 2, 2)],
    "formula": [(4, 16, 68, 1, 3, 1), (31, 16, 68, 1, 3, 1), (16, 8, 67, 4, 2, 1)],
}


def add_file(path):
    path = Path(path)
    if path.stem not in LAMPS:
        return
    model = json.loads(path.read_text(encoding="utf-8"))
    mine = [i for i, (c, g) in enumerate(zip(model["palette"], model["groups"])) if c == RED and g == LIGHTS]
    if mine:
        entry, body = mine[0], model["body"]
        boxes = [body[i:i + 7] for i in range(0, len(body), 7)]
        model["body"] = [n for box in boxes if box[6] != entry for n in box]
    else:
        entry = len(model["palette"])
        model["palette"].append(RED)
        model["groups"].append(LIGHTS)
        if "paint" in model:
            model["paint"].append(0)
    for box in LAMPS[path.stem]:
        model["body"] += [*box, entry]
    path.write_text(json.dumps(model, separators=(",", ":")), encoding="utf-8")
    print(f"{path.stem}: rear lamps added")


if __name__ == "__main__":
    for name in LAMPS:
        add_file(MODELS / f"{name}.json")
