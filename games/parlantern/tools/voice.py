"""Speaks every sentence and tile into the game: app/src/main/assets/voice/<language>.ogg is all the clips one after another, and <language>.txt says where each begins.

    python words/sentences.py                      writes build/voice-<language>.txt, what has to be said
    python voice.py say <voices> <language>        speaks whatever isn't in build/voice/<language> yet
    python voice.py hear <voices> <language>       lets a speech recogniser listen back, and speaks again what it misheard
                                                     (with "again" at the end: tries harder at what is still unsure)
    python voice.py pack                           puts the clips into the game

<voices> is a folder with the Piper voices and the Whisper model named below, from the releases tts-models and asr-models of github.com/k2-fsa/sherpa-onnx.
Needs piper-tts, sherpa-onnx, soundfile, numpy and ffmpeg. Say and hear can be stopped and run again.
"""
import difflib, hashlib, json, pathlib, re, struct, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
import numpy as np

HERE = pathlib.Path(__file__).resolve().parent.parent
BUILD, OUT = HERE / "build", HERE / "app/src/main/assets/voice"
VOICES = {  # each may be used freely; README.md names them
    "en": "en_US-kristin-medium", "es": "es_MX-claude-high", "fr": "fr_FR-siwis-medium", "de": "de_DE-thorsten-high", "da": "da_DK-talesyntese-medium",
}
RATE = 24000
# How to say it: how slow, and how much the voice may vary. A clip that was misheard moves on to the next.
WAYS = [(1.12, .40, .50), (1.22, .30, .35), (1.12, .60, .75), (1.30, .20, .20), (1.05, .50, .60)]

def lines(lang): return (BUILD / f"voice-{lang}.txt").read_text().splitlines()
def clip(lang, text): return BUILD / "voice" / lang / (hashlib.sha1(text.encode()).hexdigest()[:16] + ".wav")

