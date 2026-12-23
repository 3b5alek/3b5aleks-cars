"""
Turns the approved drawings in design/drafts/v2 into the model files the game loads, so the
cars in game are the cars in the pictures. Run again after changing a drawing.

A car is a grid of coloured cubes (1/16 block each). Each file holds the body, plus one "patch"
per part option: cubes to take away and cubes to set. The game applies them in the order in
compose() below; --check proves that gives the same cubes as the drawing code.
"""
import hashlib
import json
import random
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "design/drafts/v2"))
import cars    # noqa: E402
import parts   # noqa: E402
import refit   # noqa: E402

OUT = ROOT / "src/main/resources/assets/cars_3b5alek/car_models"
REFERENCE = ROOT / "tools/car-model-reference.txt"  # read by tools/CarShapeCheck.java
BODIES = ("roadster", "hatchback", "sedan", "coupe", "classic")
WHEELS = ("basic", "sports", "offroad")
GLASS_ALPHA = 115
LOOSE = parts.c.WHEEL_PARTS + ("springs", "spoiler")


# Which part a cube belongs to, so the garage can show only what has been put in. The numbers are
# CarShape's groups in the game; the names are the drawing's, grouped as in garage_sheet().
GROUPS = (
    ("frame", "axles", "springs"),
    ("engine", "blower", "exhaust", "tips", "side pipes", "scoop"),
    ("gearbox",),
    ("fuel tank",),
    ("seats", "floor", "dash", "steering"),
    ("body", "hood", "fenders", "nose", "rear body", "boot lid", "trunk lid", "wells", "door front", "door rear",
     "bumper front", "bumper rear", "roof", "deck", "tailgate", "hatch", "soft top", "running boards", "spares"),
    ("glass", "screen", "mirrors"),
    ("lights", "grille"),
    ("wheel FL",),
    ("wheel FR",),
    ("wheel RL",),
    ("wheel RR",),
    ("turbo",),
    ("spoiler",),
    ("storage", "bay floor"),
    (),  # 15, 16: the third axle's wheels, which these cars do not have
    (),
    ("doorL",),
    ("doorR",),
)
GROUP_OF = {name: number for number, names in enumerate(GROUPS) for name in names}


def cubes(model):
    """position -> (r, g, b, alpha, group)"""
    return {k: (*map(int, c[0]), GLASS_ALPHA if c[2] else 255, GROUP_OF[c[1]]) for k, c in model.cells.items()}


# The newer cars' cabin fitted to these five (user's go-ahead 2026-12-09, preview
# design/drafts/v6-first-five-cabins.png): dash z, dash y, floor y, cabin end z, seat colour.
CABIN = {"sedan": (27, 14, 5, 56, refit.MODERN), "hatchback": (23, 14, 5, 52, refit.MODERN),
         "roadster": (29, 13, 6, 50, refit.LEATHER), "coupe": (29, 12, 5, 50, refit.MODERN),
         "classic": (25, 17, 6, 60, refit.LEATHER)}


def draw(body):
    dash_z, dash_y, floor_y, end_z, colour = CABIN[body]
    refit.install(colour)
    try:
        m = getattr(cars, body)()
    finally:
        refit.uninstall()
    return refit.cabin(m, dash_z, dash_y, floor_y, end_z)


def bare(body):
    m = draw(body)
    m.drop(*LOOSE)
    return m




def patches(body):
    base = bare(body)
    plain = cubes(base)
    found = {}

    def add(name, change, start=None):
        m = (start or base).copy()
        held = dict(m.cells)  # keeps the old entries alive, so a rewritten cube is a different object
        before = cubes(m)
        change(m)
        after = cubes(m)
        # Everything the part wrote, even where the colour stayed the same: it covers other parts.
        found[name] = ({k: v for k, v in after.items() if m.cells[k] is not held.get(k) or before.get(k) != v},
                       [k for k in before if k not in after])

    for kind in WHEELS:
        m = draw(body)
        parts.add_wheels(m, kind)
        found["wheels_" + kind] = ({k: v for k, v in cubes(m).items()
                                    if m.cells[k][1] in parts.c.WHEEL_PARTS + ("springs",)}, [])
    for level in (1, 2, 3):
        add(f"engine{level}", lambda m: parts.engine(m, level))
        add(f"turbo{level}", lambda m: parts.turbo(m, level))
        add(f"spoiler{level}", lambda m: parts.spoiler(m, level))
        add(f"panels{level}", lambda m: parts.panels(m, level))
    for light in range(4):
        for wing in range(4):
            # The lid line goes round whatever rests on the lid, so it depends on the spoiler too.
            start = base.copy()
            parts.panels(start, light)
            parts.spoiler(start, wing)
            for size in range(1, base.mounts["max_storage"] + 1):
                add(f"storage{size}_panels{light}_spoiler{wing}", lambda m: parts.storage(m, size, "B"), start)
    return base, plain, found


def compose(plain, found, wheels, engine, turbo, spoiler, panels, storage):
    """The same steps as CarShape.compose in the game."""
    lift = parts.WHEELS[WHEELS[wheels]][2]
    now = {(x, y + lift, z): v for (x, y, z), v in plain.items()}

    def apply(name):
        added, removed = found[name]
        for x, y, z in removed:
            now.pop((x, y + lift, z), None)
        now.update({(x, y + lift, z): v for (x, y, z), v in added.items()})

    if panels:
        apply(f"panels{panels}")
    # After the panels, so panels never paint a wheel; wheels are stored at their own height.
    now.update(found["wheels_" + WHEELS[wheels]][0])
    apply(f"engine{engine}")
    if turbo:
        apply(f"turbo{turbo}")
    if spoiler:
        apply(f"spoiler{spoiler}")
    if storage:
        apply(f"storage{storage}_panels{panels}_spoiler{spoiler}")
    return now


