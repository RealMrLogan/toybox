"""Models everything on the wall that isn't a stone, the treasures and Mudge the mole, in Blender (as the bpy module).

    python tools/art/things.py <folder> [names...]

Leaves <folder>/<name>.png with a clear background.
"""
import math, pathlib, random, sys
import bpy
from mathutils import Vector, noise
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from stones import cut_glass, gem, light, material, rgb
from caves import bend, box, boulder, crystal, glowing, mesh, rocky, rod

CELL = 150  # pixels


def shade(o):
    for p in o.data.polygons: p.use_smooth = True
    return o
def ball(at, size, mat, turn=(0, 0, 0)):
    size = (size,) * 3 if isinstance(size, (int, float)) else size
    bpy.ops.mesh.primitive_uv_sphere_add(segments=40, ring_count=24, location=at, rotation=turn); o = bpy.context.object; o.scale = size; o.data.materials.append(mat); return shade(o)
def donut(at, r, thick, mat, turn=(0, 0, 0)):
    bpy.ops.mesh.primitive_torus_add(major_radius=r, minor_radius=thick, location=at, rotation=turn, major_segments=56, minor_segments=16); o = bpy.context.object; o.data.materials.append(mat); return shade(o)
def cone(at, r1, r2, tall, mat, turn=(0, 0, 0), n=32):
    bpy.ops.mesh.primitive_cone_add(vertices=n, radius1=r1, radius2=r2, depth=tall, location=at, rotation=turn); o = bpy.context.object; o.data.materials.append(mat); return o
def slab(outline, tall, mat, z=0.0, bevel=.04):
    """A flat shape seen from above, with rounded edges."""
    c = bpy.data.curves.new("slab", "CURVE"); c.dimensions = "2D"; c.fill_mode = "BOTH"; c.extrude = tall / 2; c.bevel_depth = bevel; c.bevel_resolution = 3
    s = c.splines.new("POLY"); s.points.add(len(outline) - 1); s.use_cyclic_u = True
    for q, (x, y) in zip(s.points, outline): q.co = (x, y, 0, 1)
    c.materials.append(mat); o = bpy.data.objects.new("slab", c); bpy.context.collection.objects.link(o); o.location.z = z; return o
def lathe(profile, mat, n=48, at=(0, 0, 0), turn=(0, 0, 0)):
    """Turned on a wheel round the y axis. The profile is (radius, y)."""
    vs = [(r * math.cos(2 * math.pi * k / n), y, r * math.sin(2 * math.pi * k / n)) for r, y in profile for k in range(n)]
    fs = [[j * n + k, j * n + (k + 1) % n, (j + 1) * n + (k + 1) % n, (j + 1) * n + k] for j in range(len(profile) - 1) for k in range(n)]
    o = shade(mesh("lathe", vs, fs, mat)); o.location = at; o.rotation_euler = turn; return o
def jewel(name, at, size, turn=(0, 0, 0)):
    o = gem(name); o.data.materials.append(cut_glass(name, .5)); o.location = at; o.scale = (size,) * 3; o.rotation_euler = turn; return o
def circle(r, n=32, x=0, y=0): return [(x + r * math.cos(2 * math.pi * k / n), y + r * math.sin(2 * math.pi * k / n)) for k in range(n)]


def gold(): return material("gold", rgb("#ffb937"), Metallic=1.0, Roughness=.2, Emission_Color=rgb("#ff9a10"), Emission_Strength=.10)
def brass(): return material("brass", rgb("#c98a3a"), Metallic=1.0, Roughness=.3, Emission_Color=rgb("#c07020"), Emission_Strength=.06)
def silver(): return material("silver", rgb("#dfe8f2"), Metallic=1.0, Roughness=.18, Emission_Color=rgb("#8aa0b8"), Emission_Strength=.08)
def iron(): return material("iron", rgb("#7b8394"), Metallic=1.0, Roughness=.38, Emission_Color=rgb("#4a5060"), Emission_Strength=.10)
def ivory(): return rocky("bone", "#c3a57c", "#fff3da", rough=.5, scale=2.2)
def stone(): return rocky("fossil", "#7d5b45", "#d8b08a", rough=.75, scale=2.5)
def wood(): return rocky("wood", "#5c3318", "#c07f43", rough=.7, scale=4)
def frost(): return material("frost", (.5, .82, 1, 1), Roughness=.05, IOR=1.31, Transmission_Weight=.9, Emission_Color=rgb("#58c4ff"), Emission_Strength=.16)
def flat(name, c, rough=.6, glow=.0): return material(name, rgb(c), Roughness=rough, Emission_Color=rgb(c), Emission_Strength=glow)


