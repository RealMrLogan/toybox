"""The map of Tanglewick, one island with its eight worlds, and the game's name in letters."""
import pathlib
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from px import Art, dark, light, mix, rgb
from things import K, pic, flat
import tiles

W, H = 400, 225
# Where each world is on the map: its middle, which is also where its sign stands.
SPOTS = [(62, 158), (138, 178), (217, 185), (296, 163), (326, 88), (241, 101), (160, 92), (212, 36)]
GROUND = ["#9ccf62", "#f2d488", "#f7e6bc", "#8f9a5a", "#e4f0fb", "#a48cc8", "#a5857c", "#b9c8f4"]
SEED = np.random.default_rng(11)

def wavy(n, scale):
    g = SEED.random((n + 2, n * 2 + 2)); y, x = np.mgrid[0:H, 0:W] / scale; i, j = y.astype(int), x.astype(int); f, e = y - i, x - j; f = f * f * (3 - 2 * f); e = e * e * (3 - 2 * e)
    i %= n; j %= n * 2
    return (g[i, j] * (1 - e) + g[i, j + 1] * e) * (1 - f) + (g[i + 1, j] * (1 - e) + g[i + 1, j + 1] * e) * f

def tree(c): return pic(["..cc..", ".cccc.", "cccccc", "cccccc", ".cccc.", "..aa.."], colours={**K, "c": c}, shade=.28)
def pine(c): return pic(["..w..", "..c..", ".wcc.", ".ccc.", "wcccc", "..a.."], colours={**K, "c": c, "w": "#ffffff"}, shade=.2)
def peak(c, cap, w=9):
    a = Art(w * 2 + 2, w + 3)
    for y in range(w):
        for x in range(-y, y + 1): a.put(w + x, y + 1, cap if y < w * .38 + (x % 3 == 0) else c if x < 0 else dark(c, .25))
    return a.outline()
