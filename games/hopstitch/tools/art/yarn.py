"""Paints knitting: a picture of stitches from a chart of colours, one square of the chart for each stitch."""
import numpy as np

PX = 32  # pixels across one stitch, before a picture is made smaller


def noise(h, w, cells, seed):
    """Smooth noise from 0 to 1 that repeats at the edges."""
    rng = np.random.default_rng(seed)
    grid = rng.random((max(1, h // cells), max(1, w // cells)))
    y = np.linspace(0, grid.shape[0], h, endpoint=False)
    x = np.linspace(0, grid.shape[1], w, endpoint=False)
    y0, x0 = y.astype(int), x.astype(int)
    fy, fx = (y - y0)[:, None], (x - x0)[None, :]
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    at = lambda a, b: grid[np.ix_(a % grid.shape[0], b % grid.shape[1])]
    return (at(y0, x0) * (1 - fx) + at(y0, x0 + 1) * fx) * (1 - fy) + (at(y0 + 1, x0) * (1 - fx) + at(y0 + 1, x0 + 1) * fx) * fy


def leg(side):
    """Half of a stitch: a plump strand leaning outwards at the top. Returns its height and twist over 1 x 2 stitches."""
    n = PX * 2  # drawn at twice the size, for smooth edges
    y, x = np.mgrid[0:2 * n, 0:n]
    x = (x + 0.5) / n
    y = (y + 0.5) / n - 1.0
    cx = 0.5 + side * 0.235
    a = side * 0.46
    dx, dy = x - cx, y
    along = dx * np.sin(a) - dy * np.cos(a)
    across = dx * np.cos(a) + dy * np.sin(a)
    across = across + side * 0.10 * (along ** 2) * 2
    d = (along / 0.80) ** 2 + (across / 0.265) ** 2
    height = np.sqrt(np.clip(1 - d, 0, 1))
    twist = 0.5 + 0.5 * np.sin((along * 5.2 + side * across * 7.5) * 2 * np.pi / 1.25)
    return height, twist, across / 0.265, along


def shaded(rows, cols, seed=1, plump=1.0):
    """The light on [rows] x [cols] plain stitches, about 1 on average, and which stitch each pixel belongs to."""
    n = PX * 2
    H, W = rows * n, cols * n
    top = np.full((H, W), -1.0)
    light = np.zeros((H, W))
    who = np.zeros((H, W, 2), int)
    rng = np.random.default_rng(seed)
    legs = [leg(-1), leg(1)]
    for r in range(rows - 1, -2, -1):  # the lower rows go down first: each stitch comes up through the one below
        for c in range(cols):
            for k, (h, t, across, along) in enumerate(legs):
                wob = rng.uniform(-0.05, 0.05)
                tone = rng.uniform(0.95, 1.05)
                z = h * plump + wob - along * 0.25  # the top of a leg tucks behind the next row
                sun = -across * 0.20 + along * 0.16
                l = (0.62 + 0.48 * h ** 0.7 + sun * h) * (0.90 + 0.13 * t * h) * tone
                ys = (np.arange(2 * n) + r * n - n // 2) % H
                xs = np.arange(n) + c * n
                ix = np.ix_(ys, xs)
                up = (h > 0.02) & (z > top[ix])
                top[ix] = np.where(up, z, top[ix])
                light[ix] = np.where(up, l, light[ix])
                who[ix] = np.where(up[..., None], [r % rows, c], who[ix])
    light = np.where(top > -1, light, 0.42)
    light *= 0.96 + 0.08 * noise(H, W, 6, seed + 1)
    return light, who


def smaller(img, px):
    k = PX * 2 // px
    h, w = img.shape[0] // k, img.shape[1] // k
    return img.reshape(h, k, w, k, -1).mean((1, 3))


def knit(chart, px=16, seed=1, turned=False):
    """Stitches in the colours of [chart], rows x columns x rgb from 0 to 1. [turned] lays them on their side, pointing left."""
    chart = np.asarray(chart, float)
    if turned:
        chart = np.rot90(chart, -1)
    light, who = shaded(*chart.shape[:2], seed=seed)
    paint = chart[who[..., 0], who[..., 1]]
    out = smaller(tinted(paint, light), px)
    return np.rot90(out) if turned else out


def tinted(paint, light):
    """[paint] in [light]. Shadows go a little deeper in colour instead of grey, as they do in wool."""
    l = light[..., None]
    dark = np.clip(1 - l, 0, 1)
    return np.clip(paint * l * (1 - dark * np.array([0.0, 0.18, 0.05])) + np.clip(l - 1, 0, 1) * 0.35, 0, 1)


def garter(chart, px=16, seed=1):
    """Bumpy ridges, the back of the knitting: two rows of the chart make a ridge."""
    chart = np.asarray(chart, float)
    rows, cols = chart.shape[:2]
    n = PX * 2
    H, W = rows * n, cols * n
    y, x = np.mgrid[0:H, 0:W]
    y, x = (y + 0.5) / n, (x + 0.5) / n
    best = np.full((H, W), -1.0)
    paint = chart[np.clip(y.astype(int), 0, rows - 1), np.clip(x.astype(int), 0, cols - 1)]  # shows in the gaps
    light = np.full((H, W), 0.42)
    for r in range(-1, rows + 1):
        for flip in (0, 1):
            # A row is a wave: smiles and frowns by turns.
            mid = r + 0.5 + (0.17 if flip else -0.17)
            wave = mid + (0.15 if flip else -0.15) * np.cos((x + (0.5 if flip else 0)) * 2 * np.pi)
            d = (y - wave) / 0.30
            h = np.sqrt(np.clip(1 - d * d, 0, 1))
            z = h + (0.12 if flip else 0) * np.cos((x + 0.5) * 2 * np.pi)
            t = 0.5 + 0.5 * np.sin((x * 3 + d * 0.35) * 2 * np.pi)
            l = (0.60 + 0.48 * h ** 0.7 - d * 0.16 * h) * (0.91 + 0.12 * t * h)
            up = (h > 0.02) & (z > best)
            best = np.where(up, z, best)
            light = np.where(up, l, light)
            paint = np.where(up[..., None], chart[r % rows][np.clip(x.astype(int), 0, cols - 1)], paint)
    light *= 0.96 + 0.08 * noise(H, W, 6, seed)
    return smaller(tinted(paint, light), px)
