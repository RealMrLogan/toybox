// A small mesh builder: every shape is a list of coloured triangles.
// Units are arbitrary while modelling; finish() scales a model to its footprint radius.

export const hex = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16) / 255);
export const mix = (a, b, t) => a.map((v, i) => v + (b[i] - v) * t);

export const PAINT = Object.fromEntries(Object.entries({
  white: '#ffffff', cream: '#fff1d6', sand: '#f0c98a', butter: '#ffd23f', tangerine: '#ff8a2b', tomato: '#ec4a3f',
  hibiscus: '#ff5f8f', orchid: '#a865e0', ink: '#1d2b3f', sky: '#7fd6ee', lagoon: '#1fa7b8', ocean: '#2b72cf',
  lime: '#b4db3f', leaf: '#55b948', jungle: '#1f8259', clay: '#c97845', cocoa: '#74452f', stone: '#b9bcae', slate: '#66738a',
}).map(([k, v]) => [k, hex(v)]));

const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
export const unit = (a) => { const l = Math.hypot(...a) || 1; return [a[0] / l, a[1] / l, a[2] / l]; };

// Deterministic randomness, so a rebuilt model is identical.
export const random = (seed) => () => {
  seed = (seed + 0x6d2b79f5) | 0;
  let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
};

const hash3 = (x, y, z, s) => {
  let h = Math.imul(x, 374761393) ^ Math.imul(y, 668265263) ^ Math.imul(z, 1274126177) ^ Math.imul(s, 1442695041);
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return ((h ^ (h >>> 16)) >>> 0) / 4294967296;
};
export function noise([x, y, z], seed = 1) {
  const f = [x, y, z].map(Math.floor);
  const [u, v, w] = [x - f[0], y - f[1], z - f[2]].map((t) => t * t * (3 - 2 * t));
  let sum = 0;
  for (let i = 0; i < 8; i++) {
    const [a, b, c] = [i & 1, (i >> 1) & 1, i >> 2];
    sum += hash3(f[0] + a, f[1] + b, f[2] + c, seed) * (a ? u : 1 - u) * (b ? v : 1 - v) * (c ? w : 1 - w);
  }
  return sum;
}
export const fbm = (p, seed) =>
  noise(p, seed) * 0.6 + noise(p.map((v) => v * 2.1), seed + 7) * 0.28 + noise(p.map((v) => v * 4.3), seed + 13) * 0.12;

// Quality runs from 1 down to 0.2. fitted() lowers it until a model meets its triangle budget:
// round shapes lose sides, and small boxes lose their chamfers before large ones.
const budget = { quality: 1, largest: 0, seen: 0 };
export const sidesFor = (n, least) => Math.max(least, Math.round(n * budget.quality));
export function fitted(limit, build) {
  Object.assign(budget, { quality: 1, largest: 0, seen: 0 });
  build();
  budget.largest = budget.seen;
  for (let q = 1; ; q -= 0.04) {
    budget.quality = Math.max(q, 0.2);
    const model = build();
    if (model.tris.length <= limit || q <= 0.2) return model;
  }
}

// A sphere made from an icosahedron with each edge cut into n parts: 20 n^2 faces.
function icosphere(n) {
  const t = (1 + Math.sqrt(5)) / 2;
  const v = [[-1, t, 0], [1, t, 0], [-1, -t, 0], [1, -t, 0], [0, -1, t], [0, 1, t], [0, -1, -t], [0, 1, -t], [t, 0, -1], [t, 0, 1], [-t, 0, -1], [-t, 0, 1]].map(unit);
  const faces = [[0, 11, 5], [0, 5, 1], [0, 1, 7], [0, 7, 10], [0, 10, 11], [1, 5, 9], [5, 11, 4], [11, 10, 2], [10, 7, 6], [7, 1, 8], [3, 9, 4], [3, 4, 2], [3, 2, 6], [3, 6, 8], [3, 8, 9], [4, 9, 5], [2, 4, 11], [6, 2, 10], [8, 6, 7], [9, 8, 1]].map((f) => f.map((i) => v[i]));
  return faces.flatMap(([a, b, c]) => {
    const at = (i, j) => unit([0, 1, 2].map((k) => a[k] * (n - i - j) + b[k] * i + c[k] * j));
    const out = [];
    for (let i = 0; i < n; i++) for (let j = 0; j < n - i; j++) {
      out.push([at(i, j), at(i + 1, j), at(i, j + 1)]);
      if (i + j < n - 1) out.push([at(i + 1, j), at(i + 1, j + 1), at(i, j + 1)]);
    }
    return out;
  });
}

