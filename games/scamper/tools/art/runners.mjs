// The six runners. Every part is modelled where it sits on the standing animal (feet on y = 0, face to +z),
// and export.mjs moves it so that its pivot is the node's origin.
import { Builder, PAINT as P, mix } from './builder.mjs';

const make = (fn) => { const b = new Builder(); fn(b); return b; };
const dark = (c, t = 0.25) => mix(c, P.ink, t);
const light = (c, t = 0.3) => mix(c, P.white, t);
const each = (fn) => { fn(-1); fn(1); };

export const PIVOTS = {
  body: [0, 0.36, 0], head: [0, 0.72, 0.01], tail: [0, 0.46, -0.17],
  'leg-fl': [0.2, 0.66, 0], 'leg-fr': [-0.2, 0.66, 0], 'leg-bl': [0.12, 0.36, 0], 'leg-br': [-0.12, 0.36, 0],
};
export const PARENTS = { head: 'body', tail: 'body', 'leg-fl': 'body', 'leg-fr': 'body' };

// ---- shared parts ----
// Markings are shallow ellipsoids that poke through the coat, so their edges are smooth curves.
const patch = (b, color, at, scale, sides = 14) => b.ball(1, color, { at, scale, sides, bands: Math.round(sides * 0.6) });
const trunk = (b, coat, belly, { w = 0.235, d = 0.2, y0 = 0.33, y1 = 0.72 } = {}) => {
  const y = (y0 + y1) / 2, h = (y1 - y0) / 2 + 0.05;
  patch(b, coat, [0, y, 0], [w, h, d]); patch(b, belly, [0, y - 0.02, 0.1], [w * 0.68, h * 0.8, d * 0.64]);
};
const eye = (b, x, y, z, r = 0.075, { turn = 14, white = P.white, iris = P.ink } = {}) => {
  const s = Math.sign(x), a = (s * turn * Math.PI) / 180;
  const out = (q, dx = 0, dy = 0) => [x + Math.sin(a) * r * q + dx * r, y + dy * r, z + Math.cos(a) * r * q];
  b.ball(r, white, { at: out(0), scale: [0.92, 1.15, 0.5], rot: [0, s * turn, 0], sides: 14, bands: 7 });
  b.ball(r, iris, { at: out(0.2, -s * 0.08), scale: [0.62, 0.84, 0.42], rot: [0, s * turn, 0], sides: 12, bands: 6 });
  b.ball(r * 0.27, P.white, { at: out(0.52, 0.16 - s * 0.08, 0.34), scale: [1, 1, 0.6], sides: 7, bands: 4, glow: 0.6 });
};
const leg = (s, coat, foot, { r = 0.075, long = 0.13, wide = 0.085, x = 0.12 } = {}) => make((b) => {
  b.loft([{ p: [s * x, 0.38, 0], r: r * 1.15 }, { p: [s * x, 0.12, 0], r }], coat, { sides: 8, round: 2 });
  b.ball(1, foot, { at: [s * x, 0.055, 0.045], scale: [wide * 1.12, 0.066, long * 1.08], sides: 10, bands: 5 });
});
const arm = (s, coat, hand, { r = 0.055, length = 0.26, spread = 0.09, palm = 0.072 } = {}) => make((b) => {
  const [x, y] = [s * 0.2, 0.655];
  b.loft([{ p: [x, y, 0], r: r * 1.1 }, { p: [x + s * spread * 0.7, y - length * 0.55, 0.01], r }, { p: [x + s * spread, y - length, 0.03], r: r * 0.95 }], coat, { sides: 7, round: 2 });
  b.ball(palm, hand, { at: [x + s * spread, y - length - 0.02, 0.035], sides: 8, bands: 5 });
});
const both = (fn, name) => ({ [`${name}l`]: fn(1), [`${name}r`]: fn(-1) });
const scarf = (b, color, { y = 0.7, r = 0.165, tails = true } = {}) => {
  b.torus(r, 0.05, color, { at: [0, y, 0], sides: 14, tube: 5, flat: 0.9, scale: [1.05, 1, 0.98] });
  if (tails) each((s) => b.box(0.11, 0.26, 0.035, s > 0 ? color : dark(color, 0.12), { at: [s * 0.05, y - 0.25, -0.215], rot: [14, 0, s * 13], bevel: 0.012 }));
};
const muzzle = (b, color, { y = 0.93, z = 0.28, w = 0.17, h = 0.115, d = 0.15 } = {}) => b.ball(1, color, { at: [0, y, z], scale: [w, h, d], sides: 10, bands: 6 });
const nose = (b, y, z, r = 0.045, color = P.ink) => b.ball(r, color, { at: [0, y, z], scale: [1.25, 0.85, 0.8], sides: 7, bands: 4 });
const blush = (b, x, y, z, color = P.hibiscus) => each((s) => b.ball(0.05, color, { at: [s * x, y, z], scale: [1, 0.7, 0.35], rot: [0, s * 38, 0], sides: 7, bands: 3 }));
const skull = (b, paint, { y = 1.0, w = 0.33, h = 0.285, d = 0.29 } = {}) => patch(b, paint, [0, y, 0.02], [w, h, d], 18);

