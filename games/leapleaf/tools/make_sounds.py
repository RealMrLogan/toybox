"""Synthesises every sound effect into app/src/main/assets/sounds: paper that flicks, rips and springs, and a plucked string. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.02): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def rustle(s, low, high, seed=1):
    """Noise between two pitches: paper on paper."""
    n = int(RATE * s); f = np.fft.rfft(np.random.default_rng(seed).standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f *= np.exp(-((np.log(np.maximum(k, 1)) - np.log((low * high) ** .5)) / np.log(high / low) * 2.2) ** 2); x = np.fft.irfft(f, n); return x / np.abs(x).max()
def crackle(s, n, seed=2): x = np.zeros(int(RATE * s)); q = np.random.default_rng(seed); [x.__setitem__(i, q.uniform(-1, 1)) for i in q.integers(0, len(x), n)]; y = np.convolve(x, np.exp(-np.arange(60) / 9) * np.cos(np.arange(60) * 1.1), "same"); return y / np.abs(y).max()
def slide(fs, s): return np.sin(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def pluck(f, s, bright=.5):
    """A string: a burst of noise going round a loop that softens it."""
    n = int(RATE / f); b = np.random.default_rng(int(f)).uniform(-1, 1, n); b = b * bright + np.convolve(b, np.ones(5) / 5, "same") * (1 - bright); out = np.zeros(int(RATE * s))
    for i in range(0, len(out), n): m = min(n, len(out) - i); out[i:i + m] = b[:m]; b = .497 * (b + np.roll(b, 1))
    return ends(out / np.abs(out).max(), .001, .05)
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s, **how): return plus(*[later(pluck(f, s, **how), i * gap) for i, f in enumerate(notes)])

SOUNDS = {
    "bounce": (plus(shape(slide([190, 330, 420], .13), (0, 1), (1, 0)), .35 * shape(rustle(.05, 900, 4000), (0, 1), (1, 0))), .3),
    "spring": (plus(shape(slide([170, 300, 260, 480, 420, 760], .42), (0, 1), (.4, .7), (1, 0)), .3 * shape(crackle(.3, 40), (0, 1), (1, 0))), .42),
    "crisp": (plus(shape(rustle(.09, 1500, 8000, 3), (0, 1), (1, 0)) * .6, pluck(880, .35), .6 * later(pluck(1318.5, .35), .04)), .42),
    "flip": (plus(shape(rustle(.2, 700, 5000, 4), (0, 0), (.25, 1), (.45, .3), (.6, .7), (1, 0)), .25 * shape(crackle(.2, 30, 5), (0, 1), (1, 0))), .34),
    "tear": (shape(rustle(.3, 900, 7000, 6) * (.55 + .45 * np.sign(np.sin(2 * np.pi * 55 * t(.3)))), (0, .3), (.7, 1), (1, 0)), .36),
    "confetti": (pluck(1568, .16, .7), .2), "scrap": (plus(run((784, 988, 1175, 1568), .06, .8), .3 * shape(crackle(.4, 60, 8), (0, 1), (1, 0))), .5),
    "plane": (plus(shape(rustle(1.0, 300, 2400, 7), (0, 0), (.2, 1), (1, 0)), .3 * shape(slide([260, 700], .8), (0, 0), (.3, 1), (1, 0))), .5), "crane": (run((659, 880, 1109), .07, .6), .42), "saved": (plus(run((1109, 880, 1109, 1319), .07, .6), .5 * shape(rustle(.4, 600, 3000, 9), (0, 0), (.3, 1), (1, 0))), .48),
    "heart": (run((587, 740, 880), .08, .7), .46), "bubble": (shape(slide([240, 520, 700], .22), (0, 0), (.3, 1), (1, 0)), .36), "pop": (plus(shape(slide([900, 300], .05), (0, 1), (1, 0)), .6 * shape(rustle(.06, 1000, 6000, 10), (0, 1), (1, 0))), .4),
    "stomp": (plus(shape(slide([420, 120], .14), (0, 1), (1, 0)), .8 * shape(crackle(.16, 50, 11), (0, 1), (1, 0))), .5), "hurt": (plus(shape(slide([520, 300, 180], .26), (0, 1), (1, 0)) * .7, shape(rustle(.26, 600, 4000, 12), (0, 1), (1, 0)) * .6), .5), "fall": (plus(shape(slide([700, 480, 220, 900], .55), (0, .7), (.7, .7), (1, 0)), .4 * later(shape(rustle(.25, 500, 3000, 13), (0, 1), (1, 0)), .32)), .46),
    "turnsoon": (plus(*[later(shape(rustle(.06, 1200, 6000, 14 + i), (0, 1), (1, 0)), i * .16) for i in range(3)]), .32),
    "bosscomes": (plus(run((147, 139, 131, 123), .16, .9, bright=.9), .4 * later(shape(rustle(.5, 80, 400, 17), (0, 0), (.5, 1), (1, 0)), .3)), .6), "bossshoots": (shape(slide([300, 620, 240], .15), (0, 1), (1, 0)), .3), "bossdives": (plus(shape(slide([760, 240], .45), (0, 0), (.4, 1), (1, 0)) * .6, shape(rustle(.45, 300, 2500, 18), (0, 0), (.6, 1), (1, 0))), .5),
    "bosshit": (plus(shape(slide([300, 80], .25), (0, 1), (1, 0)), .8 * shape(crackle(.35, 160, 19), (0, 1), (1, 0)), .5 * later(pluck(659, .5), .05)), .62), "bossbeaten": (plus(shape(rustle(1.1, 500, 6000, 20), (0, 1), (1, 0)) * .5, shape(crackle(1.1, 300, 21), (0, 1), (1, 0)) * .5, later(run((392, 523, 659, 784, 1047, 1319), .1, 1), .2)), .65),
    "won": (run((523, 659, 784, 1047, 784, 1047, 1319), .1, 1.1), .58), "lost": (run((523, 466, 392, 349), .17, .9), .44), "star": (plus(pluck(1175, .6), .6 * later(pluck(1760, .6), .05)), .45), "tap": (plus(shape(rustle(.05, 1200, 6000, 22), (0, 1), (1, 0)), .5 * pluck(660, .08)), .3),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, level) in SOUNDS.items():
        x = ends(x / np.abs(x).max() * level, .001, .01)
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes((x * 32767).astype("<i2").tobytes())
