"""Painted wood in Blender: the paint with the grain showing through, the shapes everything is turned and sawn from, and the workbench."""
import math, random
import bpy, mathutils

RNG = random.Random(1)
RAW = "#d9a869"  # beech, where the paint has worn off


def rgb(h, k=1.0):
    c = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return [min(1, k * (x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4)) for x in c] + [1]


def paint(colour, size=1.0, along="X", bare=0.0, gloss=0.32, worn=0.75, glow=0.0):
    """A coat of paint. The grain runs [along] an axis, edges are [worn] down to the wood, and [bare] wood has no paint at all."""
    m = bpy.data.materials.new("paint"); m.use_nodes = True
    t = m.node_tree; n, l = t.nodes, t.links; b = n["Principled BSDF"]
    def node(kind, **v):
        x = n.new("ShaderNode" + kind)
        for k, a in v.items(): x.inputs[k.replace("_", " ")].default_value = a
        return x
    where = node("TexCoord"); stretch = node("Mapping"); s = {"X": (.7, 7, 7), "Y": (7, .7, 7), "Z": (7, 7, .7)}[along]
    stretch.inputs["Scale"].default_value = [a / size for a in s]; stretch.inputs["Location"].default_value = [RNG.random() * 9 for _ in range(3)]
    l.new(where.outputs["Object"], stretch.inputs["Vector"])
    grain = node("TexNoise", Scale=2.4, Detail=5.0, Roughness=.62, Distortion=.6); l.new(stretch.outputs["Vector"], grain.inputs["Vector"])
    ramp = node("ValToRGB"); e = ramp.color_ramp.elements; e[0].position, e[1].position = .34, .66; k = .62 if bare else .86
    e[0].color = rgb(colour, k); e[1].color = rgb(colour, 1.12 if bare else 1.05); l.new(grain.outputs["Fac"], ramp.inputs["Fac"]); out = ramp.outputs["Color"]
    if worn and not bare:
        geo = node("NewGeometry"); edge = node("ValToRGB"); edge.color_ramp.elements[0].position = .545; edge.color_ramp.elements[1].position = .60; l.new(geo.outputs["Pointiness"], edge.inputs["Fac"])
        spots = node("TexNoise", Scale=5.0 / size, Detail=3.0); l.new(where.outputs["Object"], spots.inputs["Vector"]); some = node("MapRange"); some.inputs["From Min"].default_value = .46; some.inputs["From Max"].default_value = .62; l.new(spots.outputs["Fac"], some.inputs["Value"])
        both = n.new("ShaderNodeMath"); both.operation = "MULTIPLY"; l.new(edge.outputs["Color"], both.inputs[0]); l.new(some.outputs["Result"], both.inputs[1])
        much = n.new("ShaderNodeMath"); much.operation = "MULTIPLY"; much.inputs[1].default_value = worn; l.new(both.outputs[0], much.inputs[0])
        mix = n.new("ShaderNodeMix"); mix.data_type = "RGBA"; l.new(much.outputs[0], mix.inputs["Factor"]); l.new(out, mix.inputs[6]); mix.inputs[7].default_value = rgb(RAW); out = mix.outputs[2]
    bump = node("Bump", Strength=.16 if not bare else .25, Distance=.02 * size); l.new(grain.outputs["Fac"], bump.inputs["Height"]); l.new(bump.outputs["Normal"], b.inputs["Normal"])
    l.new(out, b.inputs["Base Color"]); b.inputs["Roughness"].default_value = .6 if bare else gloss; b.inputs["Specular IOR Level"].default_value = .4
    if not bare: b.inputs["Coat Weight"].default_value = .35; b.inputs["Coat Roughness"].default_value = .18
    if glow: l.new(out, b.inputs["Emission Color"]); b.inputs["Emission Strength"].default_value = glow
    return m

