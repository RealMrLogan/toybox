"""Models everybody in Blender and leaves pictures of them in a folder.

    python tools/art/folk.py <folder> [names...]
"""
import math, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import bpy
import clay as C
from clay import ball, block, clay, cone, cut, eyes, mouth, ring, rope

SIZE, SPAN, FOOT = 240, 1.5, .3       # one tile of clay or one Crumble
BIG, BIG_SPAN, BIG_FOOT = 560, 4.2, .6   # a boss
RED, YELLOW, BLUE, WHITE = "#e8362e", "#ffc61a", "#2f6fe4", "#f4efe4"
ORANGE, PURPLE, GREEN, PINK, CREAM, SKY = "#ff8420", "#8a3fd0", "#4db83a", "#ff85ac", "#ffe58a", "#83c8f5"

# ---- The player's clay. Each is drawn in these takes; "a" and "b" are what it does.
TAKES = ["0", "1", "blink", "a", "b"]

def limbs(m, w=.2, r=.1):
    for s in (-1, 1): ball(m, s * w, -.06, .06, r, r * 1.25, r * .7)

def pot_mouth(m, x, y, z, r, open_=1.0):
    """The round lip of a pinch pot, pointing at the enemy."""
    ring(m, x, y, z, r * open_, r * .36, turn=(90, 0, 0)); ball(clay("#4a0f14", prints=0), x, y + .03, z, r * open_ * .95, .05, r * open_ * .95, wobble=0)

def flick(t):
    m = clay(RED); limbs(m)
    ball(m, 0, .02, .4, .36, .34, .35); tip = -.1 if t == "b" else 0
    cone(m, 0, -.22 - tip * .3, .32, .19, .16, .2 + (.1 if t == "b" else -.04 if t == "a" else 0), turn=(90, 0, 0)); pot_mouth(m, 0, -.44 + (-.08 if t == "b" else .05 if t == "a" else 0), .32, .15, 1.15 if t == "b" else .8 if t == "a" else 1)
    eyes(m, 0, -.21, .62, .115, .13, t == "blink", cross=.4 if t in "ab" else 0); rope(m, [(0, .05, .72), (.02, .08, .86), (.12, .06, .92)], .05, True)
    C.pose(42, 1.08 if t == "a" else .96 if t == "b" else 1, .92 if t == "a" else 1.03 if t == "b" else 1)

def triplet(t):
    m = clay("#c91830"); d = clay("#ff6a4a"); limbs(m, .26, .12)
    ball(m, 0, .04, .46, .44, .38, .44); k = -.07 if t == "b" else .04 if t == "a" else 0
    for x, z in ((-.2, .24), (.2, .24), (0, .5)): cone(m, x, -.24, z, .13, .12, .16, turn=(90, 0, 0)); pot_mouth(d, x, -.42 + k, z, .1, 1.15 if t == "b" else 1)
    eyes(m, 0, -.2, .78, .12, .15, t == "blink", cross=.7)
    for x, z in ((-.16, .88), (0, .94), (.16, .88)): cone(d, x, .05, z - .06, .07, .02, .17, turn=(0, x * 90, 0))
    C.pose(42, 1.06 if t == "a" else .97 if t == "b" else 1, .94 if t == "a" else 1.03 if t == "b" else 1)

def balls(m, spots, up=0.0):
    for x, y, z, r in spots: ball(m, x, y, z + up, r, wobble=.2)

def dollop(t):
    """A small bowl, heaped with fresh clay."""
    m = clay(YELLOW); d = clay("#ffe27a"); up = {"a": -.05, "b": .09}.get(t, 0); limbs(m, .17, .09)
    ball(m, 0, 0, .3, .34, .32, .27); ring(m, 0, 0, .5, .28, .06); balls(d, ((-.14, -.06, .57, .13), (.13, -.08, .57, .13), (0, .1, .6, .13), (0, -.02, .7, .13)), up)
    eyes(m, 0, -.27, .37, .1, .125, t == "blink"); mouth("open" if t == "b" else "smile", 0, -.33, .2, .08)
    C.pose(26, 1.1 if t == "a" else .95 if t == "b" else 1, .9 if t == "a" else 1.06 if t == "b" else 1)

