/* Crayon renderer: draws shapes as wax strokes that catch on paper grain. Plain canvas 2D, no dependencies.
 * Geometry is in "scene units"; k is output pixels per unit. Everything is seeded, so output is repeatable. */
const rng = seed => { let s = (seed * 2654435761) >>> 0 || 1; return () => ((s = Math.imul(s ^ (s >>> 15), 1 | s) + 0x6D2B79F5 | 0), ((s ^ (s >>> 14)) >>> 0) / 4294967296); };

/* ---- colour ---- */
const rgb = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const hex = c => '#' + c.map(v => Math.max(0, Math.min(255, Math.round(v))).toString(16).padStart(2, '0')).join('');
const mix = (a, b, t) => { const x = rgb(a), y = rgb(b); return hex(x.map((v, i) => v + (y[i] - v) * t)); };

/* ---- paper grain: a 512px tile with a flat histogram, so "pressure 0.6" covers about 60% of the paper ---- */
const GN = 512, GRAIN = (() => {
  const r = rng(7), a = Float32Array.from({ length: GN * GN }, r), M = GN - 1;
  const blur = src => { const o = new Float32Array(src.length); for (let y = 0; y < GN; y++) for (let x = 0; x < GN; x++) { let s = 0; for (let j = -1; j <= 1; j++) for (let i = -1; i <= 1; i++) s += src[((y + j) & M) * GN + ((x + i) & M)]; o[y * GN + x] = s / 9; } return o; };
  const b1 = blur(a), b3 = blur(blur(blur(b1))), mixd = b1.map((v, i) => (v - .5) + (b3[i] - .5) * 3.2);
  const order = Array.from(mixd.keys()).sort((p, q) => mixd[p] - mixd[q]), out = new Float32Array(GN * GN);
  order.forEach((p, i) => out[p] = i / order.length); return out;
})();
const NOISE = (() => { const r = rng(11); return Float32Array.from({ length: 4096 }, r); })();
const noise1 = (x, seed = 0) => { const i = Math.floor(x), f = x - i, u = f * f * (3 - 2 * f), g = n => NOISE[(n * 73 + seed * 397) & 4095]; return (g(i) * (1 - u) + g(i + 1) * u) * 2 - 1; };

/* ---- geometry: shapes are arrays of [x, y] ---- */
const rect = (x, y, w, h) => [[x, y], [x + w, y], [x + w, y + h], [x, y + h]];
const oval = (cx, cy, rx, ry = rx, a0 = 0, a1 = Math.PI * 2) => { const n = 40, full = a1 - a0 > 6.28; return Array.from({ length: full ? n : n + 1 }, (_, i) => { const a = a0 + (a1 - a0) * i / n; return [cx + Math.cos(a) * rx, cy + Math.sin(a) * ry]; }); };
const curve = (p, closed) => { const o = [], n = p.length, at = i => closed ? p[(i + n) % n] : p[Math.max(0, Math.min(n - 1, i))]; for (let i = 0; i < (closed ? n : n - 1); i++) for (let t = 0; t < 1; t += .1) { const [a, b, c, d] = [at(i - 1), at(i), at(i + 1), at(i + 2)]; o.push([0, 1].map(k => .5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t ** 3))); } if (!closed) o.push(p[n - 1]); return o; };
const resample = (p, step, closed) => { const q = closed ? [...p, p[0]] : p, o = []; for (let i = 0; i < q.length - 1; i++) { const [a, b] = [q[i], q[i + 1]], n = Math.max(1, Math.round(Math.hypot(b[0] - a[0], b[1] - a[1]) / step)); for (let j = 0; j < n; j++) o.push([a[0] + (b[0] - a[0]) * j / n, a[1] + (b[1] - a[1]) * j / n]); } if (!closed) o.push(q[q.length - 1]); return o; };
const wobble = (p, amp, seed, closed) => { const q = resample(p, 5, closed), n = q.length; return q.map(([x, y], i) => { const e = closed ? Math.min(1, i / 6, (n - i) / 6) : 1; return [x + noise1(i / 5, seed) * amp * e, y + noise1(i / 5, seed + 50) * amp * e]; }); };

/* ---- treatments ---- */
const STYLES = {
  loose: { paper: '#fffdf6', under: () => null, gap: 1.35, passes: 1, pressure: .74, line: () => '#2b2a3a', lineW: 1.15, border: 0 },
  waxy: { paper: '#fffdf6', under: c => mix(c, '#fffdf6', .28), gap: .8, passes: 2, pressure: .88, line: c => mix(c, '#2a1836', .62), lineW: 1.25, border: 0 },
  cutout: { paper: '#fffdf6', under: c => mix(c, '#fffdf6', .55), gap: .95, passes: 2, pressure: .8, line: c => mix(c, '#2a1836', .55), lineW: 1, border: 6 },
  night: { paper: '#262347', under: c => mix(c, '#262347', .5), gap: .9, passes: 2, pressure: .84, line: c => mix(c, '#ffffff', .5), lineW: .9, border: 0 },
};

