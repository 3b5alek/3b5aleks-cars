"""
Writes what the fuel system needs apart from Java: the machine shapes (coloured boxes in sixteenths
of a block, taken from the approved drawings in design/drafts/v5/fuel_system.py) and their palette
texture, the oil and fuel bucket icons, loot tables, the pickaxe tag, recipes and the oil lakes'
world generation.

    python make-fuel-blocks.py
"""
import json
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "design/drafts/v5"))
import fuel_system3 as design  # noqa: E402

ASSETS = ROOT / "src/main/resources/assets/cars_3b5alek"
DATA = ROOT / "src/main/resources/data/cars_3b5alek"
MOD = "cars_3b5alek:"

# Sixteen colours, one 4 by 4 pixel square each on the palette texture.
PALETTE = [(58, 58, 64), (140, 144, 154), (210, 214, 222), (30, 30, 34), (184, 40, 36), (226, 180, 54),
           (70, 126, 84), (236, 240, 246), (120, 220, 140), (240, 120, 30), (60, 110, 190), (28, 24, 34),
           (110, 90, 150), (160, 165, 175), (140, 30, 28), (170, 205, 225)]
BLOCKS = ("fluid_pump", "fuel_refinery", "fuel_pipe", "storage_tank", "tank_valve", "fuel_station", "loading_arm")


def nearest(colour):
    return min(range(16), key=lambda i: sum((a - b) ** 2 for a, b in zip(PALETTE[i], colour)))


def boxes_of(model):
    """The drawing's voxels as few boxes: (palette index, x, y, z, width, height, depth)."""
    todo = {k: nearest(c[0]) for k, c in model.cells.items()}
    found = []
    for key in sorted(todo, key=lambda k: (k[1], k[2], k[0])):
        if key not in todo:
            continue
        x, y, z = key
        colour = todo[key]
        w = 1
        while todo.get((x + w, y, z)) == colour:
            w += 1
        d = 1
        while all(todo.get((x + i, y, z + d)) == colour for i in range(w)):
            d += 1
        h = 1
        while all(todo.get((x + i, y + h, z + j)) == colour for i in range(w) for j in range(d)):
            h += 1
        for i in range(w):
            for j in range(d):
                for k in range(h):
                    del todo[(x + i, y + k, z + j)]
        found.append((colour, x, y, z, w, h, d))
    return found


