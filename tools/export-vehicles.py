"""
Turns the drawings in design/drafts/v4 into everything the game needs for the vehicles after the
first five (those still come from export-car-models.py):

    python export-vehicles.py

writes the model files, the car and frame icons, CarBody.java, the frame lines of CarPartKind.java,
the per-vehicle numbers in the stats files and tools/vehicle-model-reference.txt.

The model format and the order parts are put together are those of export-car-models.py. The part
looks (engine, turbo, spoiler, panels, boot) are worked out here from each drawing's own shape.
"""
import hashlib
import importlib
import json
import math
import random
import re
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "design/drafts/v4"))
sys.path.insert(0, str(ROOT / "tools"))
sys.path.append(str(ROOT / "design/drafts/v2"))
import kit  # noqa: E402
from vox import Model, shade  # noqa: E402
from vehicles import VEHICLES, MOTORBIKE, NUMBERS  # noqa: E402

ASSETS = ROOT / "src/main/resources/assets/cars_3b5alek"
DATA = ROOT / "src/main/resources/data/cars_3b5alek"
JAVA = ROOT / "src/main/java/io/github/_3b5alek/cars_3b5alek"
MODELS = ASSETS / "car_models"


def close_gaps(path):
    """Slides parts drawn a pixel or few off the body onto it (tools/close-model-gaps.py)."""
    import importlib.util
    spec = importlib.util.spec_from_file_location("close_model_gaps", Path(__file__).with_name("close-model-gaps.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    module.close_file(path)
    add_tail_lamps(path)
    mark_paint(path)


def add_tail_lamps(path):
    """Rear lamps for the few drawings without any (tools/add-tail-lamps.py)."""
    import importlib.util
    spec = importlib.util.spec_from_file_location("add_tail_lamps", Path(__file__).with_name("add-tail-lamps.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    module.add_file(path)


def mark_paint(path):
    """Notes which colours are the paint, for the paint shop (tools/mark-paint.py)."""
    import importlib.util
    spec = importlib.util.spec_from_file_location("mark_paint", Path(__file__).with_name("mark-paint.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    module.mark_file(path)


GLASS_ALPHA = 48
ALONG_MAX = 8

# The five first cars: their drawings are exported by export-car-models.py, so their numbers are
# written down here as they are.
FIRST = [
    # id, name, category, length, driver, maxStorage, axles, plate, row heights
    ("roadster", "Roadster", "SMALL", 60, (10, 10, 41), 2, (13, 47), (12, 60), (20, 20, 30, 25, 22)),
    ("hatchback", "Hatchback", "SMALL", 62, (10, 10, 37), 3, (12, 49), (12, 62), (20, 30, 37, 37, 37)),
    ("sedan", "Sedan", "SMALL", 72, (10, 10, 40), 3, (13, 56), (12, 72), (20, 30, 35, 35, 22)),
    ("coupe", "Sports Coupe", "SMALL", 68, (10, 8, 44), 1, (13, 52), (9, 68), (19, 21, 31, 31, 25)),
    ("classic", "Classic Car", "SMALL", 66, (10, 10, 33), 2, (12, 52), (12, 64), (25, 38, 38, 38, 32)),
]
# Where the back row sits (z of the hip), for the first five that have a rear bench.
FIRST_REAR = {"sedan": 54, "hatchback": 48, "classic": 46}

# ---- groups, as numbered in CarShape -------------------------------------------------------------
FRAME, ENGINE, GEARBOX, TANK, SEATS, PANELS, GLASS, LIGHTS = range(8)
TURBO, SPOILER, STORAGE = 12, 13, 14
WHEEL_GROUPS = (8, 9, 10, 11, 15, 16)  # front left, front right, rear left, rear right, third axle
NAMED = {
    17: ("doorL",),
    18: ("doorR",),
    FRAME: ("chassis", "tub", "axle", "frame", "tube", "rail", "arm", "fork", "hub", "stand", "cradle", "column", "shock",
            "springs", "hitch", "firewall"),
    ENGINE: ("engine", "blower", "fin", "exhaust", "pipe", "stack", "tips", "scoop", "side pipes"),
    GEARBOX: ("gearbox",),
    TANK: ("fueltank",),
    SEATS: ("seat", "saddle", "dash", "steering", "floor", "bars", "grip", "card", "lining", "pedal", "console"),
    GLASS: ("glass", "mirror", "window"),
    LIGHTS: ("lamp", "grille", "bar", "pod", "blink", "beacon", "glow"),
    TURBO: ("turbo",),
    SPOILER: ("spoiler",),
    STORAGE: ("storage",),
}
GROUP_OF = {name: group for group, names in NAMED.items() for name in names}

CARBON, CARBON2 = (40, 42, 48), (62, 64, 72)
ENGINE_COL, GEAR_COL, TANK_COL = (122, 126, 136), (96, 100, 112), (64, 100, 74)
SPORT_RIM, SPORT_RIM2 = (226, 180, 54), (170, 128, 30)
WOOD, WOOD2 = (166, 116, 60), (128, 86, 42)


class Vehicle:
    """One drawing, taken apart into the still body, the wheels and the numbers about it."""

    def __init__(self, ident, module, category, max_storage):
        drawn, width, _ = getattr(importlib.import_module(module), ident)()
        self.id, self.category, self.max_storage = ident, category, max_storage
        self.bike = len({w["name"] for w in drawn.mounts["wheels"]}) == 2
        info = drawn.mounts.get("body")
        wheels = drawn.mounts["wheels"]
        wheel_names = {w["name"] for w in wheels}
        shift = -min(z for _, _, z in drawn.cells)
        self.width = width
        self.cx = width // 2

        body = Model()
        body.cells = {(x, y, z + shift): list(c) for (x, y, z), c in drawn.cells.items()
                      if c[1] not in wheel_names and y >= 0}  # nothing below the ground
        self.body = body
        self.columns = None  # filled on first use, when the body is complete
        self.wheels = [dict(w, cz=w["cz"] + shift) for w in wheels]
        self.length = 1 + max([z for _, _, z in body.cells] + [w["cz"] + w["r"] - 1 for w in self.wheels])
        self.hood = info["hood"] + shift if info else 0
        self.hood_length = info["hood"] if info else 0
        self.front_glass = info["cab"][0] + shift if info and info["cab"] else 0
        self.ride = info["ride"] if info else min(y for _, y, _ in body.cells)
        self.paint = info["paint"] if info else self.main_colour()
        self.axles = sorted({w["cz"] for w in self.wheels})
        self.seats = self.find_seats(drawn, shift)
        if info and info.get("roof"):
            # A seated player's eyes are a block above the seat. Under a low roof that put them in the
            # roof itself, so the driver saw only its edge: sit low enough to look under it.
            lowest = self.ride + 1
            self.seats = [(x, max(lowest, min(y, info["roof"] - 21)), z) for x, y, z in self.seats]
        self.add_plate()
        self.add_insides()
        xs = [w["x"] for w in self.wheels] + [w["x"] + w["w"] for w in self.wheels] + [0, width]
        self.box_width = max(xs) - min(xs)
        # Wheels on neighbouring axles must not grow into each other.
        gap = min((b - a for a, b in zip(self.axles, self.axles[1:])), default=99)
        self.grow = 2 if gap >= 2 * (max(w["r"] for w in self.wheels) + 2) else 0
        self.lift = self.grow

    def main_colour(self):
        counts = {}
        for colour, part, glass in self.body.cells.values():
            if not glass and sum(colour) > 200 and GROUP_OF.get(part, PANELS) in (PANELS, TANK):
                counts[colour] = counts.get(colour, 0) + 1
        return max(counts, key=counts.get) if counts else (150, 154, 162)

    def find_seats(self, drawn, shift):
        """Where people sit, the driver first. Bikes have a saddle instead of seats."""
        seats = [(x, y, z + shift) for x, y, z in drawn.mounts.get("seats", [])]
        if not seats:
            saddle = [k for k, c in self.body.cells.items() if c[1] == "saddle"]
            if not saddle:
                raise SystemExit(f"{self.id}: nowhere to sit")
            top = max(y for _, y, _ in saddle) + 1
            first, last = min(z for _, _, z in saddle), max(z for _, _, z in saddle)
            seats = [(self.cx, top, first + 4)]
            # As many riders as the drawing shows; a long saddle alone does not decide it.
            riders = SADDLE_RIDERS.get(self.id, 2 if last - first >= 12 else 1)
            if riders == 2:
                seats.append((self.cx, top, max(first + 9, last - 3)))
        # The driver sits in front, on the left.
        seats.sort(key=lambda s: (s[2], s[0]))
        return seats

    def rear(self):
        return max(z for (x, y, z), c in self.body.cells.items() if c[1] != "plate")

    def add_plate(self):
        plate = [k for k, c in self.body.cells.items() if c[1] == "plate"]
        if not plate:
            end = self.rear()
            y = min(y for (x, y, z) in self.body.cells if z == end)
            kit.plate(self.body, self.width, y, end + 1)
            plate = [k for k, c in self.body.cells.items() if c[1] == "plate"]
            self.length = max(self.length, end + 2)
        far = max(z for _, _, z in plate)
        self.plate = (min(y for _, y, z in plate if z == far), far + 1)

    def add_insides(self):
        """Engine, gearbox and tank, so the garage has something to show for them."""
        if self.bike:
            return
        y = max(2, self.ride - 1)
        for part, z, colour in (("engine", self.axles[0] - 4, ENGINE_COL), ("gearbox", self.axles[0] + 6, GEAR_COL),
                                ("fueltank", self.axles[-1] - 10, TANK_COL)):
            for x in range(self.cx - 4, self.cx + 4):
                for yy in range(y, y + 3):
                    for zz in range(z, z + 7):
                        self.body.cells.setdefault((x, yy, zz), [colour, part, False])

    # ---- part looks ----------------------------------------------------------------------------
    def top(self, z, x=None):
        """The highest body cube in a column, so parts sit on whatever the drawing has there."""
        if self.columns is None:
            self.columns = {}
            for xx, y, zz in self.body.cells:
                self.columns[(xx, zz)] = max(y, self.columns.get((xx, zz), y))
        return self.columns.get((self.cx if x is None else x, z), self.ride)

    def put(self, m, part, x, y, z, w, h, d, colour):
        """Adds a box only where there is nothing yet, so a part never eats into the drawing."""
        for i in range(x, x + w):
            for j in range(y, y + h):
                for k in range(z, z + d):
                    if (i, j, k) not in m.cells:
                        m.cells[(i, j, k)] = [colour, part, False]

    def has_hood(self):
        return self.hood_length >= 12 and not self.bike

    def engine(self, m, level):
        end, y = self.rear(), max(1, self.ride - 2)
        w = self.width
        if self.bike:
            if level >= 2:
                self.put(m, "tips", self.cx + 2, 8, end - 12, 3, 3, 12, kit.CHROME)
            if level == 3:
                self.put(m, "tips", self.cx - 5, 8, end - 12, 3, 3, 12, kit.CHROME)
            self.put(m, "tips", self.cx + 3, 5, end - 6, 2, 2, level + 1, kit.PIPE)
            return
        spots = (6,) if level == 1 else (5, w - 9)
        for x in spots:
            size = 3 if level == 1 else 4
            self.put(m, "tips", x, y - 1, end - 2, size, 3, 5, kit.PIPE if level == 1 else kit.CHROME)
        if level >= 2 and self.has_hood():
            z0 = max(3, self.hood // 2 - 5)
            for z in range(z0, min(self.hood - 1, z0 + 9)):
                self.put(m, "scoop", self.cx - 6, self.top(z) + 1, z, 12, 1 + (level == 3), 1,
                         self.paint if level == 2 else kit.CHROME)
            self.put(m, "scoop", self.cx - 5, self.top(z0) + 1, z0 - 1, 10, 2, 1, kit.BLACK)
            if level == 3:
                zm = z0 + 2
                self.put(m, "blower", self.cx - 4, self.top(zm) + 3, zm, 8, 2, 5, (230, 90, 40))
        if level == 3:
            z0, z1 = self.axles[0] + 12, self.axles[1] - 12
            for x in (-2, w):
                if z1 - z0 >= 4:
                    self.put(m, "side pipes", x, self.ride, z0, 2, 2, z1 - z0, kit.CHROME)
                    self.put(m, "side pipes", x, self.ride + 2, z0, 2, 3, 2, kit.CHROME)

    def turbo(self, m, level):
        front = min(z for (x, y, z) in self.body.cells if abs(x - self.cx) < 2 and y <= self.ride + 8)
        width = max(4, (10 if level == 1 else 22) * self.width // 36)
        for x in range(self.cx - width // 2, self.cx + width // 2):
            for y in range(self.ride, self.ride + 3):
                m.cells[(x, y, front - 1)] = [(160, 164, 170) if x % 2 else (92, 94, 100), "turbo", False]
        if level < 2:
            return
        sides = (self.width - 11,) if level == 2 else (5, self.width - 11)
        if self.has_hood():
            z = max(3, self.hood - 9)
            for x in sides:
                y = max(self.top(z + i, x + 2) for i in range(5)) + 1
                self.put(m, "turbo", x, y, z, 6, 2, 5, kit.CHROME)
                self.put(m, "turbo", x + 1, y, z - 1, 4, 2, 1, kit.BLACK)
        else:
            # No bonnet to put an intake on: scoops on the sides instead.
            z = (self.axles[0] + self.axles[1]) // 2
            for x in ((self.width,) if level == 2 else (-2, self.width)):
                if self.bike:
                    x = self.cx + (4 if x > 0 else -6)
                self.put(m, "turbo", x, self.ride + 5, z - 3, 2, 4, 7, kit.CHROME)
                self.put(m, "turbo", x, self.ride + 6, z - 4, 2, 2, 1, kit.BLACK)

    def spoiler(self, m, level):
        end = self.rear() - 2
        y = max(self.top(z) for z in range(end - 5, end + 1)) + 1
        edge = 2 if self.bike else max(2, self.width * 4 // 36)
        x0, x1 = edge, self.width - edge
        if self.bike:
            x0, x1 = self.cx - 4, self.cx + 4
        paint = self.paint
        if level == 1:
            self.put(m, "spoiler", x0, y, end - 3, x1 - x0, 1, 4, paint)
            self.put(m, "spoiler", x0, y + 1, end - 1, x1 - x0, 1, 2, kit.BLACK)
            return
        rise = 3 if level == 2 else 7
        for x in (x0 + 1, x1 - 3):
            for z in (end - 3, end - 2):
                for i in (x, x + 1):
                    # Legs reach down to whatever is below them.
                    for yy in range(self.top(z, i) + 1, y + rise):
                        m.cells.setdefault((i, yy, z), [kit.DARK, "spoiler", False])
        if level == 2:
            self.put(m, "spoiler", x0, y + rise, end - 5, x1 - x0, 1, 6, paint)
        else:
            self.put(m, "spoiler", x0 - 1, y + rise, end - 6, x1 - x0 + 2, 2, 7, CARBON)
            for x in (x0 - 2, x1 + 1):
                self.put(m, "spoiler", x, y + rise - 2, end - 7, 1, 6, 9, paint)

    def panels(self, m, level):
        """Carbon on the painted parts: 1 the front, 2 also everything seen from above, 3 all of it."""
        shades = {self.paint} | {shade(self.paint, k) for k in (0.6, 0.7, 0.72, 0.74, 0.76, 0.82, 0.86, 0.88, 1.12)}
        front = self.hood if self.has_hood() else self.length // 4
        for (x, y, z), c in m.cells.items():
            if c[2] or c[0] not in shades or GROUP_OF.get(c[1], PANELS) not in (PANELS, TANK):
                continue
            from_above = (x, y + 1, z) not in self.body.cells
            if level == 3 or z < front or (level == 2 and from_above):
                m.cells[(x, y, z)] = [CARBON if (x + y + z) % 2 else CARBON2, c[1], False]

    def storage(self, m, size):
        """A chest badge on the back, with a gold dot for each size."""
        back = {}
        for (x, y, z), c in self.body.cells.items():
            if c[1] not in ("plate", "exhaust", "bumper", "spare", "hitch") and not c[2]:
                if z > back.get((x, y), (-1,))[0]:
                    back[(x, y)] = (z, c[1])
        lowest = self.plate[0] + 5
        highest = max(y for _, y in back)
        yb = min(lowest, highest - 4)
        x0 = self.cx - 2
        spots = [(x0 + i, yb + j) for i in range(4) for j in range(3)]
        for x, y in spots + [(x0 + 4 + 2 * n, yb + 1) for n in range(size)]:
            if (x, y) in back:
                gold = x >= x0 + 4 or (y == yb + 1 and x in (x0 + 1, x0 + 2))
                colour = SPORT_RIM if gold else WOOD2 if y == yb + 1 else WOOD
                z = back[(x, y)][0]
                m.cells[(x, y, z)] = [colour, "storage", False]

    # ---- wheels ---------------------------------------------------------------------------------
    def wheel_group(self, wheel):
        axle = self.axles.index(wheel["cz"])
        if self.bike:
            return WHEEL_GROUPS[0 if axle == 0 else 1]
        return WHEEL_GROUPS[2 * axle + (0 if wheel["name"][1] == "L" else 1)]

    def wheel_cubes(self, kind):
        cubes = {}
        for wheel in self.wheels:
            r, cy, x, w, rim, knobby = (wheel[k] for k in ("r", "cy", "x", "w", "rim", "knobby"))
            if kind == "offroad":
                r, cy, knobby = r + self.grow, cy + self.grow, True
            m = Model()
            outer = wheel["outer"]
            if outer is not None and kind == "offroad":
                rim = (96, 98, 104)
            kit.wheel(m, "tyre", x, w, cy, wheel["cz"], r, SPORT_RIM if kind == "sports" else rim, knobby, outer)
            for (i, y, z), (colour, _, _) in m.cells.items():
                if kind == "sports" and colour == SPORT_RIM:
                    angle = math.degrees(math.atan2(y + 0.5 - cy, z + 0.5 - wheel["cz"])) % 72
                    colour = SPORT_RIM if angle < 30 else (26, 26, 28)
                cubes[(i, y, z)] = (*map(int, colour), 255, self.wheel_group(wheel))
        return cubes


def cubes(model):
    return {k: (*map(int, c[0]), GLASS_ALPHA if c[2] else 255, GROUP_OF.get(c[1], PANELS))
            for k, c in model.cells.items()}


def patches(v):
    plain = cubes(v.body)
    found = {"wheels_" + kind: (v.wheel_cubes(kind), []) for kind in ("basic", "sports", "offroad")}

    def add(name, change):
        m = v.body.copy()
        change(m)
        after = cubes(m)
        found[name] = ({k: value for k, value in after.items() if plain.get(k) != value}, [])

    for level in (1, 2, 3):
        add(f"engine{level}", lambda m: v.engine(m, level))
        add(f"turbo{level}", lambda m: v.turbo(m, level))
        add(f"spoiler{level}", lambda m: v.spoiler(m, level))
        add(f"panels{level}", lambda m: v.panels(m, level))
    for size in range(1, v.max_storage + 1):
        add(f"storage{size}", lambda m: v.storage(m, size))
    return plain, found


def compose(v, plain, found, wheels, engine, turbo, spoiler, panels, storage):
    """The steps of CarShape.compose in the game, before the finished model file is touched up."""
    lift = v.lift if wheels == 2 else 0
    now = {(x, y + lift, z): value for (x, y, z), value in plain.items()}

    def apply(name):
        now.update({(x, y + lift, z): value for (x, y, z), value in found[name][0].items()})

    # Panels change the weight, not the look.
    now.update(found["wheels_" + ("basic", "sports", "offroad")[wheels]][0])
    apply(f"engine{engine}")
    if turbo:
        apply(f"turbo{turbo}")
    if spoiler:
        apply(f"spoiler{spoiler}")
    if storage:
        apply(f"storage{storage}")
    return now


def boxes(cells):
    left = dict(cells)
    out = []
    for start in sorted(cells, key=lambda k: (k[1], k[0], k[2])):
        if start not in left:
            continue
        colour = left[start]
        x, y, z = start
        d = 1
        while left.get((x, y, z + d)) == colour:
            d += 1
        w = 1
        while all(left.get((x + w, y, z + k)) == colour for k in range(d)):
            w += 1
        h = 1
        while all(left.get((x + i, y + h, z + k)) == colour for i in range(w) for k in range(d)):
            h += 1
        for i in range(w):
            for j in range(h):
                for k in range(d):
                    del left[(x + i, y + j, z + k)]
        out.append((x, y, z, w, h, d, colour))
    return out


def footprint(v, basic):
    """How many solid boxes run along the vehicle, and how tall each is (see CarFootprint)."""
    side = v.box_width * 1.05 / 36
    along = min(ALONG_MAX, max(3, math.ceil(v.length / 16 / side - 0.05)))
    heights = []
    for row in range(along):
        lo, hi = v.length * row / along, v.length * (row + 1) / along
        heights.append(max((y + 1 for (_, y, z) in basic if lo <= z < hi), default=1))
    return along, heights


def export(v):
    plain, found = patches(v)
    palette = []

    def flat(cells):
        numbers = []
        for *shape, colour in boxes(cells):
            if colour not in palette:
                palette.append(colour)
            numbers += [*shape, palette.index(colour)]
        return numbers

    driver = v.seats[0]
    data = {
        "length": v.length,
        "driver": list(driver),
        "maxStorage": v.max_storage,
        "axles": [v.axles[0], v.axles[-1]],
        "body": flat(plain),
        "patches": {name: {"set": flat(added), "remove": []} for name, (added, _) in found.items()},
    }
    data["palette"] = [(a << 24) | (r << 16) | (g << 8) | b for r, g, b, a, _ in palette]
    data["groups"] = [group for *_, group in palette]
    (MODELS / f"{v.id}.json").write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")
    close_gaps(MODELS / f"{v.id}.json")
    return plain, found


def check_fits(v, cells):
    lo = [min(k[i] for k in cells) for i in range(3)]
    hi = [max(k[i] for k in cells) for i in range(3)]
    if any(n < -64 for n in lo) or any(n > 190 for n in hi):
        raise SystemExit(f"{v.id} leaves the game's grid: {lo} {hi}")
    if min(k[1] for k in cells) != 0:
        raise SystemExit(f"{v.id}: lowest cube is at height {min(k[1] for k in cells)}, not on the ground")


def compose_file(model, lift, wheels, engine, turbo, spoiler, panels, storage):
    """The same steps as CarShape.compose, on the finished model file."""
    now, palette, patches = {}, model["palette"], model["patches"]

    def each(flat, up):
        for i in range(0, len(flat), 7):
            x, y, z, w, h, l, colour = flat[i:i + 7]
            for xx in range(x, x + w):
                for yy in range(y + up, y + up + h):
                    for zz in range(z, z + l):
                        yield (xx, yy, zz), palette[colour]

    def put(flat, up):
        now.update(each(flat, up))

    def apply(name):
        for key, _ in each(patches[name]["remove"], lift):
            now.pop(key, None)
        put(patches[name]["set"], lift)

    lift = lift if wheels == 2 else 0
    put(model["body"], lift)
    put(patches["wheels_" + ("basic", "sports", "offroad")[wheels]]["set"], 0)
    for name, level in (("engine", engine), ("turbo", turbo), ("spoiler", spoiler), ("storage", storage)):
        if level:
            apply(f"{name}{level}")
    return now


def finished(v):
    """The basic build, as the game draws it."""
    return compose_file(json.loads((MODELS / f"{v.id}.json").read_text(encoding="utf-8")), v.lift, 0, 1, 0, 0, 0, 0)


def references(v, rng, count=6):
    model = json.loads((MODELS / f"{v.id}.json").read_text(encoding="utf-8"))
    lines = []
    top = v.max_storage
    specs = [(w, 1, 0, 0, 0, 0) for w in range(3)] + [(2, 3, 3, 3, 3, top)]
    specs += [(rng.randrange(3), rng.randrange(1, 4), rng.randrange(4), rng.randrange(4), rng.randrange(4),
               rng.randrange(top + 1)) for _ in range(count - len(specs))]
    for spec in specs:
        cells = compose_file(model, v.lift, *spec)
        check_fits(v, cells)
        text = "".join(f"{x},{y},{z},{colour}\n" for (x, y, z), colour in sorted(cells.items()))
        lines.append(f"{v.id} {' '.join(map(str, spec))} {len(cells)} {hashlib.sha1(text.encode()).hexdigest()}")
    return lines


# Saddles whose length alone gives the wrong number of riders (checked against the drawings).
SADDLE_RIDERS = {"street_bike": 2, "quad": 1}


# ---- icons ----------------------------------------------------------------------------------------
OUTLINE = (30, 26, 34, 255)
# Dark vehicles vanish against the grey slot with a dark edge, so theirs is light (user's choice A,
# design/drafts/v8-dark-icon-options.png). "frame_" entries are for the frame icon only.
LIGHT_EDGE = (226, 226, 220, 255)
LIGHT_EDGED = {"formula", "drag", "grand_tourer", "large_suv", "jeep", "hypercar",
               "frame_formula", "frame_grand_tourer", "frame_large_suv", "frame_jeep"}
BOLT = ((3, 0), (2, 1), (1, 2), (2, 3), (3, 3), (2, 4), (1, 5), (2, 2), (3, 2))
HILLS = ((2, 1), (1, 2), (2, 2), (3, 2), (0, 3), (1, 3), (2, 3), (3, 3), (4, 3), (4, 2), (5, 1), (5, 2), (5, 3),
         (6, 2), (6, 3))


def side_view(cells, edge_colour=OUTLINE):
    """The left side, nose to the left, shrunk to fit 16 pixels with an edge (dark unless asked)."""
    zs, ys = [k[2] for k in cells], [k[1] for k in cells]
    first, top = min(zs), max(ys)
    side = Image.new("RGBA", (max(zs) - first + 1, top - min(ys) + 1))
    for (x, y, z), value in sorted(cells.items(), reverse=True):
        side.putpixel((z - first, top - y), (*value[:3], 255))
    scale = 15 / max(side.size)
    small = side.resize((max(1, round(side.width * scale)), max(1, round(side.height * scale))), Image.BOX)
    small.putalpha(small.getchannel("A").point(lambda a: 255 if a > 90 else 0))
    picture = Image.new("RGBA", (16, 16))
    picture.paste(small, ((16 - small.width) // 2, (16 - small.height) // 2))
    edge = [(x, y) for x in range(16) for y in range(16) if not picture.getpixel((x, y))[3] and any(
        0 <= x + a < 16 and 0 <= y + b < 16 and picture.getpixel((x + a, y + b))[3]
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for spot in edge:
        picture.putpixel(spot, edge_colour)
    return picture


def badge(picture, pixels, colour):
    for x, y in pixels:
        for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
            if 0 <= nx < 16 and 0 <= ny < 16:
                picture.putpixel((nx, ny), OUTLINE)
    for x, y in pixels:
        picture.putpixel((x, y), colour + (255,))
    return picture


def icons(v, plain, found):
    textures = ASSETS / "textures/item"
    whole = compose(v, plain, found, 0, 1, 0, 0, 0, 0)
    car = side_view(whole, LIGHT_EDGE if v.id in LIGHT_EDGED else OUTLINE)
    for ending, pixels, colour in (("", None, None), ("_speed", BOLT, (255, 214, 40)),
                                   ("_offroad", HILLS, (92, 190, 90))):
        name = f"car_{v.id}{ending}"
        picture = car.copy()
        if pixels:
            badge(picture, pixels, colour)
        picture.save(textures / f"{name}.png")
        for folder, text in (("items", '{"model": {"type": "minecraft:model", "model": "cars_3b5alek:item/%s"}}'),
                             ("models/item", '{"parent": "minecraft:item/generated", '
                                             '"textures": {"layer0": "cars_3b5alek:item/%s"}}')):
            (ASSETS / folder).mkdir(parents=True, exist_ok=True)
            (ASSETS / folder / f"{name}.json").write_bytes((text % name + "\n").encode())
    # The frame: the same outline without wheels and glass, mostly in the paint colour, like the first five.
    bare = {k: value for k, value in plain.items() if value[3] == 255}
    metal = {k: (*(int(0.12 * 150 + 0.88 * c) for c in value[:3]), 255, value[4]) for k, value in bare.items()}
    side_view(metal, LIGHT_EDGE if f"frame_{v.id}" in LIGHT_EDGED else OUTLINE).save(textures / f"frame_{v.id}.png")


# ---- the numbers Java needs -----------------------------------------------------------------------
BODY_JAVA = '''package io.github._3b5alek.cars_3b5alek.vehicle;

/**
 * Every body and the numbers the server needs about it. The shapes themselves are in
 * assets/cars_3b5alek/car_models, which a dedicated server does not read.
 *
 * <p>Written by tools/export-vehicles.py; change that, not this. Each body's number is saved in
 * worlds: it never changes and is never used again ({@link RetiredVehicle}). tools/CarShapeCheck.java
 * fails if the figures stop matching the drawings.
 *
 * <p>Positions are in sixteenths of a block on the drawing grid: x from the driver's left, y from
 * the ground (with basic wheels), z from the nose.
 */
public enum CarBody {
%s;

    /** What worlds save for this body. */
    public final int number;
    public final String id;
    /** The English name. */
    public final String title;
    public final CarCategory category;
    /** The length, the middle across, and how wide the solid boxes are together. */
    public final int length;
    public final int centreX;
    public final int width;
    /** How far off-road wheels raise the body. */
    public final int lift;
    /** How many wheel items it takes. */
    public final int wheels;
    /** Boot levels it can take, and rows of nine slots each level gives. */
    public final int maxStorage;
    public final int rowsPerLevel;
    public final int frontAxleZ;
    public final int rearAxleZ;
    /** The rear number plate: its lower edge, and the z of its face. It is 10 wide and 4 high. */
    public final int plateY;
    public final int plateZ;
    /** Seats as x, y, z, the driver's first. */
    private final int[][] seats;
    /** The height of each solid box along the car, nose first, with basic wheels. */
    private final int[] rowHeights;

    CarBody(int number, String id, String title, CarCategory category, int length, int centreX, int width, int lift,
            int wheels, int maxStorage, int rowsPerLevel, int frontAxleZ, int rearAxleZ, int plateY, int plateZ,
            int[][] seats, int[] rowHeights) {
        this.number = number;
        this.id = id;
        this.title = title;
        this.category = category;
        this.length = length;
        this.centreX = centreX;
        this.width = width;
        this.lift = lift;
        this.wheels = wheels;
        this.maxStorage = maxStorage;
        this.rowsPerLevel = rowsPerLevel;
        this.frontAxleZ = frontAxleZ;
        this.rearAxleZ = rearAxleZ;
        this.plateY = plateY;
        this.plateZ = plateZ;
        this.seats = seats;
        this.rowHeights = rowHeights;
    }

    /** The body a world saved as {@code number}; a retired one becomes its replacement, a wrong one a roadster. */
    public static CarBody byNumber(int number) {
        for (CarBody body : values()) {
            if (body.number == number) {
                return body;
            }
        }
        for (RetiredVehicle retired : RetiredVehicle.values()) {
            if (retired.number == number) {
                return retired.replacement;
            }
        }
        return ROADSTER;
    }

    public int seatCount() {
        return seats.length;
    }

    /** Seat {@code number} as x, y, z. */
    public int[] seat(int number) {
        return seats[Math.clamp(number, 0, seats.length - 1)].clone();
    }

    /** How many solid boxes run along it. */
    public int rows() {
        return rowHeights.length;
    }

    public int rowHeight(int row) {
        return rowHeights[Math.min(row, rowHeights.length - 1)];
    }

    /** Distance of the front axle ahead of the car's middle, in blocks. */
    public double frontAxleAhead() {
        return (length / 2.0 - frontAxleZ) / 16.0;
    }

    /** The same for the rear axle: negative, as it is behind the middle. */
    public double rearAxleAhead() {
        return (length / 2.0 - rearAxleZ) / 16.0;
    }
}
'''


def java_entry(ident, name, category, length, cx, width, lift, wheels, storage, rows, axles, plate, seats, heights):
    seat_text = ", ".join("{%d, %d, %d}" % tuple(s) for s in seats)
    return (f'    {ident.upper()}({NUMBERS[ident]}, "{ident}", "{name}", CarCategory.{category},\n'
            f'            {length}, {cx}, {width}, {lift}, {wheels}, {storage}, {rows}, {axles[0]}, {axles[1]}, '
            f'{plate[0]}, {plate[1]},\n'
            f'            new int[][] {{{seat_text}}},\n'
            f'            new int[] {{{", ".join(map(str, heights))}}})')


def stats(built):
    def update(path, key, values):
        text = path.read_text(encoding="utf-8")
        data = json.loads(text)
        data.setdefault(key, {})
        # Only new vehicles get the table's first guess: numbers tuned by hand in the file stay.
        for name, value in values.items():
            data[key].setdefault(name, value)
        path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")

    update(DATA / "car_stats/default.json", "body_speed", {v[0]: v[4] for v in VEHICLES})
    update(DATA / "car_stats/default.json", "body_acceleration", {v[0]: v[5] for v in VEHICLES})
    update(DATA / "car_fuel/default.json", "body_use", {v[0]: v[6] for v in VEHICLES})


def frame_parts():
    path = JAVA / "garage/CarPartKind.java"
    text = path.read_bytes().decode("utf-8")
    nl = "\r\n" if "\r\n" in text else "\n"
    ids = [f[0] for f in FIRST] + [v[0] for v in VEHICLES]
    lines = "".join(f"    FRAME_{i.upper()}(Slot.FRAME, CarBody.{i.upper()}.ordinal()),{nl}" for i in ids)
    text, n = re.subn(r"(    FRAME_\w+\(Slot\.FRAME, CarBody\.\w+\.ordinal\(\)\),\r?\n)+", lambda m: lines, text)
    assert n == 1
    path.write_bytes(text.encode("utf-8"))


def redo(names):
    """Exports only the named vehicles, patching their entries into what is there; a new one is put at the end."""
    rng = random.Random(4)
    body_java, reference = JAVA / "vehicle/CarBody.java", ROOT / "tools/vehicle-model-reference.txt"
    java, lines = body_java.read_text(encoding="utf-8"), reference.read_text(encoding="utf-8").splitlines()
    for ident, name, module, category, _, _, _, max_storage, rows in VEHICLES:
        if ident not in names:
            continue
        v = Vehicle(ident, module, category, max_storage)
        plain, found = export(v)
        at = next((i for i, line in enumerate(lines) if line.startswith(ident + " ")), len(lines))
        lines = [line for line in lines if not line.startswith(ident + " ")]
        lines[at:at] = references(v, rng)
        icons(v, plain, found)
        along, heights = footprint(v, finished(v))
        entry = java_entry(ident, name, category, v.length, v.cx, v.box_width, v.lift, 2 if v.bike else 4,
                           max_storage, rows, (v.axles[0], v.axles[-1]), v.plate, v.seats, heights)
        java, n = re.subn(rf'    {ident.upper()}\(\d+, "{ident}".*?new int\[\] \{{[\d, ]*\}}\)', lambda m: entry, java,
                          flags=re.S)
        if n == 0:
            # New: after the last one, whose entry ends the list with a semicolon.
            java, n = re.subn(r'(new int\[\] \{[\d, ]*\}\));', lambda m: m.group(1) + ",\n" + entry + ";", java)
        assert n == 1, ident
        print(ident, "done", flush=True)
    body_java.write_text(java, encoding="utf-8", newline="\n")
    reference.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    frame_parts()
    stats(None)


def main():
    if len(sys.argv) > 1 and sys.argv[1] == "--icons":
        # Only the item icons, for every vehicle; nothing else is touched.
        for ident, name, module, category, _, _, _, max_storage, rows in VEHICLES:
            v = Vehicle(ident, module, category, max_storage)
            plain, found = export(v)
            icons(v, plain, found)
        return
    if len(sys.argv) > 1:
        redo(set(sys.argv[1:]))
        return
    rng = random.Random(3)
    entries, lines = [], []
    for ident, name, category, length, driver, storage, axles, plate, heights in FIRST:
        passenger = (36 - driver[0], driver[1], driver[2])
        seats = [driver, passenger]
        if ident in FIRST_REAR:
            seats += [(driver[0], driver[1], FIRST_REAR[ident]), (36 - driver[0], driver[1], FIRST_REAR[ident])]
        entries.append(java_entry(ident, name, category, length, 18, 36, 5, 4, storage, 1, axles, plate,
                                  seats, heights))
    for ident, name, module, category, _, _, _, max_storage, rows in VEHICLES:
        v = Vehicle(ident, module, category, max_storage)
        plain, found = export(v)
        lines += references(v, rng)
        icons(v, plain, found)
        basic = finished(v)
        along, heights = footprint(v, basic)
        entries.append(java_entry(ident, name, category, v.length, v.cx, v.box_width, v.lift, 2 if v.bike else 4,
                                  max_storage, rows, (v.axles[0], v.axles[-1]), v.plate, v.seats, heights))
        print(f"{ident}: {v.length} long, {v.box_width} wide, {len(v.seats)} seats, {len(basic)} cubes")
    (JAVA / "vehicle/CarBody.java").write_text(BODY_JAVA % ",\n".join(entries), encoding="utf-8", newline="\n")
    (ROOT / "tools/vehicle-model-reference.txt").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    frame_parts()
    stats(None)
    print(len(entries), "bodies,", len(lines), "reference builds")


if __name__ == "__main__":
    main()
