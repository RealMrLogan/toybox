// Everything in Scamper except the runners. Units are metres, y is up, fronts face +z (towards the player).
// Each entry: [id, name, build].
import { Builder, fitted, PAINT as P, mix, random, noise, blob } from './builder.mjs';

const make = (fn) => { const b = new Builder(); fn(b); return b; };
const times = (n, fn) => { for (let i = 0; i < n; i++) fn(i); };
const each = (fn) => { fn(-1); fn(1); };
const dark = (c, t = 0.25) => mix(c, P.ink, t);
const light = (c, t = 0.3) => mix(c, P.white, t);
const css = (c) => '#' + c.map((v) => Math.round(v * 255).toString(16).padStart(2, '0')).join('');
const LANE = 2.2, TRACK = 3.3;

// ---- zone colours ----
const MOSS = mix(P.leaf, P.jungle, 0.3), GRASS = mix(P.leaf, P.lime, 0.4);
const EARTH = mix(P.clay, P.sand, 0.45), RUIN = mix(P.stone, P.sand, 0.35), RED = mix(P.clay, P.tomato, 0.4);
const NIGHT = [0.13, 0.12, 0.27], CAVE = [0.29, 0.26, 0.5], SEA = mix(P.lagoon, P.sky, 0.3);
const SNOW = mix(mix(P.white, P.sky, 0.1), P.ocean, 0.07), ICE = mix(P.sky, P.white, 0.3), PINE = mix(P.jungle, P.ocean, 0.18), LILAC = mix(P.orchid, P.white, 0.55), PUFF = mix(P.hibiscus, P.white, 0.72);
export const ZONES = [
  { id: 'jungle', name: 'Jungle', skyTop: '#59c7e6', fog: '#d9f2d4', light: '#fff4d2', shade: '#a9c4d6', shadow: '#1c5a4b', bankY: 0 },
  { id: 'river', name: 'River', skyTop: '#4fb4ee', fog: '#d3f1f5', light: '#fffaf0', shade: '#a8c2e6', shadow: '#165a72', bankY: -0.6 },
  { id: 'ruins', name: 'Ruins', skyTop: '#e58fb0', fog: '#ffe2bb', light: '#ffeec2', shade: '#c3b3dc', shadow: '#5d4a78', bankY: 0 },
  { id: 'canyon', name: 'Canyon', skyTop: '#3fa9dc', fog: '#ffd9a8', light: '#fff0cc', shade: '#c9aed0', shadow: '#7c3148', bankY: 0 },
  { id: 'caves', name: 'Glow caves', skyTop: '#120f2e', fog: '#2f2a66', light: '#dfe4ff', shade: '#9490dd', shadow: '#0c0a22', bankY: 0 },
  { id: 'peaks', name: 'Frosty Peaks', skyTop: '#4f9fe6', fog: '#ffe0d6', light: '#fff3dc', shade: '#a9bdee', shadow: '#3f62a8', bankY: 0 },
  { id: 'isles', name: 'Cloud Isles', skyTop: '#5f86f2', fog: '#ffd3e6', light: '#fff4e0', shade: '#bdb4ee', shadow: '#6c58b8', bankY: -2.2 },
].map((z) => ({ ...z, sun: [-0.45, 1, 0.55] }));

// ---- shared parts ----
const lump = (seed, much = 0.28, scale = 2.2) => (d) => 1 - much / 2 + much * noise(d.map((v) => v * scale + 9), seed);
const shaded = (color, low = 0.16, high = 0.18) => (d) => mix(dark(color, low), light(color, high), d[1] * 0.5 + 0.5);
// A leaf blade that bends down along its length, folded along the middle so it catches light on one side.
const frond = (b, { at = [0, 0, 0], yaw = 0, length = 1.6, width = 0.4, rise = 0.5, drop = 1.1, color = P.leaf, steps = 4, fold = 0.16 }) => {
  const a = (yaw * Math.PI) / 180, [s, c] = [Math.sin(a), Math.cos(a)];
  const P3 = (t, side) => { const w = width * Math.sin(Math.PI * Math.min(0.12 + t * 0.88, 1)) * side, r = t * length, y = rise * 4 * t * (1 - t) * 0.5 + rise * t * 0.4 - drop * t * t - Math.abs(side) * fold * width * 2; return [at[0] + s * r + c * w, at[1] + y, at[2] + c * r - s * w]; };
  times(steps, (i) => { const [t, u] = [i / steps, (i + 1) / steps]; for (const side of [-1, 1]) {
    const q = [P3(t, 0), P3(u, 0), P3(u, side), P3(t, side)], paint = side > 0 ? color : dark(color, 0.12);
    b.poly(side > 0 ? [...q].reverse() : q, paint); b.poly((side > 0 ? q : [...q].reverse()).map(([x, y, z]) => [x, y - 0.012, z]), dark(color, 0.3));
  } });
};
const palm = (b, { h = 5, lean = 0.7, seed = 1, fronds = 8, leaf = P.leaf, size = 2.1 } = {}) => {
  const pts = Array.from({ length: 6 }, (_, i) => { const t = i / 5; return { p: [lean * t * t, h * t, 0], r: 0.24 - 0.1 * t + (i ? 0 : 0.08) }; });
  b.loft(pts, (t) => (Math.floor(t * 5) % 2 ? P.clay : dark(P.clay, 0.14)), { sides: 7, round: 1, up: [0, 0, 1] });
  const rnd = random(seed);
  times(fronds, (i) => frond(b, { at: [lean, h, 0], yaw: (i / fronds) * 360 + rnd() * 18, length: size * (0.88 + rnd() * 0.24), width: 0.42, rise: 0.75, drop: 1.25 + rnd() * 0.5, color: i % 2 ? leaf : mix(leaf, P.lime, 0.4) }));
  times(3, (i) => b.ball(0.2, P.cocoa, { at: [lean + Math.sin(i * 2.1) * 0.25, h - 0.22, Math.cos(i * 2.1) * 0.25], sides: 7, bands: 4 }));
};
const rockAt = (b, r, color, at, seed, scale = [1, 0.75, 1], detail = 2) => b.rock(r, shaded(color), { at, scale, detail, bump: lump(seed, 0.4, 1.7) });
const toadstool = (b, { at = [0, 0, 0], h = 0.5, r = 0.3, cap = P.tomato, stem = P.cream, dots = P.cream, glow = 0, sides = 11, rot } = {}) => {
  const m = make((c) => {
    c.loft([{ p: [0, 0.02, 0], r: r * 0.36 }, { p: [0, h, 0], r: r * 0.24 }], stem, { sides: 7, round: 1, glow: glow * 0.5 });
    c.lathe([[0, h * 0.9], [r * 0.95, h * 0.9]], dark(stem, 0.1), { sides, rot: [0, 0, 0], glow: glow * 0.8 }).lathe([[r * 0.95, h * 0.9], [r, h * 0.9 + r * 0.16], [r * 0.82, h * 0.9 + r * 0.52], [r * 0.42, h * 0.9 + r * 0.76], [0, h * 0.9 + r * 0.82]], cap, { sides, round: true, glow });
    if (dots) [[0.2, 0.35], [2.2, 0.62], [4.0, 0.5], [5.2, 0.72], [3.1, 0.12]].forEach(([a, q]) => c.ball(r * 0.13, dots, { at: [Math.sin(a) * r * q, h * 0.9 + r * (0.82 - q * q * 0.55), Math.cos(a) * r * q], scale: [1, 0.5, 1], sides: 6, bands: 3, glow }));
  });
  // The underside faces down.
  b.add({ tris: m.tris.map((t) => (t.p.every((p) => Math.abs(p[1] - h * 0.9) < 1e-6) ? { ...t, p: [t.p[0], t.p[2], t.p[1]], n: t.n.map(() => [0, -1, 0]) } : t)) }, { at, rot });
};
const bloom = (b, { at, r = 0.3, color = P.hibiscus, heart = P.butter, petals = 5, rot = [0, 0, 0] }) => {
  const m = make((c) => { times(petals, (i) => { const a = (i / petals) * Math.PI * 2; c.ball(1, i % 2 ? color : light(color, 0.12), { at: [Math.sin(a) * r * 0.6, 0.02, Math.cos(a) * r * 0.6], scale: [r * 0.36, r * 0.12, r * 0.52], rot: [-20, (a * 180) / Math.PI, 0], sides: 7, bands: 3 }); }); c.ball(r * 0.24, heart, { at: [0, r * 0.12, 0], sides: 7, bands: 4 }); });
  b.add(m, { at, rot });
};
const crystal = (b, { at = [0, 0, 0], h = 1, r = 0.22, color = P.lagoon, rot = [0, 0, 0], sides = 5, glow = 0.55 }) => b.lathe([[r * 0.8, 0], [r, h * 0.68]], color, { at, rot, sides, smooth: false, glow }).lathe([[r, h * 0.68], [0, h]], light(color, 0.45), { at, rot, sides, smooth: false, glow: Math.min(1, glow + 0.2) });
// A round log lying along x with pale cut ends.
const log = (b, { length, r, y = r, z = 0, bark = P.cocoa, cut = P.sand, sides = 11, yaw = 0 }) => {
  const m = make((c) => {
    c.lathe([[r, 0], [r * 1.05, length * 0.3], [r * 0.97, length * 0.7], [r, length]], (p) => (Math.floor(Math.atan2(p[0], p[2]) * 1.75) % 2 ? bark : dark(bark, 0.13)), { sides, smooth: false });
    c.lathe([[r * 0.72, length + 0.004], [0, length + 0.004]], cut, { sides }).lathe([[r, length], [r * 0.72, length + 0.004]], bark, { sides });
    c.lathe([[0, -0.004], [r * 0.72, -0.004]], cut, { sides }).lathe([[r * 0.72, -0.004], [r, 0]], bark, { sides });
    c.lathe([[r * 0.4, length + 0.008], [0, length + 0.008]], dark(cut, 0.14), { sides }).lathe([[0, -0.008], [r * 0.4, -0.008]], dark(cut, 0.14), { sides });
  });
  b.add(m, { at: [0, y, z], rot: [0, yaw, 0] });
  return (at) => at;
};
const logX = (b, o) => { const m = make((c) => log(c, { ...o, y: 0, z: 0 })); b.add(m, { rot: [0, 0, -90], at: [-o.length / 2, o.y ?? o.r, o.z ?? 0] }); };
const vine = (b, from, to, sag, { r = 0.05, color = P.jungle, leaves = 0, steps = 6 } = {}) => {
  const at = (t) => from.map((v, i) => v + (to[i] - v) * t - (i === 1 ? sag * 4 * t * (1 - t) : 0));
  b.loft(Array.from({ length: steps + 1 }, (_, i) => ({ p: at(i / steps), r })), color, { sides: 5, round: 1, up: [0, 0, 1] });
  times(leaves, (i) => { const p = at((i + 0.5) / leaves); frond(b, { at: p, yaw: i % 2 ? 40 : -40, length: 0.34, width: 0.13, rise: 0, drop: 0.3, color: i % 2 ? P.leaf : P.lime, steps: 2 }); });
};
// Hanging strips make the bottom edge of every slide-under obstacle easy to see.
const fringe = (b, w, y0, z, colors, { n = 7, long = 0.34, jag = 0.12, d = 0.05 } = {}) => times(n, (i) => {
  const x = -w / 2 + ((i + 0.5) * w) / n, l = long - (i % 2) * jag;
  b.poly([[x - w / n / 2, y0, z], [x, y0 - l, z], [x + w / n / 2, y0, z]], colors[i % colors.length]);
  b.poly([[x + w / n / 2, y0, z - d], [x, y0 - l, z - d], [x - w / n / 2, y0, z - d]], dark(colors[i % colors.length], 0.15));
});

// Hanging heliconia flowers: a red and yellow wall from the branch down to one metre.
const curtain = (b, { from, to, top, n }) => times(n, (i) => {
  const w = (to - from) / n, x = from + (i + 0.5) * w, end = i % 2 ? 1.05 : 1.2, z = i % 2 ? 0.05 : -0.03, a = w * 0.72, mid = end + (top - end) * 0.42, c = i % 2 ? P.tomato : P.tangerine;
  const side = (s, paint) => { const q = [[x, top, z], [x + s * a, top - 0.35, z - 0.03], [x + s * a * 0.86, mid, z - 0.03], [x, mid - 0.12, z + 0.04]], tip = [[x, mid - 0.12, z + 0.04], [x + s * a * 0.86, mid, z - 0.03], [x, end, z]]; for (const [f, k] of [[q, paint], [tip, i % 2 ? P.butter : light(P.butter, 0.25)]]) { b.poly(s < 0 ? f : [...f].reverse(), k); b.poly((s < 0 ? [...f].reverse() : f).map(([p, y, d]) => [p, y, d - 0.05]), dark(k, 0.15)); } };
  side(-1, c); side(1, dark(c, 0.12));
});

// ---- running surface, the drop below it, and the banks ----
const rnd2 = (seed) => { const r = random(seed); return (a, b) => a + r() * (b - a); };
const flat = (b, x0, z0, x1, z1, y, color) => b.poly([[x0, y, z1], [x1, y, z1], [x1, y, z0], [x0, y, z0]], color);
// One lane tile, 2.2 x 4 and 0.6 thick with its top at y = 0. top paints a point on the surface.
const slabTile = (b, side, under, top) => {
  const [x, z] = [LANE / 2 + 0.002, 2.002]; // a hair over size, so no light leaks between tiles
  b.poly([[-x, -0.6, z], [x, -0.6, z], [x, -0.01, z], [-x, -0.01, z]], side); b.poly([[x, -0.6, -z], [-x, -0.6, -z], [-x, -0.01, -z], [x, -0.01, -z]], side);
  each((s) => b.poly([[s * x, -0.6, s * z], [s * x, -0.6, -s * z], [s * x, -0.01, -s * z], [s * x, -0.01, s * z]], under));
  top(b);
};
// The top of a tile with a slim darker line on both sides, which marks the lanes.
const surface = (b, color, line) => { const x = LANE / 2 + 0.002; flat(b, -x, -2.002, x, 2.002, 0, line); flat(b, -x + 0.035, -2.002, x - 0.035, 2.002, 0.004, color); };
const pebbles = (b, seed, color, n, y = 0.004) => { const r = rnd2(seed); times(n, () => { const [x, z, q] = [r(-0.9, 0.9), r(-1.7, 1.7), r(0.06, 0.15)]; b.poly(blob(q, Math.floor(r(1, 999)), { points: 5 }).map(([a, c]) => [x + a, y, z + c * 1.3]), color); }); };
const under = (b, color, extra = () => {}) => { flat(b, -TRACK, -2, TRACK, 2, -0.6, color); extra(b); };
// The right bank: a flat shelf for props, then hills. Heights repeat every 12 m so tiles join.
const bank = (b, { shelf, rise, seed, rows, bumps = 0.5, shelfY = 0, edge, steps = 6 }) => {
  const X = [3.24, 4.2, 6.6, 9.5, 12, 15, 19, 24];
  const loop = (x, z) => { const a = (z / 12) * Math.PI * 2; return noise([x * 0.33, Math.cos(a) * 1.3 + 7, Math.sin(a) * 1.3 + 7], seed); };
  const H = (i, j) => { const x = X[i], z = -6 + (j / steps) * 12; if (i < 4) return shelfY - (i ? 0 : 0.02); const k = (x - 9.5) / 14.5; return shelfY + rise(k) * (1 - bumps / 2 + bumps * 1.4 * loop(x, z)); };
  const V = (i, j) => { const wob = i > 0 && i < 7 ? (loop(X[i] + 40, -6 + (j / steps) * 12) - 0.5) * 0.9 : 0; return [X[i] + wob, H(i, j), -6 + (j / steps) * 12]; };
  for (let i = 0; i < 7; i++) times(steps, (j) => {
    const [a, c, d, e] = [V(i, j + 1), V(i + 1, j + 1), V(i + 1, j), V(i, j)];
    const paint = (...q) => { const [, y] = q.reduce((s, p) => s.map((v, k) => v + p[k] / 3), [0, 0, 0]); return i < 3 ? shelf(i, (i * 7 + j * 3) % 4) : rows((y - shelfY), (i * 5 + j * 3) % 4 / 4); };
    if ((i + j) % 2) { b.tri([a, c, d], paint(a, c, d)); b.tri([a, d, e], paint(a, d, e)); } else { b.tri([a, c, e], paint(a, c, e)); b.tri([c, d, e], paint(c, d, e)); }
  });
  edge?.(b);
};

