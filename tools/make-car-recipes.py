"""
Writes the crafting recipes, the recipe-book unlock and the repair costs for the car parts.
Amounts are provisional.

Engines, gearboxes, turbos and spoilers are made only from the mod's own components (plus a dye),
and the components are made from vanilla items. Each level contains the one below, so it always
costs more, and an old part is never wasted when upgrading. The script refuses to run if a rule
is broken.

    python make-car-recipes.py            writes the data files
    python make-car-recipes.py --picture  also draws design/drafts/v2/recipe-tree.png
"""
import json
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from vehicles import VEHICLES  # noqa: E402
DATA = ROOT / "src/main/resources/data/cars_3b5alek"
MOD = "cars_3b5alek:"
FAMILIES = ("engine", "gearbox", "turbo", "spoiler")


def vanilla(name):
    return "minecraft:" + name


IRON, GOLD, DIAMOND, COPPER, REDSTONE, COAL, CHEST, PANE = map(vanilla, (
    "iron_ingot", "gold_ingot", "diamond", "copper_ingot", "redstone", "coal", "chest", "glass_pane"))
IRON_BLOCK, GOLD_BLOCK, KELP = map(vanilla, ("iron_block", "gold_block", "dried_kelp"))


def of(*pairs):
    """of((2, a), b) is two of a and one b."""
    result = []
    for pair in pairs:
        count, item = pair if isinstance(pair, tuple) else (1, pair)
        result += [item] * count
    return result


def m(name):
    return MOD + name


COMPONENTS = {
    # Used by several parts.
    "steel_plate": of((3, IRON), COAL),
    "wiring": of((2, COPPER), REDSTONE),
    "bearing": of((2, IRON), GOLD),
    "hardened_plate": of(m("steel_plate"), (2, GOLD), DIAMOND),                     # for level 2
    "reinforced_plate": of(m("hardened_plate"), vanilla("netherite_scrap"), DIAMOND),  # for level 3
    # Engine.
    "engine_block": of((2, m("steel_plate")), IRON_BLOCK, (2, COPPER)),
    "piston_set": of((3, vanilla("piston")), m("steel_plate"), DIAMOND),
    "spark_plugs": of(m("wiring"), GOLD, vanilla("flint")),
    "crankshaft": of(m("bearing"), (2, m("steel_plate")), (2, IRON)),
    # Gearbox.
    "gear_set": of(m("steel_plate"), (2, IRON), COPPER),
    "clutch": of(m("steel_plate"), (2, vanilla("leather")), m("bearing")),
    # Turbo. Blaze rods and quartz mean a trip to the Nether.
    "turbine": of((2, vanilla("blaze_rod")), (4, COPPER), (2, GOLD), DIAMOND),
    "turbo_housing": of((3, m("steel_plate")), (2, COPPER), vanilla("quartz")),
    # Spoiler.
    "carbon_sheet": of((4, COAL), (4, vanilla("string")), IRON),
    "wing_blade": of((2, m("carbon_sheet")), vanilla("slime_ball")),
    "spoiler_mount": of((2, m("steel_plate")), IRON),
}


# The frames after the first five: metal by class, then a dye and one thing that says which vehicle.
FRAME_METAL = {"MOTORBIKE": [(3, IRON)], "SMALL": [(6, IRON)], "FAST": [(6, IRON), GOLD],
               "OFFROAD": [(7, IRON)], "VAN_AND_BUS": [(5, IRON), IRON_BLOCK], "TRUCK": [(4, IRON), (2, IRON_BLOCK)]}