def honeypot(t):
    m = clay("#f2a80c"); d = clay("#ffe27a"); up = {"a": -.05, "b": .08}.get(t, 0)
    ball(m, 0, 0, .34, .44, .41, .34); ring(m, 0, 0, .62, .35, .075)
    for s in (-1, 1): ring(m, s * .46, 0, .4, .11, .05, turn=(90, 0, 0))
    balls(d, ((-.22, -.1, .7, .15), (.2, -.12, .7, .15), (0, -.2, .7, .14), (-.12, .12, .72, .15), (.15, .1, .72, .15), (-.09, -.05, .86, .14), (.1, -.03, .87, .14), (0, 0, 1.0, .12)), up)
    eyes(m, 0, -.36, .43, .115, .14, t == "blink"); mouth("open" if t == "b" else "smile", 0, -.42, .23, .1)
    C.pose(24, 1.06 if t == "a" else .97 if t == "b" else 1, .93 if t == "a" else 1.03 if t == "b" else 1, big=.95)

def slab(t):
    m = clay(BLUE); o = block(m, 0, 0, .43, .72, .42, .84, soft=.17)
    if t in ("worn", "torn"): cut(o, .4, -.1, .84, .24)
    if t == "torn": cut(o, -.36, -.12, .62, .17); cut(o, .42, -.15, .3, .16)
    limbs(m, .24, .1); eyes(m, -.04, -.2, .55, .11, .14, t == "blink", sleepy=.5 if t in "01" else 0); mouth("flat" if t in ("0", "1", "blink") else "shut", -.04, -.24, .32, .1)
    C.pose(24)

def castle(t):
    m = clay("#1f4fc0"); d = clay("#4f8cf4"); o = block(m, 0, 0, .42, .84, .5, .82, soft=.1)
    for x in (-.32, 0, .32): block(d, x, 0, .9, .2, .46, .2, soft=.05)
    if t in ("worn", "torn"): cut(o, .44, -.15, .7, .22)
    if t == "torn": cut(o, -.42, -.15, .5, .2); cut(o, .3, -.25, .2, .16)
    block(d, 0, -.25, .1, .9, .1, .16, soft=.05); eyes(m, 0, -.24, .62, .12, .16, t == "blink", cross=.5); mouth("flat" if t not in ("worn", "torn") else "shut", 0, -.28, .36, .12); C.pose(20)

def marble(t):
    m = clay(WHITE, marble="#c9d4e6"); ball(m, 0, 0, .33, .33, wobble=.03); eyes(m, 0, -.27, .4, .1, .125, t == "blink", cross=.6 if t in "ab" else 0); mouth("smile" if t not in "ab" else "flat", 0, -.32, .23, .07); C.pose(38, lean=-8 if t == "a" else 10 if t == "b" else 0)

def boulder(t):
    m = clay("#e6e2da", marble="#8fa0b8", size=1.4); ball(m, 0, 0, .46, .47, wobble=.05); eyes(m, 0, -.38, .56, .125, .16, t == "blink", cross=1); mouth("teeth", 0, -.42, .3, .13); C.pose(36, lean=-7 if t == "a" else 9 if t == "b" else 0)

def popper(t):
    m = clay(ORANGE); d = clay("#ffb04a"); limbs(m, .24, .11)
    ball(m, 0, 0, .3, .37, .35, .3); cone(m, 0, .02, .4, .27, .3, .24, turn=(-12, 0, 0)); ring(d, 0, -.03, .66, .27, .07, turn=(-12, 0, 0)); ball(clay("#5a2408", prints=0), 0, -.03, .63, .25, .25, .03, wobble=0)
    if t != "b": ball(d, 0, -.03, .7 if t != "a" else .62, .2)
    eyes(m, 0, -.31, .4, .1, .125, t == "blink", look=(0, .3)); mouth("open" if t == "b" else "smile", 0, -.35, .21, .075)
    C.pose(36, 1.1 if t == "a" else .95 if t == "b" else 1, .88 if t == "a" else 1.08 if t == "b" else 1)

def thumper(t):
    m = clay(PURPLE); d = clay("#b46cf0"); limbs(m, .26, .13); o = ball(m, 0, .04, .46, .4, .34, .42)
    if t in ("worn", "torn"): cut(o, -.34, -.1, .72, .2)
    if t == "torn": cut(o, .36, -.1, .3, .16)
    r, l = {"a": (.1, -.3), "b": (-.5, -.05)}.get(t, (-.3, -.3))
    rope(m, [(.32, -.02, .46), (.42, r * .5, .44), (.36, r, .42)], .08); ball(d, .3, r - .06, .42, .19, .18, .18); ball(d, .18, r - .16, .5, .07)
    rope(m, [(-.32, -.02, .46), (-.44, l * .5, .42), (-.34, l, .4)], .08); ball(d, -.3, l - .05, .4, .18)
    eyes(m, 0, -.25, .66, .115, .14, t == "blink", cross=.9); mouth("teeth" if t == "b" else "flat", 0, -.31, .44, .09); C.pose(46)

