"""Sugar paste: cakes and guests are drawn flat, in parts that each have a colour and a height, and Blender lights them.

A part is a skia path on a square of 1000 units. Together the parts say how high every point is, what colour it is
and how much it shines. [Work.bake] makes a real surface of that and photographs it from straight above, so that a
shape on the screen is exactly the shape in the game's rules."""
import math
import numpy as np, skia
from scipy import ndimage

SIZE = 1000   # units, and pixels of the maps
THICK = 100.0 # how high a cake stands before anything lies on it

def rgb(h): return np.array([int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)], np.float32)
def linear(c): c = np.asarray(c, np.float32); return np.where(c <= .04045, c / 12.92, ((np.maximum(c, 0) + .055) / 1.055) ** 2.4)

# ---- Shapes

def path(*pts, shut=True):
    p = skia.Path(); p.moveTo(*pts[0])
    for q in pts[1:]: p.lineTo(*q)
    if shut: p.close()
    return p

def smooth(*pts, shut=True, pull=.5):
    """A soft curve through the points."""
    n = len(pts); p = skia.Path(); p.moveTo(*pts[0])
    g = (lambda i: pts[i % n]) if shut else (lambda i: pts[min(max(i, 0), n - 1)])
    for i in range(n if shut else n - 1):
        a, b, c, d = g(i - 1), g(i), g(i + 1), g(i + 2); k = pull / 3
        p.cubicTo(b[0] + (c[0] - a[0]) * k, b[1] + (c[1] - a[1]) * k, c[0] - (d[0] - b[0]) * k, c[1] - (d[1] - b[1]) * k, *c)
    if shut: p.close()
    return p

def oval(x, y, rx, ry=None, turn=0):
    ry = ry or rx; p = skia.Path(); p.addOval(skia.Rect(-rx, -ry, rx, ry)); return moved(p, x, y, turn)

def box(x, y, w, h, r=20, turn=0):
    """A round-cornered box with its middle at x, y."""
    p = skia.Path(); p.addRoundRect(skia.Rect(-w / 2, -h / 2, w / 2, h / 2), r, r); return moved(p, x, y, turn)

def moved(p, x=0, y=0, turn=0, scale=1, flip=False):
    m = skia.Matrix(); m.preTranslate(x, y); m.preRotate(turn); m.preScale(-scale if flip else scale, scale); q = skia.Path(); p.transform(m, q); return q

def star(x, y, r, inner=.5, points=5, turn=-90):
    return path(*[(x + (r if i % 2 == 0 else r * inner) * math.cos(math.radians(turn + i * 180 / points)), y + (r if i % 2 == 0 else r * inner) * math.sin(math.radians(turn + i * 180 / points))) for i in range(points * 2)])

def rod(p, w, flat=False):
    """What a round brush [w] wide paints along the path, or a list of points."""
    if isinstance(p, (list, tuple)): p = smooth(*p, shut=False) if len(p) > 2 else path(*p, shut=False)
    k = skia.Paint(Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeCap=skia.Paint.kButt_Cap if flat else skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join)
    q = skia.Path(); k.getFillPath(p, q); return q

def soft(p, r):
    """The shape with its corners rounded off."""
    return skia.Path(p) if r <= 0 else ("soft", p, r)

def join(*ps):
    out = ps[0]
    for q in ps[1:]: out = skia.Op(out, q, skia.PathOp.kUnion_PathOp)
    return out
def minus(a, *ps):
    for q in ps: a = skia.Op(a, q, skia.PathOp.kDifference_PathOp)
    return a
def both(a, b): return skia.Op(a, b, skia.PathOp.kIntersect_PathOp)

def raster(p, size=SIZE):
    """How much of each pixel the shape covers, 0 to 1."""
    if isinstance(p, np.ndarray): return p
    if isinstance(p, tuple):
        m = raster(p[1], size); d = ndimage.gaussian_filter(m, p[2]); return np.clip((d - .5) * p[2] * 1.6 + .5, 0, 1)
    s = skia.Surface(size, size); c = s.getCanvas(); c.clear(0); c.scale(size / SIZE, size / SIZE); c.drawPath(p, skia.Paint(AntiAlias=True, Color=0xffffffff)); return s.toarray()[..., 3].astype(np.float32) / 255

