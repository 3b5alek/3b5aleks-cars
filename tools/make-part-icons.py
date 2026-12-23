"""
Item icons for the car parts and the workbench: hand-drawn 16x16 pixel art, one silhouette per part,
with gold dots for the level. Run from anywhere.

    python make-part-icons.py            writes the icons
    python make-part-icons.py --sheet    also redraws the pictures in design/drafts/v2
"""
import io
import math
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
TEXTURES = "src/main/resources/assets/cars_3b5alek/textures/item"
OUT = ROOT / TEXTURES

C = {
    "k": (30, 30, 34), "d": (70, 72, 80), "m": (118, 122, 132), "s": (168, 174, 184), "w": (236, 240, 246),
    "r": (184, 40, 36), "R": (128, 26, 28), "b": (46, 96, 184), "B": (30, 64, 128), "y": (238, 186, 34),
    "Y": (172, 128, 24), "n": (136, 36, 52), "N": (88, 20, 34), "v": (190, 198, 210), "V": (130, 138, 152),
    "g": (70, 126, 84), "G": (46, 86, 60), "o": (150, 98, 54), "O": (100, 64, 36), "c": (96, 206, 216),
    "C": (52, 140, 156), "a": (150, 205, 232), "e": (244, 154, 30),
}
GOLD = (226, 180, 54, 255)
OUTLINE = (24, 22, 28, 255)


def blank():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def art(*rows, top=1):
    """Rows of colour letters, 16 wide, '.' for nothing."""
    picture = blank()
    for y, row in enumerate(rows):
        assert len(row) == 16, row
        for x, letter in enumerate(row):
            if letter != ".":
                picture.putpixel((x, top + y), C[letter] + (255,))
    return picture


def outlined(picture):
    result = picture.copy()
    for x in range(16):
        for y in range(16):
            if picture.getpixel((x, y))[3]:
                continue
            for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                if 0 <= nx < 16 and 0 <= ny < 16 and picture.getpixel((nx, ny))[3]:
                    result.putpixel((x, y), OUTLINE)
                    break
    return result


def dots(picture, level):
    draw = ImageDraw.Draw(picture)
    for n in range(level):
        draw.rectangle((n * 4, 13, n * 4 + 3, 15), fill=OUTLINE)
        draw.rectangle((n * 4 + 1, 14, n * 4 + 2, 14), fill=GOLD)
    return picture


# --- frames: the body seen from the side, nose to the left, in that car's paint

def frame_roadster():
    return art("................",
               "................",
               "................",
               "........a.......",
               ".......a..dd....",
               "..rrrrrrrrrrrr..",
               ".rrrrrrrrrrrrrr.",
               ".RkkkRRRRRRkkkR.",
               "..kmk......kmk..",
               "...k........k...", top=2)


def frame_hatchback():
    return art("................",
               ".......bbbbbbb..",
               "......baab aab..".replace(" ", "b"),
               ".....baaabaaab..",
               "..bbbbbbbbbbbbb.",
               ".bbbbbbbbbbbbbb.",
               ".bbbbbbbbbbbbbb.",
               ".BkkkBBBBBBkkkB.",
               "..kmk......kmk..",
               "...k........k...", top=2)


def frame_sedan():
    return art("................",
               "......vvvvv.....",
               ".....vaavaav....",
               "....vaaavaaav...",
               "..vvvvvvvvvvvvv.",
               ".vvvvvvvvvvvvvvv",
               ".vvvvvvvvvvvvvvv",
               ".VkkkVVVVVVkkkVV",
               "..kmk......kmk..",
               "...k........k...", top=2)


def frame_coupe():
    return art("................",
               "................",
               "................",
               ".......yyyy.....",
               ".....yyaaayyy.y.",
               "..yyyyyyyyyyyyy.",
               ".yyyyyyyyyyyyyy.",
               ".YkkkYYYYYYkkkY.",
               "..kmk......kmk..",
               "...k........k...", top=2)


