"""Every model in the game, as code. Each function returns a Model; MODELS names the files they go into.

Sizes that the rules rely on (how long a car or a raft is) are in LENGTHS, which a test compares with the game's own.
"""
import numpy as np
from shapes import Model, TINT, PLAIN, GLOW, rgb

OAT, CREAM, INK, PINK, BLUSH = '#F1DDBB', '#FBF1DE', '#33263B', '#F2A0A8', '#F7B9AE'
WHITE = np.ones(3)
YELLOW, ORANGE, RED, TEAL, WOOD = '#F6C445', '#EE8A3C', '#DE5148', '#3C9C95', '#C08552'


def stripes(*colors, n=None):
    n = n or len(colors)
    paints = [rgb(c) if isinstance(c, str) else c for c in colors]
    return lambda j, i: paints[int(j * n) % len(paints)]


# ---- Purl and the Knits

def eye(m, at, r=0.045):
    m.stuffed((2 * r,) * 3, INK, at=at, how=PLAIN, sides=8, bands=4)
    m.stuffed((r * 0.7,) * 3, '#FFFFFF', at=(at[0] + r * 0.35, at[1] + r * 0.5, at[2] - r * 0.72), how=PLAIN | GLOW, sides=5, bands=2)


def purl_body():
    """The jumper. White, because its own picture brings the stitches and colours: that goes once round, from collar to hem."""
    m = Model()
    q = np.array([(0.10, 0.0), (0.225, 0.03), (0.268, 0.11), (0.262, 0.20), (0.225, 0.29), (0.17, 0.355), (0.12, 0.385)])
    m.spun(q, WHITE, sides=16, wales=8)
    tall = -min(uv[:, 1].min() for uv in m.uv)
    m.uv = [np.stack([uv[:, 0], 1 + uv[:, 1] / tall], 1) for uv in m.uv]
    return m


def purl_trim():
    """What isn't jumper: cuffs, collar and tail."""
    m = Model()
    ring = lambda r, y: [(np.cos(a) * r, y, np.sin(a) * r) for a in np.linspace(0, 2 * np.pi, 14, endpoint=False)]
    m.cord(ring(0.225, 0.04), 0.042, WHITE, closed=True, how=TINT, sides=6)
    m.cord(ring(0.128, 0.375), 0.045, WHITE, closed=True, how=TINT, sides=6)
    m.pompom(0.105, CREAM, at=(0, 0.14, 0.285), seed=3, spikes=22)
    return m


def purl_head():
    m = Model()
    face = lambda j, i: rgb('#FFE6C4') if 0.62 < i < 0.88 and 0.12 < j < 0.52 else rgb(OAT)
    m.stuffed((0.50, 0.43, 0.46), face, square=0.92, at=(0, 0.19, 0), sides=16, bands=9)
    for s in (-1, 1):
        eye(m, (s * 0.118, 0.225, -0.205), 0.04)
        m.stuffed((0.085, 0.05, 0.03), BLUSH, at=(s * 0.17, 0.145, -0.175), rot=(0, s * -30, 0), how=PLAIN, sides=8, bands=3)
    m.stuffed((0.062, 0.042, 0.04), PINK, at=(0, 0.175, -0.232), how=PLAIN, sides=8, bands=4)
    for s in (-1, 1):
        m.cord([(0, 0.155, -0.232), (s * 0.025, 0.132, -0.226), (s * 0.055, 0.138, -0.217)], 0.008, INK, sides=4, how=PLAIN)
    m.pompom(0.055, OAT, at=(0, 0.405, -0.03), seed=5, spikes=10)
    return m


def purl_ear():
    """Stands on its own foot, so that it can flop."""
    m = Model()
    pts = [(0, 0, 0), (0, 0.10, 0.0), (0, 0.22, 0.005), (0, 0.34, 0.02), (0, 0.42, 0.04)]
    at = [0.045, 0.068, 0.078, 0.062, 0.032]
    m.cord(pts, at, OAT, sides=8)
    m.stuffed((0.078, 0.30, 0.05), PINK, at=(0, 0.215, -0.052), rot=(-3, 0, 0), sides=8, bands=5)
    return m


def purl_foot():
    return Model().stuffed((0.17, 0.11, 0.27), OAT, at=(0, 0.055, -0.03), square=0.85, sides=10, bands=5)


def purl_arm():
    m = Model()
    m.cord([(0, 0, 0), (0.035, -0.08, -0.02), (0.045, -0.15, -0.05)], [0.058, 0.055, 0.048], WHITE, sides=7, how=TINT)
    m.stuffed((0.10, 0.095, 0.10), OAT, at=(0.048, -0.185, -0.062), sides=8, bands=4)
    return m


def knit_body():
    """A baby: all one ball, in its own wool."""
    m = Model()
    m.stuffed((0.42, 0.40, 0.41), WHITE, at=(0, 0.20, 0), square=0.95, how=TINT, sides=12, bands=7)
    m.stuffed((0.23, 0.17, 0.10), CREAM, at=(0, 0.17, -0.165), sides=9, bands=4)
    for s in (-1, 1):
        eye(m, (s * 0.092, 0.262, -0.172), 0.033)
        m.stuffed((0.10, 0.06, 0.15), WHITE, at=(s * 0.09, 0.028, -0.06), how=TINT, sides=7, bands=3)
    m.stuffed((0.05, 0.034, 0.035), PINK, at=(0, 0.215, -0.216), how=PLAIN, sides=7, bands=3)
    m.pompom(0.07, CREAM, at=(0, 0.13, 0.205), seed=4, spikes=12)
    return m


def knit_ear():
    m = Model()
    m.cord([(0, 0, 0), (0, 0.08, 0), (0, 0.16, 0.01), (0, 0.21, 0.02)], [0.034, 0.05, 0.046, 0.024], WHITE, sides=7, how=TINT)
    m.stuffed((0.05, 0.13, 0.03), CREAM, at=(0, 0.105, -0.036), sides=6, bands=3)
    return m


