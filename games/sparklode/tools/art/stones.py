"""Cuts the stones and renders them turning, in Blender (as the bpy module).

    python tools/art/stones.py <folder> [brilliant seaglass gilded starlit] [--still]

Leaves <folder>/<cut>/<stone>-<turn>.png. tools/make_art.py packs them.
"""
import math, pathlib, sys
import bpy, mathutils

SIZE = 160          # pixels, for what is one cell wide in the game
TURNS = 24
STONES = {  # colour, and how it's cut
    "ruby": "#ff1230", "amber": "#ff7a00", "topaz": "#ffd000", "emerald": "#00c853", "sapphire": "#1477ff", "amethyst": "#a524ff", "diamond": "#eaf6ff",
}


def rgb(h):
    c = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    return [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c] + [1]


def ring(n, r, turn=0.0): return [(r * math.cos(turn + 2 * math.pi * k / n), r * math.sin(turn + 2 * math.pi * k / n)) for k in range(n)]


def rounded(corners, cut):
    """Cuts every corner off, so that each becomes two."""
    out = []
    for i, p in enumerate(corners):
        a, b = corners[i - 1], corners[(i + 1) % len(corners)]
        for q in (a, b): d = math.dist(p, q); out.append((p[0] + (q[0] - p[0]) * cut / d, p[1] + (q[1] - p[1]) * cut / d))
    return out


def heart():
    out = []
    for k in range(18):
        t = 2 * math.pi * (k + .5) / 18
        out.append((0.057 * 16 * math.sin(t) ** 3, 0.06 * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)) + .09))
    return out[::-1]


def drop():
    out = [(0, .98)]
    for k in range(13): a = math.radians(28 - k * (180 + 56) / 12); out.append((.74 * math.cos(a), .74 * math.sin(a) - .22))
    return out[::-1]


OUTLINES = {
    "ruby": heart(), "amber": ring(6, .95, math.pi / 6), "topaz": rounded([(0, -.98), (.86, 0), (0, .98), (-.86, 0)], .16),
    "emerald": rounded([(-.74, -.9), (.74, -.9), (.74, .9), (-.74, .9)], .3), "sapphire": drop(),
    "amethyst": rounded([(-.96, -.74), (.96, -.74), (0, .96)], .34), "diamond": ring(16, .9, math.pi / 16),
}


def gem(name):
    """Crown, girdle and pavilion on an outline. The facets between are triangles, every other row turned half a step, as a cutter would."""
    o = OUTLINES[name]; n = len(o); step = name in ("emerald",)
    cx = sum(p[0] for p in o) / n; cy = sum(p[1] for p in o) / n
    def at(k, s, half=0.0):
        a, b = o[k % n], o[(k + 1) % n]; x, y = a[0] + (b[0] - a[0]) * half, a[1] + (b[1] - a[1]) * half
        return cx + (x - cx) * s, cy + (y - cy) * s
    rows = [(.56, .40, 0), (.80, .29, 0 if step else .5), (1, .07, 0), (1, -.05, 0), (.62, -.36, 0 if step else .5), (.2, -.66, 0)]
    vs, fs = [], []
    for s, z, half in rows: vs += [(*at(k, s, half), z) for k in range(n)]
    fs.append([k for k in range(n)])
    for r in range(len(rows) - 1):
        ha, hb = rows[r][2], rows[r + 1][2]
        for k in range(n):
            a, a2, b, b2 = r * n + k, r * n + (k + 1) % n, (r + 1) * n + k, (r + 1) * n + (k + 1) % n
            if ha == hb: fs.append([a, b, b2, a2])
            elif hb > ha: fs += [[a, b, a2], [a2, b, b2]]
            else: fs += [[a, b, b2], [a, b2, a2]]
    m = len(vs); vs.append((cx, cy, -.72)); last = (len(rows) - 1) * n
    for k in range(n): fs.append([last + k, m, last + (k + 1) % n])
    me = bpy.data.meshes.new(name); me.from_pydata(vs, [], fs); me.update(); ob = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(ob)
    bpy.context.view_layer.objects.active = ob; ob.select_set(True)
    bpy.ops.object.mode_set(mode="EDIT"); bpy.ops.mesh.select_all(action="SELECT"); bpy.ops.mesh.normals_make_consistent(inside=False); bpy.ops.object.mode_set(mode="OBJECT"); ob.select_set(False)
    return ob


