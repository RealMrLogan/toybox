"""Draws every picture in the game: birds, cat, tiles, halls, the name and the icon.

    python tools/make_art.py [birds|cat|tiles|places|ui|icon]

Needs skia-python, numpy, scipy and Pillow. What things look like is in tools/art; glaze.py is the clay and the glaze.
"""
import pathlib, sys
from concurrent.futures import ProcessPoolExecutor
sys.path.insert(0, str(pathlib.Path(__file__).parent / "art"))
import birds, cat, places, tiles
from glaze import *

ROOT = pathlib.Path(__file__).resolve().parent.parent
MAIN = ROOT / "app/src/main"
ART = MAIN / "assets/art"
FONT = MAIN / "assets/fonts/Sansita.ttf"

def save(im, name, q=88): p = ART / f"{name}.webp"; p.parent.mkdir(parents=True, exist_ok=True); im.save(p, quality=q, method=6, alpha_quality=92)

def bird(job): name, mood = job; save(birds.draw(name, mood, 200 if mood == "asleep" else 320), f"bird/{name}-{mood}")
def place(job): name, bare = job; save(places.draw(name, bare).convert("RGB"), f"place/{name}{'-bare' if bare else ''}", 80)
def birds_(pool): list(pool.map(bird, [(n, m) for n in birds.BIRDS for m in birds.MOODS]))
def cat_(pool): [save(im, n) for n, im in cat.every()]
def tiles_(pool): [save(im, n) for n, im in tiles.every()]
def places_(pool): list(pool.map(place, [(n, b) for n in places.HALLS for b in (False, True)]))

def letter(c, size):
    f = skia.Font(skia.Typeface.MakeFromFile(str(FONT)), size); return f.getPath(f.textToGlyphs(c)[0])

def ui(pool):
    """The name, a letter to a tile, with a wren on the end of the wall."""
    n = 170; out = Image.new("RGBA", (6 * n + 20, 2 * n + 60)); colours = ["#17328f", "#e8453b", "#1f8a63", "#f2a01e", "#2f86c9", "#8a3fb0", "#e8694a", "#17328f", "#1f8a63", "#c2306a"]
    for i, c in enumerate("Warblewall"):
        s = Slab(n, n, 1, 5.4); s.fill(box(5, 5, n - 10, n - 10, 24), light(colours[i], .12), dark(colours[i], .08)); s.line(box(15, 15, n - 30, n - 30, 17), 3)
        p = letter(c, 146 if c != "W" else 128); b = p.computeTightBounds(); x = n / 2 - b.centerX(); y = 124
        s.fill(moved(p, 0, 0, 0, x, y), "#fff6e2", "#ffe9b8", width=6); t = s.finish(line="#fff3d8", seed=i).rotate((1.6, -1.2, 1.0, -1.8, 1.4, -1)[i % 6], Image.BICUBIC, expand=False)
        out.alpha_composite(t, (10 + (i % 6) * n, 50 + (i // 6) * n) if i < 6 else (10 + (i - 6) * n, 50 + n))
    b = birds.draw("bluetit", "sing", 250); out.alpha_composite(b, (10 + 4 * n + 40, 50 + n - 50)); save(out, "logo", 92)

def icon(pool):
    U = 432; back = Slab(U, U, 1, 7); back.fill(box(-30, -30, U + 60, U + 60), "#17328f", edge=False)
    for k, a in enumerate(range(0, 360, 30)): back.fill(petal(U / 2, U / 2, 330, 62, a), "#2456c4" if k % 2 else "#2f86dc")
    back.fill(disc(U / 2, U / 2, 128), "#ffc93a", gold=True, width=9); back.fill(disc(U / 2, U / 2, 112), "#fff6e2", "#e6f0f4", width=7); back = back.finish(seed=5)
    front = Image.new("RGBA", (U, U)); front.alpha_composite(birds.draw("bluetit", "sing", 224), (82, 106)); front.alpha_composite(dict(tiles.parts())["part/note"].resize((42, 52), Image.LANCZOS), (262, 122))
    res = MAIN / "res/drawable-nodpi"; res.mkdir(parents=True, exist_ok=True)
    back.convert("RGB").save(res / "ic_launcher_background.webp", quality=90, method=6); front.save(res / "ic_launcher_foreground.webp", quality=92, method=6)
    a = np.asarray(front).astype(float); mono = np.zeros_like(a, np.uint8); mono[..., :3] = 255; mono[..., 3] = np.clip(a[..., 3] * (1 - .75 * np.clip((a[..., :3].min(-1) - 150) / 70, 0, 1)), 0, 255); Image.fromarray(mono).save(res / "ic_launcher_monochrome.webp", quality=90, method=6)
    whole = back.convert("RGBA"); whole.alpha_composite(front); store = ROOT / "fastlane/metadata/android/en-US/images"; store.mkdir(parents=True, exist_ok=True)
    whole.crop((72, 72, 360, 360)).resize((512, 512), Image.LANCZOS).convert("RGB").save(store / "icon.png")

if __name__ == "__main__":
    with ProcessPoolExecutor(3) as pool:
        for name, job in {"birds": birds_, "cat": cat_, "tiles": tiles_, "places": places_, "ui": ui, "icon": icon}.items():
            if len(sys.argv) < 2 or name in sys.argv[1:]: job(pool)
