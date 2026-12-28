"""Every model in the game: painted wooden toys and what lies about between them. See shapes.py for the units."""
import numpy as np
from shapes import FIRST, GLOW, MATT, PLAIN, SECOND, Model, rgb

WHITE, CREAM, INK, SKIN = '#FFFFFF', '#FFF3DC', '#2B2F3A', '#F2C79B'
RED, ORANGE, YELLOW, GREEN, TEAL, BLUE, NAVY, PINK, BROWN = '#E4483B', '#F08A35', '#F7C23C', '#5FAE57', '#2FA39A', '#3E7FC4', '#2C4470', '#F0A3B4', '#8A5A3C'
WOOD, PALE = '#D9A066', '#EBC592'


def circle(n, rx=1.0, ry=None, start=0.0):
    t = np.linspace(0, 2 * np.pi, n, endpoint=False) + start
    return np.stack([np.cos(t) * rx, np.sin(t) * (rx if ry is None else ry)], 1)


def star(points, r, inner):
    t = np.arange(points * 2) * np.pi / points + np.pi / 2
    k = np.where(np.arange(points * 2) % 2 == 0, r, r * inner)
    return np.stack([np.cos(t) * k, np.sin(t) * k], 1)


# ---- Cars. The nose is at -z, and the wheels stand on y = 0.

def wheels(m, x=0.40, front=-0.52, back=0.50, r=0.2, wide=0.17):
    for z in (front, back):
        for s in (-1, 1):
            m.spun([(0, 0), (r * 0.8, 0), (r, wide * 0.25), (r, wide * 0.75), (r * 0.8, wide), (0, wide)], INK, sides=10, at=(s * x - (wide / 2), r, z), rot=(0, 0, -90), how=MATT)
            m.spun([(r * 0.52, 0), (r * 0.42, 0.03), (0, 0.035)], CREAM, sides=8, at=(s * (x + wide / 2), r, z), rot=(0, 0, -90 * s))
    return m


def driver(m, at, hat='cap', size=1.0):
    """A peg with a face and a hat in the second paint."""
    d = Model()
    d.spun([(0.15, 0), (0.17, 0.12), (0.12, 0.24)], WHITE, sides=8, how=SECOND)
    d.ball(0.36, SKIN, sides=10, bands=6, at=(0, 0.38, 0))
    for s in (-1, 1):
        d.ball((0.05, 0.075, 0.03), INK, sides=5, bands=3, at=(s * 0.075, 0.40, -0.168))
    if hat == 'cap':
        d.ball((0.39, 0.39, 0.39), WHITE, sides=10, bands=3, low=0.12, at=(0, 0.385, 0), how=SECOND)
        d.ball((0.3, 0.05, 0.26), WHITE, sides=8, bands=2, at=(0, 0.42, -0.17), how=SECOND)
    elif hat == 'ears':
        d.ball((0.385, 0.39, 0.385), WHITE, sides=10, bands=3, low=0.2, at=(0, 0.385, 0), how=SECOND)
        for s in (-1, 1):
            d.ball((0.2, 0.2, 0.08), WHITE, sides=8, bands=4, at=(s * 0.16, 0.58, 0.02), how=SECOND)
    elif hat == 'cone':
        d.spun([(0.2, 0.46), (0.02, 0.86)], WHITE, sides=10, how=SECOND)
        d.ball(0.1, YELLOW, sides=6, bands=4, at=(0, 0.88, 0))
    elif hat == 'helmet':
        d.ball((0.42, 0.42, 0.42), WHITE, sides=10, bands=4, low=-0.1, at=(0, 0.40, 0.02), how=SECOND)
        d.ball((0.34, 0.14, 0.1), '#9BD8E8', sides=8, bands=3, at=(0, 0.42, -0.165))
    return m.add(d, at=at, scale=size)


def number(m, at, rot, r=0.15):
    return m.cut(circle(10, r), 0.03, WHITE, at=at, rot=rot, round=0.01)


def car_bean():
    """A long racer, round at both ends."""
    m = wheels(Model(), x=0.42, r=0.21)
    m.ball((0.62, 0.42, 1.75), WHITE, tall=0.8, square=0.85, sides=14, bands=6, at=(0, 0.33, 0), how=FIRST)
    m.ball((0.2, 0.425, 1.70), WHITE, tall=0.8, square=0.85, sides=14, bands=6, at=(0, 0.345, 0), how=SECOND)
    for z in (-0.52, 0.5):
        m.cord([(-0.42, 0.21, z), (0.42, 0.21, z)], 0.045, INK, sides=5)
    m.ball((0.42, 0.14, 0.46), INK, sides=10, bands=3, at=(0, 0.50, 0.16), how=MATT)
    m.ball((0.36, 0.22, 0.05), '#BDE8F2', sides=8, bands=3, low=0, at=(0, 0.52, -0.10), rot=(-25, 0, 0))
    m.cut([(-0.03, 0), (0.42, 0), (0.42, 0.3), (0.2, 0.26)], 0.07, WHITE, at=(0, 0.42, 0.42), rot=(0, -90, 0), how=SECOND)
    return driver(m, (0, 0.40, 0.17), 'helmet')


def car_bug():
    m = wheels(Model(), x=0.40, r=0.2)
    m.ball((0.92, 0.5, 1.62), WHITE, square=0.75, sides=14, bands=6, low=-0.7, at=(0, 0.38, 0), how=FIRST)
    m.ball((0.74, 0.72, 0.95), lambda j, i: (('#BDE8F2', PLAIN) if 0.55 < j < 0.8 and int(i * 14) % 7 not in (3,) else (WHITE, FIRST)), square=0.7, sides=14, bands=8, at=(0, 0.60, 0.10), how=FIRST)
    m.ball((0.16, 0.74, 0.97), WHITE, square=0.7, sides=8, bands=8, at=(0, 0.605, 0.10), how=SECOND)
    for s in (-1, 1):
        m.ball((0.2, 0.2, 0.1), CREAM, sides=8, bands=4, at=(s * 0.28, 0.42, -0.74))
        m.ball((0.10, 0.10, 0.06), INK, sides=6, bands=3, at=(s * 0.28, 0.42, -0.785))
    m.cord([(-0.36, 0.24, -0.80), (0.36, 0.24, -0.80)], 0.045, CREAM, sides=6)
    m.cord([(-0.36, 0.24, 0.80), (0.36, 0.24, 0.80)], 0.045, CREAM, sides=6)
    return m


