"""Models the five tables in Blender and leaves a picture of each, and of the potter's wheel, in a folder.

    python tools/art/places.py <folder> [names...]
"""
import math, pathlib, random, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import bpy
import clay as C
from clay import ball, block, clay, cone, ring, rope

# As in scene/Board.kt: the picture runs this far, in tiles, and a row is ROW tiles high on the screen.
LEFT, RIGHT, BELOW, TALL, ROW = -3.2, 10.8, .5, 8.6, .9
DEEP = ROW / math.sin(math.radians(C.LIFT))  # how deep a tile is on the ground, to look ROW high from this camera
PX = 126
R = random.Random(3)

def far(rows): return (2.5 + rows) * DEEP  # so many rows beyond the top of the board

def table(a, b, ground, edge=None):
    pa, pb = [clay(a, size=1.6, prints=1.6) for _ in range(1)][0], clay(b, size=1.6, prints=1.6)
    for r in range(5):
        for c in range(9): block(pa if (r + c) % 2 else pb, c, (2 - r) * DEEP, -.05 + R.uniform(-.015, .015), .975, DEEP * .985, .2, soft=.07, turn=(0, 0, R.uniform(-.7, .7)))
    block(clay(ground, size=3), 3.8, 6, -.16, 40, 60, .2, soft=.05)
    if edge: block(clay(edge, size=1.4), 4, 0, -.1, 9.5, 5 * DEEP + .7, .2, soft=.12)

def sky(colour, y=far(2.6)): block(clay(colour, size=5, prints=.5), 3.8, y + 1, 5, 40, .4, 30, soft=.1)
def cloud(x, z, k=1.0, colour="#ffffff"):
    m = clay(colour, size=1.4)
    for dx, dz, r in ((0, 0, .5), (-.5, -.1, .36), (.5, -.08, .4), (.15, .25, .36), (-.25, .2, .3)): ball(m, x + dx * k, far(2.5), z + dz * k, r * k, .2, r * k * .8)
def hill(x, w, h, colour, rows=1.6): ball(clay(colour, size=2.4), x, far(rows), 0, w, 1.2, h, wobble=.05)
def tree(x, rows, k, leaf, trunk="#8a5a34"):
    cone(clay(trunk), x, far(rows), 0, .13 * k, .09 * k, .7 * k); m = clay(leaf, size=1.2)
    for dx, dz, r in ((0, 1.1, .48), (-.3, .85, .34), (.3, .88, .36)): ball(m, x + dx * k, far(rows) - .1, dz * k, r * k)
def flower(x, y, colour, k=1.0):
    rope(clay("#3f8f3a"), [(x, y, 0), (x + .02, y, .2 * k), (x, y, .36 * k)], .03 * k); m = clay(colour, size=.6)
    for i in range(6): a = i * 1.047; ball(m, x + .11 * k * math.cos(a), y - .03, .4 * k + .11 * k * math.sin(a), .075 * k, .04, .075 * k, wobble=0)
    ball(clay("#ffd23a", size=.5), x, y - .08, .4 * k, .07 * k, .05, .07 * k, wobble=0)
def stone(x, y, r, colour="#9aa0a8"): ball(clay(colour, size=1.2), x, y, r * .4, r, r * 1.1, r * .75, wobble=.4)
def house(x, y, colour="#d8703c", lid="#8a3a22", k=1.0, window=None):
    """The pot everybody lives in."""
    m = clay(colour, size=1.6); ball(m, x, y, .62 * k, .85 * k, .8 * k, .66 * k, wobble=.05); ring(clay(lid), x, y, 1.2 * k, .52 * k, .12 * k); cone(clay(lid), x, y, 1.24 * k, .5 * k, .1, .34 * k); ball(clay(lid), x, y, 1.62 * k, .13 * k)
    ball(clay("#4a2416", prints=0), x + .1 * k, y - .72 * k, .42 * k, .24 * k, .16 * k, .36 * k, wobble=0); ball(clay(window or "#ffe9a0", glow=1.2 if window else .3, prints=0), x - .42 * k, y - .62 * k, .74 * k, .15 * k, .12, .15 * k, wobble=0)
