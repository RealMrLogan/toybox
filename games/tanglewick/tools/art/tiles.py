"""The ground and walls of the eight worlds.

A world's sheet holds textures 48 px (three tiles) square that repeat without a seam:
  walls seen from above, five times: whole, edge above/below, edge beside, outer corner, inner corner. A tile takes each of its
  quarters from the one its neighbours ask for, at its own place in the texture, so nothing looks stamped;
  the ground; and three strips of the wall's front: middle, left end, right end.
"""
import numpy as np
from px import Art, INK, dark, light, mix, rgb

T, S, FRONT = 16, 48, 6
WHOLE, LEVEL, BESIDE, OUTER, INNER = range(5)

def noise(rng, cells, octaves=2):
    """Smooth noise from 0 to 1 that wraps round."""
    out = np.zeros((S, S)); amp = 1.0; total = 0
    for o in range(octaves):
        n = cells * 2 ** o; g = rng.random((n, n)); p = np.arange(S) * n / S; i = p.astype(int); f = p - i; f = f * f * (3 - 2 * f); j = (i + 1) % n
        a = g[np.ix_(i, i)] * (1 - f)[None] + g[np.ix_(i, j)] * f[None]; b = g[np.ix_(j, i)] * (1 - f)[None] + g[np.ix_(j, j)] * f[None]
        out += amp * (a * (1 - f)[:, None] + b * f[:, None]); total += amp; amp *= .5
    return out / total

def tones(v, colours, cuts): return np.array([rgb(c) for c in colours], np.uint8)[np.digitize(v, cuts)]

def cells(rng, n, stretch=1.0):
    """Which of n scattered stones each pixel belongs to, how near its edge it is, and which way it faces."""
    side = int(np.ceil(np.sqrt(n))); pts = [((i + rng.uniform(.15, .85)) * S / side, (j + rng.uniform(.15, .85)) * S / side) for i in range(side) for j in range(side)]
    y, x = np.mgrid[0:S, 0:S] + .5; d = []; off = []
    for px, py in pts:
        dx = (x - px + S / 2) % S - S / 2; dy = (y - py + S / 2) % S - S / 2; d.append(np.hypot(dx, dy * stretch)); off.append((dx, dy))
    d = np.array(d); o = np.argsort(d, 0); near = np.take_along_axis(d, o[:2], 0); who = o[0]; off = np.array(off)
    dx = np.take_along_axis(off[:, 0], who[None], 0)[0]; dy = np.take_along_axis(off[:, 1], who[None], 0)[0]
    return who, near[1] - near[0], dx + dy

def stones(rng, n, c, crack, stretch=1.0, vary=.1):
    who, edge, face = cells(rng, n, stretch); k = rng.uniform(-vary, vary, 99)[who]; grain = noise(rng, 12, 1) * .5
    out = np.zeros((S, S, 3), np.uint8)
    for y in range(S):
        for x in range(S):
            v = k[y, x] + (.16 if face[y, x] < -4.5 else -.14 if face[y, x] > 4.5 else 0) + (.05 if grain[y, x] > .38 else 0)
            out[y, x] = rgb(crack) if edge[y, x] < 1.15 else light(c, v) if v > 0 else dark(c, -v * 1.5)
    return out

def clumps(rng, c, n, r=(4, 6), base=.45, tip=.35):
    """Round tufts piled on one another: leaves, reeds or cloud."""
    out = np.zeros((S, S, 3), np.uint8); out[:] = dark(c, base)
    order = sorted(((rng.uniform(0, S), rng.uniform(0, S), rng.uniform(*r)) for _ in range(n)), key=lambda p: p[1])
    y, x = np.mgrid[0:S, 0:S] + .5
    for px, py, q in order:
        dx = (x - px + S / 2) % S - S / 2; dy = (y - py + S / 2) % S - S / 2; d = np.hypot(dx, dy) + ((x.astype(int) * 7 + y.astype(int) * 5) % 3 - 1) * .5
        lit = dx + dy
        out[d < q + .9] = dark(c, base); out[d < q] = rgb(dark(c, .14)); out[(d < q) & (lit < q * .45)] = rgb(c); out[(d < q * .82) & (lit < -q * .35)] = light(c, tip * .5); out[(d < q * .7) & (lit < -q * .75)] = light(c, tip)
    return out

