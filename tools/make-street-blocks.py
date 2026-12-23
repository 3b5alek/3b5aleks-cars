"""
Writes what the street lamps, traffic light, race posts, road signs, Sign Maker and car key need apart from Java: block models cut from
the lamp drawings (one per block of the lamp), small whole-lamp item models, the sign face masks and
symbols, item icons, loot tables, the pickaxe tag and recipes. Approved look:
design/drafts/v7-street-furniture.png (lamps A and C, signs B) and design/drafts/v11-next/next-options.png
(key A, traffic light A, race posts A).

    python tools/make-street-blocks.py
"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/cars_3b5alek"
DATA = ROOT / "src/main/resources/data/cars_3b5alek"
MOD = "cars_3b5alek:"

# The fuel machines' palette (tools/make-fuel-blocks.py writes textures/block/machine_paint.png).
DARK, STEEL, PALE, BLACK, RED, YELLOW, GREEN, WHITE = 0, 1, 2, 3, 4, 5, 6, 7
GLASS, BLUE, WOOD = 15, 10, 9


# ---- lamps: drawn as boxes (x across, y up, f forward along the arm), all in sixteenths -----------
def highway(lit):
    boxes = [
        (DARK, 4, 0, 4, 8, 3, 8),           # plinth
        (STEEL, 6, 3, 6, 4, 105, 4),        # pole
        (DARK, 5, 108, 5, 6, 2, 6),         # cap
        (STEEL, 7, 103, 10, 2, 3, 22),      # arm
        (STEEL, 7, 101, 26, 2, 2, 6),       # arm dips to the head
        (DARK, 4, 101, 32, 8, 5, 15),       # head
        (WHITE if lit else PALE, 5, 100, 33, 6, 1, 13),  # lens, glowing when lit
    ]
    return boxes, {(WHITE, 5, 100, 33, 6, 1, 13)} if lit else set()


def lantern(lit):
    glass = YELLOW if lit else GLASS
    boxes = [
        (BLACK, 4, 0, 4, 8, 4, 8),          # foot
        (BLACK, 6, 4, 6, 4, 34, 4),         # post
        (BLACK, 5, 38, 5, 6, 2, 6),         # collar
        (BLACK, 4, 40, 4, 8, 1, 8),         # lantern floor
        (glass, 5, 41, 5, 6, 7, 6),         # glass
        (BLACK, 4, 41, 4, 1, 7, 1), (BLACK, 11, 41, 4, 1, 7, 1),
        (BLACK, 4, 41, 11, 1, 7, 1), (BLACK, 11, 41, 11, 1, 7, 1),
        (BLACK, 3, 48, 3, 10, 2, 10),       # cap
        (BLACK, 5, 50, 5, 6, 2, 6),
        (BLACK, 7, 52, 7, 2, 3, 2),         # finial
    ]
    return boxes, {(glass, 5, 41, 5, 6, 7, 6)} if lit else set()


LAMPS = {
    # name: (drawing, cells in chain order as (forward, up), head cell)
    "street_lamp": (highway, [(0, 0), (0, 1), (0, 2), (0, 3), (0, 4), (0, 5), (0, 6), (1, 6), (2, 6)], 8),
    "lantern_post": (lantern, [(0, 0), (0, 1), (0, 2), (0, 3)], 2),
}


def element(colour, x0, y0, z0, x1, y1, z1, glow=False):
    """One box; every face shows the middle of its colour's square on the palette."""
    uv = [colour % 4 * 4 + 1, colour // 4 * 4 + 1, colour % 4 * 4 + 3, colour // 4 * 4 + 3]
    out = {"from": [x0, y0, z0], "to": [x1, y1, z1],
           "faces": {side: {"texture": "#paint", "uv": uv}
                     for side in ("north", "south", "east", "west", "up", "down")}}
    if glow:
        out["light_emission"] = 15
    return out


def cell_model(boxes, glows, cell):
    """The part of the drawing inside one block, in that block's own sixteenths, arm towards north."""
    cf, cu = cell
    elements = []
    for box in boxes:
        colour, x, y, f, w, h, d = box
        y0, y1 = max(y, cu * 16), min(y + h, cu * 16 + 16)
        f0, f1 = max(f, cf * 16), min(f + d, cf * 16 + 16)
        if y0 >= y1 or f0 >= f1:
            continue
        # Forward is north, which is the game's minus z.
        z0, z1 = 16 - (f1 - cf * 16), 16 - (f0 - cf * 16)
        elements.append(element(colour, x, y0 - cu * 16, z0, x + w, y1 - cu * 16, z1, box in glows))
    return elements


def item_model(boxes):
    """The whole lamp shrunk to fit one block, for the inventory."""
    top = max(y + h for _, _, y, _, _, h, _ in boxes)
    far = max(f + d for _, _, _, f, _, _, d in boxes)
    k = min(15.0 / top, 15.0 / max(far, 16))
    elements = []
    for colour, x, y, f, w, h, d in boxes:
        # Centred across and along, standing on the floor of the block.
        x0 = 8 + (x - 8) * k
        z0 = 8 - far * k / 2 + (far - f - d) * k
        elements.append(element(colour, round(x0, 3), round(y * k, 3), round(z0, 3), round(x0 + w * k, 3),
                                round((y + h) * k, 3), round(z0 + d * k, 3)))
    return elements


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def model(elements, display=None, paint="machine_paint"):
    data = {"parent": "minecraft:block/block",
            "textures": {"paint": MOD + "block/" + paint, "particle": MOD + "block/" + paint},
            "elements": elements}
    if display:
        data["display"] = display
    return data


ITEM_DISPLAY = {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
                "fixed": {"rotation": [0, 90, 0], "scale": [0.8, 0.8, 0.8]}}


def lamps():
    for name, (draw, cells, head) in LAMPS.items():
        dark, _ = draw(False)
        bright, glows = draw(True)
        for i, cell in enumerate(cells):
            write(ASSETS / f"models/block/{name}_{i}.json", model(cell_model(dark, set(), cell)))
            if i == head:
                write(ASSETS / f"models/block/{name}_{i}_lit.json", model(cell_model(bright, glows, cell)))
        write(ASSETS / f"models/block/{name}_item.json", model(item_model(bright), ITEM_DISPLAY))


# ---- traffic light and race posts: the same boxes, on a palette of their own ----------------------
HOUSING, POLE, FOOT, UNLIT_RED, UNLIT_YELLOW, UNLIT_GREEN = 0, 1, 2, 3, 4, 5
LIT = {"red": 6, "yellow": 7, "green": 8}
# Every way the light can look: one lamp lit, yellow blinking (a moving texture), or all dark.
TRAFFIC_LOOKS = ("red", "yellow", "green", "blink", "off")
UNLIT = {"red": UNLIT_RED, "yellow": UNLIT_YELLOW, "green": UNLIT_GREEN}
FLAG_WHITE, FLAG_BLACK, FLAG_BLUE, BOX = 9, 10, 11, 12
GATE_YELLOW, DOOR_LINE, DOOR_GLASS = 13, 14, 15
STREET_PAINT = [(30, 32, 36), (110, 115, 122), (88, 92, 98), (72, 18, 16), (72, 56, 12), (17, 64, 26),
                (255, 60, 50), (255, 200, 40), (60, 230, 90), (235, 235, 225), (24, 24, 28), (40, 90, 200),
                (200, 44, 40), (240, 190, 50), (186, 186, 181), (70, 120, 160)]

TRAFFIC_CELLS = [(0, 0), (0, 1), (0, 2), (0, 3), (0, 4), (0, 5), (1, 5), (2, 5), (3, 5), (3, 4)]
# The pieces that show the lamps: TrafficLightBlock.LAMPS.
TRAFFIC_LAMPS = (2, 3, 8, 9)


# The box that shows the seconds left, beside the lamps over the lane; TrafficLightRenderer writes on it.
COUNTER = (HOUSING, 6.5, 75, 60, 3, 14, 15)
COUNTER_CELL = 8


def light_head(y, f, x0, x1, on):
    """Three lamps one above the other, looking both ways along the road (towards low and high x)."""
    boxes, glows = [(HOUSING, x0, y, f, x1 - x0, 22, 8)], set()
    for i, name in enumerate(("green", "yellow", "red")):
        for lens, hood in ((x0 - 1, x0 - 3), (x1, x1)):
            lit = name == on or on == "blink" and name == "yellow"
            lamp = (LIT[name] if lit else UNLIT[name], lens, y + 2 + i * 7, f + 2, 1, 4, 4)
            boxes += [lamp, (HOUSING, hood, y + 6 + i * 7, f + 1, 3, 1, 6)]
            if lit:
                glows.add(lamp)
    return boxes, glows


def traffic(on):
    boxes = [(FOOT, 4, 0, 4, 8, 3, 8), (POLE, 6, 3, 6, 4, 92, 4), (POLE, 7, 90, 10, 2, 3, 42)]
    low, low_glow = light_head(39, 4, 3, 13, on)
    high, high_glow = light_head(71, 52, 5.5, 10.5, on)
    return boxes + low + high, low_glow | high_glow


def traffic_light():
    drawn = {on: traffic(on) for on in TRAFFIC_LOOKS}
    for i, cell in enumerate(TRAFFIC_CELLS):
        for on, (boxes, glows) in drawn.items():
            if i in TRAFFIC_LAMPS:
                elements = cell_model(boxes, glows, cell)
                if on == "blink":
                    for lamp in elements:
                        if lamp.get("light_emission"):
                            for face in lamp["faces"].values():
                                face.update(texture="#blink", uv=[0, 0, 16, 16])
                if i == COUNTER_CELL:
                    # It sticks out past the end of the arm, where the light has no block of its own.
                    c, x, y, f, w, h, d = COUNTER
                    up, forward = cell[1] * 16, cell[0] * 16
                    elements.append(element(c, x, y - up, 16 - (f + d - forward), x + w, y + h - up, 16 - (f - forward)))
                made = model(elements, paint="street_paint")
                if on == "blink":
                    made["textures"]["blink"] = MOD + "block/street_blink"
                write(ASSETS / f"models/block/traffic_light_{i}_{on}.json", made)
        if i not in TRAFFIC_LAMPS:
            write(ASSETS / f"models/block/traffic_light_{i}.json", model(cell_model(*drawn["red"], cell), paint="street_paint"))
    write(ASSETS / "models/block/traffic_light_item.json", model(item_model(drawn["green"][0] + [COUNTER]), ITEM_DISPLAY, "street_paint"))


def flag_post(checkpoint):
    """The post, with a chequered flag hanging to the right of whoever placed it."""
    dark = FLAG_BLUE if checkpoint else FLAG_BLACK
    boxes = [(FOOT, 4, 0, 4, 8, 3, 8), (POLE, 7, 3, 7, 2, 42, 2), (BOX, 5, 3, 5, 6, 7, 6)]
    for i in range(5):
        for j in range(3):
            boxes.append((FLAG_WHITE if (i + j) % 2 else dark, 9 + i * 4, 32 + j * 4 - i // 2, 7.5, 4, 4, 1))
    return boxes


def race_posts():
    for name, checkpoint in (("race_post", False), ("race_post_checkpoint", True)):
        boxes = flag_post(checkpoint)
        for i in range(3):
            write(ASSETS / f"models/block/{name}_{i}.json", model(cell_model(boxes, set(), (0, i)), paint="street_paint"))
    write(ASSETS / "models/block/race_post_item.json", model(item_model(flag_post(False)), ITEM_DISPLAY, "street_paint"))


# ---- barrier and garage door ----------------------------------------------------------------------
BARRIER_REST = (POLE, 6, 0, 98, 4, 13, 4)


def barrier_box(open_):
    """The yellow box, with a reader and its lamp on both sides of the arm."""
    boxes = [(GATE_YELLOW, 3, 0, 3, 10, 18, 10), (HOUSING, 2, 18, 2, 12, 2, 12)]
    glows = set()
    for reader, lamp in ((2, 1.5), (13, 14)):
        light = (LIT["green"] if open_ else LIT["red"], lamp, 12, 9, 0.5, 2, 2)
        boxes += [(HOUSING, reader, 10, 4, 1, 6, 8), light]
        glows.add(light)
    return boxes, glows


def barrier():
    for name, open_ in (("closed", False), ("open", True)):
        boxes, glows = barrier_box(open_)
        elements = [element(c, x, y, 16 - f - d, x + w, y + h, 16 - f, (c, x, y, f, w, h, d) in glows)
                    for c, x, y, f, w, h, d in boxes]
        write(ASSETS / f"models/block/barrier_{name}.json", model(elements, paint="street_paint"))
    write(ASSETS / "models/block/barrier_rest.json", model(cell_model([BARRIER_REST], set(), (6, 0)), paint="street_paint"))
    write(ASSETS / "models/block/barrier_none.json", model([], paint="street_paint"))
    # The arm, on the vehicles' grid (ahead is minus z, the block's middle at x 8, z 108: the grid has little
    # room below zero). BarrierRenderer swings it.
    arm, f = [], 5
    while f < 101:
        length = min(10, 101 - f)
        arm += [7, 13, 116 - f - length, 2, 3, length, len(arm) // 7 % 2]
        f += length
    white, red = (STREET_PAINT[i] for i in (FLAG_WHITE, BOX))
    write(ASSETS / "car_models/barrier_arm.json", {"length": 116, "width": 16, "height": 16, "body": arm,
          "palette": [0xFF << 24 | c[0] << 16 | c[1] << 8 | c[2] for c in (white, red)]})
    shown = barrier_box(False)[0] + [BARRIER_REST] + [
        (BOX if arm[i + 6] else FLAG_WHITE, arm[i], arm[i + 1], 116 - arm[i + 2] - arm[i + 5], *arm[i + 3:i + 6]) for i in range(0, len(arm), 7)]
    write(ASSETS / "models/block/barrier_item.json", model(item_model(shown), ITEM_DISPLAY, "street_paint"))


def garage_door():
    """One block of the door; `cover` quarters of it are left, counted from the top."""
    for top in (False, True):
        for cover in range(1, 5):
            low = 16 - 4 * cover
            boxes = [(DOOR_LINE, 0, low, 1, 16), (DOOR_LINE, 15, low, 16, 16), (DOOR_LINE, 1, low, 15, low + 1)]
            if top:
                boxes += [(FLAG_WHITE, 1, 1, 15, 5), (FLAG_WHITE, 1, 5, 3, 12), (DOOR_GLASS, 3, 5, 13, 12),
                          (FLAG_WHITE, 13, 5, 15, 12), (FLAG_WHITE, 1, 12, 15, 16)]
            else:
                boxes.append((FLAG_WHITE, 1, 1, 15, 16))
            elements = []
            for i, (colour, x0, y0, x1, y1) in enumerate(boxes):
                y0 = max(y0, low if i < 3 else low + 1)
                if y0 < y1:
                    elements.append(element(colour, x0, y0, 7, x1, y1, 9))
            write(ASSETS / f"models/block/garage_door_{'top_' if top else ''}{cover}.json", model(elements, paint="street_paint"))


COIN_CAR = [(5, 8), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8), (6, 7), (7, 6), (8, 6), (9, 7), (5, 9), (6, 9), (7, 9),
            (8, 9), (9, 9), (10, 9), (6, 10), (9, 10)]


def coin_icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 6.6:
                dark = r > 5.6 or (x, y) in COIN_CAR
                img.putpixel((x, y), (120, 78, 16, 255) if dark else (255, 226, 120, 255) if x + y < 11 and r > 4.4
                             else (236, 184, 56, 255))
    img.save(ASSETS / "textures/item/coin.png")


def street_paint():
    img = Image.new("RGBA", (16, 16))
    for i, colour in enumerate(STREET_PAINT):
        img.paste((*colour, 255), (i % 4 * 4, i // 4 * 4, i % 4 * 4 + 4, i // 4 * 4 + 4))
    img.save(ASSETS / "textures/block/street_paint.png")
    # The yellow lamp, half a second on and half a second off.
    blink = Image.new("RGB", (16, 32), STREET_PAINT[LIT["yellow"]])
    blink.paste(STREET_PAINT[UNLIT["yellow"]], (0, 16, 16, 32))
    blink.save(ASSETS / "textures/block/street_blink.png")
    write(ASSETS / "textures/block/street_blink.png.mcmeta", {"animation": {"frametime": 10}})


KEY = ({"k": (36, 38, 44), "d": (20, 21, 25), "r": (200, 44, 40), "s": (190, 196, 206), "g": (128, 134, 146),
        "w": (228, 232, 238)}, """
................
..dddd..........
.dkkkkd.........
.dk..kkd........
.dk..kkkd.......
.dkkkrrkkd......
..dkkrrkkkd.....
...dkkkkkkd.....
....dkkkksgg....
.....dddsswsg...
........gsswsg..
.........gsswsg.
..........gswsg.
...........gsgg.
............gg..
................""")


def key_icon():
    colours, rows = KEY
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows.strip("\n").split("\n")):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), (*colours[c], 255))
    img.save(ASSETS / "textures/item/car_key.png")


# ---- signs: pole and Sign Maker models -----------------------------------------------------------
def sign_models():
    write(ASSETS / "models/block/road_sign_lower.json", model([
        element(DARK, 6, 0, 6, 10, 1, 10), element(STEEL, 7, 1, 7, 9, 16, 9)]))
    write(ASSETS / "models/block/road_sign_upper.json", model([
        element(STEEL, 7, 0, 7, 9, 15, 9), element(DARK, 6.5, 15, 6.5, 9.5, 16, 9.5)]))
    write(ASSETS / "models/block/road_sign_wall.json", {
        "textures": {"particle": "minecraft:block/iron_block"}, "elements": []})
    # A small press on a red bench: the plate on top, a crank, a stack of blanks.
    write(ASSETS / "models/block/sign_maker.json", model([
        element(RED, 0, 0, 0, 16, 2, 16), element(DARK, 1, 2, 1, 15, 10, 15),
        element(RED, 0, 10, 0, 16, 12, 16), element(STEEL, 2, 12, 3, 9, 13, 13),
        element(RED, 3, 13, 4, 8, 13.5, 12), element(WHITE, 3.8, 13, 4.8, 7.2, 13.6, 11.2),
        element(STEEL, 10, 12, 6, 14, 20, 10), element(DARK, 9, 18, 3, 15, 20, 13),
        element(BLACK, 11, 20, 7, 13, 22, 9), element(PALE, 10.5, 12, 11.5, 13.5, 14, 14.5),
        element(BLUE, 10.5, 14, 11.5, 13.5, 14.5, 14.5)]))


# ---- the car dealer's desk: two blocks, a model car on one and a screen on the other ---------------
def dealer_desk():
    dark, steel, white, black, blue, red, pale, glass, lamp = 0, 2, 9, 10, 11, 12, 14, 15, 7
    desk = [(white, 0, 0, 2, 16, 14, 15), (dark, 0, 0, 1, 16, 3, 2), (blue, 0, 9, 1, 16, 11, 2), (dark, 0, 14, 0, 16, 16, 16)]
    car = [(steel, 1, 16, 4, 15, 17, 13)]
    car += [(black, x, 17, z, x + 2.5, 19, z + 1) for x in (3, 10) for z in (5.4, 10.6)]
    car += [(red, 2, 18, 5.8, 14, 20, 11.2), (glass, 5.5, 20, 6.2, 12, 21.8, 10.8), (red, 6, 21.8, 6.2, 12, 22.4, 10.8),
            (pale, 2.5, 20, 7.2, 5.5, 20.1, 8), (pale, 2.5, 20, 9, 5.5, 20.1, 9.8),
            (pale, 6, 22.4, 7.2, 12, 22.5, 8), (pale, 6, 22.4, 9, 12, 22.5, 9.8),
            (lamp, 1.8, 18.8, 6.2, 2, 19.6, 7.2), (lamp, 1.8, 18.8, 9.8, 2, 19.6, 10.8)]
    screen = [(dark, 5, 16, 8, 11, 17, 12), (dark, 7, 17, 10, 9, 18, 11), (dark, 2, 17.5, 9, 14, 25.5, 11)]
    shown = [(glass, 3, 18.5, 8.8, 13, 24.5, 9), (white, 4, 22.8, 8.7, 9, 23.6, 8.8), (red, 4, 20, 8.7, 9, 22, 8.8),
             (7, 10, 19.4, 8.7, 12, 23.6, 8.8)]
    write(ASSETS / "models/block/dealer_desk_car.json", model([element(*box) for box in desk + car], paint="street_paint"))
    write(ASSETS / "models/block/dealer_desk_screen.json", model([element(*box) for box in desk + screen]
          + [element(*box, glow=True) for box in shown], paint="street_paint"))
    # In the hand and in slots: both halves, small. The screen half is on the left of the car half as the model lies.
    small = [(c, *[round(v, 3) for v in ((x0 + dx) / 2 + 8, y0 / 2 + 1, z0 / 2 + 4, (x1 + dx) / 2 + 8, y1 / 2 + 1, z1 / 2 + 4)])
             for dx, boxes in ((0, desk + car), (-16, desk + screen + shown)) for c, x0, y0, z0, x1, y1, z1 in boxes]
    write(ASSETS / "models/block/dealer_desk_item.json", model([element(*box) for box in small],
          {"gui": {"rotation": [30, 25, 0], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]}}, "street_paint"))


# ---- sign faces: white masks tinted by the renderer ---------------------------------------------
TEX = ASSETS / "textures/entity/road_sign"
SS = 4  # drawn large, then shrunk, for smooth edges


def outline(shape, w, h, inset):
    """The shape's corner points (or a circle box) for a w by h face, inset by `inset` pixels."""
    cx, cy, r = w / 2, h / 2, min(w, h) / 2 - inset
    if shape == "circle":
        return ("ellipse", [cx - r, cy - r, cx + r, cy + r])
    if shape in ("triangle", "give_way"):
        top, bottom = 1.5, h - 4
        pts = [(cx, top), (w - 1.5, bottom), (1.5, bottom)]
        # Shrink about the middle so that each side moves in by `inset`.
        gx, gy = sum(p[0] for p in pts) / 3, sum(p[1] for p in pts) / 3
        scale = max(0.0, 1 - inset / (bottom - gy))
        pts = [(gx + (px - gx) * scale, gy + (py - gy) * scale) for px, py in pts]
        if shape == "give_way":
            pts = [(px, h - py) for px, py in pts]
        return ("poly", pts)
    if shape == "octagon":
        return ("poly", [(cx + r * math.cos(math.radians(22.5 + 45 * i)), cy + r * math.sin(math.radians(22.5 + 45 * i)))
                         for i in range(8)])
    if shape == "diamond":
        return ("poly", [(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)])
    # Square and boards: rounded rectangles.
    return ("round", [inset + 1, inset + 1, w - inset - 1, h - inset - 1], max(2, 6 - inset / 2))


def mask(shape, w, h, inset):
    img = Image.new("L", (w * SS, h * SS), 0)
    d = ImageDraw.Draw(img)
    kind, *rest = outline(shape, w, h, inset)
    if kind == "ellipse":
        d.ellipse([v * SS for v in rest[0]], fill=255)
    elif kind == "poly":
        d.polygon([(x * SS, y * SS) for x, y in rest[0]], fill=255)
    else:
        d.rounded_rectangle([v * SS for v in rest[0]], rest[1] * SS, fill=255)
    small = img.resize((w, h), Image.LANCZOS)
    out = Image.new("RGBA", (w, h), (255, 255, 255, 0))
    out.putalpha(small.point(lambda a: 255 if a > 110 else 0))
    return out


def sign_textures():
    TEX.mkdir(parents=True, exist_ok=True)
    sizes = {"circle": (64, 64), "triangle": (64, 64), "give_way": (64, 64), "octagon": (64, 64),
             "square": (64, 64), "diamond": (64, 64), "board": (128, 64), "big_board": (192, 128)}
    for shape, (w, h) in sizes.items():
        mask(shape, w, h, 0).save(TEX / f"{shape}_outer.png")
        ring = {"triangle": 6, "give_way": 6, "circle": 7, "board": 5, "big_board": 7}.get(shape, 6)
        mask(shape, w, h, ring).save(TEX / f"{shape}_ring.png")
        mask(shape, w, h, 2.5).save(TEX / f"{shape}_rim.png")
    symbols()


def glyph(draw_fn, name):
    img = Image.new("L", (64 * SS, 64 * SS), 0)
    draw_fn(ImageDraw.Draw(img), SS)
    small = img.resize((64, 64), Image.LANCZOS)
    out = Image.new("RGBA", (64, 64), (255, 255, 255, 0))
    out.putalpha(small.point(lambda a: 255 if a > 110 else 0))
    out.save(TEX / f"symbol_{name}.png")


def symbols():
    def arrow(d, s):
        d.polygon([(32 * s, 4 * s), (56 * s, 30 * s), (41 * s, 30 * s), (41 * s, 60 * s), (23 * s, 60 * s),
                   (23 * s, 30 * s), (8 * s, 30 * s)], fill=255)

    def bar(d, s):
        d.rectangle([4 * s, 24 * s, 60 * s, 40 * s], fill=255)

    def car(d, s):
        d.rounded_rectangle([4 * s, 28 * s, 60 * s, 46 * s], 5 * s, fill=255)
        d.polygon([(14 * s, 28 * s), (21 * s, 14 * s), (43 * s, 14 * s), (50 * s, 28 * s)], fill=255)
        d.ellipse([10 * s, 40 * s, 24 * s, 54 * s], fill=255)
        d.ellipse([40 * s, 40 * s, 54 * s, 54 * s], fill=255)
        d.polygon([(20 * s, 26 * s), (24 * s, 18 * s), (31 * s, 18 * s), (31 * s, 26 * s)], fill=0)
        d.polygon([(34 * s, 26 * s), (34 * s, 18 * s), (41 * s, 18 * s), (45 * s, 26 * s)], fill=0)

    def person(d, s):
        d.ellipse([26 * s, 3 * s, 38 * s, 15 * s], fill=255)
        d.polygon([(25 * s, 18 * s), (39 * s, 18 * s), (42 * s, 38 * s), (22 * s, 38 * s)], fill=255)
        d.line([(28 * s, 36 * s), (20 * s, 60 * s)], fill=255, width=7 * s)
        d.line([(36 * s, 36 * s), (44 * s, 60 * s)], fill=255, width=7 * s)
        d.line([(25 * s, 21 * s), (16 * s, 36 * s)], fill=255, width=5 * s)
        d.line([(39 * s, 21 * s), (48 * s, 36 * s)], fill=255, width=5 * s)

    for fn, name in ((arrow, "arrow"), (bar, "bar"), (car, "car"), (person, "person")):
        glyph(fn, name)


def road_sign_icon():
    """16 by 16: a red-ringed "50" speed sign on a grey post."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([7, 12, 8, 15], fill=(120, 124, 132, 255))
    d.rectangle([5, 15, 10, 15], fill=(70, 72, 78, 255))
    d.ellipse([1, 0, 14, 13], fill=(200, 30, 36, 255))
    d.ellipse([3, 2, 12, 11], fill=(248, 248, 244, 255))
    ink = (32, 32, 36, 255)
    five = ["###", "#..", "###", "..#", "###"]
    zero = ["###", "#.#", "#.#", "#.#", "###"]
    for left, digit in ((4, five), (8, zero)):
        for row, line in enumerate(digit):
            for col, c in enumerate(line):
                if c == "#":
                    d.point((left + col, 4 + row), fill=ink)
    img.save(ASSETS / "textures/item/road_sign.png")


def sign_shape_icons():
    """16 by 16 per shape, in three white layers the game tints: rim (the sign's colour), face (its colour, or
    white for a ring sign) and an untinted dark edge with the post. See client/road/SignIcon.java."""
    big = {"circle": (64, 64), "triangle": (64, 64), "give_way": (64, 64), "octagon": (64, 64),
           "square": (64, 64), "diamond": (64, 64), "board": (128, 64), "big_board": (192, 128)}
    # Where the face goes in the icon: left, top, width, height; and the posts' x.
    place = {"board": (0, 2, 16, 8, (3, 12)), "big_board": (0, 0, 16, 11, (3, 12))}
    # How far in the face starts, in the 64-a-block drawing: about two icon pixels.
    ring = {"triangle": 7, "give_way": 7, "circle": 12, "octagon": 11, "square": 11, "diamond": 13,
            "board": 9, "big_board": 15}

    def shrink(layer, w, h):
        a = layer.getchannel("A").resize((w, h), Image.LANCZOS).point(lambda v: 255 if v > 120 else 0)
        out = Image.new("RGBA", (w, h), (255, 255, 255, 0))
        out.putalpha(a)
        return out

    for shape, (w, h) in big.items():
        x0, y0, iw, ih, posts = place.get(shape, (1, 0, 14, 14, (7,)))
        rim = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        face = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        rim.paste(shrink(mask(shape, w, h, 0), iw, ih), (x0, y0))
        face.paste(shrink(mask(shape, w, h, ring[shape]), iw, ih), (x0, y0))
        extra = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        inside = {(x, y) for x in range(16) for y in range(16) if rim.getpixel((x, y))[3]}
        for px in posts:
            for y in range(y0 + ih, 16):
                for x in (px, px + 1) if len(posts) == 1 else (px,):
                    extra.putpixel((x, y), (128, 132, 140, 255))
        if len(posts) == 1:
            for x in range(5, 11):
                extra.putpixel((x, 15), (70, 72, 78, 255))
        # A dark edge round the outside, so white and yellow signs still stand out in a slot.
        for x in range(16):
            for y in range(16):
                if (x, y) not in inside and not extra.getpixel((x, y))[3] and any(
                        (x + a, y + b) in inside for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    extra.putpixel((x, y), (40, 40, 46, 255))
        # Faces need the rim under them: anything in the face is in the rim too.
        name = f"road_sign_{shape}"
        rim.save(ASSETS / f"textures/item/{name}_rim.png")
        face.save(ASSETS / f"textures/item/{name}_face.png")
        extra.save(ASSETS / f"textures/item/{name}_pole.png")


# ---- data ---------------------------------------------------------------------------------------
def data():
    def loot(name, entry_extra=None, state=None):
        entry = {"type": "minecraft:item", "name": MOD + name}
        if state:
            entry["condition"] = {"type": "minecraft:match_block", "blocks": MOD + name, "state": state}
        if entry_extra:
            entry.update(entry_extra)
        write(DATA / f"loot_table/blocks/{name}.json", {
            "type": "minecraft:block",
            "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [entry], "rolls": 1}],
            "random_sequence": MOD + "blocks/" + name})

    loot("street_lamp", state={"cell": "0"})
    loot("lantern_post", state={"cell": "0"})
    loot("traffic_light", state={"cell": "0"})
    loot("race_post", state={"cell": "0"})
    loot("barrier", state={"cell": "0"})
    loot("garage_door")
    loot("sign_maker")
    loot("dealer_desk", state={"side": "false"})
    # Both the standing sign's lower block and a wall sign keep the design; the top of the pole drops nothing.
    write(DATA / "loot_table/blocks/road_sign.json", {
        "type": "minecraft:block",
        "pools": [{"condition": {"type": "minecraft:survives_explosion"}, "rolls": 1, "entries": [{
            "type": "minecraft:item", "name": MOD + "road_sign",
            "condition": {"type": "minecraft:inverted", "term": {
                "type": "minecraft:match_block", "blocks": MOD + "road_sign", "state": {"part": "upper"}}},
            "modifier": {"type": "minecraft:copy_components", "source": "block_entity",
                         "include": [MOD + "sign_design"]}}]}],
        "random_sequence": MOD + "blocks/road_sign"})

    tag = ROOT / "src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json"
    values = json.loads(tag.read_text(encoding="utf-8"))
    names = [MOD + n for n in ("street_lamp", "lantern_post", "traffic_light", "race_post", "road_sign", "sign_maker", "barrier", "garage_door", "dealer_desk")]
    values["values"] = [v for v in values["values"] if v not in names] + names
    write(tag, values)

    iron, nugget = "minecraft:iron_ingot", "minecraft:iron_nugget"
    recipes = {
        # Shaped so the recipe book shows a lamp's form.
        "street_lamp": {"type": "minecraft:crafting_shaped", "category": "building",
                        "pattern": ["III", "I G", "I  "],
                        "key": {"I": iron, "G": "minecraft:glowstone"}, "result": {"id": MOD + "street_lamp", "count": 2}},
        "lantern_post": {"type": "minecraft:crafting_shaped", "category": "building",
                         "pattern": [" L ", " N ", " N "],
                         "key": {"L": "minecraft:lantern", "N": iron}, "result": {"id": MOD + "lantern_post", "count": 2}},
        "sign_maker": {"type": "minecraft:crafting_shaped", "category": "building",
                       "pattern": ["NPN", "ICI"],
                       "key": {"N": nugget, "P": "minecraft:piston", "I": iron, "C": "minecraft:crafting_table"},
                       "result": {"id": MOD + "sign_maker"}},
        "traffic_light": {"type": "minecraft:crafting_shaped", "category": "building",
                          "pattern": ["IIR", "I Y", "I G"],
                          "key": {"I": iron, "R": "minecraft:red_dye", "Y": "minecraft:yellow_dye", "G": "minecraft:green_dye"},
                          "result": {"id": MOD + "traffic_light", "count": 2}},
        "race_post": {"type": "minecraft:crafting_shaped", "category": "building",
                      "pattern": ["IW", "IB", "I "],
                      "key": {"I": iron, "W": "minecraft:white_wool", "B": "minecraft:black_wool"},
                      "result": {"id": MOD + "race_post", "count": 2}},
        "barrier": {"type": "minecraft:crafting_shaped", "category": "building",
                    "pattern": ["YWR", "PII", "I  "],
                    "key": {"Y": "minecraft:yellow_dye", "W": "minecraft:white_dye", "R": "minecraft:red_dye",
                            "P": "minecraft:redstone", "I": iron},
                    "result": {"id": MOD + "barrier"}},
        "garage_door": {"type": "minecraft:crafting_shaped", "category": "building",
                        "pattern": ["SGS", "SSS", "SRS"],
                        "key": {"S": MOD + "steel_plate", "G": "minecraft:glass_pane", "R": "minecraft:redstone"},
                        "result": {"id": MOD + "garage_door", "count": 12}},
        "dealer_desk": {"type": "minecraft:crafting_shaped", "category": "building",
                        "pattern": ["G B", "SQS", "SPS"],
                        "key": {"G": "minecraft:glass_pane", "B": "minecraft:blue_dye", "S": MOD + "steel_plate",
                                "Q": "minecraft:quartz_block", "P": "minecraft:redstone"},
                        "result": {"id": MOD + "dealer_desk"}},
        "car_key": {"type": "minecraft:crafting_shapeless", "category": "equipment",
                    "ingredients": [iron, "minecraft:redstone", "minecraft:stone_button"], "result": {"id": MOD + "car_key"}},
        # A second key for a friend: the copy keeps what the first one fits.
        "car_key_copy": {"type": "minecraft:crafting_transmute", "category": "equipment",
                         "input": MOD + "car_key", "material": iron, "result": {"id": MOD + "car_key", "count": 2}},
    }
    # Recipes are edited by hand (tools/recipe-editor.py): only missing ones are written.
    for name, recipe in recipes.items():
        if not (DATA / f"recipe/{name}.json").exists():
            write(DATA / f"recipe/{name}.json", recipe)
    write(DATA / "advancement/recipes/street.json", {
        "criteria": {"has_iron": {"trigger": "minecraft:inventory_changed",
                                  "conditions": {"items": [{"items": iron}]}}},
        "requirements": [["has_iron"]],
        "rewards": {"recipes": [MOD + name for name in recipes]}})


def main():
    lamps()
    street_paint()
    traffic_light()
    race_posts()
    barrier()
    garage_door()
    coin_icon()
    key_icon()
    sign_models()
    dealer_desk()
    sign_textures()
    road_sign_icon()
    sign_shape_icons()
    data()
    print("street files written")


main()
