"""Looks for new track layouts: closed ways of straights and round corners that cross only where a bridge fits.

    python3 tools/find_layouts.py [how many] [seed]      writes build/layouts.png and prints each one for play/Races.kt

A person picks the good ones. `TracksTest` checks what is in the game. Needs numpy and Pillow.
"""
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

HALF_X, HALF_Z = 18, 10.5   # as far out as the middle of the road goes
WIDE = 4.4                  # the road with three lanes, and its borders
ROUND = [3.2, 3.6, 4, 4.5, 5.5, 7, 9]
GRID, GRID_Z = 3, 3.5        # corners sit on these, so that most of the road runs straight along or across
STEP = 0.5
RAMP = 7.0


def way(corners):
    """Samples of (x, z, bend) along the road, and where each edge starts and ends. None if the corners don't fit."""
    q = np.array(corners, float)
    n = len(q)
    d = np.roll(q[:, :2], -1, 0) - q[:, :2]
    long = np.linalg.norm(d, axis=1)
    if long.min() < 1:
        return None
    d /= long[:, None]
    turn = np.array([np.arctan2(d[i - 1][0] * d[i][1] - d[i - 1][1] * d[i][0], d[i - 1] @ d[i]) for i in range(n)])
    if np.abs(turn).max() > 2.45 or np.abs(turn).min() < 0.3:
        return None
    cut = q[:, 2] * np.tan(np.abs(turn) / 2)
    free = long - cut - np.roll(cut, -1)
    if free.min() < 0.2:
        return None
    out, edges, s = [], [], 0.0
    for i in range(n):
        a = q[i, :2] + d[i] * cut[i]
        m = max(1, int(free[i] / STEP))
        edges.append((s, free[i]))
        for k in range(m):
            out.append((*(a + d[i] * free[i] * k / m), 0, s + free[i] * k / m))
        s += free[i]
        j = (i + 1) % n
        r, t = q[j, 2], turn[j]
        b = q[j, :2] - d[i] * cut[j]
        side = np.array([-d[i][1], d[i][0]]) * np.sign(t)
        c = b + side * r
        m = max(2, int(r * abs(t) / STEP))
        for k in range(m):
            f = abs(t) * k / m
            out.append((*(c - side * r * np.cos(f) + d[i] * r * np.sin(f)), np.sign(t) / r, s + r * f))
        s += r * abs(t)
    return np.array(out), edges, s


def crossings(w, whole, wide):
    """Pairs of places where the road meets itself, or None if it runs into itself some other way."""
    p, s = w[:, :2], w[:, 3]
    head = np.roll(p, -1, 0) - np.roll(p, 1, 0)
    head /= np.linalg.norm(head, axis=1, keepdims=True)
    gap = np.linalg.norm(p[:, None] - p[None], axis=2)
    apart = np.abs(s[:, None] - s[None])
    apart = np.minimum(apart, whole - apart)
    near = np.argwhere(np.triu((gap < wide + 0.9) & (apart > wide * 2.2)))
    found = []
    for i, j in near[np.argsort(gap[near[:, 0], near[:, 1]])] if len(near) else []:
        old = [f for f in found if all(min(abs(a - b), whole - abs(a - b)) < wide * 2.6 for a, b in zip(f, (s[i], s[j])))]
        if old:
            continue
        if gap[i, j] > 0.7 or abs(head[i] @ head[j]) > 0.75:
            return None
        found.append((s[i], s[j]))
    return found


def bridges(cross, whole, wide):
    """Which pass goes over at each crossing, so that no ramp is where another one goes under."""
    far = lambda a, b: min(abs(a - b), whole - abs(a - b))
    for pick in range(2 ** len(cross)):
        up = [c[pick >> k & 1] for k, c in enumerate(cross)]
        low = [c[1 - (pick >> k & 1)] for k, c in enumerate(cross)]
        if all(far(u, l) > wide * 1.2 + RAMP + 1 for u in up for l in low):
            return up
    return None


def look(corners, wide):
    r = way(corners)
    if r is None:
        return None
    w, edges, whole = r
    if edges[0][1] < 7.5:
        return None
    c = crossings(w, whole, wide)
    if c is None or len(c) > 3:
        return None
    up = bridges(c, whole, wide)
    if up is None or any(min(abs(u - edges[0][0] - 5), whole - abs(u - edges[0][0] - 5)) < 12 for u in up):
        return None
    return w, edges, whole, up


