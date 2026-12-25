"""Models the toys in Blender and leaves a picture of each in a folder: the flocks, the bosses, and everything on the road.

    python tools/art/toys.py <folder> [names...]
"""
import math, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import wood as W
from wood import ball, bare, block, cone, cutout, dowel, ink, paint, ring

PX = 120  # pixels to a unit, as in scene/Art.kt
RED, ORANGE, YELLOW, GREEN, BLUE, PURPLE, PINK, WHITE = "#e0402f", "#f28a24", "#fbc52d", "#4fa64a", "#2f86c9", "#8a5cc0", "#f08aa6", "#fbf4e4"

def wheel(m, hub, x, y, z, r, thick=.08): cone(m, x, y + thick / 2, z, r, r, thick, turn=(90, 0, 0), soft=.02); cone(hub, x, y - thick / 2, z, r * .38, r * .3, .03, turn=(90, 0, 0), soft=.01)

def cart(board, wheels, long=.60, wide=.34):
    b, w, h = paint(board), paint(wheels, along="Y"), paint(WHITE, along="Y"); block(b, 0, 0, .15, long, wide, .07, soft=.03)
    for x in (-1, 1):
        for y in (-1, 1): wheel(w, h, x * long * .33, y * (wide / 2 + .04), .11, .11)

def eye(x, y, z, r=.042):
    ball(paint(WHITE, worn=0), x, y, z, r * 1.5, r * .6, r * 1.5); ball(ink(), x + r * .3, y - r * .5, z, r, r * .5, r); ball(paint("#ffffff", worn=0, glow=.6), x + r * .55, y - r * .95, z + r * .4, r * .3, r * .2, r * .3)

def crown(x, z, k=1.0):
    g = paint("#ffcf30", worn=.3); cone(g, x, 0, z, .11 * k, .125 * k, .07 * k, soft=.01)
    for i in range(6): a = i * math.pi / 3; ball(g, x + .115 * k * math.cos(a), .115 * k * math.sin(a), z + .105 * k, .036 * k)
    ball(paint(RED), x, -.12 * k, z + .035 * k, .03 * k)

# ---- The flocks. Each looks to the right. [c] is its paint, and it says where the crown goes.

def duck(c):
    m = paint(c); cart(BLUE, RED); ball(m, -.02, 0, .42, .31, .21, .22); cone(m, -.24, 0, .46, .10, .02, .22, turn=(0, -48, 0)); ball(m, .17, 0, .72, .175); cone(paint(ORANGE), .30, 0, .70, .085, .05, .15, turn=(0, 96, 0), soft=.04)
    ball(paint(c, worn=.2), -.05, -.17, .44, .17, .07, .12, turn=(0, 14, 0)); eye(.24, -.145, .77); return .17, .87
def chick(c):
    m = paint(c); cart(GREEN, ORANGE); ball(m, 0, 0, .50, .29, .26, .30); cone(paint(ORANGE), .25, 0, .53, .06, .01, .13, turn=(0, 95, 0), soft=.01); r = paint(RED)
    for x, z in ((-.05, .81), (.03, .84), (.10, .81)): ball(r, x, 0, z, .05, .035, .06)
    ball(paint(c, worn=.2), -.08, -.22, .46, .13, .06, .10, turn=(0, 20, 0)); eye(.16, -.215, .61); return .02, .80
def penguin(c):
    m = paint(c); cart(YELLOW, RED); ball(m, 0, 0, .52, .24, .22, .34); ball(paint(WHITE, along="Z"), .08, -.03, .47, .20, .20, .27); ball(m, .03, 0, .82, .17); cone(paint(ORANGE), .16, 0, .81, .055, .01, .13, turn=(0, 95, 0), soft=.01); ball(paint(c), -.05, -.21, .52, .07, .05, .20, turn=(0, 18, 0)); eye(.12, -.14, .87); return .03, .96
def pig(c):
    m = paint(c); cart(PURPLE, YELLOW); ball(m, -.03, 0, .46, .31, .24, .25); ball(m, .20, 0, .60, .19); cone(paint("#e0607e"), .33, 0, .57, .09, .085, .09, turn=(0, 92, 0)); [cone(m, .14, s * .11, .74, .07, .01, .13, turn=(s * -14, 8, 0)) for s in (-1, 1)]; ring(m, -.35, 0, .52, .055, .02, turn=(80, 0, 20)); eye(.26, -.155, .66); return .10, .77