def shapes():
    pump = design.pump("oil")
    pump.cells = {k: v for k, v in pump.cells.items() if k[1] >= -16}
    out = {"fluid_pump": boxes_of(pump), "fuel_refinery": boxes_of(design.refinery()),
           "storage_tank": boxes_of(design.tank_block()), "tank_valve_in": boxes_of(design.valve("in")),
           "tank_valve_out": boxes_of(design.valve("out"))}
    for level in range(5):
        out[f"fuel_station_{level}"] = boxes_of(design.station_lower(level))
    out["fuel_station_top"] = boxes_of(design.station_upper())
    # The loading arm's block: base, the foot of the post, a red valve wheel in front, the pipe inlet at the back.
    # Its upper part, which reaches over the trailer, is drawn by tools/export-trailer.py.
    out["loading_arm"] = [(0, 0, 0, 0, 16, 3, 16), (5, 0, 3, 0, 16, 1, 2), (5, 5, 3, 6, 6, 13, 6),
                          (4, 4, 9, 5, 8, 1, 1), (4, 7, 7, 5, 2, 5, 1), (1, 6, 4, 12, 4, 4, 4)]
    out["fuel_pipe_core"] = [(1, 5, 5, 5, 6, 6, 6)]
    out["fuel_pipe_arm"] = [(1, 5, 5, 0, 6, 6, 5), (2, 4, 4, 1, 8, 8, 1)]
    return out


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def model(boxes):
    elements = []
    for column, x, y, z, w, h, d in boxes:
        # Every face shows the middle of that colour's square on the palette.
        uv = [column % 4 * 4 + 1, column // 4 * 4 + 1, column % 4 * 4 + 3, column // 4 * 4 + 3]
        assert -16 <= x and x + w <= 32 and -16 <= z and z + d <= 32 and -16 <= y and y + h <= 32, (column, x, y, z)
        elements.append({"from": [x, y, z], "to": [x + w, y + h, z + d],
                         "faces": {side: {"texture": "#paint", "uv": uv}
                                   for side in ("north", "south", "east", "west", "up", "down")}})
    return {"parent": "minecraft:block/block",
            "textures": {"paint": MOD + "block/machine_paint", "particle": MOD + "block/machine_paint"},
            "elements": elements}


def textures():
    paint = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for i, colour in enumerate(PALETTE):
        paint.paste(colour + (255,), (i % 4 * 4, i // 4 * 4, i % 4 * 4 + 4, i // 4 * 4 + 4))
    paint.save(ASSETS / "textures/block/machine_paint.png")
    for name, colours in BUCKETS.items():
        bucket(*colours).save(ASSETS / f"textures/item/{name}_bucket.png")


# Our own pail: a wire handle, the liquid at the brim, two hoops and a drop on the front.
BUCKETS = {"oil": ((34, 26, 42), (84, 70, 108)), "fuel": ((222, 160, 30), (255, 222, 110))}
PAIL = """
.....kkkkkk.....
...kk......kk...
..k..........k..
.k............k.
.kkkkkkkkkkkkkk.
.kfFFffffffFffk.
.kffffFFfffffFk.
.kkkkkkkkkkkkkk.
..khhhhhhhhddk..
..kwmmmfmmmmdk..
..kwmmFffmmmdk..
...khhffffddk...
...kwmmffmmdk...
...kwmmmmmmdk...
....khhhhddk....
.....kkkkkk.....
""".split()


def bucket(liquid, shine):
    colours = {"k": (38, 40, 46), "h": (150, 156, 166), "d": (92, 97, 107), "w": (214, 219, 226),
               "m": (176, 182, 191), "f": liquid, "F": shine}
    picture = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(PAIL):
        for x, letter in enumerate(row):
            if letter != ".":
                picture.putpixel((x, y), colours[letter] + (255,))
    return picture


FLOWS = {1: ("fuel", (236, 186, 36), (255, 226, 120)), 2: ("oil", (34, 26, 42), (96, 80, 120)),
         3: ("lava", (220, 90, 20), (255, 190, 60))}


def pipe_flow():
    """A window along the pipe showing the fluid going through: an animated strip, one per fluid (FLOW 1-3)."""
    for n, (name, dark, light) in FLOWS.items():
        frames = 8
        img = Image.new("RGBA", (16, 16 * frames))
        for f in range(frames):
            for y in range(16):
                for x in range(16):
                    # Diagonal bands that move one step a frame: reads as flow along the strip.
                    band = (y + x // 4 + f * 2) % 8 < 3
                    img.putpixel((x, f * 16 + y), (light if band else dark) + (255,))
        img.save(ASSETS / f"textures/block/pipe_flow_{name}.png")
        write(ASSETS / f"textures/block/pipe_flow_{name}.png.mcmeta", {"animation": {"frametime": 2}})
        tex = {"flow": MOD + f"block/pipe_flow_{name}", "particle": MOD + f"block/pipe_flow_{name}"}

        def face(uv):
            return {"texture": "#flow", "uv": uv}
        # Around the core: a band on its four sides.
        core = {"from": [4.98, 7, 4.98], "to": [11.02, 9, 11.02],
                "faces": {d: face([0, 7, 16, 9]) for d in ("north", "south", "east", "west")}}
        # Along an arm (it points north, z 0 to 5): a strip on its top, bottom and both sides.
        arm_tb = {"from": [7, 4.98, 0], "to": [9, 11.02, 5], "faces": {d: face([7, 0, 9, 5]) for d in ("up", "down")}}
        arm_ew = {"from": [4.98, 7, 0], "to": [11.02, 9, 5], "faces": {d: face([0, 7, 5, 9]) for d in ("east", "west")}}
        write(ASSETS / f"models/block/fuel_pipe_flow_core_{n}.json", {"textures": tex, "elements": [core]})
        write(ASSETS / f"models/block/fuel_pipe_flow_arm_{n}.json", {"textures": tex, "elements": [arm_tb, arm_ew]})


def main():
    textures()
    pipe_flow()
    for name, boxes in shapes().items():
        write(ASSETS / f"models/block/{name}.json", model(boxes))

    for name in BLOCKS:
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": MOD + name}]}
        if name == "fuel_station":
            # Two-block station: only the lower half drops it.
            pool["condition"] = {"type": "minecraft:match_block", "blocks": MOD + name, "state": {"half": "lower"}}
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block", "random_sequence": MOD + "blocks/" + name, "pools": [pool]})

    tag = ROOT / "src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json"
    values = json.loads(tag.read_text(encoding="utf-8"))
    keep = [v for v in values["values"] if not v.startswith(tuple(MOD + x for x in ("fuel_", "fluid_", "oil_", "storage_", "tank_")))]
    values["values"] = keep + [MOD + name for name in BLOCKS]
    write(tag, values)

    iron, plate, wiring = "minecraft:iron_ingot", MOD + "steel_plate", MOD + "wiring"
    recipes = {
        "fluid_pump": [plate, plate, plate, "minecraft:bucket", "minecraft:piston", iron, MOD + "gear_set"],
        "fuel_refinery": [plate, plate, plate, plate, "minecraft:furnace", "minecraft:bucket", "minecraft:glass", iron,
                          iron],
        "storage_tank": [plate, plate, plate, plate, "minecraft:bucket", iron, iron],
        "tank_valve": [plate, iron, "minecraft:lever", "minecraft:bucket"],
        "small_tank": [plate, plate, plate, plate, plate, plate, "minecraft:bucket", iron, iron],
        "large_tank": [MOD + "small_tank", MOD + "small_tank", MOD + "small_tank", MOD + "small_tank", plate, plate,
                       plate, plate, "minecraft:bucket"],
        "fuel_pipe": [iron, iron, iron],
        "fuel_station": [plate, plate, wiring, "minecraft:bucket", "minecraft:red_dye", iron, iron],
        "empty_can": [iron, iron, iron, "minecraft:green_dye"],
        "loading_arm": [plate, plate, plate, MOD + "fuel_pipe", MOD + "fuel_pipe", "minecraft:bucket", iron, iron,
                        "minecraft:yellow_dye"],
        "tank_trailer": [MOD + "storage_tank", MOD + "storage_tank", plate, plate, plate, plate, MOD + "basic_wheel",
                         MOD + "basic_wheel", iron],
    }
    for name, ingredients in recipes.items():
        if (DATA / f"recipe/{name}.json").exists():
            continue  # laid out by hand in tools/recipe-editor.py, or already made
        write(DATA / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shapeless", "category": "equipment", "ingredients": ingredients,
            "result": {"id": MOD + name, **({"count": {"empty_can": 2, "fuel_pipe": 6}[name]}
                                           if name in ("empty_can", "fuel_pipe") else {})}})
    # Same unlock as the car parts, so the recipe book shows them too.
    write(DATA / "advancement/recipes/fuel.json", {
        "criteria": {"has_iron": {"trigger": "minecraft:inventory_changed",
                                  "conditions": {"items": [{"items": iron}]}}},
        "requirements": [["has_iron"]],
        "rewards": {"recipes": [MOD + name for name in recipes]}})

    # Oil lakes in the caves, made like the underground lava lakes. Only new land gets them.
    write(DATA / "worldgen/feature/oil_lake.json", {
        "type": "minecraft:lake", "barrier": {"id": "minecraft:stone"},
        "can_place_feature": {"type": "minecraft:true"},
        "can_replace_with_air_or_fluid": {"type": "minecraft:not", "predicate": {
            "type": "minecraft:matching_block_tag", "tag": "minecraft:features_cannot_replace"}},
        "can_replace_with_barrier": {"type": "minecraft:not", "predicate": {
            "type": "minecraft:matching_block_tag", "tag": "minecraft:lava_pool_stone_cannot_replace"}},
        "fluid": {"id": MOD + "oil", "properties": {"level": "0"}}})
    write(DATA / "worldgen/placed_feature/oil_lake.json", {
        "feature": MOD + "oil_lake",
        "placement": [
            {"type": "minecraft:rarity_filter", "chance": 12}, {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {
                "type": "minecraft:uniform", "min_inclusive": {"absolute": -48},
                "max_inclusive": {"absolute": 30}}},
            {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 32,
             "target_condition": {"type": "minecraft:all_of", "predicates": [
                 {"type": "minecraft:not", "predicate": {"type": "minecraft:matching_block_tag",
                                                         "tag": "minecraft:air"}},
                 {"type": "minecraft:inside_world_bounds", "offset": [0, -5, 0]}]}},
            {"type": "minecraft:surface_relative_threshold_filter", "heightmap": "OCEAN_FLOOR_WG",
             "max_inclusive": -5},
            {"type": "minecraft:biome"}]})
    write(DATA / "neoforge/biome_modifier/oil_lake.json", {
        "type": "neoforge:add_features", "biomes": "#minecraft:is_overworld",
        "features": MOD + "oil_lake", "step": "lakes"})
    print("fuel files written")


main()
