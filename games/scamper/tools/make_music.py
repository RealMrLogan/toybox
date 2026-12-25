"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

One tune, played eight ways: each place has its own scale, speed, instruments and beat.
"""
import pathlib, subprocess
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"

# The tune, in steps of the scale from the home note. One character pair per half beat, "." holds.
TUNE_A = ["4 . 2 4 . 5 4 .", "6 . 4 6 . 8 6 .", "7 . 5 7 9 . 7 .", "5 . 3 5 . 4 3 .",
          "4 . 2 4 . 5 4 2", "1 . 4 6 . 4 1 .", "3 . 5 7 . 5 3 5", "4 . . 4 6 . 8 ."]
CHORDS_A = [0, 4, 5, 3, 0, 4, 3, 4]
TUNE_B = ["9 . . 7 . . 5 .", "7 . . 5 . . 3 .", "4 . 2 . 4 . 7 .", "6 . . . 4 . 6 .",
          "9 . . 7 . 9 . 10", "10 . 9 . 7 . 5 .", "8 . 6 . 4 . 6 .", "4 . . . 6 . 8 ."]
CHORDS_B = [5, 3, 0, 4, 5, 3, 4, 4]

MAJOR, LYDIAN, MIXOLYDIAN = [0, 2, 4, 5, 7, 9, 11], [0, 2, 4, 6, 7, 9, 11], [0, 2, 4, 5, 7, 9, 10]
MINOR, DORIAN = [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10]

rng = np.random.default_rng(7)
def seconds(s): return np.arange(int(RATE * s)) / RATE
def pitch(f, s, wobble=0.0, rate=5.5):
    t = seconds(s)
    return 2 * np.pi * f * t + wobble * np.sin(2 * np.pi * rate * t) * np.minimum(1, t * 4)
def ends(x, attack, release):
    a, r = max(1, int(RATE * attack)), max(1, int(RATE * release))
    x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r)
    return x

# Instruments: (frequency, seconds) -> samples.
def marimba(f, s):
    t = seconds(max(s, 0.5)); return ends(np.sin(2*np.pi*f*t) * np.exp(-5*t) + 0.3*np.sin(8*np.pi*f*t) * np.exp(-18*t), 0.003, 0.05)
def steel(f, s):
    t = seconds(max(s, 0.6)); return ends(sum(a * np.sin(2*np.pi*f*k*t) * np.exp(-d*t) for k, a, d in ((1, 1, 4), (2, .5, 6), (3.01, .25, 9))), 0.004, 0.08)
def flute(f, s):
    p = pitch(f, s, 0.12); return ends(np.sin(p) + 0.18*np.sin(2*p) + 0.06*np.sin(3*p), 0.05, 0.07)
def pluck(f, s):
    t = seconds(max(s, 0.5)); return ends(sum(np.sin(2*np.pi*f*k*t) / k * np.exp(-(3 + 2.2*k)*t) for k in range(1, 8)), 0.002, 0.05)
def bells(f, s):
    t = seconds(max(s, 1.2)); return ends(sum(a * np.sin(2*np.pi*f*k*t) * np.exp(-d*t) for k, a, d in ((1, 1, 2.6), (2.76, .35, 5), (5.4, .12, 9))), 0.002, 0.2)
def pad(f, s):
    return ends(sum(np.sin(pitch(f * k, s, 0.2, r)) * a for k, a, r in ((1, 1, .7), (1.004, .8, .5), (2, .25, .9))), min(0.4, s / 3), min(0.4, s / 3))
def bass(f, s):
    t = seconds(s); return ends((np.sin(2*np.pi*f*t) + 0.35*np.sin(4*np.pi*f*t) + 0.12*np.sin(6*np.pi*f*t)) * np.exp(-2.2*t), 0.006, 0.04)

def hiss(s, decay, low):
    x = rng.standard_normal(int(RATE * s)); y = np.convolve(x, np.ones(low) / low, "same")
    return ends((x - y if low > 1 else x) * np.exp(-decay * seconds(s)), 0.002, 0.01)
def drum(top, bottom, s, decay):
    t = seconds(s); return ends(np.sin(2*np.pi*np.cumsum(bottom + (top - bottom)*np.exp(-30*t)) / RATE) * np.exp(-decay*t), 0.002, 0.02)
KIT = {
    "k": drum(150, 52, 0.28, 11) * 0.9,
    "t": drum(260, 170, 0.2, 14) * 0.5,
    "T": drum(180, 110, 0.26, 11) * 0.6,
    "s": hiss(0.09, 45, 4) * 0.16,
    "c": hiss(0.13, 30, 3) * 0.3,
    "w": ends(np.sin(2*np.pi*1150*seconds(0.06)) * np.exp(-60*seconds(0.06)), 0.001, 0.01) * 0.35,
    "j": (hiss(0.12, 28, 2) * 0.5 + sum(np.sin(2*np.pi*f*seconds(0.12)) for f in (5300, 6900, 8100)) * np.exp(-30*seconds(0.12)) * 0.12) * 0.3,
}

def place(track, at, x, level):
    """Adds x, wrapping round the end, so the piece loops without a seam."""
    i = np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track)
    np.add.at(track, i, x * level)

def piece(home, scale, bpm, lead, chords, beat, second=None, busy=True, swing=0.0, level=0.24):
    half = 30 / bpm
    bars = [*zip(TUNE_A, CHORDS_A)] * 2 + [*zip(TUNE_B, CHORDS_B)]
    length = int(round(len(bars) * 8 * half * RATE))
    left, right, dry = np.zeros(length), np.zeros(length), np.zeros(length)
    def note(step, up=0): return 440 * 2 ** ((home + up + scale[step % 7] + 12 * (step // 7) - 69) / 12)
    def when(bar, i): return (bar * 8 + i + (swing if i % 2 else 0)) * half
    for b, (tune, root) in enumerate(bars):
        steps = tune.split()
        for i, s in enumerate(steps):
            if s == ".": continue
            held = 1 + next((k for k, n in enumerate(steps[i + 1:]) if n != "."), 7 - i)
            voice = second if second and 8 <= b < 16 else lead
            x = voice(note(int(s), 12), held * half * 0.95)
            place(left, when(b, i), x, level * 0.9); place(right, when(b, i), x, level * 0.7)
        # Chords: broken over the bar, or held.
        for i in (range(8) if busy else range(0, 8, 8)):
            tones = [root, root + 2, root + 4]
            if busy:
                x = chords(note(tones[(0, 1, 2, 1, 0, 2, 1, 2)[i]]), half * 1.2); place(left, when(b, i), x, 0.07); place(right, when(b, i), x, 0.13)
            else:
                for k, s in enumerate(tones):
                    x = chords(note(s), 8 * half); place(left, when(b, 0), x, 0.05 + 0.02 * k); place(right, when(b, 0), x, 0.09 - 0.02 * k)
        for i, s, long in ((0, root, 2.6), (3, root, 0.9), (4, root + 4 if root < 3 else root - 3, 1.8), (6, root, 1.6)):
            place(dry, when(b, i), bass(note(s, -12), long * half), 0.3)
        for n, line in enumerate(beat):
            if b == 0 and n > 1: continue # a little air as it comes round
            for i, hit in enumerate(line):
                if hit != ".": place(dry, (b * 8 + i / 2 + (swing if i % 4 == 2 else 0)) * half, KIT[hit], 0.55)
    # A small room: a few soft echoes, wider on one side than the other.
    for t, g in ((0.031, 0.22), (0.067, 0.16), (0.113, 0.11), (0.171, 0.07)):
        left += np.roll(left, int(t * RATE)) * g; right += np.roll(right, int(t * 1.19 * RATE)) * g
    x = np.stack([left + dry, right + dry])
    return np.tanh(x / np.abs(x).max() * 1.5) * 0.62

MUSIC = {
    "home":   dict(home=60, scale=MAJOR, bpm=104, lead=marimba, second=flute, chords=pluck, beat=["k.......k.......", "..s...s...s...s."], swing=0.12),
    "jungle": dict(home=60, scale=MAJOR, bpm=122, lead=marimba, second=flute, chords=marimba, beat=["k.....k.k.......", "s.s.s.s.s.s.s.s.", "....T..t....T.tt"]),
    "river":  dict(home=65, scale=MAJOR, bpm=112, lead=steel, second=flute, chords=pluck, beat=["k...k...k...k...", "..s...s...s...s.", "....w.......w..w"], swing=0.1),
    "ruins":  dict(home=62, scale=DORIAN, bpm=118, lead=flute, second=pluck, chords=pluck, beat=["k.....T.k...T...", "..s...s...s...s.", "t..t..t...t.t..."]),
    "canyon": dict(home=57, scale=MIXOLYDIAN, bpm=130, lead=pluck, second=steel, chords=pluck, beat=["k..k....k..k....", "....c.......c...", "w.w.w.w.w.w.w.w."]),
    "caves":  dict(home=57, scale=MINOR, bpm=116, lead=bells, second=marimba, chords=pad, busy=False, beat=["k.......k.k.....", "....s.......s...", "..w.....w....w.."], level=0.2),
    "peaks":  dict(home=62, scale=MAJOR, bpm=132, lead=bells, second=flute, chords=marimba, beat=["k...k...k...k...", "j.j.j.j.j.j.j.j.", "....c.......c..."], swing=0.14, level=0.2),
    "isles":  dict(home=60, scale=LYDIAN, bpm=126, lead=flute, second=bells, chords=pad, busy=False, beat=["k.....k...k.....", "..s.s.s...s.s.s.", "....c.......c..t"]),
}

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, how in MUSIC.items():
        x = piece(**how)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-",
                        "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")],
                       input=x.T.astype("<f4").tobytes(), check=True)
        print(f"{name}: {x.shape[1] / RATE:.1f} s")