// ---- fox ----
const FOX = mix(P.tangerine, P.tomato, 0.22), SOCK = mix(P.ink, P.cocoa, 0.35);
const fox = () => ({
  body: make((b) => { trunk(b, FOX, P.cream); scarf(b, P.lagoon); }),
  head: make((b) => {
    skull(b, FOX); each((s) => patch(b, P.cream, [s * 0.135, 0.915, 0.1], [0.195, 0.135, 0.205]));
    b.loft([{ p: [0, 0.94, 0.2], r: [0.15, 0.1] }, { p: [0, 0.93, 0.36], r: [0.075, 0.06] }, { p: [0, 0.935, 0.42], r: 0.035 }], (t, u) => (u > 0.25 && u < 0.75 ? FOX : P.cream), { sides: 12, up: [0, 1, 0] });
    nose(b, 0.965, 0.455);
    each((s) => {
      eye(b, s * 0.135, 1.03, 0.275);
      b.loft([{ p: [s * 0.2, 1.2, 0], r: [0.115, 0.05] }, { p: [s * 0.235, 1.34, -0.005], r: [0.075, 0.04] }], FOX, { sides: 8, round: 1, up: [0, 0, 1] });
      b.loft([{ p: [s * 0.24, 1.36, -0.006], r: [0.066, 0.037] }, { p: [s * 0.262, 1.45, -0.01], r: [0.018, 0.016] }], SOCK, { sides: 8, round: 1 });
      b.ball(1, P.cream, { at: [s * 0.208, 1.26, 0.035], scale: [0.06, 0.1, 0.03], rot: [0, 0, -s * 13], sides: 7, bands: 4 });
    });
  }),
  tail: make((b) => b.loft([{ p: [0, 0.45, -0.17], r: 0.06 }, { p: [0, 0.47, -0.32], r: 0.12 }, { p: [0, 0.58, -0.45], r: 0.165 }, { p: [0, 0.74, -0.5], r: 0.165 }, { p: [0, 0.88, -0.47], r: 0.115 }, { p: [0, 0.98, -0.41], r: 0.045 }], (t) => (t > 0.6 ? P.cream : FOX), { sides: 11, up: [1, 0, 0] })),
  ...both((s) => arm(s, FOX, SOCK), 'leg-f'), ...both((s) => leg(s, FOX, SOCK), 'leg-b'),
});