SIGNATURE = {
    "scooter": ("cyan", "stick"), "street_bike": ("red", "stick"), "sport_bike": ("blue", "feather"),
    "dirt_bike": ("lime", "dried_kelp"), "touring_bike": ("purple", "chest"),
    "quad": ("orange", "slime_ball"),
    "city_mini": ("cyan", "button"), "hot_hatch": ("red", "blaze_powder"), "estate": ("green", "chest"),
    "taxi": ("yellow", "clock"), "police": ("blue", "redstone_lamp"),
    "muscle": ("orange", "blaze_rod"), "grand_tourer": ("gray", "leather"), "supercar": ("lime", "diamond"),
    "rally": ("blue", "slime_ball"), "drag": ("red", "firework_rocket"), "formula": ("red", "feather"),
    "compact_suv": ("green", "compass"), "large_suv": ("black", "chest"), "jeep": ("green", "lead"),
    "pickup": ("red", "barrel"), "double_cab": ("light_blue", "barrel"), "buggy": ("orange", "iron_bars"),
    "monster": ("purple", "slime_block"), "safari": ("brown", "spyglass"),
    "small_van": ("blue", "barrel"), "cargo_van": ("white", "barrel"), "camper": ("white", "white_wool"),
    "ambulance": ("red", "golden_apple"), "ice_cream": ("pink", "snow_block"), "minibus": ("light_gray", "bell"),
    "school_bus": ("yellow", "bell"), "city_bus": ("red", "bell"), "coach": ("blue", "bell"),
    "double_decker": ("red", "ladder"),
    "box_truck": ("blue", "chest"), "flatbed": ("green", "chain"), "dump_truck": ("yellow", "hopper"),
    "tanker": ("light_gray", "cauldron"), "fire_truck": ("red", "water_bucket"), "tow_truck": ("orange", "chain"),
    "garbage_truck": ("green", "composter"), "cement_mixer": ("orange", "cauldron"), "tractor": ("green", "iron_hoe"),
    "semi_tractor": ("blue", "lead"),
}


def new_frames():
    result = {}
    for ident, _, _, category, *_ in VEHICLES:
        if ident == "hypercar":
            # The very expensive one.
            result["frame_hypercar"] = of(vanilla("netherite_ingot"), (4, DIAMOND), (2, GOLD_BLOCK),
                                          m("carbon_sheet"), m("reinforced_plate"))
            continue
        dye, thing = SIGNATURE[ident]
        thing = "stone_button" if thing == "button" else thing
        result[f"frame_{ident}"] = of(*FRAME_METAL[category], vanilla(dye + "_dye"),
                                      vanilla("iron_chain" if thing == "chain" else thing))
    return result


def part_levels(name, first, second, third):
    return {f"{name}_1": first, f"{name}_2": of(m(f"{name}_1"), *second), f"{name}_3": of(m(f"{name}_2"), *third)}


HARD, TOUGH = (2, m("hardened_plate")), (2, m("reinforced_plate"))

PARTS = {
    "garage_bench": of((4, IRON), vanilla("red_dye"), vanilla("crafting_table"), CHEST),
    # The dye is the colour each body is drawn in.
    **{f"frame_{body}": of((6, IRON), vanilla(dye)) for body, dye in (
        ("roadster", "red_dye"), ("hatchback", "blue_dye"), ("sedan", "light_gray_dye"),
        ("coupe", "yellow_dye"), ("classic", "brown_dye"))},
    **new_frames(),
    **part_levels("engine",
                  of(m("engine_block"), (2, m("piston_set")), (2, m("spark_plugs")), m("crankshaft")),
                  [(2, m("piston_set")), (2, m("spark_plugs")), m("crankshaft"), HARD],
                  [m("engine_block"), (2, m("piston_set")), (2, m("spark_plugs")), m("crankshaft"), TOUGH]),
    **part_levels("gearbox",
                  of((2, m("gear_set")), m("clutch"), (2, m("steel_plate")), m("bearing")),
                  [(2, m("gear_set")), m("clutch"), m("bearing"), HARD],
                  [(3, m("gear_set")), m("clutch"), m("bearing"), TOUGH]),
    **part_levels("turbo",
                  of(m("turbine"), m("turbo_housing"), (2, m("bearing")), m("wiring")),
                  [m("turbine"), m("turbo_housing"), (2, m("bearing")), HARD],
                  [(2, m("turbine")), m("turbo_housing"), (2, m("bearing")), TOUGH]),
    **part_levels("spoiler",
                  of(m("wing_blade"), (2, m("spoiler_mount")), m("carbon_sheet"), vanilla("black_dye")),
                  [m("wing_blade"), m("carbon_sheet"), m("spoiler_mount"), m("hardened_plate")],
                  [(2, m("wing_blade")), m("carbon_sheet"), m("spoiler_mount"), m("reinforced_plate")]),
    # Storage is plain vanilla, but dear.
    **part_levels("storage",
                  of((3, CHEST), (4, IRON), vanilla("tripwire_hook")),
                  [(2, CHEST), (3, IRON_BLOCK), (2, GOLD)],
                  [(2, CHEST), (3, GOLD_BLOCK), (2, DIAMOND)]),
    "fuel_tank": of((3, IRON), vanilla("bucket")),
    "fuel_tank_2": of(m("fuel_tank"), (3, IRON), m("steel_plate")),
    "fuel_tank_3": of(m("fuel_tank_2"), (2, GOLD), m("hardened_plate")),
    "car_seats": of((3, vanilla("leather")), IRON),
    "steel_panels": of((5, IRON), vanilla("flint")),
    **part_levels("light_panels",
                  of(m("steel_panels"), (4, COAL)),
                  [(4, COAL), GOLD],
                  [(4, COAL), DIAMOND]),
    "car_glass": of((4, PANE), IRON),
    "car_lights": of((2, PANE), (2, vanilla("glowstone_dust")), REDSTONE),
    "basic_wheel": of((4, KELP), IRON),
    "sports_wheel": of(m("basic_wheel"), GOLD),
    "offroad_wheel": of(m("basic_wheel"), (4, KELP)),
    "snow_wheel": of(m("basic_wheel"), (4, vanilla("iron_nugget"))),
}

