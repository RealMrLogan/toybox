"""Packs what Blender rendered into app/src/main/assets/art, and makes the launcher icon and the store's icon. Needs numpy and Pillow.

First render, which takes about an hour:
    python tools/art/stones.py build/art/stones; python tools/art/caves.py build/art/caves; python tools/art/things.py build/art/things
Then:
    python tools/make_art.py build/art [stones|wall|places|rest|icon]
"""
import math, pathlib, sys
import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

GAME = pathlib.Path(__file__).resolve().parent.parent
ART = GAME / "app/src/main/assets/art"; RES = GAME / "app/src/main/res/drawable-nodpi"; STORE = GAME / "fastlane/metadata/android/en-US/images"
NAMES = ["ruby", "amber", "topaz", "emerald", "sapphire", "amethyst", "diamond"]
TURNS, STONE = 24, 144   # scene/Art.kt knows these too
WALL = 160
# In the order of scene/Art.kt's Bit
BITS = ["rock1", "rock2", "rock3", "nugget", "ember", "geode", "prism", "ice1", "ice2", "cart", "beam", "flare", "halo", "ring", "shard", "star", "dust", "pick", "gleam", "earth1", "earth2", "ray"]


def save(im, path, q=90): path.parent.mkdir(parents=True, exist_ok=True); im.save(path, quality=q, method=6, exact=False); print(path.relative_to(GAME), im.size, path.stat().st_size // 1024, "KB")


def graded(im, gain=1.0, vivid=1.0):
    a = np.asarray(im.convert("RGBA")).astype(np.float32); c = a[..., :3]; grey = c.mean(-1, keepdims=True)
    a[..., :3] = ((grey + (c - grey) * vivid) * gain).clip(0, 255); return Image.fromarray(a.astype(np.uint8), "RGBA")


def shaded(im, r, strength, colour=(12, 6, 26), down=.6):
    """A soft dark edge all round and below, to lift it off the wall."""
    a = im.getchannel("A"); s = ImageChops.offset(a, 0, int(r * down)).filter(ImageFilter.GaussianBlur(r)).point(lambda v: min(255, int(v * strength)))
    under = Image.new("RGBA", im.size, colour + (0,)); under.putalpha(s); return Image.alpha_composite(under, im)


def stones(src):
    looks = {"brilliant": (1.22, 1.16), "seaglass": (1.45, 1.05), "gilded": (1.18, 1.1), "starlit": (1.12, 1.15)}
    for cut, (gain, vivid) in looks.items():
        sheet = Image.new("RGBA", (TURNS * STONE, len(NAMES) * STONE))
        for j, n in enumerate(NAMES):
            for k in range(TURNS):
                im = Image.open(src / "stones" / cut / f"{n}-{k:02}.png").convert("RGBA").resize((STONE, STONE), Image.LANCZOS)
                sheet.paste(shaded(graded(im, gain * (1.05 if n == "topaz" else 1), vivid), 3, .85), (k * STONE, j * STONE))
        save(sheet, ART / f"stones/{cut}.webp", 86)


def field(f):
    """A white picture whose alpha is f(x, y), with x and y from -1 to 1."""
    y, x = (np.mgrid[0:WALL, 0:WALL] + .5) / WALL * 2 - 1; a = np.clip(f(x, y), 0, 1) * 255
    return Image.fromarray(np.dstack([np.full_like(a, 255)] * 3 + [a]).astype(np.uint8), "RGBA")


def drawn(paint, soft=0.0):
    im = Image.new("L", (WALL * 4, WALL * 4)); paint(ImageDraw.Draw(im), WALL * 4); a = im.resize((WALL, WALL), Image.LANCZOS)
    glow = a.filter(ImageFilter.GaussianBlur(soft)) if soft else a; a = ImageChops.lighter(a, glow); o = Image.new("RGBA", (WALL, WALL), (255, 255, 255, 0)); o.putalpha(a); return o


def bit(name, src):
    r = lambda x, y: np.hypot(x, y)
    if name == "beam":  # two arrowheads and the light between them
        def arrows(d, s):
            for k in (-1, 1): d.polygon([(s * (.5 + k * p[0]), s * p[1]) for p in ((.47, .5), (.33, .36), (.33, .45), (.20, .45), (.20, .55), (.33, .55), (.33, .64))], fill=255)
        return ImageChops.lighter(drawn(arrows, 4), field(lambda x, y: np.exp(-(y / .10) ** 2) * (1 - np.abs(x)) ** .5 * .75))
    if name == "flare": return field(lambda x, y: (.55 * np.abs(np.cos(4 * np.arctan2(y, x))) ** 6 + .6) * np.clip(1 - r(x, y), 0, 1) ** .9 * 1.2)
    if name == "halo": return field(lambda x, y: np.clip(1 - r(x, y), 0, 1) ** 2.2)
    if name == "ring": return field(lambda x, y: np.exp(-((r(x, y) - .84) / .055) ** 2) + .25 * np.clip(r(x, y), 0, 1) ** 4 * (r(x, y) < .84))
    if name == "gleam": return field(lambda x, y: np.clip(np.exp(-np.abs(x) * 26) * np.clip(1 - np.abs(y), 0, 1) ** 1.6 + np.exp(-np.abs(y) * 26) * np.clip(1 - np.abs(x), 0, 1) ** 1.6 + .8 * np.exp(-(r(x, y) / .13) ** 2), 0, 1))
    if name == "ray": return field(lambda x, y: np.exp(-(y / .22) ** 2) + .35 * np.exp(-(y / .55) ** 2) * (np.abs(y) < .98))
    if name == "dust": return field(lambda x, y: np.clip(1 - r(x, y) ** 1.5, 0, 1) * .55)
    if name == "shard":
        def f(d, s): d.polygon([(s * .5, s * .06), (s * .8, s * .42), (s * .56, s * .94), (s * .22, s * .52)], fill=150); d.polygon([(s * .5, s * .06), (s * .8, s * .42), (s * .5, s * .5)], fill=255); d.polygon([(s * .5, s * .06), (s * .22, s * .52), (s * .5, s * .5)], fill=205)
        return drawn(f)
    if name == "star": return drawn(lambda d, s: d.polygon([(s * (.5 + .47 * (1 if k % 2 == 0 else .5) * math.sin(k * math.pi / 5)), s * (.52 - .47 * (1 if k % 2 == 0 else .5) * math.cos(k * math.pi / 5))) for k in range(10)], fill=255))
    if name == "pick":  # where the mole will come up
        return field(lambda x, y: np.exp(-((np.maximum(np.abs(x), np.abs(y)) - .86) / .05) ** 2) * (np.abs(np.abs(x) - np.abs(y)) < .55))
    im = Image.open(src / "things" / f"{name}.png").convert("RGBA").resize((WALL, WALL), Image.LANCZOS)
    if name.startswith("earth"): return graded(im, 1.0, 1.05)
    if name.startswith("ice"):
        a = np.asarray(graded(im, 1.35, 1.1)).astype(np.float32); a[..., :3] *= (.74, .95, 1.12); return Image.fromarray(a.clip(0, 255).astype(np.uint8), "RGBA")
    gain = {"ember": 1.25, "geode": 1.12, "rock1": 1.05}.get(name, 1.1)
    return shaded(graded(im, gain, 1.1), 3, .9)


def wall(src):
    sheet = Image.new("RGBA", (8 * WALL, -(-len(BITS) // 8) * WALL))
    for k, n in enumerate(BITS): sheet.paste(bit(n, src), (k % 8 * WALL, k // 8 * WALL))
    save(sheet, ART / "wall.webp", 92)


def places(src):
    for f in sorted((src / "caves").glob("*.png")):
        im = Image.open(f).convert("RGB"); im = Image.merge("RGB", graded(im, 1.08, 1.12).split()[:3]); save(im, ART / f"places/{f.stem}.webp", 84)


def rest(src):
    for f in sorted((src / "things").glob("t_*.png")): save(shaded(graded(Image.open(f), 1.1, 1.08), 4, .6), ART / f"treasures/{f.stem[2:]}.webp", 88)
    for f in sorted((src / "things").glob("m_*.png")):
        if f.stem != "m_gem": save(shaded(graded(Image.open(f), 1.05, 1.08), 5, .45), ART / f"mudge/{f.stem[2:]}.webp", 88)
    logo = graded(Image.open(src / "things/logo.png"), 1.12, 1.1); save(shaded(logo.crop(logo.getbbox()), 7, .8), ART / "logo.webp", 90)


def icon(src):
    S = 1024; y, x = (np.mgrid[0:S, 0:S] + .5) / S * 2 - 1; d = np.hypot(x, y - .1)[..., None]; a = np.arctan2(y - .1, x)[..., None]
    c = np.array([255, 176, 60]) * np.clip(1 - d * .95, 0, 1) ** 1.2 + np.array([92, 30, 140]) * np.clip(d * 1.1, 0, 1) + np.array([90, 60, 20]) * (np.cos(a * 12) > 0) * np.clip(1 - d * .7, 0, 1)
    back = Image.fromarray(np.dstack([c.clip(0, 255), np.full((S, S), 255)]).astype(np.uint8), "RGBA")
    m = graded(Image.open(src / "things/m_gem.png"), 1.08, 1.1); m = m.crop(m.getbbox())
    def on(size, top): # the picture without its feet: head, paws and stone
        k = size / m.width; im = m.resize((size, int(m.height * k)), Image.LANCZOS); f = Image.new("RGBA", (S, S)); f.paste(im, ((S - size) // 2, top)); return shaded(f, 16, .7)
    fore = on(500, 180); RES.mkdir(parents=True, exist_ok=True)
    for n, im in (("background", back), ("foreground", fore)): im.resize((432, 432), Image.LANCZOS).save(RES / f"ic_launcher_{n}.webp", quality=92, method=6)
    g = np.asarray(on(500, 180).resize((432, 432), Image.LANCZOS)).astype(np.float32); l = g[..., :3].mean(-1) / 255; mono = np.dstack([np.full((432, 432, 3), 255.0), g[..., 3] * (.35 + .65 * l)]); Image.fromarray(mono.astype(np.uint8), "RGBA").save(RES / "ic_launcher_monochrome.webp", quality=90)
    full = Image.alpha_composite(back, on(760, 70)).convert("RGB").resize((512, 512), Image.LANCZOS); STORE.mkdir(parents=True, exist_ok=True); full.save(STORE / "icon.png")


if __name__ == "__main__":
    src = pathlib.Path(sys.argv[1]); jobs = {"stones": stones, "wall": wall, "places": places, "rest": rest, "icon": icon}
    for j in sys.argv[2:] or jobs: jobs[j](src)