// ---- tree frog ----
const FROG = mix(P.leaf, P.lime, 0.42);
const frog = () => ({
  body: make((b) => {
    trunk(b, FROG, P.cream, { w: 0.25 }); each((s) => patch(b, P.ocean, [s * 0.1, 0.5, 0.0], [0.17, 0.15, 0.12]));
    [[0.08, 0.6, -0.185], [-0.09, 0.52, -0.19], [0.03, 0.42, -0.19]].forEach((at, i) => b.ball([0.05, 0.06, 0.045][i], P.jungle, { at, scale: [1, 1, 0.4], sides: 8, bands: 3 }));
  }),
  head: make((b) => {
    skull(b, FROG, { y: 0.95, w: 0.4, h: 0.24, d: 0.3 }); patch(b, P.cream, [0, 0.845, 0.055], [0.35, 0.145, 0.262]);
    b.loft([-1, -0.5, 0, 0.5, 1].map((q) => ({ p: [q * 0.25, 0.905 + q * q * 0.045, 0.318 - q * q * 0.07], r: 0.014 })), P.ink, { sides: 5, round: 1, up: [0, 1, 0] });
    each((s) => {
      b.ball(0.13, FROG, { at: [s * 0.2, 1.16, 0.06], sides: 11, bands: 7 });
      b.ball(0.105, P.tomato, { at: [s * 0.212, 1.17, 0.115], sides: 10, bands: 6 });
      b.ball(1, P.ink, { at: [s * 0.22, 1.175, 0.196], scale: [0.045, 0.078, 0.034], rot: [0, s * 14, 0], sides: 10, bands: 6 });
      b.ball(0.024, P.white, { at: [s * 0.222 + 0.016, 1.205, 0.219], sides: 5, bands: 3, glow: 0.6 });
      b.ball(0.014, P.jungle, { at: [s * 0.045, 0.99, 0.318], sides: 5, bands: 3 });
    });
    [[0.1, 1.1, -0.2, 0.05], [-0.13, 1.07, -0.21, 0.06], [0.01, 0.97, -0.285, 0.045]].forEach(([x, y, z, r]) => b.ball(r, P.jungle, { at: [x, y, z], scale: [1, 1, 0.6], sides: 8, bands: 4 }));
    blush(b, 0.29, 0.99, 0.215);
  }),
  // Frogs have no tail, so this one wears its tail node as a leaf rucksack.
  tail: make((b) => {
    b.box(0.25, 0.26, 0.13, P.clay, { at: [0, 0.42, -0.25], bevel: 0.035 }).box(0.27, 0.1, 0.15, P.butter, { at: [0, 0.6, -0.25], bevel: 0.03 }).box(0.06, 0.07, 0.03, P.cream, { at: [0, 0.57, -0.33], bevel: 0.01 });
    b.loft([{ p: [-0.17, 0.72, -0.25], r: 0.055 }, { p: [0.17, 0.72, -0.25], r: 0.055 }], P.lagoon, { sides: 8, round: 2, up: [0, 1, 0] });
  }),
  ...both((s) => make((b) => {
    b.add(arm(s, FROG, P.tangerine, { r: 0.045, spread: 0.13, palm: 0.06 }));
    for (const q of [-1, 0, 1]) b.ball(0.03, P.tangerine, { at: [s * 0.33 + q * 0.05, 0.33, 0.06], sides: 6, bands: 3 });
  }), 'leg-f'),
  ...both((s) => make((b) => {
    b.add(leg(s, FROG, P.tangerine, { long: 0.14, wide: 0.1, x: 0.13 }));
    for (const q of [-1, 0, 1]) b.ball(0.036, P.tangerine, { at: [s * 0.13 + q * 0.075, 0.036, 0.175 - Math.abs(q) * 0.02], sides: 6, bands: 3 });
  }), 'leg-b'),
});

