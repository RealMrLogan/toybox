"""The name, as a cake, and the icon: a duck that turns out to be one."""
import pathlib, sys
from icing import *
import cakes
from PIL import Image, ImageFilter
APP = pathlib.Path(__file__).resolve().parents[2]; RES = APP / "app/src/main"
LAYERS = ["#fff6ea", "#f6d58e", "#fff6e4", "#d9304c", "#f6d58e"]
LEAN = (.34, .94)

def cake(top, core, tall, layers, rim=True):
    """Stands a flat picture on layers of sponge. [core]: where the sponge shows; elsewhere its sides are the colour of its edge."""
    w, h = top.size; out = Image.new("RGBA", (w, h)); a = np.asarray(top).astype(np.float32); mask = a[..., 3:] / 255; ij = ndimage.distance_transform_edt(~ndimage.binary_erosion(a[..., 3] > 128, iterations=max(2, round(w * .012))), return_distances=False, return_indices=True)
    side = a[ij[0], ij[1], :3] * .80 # from a little inside, as the rim itself is in the shade
    core = core[..., None]
    for d in range(tall, 0, -1):
        k = d / tall; c = rgb(layers[0] if k < .09 else layers[1 + min(len(layers) - 2, int((k - .09) / .91 * (len(layers) - 1)))]) * 255 * (.97 if d % 3 else .92)
        x = np.dstack([side * (1.1 - .35 * k) * (1 - core) + c * core, mask * 255]).clip(0, 255).astype(np.uint8); s = Image.fromarray(x); out.alpha_composite(s, (max(0, round(LEAN[0] * d)), max(0, round(LEAN[1] * d))))
    out.alpha_composite(top); return out

def text(s, size, x, y, colour_of, gap=0):
    f = skia.Font(skia.Typeface.MakeFromFile(str(RES / "assets/fonts/CherryBombOne.ttf")), size); g = f.textToGlyphs(s); at = x; out = []
    for i, (glyph, adv) in enumerate(zip(g, f.getWidths(g))): out.append((moved(f.getPath(glyph), at, y + (12 if i % 2 else -10), (-3, 2, -1, 3)[i % 4]), colour_of(i))); at += adv + gap
    return out, at - gap - x

def logo():
    tones = ["#f2587f", "#ff9f3f", "#ffcf3a", "#5fc878", "#3fa9e8", "#a070e0"]
    a, wa = text("Fibber", 298, 0, 0, lambda i: tones[i]); b, wb = text("cake", 380, 0, 0, lambda i: "#7a4128")
    letters = [(moved(p, 500 - wa / 2, 430), c) for p, c in a] + [(moved(p, 500 - wb / 2, 740), c) for p, c in b]
    w = Work(); base = join(*[rod(p, 46) for p, _ in letters], *[p for p, _ in letters]); w.put(base, "#fff8ee", 10, 20, rough=.2)
    for i, (p, c) in enumerate(letters): w.put(p, c, 46, 44, rough=.08)
    # Icing runs down the lower word, with sprinkles.
    low = join(*[p for p, _ in letters[6:]]); drip = both(low, smooth((0, 300), (1000, 300), (1000, 600), (860, 590), (820, 640), (770, 596), (690, 590), (640, 660), (580, 600), (500, 590), (450, 640), (400, 594), (320, 590), (280, 650), (220, 596), (0, 600))); w.put(drip, "#ff9ab8", 14, 14, rough=.08)
    g = np.random.default_rng(3); [w.put(both(moved(box(0, 0, 26, 9, 4), x, y, g.random() * 180), low), ("#ffffff", "#ffe14d", "#6fd0ff", "#8be07b")[i % 4], 9, 5, grow=False) for i, (x, y) in enumerate(scatter(drip, 34, 34, 5, 12))]
    m = w.mask > .5; m = ndimage.binary_fill_holes(m); w.mask = m.astype(np.float32); hole = m & (raster(base) < .5); w.colour[hole] = rgb("#fff8ee"); d = ndimage.gaussian_filter(ndimage.distance_transform_edt(m), 2); w.h = w.h + 60 * np.sqrt(np.clip(1 - (1 - np.clip(d / 18, 0, 1)) ** 2, 0, 1)); w.mask = np.clip(ndimage.gaussian_filter(w.mask, 1.2) * 1.4 - .2, 0, 1)
    px = 1200; top = w.bake("/tmp/logo.png", px, 48); core = np.ones((px, px), np.float32); out = cake(top, core, 58, LAYERS)
    sh = Image.new("RGBA", out.size, (60, 20, 25, 0)); sh.putalpha(out.getchannel("A").filter(ImageFilter.GaussianBlur(12)).point(lambda v: int(v * .4))); full = Image.new("RGBA", out.size); full.alpha_composite(sh, (6, 14)); full.alpha_composite(out)
    full.crop(full.getbbox()).resize((1000, round(1000 * (full.getbbox()[3] - full.getbbox()[1]) / (full.getbbox()[2] - full.getbbox()[0]))), Image.LANCZOS).save(RES / "assets/art/logo.webp", quality=90, method=6)

