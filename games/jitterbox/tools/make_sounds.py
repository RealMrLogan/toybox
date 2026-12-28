"""Makes the sound effects in app/src/main/assets/sounds. Needs numpy and scipy.

They are short and without a clear pitch, or on notes that fit any chord, because they sound over the music.
"""
import pathlib, sys, wave
import numpy as np
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from band import RATE, band, crash, high, low, noise, partials, play, snare, time, tom

OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"
def add(*parts):
    n = max(int(at * RATE) + len(x) for at, x in parts); y = np.zeros(n)
    for at, x in parts: y[int(at * RATE):int(at * RATE) + len(x)] += x
    return y
def slide(a, b, s, wob=0): t = time(s); f = a * (b / a) ** (t / s) * (1 + wob * np.sin(2 * np.pi * 9 * t)); ph = 2 * np.pi * np.cumsum(f) / RATE; return (np.sin(ph) + .2 * np.sin(2 * ph)) * np.sin(np.pi * t / s) ** .6
def scratch(s, ups): t = time(s); k = np.abs(np.sin(np.pi * ups * t / s)); n = noise(6, len(t)); return (band(n, 500, 1600) * k + band(n, 1800, 5000) * k ** 3 * .7) * (1 - t / s) ** .3
def block(f, s=.09): t = time(s); return partials(f, t, [(1, 1, 48), (2.4, .4, 80)])
def ding(p, s=.8): return play("bell", p, 900)[:int(RATE * s)] * np.linspace(1, 0, int(RATE * s))

SOUNDS = {
    "hop": lambda: add((0, slide(300, 520, .09) * .6), (0, block(900) * .5)), "land": lambda: low(noise(2, int(RATE * .06)), 420) * np.exp(-60 * time(.06)),
    "bell": lambda: add((0, ding(91)), (0, ding(98) * .4)), "drum": lambda: add((0, tom(0)), (0, snare() * .4), (.02, slide(180, 620, .22) * .35)),
    "note": lambda: add((0, ding(84)), (.06, ding(91)), (.12, ding(96))), "flip": lambda: scratch(.13, 1), "flap": lambda: high(noise(5, int(RATE * .12)), 5000) * np.exp(-34 * time(.12)),
    "turn": lambda: slide(260, 900, .34, .02), "flag": lambda: add((0, block(1500)), (.07, block(1900)), (.10, ding(88, .5) * .5)),
    "crash": lambda: add((0, scratch(.34, 2)), (.02, tom(1) * .8), (.13, block(420) * .6), (.21, block(330) * .4)), "tap": lambda: block(1100, .07), "star": lambda: add((0, ding(84)), (0, ding(91) * .6)),
    "win": lambda: add((0, ding(79)), (.09, ding(84)), (.18, ding(88)), (.27, ding(91)), (.27, crash() * .5)), "skip": lambda: scratch(.5, 4),
    "count": lambda: block(1700, .06),
}
if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, make in SOUNDS.items():
        x = np.asarray(make(), float); x = x / np.abs(x).max() * .7; n = min(len(x) // 3, int(RATE * .02)); x[-n:] *= np.linspace(1, 0, n)
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes((x * 32767).astype("<i2").tobytes())
