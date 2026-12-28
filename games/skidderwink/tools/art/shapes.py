"""Builds models out of a few smooth, painted wooden shapes.

A point has a place, a normal and a colour. The colour's alpha says how it is painted: see PLAIN to GLOW.
Units are car widths, as in the rules. y is up. Cars and trains drive towards -z.
"""
import json
import struct
import numpy as np

PLAIN, MATT, FIRST, SECOND, GLOW = 0, 32, 64, 128, 255  # lacquer; no shine; the copy's own two paints; ignores the light


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)]) / 255 if isinstance(h, str) else np.asarray(h, float)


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
        self.p, self.n, self.c = [], [], []

    def __len__(self):
        return sum(len(p) for p in self.p) // 3

    def sheet(self, P, N, color, how=PLAIN, at=(0, 0, 0), rot=(0, 0, 0), scale=1.0):
        """A grid of points, rows x columns. [color] is one, or a function of the row's and column's middle, 0 to 1 each."""
        P, N = np.asarray(P, float) * scale, np.asarray(N, float)
        R = turn(*rot)
        P, N = P @ R.T + np.array(at), N @ R.T
        N = N / np.maximum(np.linalg.norm(N, axis=2, keepdims=True), 1e-9)
        rows, cols = P.shape[:2]
        for j in range(rows - 1):
            for i in range(cols - 1):
                quad = [(j, i), (j, i + 1), (j + 1, i + 1), (j + 1, i)]
                paint = color((j + 0.5) / (rows - 1), (i + 0.5) / (cols - 1)) if callable(color) else color
                paint, kind = paint if isinstance(paint, tuple) else (paint, how)
                for tri in ((0, 1, 2), (0, 2, 3)):
                    a = np.array([P[quad[k]] for k in tri])
                    face = np.cross(a[1] - a[0], a[2] - a[0])
                    if np.linalg.norm(face) < 1e-7:
                        continue
                    n = np.array([N[quad[k]] for k in tri])
                    if face @ n.sum(0) < 0:
                        a, n = a[::-1], n[::-1]
                    self.p.append(a); self.n.append(n)
                    self.c.append(np.tile(np.append(rgb(paint), kind / 255), (3, 1)))
        return self

    def ball(self, size, color, square=1.0, tall=None, sides=12, bands=6, low=-1.0, high=1.0, **more):
        """A ball of [size] = width, height, depth; towards 0, [square] pushes it out into a box with round edges.

        [tall] does the same for its height alone. [low] and [high] cut it off, from -1 at its foot to 1 at its top."""
        size = (size,) * 3 if np.isscalar(size) else size
        tall = square if tall is None else tall
        f = np.linspace(np.arcsin(low), np.arcsin(high), bands + 1)[:, None]
        t = np.linspace(0, 2 * np.pi, sides + 1)[None, :] + (np.pi / sides if square < 0.5 else 0)
        cf, sf, ct, st = np.maximum(np.cos(f), 0), np.sin(f), np.cos(t), np.sin(t)
        w, h, d = np.array(size) / 2
        P = np.stack([w * cf ** tall * power(ct, square), h * power(sf, tall) * np.ones_like(t), d * cf ** tall * power(st, square)], 2)
        n = lambda v, e: power(v, 2 - e)
        N = np.stack([n(cf, tall) * n(ct, square) / w, n(sf, tall) * np.ones_like(t) / h, n(cf, tall) * n(st, square) / d], 2)
        return self.sheet(P, N, color, **more)

    def box(self, size, color, round=0.08, **more):
        """A block with its edges taken off."""
        w, h, d = np.array(size, float) / 2
        r = min(round, w * 0.9, h * 0.9, d * 0.9)
        color = rgb(color) if not callable(color) else color
        for axis in range(3):  # six faces
            u, v = (axis + 1) % 3, (axis + 2) % 3
            half = np.array([w, h, d])
            for s in (-1, 1):
                P = np.zeros((2, 2, 3))
                for a in (0, 1):
                    for b in (0, 1):
                        P[a, b, axis] = s * half[axis]; P[a, b, u] = (2 * a - 1) * (half[u] - r); P[a, b, v] = (2 * b - 1) * (half[v] - r)
                N = np.zeros((2, 2, 3)); N[..., axis] = s
                self.sheet(P, N, color, **more)
            for su in (-1, 1):  # four edges along this axis
                for sv in (-1, 1):
                    P, N = np.zeros((2, 2, 3)), np.zeros((2, 2, 3))
                    for a in (0, 1):
                        for b in (0, 1):
                            P[a, b, axis] = (2 * a - 1) * (half[axis] - r)
                            P[a, b, u] = su * (half[u] - (r if b else 0)); P[a, b, v] = sv * (half[v] - (0 if b else r))
                            N[a, b, u], N[a, b, v] = (0.35 * su, sv) if b else (su, 0.35 * sv)
                    self.sheet(P, N, color, **more)
        for sx in (-1, 1):  # eight corners
            for sy in (-1, 1):
                for sz in (-1, 1):
                    s = np.array([sx, sy, sz]); half = np.array([w, h, d])
                    q = [s * (half - r * (1 - np.eye(3)[k])) for k in range(3)]
                    self.sheet([[q[0], q[1]], [q[0], q[2]]], np.tile(s, (2, 2, 1)), color, **more)
        return self

    def spun(self, profile, color, sides=12, sharp=False, **more):
        """A profile of (radius, height) from bottom to top, spun round. A [sharp] one keeps its edges."""
        q = np.array(profile, float)
        t = np.linspace(0, 2 * np.pi, sides + 1)
        if sharp:
            for k in range(len(q) - 1):
                paint = color((k + 0.5) / (len(q) - 1), 0.5) if callable(color) else color
                self.spun(q[k:k + 2], paint if not isinstance(paint, tuple) else (lambda j, i, c=paint: c), sides, **more)
            return self
        P = np.stack([np.outer(q[:, 0], np.cos(t)), np.outer(q[:, 1], np.ones_like(t)), np.outer(q[:, 0], np.sin(t))], 2)
        d = np.gradient(q, axis=0)
        out, up = d[:, 1], -d[:, 0]
        N = np.stack([np.outer(out, np.cos(t)), np.outer(up, np.ones_like(t)), np.outer(out, np.sin(t))], 2)
        return self.sheet(P, N, color, **more)

    def cord(self, points, radius, color, sides=8, tip=0.7, **more):
        """A round rod along [points]. [radius] is one number, or one for each point. [tip] is how far its ends stick out."""
        q = np.array(points, float)
        r = np.broadcast_to(np.array(radius, float), (len(q),))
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
        for k, s in ((0, -1), (-1, 1)):  # round off the ends
            end = np.tile(q[k] + d[k] * s * r[k] * tip, (sides + 1, 1)); cap = np.tile(d[k] * s, (sides + 1, 1))
            P.insert(0, end) if k == 0 else P.append(end)
            N.insert(0, cap) if k == 0 else N.append(cap)
        return self.sheet(P, N, color, **more)

    def cut(self, outline, thick, color, round=0.05, **more):
        """A flat piece sawn out of a board: [outline] in x and y, counted against the clock, [thick] along z."""
        q = np.array(outline, float); mid = q.mean(0)
        e = np.roll(q, -1, 0) - q; e /= np.maximum(np.linalg.norm(e, axis=1, keepdims=True), 1e-9)
        out = np.stack([e[:, 1], -e[:, 0]], 1)
        n = out + np.roll(out, 1, 0); n /= np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)
        small = q - n * round
        ring = lambda a, z: np.concatenate([np.concatenate([a, np.full((len(a), 1), z)], 1)] * 2)[:len(a) + 1]
        side = lambda k: np.concatenate([np.concatenate([n, np.full((len(n), 1), k)], 1)] * 2)[:len(n) + 1]
        h = thick / 2
        self.sheet([ring(small, -h), ring(q, -h + round), ring(q, h - round), ring(small, h)], [side(-1), side(-0.2), side(0.2), side(1)], color, **more)
        for z in (-h, h):
            P = np.stack([ring(np.tile(mid, (len(q), 1)), z), ring(small, z)])
            self.sheet(P, np.tile([0, 0, np.sign(z)], (2, len(q) + 1, 1)), color, **more)
        return self

    def add(self, other, at=(0, 0, 0), rot=(0, 0, 0), scale=1.0):
        R = turn(*rot)
        for p, n, c in zip(other.p, other.n, other.c):
            self.p.append(p * scale @ R.T + np.array(at)); self.n.append(n @ R.T); self.c.append(c)
        return self

    # ---- Finishing

    def arrays(self):
        return np.concatenate(self.p), np.concatenate(self.n), np.concatenate(self.c)

    def shaded(self, deep=0.5, reach=0.8, ground=True):
        """Darkens the corners where little light gets in."""
        p, n, c = self.arrays()
        rays = 48
        y = 1 - (2 * np.arange(rays) + 1) / rays
        a = np.arange(rays) * 2.399963
        D = np.stack([np.cos(a) * np.sqrt(1 - y * y), y, np.sin(a) * np.sqrt(1 - y * y)], 1)
        tri = p.reshape(-1, 3, 3)
        A, E1, E2 = tri[:, 0], tri[:, 1] - tri[:, 0], tri[:, 2] - tri[:, 0]
        mid = np.repeat(tri.mean(1), 3, 0)
        O = p + (mid - p) * 0.12 + n * 0.015
        _, first, back = np.unique(np.round(np.concatenate([p, n], 1), 4), axis=0, return_index=True, return_inverse=True)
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
        light = np.where(np.round(c[:, 3] * 255) == GLOW, 1, 1 - deep * (1 - open_))
        c = c.copy()
        c[:, :3] = c[:, :3] * light[:, None] ** np.array([0.95, 1.1, 1.0])
        return p, n, c

    def glb(self, **shade):
        p, n, c = self.shaded(**shade)
        n = n / np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)
        c = np.round(np.clip(c, 0, 1) * 255).astype(np.uint8)
        key = np.concatenate([np.round(p, 4), np.round(n, 2), c], 1)
        _, first, back = np.unique(key, axis=0, return_index=True, return_inverse=True)
        order = np.argsort(first)  # keep the order things were made in
        place = np.empty_like(order); place[order] = np.arange(len(order))
        first, index = first[order], place[back.ravel()]
        assert len(first) < 65536
        parts = [p[first].astype('<f4'), n[first].astype('<f4'), c[first], index.astype('<u2')]
        blob, views = b'', []
        for a in parts:
            raw = a.tobytes()
            views.append({'buffer': 0, 'byteOffset': len(blob), 'byteLength': len(raw)})
            blob += raw + b'\0' * (-len(raw) % 4)
        kinds = [(5126, 'VEC3'), (5126, 'VEC3'), (5121, 'VEC4'), (5123, 'SCALAR')]
        accessors = [{'bufferView': i, 'componentType': t, 'count': len(a), 'type': k} for i, (a, (t, k)) in enumerate(zip(parts, kinds))]
        accessors[0] |= {'min': parts[0].min(0).tolist(), 'max': parts[0].max(0).tolist()}
        accessors[2]['normalized'] = True
        head = json.dumps({
            'asset': {'version': '2.0'}, 'scene': 0, 'scenes': [{'nodes': [0]}], 'nodes': [{'mesh': 0}],
            'meshes': [{'primitives': [{'attributes': {'POSITION': 0, 'NORMAL': 1, 'COLOR_0': 2}, 'indices': 3}]}],
            'accessors': accessors, 'bufferViews': views, 'buffers': [{'byteLength': len(blob)}],
        }, separators=(',', ':')).encode()
        head += b' ' * (-len(head) % 4)
        return (struct.pack('<4sII', b'glTF', 2, 28 + len(head) + len(blob)) + struct.pack('<I4s', len(head), b'JSON') + head
                + struct.pack('<I4s', len(blob), b'BIN\0') + blob)