def gloop(t):
    m = clay(GREEN, rough=.2); d = clay("#7ddc4a", rough=.2)
    ball(d, 0, 0, .05, .52, .48, .07); ball(m, 0, 0, .22, .36, .34, .24); ball(m, 0, .02, .46, .27, .25, .22); k = .05 if t == "b" else 0
    for x, y, z in ((-.3, -.18, .2), (.28, -.2, .16), (.1, -.33, .13), (-.12, -.33, .1)): rope(d, [(x * .7, y * .8, z + .16), (x, y, z), (x * 1.1, y * 1.12, .04)], .06)
    rope(m, [(0, .02, .6), (-.03, .02, .76 + k), (-.14, .02, .8 + k)], .07, True); ball(d, -.15, .02, .79 + k, .06)
    eyes(m, 0, -.2, .5, .115, .14, t == "blink", sleepy=.35); mouth("open" if t in "ab" else "smile", 0, -.3, .3, .1); C.pose(34, 1.06 if t == "a" else 1, .94 if t == "a" else 1.03 if t == "b" else 1)

def cuddle(t):
    m = clay(PINK); d = clay("#ff4f86"); limbs(m, .2, .11); ball(m, 0, 0, .4, .35, .32, .36); w = {"a": .36, "b": .5}.get(t, .42); h = {"a": .34, "b": .7}.get(t, .5)
    for s in (-1, 1): rope(m, [(s * .28, -.05, .42), (s * .4, -.14, .4), (s * w, -.22, h)], .085); ball(m, s * .17, .02, .76, .11, .07, .13)
    for s in (-1, 1): ball(d, s * .07, -.33, .3, .09, .04, .09, turn=(0, 0, 0), wobble=0)
    cone(d, 0, -.33, .15, .01, .125, .13).scale = (1, .3, 1)
    eyes(m, 0, -.26, .52, .1, .13, t == "blink"); mouth("smile", 0, -.33, .41, .05); C.pose(24, 1 if t != "b" else 1.04)

def lantern(t):
    m = clay(CREAM); f = clay("#fff2a0", glow=2.2 if t == "b" else 1.4, prints=0); d = clay("#d99a2a"); cone(d, 0, 0, 0, .3, .26, .12); ball(f, 0, 0, .4, .29, .28, .3)
    for a in range(0, 360, 60): x, y = .3 * math.sin(math.radians(a + 30)), -.3 * math.cos(math.radians(a + 30)); rope(m, [(x * .9, y * .9, .1), (x * 1.08, y * 1.08, .4), (x * .8, y * .8, .7)], .042)
    cone(d, 0, 0, .66, .27, .1, .16); ring(d, 0, 0, .9, .09, .035, turn=(90, 0, 0)); eyes(m, 0, -.27, .47, .095, .12, t == "blink"); mouth("smile", 0, -.3, .3, .07); C.pose(16, 1, 1.03 if t == "b" else .97 if t == "a" else 1)

def puff(t):
    m = clay(SKY); d = clay("#d8f0ff"); k = {"a": 1.14, "b": .92}.get(t, 1)
    for x, y, z, r in ((0, 0, .36, .33 * k), (-.28, .05, .26, .22), (.28, .05, .26, .22), (-.16, .08, .56, .22), (.16, .08, .58, .21), (0, .12, .7, .18)): ball(m if z < .6 else d, x, y, z, r)
    limbs(d, .2, .1); c = clay("#ff9ab0"); out = .06 if t == "b" else 0
    for s in (-1, 1): ball(c, s * .24, -.26, .3, .075, .05, .06, wobble=0)
    ring(m, 0, -.36 * k - out, .28, .07 if t == "b" else .04, .035, turn=(90, 0, 0)); ball(clay("#1a3a5a", prints=0), 0, -.34 * k - out, .28, .06 if t == "b" else .03, .03, .06 if t == "b" else .03, wobble=0)
    eyes(m, 0, -.27, .5, .1, .125, t in ("blink", "a"), cross=.3 if t == "b" else 0); C.pose(38)

PIECES = [flick, dollop, slab, marble, triplet, honeypot, castle, boulder, popper, thumper, gloop, cuddle, lantern, puff]
WORN = {"slab", "castle", "thumper"}

# ---- The Crumbles: four steps, "w0" to "w3", and two bites
STEPS = ["w0", "w1", "w2", "w3", "b0", "b1"]
def gait(t): return {"w0": (1, 0), "w1": (0, 1), "w2": (-1, 0), "w3": (0, 1), "b0": (0, 0), "b1": (0, 0)}[t]