// ---- 1. Jungle: a sunlit clay path between big leaves ----
const jungle = [
  ['path', 'Path tile', (b) => slabTile(b, dark(EARTH, 0.22), dark(EARTH, 0.3), (c) => {
    surface(c, EARTH, dark(EARTH, 0.1));
    [[-0.45, -1.1, 0.5], [0.5, 0.7, 0.42], [-0.6, 1.35, 0.3]].forEach(([x, z, r], i) => c.poly(blob(r, 11 + i, { points: 7 }).map(([a, d]) => [x + a, 0.003, z + d * 1.35]), light(EARTH, 0.14)));
    pebbles(c, 5, dark(EARTH, 0.14), 4, 0.006);
    each((s) => times(3, (i) => c.poly([[s * 1.1, 0.008, -1.5 + i * 1.35 + s * 0.35], [s * 1.1, 0.008, -1.12 + i * 1.35 + s * 0.35], [s * 0.93, 0.008, -1.3 + i * 1.35 + s * 0.35]][s > 0 ? 'slice' : 'reverse'](), GRASS)));
  })],
  ['under', 'Gap floor', (b) => under(b, dark(P.jungle, 0.35), () => { const r = rnd2(3); times(9, () => { const [x, z, q] = [r(-2.8, 2.8), r(-1.6, 1.6), r(0.2, 0.4)]; b.poly(blob(q, Math.floor(r(1, 99)), { points: 5 }).map(([a, c]) => [x + a, -0.595, z + c]), dark(P.jungle, 0.18)); }); })],
  ['side', 'Bank', (b) => bank(b, {
    seed: 4, rise: (k) => 7 * Math.pow(k, 1.15) + 0.35, shelf: (i, v) => [GRASS, mix(GRASS, P.leaf, 0.35), mix(GRASS, P.leaf, 0.6)][i], rows: (y, v) => mix(mix(P.leaf, P.jungle, Math.min(1, 0.2 + y * 0.11)), P.lime, v * 0.18),
    edge: (c) => { const r = rnd2(8); times(16, (i) => { const [x, z, h] = [r(3.32, 3.75), -5.7 + i * 0.74, r(0.16, 0.36)]; c.lathe([[0.1, 0], [0, h]], i % 3 ? P.leaf : P.lime, { at: [x, 0, z], rot: [r(-14, 14), r(0, 90), r(-6, 22)], sides: 4, smooth: false }); }); times(9, (i) => { const [x, z] = [r(3.6, 9), r(-5.6, 5.6)]; c.poly(blob(0.14, i, { points: 6, rough: 0.3 }).map(([a, d]) => [x + a, 0.02, z + d]), [P.white, P.butter, P.hibiscus][i % 3]); }); },
  })],
  ['low', 'Mossy log', (b) => {
    logX(b, { length: 2, r: 0.33, bark: mix(P.cocoa, P.clay, 0.3) });
    [[-0.45, 0.62, 0.02, 0.4], [0.2, 0.64, -0.03, 0.32]].forEach(([x, y, z, w]) => b.ball(1, MOSS, { at: [x, y, z], scale: [w, 0.09, 0.24], sides: 8, bands: 4 }));
    toadstool(b, { at: [0.68, 0.6, 0.06], h: 0.12, r: 0.14, dots: null, sides: 8 }); toadstool(b, { at: [-0.78, 0.6, 0.1], h: 0.1, r: 0.1, dots: null, sides: 7, cap: P.butter });
    b.cylinder(0.11, 0.3, P.cocoa, { at: [0.35, 0.42, 0.24], rot: [70, 0, 0], sides: 6, smooth: false }).lathe([[0.1, 0.305], [0, 0.305]], P.sand, { at: [0.35, 0.42, 0.24], rot: [70, 0, 0], sides: 6 });
  }],
  ['high', 'Vine swing', (b) => {
    each((s) => b.loft([{ p: [s * 0.98, 0, 0], r: 0.13 }, { p: [s * 0.93, 1.4, 0.03], r: 0.085 }, { p: [s * 0.95, 2.62, 0], r: 0.08 }], P.cocoa, { sides: 6, round: 1 }));
    logX(b, { length: 2.2, r: 0.17, y: 2.42, sides: 7 });
    curtain(b, { from: -1.0, to: 1.0, top: 2.42, n: 6 });
    bloom(b, { at: [-0.86, 2.5, 0.2], r: 0.26, rot: [70, 0, 0] }); bloom(b, { at: [0.62, 2.45, 0.2], r: 0.2, color: P.butter, heart: P.tomato, rot: [75, 0, 0] });
  }],
  ['tall', 'Snapper plant', (b) => {
    b.lathe([[0.62, 0], [0.8, 0.52], [0.86, 0.56], [0.84, 0.7], [0.7, 0.7]], P.clay, { sides: 10, smooth: false }).lathe([[0.72, 0.62], [0, 0.66]], P.cocoa, { sides: 10 });
    b.lathe([[0.7, 0.27], [0.755, 0.4]], P.butter, { sides: 10, smooth: false, scale: [1.015, 1, 1.015] });
    b.loft([{ p: [0, 0.6, 0], r: 0.17 }, { p: [0.16, 1.05, -0.12], r: 0.14 }, { p: [0.05, 1.55, -0.16], r: 0.13 }], P.leaf, { sides: 7, round: 1 });
    times(4, (i) => frond(b, { at: [0, 0.68, 0], yaw: 45 + i * 90, length: 1.02, width: 0.3, rise: 0.8, drop: 0.55, color: i % 2 ? P.leaf : P.lime, steps: 3 }));
    // Open jaws: two halves of a ball, with a pink mouth and blunt teeth.
    const jaw = (sign) => make((c) => { c.ball(0.72, sign > 0 ? P.tomato : dark(P.tomato, 0.1), { from: 0, sides: 12, bands: 4 }).lathe([[0.72, 0], [0, 0.02]].reverse(), P.hibiscus, { sides: 12 }); times(6, (i) => { const a = ((i - 2.5) / 6) * 3.3; c.cone(0.085, 0.2, P.white, { at: [Math.sin(a) * 0.6, 0.01, Math.cos(a) * 0.6], rot: [180, 0, 0], sides: 5 }); }); });
    const top = jaw(1), low = jaw(-1);
    top.tris.forEach((t) => { if (t.c[0] === P.hibiscus) { t.p = [t.p[0], t.p[2], t.p[1]]; t.n = t.n.map(() => [0, -1, 0]); } });
    low.tris.forEach((t) => { if (t.c[0] === P.hibiscus) { t.p = [t.p[0], t.p[2], t.p[1]]; t.n = t.n.map(() => [0, -1, 0]); } });
    b.add(top, { at: [0, 2.12, -0.12], rot: [-24, 0, 0] }); b.add(low, { at: [0, 1.98, -0.08], rot: [24 + 180, 180, 0], scale: [0.94, 0.72, 0.94] });
    [[-0.3, 2.62, 0.24], [0.28, 2.66, 0.2], [0, 2.8, -0.08]].forEach((at) => b.ball(0.12, P.cream, { at, scale: [1, 0.6, 1], rot: [35, 0, 0], sides: 6, bands: 3 }));
  }],
  ['wide-low', 'Fallen trunk', (b) => {
    logX(b, { length: 6.5, r: 0.37, bark: mix(P.cocoa, P.clay, 0.3), sides: 12 });
    [[-2.3, 0.6], [-0.7, 0.45], [1.5, 0.75]].forEach(([x, w]) => b.ball(1, MOSS, { at: [x, 0.7, 0], scale: [w, 0.09, 0.27], sides: 9, bands: 4 }));
    [[-1.5, 0.15], [0.45, 0.13], [2.6, 0.16]].forEach(([x, r], i) => toadstool(b, { at: [x, 0.68, 0.05], h: 0.13, r, sides: 9, dots: null, cap: [P.tomato, P.butter, P.tomato][i] }));
    [[-2.9, 25], [2.2, -20]].forEach(([x, a]) => b.cylinder(0.12, 0.34, P.cocoa, { at: [x, 0.46, 0.26], rot: [68, a, 0], sides: 6, smooth: false }).lathe([[0.11, 0.345], [0, 0.345]], P.sand, { at: [x, 0.46, 0.26], rot: [68, a, 0], sides: 6 }));
    times(4, (i) => frond(b, { at: [3.05, 0.6, 0], yaw: 20 + i * 80, length: 0.55, width: 0.16, rise: 0.4, drop: 0.3, color: i % 2 ? P.leaf : P.lime, steps: 2 }));
  }],
  ['wide-high', 'Vine curtain', (b) => {
    each((s) => { b.loft([{ p: [s * 3.2, 0, 0], r: 0.34 }, { p: [s * 3.12, 0.7, 0], r: 0.2 }, { p: [s * 3.1, 2.9, 0], r: 0.18 }], P.cocoa, { sides: 8, round: 1 }); b.rock(0.62, shaded(P.leaf), { at: [s * 3.12, 3.05, 0], detail: 2, bump: lump(3) }); });
    logX(b, { length: 6.3, r: 0.2, y: 2.5, sides: 8 });
    curtain(b, { from: -2.95, to: 2.95, top: 2.5, n: 14 });
    [[-2.1, P.hibiscus], [0.1, P.butter], [1.9, P.hibiscus]].forEach(([x, c]) => bloom(b, { at: [x, 2.55, 0.24], r: 0.28, color: c, heart: c === P.butter ? P.tomato : P.butter, rot: [75, 0, 0] }));
  }],
  ['palm', 'Palm', (b) => palm(b, { h: 5.2, seed: 2, fronds: 8 })],
  ['fig-tree', 'Giant fig tree', (b) => {
    b.loft([{ p: [0, 0, 0], r: 0.75 }, { p: [0, 1.1, 0], r: 0.42 }, { p: [0.1, 4.4, 0], r: 0.36 }], mix(P.cocoa, P.clay, 0.35), { sides: 7, round: 1 });
    times(4, (i) => b.loft([{ p: [Math.sin(i * 1.6 + 0.4) * 1.05, 0.02, Math.cos(i * 1.6 + 0.4) * 1.05], r: 0.1 }, { p: [Math.sin(i * 1.6 + 0.4) * 0.32, 1.35, Math.cos(i * 1.6 + 0.4) * 0.32], r: 0.17 }], P.cocoa, { sides: 5, round: 1 }));
    [[0, 5.3, 0, 1.75, P.leaf], [1.4, 4.7, 0.5, 1.1, P.jungle], [-1.35, 4.8, 0.2, 1.2, mix(P.leaf, P.lime, 0.35)]].forEach(([x, y, z, r, c], i) => b.rock(r, shaded(c), { at: [x, y, z], scale: [1, 0.74, 1], detail: 2, bump: lump(i + 5) }));
  }],
  ['fern', 'Fern', (b) => times(8, (i) => frond(b, { yaw: i * 45 + (i % 2) * 9, length: i % 2 ? 1.0 : 1.25, width: 0.2, rise: i % 2 ? 1.7 : 1.15, drop: i % 2 ? 0.75 : 0.85, color: i % 2 ? P.lime : P.leaf, steps: 3 }))],
  ['giant-bloom', 'Giant flower', (b) => {
    b.loft([{ p: [0, 0, 0], r: 0.09 }, { p: [0.1, 0.8, 0.05], r: 0.07 }, { p: [0, 1.55, 0.1], r: 0.07 }], P.leaf, { sides: 6, round: 1 });
    bloom(b, { at: [0, 1.6, 0.14], r: 0.85, petals: 6, rot: [42, 0, 0] });
    times(3, (i) => frond(b, { yaw: 60 + i * 120, length: 0.9, width: 0.26, rise: 0.8, drop: 0.5, color: P.leaf, steps: 3 }));
  }],
  ['toadstools', 'Toadstools', (b) => { toadstool(b, { h: 0.95, r: 0.62 }); toadstool(b, { at: [0.72, 0, 0.3], h: 0.5, r: 0.36 }); toadstool(b, { at: [-0.62, 0, 0.42], h: 0.34, r: 0.26, cap: P.tangerine }); }],
  ['bush', 'Leafy bush', (b) => { [[0, 0.45, 0, 0.72], [0.72, 0.3, 0.15, 0.5], [-0.68, 0.32, 0.1, 0.52]].forEach(([x, y, z, r], i) => b.rock(r, shaded([P.leaf, P.jungle, mix(P.leaf, P.lime, 0.4)][i]), { at: [x, y, z], detail: i ? 1 : 2, bump: lump(i + 2) })); bloom(b, { at: [0.2, 0.98, 0.42], r: 0.24, rot: [40, 0, 0], petals: 5 }); }],
];

// A rope-hung sheet that fills a gate from the beam down to one metre, front and back.
const sheet = (b, x0, x1, top, bottom, z, color, { stripe, sag = 0.06 } = {}) => {
  const n = stripe ? 4 : 1, m = (x0 + x1) / 2;
  times(n, (i) => { const [u, v] = [top + ((bottom - top) * i) / n, top + ((bottom - top) * (i + 1)) / n], c = i % 2 ? stripe : color, low = i === n - 1 ? sag : 0; const q = [[x0, v, z], [m, v - low, z + 0.06], [x1, v, z], [x1, u, z], [m, u, z + 0.06], [x0, u, z]]; for (const [f, s] of [[q, 0], [[...q].reverse(), 1]]) { const h = f.map(([x, y, d]) => [x, y, d - s * 0.03]); b.poly(h, s ? dark(c, 0.15) : c); } });
};
const barrel = (b, at, { r = 0.42, h = 0.95, wood = P.clay, hoop = P.slate, sides = 10 } = {}) => {
  b.lathe([[0, 0], [r * 0.82, 0], [r, h * 0.35], [r, h * 0.65], [r * 0.82, h], [0, h]], wood, { at, sides, smooth: false });
  for (const y of [0.18, 0.72]) b.lathe([[r * 0.94, h * y], [r * 0.99, h * (y + 0.12)]], hoop, { at, sides, smooth: false, scale: [1.03, 1, 1.03] });
};
const crate = (b, at, s, { wood = P.sand, trim = P.clay, yaw = 0 } = {}) => {
  const m = make((c) => { c.box(s * 0.94, s * 0.94, s * 0.94, wood, { at: [0, s * 0.03, 0], bevel: 0 }); for (const y of [0, 0.86]) each((q) => { c.box(s, s * 0.14, s * 0.06, trim, { at: [0, s * y, q * s * 0.47], bevel: 0 }); }); each((q) => c.box(s * 0.13, s, s * 0.06, trim, { at: [q * s * 0.435, 0, s * 0.475], bevel: 0 })); c.box(s * 1.05, s * 0.12, s * 0.05, trim, { at: [0, s * 0.42, s * 0.47], rot: [0, 0, 42], bevel: 0 }); });
  b.add(m, { at, rot: [0, yaw, 0] });
};
const pole = (b, x, h, r, color, { z = 0, foot = 1.25, sides = 6 } = {}) => b.lathe([[r * foot, 0], [r, h * 0.3], [r, h], [0, h + r * 0.5]], color, { at: [x, 0, z], sides });