def frame_classic():
    return art("....nnnnnnnn....",
               "....naanaaan....",
               "....naanaaan....",
               "....nnnnnnnnn...",
               ".snnnnnnnnnnnn..",
               ".snnnnnnnnnnnnn.",
               ".NNNNNnnnnNNNNN.",
               "NkkkNNNNNNNkkkN.",
               ".kwk.......kwk..",
               "..k.........k...", top=3)


# --- engines: a different shape each step

def engine_1():
    return dots(outlined(art("................",
                             "................",
                             "......dddd......",
                             ".....ssssss.....",
                             "...mmmmmmmmmm...",
                             "..smmmmmmmmmms..",
                             "..smddmddmddms..",
                             "..smmmmmmmmmms..",
                             "...dddddddddd...",
                             "....kk....kk....", top=1)), 1)


def engine_2():
    return dots(outlined(art("................",
                             "..rrrr....rrrr..",
                             "..rrrrr..rrrrr..",
                             "...rrrrssrrrr...",
                             "...mmmmsmmmmm...",
                             "..smmmmmmmmmms..",
                             "..sdmdmdmdmdms..",
                             "...mmmmmmmmmm...",
                             "....dddddddd....",
                             ".....kk..kk.....", top=1)), 2)


def engine_3():
    return dots(outlined(art("......wwww......",
                             "......kkkk......",
                             ".....ssssss.....",
                             ".....smmmms.....",
                             "..yy.ssssss.yy..",
                             ".yyyymmmmmmyyyy.",
                             ".y.yrrmmmmrry.y.",
                             ".y.yrrmmmmrry.y.",
                             "....dddddddd....",
                             "................", top=1)), 3)


def gearbox(level):
    band = {1: "d", 2: "y", 3: "c"}[level]
    rows = ["................",
            "..sss...........",
            ".sssss..........",
            ".smmmsm@mm......",
            ".smmmsm@mmmmm...",
            ".smmmsm@mmmmmss.",
            ".smmmsm@mmmmm...",
            ".sdddsd@dd......",
            ".sssss..........",
            "..sss..........."]
    picture = art(*[row.replace("@", band) for row in rows], top=1)
    # the gear lever, with a knob in the level's colour
    for x, y, letter in ((9, 3, "k"), (10, 2, "k"), (11, 1, band), (12, 1, band)):
        picture.putpixel((x, y), C[letter] + (255,))
    return dots(outlined(picture), level)


def fuel_tank():
    return outlined(art("................",
                        "...ss...........",
                        "...dd...........",
                        ".gggggggggggggg.",
                        ".gwgggggggggggg.",
                        ".gwgkggggggkggg.",
                        ".gggkggggggkggg.",
                        ".gggkggggggkggg.",
                        ".GGGkGGGGGGkGGG.",
                        ".GGGGGGGGGGGGGG.", top=2))


def car_seats():
    return outlined(art("...........oo...",
                        "..........oooo..",
                        "...........OO...",
                        "..........oooo..",
                        ".........ooooO..",
                        ".........ooooO..",
                        "........ooooOO..",
                        "..ooooooooooO...",
                        "..oooooooooOO...",
                        "..OOOOOOOOOO....",
                        "....dd....dd....",
                        "...dddd..dddd...", top=2))


def steel_panels():
    return outlined(art("................",
                        ".....sssssssss..",
                        "....s......s.s..",
                        "...s.......s.s..",
                        "..s........s.s..",
                        "..ssssssssssss..",
                        "..swwwwwwwwwws..",
                        "..ssssssssddss..",
                        "..ssssssssssss..",
                        "..smmmmmmmmmms..",
                        "..ssssssssssss..",
                        "..mmmmmmmmmmmm..", top=2))


