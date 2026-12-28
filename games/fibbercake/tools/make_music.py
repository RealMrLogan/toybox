"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

A café band: accordion, clarinet, plucked strings, glockenspiel, a whistler, a tuba, and somebody with spoons.
A tune is written in bars; a bar has [beats] beats of two quavers. "c5" is a note, "." lets it ring, "-" is a rest. Chords are given for each bar.
"""
import pathlib, subprocess
from band import *
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
NAMES = {n: i for i, n in enumerate("c c# d d# e f f# g g# a a# b".split())}
def pitch(n): return NAMES[n[:-1]] + 12 * (int(n[-1]) + 1)
CHORDS = {"": (0, 4, 7), "m": (0, 3, 7), "7": (0, 4, 10), "m7": (0, 3, 10), "6": (0, 4, 9)}
def chord(c): r = c[:2] if len(c) > 1 and c[1] == "#" else c[:1]; return NAMES[r.lower()], CHORDS[c[len(r):]]

def piece(bpm, beats, voices, tunes, chords, order, feel, swing=.0, second=None):
    q = 30 / bpm; steps = beats * 2; bars = [(p, i) for p in order for i in range(len(tunes[p]))]; n = int(round(len(bars) * steps * q * RATE)); left, right, mid = np.zeros(n), np.zeros(n), np.zeros(n)
    def place(track, at, x, g): np.add.at(track, (np.arange(len(x)) + int(at * RATE)) % n, x * g)
    for b, (p, i) in enumerate(bars):
        at = b * steps * q; root, kind = chord(chords[p][i]); line = tunes[p][i].split(); assert len(line) == steps, (p, i, line); v = voices[p]
        for k, s in enumerate(line):
            if s in ".-": continue
            held = 1 + next((j for j, x in enumerate(line[k + 1:]) if x != "."), steps - 1 - k); w = at + (k + (swing if k % 2 else 0)) * q + rng.uniform(0, .006); x = v(freq(pitch(s)), held * q * .9); place(left, w, x, .34); place(right, w + .009, x, .28)
            if second and p == "B" and k % 4 == 0: place(right, w + q, bells(freq(pitch(s) + 12), q), .13)
        base = 36 + root if root < 8 else 24 + root
        for k, what in enumerate(feel):
            w = at + (k * steps / len(feel) + (swing if len(feel) == steps and k % 2 else 0)) * q
            if what in "Bb": place(mid, w, tuba(freq(base + (7 if what == "b" else 0)), q * 1.6), .42); place(mid, w, thump(), .16)
            if what in "Cc": [place((left, right, left)[j], w + j * .008, pluck(freq(60 + (root + t) % 12), q), .13 if what == "C" else .09) for j, t in enumerate(kind)]; place(right, w, snap() if what == "C" else brush(), .25)
            if what == "s": place(left, w, spoon(), .22)
            place(right, w, brush(), .22)
    for d, g in ((.031, .16), (.067, .12), (.113, .09), (.19, .05)): left += np.roll(right, int(d * RATE)) * g; right += np.roll(left, int(d * 1.17 * RATE)) * g * .9
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.quantile(np.abs(x), .998) * 1.05) * .62

MUSIC = {
    # A waltz for the first screen.
    "home": dict(bpm=150, beats=3, voices={"A": accordion, "B": clarinet, "C": accordion}, feel="BCC", order="ABAC", second=True, tunes={
        "A": ["e5 . g5 . c6 .", "b5 . . a5 g5 .", "f5 . a5 . d6 .", "c6 . . b5 a5 .", "g5 . e5 . g5 .", "f5 . d5 . b4 .", "c5 . e5 . d5 .", "g5 . . . - -"],
        "B": ["a5 . . . e5 .", "c6 . b5 . a5 .", "g5 . . . d5 .", "b5 . a5 . g5 .", "f5 . . e5 f5 .", "a5 . g5 . f5 .", "e5 . d5 . e5 .", "d5 . . . - -"],
        "C": ["e5 . g5 . c6 .", "b5 . . a5 g5 .", "f5 . a5 . d6 .", "c6 . . b5 a5 .", "g5 . c6 . e6 .", "d6 . b5 . g5 .", "c6 . . . g5 .", "c6 . . . - -"]},
        chords={"A": ["C", "C6", "Dm", "F", "C", "G7", "C", "G7"], "B": ["Am", "Am", "G", "G", "Dm", "Dm", "C", "G7"], "C": ["C", "C6", "Dm", "F", "C", "G7", "C", "C"]}),
    # Busy hands: a bouncing two-step.
    "bake": dict(bpm=112, beats=4, voices={"A": pluck, "B": whistle}, feel="BsCsbsCs", order="AABA", swing=.24, second=True, tunes={
        "A": ["d5 . f#5 a5 . f#5 d5 .", "e5 . g5 b5 . g5 e5 .", "f#5 . a5 d6 . a5 f#5 .", "e5 f#5 e5 d5 c#5 . a4 .", "d5 . f#5 a5 . f#5 d5 .", "e5 . g5 b5 . a5 g5 .", "f#5 . d5 e5 . c#5 a4 .", "d5 . . . - . - ."],
        "B": ["b5 . . a5 g5 . a5 .", "b5 . d6 . b5 . . .", "a5 . . g5 f#5 . g5 .", "a5 . f#5 . d5 . . .", "g5 . . f#5 e5 . f#5 .", "g5 . b5 . g5 . . .", "a5 . b5 . c#6 . e6 .", "a5 . . . - . - ."]},
        chords={"A": ["D", "Em", "D", "A7", "D", "Em", "A7", "D"], "B": ["G", "G", "D", "D", "Em", "Em", "A7", "A7"]}),
    # An unhurried walk with a clarinet, for the tables where it pays to think.
    "stroll": dict(bpm=92, beats=4, voices={"A": clarinet, "B": bells}, feel="B.C.b.C.", order="ABAB", swing=.28, tunes={
        "A": ["g4 . a#4 . d5 . c5 a#4", "c5 . . a#4 g4 . . .", "g4 . a#4 . d5 . f5 .", "d5 . . . . . - .", "d#5 . d5 . c5 . a#4 .", "d5 . c5 . a#4 . g4 .", "a4 . a#4 . c5 . a4 .", "g4 . . . . . - ."],
        "B": ["a#5 . . g5 d5 . g5 .", "a5 . . f5 c5 . . .", "g5 . . d#5 a#4 . d#5 .", "f5 . . . . . - .", "a#5 . . g5 d5 . g5 .", "a5 . a#5 . c6 . . .", "a#5 . a5 . g5 . f#5 .", "g5 . . . . . - ."]},
        chords={"A": ["Gm", "Cm", "Gm", "D7", "D#", "Gm", "D7", "Gm"], "B": ["Gm", "F", "D#", "A#", "Gm", "F", "D7", "Gm"]}),
    # The Late Rush: a galop.
    "rush": dict(bpm=168, beats=4, voices={"A": accordion, "B": pluck}, feel="BCbCBCbC", order="AABA", second=True, tunes={
        "A": ["a5 g#5 a5 . e5 . c5 .", "d5 e5 f5 . e5 . . .", "g#4 b4 d5 . c5 . b4 .", "a4 . c5 . e5 . . .", "a5 g#5 a5 . c6 . a5 .", "g5 f#5 g5 . e5 . . .", "f5 . e5 . d5 . b4 .", "a4 . a4 . a4 . - ."],
        "B": ["c6 . g5 . e5 . g5 .", "c6 b5 c6 d6 c6 . . .", "b5 . g5 . d5 . g5 .", "b5 a5 b5 c6 b5 . . .", "a5 . f5 . c5 . f5 .", "a5 g5 a5 b5 a5 . . .", "g#5 . b5 . d6 . b5 .", "e5 . . . e5 . - ."]},
        chords={"A": ["Am", "Dm", "E7", "Am", "Am", "C", "E7", "Am"], "B": ["C", "C", "G", "G", "F", "F", "E7", "E7"]}),
}
if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        x = piece(**how); subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "3", str(OUT / f"{name}.ogg")], input=(x.T * 32767).astype("<i2").tobytes(), check=True); print(f"{name}: {x.shape[1] / RATE:.0f} s")