def body(m, t, r=.3, tall=.34, z=.42, legs=True, arms=True, wide=1.0):
    s, up = gait(t)
    if legs:
        for k in (-1, 1): cone(m, k * .14 * wide, 0, .12, .085, .1, .22); ball(m, k * .14 * wide, -.05 - .15 * s * k, .06 + .03 * (up if k > 0 else 0), .11, .14, .075)
    ball(m, 0, 0, z, r * wide, r * .92, tall, wobble=.35)
    if arms:
        for k in (-1, 1): h = .46 if t != "b1" else .56; rope(m, [(k * r * wide * .85, 0, .48), (k * (r * wide + .1), -.12, .42), (k * (r * wide + .02), -.28 - .1 * s * k * -1, h)], .055); ball(m, k * (r * wide + .02), -.3 + .1 * s * k, h, .075)
    return up

DUST = "#cdb698"
def crumb(t):
    m = clay(DUST, dry=.9); up = body(m, t); ball(m, -.16, .02, .74, .1); ball(m, .1, .04, .78, .12)
    eyes(m, 0, -.23, .58, .1, .12, cross=.5, pupil=.42); mouth("teeth" if t != "b0" else "shut", 0, -.27, .36, .13); C.pose(-42, up=.03 * up, lean=-4 if t == "b1" else 0)

def thimble(t):
    m = clay(DUST, dry=.9); up = body(m, t); g = clay("#9fb2c4", rough=.25, prints=0); g.node_tree.nodes["Principled BSDF"].inputs["Metallic"].default_value = .55
    eyes(m, 0, -.24, .54, .1, .12, cross=.6, pupil=.42); mouth("teeth" if t != "b0" else "shut", 0, -.27, .34, .13)
    cone(g, 0, 0, .62, .31, .22, .42, turn=(6, 0, 0), soft=.08); ring(g, 0, 0, .64, .31, .045, turn=(6, 0, 0))
    for r, z in ((.28, .76), (.26, .86), (.245, .95)):
        for i in range(14): a = i * .449 + z * 3; ball(clay("#64788c", prints=0), r * math.cos(a), r * math.sin(a), z, .024, wobble=0)
    C.pose(-42, up=.03 * up, lean=-4 if t == "b1" else 0)

def scuttle(t):
    m = clay("#b8744a", dry=.7); d = clay("#7a4428", dry=.5); s, up = gait(t)
    for k in (-1, 1):
        for i, y in enumerate((-.2, 0, .2)): f = s * (.08 if (i + (k > 0)) % 2 else -.08); rope(d, [(k * .18, y, .22), (k * .36, y + f * .5, .28), (k * .42, y + f, .02)], .04)
    ball(m, 0, .02, .27, .29, .34, .2, wobble=.25); ball(d, 0, .12, .38, .2, .2, .12); eyes(m, 0, -.26, .36, .1, .11, cross=.5, pupil=.42); mouth("teeth" if t != "b0" else "shut", 0, -.33, .2, .1); C.pose(-48, up=.02 * up)

def button(t):
    crumb_like = clay("#bfae9a", dry=.9); up = body(crumb_like, t, arms=False); eyes(crumb_like, 0, -.22, .66, .1, .12, cross=.6, pupil=.42); ball(crumb_like, 0, .02, .76, .13)
    b = clay("#2aa79a", rough=.25); k = clay("#0d5a55", prints=0); y = -.46 if t != "b1" else -.54
    o = cone(b, 0, y, .4, .37, .37, .09, turn=(90, 0, 0), soft=.03); ring(b, 0, y - .09, .4, .32, .045, turn=(90, 0, 0))
    for sx in (-1, 1):
        for sz in (-1, 1): ball(k, sx * .09, y - .085, .4 + sz * .09, .05, .02, .05, wobble=0)
    rope(clay("#f6e2b0", prints=0), [(-.09, y - .1, .31), (.09, y - .1, .49)], .025); rope(clay("#f6e2b0", prints=0), [(.09, y - .1, .31), (-.09, y - .1, .49)], .025)
    for s in (-1, 1): ball(crumb_like, s * .37, y + .02, .42, .075)
    C.pose(-40, up=.03 * up)