def light_panels(level):
    picture = blank()
    draw = ImageDraw.Draw(picture)
    accent = {1: C["m"], 2: C["y"], 3: C["c"]}[level]
    # as many leaning sheets of carbon weave as the level
    for n in range(level):
        left, top = 1 + (level - 1 - n) * 3, 1 + n * 2
        for y in range(top, top + 8):
            for x in range(left + (top + 8 - y) // 3, left + (top + 8 - y) // 3 + 7):
                shade = (74, 78, 92) if (x // 2 + y // 2) % 2 else (40, 42, 50)
                picture.putpixel((x, y), shade + (255,))
        draw.line((left + 2, top, left + 8, top), fill=accent + (255,))
    return dots(outlined(picture), level)


def car_glass():
    return outlined(art("................",
                        "....dddddddd....",
                        "...daaawaaaad...",
                        "...daawaaaaad...",
                        "..daawaaaaaaad..",
                        "..dawaaaaawaad..",
                        "..daaaaaawaaad..",
                        ".daaaaaawaaaaad.",
                        ".daaaaaaaaaaaad.",
                        ".dddddddddddddd.", top=2))


def car_lights():
    return outlined(art("................",
                        "...sssss........",
                        "..swwwwws.......",
                        ".swyyyywws......",
                        ".swyyyyyws......",
                        ".swyyyyyws......",
                        ".swwyyywws.ssss.",
                        "..swwwwws..srrs.",
                        "...sssss...srrs.",
                        "...........seer.".replace("r.", "s."),
                        "...........sRRs.",
                        "...........ssss.", top=2))


def snow_wheel():
    """The approved picture: a studded tyre with a snowflake in the corner (design/drafts/v12-money-and-more)."""
    picture = blank()
    for x in range(16):
        for y in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 7.4:
                stud = r > 6.4 and (x * 3 + y * 5) % 4 == 0
                picture.putpixel((x, y), (225, 235, 245, 255) if stud else (30, 31, 35, 255) if r > 4
                                 else (190, 196, 206, 255) if r > 1.4 else (90, 94, 104, 255))
    for i in range(-4, 5):
        for px, py in ((i, 0), (0, i), (i * 3 // 4, i * 3 // 4), (i * 3 // 4, -(i * 3 // 4))):
            if 11 + px < 16 and 11 + py < 16:
                picture.putpixel((11 + px, 11 + py), (120, 200, 255, 255))
    return picture


def wheel(kind):
    picture = blank()
    for x in range(16):
        for y in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, angle = math.hypot(dx, dy), math.atan2(dy, dx)
            outer = 7.0
            if kind == "offroad":  # blocks of tread all round
                outer = 7.4 if int((angle + math.pi) / (math.pi / 6)) % 2 == 0 else 6.2
            if r > outer:
                continue
            rim = {"basic": 3.6, "sports": 5.3, "offroad": 3.4}[kind]
            colour = (44, 44, 50) if r > rim else None
            if kind != "offroad" and 5.6 < r <= 6.3:
                colour = (66, 66, 74)
            if colour is None:
                if kind == "basic":
                    colour = C["s"] if r > 1.4 else C["d"]
                    if 1.8 < r < 2.4:
                        colour = C["w"]
                elif kind == "sports":
                    spoke = ((angle + math.pi / 2) % (2 * math.pi / 5)) < 0.55
                    colour = C["y"] if spoke or r > 4.4 or r < 1.6 else C["k"]
                else:
                    colour = C["r"] if r < 1.6 else (C["d"] if int(angle * 8 / math.pi) % 2 else C["m"])
            if kind == "offroad" and r > 4.6:  # light and dark blocks, so the tread shows when small
                colour = (92, 92, 102) if int((angle + math.pi) / (math.pi / 6)) % 2 == 0 else (40, 40, 46)
            picture.putpixel((x, y), tuple(colour) + (255,))
    return outlined(picture)


def turbo(level):
    picture = blank()
    draw = ImageDraw.Draw(picture)
    body, light = {1: (C["m"], C["s"]), 2: (C["y"], (252, 222, 120)), 3: (C["c"], (184, 240, 244))}[level]
    draw.ellipse((1, 2, 11, 12), fill=body + (255,))
    draw.rectangle((6, 2, 13, 5), fill=body + (255,))  # the outlet pipe
    draw.rectangle((13, 1, 14, 6), fill=C["d"] + (255,))
    draw.arc((2, 3, 10, 11), 90, 360, fill=light + (255,))
    draw.ellipse((4, 5, 8, 9), fill=C["k"] + (255,))
    for x, y in ((6, 6), (5, 7), (6, 7), (7, 7), (6, 8)):  # the fan
        picture.putpixel((x, y), C["w"] + (255,))
    return dots(outlined(picture), level)


def spoiler_1():
    return dots(outlined(art("................",
                             "................",
                             "................",
                             "................",
                             "................",
                             "...........kkk..",
                             "........kkkkkk..",
                             ".kkkkkkkkkkkkk..",
                             ".dddddddddddd...",
                             "................", top=2)), 1)


def spoiler_2():
    return dots(outlined(art("................",
                             "................",
                             "................",
                             ".kkkkkkkkkkkkkk.",
                             ".dddddddddddddd.",
                             "....mm....mm....",
                             "....mm....mm....",
                             "...dddd..dddd...",
                             "................",
                             "................", top=1)), 2)


def spoiler_3():
    return dots(outlined(art("rr............rr",
                             "rrkkkkkkkkkkkkrr",
                             "rrddddddddddddrr",
                             "rr.kkkkkkkkkk.rr",
                             "....ss....ss....",
                             "....ss....ss....",
                             "....ss....ss....",
                             "...ss......ss...",
                             "...ss......ss...",
                             "..dddd....dddd..", top=1)), 3)


def storage(level):
    picture = blank()
    draw = ImageDraw.Draw(picture)
    left, top, right = {1: (4, 6, 11), 2: (2, 4, 13), 3: (1, 2, 14)}[level]
    draw.rectangle((left, top, right, 11), fill=C["o"] + (255,))
    draw.rectangle((left, top, right, top + 2), fill=(176, 120, 66, 255))
    draw.line((left, top + 3, right, top + 3), fill=C["k"] + (255,))
    for x in (left + 1, right - 1):
        draw.line((x, top, x, 11), fill=C["d"] + (255,))
    draw.rectangle((7, top + 2, 8, top + 4), fill=GOLD if level == 3 else C["s"] + (255,))
    if level == 3:  # a second row of drawers
        draw.line((left, 8, right, 8), fill=C["k"] + (255,))
        draw.rectangle((7, 9, 8, 10), fill=GOLD)
    return dots(outlined(picture), level)


def garage_bench():
    return outlined(art("................",
                        ".....ssssss.....",
                        ".....s....s.....",
                        ".rrrrrrrrrrrrrr.",
                        ".rrrrrrssrrrrrr.",
                        ".RRRRRRRRRRRRRR.",
                        ".rrrrsssssrrrrr.",
                        ".RRRRRRRRRRRRRR.",
                        ".rrrrsssssrrrrr.",
                        ".RRRRRRRRRRRRRR.",
                        "..kk........kk..", top=2))


def paint_shop():
    """The garage bench's shape in blue, with spray cans on top."""
    picture = outlined(art("................",
                           "..s..s..s..s....",
                           "..s..s..s..s....",
                           ".ssssssssssssss.",
                           ".rrrrrrrrrrrrrr.",
                           ".RRRRRRRRRRRRRR.",
                           ".rrrrsssssrrrrr.",
                           ".RRRRRRRRRRRRRR.",
                           ".rrrrsssssrrrrr.",
                           ".RRRRRRRRRRRRRR.",
                           "..kk........kk..", top=2))
    pixels = picture.load()
    light, dark = C["r"], C["R"]
    for y in range(16):
        for x in range(16):
            if pixels[x, y][:3] == tuple(light[:3]):
                pixels[x, y] = (62, 110, 172, 255)
            elif pixels[x, y][:3] == tuple(dark[:3]):
                pixels[x, y] = (38, 72, 118, 255)
    for x, colour in ((2, (200, 50, 44)), (5, (254, 216, 61)), (8, (128, 199, 31)), (11, (137, 50, 184))):
        pixels[x, 3] = colour + (255,)
    return picture


# --- components: what the bigger parts are crafted from

def engine_block():
    return outlined(art("................",
                        "...mmmmmmmmmm...",
                        "..mssssssssssm..",
                        "..mskksskksskm..",
                        "..mskksskksskm..",
                        "..mssssssssssm..",
                        "..mmmmmmmmmmmm..",
                        "..dmdmmmmmmdmd..",
                        "..dddddddddddd..",
                        "...dd......dd...", top=3))


def piston_set():
    return outlined(art(".ssss......ssss.",
                        ".wsss......wsss.",
                        ".kkkk.ssss.kkkk.",
                        ".ssss.wsss.ssss.",
                        "..mm..kkkk..mm..",
                        "..mm..ssss..mm..",
                        "..mm...mm...mm..",
                        ".dddd..mm..dddd.",
                        ".d..d..mm..d..d.",
                        "......dddd......",
                        "......d..d......", top=2))


def spark_plugs():
    return outlined(art("...e.......e....",
                        "...s.......s....",
                        "..www.....www...",
                        "..www.....www...",
                        "..rrr.....rrr...",
                        "..www.....www...",
                        ".sssss...sssss..",
                        ".mmmmm...mmmmm..",
                        "..ddd.....ddd...",
                        "..sss.....sss...",
                        "..ddd.....ddd...",
                        "...yy......yy...", top=2))


def gear(draw, picture, cx, cy, radius, colour):
    for x in range(16):
        for y in range(16):
            r, angle = math.hypot(x - cx, y - cy), math.atan2(y - cy, x - cx)
            tooth = 1.3 if math.cos(angle * 8) > 0 else 0.0
            if r <= radius + tooth:
                picture.putpixel((x, y), (C["k"] if r < 1.3 else colour) + (255,))


def gear_set():
    picture = blank()
    gear(ImageDraw.Draw(picture), picture, 5.5, 8.5, 3.8, C["s"])
    gear(ImageDraw.Draw(picture), picture, 11.5, 4.5, 2.4, C["y"])
    return outlined(picture)


def turbine():
    picture = blank()
    for x in range(16):
        for y in range(16):
            r, angle = math.hypot(x - 7.5, y - 7.5), math.atan2(y - 7.5, x - 7.5)
            if r > 6.6:
                continue
            blade = ((angle + r * 0.34) % (math.pi / 3)) < 0.58  # curved fan blades
            colour = C["y"] if r < 1.8 else (C["c"] if blade else C["C"])
            if not blade and r > 4.6:
                continue
            picture.putpixel((x, y), colour + (255,))
    return outlined(picture)


def carbon_sheet():
    picture = blank()
    for y in range(3, 13):
        for x in range(1 + (12 - y) // 3, 12 + (12 - y) // 3):
            shade = (86, 90, 106) if (x // 2 + y // 2) % 2 else (38, 40, 48)
            picture.putpixel((x, y), shade + (255,))
    ImageDraw.Draw(picture).line((6, 3, 12, 3), fill=C["w"] + (255,))
    return outlined(picture)


def metal_plate(body, light, dark, rivet):
    picture = blank()
    draw = ImageDraw.Draw(picture)
    draw.polygon([(1, 6), (6, 2), (14, 2), (14, 9), (9, 13), (1, 13)], fill=body + (255,))
    draw.rectangle((1, 6, 9, 13), fill=light + (255,))
    draw.line((1, 13, 9, 13), fill=dark + (255,))
    draw.line((9, 6, 9, 13), fill=dark + (255,))
    for x, y in ((2, 7), (7, 7), (2, 11), (7, 11)):
        picture.putpixel((x, y), rivet + (255,))
    return outlined(picture)


def steel_plate():
    return metal_plate(C["m"], C["s"], C["d"], C["w"])


def hardened_plate():
    return metal_plate(C["Y"], C["y"], C["O"], C["w"])


def reinforced_plate():
    return metal_plate((52, 44, 52), (86, 74, 84), (30, 26, 32), C["c"])


def wiring():
    picture = blank()
    draw = ImageDraw.Draw(picture)
    for box, colour in (((1, 3, 10, 12), C["r"]), ((3, 5, 12, 14), C["e"]), ((4, 1, 14, 11), C["b"])):
        draw.ellipse(box, outline=colour + (255,))
    for x, y in ((2, 13), (3, 13), (13, 2), (14, 2)):
        picture.putpixel((x, y), C["y"] + (255,))
    return outlined(picture)


def bearing():
    picture = blank()
    for x in range(16):
        for y in range(16):
            r, angle = math.hypot(x - 7.5, y - 7.5), math.atan2(y - 7.5, x - 7.5)
            if r > 7 or r < 2:
                continue
            colour = C["s"] if r > 5.2 or r < 3.2 else C["k"]
            if 3.2 <= r <= 5.2 and math.cos(angle * 8) > 0.3:
                colour = C["y"]
            picture.putpixel((x, y), colour + (255,))
    return outlined(picture)


def crankshaft():
    return outlined(art("................",
                        "...mm...........",
                        "..mssm....mm....",
                        "..mssm...mssm...",
                        "..mssm...mssm...",
                        "sssssssssssssss.",
                        "ddddddddddddddd.",
                        "......mssm......",
                        "......mssm......",
                        "......mssm......",
                        ".......mm.......", top=2))


def clutch():
    picture = blank()
    for x in range(16):
        for y in range(16):
            r, angle = math.hypot(x - 7.5, y - 7.5), math.atan2(y - 7.5, x - 7.5)
            if r > 7:
                continue
            colour = C["o"] if r > 4.6 else (C["s"] if r > 1.6 else C["k"])
            if r > 4.6 and math.cos(angle * 6) > 0.7:
                colour = C["O"]
            if 1.6 < r <= 4.6 and math.cos(angle * 4) > 0.75:
                colour = C["d"]
            picture.putpixel((x, y), colour + (255,))
    return outlined(picture)


def turbo_housing():
    picture = blank()
    draw = ImageDraw.Draw(picture)
    draw.ellipse((1, 3, 12, 14), fill=C["m"] + (255,))
    draw.rectangle((6, 3, 14, 7), fill=C["m"] + (255,))
    draw.line((14, 2, 14, 8), fill=C["d"] + (255,))
    draw.arc((2, 4, 11, 13), 100, 350, fill=C["s"] + (255,))
    draw.ellipse((4, 6, 9, 11), fill=C["k"] + (255,))
    return outlined(picture)


def wing_blade():
    return outlined(art("................",
                        "................",
                        "..........kkkk..",
                        "......kkkkddkk..",
                        "..kkkkddddkkkk..",
                        ".kdddkkkkkkk....",
                        ".kkkkkkk........",
                        ".wwwww..........", top=4))


def spoiler_mount():
    return outlined(art("..ssss....ssss..",
                        "..smms....smms..",
                        "...mm......mm...",
                        "...mm......mm...",
                        "...mm......mm...",
                        "..mm........mm..",
                        "..mm........mm..",
                        ".dddd......dddd.",
                        ".dwdd......ddwd.", top=3))


COMPONENTS = (steel_plate, wiring, bearing, hardened_plate, reinforced_plate, engine_block, piston_set,
              spark_plugs, crankshaft, gear_set, clutch, turbine, turbo_housing, carbon_sheet, wing_blade,
              spoiler_mount)


def can(body, light, dark):
    picture = blank()
    draw = ImageDraw.Draw(picture)
    draw.rectangle((3, 4, 12, 14), fill=body + (255,))
    draw.rectangle((3, 13, 12, 14), fill=dark + (255,))
    draw.line((4, 5, 4, 12), fill=light + (255,))
    draw.line((6, 7, 10, 11), fill=dark + (255,))
    draw.line((10, 7, 6, 11), fill=dark + (255,))
    draw.rectangle((4, 2, 7, 3), fill=body + (255,))
    draw.rectangle((10, 2, 11, 3), fill=(30, 30, 34, 255))
    return outlined(picture)


def crack():
    """Laid over a part's icon to show it is broken."""
    picture = blank()
    for x, y in ((10, 0), (10, 1), (9, 2), (8, 3), (8, 4), (9, 5), (9, 6), (8, 7), (7, 8), (6, 9), (7, 10),
                 (7, 11), (6, 12), (5, 13), (5, 14), (4, 15), (10, 6), (11, 7), (12, 7), (5, 9), (4, 8)):
        picture.putpixel((x, y), (255, 70, 60, 255))
        if x + 1 < 16 and picture.getpixel((x + 1, y))[3] == 0:
            picture.putpixel((x + 1, y), OUTLINE)
    return picture


def icons():
    result = {f"frame_{name}": outlined(globals()[f"frame_{name}"]())
              for name in ("roadster", "hatchback", "sedan", "coupe", "classic")}
    result.update(fuel_tank=fuel_tank(), car_seats=car_seats(), steel_panels=steel_panels(),
                  car_glass=car_glass(), car_lights=car_lights(), garage_bench=garage_bench(),
                  paint_shop=paint_shop())
    result.update({make.__name__: make() for make in COMPONENTS})
    # Bigger tanks: the same tank with level dots; the first one keeps its plain look.
    for level in (2, 3):
        result[f"fuel_tank_{level}"] = dots(fuel_tank(), level)
    result["empty_can"] = can((110, 116, 124), (160, 166, 176), (74, 78, 86))
    result["fuel_can"] = can((70, 126, 84), (112, 178, 126), (46, 86, 60))
    result["crack"] = crack()
    for kind in ("basic", "sports", "offroad"):
        result[f"{kind}_wheel"] = wheel(kind)
    result["snow_wheel"] = snow_wheel()
    for level in (1, 2, 3):
        result[f"engine_{level}"] = globals()[f"engine_{level}"]()
        result[f"spoiler_{level}"] = globals()[f"spoiler_{level}"]()
        result[f"gearbox_{level}"] = gearbox(level)
        result[f"light_panels_{level}"] = light_panels(level)
        result[f"turbo_{level}"] = turbo(level)
        result[f"storage_{level}"] = storage(level)
    return result


# --- the pictures for choosing a style

SLOT = (139, 139, 139)
PICK = ["frame_roadster", "frame_sedan", "engine_1", "engine_3", "gearbox_2", "turbo_3",
        "sports_wheel", "offroad_wheel", "car_glass", "storage_2"]


def blueprint(picture, name):
    card = Image.new("RGBA", (16, 16), (28, 66, 122, 255))
    for x in range(16):
        for y in range(16):
            r, g, b, a = picture.getpixel((x, y))
            if a:
                light = (r * 3 + g * 6 + b) / 2550  # lighter parts of the drawing get brighter ink
                ink = (226, 238, 255) if (r, g, b) == OUTLINE[:3] else (
                    int(36 + 150 * light), int(80 + 140 * light), int(140 + 110 * light))
                card.putpixel((x, y), ((226, 180, 54) if (r, g, b) == GOLD[:3] else ink) + (255,))
    return card


def plate(picture, name):
    level = int(name[-1]) if name[-1].isdigit() else 0
    colour = {0: (92, 96, 106), 1: (150, 154, 162), 2: (214, 170, 52), 3: (72, 178, 190)}[level]
    card = Image.new("RGBA", (16, 16), colour + (255,))
    for corner in ((0, 0), (15, 0), (0, 15), (15, 15)):
        card.putpixel(corner, (0, 0, 0, 0))
    card.alpha_composite(picture)
    return card


def committed(name):
    """The icon as it was before this redraw."""
    data = subprocess.run(["git", "show", f"ad98e0d:{TEXTURES}/{name}.png"], cwd=ROOT,
                          capture_output=True, check=True).stdout
    return Image.open(io.BytesIO(data)).convert("RGBA")


def put(sheet, picture, x, y):
    ImageDraw.Draw(sheet).rectangle((x, y, x + 71, y + 71), fill=SLOT)
    big = picture.resize((64, 64), Image.NEAREST)
    sheet.paste(big, (x + 4, y + 4), big)


def component_sheet(drawn):
    small = ImageFont.truetype("arial.ttf", 13)
    sheet = Image.new("RGB", (8 * 130 + 20, 220), (44, 44, 50))
    draw = ImageDraw.Draw(sheet)
    for i, make in enumerate(COMPONENTS):
        x, y = 130 * (i % 8), 104 * (i // 8)
        put(sheet, drawn[make.__name__], 40 + x, 14 + y)
        draw.text((76 + x, 96 + y), make.__name__.replace("_", " "), fill=(240, 240, 244), font=small, anchor="mm")
    sheet.save(ROOT / "design/drafts/v2/component-icons.png")


def sheets(drawn):
    font = ImageFont.truetype("arial.ttf", 18)
    rows = [("before", lambda n: committed(n)), ("A  pixel art (used)", lambda n: drawn[n]),
            ("B  blueprint", lambda n: blueprint(drawn[n], n)), ("C  level plates", lambda n: plate(drawn[n], n))]
    sheet = Image.new("RGB", (210 + 80 * len(PICK), 20 + 96 * len(rows)), (44, 44, 50))
    draw = ImageDraw.Draw(sheet)
    for row, (title, get) in enumerate(rows):
        draw.text((14, 46 + 96 * row), title, fill=(240, 240, 244), font=font)
        for column, name in enumerate(PICK):
            put(sheet, get(name), 200 + 80 * column, 20 + 96 * row)
    sheet.save(ROOT / "design/drafts/v2/part-icon-styles.png")

    small = ImageFont.truetype("arial.ttf", 13)
    component_sheet(drawn)
    names = sorted(set(drawn) - {make.__name__ for make in COMPONENTS} - {"crack"})
    sheet = Image.new("RGB", (8 * 130 + 20, 4 * 104 + 20), (44, 44, 50))
    draw = ImageDraw.Draw(sheet)
    for i, name in enumerate(names):
        x, y = 20 + 130 * (i % 8), 14 + 104 * (i // 8)
        put(sheet, drawn[name], x + 20, y)
        draw.text((x + 56, y + 82), name.replace("_", " "), fill=(240, 240, 244), font=small, anchor="mm")
    sheet.save(ROOT / "design/drafts/v2/part-icons.png")


# --- whole cars: the frame's picture, marked for the ready-made sets

BOLT = ((3, 0), (2, 1), (1, 2), (2, 3), (3, 3), (2, 4), (1, 5), (2, 2), (3, 2))
HILLS = ((2, 1), (1, 2), (2, 2), (3, 2), (0, 3), (1, 3), (2, 3), (3, 3), (4, 3), (4, 2), (5, 1), (5, 2), (5, 3),
         (6, 2), (6, 3))


def badge(picture, pixels, colour):
    for x, y in pixels:
        for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
            if 0 <= nx < 16 and 0 <= ny < 16:
                picture.putpixel((nx, ny), OUTLINE)
    for x, y in pixels:
        picture.putpixel((x, y), colour + (255,))
    return picture


def cars(drawn):
    """Icons for car items, with the two small files each needs so a stack can ask for it by name."""
    assets = OUT.parent.parent
    for body in ("roadster", "hatchback", "sedan", "coupe", "classic"):
        for ending, pixels, colour in (("", None, None), ("_speed", BOLT, (255, 214, 40)),
                                       ("_offroad", HILLS, (92, 190, 90))):
            name = f"car_{body}{ending}"
            picture = drawn[f"frame_{body}"].copy()
            if pixels:
                badge(picture, pixels, colour)
            picture.save(OUT / f"{name}.png")
            for folder, text in (("items", '{"model": {"type": "minecraft:model", "model": "cars_3b5alek:item/%s"}}'),
                                 ("models/item", '{"parent": "minecraft:item/generated", '
                                                 '"textures": {"layer0": "cars_3b5alek:item/%s"}}')):
                (assets / folder).mkdir(parents=True, exist_ok=True)
                (assets / folder / f"{name}.json").write_bytes((text % name + chr(10)).encode())


drawn = icons()
cars(drawn)
for name, picture in drawn.items():
    picture.save(OUT / f"{name}.png")
if "--sheet" in sys.argv:
    sheets(drawn)
print(len(drawn), "part icons written")
