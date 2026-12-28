"""Synthesises every sound effect into app/src/main/assets/sounds. Needs numpy.

Small and wooden, like things on a table: blocks, a toy piano, tin, and a little electric motor. Each file is named after its Happening.
"""
import pathlib
import wave

import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"


def t(s):
    return np.arange(int(RATE * s)) / RATE


def ends(x, attack=0.002, release=0.02):
    a, r = max(1, int(RATE * attack)), max(1, int(RATE * release))
    x = x.copy()
    x[:a] *= np.linspace(0, 1, a)
    x[-r:] *= np.linspace(1, 0, r)
    return x


def sweep(f, s):
    """A tone that goes through the pitches [f]."""
    return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(f)), f)) / RATE)


def air(s, smooth, seed=1):
    """Noise, softer the larger [smooth] is."""
    k = np.hanning(smooth + 2)
    y = np.convolve(np.random.default_rng(seed).standard_normal(int(RATE * s)), k / k.sum(), "same")
    return y / np.abs(y).max()


def block(f, s=0.10):
    """A knock on wood."""
    x = t(s)
    return ends(np.sin(2 * np.pi * f * x) * np.exp(-45 * x) + 0.5 * np.sin(2 * np.pi * f * 2.71 * x) * np.exp(-85 * x), 0.0008)


def toy(f, s=0.55):
    """One key of a toy piano: a little tin rod."""
    x = t(s)
    return ends(np.sin(2 * np.pi * f * x) * np.exp(-7 * x) + 0.45 * np.sin(2 * np.pi * f * 2.0 * x) * np.exp(-11 * x) + 0.22 * np.sin(2 * np.pi * f * 6.27 * x) * np.exp(-35 * x), 0.0015)


def tin(f, s=0.3):
    x = t(s)
    return ends(sum(a * np.sin(2 * np.pi * f * k * x) * np.exp(-e * x) for k, a, e in ((1, 1, 14), (1.51, .7, 18), (2.33, .5, 24), (3.17, .4, 30))), 0.0008)


def mix(*parts):
    """Adds up (when, sound, level)."""
    y = np.zeros(max(int(RATE * w) + len(x) for w, x, _ in parts))
    for w, x, k in parts:
        i = int(RATE * w)
        y[i:i + len(x)] += x * k
    return y


def tune(notes, gap, s=0.55):
    return mix(*[(i * gap, toy(f, s), 1) for i, f in enumerate(notes)])


def fade(x, power):
    return x * np.linspace(1, 0, len(x)) ** power


C, D, E, F, G, A, C2, D2, E2, G2, C3 = 523, 587, 659, 698, 784, 880, 1047, 1175, 1319, 1568, 2093
SOUNDS = {
    "tick": (mix((0, block(620), 1), (0, toy(C, 0.3), 0.35)), 0.42),
    "go": (mix((0, block(930), 0.8), (0, toy(C2, 0.6), 0.8), (0, toy(E2, 0.6), 0.6), (0, toy(G2, 0.6), 0.45)), 0.5),
    "zip": (mix((0, ends(sweep([320, 1500], 0.24), 0.01, 0.08) * 0.6, 1), (0, ends(fade(air(0.34, 6, 2), 1.4), 0.03), 0.5), (0.10, tune([G, C2, E2], 0.045, 0.3), 0.6)), 0.42),
    "fly": (mix((0, ends(fade(air(0.22, 3, 3), 1.2) * np.sign(np.sin(2 * np.pi * 38 * t(0.22))), 0.004), 0.35), (0.04, ends(sweep([380, 1050, 420], 0.62), 0.03, 0.2), 0.7), (0.80, block(300, 0.12), 0.9), (0.95, block(380, 0.1), 0.5), (1.04, block(430, 0.1), 0.3)), 0.5),
    "crash": (mix((0, tin(410), 0.9), (0, ends(fade(air(0.18, 10, 4), 2)), 0.9), (0.10, tin(560, 0.2), 0.5), (0.22, block(330), 0.8), (0.36, block(420), 0.5), (0.46, tin(720, 0.15), 0.25)), 0.55),
    "back": (mix((0, ends(sweep([300, 640], 0.09), 0.004, 0.02), 0.6), (0.09, block(880, 0.08), 1), (0.10, toy(G, 0.3), 0.4)), 0.4),
    "jump": (mix((0, ends(sweep([260, 820], 0.34), 0.01, 0.12), 0.8), (0, ends(np.hanning(int(RATE * 0.4)) * air(0.4, 12, 5)), 0.35)), 0.4),
    "land": (mix((0, block(230, 0.14), 1), (0.01, ends(fade(air(0.1, 14, 6), 2)), 0.5), (0.07, block(310, 0.08), 0.35)), 0.5),
    "loop": (mix((0, ends(sweep([420, 980, 420, 980], 0.75), 0.05, 0.25) * (0.75 + 0.25 * np.sin(2 * np.pi * 14 * t(0.75))), 0.7), (0, ends(np.hanning(int(RATE * 0.75)) * air(0.75, 9, 7)), 0.3)), 0.36),
    "lap": (tune([G, C2], 0.08, 0.45), 0.42),
    "last_lap": (mix(*[(i * 0.10, tin(1480, 0.35), 1) for i in range(5)]), 0.36),
    "finish": (tune([E, G, C2, G], 0.10), 0.46),
    "win": (mix((0, tune([C, E, G], 0.10), 1), (0.30, tune([C2, G, C2, E2], 0.10), 1), (0.70, tune([C2], 0, 1.2), 0.8), (0.70, tune([E2], 0, 1.2), 0.7), (0.70, tune([G2], 0, 1.2), 0.6), (0.82, tune([C3], 0, 1.0), 0.35)), 0.52),
    "swap": (mix((0, block(1150, 0.06), 1), (0.055, block(860, 0.06), 0.8)), 0.24),
    "splash": (mix((0, ends(fade(air(0.4, 4, 8), 1.8), 0.01), 0.7), (0.03, ends(sweep([320, 820], 0.09)), 0.5), (0.13, ends(sweep([440, 980], 0.07)), 0.35), (0.22, ends(sweep([380, 1080], 0.06)), 0.25)), 0.42),
}


def motor():
    """A second of a small motor, in whole waves, so that it loops without a seam. The game changes its speed."""
    x = t(1.0)
    wobble = 0.35 * np.sin(2 * np.pi * 9 * x)
    y = sum(a * np.sin(2 * np.pi * 150 * k * x + k * wobble) for k, a in ((1, 1), (2, .55), (3, .35), (4, .16), (6, .12), (9, .05)))
    hiss = np.fft.irfft(np.fft.rfft(np.random.default_rng(9).standard_normal(RATE)) * np.exp(-((np.fft.rfftfreq(RATE, 1 / RATE) - 1500) / 700) ** 2), RATE)  # filtered in a circle
    return y * (0.86 + 0.14 * np.sin(2 * np.pi * 30 * x)) + 0.35 * hiss / np.abs(hiss).max()


def write(name, x, level):
    x = x / np.abs(x).max() * level
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes((x * 32767).astype("<i2").tobytes())


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, level) in SOUNDS.items():
        write(name, ends(x, 0.0005, 0.01), level)
    write("motor", motor(), 0.5)
