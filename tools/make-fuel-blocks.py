"""
Writes what the fuel system needs apart from Java: the machine shapes (coloured boxes, in
sixteenths of a block) and their palette texture, the oil deposit texture, the crude can icon,
loot tables, the pickaxe tag, recipes and the oil's world generation.
Run make-part-icons.py first, as the crude can is recoloured from the empty can.

    python make-fuel-blocks.py
"""
import json
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/cars_3b5alek"
DATA = ROOT / "src/main/resources/data/cars_3b5alek"
MOD = "cars_3b5alek:"

COLOURS = {"dark": (60, 62, 70), "steel": (140, 144, 154), "chrome": (210, 214, 222), "black": (30, 30, 34),
           "red": (184, 40, 36), "gold": (226, 180, 54), "green": (70, 126, 84), "white": (236, 240, 246),
           "screen": (120, 220, 140), "orange": (240, 140, 40)}
ORDER = list(COLOURS)

# (colour, x, y, z, width, height, depth); the front is z = 0. Shapes may reach one block up.
MODELS = {
    "pump_jack": [("dark", 0, 0, 0, 16, 2, 16),
                  ("red", 4, 2, 7, 1, 11, 2), ("red", 11, 2, 7, 1, 11, 2), ("red", 4, 13, 7, 8, 1, 2),
                  ("red", 4, 2, 5, 1, 6, 2), ("red", 11, 2, 5, 1, 6, 2), ("red", 4, 2, 9, 1, 6, 2),
                  ("red", 11, 2, 9, 1, 6, 2),
                  ("gold", 7, 14, -2, 2, 2, 20), ("gold", 6, 8, -4, 4, 10, 3), ("chrome", 7, 2, -3, 2, 6, 2),
                  ("steel", 5, 2, 11, 6, 6, 5), ("black", 6, 3, 16, 4, 4, 1), ("chrome", 7, 8, 15, 2, 7, 2)],
    "refinery": [("dark", 0, 0, 0, 16, 2, 16),
                 ("steel", 2, 2, 5, 6, 22, 8), ("steel", 1, 2, 6, 8, 22, 6), ("dark", 0, 8, 7, 10, 1, 4),
                 ("dark", 0, 16, 7, 10, 1, 4), ("chrome", 3, 24, 7, 4, 4, 4),
                 ("green", 10, 2, 4, 5, 12, 9), ("dark", 9, 7, 6, 7, 1, 5), ("chrome", 7, 18, 8, 7, 2, 2),
                 ("chrome", 12, 14, 8, 2, 4, 2),
                 ("black", 3, 4, 4, 4, 4, 1), ("orange", 4, 5, 3, 2, 2, 1)],
    "fuel_station": [("steel", 1, 0, 3, 14, 2, 10),
                     ("red", 3, 2, 5, 10, 20, 6), ("white", 2, 22, 4, 12, 4, 8), ("black", 4, 13, 4, 8, 6, 1),
                     ("screen", 5, 15, 3, 6, 2, 1), ("dark", 5, 5, 4, 6, 5, 1),
                     ("black", 13, 10, 6, 2, 8, 2), ("black", 15, 6, 6, 1, 14, 2), ("chrome", 13, 17, 6, 2, 2, 2)],
}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def model(boxes):
    elements = []
    for colour, x, y, z, w, h, d in boxes:
        # Every face shows the middle of that colour's square on the palette.
        column = ORDER.index(colour)
        uv = [column % 4 * 4 + 1, column // 4 * 4 + 1, column % 4 * 4 + 3, column // 4 * 4 + 3]
        assert -16 <= x and x + w <= 32 and -16 <= z and z + d <= 32 and 0 <= y and y + h <= 32, (colour, x, y, z)
        elements.append({"from": [x, y, z], "to": [x + w, y + h, z + d],
                         "faces": {side: {"texture": "#paint", "uv": uv}
                                   for side in ("north", "south", "east", "west", "up", "down")}})
    return {"parent": "minecraft:block/block",
            "textures": {"paint": MOD + "block/machine_paint", "particle": MOD + "block/machine_paint"},
            "elements": elements}


def textures():
    paint = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for i, name in enumerate(ORDER):
        paint.paste(COLOURS[name] + (255,), (i % 4 * 4, i // 4 * 4, i % 4 * 4 + 4, i // 4 * 4 + 4))
    paint.save(ASSETS / "textures/block/machine_paint.png")

    # Grey stone with black, faintly purple seeps.
    random.seed(7)
    oil = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            shade = random.randint(-10, 10)
            oil.putpixel((x, y), (116 + shade, 116 + shade, 118 + shade, 255))
    for cx, cy, r in ((4, 4, 2), (11, 5, 2), (7, 11, 3), (13, 12, 1), (2, 13, 1)):
        for x in range(16):
            for y in range(16):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                    oil.putpixel((x, y), (24, 20, 28, 255))
        oil.putpixel((cx - 1, cy - 1), (112, 86, 140, 255))
    oil.save(ASSETS / "textures/block/oil_deposit.png")

    # The crude can is the empty can's shape in black with a purple glint.
    can = Image.open(ASSETS / "textures/item/empty_can.png").convert("RGBA")
    recolour = {(110, 116, 124): (40, 34, 46), (160, 166, 176): (122, 96, 150), (74, 78, 86): (22, 18, 28)}
    can.putdata([recolour[p[:3]] + (p[3],) if p[:3] in recolour else p for p in can.get_flattened_data()])
    can.save(ASSETS / "textures/item/crude_can.png")


def main():
    textures()
    for name, boxes in MODELS.items():
        write(ASSETS / f"models/block/{name}.json", model(boxes))

    blocks = (*MODELS, "oil_deposit")
    for name in blocks:
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block", "random_sequence": MOD + "blocks/" + name,
            # A mined deposit drops nothing: otherwise one block carried home would be endless oil.
            "pools": [] if name == "oil_deposit" else
            [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": MOD + name}]}]})

    tag = ROOT / "src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json"
    values = json.loads(tag.read_text(encoding="utf-8"))
    values["values"] += [MOD + name for name in blocks if MOD + name not in values["values"]]
    write(tag, values)

    iron, plate, wiring = "minecraft:iron_ingot", MOD + "steel_plate", MOD + "wiring"
    recipes = {
        "pump_jack": [plate, plate, plate, plate, iron, iron, MOD + "gear_set", "minecraft:piston"],
        "refinery": [plate, plate, plate, "minecraft:furnace", "minecraft:bucket", "minecraft:glass", iron, iron],
        "fuel_station": [plate, plate, wiring, "minecraft:bucket", "minecraft:red_dye", iron, iron],
        "empty_can": [iron, iron, iron, "minecraft:green_dye"],
    }
    for name, ingredients in recipes.items():
        write(DATA / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shapeless", "category": "equipment", "ingredients": ingredients,
            "result": {"id": MOD + name, **({"count": 2} if name == "empty_can" else {})}})
    # Same unlock as the car parts, so the recipe book shows them too.
    write(DATA / "advancement/recipes/fuel.json", {
        "criteria": {"has_iron": {"trigger": "minecraft:inventory_changed",
                                  "conditions": {"items": [{"items": iron}]}}},
        "requirements": [["has_iron"]],
        "rewards": {"recipes": [MOD + name for name in recipes]}})

    # Underground pockets in the overworld. Only land generated from now on gets them.
    write(DATA / "worldgen/feature/oil_deposit.json", {
        "type": "minecraft:ore", "discard_chance_on_air_exposure": 0.0, "size": 48,
        "targets": [{"state": MOD + "oil_deposit",
                     "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:" + rock}}
                    for rock in ("stone_ore_replaceables", "deepslate_ore_replaceables")]})
    write(DATA / "worldgen/placed_feature/oil_deposit.json", {
        "feature": MOD + "oil_deposit",
        "placement": [{"type": "minecraft:rarity_filter", "chance": 6}, {"type": "minecraft:in_square"},
                      {"type": "minecraft:height_range", "height": {
                          "type": "minecraft:uniform", "min_inclusive": {"absolute": -10},
                          "max_inclusive": {"absolute": 45}}},
                      {"type": "minecraft:biome"}]})
    write(DATA / "neoforge/biome_modifier/oil_deposit.json", {
        "type": "neoforge:add_features", "biomes": "#minecraft:is_overworld",
        "features": MOD + "oil_deposit", "step": "underground_ores"})
    print("fuel files written")


main()