def dune(): return flat(["....tttt....", "..ttYYYttt..", ".tYYYYttttt.", "tYYYtttTTTTT"])
def palm(): return pic([".gg.gg..", "gGGgGGg.", "g.gag.g.", "...a....", "..a.....", "..a....."], shade=.1)
def pond(): return flat(["..zzzz..", ".ziiizz.", "zzziiiz.", ".zzzzz.."])
def gem(): return pic(["..c..", ".cWc.", ".cWc.", "ccWcc", "ccccc"])
def volcano():
    a = peak("#5a444c", "#5a444c", 17)
    for y in range(1, 7):
        for x in range(36):
            if a.on(x, y): a.put(x, y, "#ff8a2e" if y > 2 else "#ffe36b")
    for x, y0, y1 in ((17, 6, 14), (14, 7, 11), (21, 8, 16)): a.line(x, y0, x + (x - 17) // 2, y1, "#ff6a2e")
    return a
def cloud(): return flat(["....WWWW....", "..WWWWWWWW..", ".WWWWWWWWWW.", "WWWWWWWWWWWW", ".UUUUUUUUUU."], {**K, "U": "#c8d6f8"})
def keep():
    return pic(["r....r....r", "rr...rr...rr"[:11], "w....w....w", "ww.wwwww.ww", "wwwwwwwwwww", "wwwwxxxwwww", "wwwwxxxwwww"], colours={**K, "w": "#f4f0ff", "r": "#f7c843"})

def picture():
    """The whole map in colour, and which world each pixel belongs to (8 is the sea)."""
    y, x = np.mgrid[0:H, 0:W]; rough = wavy(14, 16) * 24 + wavy(40, 6) * 9
    inland = 1 - np.hypot((x - 197) / 183, (y - 112) / 101) + (rough - 16) / 92
    dist = np.array([np.hypot(x - a + rough * .8 - 12, (y - b) * 1.15 + rough * .6 - 9) for a, b in SPOTS]); who = dist.argmin(0); who[inland < .07] = 8
    img = np.zeros((H, W, 3), np.uint8); img[:] = rgb("#4aa8d0"); img[inland > -.03] = rgb("#6cc4de"); img[inland > .03] = rgb("#a8e4ea")
    wave = np.sin(x * .32 + wavy(12, 20) * 9) + np.sin(y * .9 + x * .05); img[(inland < -.05) & (wave > 1.62)] = rgb("#7acbe2")
    grain = wavy(60, 4)
    for i, c in enumerate(GROUND):
        m = who == i; img[m] = rgb(c); img[m & (grain > .66)] = light(c, .22); img[m & (grain < .3)] = dark(c, .1)
    edge = np.zeros((H, W), bool); edge[1:] |= who[1:] != who[:-1]; edge[:, 1:] |= who[:, 1:] != who[:, :-1]
    for j, i in zip(*np.nonzero(edge & (who < 8))): img[j, i] = dark(img[j, i], .28)
    shore = (who == 8) & np.roll(who < 8, 2, 0); img[shore] = rgb("#c9a06a")
    a = Art(W, H); a.a[..., :3] = img; a.a[..., 3] = 255
    kinds = [[tree("#3f9a45"), tree("#57b050"), tree("#2f8040")], [dune(), dune(), pic(["..G..", "G.g.G", "ggggG", "..g..", "..g.."])], [palm(), palm(), pic(["o...", "oo.o", ".ooo"])], [tree("#5a7a48"), pond(), tree("#6a7a3a")],
             [pine("#4a8a9a"), pine("#5a9aa8"), peak("#7fb6e0", "#ffffff", 8)], [gem(), peak("#6b4d96", "#8a6ab8", 8), peak("#5a3f86", "#8a6ab8", 6)], [peak("#6a5058", "#8a6a68", 6), flat(["..l..", ".lol.", "loYol"]), peak("#5a444c", "#7a5a5a", 7)], [cloud(), cloud(), peak("#9fb0e8", "#ffffff", 9)]]
    put = []
    for i, (cx, cy) in enumerate(SPOTS):
        n = 0
        for _ in range(900):
            px, py = int(cx + SEED.normal(0, 34)), int(cy + SEED.normal(0, 24)); k = kinds[i][SEED.integers(0, 3)]
            box = who[max(0, py - 5):py + 4, max(0, px - 7):px + 7]
            if box.size < 100 or (box != i).any() or (abs(px - cx) < 23 and -20 < py - cy < 17): continue
            if any(abs(px - q[0]) < 11 and abs(py - q[1]) < 7 for q in put): continue
            put.append((px, py, k)); n += 1
            if n > 26: break
    put += [(SPOTS[6][0] - 34, SPOTS[6][1] - 2, volcano()), (SPOTS[7][0] + 32, SPOTS[7][1] + 4, keep())]
    for px, py, k in sorted(put, key=lambda p: p[1]): a.paste(k, px - k.w // 2, py - k.h + 4)
    return a, who

def tangled(img, who):
    """The same land under the orcs' brambles: dusk colours and thorny stems."""
    a = img.a[..., :3].astype(float); grey = a @ np.array([.35, .5, .15]); out = np.stack([grey * .52 + 34, grey * .46 + 26, grey * .56 + 52], -1)
    y, x = np.mgrid[0:H, 0:W]; n, m = wavy(12, 22) * 26, wavy(12, 19) * 26
    stems = (np.abs((x + n * 1.6 + y * .5) % 19 - 9) < 1.1) | (np.abs((y * 1.2 + m * 1.6 - x * .4) % 17 - 8) < 1.0)
    out[stems] = np.array([62, 40, 74]); out[np.roll(stems, -1, 0) & ~stems] = np.array([112, 84, 116])
    out[who == 8] = a[who == 8]; return out.astype(np.uint8)

def logo(font):
    f = ImageFont.truetype(str(font), 64); f.set_variation_by_axes([700]); im = Image.new("L", (460, 90), 0); d = ImageDraw.Draw(im); d.fontmode = "1"; d.text((14, 6), "Tanglewick", 255, f)
    # The font's own pixels are several of ours: find how many, and go down to one each.
    m = np.array(im) > 128; ys, xs = np.nonzero(m); m = m[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    m = np.array(Image.fromarray(m.astype(np.uint8) * 255).resize((m.shape[1] * 40 // m.shape[0], 40), Image.NEAREST)) > 128
    a = Art(m.shape[1] + 16, 62); X, Y = 8, 14
    for j, i in zip(*np.nonzero(m)):
        k = j / m.shape[0]; a.put(X + i, Y + j, "#fff3b0" if k < .28 else "#ffd24a" if k < .52 else "#ff9f34" if k < .78 else "#ee6f3a")
    a.shade(.3).outline(corners=True)
    low = a.copy(); b = Art(a.w, a.h)
    for dy in (3, 2, 1): b.paste(low.copy().tint("#4a2348", 1), 0, dy)
    b.paste(a)
    rng = np.random.default_rng(5); x = 2.0  # a bramble along the foot of the letters
    pts = [(int(i), int(Y + 40 + 2 + np.sin(i * .16) * 2.4)) for i in range(3, a.w - 3)]
    v = Art(a.w, a.h)
    for i, j in pts: v.put(i, j, "#5aa845").put(i, j + 1, "#3f8a3a")
    for i, j in pts[5::11]: v.text(i - 2, j - 4 if rng.random() < .6 else j + 1, [".GG.", "GGgg", ".gg."], K)
    for i, j in pts[12::37]: v.text(i - 1, j - 3, [".p.", "pyp", ".p."], K)
    return b.paste(v.outline())
