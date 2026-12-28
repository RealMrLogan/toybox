"""Composes the music into app/src/main/assets/music. Needs numpy and ffmpeg.

Tunes for a hero with a mask on: a twangy guitar, a walking bass that's up to something, brass and an organ. Every place has its own riff,
colours and speed, and the hero's tune comes back in all of them.
"""
import pathlib, subprocess, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np

RATE = 32000
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/music"
rng = np.random.default_rng(3)

# Bars of eight quavers, in steps of a seven-note scale; "." lets the last note ring, "-" is a rest.
HERO = ["0 . 4 . 3 4 . 2", "0 . . 0 2 3 4 .", "5 . 4 . 7 . 5 4", "4 . . . - - 3 2", "0 . 4 . 3 4 . 7", "9 . 8 7 . 5 4 .", "5 . 4 2 3 . 1 .", "0 . . . - - - -"]
SNEAK = ["- 4 4 . 5 . 4 .", "2 . . . - - 1 2", "- 3 3 . 4 . 3 .", "1 . . . - - 0 1", "- 2 2 . 4 . 6 .", "7 . . 6 . 4 . .", "5 4 3 . 4 3 1 .", "0 . . . - - - -"]
SOAR = ["7 . . . 9 . 8 7", "8 . . . 4 . . .", "7 . . . 9 . 11 9", "8 . . . - . 7 8", "9 . . 8 7 . 5 .", "7 . . 5 4 . 2 .", "3 . 4 . 5 . 6 .", "7 . . . - - - -"]
TUNES = {"H": HERO, "S": SNEAK, "O": SOAR}
CHORDS = {"H": [0, 0, 3, 0, 0, 5, 4, 0], "S": [0, 0, 3, 3, 2, 5, 4, 0], "O": [0, 4, 5, 4, 3, 0, 1, 4]}
MINOR, DORIAN, MIXO, MAJOR, HARMONIC, LYDIAN = [0, 2, 3, 5, 7, 8, 10], [0, 2, 3, 5, 7, 9, 10], [0, 2, 4, 5, 7, 9, 10], [0, 2, 4, 5, 7, 9, 11], [0, 2, 3, 5, 7, 8, 11], [0, 2, 4, 6, 7, 9, 11]

def secs(s): return np.arange(int(RATE * s)) / RATE
def ends(x, a, r): a, r = max(1, int(RATE * a)), max(1, int(RATE * r)); x[:a] *= np.linspace(0, 1, a); x[-r:] *= np.linspace(1, 0, r); return x
def soft(x, n): return np.convolve(x, np.ones(n) / n, "same")
def twang(f, s):
    """A plucked steel string with the shaking arm of the guitar in it."""
    t = secs(s + .25); ph = 2 * np.pi * f * t + .035 * f / 6 * np.sin(2 * np.pi * 6 * t) * np.minimum(1, t * 4); x = sum(np.sin(ph * k) * np.abs(np.sin(k * .55)) / k ** .8 * np.exp(-t * (1.6 + k * .7)) for k in range(1, 14) if f * k < 12000)
    return ends(np.tanh(x * 1.3), .002, .12) * .62
