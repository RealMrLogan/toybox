"""Digs the six places and the first screen in Blender (as the bpy module).

    python tools/art/caves.py <folder> [names...] [--quick]

Leaves <folder>/<name>-wide.png and <name>-tall.png. The wall of stones covers the middle, so what there is to see stands round the edges.
"""
import math, pathlib, random, sys
import bpy, mathutils
from mathutils import noise, Vector
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from stones import STONES, cut_glass, gem, material, rgb


def collect(o): bpy.context.collection.objects.link(o); return o


def mesh(name, vs, fs, mat, smooth=False):
    me = bpy.data.meshes.new(name); me.from_pydata(vs, [], fs); me.materials.append(mat); me.update()
    if smooth:
        for p in me.polygons: p.use_smooth = True
    return collect(bpy.data.objects.new(name, me))


def rocky(name, dark, pale, rough=.9, glow=None, scale=.6):
    """Stone in two shades, paler where it faces up, with veins that glow if [glow] is a colour."""
    m = material(name, rgb(dark), Roughness=rough); t = m.node_tree; b = t.nodes["Principled BSDF"]
    geo = t.nodes.new("ShaderNodeNewGeometry"); sep = t.nodes.new("ShaderNodeSeparateXYZ"); t.links.new(geo.outputs["Normal"], sep.inputs[0])
    n = t.nodes.new("ShaderNodeTexNoise"); n.inputs["Scale"].default_value = scale; n.inputs["Detail"].default_value = 5; t.links.new(geo.outputs["Position"], n.inputs["Vector"])
    add = t.nodes.new("ShaderNodeMath"); add.operation = "MULTIPLY_ADD"; add.inputs[1].default_value = .45; t.links.new(sep.outputs["Z"], add.inputs[0]); t.links.new(n.outputs[0], add.inputs[2])
    r = t.nodes.new("ShaderNodeValToRGB"); r.color_ramp.elements[0].color = rgb(dark); r.color_ramp.elements[1].color = rgb(pale); r.color_ramp.elements[0].position = .25; r.color_ramp.elements[1].position = .95
    t.links.new(add.outputs[0], r.inputs["Fac"]); t.links.new(r.outputs["Color"], b.inputs["Base Color"])
    if glow:
        v = t.nodes.new("ShaderNodeTexVoronoi"); v.feature = "DISTANCE_TO_EDGE"; v.inputs["Scale"].default_value = .55; t.links.new(geo.outputs["Position"], v.inputs["Vector"])
        e = t.nodes.new("ShaderNodeValToRGB"); e.color_ramp.elements[0].color = rgb(glow); e.color_ramp.elements[1].color = (0, 0, 0, 1); e.color_ramp.elements[0].position = .012; e.color_ramp.elements[1].position = .05
        some = t.nodes.new("ShaderNodeTexNoise"); some.inputs["Scale"].default_value = .33; t.links.new(geo.outputs["Position"], some.inputs["Vector"])
        only = t.nodes.new("ShaderNodeMapRange"); only.inputs["From Min"].default_value = .6; only.inputs["From Max"].default_value = .48; only.inputs["To Max"].default_value = .12; t.links.new(some.outputs[0], only.inputs["Value"])
        far = t.nodes.new("ShaderNodeMath"); t.links.new(v.outputs["Distance"], far.inputs[0]); t.links.new(only.outputs[0], far.inputs[1])
        t.links.new(far.outputs[0], e.inputs["Fac"]); t.links.new(e.outputs["Color"], b.inputs["Emission Color"]); b.inputs["Emission Strength"].default_value = 1.6
    return m


def glowing(name, colour, strength): return material(name, rgb(colour), Emission_Color=rgb(colour), Emission_Strength=strength)


def tunnel(mat, r=4.6, long=34, bump=1.3, floor=-2.3, bend=.012, across=76, along=70, seed=0.0):
    """A cave to look down, along +y. Chunky facets, like something carved."""
    vs, fs = [], []
    for j in range(along + 1):
        y = -3 + long * j / along
        for i in range(across):
            a = 2 * math.pi * i / across; x, z = math.cos(a) * 1.25, math.sin(a)
            p = Vector((x * r, y, z * r)); d = noise.noise(p * .28 + Vector((seed, 0, 0))) * bump + noise.noise(p * .9 + Vector((0, seed, 5))) * bump * .35
            q = [x * (r + d) + bend * max(0, y) ** 2, y + noise.noise(p * 1.1) * .25, z * (r + d)]
            if q[2] < floor: q[2] = floor + (q[2] - floor) * .10
            vs.append(q)
    for j in range(along):
        for i in range(across): a, b = j * across + i, j * across + (i + 1) % across; fs.append([a, b, b + across, a + across])
    return mesh("tunnel", vs, fs, mat)