def noise(scale, seed=1, octaves=3, size=SIZE):
    """Soft clouds between 0 and 1, about [scale] units across."""
    g = np.random.default_rng(seed); out = 0; total = 0
    for o in range(octaves):
        s = max(2, scale / 2 ** o); n = int(size / s) + 4; a = g.random((n, n)).astype(np.float32)
        a = ndimage.zoom(a, size / (n - 3), order=3)[:size, :size]; out = out + a / 2 ** o; total += 1 / 2 ** o
    out = out / total; return np.clip((out - .5) * 1.6 + .5, 0, 1)

def scatter(shape, n, apart, seed=1, inset=10):
    """Up to [n] points in the shape, no two closer than [apart]."""
    m = raster(shape); d = ndimage.distance_transform_edt(m > .5); g = np.random.default_rng(seed); out = []
    for _ in range(n * 40):
        x, y = g.random(2) * (SIZE - 1)
        if d[int(y), int(x)] > inset and all((x - a) ** 2 + (y - b) ** 2 > apart ** 2 for a, b in out): out.append((float(x), float(y)))
        if len(out) == n: break
    return out

# ---- What it's all put together on

YY, XX = np.mgrid[0:SIZE, 0:SIZE].astype(np.float32)

class Work:
    def __init__(self):
        self.h = np.zeros((SIZE, SIZE), np.float32); self.colour = np.zeros((SIZE, SIZE, 3), np.float32); self.shine = np.full((SIZE, SIZE), .4, np.float32)
        self.metal = np.zeros((SIZE, SIZE), np.float32); self.mask = np.zeros((SIZE, SIZE), np.float32)

    def put(self, shape, colour, up=14, round=None, rough=.4, metal=0., level=False, to=None, fade="v", grow=True, bump=0, grain=26, seed=3):
        """Lays a part on what is there. [up]: how much higher, or lower if it's under 0; [round]: how wide its rounded edge is;
        [level]: flat, whatever is under it; [to]: a second colour that the first one fades into; [bump]: lumps in it, [grain] units across."""
        m = raster(shape); inside = m > .5
        if not inside.any(): return self
        r = round if round is not None else max(abs(up) * 1.1, 4)
        d = ndimage.distance_transform_edt(inside); k = np.clip(d / max(r, 1), 0, 1); prof = np.sqrt(np.clip(1 - (1 - k) ** 2, 0, 1))
        # A big part hides what it lies on, and only follows it softly.
        under = ndimage.gaussian_filter(self.h, 26) if up >= 36 else self.h
        if level: under = np.where(inside, float(np.median(self.h[inside & (self.mask > .5)])) if (inside & (self.mask > .5)).any() else 0, self.h)
        rise = up * prof
        if bump: rise = rise + (noise(grain, seed) - .5) * bump * np.clip(d / 12, 0, 1)
        self.h = np.where(inside, under + rise, self.h)
        c = rgb(colour)[None, None] if isinstance(colour, str) else colour
        if to is not None:
            ys, xs = np.nonzero(inside)
            t = {"v": (YY - ys.min()) / max(1, np.ptp(ys)), "h": (XX - xs.min()) / max(1, np.ptp(xs)), "o": 1 - d / max(1, d.max())}[fade]
            t = np.clip(t, 0, 1)[..., None]; c = linear_mix(c, rgb(to)[None, None], t)
        a = m[..., None]; self.colour = self.colour * (1 - a) + np.broadcast_to(c, self.colour.shape) * a
        self.shine = np.where(inside, rough, self.shine); self.metal = np.where(inside, metal, self.metal)
        if grow: self.mask = np.maximum(self.mask, m)
        return self

    def tint(self, shape, colour, strength=1.0):
        """Paint only: the height stays. Never outside what is there."""
        a = (raster(shape) * strength)[..., None]; self.colour = self.colour * (1 - a) + (rgb(colour)[None, None] if isinstance(colour, str) else colour) * a; return self

    def groove(self, line, w=6, deep=7, colour=None, strength=.55):
        """A line pressed in with a tool."""
        m = raster(rod(line, w)); self.h -= ndimage.gaussian_filter(m, w * .3) * deep
        if colour: self.tint(ndimage.gaussian_filter(m, w * .15), colour, strength)
        return self

    def stitches(self, line, colour, w=5, dash=16, gap=11, up=4):
        k = skia.Paint(Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeCap=skia.Paint.kRound_Cap, PathEffect=skia.DashPathEffect.Make([dash, gap], 0))
        q = skia.Path(); k.getFillPath(smooth(*line, shut=False) if isinstance(line, (list, tuple)) else line, q); return self.put(q, colour, up, w * .5, grow=False)

    def speckle(self, shape, colour, n, r, seed=1, up=0, apart=None):
        g = np.random.default_rng(seed); q = skia.Path()
        for x, y in scatter(shape, n, apart or r * 3, seed, r): q.addPath(oval(x, y, r * (.6 + .7 * g.random()), r * (.6 + .7 * g.random()), g.random() * 180))
        return self.put(q, colour, up, r, grow=False) if up else self.tint(q, colour)

    def finish(self, edge=30):
        """Stands it on its cake: a rounded edge all round, and the tiny unevenness of sugar paste."""
        # One solid shape: no holes in it, and nothing so thin that a knife would never meet it.
        m = ndimage.binary_fill_holes(self.mask > .5); ball = np.hypot(*np.mgrid[-14:15, -14:15]) <= 14
        m = ndimage.binary_opening(np.pad(m, 20), ball)[20:-20, 20:-20]; bits, n = ndimage.label(m)
        if n > 1: m = bits == 1 + int(np.argmax(ndimage.sum(m, bits, range(1, n + 1))))
        hole = m & (self.mask <= .5); self.mask = np.where(m, np.clip(ndimage.gaussian_filter(m.astype(np.float32), 1.4) * 1.5 - .25, .51, 1), 0) * m
        if hole.any(): i = ndimage.distance_transform_edt(hole, return_distances=False, return_indices=True); self.colour = np.where(hole[..., None], self.colour[i[0], i[1]] * .3, self.colour); self.h = np.where(hole, 0, self.h)
        d = ndimage.gaussian_filter(ndimage.distance_transform_edt(self.mask > .5), 2.2); k = np.clip(d / edge, 0, 1)
        self.h = ndimage.gaussian_filter(self.h, .8)
        base = THICK * (.55 + .45 * np.sqrt(np.clip(1 - (1 - k) ** 2, 0, 1)))
        self.h = np.where(self.mask > .5, base + self.h * np.clip(d / 9, 0, 1) + (noise(60, 5) - .5) * 5 + (noise(9, 8, 2) - .5) * .5 * np.clip((self.shine - .06) / .1, 0, 1), 0)
        return self

    def outline(self):
        """The edge as the game's rules know it: "x,y x,y ..."."""
        import contourpy, shapely
        rings = contourpy.contour_generator(z=np.pad(ndimage.gaussian_filter(self.mask, 1.5), 2)).lines(.5); a = shapely.Polygon(max(rings, key=len) - 1.5).simplify(1.6); return " ".join(f"{x:.1f},{y:.1f}" for x, y in list(a.exterior.coords)[:-1])

    def bake(self, file, px=800, samples=40, light=1.0):
        """Photographs it. Colours run on past the edge, so that the edge never shows a line of nothing."""
        idx = ndimage.distance_transform_edt(self.mask < .6, return_distances=False, return_indices=True)
        self.colour = self.colour[idx[0], idx[1]]
        img = photograph(self.h, self.colour, self.shine, self.metal, self.mask, px, samples, light)
        from PIL import Image
        a = np.asarray(Image.fromarray((self.mask * 255).astype(np.uint8)).resize((px, px), Image.LANCZOS))
        out = Image.fromarray(np.dstack([img, a])); out.save(file, quality=88, method=6) if str(file).endswith("webp") else out.save(file)
        return out