def chunk(colour, pale, seed, tough=1):
    """A block of rock that fills its cell, seen from the front."""
    bpy.ops.mesh.primitive_cube_add(size=1.9, location=(0, 0, 0)); o = bpy.context.object
    b = o.modifiers.new("b", "BEVEL"); b.width = .34; b.segments = 2; s = o.modifiers.new("s", "SUBSURF"); s.subdivision_type = "SIMPLE"; s.levels = 3; s.render_levels = 3
    bpy.ops.object.modifier_apply(modifier="b"); bpy.ops.object.modifier_apply(modifier="s")
    for v in o.data.vertices: v.co *= 1 + .13 * noise.noise(v.co * 1.4 + Vector((seed * 7.3, 0, 0))); v.co.z = v.co.z * .5 + (.34 * noise.noise(v.co * 1.9 + Vector((0, seed * 3.7, 0))) if v.co.z > 0 else 0)
    d = o.modifiers.new("d", "DECIMATE"); d.ratio = .07; o.data.materials.append(rocky("r", colour, pale, rough=.8, scale=1.6))
    if tough >= 2:  # bands of iron
        m = iron()
        for y in ((0,) if tough == 2 else (-.42, .42)):
            box((0, y, .62), (2.0, .26, .12), m)
            for x in (-.72, 0, .72): ball((x, y, .70), (.09, .09, .05), m)


# ---- On the wall

def rock1(): chunk("#54403f", "#b08d7c", 1)
def rock2(): chunk("#3e3848", "#8d84a0", 2, 2)
def rock3(): chunk("#2e2a3a", "#6f6788", 3, 3)
def nugget():
    chunk("#54403f", "#b08d7c", 5); g = gold()
    for k, (x, y, s) in enumerate(((-.3, .25, .34), (.35, -.1, .3), (-.1, -.45, .24), (.3, .5, .2))): boulder(x, y, .48, s, g, k)
def earth(seed, dark, pale):
    bpy.ops.mesh.primitive_grid_add(x_subdivisions=44, y_subdivisions=44, size=2.16); o = bpy.context.object
    for v in o.data.vertices: e = max(abs(v.co.x), abs(v.co.y)) / 1.08; v.co.z = .30 * noise.noise(v.co * 1.7 + Vector((seed * 5, 0, 0))) + .16 * noise.noise(v.co * 5 + Vector((0, seed * 5, 0))) - max(0, e - .9) * .8
    o.data.materials.append(rocky("earth", dark, pale, rough=1.0, scale=3)); random.seed(seed)
    for k in range(11): boulder(random.uniform(-.9, .9), random.uniform(-.9, .9), .04, random.uniform(.06, .15), rocky("p", pale, "#e0b98a", scale=2), k + seed)
def earth1(): earth(1, "#4d2c1c", "#9a6238")
def earth2(): earth(2, "#2c1712", "#5f3a28")
def ember():
    random.seed(4); dark = rocky("coal", "#1d0d10", "#4a2426", rough=.7); hot = glowing("hot", "#ff4a00", 1.5)
    for k in range(9): a = k * 2.4; r = .22 * k ** .52; boulder(math.cos(a) * r, math.sin(a) * r, 0, .33, dark, k)
    ball((0, 0, -.12), (.86, .86, .2), hot)
def geode():
    o = boulder(0, 0, 0, .93, rocky("shell", "#6b5a58", "#d0beb0", rough=.9, scale=2), 3, 1); random.seed(5)
    inside = material("in", rgb("#5a18c8"), Roughness=.1, Emission_Color=rgb("#8a3cff"), Emission_Strength=.8); ball((.0, .02, .70), (.52, .50, .2), inside)
    pale = material("q", rgb("#d8a6ff"), Roughness=.03, Transmission_Weight=.5, Emission_Color=rgb("#c06bff"), Emission_Strength=.5)
    for k in range(26): a = k * 2.4; r = .46 * (k / 26) ** .5; crystal((math.cos(a) * r, math.sin(a) * r, .72), .34 - .3 * r, .075, pale, (-math.sin(a) * r * .8, math.cos(a) * r * .8))
    donut((0, .02, .74), .54, .06, rocky("rim", "#efe0ff", "#ffffff"))
def prism():
    """Every colour at once, and like no stone: a ball of facets."""
    from stones import STONES
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=2, radius=.92); o = bpy.context.object; names = ["ruby", "amber", "topaz", "emerald", "sapphire", "amethyst"]
    for n in names: o.data.materials.append(cut_glass(n, .75))
    for p in o.data.polygons: a = math.atan2(p.center.y, p.center.x) + p.center.z * 1.4; p.material_index = int((a / (2 * math.pi) % 1) * 6) % 6
    w = o.copy(); w.data = o.data.copy(); bpy.context.collection.objects.link(w); w.data.materials.clear(); w.data.materials.append(glowing("edge", "#ffffff", 1.4)); m = w.modifiers.new("w", "WIREFRAME"); m.thickness = .035