function placer({ at = [0, 0, 0], rot = [0, 0, 0], scale = 1 }) {
  const s = Array.isArray(scale) ? scale : [scale, scale, scale];
  const [rx, ry, rz] = rot.map((d) => (d * Math.PI) / 180);
  const turn = ([x, y, z]) => {
    [x, y] = [x * Math.cos(rz) - y * Math.sin(rz), x * Math.sin(rz) + y * Math.cos(rz)];
    [y, z] = [y * Math.cos(rx) - z * Math.sin(rx), y * Math.sin(rx) + z * Math.cos(rx)];
    [x, z] = [x * Math.cos(ry) + z * Math.sin(ry), -x * Math.sin(ry) + z * Math.cos(ry)];
    return [x, y, z];
  };
  return {
    point: (p) => turn([p[0] * s[0], p[1] * s[1], p[2] * s[2]]).map((v, i) => v + at[i]),
    normal: (n) => unit(turn([n[0] / s[0], n[1] / s[1], n[2] / s[2]])),
  };
}

export class Builder {
  tris = [];

  // color: a paint, or (point) => paint. Normals are flat unless given.
  tri(points, color, opts = {}, normals = null) {
    const place = placer(opts);
    const paint = typeof color === 'function' ? color : () => color;
    const p = points.map(place.point);
    const face = cross(sub(p[1], p[0]), sub(p[2], p[0]));
    if (Math.hypot(...face) < 3e-6) return; // slivers at the tips of round shapes
    const n = normals ? normals.map(place.normal) : [0, 1, 2].map(() => unit(face));
    const centre = [0, 1, 2].map((i) => (points[0][i] + points[1][i] + points[2][i]) / 3);
    const c = opts.blend ? points.map(paint) : [0, 1, 2].map(() => paint(centre));
    this.tris.push({ p, n, c, glow: opts.glow ?? 0 });
  }
  poly(points, color, opts) {
    for (let i = 1; i < points.length - 1; i++) this.tri([points[0], points[i], points[i + 1]], color, opts);
  }

  // A flat rectangle facing +z, for windows, lamps and markings.
  plate(w, h, color, opts) {
    this.poly([[-w / 2, 0, 0], [w / 2, 0, 0], [w / 2, h, 0], [-w / 2, h, 0]], color, opts);
    return this;
  }

