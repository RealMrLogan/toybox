"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

Plucked strings, a breathy flute and wood blocks. One tune of five notes, turned a new way for each scroll.
"""
import pathlib, subprocess
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(11)

# Eight bars of eight half beats, in steps of a five-note scale. "." lets the last note ring.
TUNE = ["5 . 7 . 8 7 5 .", "4 . 5 . 3 . . .", "5 . 7 . 8 . 10 9", "8 . 7 . 5 . . .",
        "10 . 9 8 7 . 8 .", "7 . 5 4 3 . 5 .", "4 5 7 . 5 4 3 .", "2 . 3 . 0 . . ."]
ANSWER = ["8 . . 9 10 . . .", "9 . 8 . 7 . . .", "7 . . 8 9 . 7 .", "5 . . . 7 . 8 .",
          "10 . . 12 10 . 9 .", "8 . 9 . 7 . 5 .", "4 . 5 7 8 . 7 .", "5 . . . . . . ."]
ROOTS = [0, 3, 0, 2, 0, 3, 2, 0]
MAJOR, MINOR, HIRA, OPEN = [0, 2, 4, 7, 9], [0, 3, 5, 7, 10], [0, 2, 3, 7, 8], [0, 2, 5, 7, 9]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r):
    a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def string(f, s, dull=1):
    n = max(2, int(round(RATE / f))); loop = rng.uniform(-1, 1, n)
    for _ in range(dull): loop = (loop + np.roll(loop, 1)) / 2
    out = np.empty(int(RATE * max(s, 1.4)))
    for i in range(0, len(out), n):
        k = min(n, len(out) - i); out[i:i + k] = loop[:k]; loop = 0.5 * (loop + np.roll(loop, 1)) * 0.997
    return ends(out / 0.7, 0.002, 0.3)
def flute(f, s):
    t = secs(s + 0.12); ph = 2 * np.pi * f * t + 0.12 * np.sin(2 * np.pi * 5.2 * t) * np.minimum(1, t * 2.5) * 3
    air = np.convolve(rng.standard_normal(len(t)), np.hanning(9) / 4.5, "same") * 0.05
    return ends(np.sin(ph) + 0.22 * np.sin(2 * ph) + 0.06 * np.sin(3 * ph) + air, 0.05, 0.12) * 0.55
def bell(f, s):
    t = secs(max(s, 1.6)); return ends(sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in ((1, 1, 2.2), (2.76, .35, 4), (5.4, .12, 8))), 0.002, 0.2) * 0.5
def low(f, s): t = secs(s); return ends((np.sin(2 * np.pi * f * t) + 0.3 * np.sin(4 * np.pi * f * t)) * np.exp(-1.6 * t), 0.006, 0.08)
def block(f): t = secs(0.08); return ends(np.sin(2 * np.pi * f * t) * np.exp(-55 * t), 0.001, 0.01)
def drum(f): t = secs(0.32); return ends(np.sin(2 * np.pi * (f * t + 5 * (1 - np.exp(-18 * t)))) * np.exp(-9 * t), 0.002, 0.04)
def shake(): return ends(np.diff(rng.standard_normal(int(RATE * 0.07) + 1)) * np.exp(-45 * secs(0.07)), 0.001, 0.01) * 0.14
KIT = {"o": drum(62) * 0.9, "O": drum(95) * 0.6, "x": block(880) * 0.4, "X": block(660) * 0.45, "s": shake()}

def place(track, at, x, level):
    """Adds x, wrapping round the end, so the piece loops without a seam."""
    np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * level)

def piece(home, scale, bpm, lead, second, beat, order="AABA", ripple=True, swing=0.0):
    half = 30 / bpm; bars = [b for part in order for b in zip(TUNE if part == "A" else ANSWER, ROOTS, [part] * 8)]
    left, right, mid = (np.zeros(int(round(len(bars) * 8 * half * RATE))) for _ in range(3))
    def note(step, up=0): return 440 * 2 ** ((home + up + scale[step % 5] + 12 * (step // 5) - 69) / 12)
    def when(b, i): return (b * 8 + i + (swing if i % 2 else 0)) * half
    for b, (tune, root, part) in enumerate(bars):
        steps = tune.split(); voice = second if part == "B" else lead
        for i, s in enumerate(steps):
            if s == ".": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 7 - i)
            x = voice(note(int(s)), held * half)
            place(left, when(b, i), x, 0.30); place(right, when(b, i), x, 0.24)
            if b >= 8 and i == 0 and voice is string: place(right, when(b, i) + 0.035, string(note(int(s), 12), 1), 0.10) # a grace note
        if ripple:
            for i, k in enumerate((0, 2, 3, 5, 3, 2, 3, 2)):
                x = string(note(root + k, -12), 1, 3); place(left, when(b, i), x, 0.07); place(right, when(b, i), x, 0.13)
        for i, k in ((0, 0), (5, 2)): place(mid, when(b, i), low(note(root + k, -24), 1.2), 0.30)
        for line in beat:
            for i, hit in enumerate(line):
                if hit != "." and (b > 1 or hit not in "s"): place(mid, (b * 8 + i / 2) * half, KIT[hit], 0.5)
    for d, g in ((0.043, 0.24), (0.089, 0.17), (0.151, 0.12), (0.233, 0.08)): # a wooden room
        left += np.roll(left, int(d * RATE)) * g; right += np.roll(right, int(d * 1.17 * RATE)) * g
    x = np.stack([left + mid, right + mid])
    return np.tanh(x / np.abs(x).max() * 1.6) * 0.6

MUSIC = {
    "home": dict(home=62, scale=MAJOR, bpm=84, lead=string, second=flute, beat=["o...............", "......x........."], order="AB"),
    "blossom_hill": dict(home=62, scale=MAJOR, bpm=108, lead=string, second=flute, beat=["o.....O.o.......", "....x.....x.x...", "s.s.s.s.s.s.s.s."]),
    "bamboo_river": dict(home=60, scale=OPEN, bpm=112, lead=flute, second=string, beat=["o...o.....o.....", "x..x..x...X..x..", "s...s...s...s..."]),
    "lantern_market": dict(home=57, scale=MINOR, bpm=120, lead=string, second=string, beat=["o..o..O.o..o..O.", "x...x.x.x...x.xx", "s.s.s.s.s.s.s.s."], swing=0.1),
    "snow_peaks": dict(home=64, scale=MAJOR, bpm=100, lead=bell, second=flute, beat=["o.......o.......", "....X.......X..."]),
    "moon_garden": dict(home=57, scale=HIRA, bpm=96, lead=flute, second=bell, beat=["o.......O.......", "......x.......x."]),
    "big_blot": dict(home=57, scale=HIRA, bpm=138, lead=string, second=flute, beat=["o.o.O.o.o.o.O.OO", "x.x.X.x.x.x.X.x.", "s.s.s.s.s.s.s.s."], order="AB"),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        x = piece(**how)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1",
                        "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}")