def ice(deep):
    m = material("ice", (.62, .88, 1, 1), Roughness=.08, IOR=1.2, Transmission_Weight=.0, Alpha=.30 if deep == 1 else .5, Emission_Color=rgb("#8fdcff"), Emission_Strength=.10, Coat_Weight=1.0)
    o = box((0, 0, 0), (1.94, 1.94, .7), m, bevel=.24); random.seed(deep); f = material("f", (.92, .98, 1, 1), Roughness=.5, Emission_Color=rgb("#d8f4ff"), Emission_Strength=.25)
    for x, y, a in ((-.82, .82, -.8), (.82, .82, -2.3), (-.82, -.82, .8), (.82, -.82, 2.3)):
        for k in range(3 if deep == 1 else 6): crystal((x, y, .3), random.uniform(.3, .55) * (1 if deep == 1 else 1.35), .07, f, (0, 0)).rotation_euler = (math.pi / 2, 0, a + math.pi / 2 * 0 + random.uniform(-.8, .8) + (-math.pi / 2 if x < 0 else math.pi / 2) * 0)
    if deep == 2:
        for t in (.78, -.78): box((0, 0, .36), (2.3, .13, .05), f, (0, 0, t))
def ice1(): ice(1)
def ice2(): ice(2)
def cart():
    w = wood(); i = iron(); slab([(-.95, .5), (.95, .5), (.68, -.42), (-.68, -.42)], .5, w)
    for y, h in ((.46, 1.0), (.02, .86), (-.38, .7)): box((0, y, .3), (h * 1.96, .1, .1), i)
    for x in (-.45, .45): donut((x, -.62, .3), .2, .07, i); ball((x, -.62, .3), .1, i)
    for k, n in enumerate(("ruby", "topaz", "sapphire", "emerald", "amethyst")): jewel(n, (-.6 + k * .3, .62 + .1 * (k % 2), -.1), .3, (.3 * k, .5, k))
def pop():
    """A puff of dust."""
    for k in range(7): a = k * 2 * math.pi / 6; ball((.5 * math.cos(a) * (k < 6), .5 * math.sin(a) * (k < 6), 0), .45, flat("dust", "#e8cfb0", 1, .2))


# ---- Treasures, each as many cells wide and tall as in play/Level.kt

def t_lantern():
    g = brass(); lathe([(0, -.95), (.62, -.95), (.66, -.75), (.5, -.6)], g); lathe([(.44, .42), (.5, .5), (.3, .72), (.12, .8), (0, .8)], g); donut((0, .92, 0), .17, .045, g)
    lathe([(.42, -.6), (.47, -.1), (.42, .42)], material("glass", (.9, .95, 1, 1), Roughness=.02, Transmission_Weight=1.0, IOR=1.1)); ball((0, -.18, 0), (.2, .3, .2), glowing("flame", "#ffb030", 4))
    for k in range(5): a = k * math.pi / 4; rod((math.cos(a) * .52, -.62, math.sin(a) * .52), (math.cos(a) * .47, .46, math.sin(a) * .47), .035, g)
def t_key():
    g = brass(); donut((-.9, 0, 0), .42, .13, g); donut((-.9, 0, 0), .16, .06, g); rod((-.46, 0, 0), (1.35, 0, 0), .12, g); donut((-.36, 0, 0), .13, .07, g, (0, math.pi / 2, 0))
    for x, h in ((1.22, .5), (.92, .36)): box((x, -h / 2, 0), (.19, h, .16), g)
def t_coin():
    g = gold(); slab(circle(.88, 64), .12, g); donut((0, 0, .1), .78, .06, g); s = [(math.sin(k * math.pi / 5) * (.52 if k % 2 == 0 else .24), math.cos(k * math.pi / 5) * (.52 if k % 2 == 0 else .24)) for k in range(10)]; slab(s, .08, g, .12)
def t_teapot():
    s = silver(); lathe([(0, -.72), (.5, -.72), (.45, -.62), (.8, -.3), (.86, .05), (.7, .38), (.42, .52)], s); lathe([(.44, .5), (.36, .62), (.12, .7), (0, .7)], s); ball((0, .8, 0), .11, s)
    bend([(.7, -.25, 0), (1.05, -.2, 0), (1.05, .25, 0), (1.35, .5, 0)], .13, s, (1.5, 1.1, .8, .6)); bend([(-.62, .3, 0), (-1.1, .55, 0), (-1.35, .1, 0), (-1.05, -.35, 0), (-.72, -.3, 0)], .075, s)
    for k in range(5): a = -.9 + k * .45; ball((math.sin(a) * .87, .02, math.cos(a) * .87), .06, s)
def t_ammonite():
    m = stone(); pts, rad = [], []
    for k in range(64): a = 1.0 - k * .36; r = .72 * math.exp(-k * .045); pts.append((math.cos(a) * r, math.sin(a) * r, .12 * (1 - r))); rad.append(math.exp(-k * .045))
    bend(pts, .27, m, rad)
    for k in range(0, 44): a = 1.0 - k * .36; r = .72 * math.exp(-k * .045); q = .275 * math.exp(-k * .045); donut((math.cos(a) * r, math.sin(a) * r, .12 * (1 - r)), q, q * .13, m, (math.pi / 2, 0, a))
