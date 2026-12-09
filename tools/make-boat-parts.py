"""
Writes what the boatyard needs apart from Java: its block shape, the boat part icons, the visible
upgrades (outboards and hull plating) for each boat, loot table, pickaxe tag and recipes.

    python make-boat-parts.py
"""
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "design/drafts/v4"))
import boatyard  # noqa: E402
import boats  # noqa: E402

ASSETS = ROOT / "src/main/resources/assets/cars_3b5alek"
DATA = ROOT / "src/main/resources/data/cars_3b5alek"
MOD = "cars_3b5alek:"

# id: (drawing, half width)
BOATS = {"rowboat": (boats.rowboat, 12), "jet_ski": (boats.jet_ski, 9), "speedboat": (boats.speedboat, 18),
         "fishing_boat": (boats.fishing_boat, 18), "pontoon": (boats.pontoon, 18),
         "patrol_boat": (boats.patrol_boat, 18), "cabin_cruiser": (boats.cabin_cruiser, 20),
         "tugboat": (boats.tug, 20), "yacht": (boats.yacht, 22)}


def write(path, data, compact=False):
    path.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(data, separators=(",", ":")) if compact else json.dumps(data, indent=2)
    path.write_text(text + "\n", encoding="utf-8", newline="\n")


def block_model():
    """The slipway crane, from the drawing the user picked."""
    order = list(boatyard.COLOURS)
    paint = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for i, name in enumerate(order):
        paint.paste(boatyard.COLOURS[name] + (255,), (i % 4 * 4, i // 4 * 4, i % 4 * 4 + 4, i // 4 * 4 + 4))
    paint.save(ASSETS / "textures/block/boatyard_paint.png")
    elements = []
    for colour, x, y, z, w, h, d in boatyard.CRANE:
        column = order.index(colour)
        uv = [column % 4 * 4 + 1, column // 4 * 4 + 1, column % 4 * 4 + 3, column // 4 * 4 + 3]
        assert -16 <= x and x + w <= 32 and -16 <= z and z + d <= 32 and 0 <= y and y + h <= 32, (colour, x, y, z)
        elements.append({"from": [x, y, z], "to": [x + w, y + h, z + d],
                         "faces": {side: {"texture": "#paint", "uv": uv}
                                   for side in ("north", "south", "east", "west", "up", "down")}})
    write(ASSETS / "models/block/boatyard.json", {
        "parent": "minecraft:block/block",
        "textures": {"paint": MOD + "block/boatyard_paint", "particle": MOD + "block/boatyard_paint"},
        "elements": elements})


def overlay(name, cells):
    """A model file of extra cubes, {(x, y, z): colour}, drawn over a boat."""
    palette, body = [], []
    for (x, y, z), rgb in sorted(cells.items()):
        argb = 255 << 24 | rgb[0] << 16 | rgb[1] << 8 | rgb[2]
        if argb not in palette:
            palette.append(argb)
        body += [x, y, z, 1, 1, 1, palette.index(argb)]
    write(ASSETS / "car_models" / f"{name}.json", {"palette": palette, "body": body}, compact=True)


def box(cells, taken, x, y, z, w, h, d, rgb):
    """Only where the boat itself has nothing, so the two never flicker through each other."""
    for i in range(x, x + w):
        for j in range(max(0, y), y + h):
            for k in range(z, z + d):
                if (i, j, k) not in taken:
                    cells[(i, j, k)] = rgb


def outboard(cells, taken, cx, top, back, big, stripe, narrow):
    """Bigger than the drawn stock motor (8 wide, 16 tall), which these stand in for."""
    w, h, d = (10, 15, 8) if big else (8, 14, 7)
    if narrow:
        w, h, d = w - 3, h - 5, d - 2
    y = min(top - 4, 7)
    box(cells, taken, cx - w // 2, y, back, w, h, d, (58, 62, 72))
    box(cells, taken, cx - w // 2 + 1, y + h, back + 1, w - 2, 3, d - 2, (34, 36, 42))
    box(cells, taken, cx - w // 2, y + h - 4, back, w, 3, d, stripe)
    box(cells, taken, cx - 2, 0, back + 1, 4, y, 3, (150, 154, 164))
    box(cells, taken, cx - 4, 2, back + 4, 8, 2, 1, (232, 186, 56))
    box(cells, taken, cx - 1, 0, back + 4, 2, 7, 1, (232, 186, 56))


def upgrades(name, make, half):
    model = make()[0]
    motor = {k for k, c in model.cells.items() if c[1] in ("motor", "shaft", "prop")}
    taken = set(model.cells) - motor
    width = half * 2
    hull = [(x, y, z) for x, y, z in taken if 0 <= x < width]
    # The stern is measured near a side, where no outboard or platform sticks out past the hull.
    side = {x for x, y, z in hull if y in (7, 8, 9)}
    near = min(side) + 2
    stern = [(y, z) for x, y, z in hull if x == near]
    end = max(z for y, z in stern if y in (7, 8, 9)) + 1
    transom = min(14, max(y for y, z in stern if z >= end - 4 and y <= 18))
    if name != "rowboat":
        engine2, engine3 = {}, {}
        red, gold = (196, 44, 40), (232, 186, 56)
        pair = (half - max(5, half // 2) - 1, half + max(5, half // 2) + 1)
        if name == "patrol_boat":
            # Already two: both grow.
            for cx in pair:
                outboard(engine2, taken, cx, transom, end, False, red, half < 12)
                outboard(engine3, taken, cx, transom, end, True, gold, half < 12)
        else:
            outboard(engine2, taken, half, transom, end, True, red, half < 12)
            for cx in pair:
                outboard(engine3, taken, cx, transom, end, half >= 18, gold, half < 12)
        overlay(f"{name}_engine2", engine2)
        overlay(f"{name}_engine3", engine3)
    # A band of plates one cube outside the hull, just above the water.
    for level, (plate, rivet) in enumerate((((150, 154, 164), (96, 100, 110)), ((82, 86, 96), (180, 184, 192)),
                                            ((38, 40, 48), (232, 186, 56))), start=1):
        cells = {}
        for z in sorted({z for _, _, z in hull}):
            for y in (5, 6, 7):
                across = [x for x, j, k in hull if j == y and k == z]
                if across:
                    colour = rivet if y == 6 and z % 8 == 4 else plate
                    box(cells, taken, min(across) - 1, y, z, 1, 1, 1, colour)
                    box(cells, taken, max(across) + 1, y, z, 1, 1, 1, colour)
        overlay(f"{name}_plating{level}", cells)
    print(name, "upgrades")


# Item icons. A level shows as that many gold dots along the bottom.
def icon(name, draw, level=0):
    picture = Image.new("RGBA", (16, 16))
    pen = ImageDraw.Draw(picture)
    draw(pen)
    for i in range(level):
        pen.rectangle([1 + i * 4, 13, 2 + i * 4, 14], (240, 190, 40, 255), (96, 66, 10, 255))
    picture.save(ASSETS / "textures/item" / f"{name}.png")


DARK, STEEL, LIGHT, EDGE = (52, 56, 66), (140, 146, 158), (214, 218, 226), (24, 26, 32)


def engine(pen):
    pen.rectangle([4, 1, 12, 6], DARK, EDGE)
    pen.line([5, 4, 11, 4], (196, 44, 40))
    pen.rectangle([7, 7, 9, 11], STEEL, EDGE)
    pen.line([4, 12, 12, 12], STEEL)
    pen.line([2, 3, 3, 3], LIGHT)


def propeller(pen):
    for blade in ([6, 1, 10, 6], [1, 8, 6, 12], [10, 8, 14, 12]):
        pen.ellipse(blade, (206, 160, 70), (110, 82, 30))
    pen.ellipse([6, 6, 10, 10], LIGHT, EDGE)


def rudder(pen):
    pen.rectangle([7, 0, 8, 4], STEEL, EDGE)
    pen.polygon([(5, 4), (11, 4), (12, 12), (5, 12)], (60, 100, 168), EDGE)


def plating(pen):
    pen.polygon([(1, 3), (14, 3), (12, 12), (3, 12)], STEEL, EDGE)
    for x in (4, 7, 10):
        for y in (5, 9):
            pen.point((x, y), EDGE)


def tank(pen):
    pen.rounded_rectangle([2, 3, 13, 11], 3, (40, 84, 150), EDGE)
    pen.rectangle([6, 1, 9, 3], LIGHT, EDGE)
    pen.line([5, 4, 5, 10], (120, 164, 224))


def hold(pen):
    pen.rectangle([2, 3, 13, 12], (150, 108, 66), (66, 46, 28))
    pen.line([2, 6, 13, 6], (104, 74, 46))
    pen.line([2, 9, 13, 9], (104, 74, 46))
    pen.rectangle([7, 5, 8, 7], (226, 180, 54))


def oars(pen):
    for a, b, blade in (((3, 2), (12, 13), [1, 1, 4, 5]), ((12, 2), (3, 13), [11, 1, 14, 5])):
        pen.line([a, b], (150, 108, 66), 2)
        pen.ellipse(blade, (206, 180, 128), (104, 74, 46))


def hull_icon(name):
    """The boat's own shape in primer grey on a pair of stocks."""
    boat = Image.open(ASSETS / "textures/item" / f"{name}.png").convert("RGBA")
    grey = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            r, g, b, a = boat.getpixel((x, y))
            if a:
                shade = (r + g + b) // 6 + 70
                grey.putpixel((x, y), (shade, shade, shade + 8, 255))
    lowest = grey.getbbox()[3]
    pen = ImageDraw.Draw(grey)
    for x in (3, 11):
        pen.rectangle([x, min(lowest, 14), x + 1, 15], (150, 108, 66))
    grey.save(ASSETS / "textures/item" / f"hull_{name}.png")


def icons():
    icon("oars", oars)
    for level in (1, 2, 3):
        for name, draw in (("boat_engine", engine), ("propeller", propeller), ("rudder", rudder),
                           ("hull_plating", plating), ("marine_tank", tank), ("cargo_hold", hold)):
            icon(f"{name}_{level}", draw, level)
    for name in BOATS:
        hull_icon(name)


def recipes():
    iron, plate, planks = "minecraft:iron_ingot", MOD + "steel_plate", "minecraft:oak_planks"
    gold, diamond, copper = "minecraft:gold_ingot", "minecraft:diamond", "minecraft:copper_ingot"
    gears, wiring = MOD + "gear_set", MOD + "wiring"
    out = {
        "boatyard": [planks, planks, planks, planks, iron, iron, "minecraft:iron_chain", plate],
        "hull_rowboat": [planks] * 5,
        "hull_jet_ski": [plate, plate, "minecraft:blue_dye", "minecraft:white_dye", planks],
        "hull_speedboat": [plate, plate, plate, planks, planks, "minecraft:red_dye"],
        "hull_fishing_boat": [plate, plate, planks, planks, planks, planks, "minecraft:green_dye"],
        "hull_pontoon": [plate, plate, plate, plate, planks, planks, planks],
        "hull_patrol_boat": [plate, plate, plate, plate, iron, iron, "minecraft:blue_dye", "minecraft:redstone_lamp"],
        "hull_cabin_cruiser": [plate, plate, plate, plate, plate, "minecraft:glass", "minecraft:glass", planks,
                               "minecraft:white_dye"],
        "hull_tugboat": [plate, plate, plate, plate, plate, plate, "minecraft:iron_block", "minecraft:red_dye"],
        "hull_yacht": [plate, plate, plate, plate, plate, "minecraft:gold_block", diamond, "minecraft:glass",
                       "minecraft:white_dye"],
        "oars": ["minecraft:stick", "minecraft:stick", planks, planks],
        "boat_engine_1": [iron, iron, iron, gears, "minecraft:piston", wiring],
        "boat_engine_2": [MOD + "boat_engine_1", gold, gold, gears, "minecraft:piston"],
        "boat_engine_3": [MOD + "boat_engine_2", diamond, diamond, gears, "minecraft:blaze_powder"],
        "propeller_1": [copper, copper, copper, iron],
        "propeller_2": [MOD + "propeller_1", gold, gold],
        "propeller_3": [MOD + "propeller_2", diamond],
        "rudder_1": [plate, iron, "minecraft:stick"],
        "rudder_2": [MOD + "rudder_1", gold, gears],
        "rudder_3": [MOD + "rudder_2", diamond, gears],
        "hull_plating_1": [plate, plate, plate, plate],
        "hull_plating_2": [MOD + "hull_plating_1", "minecraft:iron_block"],
        "hull_plating_3": [MOD + "hull_plating_2", diamond, diamond, "minecraft:obsidian"],
        "marine_tank_1": [plate, plate, plate, "minecraft:bucket"],
        "marine_tank_2": [MOD + "marine_tank_1", plate, plate],
        "marine_tank_3": [MOD + "marine_tank_2", plate, plate, gold],
        "cargo_hold_1": [planks, planks, planks, "minecraft:chest"],
        "cargo_hold_2": [MOD + "cargo_hold_1", "minecraft:chest", iron],
        "cargo_hold_3": [MOD + "cargo_hold_2", "minecraft:chest", "minecraft:chest", gold],
    }
    for name, ingredients in out.items():
        write(DATA / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shapeless", "category": "equipment", "ingredients": ingredients,
            "result": {"id": MOD + name}})
    book = DATA / "advancement/recipes/boats.json"
    write(book, {
        "criteria": {"has_iron": {"trigger": "minecraft:inventory_changed",
                                  "conditions": {"items": [{"items": iron}]}}},
        "rewards": {"recipes": [MOD + name for name in out]}})
    print(len(out), "recipes")


def main():
    block_model()
    for name, (make, half) in BOATS.items():
        upgrades(name, make, half)
    icons()
    write(DATA / "loot_table/blocks/boatyard.json", {
        "type": "minecraft:block", "random_sequence": MOD + "blocks/boatyard",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": MOD + "boatyard"}]}]})
    tag = ROOT / "src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json"
    values = json.loads(tag.read_text(encoding="utf-8"))
    if MOD + "boatyard" not in values["values"]:
        values["values"].append(MOD + "boatyard")
        write(tag, values)
    recipes()


if __name__ == "__main__":
    main()
