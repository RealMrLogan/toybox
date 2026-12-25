"""Draws every picture in the game into app/src/main/assets/art. Needs numpy and Pillow.

sprites.webp holds all the small pictures, trimmed and packed; sprites.txt says where each is:
  name  left  top  width  height  and how far the trimmed part was from its cell's top left.
"""
import pathlib, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE / "art"))
import gear, orcs, people, things, tiles, worldmap

OUT = HERE.parent / "app/src/main/assets/art"
FONT = HERE / "fonts/PixelifySans.ttf"  # only for the name on the first screen
WIDE = 1024

def save(a, name): Image.fromarray(a).save(OUT / f"{name}.webp", lossless=True, quality=100, exact=False)

def pictures():
    for i, (_, skin, heads) in people.FOLK.items():
        for d in people.DIRS:
            yield f"folk/{i}/{d}", heads[d]
            for s in range(3): yield f"hand/{i}/{d}{s}", people.hands(skin, d, s)
    for i, (_, cells) in people.OUTFITS.items(): yield from ((f"body/{i}/{d}{s}", a) for (d, s), a in cells.items())
    for i, (_, cells) in people.HATS.items(): yield from ((f"hat/{i}/{d}", a) for d, a in (cells or {}).items())
    for i, (_, cells) in gear.BACKS.items(): yield from ((f"back/{i}/{d}{f}", a) for (d, f), a in (cells or {}).items())
    for i, (_, _, a) in gear.LANTERNS.items(): yield f"light/{i}", a
    for i, (_, a) in gear.FRIENDS.items():
        if a: yield f"friend/{i}", a
    for i, (_, a) in gear.STEPS.items(): yield f"step/{i}", a
    for k in orcs.KINDS: yield from ((f"orc/{k}/{d}{s}", orcs.orc(k, d, s)) for d in people.DIRS for s in range(3))
    for w in range(8): yield from ((f"warden/{w}/{d}{s}", orcs.warden(w, d, s)) for d in people.DIRS for s in range(3))
    for n, a in things.THINGS.items(): yield n, a
    for n, a in tiles.special().items(): yield n, a
    for n, a in things.FRAMES.items(): yield f"frame/{n}", a
    for i in range(5): yield f"rune{i}", things.rune(i)
    yield "rune_off", things.rune(0, False)
    yield "gate", things.gate(False); yield "gate_open", things.gate(True)
    for w, (low, high) in enumerate(things.deco()):
        yield from ((f"deco/{w}/{i}", a) for i, a in enumerate(low)); yield from ((f"top/{w}/{i}", a) for i, a in enumerate(high))
    yield "logo", worldmap.logo(FONT)

def pack():
    cut = []
    for name, a in pictures():
        ys, xs = np.nonzero(a.a[..., 3]); x, y = xs.min(), ys.min(); cut.append((name, a.a[y:ys.max() + 1, x:xs.max() + 1], x, y))
    x = y = tall = 0; lines = []; placed = []
    for name, a, ox, oy in sorted(cut, key=lambda c: (-c[1].shape[0], c[0])):
        h, w = a.shape[:2]
        if x + w > WIDE: x, y, tall = 0, y + tall + 1, 0
        placed.append((a, x, y)); lines.append(f"{name} {x} {y} {w} {h} {ox} {oy}"); x += w + 1; tall = max(tall, h)
    sheet = np.zeros((y + tall, WIDE, 4), np.uint8)
    for a, x, y in placed: sheet[y:y + a.shape[0], x:x + a.shape[1]] = a
    save(sheet, "sprites"); (OUT / "sprites.txt").write_text("\n".join(sorted(lines)) + "\n"); return f"{len(lines)} sprites, {WIDE} x {len(sheet)}"

def tile_sheet(i): save(tiles.sheet(i), f"tiles-{i}"); return tiles.WORLDS[i]["name"]

def world_map():
    a, who = worldmap.picture(); save(a.a[..., :3], "map"); save(worldmap.tangled(a, who), "map-tangled")
    # Red: which world. Green: at what percent this bit of it is untangled, from its middle outwards.
    y, x = np.mgrid[0:worldmap.H, 0:worldmap.W]; order = np.zeros(who.shape, np.uint8); rough = worldmap.wavy(20, 9) * 26
    for i, (cx, cy) in enumerate(worldmap.SPOTS):
        m = who == i; far = (np.hypot(x - cx, (y - cy) * 1.2) + rough)[m]; order[m] = np.argsort(np.argsort(far)) * 100 // far.size + 1
    save(np.dstack([who.astype(np.uint8), order, order * 0]), "map-who"); return "the map"

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor() as pool:
        jobs = [pool.submit(pack), pool.submit(world_map)] + [pool.submit(tile_sheet, i) for i in range(8)]
        print(*(j.result() for j in jobs), sep="\n")