def pot(x, y, z, k, colour, band):
    ball(clay(colour), x, y, z + .3 * k, .3 * k, .28 * k, .3 * k, wobble=.08); cone(clay(colour), x, y, z + .52 * k, .14 * k, .2 * k, .2 * k); ring(clay(band), x, y, z + .3 * k, .29 * k, .035 * k)

def garden():
    table("#8fce4e", "#a9dc62", "#5fae3e", "#7a4e2c"); sky("#8fd2f4"); cloud(1.2, 4.7); cloud(8.6, 5.2, 1.2); cloud(5.2, 6.2, .8)
    ball(clay("#ffd23a", size=2), 10.0, far(2.55), 5.6, .7, .2, .7); hill(-1, 4, 1.7, "#4f9e48", 2.2); hill(5, 5, 1.2, "#5cae4c", 2.1); hill(10, 4, 1.9, "#4a9a50", 2.2); house(-1.35, far(.62))
    for x, r, k in ((1.2, .9, 1.1), (3.1, 1.3, 1.3), (6.4, 1.1, 1.0), (8.2, .8, 1.25), (10.2, 1.0, 1.4)): tree(x, r, k, R.choice(("#3f9a3c", "#57b244", "#2f8a4a")))
    for i in range(16): flower(R.choice((R.uniform(-.2, 10.6),)), far(R.uniform(.14, .5)), R.choice(("#ff6f9a", "#ffffff", "#ff9a2a", "#b06cf0")), R.uniform(.8, 1.2))
    for i in range(14): x = R.choice((R.uniform(-3, -1.1), R.uniform(9.1, 10.7))); flower(x, R.uniform(-5.8, 5.5), R.choice(("#ff6f9a", "#ffffff", "#ff9a2a", "#b06cf0")))

def rockpools():
    table("#f0d694", "#f8e4ac", "#e6c67e", "#c99c5a"); sky("#a8e0f0"); cloud(2.4, 5.6, 1.1); cloud(7.4, 4.7, .9); s = clay("#2f9fc4", size=2)
    block(s, 4, far(1.9), .05, 40, 4, .5, soft=.2)
    for y, c in ((.95, "#5cc0dc"), (1.3, "#46b2d2"), (1.7, "#2f9fc4")): rope(clay(c, size=2), [(x, far(y) + .3 * (i % 2), .15) for i, x in enumerate([-6 + k * .8 for k in range(26)])], .28)
    rope(clay("#f4fbff"), [(x, far(.72) + .25 * (i % 2), .05) for i, x in enumerate([-6 + k * .7 for k in range(30)])], .1); house(-1.35, far(.5), "#e8785a", "#2f6f8a")
    cone(clay("#f6f0e4"), 9.6, far(1.6), .2, .5, .34, 2.6); [ring(clay("#e04a3a"), 9.6, far(1.6), z, r, .1) for z, r in ((.8, .47), (1.5, .43), (2.2, .38))]; cone(clay("#e04a3a"), 9.6, far(1.6), 3.1, .4, .04, .5); ball(clay("#ffe27a", glow=1), 9.6, far(1.6), 2.95, .3)
    for i in range(12): stone(R.uniform(.2, 10.5), far(R.uniform(.15, .5)), R.uniform(.12, .34), R.choice(("#8a90a0", "#a89a90", "#6f7f90")))
    for i in range(12):
        x, y = R.choice((R.uniform(-3, -1.1), R.uniform(9.1, 10.7))), R.uniform(-5.8, 5.5)
        if i % 3: stone(x, y, R.uniform(.12, .3), "#a89a90")
        else: m = clay("#ff7a5a", size=.6); [rope(m, [(x, y, .06), (x + .24 * math.cos(a), y + .5 * math.sin(a), .05)], .07) for a in [k * 1.257 + i for k in range(5)]]

