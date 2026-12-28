"""Makes the sound effects in app/src/main/assets/sounds: knives, sponge, plates and hungry guests. Needs numpy."""
import pathlib, wave
from band import *
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/sounds"

def env(s, d): return np.exp(-d * secs(s))
def chime(ps, gap, v=bells): return mix(*[(i * gap, v(freq(p), .4)) for i, p in enumerate(ps)])
def voice(notes):
    """A furry little voice: a buzz through a mouth that opens and shuts."""
    out = []; at = 0
    for f0, f1, s, a, b in notes:
        t = secs(s); f = f0 * (f1 / f0) ** (t / s); ph = 2 * np.pi * np.cumsum(f) / RATE; m = a + (b - a) * np.sin(np.pi * t / s); out.append((at, ends(sum(np.sin(ph * k) * np.exp(-((f * k - m) / 330) ** 2) + np.sin(ph * k) / k ** 2 * .5 for k in range(1, 14)), .015, .05))); at += s * .92
    return mix(*out)
def bite(k): t = secs(.12); return ends(low(hiss(.12), 1500 * k) * np.exp(-t * 30) + low(hiss(.12), 500) * np.exp(-t * 22) * 1.4, .003, .03)

SOUNDS = {
    "tap": lambda: spoon(55, 1500) + 0, "star": lambda: chime([84, 91], .05),
    "cut": lambda: mix((0, ends(high(hiss(.17), 3200) * np.sin(np.pi * secs(.17) / .17) ** 2, .02, .05) * .5), (0, ends(slide(2400, 5200, .13) * env(.13, 12), .01, .04) * .16), (.12, ends(low(hiss(.16), 700) * env(.16, 26), .003, .05) * 2.2), (.15, thump() * .6)),
    "clunk": lambda: mix((0, spoon(26, 620) * 1.6), (0, spoon(40, 1330)), (.02, ends(parts(2900, secs(.5), [(1, .5, 9), (1.37, .4, 11)]), .001, .1) * .25)),
    "swish": lambda: ends(low(high(hiss(.24), 900), 3800) * np.sin(np.pi * secs(.24) / .24) ** 2, .02, .08) * .5, "whoosh": lambda: ends(low(high(hiss(.32), 350), 1700) * np.sin(np.pi * (secs(.32) / .32) ** .7) ** 2, .02, .1) * .8,
    "lift": lambda: ends(slide(320, 620, .09) * env(.09, 12), .004, .03) * .5,
    "fit": lambda: mix((0, thump() * .8), (.02, chime([72, 76], .07, pluck))), "snug": lambda: mix((0, thump() * .8), (.02, chime([72, 76, 79, 84], .055)), (.02, chime([60, 67], .1, pluck))),
    "nope": lambda: voice([(250, 210, .16, 600, 700), (225, 160, .26, 500, 560)]), "munch": lambda: mix(*[(i * .17, bite(1 + (i % 2) * .4)) for i in range(5)]),
    "happy": lambda: mix((0, voice([(300, 380, .13, 700, 1100), (380, 560, .24, 800, 1300)])), (.10, chime([79, 84], .08) * .4)),
    "won": lambda: mix(*[(at, accordion(freq(p), l) * .9) for at, p, l in ((0, 67, .12), (.14, 72, .12), (.28, 76, .12), (.42, 79, .5), (.42, 76, .5), (.42, 72, .5))], (.42, chime([84, 88, 91, 96], .07)), (0, tuba(freq(48), .3)), (.42, tuba(freq(36), .5)), (.42, brush() * 2)),
    "lost": lambda: mix((0, clarinet(freq(67), .16)), (.2, clarinet(freq(66), .16)), (.4, clarinet(freq(65), .16)), (.6, clarinet(freq(64), .5)), (.6, tuba(freq(40), .4) * .7)),
}
if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, make in SOUNDS.items():
        x = ends(make(), .001, .02); x = x / np.abs(x).max() * .72
        with wave.open(str(OUT / f"{name}.wav"), "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(RATE); w.writeframes((x * 32767).astype("<i2").tobytes())
        print(f"{name}: {len(x) / RATE:.2f} s")