// ---- 2. River: a boardwalk over bright water ----
const PLANK = mix(P.sand, P.clay, 0.3);
const river = [
  ['path', 'Boardwalk tile', (b) => slabTile(b, P.cocoa, dark(P.cocoa, 0.1), (c) => {
    flat(c, -1.102, -2.002, 1.102, 2.002, 0, P.cocoa);
    times(8, (i) => flat(c, -1.06, -1.96 + i * 0.5, 1.06, -1.96 + i * 0.5 + 0.43, 0.004, [PLANK, light(PLANK, 0.14), dark(PLANK, 0.07)][(i * 2) % 3]));
    times(4, (i) => each((s) => flat(c, s * 0.93 - 0.03, -1.77 + i, s * 0.93 + 0.03, -1.71 + i, 0.008, dark(P.clay, 0.4))));
  })],
  ['under', 'Gap floor', (b) => under(b, SEA, (c) => { const r = rnd2(12); times(7, (i) => { const [x, z] = [r(-2.6, 2.6), r(-1.6, 1.6)]; c.poly([[x - 0.45, -0.595, z], [x, -0.595, z + 0.09], [x + 0.45, -0.595, z], [x, -0.595, z - 0.05]], light(P.sky, 0.45)); }); })],
  ['side', 'Water and far shore', (b) => bank(b, {
    seed: 14, shelfY: -0.6, rise: (k) => (k < 0.1 ? 0 : 0.5 + 6 * Math.pow(k, 1.2)), shelf: (i, v) => [SEA, mix(SEA, P.sky, 0.18), mix(SEA, P.sky, 0.35)][i], rows: (y, v) => (y < 0.7 ? mix(P.sand, P.cream, v * 0.6) : mix(mix(P.leaf, P.lime, 0.35), P.jungle, Math.min(0.6, y * 0.08) + v * 0.1)),
    edge: (c) => {
      times(4, (i) => { const z = -4.5 + i * 3; c.loft([{ p: [3.5, -0.6, z], r: 0.12 }, { p: [3.5, 0.55, z], r: 0.11 }], P.cocoa, { sides: 6, round: 1 }); c.lathe([[0.135, 0.3], [0.135, 0.42]], P.cream, { at: [3.5, 0, z], sides: 6 }); });
      times(4, (i) => { const z0 = -4.5 + i * 3, pts = [0, 0.25, 0.5, 0.75, 1].map((t) => ({ p: [3.5, 0.36 - 0.55 * t * (1 - t), Math.min(6, z0 + t * 3)], r: 0.03 })); if (i < 3) c.loft(pts, P.sand, { sides: 4, round: 1, up: [0, 1, 0] }); });
      for (const [z0, z1, y0, y1] of [[4.5, 6, 0.36, 0.22], [-6, -4.5, 0.22, 0.36]]) c.loft([{ p: [3.5, y0, z0], r: 0.03 }, { p: [3.5, y1, z1], r: 0.03 }], P.sand, { sides: 4, round: 1, up: [0, 1, 0] });
      const r = rnd2(21); times(12, () => { const [x, z] = [r(4.4, 9), r(-5.5, 5.5)]; c.poly([[x - 0.5, -0.585, z], [x, -0.585, z + 0.1], [x + 0.5, -0.585, z], [x, -0.585, z - 0.06]], light(P.sky, 0.5)); });
    },
  })],
  ['low', 'Napping crocodile', (b) => {
    const croc = P.jungle;
    b.loft([{ p: [-0.98, 0.1, 0.12], r: [0.04, 0.05] }, { p: [-0.72, 0.2, 0], r: [0.1, 0.13] }, { p: [-0.35, 0.29, -0.03], r: [0.25, 0.25] }, { p: [0.1, 0.3, -0.02], r: [0.27, 0.27] }, { p: [0.36, 0.3, 0], r: [0.22, 0.24] }], croc, { sides: 10, up: [0, 1, 0], round: 2 });
    b.loft([{ p: [0.4, 0.31, 0.02], r: [0.22, 0.23] }, { p: [0.62, 0.27, 0.05], r: [0.18, 0.15] }, { p: [0.92, 0.23, 0.08], r: [0.15, 0.11] }], mix(croc, P.leaf, 0.35), { sides: 10, up: [0, 1, 0], round: 2 });
    times(6, (i) => b.cone(0.085, 0.17, P.lime, { at: [-0.68 + i * 0.19, [0.3, 0.44, 0.5, 0.54, 0.54, 0.52][i], -0.02], sides: 4, smooth: false }));
    each((s) => { b.ball(0.095, mix(croc, P.leaf, 0.35), { at: [0.45, 0.54, s * 0.11 + 0.02], sides: 8, bands: 4 }); b.box(0.12, 0.02, 0.02, P.ink, { at: [0.47, 0.53, 0.02 + s * 0.11 + 0.09 * Math.max(s, 0)], bevel: 0 }); b.ball(0.035, P.ink, { at: [1.0, 0.31, 0.08 + s * 0.06], sides: 5, bands: 3 }); });
    times(5, (i) => b.cone(0.03, 0.075, P.white, { at: [0.62 + i * 0.09, 0.25 - i * 0.006, 0.225 - i * 0.003], rot: [180, 0, 0], sides: 4 }));
    for (const x of [-0.42, 0.24]) b.ball(1, croc, { at: [x, 0.07, 0.27], scale: [0.12, 0.08, 0.17], sides: 7, bands: 3 });
  }],
  ['high', 'Washing line', (b) => {
    each((s) => pole(b, s * 1.0, 2.7, 0.075, P.clay)); vine(b, [-1.0, 2.6, 0], [1.0, 2.6, 0], 0.06, { r: 0.03, color: P.cream, steps: 4 });
    sheet(b, -0.93, -0.33, 2.55, 1.12, 0, P.tomato, { stripe: P.cream }); sheet(b, -0.3, 0.32, 2.52, 1.06, 0.03, P.butter); sheet(b, 0.35, 0.93, 2.55, 1.12, 0, P.ocean, { stripe: P.cream });
    [-0.85, -0.4, -0.2, 0.24, 0.43, 0.86].forEach((x) => b.box(0.05, 0.13, 0.09, P.clay, { at: [x, 2.49, 0.02], bevel: 0 }));
  }],
  ['tall', 'Barrel stack', (b) => {
    barrel(b, [-0.46, 0, 0], {}); barrel(b, [0.46, 0, 0.02], { wood: mix(P.clay, P.sand, 0.35) }); crate(b, [0, 0.95, 0], 0.88, { yaw: 9 }); barrel(b, [0.02, 1.83, 0], { r: 0.38, h: 0.86, wood: P.tomato, hoop: P.cream });
  }],
  ['wide-low', 'Beached canoe', (b) => {
    const prof = [[-3.2, 0.52, 0.03], [-2.7, 0.3, 0.2], [-1.6, 0.27, 0.34], [0, 0.26, 0.38], [1.6, 0.27, 0.34], [2.7, 0.3, 0.2], [3.2, 0.52, 0.03]];
    b.loft(prof.map(([x, y, r]) => ({ p: [x, y, 0], r: [r, Math.min(r, 0.27)] })), (t, u) => (u > 0.18 && u < 0.33 || u > 0.67 && u < 0.82 ? P.cream : P.tomato), { sides: 12, up: [0, 1, 0], round: 1 });
    b.ball(1, dark(P.cocoa, 0.2), { at: [0, 0.47, 0], scale: [2.5, 0.09, 0.27], sides: 12, bands: 4 });
    for (const x of [-1.5, 0, 1.5]) b.box(0.3, 0.07, 0.6, P.sand, { at: [x, 0.52, 0], bevel: 0.015 });
    b.loft([{ p: [-1.9, 0.62, 0.05], r: 0.035 }, { p: [1.3, 0.66, 0.1], r: 0.035 }], P.clay, { sides: 5, round: 1, up: [0, 1, 0] }); b.ball(1, P.butter, { at: [1.6, 0.67, 0.1], scale: [0.36, 0.04, 0.15], sides: 8, bands: 3 });
    each((s) => { b.ball(1, P.white, { at: [s * 2.72, 0.38, 0.19], scale: [0.11, 0.11, 0.05], sides: 9, bands: 4 }); b.ball(1, P.ink, { at: [s * 2.74, 0.38, 0.23], scale: [0.055, 0.06, 0.03], sides: 7, bands: 3 }); });
  }],
  ['wide-high', 'Harbour bunting', (b) => {
    each((s) => { pole(b, s * 3.2, 3.0, 0.13, P.clay, { sides: 7 }); b.ball(0.2, P.butter, { at: [s * 3.2, 3.12, 0], sides: 8, bands: 5 }); });
    b.loft([{ p: [-3.2, 2.7, 0], r: 0.07 }, { p: [3.2, 2.7, 0], r: 0.07 }], P.cocoa, { sides: 6, round: 1, up: [0, 1, 0] });
    const c = [[P.tomato, P.cream], [P.butter], [P.ocean, P.cream], [P.hibiscus], [P.lagoon, P.cream], [P.butter], [P.tomato, P.cream]];
    c.forEach(([a, stripe], i) => sheet(b, -3.05 + i * 0.872, -3.05 + i * 0.872 + 0.86, 2.68, i % 2 ? 1.06 : 1.14, i % 2 ? 0.03 : 0, a, { stripe }));
  }],
  ['mangrove', 'Mangrove', (b) => {
    times(6, (i) => { const a = i * 1.05; b.loft([{ p: [Math.sin(a) * 1.0, -0.1, Math.cos(a) * 1.0], r: 0.07 }, { p: [Math.sin(a) * 0.75, 0.9, Math.cos(a) * 0.75], r: 0.08 }, { p: [0, 1.7, 0], r: 0.12 }], P.cocoa, { sides: 5, round: 1 }); });
    b.loft([{ p: [0, 1.5, 0], r: 0.24 }, { p: [0.15, 3.0, 0], r: 0.18 }], P.cocoa, { sides: 6, round: 1 });
    [[0, 3.7, 0, 1.35, P.leaf], [1.15, 3.25, 0.4, 0.85, mix(P.leaf, P.lime, 0.4)], [-1.05, 3.3, 0.2, 0.9, P.jungle]].forEach(([x, y, z, r, c], i) => b.rock(r, shaded(c), { at: [x, y, z], scale: [1, 0.66, 1], bump: lump(i + 20) }));
  }],
  ['reeds', 'Bulrushes', (b) => { const r = rnd2(5); times(6, (i) => { const [x, z, h] = [r(-0.6, 0.6), r(-0.5, 0.5), r(1.3, 2.3)], tilt = x * 0.25; b.loft([{ p: [x, -0.1, z], r: 0.035 }, { p: [x + tilt, h, z], r: 0.025 }], P.leaf, { sides: 4, round: 1 }); if (i % 3) b.loft([{ p: [x + tilt, h, z], r: 0.075 }, { p: [x + tilt * 1.15, h + 0.36, z], r: 0.075 }], P.cocoa, { sides: 6, round: 1 }); }); times(5, (i) => frond(b, { at: [r(-0.4, 0.4), 0, r(-0.3, 0.3)], yaw: i * 72, length: 0.9, width: 0.1, rise: 2.0, drop: 0.7, color: i % 2 ? P.lime : P.leaf, steps: 3 })); }],
  ['lily-pads', 'Lily pads', (b) => {
    const pad = (x, z, r, yaw, c) => { const pts = Array.from({ length: 10 }, (_, i) => { const a = 0.3 + (i / 9) * 5.7; return [Math.sin(a) * r, Math.cos(a) * r]; }); b.slab([[0, 0], ...pts], 0.05, c, { side: dark(c), at: [x, 0.02, z], rot: [0, yaw, 0] }); };
    pad(0, 0, 0.95, 20, P.leaf); pad(1.25, 0.65, 0.6, 140, mix(P.leaf, P.lime, 0.5)); pad(-1.05, 0.75, 0.68, 250, mix(P.leaf, P.lime, 0.3)); pad(0.35, 1.35, 0.42, 80, P.jungle);
    times(8, (i) => { const a = i * 45, o = i % 2; b.ball(1, o ? P.hibiscus : light(P.hibiscus, 0.5), { at: [Math.sin((a * Math.PI) / 180) * 0.24, 0.24, Math.cos((a * Math.PI) / 180) * 0.24], scale: [0.11, 0.06, 0.26], rot: [o ? -62 : -34, a, 0], sides: 6, bands: 3 }); }); b.ball(0.13, P.butter, { at: [0, 0.24, 0], sides: 7, bands: 4 });
  }],
  ['stilt-hut', 'Stilt hut', (b) => {
    for (const x of [-1, 1]) for (const z of [-0.85, 0.85]) b.box(0.18, 1.7, 0.18, P.cocoa, { at: [x, -0.15, z], bevel: 0 });
    b.box(2.9, 0.16, 2.5, P.sand, { at: [0, 1.5, 0], bevel: 0 }).box(2.3, 1.5, 1.9, P.butter, { at: [0, 1.66, 0], bevel: 0 });
    b.box(0.6, 1.1, 0.06, P.lagoon, { at: [-0.35, 1.66, 0.96], bevel: 0 }).box(0.5, 0.5, 0.06, dark(P.cocoa, 0.3), { at: [0.6, 2.2, 0.96], bevel: 0 }).box(0.62, 0.1, 0.16, P.tomato, { at: [0.6, 2.1, 1.0], bevel: 0 });
    b.lathe([[1.98, 3.0], [1.35, 3.65], [0.6, 4.25], [0, 4.7]], (p) => (p[1] > 4.2 ? P.clay : p[1] > 3.6 ? P.sand : mix(P.sand, P.clay, 0.35)), { sides: 8, smooth: false }).lathe([[0, 3.02], [1.98, 3.0]], P.cocoa, { sides: 8, smooth: false });
    times(4, (i) => b.box(0.5, 0.06, 0.09, P.clay, { at: [-0.35, 0.2 + i * 0.36, 1.3], bevel: 0 })); each((s) => b.box(0.07, 1.65, 0.07, P.clay, { at: [-0.35 + s * 0.27, -0.1, 1.28], bevel: 0 }));
  }],
  ['flamingo', 'Flamingo', (b) => {
    const pink = P.hibiscus;
    b.loft([{ p: [0.06, -0.05, 0], r: 0.03 }, { p: [0.06, 0.95, 0], r: 0.03 }], P.tangerine, { sides: 5, round: 1 }); b.loft([{ p: [-0.07, 0.95, 0], r: 0.03 }, { p: [-0.09, 0.55, 0.16], r: 0.03 }, { p: [-0.05, 0.6, -0.1], r: 0.03 }], P.tangerine, { sides: 5, round: 1 });
    b.ball(1, pink, { at: [0, 1.15, -0.05], scale: [0.27, 0.27, 0.43], rot: [18, 0, 0], sides: 11, bands: 7 }); b.loft([{ p: [0, 1.2, -0.35], r: [0.13, 0.09] }, { p: [0, 1.1, -0.66], r: [0.04, 0.03] }], light(pink, 0.35), { sides: 7, round: 1, up: [0, 1, 0] });
    b.loft([{ p: [0, 1.25, 0.26], r: 0.1 }, { p: [0, 1.45, 0.46], r: 0.075 }, { p: [0, 1.72, 0.42], r: 0.065 }, { p: [0, 1.95, 0.3], r: 0.065 }, { p: [0, 2.12, 0.38], r: 0.08 }], pink, { sides: 7, round: 2, up: [1, 0, 0] }); b.ball(0.14, pink, { at: [0, 2.13, 0.43], sides: 9, bands: 6 });
    b.loft([{ p: [0, 2.12, 0.53], r: 0.065 }, { p: [0, 2.07, 0.66], r: 0.055 }], P.cream, { sides: 6, round: 1, up: [1, 0, 0] }); b.loft([{ p: [0, 2.07, 0.67], r: 0.055 }, { p: [0, 1.95, 0.73], r: 0.025 }], P.ink, { sides: 6, round: 1, up: [1, 0, 0] }); each((s) => { b.ball(0.03, P.ink, { at: [s * 0.125, 2.17, 0.47], sides: 5, bands: 3 }); b.ball(1, light(pink, 0.22), { at: [s * 0.22, 1.18, -0.12], scale: [0.08, 0.18, 0.32], rot: [18, 0, 0], sides: 8, bands: 4 }); });
  }],
  ['river-rocks', 'River rocks', (b) => { rockAt(b, 0.85, P.slate, [0, 0.25, 0], 3); rockAt(b, 0.5, mix(P.slate, P.stone, 0.4), [1.0, 0.12, 0.3], 7); rockAt(b, 0.38, P.slate, [-0.95, 0.1, 0.45], 9, [1, 0.7, 1], 1); b.ball(1, MOSS, { at: [-0.05, 0.83, 0], scale: [0.5, 0.1, 0.42], sides: 8, bands: 4 }); }],
];

