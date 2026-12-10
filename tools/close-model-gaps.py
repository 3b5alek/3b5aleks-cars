"""
Closes small gaps in the vehicle models (assets/cars_3b5alek/car_models/*.json).

A model is a list of coloured boxes. Parts drawn separately on the design sheets (seats, steering wheel,
mirrors, rear lights, number plate) can end up one to four pixels away from the body, so you see through
the gap in game. Each loose piece is slid the shortest way along one axis until it sits flat against the
body. Pieces further off than MOST_SHIFT are left and listed, as they are probably meant to float.

Run on its own to fix every model, or call close_file(path) after writing one (the exporters do).
"""
import json
import pathlib
import sys

MODELS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/cars_3b5alek/car_models"
MOST_SHIFT = 4


def _boxes(flat):
    return [flat[i:i + 7] for i in range(0, len(flat), 7)]


def _touch(a, c):
    """Touching or overlapping, even only at an edge or corner."""
    return all(a[k] <= c[k] + c[k + 3] and c[k] <= a[k] + a[k + 3] for k in range(3))


def _face(a, c):
    """Sharing part of a face: flush on one axis, overlapping with some width on the other two."""
    for k in range(3):
        flush = a[k] + a[k + 3] == c[k] or c[k] + c[k + 3] == a[k]
        others = [j for j in range(3) if j != k]
        if flush and all(min(a[j] + a[j + 3], c[j] + c[j + 3]) - max(a[j], c[j]) > 0 for j in others):
            return True
    return False


def _inside(a, c):
    return all(min(a[k] + a[k + 3], c[k] + c[k + 3]) - max(a[k], c[k]) > 0 for k in range(3))


def pieces(boxes):
    parent = list(range(len(boxes)))

    def find(i):
        while parent[i] != i:
            parent[i] = parent[parent[i]]
            i = parent[i]
        return i

    for i in range(len(boxes)):
        for j in range(i + 1, len(boxes)):
            if _touch(boxes[i], boxes[j]):
                parent[find(i)] = find(j)
    groups = {}
    for i in range(len(boxes)):
        groups.setdefault(find(i), []).append(i)
    return sorted(groups.values(), key=len, reverse=True)


def close(flat):
    """Returns (new flat list, moved, left): the boxes with loose pieces slid onto the body."""
    boxes = [list(b) for b in _boxes(flat)]
    if not boxes:
        return flat, [], []
    groups = pieces(boxes)
    body = list(groups[0])
    moved, left = [], []
    width = max(b[0] + b[3] for b in boxes)
    for group in groups[1:]:
        best = None
        low = min(boxes[i][0] for i in group)
        high = max(boxes[i][0] + boxes[i][3] for i in group)
        # A part across the middle (seat pair, wheel, handlebar, wing) must not slide sideways, or it would sit lopsided.
        on_side = high <= width * 0.3 or low >= width * 0.7
        # The way to the nearest body box, axis by axis: the piece moves exactly that far, no further.
        nearest = None
        for i in group:
            for j in body:
                a, c = boxes[i], boxes[j]
                shift = [c[k] - (a[k] + a[k + 3]) if c[k] > a[k] + a[k + 3]
                         else (c[k] + c[k + 3]) - a[k] if a[k] > c[k] + c[k + 3] else 0 for k in range(3)]
                size = sum(map(abs, shift))
                if nearest is None or size < nearest[0]:
                    nearest = (size, shift)
        size, shift = nearest
        if 0 < size <= MOST_SHIFT and (shift[0] == 0 or on_side):
            shifted = [[b[0] + shift[0], b[1] + shift[1], b[2] + shift[2], *b[3:]] for b in (boxes[i] for i in group)]
            if not any(_inside(s, boxes[j]) for s in shifted for j in body):
                best = (tuple(shift), shifted)
        if best is None:
            left.append(boxes[group[0]][:6])
            continue
        shift, shifted = best
        for i, b in zip(group, shifted):
            boxes[i] = b
        body += group
        moved.append((shift, len(group)))
    return [n for b in boxes for n in b], moved, left


def close_file(path):
    path = pathlib.Path(path)
    data = json.loads(path.read_text(encoding="utf-8"))
    if not data.get("body"):
        return [], []
    data["body"], moved, left = close(data["body"])
    if moved:
        path.write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")
    return moved, left


if __name__ == "__main__":
    files = [pathlib.Path(p) for p in sys.argv[1:]] or sorted(MODELS.glob("*.json"))
    for path in files:
        moved, left = close_file(path)
        if moved or left:
            print(f"{path.stem}: moved {moved}" + (f"; left {left}" if left else ""))
