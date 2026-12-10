"""
A small window for looking at and changing the mod's crafting recipes.

    python tools/recipe-editor.py

Left: every item of the mod with its icon; ones with a recipe say "3x3", "shapeless" or nothing.
Middle: the recipe on a 3x3 grid, the result and how many it makes.
Right: items to put in, with a search box (mod items and every vanilla item).

Pick an item on the right (or click a filled grid cell to pick up what is in it), then click grid cells to put it
there. Right-click a cell to empty it. "Shaped" keeps the pattern you drew; "Shapeless" only keeps which items.
Save writes data/cars_3b5alek/recipe/<item>.json straight into the project; run the game (or /reload) to see it.
"""
import glob
import json
import os
import re
import sys
import tkinter as tk
import zipfile
from pathlib import Path
from tkinter import messagebox, ttk

from PIL import Image, ImageDraw, ImageTk

ROOT = Path(__file__).resolve().parent.parent
MOD = "cars_3b5alek"
RESOURCES = ROOT / "src/main/resources"
GENERATED = ROOT / "src/generated/resources"
RECIPES = RESOURCES / "data" / MOD / "recipe"
ICON = 32
CELL = ICON + 6
PALETTE_COLUMNS = 8

# The game's own pictures, for vanilla items.
JARS = sorted(glob.glob(os.path.expanduser("~/.gradle/caches/neoformruntime/artifacts/minecraft_*_client.jar")))
VANILLA = zipfile.ZipFile(JARS[-1]) if JARS else None
VANILLA_NAMES = set(VANILLA.namelist()) if VANILLA else set()


def lang():
    names = {}
    for folder in (GENERATED, RESOURCES):
        path = folder / "assets" / MOD / "lang/en_us.json"
        if path.exists():
            names.update(json.loads(path.read_text(encoding="utf-8")))
    return names


LANG = lang()


def mod_items():
    folder = GENERATED / "assets" / MOD / "items"
    return sorted(f"{MOD}:{p.stem}" for p in folder.glob("*.json"))


def vanilla_items():
    found = set()
    for name in VANILLA_NAMES:
        m = re.fullmatch(r"assets/minecraft/items/([a-z0-9_]+)\.json", name)
        if m:
            found.add("minecraft:" + m.group(1))
    return sorted(found)


# ---- The game's creative tabs, read once from its source and kept in tools/creative-tabs.json ----
TABS_FILE = Path(__file__).resolve().parent / "creative-tabs.json"
TAB_NAMES = {"buildingBlocks": "Building Blocks", "coloredBlocks": "Colored Blocks", "natural": "Natural Blocks",
             "functional": "Functional Blocks", "redstone": "Redstone Blocks", "tools": "Tools & Utilities",
             "combat": "Combat", "foodAndDrink": "Food & Drinks", "ingredients": "Ingredients",
             "spawnEggs": "Spawn Eggs", "op": "Operator Utilities"}
TAB_ICONS = {"buildingBlocks": "minecraft:bricks", "coloredBlocks": "minecraft:cyan_wool",
             "natural": "minecraft:grass_block", "functional": "minecraft:oak_sign", "redstone": "minecraft:redstone",
             "tools": "minecraft:diamond_pickaxe", "combat": "minecraft:netherite_sword",
             "foodAndDrink": "minecraft:golden_apple", "ingredients": "minecraft:iron_ingot",
             "spawnEggs": "minecraft:creeper_spawn_egg", "op": "minecraft:command_block"}


COLOURS = ["white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow", "lime", "green", "cyan",
           "light_blue", "blue", "purple", "magenta", "pink"]


def colour_order(item):
    """Coloured items in the order the game's tabs show them; others after, by name."""
    name = item.split(":")[1]
    for n, colour in sorted(enumerate(COLOURS), key=lambda pair: -len(pair[1])):
        if name.startswith(colour + "_"):
            return (n, name)
    return (len(COLOURS), name)