def car_truck():
    m = wheels(Model(), x=0.42, r=0.23)
    m.box((0.86, 0.18, 1.72), WHITE, at=(0, 0.33, 0), how=FIRST)
    m.box((0.82, 0.30, 0.42), WHITE, round=0.12, at=(0, 0.52, -0.62), how=FIRST)
    m.box((0.80, 0.56, 0.50), WHITE, round=0.1, at=(0, 0.66, -0.18), how=FIRST)
    m.box((0.66, 0.24, 0.52), '#BDE8F2', round=0.04, at=(0, 0.76, -0.18))
    m.box((0.82, 0.24, 0.34), '#BDE8F2', round=0.04, at=(0, 0.76, -0.18))
    for s in (-1, 1):
        m.box((0.07, 0.26, 0.86), WHITE, round=0.03, at=(s * 0.39, 0.52, 0.43), how=SECOND)
        m.ball(0.15, YELLOW, sides=8, bands=4, at=(s * 0.27, 0.50, -0.84))
    m.box((0.82, 0.26, 0.07), WHITE, round=0.03, at=(0, 0.52, 0.84), how=SECOND)
    for x, z, r in ((-0.16, 0.3, 0.17), (0.17, 0.42, 0.19), (-0.1, 0.62, 0.18)):
        m.ball(r * 2, ORANGE, sides=8, bands=5, at=(x, 0.55, z))
    return m


def car_duck():
    m = wheels(Model(), x=0.38, r=0.18)
    m.ball((0.86, 0.62, 1.45), WHITE, sides=14, bands=7, at=(0, 0.45, 0.05), how=FIRST)
    m.ball((0.3, 0.34, 0.5), WHITE, sides=8, bands=5, at=(0, 0.68, 0.70), rot=(-40, 0, 0), how=FIRST)
    m.ball(0.60, WHITE, sides=12, bands=7, at=(0, 0.92, -0.42), how=FIRST)
    m.ball((0.34, 0.12, 0.34), ORANGE, sides=8, bands=4, at=(0, 0.86, -0.76))
    for s in (-1, 1):
        m.ball((0.09, 0.12, 0.05), INK, sides=6, bands=4, at=(s * 0.17, 1.0, -0.66), rot=(0, -s * 25, 0))
        m.ball((0.14, 0.36, 0.7), WHITE, sides=8, bands=5, at=(s * 0.41, 0.52, 0.16), rot=(10, 0, 0), how=SECOND)
    m.spun([(0.30, 0.0), (0.33, 0.05), (0.30, 0.1)], WHITE, sides=12, at=(0, 0.66, -0.36), rot=(-14, 0, 0), how=SECOND)
    return m


def car_shoe():
    m = wheels(Model(), x=0.38, r=0.18)
    m.ball((0.80, 0.16, 1.74), CREAM, square=0.7, sides=14, bands=4, at=(0, 0.30, 0), how=PLAIN)
    m.ball((0.72, 0.52, 1.0), WHITE, sides=12, bands=6, low=-0.3, at=(0, 0.40, -0.36), how=FIRST)
    m.ball((0.70, 0.78, 0.95), WHITE, square=0.7, sides=12, bands=5, low=-0.4, high=0.75, at=(0, 0.46, 0.36), how=FIRST)
    m.ball((0.58, 0.1, 0.72), INK, square=0.8, sides=10, bands=3, at=(0, 0.75, 0.36), how=MATT)
    m.ball((0.66, 0.3, 0.42), CREAM, sides=10, bands=5, low=-0.2, at=(0, 0.38, -0.66))
    for k in range(3):
        m.cord([(-0.24, 0.62 + 0.06 * k, -0.36 + 0.17 * k), (0, 0.68 + 0.06 * k, -0.38 + 0.17 * k), (0.24, 0.62 + 0.06 * k, -0.36 + 0.17 * k)], 0.035, WHITE, sides=5, how=SECOND)
    return driver(m, (0, 0.62, 0.38), 'cap')


def car_banana():
    m = wheels(Model(), x=0.36, r=0.19)
    t = np.linspace(-1, 1, 11)
    pts = np.stack([0 * t, 0.28 + 0.40 * t ** 2, 0.92 * t], 1)
    r = 0.30 * (1 - np.abs(t) ** 4) ** 0.6 + 0.05
    m.cord(pts, r, WHITE, sides=10, how=FIRST)
    m.cord([(0, 0.66, -0.90), (0, 0.80, -0.98)], (0.07, 0.06), BROWN, sides=6)
    m.ball(0.12, BROWN, sides=6, bands=4, at=(0, 0.70, 0.95))
    for z in (-0.52, 0.5):
        m.cord([(-0.36, 0.19, z), (0.36, 0.19, z)], 0.05, INK, sides=5)
    m.ball((0.40, 0.12, 0.44), INK, sides=10, bands=3, at=(0, 0.55, 0.08), how=MATT)
    return driver(m, (0, 0.46, 0.08), 'ears')


def car_rocket():
    m = wheels(Model(), x=0.42, r=0.19)
    m.spun([(0.20, -0.86), (0.30, -0.6), (0.33, -0.1), (0.29, 0.36), (0.17, 0.72), (0, 0.98)],
           lambda j, i: (WHITE, SECOND) if j > 0.62 or j < 0.2 else (WHITE, FIRST), sides=12, at=(0, 0.45, 0), rot=(-90, 0, 0))
    m.spun([(0.12, 0), (0.2, -0.16)], INK, sides=10, at=(0, 0.45, 0.86), rot=(-90, 0, 0))
    for a in (0, 120, 240):
        m.cut([(0.2, 0), (0.52, 0.02), (0.52, 0.22), (0.24, 0.55)], 0.07, WHITE, at=(0, 0.45, 0.80), rot=(-90, 0, a + 90), how=SECOND)
    for z in (-0.45, 0.45):
        m.cord([(-0.42, 0.19, z), (0.42, 0.19, z)], 0.05, INK, sides=5)
    m.ball((0.40, 0.36, 0.56), '#BDE8F2', sides=12, bands=5, at=(0, 0.70, -0.06))
    return m


def car_bus():
    m = wheels(Model(), x=0.38, r=0.19)
    m.box((0.84, 0.44, 1.66), WHITE, round=0.09, at=(0, 0.46, 0), how=FIRST)
    m.box((0.80, 0.50, 1.50), WHITE, round=0.09, at=(0, 0.98, 0.05), how=FIRST)
    m.box((0.86, 0.08, 1.56), WHITE, round=0.03, at=(0, 0.72, 0.04), how=SECOND)
    for y, h in ((0.53, 0.2), (0.99, 0.24)):
        for z in (-0.48, -0.1, 0.28, 0.62):
            m.box((0.87 if y < 0.7 else 0.83, h, 0.26), '#BDE8F2', round=0.03, at=(0, y, z))
    m.box((0.62, 0.24, 1.56), '#BDE8F2', round=0.03, at=(0, 1.0, 0.03))
    m.box((0.62, 0.2, 1.70), '#BDE8F2', round=0.03, at=(0, 0.54, 0))
    for s in (-1, 1):
        m.ball(0.13, YELLOW, sides=8, bands=4, at=(s * 0.28, 0.36, -0.82))
    return m