// ---- 3. Ruins: pink evening light on carved stone ----
const GOLDGRASS = mix(mix(P.leaf, P.lime, 0.5), P.butter, 0.28);
// A carved face plate w wide and h tall, standing on y = 0 and facing +z.
const face = (b, w, h, z, { stone = RUIN, eye: iris = P.lagoon, teeth = 4, brow = P.tomato } = {}) => {
  each((s) => { b.box(w * 0.26, h * 0.22, 0.09, dark(stone, 0.45), { at: [s * w * 0.24, h * 0.5, z], bevel: 0 }); b.box(w * 0.13, h * 0.15, 0.07, iris, { at: [s * w * 0.22, h * 0.52, z + 0.045], bevel: 0, glow: 0.35 }); b.box(w * 0.34, h * 0.09, 0.14, brow, { at: [s * w * 0.24, h * 0.74, z], rot: [0, 0, s * 9], bevel: 0 }); });
  b.box(w * 0.16, h * 0.27, 0.2, light(stone, 0.18), { at: [0, h * 0.38, z], bevel: 0, top: 0.7 }); b.box(w * 0.62, h * 0.2, 0.09, dark(stone, 0.45), { at: [0, h * 0.1, z], bevel: 0 });
  times(teeth, (i) => b.box((w * 0.5) / teeth, h * 0.1, 0.07, P.cream, { at: [((i + 0.5) / teeth - 0.5) * w * 0.58, h * 0.19, z + 0.04], bevel: 0 }));
};
const drum = (b, at, r, h, color, { sides = 10, rot, moss } = {}) => b.lathe([[0, 0], [r * 0.95, 0], [r, h * 0.12], [r, h * 0.88], [r * 0.95, h], [0, h]], moss ? (p) => (p[1] > h * 0.8 ? MOSS : color) : color, { at, sides, smooth: false, rot });
const ruins = [
  ['path', 'Flagstone tile', (b) => slabTile(b, dark(RUIN, 0.25), dark(RUIN, 0.35), (c) => {
    flat(c, -1.102, -2.002, 1.102, 2.002, 0, dark(RUIN, 0.3));
    const S = [[-1.05, -1.96, 0.12, -0.72], [0.18, -1.96, 1.05, -0.95], [-1.05, -0.66, -0.3, 0.7], [-0.24, -0.66, 0.5, 0.55], [0.56, -0.89, 1.05, 0.55], [-1.05, 0.76, 0.02, 1.96], [0.08, 0.61, 1.05, 1.96]];
    S.forEach(([x0, z0, x1, z1], i) => flat(c, x0, z0, x1, z1, 0.004, [light(RUIN, 0.2), RUIN, light(RUIN, 0.32)][(i * 5) % 3]));
    [[0.6, 0.6, 0.2], [-0.95, -0.62, 0.17]].forEach(([x, z, r], i) => c.poly(blob(r, 50 + i, { points: 6 }).map(([a, d]) => [Math.max(-1.05, Math.min(1.05, x + a)), 0.009, z + d]), MOSS));
  })],
  ['under', 'Gap floor', (b) => under(b, mix(P.orchid, P.ink, 0.6), (c) => { const r = rnd2(6); times(7, () => { const [x, z, q] = [r(-2.7, 2.7), r(-1.5, 1.5), r(0.2, 0.45)]; c.poly(blob(q, Math.floor(r(1, 99)), { points: 5 }).map(([a, d]) => [x + a, -0.595, z + d]), mix(P.orchid, P.ink, 0.45)); }); })],
  ['side', 'Bank', (b) => bank(b, {
    seed: 24, rise: (k) => 0.3 + Math.floor(k * 4.2) * 1.5 + k, bumps: 0.25, shelf: (i, v) => [GOLDGRASS, mix(GOLDGRASS, P.leaf, 0.25), mix(GOLDGRASS, P.leaf, 0.4)][i], rows: (y, v) => mix(v > 0.45 ? mix(RUIN, P.orchid, 0.12) : mix(P.leaf, P.jungle, 0.25), GOLDGRASS, 0.25 + v * 0.2),
    edge: (c) => { const r = rnd2(4); times(8, (i) => { const h = [0.34, 0.22, 0.4, 0.28][i % 4]; c.box(0.42, h, 1.24, [light(RUIN, 0.15), RUIN][i % 2], { at: [3.56, 0, -5.25 + i * 1.5], bevel: 0.04, rot: [0, r(-4, 4), 0] }); }); times(10, (i) => { const [x, z] = [r(4.2, 9), r(-5.6, 5.6)]; c.poly(blob(0.15, i, { points: 6, rough: 0.3 }).map(([a, d]) => [x + a, 0.02, z + d]), [P.hibiscus, light(P.hibiscus, 0.5), P.white][i % 3]); }); },
  })],
  ['low', 'Fallen column', (b) => {
    b.add(make((c) => { drum(c, [0, 0, 0], 0.34, 0.62, light(RUIN, 0.15)); drum(c, [0, 0.66, 0.01], 0.32, 0.6, RUIN); drum(c, [0.02, 1.3, -0.02], 0.34, 0.5, light(RUIN, 0.2)); c.box(0.78, 0.16, 0.78, P.tomato, { at: [0, 1.82, 0], bevel: 0.03 }); }), { at: [-0.98, 0.34, 0], rot: [0, 0, -90] });
    b.ball(1, MOSS, { at: [-0.62, 0.66, 0], scale: [0.27, 0.07, 0.2], sides: 7, bands: 4 }); b.ball(1, MOSS, { at: [0.35, 0.66, 0.02], scale: [0.18, 0.06, 0.17], sides: 7, bands: 4 }); rockAt(b, 0.17, RUIN, [0.25, 0.08, 0.42], 4, [1, 0.8, 1], 1); rockAt(b, 0.13, RUIN, [-0.55, 0.06, 0.4], 6, [1, 0.8, 1], 1);
  }],
  ['high', 'Stone mask gate', (b) => {
    each((s) => { drum(b, [s * 0.95, 0, 0], 0.15, 1.1, light(RUIN, 0.12), { sides: 7 }); drum(b, [s * 0.95, 1.12, 0], 0.14, 1.5, RUIN, { sides: 7 }); });
    b.box(1.72, 1.36, 0.26, light(RUIN, 0.1), { at: [0, 1.2, 0], bevel: 0.05 }); b.add(make((c) => face(c, 1.62, 1.3, 0.13)), { at: [0, 1.22, 0] }); b.box(2.2, 0.26, 0.5, P.tomato, { at: [0, 2.56, 0], bevel: 0.05 }).box(1.2, 0.2, 0.42, P.butter, { at: [0, 2.8, 0], bevel: 0.04 });
    fringe(b, 1.66, 1.21, 0.1, [P.butter, P.tomato], { n: 7, long: 0.16, jag: 0.03, d: 0.15 });
  }],
  ['tall', 'Totem', (b) => {
    b.box(1.6, 0.22, 1.15, RUIN, { bevel: 0.05 }).box(1.4, 0.95, 0.95, light(RUIN, 0.12), { at: [0, 0.2, 0], bevel: 0.06 }); b.add(make((c) => face(c, 1.3, 0.92, 0.475, { teeth: 4 })), { at: [0, 0.2, 0] });
    b.box(1.22, 0.85, 0.85, P.lagoon, { at: [0, 1.14, 0], bevel: 0.06 }); b.add(make((c) => face(c, 1.12, 0.82, 0.425, { stone: P.lagoon, eye: P.butter, brow: P.butter, teeth: 0 })), { at: [0, 1.15, 0] });
    b.box(1.02, 0.72, 0.72, P.tomato, { at: [0, 1.98, 0], bevel: 0.05 }); b.add(make((c) => face(c, 0.94, 0.7, 0.36, { stone: P.tomato, eye: P.white, brow: P.cream, teeth: 3 })), { at: [0, 1.99, 0] });
    each((s) => b.box(0.62, 0.26, 0.14, P.butter, { at: [s * 0.62, 2.28, 0], rot: [0, 0, s * 28], bevel: 0.02 })); times(3, (i) => b.box(0.16, 0.42 + (i === 1 ? 0.16 : 0), 0.1, [P.lagoon, P.hibiscus, P.lagoon][i], { at: [(i - 1) * 0.24, 2.66, 0], rot: [0, 0, -(i - 1) * 16], bevel: 0, top: 0.6 }));
  }],
  ['wide-low', 'Broken wall', (b) => {
    const row = (y, h, list) => list.forEach(([x, w], i) => b.box(w - 0.04, h, 0.56 - (i % 2) * 0.05, [light(RUIN, 0.16), RUIN, light(RUIN, 0.28), mix(RUIN, P.orchid, 0.12)][(i * 3 + (y ? 1 : 0)) % 4], { at: [x, y, (i % 3 - 1) * 0.02], bevel: 0.035 }));
    row(0, 0.38, [[-2.85, 0.9], [-1.9, 1.0], [-0.85, 1.1], [0.2, 1.0], [1.2, 1.0], [2.15, 0.9], [2.95, 0.7]]); row(0.39, 0.33, [[-2.95, 0.7], [-2.1, 1.0], [-0.4, 1.0], [0.6, 1.0], [2.1, 0.8]]);
    [[-2.1, 0.74, 0.32], [0.55, 0.74, 0.36], [1.35, 0.4, 0.26]].forEach(([x, y, w]) => b.ball(1, MOSS, { at: [x, y, 0], scale: [w, 0.07, 0.24], sides: 7, bands: 4 })); b.box(0.46, 0.3, 0.06, P.tomato, { at: [-0.4, 0.4, 0.27], bevel: 0 }).box(0.26, 0.12, 0.05, P.butter, { at: [-0.4, 0.49, 0.29], bevel: 0 }); rockAt(b, 0.2, RUIN, [1.55, 0.1, 0.42], 4, [1, 0.8, 1], 1); rockAt(b, 0.15, RUIN, [-1.45, 0.08, 0.42], 8, [1, 0.8, 1], 1);
  }],
  ['wide-high', 'Sun gate', (b) => {
    each((s) => { b.box(0.62, 0.3, 0.72, RUIN, { at: [s * 3.1, 0, 0], bevel: 0.04 }).box(0.44, 2.4, 0.5, light(RUIN, 0.12), { at: [s * 3.1, 0.28, 0], bevel: 0.05 }); });
    b.box(5.8, 1.3, 0.3, light(RUIN, 0.1), { at: [0, 1.24, 0], bevel: 0.05 }).box(6.8, 0.3, 0.62, P.tomato, { at: [0, 2.56, 0], bevel: 0.05 }).box(4.4, 0.24, 0.5, RUIN, { at: [0, 2.84, 0], bevel: 0.04 });
    b.add(make((c) => face(c, 1.7, 1.24, 0.15)), { at: [0, 1.27, 0] }); each((s) => { b.cylinder(0.44, 0.1, P.butter, { at: [s * 1.85, 1.92, 0.14], rot: [90, 0, 0], sides: 12 }).cylinder(0.24, 0.05, P.tomato, { at: [s * 1.85, 1.92, 0.23], rot: [90, 0, 0], sides: 10 }); });
    times(9, (i) => { const a = Math.PI * (i / 8); b.box(0.16, 0.42, 0.12, i % 2 ? P.butter : P.tangerine, { at: [Math.cos(a) * 0.5, 3.02 + Math.sin(a) * 0.5, 0], rot: [0, 0, (a * 180) / Math.PI - 90], bevel: 0, top: 0.5 }); }); b.ball(0.5, P.butter, { at: [0, 3.05, 0], from: 0, scale: [1, 1, 0.4], sides: 10, bands: 4 });
    fringe(b, 5.7, 1.25, 0.12, [P.butter, P.tomato], { n: 21, long: 0.19, jag: 0.03, d: 0.2 });
  }],
  ['broken-column', 'Broken column', (b) => { b.box(1.2, 0.26, 1.2, RUIN, { bevel: 0.04 }); drum(b, [0, 0.26, 0], 0.44, 0.9, light(RUIN, 0.15)); drum(b, [0.03, 1.18, 0], 0.42, 0.9, RUIN); drum(b, [-0.02, 2.1, 0.02], 0.43, 0.6, light(RUIN, 0.2), { moss: true }); times(3, (i) => frond(b, { at: [0, 2.7, 0], yaw: 30 + i * 120, length: 0.85, width: 0.13, rise: 0.4, drop: 1.0, color: i % 2 ? P.lime : P.leaf, steps: 3 })); }],
  ['temple', 'Stepped temple', (b) => {
    [[5.0, 1.0], [3.9, 1.0], [2.8, 1.0]].forEach(([w, h], i) => { b.box(w, h, w, [RUIN, light(RUIN, 0.12), RUIN][i], { at: [0, i, 0], bevel: 0.06, top: 0.95 }); b.box(w * 0.97, 0.12, w * 0.97, MOSS, { at: [0, i + 0.92, 0], bevel: 0 }); });
    b.box(1.9, 1.15, 1.9, light(RUIN, 0.2), { at: [0, 3.02, 0], bevel: 0.04 }).box(0.7, 0.85, 0.08, dark(P.orchid, 0.5), { at: [0, 3.04, 0.95], bevel: 0 }).box(2.3, 0.32, 2.3, P.tomato, { at: [0, 4.15, 0], bevel: 0.05 }).box(1.4, 0.4, 1.4, P.butter, { at: [0, 4.45, 0], bevel: 0.05, top: 0.7 });
    times(9, (i) => b.box(1.1, 0.34, 0.36, light(RUIN, 0.3), { at: [0, i * 0.335, 2.75 - i * 0.215], bevel: 0 }));
  }],
  ['stone-head', 'Stone head', (b) => { b.box(1.5, 1.9, 1.35, RUIN, { bevel: 0.2, rot: [-4, 0, 3] }); b.add(make((c) => face(c, 1.36, 1.75, 0.67, { brow: dark(RUIN, 0.18), teeth: 0, eye: P.cream })), { at: [0, 0.08, 0], rot: [-4, 0, 3] }); b.ball(1, MOSS, { at: [-0.1, 1.86, 0], scale: [0.72, 0.16, 0.66], sides: 9, bands: 4 }); times(3, (i) => bloom(b, { at: [-0.4 + i * 0.36, 2.0, 0.3 - (i % 2) * 0.3], r: 0.17, petals: 5, rot: [35, 0, 0] })); }],
  ['blossom-tree', 'Blossom tree', (b) => {
    b.loft([{ p: [0, 0, 0], r: 0.36 }, { p: [0.12, 1.0, 0], r: 0.22 }, { p: [-0.05, 2.4, 0], r: 0.17 }], P.cocoa, { sides: 6, round: 1 }); b.loft([{ p: [0.05, 1.5, 0], r: 0.12 }, { p: [1.0, 2.5, 0.2], r: 0.08 }], P.cocoa, { sides: 5, round: 1 });
    [[0, 3.2, 0, 1.3, P.hibiscus], [1.2, 2.85, 0.35, 0.85, light(P.hibiscus, 0.4)], [-1.05, 2.8, 0.25, 0.95, light(P.hibiscus, 0.2)]].forEach(([x, y, z, r, c], i) => b.rock(r, shaded(c, 0.1, 0.25), { at: [x, y, z], scale: [1, 0.72, 1], bump: lump(i + 30) }));
  }],
  ['urns', 'Painted urns', (b) => { const urn = (x, z, s, c, d) => b.lathe([[0.2, 0], [0.42, 0.35], [0.46, 0.6], [0.34, 0.86], [0.2, 1.0], [0.2, 1.1], [0.28, 1.2], [0.22, 1.2], [0, 1.05]], (p) => (p[1] > 0.38 && p[1] < 0.62 ? d : c), { at: [x, 0, z], scale: s, sides: 11, smooth: false }); urn(0, 0, 1.15, P.tomato, P.cream); urn(0.86, 0.32, 0.8, P.lagoon, P.butter); urn(-0.74, 0.4, 0.66, P.butter, P.tomato); }],
  ['archway', 'Old archway', (b) => { each((s) => { b.box(0.8, 0.3, 0.9, RUIN, { at: [s * 1.3, 0, 0], bevel: 0.04 }).box(0.6, 2.3, 0.7, light(RUIN, 0.14), { at: [s * 1.3, 0.28, 0], bevel: 0.05 }); }); times(7, (i) => { const a = (Math.PI * (i + 0.5)) / 7; b.box(0.62, 0.62, 0.7, i === 3 ? P.tomato : i % 2 ? RUIN : light(RUIN, 0.22), { at: [Math.cos(a) * 1.3 + Math.sin(-0) , 2.55 + Math.sin(a) * 1.3 - 0.31, 0], bevel: 0.04, rot: [0, 0, 0] }); }); b.ball(1, MOSS, { at: [0.1, 4.2, 0], scale: [0.7, 0.13, 0.36], sides: 8, bands: 4 }); vine(b, [-1.2, 3.4, 0.4], [-1.35, 0.9, 0.4], -0.1, { r: 0.035, leaves: 4, steps: 4 }); }],
];

// ---- 4. Canyon: striped red cliffs under a blue sky ----
const DUST = mix(P.sand, P.tangerine, 0.28), strata = (y) => [RED, light(RED, 0.25), P.tangerine, dark(RED, 0.14), mix(P.sand, RED, 0.35)][Math.abs(Math.floor(y / 0.95)) % 5];
const saguaro = (b, { h = 3, r = 0.3, arms = [[1, 1.1, 1.0], [-1, 1.5, 0.7]], color = P.jungle } = {}) => {
  const ridge = (t, u) => (Math.floor(u * 10) % 2 ? color : light(color, 0.12));
  b.loft([{ p: [0, 0, 0], r: r * 0.9 }, { p: [0, h * 0.5, 0], r }, { p: [0, h, 0], r: r * 0.85 }], ridge, { sides: 10, round: 2 });
  arms.forEach(([s, y, up]) => b.loft([{ p: [s * r * 0.6, y, 0], r: r * 0.55 }, { p: [s * r * 2.1, y + 0.08, 0], r: r * 0.6 }, { p: [s * r * 2.45, y + 0.42, 0], r: r * 0.6 }, { p: [s * r * 2.45, y + 0.42 + up, 0], r: r * 0.52 }], ridge, { sides: 8, round: 2 }));
};
const canyon = [
  ['path', 'Dust tile', (b) => slabTile(b, RED, dark(RED, 0.15), (c) => {
    surface(c, DUST, dark(DUST, 0.12)); [[-0.5, 1.1, 0.42], [0.45, -0.9, 0.46]].forEach(([x, z, r], i) => c.poly(blob(r, 71 + i, { points: 7 }).map(([a, d]) => [x + a, 0.005, z + d * 1.5]), light(DUST, 0.22)));
    c.poly([[-0.2, 0.007, 0.2], [0.05, 0.007, 0.28], [0.42, 0.007, 0.62], [0.03, 0.007, 0.36]], dark(DUST, 0.22)); c.poly([[0.5, 0.007, 1.55], [0.62, 0.007, 1.5], [0.8, 0.007, 1.15], [0.58, 0.007, 1.42]], dark(DUST, 0.22)); pebbles(c, 15, RED, 5, 0.009);
  })],
  ['under', 'Gap floor', (b) => under(b, dark(RED, 0.55), (c) => { times(5, (i) => flat(c, -3.3, -1.75 + i * 0.8, 3.3, -1.45 + i * 0.8, -0.595, dark(RED, 0.45))); })],
  ['side', 'Bank and cliffs', (b) => bank(b, {
    seed: 34, steps: 8, bumps: 0.3, rise: (k) => 0.2 + Math.min(1, k * 1.9) * 8.2 + k * 1.5, shelf: (i, v) => [mix(DUST, P.sand, 0.4), mix(DUST, RED, 0.12), mix(DUST, RED, 0.28)][i], rows: (y) => strata(y),
    edge: (c) => { const r = rnd2(9); times(11, (i) => rockAt(c, r(0.12, 0.3), i % 2 ? RED : light(RED, 0.25), [r(3.4, 3.85), 0.04, -5.6 + i * 1.08], i, [1, 0.75, 1], 1)); },
  })],
  ['low', 'Road barrier', (b) => {
    each((s) => { b.box(0.13, 0.8, 0.13, P.cocoa, { at: [s * 0.78, 0, 0.12], rot: [-20, 0, 0], bevel: 0 }).box(0.13, 0.8, 0.13, P.cocoa, { at: [s * 0.78, 0, -0.12], rot: [20, 0, 0], bevel: 0 }); });
    for (const [y, z] of [[0.46, 0.17], [0.14, 0.27]]) times(6, (i) => b.box(2 / 6, 0.24, 0.09, i % 2 ? P.cream : P.tomato, { at: [-1 + ((i + 0.5) * 2) / 6, y, z - 0.04], bevel: 0 }));
    each((s) => b.ball(0.1, P.butter, { at: [s * 0.78, 0.79, 0.04], sides: 8, bands: 5, glow: 0.7 }));
  }],
  ['high', 'Mine sign', (b) => {
    each((s) => b.box(0.2, 2.75, 0.22, P.cocoa, { at: [s * 0.97, 0, 0], bevel: 0.03 })); b.box(2.5, 0.24, 0.28, P.cocoa, { at: [0, 2.6, 0], bevel: 0.03 }); each((s) => b.box(0.1, 0.62, 0.1, P.cocoa, { at: [s * 0.86, 2.18, 0], rot: [0, 0, s * 42], bevel: 0 }));
    times(4, (i) => b.box(1.7, 0.33, 0.12, [P.butter, light(P.butter, 0.2)][i % 2], { at: [0, 1.12 + i * 0.35, 0], bevel: 0.02, rot: [0, 0, [1, -1.2, 0.6, -0.8][i]] }));
    // A big "duck" arrow.
    b.poly([[0, 1.24, 0.09], [0.42, 1.74, 0.09], [-0.42, 1.74, 0.09]], P.tomato); b.box(0.32, 0.5, 0.04, P.tomato, { at: [0, 1.73, 0.07], bevel: 0 }); each((s) => b.box(0.045, 0.3, 0.045, P.slate, { at: [s * 0.62, 2.46, 0], bevel: 0 }));
  }],
  ['tall', 'Balancing rocks', (b) => { [[0, 0.36, 0, 0.92, 0.5], [0.08, 1.02, 0, 0.62, 0.62], [-0.08, 1.62, 0, 0.74, 0.5], [0.04, 2.2, 0, 0.56, 0.62], [0, 2.7, 0, 0.42, 0.66]].forEach(([x, y, z, r, s], i) => b.rock(r, shaded(strata(i * 0.95)), { at: [x, y, z], scale: [1, s, 0.85], bump: lump(i + 40, 0.24) })); }],
  ['wide-low', 'Rail fence', (b) => { times(5, (i) => b.box(0.2, 0.84, 0.2, P.cocoa, { at: [-3.1 + i * 1.55, 0, 0], bevel: 0.03, top: 0.85 })); times(4, (i) => { const x = -2.32 + i * 1.55; b.box(1.62, 0.17, 0.1, i % 2 ? P.cream : P.tomato, { at: [x, 0.5, 0.08], rot: [0, 0, i % 2 ? 2 : -2], bevel: 0.02 }).box(1.62, 0.17, 0.1, i % 2 ? P.tomato : P.cream, { at: [x, 0.2, 0.08], rot: [0, 0, i % 2 ? -2 : 2], bevel: 0.02 }); }); b.torus(0.2, 0.035, P.sand, { at: [1.55, 0.62, 0.14], rot: [80, 0, 0], sides: 12, tube: 5 }); each((s) => rockAt(b, 0.24, RED, [s * 2.7, 0.08, 0.3], 5, [1, 0.8, 1], 1)); }],
  ['wide-high', 'Trestle bridge', (b) => {
    each((s) => { b.box(0.26, 2.9, 0.26, P.cocoa, { at: [s * 3.15, 0, 0], bevel: 0.03 }).box(0.13, 1.1, 0.13, P.cocoa, { at: [s * 2.72, 2.0, 0], rot: [0, 0, s * 45], bevel: 0 }); }); b.box(6.9, 0.26, 0.5, P.cocoa, { at: [0, 2.8, 0], bevel: 0.03 }); times(11, (i) => b.box(0.24, 0.1, 0.95, P.sand, { at: [-3.1 + i * 0.62, 3.06, 0], bevel: 0 })); each((s) => b.box(6.7, 0.09, 0.09, P.slate, { at: [0, 3.16, s * 0.26], bevel: 0 }));
    times(3, (i) => { const x = -1.94 + i * 1.94; b.box(1.86, 1.5, 0.12, [P.butter, light(P.butter, 0.2), P.butter][i], { at: [x, 1.12, 0], bevel: 0.03 }); b.poly([[x, 1.26, 0.08], [x + 0.44, 1.8, 0.08], [x - 0.44, 1.8, 0.08]], P.tomato); b.box(0.34, 0.5, 0.04, P.tomato, { at: [x, 1.79, 0.06], bevel: 0 }); each((s) => b.box(0.06, 0.26, 0.06, P.slate, { at: [x + s * 0.66, 2.6, 0], bevel: 0 })); });
  }],
  ['saguaro', 'Tall cactus', (b) => { saguaro(b, { h: 3.6, r: 0.36, arms: [[1, 1.3, 1.1], [-1, 1.75, 0.75]] }); bloom(b, { at: [0, 3.95, 0], r: 0.26, petals: 5 }); }],
  ['barrel-cactus', 'Round cacti', (b) => { [[0, 0, 0.6], [0.92, 0.3, 0.4], [-0.72, 0.42, 0.34]].forEach(([x, z, r], i) => { b.lathe([[r * 0.7, 0], [r, r * 0.55], [r * 0.95, r * 1.0], [r * 0.6, r * 1.42], [0, r * 1.52]], (p) => (Math.floor(Math.atan2(p[0], p[2]) * 1.92 + 9) % 2 ? P.jungle : P.leaf), { at: [x, 0, z], sides: 12, smooth: false }); bloom(b, { at: [x, r * 1.5, z], r: r * 0.42, petals: 4, color: [P.hibiscus, P.butter, P.hibiscus][i], heart: i === 1 ? P.tomato : P.butter }); }); }],
  ['mesa', 'Mesa', (b) => { const R = [[3.0, 0], [2.6, 0.9], [2.0, 1.25], [1.95, 2.3], [1.75, 2.5], [1.7, 4.4], [1.55, 4.9], [0, 4.95]]; R.slice(0, -1).forEach(([r, y], i) => b.lathe([[r, y], R[i + 1]], i === 6 ? P.sand : strata(i * 0.95 + 0.1), { sides: 11, smooth: false, scale: [1, 1, 0.85] })); rockAt(b, 0.55, RED, [2.7, 0.2, 1.3], 3); }],
  ['mine-cart', 'Gem cart', (b) => {
    each((s) => b.box(0.08, 0.08, 2.6, P.slate, { at: [s * 0.45, 0.02, 0], bevel: 0 })); times(4, (i) => b.box(1.4, 0.06, 0.2, P.cocoa, { at: [0, 0, -1.05 + i * 0.7], bevel: 0 }));
    b.add(make((c) => c.box(0.92, 0.85, 1.3, P.slate, { bevel: 0.05, top: 0.8 })), { at: [0, 1.25, 0], rot: [180, 0, 0] }); b.box(1.04, 0.12, 1.42, dark(P.slate, 0.3), { at: [0, 1.18, 0], bevel: 0.02 });
    for (const x of [-0.5, 0.5]) for (const z of [-0.42, 0.42]) b.cylinder(0.2, 0.1, P.ink, { at: [x - (x > 0 ? 0 : 0.1), 0.26, z], rot: [0, 0, -90], sides: 8 });
    [[-0.22, 0.2, P.lagoon, 0.34], [0.2, 0.32, P.hibiscus, 0.3], [0.05, -0.2, P.butter, 0.38], [-0.26, -0.36, P.orchid, 0.3], [0.28, -0.42, P.lagoon, 0.26]].forEach(([x, z, c, r], i) => b.rock(r, c, { at: [x, 1.32, z], detail: 1, glow: 0.3, rot: [i * 40, i * 30, 0] }));
  }],
  ['rock-arch', 'Rock arch', (b) => { b.loft([{ p: [-1.9, -0.1, 0], r: [0.85, 0.7] }, { p: [-1.75, 1.4, 0], r: [0.6, 0.55] }, { p: [-1.1, 2.7, 0], r: [0.55, 0.5] }, { p: [0.1, 3.2, 0], r: [0.52, 0.5] }, { p: [1.2, 2.7, 0], r: [0.58, 0.55] }, { p: [1.75, 1.3, 0], r: [0.7, 0.6] }, { p: [2.0, -0.1, 0], r: [1.0, 0.8] }], (t) => strata(Math.abs(t - 0.5) * 9), { sides: 8, up: [0, 0, 1], round: 1 }); rockAt(b, 0.5, RED, [-2.6, 0.15, 0.7], 13); }],
  ['dry-tree', 'Dry tree', (b) => { const w = mix(P.cocoa, P.sand, 0.3); b.loft([{ p: [0, 0, 0], r: 0.3 }, { p: [0.12, 1.0, 0], r: 0.19 }, { p: [-0.08, 2.0, 0.05], r: 0.13 }, { p: [0.2, 3.0, 0], r: 0.05 }], w, { sides: 6, round: 1 }); [[[0.08, 1.2, 0], [0.8, 1.8, 0.2], [1.0, 2.6, 0.2]], [[-0.02, 1.6, 0], [-0.75, 2.2, -0.1], [-0.9, 2.9, 0]], [[0, 2.1, 0], [0.55, 2.7, 0.3], [0.6, 3.1, 0.35]]].forEach(([p, q, r]) => b.loft([{ p, r: 0.1 }, { p: q, r: 0.07 }, { p: r, r: 0.03 }], w, { sides: 5, round: 1 })); b.ball(0.2, P.lagoon, { at: [0.72, 1.98, 0.2], scale: [0.8, 1, 1], sides: 8, bands: 5 }); b.cone(0.06, 0.16, P.butter, { at: [0.72, 2.0, 0.38], rot: [90, 0, 0], sides: 5 }); each((s) => b.ball(0.03, P.ink, { at: [0.72 + s * 0.08, 2.06, 0.35], sides: 5, bands: 3 })); }],
];