def read_tabs(all_items):
    """Splits the game's CreativeModeTabs source by tab and turns each Items.NAME into ids, in order."""
    sources = sorted(ROOT.glob("build/moddev/artifacts/minecraft-patched-*-sources.jar"))
    if not sources:
        return []
    with zipfile.ZipFile(sources[-1]) as jar:
        text = jar.read("net/minecraft/world/item/CreativeModeTabs.java").decode("utf-8")
    known = {item.split(":")[1] for item in all_items}
    tabs = []
    parts = re.split(r'\.title\(Component\.translatable\("itemGroup\.(\w+)"\)\)', text)
    for key, body in zip(parts[1::2], parts[2::2]):
        if key not in TAB_NAMES:
            continue
        found = []
        for m in re.finditer(r"\b(?:Items|Blocks)\.([A-Z0-9_]+)", body):
            name = m.group(1).lower()
            if name in known:
                found.append("minecraft:" + name)
                continue
            # A family (colours, copper ages): every item named after it.
            base = name.removeprefix("dyed_")
            found += sorted(("minecraft:" + k for k in known if k.endswith("_" + base)), key=colour_order)
        seen = set()
        tabs.append({"key": key, "items": [i for i in found if not (i in seen or seen.add(i))]})
    return tabs


def creative_tabs(mod, vanilla):
    if TABS_FILE.exists():
        tabs = json.loads(TABS_FILE.read_text(encoding="utf-8"))
    else:
        tabs = read_tabs(vanilla)
        if tabs:
            TABS_FILE.write_text(json.dumps(tabs, indent=1) + "\n", encoding="utf-8", newline="\n")
    listed = {i for tab in tabs for i in tab["items"]}
    result = [("3b5alek's Cars", f"{MOD}:engine_1" if f"{MOD}:engine_1" in mod else mod[0], mod)]
    for tab in tabs:
        result.append((TAB_NAMES[tab["key"]], TAB_ICONS[tab["key"]], [i for i in tab["items"] if i in set(vanilla)]))
    others = [i for i in vanilla if i not in listed]
    result.append(("Other", "minecraft:chest", others))
    return result


def nice(item):
    if item.startswith("#"):
        return "any " + item[1:].split(":")[1].replace("_", " ")
    space, name = item.split(":")
    for kind in ("item", "block"):
        key = f"{kind}.{space}.{name}"
        if key in LANG:
            return LANG[key]
    return name.replace("_", " ").title()


# ---- Icons ----
_icons = {}


def _open_mod(relative):
    for folder in (RESOURCES, GENERATED):
        path = folder / "assets" / MOD / relative
        if path.exists():
            return Image.open(path)
    return None


def _open_vanilla(relative):
    name = f"assets/minecraft/{relative}"
    if name in VANILLA_NAMES:
        with VANILLA.open(name) as f:
            return Image.open(f).copy()
    return None


def _texture_of_model(space, model, depth=0):
    """Follows an item or block model to a texture it uses."""
    opener = _open_mod if space == MOD else _open_vanilla
    for folder in (RESOURCES, GENERATED) if space == MOD else (None,):
        if space == MOD:
            path = folder / "assets" / MOD / f"models/{model}.json"
            if not path.exists():
                continue
            data = json.loads(path.read_text(encoding="utf-8"))
        else:
            name = f"assets/minecraft/models/{model}.json"
            if name not in VANILLA_NAMES:
                return None
            data = json.loads(VANILLA.read(name))
        textures = data.get("textures", {})
        keys = ["layer0", "all", "side", "front", "top", "texture", "particle"]
        keys += [k for k in textures if k not in keys]
        for key in keys:
            if key in textures and not textures[key].startswith("#"):
                tex = textures[key]
                tex_space, tex_path = tex.split(":") if ":" in tex else ("minecraft", tex)
                image = (_open_mod if tex_space == MOD else _open_vanilla)(f"textures/{tex_path}.png")
                if image:
                    return image
        parent = data.get("parent")
        if parent and depth < 4:
            p_space, p_path = parent.split(":") if ":" in parent else ("minecraft", parent)
            return _texture_of_model(p_space, p_path, depth + 1)
    return None


