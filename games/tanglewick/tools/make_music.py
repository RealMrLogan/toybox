"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A little old games console: two pulse voices with an echo, a triangle bass and noise drums, with a soft harp under them.
Every world has a tune of its own.
"""
import pathlib, subprocess
from concurrent.futures import ProcessPoolExecutor
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
MAJOR, MINOR, DORIAN, LYDIAN, PHRYGIAN, MIXO = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11], [0, 1, 4, 5, 7, 8, 10], [0, 2, 4, 5, 7, 9, 10]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x

def pulse(f, s, duty=.25, fade=1.6, wobble=.004):
    """A pulse wave built from its overtones, so that nothing above what we can keep folds back as a whistle."""
    x = secs(s); p = 2 * np.pi * f * (x + wobble / 40 * np.sin(2 * np.pi * 5.5 * x) * np.clip(x * 4 - .8, 0, 1)); y = np.zeros(len(x))
    for n in range(1, min(28, int(11000 / f)) + 1): y += np.sin(np.pi * n * duty) / n * np.cos(n * p) * np.exp(-n * .035)
    return ends(y * np.exp(-fade * x), .004, .03)
def flute(f, s): x = secs(s + .05); p = 2 * np.pi * f * x + .012 * f / 40 * np.sin(2 * np.pi * 5 * x) * np.minimum(1, x * 3); return ends(np.sin(p) + .25 * np.sin(2 * p) + .1 * np.sin(3 * p), .035, .07) * .8
def bell(f, s): x = secs(max(s, 1.2)); return ends(sum(a * np.sin(2 * np.pi * f * k * x) * np.exp(-e * x) for k, a, e in ((1, 1, 3), (3, .35, 6), (5.4, .12, 10))), .002, .2) * .8
def triangle(f, s): x = secs(s); p = (f * x) % 1; return ends((4 * np.abs(p - .5) - 1) * np.exp(-1.2 * x), .004, .04)
def harp(f, s): x = secs(1.0); return ends((np.sin(2 * np.pi * f * x) + .4 * np.sin(4 * np.pi * f * x) * np.exp(-6 * x)) * np.exp(-4.5 * x), .002, .2)
def noise(s, hold, fall, seed): g = np.random.default_rng(seed).uniform(-1, 1, int(RATE * s) // hold + 1); return ends(np.repeat(g, hold)[:int(RATE * s)] * np.exp(-fall * secs(s)), .001, .01)
KIT = {
    "o": ends(np.sin(2 * np.pi * (52 * secs(.2) + 5 * (1 - np.exp(-30 * secs(.2))))) * np.exp(-14 * secs(.2)), .001, .03) * 1.1,
    "x": noise(.12, 3, 32, 1) * .5, "h": noise(.04, 1, 90, 2) * .22, "H": noise(.12, 1, 28, 3) * .2,
    "t": ends(np.sin(2 * np.pi * (110 * secs(.2) + 6 * (1 - np.exp(-22 * secs(.2))))) * np.exp(-15 * secs(.2)), .001, .03) * .8, "k": ends(np.sin(2 * np.pi * 900 * secs(.05)) * np.exp(-80 * secs(.05)), .001, .01) * .4,
}
VOICES = {"thin": lambda f, s: pulse(f, s, .125), "reed": lambda f, s: pulse(f, s, .25), "round": lambda f, s: pulse(f, s, .5), "flute": flute, "bell": bell}

def place(track, at, x, level): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * level)

def piece(home, scale, bpm, a, b, chords, lead, second, drums, bass="walk", order="AABA", swing=0., twice=True):
    """[a] and [b] are four bars each of eight half beats, in steps of the scale: "." lets a note ring, "-" is a rest. Played round
    twice, the second time with the other voice on top."""
    half = 30 / bpm; bars = [(t, c, p, turn) for turn in range(2 if twice else 1) for p in order for t, c in zip((a if p == "A" else b).split("|"), chords[p])]
    L, R, M, E = (np.zeros(int(round(len(bars) * 8 * half * RATE))) for _ in range(4))
    note = lambda step, up=0: 440 * 2 ** ((home + up + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    when = lambda bar, i: (bar * 8 + i + (swing if i % 2 else 0)) * half
    for n, (tune, root, part, turn) in enumerate(bars):
        steps = tune.split(); assert len(steps) == 8, tune
        top = VOICES[second if (part == "B") != (turn == 1) else lead]
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, m in enumerate(steps[i + 1:]) if m != "."), 7 - i); x = top(note(int(s)), held * half * .96)
            place(L, when(n, i), x, .26); place(R, when(n, i), x, .22); place(E, when(n, i), x, .2)
            if turn == 1 and held >= 2: x = VOICES["thin"](note(int(s) - 2), held * half * .9); place(R, when(n, i), x, .10)
        for i, k in enumerate((0, 2, 4, 7, 4, 2, 4, 2) if part == "A" else (0, 4, 2, 4, 7, 4, 2, 4)):
            x = harp(note(root + k), .5); place(L, when(n, i), x, .055); place(R, when(n, i), x, .10)
        for i, k in {"walk": ((0, 0), (2, 4), (4, 7), (6, 4)), "long": ((0, 0), (4, 4)), "gallop": ((0, 0), (1, 0), (2, 0), (3, 7), (4, 0), (5, 0), (6, 4), (7, 7)), "hop": ((0, 0), (3, 0), (4, 4), (7, 4))}[bass]:
            place(M, when(n, i), triangle(note(root + k, -24), half * (3.4 if bass == "long" else 1.7 if bass == "walk" else .9)), .34)
        for line in drums:
            for i, hit in enumerate(line):
                if hit != ".": place(M, (n * 8 + i / 2 + (swing if i % 4 == 2 else 0)) * half, KIT[hit], .5)
        if part == "B" and n % 4 == 3:
            for i in range(4): place(M, (n * 8 + 6 + i / 2) * half, KIT["t"], .25 + .08 * i)
    d = int(half * 1.5 * RATE)  # an echo a dotted beat behind, on the other side
    L += np.roll(E, 2 * d) * .28; R += np.roll(E, d) * .5
    x = np.stack([L + M, R + M]); return np.tanh(x / np.abs(x).max() * 1.7) * .56

MUSIC = {
    "home": dict(home=62, scale=MAJOR, bpm=96, lead="flute", second="bell", bass="long", drums=["o.......x.......", "....h.......h.h."],
        a="4 . . 5 4 . 2 .|7 . . 8 7 . 4 .|5 . 4 . 2 . 1 .|2 . . . - . . .", b="5 . . 7 9 . 8 .|7 . 5 . 4 . . .|3 . 4 . 5 . 7 .|8 . 6 . 4 . . .", chords={"A": [0, 4, 3, 0], "B": [3, 0, 3, 4]}),
    "greenhollow": dict(home=60, scale=MAJOR, bpm=126, lead="reed", second="flute", bass="walk", drums=["o...x...o...x.x.", "h.h.h.h.h.h.h.h."],
        a="0 . 2 4 7 . 4 .|5 . 7 5 4 . 2 .|3 . 5 3 2 . 0 .|1 . 2 . 4 . . .", b="9 . 7 9 8 . 7 .|5 . 7 . 4 . . .|3 4 5 7 5 . 3 .|4 . 6 . 7 . . .", chords={"A": [0, 3, 5, 4], "B": [5, 0, 3, 4]}),
    "amber_dunes": dict(home=57, scale=PHRYGIAN, bpm=116, lead="thin", second="reed", bass="hop", drums=["o..t..o.t...t.t.", "k.k.k.kkk.k.k.kk"],
        a="4 . 5 4 3 2 1 .|2 . 3 2 1 . 0 .|4 5 7 . 8 . 7 5|4 . . . - . . .", b="7 . 8 7 9 . 8 .|7 5 4 . 5 . . .|3 . 4 3 2 . 1 .|0 . 1 2 4 . . .", chords={"A": [0, 1, 0, 0], "B": [0, 3, 1, 0]}),
    "coral_coast": dict(home=65, scale=MIXO, bpm=120, lead="bell", second="reed", bass="hop", swing=.16, drums=["o.....o.x.....x.", "h.h.h.h.h.h.h.hh"],
        a="4 . 4 2 4 . 5 .|4 . 2 . 0 . . .|1 . 3 5 4 . 3 .|2 . . 4 2 . . .", b="7 . 7 6 5 . 4 .|5 . 3 . 1 . . .|2 . 4 . 7 . 5 .|4 . . 3 2 . 1 .", chords={"A": [0, 0, 6, 0], "B": [0, 3, 0, 4]}),
    "mistmarsh": dict(home=57, scale=DORIAN, bpm=100, lead="flute", second="thin", bass="hop", drums=["o.....t.o...t...", "....k.......k.k."],
        a="0 . . 2 3 . 2 .|4 . . 3 2 . 0 .|1 . 3 . 5 . 4 .|2 . . . 1 . . .", b="7 . . 6 7 . 4 .|5 . . 4 3 . . .|2 . 3 4 5 . 3 .|1 . . . 4 . . .", chords={"A": [0, 0, 3, 4], "B": [0, 3, 2, 4]}),
    "frostfall": dict(home=64, scale=MAJOR, bpm=108, lead="bell", second="flute", bass="long", drums=["o.......o.......", "h...h.h.h...h.h.", "........x......."],
        a="7 . 4 . 2 . 4 .|6 . 4 . 1 . . .|5 . 3 . 0 . 3 .|4 . . 5 4 . . .", b="9 . 8 7 8 . 4 .|7 . 6 5 6 . 2 .|5 . 4 3 5 . 7 .|8 . . . 4 . . .", chords={"A": [0, 4, 3, 4], "B": [0, 2, 3, 4]}),
    "glimmer_caves": dict(home=59, scale=MINOR, bpm=92, lead="bell", second="round", bass="long", drums=["o...........k...", "....H.......H..."],
        a="0 . 4 . 7 . 6 .|5 . . . 4 . . .|3 . 5 . 9 . 8 .|7 . . . - . . .", b="4 . 5 . 6 . 7 .|8 . 7 . 4 . . .|5 . 4 . 3 . 2 .|1 . . . 4 . . .", chords={"A": [0, 5, 3, 4], "B": [0, 6, 5, 4]}),
    "emberpeak": dict(home=52, scale=MINOR, bpm=138, lead="reed", second="round", bass="gallop", drums=["o.o.x.o.o.o.x.xx", "h.h.h.h.h.h.h.h."],
        a="7 . 7 8 9 . 7 .|11 . 9 . 7 . . .|5 . 5 7 8 . 5 .|6 . 8 . 6 . . .", b="12 . 11 9 11 . 7 .|10 . 9 8 9 . . .|5 . 7 9 8 . 7 .|6 . 7 8 11 . . .", chords={"A": [0, 0, 5, 6], "B": [0, 5, 3, 4]}),
    "cloudcrown": dict(home=62, scale=LYDIAN, bpm=132, lead="flute", second="reed", bass="walk", drums=["o...x...o.o.x...", "h.hhh.h.h.hhh.h."],
        a="4 . 7 . 8 . 9 .|11 . . 9 8 . 7 .|8 . 7 . 5 . 3 .|4 . . . - . . .", b="9 . 8 9 11 . 9 .|8 . 7 8 9 . . .|5 . 7 . 8 . 10 .|11 . . . 9 . 8 .", chords={"A": [0, 1, 3, 0], "B": [0, 1, 3, 4]}),
    "warden": dict(home=50, scale=MINOR, bpm=148, lead="round", second="reed", bass="gallop", drums=["o..oxo..o..oxoxx", "h.h.h.h.h.h.h.h."],
        a="7 7 - 7 9 . 8 .|7 7 - 7 6 . 4 .|5 5 - 5 7 . 6 .|4 . 6 . 8 . . .", b="14 . 13 . 11 . 9 .|12 . 11 . 9 . 8 .|11 . 9 . 8 . 7 .|6 . 8 . 11 . . .", chords={"A": [0, 0, 5, 4], "B": [0, 3, 5, 4]}),
}

def write(name):
    x = piece(**MUSIC[name])
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1",
                    "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
    return f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}"

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor() as pool: print(*pool.map(write, MUSIC), sep="\n")