// ---- monkey ----
const FUR = mix(P.cocoa, P.clay, 0.3), SKIN = mix(P.sand, P.cream, 0.35);
const monkey = () => ({
  body: make((b) => { trunk(b, FUR, SKIN); scarf(b, P.tomato); }),
  head: make((b) => {
    skull(b, FUR, { w: 0.32 });
    each((s) => {
      b.ball(1, SKIN, { at: [s * 0.1, 1.05, 0.2], scale: [0.14, 0.14, 0.12], sides: 10, bands: 6 });
      b.ball(1, FUR, { at: [s * 0.35, 1.01, 0], scale: [0.125, 0.135, 0.05], sides: 10, bands: 5 });
      b.ball(1, SKIN, { at: [s * 0.357, 1.005, 0.03], scale: [0.085, 0.095, 0.04], sides: 9, bands: 4 });
      eye(b, s * 0.11, 1.055, 0.298, 0.068);
      b.ball(0.014, P.cocoa, { at: [s * 0.03, 0.955, 0.392], sides: 5, bands: 3 });
    });
    muzzle(b, SKIN, { y: 0.91, z: 0.24, w: 0.2, h: 0.13, d: 0.17 });
    b.loft([-1, -0.5, 0, 0.5, 1].map((q) => ({ p: [q * 0.1, 0.865 + q * q * 0.03, 0.4 - q * q * 0.03], r: 0.012 })), P.cocoa, { sides: 5, round: 1, up: [0, 1, 0] });
    for (const [x, tip] of [[-0.05, -0.09], [0, 0.02], [0.05, 0.11]]) b.loft([{ p: [x, 1.25, 0.03], r: 0.045 }, { p: [tip, 1.36, 0.05], r: 0.014 }], FUR, { sides: 6, round: 1 });
  }),
  tail: make((b) => {
    // Down, back and up, then a curl that ends facing the animal.
    const curl = Array.from({ length: 8 }, (_, i) => { const a = 0.3 + i * 0.66, r = 0.15 - i * 0.008; return { p: [0, 0.8 - Math.cos(a) * r, -0.42 - Math.sin(a) * r + 0.02], r: 0.041 }; });
    b.loft([{ p: [0, 0.45, -0.17], r: 0.045 }, { p: [0, 0.42, -0.28], r: 0.043 }, { p: [0, 0.5, -0.37], r: 0.042 }, { p: [0, 0.6, -0.4], r: 0.041 }, ...curl], (t) => (t > 0.8 ? SKIN : FUR), { sides: 7, up: [1, 0, 0], round: 2 });
  }),
  ...both((s) => arm(s, FUR, SKIN, { length: 0.3, spread: 0.12 }), 'leg-f'), ...both((s) => leg(s, FUR, SKIN), 'leg-b'),
});

// ---- armadillo ----
const SHELL = mix(P.orchid, P.hibiscus, 0.25), HIDE = mix(P.sand, P.hibiscus, 0.2);
const armadillo = () => ({
  body: make((b) => {
    trunk(b, HIDE, P.cream, { w: 0.21, d: 0.17 });
    // Overlapping bands: wide enough that the slide clip reads as a rolling ball.
    b.loft([[0.3, 0.16], [0.36, 0.245], [0.42, 0.275], [0.48, 0.29], [0.54, 0.29], [0.6, 0.275], [0.66, 0.24], [0.72, 0.18]].map(([y, r]) => ({ p: [0, y, -0.085], r: [r, r * 0.78] })), (t) => (Math.floor(t * 7 + 1e-6) % 2 ? SHELL : light(SHELL, 0.42)), { sides: 14, up: [0, 0, 1], round: 2 });
  }),
  head: make((b) => {
    skull(b, HIDE, { w: 0.29, h: 0.27, d: 0.28 }); patch(b, SHELL, [0, 1.075, -0.035], [0.285, 0.24, 0.265], 16);
    patch(b, light(SHELL, 0.42), [0, 1.13, -0.03], [0.2, 0.215, 0.22]);
    b.loft([{ p: [0, 0.93, 0.2], r: [0.13, 0.11] }, { p: [0, 0.9, 0.38], r: [0.075, 0.065] }, { p: [0, 0.905, 0.46], r: 0.045 }], HIDE, { sides: 10, up: [0, 1, 0] });
    nose(b, 0.93, 0.5, 0.04, dark(P.hibiscus, 0.15));
    each((s) => {
      eye(b, s * 0.13, 1.03, 0.255, 0.07);
      b.loft([{ p: [s * 0.18, 1.18, -0.02], r: [0.055, 0.03] }, { p: [s * 0.235, 1.32, -0.03], r: [0.07, 0.03] }, { p: [s * 0.255, 1.4, -0.035], r: [0.04, 0.025] }], HIDE, { sides: 8, round: 2 });
    });
    blush(b, 0.19, 0.925, 0.215);
  }),
  tail: make((b) => b.loft([{ p: [0, 0.4, -0.2], r: 0.085 }, { p: [0, 0.33, -0.38], r: 0.065 }, { p: [0, 0.32, -0.52], r: 0.045 }, { p: [0, 0.37, -0.63], r: 0.022 }], (t) => (Math.floor(t * 6) % 2 ? light(SHELL, 0.42) : SHELL), { sides: 8, up: [1, 0, 0], round: 2 })),
  ...both((s) => arm(s, HIDE, dark(HIDE, 0.18), { length: 0.24 }), 'leg-f'), ...both((s) => leg(s, HIDE, dark(HIDE, 0.18)), 'leg-b'),
});