def boulder(x, y, z, s, mat, seed=0, flat=.8):
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=3, radius=1, location=(0, 0, 0)); o = bpy.context.object
    for v in o.data.vertices: v.co *= 1 + .34 * noise.noise(v.co * 1.3 + Vector((seed * 3.1, 0, 0)))
    m = o.modifiers.new("d", "DECIMATE"); m.ratio = .28
    o.scale = (s, s, s * flat); o.location = (x, y, z); o.rotation_euler = (seed, seed * 2, seed * 3); o.data.materials.append(mat); return o


def crystal(at, tall, r, mat, lean=(0, 0), sides=6, tip=.3):
    vs = []
    for z, k in ((-.3, .86), (tall * (1 - tip), 1.0)): vs += [(math.cos(2 * math.pi * i / sides) * r * k, math.sin(2 * math.pi * i / sides) * r * k, z) for i in range(sides)]
    vs.append((r * .15, 0, tall)); n = sides
    fs = [[i, (i + 1) % n, n + (i + 1) % n, n + i] for i in range(n)] + [[n + i, n + (i + 1) % n, 2 * n] for i in range(n)]
    o = mesh("crystal", vs, fs, mat); o.location = at; o.rotation_euler = (lean[0], lean[1], random.random() * 6); return o


def cluster(at, size, mats, n=7, up=(0, 0)):
    for k in range(n):
        a = random.random() * 6.28; d = random.random() ** .6; tall = size * (1.25 - .7 * d) * random.uniform(.7, 1.1)
        crystal((at[0] + math.cos(a) * d * size * .35, at[1] + math.sin(a) * d * size * .3, at[2]), tall, size * random.uniform(.09, .15), random.choice(mats), (up[0] - math.sin(a) * d * .7, up[1] + math.cos(a) * d * .7))


def box(at, size, mat, turn=(0, 0, 0), bevel=.05):
    bpy.ops.mesh.primitive_cube_add(size=1, location=at, rotation=turn); o = bpy.context.object; o.scale = size
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    b = o.modifiers.new("b", "BEVEL"); b.width = bevel; b.segments = 2; o.data.materials.append(mat); return o


def rod(a, b, r, mat, sides=16):
    a, b = Vector(a), Vector(b); bpy.ops.mesh.primitive_cylinder_add(vertices=sides, radius=r, depth=(b - a).length, location=(a + b) / 2); o = bpy.context.object
    o.rotation_euler = (b - a).to_track_quat("Z", "Y").to_euler(); o.data.materials.append(mat); return o


def bend(points, r, mat, taper=None):
    c = bpy.data.curves.new("bend", "CURVE"); c.dimensions = "3D"; c.bevel_depth = r; c.bevel_resolution = 5; c.use_fill_caps = True
    s = c.splines.new("NURBS"); s.points.add(len(points) - 1); s.use_endpoint_u = True; s.order_u = 4
    for i, (q, p) in enumerate(zip(s.points, points)): q.co = (*p, 1); q.radius = taper[i] if taper else 1
    c.materials.append(mat); return collect(bpy.data.objects.new("bend", c))


def lamp(at, power, colour, size=.25):
    d = bpy.data.lights.new("l", "POINT"); d.energy = power; d.color = rgb(colour)[:3]; d.shadow_soft_size = size; o = collect(bpy.data.objects.new("l", d)); o.location = at; return o


def lantern(at, metal, power=130, size=1.0, hang=1.2):
    x, y, z = at; warm = glowing("flame", "#ffb545", 14)
    rod((x, y, z + .3 * size), (x, y, z + hang), .02, metal)
    for dz, r in ((.3, .13), (-.3, .2)): rod((x, y, z + dz * size), (x, y, z + (dz + .08) * size), r * size, metal)
    for k in range(4): a = math.pi / 4 + k * math.pi / 2; rod((x + math.cos(a) * .17 * size, y + math.sin(a) * .17 * size, z - .3 * size), (x + math.cos(a) * .12 * size, y + math.sin(a) * .12 * size, z + .3 * size), .018 * size, metal)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=.11 * size, location=(x, y, z - .05 * size)); bpy.context.object.data.materials.append(warm); bpy.context.object.visible_shadow = False; lamp((x, y, z - .05), power, "#ffb050", .15)


