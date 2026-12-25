"""Modelling clay in Blender: the material with its fingerprints, the shapes everything is built from, and the studio."""
import math, random
import bpy, mathutils

RNG = random.Random(1)
BOIL = [0]  # which take this is: each is modelled again a little differently, so that the clay seems alive


def rgb(h):
    c = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c] + [1]


def clay(colour, dry=0.0, glow=0.0, size=1.0, prints=1.0, rough=0.5, marble=None):
    """Soft clay with fingerprints; [dry] adds cracks and dust, [marble] a second colour half mixed in."""
    m = bpy.data.materials.new("clay"); m.use_nodes = True
    t = m.node_tree; n, l = t.nodes, t.links; b = n["Principled BSDF"]
    def node(kind, **v):
        x = n.new("ShaderNode" + kind)
        for k, a in v.items(): x.inputs[k.replace("_", " ")].default_value = a
        return x
    where = node("TexCoord"); shift = node("Mapping"); shift.inputs["Location"].default_value = [BOIL[0] * 0.37 + RNG.random() * 3 for _ in range(3)]
    l.new(where.outputs["Object"], shift.inputs["Vector"]); at = shift.outputs["Vector"]
    # Colour: never quite even.
    blotch = node("TexNoise", Scale=2.6 / size, Detail=3.0); l.new(at, blotch.inputs["Vector"])
    ramp = node("ValToRGB"); own = rgb(colour); e = ramp.color_ramp.elements
    other = rgb(marble) if marble else own
    e[0].position, e[1].position = (0.46, 0.54) if marble else (0.3, 0.72)
    e[0].color = [c * (1 if marble else 0.86) for c in own[:3]] + [1]; e[1].color = [min(1, c * (1 if marble else 1.08) + (0 if marble else .008)) for c in other[:3]] + [1]
    l.new(blotch.outputs["Fac"], ramp.inputs["Fac"]); colour_out = ramp.outputs["Color"]
    # Height: lumps, fingerprints in patches, grain.
    lumps = node("TexNoise", Scale=5.0 / size, Detail=2.0); l.new(at, lumps.inputs["Vector"])
    ridges = node("TexWave", Scale=13.0 / size, Distortion=5.0, Detail=1.0); ridges.wave_type = "RINGS"; ridges.inputs["Detail Scale"].default_value = 0.8; l.new(at, ridges.inputs["Vector"])
    patch = node("TexNoise", Scale=2.2 / size); l.new(at, patch.inputs["Vector"])
    mask = node("MapRange"); mask.inputs["From Min"].default_value = 0.5; mask.inputs["From Max"].default_value = 0.62; l.new(patch.outputs["Fac"], mask.inputs["Value"])
    def maths(op, a, c):
        x = n.new("ShaderNodeMath"); x.operation = op
        for i, v in enumerate((a, c)):
            if isinstance(v, (int, float)): x.inputs[i].default_value = v
            else: l.new(v, x.inputs[i])
        return x.outputs[0]
    height = maths("ADD", lumps.outputs["Fac"], maths("MULTIPLY", maths("MULTIPLY", ridges.outputs["Fac"], mask.outputs["Result"]), 0.22 * prints))
    if dry:
        cells = node("TexVoronoi", Scale=3.3 / size); cells.feature = "DISTANCE_TO_EDGE"
        warp = node("TexNoise", Scale=4.0 / size); l.new(at, warp.inputs["Vector"]); mix = n.new("ShaderNodeMix"); mix.data_type = "VECTOR"; mix.inputs["Factor"].default_value = 0.16
        l.new(at, mix.inputs[4]); l.new(warp.outputs["Color"], mix.inputs[5]); l.new(mix.outputs[1], cells.inputs["Vector"])
        crack = node("MapRange"); crack.inputs["From Max"].default_value = 0.035; l.new(cells.outputs["Distance"], crack.inputs["Value"])
        height = maths("ADD", height, maths("MULTIPLY", crack.outputs["Result"], 0.7 * dry))
        dark = n.new("ShaderNodeMix"); dark.data_type = "RGBA"; dark.inputs[6].default_value = [c * 0.32 for c in own[:3]] + [1]; l.new(crack.outputs["Result"], dark.inputs["Factor"]); l.new(colour_out, dark.inputs[7]); colour_out = dark.outputs[2]
        if glow:
            back = maths("SUBTRACT", 1.0, crack.outputs["Result"]); b.inputs["Emission Color"].default_value = rgb("#ff6a10"); l.new(maths("MULTIPLY", back, glow), b.inputs["Emission Strength"])
    elif glow: l.new(colour_out, b.inputs["Emission Color"]); b.inputs["Emission Strength"].default_value = glow
    bump = node("Bump", Strength=0.55, Distance=0.035 * size); l.new(height, bump.inputs["Height"]); l.new(bump.outputs["Normal"], b.inputs["Normal"])
    l.new(colour_out, b.inputs["Base Color"])
    b.inputs["Roughness"].default_value = 0.8 if dry else rough
    b.inputs["Subsurface Weight"].default_value = 0.0 if dry else 0.12; b.inputs["Subsurface Radius"].default_value = (0.12, 0.07, 0.05); b.inputs["Subsurface Scale"].default_value = 0.35
    b.inputs["Specular IOR Level"].default_value = 0.25 if dry else 0.42
    return m