  // A box standing on its base with chamfered edges. top shrinks the upper face.
  box(w, h, d, color, { bevel = Math.min(w, h, d) * 0.12, top = 1, ...opts } = {}) {
    const size = (w + h + d) / 3;
    budget.seen = Math.max(budget.seen, size);
    if (size < budget.largest * (1 - budget.quality)) bevel = 0;
    const corner = (sx, sy, sz, axis) => {
      const k = sy > 0 ? top : 1;
      const inset = [0, 1, 2].map((i) => (i === axis ? 0 : bevel));
      return [sx * ((w / 2) * k - inset[0]), sy > 0 ? h - inset[1] : inset[1], sz * ((d / 2) * k - inset[2])];
    };
    const outward = (pts) => {
      const c = [0, 1, 2].map((i) => pts.reduce((s, p) => s + p[i], 0) / pts.length);
      const n = cross(sub(pts[1], pts[0]), sub(pts[2], pts[0]));
      this.poly(dot(n, sub(c, [0, h / 2, 0])) < 0 ? [...pts].reverse() : pts, color, opts);
    };
    const S = [-1, 1];
    for (let axis = 0; axis < 3; axis++) {
      const [u, v] = [(axis + 1) % 3, (axis + 2) % 3];
      const signs = (a, b, c) => { const s = []; s[axis] = a; s[u] = b; s[v] = c; return s; };
      for (const s of S) outward([[-1, -1], [1, -1], [1, 1], [-1, 1]].map(([a, b]) => corner(...signs(s, a, b), axis)));
      if (bevel) for (const a of S) for (const b of S) {
        outward([corner(...signs(-1, a, b), u), corner(...signs(1, a, b), u), corner(...signs(1, a, b), v), corner(...signs(-1, a, b), v)]);
      }
    }
    if (bevel) for (const x of S) for (const y of S) for (const z of S) outward([0, 1, 2].map((a) => corner(x, y, z, a)));
    return this;
  }

  // Spins a profile of [radius, y] points (bottom to top) round the y axis.
  lathe(profile, color, { sides = 12, smooth = true, round = false, ...opts } = {}) {
    sides = sidesFor(sides, Math.min(sides, 5));
    const ring = (i) => [Math.sin((i / sides) * Math.PI * 2), Math.cos((i / sides) * Math.PI * 2)];
    const slopes = profile.slice(1).map(([r, y], k) => unit([y - profile[k][1], profile[k][0] - r, 0]));
    const slopeAt = (k) => (round ? unit([0, 1, 2].map((i) => (slopes[Math.max(k - 1, 0)][i] + slopes[Math.min(k, slopes.length - 1)][i]))) : null);
    for (let k = 0; k < slopes.length; k++) {
      const [[r0, y0], [r1, y1]] = [profile[k], profile[k + 1]];
      const [s0, s1] = [slopeAt(k) ?? slopes[k], slopeAt(k + 1) ?? slopes[k]];
      for (let i = 0; i < sides; i++) {
        const [a, b] = [ring(i), ring(i + 1)];
        const P = (r, y, q) => [r * q[0], y, r * q[1]];
        const N = (s, q) => [s[0] * q[0], s[1], s[0] * q[1]];
        this.tri([P(r0, y0, a), P(r0, y0, b), P(r1, y1, b)], color, opts, smooth && [N(s0, a), N(s0, b), N(s1, b)]);
        this.tri([P(r0, y0, a), P(r1, y1, b), P(r1, y1, a)], color, opts, smooth && [N(s0, a), N(s1, b), N(s1, a)]);
      }
    }
    return this;
  }
  cylinder(r, h, color, { top = r, bevel = 0, ...opts } = {}) {
    const rim = bevel ? [[r, 0], [top, h - bevel], [top - bevel, h]] : [[r, 0], [top, h]];
    return this.lathe([[0, 0], ...rim, [0, h]], color, opts);
  }
  cone(r, h, color, opts) { return this.lathe([[0, 0], [r, 0], [0, h]], color, opts); }
  ball(r, color, { sides = 14, from = -1, bands = Math.round(sides / 2), ...opts } = {}) {
    bands = sidesFor(bands, 2);
    const start = Math.asin(from);
    const profile = Array.from({ length: bands + 1 }, (_, i) => {
      const a = start + (i / bands) * (Math.PI / 2 - start);
      return [Math.max(r * Math.cos(a), 0), r * Math.sin(a)];
    });
    return this.lathe(profile, color, { sides, round: true, ...opts });
  }

