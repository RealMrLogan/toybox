"""Paints the six grounds, one square metre of each that repeats. The colour is the ground's own by daylight, and how see-through it is says how wet. Needs numpy and Pillow."""
from neon import *

N = 512
rng = np.random.default_rng(4)
def soft(x, lo, hi): k = np.clip((x - lo) / (hi - lo), 0, 1); return k * k * (3 - 2 * k)
def noise(scale, power=1.7, seed=0):
    """Cloudy, and the same on both edges."""
    r = np.random.default_rng(seed); f = np.fft.rfft2(r.standard_normal((N, N))); k = np.hypot(np.fft.fftfreq(N)[:, None], np.fft.rfftfreq(N)[None]) * N; g = np.fft.irfft2(f * (k + scale) ** -power, s=(N, N)); g -= g.min(); return g / g.max()
Y, X = np.mgrid[0:N, 0:N].astype(np.float32)
def tone(*c): return np.array(c, np.float32)[None, None]

def bricks(w, h, gap, shift=.5):
    row = np.floor(Y / h); x = (X + (row % 2) * w * shift) % N; cell = np.floor(x / w); u = x % w; v = Y % h
    d = np.minimum(np.minimum(u, w - u), np.minimum(v, h - v)); return soft(d, gap, gap + 5), (row * 37 + cell * 101) % 17 / 17, u / w, v / h

def noodle():
    b, i, u, v = bricks(64, 64 / 1, 2.5); n = noise(9, 1.5, 1); fine = noise(80, .9, 2); wet = soft(noise(3.2, 2.2, 3), .50, .62)
    c = (.42 + .22 * i + .30 * (fine - .5)) * (.35 + .65 * b) * (1 - .35 * wet); return c[..., None] * tone(.95, .92, 1.1), .12 + .88 * wet * (.75 + .25 * b)
def arcade():
    c = np.zeros((N, N, 3), np.float32) + tone(.24, .16, .42); fine = rng.random((N, N, 1)); im = Sheet(N, 256)
    for i in range(26):
        x, y = rng.uniform(-256, 256, 2); a = rng.uniform(0, 6.3); k = [PINK, CYAN, YELLOW, LIME][i % 4]; r = rng.uniform(15, 27)
        for ox in (-512, 0, 512):
            for oy in (-512, 0, 512):
                X0, Y0 = x + ox, y + oy; pts = [(X0 + np.cos(a + j * 2.094) * r, Y0 + np.sin(a + j * 2.094) * r) for j in range(3)]
                im.stroke({0: "M%f %fL%f %fL%f %fZ" % tuple(v for p in pts for v in p), 1: f"O{X0} {Y0} {r * .7}", 2: "M" + "L".join(f"{X0 + (j - 2.5) * r * .5 * np.cos(a) - (j % 2 - .5) * r * .7 * np.sin(a)} {Y0 + (j - 2.5) * r * .5 * np.sin(a) + (j % 2 - .5) * r * .7 * np.cos(a)}" for j in range(6))}[i % 3], k, 6)
    p = np.asarray(im.image()).astype(np.float32) / 255; c = c * (1 - p[..., 3:] * .55) + p[..., :3] * p[..., 3:] * .55; return c * (.8 + .35 * fine), np.full((N, N), .10)
def harbour():
    b, i, u, v = bricks(32, 32, 1.5, 0); n = noise(5, 2.0, 5); waves = np.abs(np.sin((noise(4, 2.3, 6) * 9 + noise(4, 2.3, 7) * 6) * np.pi)); light = soft(1 - waves, .72, .98)
    i = rng.random((16, 16))[(Y // 32).astype(int), (X // 32).astype(int)]; c = tone(.18, .42, .52) * (.7 + .6 * i[..., None]) * (.45 + .55 * b[..., None]) + tone(.20, .55, .58) * light[..., None] * .55; return c, .40 + .5 * light
def fair():
    w = 64; u = X % w; board = np.floor(X / w); grain = noise(3, 1.2, 8); g = np.take_along_axis(grain, ((Y * .12).astype(int) % N), 0); d = np.minimum(u, w - u)
    c = tone(.62, .38, .34) * (.62 + .25 * ((board * 5) % 3 / 2) + .5 * (g - .5))[..., None] * (.3 + .7 * soft(d, 1.5, 4))[..., None]
    for x, y in ((128, 130), (384, 386)):
        dx, dy = X - x, Y - y; r = np.hypot(dx, dy); a = np.arctan2(dy, dx); star = r < 52 * (.72 + .28 * np.cos(5 * a)); c = np.where(star[..., None], c * .5 + tone(.55, .48, .25) * .5, c)
    return c, .10 + .55 * soft(noise(4, 2.2, 9), .55, .68)
def station():
    f = noise(60, .55, 10); g = noise(36, .7, 11); c = tone(.46, .44, .52) * (.35 + 1.0 * soft(f, .30, .72) * (.6 + .5 * g))[..., None]; hex_ = soft(noise(4, 2.2, 12), .56, .66); return c * (1 - .4 * hex_[..., None]), .06 + .85 * hex_
def tower():
    b, i, u, v = bricks(128, 128, 2.5, 0); fine = noise(50, 1.0, 13); c = tone(.38, .42, .52) * (.65 + .25 * i + .5 * (fine - .5))[..., None] * (.3 + .7 * b[..., None])
    for a in (14, 114):
        for e in (14, 114): r = np.hypot(X % 128 - a, Y % 128 - e); c = np.where((r < 6)[..., None], c * .6 + .26 * (1 - (r / 6)[..., None] ** 2), c)
    tread = (np.abs(((X + Y) % 24) - 12) < 2.2) & (((X - Y) % 48) < 17) | (np.abs(((X - Y) % 24) - 12) < 2.2) & (((X + Y + 24) % 48) < 17); return c * (1 + .28 * (tread & (b > .9))[..., None]), .22 + .55 * soft(noise(4, 2.2, 14), .5, .66)

for f in (noodle, arcade, harbour, fair, station, tower):
    c, wet = f(); im = np.dstack([np.clip(c, 0, 1), np.clip(wet, .02, 1)]); p = save(Image.fromarray((im * 255).astype(np.uint8), "RGBA"), "ground-" + f.__name__, 82); print(p.name, p.stat().st_size // 1024, "KB")