def spring(t):
    m = clay("#c8a0b8", dry=.8); g = clay("#8a94a4", rough=.25, prints=0); g.node_tree.nodes["Principled BSDF"].inputs["Metallic"].default_value = .6; tall = {"w0": .42, "w1": .34, "w2": .26, "w3": .34}.get(t, .32); n = 44
    rope(g, [(.17 * math.cos(i / n * 25), .17 * math.sin(i / n * 25), .04 + tall * i / n) for i in range(n + 1)], .032); ball(m, 0, 0, .04, .2, .2, .05); ball(m, 0, 0, tall + .28, .28, .26, .27, wobble=.3)
    for k in (-1, 1): rope(m, [(k * .25, 0, tall + .3), (k * .38, -.1, tall + (.42 if t in ("w0", "b1") else .22))], .05); cone(m, k * .13, .02, tall + .48, .06, .02, .16, turn=(0, k * 20, 0))
    eyes(m, 0, -.21, tall + .36, .1, .115, cross=.4, pupil=.42); mouth("teeth" if t != "b0" else "shut", 0, -.24, tall + .17, .11); C.pose(-42, big=.98)

def brick(t):
    m = clay("#b5523a", dry=.8, size=1.3); d = clay("#8a3826", dry=.5); s, up = gait(t)
    for k in (-1, 1): block(d, k * .2, -.02 - .12 * s * k, .1 + .03 * (up if k > 0 else 0), .24, .3, .2, soft=.05)
    block(m, 0, 0, .62, .86, .52, .86, soft=.08)
    for x, z, w in ((-.2, .93, .36), (.22, .93, .36), (0, .74, .5)): block(d, x, -.25, z, w, .06, .13, soft=.03)
    h = {"b0": .95, "b1": .3}.get(t, .5)
    for k in (-1, 1): rope(m, [(k * .42, 0, .62), (k * .56, -.14, .55), (k * .46, -.34, h)], .1); ball(d, k * .46, -.36, h, .15)
    eyes(m, 0, -.27, .6, .1, .15, cross=1.1, pupil=.42); mouth("teeth", 0, -.28, .36, .17); C.pose(-36, up=.02 * up, big=.93)

def twolump(t):
    m = clay("#a9b48c", dry=.8); d = clay("#c8b48a", dry=.8); up = body(m, t, r=.32, tall=.28, z=.36); lean = .05 if t in ("w0", "b1") else -.05; ball(d, lean, 0, .82, .25, .24, .23, wobble=.3)
    eyes(m, 0, -.27, .44, .09, .11, cross=.6, pupil=.42); mouth("teeth", 0, -.3, .26, .11); eyes(d, lean, -.2, .88, .085, .1, cross=-.3, pupil=.42); mouth("teeth" if t != "b0" else "flat", lean, -.23, .74, .09); C.pose(-40, up=.03 * up, big=.96)

def flutter(t):
    m = clay("#b49ad0", dry=.6); w = clay("#e8d8f4", prints=.6); a = {"w0": 34, "w1": 5, "w2": -26, "w3": 5, "b0": 20, "b1": -20}[t]
    for k in (-1, 1): ball(w, k * .4, .1, .62 + a * .005, .32, .05, .2, turn=(0, -k * a, 0)); ball(w, k * .32, .1, .4 + a * .002, .2, .045, .14, turn=(0, -k * a * .6, 0)); rope(m, [(k * .08, -.05, .74), (k * .14, -.08, .88), (k * .22, -.1, .9)], .025)
    ball(m, 0, 0, .56, .2, .19, .2, wobble=.25); ball(m, 0, .06, .32, .14, .13, .17); eyes(m, 0, -.15, .62, .1, .105, cross=.5, pupil=.42); mouth("teeth" if t != "b0" else "shut", 0, -.18, .48, .08); C.pose(-34, up=.12, big=.9)

def drummer(t):
    m = clay("#d8a860", dry=.8); up = body(m, t, arms=False, tall=.38, z=.48); r = clay("#d8402e"); y = -.42
    cone(r, 0, y, .22, .24, .24, .24, soft=.02); ring(clay("#f2c040"), 0, y, .24, .24, .03); ring(clay("#f2c040"), 0, y, .45, .24, .03); cone(clay("#f8efdc"), 0, y, .44, .225, .225, .03, soft=.01)
    for k in (-1, 1): h = .52 if (t in ("w0", "b0")) == (k > 0) else .8; rope(m, [(k * .28, 0, .55), (k * .38, -.18, .6), (k * .28, -.34, h)], .055); rope(clay("#8a5a30"), [(k * .28, -.34, h), (k * .08, -.46, h - .02)], .025); ball(clay("#f2e2c0"), k * .07, -.47, h - .02, .05)
    eyes(m, 0, -.26, .72, .1, .12, pupil=.42, cross=.2); mouth("open", 0, -.31, .56, .07); cone(r, 0, .02, .82, .16, .14, .16); ring(clay("#f2c040"), 0, .02, .84, .16, .03); C.pose(-38, up=.03 * up, big=.96)