// ---- 5. Glow caves: dark rock, and everything that matters shines ----
const GLOWS = [P.lagoon, P.hibiscus, P.butter, P.orchid];
const cluster = (b, list, color) => list.forEach(([x, z, h, r, lean = 0, tip = 0], i) => crystal(b, { at: [x, 0, z], h, r, rot: [tip, i * 25, lean], color: i % 3 === 1 ? light(color, 0.2) : color }));
// An icicle of rock with a glowing tip, hanging from y.
const drip = (b, x, y, z, r, length, { rock: c = CAVE, tip = P.tangerine, sides = 6 } = {}) => { const k = 0.52; b.lathe([[r * (1 - k), -length * k], [r, 0]], c, { at: [x, y, z], sides, smooth: false }).lathe([[0, -length], [r * (1 - k), -length * k]], tip, { at: [x, y, z], sides, smooth: false, glow: 0.75 }); };
const caves = [
  ['path', 'Cave tile', (b) => slabTile(b, dark(CAVE, 0.35), dark(CAVE, 0.4), (c) => {
    surface(c, light(CAVE, 0.12), P.lagoon); [[-0.4, -1.0, 0.55], [0.5, 0.45, 0.45], [-0.55, 1.3, 0.38]].forEach(([x, z, r], i) => c.poly(blob(r, 91 + i, { points: 6 }).map(([a, d]) => [x + a, 0.006, z + d * 1.2]), light(CAVE, 0.2)));
    [[0.2, -1.5, P.lagoon], [-0.75, 0.3, P.hibiscus], [0.75, 1.6, P.lagoon]].forEach(([x, z, k], i) => c.poly(blob(0.07, i, { points: 5 }).map(([a, d]) => [x + a, 0.01, z + d]), k, { glow: 0.9 }));
  })],
  ['under', 'Gap floor', (b) => under(b, dark(P.lagoon, 0.35), (c) => { c.tris.forEach((t) => { t.glow = 0.55; }); const r = rnd2(2); times(7, () => { const [x, z] = [r(-2.6, 2.6), r(-1.6, 1.6)]; c.poly([[x - 0.5, -0.595, z], [x, -0.595, z + 0.1], [x + 0.5, -0.595, z], [x, -0.595, z - 0.06]], light(P.lagoon, 0.4), { glow: 0.9 }); }); })],
  ['side', 'Cave wall', (b) => bank(b, {
    seed: 44, bumps: 0.55, rise: (k) => 0.4 + 12.5 * Math.pow(k, 0.85), shelf: (i, v) => [CAVE, dark(CAVE, 0.12), dark(CAVE, 0.22)][i], rows: (y, v) => mix(mix(CAVE, NIGHT, Math.min(1, 0.25 + y * 0.06)), P.orchid, 0.06 + v * 0.1),
    edge: (c) => { const r = rnd2(19); times(9, (i) => crystal(c, { at: [r(3.45, 3.8), -0.02, -5.5 + i * 1.33], h: r(0.22, 0.5), r: r(0.07, 0.12), color: GLOWS[i % 4], rot: [r(-15, 15), 0, r(-20, 10)], sides: 4 })); times(22, (i) => { const [x, z] = [r(4.2, 9.2), r(-5.6, 5.6)]; c.poly(blob(r(0.06, 0.13), i, { points: 5 }).map(([a, d]) => [x + a, 0.02, z + d]), GLOWS[i % 4], { glow: 0.9 }); }); },
  })],
  ['low', 'Crystal ridge', (b) => { rockAt(b, 0.5, CAVE, [0, 0.02, 0], 5, [1.95, 0.42, 0.7]); cluster(b, [[-0.78, 0, 0.48, 0.14, 22], [-0.45, 0.05, 0.66, 0.17, 9], [-0.12, -0.02, 0.76, 0.18, -4], [0.24, 0.06, 0.62, 0.17, 6], [0.54, 0, 0.7, 0.17, -11], [0.84, 0.03, 0.46, 0.13, -24], [0.05, 0.24, 0.4, 0.11, 0, 24], [-0.34, 0.26, 0.34, 0.1, 10, 24]], P.hibiscus); }],
  ['high', 'Hanging spikes', (b) => {
    each((s) => b.loft([{ p: [s * 1.0, 0, 0], r: 0.24 }, { p: [s * 0.98, 1.0, 0], r: 0.12 }, { p: [s * 0.96, 2.4, 0], r: 0.17 }], CAVE, { sides: 7, round: 1 })); b.rock(1, shaded(light(CAVE, 0.08)), { at: [0, 2.52, 0], scale: [1.22, 0.34, 0.42], bump: lump(8) });
    [[-0.76, 0.2, 1.24], [-0.46, 0.24, 1.4], [-0.15, 0.22, 1.22], [0.16, 0.25, 1.42], [0.48, 0.22, 1.24], [0.77, 0.2, 1.38]].forEach(([x, r, l], i) => drip(b, x, 2.45, i % 2 ? 0.05 : -0.05, r, l));
  }],
  ['tall', 'Giant glowcap', (b) => { toadstool(b, { h: 2.0, r: 0.93, cap: P.orchid, stem: light(P.orchid, 0.65), dots: P.butter, glow: 0.55, sides: 13 }); toadstool(b, { at: [0.52, 0, 0.34], h: 0.62, r: 0.36, cap: P.hibiscus, stem: light(P.orchid, 0.65), dots: null, glow: 0.6, sides: 9 }); toadstool(b, { at: [-0.55, 0, 0.3], h: 0.95, r: 0.4, cap: P.hibiscus, stem: light(P.orchid, 0.65), dots: null, glow: 0.6, sides: 9 }); }],
  ['wide-low', 'Crystal wall', (b) => { each((s) => rockAt(b, 0.5, CAVE, [s * 1.6, 0.02, 0], 5 + s, [3.3, 0.42, 0.7])); const r = rnd2(31); times(17, (i) => crystal(b, { at: [-3.12 + i * 0.39, 0, (i % 2) * 0.1], h: 0.5 + r(0, 0.3), r: r(0.14, 0.19), color: i % 3 === 1 ? light(P.hibiscus, 0.25) : P.hibiscus, rot: [r(-4, 14), i * 20, r(-12, 12)] })); }],
  ['wide-high', 'Spike ceiling', (b) => {
    each((s) => b.loft([{ p: [s * 3.2, 0, 0], r: 0.4 }, { p: [s * 3.15, 1.1, 0], r: 0.2 }, { p: [s * 3.1, 2.6, 0], r: 0.3 }], CAVE, { sides: 7, round: 1 })); [-2.2, 0, 2.2].forEach((x, i) => b.rock(1, shaded(light(CAVE, 0.08)), { at: [x, 2.62, 0], scale: [1.45, 0.38, 0.46], bump: lump(i + 8) }));
    times(17, (i) => drip(b, -2.85 + i * 0.356, 2.5, i % 2 ? 0.05 : -0.05, i % 2 ? 0.24 : 0.21, i % 2 ? 1.46 : 1.26));
  }],
  ['crystal-cluster', 'Crystal cluster', (b) => { rockAt(b, 0.9, CAVE, [0, 0, 0], 15, [1.2, 0.35, 1]); cluster(b, [[0, 0, 2.6, 0.38, 0], [0.5, 0.1, 1.8, 0.3, -22], [-0.52, 0.08, 1.95, 0.3, 20], [0.12, 0.48, 1.2, 0.24, -4, 26], [-0.25, 0.42, 0.9, 0.2, 14, 26], [0.85, 0.3, 0.9, 0.2, -36]], P.lagoon); }],
  ['glow-shrooms', 'Glowing toadstools', (b) => { const o = { stem: light(P.lagoon, 0.6), glow: 0.6, dots: light(P.sky, 0.6) }; toadstool(b, { h: 1.5, r: 0.7, cap: P.lagoon, ...o }); toadstool(b, { at: [0.75, 0, 0.35], h: 0.8, r: 0.42, cap: P.sky, ...o, dots: null, sides: 9 }); toadstool(b, { at: [-0.65, 0, 0.42], h: 0.5, r: 0.32, cap: P.lagoon, ...o, dots: null, sides: 9 }); }],
  ['stalagmites', 'Stalagmites', (b) => { [[0, 0, 0.75, 4.2], [0.95, 0.25, 0.5, 2.3], [-0.8, 0.35, 0.45, 1.7]].forEach(([x, z, r, h], i) => { [[1, 0], [0.72, 0.2], [0.55, 0.42], [0.34, 0.68], [0, 1]].forEach(([q, t], k, a) => { if (a[k + 1]) b.lathe([[r * q, h * t], [r * a[k + 1][0], h * a[k + 1][1]]], k % 2 ? light(CAVE, 0.16) : CAVE, { at: [x, 0, z], sides: 8, smooth: false, rot: [0, i * 20, 0] }); }); }); b.ball(0.09, P.butter, { at: [0.35, 1.5, 0.42], sides: 6, bands: 4, glow: 1 }); b.ball(0.07, P.butter, { at: [-0.25, 2.3, 0.35], sides: 6, bands: 4, glow: 1 }); }],
  ['lantern', 'Miner\'s lantern', (b) => { b.loft([{ p: [0, 0, 0], r: 0.13 }, { p: [0, 2.3, 0], r: 0.09 }, { p: [0.12, 2.62, 0], r: 0.08 }, { p: [0.62, 2.7, 0], r: 0.06 }], P.cocoa, { sides: 6, round: 1 }); rockAt(b, 0.42, CAVE, [0, 0.02, 0], 5, [1, 0.6, 1], 1); b.loft([{ p: [0.6, 2.68, 0], r: 0.02 }, { p: [0.6, 2.42, 0], r: 0.02 }], P.slate, { sides: 4, round: 1 }); b.lathe([[0.26, 2.22], [0.17, 2.4], [0, 2.46]], P.slate, { at: [0.6, 0, 0], sides: 8, smooth: false }).lathe([[0, 1.72], [0.26, 1.72], [0.26, 1.82]], P.slate, { at: [0.6, 0, 0], sides: 8, smooth: false }).lathe([[0.2, 1.8], [0.235, 2.02], [0.2, 2.24]], P.butter, { at: [0.6, 0, 0], sides: 8, glow: 1 }); times(4, (i) => b.box(0.035, 0.44, 0.035, P.slate, { at: [0.6 + Math.sin(i * 1.571 + 0.78) * 0.235, 1.8, Math.cos(i * 1.571 + 0.78) * 0.235], bevel: 0 })); }],
  ['geode', 'Split geode', (b) => { b.add(make((c) => { c.ball(1.1, CAVE, { from: 0, sides: 11, bands: 4, smooth: false }).lathe([[1.1, 0], [0.86, 0.0]].reverse(), light(P.orchid, 0.55), { sides: 11 }); }), { at: [0, 0.95, -0.2], rot: [-105, 0, 0] }); const r = rnd2(8); b.lathe([[0.88, 0], [0, 0]], P.orchid, { at: [0, 0.96, -0.17], rot: [75, 0, 0], sides: 11, glow: 0.7 }); times(13, (i) => { const a = i * 2.4, q = 0.2 * Math.sqrt(i); crystal(b, { at: [Math.sin(a) * q, 0.95 + Math.cos(a) * q * 0.96, -0.1 + Math.cos(a) * q * -0.26], h: r(0.3, 0.6) - q * 0.2, r: 0.11, color: i % 3 ? P.orchid : P.hibiscus, rot: [75 + r(-12, 12), 0, 0], sides: 4 }); }); }],
  ['glow-fern', 'Glow fern', (b) => { times(7, (i) => { const a = i * 51.4; frond(b, { yaw: a, length: i % 2 ? 0.95 : 1.2, width: 0.17, rise: i % 2 ? 1.9 : 1.3, drop: 0.7, color: i % 2 ? P.lagoon : mix(P.lagoon, P.lime, 0.5), steps: 3 }); }); b.tris.forEach((t) => { t.glow = 0.5; }); times(5, (i) => b.ball(0.07, P.lime, { at: [Math.sin(i * 1.3) * 0.55, 1.05 + (i % 3) * 0.2, Math.cos(i * 1.3) * 0.55], sides: 6, bands: 4, glow: 1 })); }],
];