RECIPES = {**COMPONENTS, **PARTS}

# What mends a broken part at the garage workbench: its main material, more or rarer by level.
REPAIR = {
    **{f"frame_{body}": (IRON, 3) for body in ("roadster", "hatchback", "sedan", "coupe", "classic")},
    **{f"frame_{v[0]}": (IRON, 2 if v[3] == "MOTORBIKE" else 5 if v[3] == "TRUCK" else 3) for v in VEHICLES},
    "frame_hypercar": (DIAMOND, 2),
    "engine_1": (IRON, 4), "engine_2": (GOLD, 4), "engine_3": (DIAMOND, 2),
    "gearbox_1": (IRON, 3), "gearbox_2": (GOLD, 3), "gearbox_3": (DIAMOND, 1),
    "turbo_1": (COPPER, 4), "turbo_2": (GOLD, 3), "turbo_3": (DIAMOND, 2),
    "spoiler_1": (COAL, 4), "spoiler_2": (GOLD, 2), "spoiler_3": (DIAMOND, 1),
    "storage_1": (CHEST, 1), "storage_2": (IRON_BLOCK, 1), "storage_3": (GOLD_BLOCK, 1),
    "light_panels_1": (COAL, 4), "light_panels_2": (GOLD, 2), "light_panels_3": (DIAMOND, 1),
    "fuel_tank": (IRON, 2), "fuel_tank_2": (IRON, 4), "fuel_tank_3": (GOLD, 2), "car_seats": (vanilla("leather"), 2), "steel_panels": (IRON, 3),
    "car_glass": (PANE, 2), "car_lights": (vanilla("glowstone_dust"), 2),
    "basic_wheel": (KELP, 2), "sports_wheel": (KELP, 2), "offroad_wheel": (KELP, 4), "snow_wheel": (KELP, 2),
}


def total(name):
    """Every vanilla item a recipe costs, counting everything crafted on the way."""
    result = Counter()
    for item in RECIPES[name]:
        if item.startswith(MOD):
            result += total(item[len(MOD):])
        else:
            result[item.split(":")[1]] += 1
    return result