def ground(rng, c, specks, vary=.09, cells=5):
    out = tones(noise(rng, cells), [dark(c, vary), c, light(c, vary)], [.4, .62])
    for col, n, w in specks:
        for _ in range(n):
            x, y = rng.integers(0, S, 2)
            for i in range(w): out[y, (x + i) % S] = rgb(col)
    return out

def ripples(rng, c, dim=.08):
    n = noise(rng, 3); y, x = np.mgrid[0:S, 0:S]; v = np.sin((y + n * 9 + np.sin(x * 2 * np.pi / S) * 2) * 2 * np.pi / 8)
    return tones(v, [dark(c, dim), c, light(c, dim * 1.6)], [-.72, .8])

def slabs(rng, c, line, size=8):
    out = np.zeros((S, S, 3), np.uint8); k = rng.uniform(-.09, .09, (S // size, S // size))
    for y in range(S):
        for x in range(S):
            v = k[y // size, x // size]; i, j = x % size, y % size
            out[y, x] = rgb(line) if i == size - 1 or j == size - 1 else light(c, .16) if i == 0 or j == 0 else light(c, v) if v > 0 else dark(c, -v)
    return out

def snowed(rng, c):
    out = stones(rng, 9, c, dark(c, .3)); snow = noise(rng, 4)
    out[snow > .43] = rgb("#dcecfa"); out[snow > .5] = rgb("#f6fbff"); return out

def lava(rng, c):
    who, edge, _ = cells(rng, 12); out = np.zeros((S, S, 3), np.uint8); k = rng.uniform(-.1, .12, 99)[who]; hot = noise(rng, 3)
    for y in range(S):
        for x in range(S):
            out[y, x] = light(c, k[y, x]) if k[y, x] > 0 else dark(c, -k[y, x])
            if edge[y, x] < 2.4: out[y, x] = rgb(dark(c, .4))
            if edge[y, x] < 1.2 and hot[y, x] > .42: out[y, x] = rgb("#ff8a2e" if hot[y, x] > .52 else "#c8402a")
    return out

def front(rng, c, kind):
    """The wall's face, [FRONT] px high."""
    out = np.zeros((FRONT, S, 3), np.uint8)
    for y in range(FRONT):
        for x in range(S): out[y, x] = dark(c, .12 + y * .07)
    if kind == "strata":
        for y, k in ((1, .0), (3, .35), (5, .5)): out[y] = rgb(dark(c, k))
    if kind == "roots":
        for x in range(0, S, 3): out[:, x] = rgb(dark(c, .5)); out[2:, (x + 1) % S] = rgb(dark(c, .25))
    if kind == "blocks":
        out[:, 7::8] = rgb(dark(c, .5)); out[0] = rgb(light(c, .15))
    if kind == "drips":
        for x in range(S):
            if rng.random() < .3: out[:rng.integers(2, 5), x] = rgb(light(c, .35))
    if kind == "puffs":
        for x in range(S): out[:3 + (x % 8 in (2, 3, 4, 5)), x] = rgb(light(c, .1))
    if kind == "glow":
        for x in range(2, S, 9): out[1:5, x] = rgb("#ff8a2e")
    return out

WORLDS = [  # name, wall top, front colour and kind, ground, bumpiness of the edges
    dict(name="forest", top=lambda r: clumps(r, "#3f9a45", 60), front=("#2f6a3a", "roots"), floor=lambda r: ground(r, "#a5d36a", [("#8cc054", 26, 1), ("#c6e88a", 18, 2), ("#8cc054", 12, 2)]), bump=1.6),
    dict(name="dunes", top=lambda r: stones(r, 9, "#dd8a4a", "#a8552f"), front=("#c26a3a", "strata"), floor=lambda r: ripples(r, "#f6dc98"), bump=.7),
    dict(name="coast", top=lambda r: stones(r, 20, "#e58f8a", "#b05a6a", vary=.14), front=("#c46a78", "drips"), floor=lambda r: ground(r, "#f7e8c0", [("#e6cf9a", 26, 1), ("#ffffff", 9, 1), ("#e6cf9a", 9, 2)]), bump=1.1),
    dict(name="marsh", top=lambda r: clumps(r, "#5d7d4a", 50, (4, 7), .5), front=("#4a4a3a", "roots"), floor=lambda r: ground(r, "#a99f6a", [("#8f8450", 30, 2), ("#c0b880", 16, 1), ("#7f8f50", 12, 2)], .13, 4), bump=1.7),
    dict(name="frost", top=lambda r: snowed(r, "#7fb6e0"), front=("#5a90c8", "drips"), floor=lambda r: ground(r, "#a9c4e6", [("#92b0d8", 24, 2), ("#dcecfa", 20, 1)], .06), bump=1.0),
    dict(name="caves", top=lambda r: stones(r, 12, "#6b4d96", "#3a2560"), front=("#4a3272", "strata"), floor=lambda r: ground(r, "#a594c4", [("#8a78ad", 30, 2), ("#c0b2da", 14, 1)], .11), bump=1.2),
    dict(name="ember", top=lambda r: lava(r, "#54434f"), front=("#43323e", "glow"), floor=lambda r: ground(r, "#b8988a", [("#9a7a70", 30, 2), ("#d0b4a2", 14, 1), ("#8a625c", 8, 1)], .1), bump=.9),
    dict(name="cloud", top=lambda r: clumps(r, "#eaf0ff", 44, (5, 8), .32, .9), front=("#aebce8", "puffs"), floor=lambda r: slabs(r, "#8ea4e6", "#6f86d0"), bump=1.8),
]

def shapes(top, w, rng):
    """The five wall textures: [top], with the edges its shape asks for cut, inked and lit."""
    out = np.zeros((S, S * 5, 4), np.uint8); bumps = noise(rng, 16, 1)
    ink = dark(tuple(np.median(top.reshape(-1, 3), 0)), .62)
    for shape in range(5):
        a = np.dstack([top, np.full((S, S), 255, np.uint8)]); far = np.full((S, S), 9.0); side = np.zeros((S, S), int)
        for y in range(S):
            for x in range(S):
                i, j = x % T, y % T; left, up = i < 8, j < 8
                dx = i + .5 if left else T - i - .5; dy = j + .5 if up else T - j - .5
                b = bumps[y, x] * w["bump"]
                if shape == LEVEL: d = dy - b * .7; s = 1 if up else 2
                elif shape == BESIDE: d = dx - b; s = 1 if left else 2
                elif shape == OUTER: r = 5.0; d = min(dx, dy) if dx > r or dy > r else r - np.hypot(r - dx, r - dy); d -= b * .7; s = 1 if (up and dy <= dx) or (left and dx < dy) else 2
                elif shape == INNER: d = np.hypot(dx, dy) - .6; s = 2; d = 9 if d > 1.4 else 1
                else: continue
                far[y, x] = d; side[y, x] = s
        for y in range(S):
            for x in range(S):
                d = far[y, x]
                if d < 0: a[y, x] = 0
                elif d < 1.0: a[y, x, :3] = ink
                elif d < 2.0 and shape != INNER: a[y, x, :3] = light(a[y, x], .4) if side[y, x] == 1 else dark(a[y, x], .2)
        out[:, shape * S:(shape + 1) * S] = a
    return out, ink

def sheet(i):
    w = WORLDS[i]; rng = np.random.default_rng(40 + i); top = w["top"](rng); img = np.zeros((S + FRONT * 3, S * 6, 4), np.uint8)
    img[:S, :S * 5], ink = shapes(top, w, rng); img[:S, S * 5:, :3] = w["floor"](rng); img[:S, S * 5:, 3] = 255
    face = front(rng, *w["front"])
    for k in range(3):
        f = np.dstack([face, np.full((FRONT, S), 255, np.uint8)]); f[-1, :, :3] = ink
        if k == 1: f[:, 0::T, :3] = ink; f[-1, 0::T] = 0
        if k == 2: f[:, T - 1::T, :3] = ink; f[-1, T - 1::T] = 0
        img[S + k * FRONT:S + (k + 1) * FRONT, k * S:(k + 1) * S] = f
    return img

def bake(img, walls):
    """How the game puts a maze together from a sheet; the art board uses it too. [walls] is a grid of booleans."""
    h, w = len(walls), len(walls[0]); out = np.zeros(((h) * T, w * T, 4), np.uint8); at = lambda x, y: not (0 <= x < w and 0 <= y < h) or walls[y][x]
    def put(X, Y, src):
        for j in range(src.shape[0]):
            for i in range(src.shape[1]):
                if src[j, i, 3] and 0 <= Y + j < out.shape[0] and 0 <= X + i < out.shape[1]: out[Y + j, X + i] = src[j, i]
    for y in range(h):
        for x in range(w):
            put(x * T, y * T, img[y % 3 * T:y % 3 * T + T, S * 5 + x % 3 * T:S * 5 + x % 3 * T + T])
            if not at(x, y):
                sh = np.zeros((T, T)); 
                if at(x, y - 1): sh[:3] = 1
                if at(x - 1, y): sh[:, :2] = 1
                b = out[y * T:y * T + T, x * T:x * T + T, :3]; b[sh > 0] = (b[sh > 0] * .74 + np.array(rgb("#2a1a4a")) * .12).astype(np.uint8)
    for y in range(h):
        for x in range(w):
            if not walls[y][x]: continue
            for q in range(4):
                qx, qy = q % 2, q // 2; v = at(x, y + (1 if qy else -1)); hh = at(x + (1 if qx else -1), y); d = at(x + (1 if qx else -1), y + (1 if qy else -1))
                s = OUTER if not v and not hh else LEVEL if not v else BESIDE if not hh else INNER if not d else WHOLE
                sx, sy = s * S + x % 3 * T + qx * 8, y % 3 * T + qy * 8
                if not v and qy:
                    k = 0 if hh else 2 if qx else 1; put(x * T + qx * 8, y * T + T - FRONT, img[S + k * FRONT:S + (k + 1) * FRONT, k * S + x % 3 * T + qx * 8:k * S + x % 3 * T + qx * 8 + 8])
                put(x * T + qx * 8, y * T + qy * 8 - FRONT, img[sy:sy + 8, sx:sx + 8])
    return out

def special():
    """Ground with a rule of its own, a tile at a time."""
    out = {}; y, x = np.mgrid[0:T, 0:T]
    def art(rgbs, alpha=255): a = Art(T, T); a.a[..., :3] = rgbs; a.a[..., 3] = alpha; return a
    for name, c in (("sea", "#4ab8d8"), ("bog", "#3f6a6a"), ("sky", "#7fb4f0")):
        for f in range(3):
            v = np.sin((x + f * 5.3) * 2 * np.pi / 16) + np.sin((y * 2 + x + f * 5.3) * 2 * np.pi / 16); out[f"{name}{f}"] = art(tones(v, [dark(c, .12), c, light(c, .22), light(c, .6)], [-1.1, 1.0, 1.72]))
    c = "#7fd4f0"; d = (x + y) % 16; ice = tones(d.astype(float), [light(c, .75), c, light(c, .35), c], [1, 6, 9]); ice[(x * 5 + y * 3) % 23 == 0] = light(c, .6); out["ice"] = art(ice)
    r = np.hypot(x - 7.5, (y - 7.5) * 1.2); v = np.sin(r * 1.35 + np.arctan2(y - 7.5, x - 7.5)); c = "#d9ac58"; out["quick"] = art(tones(v, [dark(c, .2), c, light(c, .22)], [-.5, .55]))
    c = "#dcc08e"; out["wet"] = art(tones(np.sin(x * .8 + y * 1.9), [dark(c, .1), c, light(c, .2)], [-.6, .8]))
    return out
