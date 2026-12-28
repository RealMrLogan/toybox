"""Composes the songs from their courses, so that every tap lands on a note. Writes app/src/main/assets/music.

    python tools/make_music.py [song ...]

Reads assets/songs/<song>.txt. The lead plays a note at every hop, bell and flip and fills in the rest; the band follows the chords and
grows from part to part. Needs numpy, scipy and ffmpeg.
"""
import pathlib, subprocess, sys, zlib
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from scipy import signal
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from band import RATE, hit, noise, high, play

ROOT = pathlib.Path(__file__).resolve().parent.parent
SONGS = ROOT / "app/src/main/assets/songs"; OUT = ROOT / "app/src/main/assets/music"
STYLES = ["swing", "bossa", "blues", "mambo", "space", "bebop"]
ORDER = "square-one uptown-hop corner-cut sand-samba coconut-clave high-tide blue-corner midnight-spin last-train hot-pepper cha-cha-chute merry-go-bang moon-base orbit comet-tail paper-chase hot-type jitterbox".split()
TAIL = 4 # beats after the end

# How long each riff is and when it is tapped, as in play/Chart.kt.
LONG = {",": .5, "D": 2, "P": 2, "Q": 2, "o": 2, "F": 2, "n": 2, "=": 2, "O": 3, "N": 3}
TAPS = {**{c: [0] for c in "^MmbuU_/|=PQF"}, "o": [0, .75], "O": [0, .75, 1.5]}

LEADS = dict(swing=("clarinet", "trumpet", "vibes"), bossa=("flute", "guitar", "sax"), blues=("sax", "mute", "organ"), mambo=("trumpet", "flute", "trumpet"), space=("vibes", "theremin", "bell"), bebop=("trumpet", "sax", "clarinet"))
STEPS = {"": (0, 4, 7), "6": (0, 4, 7, 9), "7": (0, 4, 7, 10), "9": (0, 4, 10, 14), "13": (0, 4, 10, 21), "maj7": (0, 4, 7, 11), "m": (0, 3, 7), "m6": (0, 3, 7, 9), "m7": (0, 3, 7, 10), "m9": (0, 3, 10, 14), "dim": (0, 3, 6, 9)}
SCALES = {"maj7": (0, 2, 4, 6, 7, 9, 11), "6": (0, 2, 4, 7, 9), "": (0, 2, 4, 5, 7, 9, 11), "7": (0, 2, 4, 5, 7, 9, 10), "9": (0, 2, 4, 6, 7, 9, 10), "13": (0, 2, 4, 6, 7, 9, 10), "m": (0, 2, 3, 5, 7, 8, 11), "m6": (0, 2, 3, 5, 7, 9, 11), "m7": (0, 2, 3, 5, 7, 9, 10), "m9": (0, 2, 3, 5, 7, 9, 10), "dim": (0, 2, 3, 5, 6, 8, 9, 11)}
NAMES = dict(C=0, D=2, E=4, F=5, G=7, A=9, B=11)

def chord(name):
    r = NAMES[name[0]]; k = name[1:]
    if k[:1] in "b#" and k: r += -1 if k[0] == "b" else 1; k = k[1:]
    return r % 12, k

def taps(mode, riffs):
    t = 0; out = []
    for c in riffs.replace(" ", ""):
        if mode in ("fly", "flap", "zig"):
            if c == "*": continue
            n = 1 if mode == "zig" else 2
            if c != "~": out.append(t + n / 2 - (.5 if mode == "zig" else 0))
            t += n
        else: out += [t + a for a in TAPS.get(c, [])]; t += LONG.get(c, 1)
    return out

def read(path):
    song = dict(chords={}, parts=[])
    for l in path.read_text().splitlines():
        w, _, r = l.partition(" ")
        if w == "title": song["title"] = r
        elif w == "bpm": song["bpm"] = int(r)
        elif w == "chords": n, *c = r.split(); song["chords"][n] = c
        elif w == "play": mode, part, c, riffs = r.split(" ", 3); song["parts"].append((mode, part, song["chords"][c], taps(mode, riffs)))
    return song