// ---- toucan ----
const PLUME = mix(P.ink, P.ocean, 0.22);
const toucan = () => ({
  body: make((b) => trunk(b, PLUME, P.cream, { w: 0.24, d: 0.21 })),
  head: make((b) => {
    skull(b, PLUME, { w: 0.3, h: 0.285, d: 0.28 }); patch(b, P.cream, [0, 0.93, 0.075], [0.255, 0.225, 0.242]);
    b.loft([{ p: [0, 0.97, 0.2], r: [0.13, 0.13] }, { p: [0, 1.0, 0.36], r: [0.115, 0.145] }, { p: [0, 0.99, 0.52], r: [0.095, 0.13] }, { p: [0, 0.94, 0.65], r: [0.07, 0.09] }, { p: [0, 0.87, 0.73], r: [0.035, 0.04] }], (t, u) => (t > 0.72 ? P.ink : u > 0.34 && u < 0.66 ? P.butter : P.tangerine), { sides: 12, up: [0, 1, 0], round: 2 });
    each((s) => {
      b.ball(1, P.lagoon, { at: [s * 0.18, 1.07, 0.21], scale: [0.105, 0.11, 0.05], rot: [0, s * 38, 0], sides: 10, bands: 4 });
      eye(b, s * 0.197, 1.075, 0.238, 0.07, { turn: 38 });
      b.loft([{ p: [s * 0.03, 1.26, -0.02], r: 0.04 }, { p: [s * 0.07, 1.4, -0.09], r: 0.012 }], P.tomato, { sides: 6, round: 1 });
    });
    b.loft([{ p: [0, 1.27, 0], r: 0.045 }, { p: [0, 1.46, -0.07], r: 0.012 }], P.tomato, { sides: 6, round: 1 });
  }),
  tail: make((b) => [[-0.1, P.tomato], [0.1, P.tomato], [0, P.butter]].forEach(([x, c], i) => {
    const lift = i === 2 ? 0.045 : 0;
    b.loft([{ p: [x * 0.4, 0.45, -0.16], r: [0.05, 0.028] }, { p: [x, 0.53 + lift, -0.31], r: [0.08, 0.026] }, { p: [x * 1.7, 0.66 + lift, -0.45], r: [0.06, 0.02] }], c, { sides: 8, up: [0, 1, 0], round: 2 });
  })),
  ...both((s) => make((b) => {
    b.loft([{ p: [s * 0.2, 0.66, 0], r: [0.05, 0.08] }, { p: [s * 0.29, 0.5, -0.02], r: [0.04, 0.135] }, { p: [s * 0.32, 0.36, -0.05], r: [0.03, 0.11] }], PLUME, { sides: 9, up: [0, 0, 1], round: 2 });
    [[0.35, 0.29, 0.02, P.lagoon], [0.345, 0.27, -0.07, P.butter], [0.335, 0.29, -0.15, P.tomato]].forEach(([x, y, z, c]) => b.loft([{ p: [s * 0.32, 0.38, z], r: [0.025, 0.045] }, { p: [s * x, y, z], r: [0.02, 0.035] }], c, { sides: 6, up: [0, 0, 1], round: 1 }));
  }), 'leg-f'),
  ...both((s) => make((b) => {
    b.loft([{ p: [s * 0.11, 0.38, 0], r: 0.085 }, { p: [s * 0.11, 0.25, 0], r: 0.055 }], PLUME, { sides: 8, round: 2 });
    b.loft([{ p: [s * 0.11, 0.24, 0], r: 0.032 }, { p: [s * 0.11, 0.05, 0], r: 0.032 }], P.lagoon, { sides: 6, round: 1 });
    for (const q of [-1, 0, 1]) b.loft([{ p: [s * 0.11, 0.035, 0], r: 0.033 }, { p: [s * 0.11 + q * 0.075, 0.03, 0.14 - Math.abs(q) * 0.02], r: 0.03 }], P.lagoon, { sides: 6, up: [0, 1, 0], round: 1 });
  }), 'leg-b'),
});