def heap(at, n, spread, size=.3, names=None):
    names = names or list(STONES); mats = {}
    for k in range(n):
        name = random.choice(names); o = gem(name)
        if name not in mats: mats[name] = cut_glass(name, .5)
        o.data.materials.append(mats[name]); d = random.random() ** .7; a = random.random() * 6.28
        o.scale = [size * random.uniform(.8, 1.2)] * 3; o.location = (at[0] + math.cos(a) * d * spread, at[1] + math.sin(a) * d * spread * .6, at[2] + (1 - d) * spread * .55 + size * .5)
        o.rotation_euler = [random.random() * 6.28 for _ in range(3)]


# ---- The places

def lanterns():
    rock = rocky("rock", "#2b1c2c", "#8a5a4a"); tunnel(rock, seed=1); wood = rocky("wood", "#4a2b18", "#a4693a", scale=2.5); iron = material("iron", rgb("#5b5f6b"), Metallic=1.0, Roughness=.35)
    for y in (3.2, 8, 13.5, 20):
        b = .012 * y * y
        for s in (-1, 1): box((b + s * 4.3, y, .4), (.42, .42, 6.2), wood, (0, s * .06, 0))
        box((b, y, 3.15), (9.4, .5, .5), wood)
        for s in (-1, 1): box((b + s * 3.5, y, 2.35), (.24, .26, 1.9), wood, (0, s * .8, 0)); lantern((b + s * 2.75, y - .1, 1.75), iron, 190 if y < 9 else 260, 1.25)
    for s in (-.7, .7): bend([(s + .012 * y * y, y, -2.12) for y in range(-2, 28, 3)], .06, iron)
    for y in range(0, 26): box((.012 * y * y, y, -2.25), (2.3, .3, .12), wood, (0, 0, .02 * y))
    heap((-3.6, 4.6, -2.3), 26, 1.0, .33); heap((3.9, 5.2, -2.3), 22, .9, .3)
    for i, (x, y, z, s) in enumerate(((-4.9, 3.4, -2, .9), (4.8, 3.9, -2.1, .8), (-3.0, 9, -2.2, .6), (5, 9, -2.1, .8))): boulder(x, y, z, s, rock, i)
    lamp((.012 * 27 ** 2, 26, 0), 1500, "#ff9a40", 1); return "#ffa64d", .10


def bones():
    rock = rocky("rock", "#4a2a1e", "#d08a52"); tunnel(rock, seed=4, bump=1.0); bone = rocky("bone", "#b99b74", "#fff0d2", rough=.55, scale=1.5)
    for j, y in enumerate((2.6, 4.6, 6.9, 9.6, 12.8, 16.5)):
        b = .012 * y * y
        for s in (-1, 1): bend([(b + s * .4, y, 3.5), (b + s * 2.6, y, 3.3), (b + s * 4.1, y - .1, 1.6), (b + s * 4.2, y - .2, -.4), (b + s * 3.2, y - .3, -2.1)], .23, bone, (1, 1.15, 1.1, .9, .35))
        bpy.ops.mesh.primitive_uv_sphere_add(radius=.5, location=(b, y, 3.5)); o = bpy.context.object; o.scale = (1, .8, .7); o.data.materials.append(bone)
        bpy.ops.object.shade_smooth()
    for x, y, z, s in ((-4.0, 3.6, -1.35, .85), (4.4, 6.0, .3, .7), (-4.6, 7.2, .8, .6)):  # ammonites in the walls
        pts = []; rad = []
        for k in range(46): a = k * .42; r = s * math.exp(-k * .062); pts.append((x + math.cos(a) * r, y - .2, z + math.sin(a) * r)); rad.append(math.exp(-k * .062))
        bend(pts, s * .24, bone, rad)
    for i in range(12): x = random.choice((-1, 1)) * random.uniform(2.6, 4.6); y = random.uniform(3, 14); boulder(x + .012 * y * y, y, -2.2, random.uniform(.3, .8), rock, i)
    iron = material("iron", rgb("#6b5140"), Metallic=1.0, Roughness=.4); lantern((-3.1, 3.9, 1.5), iron, 230, 1.3, 2); lantern((3.3, 4.9, 1.3), iron, 230, 1.3, 2)
    lamp((.012 * 24 ** 2, 23, 0), 2200, "#ffc070", 1); lamp((0, 11, 2), 260, "#ffb060", 1); return "#ffc878", .12