class Tape:
    def __init__(self, beats, bpm): self.k = 60 / bpm * RATE; self.L = np.zeros(int(beats * self.k)); self.R = np.zeros(len(self.L))
    def put(self, beat, x, g, pan=.5):
        i = int(round(beat * self.k)); x = x[:max(0, len(self.L) - i)]
        self.L[i:i + len(x)] += x * g * np.cos(pan * np.pi / 2) * 1.3; self.R[i:i + len(x)] += x * g * np.sin(pan * np.pi / 2) * 1.3

def compose(name, style, loop):
    song = read(SONGS / f"{name}.txt" if name != "home" else pathlib.Path(__file__).parent / "home.txt"); bpm = song["bpm"]; ms = 60000 / bpm; total = 16 * len(song["parts"]); tape = Tape(total + 4, bpm); r = np.random.default_rng(zlib.crc32(name.encode()))
    note = lambda beat, who, p, beats, g, pan=.5: tape.put(beat, play(who, int(p), int(beats * ms)), g, pan)
    drum = lambda beat, who, g, k=0, pan=.5: tape.put(beat, hit(who, k), g, pan)
    shapes = {k: r.integers(-5, 6, 32) for k in ("theme", "bridge", "solo", "last", "intro", "jam")} # a tune's outline: the same whenever its part comes back
    swing = {"swing": .16, "blues": .16, "bebop": .10}.get(style, 0)
    def off(b): return b + swing if abs(b % 1 - .5) < .01 else b
    def voicing(root, kind, middle=60): # close to the middle of the piano, so that chords move as little as they can
        v = [root + s for s in STEPS[kind]]; v = v[1:] if len(v) > 3 else v; return sorted((p - middle + 6) % 12 + middle - 6 for p in v)

    for n, (mode, part, round_, cues) in enumerate(song["parts"]):
        at = 16 * n; grown = n / max(1, len(song["parts"]) - 1); full = part in ("solo", "last"); quiet = part == "intro"
        for bar in range(4):
            b = at + bar * 4; root, kind = chord(round_[bar % len(round_)]); nroot, _ = chord(round_[(bar + 1) % len(round_)]); v = voicing(root, kind); low_ = (root - 4) % 12 + 28; fifth = low_ + 7; then = (nroot - 4) % 12 + 28; fill = bar == 3 and not quiet
            # ---- the band
            if style in ("swing", "bebop", "blues"):
                walk = [low_, low_ + STEPS[kind][1], fifth, then + (1 if r.random() < .5 else -1)] if style != "blues" or full else [low_, low_, fifth, then - 1]
                if quiet and bar < 2: walk = [low_, None, fifth, None]
                for i, p in enumerate(walk):
                    if p is not None: note(b + i, "bass", p, .92, 1.15)
                for i in range(4):
                    drum(b + i, "ride", .8, i % 2, .7)
                    if i % 2: drum(b + i + .5 + swing, "ride", .45, 1, .7); drum(b + i, "hat", .8, 0, .35)
                    if not quiet: drum(b + i, "brush", .7 if not full else .4, 0, .4)
                drum(b, "kick", .5)
                if full: drum(b + 1, "snare", .5); drum(b + 3, "snare", .55); drum(b + 2.5 + swing, "kick", .4)
                hits = {"swing": (.5, 2) if bar % 2 == 0 else (1.5, 3), "bebop": (0, 1.5, 3) if bar % 2 == 0 else (.5, 2.5), "blues": (0, .5, 1, 1.5, 2, 2.5, 3, 3.5) if not full else (0, 1.5, 3)}[style]
                if not quiet:
                    for h in hits:
                        for i, p in enumerate(v): note(b + off(h), "piano" if style != "blues" or not full else "organ", p, .4, .34 if style != "blues" else .24, .30 + .1 * i)
            elif style == "bossa":
                for h, p in ((0, low_), (1.5, fifth), (2, fifth), (3.5, then)): note(b + h, "bass", p, 1.3 if h in (0, 2) else .45, 1.1)
                for h in (0, .75, 1.5, 2.5, 3.25) if bar % 2 == 0 else (.5, 1.25, 2, 3, 3.5):
                    drum(b + h, "rim", .5, 0, .62)
                for h in (0, 1, 1.5, 2.5, 3) if bar % 2 == 0 else (.5, 1.5, 2, 3, 3.5):
                    for i, p in enumerate(v): note(b + h + i * .012, "guitar", p, .55, .42, .30 + .06 * i)
                for i in range(8): drum(b + i / 2, "shaker", .9, i % 2, .75)
                drum(b, "kick", .55); drum(b + 1.5, "kick", .35); drum(b + 2, "kick", .5); drum(b + 3.5, "kick", .3)
                if full: [drum(b + h, "conga", .4, k, .3) for h, k in ((1, 2), (1.5, 1), (3, 1), (3.5, 0))]
            elif style == "mambo":
                for h, p in ((0, low_), (1.5, fifth), (3, low_ + 12)): note(b + h, "bass", p, .9, 1.15)
                m = [v[0], v[-1], v[1], v[-1], v[0], v[1], v[-1], v[1]]; beats = (0, .5, 1.5, 2.5, 3.5) if bar % 2 == 0 else (0, 1, 1.5, 2.5, 3.5)
                for i, h in enumerate(beats if not quiet else beats[:2]): note(b + h, "piano", m[i] + 12, .4, .42, .35); note(b + h, "piano", m[i] + 24, .4, .22, .35)
                for h, k in ((0, 2), (.5, 1), (1, 2), (1.5, 1), (2, 2), (2.5, 1), (3, 0), (3.5, 0)): drum(b + h, "conga", .52, k, .28)
                for h in ((1, 2) if bar % 2 == 0 else (0, 1.5, 3)): drum(b + h, "clave", .55, 0, .7)
                for i in range(4): drum(b + i, "cowbell", .55 if i % 2 == 0 else .3, 0, .62) if full or n % 2 else drum(b + i, "shaker", .8, i % 2, .7)
                drum(b, "kick", .55); drum(b + 2, "kick", .45)
            elif style == "space":
                for h, p in ((0, low_), (1.5, low_), (2, fifth), (3.5, then)): note(b + h, "bass", p, 1.2 if h in (0, 2) else .4, 1.05)
                for i, p in enumerate(v): note(b, "organ", p, 3.8, .16 if not full else .20, .3 + .12 * i)
                arp = (v + [v[0] + 12, v[1] + 12])[:5]
                for i in range(8 if not quiet else 4): note(b + i / 2, "vibes" if n % 2 else "bell", arp[(i * 2 + bar) % len(arp)] + 12, .5, .17, .15 + .7 * (i % 2))
                for h, k in ((0, 0), (1, 2), (1.5, 1), (2, 0), (3, 1), (3.5, 2)): drum(b + h, "conga", .42, k, .25 + .2 * k)
                for i in range(8): drum(b + i / 2, "shaker", .7, i % 2, .75)
                drum(b, "kick", .6); drum(b + 2, "kick", .5)
                if full: drum(b + 1, "snare", .35); drum(b + 3, "snare", .4)
            if fill:
                for i in range(4 if not full else 6): drum(b + 3 + i / (4 if not full else 6), "tom" if i % 2 else "snare", .38 + .05 * i, 2 - i // 2 if i < 6 else 0, .3 + .1 * i)
        if n: drum(at, "crash", .55 if full else .35, 0, .6)
        if part == "jam": continue

        # ---- the tune
        lead = LEADS[style][{"theme": 0, "intro": 0, "bridge": 1, "solo": 2, "last": 0}[part]]
        spots = {round(c * 4) / 4 for c in cues}; first = min(spots, default=0)
        fills = {"solo": np.arange(0, 16, .5), "last": np.arange(0, 16, 1)}.get(part, np.arange(0, 16, 1.0))
        for f in fills: # filled in where nothing is tapped, but never all the time: a tune has to breathe
            far = min((abs(f - s) for s in spots), default=9); keen = {"intro": .0, "theme": .55, "bridge": .5, "solo": .65, "last": .55}[part]
            if far >= (.5 if part == "solo" else 1) and shapes[part][int(f * 2)] / 11 + .5 < keen: spots.add(float(f))
        spots = sorted(spots); tapped = {round(c * 4) / 4 for c in cues}
        for i, s in enumerate(spots):
            root, kind = chord(round_[int(s // 4) % len(round_)]); steps = SCALES[kind] if s not in tapped or s % 1 else STEPS[kind]
            want = 72 + shapes[part][int(s * 2) % 16] + (2 if part in ("solo", "last") else 0)
            pool = [p for p in range(60, 88) if (p - root) % 12 in {x % 12 for x in steps}]; p = min(pool, key=lambda q: (abs(q - want), q))
            gap = (spots[i + 1] if i + 1 < len(spots) else 16) - s; long = min(gap * .92, 1.4 if s in tapped else .8); g = .92 if s in tapped else .62
            note(at + s, lead, p, long, g, .48)
            if part == "last" or (part == "theme" and grown > .5): note(at + s, LEADS[style][2 if lead != LEADS[style][2] else 1], p - 12 if p > 74 else p + 12, long, g * .38, .7)
            if s in tapped and (part == "last" or full and s % 1 == 0) and style in ("swing", "bebop", "mambo"):
                for i2, q in enumerate(voicing(root, kind, 66)): note(at + s, "stab", q, .32, .26, .2 + .2 * i2)
            if s in tapped and not quiet: drum(at + s, "kick", .28)
    if loop: # what rings on after the end is heard at the beginning
        n = int(total * tape.k); x = np.stack([tape.L, tape.R]); x[:, :x.shape[1] - n] += x[:, n:]; x = x[:, :n]
    else: # ba-dap!
        root, kind = chord(song["parts"][-1][2][-1]); v = voicing(root, kind)
        for h, long, g in ((0, .4, .8), (.5 + swing, 2.6, 1)):
            for i, p in enumerate(v): note(total + h, "stab" if style in ("swing", "bebop", "mambo") else "vibes" if style == "space" else "piano", p, long, .5 * g, .2 + .2 * i); note(total + h, "piano", p + 12, long, .3 * g, .7)
            note(total + h, "bass", (root - 4) % 12 + 28, long, 1.1); drum(total + h, "kick", .7); drum(total + h, "crash", .7 * g); drum(total + h, "snare", .4)
        note(total + .5 + swing, LEADS[style][0], v[0] + 12, 2.2, .7); x = np.stack([tape.L, tape.R])
    # a small room, and a little dust on the record
    t = np.arange(int(RATE * .7)) / RATE; rooms = [high(noise(s, len(t)), 300) * np.exp(-7.5 * t) for s in (1, 2)]; wet = np.stack([signal.fftconvolve(x[i], rooms[i] / np.sqrt((rooms[i] ** 2).sum()))[:x.shape[1] + (len(t) if loop else 0)] for i in (0, 1)])
    if loop: n = x.shape[1]; wet[:, :wet.shape[1] - n] += wet[:, n:]; wet = wet[:, :n]
    x = x + wet * (.30 if style in ("space", "blues") else .18); dust = np.zeros(x.shape[1]); i = r.integers(0, len(dust), len(dust) // 9000); dust[i] = r.uniform(-1, 1, len(i)); x += high(dust, 1500) * .05
    return np.tanh(x / np.sqrt((x ** 2).mean()) * .24) * .82

def bake(job):
    name, style, loop = job; x = compose(name, style, loop); OUT.mkdir(parents=True, exist_ok=True)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac", "2", "-i", "-", "-c:a", "libvorbis", "-q:a", "1", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", str(OUT / f"{name}.ogg")], input=x.T.astype("<f4").tobytes(), check=True)
    return f"{name}: {x.shape[1] / RATE:.1f} s, loudness {np.sqrt((x ** 2).mean()):.2f}, peak {np.abs(x).max():.2f}"

if __name__ == "__main__":
    jobs = [(n, STYLES[i // 3], False) for i, n in enumerate(ORDER)] + [("jam", "swing", True), ("home", "bossa", True)]
    with ProcessPoolExecutor(4) as pool:
        for line in pool.map(bake, [j for j in jobs if len(sys.argv) < 2 or j[0] in sys.argv[1:]]): print(line)