// ---- jaguar ----
const GOLD = mix(P.butter, P.tangerine, 0.38), SPOT = mix(P.ink, P.cocoa, 0.45);
const spots = (b, list) => list.forEach(([x, y, z, r, yaw = 0, pitch = 0]) => b.ball(r, SPOT, { at: [x, y, z], scale: [1, 0.85, 0.3], rot: [pitch, yaw, 0], sides: 7, bands: 3 }));
const jaguar = () => ({
  body: make((b) => {
    trunk(b, GOLD, P.cream); scarf(b, P.jungle);
    spots(b, [[0.1, 0.42, -0.185, 0.045, 160], [-0.1, 0.45, -0.185, 0.045, 200], [0, 0.35, -0.17, 0.04, 180, 25], [0.2, 0.52, -0.09, 0.045, 115], [-0.2, 0.52, -0.09, 0.045, 245], [0.205, 0.4, -0.03, 0.04, 100], [-0.205, 0.4, -0.03, 0.04, 260]]);
  }),
  head: make((b) => {
    skull(b, GOLD, { w: 0.34 });
    muzzle(b, P.cream, { y: 0.91, z: 0.235, w: 0.18, h: 0.12, d: 0.17 }); nose(b, 0.965, 0.385, 0.05, P.hibiscus);
    b.loft([-1, -0.5, 0, 0.5, 1].map((q) => ({ p: [q * 0.09, 0.875 + Math.abs(q) * -0.012 + q * q * 0.03, 0.397 - q * q * 0.03], r: 0.011 })), SPOT, { sides: 5, round: 1, up: [0, 1, 0] });
    each((s) => {
      eye(b, s * 0.14, 1.04, 0.275);
      b.ball(1, GOLD, { at: [s * 0.23, 1.23, 0], scale: [0.105, 0.105, 0.055], sides: 9, bands: 5 });
      b.ball(1, P.cream, { at: [s * 0.232, 1.225, 0.032], scale: [0.066, 0.066, 0.04], sides: 8, bands: 4 });
      b.ball(1, SPOT, { at: [s * 0.235, 1.24, -0.035], scale: [0.07, 0.07, 0.035], sides: 8, bands: 4 });
    });
    spots(b, [[0, 1.25, 0.15, 0.035, 0, -60], [0.1, 1.225, 0.17, 0.035, 25, -50], [-0.1, 1.225, 0.17, 0.035, -25, -50], [0.12, 1.12, -0.225, 0.055, 155, 25], [-0.12, 1.12, -0.225, 0.055, 205, 25], [0, 0.98, -0.27, 0.055, 180], [0.21, 0.98, -0.19, 0.05, 130], [-0.21, 0.98, -0.19, 0.05, 230], [0.32, 1.0, 0.04, 0.04, 90], [-0.32, 1.0, 0.04, 0.04, 270]]);
  }),
  tail: make((b) => b.loft([{ p: [0, 0.45, -0.17], r: 0.05 }, { p: [0, 0.41, -0.34], r: 0.05 }, { p: [0, 0.46, -0.48], r: 0.05 }, { p: [0, 0.6, -0.54], r: 0.052 }, { p: [0, 0.75, -0.5], r: 0.056 }, { p: [0, 0.86, -0.42], r: 0.05 }], (t) => (t > 0.8 || (t > 0.4 && t < 0.6) ? SPOT : GOLD), { sides: 8, up: [1, 0, 0], round: 2 })),
  ...both((s) => arm(s, GOLD, P.cream, { r: 0.06, palm: 0.08 }), 'leg-f'), ...both((s) => leg(s, GOLD, P.cream, { r: 0.08, wide: 0.095 }), 'leg-b'),
});

export const RUNNERS = [
  ['fox', 'Fox', fox], ['frog', 'Tree frog', frog], ['monkey', 'Monkey', monkey],
  ['armadillo', 'Armadillo', armadillo], ['toucan', 'Toucan', toucan], ['jaguar', 'Jaguar', jaguar],
].map(([id, name, build]) => ({ id, name, build }));

