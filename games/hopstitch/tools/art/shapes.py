"""Builds models out of a few round, stuffed shapes, with stitches of one size all over them.

A point has a place, a normal, a place on the stitch texture and a colour. The colour's alpha says how it is painted:
see TINT, PLAIN and GLOW. Units are hops: one square of the blanket is 1 x 1. y is up, and things face -z, away from the player.
"""
import json
import struct
import numpy as np

STITCHES = 8  # across one hop, on everything; the texture is as many stitches wide
TINT, PLAIN, GLOW = 1, 2, 4  # takes the copy's own colour; smooth instead of knitted; ignores the light


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)]) / 255


def turn(rx=0, ry=0, rz=0):
    """Degrees about x, then y, then z."""
    x, y, z = np.radians([rx, ry, rz])
    X = np.array([[1, 0, 0], [0, np.cos(x), -np.sin(x)], [0, np.sin(x), np.cos(x)]])
    Y = np.array([[np.cos(y), 0, np.sin(y)], [0, 1, 0], [-np.sin(y), 0, np.cos(y)]])
    Z = np.array([[np.cos(z), -np.sin(z), 0], [np.sin(z), np.cos(z), 0], [0, 0, 1]])
    return Z @ Y @ X


def power(v, e):
    return np.sign(v) * np.abs(v) ** e


