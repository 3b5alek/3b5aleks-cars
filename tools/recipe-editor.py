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
        for key in ("layer0", "all", "side", "front", "top", "texture", "particle"):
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
        self.geometry("1280x760")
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
        self.item_tree.pack(fill="y", expand=True)
        self.item_tree.bind("<<TreeviewSelect>>", lambda e: self.choose())
        style = ttk.Style(self)
        style.configure("Treeview", rowheight=ICON + 4)

        right = ttk.Frame(self, padding=6)
        right.pack(side="right", fill="y")
        self.palette_search = tk.StringVar()
        self.palette_search.trace_add("write", lambda *a: self.fill_palette())
        ttk.Entry(right, textvariable=self.palette_search, width=30).pack(fill="x")
        self.palette = ttk.Treeview(right, show="tree", height=26, selectmode="browse")
        self.palette.column("#0", width=250)
        self.palette.pack(fill="y", expand=True)
        self.palette.bind("<<TreeviewSelect>>", lambda e: self.pick())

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

    def fill_palette(self):
        self.palette.delete(*self.palette.get_children())
        text = self.palette_search.get().lower()
        shown = 0
        for item in self.palette_items:
            label = nice(item)
            if text and text not in label.lower() and text not in item:
                continue
            self.palette.insert("", "end", iid=item, text=" " + label, image=icon(item))
            shown += 1
            if shown >= 150 and not text:
                break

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

    def pick(self):
        selection = self.palette.selection()
        if selection:
            self.hold(selection[0])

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
