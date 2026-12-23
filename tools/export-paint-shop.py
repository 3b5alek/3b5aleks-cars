"""
Writes the paint shop's model: the garage's floor with a blue spray bench beside it.

    python tools/export-paint-shop.py

The approved drawing is option 1 in design/drafts/v10-paint-lights. The grid is the garage's
(export-car-models.py): the bench fills x 42-57 and z 12-43, two blocks beside the 3 by 5 floor.
"""
import importlib.util
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent


def load(name):
    spec = importlib.util.spec_from_file_location(name.replace("-", "_"), HERE / f"{name}.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


ecm = load("export-car-models")
import make_sheets  # noqa: E402  (export-car-models puts the drawings on the path)
from vox import Model, shade  # noqa: E402

BLUE, METAL, CAN, DARK = (52, 96, 150), (100, 104, 114), (196, 200, 208), (40, 40, 44)
CHROME, GUN = (210, 214, 222), (58, 179, 218)
RED, ORANGE, YELLOW, LIME, INDIGO, PURPLE = ((176, 46, 38), (249, 128, 29), (254, 216, 61), (128, 199, 31),
                                             (60, 68, 170), (137, 50, 184))


def bench():
    m = Model()
    m.box("bench", 43, 1, 13, 14, 13, 30, BLUE)
    m.box("bench", 42, 14, 12, 16, 2, 32, METAL)
    # Drawers: a dark line over each, and a chrome handle, on the side that faces the floor.
    for y in (4, 8, 12):
        m.paint(43, y, 13, 1, 1, 30, shade(BLUE, 0.7), ("bench",))
        for z in (17, 32):
            m.box("bench", 42, y - 2, z, 1, 1, 8, CHROME)
    # Spray cans along the back, each with its colour round the neck.
    for i, colour in enumerate((RED, ORANGE, YELLOW, LIME, INDIGO, PURPLE)):
        z = 14 + i * 3
        m.box("bench", 53, 16, z, 2, 4, 2, CAN)
        m.box("bench", 53, 18, z, 2, 1, 2, colour)
        m.box("bench", 53, 20, z, 1, 1, 1, DARK)
    # The spray gun: body, grip and a cup of paint on top; its hose goes over the end of the bench.
    m.box("bench", 46, 16, 30, 2, 3, 2, DARK)
    m.box("bench", 46, 19, 27, 2, 2, 6, METAL)
    m.box("bench", 46, 21, 29, 2, 3, 2, GUN)
    m.box("bench", 46, 16, 32, 1, 1, 11, DARK)
    m.box("bench", 46, 3, 43, 1, 13, 1, DARK)
    # An open tin with a stirring stick.
    m.box("bench", 50, 16, 36, 4, 3, 4, CAN)
    m.box("bench", 51, 18, 37, 2, 1, 2, GUN)
    m.box("bench", 52, 19, 38, 1, 3, 1, (166, 116, 60))
    return m


def main():
    cells = {}
    for (x, y, z), c in make_sheets.garage_cells(Model(), 3, True).cells.items():
        if c[1] == "floor":
            cells[(x, y + 1, z)] = (*map(int, c[0]), 255, 0)
    for key, c in bench().cells.items():
        cells[key] = (*map(int, c[0]), 255, 0)
    palette, numbers = [], []
    for *shape, colour in ecm.boxes(cells):
        if colour not in palette:
            palette.append(colour)
        numbers += [*shape, palette.index(colour)]
    data = {"base": numbers, "palette": [(a << 24) | (r << 16) | (g << 8) | b for r, g, b, a, _ in palette]}
    path = ecm.OUT / "paint_shop.json"
    path.write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")
    xs, ys, zs = zip(*cells)
    print(f"paint_shop: {len(numbers) // 7} boxes, x {min(xs)}-{max(xs)} y {min(ys)}-{max(ys)} z {min(zs)}-{max(zs)}")


if __name__ == "__main__":
    main()
