"""Blows the glass animals in Blender (as the bpy module) and leaves plain pictures of them, without faces, in a folder.

    python tools/art/glass.py <folder> [names...]
"""
import math, pathlib, sys
import bpy, mathutils

SIZE = 640  # pixels; the picture spans -1.04 to 1.04 both ways


def rgb(h):
    """A hex colour in Blender's linear light."""
    c = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c] + [1]


def glass(colour, glow=0.55, clear=0.55, deep=None):
    """Coloured glass, lit from inside: bright where you look into it, deep at the edges."""
    m = bpy.data.materials.new("glass"); m.use_nodes = True
    t = m.node_tree; b = t.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = [c * 0.3 for c in rgb(colour)[:3]] + [1]
    b.inputs["Roughness"].default_value = 0.09
    b.inputs["IOR"].default_value = 1.45
    b.inputs["Transmission Weight"].default_value = clear
    b.inputs["Coat Weight"].default_value = 1.0
    b.inputs["Coat Roughness"].default_value = 0.03
    # Light goes in at the top left and gathers at the bottom right, as it does in real glass.
    shape = t.nodes.new("ShaderNodeNewGeometry"); dot = t.nodes.new("ShaderNodeVectorMath"); dot.operation = "DOT_PRODUCT"
    dot.inputs[1].default_value = (0.42, -0.12, -0.9)
    t.links.new(shape.outputs["Normal"], dot.inputs[0])
    span = t.nodes.new("ShaderNodeMapRange"); span.inputs["From Min"].default_value = -1
    t.links.new(dot.outputs["Value"], span.inputs["Value"])
    ramp = t.nodes.new("ShaderNodeValToRGB"); own = rgb(colour); dark = rgb(deep or colour); e = ramp.color_ramp.elements
    e[0].color = [c * (0.55 if deep else 0.8) for c in dark[:3]] + [1]; e[0].position = 0.04
    e[1].color = [c + (1 - c) * 0.28 for c in own[:3]] + [1]; e[1].position = 0.97
    e.new(0.55).color = own; e.new(0.3).color = [(a + b) / 2 for a, b in zip(own, dark)]
    t.links.new(span.outputs["Result"], ramp.inputs["Fac"])
    t.links.new(ramp.outputs["Color"], b.inputs["Emission Color"])
    b.inputs["Emission Strength"].default_value = glow + 0.22
    return m


def ball(x, z, rx, rz=None, y=0.0, ry=None, turn=0.0):
    rz = rz or rx
    bpy.ops.mesh.primitive_uv_sphere_add(segments=48, ring_count=32, location=(x, y, z), rotation=(0, math.radians(turn), 0))
    o = bpy.context.object; o.scale = (rx, ry or min(rx, rz), rz); return o


def horn(x, z, r, tall, turn=0.0, y=0.0, flat=0.6):
    """A rounded cone: an ear, a tuft or a fin. It grows from (x, z), leaning clockwise by turn."""
    bpy.ops.mesh.primitive_cone_add(vertices=48, radius1=r, radius2=r * 0.16, depth=tall, location=(0, 0, 0))
    o = bpy.context.object
    for v in o.data.vertices: v.co.z += tall / 2
    o.scale = (1, flat, 1); o.rotation_euler = (0, math.radians(turn), 0); o.location = (x, y, z); return o


def melt(parts, material, soft=6, voxel=0.022):
    """Joins the parts into one piece of glass, with soft seams."""
    bpy.ops.object.select_all(action="DESELECT")
    for p in parts: p.select_set(True)
    bpy.context.view_layer.objects.active = parts[0]
    bpy.ops.object.join()
    o = bpy.context.object
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    r = o.modifiers.new("r", "REMESH"); r.mode = "VOXEL"; r.voxel_size = voxel
    s = o.modifiers.new("s", "SMOOTH"); s.factor = 0.5; s.iterations = soft
    bpy.ops.object.modifier_apply(modifier="r"); bpy.ops.object.modifier_apply(modifier="s")
    bpy.ops.object.shade_smooth()
    o.data.materials.clear(); o.data.materials.append(material)
    return o