// Where a hat's brim sits: metres from the head's pivot, degrees it tips back (towards -z), and its size.
export const HAT_SEATS = {
  fox: { at: [0, 0.53, -0.11], tip: 20, scale: 1 },
  frog: { at: [0, 0.43, -0.13], tip: 24, scale: 1 },
  monkey: { at: [0, 0.53, 0], tip: 4, scale: 1.15 },
  armadillo: { at: [0, 0.57, -0.11], tip: 18, scale: 1 },
  toucan: { at: [0, 0.55, -0.03], tip: 6, scale: 1.32 },
  jaguar: { at: [0, 0.53, -0.1], tip: 18, scale: 1 },
};

// ---- animation ----
// Each clip returns, for a time from 0 to 1, rotations in degrees and shifts in metres per node.
// x turns forward and back, y turns left and right, z leans. Positive x on a limb swings it backwards.
const TAU = Math.PI * 2, sin = (t) => Math.sin(t * TAU), cos = (t) => Math.cos(t * TAU);
const ease = (t) => t * t * (3 - 2 * t);
const keys = (t, list) => { // [[time, value], ...] with soft steps between
  let i = list.findIndex(([at]) => at >= t); if (i <= 0) return list[i === 0 ? 0 : list.length - 1][1];
  const [[a, v], [b, w]] = [list[i - 1], list[i]];
  return v + (w - v) * ease((t - a) / (b - a));
};
const fly = (id, bird, other) => (id === 'toucan' ? bird : other);
export const CLIPS = [
  { id: 'idle', seconds: 1.8, loop: true, pose: (t) => ({
    body: { r: [2 * sin(t), 0, 0], t: [0, 0.012 * sin(t), 0] }, head: { r: [-3 * sin(t + 0.1), 7 * sin(t), 0] }, tail: { r: [4 * cos(t), 14 * sin(t), 0] },
    'leg-fl': { r: [4 * sin(t), 0, 6 + 3 * sin(t)] }, 'leg-fr': { r: [4 * sin(t), 0, -6 - 3 * sin(t)] },
  }) },
  { id: 'run', seconds: 0.52, loop: true, pose: (t, id) => {
    const swing = 58 * sin(t), bounce = Math.abs(sin(t + 0.05));
    const up = 0.075 * bounce, wing = 42 + 38 * sin(t * 2);
    return {
      body: { r: [13, 7 * sin(t), 0], t: [0, up, 0] }, head: { r: [-10 + 4 * cos(t * 2), -6 * sin(t), 4 * sin(t)] }, tail: { r: [-6 + 10 * sin(t * 2), 15 * sin(t + 0.15), 0] },
      'leg-bl': { r: [-swing, 0, 0], t: [0, up * 0.8 + 0.09 * Math.max(0, cos(t)), 0] }, 'leg-br': { r: [swing, 0, 0], t: [0, up * 0.8 + 0.09 * Math.max(0, -cos(t)), 0] },
      'leg-fl': { r: fly(id, [18, 0, wing], [swing * 1.05 - 18, 0, 14]) }, 'leg-fr': { r: fly(id, [18, 0, -wing], [-swing * 1.05 - 18, 0, -14]) },
    };
  } },
  { id: 'jump', seconds: 0.7, loop: false, pose: (t, id) => {
    const a = keys(t, [[0, 0], [0.18, 1], [0.7, 0.85], [1, 0]]), flap = 70 + 45 * sin(t * 3);
    return {
      body: { r: [keys(t, [[0, 14], [0.2, -8], [0.6, 6], [1, 13]]), 0, 0], t: [0, 0.03 * a, 0] }, head: { r: [-14 * a, 0, 0] }, tail: { r: [keys(t, [[0, 0], [0.25, -34], [0.7, 30], [1, 0]]), 0, 0] },
      'leg-bl': { r: [-62 * a, 0, 0], t: [0, 0.11 * a, 0.04 * a] }, 'leg-br': { r: [40 * a, 0, 0], t: [0, 0.07 * a, -0.02 * a] },
      'leg-fl': { r: fly(id, [0, 0, flap * a], [-28 * a, 0, 128 * a]) }, 'leg-fr': { r: fly(id, [0, 0, -flap * a], [-28 * a, 0, -128 * a]) },
    };
  } },
  { id: 'slide', seconds: 0.7, loop: false, pose: (t, id) => {
    const a = keys(t, [[0, 0], [0.16, 1], [0.8, 1], [1, 0]]);
    if (id === 'armadillo') { // curls into a ball 0.42 m in radius and rolls over twice
      const k = keys(t, [[0, 0], [0.14, 1], [0.86, 1], [1, 0]]), spin = keys(t, [[0, 0], [1, 720]]), rad = (spin * Math.PI) / 180;
      const turn = (y, z) => [y * Math.cos(rad) - z * Math.sin(rad), y * Math.sin(rad) + z * Math.cos(rad)];
      const [by, bz] = turn(0.14, 0.08), [ly, lz] = turn(-0.19, 0.02); // the ball's middle seen from the hips, and a leg's middle
      const tuck = (s) => ({ r: [spin * k, 0, 0], t: [-s * 0.03 * k, (0.06 - ly) * k, -lz * k] });
      return {
        body: { r: [spin, 0, 0], t: [0, (0.06 - by) * k, -bz * k] }, head: { r: [150 * k, 0, 0], t: [0, 0, -0.02 * k] }, tail: { r: [-50 * k, 0, 0], t: [0, 0.04 * k, 0.2 * k] },
        'leg-fl': { r: [-70 * k, 0, 0], t: [-0.09 * k, -0.06 * k, 0] }, 'leg-fr': { r: [-70 * k, 0, 0], t: [0.09 * k, -0.06 * k, 0] }, 'leg-bl': tuck(1), 'leg-br': tuck(-1),
      };
    }
    return {
      body: { r: [-66 * a + 13 * (1 - a), 0, 5 * sin(t * 2) * a], t: [0, -0.2 * a, -0.1 * a] }, head: { r: [50 * a, 0, 0], t: [0, -0.02 * a, 0] }, tail: { r: [52 * a, 0, 0] },
      'leg-bl': { r: [-84 * a, 8 * a, 0], t: [0, -0.24 * a, 0] }, 'leg-br': { r: [-70 * a, -8 * a, 0], t: [0, -0.2 * a, 0] },
      'leg-fl': { r: [-20 * a, 0, 74 * a] }, 'leg-fr': { r: [-20 * a, 0, -74 * a] },
    };
  } },
  { id: 'hit', seconds: 0.9, loop: false, pose: (t) => {
    const a = keys(t, [[0, 0], [0.14, 1], [0.6, 0.9], [1, 0]]), wob = sin(t * 3) * a;
    return {
      body: { r: [-24 * a, 0, 9 * wob], t: [0, -0.03 * a, -0.05 * a] }, head: { r: [16 * a, 22 * wob, 10 * wob] }, tail: { r: [30 * a, 20 * wob, 0] },
      'leg-fl': { r: [-40 * a, 0, 96 * a + 14 * wob] }, 'leg-fr': { r: [-40 * a, 0, -96 * a + 14 * wob] }, 'leg-bl': { r: [-30 * a, 0, 8 * a] }, 'leg-br': { r: [16 * a, 0, -8 * a] },
    };
  } },
  { id: 'cheer', seconds: 1.0, loop: true, pose: (t) => {
    const hop = Math.abs(sin(t)), low = 1 - hop;
    return {
      body: { r: [-4, 10 * sin(t), 0], t: [0, 0.16 * hop - 0.02 * low, 0] }, head: { r: [-10, 0, 8 * sin(t)] }, tail: { r: [0, 26 * sin(t * 2), 0] },
      'leg-fl': { r: [-14, 0, 138 + 18 * sin(t * 2)] }, 'leg-fr': { r: [-14, 0, -138 - 18 * sin(t * 2)] },
      'leg-bl': { r: [-12 * hop, 0, 12 * hop], t: [0, 0.15 * hop, 0] }, 'leg-br': { r: [12 * hop, 0, -12 * hop], t: [0, 0.15 * hop, 0] },
    };
  } },
];