  // A faceted ball with 20 x detail^2 faces. bump(direction) scales the radius, for rocks, leaves and land.
  rock(r, color, { detail = 2, bump = () => 1, smooth = false, ...opts } = {}) {
    for (const f of icosphere(sidesFor(detail, 1))) {
      const pts = f.map((d) => d.map((v) => v * r * bump(d)));
      this.tri(pts, typeof color === 'function' ? (p) => color(unit(p), Math.hypot(...p) / r) : color, opts, smooth && f);
    }
    return this;
  }
  torus(R, r, color, { sides = 28, tube = 6, flat = 1, wave = () => 1, ...opts } = {}) {
    sides = sidesFor(sides, 10);
    tube = sidesFor(tube, 3);
    const P = (i, j) => {
      const [a, t] = [(i / sides) * Math.PI * 2, (j / tube) * Math.PI * 2];
      const q = R + r * wave(a) * Math.cos(t);
      return [q * Math.sin(a), r * flat * Math.sin(t), q * Math.cos(a)];
    };
    for (let i = 0; i < sides; i++) for (let j = 0; j < tube; j++) {
      const q = [P(i, j), P(i + 1, j), P(i + 1, j + 1), P(i, j + 1)];
      this.tri([q[0], q[1], q[2]], color, opts); this.tri([q[0], q[2], q[3]], color, opts);
    }
    return this;
  }

  // A rounded tube through points of { p, r } where r is a radius or [across, along] radii.
  // Ends close by themselves. color may be (t, turn) => paint, with t from 0 to 1 along the tube
  // and turn from 0 to 1 round it, starting underneath. Paint changes on ring edges, so stripes stay crisp.
  loft(points, color, { sides = 10, up = [0, 0, 1], round = 3, ...opts } = {}) {
    sides = sidesFor(sides, 5);
    const P = points.map(({ p, r }) => ({ p, r: Array.isArray(r) ? r : [r, r] }));
    const dirAt = (i) => unit(sub(P[Math.min(i + 1, P.length - 1)].p, P[Math.max(i - 1, 0)].p));
    const rings = [];
    let side = null;
    const add = (centre, dir, r, t) => {
      const base = side ?? (Math.abs(dot(dir, up)) > 0.95 ? [1, 0, 0] : cross(up, dir));
      side = unit(sub(base, dir.map((v) => v * dot(base, dir))));
      const over = cross(dir, side), at = side;
      rings.push({ t, pts: Array.from({ length: sides }, (_, i) => {
        const a = (i / sides) * Math.PI * 2;
        return centre.map((v, k) => v - over[k] * Math.cos(a) * r[1] + at[k] * Math.sin(a) * r[0]);
      }) });
    };
    const caps = sidesFor(round, 1);
    const first = P[0], last = P[P.length - 1], n = P.length - 1;
    const cap = (e, dir, sign, t) => Array.from({ length: caps + 1 }, (_, i) => {
      const a = ((i / caps) * Math.PI) / 2, depth = Math.min(e.r[0], e.r[1]) * Math.sin(a) * sign;
      return [e.p.map((v, k) => v + dir[k] * depth), dir, e.r.map((v) => Math.max(v * Math.cos(a), 1e-5)), t];
    });
    cap(first, dirAt(0), -1, 0).slice(1).reverse().forEach((c) => add(...c));
    P.forEach((q, i) => add(q.p, dirAt(i), q.r, i / n));
    cap(last, dirAt(n), 1, 1).slice(1).forEach((c) => add(...c));
    const quads = [];
    for (let k = 0; k < rings.length - 1; k++) for (let i = 0; i < sides; i++) quads.push([k, i]);
    const normals = rings.map((r) => r.pts.map(() => [0, 0, 0]));
    const at = (k, i) => rings[k].pts[i % sides];
    for (const [k, i] of quads) {
      const n4 = cross(sub(at(k + 1, i + 1), at(k, i)), sub(at(k + 1, i), at(k, i + 1)));
      for (const [a, b] of [[k, i], [k, i + 1], [k + 1, i], [k + 1, i + 1]]) normals[a][b % sides] = normals[a][b % sides].map((v, c) => v + n4[c]);
    }
    normals[0].fill(dirAt(0).map((v) => -v)); normals[rings.length - 1].fill(dirAt(n));
    for (const [k, i] of quads) {
      const c = typeof color === 'function' ? color((rings[k].t + rings[k + 1].t) / 2, (i + 0.5) / sides) : color;
      const N = (a, b) => unit(normals[a][b % sides]);
      this.tri([at(k, i), at(k, i + 1), at(k + 1, i + 1)], c, opts, [N(k, i), N(k, i + 1), N(k + 1, i + 1)]);
      this.tri([at(k, i), at(k + 1, i + 1), at(k + 1, i)], c, opts, [N(k, i), N(k + 1, i + 1), N(k + 1, i)]);
    }
    return this;
  }

