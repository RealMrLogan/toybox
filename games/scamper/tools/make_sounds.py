"""Synthesises every sound effect into app/src/main/assets/sounds. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def sweep(f, s):
    """A tone whose pitch follows the breakpoints in f, evenly spaced over s seconds."""
    x = t(s)
    pitch = np.interp(x, np.linspace(0, s, len(f)), f)
    return np.sin(2 * np.pi * np.cumsum(pitch) / RATE)
def fade(x, attack, power=2.0):
    n = len(x); a = max(1, int(RATE * attack))
    e = np.linspace(1, 0, n) ** power
    e[:a] *= np.linspace(0, 1, a)
    return x * e
def noise(s, smooth, seed=1):
    x = np.random.default_rng(seed).standard_normal(int(RATE * s))
    k = np.hanning(smooth); y = np.convolve(x, k / k.sum(), "same")
    return y / np.abs(y).max()
def join(*notes, gap):
    n = max(int(RATE * gap * i) + len(x) for i, x in enumerate(notes)); y = np.zeros(n)
    for i, x in enumerate(notes): p = int(RATE * gap * i); y[p:p + len(x)] += x
    return y
def bell(f, s): return fade(np.sin(2 * np.pi * f * t(s)) + 0.35 * np.sin(4 * np.pi * f * t(s)), 0.004)

SOUNDS = {
    "coin": (join(bell(988, 0.08), bell(1319, 0.22), gap=0.05), 0.35),
    "jump": (fade(sweep([260, 420, 640], 0.18), 0.008), 0.4),
    "slide": (fade(noise(0.35, 12), 0.03, 1.5), 0.35),
    "turn": (fade(noise(0.11, 18, 2), 0.02), 0.22),
    "bounce": (fade(sweep([180, 330, 700, 980], 0.34), 0.006, 1.3), 0.5),
    "land": (fade(sweep([150, 80], 0.1), 0.004), 0.45),
    "bump": (fade(sweep([190, 120], 0.12), 0.004), 0.5),
    "power": (join(bell(784, 0.15), bell(988, 0.15), bell(1319, 0.35), gap=0.07), 0.5),
    "pop": (fade(sweep([520, 900, 1300], 0.13), 0.004) + 0.4 * fade(noise(0.13, 6), 0.002), 0.55),
    "hit": (fade(sweep([330, 180, 110], 0.35), 0.006, 1.4) + 0.4 * fade(noise(0.35, 25), 0.004), 0.65),
    "fall": (fade(sweep([700, 420, 200], 0.32), 0.01, 1.0) + 0.5 * fade(noise(0.32, 10, 3), 0.15), 0.55),
    "smash": (fade(noise(0.4, 14, 4), 0.003, 2.4) + 0.6 * fade(sweep([160, 60], 0.4), 0.004), 0.7),
    "over": (join(bell(523, 0.35), bell(440, 0.35), bell(349, 0.7), gap=0.2), 0.5),
    "win": (join(*[bell(f, 0.4) for f in (523, 659, 784, 1047)], bell(1319, 0.9), gap=0.12), 0.5),
}

OUT.mkdir(parents=True, exist_ok=True)
for name, (x, level) in SOUNDS.items():
    x = x / np.abs(x).max() * level
    x[-200:] *= np.linspace(1, 0, 200)  # no click at the end
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes((x * 32767).astype("<i2").tobytes())