def t_bone():
    m = ivory(); bend([(-1.0, -.12, 0), (-.4, .06, 0), (.4, .06, 0), (1.0, -.12, 0)], .2, m, (1.25, .85, .85, 1.25))
    for x in (-1, 1): ball((x * 1.12, .16, 0), .28, m); ball((x * 1.14, -.3, 0), .26, m)
def t_trilobite():
    m = stone(); ball((0, .82, 0), (.78, .5, .26), m); ball((0, .8, .14), (.3, .44, .24), m)
    for s in (-1, 1): ball((s * .42, .86, .24), (.13, .17, .1), flat("eye", "#3a2a28", .2)); bend([(s * .74, .62, 0), (s * .84, .2, 0), (s * .76, -.15, 0)], .06, m, (1, .8, .2))
    for k in range(9): y = .38 - k * .17; w = .72 * (1 - (k / 10.5) ** 2); ball((0, y, .06), (.2 * (1 - k * .06), .1, .2), m); [bend([(s * .1, y, .12), (s * w * .7, y - .03, .1), (s * w, y - .14, -.04)], .075, m, (1, 1, .5)) for s in (-1, 1)]
    ball((0, -1.12, 0), (.26, .2, .12), m)
def t_skull():
    m = ivory(); dark = flat("dark", "#2a1a18", .9); ball((-.45, .42, 0), (.86, .72, .5), m); bend([(-.3, .3, 0), (.5, .22, 0), (1.25, .08, 0)], .5, m, (1.1, .86, .62)); bend([(-.8, -.2, 0), (-.5, -.62, 0), (.4, -.74, 0), (1.2, -.52, 0)], .2, m, (1.2, 1.2, 1, .8))
    ball((-.35, .52, .44), (.27, .25, .1), dark); ball((.35, .42, .42), (.17, .13, .06), dark); ball((1.3, .26, .3), (.09, .07, .06), dark); ball((-1.0, .2, .36), (.14, .26, .08), dark)
    for k in range(8): x = .02 + k * .2; cone((x, -.22 + .012 * k, .28), .085, .0, .34 + .05 * (k % 2), m, (math.pi / 2, 0, 0), 12)
    for k in range(6): x = .12 + k * .2; cone((x, -.5 + .015 * k, .22), .07, .0, .24, m, (-math.pi / 2, 0, 0), 12)
def t_bell():
    f = frost(); f.node_tree.nodes["Principled BSDF"].inputs["Transmission Weight"].default_value = .35; g = silver(); lathe([(0, .62), (.24, .6), (.4, .4), (.46, 0), (.56, -.4), (.8, -.66), (.76, -.72)], f); donut((0, .74, 0), .15, .05, g); donut((0, -.3, 0), .55, .045, g, (math.pi / 2, 0, 0)); ball((0, -.74, 0), .17, g)
def t_tusk():
    m = ivory(); bend([(-1.25, .5, 0), (-.7, -.35, 0), (.3, -.6, 0), (1.05, -.1, 0), (1.3, .6, 0)], .3, m, (1.05, 1, .85, .55, .08)); g = gold()
    for x, y, a in ((-1.08, .2, 1.0), (-.93, .0, .9)): donut((x, y, 0), .31, .05, g, (math.pi / 2, 0, a + math.pi / 2 + .15))
def t_goblet():
    f = frost(); f.node_tree.nodes["Principled BSDF"].inputs["Transmission Weight"].default_value = .4; g = silver(); lathe([(0, -1.2), (.55, -1.2), (.5, -1.1), (.14, -.98), (.11, -.3), (.2, -.15)], g); lathe([(.12, -.2), (.55, .1), (.68, .6), (.66, 1.15), (.6, 1.15), (.6, .6), (.3, .1)], f); donut((0, 1.13, 0), .64, .05, g, (math.pi / 2, 0, 0)); jewel("sapphire", (0, .5, .72), .24); [jewel("diamond", (s * .42, .52, .56), .13, (0, s * .7, 0)) for s in (-1, 1)]
def t_crown():
    g = gold(); lathe([(1.12, -.68), (1.2, -.64), (1.2, -.34), (1.12, -.3)], g)
    for k in range(9):
        a = k * 2 * math.pi / 9 + math.pi / 2; x, z = math.cos(a) * 1.13, math.sin(a) * 1.13; h = 1.15 if k % 2 == 0 else .85; t = math.pi / 2 - a
        o = slab([(-.42, -.4), (.42, -.4), (.10, h - .5), (0, h - .42), (-.10, h - .5)], .05, g, 0, .03); o.rotation_euler = (0, t, 0); o.location = (x, 0, z); ball((x, h - .36, z), .11, g)
    for k, n in enumerate(("sapphire", "ruby", "diamond", "ruby", "sapphire")): a = math.pi / 2 + (k - 2) * .5; jewel(n, (math.cos(a) * 1.22, -.49, math.sin(a) * 1.22), .19, (0, (math.pi / 2 - a), 0))