def car_cheese():
    m = wheels(Model(), x=0.38, r=0.19)
    m.cut([(-0.84, 0.0), (0.84, 0.0), (0.84, 0.62), (0.70, 0.66), (-0.84, 0.16)], 0.80, WHITE, at=(0, 0.24, 0), rot=(0, -90, 0), how=FIRST, round=0.06)
    dark = rgb('#C9C2B4')
    for x, y, z, r in ((0.41, 0.42, 0.45, 0.13), (0.41, 0.62, 0.1, 0.09), (0.41, 0.36, -0.2, 0.10), (-0.41, 0.46, 0.3, 0.14), (-0.41, 0.36, -0.25, 0.09), (-0.41, 0.66, 0.6, 0.09)):
        m.ball((0.03, r * 2, r * 2), dark, sides=8, bands=4, at=(x, y, z), how=FIRST)
    m.ball((0.44, 0.12, 0.44), dark, sides=10, bands=3, at=(0, 0.74, 0.24), rot=(-18, 0, 0), how=FIRST)
    return driver(m, (0, 0.66, 0.24), 'ears')


def car_tub():
    m = wheels(Model(), x=0.38, r=0.17)
    m.ball((0.92, 0.95, 1.66), lambda j, i: (WHITE, FIRST), square=0.8, sides=14, bands=4, low=-0.75, high=0, at=(0, 0.72, 0))
    m.cord([(0.44 * np.cos(t), 0.72, 0.81 * np.sin(t)) for t in np.linspace(0, 2 * np.pi, 15)], 0.055, WHITE, sides=6, how=SECOND)
    m.ball((0.84, 0.12, 1.54), '#A9E1EE', square=0.9, sides=14, bands=3, at=(0, 0.66, 0))
    rng = np.random.default_rng(3)
    for k in range(9):
        r = rng.uniform(0.10, 0.17); a = rng.uniform(0, 6.3)
        m.ball(r * 2, WHITE, sides=7, bands=4, at=(np.cos(a) * 0.24, 0.72, np.sin(a) * 0.55), how=PLAIN)
    m.cord([(0, 0.72, -0.72), (0, 0.94, -0.74), (0, 0.98, -0.62), (0, 0.90, -0.54)], 0.04, YELLOW, sides=6)
    return driver(m, (0, 0.60, 0.18), 'cone')


CARS = ['bean', 'bug', 'truck', 'duck', 'shoe', 'banana', 'rocket', 'bus', 'cheese', 'tub']


# ---- Parts of the track

def pillar():
    """One brick of the towers that hold up a bridge: 1 high, to be stretched."""
    return Model().box((1.0, 1.0, 1.0), WHITE, round=0.09, how=FIRST)


def gantry(lanes):
    """The start: two posts with a banner, and three lamps to be lit one by one by the game."""
    half = lanes * 1.25 / 2 + 0.35 + 0.35
    m = Model()
    for s in (-1, 1):
        m.spun([(0.34, 0), (0.34, 0.14), (0.15, 0.2), (0.13, 3.3)], RED, sides=10, sharp=True, at=(s * half, 0, 0))
        m.ball(0.42, YELLOW, sides=10, bands=6, at=(s * half, 3.45, 0))
    n = int(half * 2 / 0.42)
    step = half * 2 / n
    for i in range(n):
        for j in range(2):
            m.box((step, 0.42, 0.14), WHITE if (i + j) % 2 else INK, round=0.01, at=(-half + (i + 0.5) * step, 2.46 + 0.42 * j, 0))
    return m


def lamp():
    return Model().ball(0.62, WHITE, sides=12, bands=7, how=FIRST)


def rail():
    """Two metres of railway on the table."""
    m = Model()
    for z in (-0.75, -0.25, 0.25, 0.75):
        m.box((1.5, 0.07, 0.24), PALE, round=0.02, at=(0, 0.035, z), how=MATT)
    for s in (-1, 1):
        m.box((0.10, 0.10, 2.0), '#A9B4C2', round=0.02, at=(s * 0.5, 0.10, 0))
    return m


def signal():
    m = Model()
    m.spun([(0.30, 0), (0.30, 0.12), (0.10, 0.18), (0.09, 1.7)], CREAM, sides=8, sharp=True)
    for a in (45, -45):
        m.box((1.1, 0.17, 0.05), RED, round=0.02, at=(0, 1.75, 0.02 * np.sign(a)), rot=(0, 0, a))
    m.box((0.9, 0.36, 0.14), INK, round=0.05, at=(0, 1.15, 0))
    return m


def loco():
    m = Model()
    for z in (-0.95, -0.3, 0.45, 1.0):
        for s in (-1, 1):
            m.spun([(0, 0), (0.27, 0), (0.27, 0.12), (0, 0.12)], RED, sides=10, sharp=True, at=(s * 0.5 - 0.06, 0.40, z), rot=(0, 0, -90))
    m.box((0.95, 0.28, 2.9), NAVY, at=(0, 0.62, 0))
    m.spun([(0.42, -1.35), (0.46, -1.2), (0.46, 0.55)], GREEN, sides=14, at=(0, 1.14, 0), rot=(90, 0, 0))
    m.spun([(0, -1.42), (0.36, -1.40), (0.42, -1.35)], YELLOW, sides=14, at=(0, 1.14, 0), rot=(90, 0, 0))
    m.spun([(0.17, 0), (0.15, 0.4), (0.27, 0.66), (0.2, 0.68)], RED, sides=10, at=(0, 1.5, -0.9))
    m.ball((0.36, 0.42, 0.36), YELLOW, sides=10, bands=5, at=(0, 1.62, -0.15))
    m.box((1.05, 1.25, 0.95), GREEN, round=0.08, at=(0, 1.32, 0.95))
    m.box((1.08, 0.42, 0.55), '#BDE8F2', round=0.03, at=(0, 1.55, 0.95))
    m.box((1.25, 0.12, 1.2), RED, round=0.05, at=(0, 2.0, 0.95))
    m.cut([(-0.5, 0), (0.5, 0), (0.0, 0.42)], 0.16, RED, at=(0, 0.2, -1.52), rot=(-60, 0, 0))
    return m