def linear_mix(a, b, t): return a * (1 - t) + b * t


# ---- The camera

def photograph(h, colour, rough, metal, mask, px, samples, light=1.0, soft_edge=True, soft=.18):
    import bpy, tempfile, os
    from PIL import Image
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene; bpy.ops.preferences.addon_enable(module="cycles")
    s.render.engine = "CYCLES"; s.cycles.device = "CPU"; s.cycles.samples = samples; s.cycles.use_denoising = True; s.cycles.max_bounces = 5; s.cycles.use_adaptive_sampling = True
    s.view_settings.view_transform = "Standard"; s.render.resolution_x = s.render.resolution_y = px; s.render.film_transparent = True
    n = h.shape[0]
    # The surface: a point for each pixel, 10 metres across.
    k = 10 / n; z = np.where(mask > .5, h, h.min() if soft_edge else h) * k
    yy, xx = np.mgrid[0:n, 0:n]; co = np.empty((n * n, 3), np.float32); co[:, 0] = (xx.ravel() + .5) * k - 5; co[:, 1] = 5 - (yy.ravel() + .5) * k; co[:, 2] = z.ravel()
    i = (yy[:-1, :-1] * n + xx[:-1, :-1]).ravel(); quads = np.stack([i, i + n, i + n + 1, i + 1], 1).astype(np.int32)
    keep = np.maximum.reduce([mask.ravel()[quads[:, j]] for j in range(4)]) > 0; quads = quads[keep]
    me = bpy.data.meshes.new("m"); me.vertices.add(n * n); me.vertices.foreach_set("co", co.ravel())
    me.loops.add(quads.size); me.loops.foreach_set("vertex_index", quads.ravel()); me.polygons.add(len(quads)); me.polygons.foreach_set("loop_start", np.arange(0, quads.size, 4, dtype=np.int32))
    me.polygons.foreach_set("use_smooth", np.ones(len(quads), bool)); me.update(calc_edges=True)
    a = me.color_attributes.new("c", "FLOAT_COLOR", "POINT"); a.data.foreach_set("color", np.dstack([linear(colour), np.ones((n, n))]).astype(np.float32).ravel())
    a = me.color_attributes.new("r", "FLOAT_COLOR", "POINT"); a.data.foreach_set("color", np.dstack([rough, metal, np.zeros((n, n)), np.ones((n, n))]).astype(np.float32).ravel())
    o = bpy.data.objects.new("o", me); bpy.context.collection.objects.link(o)
    m = bpy.data.materials.new("m"); m.use_nodes = True; t = m.node_tree; b = t.nodes["Principled BSDF"]
    c = t.nodes.new("ShaderNodeAttribute"); c.attribute_name = "c"; t.links.new(c.outputs["Color"], b.inputs["Base Color"])
    r = t.nodes.new("ShaderNodeAttribute"); r.attribute_name = "r"; sep = t.nodes.new("ShaderNodeSeparateColor"); t.links.new(r.outputs["Color"], sep.inputs["Color"]); t.links.new(sep.outputs[0], b.inputs["Roughness"]); t.links.new(sep.outputs[1], b.inputs["Metallic"])
    b.inputs["Subsurface Weight"].default_value = soft; b.inputs["Subsurface Radius"].default_value = (.2, .1, .07); b.inputs["Subsurface Scale"].default_value = .5; b.inputs["Specular IOR Level"].default_value = .5
    b.inputs["Coat Weight"].default_value = .25; b.inputs["Coat Roughness"].default_value = .25
    me.materials.append(m)
    w = bpy.data.worlds.new("w"); s.world = w; w.use_nodes = True; w.node_tree.nodes["Background"].inputs[0].default_value = (.86, .9, 1, 1); w.node_tree.nodes["Background"].inputs[1].default_value = .42 * light
    def lamp(x, y, z, size, power, tone):
        l = bpy.data.lights.new("l", "AREA"); l.size = size; l.energy = power * light; l.color = tone; q = bpy.data.objects.new("l", l); bpy.context.collection.objects.link(q); q.location = (x, y, z)
        import mathutils; q.rotation_euler = (-mathutils.Vector((x, y, z))).to_track_quat("-Z", "Y").to_euler()
    lamp(-6.5, 7, 7.5, 3.2, 1500, (1, .95, .87)); lamp(8, -2, 6, 5, 190, (.8, .88, 1)); lamp(-1, -8, 5, 3, 120, (1, .85, .8))
    cam = bpy.data.cameras.new("c"); cam.type = "ORTHO"; cam.ortho_scale = 10; q = bpy.data.objects.new("c", cam); bpy.context.collection.objects.link(q); q.location = (0, 0, 20); s.camera = q
    f = tempfile.mktemp(suffix=".png"); s.render.filepath = f; s.render.image_settings.file_format = "PNG"; s.render.image_settings.color_mode = "RGBA"; bpy.ops.render.render(write_still=True)
    im = np.asarray(Image.open(f).convert("RGBA")).astype(np.float32); os.unlink(f)
    # Where the surface ends half way through a pixel, carry on the colour from inside.
    al = im[..., 3:] / 255; solid = al[..., 0] > .98; idx = ndimage.distance_transform_edt(~solid, return_distances=False, return_indices=True)
    return im[idx[0], idx[1], :3].astype(np.uint8)
