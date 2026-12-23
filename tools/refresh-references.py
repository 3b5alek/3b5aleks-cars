"""
Works out again, from the finished model files, the numbers tools/CarShapeCheck.java compares the
game's cars with:

    python tools/refresh-references.py

Run it after any tool that changes car_models/*.json. It puts each sample build together with its own
code, so the check still says whether the game's code (CarShape.java) does the same.
"""
import hashlib
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MODELS = ROOT / "src/main/resources/assets/cars_3b5alek/car_models"
BODIES = (ROOT / "src/main/java/io/github/_3b5alek/cars_3b5alek/vehicle/CarBody.java").read_text(encoding="utf-8")
OFFROAD = 2


def cubes(numbers, lift):
    for i in range(0, len(numbers), 7):
        x, y, z, w, h, d, entry = numbers[i:i + 7]
        for a in range(x, x + w):
            for b in range(y + lift, y + h + lift):
                for c in range(z, z + d):
                    yield (a, b, c), entry


def compose(model, body_lift, wheels, engine, turbo, spoiler, storage):
    patches, lift = model["patches"], body_lift if wheels == OFFROAD else 0
    car = dict(cubes(model["body"], lift))
    car.update(cubes(patches["wheels_" + ("basic", "sports", "offroad")[wheels]]["set"], 0))
    steps = [f"engine{engine}"] + [f"turbo{turbo}"] * (turbo > 0) + [f"spoiler{spoiler}"] * (spoiler > 0)
    if storage:
        mixed = f"storage{storage}_panels0_spoiler{spoiler}"
        steps.append(mixed if mixed in patches else f"storage{storage}")
    for step in steps:
        for key, _ in cubes(patches[step]["remove"], lift):
            car.pop(key, None)
        car.update(cubes(patches[step]["set"], lift))
    return {key: model["palette"][entry] for key, entry in car.items()}


def main():
    for name in ("car-model-reference.txt", "vehicle-model-reference.txt"):
        path, out = ROOT / "tools" / name, []
        for line in path.read_text(encoding="utf-8").splitlines():
            ident, wheels, engine, turbo, spoiler, panels, storage = line.split()[:7]
            model = json.loads((MODELS / f"{ident}.json").read_text(encoding="utf-8"))
            lift = int(re.search(rf'\("{ident}",[^;]*?\n\s+\d+, \d+, \d+, (\d+)', BODIES).group(1))
            car = compose(model, lift, *map(int, (wheels, engine, turbo, spoiler, storage)))
            text = "".join(f"{x},{y},{z},{c}\n" for (x, y, z), c in sorted(car.items()))
            out.append(" ".join([*line.split()[:7], str(len(car)), hashlib.sha1(text.encode()).hexdigest()]))
        path.write_text("\n".join(out) + "\n", encoding="utf-8", newline="\n")
        print(f"{name}: {len(out)} builds")


if __name__ == "__main__":
    main()