def bunny(c):
    m = paint(c); cart(ORANGE, BLUE); ball(m, -.04, 0, .43, .28, .21, .23); ball(m, .16, 0, .66, .17); p = paint("#f5a3b8")
    for s in (-1, 1): ball(m, .08, s * .08, .93, .055, .05, .19, turn=(0, -12, 0)); ball(p, .095, s * .08 - .035, .93, .03, .025, .13, turn=(0, -12, 0))
    ball(paint(WHITE), -.32, 0, .45, .09); ball(paint("#e0607e"), .33, 0, .67, .03); eye(.23, -.14, .70); return .19, .80
def hedgehog(c):
    m = paint(c); cart(RED, GREEN); ball(m, -.05, 0, .42, .28, .23, .23)
    for i in range(6):
        for j in range(5):
            a, b = math.radians(-62 + i * 29), math.radians(-72 + j * 36); d = (-math.sin(a) * .9 * math.cos(b), math.sin(b), math.cos(a) * math.cos(b)); cone(m, -.07 + d[0] * .24, d[1] * .2, .43 + d[2] * .2, .055, .005, .15, turn=(-math.degrees(math.asin(max(-1, min(1, d[1])))), math.degrees(math.atan2(d[0], d[2])), 0), soft=0, sides=10)
    f = paint("#f3d3a2"); ball(f, .20, 0, .40, .17, .16, .15); cone(f, .30, 0, .38, .08, .03, .11, turn=(0, 95, 0)); ball(ink(), .43, 0, .38, .04); eye(.24, -.14, .46); return .06, .68
def frog(c):
    m = paint(c); cart(YELLOW, PURPLE); ball(m, 0, 0, .42, .30, .25, .22); ball(paint("#e8f0a0"), .09, 0, .36, .24, .22, .16)
    for s in (-1, 1): ball(m, .13, s * .12, .64, .09); eye(.17, s * .12 - .075, .66, .045); ball(m, -.18, s * .22, .30, .14, .07, .10)
    dowel(ink("#7a2434"), [(.32, .1, .47), (.33, -.05, .43), (.22, -.21, .47)], .014); return -.02, .62
def elephant(c):
    m = paint(c); cart(RED, YELLOW); ball(m, -.07, 0, .47, .30, .24, .26); ball(m, .19, 0, .62, .19); dowel(m, [(.33, 0, .60), (.47, 0, .52), (.47, 0, .30), (.58, 0, .27)], .062, taper=.35); [ball(paint(c, along="Z"), .08, s * .17, .64, .15, .04, .18, turn=(0, 0, s * 18)) for s in (-1, 1)]; ball(paint("#f5b3c0"), .09, -.20, .63, .09, .03, .12, turn=(0, 0, -18)); eye(.29, -.145, .69); return .17, .79
def dino(c):
    m = paint(c); cart(ORANGE, BLUE); ball(m, -.06, 0, .42, .29, .21, .21); dowel(m, [(.08, 0, .46), (.22, 0, .56), (.20, 0, .78), (.25, 0, .86)], .095, taper=.2); ball(m, .27, 0, .87, .16, .12, .115); dowel(m, [(-.24, 0, .42), (-.40, 0, .40), (-.50, 0, .52)], .08, taper=.8); p = paint(YELLOW)
    for x, z, k in ((-.26, .58, .8), (-.12, .64, 1), (.02, .64, .9), (.10, .78, .7)): cone(p, x, 0, z - .03, .075 * k, .005, .15 * k, turn=(0, -14, 0), soft=0, sides=4)
    eye(.29, -.11, .92); return .22, .96