FOES = [crumb, thimble, scuttle, button, spring, brick, twolump, flutter, drummer]

# ---- The bosses, about three tiles tall
MOODS = ["0", "1", "a", "b"]

def giant(m, t, wide=1.15, tall=1.15, z=1.3):
    k = {"0": 0, "1": .05, "a": .12, "b": -.1}[t]
    for s in (-1, 1): cone(m, s * .5, 0, .2, .3, .36, .5); ball(m, s * .52, -.14, .16, .36, .46, .2)
    ball(m, 0, 0, z + k, wide, wide * .85, tall, wobble=.2); return k

def crust(t):
    m = clay("#c99a5a", dry=1, size=2.2); d = clay("#8a5a2a", dry=.8, size=1.6); k = giant(m, t)
    n = 60; rope(d, [(1.02 * math.cos(i / n * 6.283), .85 * math.sin(i / n * 6.283), 1.95 + k + .07 * math.sin(i * 1.5)) for i in range(n + 1)], .15); ball(m, 0, 0, 2.0 + k, .98, .8, .5, wobble=.15)
    for x in (-.3, .05, .38): rope(d, [(x - .1, -.62, 2.2 + k), (x, -.45, 2.4 + k)], .06)
    for s in (-1, 1): h = {"a": 2.3, "b": .7}.get(t, 1.0); rope(m, [(s * 1.05, 0, 1.4), (s * 1.5, -.2, 1.2), (s * 1.45, -.6, h)], .2); ball(m, s * 1.45, -.65, h, .33, wobble=.3)
    eyes(d, 0, -.86, 1.62 + k, .24, .36, cross=.9, pupil=.4); mouth("teeth", 0, -.95, 1.0 + k, .42 if t != "a" else .5); C.pose(-30)

def barnacle(t):
    m = clay("#5a8a9a", dry=.7, size=2); d = clay("#e8d8c0", size=1.2); r = clay("#e0604a", size=1.5); k = giant(m, t)
    for x, y, z, q in ((-.6, -.55, 2.0, .24), (.3, -.5, 2.28, .3), (.85, -.4, 1.7, .22), (-.15, -.2, 2.42, .26), (-.9, -.3, 1.3, .2), (.75, -.6, .85, .18)): cone(d, x, y, z + k - .1, q, q * .55, q * 1.2, turn=(25, x * 35, 0)); ball(clay("#3a2a30", prints=0), x * 1.0 + x * q * .5, y - q * .35, z + k + q * .95, q * .42, q * .42, q * .14, wobble=0)
    for s in (-1, 1): # claws
        o = .35 if t == "a" else .08; h = 2.0 if t == "a" else 1.1 if t != "b" else .8; rope(m, [(s * 1.05, 0, 1.4), (s * 1.5, -.25, 1.2), (s * 1.5, -.6, h)], .19); ball(r, s * 1.5, -.7, h + .1, .36, .26, .3); ball(r, s * 1.5 - .16, -.75, h + .45 + o * .3, .13, .13, .3, turn=(0, -20 - o * 60, 0)); ball(r, s * 1.5 + .18, -.75, h + .42 + o * .3, .13, .13, .28, turn=(0, 20 + o * 60, 0))
    eyes(m, 0, -.88, 1.6 + k, .25, .34, cross=.7, pupil=.4); mouth("teeth", 0, -.95, 1.0 + k, .45); C.pose(-30)

def cinder(t):
    m = clay("#3a3034", dry=1, glow=3.2 if t in "ab" else 2.0, size=2); k = giant(m, t); f = clay("#ff8a1a", glow=1.2, prints=0); y = clay("#ffd23a", glow=1.4, prints=0)
    for i, (x, h) in enumerate(((-.55, .6), (-.2, .95), (.18, .8), (.52, .55))): cone(f, x, .05, 2.2 + k - abs(x) * .3, .28, .03, h + (.12 if t in "1b" else 0), turn=(0, x * 30 + (8 if t in "1b" else -8), 0)); cone(y, x, -.12, 2.2 + k - abs(x) * .3, .15, .02, h * .62, turn=(0, x * 30, 0))
    for s in (-1, 1): h = {"a": 2.4, "b": .8}.get(t, 1.1); rope(m, [(s * 1.05, 0, 1.4), (s * 1.5, -.2, 1.25), (s * 1.4, -.6, h)], .2); ball(m, s * 1.4, -.65, h, .34, wobble=.3)
    eyes(m, 0, -.88, 1.62 + k, .24, .35, cross=1.2, pupil=.4); mouth("teeth", 0, -.95, 1.0 + k, .48); C.pose(-30)

