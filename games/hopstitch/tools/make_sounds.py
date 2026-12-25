"""Synthesises every sound effect into app/src/main/assets/sounds. Needs numpy.

Soft and wooden: a thumb piano, knitting needles clicking, and wool landing on wool. Each file is named after its Event.
"""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, attack=0.003, release=0.02):
    a, r = max(1, int(RATE * attack)), max(1, int(RATE * release))
    x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def thumb(f, s=0.5, soft=1.0):
    """A metal tongue on a wooden box: the note, a quick high ring and the box's knock."""
    x = t(s)
    return ends(np.sin(2 * np.pi * f * x) * np.exp(-7 * x) + 0.22 * soft * np.sin(2 * np.pi * f * 5.4 * x) * np.exp(-30 * x) + 0.3 * np.sin(2 * np.pi * 190 * x) * np.exp(-60 * x), 0.002)
def click(f, s=0.05): x = t(s); return ends(np.sin(2 * np.pi * f * x) * np.exp(-90 * x) + 0.4 * np.sin(2 * np.pi * f * 2.7 * x) * np.exp(-140 * x), 0.0006)
def air(s, smooth, seed=1):
    x = np.random.default_rng(seed).standard_normal(int(RATE * s)); k = np.hanning(smooth)
    y = np.convolve(x, k / k.sum(), "same"); return y / np.abs(y).max()
def sweep(f, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(f)), f)) / RATE)
def puff(s, smooth, seed=1, power=2.0): x = air(s, smooth, seed); return ends(x * np.linspace(1, 0, len(x)) ** power, 0.012)
def mix(*parts):
    """Adds up (when, sound, level)."""
    y = np.zeros(max(int(RATE * w) + len(x) for w, x, _ in parts))
    for w, x, k in parts: i = int(RATE * w); y[i:i + len(x)] += x * k
    return y
def tune(notes, gap, s=0.5): return mix(*[(i * gap, thumb(f, s), 1) for i, f in enumerate(notes)])

C, D, E, G, A, C2, D2, E2, G2, C3 = 523, 587, 659, 784, 880, 1047, 1175, 1319, 1568, 2093
SOUNDS = {
    "hop": (mix((0, thumb(392, 0.32, 0.5), 1), (0, puff(0.09, 30), 0.25)), 0.34),
    "nudge": (mix((0, ends(sweep([170, 110], 0.12) * np.exp(-14 * t(0.12))), 1), (0, puff(0.1, 40, 2), 0.5)), 0.4),
    "button": (mix((0, click(1900), 0.7), (0.05, thumb(G2, 0.35), 0.8), (0.11, thumb(C3, 0.4), 0.6)), 0.42),
    "found": (mix((0, ends(sweep([700, 1250, 1050], 0.16), 0.01, 0.06), 0.45), (0.13, tune([G, C2, E2], 0.075), 1)), 0.5),
    "nest": (mix((0, puff(0.35, 34, 3), 0.35), (0.03, tune([C, E, G, C2], 0.09, 0.7), 1)), 0.5),
    "bump": (mix((0, puff(0.22, 26, 4), 0.9), (0, ends(sweep([240, 90], 0.24) * np.exp(-8 * t(0.24))), 1), (0.16, ends(sweep([520, 330, 470, 260], 0.5), 0.02, 0.2), 0.28)), 0.6),
    "splash": (mix((0, puff(0.45, 7, 5, 1.6), 0.8), (0.03, ends(sweep([300, 760], 0.10)), 0.5), (0.14, ends(sweep([420, 900], 0.08)), 0.35), (0.24, ends(sweep([360, 1000], 0.07)), 0.25)), 0.5),
    "drop": (mix((0, ends(sweep([900, 260], 0.42), 0.02, 0.15), 0.6), (0.36, puff(0.2, 40, 6), 0.7)), 0.45),
    "lost_knit": (mix((0, ends(sweep([900, 1300, 700], 0.18), 0.01, 0.06), 0.6), (0.2, ends(sweep([800, 1100, 560], 0.18), 0.01, 0.08), 0.4)), 0.42),
    "warning": (mix(*[(i * 0.075, click(1500 + 260 * (i % 2)), 1) for i in range(9)]), 0.34),
    "zip": (ends(air(0.75, 5, 7) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * np.cumsum(np.interp(t(0.75), [0, 0.75], [55, 130])) / RATE))) * np.hanning(int(RATE * 0.75)), 0.05, 0.1), 0.36),
    "paw": (mix((0, ends(sweep([120, 52], 0.3) * np.exp(-9 * t(0.3))), 1), (0, puff(0.22, 60, 8), 0.8)), 0.6),
    "home": (mix((0, tune([C, E, G, C2, E2], 0.11, 0.8), 1), (0.62, tune([G2], 0, 1.0), 0.8), (0.62, tune([C2], 0, 1.0), 0.8)), 0.55),
    "out": (mix((0, tune([G, E, D, C], 0.16, 0.8), 1), (0.72, thumb(392, 0.9), 0.8)), 0.48),
}

OUT.mkdir(parents=True, exist_ok=True)
for name, (x, level) in SOUNDS.items():
    x = ends(x / np.abs(x).max() * level, 0.0005, 0.01)  # no click at the end
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes((x * 32767).astype("<i2").tobytes())
