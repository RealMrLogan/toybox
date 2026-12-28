"""Draws a model from shapes.py into a picture, with the same light as the game. Only for the icon and the logo."""
import numpy as np
from PIL import Image

from shapes import turn

SUN = np.array([-0.5, 1.0, 0.35]) / np.linalg.norm([-0.5, 1.0, 0.35])
LIGHT, SHADE = np.array([0.62, 0.57, 0.50]), np.array([0.58, 0.56, 0.62])


def draw(model, size, first, second, yaw=0.0, tilt=0.7, scale=0.36, at=(0.5, 0.5), over=3):
    """[model] on nothing, seen from [tilt] degrees above. [scale] is how much of the picture one unit takes."""
    p, n, c = model.arrays()
    ao = model.shaded(ground=True) if hasattr(model, 'shaded') else None
    if isinstance(ao, np.ndarray) and ao.shape == (len(p),):
        c = np.concatenate([c[:, :3] * ao[:, None], c[:, 3:]], 1)
    R = turn(ry=yaw)
    p, n = p @ R.T, n @ R.T
    s = size * over
    a = np.radians(tilt)
    right, up, back = np.array([1, 0, 0]), np.array([0, np.cos(a), -np.sin(a)]), np.array([0, np.sin(a), np.cos(a)])
    x, y, z = p @ right * scale * s + at[0] * s, at[1] * s - p @ up * scale * s, p @ back
    kind = np.round(c[:, 3] * 255)
    paint = c[:, :3].copy()
    paint[(kind > 40) & (kind < 100)] *= np.array(first) / 255
    paint[(kind > 100) & (kind < 200)] *= np.array(second) / 255
    half = SUN + back
    half /= np.linalg.norm(half)
    img, depth, mask = np.zeros((s, s, 3)), np.full((s, s), -1e9), np.zeros((s, s), bool)
    for k in range(0, len(p), 3):
        X, Y = x[k:k + 3], y[k:k + 3]
        area = (X[1] - X[0]) * (Y[2] - Y[0]) - (X[2] - X[0]) * (Y[1] - Y[0])
        if abs(area) < 1e-9 or np.cross(p[k + 1] - p[k], p[k + 2] - p[k]) @ back <= 0:
            continue
        x0, x1, y0, y1 = max(0, int(X.min())), min(s - 1, int(X.max()) + 1), max(0, int(Y.min())), min(s - 1, int(Y.max()) + 1)
        if x0 > x1 or y0 > y1:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
        v = ((gx - X[0]) * (Y[2] - Y[0]) - (X[2] - X[0]) * (gy - Y[0])) / area
        w = ((X[1] - X[0]) * (gy - Y[0]) - (gx - X[0]) * (Y[1] - Y[0])) / area
        u = 1 - v - w
        d = u * z[k] + v * z[k + 1] + w * z[k + 2]
        view = (slice(y0, y1 + 1), slice(x0, x1 + 1))
        on = (u >= -1e-6) & (v >= -1e-6) & (w >= -1e-6) & (d > depth[view])
        if not on.any():
            continue
        N = u[..., None] * n[k] + v[..., None] * n[k + 1] + w[..., None] * n[k + 2]
        N /= np.maximum(np.linalg.norm(N, axis=2, keepdims=True), 1e-9)
        light = SHADE * (0.75 + 0.25 * N[..., 1:2]) + LIGHT * np.maximum(N @ SUN, 0)[..., None]
        shine = np.maximum(N @ half, 0)[..., None] ** 32 * (0.0 if 20 < kind[k] < 40 else 0.55)
        img[view][on] = (np.clip(paint[k] * light + LIGHT * shine, 0, 1))[on]
        depth[view][on] = d[on]
        mask[view][on] = True
    out = np.dstack([img, mask]) * 255
    out[..., :3] = np.where(mask[..., None], out[..., :3], 0)
    big = Image.fromarray(out.astype(np.uint8), 'RGBA')
    return big.convert('RGBa').resize((size, size), Image.BOX).convert('RGBA')