def t_compass():
    g = brass(); slab(circle(.86, 64), .2, g); donut((0, 0, .16), .8, .08, g); slab(circle(.72, 48), .02, flat("face", "#fff4dc", .5, .15), .16, .0)
    for k in range(8): a = k * math.pi / 4; rod((math.cos(a) * .58, math.sin(a) * .58, .2), (math.cos(a) * .68, math.sin(a) * .68, .2), .02, iron())
    for s, c in ((1, "#e02838"), (-1, "#2c5cc8")): mesh("n", [(-.13 * s, .12 * s, .24), (.13 * s, -.12 * s, .24), (.38 * s, .42 * s, .24), (0, 0, .32)], [[0, 1, 3], [1, 2, 3], [2, 0, 3]], flat("n" + c, c, .3, .2))
    ball((0, 0, .28), .08, g); donut((0, .98, 0), .14, .04, g)
def t_horseshoe():
    m = iron(); pts = [(.62 * math.cos(a), .72 * math.sin(a), 0) for a in [math.radians(-62 + k * 304 / 14) for k in range(15)]]; o = bend(pts, .2, m, [.9] + [1.05] * 13 + [.9]); o.scale = (1, 1, .55)
    for k in (2, 4, 6, 8, 10, 12): x, y, _ = pts[k]; ball((x, y, .1), (.06, .06, .04), flat("hole", "#1d2028", .8))
def t_watch():
    g = gold(); slab(circle(.78, 64, 0, -.3), .22, g); donut((0, -.3, .17), .73, .08, g); slab(circle(.66, 48, 0, -.3), .02, flat("face", "#fffaf0", .5, .2), .17, .0); ink = flat("ink", "#2b2340", .6)
    for k in range(12): a = k * math.pi / 6; rod((math.cos(a) * .52, math.sin(a) * .52 - .3, .2), (math.cos(a) * .6, math.sin(a) * .6 - .3, .2), .024 if k % 3 else .04, ink)
    rod((0, -.3, .23), (.22, .02, .23), .04, ink); rod((0, -.3, .25), (-.36, -.12, .25), .03, ink); ball((0, -.3, .25), .07, g); rod((0, .5, 0), (0, .74, 0), .1, g); ball((0, .76, 0), .15, g); donut((0, 1.0, 0), .22, .045, g)
def t_orrery():
    g = brass(); lathe([(0, -1.32), (.7, -1.32), (.62, -1.16), (.2, -1.05), (.1, -.9), (.1, -.1)], g); ball((0, .1, 0), .34, glowing("sun", "#ffc23a", 1.6))
    for r, tilt, c, a, s in ((.62, .5, "#5aa9ff", .4, .12), (.95, -.4, "#ff6a4a", 2.5, .16), (1.28, .22, "#48d8a0", 5.6, .19)):
        o = donut((0, .1, 0), r, .026, g, (math.pi / 2 - .9, tilt, 0)); q = o.rotation_euler.to_matrix() @ Vector((math.cos(a) * r, math.sin(a) * r, 0)); ball((q.x, q.y + .1, q.z), s, flat(c, c, .3, .25))
def t_hammer():
    rod((0, -1.25, 0), (0, .6, 0), .11, wood()); i = iron(); box((0, .72, 0), (1.3, .52, .5), i, bevel=.09); box((-.62, .72, 0), (.16, .62, .6), i, bevel=.05); box((.62, .72, 0), (.16, .62, .6), i, bevel=.05); donut((0, -1.1, 0), .12, .04, brass(), (math.pi / 2, 0, 0)); ball((0, .72, .28), (.17, .17, .06), glowing("rune", "#ff7a1a", 1.5))
def t_ring():
    g = gold(); donut((0, -.22, 0), .58, .115, g); cone((0, .42, 0), .2, .34, .2, g, (-math.pi / 2, 0, 0)); o = jewel("ruby", (0, .62, .12), .36); [ball((s * .3, .5, .16), .07, g) for s in (-1, 1)]
def t_sword():
    i = silver(); t = math.radians(24); parts = [slab([(-.75, .13), (1.1, .1), (1.42, 0), (1.1, -.1), (-.75, -.13)], .02, i, 0, .03)]; g = gold(); r = flat("grip", "#7a1f2c", .7)
    parts += [rod((-.78, -.36, 0), (-.78, .36, 0), .08, g), ball((-.78, -.4, 0), .11, g), ball((-.78, .4, 0), .11, g), rod((-.8, 0, 0), (-1.26, 0, 0), .09, r), ball((-1.32, 0, 0), .14, g)]; parts += [donut((-.92 - .1 * k, 0, 0), .095, .018, g, (0, math.pi / 2, 0)) for k in range(4)]
    hub = bpy.data.objects.new("hub", None); bpy.context.collection.objects.link(hub)
    for p in parts: p.parent = hub
    hub.rotation_euler.z = t