def tube(points, r, material):
    c = bpy.data.curves.new("tube", "CURVE"); c.dimensions = "3D"; c.bevel_depth = r; c.bevel_resolution = 6; c.use_fill_caps = True
    s = c.splines.new("NURBS"); s.points.add(len(points) - 1); s.use_endpoint_u = True; s.order_u = 4
    for p, (x, y, z) in zip(s.points, points): p.co = (x, y, z, 1)
    o = bpy.data.objects.new("tube", c); bpy.context.collection.objects.link(o); c.materials.append(material)
    return o


def paint(o, material):
    o.data.materials.clear(); o.data.materials.append(material); bpy.ops.object.select_all(action="DESELECT")
    for p in o.data.polygons: p.use_smooth = True
    return o


# ---- The animals. The camera looks along +y, so smaller y is nearer.

def spark():
    m = glass("#ffb81f", 0.95, 0.35, "#ff7a00")
    parts = [ball(0, 0, 0.5, ry=0.42)]
    for i in range(5):
        a = math.radians(72 * i); parts.append(horn(0.2 * math.sin(a), 0.2 * math.cos(a), 0.42, 0.72, 72 * i, flat=0.75))
    melt(parts, m, 14)

def firefly():
    body = glass("#8fe03a", 0.6, 0.4, "#2f8f1e"); wing = glass("#eaffd0", 0.35, 0.8, "#b9f58a")
    for s in (-1, 1): melt([ball(0.45 * s, 0.38, 0.27, 0.48, y=0.18, ry=0.08, turn=38 * s)], wing, 2)
    melt([ball(0, 0.02, 0.56, 0.52), ball(0, -0.36, 0.42, 0.42)], body, 10)
    paint(ball(0, -0.6, 0.31, 0.25, y=-0.05, ry=0.33), glass("#fff27a", 1.5, 0.2, "#ffd21f"))
    for s in (-1, 1): tube([(0.14 * s, -0.1, 0.45), (0.17 * s, -0.12, 0.66), (0.3 * s, -0.12, 0.78)], 0.03, body); paint(ball(0.31 * s, 0.79, 0.075, y=-0.12), glass("#fff27a", 1.3, 0.2))

def ladybird():
    shell = glass("#ff2f3e", 0.6, 0.35, "#a0001c"); dark = glass("#3a1030", 0.25, 0.1, "#1a0618")
    melt([ball(0, 0.02, 0.88, 0.84, ry=0.72)], shell, 3)
    paint(ball(0, -0.3, 0.6, 0.44, y=-0.42, ry=0.36), glass("#ffdcc4", 0.6, 0.1, "#ff9c86"))
    for x, z, r in ((-0.52, 0.32, 0.17), (0.52, 0.32, 0.17), (0, 0.56, 0.16)): paint(ball(x, z, r, y=-0.72 * math.sqrt(max(0, 1 - (x / .88) ** 2 - (z / .84) ** 2)) + 0.02, ry=0.07), dark)
    for x, z in ((-0.74, -0.12), (0.74, -0.12)): paint(ball(x, z, 0.12, y=-0.33, ry=0.12), dark)

