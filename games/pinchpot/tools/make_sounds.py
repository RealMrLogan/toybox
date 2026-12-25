"""Synthesises every sound effect into app/src/main/assets/sounds: squishes, plops, pops and knocks. Needs numpy."""
import pathlib, wave
import numpy as np

RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"
rng = np.random.default_rng(5)

def t(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a=.002, r=.02): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x = x.copy(); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def shape(x, *points): n = len(x); return x * np.interp(np.arange(n), [n * p for p, _ in points], [v for _, v in points])
def slide(fs, s, wave_=np.sin): return wave_(2 * np.pi * np.cumsum(np.interp(t(s), np.linspace(0, s, len(fs)), fs)) / RATE)
def plus(*xs):
    y = np.zeros(max(map(len, xs)))
    for x in xs: y[:len(x)] += x
    return y
def later(x, s): return np.concatenate([np.zeros(int(RATE * s)), x])
def soft(x, n): return np.convolve(x, np.ones(n) / n, "same")
def hiss(s, dull): x = soft(rng.standard_normal(int(RATE * s)), dull); return x / np.abs(x).max()
def plop(a, b, s, wet=.5): return plus(shape(slide([a, b], s), (0, 0), (.06, 1), (1, 0)), wet * shape(hiss(s * .7, 9), (0, 1), (.4, .3), (1, 0)))
def squish(s, k=3, low=5):
    """Wet clay between fingers: noise that opens and shuts."""
    x = hiss(s, low) - .6 * hiss(s, low * 6); gate = .35 + .65 * np.abs(np.sin(np.pi * k * t(s) / s)) ** 2; return shape(x * gate, (0, 0), (.1, 1), (.7, .7), (1, 0))
def knock(f, s=.14, d=34): x = t(s); return ends((np.sin(2 * np.pi * f * x) + .5 * np.sin(2 * np.pi * f * 2.76 * x) * np.exp(-30 * x)) * np.exp(-d * x), .001)
def boing(f, s): x = t(s); return ends(np.sin(2 * np.pi * np.cumsum(f * (1 + .35 * np.sin(2 * np.pi * 13 * x) * np.exp(-4 * x)) * (1 + .8 * x)) / RATE) * np.exp(-5 * x))
def reed(f, s, v=5): # a kazoo, near enough
    x = t(s); p = 2 * np.pi * np.cumsum(f * (1 + .012 * np.sin(2 * np.pi * v * x))) / RATE; return ends(np.tanh(2.2 * np.sin(p) + .8 * np.sin(2 * p) + .5 * np.sin(3 * p)) * .7, .015, .05)
def tune(notes, gap, s, how=lambda f, s: knock(f, s, 9)): return plus(*[later(how(440 * 2 ** ((n - 69) / 12), s), i * gap) for i, n in enumerate(notes)])

SOUNDS = {
    "place": (plus(plop(260, 120, .16), .5 * squish(.18, 1)), .5), "mix": (plus(squish(.42, 4), .6 * later(tune((72, 76, 79), .06, .3), .22)), .5), "peel": (plus(squish(.2, 2), .5 * later(plop(180, 420, .1), .12)), .4),
    "flick": (plop(520, 260, .07, .25), .26), "lob": (shape(slide([300, 760], .2), (0, 0), (.1, 1), (1, 0)), .28), "splat": (plus(squish(.26, 2, 7), plop(210, 80, .15)), .45),
    "hit": (plus(knock(190, .07, 60), .5 * shape(hiss(.06, 6), (0, 1), (1, 0))), .28), "clink": (knock(1250, .09, 55), .24), "crack": (plus(knock(700, .1), later(knock(930, .1), .04), later(knock(520, .16), .08), .6 * shape(hiss(.25, 3), (0, 1), (1, 0))), .42),
    "punch": (plus(plop(170, 60, .14, .8), knock(120, .12)), .5), "puff": (shape(hiss(.55, 16), (0, 0), (.2, 1), (.6, .6), (1, 0)), .5), "roll": (shape(hiss(.6, 26) * (.6 + .4 * np.sin(2 * np.pi * 11 * t(.6))), (0, 0), (.1, 1), (1, .2)), .5),
    "lump": (plop(330, 620, .1, .1), .2), "pick": (tune((79, 84), .05, .16), .3), "beaten": (plus(squish(.24, 2, 6), .7 * later(plop(420, 700, .09, .1), .1)), .4), "split": (plus(squish(.2, 2), later(plop(300, 160, .1), .06), later(plop(360, 190, .1), .13)), .45),
    "eaten": (plus(squish(.4, 5, 4), .6 * shape(slide([420, 150], .4), (0, 1), (1, 0))), .45), "mallet": (plus(knock(95, .4, 9), plop(130, 45, .35, .9), .7 * later(squish(.35, 2, 8), .04)), .8), "ready": (tune((67, 71, 74, 79), .07, .4), .42),
    "pin": (plus(shape(hiss(1.0, 30) * (.6 + .4 * np.sin(2 * np.pi * 14 * t(1.0))), (0, 0), (.1, 1), (1, 0)), .3 * knock(160, .3, 14)), .7), "hop": (boing(240, .32), .35),
    "wave": (tune((55, 55, 58), .16, .3, reed), .3), "bigwave": (tune((50, 50, 53, 50, 57), .17, .34, reed), .42), "boss": (plus(tune((38, 38, 41), .24, .5, reed), knock(60, .8, 5)), .55), "blob": (plus(plop(150, 60, .22, .9), squish(.2, 2)), .5),
    "wake": (tune((76, 81), .07, .2), .35), "tide": (shape(hiss(1.6, 14), (0, 0), (.45, 1), (1, 0)), .4), "heat": (shape(hiss(.7, 4), (0, 0), (.15, 1), (1, 0)), .22), "turn": (plus(shape(hiss(1.1, 40), (0, 0), (.2, 1), (.8, 1), (1, 0)), .4 * shape(slide([90, 130, 90], 1.1), (0, 0), (.2, 1), (1, 0))), .5),
    "won": (plus(tune((60, 64, 67, 72, 67, 72, 76), .12, .55), .35 * tune((60, 64, 67, 72, 67, 72, 76), .12, .2, reed)), .55), "lost": (tune((57, 56, 55, 50), .26, .4, reed), .34), "star": (tune((79, 83, 86), .05, .5), .42), "tap": (plop(380, 240, .06, .3), .3), "no": (tune((50, 47), .09, .12, reed), .22),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (x, level) in SOUNDS.items():
        x = ends(x / np.abs(x).max() * level, .001, .01)
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes((x * 32767).astype("<i2").tobytes())