def wool_ball():
    """What a bumped rabbit rolls up into."""
    m = Model()
    m.stuffed((0.5, 0.5, 0.5), WHITE * 0.9, at=(0, 0.25, 0), how=TINT | PLAIN, sides=12, bands=7)
    rng = np.random.default_rng(2)
    for k in range(9):
        a = np.linspace(0, 2 * np.pi, 12, endpoint=False)
        r = 0.262 * (1 - 0.03 * (k % 3))
        off = (k % 3 - 1) * 0.085
        ring = np.stack([np.cos(a) * np.sqrt(r * r - off * off), np.full(12, off), np.sin(a) * np.sqrt(r * r - off * off)], 1)
        from shapes import turn
        ring = ring @ turn(*[(20, 0, 10), (80, 10, 30), (60, 0, 110)][k // 3]).T + [0, 0.25, 0]
        m.cord(ring, 0.034, WHITE * rng.uniform(0.92, 1.0), closed=True, sides=4, how=TINT)
    return m


def strand():
    """One hop of string, standing up. The game stretches and leans it."""
    return Model().cord([(0, 0, 0), (0, 0.5, 0), (0, 1, 0)], 0.022, WHITE, sides=5, how=TINT)


# ---- Found on the way

def coin():
    return Model().button(0.2, WHITE, at=(0, 0.30, 0.0), rot=(90, 0, 0), thick=0.075, how=PLAIN | TINT, sides=14)


def basket(r, h, rim, lining):
    m = Model()
    weave = lambda j, i: rgb('#D9A566') if (int(j * 6) + int(i * 16)) % 2 else rgb('#B97F44')
    m.spun([(0, 0.02), (r * 0.80, 0.0), (r * 0.94, h * 0.33), (r, h * 0.66), (r * 1.02, h)], weave, sides=16)
    m.spun([(r * 0.98, h), (r * 0.85, h * 0.72), (0, h * 0.62)][::-1], lining, sides=14)
    m.cord([(np.cos(a) * r * 1.02, h, np.sin(a) * r * 1.02) for a in np.linspace(0, 2 * np.pi, 18, endpoint=False)], r * 0.1, rim, closed=True, sides=6)
    return m


def nest():
    m = basket(0.40, 0.26, '#E8B877', '#F7D9D0')
    m.stuffed((0.5, 0.14, 0.42), '#F4A6B0', at=(0.02, 0.22, 0.03), square=0.7, sides=10, bands=4)
    return m


def home_basket():
    m = basket(0.95, 0.55, '#E8B877', '#F7D9D0')
    m.stuffed((1.5, 0.3, 1.4), '#F4A6B0', at=(0, 0.42, 0), square=0.75, sides=14, bands=5)
    m.stuffed((0.8, 0.26, 0.4), CREAM, at=(0, 0.62, 0.42), square=0.6, sides=12, bands=5)
    arch = [(np.cos(a) * 0.97, 0.5 + np.sin(a) * 1.0, 0) for a in np.linspace(0, np.pi, 13)]
    m.cord(arch, 0.075, lambda j, i: rgb('#D9A566') if int(j * 14) % 2 else rgb('#B97F44'), sides=6)
    for s, c in ((-1, RED), (1, RED)):
        m.stuffed((0.34, 0.26, 0.12), c, at=(s * 0.19, 1.55, 0), rot=(0, 0, s * 18), square=0.8, sides=9, bands=4)
    m.stuffed((0.14, 0.14, 0.15), '#B93E3A', at=(0, 1.53, 0), sides=8, bands=4)
    return m


# ---- On the roads. They all go towards +x.

def wheels(m, xs, z, r=0.17, color=CREAM):
    for x in xs:
        for s in (-1, 1):
            m.button(r, color, at=(x, r, s * z), rot=(s * 90, 0, 0), thick=0.09)


def windows(m, at, size, color='#BFE6EF', turn_=0):
    m.stuffed(size, color, at=at, rot=(0, turn_, 0), square=0.45, sides=8, bands=3, how=PLAIN)


def lamps(m, x, y, z, how=PLAIN):
    for s in (-1, 1):
        m.stuffed((0.06, 0.11, 0.11), '#FFF0B0', at=(x, y, s * z), sides=7, bands=3, how=how)


def car():
    m = Model()
    m.stuffed((1.42, 0.36, 0.74), WHITE, at=(0, 0.33, 0), square=0.5, how=TINT, sides=16, bands=6)
    m.stuffed((0.80, 0.40, 0.62), CREAM, at=(-0.08, 0.62, 0), square=0.55, sides=14, bands=6)
    for s in (-1, 1):
        windows(m, (-0.27, 0.635, s * 0.295), (0.26, 0.19, 0.06)); windows(m, (0.09, 0.635, s * 0.295), (0.26, 0.19, 0.06))
    windows(m, (0.30, 0.63, 0), (0.06, 0.19, 0.42))
    lamps(m, 0.70, 0.36, 0.22)
    wheels(m, (-0.44, 0.44), 0.33)
    return m


def bus():
    m = Model()
    coat = lambda j, i: rgb(CREAM) if 0.42 < j < 0.58 else WHITE
    m.stuffed((2.42, 0.92, 0.80), WHITE, at=(0, 0.66, 0), square=0.36, tall=0.45, how=TINT, sides=16, bands=7)
    m.cord([(-1.12, 0.52, 0.41), (0, 0.52, 0.42), (1.12, 0.52, 0.41)], 0.04, CREAM)
    m.cord([(-1.12, 0.52, -0.41), (0, 0.52, -0.42), (1.12, 0.52, -0.41)], 0.04, CREAM)
    for s in (-1, 1):
        for x in (-0.84, -0.42, 0.0, 0.42, 0.84):
            windows(m, (x, 0.80, s * 0.39), (0.31, 0.28, 0.06))
    windows(m, (1.19, 0.80, 0), (0.06, 0.30, 0.56))
    lamps(m, 1.2, 0.42, 0.25)
    wheels(m, (-0.78, 0.78), 0.36, 0.2)
    return m


def tractor():
    m = Model()
    m.stuffed((0.74, 0.40, 0.44), WHITE, at=(0.36, 0.50, 0), square=0.5, how=TINT, sides=12, bands=5)
    m.stuffed((0.62, 0.72, 0.60), WHITE, at=(-0.30, 0.68, 0), square=0.45, how=TINT, sides=12, bands=6)
    m.stuffed((0.78, 0.13, 0.72), CREAM, at=(-0.30, 1.06, 0), square=0.6, sides=12, bands=4)
    for s in (-1, 1):
        windows(m, (-0.30, 0.80, s * 0.29), (0.36, 0.28, 0.06))
    windows(m, (0.01, 0.82, 0), (0.05, 0.26, 0.40))
    m.cord([(0.45, 0.66, 0.1), (0.45, 0.95, 0.1)], 0.04, INK, sides=5)
    m.stuffed((0.13, 0.12, 0.13), CREAM, at=(0.42, 1.05, 0.1), how=PLAIN, sides=7, bands=3)
    lamps(m, 0.72, 0.52, 0.13)
    for s in (-1, 1):
        m.button(0.32, '#4B3B52', at=(-0.36, 0.32, s * 0.30), rot=(s * 90, 0, 0), thick=0.13, dark=YELLOW)
        m.button(0.19, '#4B3B52', at=(0.46, 0.19, s * 0.24), rot=(s * 90, 0, 0), thick=0.11, dark=YELLOW)
    return m


def hay_cart():
    m = Model()
    m.stuffed((2.0, 0.26, 0.82), WOOD, at=(-0.2, 0.46, 0), square=0.35, sides=16, bands=4)
    for x, c in ((-0.85, '#F1C65A'), (-0.2, '#E8B645'), (0.45, '#F1C65A')):
        m.cord([(x, 0.80, -0.36), (x, 0.80, 0.36)], 0.29, c, sides=10)
    m.stuffed((0.62, 0.56, 0.5), WHITE, at=(0.98, 0.52, 0), square=0.7, how=TINT, sides=12, bands=5)
    m.stuffed((0.34, 0.36, 0.36), WHITE, at=(1.24, 0.86, 0), square=0.8, how=TINT, sides=10, bands=5)
    m.stuffed((0.2, 0.2, 0.26), CREAM, at=(1.39, 0.80, 0), how=PLAIN, sides=8, bands=4)
    for s in (-1, 1):
        m.stuffed((0.07, 0.07, 0.07), INK, at=(1.36, 0.95, s * 0.14), how=PLAIN, sides=6, bands=3)
        m.cord([(1.16, 1.0, s * 0.11), (1.14, 1.16, s * 0.18)], [0.05, 0.03], WHITE, sides=5, how=TINT)
        for x in (0.80, 1.14):
            m.stuffed((0.15, 0.34, 0.15), INK, at=(x, 0.15, s * 0.14), sides=6, bands=3)
    wheels(m, (-0.85, 0.35), 0.38, 0.25, WOOD)
    return m


def sleigh():
    m = Model()
    for s in (-1, 1):
        m.cord([(-0.85, 0.12, s * 0.27), (-0.6, 0.05, s * 0.27), (0.6, 0.05, s * 0.27), (0.92, 0.14, s * 0.27), (1.0, 0.36, s * 0.27), (0.84, 0.44, s * 0.27)], 0.04, YELLOW, sides=5, how=PLAIN)
        for x in (-0.45, 0.4):
            m.cord([(x, 0.05, s * 0.27), (x, 0.3, s * 0.25)], 0.035, YELLOW, sides=4, how=PLAIN)
    m.stuffed((1.62, 0.44, 0.74), WHITE, at=(0, 0.44, 0), square=0.55, how=TINT, sides=14, bands=5)
    m.stuffed((0.3, 0.66, 0.74), WHITE, at=(-0.66, 0.70, 0), square=0.6, how=TINT, sides=12, bands=5)
    for x, z, c, h in ((-0.25, 0.12, TEAL, 0.42), (0.12, -0.1, YELLOW, 0.52), (0.45, 0.1, '#8E6BC1', 0.36)):
        m.stuffed((0.36, h, 0.38), c, at=(x, 0.62 + h / 2 - 0.05, z), square=0.4, sides=9, bands=4)
        m.stuffed((0.40, 0.07, 0.10), CREAM, at=(x, 0.60 + h, z), sides=7, bands=3)
    return m


def snowcat():
    m = Model()
    for s in (-1, 1):
        m.stuffed((1.3, 0.36, 0.22), '#4B3B52', at=(0, 0.18, s * 0.30), square=0.6, sides=12, bands=4)
        for x in (-0.36, 0, 0.36):
            m.button(0.11, CREAM, at=(x, 0.18, s * 0.405), rot=(s * 90, 0, 0), thick=0.04)
    m.stuffed((1.12, 0.36, 0.62), WHITE, at=(-0.04, 0.48, 0), square=0.5, how=TINT, sides=14, bands=5)
    m.stuffed((0.66, 0.46, 0.58), WHITE, at=(-0.16, 0.80, 0), square=0.5, how=TINT, sides=12, bands=5)
    for s in (-1, 1):
        windows(m, (-0.16, 0.84, s * 0.28), (0.40, 0.24, 0.06))
    windows(m, (0.17, 0.84, 0), (0.06, 0.24, 0.40))
    m.stuffed((0.13, 0.42, 0.84), YELLOW, at=(0.72, 0.26, 0), rot=(0, 0, -12), square=0.5, sides=10, bands=4)
    m.pompom(0.1, CREAM, at=(-0.16, 1.08, 0), spikes=14)
    return m


def mouse():
    """Clockwork, with a key in its back."""
    m = Model()
    m.stuffed((0.98, 0.56, 0.62), WHITE, at=(-0.05, 0.36, 0), square=0.95, how=TINT, sides=14, bands=7)
    m.stuffed((0.44, 0.38, 0.40), WHITE, at=(0.42, 0.34, 0), how=TINT, sides=10, bands=5)
    m.stuffed((0.1, 0.1, 0.1), PINK, at=(0.64, 0.34, 0), how=PLAIN, sides=7, bands=4)
    for s in (-1, 1):
        m.stuffed((0.08, 0.30, 0.28), WHITE, at=(0.22, 0.64, s * 0.20), rot=(0, s * -20, 0), how=TINT, sides=10, bands=4)
        m.stuffed((0.05, 0.19, 0.17), PINK, at=(0.255, 0.64, s * 0.21), rot=(0, s * -20, 0), how=PLAIN, sides=8, bands=3)
        m.stuffed((0.07, 0.07, 0.07), INK, at=(0.55, 0.44, s * 0.12), how=PLAIN, sides=6, bands=3)
    m.cord([(-0.5, 0.26, 0), (-0.66, 0.20, 0.08), (-0.76, 0.27, -0.02)], [0.045, 0.035, 0.022], PINK, sides=5)
    m.cord([(-0.12, 0.60, 0), (-0.12, 0.82, 0)], 0.03, YELLOW, sides=5, how=PLAIN)
    for s in (-1, 1):
        m.cord([(-0.12 + s * 0.11 + 0.08 * np.cos(a), 0.90 + 0.08 * np.sin(a), 0) for a in np.linspace(0, 2 * np.pi, 8, endpoint=False)], 0.03, YELLOW, closed=True, sides=4, how=PLAIN)
    wheels(m, (-0.28, 0.24), 0.24, 0.12, YELLOW)
    return m


def night_bus():
    m = bus()
    for s in (-1, 1):
        for x in (-0.84, -0.42, 0.0, 0.42, 0.84):
            windows_glow(m, (x, 0.80, s * 0.405), (0.27, 0.24, 0.06))
    windows_glow(m, (1.20, 0.80, 0), (0.06, 0.26, 0.50))
    return m


def windows_glow(m, at, size):
    m.stuffed(size, '#FFE08A', at=at, square=0.45, sides=8, bands=3, how=PLAIN | GLOW)


def plane():
    m = Model()
    m.cord([(-0.72, 0.62, 0), (-0.45, 0.55, 0), (0, 0.50, 0), (0.45, 0.50, 0), (0.66, 0.50, 0)], [0.07, 0.15, 0.25, 0.25, 0.16], WHITE, sides=10, how=TINT)
    m.stuffed((0.46, 0.08, 1.50), CREAM, at=(0.12, 0.52, 0), square=0.7, sides=14, bands=4)
    m.stuffed((0.26, 0.06, 0.62), CREAM, at=(-0.66, 0.64, 0), square=0.7, sides=10, bands=3)
    m.stuffed((0.26, 0.34, 0.07), CREAM, at=(-0.68, 0.80, 0), rot=(0, 0, 14), square=0.7, sides=9, bands=4)
    m.stuffed((0.28, 0.22, 0.26), '#BFE6EF', at=(0.12, 0.75, 0), how=PLAIN, sides=9, bands=4)
    m.button(0.10, YELLOW, at=(0.70, 0.50, 0), rot=(0, 0, -90), thick=0.07)
    m.stuffed((0.05, 0.62, 0.09), INK, at=(0.79, 0.50, 0), rot=(25, 0, 0), how=PLAIN, sides=6, bands=4)
    for s in (-1, 1):
        m.cord([(0.18, 0.30, 0), (0.18, 0.12, s * 0.22)], 0.03, INK, sides=4)
        m.button(0.11, CREAM, at=(0.18, 0.11, s * 0.24), rot=(s * 90, 0, 0), thick=0.06)
    return m


def airship():
    m = Model()
    coat = lambda j, i: WHITE if int(i * 12) % 2 else WHITE * 0.80
    m.stuffed((2.5, 0.86, 0.90), WHITE, at=(0, 0.95, 0), square=0.9, how=TINT, sides=16, bands=8)
    for x, r in ((-0.6, 0.40), (0.6, 0.40), (0, 0.45)):
        m.cord([(x, 0.95 + np.cos(a) * r, np.sin(a) * r * 1.04) for a in np.linspace(0, 2 * np.pi, 14, endpoint=False)], 0.035, CREAM, closed=True, sides=5)
    m.stuffed((0.95, 0.34, 0.44), WOOD, at=(0.05, 0.26, 0), square=0.5, sides=12, bands=4)
    for s in (-1, 1):
        for x in (-0.2, 0.08, 0.36):
            windows(m, (x, 0.30, s * 0.215), (0.17, 0.14, 0.05), '#FFE08A')
        m.stuffed((0.4, 0.05, 0.42), CREAM, at=(-1.12, 0.95, s * 0.30), square=0.7, sides=8, bands=3)
        m.stuffed((0.4, 0.42, 0.05), CREAM, at=(-1.12, 0.95 + s * 0.30, 0), square=0.7, sides=8, bands=3)
    return m


# ---- On the streams. Purl stands on them at y = 0.

def button_raft():
    return Model().button(0.46, WHITE, at=(0, -0.11, 0), thick=0.11, how=PLAIN | TINT, sides=16)


def log(n):
    m = Model()
    L = n / 2 - 0.06
    m.cord([(x, -0.20, 0) for x in np.linspace(-L, L, 2 * n + 1)], 0.30, '#A8704A', sides=10, sideways=True, tip=0)
    for s in (-1, 1):
        t = np.linspace(0, 2 * np.pi, 11)
        for r, c, out in ((0.27, '#F0CD98', 0.012), (0.16, '#D9A566', 0.019), (0.07, '#F0CD98', 0.026)):
            ring = np.stack([np.full(11, s * (L + out)), -0.20 + np.cos(t) * r, np.sin(t) * r], 1)
            m.sheet(np.stack([np.tile([s * (L + out), -0.20, 0], (11, 1)), ring]), np.tile([s, 0, 0.0], (2, 11, 1)), c, how=PLAIN)
    return m


def leaf(n):
    m = Model()
    L = n * 0.48
    x = np.linspace(-1, 1, 11)
    wide = 0.45 * np.sqrt(np.clip(1 - np.abs(x) ** 2.6, 0, 1)) + 0.02
    vein = lambda j, i: rgb('#E98A33') if int(j * 10) % 2 else rgb('#F0A24A')
    top = np.stack([np.stack([x * L, 0.0 * x, -wide], 1), np.stack([x * L, -0.035 + 0 * x, 0 * x], 1), np.stack([x * L, 0 * x, wide], 1)])
    up = np.zeros((3, 11, 3)) + [0, 1, 0]
    m.sheet(top.transpose(1, 0, 2), up.transpose(1, 0, 2), vein)
    m.sheet(np.stack([top[0], top[0] * [0.86, 0, 0.8] + [0, -0.18, 0]]), np.zeros((2, 11, 3)) + [0, -0.3, -1], '#C96A26')
    m.sheet(np.stack([top[2], top[2] * [0.86, 0, 0.8] + [0, -0.18, 0]]), np.zeros((2, 11, 3)) + [0, -0.3, 1], '#C96A26')
    m.cord([(-L, 0.0, 0), (-L * 0.4, -0.02, 0), (L * 0.5, -0.02, 0), (L, 0.02, 0), (L + 0.12, 0.08, 0.03)], [0.02, 0.03, 0.04, 0.04, 0.04], '#C96A26', sides=5)
    return m


def floe(n):
    m = Model()
    m.stuffed((n * 0.95, 0.30, 0.90), '#F4FAFF', at=(0, -0.15, 0), square=0.32, tall=0.4, sides=16, bands=4)
    m.stuffed((n * 0.97, 0.12, 0.93), '#A9D4F2', at=(0, -0.24, 0), square=0.32, sides=16, bands=3)
    return m


def paper_boat(n):
    """A crescent moon on its back."""
    m = Model()
    L = n * 0.47
    m.stuffed((n * 0.94, 0.24, 0.86), '#F7DC7A', at=(0, -0.12, 0), square=0.45, sides=16, bands=4)
    for s in (-1, 1):
        m.cord([(s * (L - 0.22), -0.08, 0), (s * (L - 0.02), 0.04, 0), (s * (L + 0.0), 0.22, 0)], [0.2, 0.13, 0.04], '#F7DC7A', sides=7)
    return m


def cloud_raft(n):
    m = Model()
    m.stuffed((n * 0.92, 0.26, 0.84), '#FFFFFF', at=(0, -0.13, 0), square=0.5, sides=16, bands=4)
    for k in range(n + 1):
        x = (k / n - 0.5) * n * 0.80
        for s in (-1, 1):
            m.stuffed((0.50, 0.28, 0.30), '#FFFFFF' if (k + s) % 4 else '#FFE3EC', at=(x, -0.15, s * 0.36), sides=7, bands=3)
    return m


# ---- In the way

def trunk(m, h, r=0.09, color='#9A6240'):
    m.cord([(0, 0, 0), (0, h * 0.5, 0), (0, h, 0)], [r * 1.25, r, r], color, sides=7)


def round_tree(leafy, dots, seed=1):
    m = Model()
    trunk(m, 0.5)
    m.stuffed((0.98, 0.86, 0.94), leafy, at=(0, 0.92, 0), square=0.95, sides=11, bands=6)
    m.stuffed((0.62, 0.50, 0.60), leafy, at=(0.06, 1.42, 0), sides=9, bands=4)
    rng = np.random.default_rng(seed)
    for k in range(6):
        a, y = k * 2.4, rng.uniform(-0.45, 0.6)
        r = np.sqrt(1 - y * y)
        m.stuffed((0.12,) * 3, dots, at=(np.cos(a) * r * 0.48, 0.92 + y * 0.42, np.sin(a) * r * 0.46), how=PLAIN, sides=5, bands=2)
    return m


def bush(leafy, dots):
    m = Model()
    for x, z, s in ((-0.2, 0.05, 0.5), (0.2, 0.08, 0.46), (0.02, -0.12, 0.56)):
        m.stuffed((s, s * 0.95, s), leafy, at=(x, s * 0.42, z), sides=8, bands=4)
    for x, y, z in ((-0.26, 0.42, 0.2), (0.24, 0.40, 0.22), (0.05, 0.58, -0.02)):
        m.pompom(0.075, dots, at=(x, y, z), spikes=9)
    return m


def cone_tree(a, b, tip=None):
    m = Model()
    trunk(m, 0.3)
    for k, (r, y) in enumerate(((0.48, 0.24), (0.38, 0.62), (0.27, 0.98))):
        m.spun([(0, y - 0.02), (r * 0.8, y - 0.04), (r, y + 0.03), (r * 0.62, y + 0.26), (0.03, y + 0.56)], a if k % 2 == 0 else b, sides=11)
    if tip:
        m.pompom(0.10, tip, at=(0, 1.56, 0), spikes=14)
    return m


def flower(petal, middle):
    m = Model()
    m.cord([(0, 0, 0), (0.02, 0.2, 0), (0, 0.42, 0)], 0.03, '#5C9A4A', sides=5)
    for k in range(5):
        a = k * 2 * np.pi / 5
        m.stuffed((0.2, 0.2, 0.09), petal, at=(np.cos(a) * 0.14, 0.50 + np.sin(a) * 0.14, 0), sides=6, bands=2)
    m.button(0.09, middle, at=(0, 0.50, 0.03), rot=(90, 0, 0), thick=0.05, holes=2, sides=7)
    return m


def flowers(petal, middle):
    m = Model()
    m.stuffed((0.72, 0.14, 0.5), '#5C9A4A', at=(0, 0.05, 0.05), sides=10, bands=3)
    for x, z, s, c in ((-0.22, 0.08, 1.0, petal), (0.2, 0.14, 0.85, middle), (0.03, -0.12, 1.15, petal)):
        m.add(flower(c, middle if c == petal else petal), at=(x, 0.02, z), scale=s)
    return m


def pumpkin():
    m = Model()
    for k in range(7):
        a = k * 2 * np.pi / 7
        m.stuffed((0.40, 0.58, 0.40), '#EC8431' if k % 2 else '#F29A45', at=(np.cos(a) * 0.19, 0.30, np.sin(a) * 0.19), sides=8, bands=5)
    m.cord([(0, 0.5, 0), (0.02, 0.66, 0), (0.10, 0.74, 0)], [0.06, 0.05, 0.035], '#5C8A3C', sides=5)
    m.stuffed((0.26, 0.05, 0.18), '#6E9E47', at=(-0.13, 0.60, 0.05), rot=(10, 20, 15), sides=7, bands=3)
    return m


def haystack():
    m = Model()
    m.spun([(0.40, 0.0), (0.46, 0.14), (0.44, 0.40), (0.33, 0.66), (0.15, 0.88), (0, 0.95)], stripes('#F1C65A', '#E4AF40', '#F1C65A', '#F6D47A'), sides=12)
    m.cord([(np.cos(a) * 0.45, 0.32, np.sin(a) * 0.45) for a in np.linspace(0, 2 * np.pi, 12, endpoint=False)], 0.04, RED, closed=True, sides=5)
    return m


def snowman():
    m = Model()
    m.stuffed((0.74, 0.66, 0.72), '#FDFDFF', at=(0, 0.31, 0), sides=10, bands=5)
    m.stuffed((0.50, 0.46, 0.48), '#FDFDFF', at=(0, 0.80, 0), sides=9, bands=5)
    m.cord([(np.cos(a) * 0.215, 0.62, np.sin(a) * 0.215) for a in np.linspace(0, 2 * np.pi, 12, endpoint=False)], 0.06, RED, closed=True, sides=6)
    m.cord([(0.10, 0.60, 0.22), (0.13, 0.46, 0.33), (0.15, 0.34, 0.38)], 0.05, RED, sides=5)
    m.spun([(0.24, 0.96), (0.23, 1.06), (0.15, 1.18), (0, 1.24)], stripes(TEAL, CREAM, TEAL), sides=11)
    m.pompom(0.09, CREAM, at=(0, 1.28, 0), spikes=12)
    for s in (-1, 1):
        m.stuffed((0.06, 0.07, 0.05), INK, at=(s * 0.09, 0.86, 0.225), how=PLAIN, sides=6, bands=3)
    m.cord([(0, 0.79, 0.23), (0.01, 0.78, 0.36)], [0.035, 0.012], ORANGE, sides=5)
    for y in (0.30, 0.44):
        m.stuffed((0.08, 0.08, 0.05), INK, at=(0, y, 0.35), how=PLAIN, sides=5, bands=2)
    return m


def snow_rock():
    m = Model()
    m.stuffed((0.80, 0.52, 0.66), '#9DB6D6', at=(0, 0.22, 0), square=0.8, sides=10, bands=5)
    m.stuffed((0.70, 0.28, 0.58), '#FDFDFF', at=(0.0, 0.42, 0), square=0.85, sides=10, bands=4)
    m.stuffed((0.36, 0.30, 0.34), '#9DB6D6', at=(0.30, 0.13, 0.20), square=0.85, sides=8, bands=4)
    return m


def lamp_post():
    m = Model()
    m.spun([(0.2, 0), (0.2, 0.08), (0.09, 0.14), (0.055, 0.3), (0.05, 1.1)], '#4A4478', sides=8)
    m.stuffed((0.50, 0.50, 0.50), '#FFE08A', at=(0, 1.32, 0), square=0.9, how=PLAIN | GLOW, sides=10, bands=5)
    m.spun([(0.16, 1.54), (0.12, 1.60), (0, 1.68)], '#4A4478', sides=8)
    for k in range(4):
        a = k * np.pi / 2 + 0.78
        m.cord([(np.cos(a) * 0.10, 1.12, np.sin(a) * 0.10), (np.cos(a) * 0.255, 1.32, np.sin(a) * 0.255), (np.cos(a) * 0.16, 1.5, np.sin(a) * 0.16)], 0.02, '#4A4478', sides=4)
    return m


def toadstool():
    m = Model()
    m.cord([(0, 0, 0), (0.02, 0.2, 0), (0, 0.42, 0)], [0.15, 0.11, 0.12], CREAM, sides=8)
    m.stuffed((0.82, 0.62, 0.78), '#8D6BD0', at=(0, 0.38, 0), low=0.0, sides=12, bands=5)
    m.spun([(0.10, 0.40), (0.40, 0.375)], '#D9C8F2', sides=12)
    for k in range(6):
        a = k * 1.05; y = 0.35 if k % 2 else 0.7
        r = np.sqrt(1 - y * y)
        m.stuffed((0.13, 0.13, 0.13), '#BFF3E4', at=(np.cos(a) * r * 0.39, 0.38 + y * 0.30, np.sin(a) * r * 0.37), how=PLAIN | GLOW, sides=6, bands=3)
    return m


def star_tree(color, trunk_color, dots):
    """A fluffy cloud on a stick, with stars in it."""
    m = Model()
    m.cord([(0, 0, 0), (0, 0.3, 0), (0, 0.62, 0)], [0.09, 0.07, 0.07], stripes(trunk_color, CREAM, n=6), sides=7)
    for x, y, z, s in ((0, 1.18, 0, 0.72), (-0.27, 0.90, 0.05, 0.54), (0.27, 0.92, -0.03, 0.56), (0.02, 0.86, 0.22, 0.46)):
        m.stuffed((s, s * 0.86, s), color, at=(x, y, z), sides=8, bands=4)
    for x, y, z in ((-0.2, 1.10, 0.33), (0.25, 1.22, 0.26), (0.02, 0.92, 0.45), (0.36, 0.90, 0.24)):
        star(m, (x, y, z), 0.085, dots)
    return m


def star(m, at, r, color, how=PLAIN | GLOW, rot=(0, 0, 0)):
    a = np.linspace(0, 2 * np.pi, 11) + np.pi / 2
    q = np.where(np.arange(11) % 2 == 0, r, r * 0.5)
    ring = np.stack([np.cos(a) * q, np.sin(a) * q, 0 * a], 1)
    m.sheet(np.stack([np.tile([0, 0, r * 0.35], (11, 1)), ring, ring * 0.8 - [0, 0, r * 0.3]]), np.stack([np.tile([0, 0, 1.0], (11, 1)), ring / r, ring / r]), color, how=how, at=at, rot=rot)


def heart_bush():
    m = Model()
    m.stuffed((0.74, 0.30, 0.6), '#A7E0CF', at=(0, 0.12, 0), sides=11, bands=4)
    for x, y, z, s, c in ((-0.2, 0.40, 0.05, 1.0, '#F48FB1'), (0.2, 0.46, 0.0, 1.15, '#F7B1C8'), (0.02, 0.34, 0.2, 0.8, '#FFD166')):
        for k in (-1, 1):
            m.stuffed((0.17 * s, 0.26 * s, 0.13 * s), c, at=(x + k * 0.05 * s, y, z), rot=(0, 0, k * 34), sides=8, bands=4)
        m.cord([(x, 0.1, z), (x, y - 0.08, z)], 0.02, '#6BB7A2', sides=4)
    return m


def rainbow():
    m = Model()
    for k, c in enumerate(('#F2787F', '#F9B25E', '#FBE27A', '#8FD9A8', '#7FC4F0')):
        r = 0.46 - k * 0.075
        m.cord([(np.cos(a) * r, 0.1 + np.sin(a) * r * 1.35, 0) for a in np.linspace(0, np.pi, 8)], 0.044, c, sides=5)
    for s in (-1, 1):
        for x, y, z, q in ((0.33, 0.14, 0.05, 0.32), (0.22, 0.11, 0.14, 0.26), (0.42, 0.10, 0.12, 0.22)):
            m.stuffed((q, q * 0.9, q), '#FFFFFF', at=(s * x, y, z), sides=6, bands=3)
    return m


# ---- Rows that do something

def slider():
    """The zip's slider: brass, with its tab streaming behind. Goes towards +x."""
    m = Model()
    m.stuffed((1.5, 0.44, 0.86), '#F2C14E', at=(0.1, 0.30, 0), square=0.55, tall=0.6, how=PLAIN, sides=16, bands=6)
    m.stuffed((1.0, 0.20, 0.44), '#D79B2E', at=(0.12, 0.52, 0), square=0.6, how=PLAIN, sides=12, bands=4)
    m.cord([(0.28, 0.55, 0), (0.12, 0.80, 0), (-0.18, 0.80, 0), (-0.30, 0.58, 0)], 0.07, '#F2C14E', sides=6, how=PLAIN)
    m.cord([(-0.05, 0.86, 0), (-0.55, 0.92, 0), (-1.15, 0.84, 0)], [0.07, 0.13, 0.17], RED, sides=7)
    m.pompom(0.17, CREAM, at=(-1.35, 0.82, 0), spikes=18)
    return m


def tooth():
    """One pair of the zip's teeth, for a square's width of them the game draws four."""
    m = Model()
    for s in (-1, 1):
        m.stuffed((0.13, 0.12, 0.26), '#E9C46A', at=(s * 0.0625, 0.02, s * 0.06), square=0.5, how=PLAIN, sides=6, bands=2)
    return m


def needle():
    """Stands with its point at y = 1. The game pushes it up through its hole."""
    m = Model()
    m.spun([(0.085, -0.4), (0.085, 0.60), (0.06, 0.80), (0.018, 0.985), (0, 1.0)], WHITE, sides=8, how=PLAIN | TINT)
    return m


def eyelet():
    m = Model()
    m.cord([(np.cos(a) * 0.17, 0.02, np.sin(a) * 0.17) for a in np.linspace(0, 2 * np.pi, 12, endpoint=False)], 0.05, CREAM, closed=True, sides=5)
    m.sheet(np.stack([np.zeros((9, 3)) + [0, 0.012, 0], np.stack([np.cos(np.linspace(0, 2 * np.pi, 9)) * 0.16, np.full(9, 0.012), np.sin(np.linspace(0, 2 * np.pi, 9)) * 0.16], 1)]),
            np.tile([0, 1.0, 0], (2, 9, 1)), '#3A4A6E', how=PLAIN)
    return m


def paw():
    """The cat's paw, three squares wide, in a stripy cuff. Its sole is at y = 0."""
    m = Model()
    fur = lambda j, i: rgb('#F0A35A') if int(j * 9) % 3 else rgb('#D97E36')
    m.stuffed((2.7, 0.92, 1.12), '#F0A35A', at=(0, 0.46, -0.06), square=0.75, sides=16, bands=6)
    m.cord([(0, 0.55, -0.2), (0, 0.78, -0.7), (0, 1.08, -1.2), (0, 1.42, -1.65)], [0.62, 0.56, 0.54, 0.54], fur, sides=12, tip=0.3)
    m.cord([(np.cos(a) * 0.56, 1.42 + np.sin(a) * 0.44, -1.66 + np.sin(a) * 0.34) for a in np.linspace(0, 2 * np.pi, 12, endpoint=False)], 0.17, TEAL, closed=True, sides=6)
    for x in (-0.96, -0.33, 0.33, 0.96):
        m.stuffed((0.66, 0.62, 0.62), CREAM, at=(x, 0.32, 0.36 - abs(x) * 0.10), sides=10, bands=5)
        m.cord([(x, 0.40, 0.62 - abs(x) * 0.1), (x, 0.20, 0.72 - abs(x) * 0.1)], [0.05, 0.02], INK, sides=4, how=PLAIN)
    for x in (-0.5, 0, 0.5):
        m.cord([(x, 0.86, -0.35), (x, 0.93, -0.05), (x, 0.82, 0.18)], 0.055, '#D97E36', sides=5)
    return m


def loose_square():
    """One square of the loose rows, with its stitches coming undone at the sides."""
    m = Model()
    m.stuffed((0.94, 0.20, 0.94), WHITE, at=(0, -0.10, 0), square=0.28, tall=0.5, how=TINT, sides=12, bands=3)
    for s in (-1, 1):
        for x in (-0.25, 0.25):
            m.cord([(x - 0.12, -0.08, s * 0.44), (x, -0.01, s * 0.55), (x + 0.12, -0.08, s * 0.44)], 0.028, WHITE, sides=3, how=TINT)
    return m


def tassel():
    """The fringe at the blanket's sides, pointing towards +x."""
    m = Model()
    for z in (-0.33, 0, 0.33):
        m.stuffed((0.15, 0.15, 0.17), WHITE, at=(0.06, -0.05, z), how=TINT, sides=6, bands=2)
        for k in (-1, 0, 1):
            m.cord([(0.1, -0.05, z + k * 0.03), (0.35, -0.10, z + k * 0.06), (0.62, -0.17, z + k * 0.085)], [0.035, 0.036, 0.024], WHITE, sides=3, how=TINT)
    return m


def spark():
    """A tuft of wool, for landings and bumps."""
    return Model().pompom(0.1, WHITE, how=TINT, spikes=10)


def paw_shadow():
    t = np.linspace(0, 2 * np.pi, 21)
    ring = np.stack([np.cos(t) * 1.4, 0 * t, np.sin(t) * 0.48], 1)
    return Model().sheet(np.stack([ring * 0, ring]), np.tile([0, 1.0, 0], (2, 21, 1)), WHITE, how=PLAIN | TINT)


CARS = {'car': 1.5, 'bus': 2.5, 'tractor': 1.6, 'hay-cart': 2.7, 'sleigh': 1.9, 'snowcat': 1.6, 'mouse': 1.4, 'night-bus': 2.5, 'plane': 1.6, 'airship': 2.6}
LENGTHS = CARS | {'slider': 1.6}

OFF_THE_GROUND = {'purl-head', 'purl-ear', 'purl-arm', 'knit-ear', 'button'}

MODELS = {
    'purl-body': purl_body, 'purl-trim': purl_trim, 'purl-head': purl_head, 'purl-ear': purl_ear, 'purl-foot': purl_foot, 'purl-arm': purl_arm,
    'knit-body': knit_body, 'knit-ear': knit_ear, 'wool-ball': wool_ball, 'strand': strand,
    'button': coin, 'nest': nest, 'home': home_basket,
    'car': car, 'bus': bus, 'tractor': tractor, 'hay-cart': hay_cart, 'sleigh': sleigh, 'snowcat': snowcat, 'mouse': mouse, 'night-bus': night_bus, 'plane': plane, 'airship': airship,
    'raft-1': button_raft,
    'raft-meadow-2': lambda: log(2), 'raft-meadow-3': lambda: log(3), 'raft-harvest-2': lambda: leaf(2), 'raft-harvest-3': lambda: leaf(3),
    'raft-snowdrift-2': lambda: floe(2), 'raft-snowdrift-3': lambda: floe(3), 'raft-moonlight-2': lambda: paper_boat(2), 'raft-moonlight-3': lambda: paper_boat(3),
    'raft-clouds-2': lambda: cloud_raft(2), 'raft-clouds-3': lambda: cloud_raft(3),
    'meadow-tree': lambda: round_tree('#4F9E57', RED), 'meadow-bush': lambda: bush('#66B25B', '#FBE27A'), 'meadow-bloom': lambda: flowers('#F48FB1', '#FFD166'),
    'harvest-tree': lambda: round_tree('#D9692F', '#FBE27A', 4), 'harvest-bush': pumpkin, 'harvest-bloom': haystack,
    'snowdrift-tree': lambda: cone_tree('#F7FBFF', '#5E9AA8', RED), 'snowdrift-bush': snow_rock, 'snowdrift-bloom': snowman,
    'moonlight-tree': lambda: cone_tree('#4D5AA8', '#6A78C9', '#FFE08A'), 'moonlight-bush': toadstool, 'moonlight-bloom': lamp_post,
    'clouds-tree': lambda: star_tree('#FFC6DA', '#F2879F', '#FFF1A8'), 'clouds-bush': heart_bush, 'clouds-bloom': rainbow,
    'slider': slider, 'tooth': tooth, 'needle': needle, 'eyelet': eyelet, 'paw': paw, 'loose': loose_square, 'tassel': tassel, 'spark': spark, 'blot': paw_shadow,
}