def check():
    seen = {}
    for name, ingredients in RECIPES.items():
        assert len(ingredients) <= 9, f"{name} does not fit the crafting grid ({len(ingredients)})"
        key = tuple(sorted(ingredients))
        assert key not in seen, f"{name} and {seen[key]} use the same ingredients"
        seen[key] = name
        for item in ingredients:
            assert not item.startswith(MOD) or item[len(MOD):] in RECIPES, f"{name} needs unknown {item}"
    for family in FAMILIES:
        for level in (1, 2, 3):
            name = f"{family}_{level}"
            components = {item for item in RECIPES[name] if item[len(MOD):] in COMPONENTS}
            assert len(components) >= 3, f"{name} uses only {len(components)} components"
        for level in (2, 3):
            lower, higher = total(f"{family}_{level - 1}"), total(f"{family}_{level}")
            assert not lower - higher and sum((higher - lower).values()) > 0, f"{family}_{level} is not dearer"
    parts = set(PARTS) - {"garage_bench"}
    assert set(REPAIR) == parts, f"repair costs missing or extra: {set(REPAIR) ^ parts}"


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def picture():
    """Part <- components <- vanilla items, with the mod's own icons."""
    from PIL import Image, ImageDraw, ImageFont
    textures = ROOT / "src/main/resources/assets/cars_3b5alek/textures/item"
    font, bold = ImageFont.truetype("arial.ttf", 14), ImageFont.truetype("arialbd.ttf", 17)
    ink, dim, panel = (240, 240, 244), (180, 184, 196), (62, 62, 70)

    def words(name):
        return name.split(":")[-1].replace("_", " ")

    def icon(sheet, name, x, y):
        big = Image.open(textures / f"{name}.png").convert("RGBA").resize((40, 40), Image.NEAREST)
        ImageDraw.Draw(sheet).rectangle((x, y, x + 43, y + 43), fill=(139, 139, 139))
        sheet.paste(big, (x + 2, y + 2), big)

    rows = [f"{family}_{level}" for family in FAMILIES for level in (1, 2, 3)]
    width, row = 1180, 58
    sheet = Image.new("RGB", (width, 60 + row * len(rows) + 60 + 30 * len(COMPONENTS) + 20), (44, 44, 50))
    draw = ImageDraw.Draw(sheet)
    draw.text((16, 16), "1. What each part is crafted from (all in one crafting grid)", fill=ink, font=bold)
    for i, name in enumerate(rows):
        y = 48 + row * i
        if (i // 3) % 2 == 0:
            draw.rectangle((8, y - 4, width - 8, y + 50), fill=panel)
        icon(sheet, name, 16, y)
        draw.text((68, y + 14), words(name), fill=ink, font=font)
        x = 190
        for item, count in Counter(RECIPES[name]).items():
            short = item.split(":")[-1]
            if item.startswith(MOD):
                icon(sheet, short, x, y)
                draw.text((x + 48, y + 6), f"x{count}", fill=ink, font=bold)
                draw.text((x + 48, y + 28), words(short), fill=dim, font=font)
            else:
                draw.text((x, y + 14), f"{words(short)} x{count}", fill=dim, font=font)
            x += 164
    y = 60 + row * len(rows)
    draw.text((16, y), "2. What each component is crafted from", fill=ink, font=bold)
    for i, (name, ingredients) in enumerate(COMPONENTS.items()):
        line = y + 34 + 30 * i
        big = Image.open(textures / f"{name}.png").convert("RGBA").resize((24, 24), Image.NEAREST)
        sheet.paste(big, (16, line), big)
        draw.text((48, line + 5), words(name), fill=ink, font=font)
        draw.text((210, line + 5), ",  ".join(f"{count} {words(item)}" for item, count in
                                              Counter(ingredients).items()), fill=dim, font=font)
    sheet.save(ROOT / "design/drafts/v2/recipe-tree.png")


check()
# Recipes are now edited by hand (tools/recipe-editor.py): only missing ones are written, unless --force.
for name, ingredients in RECIPES.items():
    if (DATA / "recipe" / f"{name}.json").exists() and "--force" not in sys.argv:
        continue
    write(DATA / "recipe" / f"{name}.json", {
        "type": "minecraft:crafting_shapeless",
        "category": "equipment",
        "ingredients": ingredients,
        "result": {"id": MOD + name},
    })
write(DATA / "advancement/recipes/car_parts.json", {
    "criteria": {"has_diamond": {"trigger": "minecraft:inventory_changed",
                                 "conditions": {"items": [{"items": DIAMOND}]}}},
    "requirements": [["has_diamond"]],
    # The paint shop's recipe was made by hand.
    "rewards": {"recipes": [MOD + name for name in [*RECIPES, "paint_shop"]]},
})
write(DATA / "car_repair/default.json",
      {"costs": {name: {"item": item, "count": count} for name, (item, count) in REPAIR.items()}})
print(len(RECIPES), "recipes and", len(REPAIR), "repair costs written")
if "--picture" in sys.argv:
    picture()
