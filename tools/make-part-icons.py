"""
Stand-in item icons for the car parts and the workbench, cut from the approved drawings
(design/drafts/v2), so each icon shows the real piece. Run from anywhere.
"""
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "design/drafts/v2"))
import cars           # noqa: E402
import make_sheets    # noqa: E402
import parts          # noqa: E402
import vox            # noqa: E402

OUT = ROOT / "src/main/resources/assets/cars_3b5alek/textures/item"
KEY = (255, 0, 255)
SIZE = 32


def icon(name, cells, view="front34"):
    scale = 6
    sheet = Image.new("RGB", (1400, 1000), KEY)
    vox.render(sheet, cells, view, scale, 700, 600, shadow=False, glass_alpha=0.8, lines=False)
    picture = sheet.convert("RGBA")
    picture.putdata([(0, 0, 0, 0) if pixel[:3] == KEY else pixel for pixel in picture.get_flattened_data()])
    picture = picture.crop(picture.getbbox())
    side = max(picture.size)
    square = Image.new("RGBA", (side, side))
    square.paste(picture, ((side - picture.width) // 2, (side - picture.height) // 2))
    square.resize((SIZE, SIZE), Image.NEAREST).save(OUT / f"{name}.png")


def pick(model, *names):
    return {k: c for k, c in model.cells.items() if c[1] in names}


def main_piece(cells):
    """The biggest joined-up lump, leaving out pipes and tips at the other end of the car."""
    left, best = set(cells), set()
    while left:
        lump, edge = set(), [left.pop()]
        while edge:
            x, y, z = edge.pop()
            lump.add((x, y, z))
            for near in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
                if near in left:
                    left.remove(near)
                    edge.append(near)
        best = max(best, lump, key=len)
    return {k: cells[k] for k in best}


def built(body="sedan", wheels="basic", engine=1, turbo=0, spoiler=0, panels=0, storage=0):
    model = parts.build(getattr(cars, body), wheels, engine, turbo, spoiler, panels)
    if storage:
        parts.storage(model, storage, "B")
    return model


for body in ("roadster", "hatchback", "sedan", "coupe", "classic"):
    icon(f"frame_{body}", pick(built(body), "frame", "axles"))
plain = built()
icon("fuel_tank", pick(plain, "fuel tank"))
icon("car_seats", pick(plain, "seats"))
icon("steel_panels", pick(plain, "door front", "door rear"), "side")
icon("car_glass", pick(plain, "screen", "glass"))
icon("car_lights", pick(plain, "lights", "grille"), "front")
for kind in ("basic", "sports", "offroad"):
    icon(f"{kind}_wheel", pick(built(wheels=kind), "wheel FL"), "side")
for level in (1, 2, 3):
    icon(f"engine_{level}", main_piece(pick(built(engine=level), "engine", "blower", "scoop", "side pipes")))
    gearbox = pick(plain, "gearbox")
    icon(f"gearbox_{level}", gearbox)
    icon(f"light_panels_{level}", pick(built("coupe", panels=level), "hood", "door front", "roof"))
    icon(f"turbo_{level}", main_piece(pick(built(turbo=level), "turbo")))
    icon(f"spoiler_{level}", pick(built(spoiler=level), "spoiler"), "rear34")
    chests = built(storage=level)
    icon(f"storage_{level}", pick(chests, "storage"), "rear34")


def dots(name, count):
    """Gold dots in the corner tell apart levels whose pieces look alike."""
    picture = Image.open(OUT / f"{name}.png").convert("RGBA")
    for n in range(count):
        for x in range(3):
            for y in range(3):
                picture.putpixel((1 + n * 4 + x, SIZE - 4 + y), (226, 180, 54, 255))
    picture.save(OUT / f"{name}.png")


for word in ("engine", "gearbox", "light_panels", "turbo", "spoiler", "storage"):
    for level in (1, 2, 3):
        dots(f"{word}_{level}", level)

from vox import Model  # noqa: E402
bench = make_sheets.garage_cells(Model(), 3, False)
icon("garage_bench", pick(bench, "bench"), "garage")
print(len(list(OUT.glob("*.png"))), "item textures")