def unicorn(c):
    m = paint(c); cart(PURPLE, PINK); ball(m, -.06, 0, .43, .29, .20, .21); dowel(m, [(.08, 0, .48), (.17, 0, .62), (.19, 0, .80)], .12, taper=.2); ball(m, .27, 0, .80, .18, .12, .12, turn=(0, 14, 0)); cone(paint("#ffcf30"), .24, 0, .89, .045, .004, .24, turn=(0, 20, 0), soft=0)
    for i, h in enumerate((RED, ORANGE, YELLOW, GREEN, BLUE)): ball(paint(h), .13 - i * .035, 0, .90 - i * .085, .075, .06, .07)
    dowel(paint(PURPLE), [(-.32, 0, .50), (-.44, 0, .48), (-.46, 0, .30)], .055, taper=.4); eye(.29, -.115, .84); return .10, .93

FLOCKS = {
    "duck": (duck, ("#fbc52d", "#ffd968", "#f6a821")), "chick": (chick, ("#ffe07a", "#fff0b8", "#f7b54a")), "penguin": (penguin, ("#2f4a6d", "#4a6f97", "#51407a")), "pig": (pig, ("#f59ab0", "#f7b9c4", "#e87a98")),
    "bunny": (bunny, ("#fbf4e4", "#cdb3e0", "#b98a5e")), "hedgehog": (hedgehog, ("#8a5a3a", "#a9764a", "#5f4a6a")), "frog": (frog, ("#5fb84a", "#8fd05a", "#2f9f7a")), "elephant": (elephant, ("#7f9fc9", "#a9bcd8", "#9a8fc9")),
    "dino": (dino, ("#3fae8a", "#7fc95a", "#e8743a")), "unicorn": (unicorn, ("#fdf6ee", "#fbd3e0", "#cfe3fb")),
}
def flocks(out):
    for name, (make, colours) in FLOCKS.items():
        for i in range(4): # the last one leads, and wears a crown
            f = f"flock-{name}-{i}"
            if not wanted(f): continue
            W.RNG.seed(f); W.begin(int(PX * 1.3), 1.3, .24); x, z = make(colours[i % 3]); 
            if i == 3: crown(x, z)
            W.pose(turn=-24); W.shoot(out / f"{f}.png")

# ---- Bosses. They look towards the viewer, and are then turned to the left, where the flock is.

def face(x, y, z, k, mood, apart=.30, mouth=True, lid="#caa27a"):
    """Mood 0 is cheeky, 1 is hurt, 2 is out of breath."""
    w, b = paint(WHITE, worn=0), ink()
    for s in (-1, 1):
        cx = x + s * apart * k
        if mood == 1: [dowel(b, [(cx - .11 * k, y - .10 * k, z - .11 * k * t), (cx + .11 * k, y - .10 * k, z + .11 * k * t)], .032 * k) for t in (-1, 1)]; continue
        ball(w, cx, y, z, .19 * k, .10 * k, .21 * k); ball(b, cx - .05 * k, y - .085 * k, z - (.02 if mood == 0 else .08) * k, .095 * k, .05 * k, .11 * k); ball(paint("#ffffff", worn=0, glow=.6), cx - .02 * k, y - .13 * k, z + .04 * k, .03 * k)
        if mood == 0: block(b, cx, y - .09 * k, z + .23 * k, .30 * k, .06 * k, .07 * k, soft=.02, turn=(0, s * -18, 0))
        else: ball(paint(lid), cx, y - .02 * k, z + .10 * k, .20 * k, .115 * k, .14 * k)
    if not mouth: return
    if mood == 0: dowel(b, [(x - .22 * k, y - .06 * k, z - .30 * k), (x, y - .10 * k, z - .44 * k), (x + .26 * k, y - .06 * k, z - .26 * k)], .032 * k)
    elif mood == 1: ball(b, x, y - .03 * k, z - .38 * k, .11 * k, .07 * k, .13 * k)
    else: ball(b, x, y - .03 * k, z - .36 * k, .18 * k, .07 * k, .10 * k); ball(paint(PINK), x + .04 * k, y - .09 * k, z - .46 * k, .09 * k, .05 * k, .13 * k)

def bigcart(board, wheels, w=1.7, d=1.1): 
    block(paint(board, 2), 0, 0, .36, w, d, .16, soft=.06)
    for x in (-1, 1): wheel(paint(wheels, along="Y"), paint(YELLOW), x * w * .34, -d / 2 - .08, .28, .28, .14); wheel(paint(wheels, along="Y"), paint(YELLOW), x * w * .34, d / 2 + .08, .28, .28, .14)