def wagon():
    m = Model()
    for z in (-0.75, 0.75):
        for s in (-1, 1):
            m.spun([(0, 0), (0.25, 0), (0.25, 0.12), (0, 0.12)], INK, sides=10, sharp=True, at=(s * 0.5 - 0.06, 0.38, z), rot=(0, 0, -90))
    m.box((0.95, 0.2, 2.6), NAVY, at=(0, 0.56, 0))
    m.box((1.1, 0.6, 2.5), WHITE, round=0.08, at=(0, 0.95, 0), how=FIRST)
    m.box((0.9, 0.1, 2.3), INK, round=0.02, at=(0, 1.22, 0), how=MATT)
    for k, (x, z, c) in enumerate(((-0.2, -0.8, RED), (0.2, -0.35, YELLOW), (-0.18, 0.1, BLUE), (0.2, 0.5, PINK), (-0.15, 0.85, ORANGE))):
        m.box((0.42, 0.42, 0.42), c, round=0.06, at=(x, 1.42, z), rot=(0, 17 * k, 0))
    return m


def paw():
    """The cat's front leg: its foot is on y = 0, and the rest goes up and away over the edge of the table."""
    fur, dark, belly = '#F0A04B', '#D67A2C', '#FFF1DC'
    m = Model()
    t = np.linspace(0, 1, 12)
    pts = np.stack([0 * t, 0.85 + 11 * t ** 1.2, -0.1 - 9 * t], 1)
    m.cord(pts, 0.78 + 0.35 * t, lambda j, i: fur if int(j * 13) % 3 else dark, sides=12, how=MATT)
    m.ball((2.3, 1.45, 2.5), belly, sides=14, bands=7, low=-0.95, at=(0, 0.70, 0.25), how=MATT)
    for x in (-0.72, -0.25, 0.25, 0.72):
        m.ball((0.62, 0.72, 0.8), belly, sides=9, bands=5, at=(x, 0.42, 1.32 - 0.25 * abs(x)), how=MATT)
    return m


def stand():
    """A turntable to look at a car on."""
    m = Model().spun([(0, 0), (1.75, 0), (1.8, 0.1), (1.8, 0.3), (1.7, 0.4), (0, 0.4)], lambda j, i: CREAM if j > 0.6 else RED, sides=32, sharp=True)
    for k in range(16):
        a = k * np.pi / 8
        m.ball(0.15, YELLOW, sides=6, bands=4, at=(1.8 * np.cos(a), 0.2, 1.8 * np.sin(a)))
    return m


def pointer():
    """Hangs over a player's car, with its tip at y = 0."""
    return Model().spun([(0, 0), (0.09, 0.02), (0.42, 0.62), (0.44, 0.72), (0.36, 0.80), (0, 0.80)], WHITE, sides=4, how=FIRST, sharp=True)


def puff():
    return Model().ball(1.0, WHITE, sides=7, bands=4, how=FIRST)


def spark():
    return Model().cut(star(5, 0.5, 0.5), 0.16, WHITE, how=FIRST)


# ---- What lies about on the table, by place

def slipper():
    m = Model()
    m.ball((2.2, 0.36, 5.2), CREAM, square=0.85, sides=16, bands=4, at=(0, 0.2, 0), how=MATT)
    m.ball((2.25, 1.9, 3.0), lambda j, i: TEAL if int(i * 16) % 4 else '#4FBDB3', square=0.9, sides=16, bands=6, low=-0.1, at=(0, 0.34, -1.0), how=MATT)
    m.ball((1.5, 0.9, 0.7), '#1F5F5A', sides=12, bands=4, low=0, at=(0, 0.42, 0.28), how=MATT)
    m.ball(0.8, YELLOW, sides=10, bands=6, at=(0, 1.35, -1.1), how=MATT)
    return m


def blocks():
    m = Model()
    for (x, y, z, a, c, k) in ((-0.8, 0.6, 0.1, 12, RED, 0), (0.6, 0.6, 0.0, -9, BLUE, 1), (-0.05, 1.8, 0.05, 24, YELLOW, 2)):
        m.box((1.2, 1.2, 1.2), c, at=(x, y, z), rot=(0, a, 0))
        b = Model()
        for r in ((0, 0, 0), (0, 90, 0), (0, 180, 0), (0, 270, 0), (-90, 0, 0)):
            shape = [circle(12, 0.36), star(5, 0.46, 0.5), np.array([(-0.38, -0.3), (0.38, -0.3), (0, 0.42)])][k]
            f = Model().cut(shape, 0.04, CREAM, at=(0, 0, 0.61), round=0.01)
            b.add(f, rot=r)
        m.add(b, at=(x, y, z), rot=(0, a, 0))
    return m


def beach_ball():
    c = [RED, CREAM, YELLOW, CREAM, BLUE, CREAM]
    return Model().ball(3.0, lambda j, i: WHITE if j > 0.95 or j < 0.05 else c[int(i * 6)], sides=18, bands=10, at=(0, 1.5, 0), rot=(20, 0, 24))


def top():
    m = Model()
    m.spun([(0, 0), (0.12, 0.25), (1.2, 1.0), (1.35, 1.25), (1.2, 1.5), (0.3, 1.95), (0.12, 2.1), (0.10, 2.9)],
           lambda j, i: [PALE, RED, YELLOW, TEAL, CREAM, RED, PALE][int(j * 7)], sides=18, at=(0, 0.08, 0), rot=(0, 0, 14))
    m.ball(0.42, RED, sides=10, bands=6, at=(-0.72, 2.95, 0))
    return m


def crayons():
    m = Model()
    for k, c in enumerate((RED, BLUE, GREEN)):
        a, z = (-14, 6, 24)[k], k * 0.75 - 0.75
        p = Model().spun([(0, 0), (0.27, 0), (0.27, 2.6), (0.2, 2.62), (0.09, 3.1), (0, 3.1)], lambda j, i, c=c: c if j < 0.2 or j > 0.55 else c, sides=10, sharp=True, rot=(0, 0, 90))
        p.spun([(0.285, 0.35), (0.285, 2.3)], rgb(c) * 0.72, sides=10, rot=(0, 0, 90))
        m.add(p, at=(1.4, 0.28, z), rot=(0, a, 0))
    return m


def dominoes():
    m = Model()
    for k in range(4):
        x = k * 0.72 - 1.1; lean = (-38, -24, -10, 0)[k]
        d = Model().box((0.24, 1.7, 0.9), INK, at=(0, 0.85, 0), round=0.05)
        for y, z in ((0.4, 0.2), (0.4, -0.2), (1.3, 0), (1.1, 0.25), (1.5, -0.25))[k % 2:]:
            for s in (-1, 1):
                d.ball((0.04, 0.17, 0.17), CREAM, sides=7, bands=2, at=(s * 0.12, y, z))
        m.add(d, at=(x, 0, 0), rot=(0, 0, lean))
    return m