def brass(f, s): t = secs(s + .05); ph = 2 * np.pi * f * t + .02 * np.sin(2 * np.pi * 5.5 * t); up = np.minimum(1, t * 22); return ends(sum(np.sin(ph * k) / k ** 1.05 * up ** (k * .35) for k in range(1, 13) if f * k < 11000), .012, .06) * .36
def organ(f, s): t = secs(s); return ends(sum(a * np.sin(2 * np.pi * f * k * t) for k, a in ((.5, .5), (1, 1), (1.5, .5), (2, .7), (3, .35), (4, .3))) * (1 + .12 * np.sin(2 * np.pi * 6.7 * t)), .008, .04) * .28
def whistle(f, s): t = secs(s + .06); v = np.minimum(1, t * 3) * .010; ph = 2 * np.pi * 2 * f * t + v * 2 * f / 5.5 * np.sin(2 * np.pi * 5.5 * t); return ends(np.sin(ph) + .08 * np.sin(2 * ph), .03, .07) * .42
def vibes(f, s): t = secs(max(.8, s)); return ends((np.sin(2 * np.pi * f * t) * np.exp(-2.4 * t) + .35 * np.sin(2 * np.pi * f * 3.98 * t) * np.exp(-8 * t)) * (1 + .3 * np.sin(2 * np.pi * 5 * t)), .002, .2) * .62
def bass(f, s): t = secs(s); return ends(np.tanh(1.6 * sum(np.sin(2 * np.pi * f * k * t) / k ** 1.3 * np.exp(-t * k * 1.1) for k in range(1, 9))), .004, .04) * .62
def hiss(s, lo, hi): n = int(RATE * s); f = np.fft.rfft(rng.standard_normal(n)); k = np.fft.rfftfreq(n, 1 / RATE); f[(k < lo) | (k > hi)] = 0; x = np.fft.irfft(f, n); return x / np.abs(x).max()
KIT = {
    "k": ends(np.sin(2 * np.pi * np.cumsum(46 + 110 * np.exp(-secs(.26) * 38)) / RATE) * np.exp(-11 * secs(.26)), .001, .05), "s": ends(hiss(.20, 900, 9000) * np.exp(-19 * secs(.20)) * .55 + np.sin(2 * np.pi * 185 * secs(.20)) * np.exp(-24 * secs(.20)) * .5, .001, .05),
    "h": ends(hiss(.05, 6500, 14000) * np.exp(-70 * secs(.05)), .001, .01) * .26, "o": ends(hiss(.22, 6000, 14000) * np.exp(-13 * secs(.22)), .001, .05) * .24, "t": ends(np.sin(2 * np.pi * np.cumsum(115 + 70 * np.exp(-secs(.24) * 25)) / RATE) * np.exp(-10 * secs(.24)), .001, .05) * .8,
    "c": ends(hiss(.12, 1200, 4500) * np.exp(-28 * secs(.12)), .001, .03) * .5, "b": ends(sum(np.sin(2 * np.pi * f * secs(.16)) for f in (562, 845)) * np.exp(-22 * secs(.16)), .001, .03) * .22, "r": ends(hiss(.09, 3000, 9000), .03, .05) * .2, "f": ends(hiss(.30, 2500, 8000), .22, .06) * .26,
}
def place(track, at, x, g): np.add.at(track, np.arange(int(at * RATE), int(at * RATE) + len(x)) % len(track), x * g)