def snail():
    shell = glass("#1fd6c8", 0.6, 0.45, "#057a8a"); body = glass("#ffe0a8", 0.6, 0.3, "#f0a050"); swirl = glass("#d8fff6", 0.8, 0.3)
    melt([ball(0.2, 0.16, 0.66, 0.66, y=0.05, ry=0.46)], shell, 3)
    pts = [(0.2 + (0.09 + 0.46 * t) * math.cos(t * 12.2 + 0.5), -0.42 + 0.2 * t * t, 0.16 + (0.09 + 0.46 * t) * math.sin(t * 12.2 + 0.5)) for t in [i / 40 for i in range(41)]]
    tube(pts, 0.052, swirl)
    melt([ball(-0.42, -0.26, 0.4, 0.38, y=-0.22), ball(0.1, -0.62, 0.66, 0.17, y=-0.1, ry=0.3), ball(-0.35, -0.5, 0.34, 0.26, y=-0.15)], body, 10)
    for x, t in ((-0.6, -16), (-0.3, 12)): tube([(x, -0.24, 0.0), (x + 0.01 * t / 4, -0.26, 0.2), (x + 0.03 * t / 4, -0.26, 0.36)], 0.045, body); paint(ball(x + 0.03 * t / 4, 0.38, 0.085, y=-0.26), body)

def bat():
    fur = glass("#8b4dff", 0.6, 0.4, "#3a0fa8"); wing = glass("#5a2bd0", 0.45, 0.5, "#2a0a80"); pink = glass("#ff9ad8", 0.7, 0.2)
    for s in (-1, 1):
        melt([ball(0.5 * s, 0.0, 0.36, 0.34, y=0.16, ry=0.1, turn=20 * s), horn(0.66 * s, 0.12, 0.16, 0.36, 24 * s, y=0.16, flat=0.5),
              ball(0.72 * s, -0.22, 0.17, 0.2, y=0.16, ry=0.08), ball(0.5 * s, -0.36, 0.17, 0.2, y=0.16, ry=0.08)], wing, 5)
        horned = horn(0.3 * s, 0.38, 0.2, 0.42, 16 * s, y=-0.2, flat=0.3); paint(horned, pink); horned.scale = (0.72, 0.3, 0.8); horned.location.y = -0.21
    melt([ball(0, -0.06, 0.58, 0.6, ry=0.52), horn(-0.3, 0.3, 0.25, 0.56, -16), horn(0.3, 0.3, 0.25, 0.56, 16), ball(-0.2, -0.64, 0.14, 0.1, y=-0.15), ball(0.2, -0.64, 0.14, 0.1, y=-0.15)], fur, 8)
    paint(ball(0, -0.42, 0.33, 0.24, y=-0.33, ry=0.2), glass("#c9a6ff", 0.6, 0.2))

def frog():
    skin = glass("#28c76a", 0.55, 0.4, "#067a45"); belly = glass("#e4ffb0", 0.6, 0.2, "#9be07a")
    melt([ball(0, -0.16, 0.84, 0.66, ry=0.6), ball(-0.42, 0.44, 0.3, y=-0.08), ball(0.42, 0.44, 0.3, y=-0.08), ball(-0.62, -0.56, 0.24, 0.2, y=-0.25), ball(0.62, -0.56, 0.24, 0.2, y=-0.25)], skin, 9)
    paint(ball(0, -0.54, 0.46, 0.27, y=-0.36, ry=0.24), belly)
    for s in (-1, 1):
        paint(ball(0.42 * s, 0.46, 0.235, y=-0.22, ry=0.2), glass("#fffbe0", 0.75, 0.1))
        for k in (-1, 0, 1): paint(ball(0.62 * s + 0.1 * k, -0.7, 0.065, y=-0.42), belly)

def fish():
    skin = glass("#ff7a1f", 0.6, 0.4, "#c23200"); fin = glass("#ffc23a", 0.65, 0.6, "#ff8a1f"); belly = glass("#fff0c8", 0.65, 0.2, "#ffc070")
    melt([ball(0.6, 0.18, 0.3, 0.17, y=0.05, ry=0.09, turn=-34), ball(0.6, -0.2, 0.3, 0.17, y=0.05, ry=0.09, turn=34)], fin, 6)
    melt([ball(0.0, 0.54, 0.4, 0.26, y=0.03, ry=0.08, turn=14), ball(0.05, -0.62, 0.22, 0.2, y=0.03, ry=0.07, turn=-30)], fin, 6)
    melt([ball(-0.12, -0.02, 0.76, 0.62, ry=0.5)], skin, 3)
    paint(ball(-0.16, -0.3, 0.58, 0.32, y=-0.14, ry=0.4), belly)
    for x, w in ((0.18, 0.5), (0.42, 0.36)):
        tube([(x + 0.06, -0.12, 0.44 * w / 0.42), (x + 0.0, -0.47 + (0.5 - w) * .9, 0.18), (x + 0.0, -0.47 + (0.5 - w) * .9, -0.12)], 0.05, belly)
    paint(ball(0.02, -0.18, 0.2, 0.13, y=-0.55, ry=0.05, turn=20), fin)