def mug():
    m = Model()
    m.spun([(0, 0), (1.05, 0), (1.15, 0.15), (1.2, 2.3), (1.12, 2.36), (1.04, 2.3), (1.02, 1.95)], lambda j, i: CREAM if j < 0.2 or j > 0.62 else BLUE, sides=18)
    m.spun([(1.03, 1.9), (0, 1.92)], '#7A4A2B', sides=18)
    m.cord([(1.1, 1.8, 0), (1.75, 1.75, 0), (1.95, 1.2, 0), (1.7, 0.65, 0), (1.1, 0.55, 0)], 0.17, CREAM, sides=8)
    return m


def egg():
    m = Model()
    m.spun([(0, 0), (0.7, 0), (0.72, 0.12), (0.3, 0.3), (0.3, 0.55), (0.75, 0.95), (0.85, 1.35), (0.76, 1.36)], lambda j, i: RED if 0.75 < j < 0.86 else CREAM, sides=14)
    m.ball((1.5, 1.95, 1.5), '#F4D2AE', sides=14, bands=8, at=(0, 1.75, 0), how=MATT)
    return m


def toast():
    m = Model()
    o = [(-1.05, -1), (1.05, -1), (1.05, 0.5), (1.3, 0.85), (1.1, 1.25), (0.5, 1.35), (-0.5, 1.35), (-1.1, 1.25), (-1.3, 0.85), (-1.05, 0.5)]
    m.cut(o, 0.42, '#C98544', at=(0, 0.21, 0), rot=(-90, 0, 0), how=MATT)
    m.cut(np.array(o) * 0.86, 0.06, '#F2D09A', at=(0, 0.43, 0), rot=(-90, 0, 0), how=MATT, round=0.02)
    m.box((0.62, 0.2, 0.5), YELLOW, at=(0.1, 0.54, 0.05), rot=(0, 25, 0), round=0.06)
    return m


def milk_carton():
    m = Model()
    m.box((1.5, 2.3, 1.5), lambda j, i: CREAM, at=(0, 1.15, 0), round=0.04)
    m.box((1.52, 0.7, 1.52), BLUE, at=(0, 0.75, 0), round=0.04)
    m.cut([(-0.75, 0), (0.75, 0), (0.06, 0.75), (0.06, 1.0), (-0.06, 1.0), (-0.06, 0.75)], 1.5, BLUE, at=(0, 2.3, 0), round=0.02)
    m.cut(circle(12, 0.42, 0.5), 0.05, CREAM, at=(0, 0.75, 0.77), round=0.01)
    return m


def bowl():
    m = Model()
    m.spun([(0, 0), (0.8, 0), (0.85, 0.12), (1.5, 0.75), (1.75, 1.2), (1.66, 1.22), (1.5, 0.95)], lambda j, i: YELLOW if j < 0.62 else CREAM, sides=18)
    m.spun([(1.55, 0.95), (0, 1.0)], CREAM, sides=18)
    rng = np.random.default_rng(5)
    for k in range(13):
        a, r = rng.uniform(0, 6.3), np.sqrt(rng.uniform(0, 1)) * 1.15
        m.ball((0.42, 0.24, 0.42), ['#E9A23B', RED, '#E9A23B', '#7FB65A'][k % 4], sides=7, bands=4, at=(np.cos(a) * r, 1.04, np.sin(a) * r))
    return m


def spoon():
    m = Model()
    m.ball((0.95, 0.24, 1.4), '#C3CCD6', sides=12, bands=5, at=(0, 0.16, -1.5))
    m.cord([(0, 0.2, -0.9), (0, 0.3, 0), (0, 0.16, 1.9)], (0.1, 0.1, 0.18), '#C3CCD6', sides=7)
    return m


def berries():
    m = Model()
    for x, z, s, a in ((-0.6, 0.1, 1.0, 20), (0.55, 0.3, 0.85, -30), (0.05, -0.65, 0.8, 5)):
        b = Model().spun([(0, 0), (0.28, 0.12), (0.56, 0.62), (0.5, 0.95), (0.2, 1.08), (0, 1.08)], RED, sides=10)
        for k in range(5):
            b.ball((0.18, 0.06, 0.5), GREEN, sides=6, bands=3, at=(0.2 * np.sin(k * 1.257), 1.1, 0.2 * np.cos(k * 1.257)), rot=(12, k * 72, 0), how=MATT)
        m.add(b, at=(x, 0.42 * s, z), rot=(70, a, 0), scale=s)
    return m


def house(wall=CREAM, roof=RED):
    m = Model()
    m.box((2.2, 1.6, 1.9), wall, at=(0, 0.8, 0))
    m.cut([(-1.4, 0), (1.4, 0), (0, 1.25)], 2.2, roof, at=(0, 1.55, 0), round=0.06)
    m.box((0.36, 0.8, 0.36), wall, at=(0.65, 2.4, 0.3), round=0.04)
    m.box((0.5, 0.95, 0.06), BLUE, at=(-0.45, 0.48, 0.95), round=0.02)
    for x, z, w, d in ((0.5, 0.95, 0.55, 0.06),):
        m.box((w, 0.5, d), YELLOW, at=(x, 0.95, z), round=0.02)
    for s in (-1, 1):
        m.box((0.06, 0.5, 0.6), YELLOW, at=(s * 1.1, 0.95, 0), round=0.02)
    return m


def cottage(): return house('#F3C9A5', TEAL)


def tree():
    m = Model().spun([(0.22, 0), (0.18, 0.7)], BROWN, sides=8)
    for y, r, h in ((0.6, 1.05, 1.2), (1.35, 0.85, 1.1), (2.05, 0.62, 1.1)):
        m.spun([(0, y), (r, y + 0.02), (r * 0.94, y + 0.12), (0.05, y + h)], '#3F9460', sides=12)
    return m


def round_tree():
    m = Model().spun([(0.2, 0), (0.17, 0.9)], BROWN, sides=8)
    m.ball((1.9, 2.0, 1.9), '#79B84F', sides=14, bands=8, at=(0, 1.75, 0))
    return m


def station():
    m = Model()
    m.box((4.4, 0.4, 2.0), '#C9BBA8', at=(0, 0.2, 0))
    m.box((2.6, 1.3, 1.1), '#D9694F', at=(0, 1.0, -0.3))
    m.cut([(-1.7, 0), (1.7, 0), (1.3, 0.6), (-1.3, 0.6)], 1.9, NAVY, at=(0, 1.62, 0), round=0.06)
    for x in (-1.9, 1.9):
        m.spun([(0.07, 0.4), (0.07, 1.7)], CREAM, sides=6, at=(x, 0, 0.6))
        m.ball(0.34, YELLOW, sides=8, bands=5, at=(x, 1.8, 0.6), how=GLOW)
    for x in (-0.8, 0, 0.8):
        m.box((0.42, 0.62, 0.05), CREAM, at=(x, 0.98, 0.26), round=0.02)
    m.cut(circle(14, 0.32), 0.1, CREAM, at=(0, 1.95, 0.98), round=0.02)
    return m