def hush(t):
    m = clay("#5a4a8a", dry=.5, size=2); w = clay("#8a78c0", size=1.8); s_ = clay("#ffd88a", size=1); c = clay("#dfe6ff", size=1.4); a = {"0": 14, "1": -4, "a": 34, "b": -22}[t]
    for k in (-1, 1): ball(w, k * 1.15, .3, 1.75 + a * .012, .95, .12, .68, turn=(0, -k * a, 0)); ball(w, k * .95, .3, .95, .62, .11, .45, turn=(0, -k * a * .5 + k * 12, 0)); ring(s_, k * 1.25, .16, 1.8 + a * .014, .24, .07, turn=(90, 0, 0)); ball(s_, k * 1.25, .17, 1.8 + a * .014, .1, .05, .1)
    ball(m, 0, 0, 1.55, .72, .64, .68, wobble=.2); ball(m, 0, .1, .82, .5, .46, .55); 
    for z in (.6, .85): ring(w, 0, .08, z, .46, .06)
    cone(c, 0, .02, 2.0, .55, .12, .75, turn=(0, 24, 0), soft=.04); ring(c, 0, .02, 2.02, .54, .11, turn=(0, 8, 0)); ball(c, .42, .02, 2.72, .16)
    eyes(m, 0, -.52, 1.62, .23, .28, cross=.2, pupil=.42, sleepy=.75 if t not in "ab" else .2); mouth("open" if t in "ab" else "flat", 0, -.6, 1.2, .16); C.pose(-24, up=.15)

def great(t):
    m = clay("#a8643c", dry=1, size=2.2); d = clay("#d8894a", dry=.7, size=1.8); g = clay("#ffce3a", size=1); k = giant(m, t, wide=1.22, tall=1.1, z=1.25)
    cone(d, 0, .02, 1.85 + k, .82, 1.02, .7, soft=.05); ring(d, 0, .02, 2.52 + k, 1.0, .11); ball(clay("#3a1c14", prints=0), 0, .02, 2.5 + k, .96, .96, .05, wobble=0)
    for i in range(9): a = i * .698; cone(g, 1.0 * math.cos(a), .02 + 1.0 * math.sin(a), 2.55 + k, .17, .02, .42 if i % 2 else .3)
    n = 40; rope(g, [(.93 * math.cos(i / n * 6.283), .02 + .93 * math.sin(i / n * 6.283), 2.12 + k + (.09 if i % 4 < 2 else -.05)) for i in range(n + 1)], .045)
    for s in (-1, 1): h = {"a": 2.5, "b": .7}.get(t, 1.1); rope(m, [(s * 1.12, 0, 1.4), (s * 1.6, -.2, 1.2), (s * 1.5, -.6, h)], .22); ball(d, s * 1.5, -.66, h, .38, wobble=.3)
    eyes(m, 0, -.94, 1.55 + k, .25, .37, cross=1.3, pupil=.4); mouth("teeth", 0, -1.02, .95 + k, .55 if t == "a" else .48); C.pose(-30)

BOSSES = [crust, barnacle, cinder, hush, great]

# ---- Things: (picture's width in pixels, tiles across, tiles below the middle, what to make)
def lump(): m = clay("#e07a4a", marble="#ffb07a", size=.6); ball(m, 0, 0, .17, .2, .19, .15, wobble=.5); ball(m, .08, -.03, .26, .1); C.pose()
def pellet(): ball(clay(RED, size=.4), 0, 0, .15, .15, wobble=.2); C.pose()
def lob(): ball(clay(ORANGE, size=.5), 0, 0, .2, .2, wobble=.25); C.pose()
def pin(turned=0):
    """A rolling pin standing on its end, with a spiral that shows it roll."""
    def make():
        w = clay("#e8b878"); h = clay("#3f8f8a"); r = clay("#c98a4a"); cone(w, 0, 0, .2, .23, .23, 1.1, soft=.07); n = 40
        rope(r, [(.235 * math.cos(i / n * 9 + turned), .235 * math.sin(i / n * 9 + turned), .32 + .86 * i / n) for i in range(n + 1)], .03)
        for z in (.02, 1.3): cone(h, 0, 0, z, .1, .1, .2, soft=.05)
        C.pose()
    return make
def tub(colour):
    def make():
        p = clay("#f3ead6", size=1.2); m = clay(colour); cone(p, 0, 0, 0, .4, .46, .46, soft=.05); ring(clay(colour, size=.8), 0, 0, .2, .435, .05); ball(m, 0, 0, .46, .41, .41, .2, wobble=.2); ball(m, .1, -.04, .6, .24, .24, .15, wobble=.3); ball(m, -.14, .05, .58, .18, .18, .13); C.pose()
    return make