// ---- 6. Frosty Peaks: blue-shadowed snow in warm morning light ----
const heap = (b, at, r, scale, seed, { color = SNOW, detail = 2 } = {}) => b.rock(r, (d) => mix(mix(color, P.ocean, 0.16), light(color, 0.6), d[1] * 0.5 + 0.5), { at, scale, detail, bump: lump(seed, 0.2) });
const icicles = (b, x0, x1, y, z, n, long) => times(n, (i) => { const x = x0 + ((i + 0.5) / n) * (x1 - x0), l = long * (i % 2 ? 1 : 0.8); b.lathe([[0, -l], [((x1 - x0) / n) * 0.52, 0]], i % 2 ? P.sky : mix(P.sky, P.lagoon, 0.45), { at: [x, y, z + (i % 2 ? 0.03 : -0.03)], sides: 5, smooth: false, glow: 0.25 }); });
const snowPine = (b, x, z, s) => { b.cylinder(0.2 * s, 0.8 * s, P.cocoa, { at: [x, 0, z], sides: 6 }); [[1.25, 0.6, 1.6], [0.98, 1.6, 1.45], [0.68, 2.55, 1.3]].forEach(([r, y, h], i) => { b.lathe([[0, 0], [r * s, 0], [0, h * s]], mix(PINE, P.leaf, i * 0.12), { at: [x, y * s, z], sides: 8, smooth: false }).lathe([[r * s * 0.62, h * s * 0.42], [0, h * s * 1.03]], light(SNOW, 0.4), { at: [x, y * s, z], sides: 8, smooth: false }); }); };
const peaks = [
  ['path', 'Packed snow tile', (b) => slabTile(b, mix(ICE, P.ocean, 0.3), mix(ICE, P.ocean, 0.4), (c) => {
    surface(c, mix(SNOW, P.ocean, 0.2), mix(P.sky, P.ocean, 0.6)); [[-0.45, -1.1, 0.48], [0.48, 0.5, 0.42], [-0.5, 1.35, 0.32]].forEach(([x, z, r], i) => c.poly(blob(r, 131 + i, { points: 7 }).map(([a, d]) => [x + a, 0.006, z + d * 1.3]), mix(SNOW, P.ocean, 0.09)));
    each((s) => c.poly([[0.55 + s * 0.12 - 0.025, 0.009, -0.6], [0.55 + s * 0.12 - 0.025, 0.009, -1.7], [0.55 + s * 0.12 + 0.025, 0.009, -1.7], [0.55 + s * 0.12 + 0.025, 0.009, -0.6]].reverse(), mix(P.sky, P.ocean, 0.5)));
  })],
  ['under', 'Gap floor', (b) => under(b, mix(P.ocean, P.ink, 0.25), (c) => { [[-2.2, -0.8, 0.7], [-0.4, 0.7, 0.8], [1.5, -0.5, 0.75], [2.6, 1.1, 0.5]].forEach(([x, z, r], i) => c.poly(blob(r, 141 + i, { points: 6 }).map(([a, d]) => [x + a, -0.595, z + d]), mix(P.ocean, P.sky, 0.35))); })],
  ['side', 'Snowfield and peaks', (b) => bank(b, {
    seed: 54, bumps: 0.75, rise: (k) => 0.4 + 10.5 * Math.pow(k, 1.05), shelf: (i) => [light(SNOW, 0.1), mix(SNOW, P.ocean, 0.04), mix(SNOW, P.ocean, 0.1)][i], rows: (y, v) => (y < 1.6 ? mix(SNOW, P.ocean, 0.14 + v * 0.12) : v > 0.6 && y < 8 ? mix(P.slate, P.ocean, 0.3) : mix(light(SNOW, 0.3), P.ocean, v * 0.24)),
    edge: (c) => { const r = rnd2(17); times(9, (i) => heap(c, [r(3.55, 3.8), 0, -5.4 + i * 1.33], r(0.24, 0.42), [1, 0.62, 1.3], i, { detail: 1 })); times(3, (i) => { c.box(0.08, 1.0, 0.08, P.tomato, { at: [3.55, 0, -4.6 + i * 4], bevel: 0 }).box(0.1, 0.2, 0.1, P.cream, { at: [3.55, 0.7, -4.6 + i * 4], bevel: 0 }); }); },
  })],
  ['low', 'Stuck toboggan', (b) => {
    heap(b, [-0.5, 0.04, 0], 0.5, [0.95, 0.62, 0.72], 3); heap(b, [0.62, 0.02, 0.05], 0.36, [1, 0.6, 0.85], 5);
    const sled = make((c) => { each((s) => c.loft([{ p: [-0.95, 0.06, s * 0.24], r: 0.04 }, { p: [0.62, 0.06, s * 0.24], r: 0.04 }, { p: [0.88, 0.16, s * 0.24], r: 0.04 }, { p: [0.9, 0.36, s * 0.24], r: 0.04 }], P.butter, { sides: 5, round: 1, up: [0, 0, 1] })); times(3, (i) => c.box(1.6, 0.07, 0.17, i === 1 ? P.cream : P.tomato, { at: [-0.14, 0.2, -0.2 + i * 0.2], bevel: 0 })); each((s) => c.box(0.08, 0.16, 0.5, P.clay, { at: [s * 0.55 - 0.1, 0.06, 0], bevel: 0 })); });
    b.add(sled, { at: [0.02, 0.2, 0.02], rot: [0, 0, 5] });
  }],
  ['high', 'Ski gate', (b) => {
    each((s) => { times(5, (i) => b.cylinder(0.085, 0.56, i % 2 ? P.cream : P.tomato, { at: [s * 1.0, i * 0.55, 0], sides: 7 })); heap(b, [s * 1.0, 0, 0], 0.26, [1, 0.6, 1], 4 + s, { detail: 1 }); });
    b.box(1.86, 0.98, 0.1, P.tomato, { at: [0, 1.66, 0], bevel: 0.02 }).box(1.86, 0.2, 0.12, P.cream, { at: [0, 1.7, 0], bevel: 0 }); b.poly([[0, 1.95, 0.07], [0.34, 2.24, 0.07], [0.34, 2.46, 0.07], [0, 2.2, 0.07], [-0.34, 2.46, 0.07], [-0.34, 2.24, 0.07]], P.butter);
    heap(b, [0, 2.7, 0], 0.5, [2.1, 0.26, 0.42], 9); icicles(b, -0.92, 0.92, 1.67, 0, 7, 0.62);
  }],
  ['tall', 'Snowman', (b) => {
    const snow = { color: light(SNOW, 0.2) }; heap(b, [0, 0.52, 0], 0.82, [1, 0.8, 0.86], 3, snow); heap(b, [0, 1.4, 0], 0.6, [1, 0.88, 0.95], 5, snow); b.ball(0.46, light(SNOW, 0.35), { at: [0, 2.12, 0], sides: 12, bands: 7 });
    b.torus(0.4, 0.11, P.tomato, { at: [0, 1.8, 0], sides: 12, tube: 5 }).box(0.2, 0.62, 0.09, P.tomato, { at: [0.24, 1.2, 0.5], rot: [-8, 0, 8], bevel: 0 }).box(0.21, 0.1, 0.1, P.butter, { at: [0.29, 1.24, 0.5], rot: [-8, 0, 8], bevel: 0 });
    b.cone(0.09, 0.46, P.tangerine, { at: [0, 2.1, 0.4], rot: [84, 0, 0], sides: 7 }); each((s) => { b.ball(0.06, P.ink, { at: [s * 0.16, 2.24, 0.4], sides: 7, bands: 4 }); b.loft([{ p: [s * 0.5, 1.45, 0], r: 0.045 }, { p: [s * 0.82, 1.85, 0.05], r: 0.03 }], P.cocoa, { sides: 5, round: 1 }); }); times(2, (i) => b.ball(0.065, P.ink, { at: [0, 1.2 + i * 0.28, 0.55], sides: 6, bands: 3 }));
    b.cylinder(0.5, 0.07, P.ocean, { at: [0, 2.48, 0], sides: 12 }).cylinder(0.31, 0.42, P.ocean, { at: [0, 2.53, 0], sides: 11 }).cylinder(0.32, 0.11, P.butter, { at: [0, 2.55, 0], sides: 11 });
  }],
  ['wide-low', 'Snow fort wall', (b) => {
    times(6, (i) => b.box(1.06, 0.42, 0.52, i % 2 ? ICE : light(SNOW, 0.3), { at: [-2.72 + i * 1.088, 0, 0], bevel: 0.05 })); times(4, (i) => b.box(0.78, 0.28, 0.46, i % 2 ? light(SNOW, 0.3) : ICE, { at: [-2.55 + i * 1.7, 0.42, 0], bevel: 0.05 }));
    [-1.7, 0, 1.7].forEach((x, i) => { b.box(0.06, 0.42, 0.06, P.cocoa, { at: [x, 0.4, 0], bevel: 0 }); for (const s of [1, -1]) { const q = [[x, 0.82, s * 0.02], [x + 0.42, 0.7, s * 0.02], [x, 0.58, s * 0.02]]; b.poly(s < 0 ? q : [...q].reverse(), [P.tomato, P.butter, P.tomato][i]); } }); each((s) => heap(b, [s * 2.9, 0, 0.18], 0.36, [1.1, 0.6, 0.9], 6, { detail: 1 }));
    for (const x of [-2.72, -0.55, 1.63]) b.box(0.62, 0.13, 0.03, P.tomato, { at: [x, 0.15, 0.255], bevel: 0 });
  }],
  ['wide-high', 'Icicle beam', (b) => {
    each((s) => { b.box(0.42, 2.7, 0.42, P.cocoa, { at: [s * 3.15, 0, 0], bevel: 0.05 }); heap(b, [s * 3.15, 0, 0.05], 0.5, [1, 0.6, 1], 8 + s, { detail: 1 }); }); logX(b, { length: 6.9, r: 0.24, y: 2.52, sides: 8 }); [-2.2, 0, 2.2].forEach((x, i) => heap(b, [x, 2.78, 0], 0.62, [1.9, 0.3, 0.52], i + 4));
    times(6, (i) => { const x = -2.44 + i * 0.976; b.box(0.93, 0.62, 0.09, i % 2 ? P.cream : P.tomato, { at: [x, 1.82, 0], bevel: 0 }); }); icicles(b, -2.9, 2.9, 1.84, 0, 17, 0.78);
  }],
  ['snowy-pine', 'Snowy pine', (b) => snowPine(b, 0, 0, 1.25)],
  ['cabin', 'Log cabin', (b) => {
    times(5, (i) => b.box(3.0, 0.38, 2.5, i % 2 ? P.clay : dark(P.clay, 0.12), { at: [0, i * 0.38, 0], bevel: 0 })); b.gable(2.9, 1.5, 2.48, P.clay, { side: P.sand, at: [0, 1.9, 0] }); each((s) => { b.box(2.35, 0.16, 3.0, P.cocoa, { at: [s * 0.86, 2.55, 0], rot: [0, 0, -s * 45], bevel: 0 }).box(2.3, 0.2, 3.1, light(SNOW, 0.35), { at: [s * 0.97, 2.67, 0], rot: [0, 0, -s * 45], bevel: 0.05 }); });
    b.gable(1.0, 0.5, 3.12, light(SNOW, 0.35), { at: [0, 3.45, 0] }).box(0.7, 1.25, 0.08, P.tomato, { at: [-0.5, 0, 1.26], bevel: 0 }).box(0.75, 0.65, 0.08, P.cocoa, { at: [0.65, 0.65, 1.26], bevel: 0 }).box(0.6, 0.5, 0.1, P.butter, { at: [0.65, 0.72, 1.27], bevel: 0, glow: 0.8 }).box(0.5, 1.3, 0.5, P.slate, { at: [0.95, 2.6, -0.5], bevel: 0.04 }).box(0.62, 0.16, 0.62, light(SNOW, 0.35), { at: [0.95, 3.86, -0.5], bevel: 0.04 });
  }],
  ['igloo', 'Igloo', (b) => { b.ball(1.5, (p) => (Math.floor(Math.asin(Math.min(0.999, p[1] / Math.hypot(...p))) / (Math.PI / 8) + 0.01) + Math.floor((Math.atan2(p[0], p[2]) / (Math.PI * 2) + 1) * 14 + 0.01)) % 2 ? light(SNOW, 0.35) : ICE, { from: 0, sides: 14, bands: 4, smooth: false }); b.box(1.15, 1.0, 0.9, light(SNOW, 0.3), { at: [0, 0, 1.4], bevel: 0.2 }).box(0.68, 0.72, 0.05, mix(P.ocean, P.ink, 0.55), { at: [0, 0, 1.85], bevel: 0 }); b.cylinder(0.04, 0.8, P.cocoa, { at: [0, 1.45, 0], sides: 5 }); for (const s of [1, -1]) { const q = [[0, 2.24, s * 0.02], [0.5, 2.06, s * 0.02], [0, 1.88, s * 0.02]]; b.poly(s < 0 ? q : q.reverse(), P.tomato); } }],
  ['ice-spikes', 'Ice spikes', (b) => { heap(b, [0, 0, 0], 0.9, [1.15, 0.36, 0.95], 5); [[0, 0, 2.3, 0.36, 0, 0], [0.5, 0.1, 1.5, 0.28, -20, 0], [-0.52, 0.1, 1.7, 0.28, 18, 0], [0.15, 0.45, 1.0, 0.22, -4, 24], [-0.3, 0.42, 0.7, 0.18, 12, 24]].forEach(([x, z, h, r, lean, tip], i) => crystal(b, { at: [x, 0, z], h, r, rot: [tip, i * 27, lean], color: i % 2 ? P.sky : mix(P.sky, P.lagoon, 0.5), glow: 0.3 })); }],
  ['snow-boulders', 'Snowy rocks', (b) => { const stone = mix(P.slate, P.ocean, 0.2); rockAt(b, 0.9, stone, [0, 0.35, 0], 3); rockAt(b, 0.5, light(stone, 0.12), [1.05, 0.15, 0.3], 7); rockAt(b, 0.42, stone, [-1.0, 0.12, 0.4], 9); heap(b, [0, 0.86, 0], 0.62, [1.05, 0.34, 0.95], 6); heap(b, [1.05, 0.44, 0.28], 0.34, [1, 0.34, 1], 7, { detail: 1 }); }],
  ['ski-post', 'Trail signs', (b) => { b.box(0.16, 2.5, 0.16, P.cocoa, { bevel: 0.02 }); [[1.95, P.tomato, 1], [1.5, P.butter, -1], [1.05, P.lagoon, 1]].forEach(([y, c, s]) => { const o = [[-0.55, 0], [0.45, 0], [0.75, 0.17], [0.45, 0.34], [-0.55, 0.34]].map(([x, h]) => [x * s, y + h]); const f = o.map(([x, h]) => [x, h, 0.13]), k = o.map(([x, h]) => [x, h, 0.05]); b.poly(s > 0 ? f : [...f].reverse(), c); b.poly(s > 0 ? [...k].reverse() : k, dark(c)); }); heap(b, [0, 2.52, 0], 0.2, [1.1, 0.6, 1.1], 3, { detail: 1 }); heap(b, [0, 0, 0], 0.5, [1.2, 0.5, 1], 4); each((s) => { b.box(0.13, 1.7, 0.05, s > 0 ? P.tomato : P.ocean, { at: [0.52 + s * 0.12, 0.05, -0.06], rot: [-7, 0, -s * 4], bevel: 0 }); }); }],
];