def bunny():
    fur = glass("#ff6fb5", 0.6, 0.4, "#c21f7a"); inner = glass("#ffd6ea", 0.8, 0.2); white = glass("#fff2f8", 0.75, 0.2, "#ffc0de")
    melt([ball(0, -0.26, 0.7, 0.6, ry=0.56), ball(-0.27, 0.42, 0.18, 0.46, ry=0.14, turn=-10), ball(0.27, 0.42, 0.18, 0.46, ry=0.14, turn=10), ball(-0.36, -0.74, 0.22, 0.13, y=-0.3), ball(0.36, -0.74, 0.22, 0.13, y=-0.3)], fur, 8)
    for s in (-1, 1): paint(ball(0.275 * s, 0.45, 0.095, 0.32, y=-0.1, ry=0.07, turn=10 * s), inner)
    paint(ball(0, -0.62, 0.36, 0.2, y=-0.42, ry=0.16), white)

def owl():
    feather = glass("#2f7bff", 0.55, 0.4, "#0a2fa8"); wing = glass("#1a55d8", 0.5, 0.35, "#07227a"); disc = glass("#d6ecff", 0.75, 0.15, "#8ec5ff"); gold = glass("#ffb52e", 0.9, 0.2, "#ff8a00")
    melt([ball(0, -0.08, 0.74, 0.78, ry=0.6), horn(-0.42, 0.36, 0.24, 0.5, -20), horn(0.42, 0.36, 0.24, 0.5, 20)], feather, 8)
    for s in (-1, 1):
        melt([ball(0.7 * s, -0.24, 0.17, 0.42, y=-0.05, ry=0.28, turn=-8 * s)], wing, 3)
        paint(ball(0.28 * s, 0.2, 0.31, y=-0.42, ry=0.18), disc)
    for r, z in ((3, -0.34), (2, -0.52), (1, -0.68)):
        for i in range(r): paint(ball((i - (r - 1) / 2) * 0.25, z, 0.1, 0.08, y=-0.6 * math.sqrt(max(0.05, 1 - ((z + .08) / .78) ** 2)) + 0.02, ry=0.05), disc)
    b = horn(0, 0.12, 0.1, 0.2, 180, y=-0.64, flat=0.8); paint(b, gold)

def cat():
    fur = glass("#b03cff", 0.55, 0.4, "#5a0aa0"); inner = glass("#ffb0e8", 0.8, 0.2); stripe = glass("#7a14d0", 0.35, 0.3, "#40067a"); white = glass("#ffe8ff", 0.7, 0.2, "#e8a8ff")
    melt([ball(0, -0.12, 0.84, 0.7, ry=0.6), horn(-0.5, 0.26, 0.31, 0.58, -20), horn(0.5, 0.26, 0.31, 0.58, 20)], fur, 7)
    for s in (-1, 1):
        e = horn(0.51 * s, 0.38, 0.18, 0.36, 20 * s, y=-0.13, flat=0.35); paint(e, inner)
        for k, z in enumerate((-0.12, -0.3)): tube([(0.8 * s, -0.12, z + 0.03), (0.7 * s, -0.3, z), (0.6 * s, -0.42, z - 0.01)], 0.035, stripe)
    for x in (-0.17, 0, 0.17): tube([(x, -0.33, 0.55 - abs(x) * .2), (x * 0.95, -0.44, 0.44 - abs(x) * .2), (x * 0.9, -0.52, 0.32 + abs(x) * .2)], 0.038, stripe)
    paint(ball(0, -0.44, 0.33, 0.2, y=-0.5, ry=0.14), white)

