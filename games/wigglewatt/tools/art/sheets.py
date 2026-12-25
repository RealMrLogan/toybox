"""Draws every picture in the game and packs them: one sheet that's always loaded, and one for each district. Run it after changing a drawing.

    python tools/art/sheets.py

Next to each sheet is a list: name, left, top, width, height, and how far from its middle to its side in its own units.
"""
import re
from neon import *
import beasts, signs

SKINS = {m[1]: (int(m[2], 16), int(m[3], 16)) for m in re.finditer(r'(\w+)\("\w+", \d+, 0x(\w+), 0x(\w+)', (HERE.parent.parent / "app/src/main/kotlin/io/github/realmrlogan/wigglewatt/play/Skin.kt").read_text())}
GREY = 0xE8E8E8

def across(px, f, rows=64):
    """A tube lying along the sheet. [f] gives brightness and how solid it is, from -1 to 1 across."""
    v = np.linspace(-1, 1, rows); b, a = f(np.abs(v)); im = np.zeros((rows, px, 4), np.uint8); im[..., :3] = (np.clip(b, 0, 1) * 255)[:, None, None]; im[..., 3] = (np.clip(a, 0, 1) * 255)[:, None]
    return Image.fromarray(im, "RGBA")
def soft(x, lo, hi): k = np.clip((x - lo) / (hi - lo), 0, 1); return k * k * (3 - 2 * k)
def glass(v): return (1 - soft(v, .52, .70)) * (.50 + .28 * (1 - soft(v, .30, .52)) + .24 * (1 - soft(v, .10, .30))) , np.maximum((1 - soft(v, .66, .74)), .42 * (1 - soft(v, .70, 1.0)))

def over(kind, px=96, rows=64):
    """What's painted on a tube, once for every two units of its length."""
    y, x = np.mgrid[0:rows, 0:px].astype(float); x = (x + .5) / px; v = (y + .5) / rows * 2 - 1; inside = 1 - soft(np.abs(v), .52, .66)
    d = {"stripe": lambda: np.abs(x - .5) - .24, "twist": lambda: np.abs((x + v * .22 + 1) % .5 - .25) - .115, "beads": lambda: np.hypot((x % .5 - .25) * 4.4, v * 1.35) - .62, "dash": lambda: np.hypot(np.maximum(np.abs(x - .5) - .26, 0) * 4.4, v * 2) - .45}[kind]()
    scale = {"stripe": .02, "twist": .02, "beads": .08, "dash": .08}[kind]; a = (1 - soft(d, -scale, scale)) * inside; b = .74 + .3 * (1 - soft(np.abs(v), .05, .4))
    im = np.zeros((rows, px, 4), np.uint8); im[..., :3] = (np.clip(b, 0, 1) * 255)[..., None]; im[..., 3] = a * 255; return Image.fromarray(im, "RGBA")

def blob(px, power=2.0):
    y, x = np.mgrid[0:px, 0:px]; r = np.hypot(x + .5 - px / 2, y + .5 - px / 2) / (px / 2); a = np.clip(1 - r, 0, 1) ** power; im = np.full((px, px, 4), 255, np.uint8); im[..., 3] = a * 255; return Image.fromarray(im, "RGBA")

def one(px, reach, strokes, w, glow=1.0, **how): return Sheet(px, reach).lit(strokes, w, glow, **how).image()

