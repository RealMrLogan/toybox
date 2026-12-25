"""The name in rolled clay, and the launcher icon's two layers, modelled in Blender.

    python tools/art/sign.py <folder> [logo|icon]
"""
import math, pathlib, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import bpy
import clay as C, folk
from clay import ball, block, clay, ring

FONT = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/assets/fonts/Gluten.ttf"

def logo(out):
    C.RNG.seed("logo"); C.begin(1100, 6.3, .5, samples=40, high=360); C.lights(); f = bpy.data.fonts.load(str(FONT)); x = 0; made = []
    for i, (ch, colour) in enumerate(zip("Pinchpot", (folk.RED, folk.ORANGE, folk.YELLOW, folk.GREEN, folk.BLUE, folk.PURPLE, folk.PINK, folk.RED))):
        c = bpy.data.curves.new("t", "FONT"); c.body = ch; c.font = f; c.size = 1.25; c.extrude = .09; c.offset = 0; c.bevel_depth = .045; c.bevel_resolution = 5; c.resolution_u = 8
        o = bpy.data.objects.new("t", c); bpy.context.collection.objects.link(o); bpy.context.view_layer.update(); w = o.dimensions.x; low = o.bound_box[0][0]
        c.materials.append(clay(colour, size=.9, prints=1.3)); o.rotation_euler = (math.radians(90 - C.LIFT * .6), math.radians((-5, 4, -3, 5, -4, 3, -5, 6)[i]), 0); o.location = (x - low, 0, .42 + (.05 if i % 2 else 0)); x += w + .035; made.append(o)
    for o in made: o.location.x -= x / 2
    C.shoot(out / "logo.png")

def icon(out):
    # 108 units across, of which the middle 72 always show.
    C.RNG.seed("icon"); C.begin(432, 1.75, .5, samples=40); C.lights(); folk.flick("0"); C.shoot(out / "icon-front.png")
    C.begin(432, 2.4, 1.2, samples=32, see_through=False); C.lights(); m = clay("#ffc61a", marble="#ff9a2a", size=2.2, prints=2); block(m, 0, 2, 1, 6, .3, 6, soft=.05)
    C.shoot(out / "icon-back.png")

if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]).resolve(); out.mkdir(parents=True, exist_ok=True)
    for f in (logo, icon):
        if len(sys.argv) < 3 or f.__name__ in sys.argv[2:]: f(out)