# ---- Shapes. The camera looks along +y, so smaller y is nearer. z is up.

def _done(o, m, wobble=0.0):
    o.data.materials.clear(); o.data.materials.append(m)
    for p in o.data.polygons: p.use_smooth = True
    if wobble:
        k = [RNG.uniform(-wobble, wobble) for _ in range(9)]
        for v in o.data.vertices:
            x, y, z = v.co; v.co = (x + k[0] * math.sin(3 * z + k[1] * 90) * abs(x), y + k[2] * math.sin(3 * x + k[3] * 90) * abs(y), z + k[4] * math.sin(3 * x + k[5] * 90) * abs(z))
    return o

def ball(m, x, y, z, r, ry=None, rz=None, turn=(0, 0, 0), wobble=0.12):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=40, ring_count=24, location=(x, y, z), rotation=[math.radians(a) for a in turn]); o = bpy.context.object
    _done(o, m, wobble); o.scale = (r, ry or r, rz or r); return o

def ring(m, x, y, z, r, thick, turn=(0, 0, 0), flat=1.0):
    bpy.ops.mesh.primitive_torus_add(major_radius=r, minor_radius=thick, major_segments=48, minor_segments=16, location=(x, y, z), rotation=[math.radians(a) for a in turn]); o = bpy.context.object
    _done(o, m, 0.05); o.scale = (1, flat, 1); return o

def cone(m, x, y, z, r, top, tall, turn=(0, 0, 0), soft=0.05):
    """A pot, a leg or a horn: it stands on (x, y, z)."""
    bpy.ops.mesh.primitive_cone_add(vertices=48, radius1=r, radius2=top, depth=tall, location=(0, 0, 0)); o = bpy.context.object
    for v in o.data.vertices: v.co.z += tall / 2
    if soft:
        o.modifiers.new("b", "BEVEL").width = min(soft, tall * .45); o.modifiers[-1].segments = 4; o.modifiers[-1].limit_method = "ANGLE"; bpy.ops.object.modifier_apply(modifier="b")
    _done(o, m); o.location = (x, y, z); o.rotation_euler = [math.radians(a) for a in turn]; return o

def block(m, x, y, z, w, d, h, soft=0.09, turn=(0, 0, 0), wobble=0.05):
    """A soft-edged brick with its middle at (x, y, z)."""
    bpy.ops.mesh.primitive_cube_add(size=1, location=(x, y, z), rotation=[math.radians(a) for a in turn]); o = bpy.context.object
    o.scale = (w, d, h); bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    s = o.modifiers.new("b", "BEVEL"); s.width = min(soft, w * .48, d * .48, h * .48); s.segments = 5; bpy.ops.object.modifier_apply(modifier="b")
    s = o.modifiers.new("s", "SUBSURF"); s.subdivision_type = "SIMPLE"; s.levels = 2; bpy.ops.object.modifier_apply(modifier="s")
    return _done(o, m, wobble)

def rope(m, points, r, taper=False):
    """A rolled worm of clay through the points."""
    c = bpy.data.curves.new("rope", "CURVE"); c.dimensions = "3D"; c.bevel_depth = r; c.bevel_resolution = 5; c.use_fill_caps = True; c.resolution_u = 10
    s = c.splines.new("NURBS"); s.points.add(len(points) - 1); s.use_endpoint_u = True; s.order_u = min(4, len(points))
    for i, (p, q) in enumerate(zip(s.points, points)): p.co = (*q, 1); p.radius = (1 - .75 * i / (len(points) - 1)) if taper else 1
    o = bpy.data.objects.new("rope", c); bpy.context.collection.objects.link(o); c.materials.append(m); return o

def cut(o, x, y, z, r):
    """Bites a ball out of a shape."""
    bpy.ops.mesh.primitive_uv_sphere_add(segments=24, ring_count=16, radius=r, location=(x, y, z)); k = bpy.context.object
    s = o.modifiers.new("c", "BOOLEAN"); s.object = k; s.operation = "DIFFERENCE"; bpy.context.view_layer.objects.active = o; bpy.ops.object.modifier_apply(modifier="c"); bpy.data.objects.remove(k); return o

