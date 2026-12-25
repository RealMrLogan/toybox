"""The name in painted letters, and the launcher icon's two layers, modelled in Blender.

    python tools/art/sign.py <folder>
"""
import math, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import bpy
import wood as W, toys
from wood import block, paint, words
from toys import BLUE, GREEN, ORANGE, PINK, PURPLE, RED, WHITE, YELLOW

FONT = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/assets/fonts/TitanOne.ttf"

def logo(out):
    """Letters on wheels, pulled along by a duck."""
    W.RNG.seed("logo"); W.begin(1500, 13.6, .30, samples=24, high=320, lift=12); f = bpy.data.fonts.load(str(FONT)); x = 0; made = []
    for i, (ch, c) in enumerate(zip("Waddlemore", (RED, ORANGE, YELLOW, GREEN, BLUE, PURPLE, RED, ORANGE, GREEN, BLUE))):
        o = words(paint(c, 1.4, worn=.9), ch, f, 1.5, 0, 0, 0, deep=.16, soft=.025); o.data.align_x = "LEFT"; bpy.context.view_layer.update(); w = o.dimensions.x; low = o.bound_box[0][0]
        o.data.align_y = "TOP_BASELINE"; bpy.context.view_layer.update(); under = min(b[1] for b in o.bound_box); o.location = (x - low, 0, .46 - under); o.rotation_euler = (math.pi / 2, math.radians((-2, 2, -2, 1, -1, 2, -2, 1, -1, 2)[i]), 0)
        made.append((o, x, w)); x += w + .07
    block(paint(WHITE, 3), x / 2 - .03, 0, .36, x + .2, .5, .14, soft=.05)
    for k in range(5): toys.wheel(paint(RED if k % 2 else BLUE, along="Y"), paint(YELLOW), .45 + k * (x - .9) / 4, -.32, .24, .24, .12)
    for o in list(bpy.context.scene.objects):
        if o.type in ("MESH", "CURVE", "FONT"): o.location.x -= x / 2 + .75
    before = set(bpy.context.scene.objects); toys.crown(*toys.duck(YELLOW)); e = bpy.data.objects.new("e", None); bpy.context.scene.collection.objects.link(e)
    for o in set(bpy.context.scene.objects) - before - {e}: o.parent = e
    e.scale = (1.7,) * 3; e.rotation_euler = (0, 0, math.radians(-18)); e.location = (x / 2 + .35, -.1, 0); W.dowel(paint(WHITE), [(x / 2 - .7, 0, .36), (x / 2 - .4, -.05, .26), (x / 2 - .1, -.05, .30)], .03); W.shoot(out / "logo.png")

def icon(out):
    # 108 units across, of which the middle 72 always show.
    W.RNG.seed("icon"); W.begin(560, 1.25, .16, samples=48); toys.crown(*toys.duck(YELLOW)); W.pose(turn=-24); W.shoot(out / "icon-front.png")
    W.RNG.seed("back"); W.begin(432, 4, 2, samples=24, see_through=False, lift=89.9)
    for i in range(6): block(paint(("#4fb0e0", "#63bfe9")[i % 2], 2, "Y"), -2.05 + i * .82, 0, 0, .80, 6, .2, soft=.03)
    W.shoot(out / "icon-back.png")

if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]).resolve(); out.mkdir(parents=True, exist_ok=True)
    for f in (logo, icon):
        if len(sys.argv) < 3 or f.__name__ in sys.argv[2:]: f(out)
