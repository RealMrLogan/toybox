"""Composes the tune of the first screen into app/src/main/assets/music. Needs numpy, scipy and ffmpeg.

A slow waltz of our own for guitar, harp and musical box, with birds in the trees.
"""
import pathlib, subprocess, sys
import numpy as np
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from make_sounds import warble
from make_voices import RATE, note

OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
BEAT = 60 / 112
# Bars of three beats: (step in F major, beats). Rests are None.
A = "C5:1 A4:1 C5:1 | F5:2 E5:1 | D5:1 Bb4:1 D5:1 | C5:3 | Bb4:1 G4:1 Bb4:1 | D5:2 C5:1 | A4:1 G4:1 A4:1 | C5:3"
A2 = "C5:1 A4:1 C5:1 | F5:2 G5:1 | A5:1 G5:1 F5:1 | D5:3 | Bb4:1 D5:1 F5:1 | E5:2 C5:1 | F5:3 | F5:2 R:1"
B = "A5:1.5 G5:.5 F5:1 | E5:1 F5:1 G5:1 | F5:1.5 E5:.5 D5:1 | A4:3 | Bb4:1 C5:1 D5:1 | F5:1 E5:1 D5:1 | C5:1 E5:1 D5:1 | C5:3"
CH = {"A": "F F Bb F Gm Bb F C", "A2": "F Dm F Bb Gm C F F", "B": "Dm C Bb F Gm Dm G C"}
NAMES = dict(C=0, D=2, E=4, F=5, G=7, A=9, B=11)
def pitch(n): return 12 * (int(n[-1]) + 1) + NAMES[n[0]] - (1 if "b" in n else 0)
def chord(c): r = NAMES[c[0]] - (1 if "b" in c else 0); m = 3 if c.endswith("m") else 4; return r, r + m, r + 7

def compose():
    order = ["A", "A2", "B", "A2"]; parts = {"A": A, "A2": A2, "B": B}; bars = sum(len(parts[o].split("|")) for o in order); n = int(bars * 3 * BEAT * RATE); L, R = np.zeros(n), np.zeros(n)
    def put(at, x, g, pan=.5): i = np.arange(int(at * RATE), int(at * RATE) + len(x)) % n; np.add.at(L, i, x * g * np.cos(pan * np.pi / 2)); np.add.at(R, i, x * g * np.sin(pan * np.pi / 2))
    b = 0
    for k, o in enumerate(order):
        for tune, c in zip(parts[o].split("|"), CH[o].split()):
            at = b * 3 * BEAT; q = 0; r, t, f = chord(c); root = 36 + r if r >= 4 else 48 + r
            for w in tune.split():
                name, beats = w.split(":")
                if name != "R":
                    p = pitch(name); put(at + q * BEAT, note("lemon" if o == "B" else "poppy", p + (0 if o != "B" else 0)), .62, .42)
                    if k in (1, 3): put(at + q * BEAT + .012, note("lemon", min(91, p + 12)), .20, .7)
                q += float(beats)
            put(at, note("tide", root), .60, .5)
            for i, p in enumerate((48 + r, 48 + t, 48 + f, 60 + r, 48 + f, 48 + t)): put(at + i * BEAT / 2 + (.004 if i % 2 else 0), note("tide", p if p < 74 else p - 12), .17 if i else .1, .25 + .5 * (i % 2))
            if b % 2 == 0: put(at, note("plum", 60 + t), .08, .8); put(at, note("plum", 60 + f), .08, .2)
            b += 1
    for i, at in enumerate((3.4, 9.8, 14.1, 20.6, 27.3, 33.9, 41.2, 47.7)): put(at, warble(30 + i, 1 + .1 * (i % 3)), .035, (i * .37) % 1)
    for d, g in ((.083, .2), (.151, .14), (.247, .09)): L[:], R[:] = L + np.roll(R, int(d * RATE)) * g, R + np.roll(L, int(d * 1.1 * RATE)) * g
    x = np.stack([L, R]); return np.tanh(x / np.abs(x).max() * 2.6) * .62

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True); x = compose()
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "2", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / "home.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
    print(f"home: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}")