def t_egg():
    prof = [(.86 * math.sin(k * math.pi / 24) * (1 - .16 * math.cos(math.pi - k * math.pi / 24)), -1.1 * math.cos(k * math.pi / 24) + .05) for k in range(25)]
    lathe(prof, material("egg", rgb("#0f9a78"), Roughness=.18, Emission_Color=rgb("#1fd89a"), Emission_Strength=.14, Coat_Weight=1.0)); random.seed(8); d = flat("spot", "#8df0c0", .3, .2)
    for k in range(34):
        j = random.randrange(3, 22); r, y = prof[j]; a = random.uniform(.1, math.pi - .1); q = random.uniform(.05, .13); o = ball((math.cos(a) * r, y, math.sin(a) * r), (q, q, .03), d); o.rotation_euler = Vector((math.cos(a) * r, y, math.sin(a) * r)).to_track_quat("Z", "Y").to_euler()
    for k in range(9): a = k * .7; boulder(math.cos(a) * .62, -1.1, math.sin(a) * .5, .2, gold(), k)
def t_mask():
    s = silver(); o = ball((0, 0, 0), (.78, .88, .3), s); d = flat("eye", "#161428", .8)
    for x in (-1, 1): o = ball((x * .3, .12, .25), (.19, .09, .06), d, (0, 0, x * .25)); bend([(x * .1, .34, .29), (x * .32, .42, .26), (x * .54, .28, .2)], .03, gold())
    ball((0, -.1, .3), (.09, .2, .1), s); bend([(-.22, -.42, .26), (0, -.5, .29), (.22, -.42, .26)], .035, d); jewel("diamond", (0, .56, .26), .16); donut((0, 0, 0), .8, .05, gold()).scale = (1, 1.12, 1)
def t_harp():
    g = gold(); bend([(-.55, -1.15, 0), (-.72, -.2, 0), (-.62, .8, 0), (-.3, 1.15, 0), (.1, .75, 0), (.62, .95, 0)], .12, g, (1.2, 1, 1, .9, .9, .7)); bend([(-.55, -1.15, 0), (.1, -.7, 0), (.62, .2, 0), (.66, .95, 0)], .16, g, (1.2, 1.3, 1, .6)); ball((-.5, -1.18, 0), .2, g); ball((.68, 1.0, 0), .13, g)
    for k in range(6): x = -.42 + k * .17; rod((x, .95 - .06 * k + (-.12 if 2 < k < 5 else 0), 0), (x, -.92 + (x + .5) ** 2 * 1.0 + k * .02, 0), .014, silver())
def t_chest():
    w = wood(); g = gold(); box((0, -.36, 0), (2.0, .82, 1.0), w, bevel=.06); o = lathe([(0, -1.0), (.5, -1.0), (.5, 1.0), (0, 1.0)], w, at=(0, .08, 0), turn=(0, 0, math.pi / 2)); o.scale = (1, 1, 1)
    for x in (-.8, 0, .8): box((x, -.36, .02), (.18, .86, 1.04), g, bevel=.03); donut((x, .08, 0), .51, .05, g, (0, math.pi / 2, 0))
    box((0, .04, .02), (2.06, .1, 1.04), g, bevel=.03); box((0, -.1, .55), (.34, .38, .1), g, bevel=.04); ball((0, -.1, .62), (.05, .08, .03), flat("hole", "#20140e"))
def t_heart():
    o = gem("ruby"); o.scale = (1.15, 1.15, 1.2); m = cut_glass("ruby", .9); m2 = cut_glass("amber", 1.0); o.data.materials.append(m); o.data.materials.append(m2)
    for p in o.data.polygons: p.material_index = 1 if p.center.z > .25 else 0
    random.seed(3); q = material("q", rgb("#a040ff"), Roughness=.05, Transmission_Weight=.6, Emission_Color=rgb("#a040ff"), Emission_Strength=.3)
    for k in range(26): a = k * .2417; crystal((math.cos(a) * .95, math.sin(a) * .95 + .05, -.3), random.uniform(.35, .62), .1, q).rotation_euler = (math.pi / 2, 0, a + math.pi / 2)


# ---- Mudge