def common():
    out = {"tube": (across(8, glass), 1), "beam": (across(8, lambda v: (1 - soft(v, .1, .6), (1 - v) ** 1.6)), 1), "blob": (blob(64), 1), "white": (Image.new("RGBA", (8, 8), (255, 255, 255, 255)), 1)}
    for k in ("stripe", "twist", "beads", "dash"): out[k] = over(k), 1
    for n, im in beasts.heads(SKINS).items(): out["head-" + n.lower()] = im, beasts.HEAD_REACH
    s = Sheet(24, 1); s.dot(0, 0, .85, 0x14122B); out["pupil"] = s.image(), 1
    s = Sheet(56, 1); s.dot(0, 0, .52, GREY, .5, .2); s.dot(0, 0, .36, GREY); s.dot(0, 0, .22, WHITE); out["spark"] = s.image(), 1
    s = Sheet(72, 1); s.dot(0, 0, .55, GREY, .5, .2); q = skia.Path(); [(q.lineTo if i else q.moveTo)(np.cos(i * np.pi / 5) * (.62 if i % 2 == 0 else .34), np.sin(i * np.pi / 5) * (.62 if i % 2 == 0 else .34)) for i in range(10)]; q.close(); s.stroke(q, GREY, .18); s.fill(q, GREY); s.dot(0, 0, .26, WHITE); out["big"] = s.image(), 1
    s = Sheet(40, 1); s.fill("M-.7 -.12L.7 -.22L.8 .1L-.6 .2Z", GREY); out["bit"] = s.image(), 1
    out["ring"] = one(160, 1.15, [("O0 0 1", GREY)], .07, .8, back=False), 1.15
    out["cap"] = one(48, 1.3, [("M-.1 -.55L-.1 .55", 0xB9BBD8, .34), ("M.45 -.3L.45 .3", GREY, .24)], .2, .3), 1.3
    out["chevron"] = one(72, 1.2, [("M-.35 -.7L.35 0L-.35 .7", GREY)], .2, .7, back=False), 1.2
    out["magnet"] = one(112, 1.45, [("M-.62 -.75L-.62 .05A0 .05 .62 180 -180L.62 -.75".replace("A0 .05 .62 180 -180", "Q-.62 .72 0 .72Q.62 .72 .62 .05"), RED, .26), ("M-.62 -.75L-.62 -.55", WHITE, .28), ("M.62 -.75L.62 -.55", WHITE, .28)], .26), 1.45
    out["rubber"] = one(112, 1.45, [("M0 -.85Q.45 -.6 .8 -.6Q.8 .45 0 .9Q-.8 .45 -.8 -.6Q-.45 -.6 0 -.85Z", CYAN), ("M-.3 .02L-.05 .3L.36 -.22", WHITE)], .17), 1.45
    out["surge"] = one(112, 1.45, [("M.2 -.95L-.55 .15L-.05 .15L-.25 .95L.55 -.2L.05 -.2Z", YELLOW)], .19), 1.45
    out["crown"] = one(96, 1.3, [("M-.8 .55L-.9 -.45L-.42 -.05L0 -.75L.42 -.05L.9 -.45L.8 .55Z", YELLOW), ("O0 .22 .1", RED)], .16), 1.3
    for i, k in enumerate((1.0, .45)):
        s = Sheet(104, 1.4); w = [(p, c) for p, c in (("M-.05 0C-.1 -.5 -.55 -1.15 -.95 -.85C-1.1 -.5 -.7 -.1 -.05 0Z", LIME), ("M-.05 0C-.35 .1 -.7 .5 -.45 .8C-.2 .85 -.05 .4 -.05 0Z", CYAN))]; m = skia.Matrix(); m.setScale(k, 1)
        both = []
        for p, c in w:
            q = skia.Path(path(p)); q.transform(m); both += [(q, c), (beasts.mirror(q), c)]
        s.lit(both, .11); s.lit([("M0 -.35L0 .5", WHITE, .15), ("M0 -.35L-.2 -.75", WHITE, .06), ("M0 -.35L.2 -.75", WHITE, .06)], .1); out[f"moth-{i}"] = s.image(), 1.4
    s = Sheet(192, 1.25); s.dot(0, 0, 1, 0x3A0A22); s.lit([("O0 0 .95", PINK, .11), ("O0 0 .62", YELLOW, .09), ("M0 -.36L.1 -.12L.36 -.1L.16 .08L.23 .34L0 .19L-.23 .34L-.16 .08L-.36 -.1L-.1 -.12Z", CYAN, .07)], .1); out["bumper"] = s.image(), 1.25
    s = Sheet(96, 1.3); s.dot(0, 0, .95, 0x1A1838); s.lit([("O0 0 .85", WHITE, .13), ("O0 0 .3", RED, .16)], .12); out["hub"] = s.image(), 1.3
    s = Sheet(96, 1.3); s.dot(0, 0, .6, 0x3A0A16); s.lit([("O0 0 .55", RED), ("M-.25 -.25L.25 .25", WHITE, .1), ("M.25 -.25L-.25 .25", WHITE, .1)], .14); out["bolt"] = s.image(), 1.3
    s = Sheet(152, 1.25); r = "M-.9 -.62Q-.9 -.85 -.67 -.85L.67 -.85Q.9 -.85 .9 -.62L.9 .62Q.9 .85 .67 .85L-.67 .85Q-.9 .85 -.9 .62Z"; s.fill(r, 0x3A1C08); s.lit([(r, ORANGE), ("M-.45 -.5L-.45 .5", YELLOW, .08), ("M0 -.5L0 .5", YELLOW, .08), ("M.45 -.5L.45 .5", YELLOW, .08)], .11); out["wagon"] = s.image(), 1.25
    # A train from above, nose to the right: 17 long and 2.4 wide
    s = Sheet(720, 9, 136); hull = "M-8.4 -1.05L6.9 -1.05Q8.5 -.95 8.6 0Q8.5 .95 6.9 1.05L-8.4 1.05Z"; s.fill(hull, 0x0C2340); s.lit([(hull, CYAN), ("M6.6 -.7Q7.6 -.6 7.7 0Q7.6 .6 6.6 .7Z", YELLOW)] + [(f"M{x} -.62L{x + 2.1} -.62L{x + 2.1} .62L{x} .62Z", PINK) for x in (-7.7, -4.9, -2.1, .7, 3.5)], .15); out["train"] = s.image(), 9
    out["lamp"] = one(64, 1.3, [("O0 0 .6", RED)], .3), 1.3
    return out