def pebble(name, puff=.34):
    """The same outline, worn smooth by the sea."""
    ob = gem(name)
    for v in ob.data.vertices: v.co.z *= .62 if v.co.z > 0 else .42
    b = ob.modifiers.new("r", "REMESH"); b.mode = "VOXEL"; b.voxel_size = .035
    s = ob.modifiers.new("s", "SMOOTH"); s.factor = .5; s.iterations = 14
    s2 = ob.modifiers.new("d", "SUBSURF"); s2.levels = 1; s2.render_levels = 1
    ob.scale = (1.06, 1.06, 1.1)
    for p in ob.data.polygons: p.use_smooth = True
    return ob


def material(name, colour, **inputs):
    m = bpy.data.materials.new(name); m.use_nodes = True; b = m.node_tree.nodes["Principled BSDF"]; b.inputs["Base Color"].default_value = colour
    for k, v in inputs.items(): b.inputs[k.replace("_", " ")].default_value = v
    return m


def cut_glass(name, glow=.34):
    """Clear coloured stone. A little light of its own keeps it bright on a dark wall, stronger where a facet faces up and to the left."""
    c = rgb(STONES[name]); white = name == "diamond"
    m = material(name, [x ** (.35 if white else .85) * (.9 if white else 1) for x in c[:3]] + [1], Roughness=0.0, IOR=1.62, Transmission_Weight=1.0, Specular_IOR_Level=.8)
    t = m.node_tree; b = t.nodes["Principled BSDF"]
    geo = t.nodes.new("ShaderNodeNewGeometry"); dot = t.nodes.new("ShaderNodeVectorMath"); dot.operation = "DOT_PRODUCT"; dot.inputs[1].default_value = (-.45, .55, .7)
    t.links.new(geo.outputs["True Normal"], dot.inputs[0])
    ramp = t.nodes.new("ShaderNodeValToRGB"); e = ramp.color_ramp.elements
    deep = [x * (.10 if white else .06) for x in c[:3]]; light = [x + (1 - x) * .45 for x in c[:3]]
    e[0].position = .1; e[0].color = deep + [1]; e[1].position = .98; e[1].color = light + [1]; mid = e.new(.7); mid.color = [x * (.45 if white else .8) for x in c[:3]] + [1]
    t.links.new(dot.outputs["Value"], ramp.inputs["Fac"]); t.links.new(ramp.outputs["Color"], b.inputs["Emission Color"])
    b.inputs["Emission Strength"].default_value = glow * (.75 if white else 1)
    return m


def light(where, size, power, colour=(1, 1, 1)):
    d = bpy.data.lights.new("l", "AREA"); d.energy = power; d.size = size; d.color = colour
    o = bpy.data.objects.new("l", d); bpy.context.collection.objects.link(o); o.location = where
    o.rotation_euler = (-mathutils.Vector(where)).to_track_quat("-Z", "Y").to_euler(); return o


def studio(samples):
    """Light boxes for the facets to mirror, against a dark room, and a camera straight above."""
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene; s.render.engine = "CYCLES"; s.cycles.device = "CPU"; s.cycles.samples = samples; s.cycles.use_denoising = True
    s.cycles.max_bounces = 14; s.cycles.transmission_bounces = 14; s.cycles.caustics_refractive = True; s.cycles.sample_clamp_indirect = 6
    s.render.film_transparent = True; s.cycles.film_transparent_glass = False; s.render.resolution_x = s.render.resolution_y = SIZE; s.view_settings.view_transform = "Standard"; s.render.threads_mode = "AUTO"
    s.render.use_persistent_data = True
    w = bpy.data.worlds.new("w"); s.world = w; w.use_nodes = True; t = w.node_tree; bg = t.nodes["Background"]
    # Bands of light and dark all round, so that a turning facet flashes.
    co = t.nodes.new("ShaderNodeTexCoord"); wave = t.nodes.new("ShaderNodeTexChecker"); wave.inputs["Scale"].default_value = 5.0
    wave.inputs["Color1"].default_value = (.9, .95, 1, 1); wave.inputs["Color2"].default_value = (.02, .02, .05, 1)
    t.links.new(co.outputs["Generated"], wave.inputs["Vector"]); t.links.new(wave.outputs["Color"], bg.inputs["Color"]); bg.inputs["Strength"].default_value = .55
    light((-3, 3.4, 4.5), 1.4, 300); light((3.4, -1.5, 4), 2.0, 60, (1, .9, .8)); light((0, -3, -4), 4, 110, (.8, .9, 1))
    c = bpy.data.cameras.new("c"); c.type = "ORTHO"; c.ortho_scale = 2.2; o = bpy.data.objects.new("c", c); bpy.context.collection.objects.link(o); o.location = (0, 0, 6); s.camera = o