// ---- 7. Cloud Isles: lilac paving and pink clouds under a deep blue sky ----
const cloud = (b, list, color, { low = 0.24, high = 0.35, glow = 0.3 } = {}) => list.forEach(([x, y, z, r, sy = 0.8, sz = 1], i) => b.rock(r, (d) => mix(mix(color, P.orchid, low), light(color, high), d[1] * 0.5 + 0.5), { at: [x, y, z], scale: [1, sy, sz], detail: 2, smooth: true, glow, rot: [0, sz === 1 ? i * 37 : 0, 0] }));
const RAINBOW = [P.tomato, P.tangerine, P.butter, P.leaf, P.ocean, P.orchid];
// A small island: grass on top at y, rock tapering to a point below.
const isle = (b, r, y, deep, seed, grass = mix(P.leaf, P.lagoon, 0.22)) => { b.slab(blob(r, seed, { points: 9, rough: 0.09 }), 0.24, light(grass, 0.12), { side: grass, top: 0.95, at: [0, y - 0.24, 0] }); b.lathe([[0, y - deep], [r * 0.34, y - deep * 0.68], [r * 0.72, y - deep * 0.36], [r * 0.92, y - 0.22]], (p) => (p[1] > y - deep * 0.4 ? mix(P.clay, P.orchid, 0.25) : mix(P.cocoa, P.orchid, 0.4)), { sides: 9, smooth: false }); };
const star = (b, at, r, color, { depth = 0.12, glow = 0.5, rot = [0, 0, 0] } = {}) => { const pts = Array.from({ length: 10 }, (_, i) => { const a = (i / 10) * Math.PI * 2, q = i % 2 ? r * 0.48 : r; return [Math.sin(a) * q, Math.cos(a) * q, 0]; }); const m = make((c) => times(10, (i) => { const [p, q] = [pts[i], pts[(i + 1) % 10]], paint = i % 2 ? color : light(color, 0.25); c.tri([[0, 0, depth], q, p], paint, { glow }); c.tri([[0, 0, -depth], p, q], paint, { glow }); })); b.add(m, { at, rot }); };
const grump = (b, x, y, z, s) => each((e) => {
  const disc = (cx, cy, d, rx, ry, n, color, glow = 0) => b.poly(Array.from({ length: n }, (_, i) => { const a = (-i / n) * Math.PI * 2; return [x + cx * s + Math.sin(a) * rx * s, y + cy * s + Math.cos(a) * ry * s, z + d]; }), color, { glow });
  disc(e * 0.17, 0, 0, 0.09, 0.105, 8, P.white, 0.4); disc(e * 0.15, -0.01, 0.012, 0.048, 0.062, 6, P.ink); b.box(0.21 * s, 0.05 * s, 0.05, P.ink, { at: [x + e * 0.17 * s, y + 0.085 * s, z + 0.02], rot: [0, 0, e * 20], bevel: 0 });
});
const bolt = (b, x, y, z, s) => { const o = [[0.06, 0], [-0.14, -0.2], [-0.02, -0.2], [-0.1, -0.42], [0.15, -0.14], [0.03, -0.14], [0.16, 0]].map(([a, c]) => [x + a * s, y + c * s]); for (const [i, j, k] of [[0, 1, 2], [0, 2, 5], [0, 5, 6], [2, 3, 4], [2, 4, 5]]) { const t = [i, j, k].map((q) => [...o[q], z]); b.tri(t, P.butter, { glow: 0.8 }); b.tri([...t].reverse().map(([a, c, d]) => [a, c, d - 0.03]), P.tangerine, { glow: 0.6 }); } };
const STORM = mix(P.orchid, P.ocean, 0.35);
const envelope = (b, y, r, colors, { sides = 10, x = 0, z = 0 } = {}) => b.lathe([[r * 0.24, 0], [r * 0.62, r * 0.5], [r * 0.96, r * 1.05], [r, r * 1.42], [r * 0.78, r * 1.95], [r * 0.4, r * 2.22], [0, r * 2.3]], (p) => colors[Math.floor((Math.atan2(p[0], p[2]) / (Math.PI * 2) + 1) * sides + 0.01) % sides % colors.length], { at: [x, y, z], sides, smooth: false });
const isles = [
  ['path', 'Sky paving tile', (b) => slabTile(b, mix(P.orchid, P.white, 0.25), mix(P.orchid, P.ink, 0.12), (c) => {
    surface(c, LILAC, P.butter); times(3, (i) => each((s) => flat(c, s * 0.52 - 0.46, -1.9 + i * 1.3 + (s > 0 ? 0.28 : 0), s * 0.52 + 0.46, -0.72 + i * 1.3 + (s > 0 ? 0.12 : 0), 0.006, (i + (s > 0 ? 1 : 0)) % 2 ? light(LILAC, 0.24) : light(LILAC, 0.42))));
  })],
  ['under', 'Gap floor', (b) => under(b, mix(P.ocean, P.sky, 0.45), (c) => { [[-2.1, -0.6, 0.9], [0, 0.7, 1.0], [2.0, -0.4, 0.95]].forEach(([x, z, r], i) => c.poly(blob(r, 151 + i, { points: 8, rough: 0.12 }).map(([a, d]) => [x + a, -0.595, z + d]), PUFF, { glow: 0.2 })); })],
  ['side', 'Sea of clouds', (b) => bank(b, {
    seed: 64, shelfY: -2.2, bumps: 0.9, rise: (k) => 0.3 + 5.2 * k, shelf: (i, v) => [mix(P.sky, P.ocean, 0.12), mix(P.sky, PUFF, 0.35), mix(P.sky, PUFF, 0.65)][i], rows: (y, v) => mix(mix(PUFF, P.orchid, 0.16 + v * 0.1), light(PUFF, 0.45), Math.min(1, y * 0.2)),
    edge: (c) => { const r = rnd2(23); times(7, (i) => cloud(c, [[r(3.7, 3.95), -0.62, -5.2 + i * 1.72, r(0.42, 0.6), 0.62]], i % 2 ? PUFF : light(PUFF, 0.35))); },
  })],
  ['low', 'Grumpy storm cloud', (b) => { cloud(b, [[-0.6, 0.27, 0, 0.36, 0.78], [0, 0.36, 0, 0.45, 0.82], [0.6, 0.27, 0, 0.36, 0.78]], STORM, { low: 0.1, high: 0.3, glow: 0.12 }); grump(b, 0, 0.42, 0.445, 1.25); each((s) => bolt(b, s * 0.64, 0.44, 0.38, 0.95)); }],
  ['high', 'Rainbow curtain', (b) => {
    each((s) => { pole(b, s * 1.0, 2.7, 0.07, P.butter); cloud(b, [[s * 1.0, 0.08, 0, 0.25, 0.7]], PUFF); }); b.loft([{ p: [-1.02, 2.62, 0], r: 0.06 }, { p: [1.02, 2.62, 0], r: 0.06 }], P.butter, { sides: 6, round: 1, up: [0, 1, 0] });
    times(6, (i) => sheet(b, -0.93 + i * 0.31, -0.93 + i * 0.31 + 0.3, 2.6, i % 2 ? 1.08 : 1.2, i % 2 ? 0.03 : 0, RAINBOW[i], { sag: 0.05 })); each((s) => star(b, [s * 1.0, 2.86, 0], 0.24, P.butter));
  }],
  ['tall', 'Landed balloon', (b) => {
    crate(b, [0, 0.03, 0], 0.7); b.torus(0.4, 0.07, P.cocoa, { at: [0, 0.74, 0], sides: 10, tube: 4 }); each((s) => each((q) => b.loft([{ p: [s * 0.3, 0.72, q * 0.3], r: 0.022 }, { p: [s * 0.2, 1.28, q * 0.2], r: 0.022 }], P.cocoa, { sides: 4, round: 1 })));
    envelope(b, 1.2, 0.86, [P.tomato, P.cream]); each((s) => b.ball(0.13, P.butter, { at: [s * 0.44, 0.42, 0.3], scale: [1, 1.4, 1], sides: 7, bands: 4 })); star(b, [0, 2.45, 0.86], 0.3, P.butter, { depth: 0.07 });
  }],
  ['wide-low', 'Storm front', (b) => { times(6, (i) => cloud(b, [[-2.68 + i * 1.072, i % 2 ? 0.3 : 0.36, 0, i % 2 ? 0.6 : 0.66, i % 2 ? 0.58 : 0.64, 0.74]], STORM, { low: 0.1, high: 0.3, glow: 0.12 })); [-2.68, -0.536, 1.608].forEach((x) => grump(b, x, 0.42, 0.485, 1.15)); [-1.608, 0.536, 2.68].forEach((x) => bolt(b, x, 0.5, 0.47, 1.1)); }],
  ['wide-high', 'Great rainbow curtain', (b) => {
    each((s) => { pole(b, s * 3.18, 3.0, 0.12, P.butter, { sides: 7 }); cloud(b, [[s * 3.18, 0.1, 0, 0.42, 0.7], [s * 3.12, 2.95, 0, 0.5, 0.75]], PUFF); }); b.loft([{ p: [-3.15, 2.72, 0], r: 0.08 }, { p: [3.15, 2.72, 0], r: 0.08 }], P.butter, { sides: 6, round: 1, up: [0, 1, 0] });
    times(12, (i) => sheet(b, -2.95 + i * 0.492, -2.95 + i * 0.492 + 0.48, 2.7, i % 2 ? 1.08 : 1.22, i % 2 ? 0.03 : 0, RAINBOW[i % 6], { sag: 0.06 })); [-1.5, 0, 1.5].forEach((x, i) => star(b, [x, 2.92 + (i === 1 ? 0.12 : 0), 0.05], i === 1 ? 0.4 : 0.28, P.butter));
  }],
  ['sky-tree', 'Floating orchard', (b) => { isle(b, 1.7, 1.9, 1.75, 3); b.loft([{ p: [0, 1.85, 0], r: 0.24 }, { p: [0.12, 2.8, 0], r: 0.16 }, { p: [0, 3.6, 0], r: 0.13 }], P.cocoa, { sides: 6, round: 1 }); [[0, 4.2, 0, 1.15, P.hibiscus], [0.95, 3.75, 0.3, 0.72, light(P.hibiscus, 0.35)], [-0.92, 3.8, 0.2, 0.78, P.orchid]].forEach(([x, y, z, r, c], i) => b.rock(r, shaded(c, 0.08, 0.25), { at: [x, y, z], scale: [1, 0.76, 1], bump: lump(i + 50) })); rockAt(b, 0.28, P.stone, [1.0, 1.95, 0.7], 4, [1, 0.8, 1], 1); }],
  ['sky-falls', 'Island waterfall', (b) => { isle(b, 1.9, 2.6, 2.1, 6); b.poly(blob(0.75, 8, { points: 8, rough: 0.12 }).map(([x, z]) => [x, 2.63, z + 0.6]), P.sky, { glow: 0.2 }); b.loft([{ p: [0, 2.56, 1.35], r: [0.42, 0.07] }, { p: [0, 2.4, 1.86], r: [0.42, 0.07] }, { p: [0, 1.6, 2.0], r: [0.38, 0.06] }, { p: [0, 0.1, 2.05], r: [0.32, 0.05] }], (t, u) => (u > 0.42 && u < 0.58 ? P.white : P.sky), { sides: 12, up: [0, 0, 1], round: 1, glow: 0.3 }); cloud(b, [[0, 0.12, 2.0, 0.5, 0.6]], light(PUFF, 0.4)); [[-0.95, -0.3], [0.95, -0.45]].forEach(([x, z], i) => { b.cylinder(0.1, 0.4, P.cocoa, { at: [x, 2.6, z], sides: 5 }).lathe([[0, 0], [0.62, 0], [0, 1.6]], i ? P.jungle : P.leaf, { at: [x, 2.95, z], sides: 7, smooth: false }); }); }],
  ['sky-mill', 'Island windmill', (b) => { isle(b, 1.5, 1.5, 1.4, 9); b.lathe([[0.62, 1.45], [0.42, 3.1]], P.cream, { sides: 8, smooth: false }).lathe([[0, 3.05], [0.58, 3.08], [0, 3.8]], P.tomato, { sides: 8, smooth: false }).box(0.36, 0.7, 0.1, P.lagoon, { at: [0, 1.5, 0.57], bevel: 0 }); times(4, (i) => { const w = make((c) => c.box(0.07, 1.25, 0.05, P.cocoa, { bevel: 0 }).box(0.32, 0.95, 0.03, RAINBOW[[0, 2, 4, 5][i]], { at: [0.19, 0.26, 0], bevel: 0 })); b.add(w, { at: [0, 2.9, 0.62], rot: [0, 0, 20 + i * 90] }); }); b.ball(0.12, P.butter, { at: [0, 2.9, 0.68], sides: 7, bands: 4 }); }],
  ['balloons', 'Hot-air balloons', (b) => { [[0, 2.2, 0, 1.0, [P.lagoon, P.cream]], [1.7, 1.2, 0.5, 0.66, [P.butter, P.hibiscus]]].forEach(([x, y, z, r, c]) => { envelope(b, y, r, c, { x, z }); b.box(r * 0.44, r * 0.36, r * 0.44, P.clay, { at: [x, y - r * 0.82, z], bevel: 0 }); each((s) => b.loft([{ p: [x + s * r * 0.18, y - r * 0.5, z], r: 0.02 }, { p: [x + s * r * 0.2, y + 0.04, z], r: 0.02 }], P.cocoa, { sides: 4, round: 1 })); }); }],
  ['cloud-heap', 'Cloud heap', (b) => cloud(b, [[0, 0.7, 0, 1.1, 0.8], [1.15, 0.4, 0.2, 0.75, 0.78], [-1.1, 0.42, 0.15, 0.8, 0.75], [0.35, 0.3, 0.75, 0.6, 0.7]], light(PUFF, 0.15))],
  ['star-lamp', 'Star lamp', (b) => { cloud(b, [[0, 0.12, 0, 0.5, 0.6], [0.4, 0.05, 0.2, 0.34, 0.6]], PUFF); b.loft([{ p: [0, 0.1, 0], r: 0.09 }, { p: [0, 1.7, 0], r: 0.065 }, { p: [0.12, 2.15, 0], r: 0.05 }, { p: [0.5, 2.3, 0], r: 0.045 }], P.orchid, { sides: 6, round: 1 }); b.box(0.025, 0.24, 0.025, P.butter, { at: [0.5, 2.06, 0], bevel: 0 }); star(b, [0.5, 1.78, 0], 0.36, P.butter, { depth: 0.15, glow: 0.85 }); }],
];

// ---- pieces every zone shares ----
const arrow = (c, y, z, s, color) => { c.poly([[-0.55 * s, y(z), z], [0, y(z - 0.5 * s), z - 0.5 * s], [0, y(z - 0.2 * s), z - 0.2 * s], [-0.55 * s, y(z + 0.3 * s), z + 0.3 * s]].reverse(), color); c.poly([[0.55 * s, y(z), z], [0, y(z - 0.5 * s), z - 0.5 * s], [0, y(z - 0.2 * s), z - 0.2 * s], [0.55 * s, y(z + 0.3 * s), z + 0.3 * s]], color); };
const track = [
  ['wall', 'Raised walk', 220, (b) => {
    b.box(2.1, 1.44, 4, P.clay, { bevel: 0 }); each((s) => { times(4, (i) => b.box(0.08, 1.44, 0.24, P.cocoa, { at: [s * 1.06, 0, -1.5 + i], bevel: 0 })); b.box(0.06, 0.18, 4, P.cocoa, { at: [s * 1.06, 0.62, 0], bevel: 0 }); }); each((s) => times(2, (i) => b.box(0.24, 1.44, 0.06, P.cocoa, { at: [(i ? 1 : -1) * 0.72, 0, s * 2 - s * 0.03 + s * 0.01], bevel: 0 })));
    b.box(2.2, 0.16, 4, P.sand, { at: [0, 1.44, 0], bevel: 0 }); times(8, (i) => flat(b, -1.06, -1.97 + i * 0.5, 1.06, -1.97 + i * 0.5 + 0.44, 1.603, i % 2 ? P.sand : light(P.sand, 0.25)));
  }],
  ['wall-ramp', 'Ramp', 200, (b) => {
    const y = (z) => 0.8 - z * 0.4, v = (x, z, d = 0) => [x, Math.max(0, y(z) - d), z];
    b.poly([v(-1.1, 2), v(1.1, 2), v(1.1, -2), v(-1.1, -2)], P.sand); each((s) => { const q = [[s * 1.05, 0, 2], [s * 1.05, 0, -2], [s * 1.05, 1.52, -2]]; b.poly(s > 0 ? q : q.reverse(), P.clay); const e = [v(s * 1.1, 2), v(s * 1.1, 2, 0.16), v(s * 1.1, -2, 0.16), v(s * 1.1, -2)]; b.poly(s > 0 ? e : e.reverse(), P.cocoa); times(3, (i) => { const z = -1.5 + i * 1.05; b.box(0.06, y(z) - 0.1, 0.2, P.cocoa, { at: [s * 1.06, 0, z], bevel: 0 }); }); }); b.poly([[1.1, 0, -2], [-1.1, 0, -2], [-1.1, 1.6, -2], [1.1, 1.6, -2]], P.clay);
    const up = (z) => y(z) + 0.012; arrow(b, up, 1.15, 1.25, P.tomato); arrow(b, up, 0.05, 1.25, P.tomato); arrow(b, up, -1.05, 1.25, P.tomato);
  }],
  ['boulder', 'Rolling boulder', 420, (b) => { b.rock(0.93, (d) => mix(P.stone, P.slate, 0.1 + 0.55 * noise(d.map((v) => v * 2.4 + 5), 4)), { detail: 3, bump: lump(12, 0.2) }); [[0, 0], [1, 2.1], [-0.6, 4.2], [0.5, 3.3]].forEach(([e, a], i) => { const n = [Math.cos(e) * Math.sin(a), Math.sin(e), Math.cos(e) * Math.cos(a)]; b.ball(1, i % 2 ? MOSS : dark(P.slate, 0.12), { at: n.map((v) => v * 0.915), scale: [0.3, 0.26, 0.07], rot: [(-e * 180) / Math.PI, (a * 180) / Math.PI, 0], sides: 7, bands: 3 }); }); }, 'none'],
  // Seen head-on and the same on both sides, so it looks right sliding either way.
  ['penguin', 'Sledging penguin', 1000, (b) => {
    each((z) => b.loft([{ p: [-0.8, 0.42, z * 0.36], r: 0.045 }, { p: [-0.72, 0.12, z * 0.36], r: 0.045 }, { p: [-0.5, 0.05, z * 0.36], r: 0.045 }, { p: [0.5, 0.05, z * 0.36], r: 0.045 }, { p: [0.72, 0.12, z * 0.36], r: 0.045 }, { p: [0.8, 0.42, z * 0.36], r: 0.045 }], P.butter, { sides: 5, round: 1, up: [0, 0, 1] })); times(3, (i) => b.box(1.44, 0.1, 0.27, i === 1 ? P.cream : P.tomato, { at: [0, 0.24, -0.3 + i * 0.3], bevel: 0 }));
    heap(b, [0, 0.62, 0], 0.68, [1.05, 0.68, 0.8], 4); heap(b, [0, 1.12, -0.05], 0.52, [1.05, 0.72, 0.85], 7);
    const coat = mix(P.ink, P.ocean, 0.25);
    // Lying on its belly with its head up, looking at you.
    b.ball(1, coat, { at: [0, 1.72, -0.2], scale: [0.52, 0.42, 0.68], sides: 13, bands: 8 }).ball(1, P.white, { at: [0, 1.63, -0.02], scale: [0.43, 0.34, 0.62], sides: 12, bands: 7 }); b.ball(0.44, coat, { at: [0, 2.13, 0.3], sides: 13, bands: 8 }); each((s) => { b.ball(1, P.white, { at: [s * 0.13, 2.1, 0.46], scale: [0.2, 0.24, 0.3], sides: 10, bands: 6 }).ball(0.062, P.ink, { at: [s * 0.16, 2.19, 0.745], scale: [1, 1.25, 0.6], sides: 8, bands: 4 }).ball(0.021, P.white, { at: [s * 0.16 + 0.02, 2.215, 0.775], sides: 5, bands: 3, glow: 0.6 }); b.ball(1, coat, { at: [s * 0.62, 1.86, 0.02], scale: [0.26, 0.07, 0.19], rot: [0, 0, s * 28], sides: 8, bands: 4 }).ball(1, P.tangerine, { at: [s * 0.24, 1.72, -0.86], scale: [0.14, 0.05, 0.18], rot: [-30, 0, 0], sides: 7, bands: 3 }); });
    b.cone(0.105, 0.26, P.tangerine, { at: [0, 2.05, 0.7], rot: [90, 0, 0], sides: 7 }); b.lathe([[0.455, 2.27], [0.44, 2.38], [0.3, 2.56], [0, 2.64]], P.tomato, { at: [0, 0, 0.28], sides: 12 }).torus(0.42, 0.065, P.cream, { at: [0, 2.31, 0.28], sides: 12, tube: 4 }).ball(0.11, P.cream, { at: [0, 2.7, 0.28], sides: 8, bands: 4 });
  }],
  ['bounce', 'Bounce cloud', 640, (b) => {
    times(10, (i) => { const a = (i / 10) * Math.PI * 2; b.rock(0.24, (d) => mix(PUFF, P.white, d[1] * 0.5 + 0.5), { at: [Math.sin(a) * 0.77, 0.12, Math.cos(a) * 0.77], scale: [1, 0.72, 1], detail: 1, smooth: true, glow: 0.15 }); });
    b.lathe([[0.78, 0.2], [0.72, 0.28]], P.butter, { sides: 18, glow: 0.3 }).lathe([[0.72, 0.28], [0.42, 0.335], [0, 0.35]], P.hibiscus, { sides: 18, round: true, glow: 0.15 }); const up = (z) => 0.366 - z * z * 0.09; arrow(b, up, 0.36, 0.78, P.white); arrow(b, up, -0.08, 0.78, P.white); arrow(b, up, -0.44, 0.5, P.butter);
  }],
  ['finish-arch', 'Finish arch', 1100, (b) => {
    each((s) => { b.loft([{ p: [s * 3.45, 0, 0], r: 0.36 }, { p: [s * 3.4, 1.8, 0], r: 0.25 }, { p: [s * 3.25, 3.6, 0], r: 0.24 }], (t) => (Math.floor(t * 6) % 2 ? P.cream : P.tomato), { sides: 9, round: 1 }); toadstool(b, { at: [s * 3.95, 0, 0.4], h: 0.5, r: 0.36, sides: 9, dots: null, cap: P.butter }); bloom(b, { at: [s * 3.25, 3.75, 0.3], r: 0.5, rot: [70, 0, 0], petals: 6 }); });
    times(12, (i) => { const u = i / 11 - 0.5, y = 3.55 - u * u * 1.2, w = 0.53; times(2, (r) => b.box(w, 0.42, 0.14, (i + r) % 2 ? P.ink : P.white, { at: [u * 5.9, y + r * 0.41, 0], rot: [0, 0, -u * 11], bevel: 0 })); });
    vine(b, [-3.2, 4.0, 0.02], [3.2, 4.0, 0.02], -0.55, { r: 0.09, color: P.jungle, leaves: 12, steps: 10 }); b.lathe([[0, 0], [0.5, 0], [0.5, 0.14], [0, 0.14]], P.butter, { at: [0, 4.75, -0.07], rot: [90, 0, 0], sides: 14 }); paw(b, [0, 4.72, 0.08], 0.62, P.tomato);
  }],
].map(([id, name, limit, build, shade]) => ({ id, name, group: 'track', limit, build, ...(shade && { shade }), ...(id === 'boulder' && { radius: 0.95 }) }));

