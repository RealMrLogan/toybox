"""Synthesises every sound effect into app/src/main/assets/sounds. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def sweep(f, s):
    """A tone whose pitch follows the breakpoints in f, evenly spaced over s seconds."""
    return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(f)), f)) / RATE)
def fade(x, attack, power=2.0):
    a = max(1, int(RATE * attack)); e = np.linspace(1, 0, len(x)) ** power
    e[:a] *= np.linspace(0, 1, a)
    return x * e
def noise(s, smooth, seed=1):
    x = np.random.default_rng(seed).standard_normal(int(RATE * s)); k = np.hanning(smooth)
    y = np.convolve(x, k / k.sum(), "same")
    return y / np.abs(y).max()
def swell(x, peak=0.4): n = len(x); return x * np.interp(np.arange(n), [0, n * peak, n], [0, 1, 0]) ** 1.5
def join(*notes, gap):
    n = max(int(RATE * gap * i) + len(x) for i, x in enumerate(notes)); y = np.zeros(n)
    for i, x in enumerate(notes): p = int(RATE * gap * i); y[p:p + len(x)] += x
    return y
def pluck(f, s, bright=0.5, seed=5):
    """A plucked string: a burst of noise going round a short loop that dulls it a little each time."""
    n = int(RATE / f); loop = np.random.default_rng(seed).uniform(-1, 1, n)
    for _ in range(int((1 - bright) * 4)): loop = (loop + np.roll(loop, 1)) / 2
    out = np.empty(int(RATE * s))
    for i in range(0, len(out), n):
        k = min(n, len(out) - i); out[i:i + k] = loop[:k]; loop = 0.5 * (loop + np.roll(loop, 1)) * 0.996
    return fade(out, 0.002, 0.7)
def block(f, s=0.09): return fade(sweep([f, f * 0.93], s), 0.001, 3)
def plus(*xs): n = max(map(len, xs)); y = np.zeros(n); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y

SOUNDS = {
    "swish": (swell(noise(0.22, 9) * np.linspace(1, 0.5, int(RATE * 0.22))), 0.26),
    "cut": (plus(fade(noise(0.16, 7, 2), 0.002, 3), 0.8 * fade(sweep([520, 240, 150], 0.13), 0.002, 1.6), 0.35 * join(np.zeros(1), fade(sweep([900, 1500], 0.05), 0.004), fade(sweep([700, 1250], 0.05), 0.004), gap=0.05)), 0.55),
    "nick": (plus(block(420, 0.12), 0.6 * fade(noise(0.09, 6, 3), 0.001, 3)), 0.6),
    "skid": (join(block(760), block(620), gap=0.06), 0.55),
    "pop": (join(*[fade(sweep([f, f * 1.9], 0.07), 0.003) for f in (420, 500, 560, 640, 740)], gap=0.045), 0.5),
    "splat": (plus(fade(noise(0.45, 40, 4), 0.004, 2), 0.9 * fade(sweep([200, 90, 60], 0.4), 0.004, 1.5), 0.3 * fade(sweep([300, 130, 240, 90], 0.35), 0.03)), 0.75),
    "glow": (join(*[pluck(f, 0.9, 0.9, i) for i, f in enumerate((587, 740, 880, 1175, 1480))], gap=0.06), 0.5),
    "flourish": (join(pluck(587, 0.5, 0.9), pluck(740, 0.5, 0.9, 6), pluck(880, 0.9, 0.9, 7), gap=0.05), 0.55),
    "dry": (swell(noise(0.2, 3, 6) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 34 * t(0.2)))), 0.3), 0.2),
    "half": (join(pluck(440, 0.8, 0.8), pluck(660, 1.0, 0.8, 8), gap=0.1), 0.5),
    "whole": (join(*[pluck(f, 1.2, 0.9, i) for i, f in enumerate((294, 440, 587, 740, 880, 1175))], gap=0.075), 0.6),
    "stamp": (plus(fade(sweep([170, 80], 0.14), 0.001, 2), 0.5 * fade(noise(0.08, 14, 7), 0.001, 3), 0.4 * block(300, 0.1)), 0.8),
    "bigcomes": (plus(fade(sweep([70, 110, 65, 95, 55], 1.0), 0.05, 1.2), 0.35 * swell(noise(0.9, 60, 9))), 0.7),
    "bighit": (plus(fade(sweep([260, 110, 170, 70], 0.35), 0.003, 1.4), 0.5 * fade(noise(0.25, 18, 4), 0.002, 2)), 0.75),
    "bigburst": (plus(fade(noise(0.9, 26, 5), 0.004, 1.8), 0.8 * fade(sweep([300, 120, 50], 0.7), 0.004, 1.3), 0.6 * join(np.zeros(int(RATE * 0.12)), *[pluck(f, 1.0, 0.9, i) for i, f in enumerate((587, 740, 880, 1175))], gap=0.08)), 0.8),
    "slip": (fade(sweep([420, 330, 210], 0.35), 0.01, 1.2), 0.45),
    "tap": (block(540, 0.07), 0.4),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, level) in SOUNDS.items():
        x = x / np.abs(x).max() * level
        x[-200:] *= np.linspace(1, 0, 200)  # no click at the end
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE)
            w.writeframes((x * 32767).astype("<i2").tobytes())