def tidy(x, rate):
    """Cuts the silence off, evens the loudness out, and leaves soft ends."""
    loud = np.convolve(np.abs(x), np.ones(rate // 100) / (rate // 100), "same"); on = np.nonzero(loud > loud.max() * .025)[0]
    a, b = max(0, on[0] - rate // 40), min(len(x), on[-1] + rate // 14); x = x[a:b].astype(np.float64)
    heard = loud[a:b] > loud.max() * .1; x *= .11 / np.sqrt(np.mean(x[heard] ** 2)); top = np.abs(x).max(); x *= min(1, .95 / top)
    n = rate // 100; x[:n] *= np.linspace(0, 1, n); x[-3 * n:] *= np.linspace(1, 0, 3 * n); return x

def speaker(voices, lang):
    from piper import PiperVoice, SynthesisConfig
    name = VOICES[lang]; v = PiperVoice.load(f"{voices}/vits-piper-{name}/{name}.onnx")
    def say(text, way):
        slow, vary, pace = WAYS[way]; s = text if text[-1] in ".!?" else text + "."
        s = s.replace("\u202f", " "); x = np.concatenate([c.audio_float_array for c in v.synthesize(s, SynthesisConfig(length_scale=slow, noise_scale=vary, noise_w_scale=pace))])
        return tidy(x, v.config.sample_rate), v.config.sample_rate
    return say

def say(voices, lang):
    import soundfile
    speak = speaker(voices, lang); todo = [t for t in lines(lang) if not clip(lang, t).exists()]
    clip(lang, "").parent.mkdir(parents=True, exist_ok=True)
    for i, t in enumerate(todo):
        x, rate = speak(t, 0); soundfile.write(clip(lang, t), x, rate)
        if i % 200 == 0: print(lang, i, "of", len(todo), flush=True)

NUMS = {"en": "one two three four five six seven eight nine ten", "es": "uno dos tres cuatro cinco seis siete ocho nueve diez", "fr": "un deux trois quatre cinq six sept huit neuf dix", "de": "eins zwei drei vier fünf sechs sieben acht neun zehn", "da": "en to tre fire fem seks syv otte ni ti"}
def plain(lang, s):
    s = re.sub(r"\d+", lambda m: NUMS[lang].split()[int(m[0]) - 1] if 0 < int(m[0]) < 11 else m[0], s.lower().replace("œ", "oe").replace("ß", "ss"))
    return re.sub(r"[^\w]", "", s)

def telling(todo):
    """The lines in an order that lets every word be heard early on."""
    words = {t: set(re.findall(r"\w+", t.lower())) for t in todo}; seen, first = {}, []; rest = list(todo)
    while rest:
        t = max(rest, key=lambda t: sum(seen.get(w, 0) < 2 for w in words[t]))
        if all(seen.get(w, 0) >= 2 for w in words[t]): break
        rest.remove(t); first.append(t)
        for w in words[t]: seen[w] = seen.get(w, 0) + 1
    return first + rest

# The recogniser knows less Danish: its small ear is no use, and it spells what it hears in its own way.
EARS, SURE = {"da": ["small"]}, {"da": .8}

def hear(voices, lang, again=""):
    import sherpa_onnx, soundfile
    models = {}
    def listen(size, x, rate):
        if size not in models:
            w = f"{voices}/sherpa-onnx-whisper-{size}/{size}-"
            models[size] = sherpa_onnx.OfflineRecognizer.from_whisper(encoder=w + "encoder.int8.onnx", decoder=w + "decoder.int8.onnx", tokens=w + "tokens.txt", language=lang, num_threads=2)
        s = models[size].create_stream(); quiet = np.zeros(rate // 3); s.accept_waveform(rate, np.concatenate([quiet, x, quiet]).astype(np.float32)); models[size].decode_stream(s); return s.result.text
    def score(t, x, rate):
        best = (0, "")
        for size in EARS.get(lang, ["base", "small"]):
            got = listen(size, x, rate); best = max(best, (difflib.SequenceMatcher(None, plain(lang, t), plain(lang, got)).ratio(), got))
            if best[0] >= .97: break
        return best
    note = BUILD / f"heard-{lang}.json"; heard = json.loads(note.read_text()) if note.exists() else {}
    speak = None; todo = [t for t in lines(lang) if t not in heard and t[-1] in ".!?"]; todo = telling(todo); sure = SURE.get(lang, .9); ways = len(WAYS)
    if again: todo = [t for t in lines(lang) if t in heard and heard[t][0] < sure]; ways *= 3  # no two takes are the same
    for i, t in enumerate(todo):
        x, rate = soundfile.read(clip(lang, t)); best = score(t, x, rate); way = 0
        while best[0] < sure and way + 1 < ways:
            way += 1; speak = speak or speaker(voices, lang); y, rate = speak(t, way % len(WAYS)); again = score(t, y, rate)
            if again[0] > best[0] + .02: best = again; soundfile.write(clip(lang, t), y, rate)
        heard[t] = [round(best[0], 3), best[1], way]
        if i % 25 == 0 or i == len(todo) - 1: note.write_text(json.dumps(heard, ensure_ascii=False, indent=0)); print(lang, i, "of", len(todo), flush=True)
    low = sorted((v[0], k, v[1]) for k, v in heard.items() if v[0] < sure); print(lang, len(heard), "heard,", len(low), "still unsure"); [print("  ", *v) for v in low[:60]]

def pack():
    OUT.mkdir(parents=True, exist_ok=True)
    def small(p):
        o = p.with_suffix(".opus")
        if not o.exists() or o.stat().st_mtime < p.stat().st_mtime: o.write_bytes(encode(p))
        return o.read_bytes()
    def encode(p): return subprocess.run(["ffmpeg", "-v", "error", "-i", p, "-ar", str(RATE), "-ac", "1", "-c:a", "libopus", "-b:a", "20k", "-application", "voip", "-frame_duration", "60", "-map_metadata", "-1", "-fflags", "+bitexact", "-f", "ogg", "-"], capture_output=True, check=True).stdout
    for lang in VOICES:
        ls = lines(lang); at = 0; index = []
        with ThreadPoolExecutor(4) as pool, open(OUT / f"{lang}.ogg", "wb") as f:
            for t, b in zip(ls, pool.map(small, [clip(lang, t) for t in ls])): f.write(b); index.append(f"{t}\t{at}\t{len(b)}\n"); at += len(b)
        (OUT / f"{lang}.txt").write_text("".join(index)); print(lang, len(ls), "clips,", at // 1024, "KB")

if __name__ == "__main__":
    {"say": say, "hear": hear, "pack": pack}[sys.argv[1]](*sys.argv[2:])