BOSSES = {"noodle": ["SLURP"], "arcade": ["TILT"], "harbour": ["FIZZ", "FIZZBIG"], "fair": ["WHIRL"], "station": ["EXPRESS"], "tower": ["DIM", "DIMCOPY"]}
def district(name):
    out = {}
    for i, s in enumerate(signs.SIGNS[name]): out[f"sign-{i}-off"] = signs.sign(s, False), 1.16; out[f"sign-{i}-on"] = signs.sign(s, True), 1.16
    for b in BOSSES[name]: out["boss" if b == BOSSES[name][0] else "boss-too"] = beasts.boss(b, False), beasts.BOSS_REACH
    out["boss-dizzy"] = beasts.boss(BOSSES[name][0], True), beasts.BOSS_REACH
    return out

def pack(pictures, name, wide, pad=3):
    """Rows of pictures, the tallest first. The tubes' rows are stretched sideways, so that nothing beside them shows."""
    x = y = tall = 0; places = {}
    for k, (im, reach) in sorted(pictures.items(), key=lambda t: -t[1][0].height):
        if x + im.width > wide: x = 0; y += tall + pad; tall = 0
        places[k] = (x, y); x += im.width + pad; tall = max(tall, im.height)
    high = y + tall; sheet = Image.new("RGBA", (wide, high), (0, 0, 0, 0))
    for k, (im, _) in pictures.items(): sheet.paste(im, places[k])
    save(sheet, name, 92)
    (ASSETS / f"art/{name}.txt").write_text("".join(f"{k} {places[k][0]} {places[k][1]} {im.width} {im.height} {reach}\n" for k, (im, reach) in pictures.items()))
    print(name, sheet.size, (ASSETS / f"art/{name}.webp").stat().st_size // 1024, "KB")

if __name__ == "__main__":
    pack(common(), "common", 1024)
    for d in signs.SIGNS: pack(district(d), d, 1024)