def plate(z, y, m="#fbf4e4"): cone(bare("#8a5a34"), 0, y + .04, z, .47, .47, .08, turn=(90, 0, 0)); cone(paint(m, 2), 0, y - .03, z, .41, .41, .05, turn=(90, 0, 0), soft=.02)

def fox(mood):
    bigcart(GREEN, RED); m = paint("#e8732a", 2); w = paint(WHITE); ball(m, 0, .1, 1.0, .68, .52, .66); dowel(m, [(.5, .3, .7), (1.1, .4, .8), (1.25, .4, 1.5)], .26, taper=.3); ball(w, 1.24, .4, 1.62, .23, .23, .30)
    ball(m, 0, -.05, 1.98, .66, .52, .52); [cone(m, s * .42, .0, 2.30, .24, .02, .56, turn=(0, s * 16, 0), soft=.02) for s in (-1, 1)]; [cone(ink(), s * .42, -.10, 2.34, .13, .02, .36, turn=(0, s * 16, 0), soft=.02) for s in (-1, 1)]
    ball(w, 0, -.36, 1.76, .40, .34, .24); ball(ink(), 0, -.72, 1.86, .10); face(0, -.50, 2.10, .92, mood, mouth=False, lid="#b8521a"); f = 1.62; b = ink()
    if mood == 0: dowel(b, [(-.24, -.62, f + .06), (0, -.70, f - .06), (.26, -.62, f + .1)], .03)
    elif mood == 1: ball(b, 0, -.66, f, .11, .07, .11)
    else: ball(b, 0, -.64, f, .17, .08, .09); ball(paint(PINK), .04, -.72, f - .1, .09, .05, .13)
    plate(.96, -.44)
def guard(mood):
    bigcart("#2c3f6b", YELLOW); r, k, w, g = paint("#c93434", 2, "Z"), paint("#2a2630", 2, "Z"), paint(WHITE, along="Z"), paint("#ffcf30"); cone(paint("#2c3f6b", 2, "Z"), 0, 0, .44, .46, .46, .36); cone(r, 0, 0, .78, .56, .50, .84); [dowel(r, [(s * .52, 0, 1.45), (s * .76, -.1, 1.2), (s * .70, -.2, .85)], .16) for s in (-1, 1)]; [ball(paint("#f3c79a"), s * .70, -.22, .72, .15) for s in (-1, 1)]; [ball(g, s * .56, 0, 1.52, .24, .24, .10) for s in (-1, 1)]
    cone(paint("#f3c79a", along="Z"), 0, 0, 1.62, .46, .46, .66); cone(k, 0, 0, 2.24, .50, .54, .66); cone(g, 0, 0, 2.24, .52, .52, .10); ball(g, 0, -.5, 2.58, .13); ball(paint(RED), 0, 0, 2.98, .15)
    face(0, -.42, 2.04, .78, mood, mouth=False); ball(paint("#e8a07a"), 0, -.50, 1.88, .09); block(w, 0, -.44, 1.56, .56, .16, .26 if mood == 0 else .20, soft=.05); block(ink(), 0, -.45, 1.735 if mood == 0 else 1.71, .44, .12, .05 if mood == 0 else .16, soft=.02); [ball(w, s * .16, -.48, 1.80, .17, .07, .06, turn=(0, s * 14, 0)) for s in (-1, 1)]; plate(1.12, -.56)
def octo(mood):
    bigcart(YELLOW, BLUE); m = paint("#a04fb8", 2); ball(m, 0, 0, 1.72, .80, .66, .82); s2 = paint("#f3a6c8")
    for i in range(7): a = math.radians(180 + i * 30); x, y = math.cos(a), math.sin(a); dowel(m, [(x * .5, y * .4, 1.2), (x * .95, y * .7, .95), (x * 1.0, y * .8, .56), (x * 1.3, y * 1.0, .62)], .19, taper=.45); ball(s2, x * 1.02, y * .84 - .1, .72, .07)
    [ball(s2, x, y, z, .10, .05, .10) for x, y, z in ((-.5, -.3, 2.25), (.45, -.35, 2.28), (.1, -.35, 2.42))]; face(0, -.58, 1.92, 1.0, mood, lid="#7d3a94"); plate(1.08, -.86)