SEEDS = [  # an oval, an eight, one with a curl, and two eights in a row
    [(-18, 10.5, 5.5), (18, 10.5, 5.5), (18, -10.5, 5.5), (-18, -10.5, 5.5)],
    [(-18, 10.5, 4.5), (-3, 10.5, 4), (6, -10.5, 4), (18, -10.5, 4.5), (18, 10.5, 4.5), (6, 10.5, 4), (-3, -10.5, 4), (-18, -10.5, 4.5)],
    [(-18, 10.5, 4.5), (18, 10.5, 4.5), (18, -10.5, 4.5), (6, -10.5, 4.5), (6, 3.5, 3.2), (15, 3.5, 3.2), (15, -3.5, 3.2), (-18, -3.5, 3.6)],
    [(-18, 10.5, 4.5), (3, 10.5, 4.5), (3, -10.5, 4.5), (18, -10.5, 4.5), (18, 0, 4.5), (-18, 0, 4.5)],
]


def one(seed):
    """Starts from an oval, and keeps changing it as long as it can still be built. The longer the road, the better."""
    rng = np.random.default_rng(seed)
    now = [list(map(float, c)) for c in SEEDS[seed % len(SEEDS)]]
    goal = rng.uniform(115, 200)
    best = look(now, WIDE)
    if best is None:
        return None
    for _ in range(1500):
        new = [c[:] for c in now]
        kind = rng.random()
        i = int(rng.integers(len(new)))
        if kind < 0.35 and len(new) < 13:
            new.insert(i, [GRID * rng.integers(-6, 7), GRID_Z * rng.integers(-3, 4), rng.choice(ROUND)])
        elif kind < 0.42 and len(new) > 4:
            new.pop(i)
        elif kind < 0.8:
            new[i][0] = float(np.clip(new[i][0] + GRID * round(rng.normal(0, 1.5)), -HALF_X, HALF_X))
            new[i][1] = float(np.clip(new[i][1] + GRID_Z * round(rng.normal(0, 1.2)), -HALF_Z, HALF_Z))
        else:
            new[i][2] = rng.choice(ROUND)
        r = look(new, WIDE)
        if r is None:
            continue
        size = np.ptp(r[0][:, :2], axis=0)
        if size[0] < 30 or size[1] < 17:
            continue
        worth = lambda t: -abs(t[2] - goal) + 12 * len(t[3])
        if worth(r) > worth(best) - rng.exponential(2.5):
            now, best = new, r
    return now, best


def search(count, seed):
    with ProcessPoolExecutor() as pool:
        found = [f for f in pool.map(one, range(seed * 1000, seed * 1000 + count)) if f]
    return sorted(found, key=lambda f: f[1][2])


def sheet(found, to):
    k, across = 8, 6
    W, H = 46 * k, 30 * k
    img = Image.new('RGB', (W * across, H * -(-len(found) // across)), '#F3E6CC')
    g = ImageDraw.Draw(img)
    for i, (corners, (w, edges, whole, up)) in enumerate(found):
        ox, oz = W * (i % across) + W / 2, H * (i // across) + H / 2 + 8
        at = [(ox + x * k, oz + z * k) for x, z in w[:, :2]]
        g.line(at + at[:2], '#3D4A5C', int(4.2 * k), joint='curve')
        for u in up:
            on = np.abs((w[:, 3] - u + whole / 2) % whole - whole / 2) < 4
            for j in np.flatnonzero(on):
                g.line([at[j - 1], at[j]], '#E8674A', int(4.2 * k))
        a = edges[0][0] + edges[0][1] * 0.5
        j = np.argmin(np.abs(w[:, 3] - a))
        g.ellipse([at[j][0] - 9, at[j][1] - 9, at[j][0] + 9, at[j][1] + 9], '#FFD23F')
        for e, (s, long) in enumerate(edges):
            j = np.argmin(np.abs(w[:, 3] - s - long / 2))
            g.text(at[j], str(e), '#fff', font_size=20)
        g.text((W * (i % across) + 6, H * (i // across) + 4), f'{i}: {whole:.0f}', '#222', font_size=22)
    to.parent.mkdir(exist_ok=True)
    img.save(to)


if __name__ == '__main__':
    count, seed = (int(a) for a in (sys.argv[1:] + ['48', '1'][len(sys.argv) - 1:]))
    found = search(count, seed)
    sheet(found, Path(__file__).resolve().parent.parent / 'build/layouts.png')
    for i, (corners, (w, edges, whole, up)) in enumerate(found):
        print(i, f'{whole:.0f}', len(up), '; '.join(f'{x:g} {z:g} {r:g}' for x, z, r in corners))
