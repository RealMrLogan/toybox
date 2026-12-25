"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A lullaby in three, for musical box, glass harmonica and soft bass. Each place turns the same tune its own way.
"""
import pathlib, subprocess
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(8)

# Bars of six half beats, in steps of a seven-note scale; "." lets the last note ring, "-" is a rest.
A = ["4 . . 5 4 2", "7 . . . 6 .", "5 . . 6 5 3", "4 . . . - -", "2 . . 3 4 6", "5 . 4 . 2 .", "3 . 1 . 6 .", "4 . . . - -"]
A2 = ["4 . . 5 4 2", "7 . . . 9 .", "8 . 7 . 5 .", "6 . . . - -", "5 . . 4 3 5", "4 . 2 . 0 .", "1 . 3 . 6 .", "7 . . . . ."]
B = ["9 . . 8 7 .", "8 . . 7 5 .", "7 . . 6 4 .", "5 . . . 6 7", "9 . . 11 9 .", "8 . 7 . 5 .", "6 . 5 . 3 .", "4 . . . - -"]
CHORDS = {"A": [0, 4, 3, 0, 5, 0, 1, 4], "A2": [0, 5, 3, 4, 1, 0, 4, 0], "B": [5, 3, 0, 3, 5, 3, 1, 4]}
PARTS = {"A": A, "A2": A2, "B": B}
MAJOR, MINOR, DORIAN, LYDIAN = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def box(f, s): t = secs(max(1.5, s)); return ends(sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-d * t) for k, a, d in ((1, 1, 2.6), (2, .22, 4), (3.01, .3, 6), (5.4, .1, 11), (8.2, .05, 18)) if f * k < 14000), .002, .25)
def harp(f, s): t = secs(max(1.2, s)); return ends(sum(1 / k ** 1.7 * np.sin(2 * np.pi * f * k * t) * np.exp(-(1.8 + k) * t) for k in range(1, 6)), .004, .2)
def rim(f, s):
    """A glass harmonica: slow to speak, trembling a little."""
    t = secs(s + .35); v = np.minimum(1, t * 2) * .006 * f / 5
    ph = 2 * np.pi * f * t + v * np.sin(2 * np.pi * 4.6 * t)
    return ends((np.sin(ph) + .12 * np.sin(2 * ph) + .05 * np.sin(3 * ph)) * .6, .13, .33)
def bass(f, s): t = secs(s); return ends((np.sin(2 * np.pi * f * t) + .35 * np.sin(4 * np.pi * f * t)) * np.exp(-1.3 * t), .012, .12)
def tick(f): t = secs(.05); return ends(np.sin(2 * np.pi * f * t) * np.exp(-90 * t), .001, .01)
def shh(s=.12): x = np.diff(rng.standard_normal(int(RATE * s) + 1)); return ends(x * np.exp(-30 * secs(s)), .004, .02) * .12
KIT = {"t": tick(2100) * .30, "T": tick(1500) * .34, "s": shh(), "o": bass(65, .4) * .7}

def place(track, at, x, level): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * level)

def piece(home, scale, bpm, lead, second, under, beat=(), order=("A", "A2", "B", "A2"), up=12, pad=.05):
    half = 30 / bpm; bars = [(PARTS[p][i], CHORDS[p][i], p) for p in order for i in range(8)]
    left, right, mid = (np.zeros(int(round(len(bars) * 6 * half * RATE))) for _ in range(3))
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    for b, (tune, root, part) in enumerate(bars):
        steps = tune.split(); voice = second if part == "B" else lead; at = b * 6 * half
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 5 - i)
            x = voice(note(int(s), up), held * half); place(left, at + i * half, x, .25); place(right, at + i * half + .006, x, .20)
        root = root - 7 if root > 3 else root
        for i, k in enumerate((0, 4, 7, 9, 7, 4)): # the box turning underneath
            if i or under is not box: x = under(note(root + k), half * 2); g = .10 if i % 2 else .13; place(left, at + i * half, x, g * .7); place(right, at + i * half, x, g * 1.2)
        place(mid, at, bass(note(root, -12), half * 5), .30)
        for k in (0, 2, 4): x = rim(note(root + k), half * 6); place(left, at, x, pad); place(right, at + .02, x, pad)
        for line in beat:
            for i, hit in enumerate(line):
                if hit != ".": place(mid, at + i * 6 * half / len(line), KIT[hit], .5)
    for d, g in ((.061, .26), (.113, .2), (.187, .15), (.291, .11), (.41, .07)): left += np.roll(right, int(d * RATE)) * g; right += np.roll(left, int(d * 1.13 * RATE)) * g * .9
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.abs(x).max() * 1.5) * .6

MUSIC = {
    "home": dict(home=62, scale=MAJOR, bpm=84, lead=box, second=rim, under=harp, order=("A", "A2")),
    "rooftops": dict(home=60, scale=MAJOR, bpm=104, lead=box, second=rim, under=harp, beat=["o.....", "..t.t."]),
    "pond": dict(home=64, scale=LYDIAN, bpm=92, lead=rim, second=box, under=box, beat=["..s..."]),
    "tower": dict(home=57, scale=DORIAN, bpm=120, lead=harp, second=box, under=harp, beat=["t.T.t.T.t.T.", "o..o.."]),
    "lagoon": dict(home=58, scale=LYDIAN, bpm=80, lead=rim, second=rim, under=harp, order=("A", "B", "A2"), pad=.08),
    "harbour": dict(home=65, scale=MAJOR, bpm=98, lead=harp, second=box, under=box, beat=["s.....s..s..", "o....."], up=0),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        x = piece(**how)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}")
