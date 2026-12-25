"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A sitting-room band: thumb piano, plucked strings, a hummed voice and knitting needles that keep the beat.
One tune in two parts, dressed anew for each blanket.
"""
import pathlib, subprocess
from concurrent.futures import ProcessPoolExecutor
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"

# Eight bars of eight half beats, in steps of the scale. "." lets the last note ring and "-" is a rest.
TUNE = ["4 . 2 4 . 2 4 .", "5 . 4 . 2 . . .", "3 . 1 3 . 1 3 .", "4 . 3 . 1 . . .",
        "4 . 2 4 . 5 7 .", "8 . 7 . 5 . 4 .", "3 4 5 . 3 . 1 .", "0 . . . - . . ."]
OTHER = ["7 . . 8 7 . 5 .", "4 . 5 . 7 . . .", "5 . . 7 5 . 3 .", "1 . 2 . 3 . . .",
         "7 . . 8 9 . 7 .", "8 . 7 5 4 . 2 .", "3 . 3 4 5 . 6 .", "7 . . . - . . ."]
CHORDS = {"A": [0, 5, 1, 4, 0, 3, 4, 0], "B": [3, 0, 3, 4, 3, 5, 4, 4]}  # the lowest step of each bar's chord
MAJOR, MINOR, DORIAN, LYDIAN = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11]


def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r):
    a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x

class Band:
    def __init__(self, seed): self.rng = np.random.default_rng(seed)
    def thumb(self, f, s):
        x = secs(max(s, 1.1)); k = f * (1 + self.rng.normal(0, 0.0008))
        return ends(np.sin(2 * np.pi * k * x) * np.exp(-3.6 * x) + 0.16 * np.sin(2 * np.pi * k * 5.4 * x) * np.exp(-22 * x) + 0.2 * np.sin(2 * np.pi * 180 * x) * np.exp(-55 * x), 0.002, 0.2)
    def string(self, f, s, dull=2):
        n = max(2, int(round(RATE / f))); loop = self.rng.uniform(-1, 1, n)
        for _ in range(dull): loop = (loop + np.roll(loop, 1)) / 2
        out = np.empty(int(RATE * max(s, 1.2)))
        for i in range(0, len(out), n):
            k = min(n, len(out) - i); out[i:i + k] = loop[:k]; loop = 0.5 * (loop + np.roll(loop, 1)) * 0.996
        return ends(out / 0.6, 0.002, 0.3)
    def hum(self, f, s):
        x = secs(s + 0.10); p = 2 * np.pi * f * x + 0.10 * np.sin(2 * np.pi * 5 * x) * np.minimum(1, x * 3) * 2.5
        return ends(np.sin(p) + 0.34 * np.sin(2 * p) + 0.12 * np.sin(3 * p) + 0.03 * np.sin(4 * p), 0.06, 0.12) * 0.42
    def bell(self, f, s):
        x = secs(max(s, 1.6)); return ends(sum(a * np.sin(2 * np.pi * f * k * x) * np.exp(-e * x) for k, a, e in ((1, 1, 2.4), (2.76, .3, 5), (5.4, .1, 9))), 0.002, 0.2) * 0.5
    def low(self, f, s): x = secs(s); return ends((np.sin(2 * np.pi * f * x) + 0.35 * np.sin(4 * np.pi * f * x)) * np.exp(-2.2 * x), 0.006, 0.08)
    def click(self, f): x = secs(0.05); return ends(np.sin(2 * np.pi * f * x) * np.exp(-95 * x), 0.0006, 0.01)
    def pat(self, f): x = secs(0.25); return ends(np.sin(2 * np.pi * (f * x + 4 * (1 - np.exp(-22 * x)))) * np.exp(-12 * x), 0.002, 0.04)
    def brush(self): return ends(np.diff(self.rng.standard_normal(int(RATE * 0.08) + 1)) * np.exp(-40 * secs(0.08)), 0.004, 0.02) * 0.12


def place(track, at, x, level):
    """Adds x, wrapping round the end, so the piece loops without a seam."""
    np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * level)


def piece(home, scale, bpm, lead, second, beat, order="AABA", swing=0.0, pick="rolling", seed=1):
    band = Band(seed); lead, second = getattr(band, lead), getattr(band, second)
    kit = {"o": band.pat(75) * 0.9, "O": band.pat(120) * 0.6, "x": band.click(2100) * 0.4, "X": band.click(1600) * 0.45}
    half = 30 / bpm
    bars = [b for part in order for b in zip(TUNE if part == "A" else OTHER, CHORDS[part], part * 8)]
    left, right, mid = (np.zeros(int(round(len(bars) * 8 * half * RATE))) for _ in range(3))
    def note(step, up=0): return 440 * 2 ** ((home + up + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    def when(b, i): return (b * 8 + i + (swing if i % 2 else 0)) * half
    for b, (tune, root, part) in enumerate(bars):
        steps = tune.split(); voice = second if part == "B" else lead
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 7 - i)
            x = voice(note(int(s)), held * half)
            place(left, when(b, i), x, 0.30); place(right, when(b, i), x, 0.25)
            if b // 8 == 3 and i % 4 == 0: place(right, when(b, i), band.bell(note(int(s), 12), 1), 0.09)  # the last time round sparkles
        if pick == "rolling":
            for i, k in enumerate((0, 2, 4, 2, 7, 4, 2, 4)):
                x = band.string(note(root + k, -12), 1); place(left, when(b, i), x, 0.08); place(right, when(b, i), x, 0.15)
        else:  # on the off beat
            for i in (2, 6):
                for k in (0, 2, 4): x = band.string(note(root + k, -12), 0.6); place(left, when(b, i), x, 0.11); place(right, when(b, i), x, 0.08)
        for i, k in ((0, 0), (4, 4 if b % 2 else 0)): place(mid, when(b, i), band.low(note(root + k, -24), 0.9), 0.30)
        for line in beat:
            for i, hit in enumerate(line):
                if hit == "s": place(mid, (b * 8 + i / 2) * half, band.brush(), 0.5)
                elif hit != ".": place(mid, (b * 8 + i / 2 + (swing if i % 4 == 2 else 0)) * half, kit[hit], 0.42)
    for d, g in ((0.031, 0.18), (0.067, 0.13), (0.113, 0.09)):  # a small room with curtains
        left += np.roll(left, int(d * RATE)) * g; right += np.roll(right, int(d * 1.19 * RATE)) * g
    x = np.stack([left + mid, right + mid])
    return np.tanh(x / np.abs(x).max() * 1.6) * 0.6


WALTZING = ["o.......O.......", "....x.......x.x."]
MUSIC = {
    "home": dict(home=60, scale=MAJOR, bpm=88, lead="thumb", second="hum", beat=["....x.......x..."], order="AB"),
    "meadow": dict(home=60, scale=MAJOR, bpm=112, lead="thumb", second="string", beat=["o.....o.O.......", "x...x.x.x...x.xx", "..s...s...s...s."], pick="off", swing=0.12),
    "harvest": dict(home=55, scale=DORIAN, bpm=118, lead="string", second="thumb", beat=["o..o..O.o..o..O.", "x.x.X.x.x.x.X.x.", "s...s...s...s..."], swing=0.16, pick="off", seed=2),
    "snowdrift": dict(home=62, scale=MAJOR, bpm=104, lead="bell", second="thumb", beat=WALTZING + ["s.s.s.s.s.s.s.s."], seed=3),
    "moonlight": dict(home=57, scale=MINOR, bpm=94, lead="hum", second="bell", beat=["o.......O.......", "......x.......x."], seed=4),
    "clouds": dict(home=60, scale=LYDIAN, bpm=108, lead="hum", second="thumb", beat=["o.....O.........", "..x...x...x...x."], seed=5),
    "long": dict(home=57, scale=MAJOR, bpm=126, lead="string", second="thumb", beat=["o.o.O.o.o.o.O.oo", "x.xxX.x.x.xxX.x.", "s.s.s.s.s.s.s.s."], order="ABAB", pick="off", seed=6),
}

def write(name):
    x = piece(**MUSIC[name])
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1",
                    "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
    return f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}"

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor() as pool: print(*pool.map(write, MUSIC), sep="\n")
