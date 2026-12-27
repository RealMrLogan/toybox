"""Makes the sound effects in app/src/main/assets/sounds: clicking tiles, birds and one cat. Needs numpy and scipy."""
import pathlib, sys, wave
import numpy as np
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from make_voices import band, freq, low, note, noise, partials, paws, time

RATE = 48000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def add(parts, tail=.4):
    n = max(int(at * RATE) + len(x) for at, x in parts); y = np.zeros(n)
    for at, x in parts: y[int(at * RATE):int(at * RATE) + len(x)] += x
    return y
def chirp(a, b, s, trill=0, depth=0): t = time(s); f = a + (b - a) * (t / s) + depth * np.sin(2 * np.pi * trill * t); return np.sin(2 * np.pi * np.cumsum(f) / RATE) * np.sin(np.pi * t / s) ** .8
def tink(f, s=.25, d=22): t = time(s); return partials(f, t, [(1, 1, d), (2.32, .6, d * 1.5), (4.25, .3, d * 2.2)])
def clack(f, s=.16): t = time(s); return tink(f, s, 40) * .7 + band(noise(int(f), len(t)), 700, 5000) * np.exp(-70 * t) * .8
def warble(seed, k=1.0): r = np.random.default_rng(seed); at = 0; out = []; [out.append((at_, chirp(*(r.uniform(2300, 4200, 2) * k), r.uniform(.05, .11), 38, 260))) for at_ in np.cumsum(r.uniform(.07, .12, 6))]; return add(out)
def bells(ps, gap, name="copper"): return add([(i * gap, note(name, p)) for i, p in enumerate(ps)])

SOUNDS = {
    "tap": lambda: clack(1250, .12) * .7, "star": lambda: add([(0, note("lemon", 84)), (.03, note("lemon", 91) * .7)])[:int(RATE * .7)],
    "wrong": lambda: add([(0, clack(300, .2)), (.012, low(noise(3, int(RATE * .2)), 500) * np.exp(-26 * time(.2)))]),
    "missed": lambda: add([(0, clack(520, .2)), (.05, clack(410, .2) * .8), (.11, clack(330, .22) * .7), (.19, clack(270, .2) * .5)]),
    "cat": lambda: add([(0, (lambda t: paws(64, freq(64) * (1 + .5 * np.sin(np.pi * np.clip(t / .5, 0, 1))), t))(time(.7)))]), "swat": lambda: band(noise(9, int(RATE * .24)), 500, 2600) * np.sin(np.pi * time(.24) / .24) ** 2 * .9,
    "choir": lambda: add([(0, warble(4)), (.16, warble(7, 1.15) * .7), (0, bells([72, 76, 79, 84], .06, "lemon")[:int(RATE * .9)] * .7)]), "bloom": lambda: add([(i * .035, tink(freq(p), .4, 9) * .5) for i, p in enumerate((84, 88, 91, 96, 100, 103))]),
    "held": lambda: add([(0, chirp(2600, 3500, .09)), (.09, chirp(3500, 3000, .10))]) * .6, "bell": lambda: note("copper", 84)[:int(RATE * .5)] * np.linspace(1, 0, int(RATE * .5)),
    "wake": lambda: add([(0, warble(11)), (.7, warble(12, 1.1)), (.05, bells([67, 72, 76, 79, 84], .09, "lemon") * .8)]),
    "won": lambda: add([(0, bells([60, 64, 67, 72], .10, "rainbow")), (.42, add([(0, note("rainbow", p)) for p in (60, 67, 72, 76, 84)]) * .55), (.5, warble(21) * .6), (.9, warble(22, 1.2) * .5)]),
    "lost": lambda: add([(0, note("plum", 67)), (.2, note("plum", 64)), (.4, note("plum", 60)), (.4, note("plum", 52) * .7)]) * .8,
}
if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, make in SOUNDS.items():
        x = make(); x = x / np.abs(x).max() * .7; n = int(RATE * .02); x[-n:] *= np.linspace(1, 0, n)
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes((x * 32767).astype("<i2").tobytes())
        print(f"{name}: {len(x) / RATE:.2f} s")