def cow():
    m = Model()
    m.ball((0.95, 0.9, 1.6), CREAM, square=0.8, sides=12, bands=6, at=(0, 0.95, 0))
    for x, y, z, r in ((0.42, 1.1, 0.3, 0.3), (-0.42, 1.0, -0.2, 0.34), (0.1, 1.36, -0.35, 0.3)):
        m.ball((r * 1.5, r * 1.2, r * 1.8), INK, sides=8, bands=4, at=(x * 0.86, y * 0.98, z))
    for x in (-0.28, 0.28):
        for z in (-0.5, 0.5):
            m.cord([(x, 0.08, z), (x, 0.7, z)], 0.13, CREAM, sides=7)
    m.ball((0.6, 0.6, 0.65), CREAM, sides=10, bands=6, at=(0, 1.4, -0.95))
    m.ball((0.5, 0.32, 0.3), PINK, sides=9, bands=5, at=(0, 1.27, -1.22))
    for s in (-1, 1):
        m.ball((0.34, 0.16, 0.12), INK, sides=7, bands=4, at=(s * 0.4, 1.55, -0.85))
        m.ball((0.08, 0.1, 0.05), INK, sides=5, bands=3, at=(s * 0.16, 1.5, -1.24))
    return m


def flowerpot():
    m = Model()
    m.spun([(0, 0), (0.8, 0), (1.1, 1.5), (1.25, 1.5), (1.28, 1.9), (1.1, 1.9), (1.05, 1.7), (0, 1.72)], lambda j, i: '#5B3B28' if j > 0.8 else '#D0693F', sides=16, sharp=True, how=MATT)
    for k, c in enumerate((PINK, YELLOW, RED)):
        a = k * 2.09
        x, z, h = np.cos(a) * 0.5, np.sin(a) * 0.5, 2.7 + 0.35 * k
        m.cord([(x * 0.5, 1.7, z * 0.5), (x, h, z)], 0.07, GREEN, sides=6, how=MATT)
        blossom(m, (x, h, z), c, 0.62, (18 * np.sin(a) + 14, 0, -18 * np.cos(a)))
    return m


def blossom(m, at, color, r, rot=(0, 0, 0)):
    f = Model()
    for k in range(6):
        a = k * np.pi / 3
        f.ball((r * 0.95, r * 0.22, r * 0.62), color, sides=8, bands=4, at=(np.cos(a) * r * 0.62, 0, -np.sin(a) * r * 0.62), rot=(0, np.degrees(a), 0), how=MATT)
    f.ball((r * 0.72, r * 0.45, r * 0.72), '#F6B93B' if color != YELLOW else BROWN, sides=9, bands=5, at=(0, r * 0.1, 0), how=MATT)
    return m.add(f, at=at, rot=rot)


def daisies():
    m = Model()
    for x, z, h, c in ((-0.6, 0.2, 1.1, CREAM), (0.55, 0.45, 0.8, CREAM), (0.15, -0.6, 1.4, CREAM)):
        m.cord([(x * 0.7, 0, z * 0.7), (x, h, z)], 0.06, GREEN, sides=6, how=MATT)
        blossom(m, (x, h, z), c, 0.55, (22, 0, -x * 20))
        m.ball((0.36, 0.1, 0.9), GREEN, sides=7, bands=3, at=(x * 0.9, 0.2, z + 0.4), rot=(-20, x * 60, 0), how=MATT)
    return m


def watering_can():
    c = TEAL
    m = Model()
    m.spun([(0, 0), (1.05, 0), (1.05, 0.12), (0.95, 1.9), (0.8, 1.95), (0.8, 1.7), (0, 1.7)], lambda j, i: '#1E6F69' if j > 0.8 else c, sides=16, sharp=True)
    m.spun([(1.07, 0.5), (1.05, 0.8)], YELLOW, sides=16)
    m.cord([(0.8, 0.5, 0), (1.7, 1.3, 0), (2.3, 2.0, 0)], (0.24, 0.17, 0.15), c, sides=8)
    m.spun([(0.15, 0), (0.5, 0.3), (0, 0.36)], YELLOW, sides=10, at=(2.3, 2.0, 0), rot=(0, 0, -50))
    m.cord([(-0.9, 0.5, 0), (-1.7, 0.8, 0), (-1.8, 1.8, 0), (-0.8, 2.6, 0), (0.6, 2.4, 0), (0.85, 1.85, 0)], 0.12, c, sides=7)
    return m


def snail():
    m = Model()
    m.cord([(0, 0.18, 1.2), (0, 0.24, 0.2), (0, 0.26, -0.7), (0, 0.75, -1.15)], (0.12, 0.34, 0.33, 0.26), '#E8C08A', sides=9, how=MATT)
    m.cut(circle(16, 0.95), 0.75, '#C9643F', at=(0, 1.1, 0.25), rot=(0, 90, 0), round=0.24)
    for s in (-1, 1):
        for r in (0.62, 0.3):
            m.cut(circle(14, r), 0.06, CREAM if r > 0.5 else '#C9643F', at=(s * (0.40 if r > 0.5 else 0.43), 1.1, 0.25), rot=(0, 90, 0), round=0.02)
        m.cord([(s * 0.12, 0.95, -1.2), (s * 0.24, 1.45, -1.35)], 0.05, '#E8C08A', sides=5)
        m.ball(0.18, INK, sides=6, bands=4, at=(s * 0.24, 1.5, -1.35))
    return m


def mushroom():
    m = Model().spun([(0.45, 0), (0.36, 0.4), (0.40, 1.1)], CREAM, sides=12, how=MATT)
    m.ball((2.2, 1.7, 2.2), RED, sides=16, bands=5, low=0, at=(0, 0.95, 0))
    m.spun([(0.4, 1.0), (1.1, 0.95)], CREAM, sides=16, how=MATT)
    for a, f in ((0.3, 0.9), (1.7, 0.6), (2.9, 1.0), (4.1, 0.65), (5.3, 0.95), (0, 1.5)):
        d = np.array([np.cos(a) * np.cos(f), np.sin(f), np.sin(a) * np.cos(f)])
        m.ball(0.36, CREAM, sides=7, bands=4, at=(d[0] * 1.06, 0.95 + d[1] * 0.81, d[2] * 1.06))
    return m


