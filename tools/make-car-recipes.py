"""
Writes the crafting recipes for the garage workbench and every car part, plus the unlock that
puts them in the recipe book once the player has a diamond. Costs are provisional.
Each level is made from the one below, so an old part is never wasted when upgrading.
"""
import json
from pathlib import Path

DATA = Path(__file__).resolve().parent.parent / "src/main/resources/data/cars_3b5alek"
MOD = "cars_3b5alek:"
IRON, GOLD, DIAMOND, COPPER = ("minecraft:iron_ingot", "minecraft:gold_ingot", "minecraft:diamond",
                               "minecraft:copper_ingot")
REDSTONE, KELP, COAL = "minecraft:redstone", "minecraft:dried_kelp", "minecraft:coal"
PANE, CHEST = "minecraft:glass_pane", "minecraft:chest"


def n(count, item):
    return [item] * count


def part(name):
    return MOD + name


RECIPES = {
    "garage_bench": n(4, IRON) + ["minecraft:red_dye", "minecraft:crafting_table", CHEST],
    # The dye is the colour each body is drawn in.
    "frame_roadster": n(6, IRON) + ["minecraft:red_dye"],
    "frame_hatchback": n(6, IRON) + ["minecraft:blue_dye"],
    "frame_sedan": n(6, IRON) + ["minecraft:light_gray_dye"],
    "frame_coupe": n(6, IRON) + ["minecraft:yellow_dye"],
    "frame_classic": n(6, IRON) + ["minecraft:brown_dye"],
    "engine_1": n(4, IRON) + [DIAMOND, "minecraft:piston"],
    "engine_2": [part("engine_1")] + n(4, GOLD) + [REDSTONE, "minecraft:piston"],
    "engine_3": [part("engine_2")] + n(2, DIAMOND) + n(2, "minecraft:blaze_powder") + ["minecraft:piston"],
    "gearbox_1": n(4, IRON) + n(2, REDSTONE),
    "gearbox_2": [part("gearbox_1")] + n(3, GOLD),
    "gearbox_3": [part("gearbox_2")] + n(2, DIAMOND),
    "fuel_tank": n(3, IRON) + ["minecraft:bucket"],
    "car_seats": n(3, "minecraft:leather") + [IRON],
    "steel_panels": n(5, IRON) + ["minecraft:flint"],
    "light_panels_1": [part("steel_panels")] + n(4, COAL),
    "light_panels_2": [part("light_panels_1")] + n(4, COAL) + [GOLD],
    "light_panels_3": [part("light_panels_2")] + n(4, COAL) + [DIAMOND],
    "car_glass": n(4, PANE) + [IRON],
    "car_lights": n(2, PANE) + n(2, "minecraft:glowstone_dust") + [REDSTONE],
    "basic_wheel": n(4, KELP) + [IRON],
    "sports_wheel": [part("basic_wheel"), GOLD],
    "offroad_wheel": [part("basic_wheel")] + n(4, KELP),
    "turbo_1": n(4, COPPER) + [REDSTONE, IRON],
    "turbo_2": [part("turbo_1")] + n(2, GOLD),
    "turbo_3": [part("turbo_2")] + n(2, DIAMOND),
    "spoiler_1": n(3, IRON) + ["minecraft:black_dye"],
    "spoiler_2": [part("spoiler_1")] + n(2, IRON) + [GOLD],
    "spoiler_3": [part("spoiler_2")] + n(2, COAL) + [DIAMOND],
    "storage_1": [CHEST] + n(2, IRON) + ["minecraft:tripwire_hook"],
    "storage_2": [part("storage_1"), CHEST] + n(2, IRON),
    "storage_3": [part("storage_2"), CHEST] + n(2, GOLD),
}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


seen = {}
for name, ingredients in RECIPES.items():
    assert len(ingredients) <= 9, f"{name} does not fit the crafting grid"
    key = tuple(sorted(ingredients))
    assert key not in seen, f"{name} and {seen[key]} use the same ingredients"
    seen[key] = name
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
    "rewards": {"recipes": [MOD + name for name in RECIPES]},
})
print(len(RECIPES), "recipes written")