def sliced(name, px, cut, apart, tall, layers):
    """A cake in two pieces, [cut] by a line through two points."""
    w = Work(); cakes.CAKES[name](w); w.finish(); top = w.bake("/tmp/icon.png", px, 64); a = np.asarray(top).copy(); inner = ndimage.binary_erosion(a[..., 3] > 128, iterations=round(px * .016)).astype(np.float32)
    yy, xx = np.mgrid[0:px, 0:px] / px * 1000; (x0, y0), (x1, y1) = cut; s = (xx - x0) * (y1 - y0) - (yy - y0) * (x1 - x0); n = np.array([y1 - y0, -(x1 - x0)]) / math.hypot(x1 - x0, y1 - y0); out = Image.new("RGBA", (round(px * 1.4), round(px * 1.4))); o = round(px * .16)
    parts = [(s > 0, 1), (s <= 0, -1)]; parts.sort(key=lambda p: p[1] * (n[0] * LEAN[0] + n[1] * LEAN[1]))
    for m, k in parts:
        b = a.copy(); b[..., 3] = np.where(m, b[..., 3], 0); big = Image.new("RGBA", out.size); big.alpha_composite(Image.fromarray(b), (o + round(n[0] * k * apart * px / 1000), o + round(n[1] * k * apart * px / 1000)))
        c = np.zeros(out.size[::-1], np.float32); i = np.asarray(Image.fromarray((inner * 255).astype(np.uint8))); ci = Image.new("L", out.size); ci.paste(Image.fromarray(i), (o + round(n[0] * k * apart * px / 1000), o + round(n[1] * k * apart * px / 1000))); c = np.asarray(ci).astype(np.float32) / 255
        piece = cake(big, c, tall, layers); sh = Image.new("RGBA", out.size, (70, 20, 30, 0)); sh.putalpha(piece.getchannel("A").filter(ImageFilter.GaussianBlur(px * .02)).point(lambda v: int(v * .38))); out.alpha_composite(sh, (round(px * .015), round(px * .035))); out.alpha_composite(piece)
    return out.crop(out.getbbox())

def icon():
    duck = sliced("duck", 900, ((0, 700), (1000, 380)), 60, 120, ["#fff6ea", "#f2545b", "#ff9f43", "#ffe05c", "#5ccb72", "#4aa8f0", "#9a6be0"])
    n = 1024; yy, xx = np.mgrid[0:n, 0:n]; r = np.clip(np.hypot(xx - n * .42, yy - n * .36) / (n * .85), 0, 1)[..., None]; back = rgb("#ff9ab8") * (1 - r) + rgb("#ee4f7e") * r; rays = (np.sin(np.arctan2(yy - n / 2, xx - n / 2) * 12) > 0)[..., None]; back = np.clip(back + rays * .035, 0, 1); back = Image.fromarray((back * 255).astype(np.uint8)).convert("RGBA")
    def placed(size, span): k = size * span / max(duck.size); d = duck.resize((round(duck.width * k), round(duck.height * k)), Image.LANCZOS); im = Image.new("RGBA", (size, size)); im.alpha_composite(d, ((size - d.width) // 2, (size - d.height) // 2)); return im
    f = APP / "fastlane/metadata/android/en-US/images"; f.mkdir(parents=True, exist_ok=True); full = back.copy(); full.alpha_composite(placed(1024, .90)); full.convert("RGB").resize((512, 512), Image.LANCZOS).save(f / "icon.png")
    d = RES / "res/drawable-nodpi"; d.mkdir(parents=True, exist_ok=True); back.convert("RGB").resize((432, 432), Image.LANCZOS).save(d / "ic_launcher_background.webp", quality=90); fg = placed(432, .62); fg.save(d / "ic_launcher_foreground.webp", quality=92)
    mono = Image.new("RGBA", fg.size, (255, 255, 255, 0)); g = np.asarray(fg.convert("L")).astype(np.float32); al = np.asarray(fg.getchannel("A")).astype(np.float32); mono.putalpha(Image.fromarray((al * np.clip(.45 + g / 255 * .6, 0, 1)).astype(np.uint8))); mono.save(d / "ic_launcher_monochrome.webp", quality=90)

if __name__ == "__main__":
    for n in sys.argv[1:] or ("logo", "icon"): {"logo": logo, "icon": icon}[n](); print(n)