def jack(mood):
    for i, (x, c) in enumerate(((0, "#2f86c9"),)): block(paint(c, 2), 0, 0, .60, 1.5, 1.3, 1.1, soft=.06)
    [block(paint(YELLOW), 0, -.67, z, 1.5, .06, .12, soft=.02) for z in (.12, 1.08)]; [block(paint(YELLOW), s * .69, -.67, .6, .12, .06, 1.08, soft=.02) for s in (-1, 1)]; block(paint(RED, 2), .2, .72, 1.5, 1.5, .1, 1.0, soft=.04, turn=(-22, 0, 0)); dowel(bare("#8a5a34"), [(.76, 0, .7), (1.0, 0, .7), (1.0, 0, .95)], .05); ball(paint(RED), 1.0, 0, 1.02, .12)
    [ring(paint((RED, WHITE)[i % 2]), .03 * (-1) ** i, 0, 1.18 + i * .10, .30, .055) for i in range(6)]; ball(paint("#ffe0bd", 2), 0, -.04, 2.16, .56, .50, .52); ball(paint(RED), 0, -.56, 2.10, .13)
    for s, c in ((-1, PURPLE), (1, GREEN)): dowel(paint(c, 2), [(s * .15, 0, 2.55), (s * .45, 0, 2.95), (s * .95, 0, 2.85), (s * 1.02, 0, 2.45)], .27, taper=.75); ball(paint(YELLOW), s * 1.02, 0, 2.36, .12)
    ring(paint(YELLOW), 0, 0, 2.48, .43, .08); face(0, -.46, 2.28, .84, mood); plate(.60, -.72)
def bear(mood):
    b = paint(RED, 2); [dowel(b, [(-1.0, s * .5, .45), (-.8, s * .5, .12), (.7, s * .5, .10), (1.0, s * .5, .12)], .07) for s in (-1, 1)]; block(paint("#b5723a", 2), 0, 0, .36, 1.6, 1.1, .12); m = paint("#f4f1ea", 2); ball(m, 0, .05, 1.08, .78, .62, .74); [ball(m, s * .72, -.24, 1.05, .22, .24, .40, turn=(0, s * -20, 0)) for s in (-1, 1)]; [ball(m, s * .5, -.52, .58, .27, .30, .22) for s in (-1, 1)]
    [ball(paint("#6fb7d8"), s * .5, -.80, .60, .14, .05, .12) for s in (-1, 1)]; ball(m, 0, -.05, 2.08, .64, .54, .54); [ball(m, s * .48, 0, 2.50, .20, .14, .20) for s in (-1, 1)]; [ball(paint("#f5b3c0"), s * .48, -.11, 2.50, .11, .06, .11) for s in (-1, 1)]; ball(paint(WHITE), 0, -.46, 1.92, .27, .20, .19); ball(ink(), 0, -.66, 2.00, .11, .07, .08)
    ring(paint(BLUE), 0, -.02, 1.64, .48, .13); block(paint(BLUE), .44, -.52, 1.36, .22, .10, .5, soft=.04, turn=(0, -8, 0)); face(0, -.50, 2.22, .80, mood, mouth=False, lid="#cfcac0"); k = ink(); f = 1.80
    if mood == 0: dowel(k, [(-.16, -.64, f + .02), (0, -.67, f - .06), (.18, -.64, f + .05)], .025)
    elif mood == 1: ball(k, 0, -.64, f - .02, .09, .05, .10)
    else: ball(k, 0, -.62, f - .02, .14, .06, .07); ball(paint(PINK), .03, -.68, f - .10, .07, .04, .10)
    plate(1.04, -.60)