def frost():
    rock = rocky("rock", "#12304f", "#9fd4f2", rough=.35); tunnel(rock, seed=9, bump=1.5)
    ice = material("ice", (.45, .8, 1, 1), Roughness=.06, IOR=1.31, Transmission_Weight=.85, Emission_Color=rgb("#4fc0ff"), Emission_Strength=.16); snow = material("snow", rgb("#eaf7ff"), Roughness=.8)
    for k in range(70):
        y = random.uniform(1.8, 18); x = random.uniform(-4.6, 4.6); h = random.uniform(.5, 2.0) * (1.2 if abs(x) > 2.4 else .7)
        bpy.ops.mesh.primitive_cone_add(vertices=7, radius1=h * .13, radius2=.005, depth=h, location=(x + .012 * y * y, y, 3.9 - (x / 4.8) ** 2 * 1.7 - h / 2)); o = bpy.context.object; o.rotation_euler = (math.pi, 0, 0); o.data.materials.append(ice)
    for at, s in (((-3.9, 3.8, -2.2), 2.0), ((4.1, 4.6, -2.2), 1.8), ((-3.6, 8, -2.2), 1.6), ((4.9, 9, -2.2), 1.9), ((-1.5, 14, -2.2), 1.2)): cluster(at, s, [ice], 9)
    for i in range(16): y = random.uniform(2.6, 13); boulder(random.choice((-1, 1)) * random.uniform(2.4, 4.8) + .012 * y * y, y, -2.35, random.uniform(.4, .9), snow, i, .45)
    lamp((-2.6, 3, 1.5), 120, "#8fe0ff", .6); lamp((3, 4, 1), 110, "#b9a6ff", .6); lamp((.6, 10, 1), 320, "#7fd8ff", 1); lamp((.012 * 24 ** 2, 23, 0), 2600, "#a8f0ff", 1); return "#a8e8ff", .14


def lodestone():
    rock = rocky("rock", "#141436", "#5b5fa8", rough=.5); tunnel(rock, seed=13, r=5.4, floor=-2.8); dark = rocky("dark", "#1b1b3e", "#7078c8", rough=.4, glow="#35ffd9")
    for k in range(120):  # basalt columns, highest by the walls
        x = random.uniform(-6, 6); y = random.uniform(2.2, 18)
        if abs(x) < 2.0: continue
        h = (abs(x) - 1.4) * random.uniform(.35, .8); r = .34
        o = crystal((round(x / .62) * .62 + .012 * y * y, round(y / .56) * .56, -2.8), h + .2, r, rock, tip=.02)
    for i, (x, y, z, s) in enumerate(((-3.7, 4.2, 1.6, .7), (3.9, 4.8, 1.9, .8), (-2.6, 7.5, 2.7, .5), (4.6, 7.2, -.1, .55), (-4.4, 6, -.3, .5), (1.8, 11, 2.2, .7), (-1.6, 13, 1.4, .6), (3.0, 3.4, 3.0, .35), (-3.2, 3.2, 3.0, .3))): boulder(x, y, z, s, dark, i + 2, 1.1)
    for z, r in ((0, 1.9), (.0, 2.35)):
        bpy.ops.mesh.primitive_torus_add(major_radius=r, minor_radius=.05, location=(.012 * 20 ** 2, 19, z), rotation=(math.pi / 2, 0, 0), major_segments=64); bpy.context.object.data.materials.append(glowing("ring", "#49ffe0", 8))
    lamp((-3.0, 3, 0), 130, "#43ffd8", .5); lamp((3.2, 3.6, .4), 130, "#a26bff", .5); lamp((.6, 9, 1), 380, "#5a78ff", 1); lamp((.012 * 20 ** 2, 18, 0), 1500, "#43ffe0", 1); return "#7fd0ff", .10