def bare(colour=RAW, along="X", size=1.0): return paint(colour, size, along, bare=1.0)
def ink(colour="#231a1c"): return paint(colour, worn=0, gloss=.22)


# ---- Shapes. The camera looks along +y, so smaller y is nearer. z is up.

def _done(o, m, smooth=True):
    o.data.materials.clear(); o.data.materials.append(m)
    if smooth:
        for p in o.data.polygons: p.use_smooth = True
    return o

def _turn(a): return [math.radians(v) for v in a]

def ball(m, x, y, z, r, ry=None, rz=None, turn=(0, 0, 0)):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=40, ring_count=24, location=(x, y, z), rotation=_turn(turn)); o = bpy.context.object
    _done(o, m); o.scale = (r, ry or r, rz or r); return o

def ring(m, x, y, z, r, thick, turn=(0, 0, 0), flat=1.0):
    bpy.ops.mesh.primitive_torus_add(major_radius=r, minor_radius=thick, major_segments=48, minor_segments=16, location=(x, y, z), rotation=_turn(turn)); o = bpy.context.object
    _done(o, m); o.scale = (1, flat, 1); return o

def cone(m, x, y, z, r, top, tall, turn=(0, 0, 0), soft=.03, sides=48):
    """Turned on a lathe: a peg, a wheel or a spike. It stands on (x, y, z)."""
    bpy.ops.mesh.primitive_cone_add(vertices=sides, radius1=r, radius2=max(top, .004), depth=tall, location=(0, 0, 0)); o = bpy.context.object
    for v in o.data.vertices: v.co.z += tall / 2
    if soft:
        s = o.modifiers.new("b", "BEVEL"); s.width = min(soft, tall * .45, r * .6); s.segments = 4; s.limit_method = "ANGLE"; s.angle_limit = .6; bpy.ops.object.modifier_apply(modifier="b")
    _done(o, m, sides > 8); o.location = (x, y, z); o.rotation_euler = _turn(turn)
    if sides > 8: bpy.ops.object.shade_auto_smooth(angle=.7) if hasattr(bpy.ops.object, "shade_auto_smooth") else None
    return o

def block(m, x, y, z, w, d, h, soft=.04, turn=(0, 0, 0)):
    """Sawn and sanded, with its middle at (x, y, z)."""
    bpy.ops.mesh.primitive_cube_add(size=1, location=(x, y, z), rotation=_turn(turn)); o = bpy.context.object
    o.scale = (w, d, h); bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    s = o.modifiers.new("b", "BEVEL"); s.width = min(soft, w * .48, d * .48, h * .48); s.segments = 4; bpy.ops.object.modifier_apply(modifier="b"); return _done(o, m)

def cutout(m, points, x, y, z, thick=.12, soft=.03, turn=(0, 0, 0)):
    """A flat shape fretsawn from board: [points] go round it, across and up."""
    c = bpy.data.curves.new("cut", "CURVE"); c.dimensions = "2D"; c.fill_mode = "BOTH"; c.extrude = thick / 2 - soft; c.bevel_depth = soft; c.bevel_resolution = 2
    s = c.splines.new("POLY"); s.points.add(len(points) - 1); s.use_cyclic_u = True
    for p, q in zip(s.points, points): p.co = (q[0], q[1], 0, 1)
    o = bpy.data.objects.new("cut", c); bpy.context.collection.objects.link(o); c.materials.append(m); a = _turn(turn); o.location = (x, y, z); o.rotation_euler = (math.pi / 2 + a[0], a[1], a[2]); return o

def dowel(m, points, r, taper=0.0):
    """A bent rod through the points."""
    c = bpy.data.curves.new("rod", "CURVE"); c.dimensions = "3D"; c.bevel_depth = r; c.bevel_resolution = 5; c.use_fill_caps = True; c.resolution_u = 10
    s = c.splines.new("NURBS"); s.points.add(len(points) - 1); s.use_endpoint_u = True; s.order_u = min(4, len(points))
    for i, (p, q) in enumerate(zip(s.points, points)): p.co = (*q, 1); p.radius = 1 - taper * i / (len(points) - 1)
    o = bpy.data.objects.new("rod", c); bpy.context.collection.objects.link(o); c.materials.append(m); return o