def robot(mood):
    bigcart("#c9ccd6", PURPLE); m, d, y = paint("#2fa8a0", 2), paint("#1f6f78", 2), paint(YELLOW); block(m, 0, 0, 1.08, 1.30, .95, 1.10, soft=.08); [cone(d, s * .62, 0, 1.25, .16, .16, .16, turn=(0, s * 90, 0)) for s in (-1, 1)]; [dowel(d, [(s * .78, 0, 1.25), (s * 1.02, -.1, 1.1), (s * 1.0, -.3, .85)], .09) for s in (-1, 1)]; [ring(y, s * 1.0, -.36, .74, .14, .055, turn=(60, 0, 0)) for s in (-1, 1)]
    cone(d, 0, 0, 1.62, .22, .22, .16); block(m, 0, 0, 2.14, 1.16, .84, .80, soft=.10); block(paint("#e9f3f2"), 0, -.42, 2.14, .96, .05, .60, soft=.02); dowel(d, [(0, 0, 2.5), (.02, 0, 2.7), (0, 0, 2.86)], .04); ball(paint(RED, glow=.4), 0, 0, 2.92, .13); [cone(y, s * .57, 0, 2.14, .16, .12, .12, turn=(0, s * 90, 0)) for s in (-1, 1)]; face(0, -.46, 2.24, .80, mood, lid="#1f6f78"); plate(1.10, -.52)
BOSSES = {"fox": fox, "guard": guard, "octo": octo, "jack": jack, "bear": bear, "robot": robot}
def bosses(out):
    for name, make in BOSSES.items():
        for mood in range(3):
            f = f"boss-{name}-{mood}"
            if not wanted(f): continue
            W.RNG.seed(name); W.begin(int(PX * 3.3), 3.3, .66, samples=24, high=int(PX * 3.8)); make(mood); W.pose(turn=-20, lean=(0, 7, -2)[mood]); W.shoot(out / f"{f}.png")

# ---- What is on the road

def small(out, name, span, foot, make, high=None, turn=0, samples=32, lift=None):
    if not wanted(name): return
    W.RNG.seed(name); W.begin(int(PX * span), span, foot, samples=samples, high=int(PX * high) if high else None, lift=lift); make(); W.pose(turn=turn); W.shoot(out / f"{name}.png")

def snapper(open_):
    """A clothes peg that thinks it is a crocodile."""
    m = bare("#c98f4e", "X"); g = paint(GREEN); a = 17 if open_ else 3
    for s in (-1, 1): block(g if s > 0 else m, -.10, 0, .36 + s * (.075 + (.05 if open_ else 0)), .95, .26, .12, soft=.03, turn=(0, s * a, 0))
    ring(paint("#9aa3b0", gloss=.2), .05, 0, .36, .12, .03, turn=(90, 0, 0)); w = paint(WHITE, worn=0)
    for i in range(4): x = -.50 + i * .12; k = (x + .1) * math.tan(math.radians(a)); [cone(w, x, -.12, .36 + s * (.0 + (.05 if open_ else .01) - k * 1), .04, .004, .08, turn=(90 - 90 * s, 0, 0), soft=0, sides=4) for s in (-1, 1)]
    for y in (-1, 1): ball(g, -.12, y * .09, .60 + (.05 if open_ else 0), .085); eye(-.16, y * .09 - .07, .63 + (.05 if open_ else 0), .045)
    for x in (-.25, .15): [ball(g, x, s * .15, .10, .08, .07, .08) for s in (-1, 1)]

def cube(colour, face_, mark):
    block(paint(colour), 0, 0, .39, .78, .78, .78, soft=.05); block(paint(WHITE), 0, -.385, .39, .56, .03, .56, soft=.012); block(paint(WHITE), 0, 0, .775, .56, .56, .03, soft=.012); c = paint(mark)
    if face_ == 0: [ball(c, x, -.41, z, .07, .03, .07) for x, z in ((-.15, .54), (.15, .54), (0, .39), (-.15, .24), (.15, .24))]
    elif face_ == 1: ring(c, 0, -.41, .39, .16, .045, turn=(90, 0, 0))
    else: cutout(c, [(.2 * math.sin(i * math.pi / 5) * (1 if i % 2 == 0 else .48), .2 * math.cos(i * math.pi / 5) * (1 if i % 2 == 0 else .48)) for i in range(10)], 0, -.41, .39, .04, .008)
    ring(c, 0, 0, .79, .15, .04)