def boxes(cells):
    """Merges cubes of one colour into boxes, to keep the files small: [(x, y, z, w, h, d, colour)]."""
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


def export(body):
    base, plain, found = patches(body)
    palette = []

    def flat(cells):
        numbers = []
        for *shape, colour in boxes(cells):
            if colour not in palette:
                palette.append(colour)
            numbers += [*shape, palette.index(colour)]
        return numbers

    data = {
        "length": base.mounts["L"],
        "driver": list(base.mounts["driver"]),
        "maxStorage": base.mounts["max_storage"],
        "axles": [base.mounts["zf"], base.mounts["zr"]],
        "body": flat(plain),
        "patches": {name: {"set": flat(added), "remove": flat({k: (0, 0, 0, 0, 0) for k in removed})}
                    for name, (added, removed) in found.items()},
    }
    data["palette"] = [(a << 24) | (r << 16) | (g << 8) | b for r, g, b, a, _ in palette]
    data["groups"] = [group for *_, group in palette]
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"{body}.json").write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")
    import importlib.util
    spec = importlib.util.spec_from_file_location("mark_paint", Path(__file__).with_name("mark-paint.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    module.mark_file(OUT / f"{body}.json")
    print(f"{body}: length {data['length']}, driver {base.mounts['driver']}, storage up to "
          f"{base.mounts['max_storage']}, {len(data['body']) // 7} body boxes, "
          f"{(OUT / f'{body}.json').stat().st_size // 1024} KiB")


def export_garage():
    """The floor, toolbench and the four stands from the garage drawing, moved onto whole blocks."""
    import make_sheets
    from vox import Model

    def moved(model, names):
        cells = {}
        for (x, y, z), c in model.cells.items():
            if c[1] not in names:
                continue
            if c[1] == "bench":
                x, z = x - 3, z - 8  # the bench fills the two blocks beside the floor
            cells[(x, y + 1, z)] = (*map(int, c[0]), 255, 0)  # the floor lies on the ground, not in it
        return cells

    drawn = make_sheets.garage_cells(Model(), 3, True)
    palette = []

    def flat(cells):
        numbers = []
        for *shape, colour in boxes(cells):
            if colour not in palette:
                palette.append(colour)
            numbers += [*shape, palette.index(colour)]
        return numbers

    data = {"base": flat(moved(drawn, ("floor", "bench"))), "stands": flat(moved(drawn, ("holder",)))}
    data["palette"] = [(a << 24) | (r << 16) | (g << 8) | b for r, g, b, a, _ in palette]
    (OUT / "garage.json").write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")
    print(f"garage: {len(data['base']) // 7} floor and bench boxes, {len(data['stands']) // 7} stand boxes")


def references(count=30):
    """One line per sample build: the choices, the number of cubes and a fingerprint of them all."""
    rng = random.Random(2)
    lines = []
    for body in BODIES:
        base, plain, found = patches(body)
        top = base.mounts["max_storage"]
        specs = [(w, 1, 0, 0, 0, 0) for w in range(3)] + [(2, 3, 3, 3, 3, top)]
        specs += [(rng.randrange(3), rng.randrange(1, 4), rng.randrange(4), rng.randrange(4), rng.randrange(4),
                   rng.randrange(top + 1)) for _ in range(count - len(specs))]
        for spec in specs:
            cells = compose(plain, found, *spec)
            lowest = min(y for _, y, _ in cells)
            if lowest != 0:
                sys.exit(f"{body} {spec}: lowest cube is at height {lowest}, not on the ground")
            text = "".join(f"{x},{y},{z},{(a << 24) | (r << 16) | (g << 8) | b}\n"
                           for (x, y, z), (r, g, b, a, _) in sorted(cells.items()))
            lines.append(f"{body} {' '.join(map(str, spec))} {len(cells)} {hashlib.sha1(text.encode()).hexdigest()}")
    REFERENCE.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"{len(lines)} reference builds written")


def weave_free(colour):
    """Raising the body by an odd number flips the carbon weave, which looks the same."""
    if colour is None:
        return None
    c, c2 = parts.c.CARBON, parts.c.CARBON2
    for shade in (1.0, 0.62):
        if colour[:3] in (parts.shade(c, shade), parts.shade(c2, shade)):
            return ("carbon", shade, colour[4])
    return colour


def check(count=100):
    """Composed from patches must equal what the drawing code builds."""
    rng = random.Random(1)
    for body in BODIES:
        base, plain, found = patches(body)
        worst = (0, None)
        for n in range(count):
            spec = (rng.randrange(3), rng.randrange(1, 4), rng.randrange(4), rng.randrange(4), rng.randrange(4),
                    rng.randrange(base.mounts["max_storage"] + 1))
            wheels, engine, turbo, spoiler, panels, storage = spec
            m = parts.build(lambda: draw(body), WHEELS[wheels], engine, turbo, spoiler, panels)
            if storage:
                parts.storage(m, storage, "B")
            real, ours = cubes(m), compose(plain, found, *spec)
            keys = real.keys() | ours.keys()
            wrong = sum(1 for k in keys if weave_free(real.get(k)) != weave_free(ours.get(k)))
            if wrong > worst[0]:
                worst = (wrong, spec)
        print(f"{body}: worst difference {worst[0]} cubes in {count} builds"
              + (f" (wheels, engine, turbo, spoiler, panels, storage = {worst[1]})" if worst[0] else ""))


if __name__ == "__main__":
    if "--check" in sys.argv:
        check()
    else:
        for name in BODIES:
            export(name)
        references()
        export_garage()