// Everything collectable is about 0.8 across and centred on its middle, so it can spin and bob.
function paw(b, [x, y, z], s, color, glow = 0) {
  const pad = (cx, cy, rx, ry, sides) => b.poly(Array.from({ length: sides }, (_, i) => { const a = (i / sides) * Math.PI * 2; return [x + (cx + Math.cos(a) * rx) * s, y + (cy + Math.sin(a) * ry) * s, z]; }), color, { glow });
  pad(0, -0.14, 0.32, 0.25, 12); [[-0.36, 0.12], [-0.13, 0.32], [0.13, 0.32], [0.36, 0.12]].forEach(([cx, cy]) => pad(cx, cy, 0.105, 0.15, 8));
}
const GOLDEN = mix(P.butter, P.tangerine, 0.35);
const pickups = [
  ['coin', 'Paw coin', 300, (b) => { b.lathe([[0, -0.05], [0.33, -0.05], [0.4, -0.075], [0.4, 0.075], [0.33, 0.05], [0, 0.05]], (p) => (Math.hypot(p[0], p[2]) < 0.3 ? GOLDEN : P.butter), { rot: [90, 0, 0], sides: 20, smooth: false, glow: 0.25 }); const mark = make((c) => paw(c, [0, 0, 0.056], 0.56, light(P.butter, 0.35), 0.4)); b.add(mark).add(mark, { rot: [0, 180, 0] }); }],
  ['heart', 'Heart', 420, (b) => { const o = { glow: 0.2, round: 3, up: [0, 0, 1], sides: 12 }; each((s) => b.loft([{ p: [s * 0.18, 0.15, 0], r: [0.21, 0.17] }, { p: [s * 0.13, -0.05, 0], r: [0.2, 0.16] }, { p: [0, -0.33, 0], r: [0.05, 0.05] }], P.hibiscus, o)); b.ball(1, P.white, { at: [-0.24, 0.22, 0.155], scale: [0.065, 0.045, 0.03], rot: [0, 0, 35], sides: 7, bands: 3, glow: 0.8 }); }],
  ['magnet', 'Coin magnet', 320, (b) => { const pts = Array.from({ length: 9 }, (_, i) => { const a = Math.PI * (i / 8); return { p: [Math.cos(a) * 0.25, 0.08 + Math.sin(a) * 0.25, 0], r: 0.125 }; }); b.loft([{ p: [0.25, -0.12, 0], r: 0.125 }, ...pts, { p: [-0.25, -0.12, 0], r: 0.125 }], P.tomato, { sides: 8, round: 1, glow: 0.2 }); each((s) => b.cylinder(0.135, 0.2, P.white, { at: [s * 0.25, -0.38, 0], sides: 9, glow: 0.25 })); each((s) => b.box(0.06, 0.14, 0.05, P.butter, { at: [s * 0.45, -0.38, 0], rot: [0, 0, -s * 35], bevel: 0, glow: 0.7 })); }],
  ['shield', 'Shield bubble', 420, (b) => { b.rock(0.32, light(P.sky, 0.15), { detail: 3, smooth: true, glow: 0.35 }); b.torus(0.375, 0.032, P.lagoon, { sides: 20, tube: 4, rot: [72, 0, 18], glow: 0.4 }); b.ball(1, P.white, { at: [-0.12, 0.16, 0.25], scale: [0.09, 0.06, 0.03], rot: [-30, -25, 30], sides: 7, bands: 3, glow: 1 }); b.ball(1, P.white, { at: [0.1, -0.16, 0.265], scale: [0.04, 0.03, 0.02], sides: 6, bands: 3, glow: 1 }); }],
  ['stampede', 'Stampede horn', 420, (b) => { b.loft([{ p: [0.36, 0.3, 0], r: 0.03 }, { p: [0.35, 0.14, 0], r: 0.055 }, { p: [0.28, -0.01, 0], r: 0.08 }, { p: [0.17, -0.11, 0], r: 0.105 }, { p: [0.03, -0.14, 0], r: 0.13 }, { p: [-0.12, -0.09, 0], r: 0.155 }, { p: [-0.2, -0.03, 0], r: 0.17 }], (t) => ((t > 0.33 && t < 0.5) || t > 0.84 ? P.tomato : P.cream), { sides: 10, up: [0, 0, 1], round: 1, glow: 0.2 }); b.lathe([[0.15, 0], [0.25, 0.16], [0.27, 0.18], [0.2, 0.17], [0, 0.03]], (p) => (Math.hypot(p[0], p[2]) < 0.16 ? P.cocoa : P.butter), { at: [-0.19, -0.04, 0], rot: [0, 0, 48], sides: 14, glow: 0.2 }); times(3, (i) => b.box(0.05, 0.16, 0.05, P.tangerine, { at: [-0.42 + i * 0.15 - (i === 1 ? 0.04 : 0), 0.24 + (i ? 0.03 : -0.06), 0], rot: [0, 0, 62 - i * 28], bevel: 0, glow: 0.7 })); }],
].map(([id, name, limit, build]) => ({ id, name, group: 'pickups', limit, build, shade: 'air', reach: 0.25 }));

// ---- hats ----
// The brim's middle is at the origin and the front faces +z. HAT_SEATS in runners.mjs puts them on each animal.
const hats = [
  ['party', 'Party hat', (b) => { times(5, (i) => { const r = (t) => 0.15 * (1 - t / 5.3); b.lathe([[r(i), i * 0.075], [r(i + 1), (i + 1) * 0.075]], [P.hibiscus, P.butter, P.lagoon][i % 3], { sides: 12 }); }); b.rock(0.055, P.butter, { at: [0, 0.4, 0], detail: 1, glow: 0.3 }); }],
  ['straw', 'Straw hat', (b) => { b.lathe([[0, -0.012], [0.25, -0.022], [0.25, 0], [0.14, 0.02]], P.sand, { sides: 14, smooth: false }).lathe([[0.146, 0.012], [0.142, 0.06]], P.tomato, { sides: 14 }).lathe([[0.14, 0.06], [0.125, 0.12], [0.075, 0.15], [0, 0.155]], light(P.sand, 0.18), { sides: 14, round: true }); bloom(b, { at: [0.1, 0.045, 0.115], r: 0.06, rot: [80, 38, 0], petals: 4 }); }],
  ['bobble', 'Bobble hat', (b) => { b.lathe([[0.17, 0.05], [0.16, 0.11]], P.lagoon, { sides: 13 }).lathe([[0.16, 0.11], [0.132, 0.165]], P.cream, { sides: 13 }).lathe([[0.132, 0.165], [0.075, 0.215], [0, 0.23]], P.lagoon, { sides: 13, round: true }).torus(0.158, 0.036, P.tomato, { at: [0, 0.03, 0], sides: 13, tube: 5 }); b.rock(0.068, P.cream, { at: [0, 0.265, 0], detail: 1 }); }],
  ['cowboy', 'Cowboy hat', (b) => { const n = 16, felt = P.clay, at = (a, r) => { const x = Math.sin(a) * r * 1.08, z = Math.cos(a) * r; return [x, 0.075 * Math.pow(Math.abs(Math.sin(a)), 2) * (r > 0.2 ? 1 : 0), z]; }; times(n, (i) => { const [a, c] = [(i / n) * Math.PI * 2, ((i + 1) / n) * Math.PI * 2], q = [at(a, 0.12), at(a, 0.25), at(c, 0.25), at(c, 0.12)]; b.poly(q, felt); const u = q.map(([x, y, z]) => [x, y - 0.014, z]); b.poly([...u].reverse(), dark(felt)); b.poly([q[1], u[1], u[2], q[2]], dark(felt, 0.1)); }); b.lathe([[0.135, 0], [0.13, 0.045]], P.butter, { sides: 12, scale: [1, 1, 1.12] }).lathe([[0.128, 0.045], [0.112, 0.15], [0.085, 0.175], [0, 0.152]], felt, { sides: 12, scale: [0.92, 1, 1.14] }); star(b, [0, 0.085, 0.142], 0.035, P.butter, { depth: 0.012 }); }],
  ['pirate', 'Pirate hat', (b) => { const coat = mix(P.ink, P.ocean, 0.12); b.ball(0.155, coat, { from: 0, sides: 12, bands: 3 }).lathe([[0, 0], [0.155, 0]], coat, { sides: 12, rot: [180, 0, 0] }); const top = [[-0.27, 0.045], [-0.19, 0.12], [-0.09, 0.2], [0, 0.235], [0.09, 0.2], [0.19, 0.12], [0.27, 0.045]]; for (const s of [1, -1]) { const z = (x, y) => s * (0.15 - Math.abs(x) * 0.36 + y * 0.16); times(6, (i) => { const [[x0, y0], [x1, y1]] = [top[i], top[i + 1]]; const q = [[x0, -0.01, z(x0, 0)], [x1, -0.01, z(x1, 0)], [x1, y1, z(x1, y1)], [x0, y0, z(x0, y0)]], rim = [[x0, y0, z(x0, y0)], [x1, y1, z(x1, y1)], [x1 * 1.03, y1 + 0.022, z(x1, y1)], [x0 * 1.03, y0 + 0.022, z(x0, y0)]]; for (const [f, c] of [[q, coat], [rim, P.butter]]) { b.poly(s > 0 ? f : [...f].reverse(), c); b.poly((s > 0 ? [...f].reverse() : f).map(([x, y, d]) => [x, y, d - s * 0.014]), dark(c, 0.2)); } }); } paw(b, [0, 0.105, 0.178], 0.13, P.cream); }],
  ['wizard', 'Wizard hat', (b) => { const c = mix(P.orchid, P.ocean, 0.45); b.lathe([[0, -0.012], [0.235, -0.02], [0.235, 0], [0.14, 0.015]], c, { sides: 13, smooth: false }).lathe([[0.142, 0.01], [0.13, 0.055]], P.butter, { sides: 12 }); b.loft([{ p: [0, 0.05, 0], r: 0.13 }, { p: [0, 0.2, -0.01], r: 0.085 }, { p: [0.02, 0.32, -0.035], r: 0.05 }, { p: [0.065, 0.4, -0.06], r: 0.018 }], c, { sides: 10, round: 1 }); star(b, [0, 0.13, 0.112], 0.042, P.butter, { depth: 0.014, rot: [-18, 0, 0] }); star(b, [0.03, 0.17, -0.112], 0.045, P.butter, { depth: 0.014, rot: [18, 0, 0] }); }],
  ['viking', 'Viking helmet', (b) => { b.lathe([[0.16, 0.03], [0.15, 0.1], [0.1, 0.165], [0, 0.19]], P.slate, { sides: 12, round: true }).lathe([[0.17, -0.01], [0.172, 0.045], [0.15, 0.05]], P.butter, { sides: 12, smooth: false }).loft([[0.03, 0.166], [0.115, 0.146], [0.178, 0.09], [0.2, 0], [0.178, -0.09], [0.115, -0.146], [0.03, -0.166]].map(([y, z]) => ({ p: [0, y, z], r: [0.024, 0.008] })), P.butter, { sides: 4, up: [1, 0, 0] }); each((s) => { b.loft([{ p: [s * 0.13, 0.09, 0], r: 0.042 }, { p: [s * 0.215, 0.13, 0], r: 0.036 }, { p: [s * 0.235, 0.225, 0], r: 0.012 }], P.cream, { sides: 7, round: 1, up: [0, 0, 1] }); }); }],
  ['crown', 'Crown', (b) => { const n = 12, g = mix(P.butter, P.tangerine, 0.12), R = 0.15; times(n, (i) => { const [a, c] = [(i / n) * Math.PI * 2, ((i + 1) / n) * Math.PI * 2], P0 = (t, y) => [Math.sin(t) * (R + y * 0.16), y, Math.cos(t) * (R + y * 0.16)], [h0, h1] = i % 2 ? [0.19, 0.09] : [0.09, 0.19], q = [P0(a, 0), P0(c, 0), P0(c, h1), P0(a, h0)]; b.poly(q, i % 2 ? g : light(g, 0.15), { glow: 0.15 }); b.poly([...q].reverse().map(([x, y, z]) => [x * 0.93, y, z * 0.93]), dark(g, 0.2)); if (i % 2) b.rock(0.022, P.tomato, { at: P0(a, 0.2), detail: 1, glow: 0.3 }); }); b.torus(0.153, 0.018, g, { at: [0, 0.012, 0], sides: 12, tube: 3 }); b.ball(0.032, P.lagoon, { at: [0, 0.055, 0.157], scale: [1, 1, 0.5], sides: 6, bands: 3, glow: 0.4 }); }],
].map(([id, name, build]) => ({ id, name, group: 'hats', limit: 250, build, shade: 'air', reach: 0.08 }));

export const KINDS = { low: 'low', high: 'high', tall: 'tall', 'wide-low': 'low', 'wide-high': 'high' };
// Fair hit boxes: a little smaller than the art, so a near miss is a miss.
const BOXES = { low: [-0.85, 0, -0.25, 0.85, 0.62, 0.25], high: [-1, 1.05, -0.12, 1, 2.6, 0.12], tall: [-0.75, 0, -0.45, 0.75, 2.6, 0.45], 'wide-low': [-3.3, 0, -0.25, 3.3, 0.66, 0.25], 'wide-high': [-3.3, 1.05, -0.12, 3.3, 2.6, 0.12] };
// Roughly 60 things are on screen at once, which these limits keep under 50,000 triangles.
const LIMIT = { obstacle: 600, wide: 700, path: 60, under: 120, side: 700, scenery: 430 };
const zone = (id, list) => list.map(([part, name, build]) => {
  if (KINDS[part]) return { id: `${part}-${id}`, name, group: 'obstacles', zone: id, kind: KINDS[part], wide: part.startsWith('wide'), box: BOXES[part], limit: part.startsWith('wide') ? LIMIT.wide : LIMIT.obstacle, build };
  if (['path', 'under', 'side'].includes(part)) return { id: `${part}-${id}`, name, group: 'ground', zone: id, limit: LIMIT[part], build, shade: part === 'side' ? 'ground' : 'none' };
  return { id: part, name, group: 'scenery', zone: id, limit: LIMIT.scenery, build };
});
export const MODELS = [...zone('jungle', jungle), ...zone('river', river), ...zone('ruins', ruins), ...zone('canyon', canyon), ...zone('caves', caves), ...zone('peaks', peaks), ...zone('isles', isles), ...track, ...pickups, ...hats];

export const buildModel = (def) => fitted(def.limit, () => make(def.build));