def ladybird():
    m = Model()
    m.ball((1.5, 1.3, 1.8), RED, sides=14, bands=5, low=0, at=(0, 0.12, 0.1))
    m.ball((0.9, 0.75, 0.8), INK, sides=10, bands=5, at=(0, 0.36, -0.85))
    m.ball((0.07, 1.34, 1.84), INK, sides=8, bands=6, low=0, at=(0, 0.12, 0.1))
    for s in (-1, 1):
        for x, y, z in ((0.45, 0.62, -0.25), (0.5, 0.52, 0.45), (0.22, 0.72, 0.15)):
            m.ball((0.3, 0.16, 0.32), INK, sides=7, bands=3, at=(s * x, y, z), rot=(0, 0, -s * 40))
        m.ball(0.16, CREAM, sides=6, bands=4, at=(s * 0.2, 0.55, -1.16))
    return m


def moon_lamp():
    m = Model().spun([(0, 0), (0.9, 0), (0.9, 0.2), (0.3, 0.3), (0.25, 0.7)], WOOD, sides=14, sharp=True)
    t = np.linspace(0.5, 2 * np.pi - 0.5, 16)
    out = np.stack([np.cos(t) * 1.4, np.sin(t) * 1.4], 1)
    inn = np.stack([np.cos(t[::-1]) * 1.05 + 0.55, np.sin(t[::-1]) * 1.12], 1)
    c = Model()
    for k in range(15):
        a, b, p, q = out[k], out[k + 1], inn[15 - k], inn[14 - k]
        for z, n in ((-0.3, -1), (0.3, 1)):
            c.sheet([[(*a, z), (*b, z)], [(*p, z), (*q, z)]], np.tile([0, 0, n], (2, 2, 1)), '#FFE9A0', how=GLOW)
        c.sheet([[(*a, -0.3), (*b, -0.3)], [(*a, 0.3), (*b, 0.3)]], [[(*a, 0), (*b, 0)]] * 2, '#FFD873', how=GLOW)
        c.sheet([[(*p, -0.3), (*q, -0.3)], [(*p, 0.3), (*q, 0.3)]], [[(-1, 0, 0), (-1, 0, 0)]] * 2, '#F5C45C', how=GLOW)
    return m.add(c, at=(0, 2.0, 0), rot=(0, 0, 20))


def books():
    m = Model()
    for k, (c, w, d, a) in enumerate((('#C94F5C', 3.0, 2.2, 4), ('#4C7FB8', 2.7, 2.0, -7), ('#E2A33C', 2.3, 1.7, 9))):
        y = 0.24 + k * 0.46
        m.box((w, 0.44, d), c, at=(0, y, 0), rot=(0, a, 0), round=0.05)
        b = Model().box((w - 0.1, 0.30, d - 0.06), CREAM, at=(0.1, 0, 0.09), round=0.02, how=MATT)
        m.add(b, at=(0, y, 0), rot=(0, a, 0))
    return m


def clock():
    m = Model()
    m.cut(circle(18, 1.25), 0.9, '#E2574C', at=(0, 1.55, 0), round=0.12)
    m.cut(circle(18, 1.02), 0.06, CREAM, at=(0, 1.55, 0.47), round=0.01)
    m.box((0.1, 0.72, 0.05), INK, at=(0, 1.85, 0.53), round=0.01); m.box((0.52, 0.1, 0.05), INK, at=(0.24, 1.55, 0.53), round=0.01)
    for s in (-1, 1):
        m.cord([(s * 0.75, 0.62, 0), (s * 1.05, 0.08, 0)], 0.12, YELLOW, sides=7)
        m.ball((0.95, 0.75, 0.95), YELLOW, sides=12, bands=4, low=0, at=(s * 0.72, 2.6, 0), rot=(0, 0, -s * 28))
    m.ball(0.3, YELLOW, sides=8, bands=5, at=(0, 3.05, 0))
    return m


def teddy():
    f, l = '#B57B4A', '#E6BE8C'
    m = Model()
    m.ball((1.9, 2.0, 1.6), f, sides=14, bands=8, at=(0, 1.0, 0), how=MATT)
    m.ball((1.2, 1.3, 0.5), l, sides=10, bands=6, at=(0, 0.95, 0.62), how=MATT)
    m.ball((1.7, 1.5, 1.5), f, sides=14, bands=8, at=(0, 2.45, 0.05), how=MATT)
    m.ball((0.8, 0.6, 0.5), l, sides=10, bands=6, at=(0, 2.25, 0.7), how=MATT)
    m.ball((0.26, 0.2, 0.16), INK, sides=7, bands=4, at=(0, 2.4, 0.95))
    for s in (-1, 1):
        m.ball((0.65, 0.65, 0.35), f, sides=9, bands=5, at=(s * 0.68, 3.08, 0), how=MATT)
        m.ball((0.36, 0.36, 0.2), l, sides=8, bands=4, at=(s * 0.68, 3.08, 0.12), how=MATT)
        m.ball(0.17, INK, sides=6, bands=4, at=(s * 0.33, 2.62, 0.72))
        m.ball((0.65, 1.25, 0.65), f, sides=9, bands=6, at=(s * 1.02, 1.25, 0.2), rot=(-20, 0, s * 28), how=MATT)
        m.ball((0.75, 0.75, 1.3), f, sides=9, bands=6, at=(s * 0.66, 0.38, 0.85), how=MATT)
        m.ball((0.5, 0.5, 0.14), l, sides=8, bands=4, at=(s * 0.66, 0.40, 1.47), how=MATT)
    m.cut([(-0.6, -0.3), (0, 0), (0.6, -0.3), (0.6, 0.3), (0, 0.02), (-0.6, 0.3)], 0.2, RED, at=(0, 1.78, 0.78))
    return m


def stars():
    m = Model()
    for x, z, r, a, c in ((-0.6, 0.2, 0.9, 10, '#FFE48A'), (0.8, -0.2, 0.65, 40, '#BFE4F5'), (0.35, 0.95, 0.5, 65, '#FFC4D2')):
        m.cut(star(5, r, 0.52), 0.3, c, at=(x, 0.16, z), rot=(-90, a, 0), round=0.08, how=PLAIN)
    return m