def brick(colour, cap):
    """One block of a castle wall, with a tooth on top."""
    m = paint(colour, 2); block(m, 0, 0, .36, .80, .80, .70, soft=.05); block(m, 0, 0, 1.06, .80, .80, .68, soft=.05); block(paint(cap, 2), 0, 0, 1.46, .90, .86, .14, soft=.04); block(paint(colour, 2), 0, 0, 1.70, .52, .52, .36, soft=.05)
    for z in (.36, 1.06): block(bare("#8a5a34"), 0, -.40, z, .34, .03, .22, soft=.01)

def croquet(turn):
    m = paint(RED); o = [ball(m, 0, 0, 0, .60)]; w = paint(WHITE); o += [ring(w, x, 0, 0, r, .05, turn=(0, 90, 0)) for x, r in ((0, .575), (.30, .49), (-.30, .49))]; o += [ball(paint(YELLOW), s * .57, 0, 0, .06, .16, .16) for s in (-1, 1)]; o += [ball(w, 0, math.cos(a) * .58, math.sin(a) * .58, .09) for a in (0, 1.57, 3.14, 4.71)]
    e = W.pose(tip=turn); e.location = (0, 0, .6)

def top(turn):
    [cone(paint(c), 0, 0, z, r0, r1, h, soft=.02) for c, z, r0, r1, h in ((BLUE, .10, .05, .48, .34), (YELLOW, .44, .52, .54, .14), (RED, .58, .52, .16, .24))]; cone(bare(), 0, 0, .80, .06, .05, .34); ball(paint(GREEN), 0, 0, 1.16, .10)
    for i in range(6): a = math.radians(i * 60 + turn); ball(paint(WHITE), .53 * math.cos(a), .53 * math.sin(a), .51, .07, .07, .06)
    W.pose(lean=7)

def mallet(k):
    """[k] is how far it has swung, from 0 straight up to 1 on the road. The hinge is behind the road's edge side of the head."""
    a = 90 - k * 90; h = 1.5; import bpy
    cone(bare("#c98f4e", "Z"), 0, 0, 0, .085, .085, h); cone(paint(RED, 1.5, "Y"), 0, .62, h, .42, .42, 1.24, turn=(90, 0, 0), soft=.05); [cone(paint(YELLOW), 0, y, h, .435, .435, .12, turn=(90, 0, 0), soft=.03) for y in (.50, -.38)]
    e = W.pose(tip=0); e.rotation_euler = (0, math.radians(k * 90 - 2), 0); e.location = (-1.2, 0, .32 * k + .06)
    block(paint(BLUE), -1.25, 0, .14, .5, .7, .28, soft=.05)

def nest(state):
    r = W.RNG
    for i in range(46): a = r.random() * 6.28; k = .50 + r.random() * .12; z = .10 + r.random() * .24; b = a + 1.3 + r.random() * .5; dowel(bare(r.choice(("#c98f4e", "#a86f38", "#e0b070")), "X"), [(k * math.cos(a), k * math.sin(a), z), (k * math.cos((a + b) / 2) * 1.12, k * math.sin((a + b) / 2) * 1.12, z + .05), (k * math.cos(b), k * math.sin(b), z)], .035)
    cone(bare("#8a5a34"), 0, 0, .05, .42, .5, .16)
    if state == 0: ball(paint("#ffcb2a", gloss=.15, worn=.2, glow=.12), 0, 0, .52, .29, .29, .38)
    else:
        g = paint("#ffcb2a", gloss=.15, worn=.2, glow=.12); cone(g, 0, 0, .2, .2, .30, .26, sides=9, soft=.01); ball(paint(YELLOW), 0, 0, .60, .20); cone(paint(ORANGE), 0, -.17, .60, .05, .01, .11, turn=(95, 0, 0), soft=.01); [ball(ink(), s * .08, -.17, .67, .032) for s in (-1, 1)]; ball(g, .02, .02, .82, .17, .17, .08)