def piece(home, scale, bpm, lead, second, riff, beat, order="HSOH", up=12, stabs="..x...x.", chord=organ, swing=0.0, second_up=None):
    """[riff] is the bass, in semitones over the root of each bar; [stabs] is where the chords fall."""
    q = 30 / bpm; bars = [(TUNES[p][i], CHORDS[p][i], p, i) for p in order for i in range(8)]; left, right, mid, wet = (np.zeros(int(round(len(bars) * 8 * q * RATE))) for _ in range(4))
    def pitch(step): return scale[step % 7] + 12 * (step // 7)
    def tone(semi, octave=0): return 440 * 2 ** ((home + octave + semi - 69) / 12)
    lean = lambda i: swing * q if i % 2 else 0
    for b, (tune, root, part, n) in enumerate(bars):
        at = b * 8 * q; voice, high = (lead, up) if part != "S" else (second, up if second_up is None else second_up); r = pitch(root) - (12 if root > 3 else 0); steps = tune.split()
        for i, s in enumerate(steps):
            if s in ".-": continue
            held = 1 + next((k for k, x in enumerate(steps[i + 1:]) if x != "."), 7 - i); x = voice(tone(pitch(int(s)), high), held * q * .94); w = at + i * q + lean(i) + rng.uniform(0, .004); place(left, w, x, .25); place(right, w + .008, x, .22); place(wet, w, x, .20)
            if part == "O": x = second(tone(pitch(int(s) - 2), high), held * q * .94); place(right, w, x, .10); place(left, w + .011, x, .05)
        for i, s in enumerate(riff.split()):
            if s != ".": held = 1 + next((k for k, x in enumerate(riff.split()[i + 1:]) if x != "."), 7 - i); place(mid, at + i * q + lean(i), bass(tone(r + int(s), -24), held * q * .9), .34)
        for i, s in enumerate(stabs):
            if s == "x":
                for k, tr in ((0, left), (2, right), (4, left), (6, right)): place(tr, at + i * 8 / len(stabs) * q + lean(i), chord(tone(pitch(root + k) - (12 if root > 3 else 0)), q * .8), .085)
        for line in beat:
            for i, h in enumerate(line):
                if h != "." and not (n == 7 and h in "kh" and i >= len(line) / 2): place(mid, at + i * 8 / len(line) * q + (lean(i) if len(line) == 8 else 0), KIT[h], .46)
        if n == 7: [place(mid, at + (4 + i * .5) * q, KIT["t" if i % 2 else "s"], .26 + .03 * i) for i in range(8)]  # a fill leads on to the next part
    for d, g in ((.029, .3), (.067, .24), (.113, .2), (.171, .15), (.241, .11), (.337, .08)): left += np.roll(wet, int(d * RATE)) * g; right += np.roll(wet, int(d * 1.21 * RATE)) * g
    x = np.stack([left + mid, right + mid]); return np.tanh(x / np.abs(x).max() * 1.9) * .58

MUSIC = {
    "home": dict(home=57, scale=DORIAN, bpm=112, lead=vibes, second=whistle, riff="0 . 7 . 10 . 7 5", beat=["k.....k.", "..c...c.", "hhhhhhhh"], order="SH", swing=.16, stabs="...x...."),
    "works": dict(home=57, scale=MINOR, bpm=138, lead=twang, second=brass, riff="0 0 3 0 5 0 6 7", beat=["k..kk...", "..s...s.", "h.h.h.h."], order="HSOH", second_up=0),
    "kitchen": dict(home=60, scale=MIXO, bpm=130, lead=brass, second=whistle, riff="0 . 4 . 7 . 9 7", beat=["k...k...", "..s...s.", "hhohhhoh", "....b..b"], order="HOSH", up=0, swing=.14),
    "laundry": dict(home=55, scale=DORIAN, bpm=126, lead=organ, second=twang, riff="0 . . 0 3 . 5 .", beat=["k.k...k...k.k...", "....s.......s...", "h.hrh.hrh.hrh.hr"], order="SHOH", chord=brass, stabs="....x..x"),
    "garden": dict(home=62, scale=LYDIAN, bpm=124, lead=whistle, second=vibes, riff="0 . 7 . 0 . 7 .", beat=["k.....k.", "..c...c.", "rrrrrrrr", "..b..b.."], order="OHSO", up=0, swing=.10, chord=vibes, stabs="x..x..x."),
    "press": dict(home=52, scale=HARMONIC, bpm=144, lead=twang, second=organ, riff="0 0 0 0 1 1 0 .", beat=["k.k.k.k.", "...s...s", "hhhhhhhh", "t.....t."], order="SHSO", stabs="x.....x.", chord=brass),
    "moon": dict(home=54, scale=DORIAN, bpm=118, lead=vibes, second=twang, riff="0 . . 7 . . 10 .", beat=["k..k..k.", "....s...", "..f...f."], order="OSHO", chord=organ, stabs="x......."),
    "boss": dict(home=52, scale=HARMONIC, bpm=160, lead=brass, second=twang, riff="0 0 1 0 0 3 1 0", beat=["k.kkk.kk", "..s...s.", "hhhhhhhh", "t..t..t."], order="HSHO", up=12, second_up=12, stabs="x..x..x."),
}

def make(name):
    x = piece(**MUSIC[name]); subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
    return f"{name}: {x.shape[1] / RATE:.0f} s, loudness {np.sqrt((x ** 2).mean()):.2f}, peak {np.abs(x).max():.2f}"

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    with ProcessPoolExecutor() as pool: print("\n".join(pool.map(make, sys.argv[1:] or MUSIC)))