def eyes(lid, x, y, z, r, apart, blink=False, cross=0.0, look=(0.0, 0.0), pupil=0.55, sleepy=0.0):
    """Two balls of white with a black pupil, and a lid of the body's clay. (x, y, z) is between them."""
    white = clay("#fbf6ea", size=.4, prints=0, rough=.3); black = clay("#1c1622", size=.3, prints=0, rough=.25)
    for s in (-1, 1):
        cx = x + s * apart
        if blink:
            ball(lid, cx, y, z, r * 1.06, r * .8, r * 1.06, wobble=0); rope(black, [(cx - r * .7, y - r * .72, z), (cx, y - r * .9, z - r * .28), (cx + r * .7, y - r * .72, z)], r * .1); continue
        ball(white, cx, y, z, r, r * .75, r, wobble=0)
        px, pz = cx + look[0] * r - s * r * .12, z + look[1] * r
        ball(black, px, y - r * .52, pz, r * pupil, r * .32, r * pupil, wobble=0); ball(white, px - r * .18, y - r * .82, pz + r * .22, r * .16, r * .08, r * .16, wobble=0)
        if cross or sleepy:
            o = ball(lid, cx, y - r * .04, z + r * (.72 - sleepy * .55), r * 1.12, r * .92, r * .62, wobble=0); o.rotation_euler = (0, math.radians(-cross * 24 * s), 0)

def mouth(kind, x, y, z, w):
    black = clay("#3a1420", size=.3, prints=0)
    if kind == "smile": rope(black, [(x - w, y, z + w * .35), (x - w * .5, y - .02, z - w * .2), (x + w * .5, y - .02, z - w * .2), (x + w, y, z + w * .35)], w * .16)
    elif kind == "flat": rope(black, [(x - w, y, z), (x, y - .02, z + w * .1), (x + w, y, z)], w * .16)
    elif kind == "open": ball(black, x, y, z, w, w * .35, w * .8, wobble=0); ball(clay("#e8607a", prints=0), x, y - w * .22, z - w * .38, w * .55, w * .2, w * .3, wobble=0)
    elif kind == "teeth":
        ball(black, x, y, z, w, w * .4, w * .62, wobble=0); t = clay("#f6ecd2", size=.3, prints=0)
        for i, k in enumerate((-.5, .08, .55)): block(t, x + w * k, y - w * .3, z + w * (.32 if i != 1 else -.34), w * .34, w * .22, w * .36, soft=.01)
    elif kind == "shut": rope(black, [(x - w, y, z - w * .1), (x - w * .3, y - .02, z + w * .1), (x + w * .3, y - .02, z - w * .1), (x + w, y, z + w * .1)], w * .18)


# ---- The studio

LIFT = 22  # degrees the camera looks down

def begin(size, span, foot, samples=24, high=None, see_through=True):
    """An empty table. The picture is [span] tiles wide, with the middle of the tile [foot] tiles above its lower edge."""
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene; bpy.ops.preferences.addon_enable(module="cycles")
    s.render.engine = "CYCLES"; s.cycles.device = "CPU"; s.cycles.samples = samples; s.cycles.use_denoising = True; s.cycles.max_bounces = 4; s.cycles.use_adaptive_sampling = True
    s.render.film_transparent = see_through; s.render.use_persistent_data = True
    s.render.resolution_x = size; s.render.resolution_y = high or size; s.render.image_settings.color_mode = "RGBA"; s.view_settings.view_transform = "Standard"
    w = bpy.data.worlds.new("w"); s.world = w; w.use_nodes = True; w.node_tree.nodes["Background"].inputs[0].default_value = (.62, .68, .86, 1); w.node_tree.nodes["Background"].inputs[1].default_value = .62
    cam = bpy.data.cameras.new("c"); cam.type = "ORTHO"; cam.ortho_scale = span * max(1, (high or size) / size); cam.clip_end = 200
    c = bpy.data.objects.new("c", cam); a = math.radians(LIFT); tall = span * (high or size) / size; up = (tall / 2 - foot) / math.cos(a)
    c.location = (0, -20 * math.cos(a), up + 20 * math.sin(a)); c.rotation_euler = (math.pi / 2 - a, 0, 0); s.collection.objects.link(c); s.camera = c
    return s

def sun(place, power, size, colour):
    l = bpy.data.lights.new("l", "SUN"); l.energy = power; l.angle = math.radians(size); l.color = colour
    o = bpy.data.objects.new("l", l); o.rotation_euler = (-mathutils.Vector(place)).to_track_quat("-Z", "Y").to_euler(); bpy.context.scene.collection.objects.link(o)

def lights(): sun((-2.6, -3, 4.2), 3.0, 12, (1, .95, .86)); sun((3.5, -2, 1.5), .7, 40, (.8, .86, 1)); sun((1, 4, 3), 1.2, 25, (1, .9, .95))

def pose(turn=0.0, wide=1.0, tall=1.0, lean=0.0, up=0.0, big=1.0):
    """Turns, squashes and lifts all that has been made, about the middle of the tile."""
    e = bpy.data.objects.new("e", None); bpy.context.scene.collection.objects.link(e)
    for o in list(bpy.context.scene.objects):
        if o.type in ("MESH", "CURVE") and o.parent is None: o.parent = e
    e.scale = (wide * big, wide * big, tall * big); e.rotation_euler = (0, math.radians(lean), math.radians(turn)); e.location = (0, 0, up)

def shoot(path): bpy.context.scene.render.filepath = str(path); bpy.ops.render.render(write_still=True)