def board(colour, back=False):
    """The sign over a lane, seen straight on. Its tab on the left has the mark."""
    m = paint(colour, 2); block(m, 0, 0, .62, 2.1, .14, 1.16, soft=.10)
    if back: [block(bare("#c98f4e", "Z"), x, -.08, .62, .16, .05, 1.0, soft=.02) for x in (-.7, .7)]; ring(paint(WHITE), 0, -.09, .62, .26, .06, turn=(90, 0, 0)); ball(paint(WHITE), 0, -.09, .62, .09)
    else: block(paint(WHITE, 2), .26, -.07, .62, 1.42, .06, .96, soft=.06)
    [ring(paint("#9aa3b0"), s * .8, 0, 1.24, .07, .025, turn=(90, 0, 0)) for s in (-1, 1)]

def house():
    block(paint("#e0554a", 3), 0, 0, 1.0, 2.6, 1.6, 1.9, soft=.06); r = paint("#2f6f9f", 3); [block(r, s * .80, -.1, 2.36, 2.05, 2.1, .16, soft=.05, turn=(0, s * 40, 0)) for s in (-1, 1)]; cutout(paint("#e0554a", 3), [(-1.25, 0), (1.25, 0), (0, 1.08)], 0, -.72, 1.93, .16)
    cutout(paint("#3a2330", 2), [(-.62, 0), (.62, 0), (.62, .8)] + [(.62 * math.cos(a), .8 + .5 * math.sin(a)) for a in [i * math.pi / 14 for i in range(1, 14)]] + [(-.62, .8)], 0, -.82, .06, .06); [block(paint(WHITE), s * .72, -.86, .5, .14, .10, .95, soft=.03) for s in (-1, 1)]
    for i in range(9): a = math.pi * i / 8; ball(paint(WHITE), .74 * math.cos(a), -.86, .98 + .52 * math.sin(a), .11)
    ring(paint(YELLOW), 0, -.84, 2.28, .22, .07, turn=(90, 0, 0)); ball(paint(BLUE), 0, -.82, 2.28, .17, .05, .17); block(paint(WHITE), .75, .2, 3.0, .34, .34, .7, soft=.04)
    dowel(bare(), [(-1.0, 0, 2.2), (-1.0, 0, 3.2), (-1.0, 0, 3.7)], .04); cutout(paint(YELLOW), [(0, 0), (.62, .2), (0, .42)], -.98, 0, 3.26, .06, .015)

def post(): cone(paint(WHITE, along="Z"), 0, 0, 0, .10, .08, .62); ball(paint(RED), 0, 0, .68, .12); cone(paint(RED), 0, 0, 0, .16, .14, .10)

def things(out):
    small(out, "snapper-0", 1.3, .24, lambda: snapper(True), turn=16); small(out, "snapper-1", 1.3, .24, lambda: snapper(False), turn=16)
    for i, (c, f, m) in enumerate(((BLUE, 0, RED), (YELLOW, 1, BLUE), (RED, 2, "#f2a51e"), (GREEN, 0, PURPLE))): small(out, f"cube-{i}", 1.1, .30, lambda: cube(c, f, m), high=1.5)
    for i, (c, k) in enumerate((("#f3ddb4", RED), ("#e6c48e", BLUE))): small(out, f"brick-{i}", 1.3, .30, lambda: brick(c, k), high=2.5)
    for i in range(6): small(out, f"ball-{i}", 1.4, .16, lambda: croquet(i * 15), samples=24)
    for i in range(3): small(out, f"top-{i}", 1.4, .30, lambda: top(i * 20), high=1.6)
    for i in range(5): small(out, f"mallet-{i}", 3.8, .80, lambda: mallet(i / 4), high=3.4, samples=20)
    for i in range(2): small(out, f"nest-{i}", 1.6, .50, lambda: nest(i))
    for n, c, b in (("plus", GREEN, 0), ("minus", RED, 0), ("times", PURPLE, 0), ("divide", ORANGE, 0), ("back", BLUE, 1)): small(out, f"sign-{n}", 2.3, .06, lambda: board(c, b), high=1.45, lift=0)
    small(out, "house", 4.6, .7, house, high=4.4, turn=-14, samples=24); small(out, "post", .5, .16, post, high=1.0)

names = []
def wanted(f): return not names or any(f.startswith(n) for n in names)
if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]).resolve(); out.mkdir(parents=True, exist_ok=True); names = sys.argv[2:]
    flocks(out); bosses(out); things(out)