class Model:
    def __init__(self):
        self.p, self.n, self.uv, self.c = [], [], [], []

    def __len__(self):
        return sum(len(p) for p in self.p) // 3

    def sheet(self, P, N, color, how=0, at=(0, 0, 0), rot=(0, 0, 0), scale=1.0, wales=None, sideways=False):
        """A grid of points, rows x columns, sewn into a skin. The last column meets the first by repeating it.

        [color] is a colour, or a function of the row's and column's middle (0 to 1 each) giving one.
        [wales] fixes the number of stitches round, for a chart that has to fit; otherwise each row gets what it needs."""
        P, N = np.asarray(P, float) * scale, np.asarray(N, float)
        N = N / np.maximum(np.linalg.norm(N, axis=2, keepdims=True), 1e-9) / scale if np.ndim(scale) else N
        R = turn(*rot)
        P, N = P @ R.T + np.array(at), N @ R.T
        N = N / np.maximum(np.linalg.norm(N, axis=2, keepdims=True), 1e-9)
        rows, cols = P.shape[:2]
        around = np.concatenate([np.zeros((rows, 1)), np.cumsum(np.linalg.norm(np.diff(P, axis=1), axis=2), 1)], 1)
        up = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P, axis=0), axis=2).mean(1))]) * STITCHES
        out = []
        for j in range(rows - 1):
            size = (around[j, -1] + around[j + 1, -1]) / 2
            if wales:
                count = wales
            else:
                count = max(3, round(size * STITCHES)) if size > 1e-6 else 3
            for i in range(cols - 1):
                quad = [(j, i), (j, i + 1), (j + 1, i + 1), (j + 1, i)]
                paint = color((j + 0.5) / (rows - 1), (i + 0.5) / (cols - 1)) if callable(color) else color
                paint = rgb(paint) if isinstance(paint, str) else paint
                uv = []
                for a, b in quad:
                    f = around[a, b] / around[a, -1] if around[a, -1] > 1e-6 else (i + 0.5) / (cols - 1)
                    v = (f * count / STITCHES, -up[a] / STITCHES)
                    uv.append((v[1], v[0]) if sideways else v)
                for tri in ((0, 1, 2), (0, 2, 3)):
                    a = [P[quad[k]] for k in tri]
                    if np.linalg.norm(np.cross(a[1] - a[0], a[2] - a[0])) < 1e-7:
                        continue
                    out.append((a, [N[quad[k]] for k in tri], [uv[k] for k in tri], paint))
        for a, n, uv, paint in out:
            if np.dot(np.cross(a[1] - a[0], a[2] - a[0]), sum(n)) < 0:
                a, n, uv = a[::-1], n[::-1], uv[::-1]
            self.p.append(np.array(a)); self.n.append(np.array(n)); self.uv.append(np.array(uv))
            self.c.append(np.tile(np.append(paint, how * 32 / 255), (3, 1)))
        return self

    def stuffed(self, size, color, square=1.0, tall=None, sides=12, bands=6, low=-1.0, high=1.0, **more):
        """A ball of [size] = width, height, depth; towards 0, [square] pushes it out into a cushion or a box.

        [tall] does the same for its height alone. [low] and [high] cut it off, from -1 at its foot to 1 at its top."""
        tall = square if tall is None else tall
        a0, a1 = np.arcsin(low), np.arcsin(high)
        f = np.linspace(a0, a1, bands + 1)[:, None]
        t = np.linspace(0, 2 * np.pi, sides + 1)[None, :]
        cf, sf, ct, st = np.cos(f), np.sin(f), np.cos(t), np.sin(t)
        cf = np.maximum(cf, 0)
        w, h, d = np.array(size) / 2
        P = np.stack([w * cf ** tall * power(ct, square), h * power(sf, tall) * np.ones_like(t), d * cf ** tall * power(st, square)], 2)
        n = lambda v, e: power(v, 2 - e)
        N = np.stack([n(cf, tall) * n(ct, square) / w, n(sf, tall) * np.ones_like(t) / h, n(cf, tall) * n(st, square) / d], 2)
        return self.sheet(P, N, color, **more)

    def spun(self, profile, color, sides=10, **more):
        """A profile of (radius, height) from bottom to top, spun round."""
        q = np.array(profile, float)
        t = np.linspace(0, 2 * np.pi, sides + 1)
        P = np.stack([np.outer(q[:, 0], np.cos(t)), np.outer(q[:, 1], np.ones_like(t)), np.outer(q[:, 0], np.sin(t))], 2)
        d = np.gradient(q, axis=0)
        out, up = d[:, 1], -d[:, 0]
        N = np.stack([np.outer(out, np.cos(t)), np.outer(up, np.ones_like(t)), np.outer(out, np.sin(t))], 2)
        return self.sheet(P, N, color, **more)

    def cord(self, points, radius, color, sides=6, closed=False, tip=0.7, **more):
        """A round strand along [points]. [radius] is one number, or one for each point. [tip] is how far its ends stick out."""
        q = np.array(points, float)
        r = np.broadcast_to(np.array(radius, float), (len(q),))
        if closed:
            q, r = np.concatenate([q, q[:1]]), np.append(r, r[0])
            d = np.roll(q[:-1], -1, 0) - np.roll(q[:-1], 1, 0)
            d = np.concatenate([d, d[:1]])
        else:
            d = np.gradient(q, axis=0)
        d /= np.linalg.norm(d, axis=1, keepdims=True)
        side = np.array([0, 1, 0]) if abs(d[0] @ [0, 1, 0]) < 0.9 else np.array([1, 0, 0])
        P, N = [], []
        for k in range(len(q)):
            side = side - d[k] * (side @ d[k]); side = side / np.linalg.norm(side)
            other = np.cross(d[k], side)
            t = np.linspace(0, 2 * np.pi, sides + 1)[:, None]
            n = side * np.cos(t) + other * np.sin(t)
            P.append(q[k] + n * r[k]); N.append(n)
        if not closed:  # round off the ends
            for k, s in ((0, -1), (-1, 1)):
                end = np.tile(q[k] + d[k] * s * r[k] * tip, (sides + 1, 1))
                cap = np.tile(d[k] * s, (sides + 1, 1))
                P.insert(0, end) if k == 0 else P.append(end)
                N.insert(0, cap) if k == 0 else N.append(cap)
        return self.sheet(P, N, color, **more)

    def button(self, r, color, at=(0, 0, 0), rot=(0, 0, 0), thick=0.07, holes=4, how=PLAIN, dark=None, sides=8):
        """A sewing button lying flat, with a rim and holes."""
        paint = rgb(color) if isinstance(color, str) else color
        deep = paint * 0.42 if dark is None else rgb(dark)
        self.spun([(r * 0.9, 0), (r, thick * 0.5), (r * 0.94, thick), (r * 0.72, thick * 0.7), (0, thick * 0.62)],
                  lambda j, i: paint * (0.86 if 0.5 < j < 0.75 else 1.0), sides=sides, at=at, rot=rot, how=how)
        R = turn(*rot)
        for k in range(holes):
            a = (k + 0.5) * 2 * np.pi / holes
            spot = np.array([np.cos(a) * r * 0.27, thick * 0.66, np.sin(a) * r * 0.27])
            t = np.linspace(0, 2 * np.pi, 5)
            ring = np.stack([np.cos(t) * r * 0.14, np.zeros(5), np.sin(t) * r * 0.14], 1)
            P = np.stack([np.zeros((5, 3)), ring]) + spot
            self.sheet(P, np.tile([0, 1.0, 0], (2, 5, 1)), deep, how=PLAIN, at=at, rot=rot)
        return self

    def pompom(self, r, color, at=(0, 0, 0), how=0, seed=1, spikes=26, **_):
        """A ball of cut wool: soft tufts all over."""
        paint = rgb(color) if isinstance(color, str) else color
        rng = np.random.default_rng(seed)
        self.stuffed((r * 1.7,) * 3, paint * 0.86, at=at, how=how | PLAIN, sides=6, bands=3)
        for k in range(spikes):
            y = 1 - (2 * k + 1) / spikes
            a = k * 2.399963
            d = np.array([np.cos(a) * np.sqrt(1 - y * y), y, np.sin(a) * np.sqrt(1 - y * y)])
            d += rng.uniform(-0.15, 0.15, 3); d /= np.linalg.norm(d)
            u = np.cross(d, [0.3, 1, 0.2]); u /= np.linalg.norm(u)
            v = np.cross(d, u)
            w = r * 3.0 / np.sqrt(spikes)
            t = np.linspace(0, 2 * np.pi, 5)[:, None]
            ring = d * r * 0.62 + (u * np.cos(t) + v * np.sin(t)) * w
            tip = np.tile(d * r * rng.uniform(1.0, 1.14), (5, 1))
            n = np.tile(d, (5, 1))
            shade = paint * rng.uniform(0.92, 1.06)
            self.sheet(np.stack([ring, tip]), np.stack([n * 0.4 + (ring - d * r * 0.62) / w * 0.6, n]), np.clip(shade, 0, 1), how=how | PLAIN, at=at)
        return self

    def add(self, other, at=(0, 0, 0), rot=(0, 0, 0), scale=1.0):
        R = turn(*rot)
        for p, n, uv, c in zip(other.p, other.n, other.uv, other.c):
            self.p.append(p * scale @ R.T + np.array(at)); self.n.append(n @ R.T); self.uv.append(uv); self.c.append(c)
        return self

    # ---- Finishing

    def arrays(self):
        return (np.concatenate(self.p), np.concatenate(self.n), np.concatenate(self.uv), np.concatenate(self.c))

    def shaded(self, deep=0.45, reach=0.45, ground=True):
        """Darkens the corners where little light gets in."""
        p, n, uv, c = self.arrays()
        rays = 28
        y = 1 - (2 * np.arange(rays * 2) + 1) / (rays * 2)
        a = np.arange(rays * 2) * 2.399963
        D = np.stack([np.cos(a) * np.sqrt(1 - y * y), y, np.sin(a) * np.sqrt(1 - y * y)], 1)
        tri = p.reshape(-1, 3, 3)
        A, E1, E2 = tri[:, 0], tri[:, 1] - tri[:, 0], tri[:, 2] - tri[:, 0]
        mid = np.repeat(tri.mean(1), 3, 0)
        O = p + (mid - p) * 0.12 + n * 0.015
        key = np.round(np.concatenate([p, n], 1), 4)
        _, first, back = np.unique(key, axis=0, return_index=True, return_inverse=True)
        O, M = O[first], n[first]
        blocked, total = np.zeros(len(O)), np.zeros(len(O))
        for d in D:
            w = M @ d
            on = w > 0.05
            if not on.any():
                continue
            o = O[on]
            h = np.cross(d, E2)
            det = (E1 * h).sum(1)
            ok = np.abs(det) > 1e-10
            inv = np.where(ok, 1 / np.where(ok, det, 1), 0)
            T = o[:, None] - A[None]
            u = (T * h).sum(2) * inv
            Q = np.cross(T, E1[None])
            v = (Q @ d) * inv
            t = (Q * E2[None]).sum(2) * inv
            hit = (ok & (u >= 0) & (v >= 0) & (u + v <= 1) & (t > 0) & (t < reach)).any(1)
            if ground and d[1] < 0:
                hit |= o[:, 1] / -d[1] < reach
            blocked[on] += w[on] * hit
            total[on] += w[on]
        open_ = (1 - blocked / np.maximum(total, 1e-9))[back.ravel()]
        glows = (np.round(c[:, 3] * 255 / 32).astype(int) & GLOW) > 0
        light = np.where(glows, 1, 1 - deep * (1 - open_))
        c = c.copy()
        c[:, :3] = c[:, :3] * light[:, None] ** np.array([1.0, 1.1, 0.95])
        return p, n, uv, c

    def glb(self, **shade):
        p, n, uv, c = self.shaded(**shade)
        n = n / np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)
        c = np.round(np.clip(c, 0, 1) * 255).astype(np.uint8)
        key = np.concatenate([np.round(p, 4), np.round(n, 2), np.round(uv, 4), c], 1)
        _, first, back = np.unique(key, axis=0, return_index=True, return_inverse=True)
        order = np.argsort(first)  # keep the order things were made in
        place = np.empty_like(order); place[order] = np.arange(len(order))
        first, index = first[order], place[back.ravel()]
        assert len(first) < 65536
        parts = [p[first].astype('<f4'), n[first].astype('<f4'), uv[first].astype('<f4'), c[first], index.astype('<u2')]
        blob, views = b'', []
        for a in parts:
            raw = a.tobytes()
            views.append({'buffer': 0, 'byteOffset': len(blob), 'byteLength': len(raw)})
            blob += raw + b'\0' * (-len(raw) % 4)
        kinds = [(5126, 'VEC3'), (5126, 'VEC3'), (5126, 'VEC2'), (5121, 'VEC4'), (5123, 'SCALAR')]
        accessors = [{'bufferView': i, 'componentType': t, 'count': len(a), 'type': k} for i, (a, (t, k)) in enumerate(zip(parts, kinds))]
        accessors[0] |= {'min': parts[0].min(0).tolist(), 'max': parts[0].max(0).tolist()}
        accessors[3]['normalized'] = True
        head = json.dumps({
            'asset': {'version': '2.0'}, 'scene': 0, 'scenes': [{'nodes': [0]}], 'nodes': [{'mesh': 0}],
            'meshes': [{'primitives': [{'attributes': {'POSITION': 0, 'NORMAL': 1, 'TEXCOORD_0': 2, 'COLOR_0': 3}, 'indices': 4}]}],
            'accessors': accessors, 'bufferViews': views, 'buffers': [{'byteLength': len(blob)}],
        }, separators=(',', ':')).encode()
        head += b' ' * (-len(head) % 4)
        return (struct.pack('<4sII', b'glTF', 2, 28 + len(head) + len(blob)) + struct.pack('<I4s', len(head), b'JSON') + head
                + struct.pack('<I4s', len(blob), b'BIN\0') + blob)
