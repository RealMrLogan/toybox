"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A tiptoeing tune for marimba, plucked strings, a tuba and a kazoo. Each place turns it its own way, and the bosses have one to themselves.
"""
import pathlib, subprocess
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(11)

# Bars of eight half beats, in steps of a seven-note scale; "." lets the last note ring, "-" is a rest.
A = ["0 - 2 - 4 - 2 -", "5 . 4 - 2 - - -", "3 - 5 - 7 - 5 -", "4 . . . - - 4 5", "7 - 6 - 5 - 4 -", "5 - 4 - 2 - 0 -", "1 - 3 - 2 - 1 -", "0 . . - 0 - - -"]
B = ["4 . 4 5 6 - 4 -", "7 . . - 6 - 5 -", "3 . 3 4 5 - 3 -", "6 . . - 5 - 4 -", "4 . 4 5 6 - 8 -", "9 . 8 - 7 - 5 -", "6 - 4 - 3 - 1 -", "0 - 4 - 7 . - -"]
C = ["7 . . . 9 . 7 .", "8 . . . 6 . . .", "5 . . . 7 . 5 .", "4 . . . . . - -", "5 . . . 7 . 5 .", "6 . . . 4 . . .", "3 . 2 . 1 . 3 .", "0 . . . . . - -"]
CHORDS = {"A": [0, 0, 3, 4, 5, 0, 4, 0], "B": [0, 0, 3, 4, 0, 5, 4, 0], "C": [0, 4, 5, 0, 3, 4, 1, 0]}
PARTS = {"A": A, "B": B, "C": C}
MAJOR, MINOR, DORIAN, LYDIAN, HARMONIC = [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 6, 7, 9, 11], [0, 2, 3, 5, 7, 8, 11]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def marimba(f, s): t = secs(.7); return ends((np.sin(2 * np.pi * f * t) * np.exp(-6 * t) + .3 * np.sin(2 * np.pi * f * 3.95 * t) * np.exp(-22 * t) + .08 * np.sin(2 * np.pi * f * 9.2 * t) * np.exp(-50 * t)), .002, .1)
def pluck(f, s): t = secs(.45); return ends(sum(1 / k ** 1.3 * np.sin(2 * np.pi * f * k * t) * np.exp(-(7 + 2.5 * k) * t) for k in range(1, 7)), .003, .08)
def kazoo(f, s):
    t = secs(s * .94); p = 2 * np.pi * f * t + .22 * np.sin(2 * np.pi * 5.4 * t) * np.minimum(1, t * 4); return ends(np.tanh(1.6 * np.sin(p) + .5 * np.sin(2 * p) + .35 * np.sin(3 * p)) * .42, .03, .05)
def whistle(f, s): t = secs(s * .96); p = 2 * np.pi * f * t + .16 * np.sin(2 * np.pi * 5 * t); return ends(np.sin(p) + .05 * np.sin(2 * p), .05, .07) * .6
def tuba(f, s): t = secs(min(s, .34)); return ends(sum(1 / k ** 1.5 * np.sin(2 * np.pi * f * k * t) for k in range(1, 6)) * np.exp(-3 * t), .02, .08)
def shaker(): x = np.diff(rng.standard_normal(int(RATE * .05) + 1)); return ends(x * np.exp(-60 * secs(.05)), .004, .01) * .12
def wood(f): t = secs(.07); return ends(np.sin(2 * np.pi * f * t) * np.exp(-55 * t), .001, .01) * .4
def drum(): t = secs(.22); return ends(np.sin(2 * np.pi * (52 * t + 3.2 * (1 - np.exp(-26 * t)))) * np.exp(-13 * t), .002, .03)
def clap(): x = rng.standard_normal(int(RATE * .1)); return ends(np.convolve(x, np.ones(4) / 4, "same") * np.exp(-34 * secs(.1)), .002, .01) * .4
KIT = {"s": shaker(), "t": wood(1150), "T": wood(820), "o": drum(), "x": clap()}

def place(track, at, x, level): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * level)

def piece(home, scale, bpm, lead, second, under, beat, order=("A", "B", "A", "C"), swing=.12, up=12):
    half = 30 / bpm; bars = [(PARTS[p][i], CHORDS[p][i], p) for p in order for i in range(8)]
    left, right, mid = (np.zeros(int(round(len(bars) * 8 * half * RATE))) for _ in range(3))
    def note(step, octave=0): return 440 * 2 ** ((home + octave + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    def when(i): return (i + (swing if i % 2 else 0)) * half
    for b, (line, root, part) in enumerate(bars):
        steps = line.split(); voice = lead if part == "A" else second; at = b * 8 * half
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 7 - i); x = voice(note(int(s), up), held * half); place(left, at + when(i), x, .30); place(right, at + when(i) + .007, x, .24)
        root = root - 7 if root > 3 else root
        for i in (0, 4): place(mid, at + when(i), tuba(note(root + (4 if i else 0) - (7 if i else 0), -12), half * 2), .30)
        for i in (2, 6):
            for k in (0, 2, 4): x = under(note(root + 7 + k), half); place(left, at + when(i), x, .06); place(right, at + when(i), x, .10)
        for line_ in beat:
            for i, hit in enumerate(line_):
                if hit != ".": place(mid, at + when(i * 8 / len(line_)) if len(line_) == 8 else at + i * 8 * half / len(line_), KIT[hit], .5)
    for d, g in ((.031, .16), (.067, .10), (.109, .06)): left += np.roll(right, int(d * RATE)) * g; right += np.roll(left, int(d * 1.2 * RATE)) * g
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.abs(x).max() * 1.7) * .6

MUSIC = {
    "home": dict(home=60, scale=MAJOR, bpm=108, lead=marimba, second=whistle, under=pluck, beat=["o...o...", "..s...s."], order=("A", "C")),
    "garden": dict(home=60, scale=MAJOR, bpm=116, lead=marimba, second=whistle, under=pluck, beat=["o...o...", "s.s.s.s.", "..t...t."]),
    "rockpools": dict(home=62, scale=LYDIAN, bpm=112, lead=whistle, second=marimba, under=pluck, beat=["o..o..o.", "s.sss.ss"], swing=.05),
    "kiln": dict(home=57, scale=DORIAN, bpm=126, lead=kazoo, second=marimba, under=marimba, beat=["o.o.o.o.", "..x...x.", "t..t..t."], up=0),
    "attic": dict(home=57, scale=HARMONIC, bpm=98, lead=marimba, second=kazoo, under=pluck, beat=["t...T...", "......s."], swing=.18),
    "wheel": dict(home=64, scale=MAJOR, bpm=132, lead=pluck, second=kazoo, under=marimba, beat=["o...o...", "..x...x.", "ssssssss"], up=0),
    "boss": dict(home=50, scale=HARMONIC, bpm=144, lead=kazoo, second=kazoo, under=marimba, beat=["o.oo.o.o", "..x...x.", "tTtTtTtT"], order=("A", "B")),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        x = piece(**how)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}")