def kiln():
    table("#c8643c", "#d87a4a", "#8a3c26", "#5a2418"); w = far(1.5); bricks = [clay(c, size=1.2) for c in ("#a8482e", "#b85638", "#964028")]
    for z in range(13):
        for i in range(19): block(R.choice(bricks), -5 + i + .5 * (z % 2), w + .3, .22 + z * .46, .95, .5, .42, soft=.08)
    d = clay("#6a3a2a", size=1.5); f = clay("#ff7a18", glow=2.2, prints=0); y = clay("#ffd23a", glow=2.4, prints=0)
    for x in (4.2,): # the oven
        ball(d, x, w, 1.1, 1.75, .9, 1.9, wobble=.04); ball(f, x, w - .75, .9, 1.05, .3, 1.15, wobble=0); ring(clay("#e8a060"), x, w - .85, .95, 1.1, .16, turn=(90, 0, 0)).scale = (1, 1.12, 1)
        for dx, h in ((-.5, .7), (-.15, 1.15), (.25, .95), (.6, .6)): cone(y, x + dx, w - 1.05, .1, .2, .02, h, turn=(0, dx * 12, 0))
    house(-1.35, far(.5), "#e08a4a", "#5a2418"); b = clay("#7a4a2c", size=1.4)
    for x0 in (.6, 7.6):
        for z in (1.5, 2.9): block(b, x0 + .5, w - .25, z, 2.3, .7, .13, soft=.04); [pot(x0 - .3 + i * .56, w - .3, z + .06, R.uniform(.7, 1.05), R.choice(("#f0c070", "#e8e0d0", "#58a0a8", "#d85a4a")), R.choice(("#ffffff", "#8a3a22", "#2f6f8a"))) for i in range(4)]
    for i in range(12): x = R.choice((R.uniform(-3, -1.1), R.uniform(9.2, 10.7))); stone(x, R.uniform(-5.8, 5.5), R.uniform(.12, .3), "#6a3020")
    for x in (9.9, 9.2, 1.4): pot(x, far(.4), 0, 1.5, "#e8a860", "#a8482e")

def attic():
    table("#4a4478", "#575090", "#2e2850", "#241e42"); sky("#3a3468", far(1.5)); w = far(1.4); p = clay("#4a3a5e", size=1.6)
    for x in range(-5, 14, 2): block(p, x, w + .2, 4, .16, .2, 12, soft=.05)
    block(clay("#8a6a4a"), 5, w, 3.3, 3.2, .3, 3.0, soft=.2); block(clay("#22306e", size=2), 5, w - .14, 3.3, 2.7, .2, 2.5, soft=.1); ball(clay("#fff0b8", glow=.9), 5.5, w - .24, 3.7, .6, .1, .6); block(clay("#8a6a4a"), 5, w - .3, 3.3, .12, .14, 2.6, soft=.03); block(clay("#8a6a4a"), 5, w - .3, 3.3, 2.8, .14, .12, soft=.03)
    for x, z in ((4.1, 4.1), (4.4, 2.8), (6.0, 2.6), (3.95, 3.2)): ball(clay("#fff6d0", glow=1, prints=0), x, w - .26, z, .06, .05, .06, wobble=0)
    for x, z in ((1.4, 4.4), (2.6, 5.2), (8.2, 4.8), (9.6, 4.0), (.2, 5.4)): rope(clay("#b8b0d8", prints=0), [(x, w - .4, z + .2), (x, w - .4, 9)], .015); ball(clay("#ffe08a", glow=.6), x, w - .4, z, .2, .1, .2)
    house(-1.35, far(.5), "#7a5ab0", "#3a2a6a", window="#ffd25a")
    block(clay("#8a4a3a", size=1.4), 1.8, far(.75), .5, 1.7, 1, 1.0, soft=.12); block(clay("#d8a040"), 1.8, far(.75) - .5, .62, .26, .1, .3, soft=.04); block(clay("#a85a44", size=1.4), 1.8, far(.75), 1.05, 1.76, 1.04, .22, soft=.1)
    for i, c in enumerate(("#c85a6a", "#4a8ab0", "#d8b050", "#5aa070")): block(clay(c), 8.3 + (i % 2) * .12, far(.7), .16 + i * .3, 1.3 - .1 * i, .9, .28, soft=.05)
    cone(clay("#c89a4a"), 9.9, far(.8), 0, .34, .1, 1.5); cone(clay("#e8785a"), 9.9, far(.8), 1.3, .6, .3, .6)
    for i in range(8): x = R.choice((R.uniform(-3, -1.2), R.uniform(9.2, 10.7))); m = clay(R.choice(("#c85a6a", "#4a8ab0", "#d8b050"))); block(m, x, R.uniform(-5.5, 5.5), .15, .34, .34, .32, soft=.05, turn=(0, 0, R.uniform(0, 80)))