class Crayon {
  constructor(w, h, k, style = 'waxy', seed = 1) {
    this.k = k; this.w = w; this.h = h; this.s = typeof style === 'string' ? STYLES[style] : style; this.seed = seed; this.n = 0; this.off = [0, 0];
    this.c = document.createElement('canvas'); this.c.width = Math.ceil(w * k); this.c.height = Math.ceil(h * k); this.x = this.c.getContext('2d'); this.solids = [];
  }
  next() { return this.seed * 101 + ++this.n; }
  /* Draw with everything moved by (dx, dy), e.g. to put a hat above an existing sprite. */
  shifted(dx, dy, draw) { this.off = [dx, dy]; draw(); this.off = [0, 0]; }
  at(pts) { const [dx, dy] = this.off; return dx || dy ? pts.map(([x, y]) => [x + dx, y + dy]) : pts; }
  paper() { this.x.fillStyle = this.s.paper; this.x.fillRect(0, 0, this.c.width, this.c.height); return this; }
  /* Draw with ordinary canvas strokes on a scratch layer, then let the grain decide where wax sticks. */
  wax(pts, pad, pressure, draw, soft = .28) {
    const k = this.k, xs = pts.map(p => p[0]), ys = pts.map(p => p[1]);
    const X = Math.max(0, Math.floor((Math.min(...xs) - pad) * k)), Y = Math.max(0, Math.floor((Math.min(...ys) - pad) * k));
    const W = Math.min(this.c.width, Math.ceil((Math.max(...xs) + pad) * k)) - X, H = Math.min(this.c.height, Math.ceil((Math.max(...ys) + pad) * k)) - Y;
    if (W < 1 || H < 1) return;
    const t = document.createElement('canvas'); t.width = W; t.height = H; const g = t.getContext('2d', { willReadFrequently: true });
    g.setTransform(k, 0, 0, k, -X, -Y); g.lineCap = g.lineJoin = 'round'; draw(g);
    const im = g.getImageData(0, 0, W, H), d = im.data, gs = 1.25 / k; // grain size follows output scale
    for (let y = 0, i = 0; y < H; y++) for (let x = 0; x < W; x++, i += 4) {
      if (!d[i + 3]) continue;
      const gx = ((x + X) * gs) & 511, gy = ((y + Y) * gs) & 511, v = GRAIN[gy * GN + gx], slow = GRAIN[(((y + Y) * gs / 22) & 511) * GN + (((x + X) * gs / 22) & 511)];
      const p = d[i + 3] / 255 * pressure * (.94 + slow * .14) * 1.12, a = Math.max(0, Math.min(1, (p - v + soft / 2) / soft)), l = (v - .5) * -20;
      d[i] += l; d[i + 1] += l; d[i + 2] += l; d[i + 3] = a * a * (3 - 2 * a) * 255;
    }
    g.setTransform(1, 0, 0, 1, 0, 0); g.putImageData(im, 0, 0); this.x.drawImage(t, X, Y);
  }
  trace(g, p, closed = true) { g.beginPath(); p.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); if (closed) g.closePath(); }
  /* Fill a closed shape with back-and-forth strokes. o: angle, gap, w, pressure, passes, over, wob, line (false = no outline), lineW, solid */
  fill(pts, color, o = {}) {
    const sd = this.next(), r = rng(sd), s = this.s, wob = o.wob ?? 1.6, p = wobble(this.at(pts), wob, sd, true), k = this.k, u = o.under === undefined ? s.under(color) : o.under;
    if (o.solid !== false) this.solids.push(p);
    if (u) { this.x.save(); this.x.scale(k, k); this.trace(this.x, p); this.x.fillStyle = u; this.x.fill(); this.x.restore(); }
    const w = o.w ?? 7, gap = (o.gap ?? w * .72) * s.gap, over = o.over ?? 2, passes = o.passes ?? s.passes;
    this.wax(p, w + over + 3, o.pressure ?? s.pressure, g => {
      for (let q = 0; q < passes; q++) {
        const a = (o.angle ?? -.9) + q * .5, ca = Math.cos(a), sa = Math.sin(a), R = p.map(([x, y]) => [x * ca + y * sa, -x * sa + y * ca]);
        let lo = Infinity, hi = -Infinity; for (const e of R) { lo = Math.min(lo, e[1]); hi = Math.max(hi, e[1]); }
        g.save(); g.rotate(a);
        for (let y = lo + gap * .4; y < hi; y += gap * (.8 + r() * .4)) {
          const xs = []; for (let i = 0; i < R.length; i++) { const A = R[i], B = R[(i + 1) % R.length]; if ((A[1] > y) !== (B[1] > y)) xs.push(A[0] + (y - A[1]) / (B[1] - A[1]) * (B[0] - A[0])); }
          xs.sort((m, n) => m - n);
          for (let i = 0; i + 1 < xs.length; i += 2) {
            const j = () => (r() - .55) * over * 2, x0 = xs[i] + w * .4 - j(), x1 = xs[i + 1] - w * .4 + j(); if (x1 <= x0 && xs[i + 1] - xs[i] < 2) continue;
            g.globalAlpha = .72 + r() * .28; g.strokeStyle = mix(color, r() < .5 ? '#ffffff' : '#30204a', r() * (o.vary ?? .1)); g.lineWidth = w * (.85 + r() * .35);
            g.beginPath(); g.moveTo(Math.min(x0, x1), y + (r() - .5) * 1.5); g.quadraticCurveTo((x0 + x1) / 2, y + (r() - .5) * Math.min(6, Math.abs(x1 - x0) * .06), Math.max(x0, x1), y + (r() - .5) * 1.5); g.stroke();
          }
        }
        g.restore();
      }
    }, o.soft);
    if (o.line !== false) this.stroke([...p, p[0], p[1]], o.lineColor ?? s.line(color), { w: (o.lineW ?? 4) * s.lineW, wob: .5 });
    return this;
  }
  line(pts, color, o) { return this.stroke(this.at(pts), color, o); }
  stroke(pts, color, o = {}) {
    const sd = this.next(), w = o.w ?? 4, p = wobble(pts, o.wob ?? 1.2, sd, false);
    if (o.solid) for (let i = 0; i < p.length - 1; i++) this.solids.push([p[i], p[i + 1], [p[i + 1][0] + .1, p[i + 1][1] + .1]]);
    this.wax(p, w + 3, o.pressure ?? .92, g => { g.strokeStyle = color; for (let i = 0; i < p.length - 1; i++) { g.lineWidth = w * (1 + noise1(i / 7, sd + 9) * .28); g.beginPath(); g.moveTo(...p[i]); g.lineTo(...p[i + 1]); g.stroke(); } });
    return this;
  }
  dot(x, y, r, color, o = {}) { [[x, y]] = this.at([[x, y]]); this.wax([[x - r, y - r], [x + r, y + r]], 2, o.pressure ?? 1.15, g => { g.fillStyle = color; g.beginPath(); g.ellipse(x, y, r, r * (o.sq ?? 1), 0, 0, 7); g.fill(); }); return this; }
  text(str, x, y, size, color, o = {}) {
    const r = rng(this.next()), W = size * str.length;
    this.wax([[x - W, y - size], [x + W, y + size * .4]], 4, o.pressure ?? .95, g => {
      g.font = `700 ${size}px Fredoka`; g.textAlign = o.align ?? 'center'; g.fillStyle = color; g.fillText(str, x, y); g.globalCompositeOperation = 'source-atop';
      for (let i = -W; i < W; i += 5) { g.strokeStyle = mix(color, r() < .5 ? '#ffffff' : '#30204a', r() * .16); g.lineWidth = 5; g.beginPath(); g.moveTo(x + i, y + size * .3); g.lineTo(x + i + size * .5, y - size); g.stroke(); }
    });
    return this;
  }
  /* Stamp a sprite: paper border and shadow come from the treatment. */
  stamp(sp, x, y, rot = 0, scale = 1, shadow = true) {
    const g = this.x, k = this.k, b = this.s.border; g.save(); g.scale(k, k); g.translate(x, y); g.rotate(rot); g.scale(scale, scale); g.translate(-sp.ax, -sp.ay);
    if (b && sp.solids.length) {
      const all = col => { g.fillStyle = g.strokeStyle = col; g.lineWidth = b * 2; g.lineJoin = 'round'; for (const p of sp.solids) { this.trace(g, p); g.stroke(); g.fill(); } };
      if (shadow) { const c = Math.cos(-rot), s = Math.sin(-rot), t = [4 * c - 5 * s, 4 * s + 5 * c]; g.save(); g.translate(...t); all('#b9b0b4'); g.restore(); } // hard, opaque: no overlap banding
      all('#fffdf6');
    }
    g.drawImage(sp.c, 0, 0, sp.w, sp.h); g.restore(); return this;
  }
}
/* sprite(w, h, anchorX, anchorY, painter) → painter draws in local units */
const sprite = (w, h, ax, ay, paint, k, style, seed = 1) => { const c = new Crayon(w, h, k, style, seed); c.ax = ax; c.ay = ay; paint(c); return c; };