def _plain(text):
    image = Image.new("RGBA", (16, 16), (120, 120, 128, 255))
    ImageDraw.Draw(image).text((2, 2), text[:2].upper(), fill=(255, 255, 255, 255))
    return image


def icon(item):
    if item in _icons:
        return _icons[item]
    image = None
    if not item.startswith("#"):
        space, name = item.split(":")
        opener = _open_mod if space == MOD else _open_vanilla
        for relative in (f"textures/item/{name}.png", f"textures/block/{name}.png",
                         f"textures/block/{name}_side.png", f"textures/block/{name}_front.png"):
            image = opener(relative)
            if image:
                break
        if image is None:
            image = _texture_of_model(space, f"item/{name}") or _texture_of_model(space, f"block/{name}")
    if image is None:
        image = _plain(item.split(":")[-1])
    image = image.convert("RGBA")
    if image.height > image.width:  # animated strips: first frame
        image = image.crop((0, 0, image.width, image.width))
    image = image.resize((ICON, ICON), Image.NEAREST)
    _icons[item] = ImageTk.PhotoImage(image)
    return _icons[item]


# ---- Recipes as a 3x3 grid ----
def ingredient_id(value):
    """An ingredient as one string: an item id, or #tag. A list of choices keeps its first."""
    if isinstance(value, list):
        value = value[0] if value else ""
    if isinstance(value, dict):
        value = value.get("item") or ("#" + value["tag"] if "tag" in value else "")
    return value


def load(item):
    path = RECIPES / f"{item.split(':')[1]}.json"
    grid = [None] * 9
    if not path.exists():
        return None, grid
    data = json.loads(path.read_text(encoding="utf-8"))
    if data.get("type") == "minecraft:crafting_shaped":
        pattern = data["pattern"]
        top = (3 - len(pattern)) // 2
        width = max(len(row) for row in pattern)
        left = (3 - width) // 2
        for r, row in enumerate(pattern):
            for c, ch in enumerate(row):
                if ch != " ":
                    grid[(r + top) * 3 + c + left] = ingredient_id(data["key"][ch])
    elif data.get("type") == "minecraft:crafting_shapeless":
        for i, value in enumerate(data["ingredients"][:9]):
            grid[i] = ingredient_id(value)
    return data, grid


def letters(grid):
    key = {}
    used = set()
    for item in grid:
        if item and item not in key:
            name = item.lstrip("#").split(":")[1]
            choice = next((ch.upper() for ch in name if ch.isalpha() and ch.upper() not in used), None)
            choice = choice or next(ch for ch in "ABCDEFGHIJKLMNOPQRSTUVWXYZ" if ch not in used)
            used.add(choice)
            key[item] = choice
    return key


def to_json(original, grid, shaped, result, count):
    data = {"type": "minecraft:crafting_shaped" if shaped else "minecraft:crafting_shapeless",
            "category": (original or {}).get("category", "equipment")}
    if shaped:
        rows = [[grid[r * 3 + c] for c in range(3)] for r in range(3)]
        rows = [row for row in rows if any(row)]
        cols = [c for c in range(3) if any(row[c] for row in rows)]
        key = letters(grid)
        data["key"] = {ch: item for item, ch in key.items()}
        data["pattern"] = ["".join(key[row[c]] if row[c] else " " for c in range(cols[0], cols[-1] + 1))
                           for row in rows]
    else:
        data["ingredients"] = [item for item in grid if item]
    data["result"] = {"id": result}
    if count > 1:
        data["result"]["count"] = count
    return data


def write_json(path, data):
    text = json.dumps(data, indent=2)
    # Patterns read best on one line each, like the hand-written files.
    text = re.sub(r'"pattern": \[\s*([^\]]*?)\s*\]',
                  lambda m: '"pattern": [' + ", ".join(s.strip() for s in m.group(1).split(",")) + "]", text)
    path.write_text(text + "\n", encoding="utf-8", newline="\n")


