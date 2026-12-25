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
    "pop": (fade(sweep([420, 760, 900], 0.09), 0.004), 0.5),
    "gulp": (fade(sweep([240, 150, 90, 170], 0.32), 0.01, 1.4) + 0.15 * fade(noise(0.32, 30), 0.02), 0.8),
    "grow": (join(bell(523, 0.25), bell(659, 0.25), bell(784, 0.45), gap=0.08), 0.6),
    "whoosh": (np.sin(np.pi * np.linspace(0, 1, int(RATE * 2.4)) ** 1.6) * noise(2.4, 45, 2) * 0.8
               + fade(sweep([160, 90, 40], 2.4), 0.5, 1.0) * 0.6, 0.8),
    "swallowed": (fade(sweep([500, 330, 180, 70], 0.7), 0.01, 1.0), 0.6),
    "power": (join(bell(784, 0.15), bell(1175, 0.35), gap=0.07), 0.55),
    "tick": (bell(988, 0.09), 0.4),
    "over": (join(bell(523, 0.35), bell(440, 0.35), bell(349, 0.7), gap=0.2), 0.55),
    "win": (join(*[bell(f, 0.4) for f in (523, 659, 784, 1047, 1319)], bell(1568, 0.9), gap=0.12), 0.55),
}

OUT.mkdir(parents=True, exist_ok=True)
for name, (x, level) in SOUNDS.items():
    x = x / np.abs(x).max() * level
    x[-200:] *= np.linspace(1, 0, 200)  # no click at the end
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
        w.writeframes((x * 32767).astype("<i2").tobytes())