def wheel():
    table("#e6d8be", "#f2e8d2", "#7fb0a8", "#5a8a84"); sky("#f0c8a0", far(1.5)); w = far(1.35); b = clay("#a8744a", size=1.5)
    for z in (1.5, 3.1, 4.7):
        block(b, 4.6, w - .2, z, 11.5, .8, .15, soft=.05)
        for i in range(14):
            if R.random() < .86: pot(-.7 + i * .8, w - .3, z + .07, R.uniform(.8, 1.35), R.choice(("#e8785a", "#58a0a8", "#f0c070", "#8a6ab0", "#f4efe4", "#6fae5a")), R.choice(("#ffffff", "#8a3a22", "#2f6f8a", "#ffd25a")))
    house(-1.35, far(.5), "#58a0a8", "#e8785a")
    for x, c in ((1.2, "#e8362e"), (2.2, "#ffc61a"), (7.4, "#2f6fe4"), (8.4, "#4db83a")): ball(clay(c, size=1.2), x, far(.5), .3, .42, .5, .36, wobble=.3)
    for x, t in ((9.6, 10), (9.9, 2), (10.2, -8)): cone(clay("#c88a4a"), x, far(.6), .3, .05, .05, 1.3, turn=(0, t, 0)); ball(clay("#b8c4d0"), x + math.sin(math.radians(t)) * 1.4, far(.6), 1.75, .1, .05, .22)
    cone(clay("#e8785a"), 9.9, far(.6), 0, .36, .42, .7)
    for i in range(12): x = R.choice((R.uniform(-3, -1.1), R.uniform(9.2, 10.7))); ball(clay(R.choice(("#e8362e", "#ffc61a", "#2f6fe4", "#f4efe4")), size=.7), x, R.uniform(-5.8, 5.5), .08, R.uniform(.1, .22), wobble=.4)

def disc(out):
    """The wheel's turning head, from straight above; the game flattens it as it turns."""
    C.begin(420, 3.12, 1.56, samples=32); cam = bpy.context.scene.camera; cam.location = (0, 0, 20); cam.rotation_euler = (0, 0, 0); C.lights()
    m = clay("#d8926a", size=1.6, prints=0); block(m, 0, 0, 0, 2.96, 2.96, .3, soft=.3)
    for r in (.35, .7, 1.05, 1.36): ring(clay("#c47a52" if r < 1.3 else "#8a4a30", prints=0), 0, 0, .14, r, .035)
    for k in range(4): a = k * math.pi / 2 + .785; ball(clay("#fff0d0", prints=0), 1.5 * .8 * 1.18 * math.cos(a), 1.5 * .8 * 1.18 * math.sin(a), .16, .09, .09, .05)
    C.shoot(out / "disc.png")

NIGHT = {"attic"}
if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]).resolve(); out.mkdir(parents=True, exist_ok=True); only = sys.argv[2:]
    for make in (garden, rockpools, kiln, attic, wheel):
        name = make.__name__
        if only and name not in only: continue
        C.RNG.seed(name); R.seed(name)
        s = C.begin(round((RIGHT - LEFT) * PX), RIGHT - LEFT, BELOW + 2.5 * ROW, samples=20, high=round(TALL * PX), see_through=False); s.camera.location.x = (LEFT + RIGHT) / 2
        if name in NIGHT: C.sun((-2.6, -3, 4.2), 1.5, 12, (.75, .8, 1)); C.sun((3, 4, 3), .8, 25, (1, .8, .9)); bpy.data.worlds["w"].node_tree.nodes["Background"].inputs[1].default_value = .4
        else: C.lights()
        make(); C.shoot(out / f"{name}.png")
    if not only or "disc" in only: disc(out)