# ---- The window ----
class Editor(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title("3b5alek's Cars - recipes")
        self.geometry("1300x780")
        self.items = mod_items()
        self.palette_items = self.items + vanilla_items()
        self.current = None
        self.original = None
        self.grid_items = [None] * 9
        self.held = None
        self.dirty = False

        left = ttk.Frame(self, padding=6)
        left.pack(side="left", fill="y")
        self.item_search = tk.StringVar()
        self.item_search.trace_add("write", lambda *a: self.fill_items())
        ttk.Entry(left, textvariable=self.item_search, width=32).pack(fill="x")
        self.only_recipes = tk.BooleanVar(value=False)
        ttk.Checkbutton(left, text="only items with a recipe", variable=self.only_recipes,
                        command=self.fill_items).pack(anchor="w")
        self.item_tree = ttk.Treeview(left, show="tree", height=26, selectmode="browse")
        self.item_tree.column("#0", width=270)
        item_scroll = ttk.Scrollbar(left, orient="vertical", command=self.item_tree.yview)
        self.item_tree.configure(yscrollcommand=item_scroll.set)
        item_scroll.pack(side="right", fill="y")
        self.item_tree.pack(side="left", fill="y", expand=True)
        self.item_tree.bind("<<TreeviewSelect>>", lambda e: self.choose())
        style = ttk.Style(self)
        style.configure("Treeview", rowheight=ICON + 4)

        right = ttk.Frame(self, padding=6)
        right.pack(side="right", fill="y")
        self.palette_search = tk.StringVar()
        self.palette_search.trace_add("write", lambda *a: self.fill_palette())
        ttk.Label(right, text="Search all items").pack(anchor="w")
        ttk.Entry(right, textvariable=self.palette_search, width=30).pack(fill="x")
        self.tabs = creative_tabs(self.items, vanilla_items())
        bar = ttk.Frame(right)
        bar.pack(fill="x", pady=(6, 2))
        for n, (name, tab_icon, _) in enumerate(self.tabs):
            button = tk.Button(bar, image=icon(tab_icon), relief="raised", bd=2,
                               command=lambda n=n: self.show_tab(n))
            button.grid(row=n // 7, column=n % 7, padx=1, pady=1)
            button.bind("<Enter>", lambda e, name=name: self.palette_hover.config(text=name))
        self.tab_title = ttk.Label(right, text="", font=("Segoe UI", 10, "bold"))
        self.tab_title.pack(anchor="w")
        box = ttk.Frame(right)
        box.pack(fill="both", expand=True)
        self.palette = tk.Canvas(box, width=PALETTE_COLUMNS * CELL + 4, bg="#c6c6c6", highlightthickness=0)
        scroll = ttk.Scrollbar(box, orient="vertical", command=self.palette.yview)
        self.palette.configure(yscrollcommand=scroll.set)
        scroll.pack(side="right", fill="y")
        self.palette.pack(side="left", fill="both", expand=True)
        self.palette.bind("<Motion>", self.palette_motion)
        self.palette.bind("<Button-1>", self.palette_click)
        self.palette.bind("<MouseWheel>", lambda e: self.palette.yview_scroll(-e.delta // 120 * 2, "units"))
        self.palette_hover = ttk.Label(right, text="", foreground="#333")
        self.palette_hover.pack(anchor="w")
        self.tab = 0
        self.shown = []

        middle = ttk.Frame(self, padding=12)
        middle.pack(side="left", fill="both", expand=True)
        self.heading = ttk.Label(middle, text="", font=("Segoe UI", 13, "bold"))
        self.heading.pack(anchor="w")
        self.status = ttk.Label(middle, text="", foreground="#666")
        self.status.pack(anchor="w", pady=(0, 10))
        table = tk.Frame(middle, bg="#8b8b8b", padx=4, pady=4)
        table.pack(anchor="w")
        self.cells = []
        for i in range(9):
            cell = tk.Label(table, width=ICON + 16, height=ICON + 16, bg="#c6c6c6", relief="sunken", bd=2,
                            image=self.blank())
            cell.grid(row=i // 3, column=i % 3, padx=2, pady=2)
            cell.bind("<Button-1>", lambda e, i=i: self.put(i))
            cell.bind("<Button-3>", lambda e, i=i: self.clear(i))
            self.cells.append(cell)
        tk.Label(table, text="  →  ", bg="#8b8b8b", font=("Segoe UI", 18, "bold")).grid(row=1, column=3)
        self.result_cell = tk.Label(table, width=ICON + 24, height=ICON + 24, bg="#c6c6c6", relief="sunken",
                                    bd=2, image=self.blank())
        self.result_cell.grid(row=1, column=4, padx=6)
        self.hover = ttk.Label(middle, text="", foreground="#333")
        self.hover.pack(anchor="w", pady=(6, 0))
        for i, cell in enumerate(self.cells):
            cell.bind("<Enter>", lambda e, i=i: self.hover.config(
                text=nice(self.grid_items[i]) if self.grid_items[i] else ""))

        options = ttk.Frame(middle)
        options.pack(anchor="w", pady=10)
        self.shaped = tk.BooleanVar(value=True)
        ttk.Radiobutton(options, text="Shaped (pattern counts)", variable=self.shaped, value=True,
                        command=self.changed).pack(anchor="w")
        ttk.Radiobutton(options, text="Shapeless (any arrangement)", variable=self.shaped, value=False,
                        command=self.changed).pack(anchor="w")
        row = ttk.Frame(options)
        row.pack(anchor="w", pady=6)
        ttk.Label(row, text="Makes").pack(side="left")
        self.count = tk.IntVar(value=1)
        ttk.Spinbox(row, from_=1, to=64, width=4, textvariable=self.count, command=self.changed).pack(side="left",
                                                                                                    padx=4)
        buttons = ttk.Frame(middle)
        buttons.pack(anchor="w", pady=6)
        ttk.Button(buttons, text="Save", command=self.save).pack(side="left")
        ttk.Button(buttons, text="Undo changes", command=self.choose).pack(side="left", padx=6)
        ttk.Button(buttons, text="Empty grid", command=self.empty).pack(side="left")
        ttk.Button(buttons, text="Remove recipe", command=self.remove).pack(side="left", padx=6)
        self.held_label = ttk.Label(middle, text="Holding: nothing", compound="left")
        self.held_label.pack(anchor="w", pady=(14, 0))
        ttk.Label(middle, foreground="#666", justify="left", text=(
            "Pick an item on the right, then click cells to place it.\n"
            "Click a filled cell with nothing held to pick that item up.\n"
            "Right-click a cell to empty it.")).pack(anchor="w", pady=6)

        self.fill_items()
        self.fill_palette()

    def blank(self):
        if not hasattr(self, "_blank"):
            self._blank = ImageTk.PhotoImage(Image.new("RGBA", (ICON, ICON), (0, 0, 0, 0)))
        return self._blank

    def fill_items(self):
        self.item_tree.delete(*self.item_tree.get_children())
        text = self.item_search.get().lower()
        for item in self.items:
            has = (RECIPES / f"{item.split(':')[1]}.json").exists()
            if self.only_recipes.get() and not has:
                continue
            label = nice(item)
            if text and text not in label.lower() and text not in item:
                continue
            kind = ""
            if has:
                data = json.loads((RECIPES / f"{item.split(':')[1]}.json").read_text(encoding="utf-8"))
                kind = "   (3x3)" if data.get("type") == "minecraft:crafting_shaped" else "   (shapeless)"
            self.item_tree.insert("", "end", iid=item, text=" " + label + kind, image=icon(item))

    def show_tab(self, n):
        self.tab = n
        self.palette_search.set("")
        self.fill_palette()

    def fill_palette(self):
        text = self.palette_search.get().lower()
        if text:
            items = [i for _, _, tab in self.tabs for i in tab if text in nice(i).lower() or text in i]
            items = list(dict.fromkeys(items))
            self.tab_title.config(text=f"Search: {len(items)} found")
        else:
            name, _, items = self.tabs[self.tab]
            self.tab_title.config(text=name)
        self.palette.delete("all")
        self.shown = items
        for n, item in enumerate(items):
            x = 2 + (n % PALETTE_COLUMNS) * CELL
            y = 2 + (n // PALETTE_COLUMNS) * CELL
            self.palette.create_rectangle(x, y, x + CELL - 2, y + CELL - 2, fill="#8b8b8b", outline="#ffffff")
            self.palette.create_image(x + CELL // 2 - 1, y + CELL // 2 - 1, image=icon(item))
        rows = (len(items) + PALETTE_COLUMNS - 1) // PALETTE_COLUMNS
        self.palette.configure(scrollregion=(0, 0, PALETTE_COLUMNS * CELL + 4, rows * CELL + 4))
        self.palette.yview_moveto(0)

    def palette_item(self, event):
        x = int(self.palette.canvasx(event.x)) - 2
        y = int(self.palette.canvasy(event.y)) - 2
        if x < 0 or y < 0 or x >= PALETTE_COLUMNS * CELL:
            return None
        n = (y // CELL) * PALETTE_COLUMNS + x // CELL
        return self.shown[n] if n < len(self.shown) else None

    def palette_motion(self, event):
        item = self.palette_item(event)
        self.palette_hover.config(text=f"{nice(item)}  ({item})" if item else "")

    def palette_click(self, event):
        item = self.palette_item(event)
        if item:
            self.hold(item)

    def ask_to_keep(self):
        if self.dirty and self.current:
            answer = messagebox.askyesnocancel("Unsaved", f"Save the changes to {nice(self.current)}?")
            if answer is None:
                return False
            if answer:
                self.save()
        return True

    def choose(self):
        selection = self.item_tree.selection()
        if not selection:
            return
        item = selection[0]
        if item != self.current and not self.ask_to_keep():
            self.item_tree.selection_set(self.current)
            return
        self.current = item
        self.original, self.grid_items = load(item)
        self.shaped.set(self.original is None or self.original.get("type") == "minecraft:crafting_shaped")
        self.count.set((self.original or {}).get("result", {}).get("count", 1))
        self.heading.config(text=nice(item))
        self.status.config(text="no crafting recipe yet: draw one and Save" if self.original is None
                           else f"recipe/{item.split(':')[1]}.json")
        self.result_cell.config(image=icon(item))
        self.dirty = False
        self.draw()

    def draw(self):
        for i, cell in enumerate(self.cells):
            cell.config(image=icon(self.grid_items[i]) if self.grid_items[i] else self.blank())

    def hold(self, item):
        self.held = item
        self.held_label.config(text=f"Holding: {nice(item)}", image=icon(item))

    def put(self, i):
        if not self.current:
            return
        if self.held is None:
            if self.grid_items[i]:
                self.hold(self.grid_items[i])
            return
        self.grid_items[i] = self.held
        self.changed()

    def clear(self, i):
        self.grid_items[i] = None
        self.changed()

    def empty(self):
        self.grid_items = [None] * 9
        self.changed()

    def changed(self):
        self.dirty = True
        self.draw()
        if self.current:
            self.heading.config(text=nice(self.current) + "  *")

    def save(self):
        if not self.current:
            return
        if not any(self.grid_items):
            messagebox.showinfo("Empty", "Put at least one item in the grid, or use Remove recipe.")
            return
        data = to_json(self.original, self.grid_items, self.shaped.get(), self.current, max(1, self.count.get()))
        path = RECIPES / f"{self.current.split(':')[1]}.json"
        write_json(path, data)
        self.original = data
        self.dirty = False
        self.heading.config(text=nice(self.current))
        self.status.config(text=f"saved recipe/{path.name}")
        self.fill_items()
        self.item_tree.selection_set(self.current)

    def remove(self):
        if not self.current:
            return
        path = RECIPES / f"{self.current.split(':')[1]}.json"
        if path.exists() and messagebox.askyesno("Remove", f"Delete the recipe for {nice(self.current)}?\n"
                                                           "It can be brought back from git."):
            path.unlink()
            self.original = None
            self.dirty = False
            self.fill_items()
            self.item_tree.selection_set(self.current)


if __name__ == "__main__":
    if VANILLA is None:
        print("Note: the game's jar was not found, so vanilla items show plain squares.", file=sys.stderr)
    Editor().mainloop()