def moon():
    o = melt([ball(0, 0, 0.93)], glass("#ffe9a8", 0.85, 0.15, "#ffb44a"), 1)
    pit = glass("#f2c26a", 0.7, 0.1, "#d89030")
    for x, z, r in ((-0.52, 0.46, 0.17), (0.2, 0.68, 0.1), (0.66, 0.16, 0.12), (0.5, -0.56, 0.18), (-0.62, -0.36, 0.12), (-0.14, -0.72, 0.1)):
        y = -math.sqrt(max(0, 0.93 ** 2 - x * x - z * z))
        n = (x / 0.93, y / 0.93, z / 0.93)
        bpy.ops.mesh.primitive_torus_add(major_radius=r, minor_radius=r * 0.16, major_segments=48, location=[c * 0.915 for c in (x / .93, y / .93, z / .93)])
        t = bpy.context.object; t.rotation_euler = mathutils.Vector(n).to_track_quat("Z", "Y").to_euler(); paint(t, glass("#fff6cf", 0.9, 0.1))
        bpy.ops.mesh.primitive_uv_sphere_add(radius=r * 0.96, location=[c * 0.915 for c in n]); d = bpy.context.object
        d.scale = (1, 1, 0.16); d.rotation_euler = t.rotation_euler; paint(d, pit)

def soot():
    m = glass("#3b3550", 0.12, 0.0, "#15101f")
    m.node_tree.nodes["Principled BSDF"].inputs["Roughness"].default_value = 0.6
    m.node_tree.nodes["Principled BSDF"].inputs["Coat Weight"].default_value = 0.15
    parts = [ball(0, 0, 0.72)]
    for i in range(11): a = i * 2.4; z = 0.62 * math.sin(a) ; parts.append(ball(0.62 * math.cos(a), z, 0.2 + 0.05 * (i % 3), y=-0.25 + 0.12 * (i % 4)))
    melt(parts, m, 3)

def prism():
    """A cut gem: flat faces, every colour."""
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=0.95); o = bpy.context.object
    o.rotation_euler = (0.35, 0.2, 0.3)
    bpy.ops.object.modifier_add(type="BEVEL"); o.modifiers[-1].width = 0.05; o.modifiers[-1].segments = 3
    hues = ["#ff5a7a", "#ff9d3a", "#ffe14a", "#6bea6a", "#3fd6ff", "#5b7bff", "#b85cff", "#ff7ad9"]
    for h in hues: o.data.materials.append(glass(h, 0.75, 0.35, h))
    for i, p in enumerate(o.data.polygons): p.material_index = i * 3 % len(hues)

def luna():
    """Luna the moth from the front, wings open; they are drawn in two halves so that they can beat."""
    wing = glass("#7dffc4", 0.42, 0.5, "#1c9a86"); eye = glass("#ffd6f2", 0.9, 0.2, "#ff8ad0"); rim = glass("#ff9ad0", 0.8, 0.3)
    s = 1
    melt([ball(0.5, 0.36, 0.5, 0.31, ry=0.11, turn=-26), ball(0.36, -0.14, 0.34, 0.29, ry=0.11, turn=20), ball(0.47, -0.44, 0.12, 0.33, ry=0.1, turn=-12), ball(0.58, -0.76, 0.14, 0.16, ry=0.1, turn=-24)], wing, 30, 0.013)
    paint(ball(0.56, 0.4, 0.125, y=-0.11, ry=0.04), eye); paint(ball(0.38, -0.14, 0.085, y=-0.11, ry=0.04), eye)
    tube([(0.04, -0.08, 0.26), (0.3, -0.08, 0.62), (0.72, -0.08, 0.86), (0.98, -0.08, 0.66), (0.95, -0.06, 0.52)], 0.04, rim)