def cat():
    """Fast asleep, for now."""
    f, d, w = '#F0A04B', '#D67A2C', '#FFF1DC'
    m = Model()
    t = np.linspace(0, 1, 13)
    ring = lambda a: (np.cos(a) * 1.75, 0.85, np.sin(a) * 1.35)
    m.cord([ring(a) for a in np.linspace(0.1, 4.6, 13)], 0.55 + 0.55 * np.sin(np.pi * (0.25 + 0.6 * t)), lambda j, i: f if int(j * 14) % 3 else d, sides=12, how=MATT)
    m.cord([(1.75, 0.6, 0.2), (1.9, 0.42, 1.2), (1.0, 0.38, 2.1), (-0.4, 0.36, 2.25), (-1.2, 0.36, 2.0)], (0.42, 0.4, 0.36, 0.33, 0.3), lambda j, i: f if int(j * 6) % 2 else d, sides=9, how=MATT)
    m.ball((1.9, 1.5, 1.7), f, sides=14, bands=8, at=(-0.35, 1.0, 1.05), how=MATT)
    m.ball((0.95, 0.6, 0.6), w, sides=10, bands=6, at=(-0.35, 0.78, 1.78), how=MATT)
    m.ball((0.22, 0.16, 0.14), PINK, sides=6, bands=4, at=(-0.35, 0.96, 2.06))
    for s in (-1, 1):
        x = -0.35 + s * 0.58
        m.spun([(0.36, 0), (0.03, 0.62)], d, sides=8, at=(x, 1.52, 0.9), rot=(0, 0, -s * 14), how=MATT)
        m.cord([(-0.35 + s * 0.24, 1.10, 1.83), (-0.35 + s * 0.40, 1.02, 1.82), (-0.35 + s * 0.56, 1.12, 1.72)], 0.035, INK, sides=5)
    return m


def wool():
    m = Model()
    c, d = rgb('#E0607E'), rgb('#C24565')
    m.ball(2.3, lambda j, i: c, sides=14, bands=9, at=(0, 1.15, 0), how=MATT)
    for k, (rx, ry) in enumerate(((20, 0), (75, 40), (100, 100), (60, 150))):
        for o in (-0.35, 0, 0.35):
            r = np.sqrt(1.18 ** 2 - o ** 2)
            a = np.linspace(0, 2 * np.pi, 15)
            q = np.stack([np.cos(a) * r, np.full(15, o), np.sin(a) * r], 1)
            m.cord(q, 0.06, d if k % 2 else '#F08FA6', sides=4, at=(0, 1.15, 0), rot=(rx, ry, 0), how=MATT, tip=0)
    m.cord([(0.8, 0.2, 0.7), (1.7, 0.07, 1.0), (2.2, 0.07, 0.3), (2.9, 0.07, 0.8)], 0.07, c, sides=5, how=MATT)
    return m


def toy_mouse():
    m = Model()
    m.ball((1.2, 1.1, 2.0), '#A9B2C3', sides=12, bands=6, low=-0.7, at=(0, 0.4, 0), how=MATT)
    for s in (-1, 1):
        m.ball((0.6, 0.6, 0.16), PINK, sides=9, bands=5, at=(s * 0.42, 1.0, -0.45), how=MATT)
        m.ball(0.14, INK, sides=6, bands=4, at=(s * 0.26, 0.66, -0.86))
    m.ball(0.2, PINK, sides=7, bands=4, at=(0, 0.42, -1.03))
    m.cord([(0, 0.3, 0.95), (0.3, 0.1, 1.7), (-0.2, 0.08, 2.4), (0.3, 0.08, 3.0)], 0.07, PINK, sides=5, how=MATT)
    return m


def toy_fish():
    m = Model()
    t = np.linspace(0, 2 * np.pi, 16, endpoint=False)
    m.cut(np.stack([np.cos(t) * 1.3, np.sin(t) * 0.75], 1), 0.6, BLUE, at=(0, 0.32, 0), rot=(-90, 0, 0), round=0.2)
    m.cut([(0, 0), (1.0, -0.75), (0.8, 0), (1.0, 0.75)], 0.4, ORANGE, at=(1.1, 0.3, 0), rot=(-90, 0, 0), round=0.08)
    m.ball((0.34, 0.12, 0.34), CREAM, sides=9, bands=3, at=(-0.75, 0.62, 0.15)); m.ball((0.17, 0.1, 0.17), INK, sides=7, bands=3, at=(-0.75, 0.68, 0.15))
    for k in (0, 1):
        m.cut([(-0.07, -0.55), (0.07, -0.55), (0.07, 0.55), (-0.07, 0.55)], 0.06, YELLOW, at=(-0.15 + 0.5 * k, 0.63, 0), rot=(-90, 0, 0), round=0.01)
    return m


def cushion():
    m = Model()
    m.ball((3.4, 1.3, 3.4), lambda j, i: '#7E6BB0' if int(i * 16) % 2 else '#9684C6', square=0.6, tall=1.0, sides=16, bands=6, at=(0, 0.6, 0), how=MATT)
    m.ball(0.4, YELLOW, sides=8, bands=4, at=(0, 1.22, 0))
    return m


def dish():
    m = Model()
    m.spun([(0, 0), (1.3, 0), (1.05, 0.8), (0.95, 0.8), (0.85, 0.5), (0, 0.5)], lambda j, i: '#8A5A3C' if j > 0.75 else RED, sides=16, sharp=True)
    for k in range(9):
        a = k * 2.4; r = 0.24 * np.sqrt(k)
        m.ball((0.34, 0.26, 0.34), '#A86B42' if k % 2 else '#C4854F', sides=7, bands=4, at=(np.cos(a) * r, 0.56, np.sin(a) * r), how=MATT)
    return m


# What lies about, the big things first. [Scenery] in the game has the same names; a test keeps the two the same.
PLACES = {
    'rug': ['slipper', 'beach-ball', 'blocks', 'top', 'crayons', 'dominoes'],
    'breakfast': ['bowl', 'mug', 'milk-carton', 'toast', 'egg', 'berries', 'spoon'],
    'railway': ['station', 'house', 'cottage', 'round-tree', 'tree', 'cow'],
    'garden': ['watering-can', 'flowerpot', 'mushroom', 'snail', 'ladybird', 'daisies'],
    'bedtime': ['teddy', 'books', 'clock', 'moon-lamp', 'stars'],
    'basket': ['cat', 'cushion', 'wool', 'toy-fish', 'toy-mouse', 'dish'],
}
MODELS = {f'car-{c}': globals()[f'car_{c}'] for c in CARS}
MODELS |= {f'gantry-{n}': (lambda n=n: gantry(n)) for n in (2, 3, 4)}
MODELS |= {n: globals()[n] for n in ('pillar', 'lamp', 'rail', 'signal', 'loco', 'wagon', 'paw', 'stand', 'pointer', 'puff', 'spark')}
MODELS |= {n: globals()[n.replace('-', '_')] for names in PLACES.values() for n in names}
MANY = {'puff', 'spark', 'lamp', 'pillar', 'rail'}  # drawn by the dozen, so they have to be simple
