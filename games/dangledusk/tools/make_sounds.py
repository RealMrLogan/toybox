"""Synthesises every sound effect into app/src/main/assets/sounds: plucked strings, a frame drum, finger cymbals and a bamboo flute. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.03): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def glide(fs, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def noise(s, lo, hi, seed=1): n = int(RATE * s); f = np.fft.rfft(np.random.default_rng(seed).standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < lo) | (k > hi)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
def pluck(f, s=.7, soft=.5, seed=3):
    """A string: a burst that goes round and round, a little duller each time."""
    n = int(RATE * s); p = int(RATE / f); x = np.zeros(n + p + 1); x[1:p + 1] = np.random.default_rng(seed).uniform(-1, 1, p)
    for i in range(p + 1, n, p): m = min(p, n - i); x[i:i + m] = .994 * (soft * x[i - p:i - p + m] + (1 - soft) * x[i - p - 1:i - p - 1 + m])
    return ends(x[1:n], .001, .08)
def cymbal(f, s=.8): return ends(sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-d * t(s)) for m, a, d in ((1, 1, 5), (1.006, .6, 5), (2.74, .5, 8), (5.2, .25, 14)) if f * m < RATE / 2), .001, .1)
def drum(f=95, s=.35, slap=.3, seed=4): return ends(glide([f * 1.7, f * 1.1, f, f * .96], s) * np.exp(-t(s) * 11) + noise(s, 400, 5000, seed) * np.exp(-t(s) * 70) * slap, .001, .05)
def flute(fs, s, breath=.12): x = glide(fs, s); return ends(x + .15 * np.sin(2 * np.arcsin(x)) + noise(s, 1500, 7000, 6) * breath, .02, .06)
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s=.7, how=pluck): return plus(*[later(how(f, s), i * gap) for i, f in enumerate(notes)])
D, E, G, A, B = 294, 330, 392, 440, 494 # a five-note scale, with 2 * D and so on above it

SOUNDS = {
    "snip": (plus(shape(noise(.05, 2500, 9000), (0, 1), (1, 0)), later(shape(noise(.05, 3500, 10000, 2), (0, 1), (1, 0)), .045), .5 * later(pluck(G, .3), .05)), .42),
    "catch": (plus(shape(noise(.09, 900, 5000), (0, 0), (.6, 1), (1, 0)) * .5, later(pluck(D * 2, .5), .06)), .42), "drum": (plus(drum(130, .4, .2), .3 * cymbal(740, .25)), .60), "knock": (drum(210, .14, .7, 7), .36),
    "fly": (plus(cymbal(A * 4, .7), .4 * cymbal(A * 6, .4)), .34), "puff": (shape(noise(.42, 300, 2600, 9), (0, 0), (.15, 1), (.5, .5), (1, 0)), .46), "float": (shape(glide([260, 340, 420, 560], .30), (0, 0), (.3, 1), (1, 0)), .34),
    "pop": (plus(shape(glide([420, 900], .07), (0, 1), (1, 0)), noise(.03, 1500, 8000) * .4), .44), "door": (plus(shape(noise(.35, 400, 3000, 12), (0, 0), (.4, .6), (1, 0)), run((A, D * 2, A * 2), .05, .5)), .44),
    "out": (plus(shape(noise(.55, 1500, 9000, 13), (0, 1), (.3, .4), (1, 0)), .8 * flute([520, 400, 240], .5)), .40), "moth": (plus(shape(noise(.4, 200, 1400, 14) * np.sin(2 * np.pi * 23 * t(.4)), (0, 0), (.2, 1), (1, 0)), .7 * flute([600, 420, 260], .45)), .42),
    "fed": (plus(run((D * 2, G * 2, A * 2, D * 4), .075, 1.0), .5 * later(cymbal(D * 8, .8), .26), .5 * drum(120)), .56), "lost": (plus(flute([440, 392, 330, 262], .75, .06), .5 * later(drum(80), .5)), .36),
    "bosshit": (plus(drum(75, .5, .6), .6 * shape(glide([420, 700, 300], .3), (0, .8), (1, 0)), .3 * cymbal(520, .5)), .64), "bosssafe": (plus(drum(240, .16, .5, 21), shape(glide([300, 180], .18), (0, .5), (1, 0))), .44), "miss": (plus(drum(62, .4, .5, 22), .8 * later(shape(noise(.5, 200, 1500, 23), (0, 0), (.25, 1), (1, 0)), .05)), .46),
    "bossbeaten": (plus(*[later(drum(70 + 12 * i, .4, .4, 30 + i), .11 * i) for i in range(6)], later(run((D, G, A, D * 2, G * 2, A * 2, D * 4), .08, 1.1), .3), .5 * later(cymbal(620, 1.4), .7)), .64),
    "bag": (plus(drum(110, .2, .5, 25) * .7, shape(glide([200, 330], .12), (0, 0), (.5, .6), (1, 0))), .28), "wind": (plus(*[later(drum(500 + 40 * i, .05, .9, 40 + i), i * .055) for i in range(6)]), .28), "lamp": (shape(noise(.22, 700, 2400, 27), (0, 0), (.4, 1), (1, 0)), .22),
    "tap": (plus(pluck(A, .22), .4 * drum(200, .1)), .36), "star": (plus(cymbal(D * 4, .9), .7 * pluck(D * 2, .8)), .46),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, loud) in SOUNDS.items():
        x = ends(x); x = x / np.abs(x).max() * loud
        with wave.open(str(OUT / f"{name}.wav"), "wb") as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE); f.writeframes((x * 32767).astype("<i2").tobytes())
    print(len(SOUNDS), "sounds")
