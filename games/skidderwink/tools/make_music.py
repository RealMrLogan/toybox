"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A little surf band of the sixties: a twanging guitar, an organ, a walking bass, brushes and bongos.
Every place has its own tune, in two parts of eight bars, played A A B A.
"""
import pathlib
import subprocess
from concurrent.futures import ProcessPoolExecutor

import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
MAJOR, MINOR, DORIAN, MIXO = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 5, 7, 9, 10]

# Tunes are bars of eight half beats, in steps of the scale. "." lets the last note ring and "-" is a rest.
TUNES = {
    "home": (["4 . 5 . 4 . 2 .", "0 . . . - . 0 1", "2 . 2 3 2 . 1 .", "4 . . . . . - .", "4 . 5 . 4 . 2 .", "7 . . . - . 6 5", "4 . 3 . 2 . 1 .", "0 . . . . . - ."],
             ["5 . 5 . 7 . 5 .", "4 . . . 2 . . .", "5 . 5 . 7 . 8 .", "9 . . . . . - .", "8 . 8 . 7 . 5 .", "4 . 2 . 4 . . .", "3 . 5 . 4 . 3 .", "1 . . . 4 . - ."]),
    "rug": (["0 . 0 2 4 . 2 .", "4 . 5 4 2 . - .", "0 . 0 2 4 . 5 .", "7 . . . . . - .", "7 . 7 8 7 . 5 .", "4 . 5 4 2 . - .", "1 . 1 2 3 . 1 .", "0 . . . - . . ."],
            ["3 . 3 . 5 . 5 .", "4 . 4 . 7 . . .", "3 . 3 . 5 . 7 .", "8 . . . 7 . - .", "9 . 8 . 7 . 5 .", "4 . 5 . 7 . . .", "5 4 3 . 4 3 2 .", "1 . . . 4 . - ."]),
    "breakfast": (["2 . 4 . . 2 4 .", "5 . 4 . 2 . . .", "1 . 3 . . 1 3 .", "4 . 3 . 1 . . .", "2 . 4 . . 2 4 .", "7 . 6 . 5 . . .", "4 . . 3 2 . 1 .", "0 . . . - . . ."],
                  ["7 . . 7 8 . 7 .", "5 . . . 4 . . .", "5 . . 5 7 . 5 .", "4 . . . 2 . . .", "3 . . 3 5 . 7 .", "9 . 8 . 7 . . .", "8 . . 7 5 . 6 .", "7 . . . - . . ."]),
    "railway": (["0 0 4 . 0 0 4 .", "0 0 4 . 5 . 4 .", "3 3 5 . 3 3 5 .", "4 . . . 2 . - .", "0 0 4 . 0 0 4 .", "7 . 6 . 4 . . .", "3 3 5 . 4 . 1 .", "0 . . . 0 . - ."],
                ["7 . . . 6 . 5 .", "6 . . . 4 . . .", "5 . . . 4 . 3 .", "4 . . . . . - .", "7 . . . 8 . 9 .", "8 . . . 6 . . .", "5 . 5 . 6 . 6 .", "4 . 4 4 4 . - ."]),
    "garden": (["4 . 2 . 0 . 2 .", "4 . 4 . 4 . . .", "5 . 3 . 1 . 3 .", "5 . . . . . - .", "4 . 2 . 0 . 2 .", "4 . 7 . 5 . . .", "3 5 4 3 2 . 1 .", "0 . . . - . . ."],
               ["9 . . 8 7 . . .", "8 . . 7 5 . . .", "7 . . 5 4 . . .", "5 . 4 . 2 . - .", "9 . . 8 7 . . .", "8 . . 9 10 . . .", "9 . 8 . 7 . 5 .", "7 . . . - . . ."]),
    "bedtime": (["0 . . 2 4 . . .", "3 . . 2 1 . . .", "2 . . 4 6 . . .", "5 . . . 4 . . .", "0 . . 2 4 . . .", "7 . . 6 5 . . .", "4 . 3 . 2 . 1 .", "0 . . . . . . ."],
                ["7 . . . 9 . 7 .", "6 . . . 4 . . .", "5 . . . 7 . 5 .", "4 . . . . . . .", "3 . . . 5 . 7 .", "6 . . . 9 . . .", "8 . 7 . 6 . 4 .", "4 . . . . . . ."]),
    "basket": (["0 . 2 3 . 4 . .", "- . 4 3 . 2 0 .", "0 . 2 3 . 4 . .", "6 . 4 . . . - .", "7 . 6 4 . 3 . .", "4 . 3 2 . 0 . .", "- . 0 2 . 3 2 .", "0 . . . - . . ."],
               ["7 . 7 . 6 . 4 .", "7 . 7 . 9 . . .", "8 . 8 . 7 . 5 .", "6 . 4 . . . - .", "7 . 7 . 6 . 4 .", "3 . 4 . 6 . . .", "4 3 2 . 3 2 0 .", "4 . . . 4 . - ."]),
}
# The lowest step of each bar's chord.
CHORDS = {
    "home": ([0, 0, 3, 4, 0, 5, 4, 0], [3, 0, 3, 4, 1, 0, 3, 4]), "rug": ([0, 0, 0, 4, 3, 0, 4, 0], [3, 0, 3, 4, 3, 0, 1, 4]),
    "breakfast": ([0, 5, 1, 4, 0, 5, 4, 0], [5, 3, 1, 4, 3, 0, 4, 4]), "railway": ([0, 0, 3, 4, 0, 6, 3, 0], [0, 6, 5, 4, 0, 6, 5, 4]),
    "garden": ([0, 0, 1, 4, 0, 5, 4, 0], [5, 1, 0, 4, 5, 1, 4, 4]), "bedtime": ([0, 3, 5, 4, 0, 5, 4, 0], [0, 6, 5, 4, 3, 6, 4, 4]),
    "basket": ([0, 0, 0, 6, 3, 0, 4, 0], [0, 0, 3, 6, 0, 3, 4, 4]),
}


def secs(s):
    return np.arange(int(RATE * s)) / RATE


def ends(x, a, r):
    a, r = max(1, int(RATE * a)), max(1, int(RATE * r))
    x[:a] *= np.linspace(0, 1, a)
    x[-r:] *= np.linspace(1, 0, r)
    return x


class Band:
    def __init__(self, seed):
        self.rng = np.random.default_rng(seed)

    def pluck(self, f, s, dull, ring):
        n = max(2, int(round(RATE / f)))
        loop = self.rng.uniform(-1, 1, n)
        for _ in range(dull):
            loop = (loop + np.roll(loop, 1)) / 2
        out = np.empty(int(RATE * s))
        for i in range(0, len(out), n):
            k = min(n, len(out) - i)
            out[i:i + k] = loop[:k]
            loop = 0.5 * (loop + np.roll(loop, 1)) * ring
        return out / 0.6

    def guitar(self, f, s):
        """Bright and close to the bridge, with a tremolo."""
        s = max(s, 0.5) + 0.25
        x = self.pluck(f, s, 1, 0.998)
        x = x - 0.6 * np.roll(x, int(RATE / f * 0.14))
        return ends(np.tanh(1.4 * x) * (0.86 + 0.14 * np.sin(2 * np.pi * 7.5 * secs(s))), 0.002, 0.18) * 0.85

    def organ(self, f, s):
        x = secs(s + 0.05)
        v = 0.5 * np.sin(2 * np.pi * 6.2 * x)
        return ends(sum(a * np.sin(2 * np.pi * f * k * x + v * k * 0.4) for k, a in ((0.5, .4), (1, 1), (2, .5), (3, .35), (4, .16), (6, .08))), 0.012, 0.05) * 0.42

    def toy(self, f, s):
        x = secs(max(s, 0.9))
        return ends(np.sin(2 * np.pi * f * x) * np.exp(-5 * x) + 0.4 * np.sin(4 * np.pi * f * x) * np.exp(-9 * x) + 0.15 * np.sin(2 * np.pi * f * 6.27 * x) * np.exp(-30 * x), 0.002, 0.1) * 0.8

    def whistle(self, f, s):
        x = secs(s + 0.06)
        return ends(np.sin(2 * np.pi * 2 * f * x + 0.9 * np.sin(2 * np.pi * 5.5 * x) * np.minimum(1, x * 4)), 0.04, 0.08) * 0.5

    def bass(self, f, s):
        return ends(self.pluck(f, s, 6, 0.996) * 1.6 + 0.6 * np.sin(2 * np.pi * f * secs(s)) * np.exp(-4 * secs(s)), 0.004, 0.05)

    def chop(self, fs):
        """A short chord on the off beat."""
        return sum(ends(self.pluck(f, 0.16, 1, 0.985), 0.002, 0.08) for f in fs)

    def kick(self):
        x = secs(0.22)
        return ends(np.sin(2 * np.pi * (52 * x + 5 * (1 - np.exp(-30 * x)))) * np.exp(-14 * x), 0.001, 0.04)

    def snare(self):
        x = secs(0.16)
        return ends(np.diff(self.rng.standard_normal(len(x) + 1)) * np.exp(-24 * x) * 0.35 + 0.5 * np.sin(2 * np.pi * 190 * x) * np.exp(-30 * x), 0.001, 0.03)

    def hat(self):
        x = secs(0.05)
        return ends(np.diff(self.rng.standard_normal(len(x) + 2), 2) * np.exp(-75 * x), 0.001, 0.01) * 0.10

    def shaker(self):
        x = secs(0.09)
        return ends(np.diff(self.rng.standard_normal(len(x) + 1)) * np.hanning(len(x)), 0.01, 0.02) * 0.12

    def bongo(self, f):
        x = secs(0.2)
        return ends(np.sin(2 * np.pi * (f * x + 2.2 * (1 - np.exp(-40 * x)))) * np.exp(-20 * x), 0.001, 0.03)

    def block(self):
        x = secs(0.07)
        return ends(np.sin(2 * np.pi * 980 * x) * np.exp(-60 * x), 0.0008, 0.01) * 0.6


def place(track, at, x, level):
    """Adds x, wrapping round the end, so the piece loops without a seam."""
    np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * level)


def piece(name, home, scale, bpm, lead, second, beat, swing=0.0, comp=True, seed=1):
    band = Band(seed)
    lead, second = getattr(band, lead), getattr(band, second)
    kit = {"k": band.kick(), "s": band.snare(), "h": band.hat(), "c": band.shaker(), "o": band.bongo(210) * 0.7, "O": band.bongo(300) * 0.6, "b": band.block() * 0.7}
    half = 30 / bpm
    a, b = zip(TUNES[name][0], CHORDS[name][0]), zip(TUNES[name][1], CHORDS[name][1])
    a, b = [(*x, "A") for x in a], [(*x, "B") for x in b]
    bars = a + a + b + a
    left, right, mid = (np.zeros(int(round(len(bars) * 8 * half * RATE))) for _ in range(3))

    def note(step, up=0):
        return 440 * 2 ** ((home + up + scale[step % 7] + 12 * (step // 7) - 69) / 12)

    def when(bar, i):
        return (bar * 8 + i + (swing if i % 2 == 1 else 0)) * half

    for n, (tune, root, part) in enumerate(bars):
        steps = tune.split()
        assert len(steps) == 8, (name, tune)
        voice = second if part == "B" else lead
        for i, s in enumerate(steps):
            if s in ".-":
                continue
            held = 1 + next((k for k, q in enumerate(steps[i + 1:]) if q != "."), 7 - i)
            x = voice(note(int(s)), held * half)
            place(left, when(n, i), x, 0.30)
            place(right, when(n, i), x, 0.24)
            if n >= 24 and held > 1:        # the last time round, in thirds
                y = second(note(int(s) + 2), held * half)
                place(right, when(n, i), y, 0.11)
                place(left, when(n, i), y, 0.04)
        after = bars[(n + 1) % len(bars)][1]
        near = after - 7 if after - root > 3 else after + 7 if root - after > 3 else after
        for i, step in enumerate((root, root + 2, root + 4, near + (1 if near <= root else -1))):  # walks to the next chord
            place(mid, when(n, i * 2), band.bass(note(step, -24), 2.1 * half), 0.30)
        if comp:
            for i in (1, 3, 5, 7) if part == "A" else (2, 6):
                x = band.chop([note(root + k, -12 if root > 3 else 0) for k in (0, 2, 4)])
                place(left, when(n, i), x, 0.045)
                place(right, when(n, i), x, 0.085)
        for line in beat:
            for i, hit in enumerate(line):
                if hit != ".":
                    place(mid, (n * 8 + i / 2 + (swing if i % 4 == 2 else 0)) * half, kit[hit], 0.34)
        if n % 8 == 7:                      # a fill before every new part
            for i, hit in ((5, "s"), (5.5, "O"), (6, "s"), (6.5, "O"), (7, "o"), (7.5, "s")):
                place(mid, (n * 8 + i) * half, kit[hit], 0.26)
    for d, g in ((0.043, 0.20), (0.089, 0.15), (0.137, 0.10), (0.193, 0.06)):  # the spring in the amplifier
        left += np.roll(left, int(d * RATE)) * g
        right += np.roll(right, int(d * 1.17 * RATE)) * g
    x = np.stack([left + mid, right + mid])
    return np.tanh(x / np.abs(x).max() * 1.7) * 0.6


SURF = ["k.....k.k.......", "....s.......s.s.", "h.h.h.h.h.h.h.h."]
TRAIN = ["k...k...k...k...", "s.sss.sss.sss.ss", "....b.......b..."]
MUSIC = {
    "home": dict(home=60, scale=MAJOR, bpm=126, lead="toy", second="whistle", beat=["k.......k.......", "....h.......h...", "c.c.c.c.c.c.c.c."], swing=0.16),
    "rug": dict(home=64, scale=MIXO, bpm=164, lead="guitar", second="organ", beat=SURF, seed=2),
    "breakfast": dict(home=65, scale=MAJOR, bpm=148, lead="organ", second="toy", beat=["k.....k.k.......", "....b..b....b...", "c.c.c.c.c.c.c.c.", "..o...O...o.O.O."], seed=3),
    "railway": dict(home=62, scale=MIXO, bpm=172, lead="guitar", second="whistle", beat=TRAIN, seed=4),
    "garden": dict(home=67, scale=MAJOR, bpm=152, lead="whistle", second="guitar", beat=["k.......k.....k.", "....s.......s...", "o.O.o.OOo.O.o.OO"], swing=0.10, seed=5),
    "bedtime": dict(home=57, scale=DORIAN, bpm=140, lead="toy", second="organ", beat=["k.....k.........", "........b.......", "c.c.c.c.c.c.c.c.", "..o...o...O...o."], seed=6),
    "basket": dict(home=64, scale=MINOR, bpm=168, lead="guitar", second="organ", beat=SURF + ["..o...O...o...O."], seed=7),
}


def write(name):
    x = piece(name, **MUSIC[name])
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1",
                    "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
    return f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}"


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor() as pool:
        print(*pool.map(write, MUSIC), sep="\n")