  // Extrudes a star-shaped outline of [x, z] points (counter-clockwise from above) upwards.
  slab(outline, h, color, { side = color, top = 1, ...opts } = {}) {
    const n = outline.length;
    const lo = outline.map(([x, z]) => [x, 0, z]);
    const hi = outline.map(([x, z]) => [x * top, h, z * top]);
    for (let i = 0; i < n; i++) {
      const j = (i + 1) % n;
      this.tri([[0, h, 0], hi[i], hi[j]], color, opts);
      this.tri([lo[i], lo[j], hi[j]], side, opts); this.tri([lo[i], hi[j], hi[i]], side, opts);
    }
    return this;
  }
  gable(w, h, d, color, { side = color, ...opts } = {}) {
    const [x, z] = [w / 2, d / 2];
    const [a, b, c, e, f, g] = [[-x, 0, z], [x, 0, z], [0, h, z], [-x, 0, -z], [x, 0, -z], [0, h, -z]];
    this.poly([a, b, c], side, opts); this.poly([f, e, g], side, opts);
    this.poly([b, f, g, c], color, opts); this.poly([e, a, c, g], color, opts); this.poly([e, f, b, a], side, opts);
    return this;
  }

  add(other, opts = {}) {
    const place = placer(opts);
    for (const t of other.tris) this.tris.push({ ...t, p: t.p.map(place.point), n: t.n.map(place.normal) });
    return this;
  }

  // Centres on x and z, rests on y = 0 and scales to the footprint radius.
  // Faces lying on the ground are never seen, so they are dropped.
  finish(radius) {
    const pts = this.tris.flatMap((t) => t.p);
    const range = (i) => pts.reduce(([a, b], p) => [Math.min(a, p[i]), Math.max(b, p[i])], [Infinity, -Infinity]);
    const [[x0, x1], [y0], [z0, z1]] = [0, 1, 2].map(range);
    const c = [(x0 + x1) / 2, y0, (z0 + z1) / 2];
    const k = radius / Math.max(...pts.map((p) => Math.hypot(p[0] - c[0], p[2] - c[2])));
    for (const t of this.tris) t.p = t.p.map((p) => p.map((v, i) => (v - c[i]) * k));
    this.tris = this.tris.filter((t) => !t.p.every((p) => p[1] < radius * 0.004));
    return this;
  }
}

// An irregular round outline, for islands, puddles and lawns.
export const blob = (r, seed, { points = 14, rough = 0.25, stretch = 1 } = {}) => {
  const rnd = random(seed);
  return Array.from({ length: points }, (_, i) => {
    const a = (i / points) * Math.PI * 2;
    const q = r * (1 - rough + rnd() * rough * 2);
    return [Math.sin(a) * q * stretch, Math.cos(a) * q];
  });
};
export const starOutline = (n, outer, inner) => Array.from({ length: n * 2 }, (_, i) => {
  const a = (i / (n * 2)) * Math.PI * 2;
  const r = i % 2 ? inner : outer;
  return [Math.sin(a) * r, Math.cos(a) * r];
});