def dress(name, cut):
    """All the parts of one stone in one cut."""
    c = rgb(STONES[name])
    if cut == "seaglass":
        o = pebble(name); m = material(name, [x * .8 for x in c[:3]] + [1], Roughness=.38, IOR=1.4, Transmission_Weight=.25, Coat_Weight=.6, Coat_Roughness=.2)
        b = m.node_tree.nodes["Principled BSDF"]; 
        # Light that has gone in at the top left gathers at the other side.
        t = m.node_tree; geo = t.nodes.new("ShaderNodeNewGeometry"); dot = t.nodes.new("ShaderNodeVectorMath"); dot.operation = "DOT_PRODUCT"; dot.inputs[1].default_value = (.5, -.62, .15)
        ramp = t.nodes.new("ShaderNodeValToRGB"); e = ramp.color_ramp.elements; e[0].color = [x * .02 for x in c[:3]] + [1]; e[1].color = [x + (1 - x) * .3 for x in c[:3]] + [1]; e[0].position = .15
        t.links.new(geo.outputs["Normal"], dot.inputs[0]); t.links.new(dot.outputs["Value"], ramp.inputs["Fac"]); t.links.new(ramp.outputs["Color"], b.inputs["Emission Color"])
        b.inputs["Emission Strength"].default_value = .15 if name == "diamond" else .5; o.data.materials.append(m); return [o]
    o = gem(name); parts = [o]
    if cut == "brilliant": o.data.materials.append(cut_glass(name))
    if cut == "gilded":
        o.scale = (.80, .80, .95); o.data.materials.append(cut_glass(name, .36))
        gold = material("gold", rgb("#ffb52e"), Metallic=1.0, Roughness=.16); b = gold.node_tree.nodes["Principled BSDF"]; b.inputs["Emission Color"].default_value = rgb("#ff9a10"); b.inputs["Emission Strength"].default_value = .12
        cu = bpy.data.curves.new("rim", "CURVE"); cu.dimensions = "3D"; cu.bevel_depth = .085; cu.bevel_resolution = 3; sp = cu.splines.new("POLY"); pts = OUTLINES[name]; sp.points.add(len(pts) - 1); sp.use_cyclic_u = True
        for q, (x, y) in zip(sp.points, pts): q.co = (x * .9, y * .9, .02, 1)
        r = bpy.data.objects.new("rim", cu); bpy.context.collection.objects.link(r); cu.materials.append(gold); parts.append(r)
        n = len(pts)
        for k in range(0, n, max(1, n // 6)):
            bpy.ops.mesh.primitive_uv_sphere_add(segments=16, ring_count=10, radius=.115, location=(pts[k][0] * .86, pts[k][1] * .86, .1)); b = bpy.context.object; b.data.materials.append(gold); parts.append(b)
            for f in b.data.polygons: f.use_smooth = True
    if cut == "starlit":  # dark glass with its edges lit from inside
        o.data.materials.append(material(name, [x * .25 for x in c[:3]] + [1], Roughness=.04, IOR=1.5, Metallic=.35, Coat_Weight=1.0))
        b = o.data.materials[0].node_tree.nodes["Principled BSDF"]; b.inputs["Emission Color"].default_value = c; b.inputs["Emission Strength"].default_value = .16
        w = o.copy(); w.data = o.data.copy(); bpy.context.collection.objects.link(w); w.data.materials.clear()
        e = material("edge", c, Roughness=1.0); b = e.node_tree.nodes["Principled BSDF"]; b.inputs["Emission Color"].default_value = [x + (1 - x) * .35 for x in c[:3]] + [1]; b.inputs["Emission Strength"].default_value = 1.5
        w.data.materials.append(e); wi = w.modifiers.new("w", "WIREFRAME"); wi.thickness = .055; wi.use_even_offset = False; parts.append(w)
    return parts


if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1]); cuts = [a for a in sys.argv[2:] if not a.startswith("--")] or ["brilliant", "seaglass", "gilded", "starlit"]; turns = 1 if "--still" in sys.argv else TURNS
    for cut in cuts:
        (out / cut).mkdir(parents=True, exist_ok=True)
        for name in STONES:
            studio(48); parts = dress(name, cut)
            hub = bpy.data.objects.new("hub", None); bpy.context.collection.objects.link(hub)
            for p in parts: p.parent = hub
            for k in range(turns):
                hub.rotation_euler = (math.radians(-9), 2 * math.pi * k / TURNS + math.radians(7), 0)  # a little off straight, so that the facets differ
                bpy.context.scene.render.filepath = str(out / cut / f"{name}-{k:02}.png"); bpy.ops.render.render(write_still=True)
        print(cut, "done")