def embers():
    rock = rocky("rock", "#170d12", "#5a3434", rough=.6, glow="#ff4a08"); tunnel(rock, seed=21, bump=1.6); plain = rocky("plain", "#1a1014", "#6a403c", rough=.6); lava = glowing("lava", "#ff6a12", 1.1)
    t = lava.node_tree; b = t.nodes["Principled BSDF"]; n = t.nodes.new("ShaderNodeTexNoise"); n.inputs["Scale"].default_value = 1.6; n.inputs["Detail"].default_value = 6; geo = t.nodes.new("ShaderNodeNewGeometry"); t.links.new(geo.outputs["Position"], n.inputs["Vector"])
    r = t.nodes.new("ShaderNodeValToRGB"); r.color_ramp.elements[0].color = rgb("#8a1500"); r.color_ramp.elements[1].color = rgb("#ffd060"); r.color_ramp.elements[0].position = .35; r.color_ramp.elements[1].position = .7; r.color_ramp.elements.new(.52).color = rgb("#ff5a08"); t.links.new(n.outputs[0], r.inputs["Fac"]); t.links.new(r.outputs["Color"], b.inputs["Emission Color"])
    vs = []; fs = []
    for j in range(40): y = -2 + j * .8; w = 1.5 + .5 * math.sin(y * .7); c = .012 * max(0, y) ** 2 + .5 * math.sin(y * .45); vs += [(c - w, y, -2.12), (c + w, y, -2.12)]
    for j in range(39): fs.append([2 * j, 2 * j + 1, 2 * j + 3, 2 * j + 2])
    mesh("river", vs, fs, lava)
    for x, y in ((-4.3, 5.4), (5.1, 8.2)): bend([(x * 1.06, y, 3.4), (x * .96, y - .3, 2.2), (x * .9, y - .5, 0), (x * .8, y - .7, -2.2)], .3, lava, (.7, 1, 1.1, 1.6))
    for i in range(26): y = random.uniform(2.2, 14); boulder(random.choice((-1, 1)) * random.uniform(2.3, 4.7) + .012 * y * y, y, -2.2, random.uniform(.35, 1.0), plain, i)
    for i in range(18): y = random.uniform(2, 13); x = random.choice((-1, 1)) * random.uniform(2, 4.4); crystal((x + .012 * y * y, y, 3.7 - (x / 4.8) ** 2 * 1.6), random.uniform(.6, 1.6), .22, plain, (math.pi, 0), 5, .8)
    for y in (3, 7, 12): lamp((.012 * y * y, y, -1.6), 240, "#ff7a20", 1)
    lamp((.012 * 24 ** 2, 23, 0), 1700, "#ff8a30", 1); lamp((0, 1.5, 2.6), 60, "#b070ff", 1); return "#ff8a3a", .12


def heart():
    rock = rocky("rock", "#241040", "#7a4bc0", rough=.4); tunnel(rock, seed=33, r=5.2, floor=-2.6)
    def quartz(name, c, e): return material(name, [x ** .7 for x in rgb(c)[:3]] + [1], Roughness=.04, IOR=1.5, Transmission_Weight=.75, Emission_Color=rgb(c), Emission_Strength=e)
    mats = [quartz("a", "#7a1fff", .16), quartz("b", "#c22bff", .14), quartz("c", "#2b3cff", .16), quartz("d", "#ff2ba0", .12)]
    for k in range(60):  # crystals all round, pointing inwards
        a = random.random() * 6.28; y = random.uniform(2.4, 17)
        if y < 6 and abs(math.cos(a)) < .35 and math.sin(a) < 0: continue
        x, z = math.cos(a) * 6.0, max(-2.6, math.sin(a) * 4.6); aim = Vector((-math.cos(a), -.25, -math.sin(a) if z > -2.6 else .9)); q = aim.to_track_quat("Z", "Y").to_euler()
        for m in range(5):
            o = crystal((x + .012 * y * y + random.uniform(-.5, .5), y + random.uniform(-.5, .5), z), random.uniform(.8, 2.5), random.uniform(.14, .3), random.choice(mats)); o.rotation_euler = (q.x + random.uniform(-.35, .35), q.y + random.uniform(-.35, .35), q.z)
    o = gem("ruby"); o.scale = (2.0, 2.0, 2.0); o.rotation_euler = (math.pi / 2, 0, 0); o.location = (.012 * 17 ** 2 - 1.0, 16, .3); o.data.materials.append(glowing("heart", "#ffb648", 3.2))
    lamp((2.4, 14, .3), 1500, "#ffc060", 1); lamp((-3, 3, 1), 130, "#ff8ae0", .5); lamp((3, 3.5, 1), 130, "#8f8aff", .5); lamp((.4, 8, 1.5), 330, "#c08aff", 1); return "#ffd08a", .14


