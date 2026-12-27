"""Synthesises every sound effect into app/src/main/assets/sounds: fizz, foam, tin and brass, as loud and silly as in a cartoon. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.03): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def bend(fs, s): return 2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE
def glide(fs, s): return np.sin(bend(fs, s))
def horn(fs, s, bright=.7): p = bend(fs, s); x = sum(np.sin(p * k) * bright ** k for k in range(1, 12)); return shape(x, (0, 0), (.06, 1), (.75, .8), (1, 0)) / 2
def air(s, fs, wide=.35, seed=1):
    """A hiss whose pitch moves through [fs]."""
    n = int(RATE * s); x = np.random.default_rng(seed).standard_normal(n + 1024); out = np.zeros(n + 1024); win = np.hanning(1024); k = np.fft.rfftfreq(1024, 1 / RATE)
    for i in range(0, n, 256): f = np.interp(i / n, np.linspace(0, 1, len(fs)), fs); out[i:i + 1024] += np.fft.irfft(np.fft.rfft(x[i:i + 1024] * win) * np.exp(-(np.log(np.maximum(k, 1) / f) / wide) ** 2)) * win
    out = out[:n]; return out / np.abs(out).max()
def bell(f, s): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-d * t(s)) for m, a, d in ((1, 1, 6), (2.76, .5, 11), (5.4, .2, 19))); return ends(x / 1.6, .001, .04)
def tin(f, s): x = sum(a * np.sin(2 * np.pi * f * m * t(s)) * np.exp(-d * t(s)) for m, a, d in ((1, 1, 9), (1.47, .8, 12), (2.09, .7, 15), (2.56, .5, 18), (3.93, .3, 25))); return ends(x / 2.5, .001, .04)
def thump(a, b, s): return shape(glide([a, b, b * .8], s), (0, 1), (.3, .6), (1, 0))
def pops(n, s, seed):
    """Bubbles bursting, here and there."""
    g = np.random.default_rng(seed); y = np.zeros(int(RATE * (s + .1)))
    for _ in range(n): f = g.uniform(700, 2600); x = shape(glide([f, f * 1.7], g.uniform(.012, .035)), (0, 0), (.1, 1), (1, 0)) * g.uniform(.3, 1); i = int(g.uniform(0, s) * RATE); y[i:i + len(x)] += x
    return y
def plus(*xs): y = np.zeros(max(map(len, xs))); [y.__setitem__(slice(0, len(x)), y[:len(x)] + x) for x in xs]; return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def run(notes, gap, s, voice=bell): return plus(*[later(voice(f, s), i * gap) for i, f in enumerate(notes)])
def brass(notes, gap, long): return plus(*[later(horn([f * .97, f, f], long if i == len(notes) - 1 else gap * .92), i * gap) for i, f in enumerate(notes)])
def loop(x, fade=.12): n = int(RATE * fade); r = np.linspace(0, 1, n); y = x[:-n].copy(); y[:n] = y[:n] * np.sqrt(r) + x[-n:] * np.sqrt(1 - r); return y

SOUNDS = {
    "cap": (plus(tin(1568, .16), .5 * bell(3136, .12)), .30), "whisker": (plus(shape(air(.24, [1500, 5000, 2500], .4), (0, 0), (.4, 1), (1, 0)), .7 * later(run((1175, 1568), .06, .25), .08)), .42),
    "foam": (plus(shape(air(.18, [3000, 1500], .7, 2), (0, 1), (1, 0)), .5 * pops(7, .15, 3)), .26), "bubble": (plus(glide([300, 900, 1400], .28) * np.linspace(1, 0, len(t(.28))), pops(16, .4, 4)), .42),
    "magnet": (shape(glide([220, 440, 330, 660, 495, 990], .5) * (.6 + .4 * np.sin(2 * np.pi * 22 * t(.5))), (0, .7), (.6, 1), (1, 0)), .38), "mint": (plus(brass((523, 659, 784, 1047), .075, .55), .6 * shape(air(1.1, [800, 3000, 6000], .6, 5), (0, 0), (.3, 1), (1, 0)), .4 * pops(50, .9, 6)), .62),
    "shaken": (plus(*[later(shape(air(.07, [3500, 2000], .5, 7 + i), (0, 1), (1, 0)), i * .075) for i in range(3)], .7 * later(run((988, 1319), .06, .3), .2)), .40), "crate": (plus(.8 * tin(210, .22), shape(air(.2, [900, 400], .8, 10), (0, 1), (1, 0)), later(brass((392, 523, 659), .07, .3), .08)), .56),
    "smash": (plus(tin(310, .3), .8 * shape(air(.28, [2800, 700], .9, 11), (0, 1), (1, 0)), .8 * thump(180, 70, .2)), .48), "pop": (plus(shape(glide([260, 1100], .06), (0, 1), (1, 0)), later(shape(air(.2, [4000, 1500], .8, 12), (0, 1), (1, 0)), .04), .6 * later(pops(18, .3, 13), .06)), .52),
    "wreck": (plus(tin(180, .5), .8 * later(tin(260, .4), .09), .6 * later(tin(400, .3), .19), .8 * shape(air(.4, [1800, 400], .9, 14), (0, 1), (1, 0)), later(bell(660, .4) * .4, .3)), .56), "hop": (shape(glide([240, 620], .16), (0, .8), (.4, 1), (1, 0)), .34),
    "flap": (shape(air(.13, [500, 1100, 500], .5, 15), (0, 0), (.3, 1), (1, 0)), .32), "flip": (shape(glide([330, 700, 500], .2), (0, .7), (.5, 1), (1, 0)), .36), "blink": (plus(shape(glide([400, 2400], .15), (0, 1), (1, 0)), .6 * later(run((1568, 2093), .04, .2), .08)), .36), "sink": (shape(glide([420, 240, 300], .24), (0, .6), (.4, 1), (1, 0)), .30),
    "land": (thump(150, 80, .1), .30), "warn": (plus(*[later(horn([740, 740], .09, .6), i * .16) for i in range(2)]), .40), "cork": (plus(shape(glide([200, 1300, 500], .09), (0, 1), (1, 0)), later(shape(air(.5, [2600, 900], .4, 16), (0, 1), (1, 0)), .05)), .52),
    "aim": (shape(glide([500, 1000], .5) * (.5 + .5 * np.sign(np.sin(2 * np.pi * 14 * t(.5)))), (0, .5), (1, 1)), .24), "beam": (plus(shape(sum(np.sin(bend([95, 110, 95], .9) * k) / k for k in range(1, 9)) * (.7 + .3 * np.sin(2 * np.pi * 31 * t(.9))), (0, 0), (.06, 1), (.8, .8), (1, 0)), .4 * shape(air(.9, [3000, 2000], .5, 17), (0, 1), (1, 0))), .42),
    "bosscomes": (plus(brass((196, 185, 196, 233), .2, .8), .8 * shape(horn([98, 92, 98, 58], 1.4, .8), (0, 1), (1, .3)), .5 * later(tin(120, .6), .62)), .62), "throw": (shape(air(.2, [700, 2200], .5, 18), (0, 0), (.6, 1), (1, 0)), .30), "fire": (plus(shape(air(.5, [1200, 5000], .5, 19), (0, 0), (.7, 1), (1, 0)), .7 * shape(glide([300, 1500], .5), (0, .3), (.9, 1), (1, 0))), .44),
    "bosshit": (plus(thump(300, 80, .3), .9 * shape(air(.6, [5000, 1200], .9, 20), (0, 1), (1, 0)), .7 * pops(30, .5, 21), .7 * later(brass((659, 784), .09, .25), .08)), .62), "bossgone": (plus(shape(glide([1400, 300, 900, 160], 1.1), (0, .8), (.8, .7), (1, 0)), .9 * shape(air(1.4, [5000, 700], .9, 22), (0, 1), (1, 0)), .6 * pops(70, 1.2, 23), later(brass((523, 523, 659, 784, 1047), .12, .8), .35)), .68),
    "place": (plus(shape(air(.55, [600, 3500, 900], .5, 24), (0, 0), (.5, 1), (1, 0)), .8 * later(brass((392, 494, 587), .1, .4), .25)), .46), "mission": (plus(brass((784, 988, 1175), .09, .35), .6 * later(run((1568, 1976, 2349), .06, .5), .18)), .50),
    "ouch": (plus(tin(240, .4), thump(260, 60, .35), .7 * later(shape(glide([900, 500, 700, 250], .8), (0, .9), (.8, .6), (1, 0)), .1), .6 * shape(air(.4, [2500, 500], .9, 25), (0, 1), (1, 0))), .58), "gasp": (plus(shape(air(.6, [500, 2500], .6, 26), (0, 0), (.8, 1), (1, 0)), .7 * later(brass((330, 392), .14, .35), .3)), .44),
    "perfect": (plus(run((1047, 1319, 1568, 2093), .06, .7), .7 * brass((523, 784), .1, .4)), .54), "good": (plus(run((784, 1047), .08, .4), .5 * pops(14, .3, 27)), .44), "miss": (shape(horn([330, 300, 220], .45, .6), (0, 1), (1, 0)), .36),
    "wind": (plus(shape(air(1.2, [500, 5500], .6, 28), (0, 0), (.6, 1), (1, 0)), brass((392, 523, 659, 784, 1047), .08, .7), .5 * pops(50, 1, 29)), .62), "tap": (plus(shape(glide([420, 700], .05), (0, 1), (1, 0)), .3 * tin(1200, .07)), .36), "buy": (plus(run((1047, 1568), .08, .5), .8 * later(tin(2093, .3), .16), .5 * brass((523, 784), .08, .25)), .50),
}
FIZZ = (loop(plus(air(1.62, [2600, 3400, 2300, 3000, 2600], .75, 30), .45 * pops(150, 1.5, 31)[:int(RATE * 1.62)])), .5)  # goes round and round, so it has no ends

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, loud) in {**{k: (ends(x), l) for k, (x, l) in SOUNDS.items()}, "fizz": FIZZ}.items():
        x = x / np.abs(x).max() * loud
        with wave.open(str(OUT / f"{name}.wav"), "wb") as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE); f.writeframes((x * 32767).astype("<i2").tobytes())
    print(len(SOUNDS) + 1, "sounds")
