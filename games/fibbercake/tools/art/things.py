"""The tables, and what lies on them: plates, sweets, knives, eyes and hearts."""
import pathlib, sys
from icing import *

ALL = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/assets/art"
FLAT = np.ones((SIZE, SIZE), np.float32)
full = box(500, 500, 1010, 1010, 0)

def grain(seed, across=900, along=14):
    """Wood: long soft streaks."""
    g = np.random.default_rng(seed); a = g.random((SIZE // 3 + 4, 9)).astype(np.float32); a = ndimage.zoom(a, (SIZE / (SIZE // 3), SIZE / 6), order=3)[:SIZE, :SIZE]; b = g.random((SIZE, 5)).astype(np.float32); b = ndimage.zoom(b, (1, SIZE / 3), order=1)[:SIZE, :SIZE]
    return np.clip(ndimage.gaussian_filter1d(a * .7 + b * .3, 3, axis=1) + (noise(90, seed) - .5) * .25, 0, 1)

def boards(w, tones, tall, seed, up=16, gap=7, rough=.5, worn=0):
    g = np.random.default_rng(seed); y = -g.random() * tall; i = 0
    w.put(full, "#2a1a18", 0, 1)
    while y < SIZE:
        x = -g.random() * 500
        while x < SIZE:
            l = 380 + g.random() * 420; m = box(x + l / 2, y + tall / 2, l - gap, tall - gap, 7); t = tones[int(g.random() * len(tones))]; s = grain(seed * 50 + i)[..., None]; c = rgb(t)[None, None] * (.80 + .32 * s)
            if worn: k = (np.clip((noise(70, seed + i, 4) - (1 - worn)) * 9, 0, 1) * (.4 + .6 * s[..., 0]))[..., None]; c = c * (1 - k) + rgb("#b98d62")[None, None] * (.75 + .4 * s) * k
            w.put(m, np.clip(c, 0, 1), up, 6, rough=rough); w.h += (s[..., 0] - .5) * 1.2 * raster(m); i += 1
            for sx in (x + 26, x + l - 26): w.put(oval(sx, y + tall / 2, 6), "#6b5a50", -3, 4, metal=.4)
            x += l
        y += tall

def lay(w, m, *a, **k):
    """Puts something down flat, so that the wood doesn't show through it."""
    r = raster(m if not isinstance(m, tuple) else m[1]); w.h = w.h * (1 - r) + 16 * r; w.put(m, *a, **k)

def crumbs(w, tones, n, seed, where):
    g = np.random.default_rng(seed)
    for x, y in where(g, n): w.put(oval(x, y, 3 + g.random() * 5, 3 + g.random() * 4, g.random() * 180), tones[int(g.random() * len(tones))], 7, 6, rough=.7)
def edges(g, n):
    """Points near the rim, so that the middle stays calm."""
    out = []
    while len(out) < n:
        x, y = g.random(2) * 1000
        if max(abs(x - 500), abs(y - 500) * 1.5) > 340 and 190 < y < 810 or g.random() < .06: out.append((x, y))
    return out

PLACES = {}
def place(f): PLACES[f.__name__] = f; return f

@place
def cafe(w):
    # Terrazzo: chips of many stones, ground flat.
    g = np.random.default_rng(4); c = np.ones((SIZE, SIZE, 3), np.float32) * rgb("#fbeee2")[None, None] * (.96 + .06 * noise(200, 3)[..., None])
    for i in range(330):
        x, y = g.random(2) * 1000; r = 5 + g.random() ** 2.2 * 24; n = 5 + int(g.random() * 3); a = g.random() * 7; pts = [(x + r * (.6 + g.random() * .5) * math.cos(a + k * 6.283 / n), y + r * (.6 + g.random() * .5) * math.sin(a + k * 6.283 / n)) for k in range(n)]
        t = ["#f3b2b0", "#f7c9a0", "#bfe0cf", "#e9a08f", "#f6dc9c", "#d8c3d8"][int(g.random() * 6)]; m = raster(path(*pts))[..., None]; c = c * (1 - m) + rgb(t)[None, None] * m
    w.put(full, np.clip(c, 0, 1), 10, 1, rough=.3)
    cloth = path((-60, 700), (300, 1060), (-60, 1060)); 
    for q, flip in ((cloth, 0), (moved(cloth, 1000, 1000, 180), 1)):
        chk = ((((XX + YY) // 34) % 2) + (((XX - YY) // 34) % 2)) / 2; col = rgb("#fff8f2")[None, None] * (1 - chk[..., None] * .75) + rgb("#ef6a8a")[None, None] * chk[..., None] * .75; w.put(q, col, 12, 14, rough=.85); w.h += (noise(5, 3, 1) - .5) * 2.5 * raster(q)
    crumbs(w, ["#d99a55", "#f2cf94", "#8a4b2c"], 34, 5, edges)
@place
def toys(w):
    boards(w, ["#9fd8e8", "#aee3d6", "#8fcbe4", "#b9e6ee"], 125, 7, rough=.35)
    for x, y, r, c, a in ((70, 260, 62, "#ffd54a", 10), (930, 740, 66, "#ff8f9f", -14), (900, 240, 34, "#fff8ec", 20), (120, 770, 38, "#ff8f9f", 0), (500, 210, 22, "#ffd54a", 8), (520, 800, 24, "#fff8ec", 30)): lay(w, ("soft", star(x, y, r, .55, turn=a - 90), 4), c, 16, 16, rough=.25)
    for x, y, c, a in ((40, 640, "#ff7f6b", 20), (960, 420, "#8bd66f", -25)): lay(w, box(x, y, 104, 104, 16, a), c, 40, 24, rough=.25); w.put(box(x, y, 70, 70, 10, a), "#fff8ec", 4, 5, rough=.3); w.put(oval(x, y, 20), c, 6, 8)
@place
def shed(w):
    boards(w, ["#a97a50", "#9a6b43", "#b78860", "#8e6340"], 140, 12, rough=.75)
    g = np.random.default_rng(3); crumbs(w, ["#4a3022", "#5d3d2a", "#3b261c"], 150, 8, edges)
    for x, y, a, s in ((60, 250, 30, 1.2), (110, 330, 80, .9), (940, 700, 200, 1.3), (870, 770, 160, 1), (930, 230, -60, .8), (60, 760, -30, .9)): q = moved(smooth((0, 70), (-50, 0), (0, -90), (50, 0)), x, y, a, s); lay(w, q, "#6fb350", 14, 22, to="#4a8a3a", rough=.5); r = math.radians(a - 90); w.groove([(x - 55 * s * math.cos(r), y - 55 * s * math.sin(r)), (x + 70 * s * math.cos(r), y + 70 * s * math.sin(r))], 5, 6, "#2f6328")
    lay(w, rod([(960, 420), (900, 500), (960, 580), (1010, 560)], 13), "#d9bd86", 12, 7, rough=.9)
@place
def beach(w):
    boards(w, ["#eaf6f6", "#d5ecee", "#f4faf6", "#c3e4ea"], 118, 21, rough=.7, worn=.30)
    sand = np.clip((np.hypot((XX - 40) / 1.2, (YY - 800)) * -1 + 230) / 60 + (noise(60, 4) - .5) * 2.4, 0, 1); sand = np.maximum(sand, np.clip((np.hypot((XX - 980) / 1.2, (YY - 200)) * -1 + 200) / 60 + (noise(60, 9) - .5) * 2.4, 0, 1)); w.colour = linear_mix(w.colour, rgb("#f3d9a2")[None, None] * (.86 + .24 * noise(3, 2, 1)[..., None]), sand[..., None]); w.h += sand * 12 + sand * noise(4, 6, 1) * 4; w.shine = np.where(sand > .5, .9, w.shine)
    for x, y, r, c, a in ((90, 740, 62, "#ff9f8f", 20), (930, 250, 54, "#ffc3a8", 200)):
        fan = moved(smooth((-14, 60), (-66, -8), (-40, -56), (0, -68), (40, -56), (66, -8), (14, 60)), x, y, a, r / 60); lay(w, fan, c, 28, 34, rough=.35)
        for k in (-2, -1, 0, 1, 2): q = math.radians(a - 90 + k * 24); w.groove([(x - 46 * math.cos(math.radians(a - 90)), y - 46 * math.sin(math.radians(a - 90))), (x + 56 * math.cos(q), y + 56 * math.sin(q))], 6, 8, "#c4604e")
    lay(w, ("soft", star(180, 800, 60, .42, turn=-70), 7), "#ff8a5b", 24, 20, rough=.7, bump=9, grain=9)
@place
def attic(w):
    boards(w, ["#6a4434", "#5d3a2d", "#74503c", "#533328"], 150, 31, rough=.4)
    def gear(x, y, r, n, c, a=0):
        q = join(oval(x, y, r * .82), *[box(x + r * .86 * math.cos(math.radians(a + i * 360 / n)), y + r * .86 * math.sin(math.radians(a + i * 360 / n)), r * .3, r * .22, 4, a + i * 360 / n) for i in range(n)]); lay(w, minus(q, oval(x, y, r * .22)), c, 16, 12, metal=.75, rough=.32); w.put(minus(oval(x, y, r * .62), oval(x, y, r * .5)), c, 5, 5, metal=.75, rough=.3)
        for i in range(6): w.put(oval(x + r * .36 * math.cos(math.radians(i * 60 + a)), y + r * .36 * math.sin(math.radians(i * 60 + a)), r * .09), "#3a2219", -8, 5)
    gear(40, 270, 120, 14, "#d9a441"); gear(178, 226, 60, 9, "#c77a4a", 14); gear(960, 740, 130, 15, "#c9853a", 5); gear(812, 806, 62, 9, "#e0b868", 10); gear(985, 540, 60, 9, "#c77a4a", 0)
    for x, y in ((90, 700), (900, 260), (60, 620)): w.put(oval(x, y, 15), "#e0b868", 12, 12, metal=.7, rough=.25); w.groove([(x - 9, y - 4), (x + 9, y + 4)], 4, 6, "#5a3a1c")
@place
def camp(w):
    q = np.zeros((SIZE, SIZE, 3), np.float32); tones = ["#3a3f8c", "#2f3478", "#46499c", "#343a86"]; g = np.random.default_rng(6)
    for i in range(8):
        for j in range(8): q[i * 125:i * 125 + 125, j * 125:j * 125 + 125] = rgb(tones[int(g.random() * 4)])
    w.put(full, q * (.9 + .16 * noise(6, 3, 1)[..., None]), 10, 1, rough=.9); puff = np.minimum(np.abs(((XX + 62) % 125) - 62), np.abs(((YY + 62) % 125) - 62)); w.h += 24 * np.sqrt(np.clip(1 - (1 - np.clip(puff / 60, 0, 1)) ** 2, 0, 1)) + (noise(40, 4) - .5) * 8
    for i in range(1, 8):
        for o in (-9, 9): w.stitches([(i * 125 + o, 0), (i * 125 + o, 1000)], "#aab0ee", 3, 12, 10, 1); w.stitches([(0, i * 125 + o), (1000, i * 125 + o)], "#aab0ee", 3, 12, 10, 1)
    for i, j in ((0, 2), (7, 5), (1, 5), (6, 2), (3, 1), (4, 6), (0, 4), (7, 3)): x, y = j and 0 or 0, 0; x, y = i * 125 + 62, j * 125 + 62; w.put(("soft", star(x, y, 38, .5, turn=g.random() * 60), 3), "#ffe08a", 8, 10, rough=.85)

def table(name, px=1500):
    w = Work(); PLACES[name](w); w.h += 40; w.mask[:] = 1; img = photograph(w.h, w.colour, w.shine, w.metal, w.mask, px, 32, light=.72 if name in ("cafe", "beach", "toys") else .9, soft=0) # nothing here lets light in
    from PIL import Image
    k = (np.hypot((np.mgrid[0:px, 0:px][1] / px - .5), (np.mgrid[0:px, 0:px][0] / px - .5) * 1.25)); img = np.clip(img * (1.03 - .42 * np.clip(k - .30, 0, 1))[..., None], 0, 255).astype(np.uint8)
    (ALL / "place").mkdir(parents=True, exist_ok=True); Image.fromarray(img).save(ALL / f"place/{name}.webp", quality=84, method=6)

THINGS = {}
def thing(px): return lambda f: THINGS.setdefault(f.__name__, (f, px)) and f

@thing(900)
def plate(w):
    rim = join(oval(500, 500, 462), *[oval(500 + 456 * math.cos(math.radians(a)), 500 + 456 * math.sin(math.radians(a)), 30) for a in range(0, 360, 8)]); w.put(rim, "#fffaf2", 26, 26, rough=.12); w.put(oval(500, 500, 400), "#fffdf8", -10, 26, rough=.1)
    w.tint(minus(oval(500, 500, 446), oval(500, 500, 438)), "#f09ab0"); w.tint(minus(oval(500, 500, 414), oval(500, 500, 409)), "#f09ab0")
    for a in range(0, 360, 24): w.put(oval(500 + 456 * math.cos(math.radians(a)), 500 + 456 * math.sin(math.radians(a)), 9), "#f09ab0", 4, 6)
@thing(900)
def turntable(w):
    w.put(oval(500, 500, 484), "#c98a3a", 30, 26, metal=.7, rough=.25); w.put(oval(500, 500, 440), "#3f8f86", -8, 14, rough=.2); w.put(minus(oval(500, 500, 330), oval(500, 500, 318)), "#e8b65a", 5, 5, metal=.7, rough=.25)
    for a in range(0, 360, 30): x, y = 500 + 385 * math.cos(math.radians(a)), 500 + 385 * math.sin(math.radians(a)); w.put(star(x, y, 32, turn=a) if a % 90 == 0 else oval(x, y, 13), "#f6cf78", 7, 7, metal=.6, rough=.25)
    for a in range(0, 360, 10): w.put(oval(500 + 462 * math.cos(math.radians(a)), 500 + 462 * math.sin(math.radians(a)), 7), "#ffe2a0", 7, 6, metal=.6)
@thing(120)
def pebble(w):
    w.put(oval(500, 500, 440), "#ff5f8f", 260, 430, rough=.08)
    for i, c in enumerate(("#ffffff", "#5fc8ff", "#ffe14d")): w.tint(both(oval(500, 500, 440), rod([(60, 250 + i * 210), (350, 330 + i * 210), (650, 170 + i * 210), (960, 260 + i * 210)], 80)), c)
@thing(200)
def eye(w): w.put(oval(500, 500, 460), "#fffefa", 330, 450, rough=.06)
@thing(120)
def heart(w): w.put(smooth((500, 900), (180, 620), (80, 380), (200, 170), (380, 150), (500, 290), (620, 150), (800, 170), (920, 380), (820, 620)), "#ff5f86", 200, 230, to="#ef3a6a", rough=.1)

# The knives point to the left: the edge is at the bottom, and the hand is at the right.
KNIVES = {}
def knife(f): KNIVES[f.__name__] = f; return f
steel = dict(metal=.7, rough=.2)
def grip(w, c, d, x=620): w.put(box(x + 170, 500, 350, 92, 44), c, 60, 44, rough=.3); [w.put(oval(x + 80 + i * 90, 500, 14), d, 12, 10, metal=.6, rough=.25) for i in range(3)]
@knife
def cake(w): w.put(join(smooth((20, 520), (110, 440), (300, 420), (640, 430), (640, 560), (300, 590), (100, 580)), *[oval(130 + i * 40, 574 + min(8, i * 2), 21) for i in range(13)]), "#e4ebf2", 26, 40, **steel); grip(w, "#ef6a8a", "#ffe9a8")
@knife
def wood(w): w.put(oval(170, 500, 150, 112), "#d9a05c", 50, 70, to="#b97a3c", rough=.6); w.put(oval(165, 500, 100, 70), "#c58a48", -26, 40, rough=.6); w.put(rod([(300, 500), (960, 500)], 62), "#d9a05c", 40, 30, to="#b97a3c", rough=.6)
@knife
def pizza(w): w.put(oval(220, 500, 200), "#dfe6ee", 26, 14, **steel); w.put(oval(220, 500, 62), "#c9d0da", 26, 30, **steel); w.put(box(440, 500, 420, 46, 20), "#aeb7c4", 40, 22, **steel); grip(w, "#e8504a", "#ffffff")
@knife
def saw(w): w.put(path((20, 470), (640, 420), (640, 580), *[(600 - i * 40, 590 + (i % 2) * 34 - i * .5) for i in range(14)], (30, 560)), "#dfe6ee", 24, 16, **steel); w.put(minus(smooth((620, 400), (900, 360), (980, 480), (900, 640), (640, 620)), smooth((720, 460), (860, 450), (880, 520), (830, 570), (720, 560))), "#d98a3a", 50, 40, rough=.4)
@knife
def sword(w): w.put(smooth((10, 400), (200, 440), (420, 440), (690, 430), (690, 560), (420, 600), (180, 550)), "#e4ebf2", 28, 40, **steel); w.put(box(700, 500, 56, 270, 26), "#f2be3c", 60, 30, metal=.7, rough=.22); w.put(box(840, 500, 240, 84, 34), "#3a2a34", 46, 40, rough=.5); w.put(oval(960, 500, 44), "#ef4d6a", 60, 44, rough=.06)
@knife
def feather(w):
    w.put(smooth((20, 500), (160, 380), (420, 380), (660, 460), (690, 500), (660, 540), (420, 620), (160, 620)), "#2fa58c", 40, 70, to="#1f7f9a", rough=.5); [w.groove([(140 + i * 46, 500), (90 + i * 46, 400 if s < 0 else 600)], 5, 8, "#12605a") for i in range(12) for s in (-1, 1)]
    w.put(oval(200, 500, 110, 84), "#e8b84a", 12, 16, rough=.4); w.put(oval(196, 500, 74, 58), "#2f6fd6", 10, 14, rough=.3); w.put(oval(188, 500, 38, 30), "#1b1f5a", 6, 8); w.put(rod([(300, 500), (980, 500)], 24), "#fff3d6", 26, 14, rough=.4)
@knife
def wand(w): w.put(rod([(260, 500), (960, 500)], 54), "#3f3a8c", 46, 28, rough=.15); [w.put(rod([(420 + i * 130, 474), (450 + i * 130, 526)], 14), "#ffe08a", 8, 6) for i in range(5)]; w.put(("soft", star(190, 500, 200, .5, turn=180), 10), "#ffd54a", 90, 90, rough=.12)
@knife
def comet(w):
    for y, l, c in ((430, 760, "#7ad0ff"), (570, 700, "#b88cff"), (500, 960, "#ffffff")): w.put(smooth((150, y - 74), (l * .6, y - 30), (l, y), (l * .6, y + 30), (150, y + 74)), c, 26, 40, rough=.2)
    w.put(oval(200, 500, 180), "#ffe08a", 120, 170, to="#ff9f4a", rough=.15); [w.put(oval(x, y, r), "#e88a3a", -14, 14) for x, y, r in ((150, 440, 34), (260, 540, 26), (180, 590, 20))]

def small(w, file, px):
    m = np.maximum(w.mask, 0); w.h += 20; w.mask = m; w.h = ndimage.gaussian_filter(w.h, .8); file.parent.mkdir(parents=True, exist_ok=True); w.bake(file, px, 40)

if __name__ == "__main__":
    names = sys.argv[1:]
    for n in PLACES:
        if not names or n in names: table(n); print(n, flush=True)
    for n, (f, px) in THINGS.items():
        if not names or n in names: w = Work(); f(w); small(w, ALL / f"part/{n}.webp", px); print(n, flush=True)
    for n, f in KNIVES.items():
        if not names or "knives" in names or "k-" + n in names: w = Work(); f(w); small(w, ALL / f"knife/{n}.webp", 360); print("knife", n, flush=True)
