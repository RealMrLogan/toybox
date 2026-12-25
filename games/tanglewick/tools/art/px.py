"""A pixel at a time: small drawings from letters, with shading and an outline worked out from their shape."""
import numpy as np

INK = (0x26, 0x16, 0x2E)


def rgb(c):
    if isinstance(c, str): c = c.lstrip("#"); return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
    return tuple(int(v) for v in c[:3])


def mix(a, b, k): a, b = rgb(a), rgb(b); return tuple(round(x + (y - x) * k) for x, y in zip(a, b))
def light(c, k=0.25): return mix(c, (255, 250, 225), k)
def dark(c, k=0.3): return mix(c, (30, 14, 52), k)  # shadows lean to purple


class Art:
    """An RGBA picture. Out-of-range pixels are ignored."""

    def __init__(self, w, h): self.a = np.zeros((h, w, 4), np.uint8)
    w = property(lambda s: s.a.shape[1]); h = property(lambda s: s.a.shape[0])

    def copy(self): n = Art(self.w, self.h); n.a = self.a.copy(); return n

    def put(self, x, y, c, alpha=255):
        x, y = int(x), int(y)
        if c is not None and 0 <= x < self.w and 0 <= y < self.h: self.a[y, x] = (*rgb(c), alpha)
        return self

    def on(self, x, y): return 0 <= x < self.w and 0 <= y < self.h and self.a[y, x, 3] > 0

    def rect(self, x, y, w, h, c, alpha=255):
        for j in range(int(y), int(y + h)):
            for i in range(int(x), int(x + w)): self.put(i, j, c, alpha)
        return self

    def oval(self, cx, cy, rx, ry, c, alpha=255):
        for j in range(self.h):
            for i in range(self.w):
                if ((i + .5 - cx) / rx) ** 2 + ((j + .5 - cy) / ry) ** 2 <= 1: self.put(i, j, c, alpha)
        return self

    def line(self, x0, y0, x1, y1, c):
        n = int(max(abs(x1 - x0), abs(y1 - y0), 1))
        for i in range(n + 1): self.put(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c)
        return self

    def text(self, x, y, rows, colours, mirror=False):
        """Rows of letters, one letter a pixel; "." and " " are see-through. [mirror] adds the right half."""
        for j, r in enumerate(rows):
            if mirror: r = r + r[::-1]
            for i, ch in enumerate(r):
                if ch not in ". ": self.put(x + i, y + j, colours[ch])
        return self

    def paste(self, other, x=0, y=0):
        for j in range(other.h):
            for i in range(other.w):
                s = other.a[j, i]
                if s[3] and 0 <= x + i < self.w and 0 <= y + j < self.h:
                    d = self.a[y + j, x + i]; k = s[3] / 255
                    self.a[y + j, x + i, :3] = np.round(d[:3] * (1 - k) + s[:3] * k) if d[3] else s[:3]
                    self.a[y + j, x + i, 3] = max(d[3], s[3])
        return self

    def flip(self): n = self.copy(); n.a = n.a[:, ::-1].copy(); return n
    def moved(self, dx, dy): n = Art(self.w, self.h); return n.paste(self, dx, dy)

    def shade(self, k=0.16):
        """Lights the upper left edges and darkens the lower right ones."""
        src = self.copy()
        for y in range(self.h):
            for x in range(self.w):
                if not src.on(x, y) or src.a[y, x, 3] < 255: continue
                c = src.a[y, x]
                if not src.on(x + 1, y) or not src.on(x, y + 1): self.put(x, y, dark(c, k * 1.6))
                elif not src.on(x - 1, y) or not src.on(x, y - 1): self.put(x, y, light(c, k))
        return self

    def outline(self, c=INK, corners=False):
        src = self.copy()
        near = [(1, 0), (-1, 0), (0, 1), (0, -1)] + ([(1, 1), (-1, 1), (1, -1), (-1, -1)] if corners else [])
        for y in range(self.h):
            for x in range(self.w):
                if not src.on(x, y) and any(src.on(x + i, y + j) and src.a[y + j, x + i, 3] == 255 for i, j in near): self.put(x, y, c)
        return self

    def tint(self, c, k):
        m = self.a[..., 3] > 0
        self.a[m, :3] = np.round(self.a[m, :3] * (1 - k) + np.array(rgb(c)) * k); return self


def drawn(w, h, x, y, rows, colours, mirror=False, shade=0.16, ink=INK):
    a = Art(w, h).text(x, y, rows, colours, mirror)
    if shade: a.shade(shade)
    return a.outline(ink) if ink else a