def lunabody():
    fur = glass("#fff0dc", 0.62, 0.2, "#e8a284"); leaf = glass("#8af0c0", 0.7, 0.3)
    melt([ball(0, 0.18, 0.44, 0.42), ball(0, -0.36, 0.3, 0.44)], fur, 8)
    for s in (-1, 1): tube([(0.12 * s, -0.1, 0.5), (0.24 * s, -0.12, 0.74), (0.44 * s, -0.12, 0.84)], 0.03, leaf); melt([ball(0.4 * s, 0.8, 0.17, 0.09, y=-0.12, ry=0.04, turn=-30 * s)], leaf, 3)

def gear():
    m = glass("#ffb347", 0.5, 0.45, "#b85a10"); hub = glass("#ffe6b0", 0.7, 0.2)
    parts = [ball(0, 0, 0.8, ry=0.3)] + [ball(0.84 * math.cos(a), 0.84 * math.sin(a), 0.13, ry=0.2) for a in [i * math.pi / 6 for i in range(12)]]
    melt(parts, m, 3)
    for i in range(6): a = i * math.pi / 3; paint(ball(0.48 * math.cos(a), 0.48 * math.sin(a), 0.13, y=-0.24, ry=0.05), glass("#7a3208", 0.3, 0.2))
    paint(ball(0, 0, 0.24, y=-0.24, ry=0.16), hub)

def peg():
    melt([ball(0, 0, 0.94)], glass("#7fb8ff", 0.45, 0.6, "#2a55b0"), 1)


def studio():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene
    bpy.ops.preferences.addon_enable(module="cycles")
    s.render.engine = "CYCLES"; s.cycles.device = "CPU"; s.cycles.samples = 24; s.cycles.use_denoising = True; s.cycles.max_bounces = 8
    s.render.film_transparent = True; s.cycles.film_transparent_glass = False
    s.render.resolution_x = s.render.resolution_y = SIZE; s.render.image_settings.color_mode = "RGBA"
    s.view_settings.view_transform = "Standard"
    w = bpy.data.worlds.new("w"); s.world = w; w.use_nodes = True
    w.node_tree.nodes["Background"].inputs[0].default_value = (0.10, 0.12, 0.28, 1); w.node_tree.nodes["Background"].inputs[1].default_value = 0.9
    cam = bpy.data.cameras.new("c"); cam.type = "ORTHO"; cam.ortho_scale = 2.08
    c = bpy.data.objects.new("c", cam); c.location = (0, -6, 0); c.rotation_euler = (math.pi / 2, 0, 0); s.collection.objects.link(c); s.camera = c
    for place, power, size, colour in (((-2.4, -3.4, 3.4), 210, 1.6, (1, 0.97, 0.9)), ((3, -2, -1.6), 70, 2.4, (0.6, 0.75, 1)), ((0.5, 2.6, 2.8), 260, 2.5, (1, 0.85, 0.95))):
        l = bpy.data.lights.new("l", "AREA"); l.energy = power; l.size = size; l.color = colour
        o = bpy.data.objects.new("l", l); o.location = place
        o.rotation_euler = (-mathutils.Vector(place)).to_track_quat("-Z", "Y").to_euler(); s.collection.objects.link(o)


ALL = [spark, firefly, ladybird, snail, bat, frog, fish, bunny, owl, cat, moon, soot, prism, luna, lunabody, gear, peg]

if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]).resolve(); out.mkdir(parents=True, exist_ok=True)
    for make in ALL:
        if len(sys.argv) > 2 and make.__name__ not in sys.argv[2:]: continue
        studio(); make()
        bpy.context.scene.render.filepath = str(out / f"{make.__name__}.png")
        bpy.ops.render.render(write_still=True)