def home():
    """The first screen: a hoard in the lamplight."""
    lanterns(); heap((3.4, 6.4, -2.3), 150, 2.4, .42); heap((-3.4, 8.5, -2.3), 60, 1.6, .4); lamp((2.4, 4.4, 2.4), 260, "#ffd9a0", .4); return "#ffb050", .12


PLACES = {"lanterns": lanterns, "bones": bones, "frost": frost, "lodestone": lodestone, "embers": embers, "heart": heart, "home": home}

if __name__ == "__main__":
    import numpy as np
    from PIL import Image, ImageFilter
    out = pathlib.Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True); quick = "--quick" in sys.argv
    for name in [a for a in sys.argv[2:] if a[0] != "-"] or PLACES:
        bpy.ops.wm.read_factory_settings(use_empty=True); random.seed(7)
        s = bpy.context.scene; s.render.engine = "CYCLES"; s.cycles.device = "CPU"; s.cycles.samples = 16 if quick else 56; s.cycles.use_denoising = True; s.cycles.max_bounces = 7; s.cycles.sample_clamp_indirect = 4; s.cycles.use_adaptive_sampling = True; s.render.use_persistent_data = True
        s.view_settings.view_transform = "AgX"; s.view_settings.look = "AgX - Punchy"; s.view_settings.exposure = .5
        w = bpy.data.worlds.new("w"); s.world = w; w.use_nodes = True; w.node_tree.nodes["Background"].inputs["Color"].default_value = (.02, .02, .05, 1)
        haze, much = PLACES[name](); end = glowing("end", haze, {"heart": .12, "embers": .7}.get(name, 1.1)); bpy.ops.mesh.primitive_plane_add(size=16, location=(.012 * 27 ** 2, 27.5, 0), rotation=(math.pi / 2, 0, 0)); bpy.context.object.data.materials.append(end); haze = np.array(rgb(haze)[:3]) ** (1 / 2.2) * 255
        c = bpy.data.cameras.new("c"); cam = collect(bpy.data.objects.new("c", c)); s.camera = cam; cam.location = (0, -1.6, .1); cam.rotation_euler = (math.pi / 2, 0, -.05)
        for shape, (pw, ph), lens in (("wide", (1344, 840), 21), ("tall", (840, 1344), 21))[:1 if quick else 2]:
            c.lens = lens; c.sensor_fit = "HORIZONTAL" if shape == "wide" else "VERTICAL"; k = 4 if quick else 1
            s.render.resolution_x, s.render.resolution_y = pw // k, ph // k; f = out / f"{name}-{shape}.png"; s.render.filepath = str(f); bpy.ops.render.render(write_still=True)
            im = Image.open(f).convert("RGB"); small = im.resize((im.width // 4, im.height // 4)); a = np.asarray(small).astype(np.float32)
            bright = Image.fromarray((np.clip(a - 150, 0, 255) * 1.7).clip(0, 255).astype(np.uint8))
            bloom = sum(np.asarray(bright.filter(ImageFilter.GaussianBlur(r * im.width / 1920))).astype(np.float32) * g for r, g in ((5, .35), (18, .35), (50, .35)))
            yy, xx = np.mgrid[0:a.shape[0], 0:a.shape[1]]; far = np.exp(-(((xx / a.shape[1] - .58) / .22) ** 2 + ((yy / a.shape[0] - .5) / .24) ** 2))[..., None]
            veil = Image.fromarray((bloom + far * haze * much * 2).clip(0, 255).astype(np.uint8)).resize(im.size, Image.BICUBIC)
            x = 255 - (255 - np.asarray(im).astype(np.uint16)) * (255 - np.asarray(veil).astype(np.uint16)) // 255
            Image.fromarray(x.astype(np.uint8)).save(f)
        print(name, "done", flush=True)