def mudge(eyes="open", arms="down", mouth="smile", lamp=True, pick=False, lie=False):
    """A mole in a hard hat. He looks out at you along z, and y is up."""
    fur = material("fur", rgb("#8763a0"), Roughness=.75, Sheen_Weight=1.0, Sheen_Roughness=.35, Sheen_Tint=rgb("#e6c0ff")); belly = material("belly", rgb("#d9b8d8"), Roughness=.8, Sheen_Weight=.8, Sheen_Tint=rgb("#ffd0f0"))
    pink = material("pink", rgb("#ff9bb0"), Roughness=.45, Subsurface_Weight=.2, Emission_Color=rgb("#ff7090"), Emission_Strength=.08); black = material("black", rgb("#15101c"), Roughness=.08, Coat_Weight=1.0); white = flat("white", "#ffffff", .3, .5); hat = material("hat", rgb("#ffb400"), Roughness=.22, Coat_Weight=1.0, Emission_Color=rgb("#ff9000"), Emission_Strength=.1)
    red = flat("scarf", "#e2314a", .8, .05); claw = flat("claw", "#fff0e0", .35, .05)
    ball((0, -.38, 0), (.80, .82, .66), fur); ball((0, -.48, .22), (.58, .62, .52), belly); ball((0, .32, .06), (.70, .60, .60), fur)
    for a in range(12): t = a * math.pi / 6; ball((math.cos(t) * .56, -.02 + .04 * math.sin(t * 3), math.sin(t) * .5 + .04), (.2, .13, .17), red)
    ball((.3, -.24, .56), (.13, .24, .07), red, (0, 0, .3)); ball((.46, -.2, .52), (.11, .2, .07), red, (0, 0, .7))
    ball((0, .18, .58), (.36, .26, .28), belly); ball((0, .24, .84), (.17, .14, .13), pink); ball((-.05, .30, .94), (.045, .03, .02), white)
    for x in (-1, 1):
        for k in range(3): rod((x * .16, .16 - .03 * k, .8), (x * .5, .2 - .08 * k, .82), .008, black, 6)
        if eyes in ("open", "wide", "sad"):
            k = {"open": 1.0, "wide": 1.18, "sad": .95}[eyes]
            ball((x * .27, .43, .53), (.165 * k, .19 * k, .10), white); ball((x * .25, .42, .625), (.10 * k, .125 * k, .035), black); ball((x * .25 - .035, .475, .66), (.036 * k, .036 * k, .012), white); ball((x * .25 + .035, .38, .66), (.018, .018, .01), white)
            if eyes == "sad": bend([(x * .10, .68, .56), (x * .27, .655, .56), (x * .43, .57, .5)], .026, black)
        else: bend([(x * .14, .40, .62), (x * .27, .56 if eyes == "happy" else .31, .625), (x * .41, .40, .55)], .034, black)
        ball((x * .47, .24, .44), (.12, .075, .05), pink)
        ball((x * .36, -1.12, .3), (.27, .15, .36), pink)
        for k in range(3): ball((x * .36 + (k - 1) * .13, -1.13, .62), (.05, .05, .07), claw)
        hands = {"down": ((.78, -.42, .3), (.86, -.1, .16)), "up": ((.98, .62, .2), (.92, .16, .1)), "hold": ((.52, -.42, .72), (.8, -.25, .45)), "face": ((.42, .02, .74), (.78, -.2, .45))}[arms]
        (hx, hy, hz), (ex, ey, ez) = hands
        bend([(x * .55, -.1, .08), (x * ex, ey, ez), (x * hx, hy, hz)], .17, fur, (1, 1, .85)); ball((x * hx, hy, hz), (.22, .22, .13), pink)
        up = 1 if arms in ("up", "face") else -1
        for k in range(4): a = (k - 1.5) * .42; ball((x * hx + math.sin(a) * .23, hy + up * math.cos(a) * .23, hz + .04), (.05, .1, .05), claw, (0, 0, -a * up))
    if mouth == "smile": bend([(-.13, .06, .82), (0, -.0, .85), (.13, .06, .82)], .02, black)
    elif mouth == "open": ball((0, .0, .78), (.15, .13, .07), flat("mouth", "#7a1830", .5)); ball((0, -.06, .82), (.09, .05, .04), pink); box((0, .1, .84), (.12, .07, .03), white, bevel=.01)
    elif mouth == "sad": bend([(-.11, -.03, .82), (0, .04, .85), (.11, -.03, .82)], .02, black)
    elif mouth == "o": ball((0, .0, .82), (.06, .07, .04), flat("mouth", "#7a1830", .5))
    n = 40; prof = [(.80, .60), (.82, .64), (.70, .68), (.66, .86), (.52, 1.06), (.28, 1.18), (0, 1.22)]; h = lathe(prof, hat, n, (0, .10, .0), (-.10, 0, 0)); h.scale = (.96, 1, .94)
    bend([(0, .84, .66), (0, 1.22, .46), (0, 1.39, 0), (0, 1.25, -.4)], .07, hat); lathe([(.2, -.09), (.2, .09), (.16, .11), (0, .11)], iron(), 32, (0, .93, .68), (math.pi / 2 - .1, 0, 0)); ball((0, .93, .79), (.15, .15, .05), glowing("lamp", "#fff0b0", 5) if lamp else flat("off", "#8a8496", .2))
    if pick: rod((.1, -.98, .86), (.95, .75, .62), .055, wood()); bend([(.42, .98, .6), (.98, .84, .62), (1.28, .34, .64)], .085, iron(), (.15, 1.2, .15))


def m_idle(): mudge()
def m_blink(): mudge("shut")
def m_cheer(): mudge("happy", "up", "open")
def m_wow(): mudge("wide", "face", "o")
def m_sad(): mudge("sad", "hold", "sad")
def m_sleep(): mudge("shut", "hold", "o", lamp=False)
def m_dig(): mudge("wide", "down", "open", pick=True)
def m_gem():
    """For the icon: a stone as big as he is."""
    mudge("wide", "hold", "open"); o = jewel("sapphire", (0, -.62, 1.0), .72, (-.12, .1, 0)); o.scale = (.8, .72, .7)


