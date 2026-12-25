"""Synthesises every sound effect into app/src/main/assets/sounds: a toy xylophone, wood blocks and a duck call. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.03): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def glide(fs, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def noise(s, lo, hi, seed=1): n = int(RATE * s); f = np.fft.rfft(np.random.default_rng(seed).standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < lo) | (k > hi)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
def bar(f, s=.5): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-d * t(s)) for m, a, d in ((1, 1, 8), (3.93, .35, 22), (9.2, .12, 45)) if f * m < RATE / 2); x[:int(.004 * RATE)] += noise(.004, 800, 6000)[:int(.004 * RATE)] * .3; return ends(x, .001, .05)
def knock(f, s=.10, seed=2): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) for m, a in ((1, 1), (1.62, .6), (2.7, .3))) * np.exp(-t(s) * 48); return ends(x + noise(s, 500, 5000, seed) * np.exp(-t(s) * 130) * .5, .0005, .02)
def quack(f=430, s=.16): v = np.interp(t(s), [0, s * .3, s], [f * .85, f * 1.12, f * .8]); ph = 2 * np.pi * np.cumsum(v) / RATE; x = sum(np.sin(ph * k) * g for k, g in ((1, .5), (2, .9), (3, 1), (4, .7), (5, .5), (6, .35), (7, .2))); return ends(shape(x * (1 + .3 * np.sin(2 * np.pi * 55 * t(s))), (0, 0), (.15, 1), (.7, .8), (1, 0)), .004, .03)
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s=.5): return plus(*[later(bar(f, s), i * gap) for i, f in enumerate(notes)])
def clatter(n, s, lo=300, hi=900, seed=5): r = np.random.default_rng(seed); return plus(*[later(knock(r.uniform(lo, hi), .09, seed + i), s * (i / n) ** 1.3) * (1 - .6 * i / n) for i in range(n)])
C, D, E, F, G, A, B = 523, 587, 659, 698, 784, 880, 988

SOUNDS = {
    "flip": (plus(knock(520), later(knock(700), .07)), .34), "tick": (bar(C, .22), .30), "leave": (shape(glide([700, 1100, 500], .14), (0, 0), (.2, 1), (1, 0)), .16),
    "good": (run((E, G), .08, .4), .34), "rush": (plus(run((G, C * 2, E * 2, G * 2), .06, .7), .6 * later(quack(500), .10), .6 * later(quack(560), .26)), .55),
    "hit": (plus(knock(330), .6 * later(quack(380, .12), .05)), .42), "snap": (plus(knock(1250, .06), later(knock(980, .06), .035)), .40), "fall": (shape(glide([880, 620, 300], .30), (0, .7), (1, 0)), .26),
    "open": (plus(.8 * clatter(11, .45, 250, 1000, 31), run((G, C * 2, E * 2), .08, .6)), .50), "shut": (plus(shape(glide([150, 330, 190, 300, 210, 260], .42), (0, 1), (1, 0)), knock(210, .16), .5 * later(quack(330, .16), .16)), .46),
    "egg": (plus(run((C, E, G, C * 2, E * 2, G * 2), .075, .9), .5 * later(quack(620, .12), .52)), .55), "noegg": (run((E, D, C), .13, .5), .34), "join": (quack(540, .12), .34), "knock": (plus(clatter(9, .5), .4 * later(run((G, C * 2), .06), .05)), .52),
    "bosscomes": (plus(clatter(5, .5, 120, 260, 9), run((262, 247, 262, 196), .16, .7), shape(glide([80, 70], .9), (0, 1), (1, 0)) * .8), .58), "bossbump": (plus(clatter(7, .3, 180, 500, 12), shape(glide([170, 70], .25), (0, 1), (1, 0))), .62), "bossaway": (plus(clatter(5, .4, 200, 420, 14), shape(glide([300, 520, 420, 700], .4), (0, 0), (.2, .6), (1, 0))), .42),
    "bossbeaten": (plus(clatter(16, 1.0, 200, 900, 20), run((C, C, C, G, E * 2, C * 2, G * 2), .11, 1.0)), .62), "home": (plus(run((G, E, C), .1, .5), .6 * later(quack(), .1), .5 * later(quack(500), .28)), .46), "ten": (plus(bar(G, .5), bar(G * 1.5, .5) * .5, knock(400) * .5), .40),
    "won": (run((C, E, G, E, G, C * 2, E * 2, C * 2), .09, 1.0), .52), "lost": (plus(run((E, D, C, 440), .18, .7), .4 * later(quack(300, .26), .62)), .42), "tap": (knock(640, .08), .36), "star": (plus(bar(C * 2, .5), .6 * later(bar(G * 2, .45), .05)), .42),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, loud) in SOUNDS.items():
        x = ends(x); x = x / np.abs(x).max() * loud
        with wave.open(str(OUT / f"{name}.wav"), "wb") as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE); f.writeframes((x * 32767).astype("<i2").tobytes())
    print(len(SOUNDS), "sounds")