def scraper(): b = clay("#a86a3a"); m = clay("#b8c4d0", rough=.25, prints=0); cone(b, 0, 0, .0, .1, .08, .5, soft=.05); block(m, 0, 0, .68, .46, .06, .42, soft=.03); C.pose(12, lean=24, up=.02)
def mallet():
    """Head down, as it lands."""
    m = clay("#e05a4a", size=1.4); h = clay("#d8a05a", size=1.2); b = clay("#ffd25a", size=1.2); cone(h, 0, .1, 1.0, .13, .11, 1.25, turn=(0, 32, 0), soft=.05)
    o = cone(m, -.78, 0, .62, .5, .5, 1.56, turn=(0, 90, 0), soft=.12)
    for x in (-.62, .5): cone(b, x, 0, .62, .53, .53, .14, turn=(0, 90, 0), soft=.04)
    eyes(m, 0, -.46, .68, .14, .17, cross=.8); C.pose(14)
def goo():
    m = clay("#74d444", rough=.12, size=1.4); import random; r = random.Random(4)
    for i in range(44): x = -1.5 + 3 * i / 43; y = r.uniform(-.75, .75) * (1 - abs(x) * .35); ball(m, x, y, .01, r.uniform(.2, .4), r.uniform(.4, .75), .035)
    C.pose()
def splat():
    m = clay("#ffffff", size=.6); import random; r = random.Random(2); ball(m, 0, 0, .02, .26, .5, .05)
    for i in range(11): a = i * .571; d = r.uniform(.28, .44); ball(m, d * math.cos(a), 1.9 * d * math.sin(a), .02, r.uniform(.05, .11), r.uniform(.1, .2), .04)
    C.pose()
def crumbs():
    m = clay("#ffffff", dry=.5, size=.5); ball(m, 0, 0, .15, .15, wobble=.6); C.pose()
def heart(): m = clay("#ff5a8c", size=.5); [ball(m, s * .1, 0, .3, .13, .08, .13) for s in (-1, 1)]; o = cone(m, 0, 0, .06, .01, .2, .22); o.scale = (1, .42, 1); C.pose()
def star(): m = clay("#ffcc2a", size=.8); ball(m, 0, 0, .42, .24, .1, .24, wobble=0); [cone(m, .16 * math.sin(a), 0, .42 + .16 * math.cos(a), .15, .04, .27, turn=(0, math.degrees(a), 0), soft=.04).__setattr__("scale", (1, .6, 1)) for a in [i * 1.2566 for i in range(5)]]; C.pose()

THINGS = {"lump": (112, .7, .12, lump), "pellet": (56, .4, .06, pellet), "lob": (88, .5, .05, lob), "pin-0": (240, 1.8, .16, pin()), "pin-1": (240, 1.8, .16, pin(2.1)), "pin-2": (240, 1.8, .16, pin(4.2)), "scraper": (180, 1.1, .1, scraper), "mallet": (400, 2.7, .25, mallet), "goo": (480, 3.8, .7, goo),
          "splat": (170, 1.2, .55, splat), "crumbs": (56, .4, .06, crumbs), "heart": (72, .5, .02, heart), "star": (180, 1.0, .1, star), **{f"tub-{k}": (200, 1.12, .2, tub(c)) for k, c in (("red", RED), ("yellow", YELLOW), ("blue", BLUE), ("white", WHITE))}}


def make_all(out, only):
    def want(n): return not only or n in only
    def take(name, t, i, size, span, foot, make):
        C.BOIL[0] = i; C.RNG.seed(name + str(i % 3)); C.begin(size, span, foot); C.lights(); make(t); C.shoot(out / f"{name}-{t}.png")
    for f in PIECES:
        if want(f.__name__): [take(f.__name__, t, i, SIZE, SPAN, FOOT, f) for i, t in enumerate(TAKES + (["worn", "torn"] if f.__name__ in WORN else []))]
    for f in FOES:
        if want(f.__name__): [take(f.__name__, t, i, SIZE, SPAN, FOOT, f) for i, t in enumerate(STEPS)]
    for f in BOSSES:
        if want(f.__name__): [take("boss-" + f.__name__, t, i, BIG, BIG_SPAN, BIG_FOOT, f) for i, t in enumerate(MOODS)]
    for n, (size, span, foot, make) in THINGS.items():
        if want(n): C.RNG.seed(n); C.begin(size, span, foot, samples=32); C.lights(); make(); C.shoot(out / f"{n}.png")


if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]).resolve(); out.mkdir(parents=True, exist_ok=True); make_all(out, sys.argv[2:])