def logo():
    f = bpy.data.fonts.load(str(pathlib.Path(__file__).resolve().parents[2] / "app/src/main/assets/fonts/LilitaOne.ttf")); g = material("letters", rgb("#ffc23a"), Metallic=.6, Roughness=.25, Emission_Color=rgb("#ffa51e"), Emission_Strength=.42); back = flat("back", "#3a1a5c", .5, .12); x = 0; row = []
    for ch in "SPARKL_DE":
        if ch == "_":
            row.append((None, x, 1.02)); x += 1.08; continue
        w = 0
        for fat, z, mat in ((.03, .12, g), (.115, -.12, back)):
            c = bpy.data.curves.new(ch, "FONT"); c.body = ch; c.font = f; c.size = 1.6; c.extrude = .16; c.offset = fat - .03 if mat is back else -.012; c.bevel_depth = .045; c.bevel_resolution = 0 if mat is g else 3; c.materials.append(mat)
            o = bpy.data.objects.new(ch, c); bpy.context.collection.objects.link(o); bpy.context.view_layer.update()
            if mat is g: w = o.dimensions.x
            row.append((o, x, z))
        x += w + .06
    for o, at, z in row:
        k = (at + .5 - x / 2) / (x / 2); y = .34 * (1 - k * k)
        if o is None: j = gem("diamond"); j.data.materials.append(cut_glass("ruby", .5)); j.location = (at + .5 - x / 2, y + .57, .30); j.scale = (.62,) * 3; bpy.ops.object.select_all(action="DESELECT"); continue
        o.location = (at - x / 2, y, z); o.rotation_euler.z = -.10 * k


SIZES = {"t_" + n: (w, h) for n, w, h in (("lantern", 2, 2), ("key", 3, 2), ("coin", 2, 2), ("teapot", 3, 2), ("ammonite", 2, 2), ("bone", 3, 2), ("trilobite", 2, 3), ("skull", 3, 3), ("bell", 2, 2), ("tusk", 3, 2), ("goblet", 2, 3), ("crown", 3, 2),
    ("compass", 2, 2), ("horseshoe", 2, 2), ("watch", 2, 3), ("orrery", 3, 3), ("hammer", 2, 3), ("ring", 2, 2), ("sword", 3, 2), ("egg", 2, 3), ("mask", 2, 2), ("harp", 2, 3), ("chest", 3, 2), ("heart", 3, 3))}
WALL = ["rock1", "rock2", "rock3", "nugget", "earth1", "earth2", "ember", "geode", "prism", "ice1", "ice2", "cart", "pop"]
EXTRA = ["m_gem", "logo"]
MOODS = ["m_idle", "m_blink", "m_cheer", "m_wow", "m_sad", "m_sleep", "m_dig"]

if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
    for name in sys.argv[2:] or WALL + list(SIZES) + MOODS + EXTRA:
        bpy.ops.wm.read_factory_settings(use_empty=True)
        s = bpy.context.scene; s.render.engine = "CYCLES"; s.cycles.device = "CPU"; s.cycles.samples = 64; s.cycles.use_denoising = True; s.render.film_transparent = True; s.cycles.sample_clamp_indirect = 5; s.view_settings.view_transform = "Standard"
        w = bpy.data.worlds.new("w"); s.world = w; w.use_nodes = True; bg = w.node_tree.nodes["Background"]; bg.inputs["Color"].default_value = (.55, .6, .8, 1); bg.inputs["Strength"].default_value = .35
        c = bpy.data.cameras.new("c"); c.type = "ORTHO"; cam = bpy.data.objects.new("c", c); bpy.context.collection.objects.link(cam); s.camera = cam; cam.location = (0, 0, 9)
        globals()[name]()
        if name in SIZES:
            wide, tall = SIZES[name]; s.render.resolution_x, s.render.resolution_y = int(CELL * wide * .9), int(CELL * tall * .9); c.ortho_scale = max(wide, tall) * (1.2 if name in ("t_compass", "t_lantern") else 1.07); c.sensor_fit = "AUTO"
        elif name == "logo": s.render.resolution_x, s.render.resolution_y = 1100, 380; c.ortho_scale = 8.9; cam.location = (0, .62, 9)
        elif name in MOODS or name == "m_gem": s.render.resolution_x, s.render.resolution_y = 460, 520; c.ortho_scale = 2.94; cam.location = (0, 1.1, 9); cam.rotation_euler = (-math.atan2(1.05, 9), 0, 0)
        elif name.startswith("earth"): s.render.resolution_x = s.render.resolution_y = int(CELL * 1.16); c.ortho_scale = 2.24
        else: s.render.resolution_x = s.render.resolution_y = CELL; c.ortho_scale = 2.1
        light((-4, 5, 7), 2.5, 620, (1, .95, .88)); light((5, 1, 5), 3, 190, (.8, .85, 1)); light((1, -5, 3), 3, 110, (1, .7, .6)); light((2, 5, -4), 3, 380, (.9, .8, 1))
        s.render.filepath = str(out / f"{name}.png"); bpy.ops.render.render(write_still=True); print(name, "done", flush=True)