def words(m, text, font, size, x, y, z, deep=.05, turn=(0, 0, 0), soft=.02):
    c = bpy.data.curves.new("t", "FONT"); c.body = text; c.font = font; c.size = size; c.extrude = deep; c.bevel_depth = soft; c.bevel_resolution = 4; c.resolution_u = 8; c.align_x = "CENTER"; c.align_y = "CENTER"
    o = bpy.data.objects.new("t", c); bpy.context.collection.objects.link(o); c.materials.append(m); a = _turn(turn); o.location = (x, y, z); o.rotation_euler = (math.pi / 2 + a[0], a[1], a[2]); return o


# ---- The workbench

LIFT = 30  # degrees the camera looks down

def begin(size, span, foot, samples=32, high=None, see_through=True, lift=None, middle=0.0):
    """An empty bench. The picture is [span] units wide, and the ground at (middle, 0) is [foot] units above its lower edge."""
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene; bpy.ops.preferences.addon_enable(module="cycles")
    s.render.engine = "CYCLES"; s.cycles.device = "CPU"; s.cycles.samples = samples; s.cycles.use_denoising = True; s.cycles.max_bounces = 4; s.cycles.use_adaptive_sampling = True
    s.render.film_transparent = see_through; s.render.resolution_x = size; s.render.resolution_y = high or size; s.render.image_settings.color_mode = "RGBA"; s.view_settings.view_transform = "Standard"
    w = bpy.data.worlds.new("w"); s.world = w; w.use_nodes = True; w.node_tree.nodes["Background"].inputs[0].default_value = (.80, .82, .92, 1); w.node_tree.nodes["Background"].inputs[1].default_value = .62
    cam = bpy.data.cameras.new("c"); cam.type = "ORTHO"; cam.ortho_scale = span * max(1, (high or size) / size); cam.clip_end = 400
    c = bpy.data.objects.new("c", cam); a = math.radians(LIFT if lift is None else lift); tall = span * (high or size) / size; up = tall / 2 - foot
    # Moves up in the plane of the picture.
    c.location = (middle, -60 * math.cos(a) + up * math.sin(a), 60 * math.sin(a) + up * math.cos(a)); c.rotation_euler = (math.pi / 2 - a, 0, 0); s.collection.objects.link(c); s.camera = c
    sun((-2.4, -2.6, 4.4), 2.9, 9, (1, .95, .87)); sun((3.5, -2, 1.5), .55, 40, (.85, .9, 1)); sun((1, 4, 3), .9, 25, (1, .93, .9))
    return s

def sun(place, power, size, colour):
    l = bpy.data.lights.new("l", "SUN"); l.energy = power; l.angle = math.radians(size); l.color = colour
    o = bpy.data.objects.new("l", l); o.rotation_euler = (-mathutils.Vector(place)).to_track_quat("-Z", "Y").to_euler(); bpy.context.scene.collection.objects.link(o)

def pose(turn=0.0, big=1.0, lean=0.0, up=0.0, tip=0.0):
    """Turns, leans and lifts all that has been made, about the ground under it."""
    e = bpy.data.objects.new("e", None); bpy.context.scene.collection.objects.link(e)
    for o in list(bpy.context.scene.objects):
        if o.type in ("MESH", "CURVE", "FONT") and o.parent is None: o.parent = e
    e.scale = (big,) * 3; e.rotation_euler = (math.radians(tip), math.radians(lean), math.radians(turn)); e.location = (0, 0, up); return e

def shoot(path): bpy.context.scene.render.filepath = str(path); bpy.ops.render.render(write_still=True)
