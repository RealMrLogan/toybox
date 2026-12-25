/* Sandy Claws release art: crabs, hats, slingshots, splashes, the Rock Pools background and the beach maps.
 * Needs crayon.js and beach.js. Units: 100 = 1 metre in the game; export at 1.5 px per unit (backgrounds at 1.2). */

/* ---- crabs: one 150 x 156 canvas, feet at (75, 144), eyes centred on y = 76 ---- */
const CRAB_LEG = '#a82218';
function crabBody(c, mood) {
  const wild = mood === 'popped', lift = wild ? -14 : 0;
  for (const d of [-1, 1]) {
    const X = x => 75 + d * x;
    for (const [a, b] of [[34, 48], [26, 38], [16, 26]]) c.line(curve([[X(a), 122], [X(b + (wild ? 12 : 4)), wild ? 120 : 126], [X(b + (wild ? 16 : 2)), wild ? 136 : 143]].map(([x, y]) => [Math.max(6, Math.min(144, x)), y])), CRAB_LEG, { w: 6 });
    c.line(curve([[X(36), 110], [X(52), 102 + lift / 2], [X(54), 88 + lift]]), C.crab, { w: 9 });
    c.fill(curve([[X(44), 86], [X(40), 66], [X(50), 54], [X(54), 68], [X(62), 54], [X(68), 70], [X(60), 88]].map(([x, y]) => [x, y + lift]), true), C.crab, { w: 5 });
    c.line([[X(15), 92], [X(14), 78]], CRAB_LEG, { w: 5 });
  }
  c.fill(curve([[31, 110], [42, 92], [75, 85], [108, 92], [119, 110], [104, 130], [75, 136], [46, 130]], true), C.crab, { angle: -.3 });
  for (const d of [-1, 1]) {
    const x = 75 + d * 14, r = wild ? 13.5 : 12;
    c.fill(oval(x, 76, r), '#ffffff', { w: 4, pressure: 1.3, wob: .4, lineW: 3, lineColor: '#5a2530' });
    c.dot(wild ? x + d : x - 3, 77, wild ? 3.2 : 5, C.ink, { pressure: 1.3 });
  }
  if (mood === 'happy') c.line(curve([[60, 110], [75, 119], [90, 110]]), C.ink, { w: 4, wob: .4 });
  if (mood === 'worried') { c.line(curve([[62, 118], [68, 111], [75, 117], [82, 111], [88, 118]]), C.ink, { w: 4, wob: .2 }); c.fill(curve([[107, 94], [114, 107], [107, 114], [100, 107]], true), '#bfeaff', { w: 4, lineW: 2.6, lineColor: '#1f5f86', wob: .3 }); }
  if (wild) { c.fill(curve([[60, 104], [75, 101], [90, 104], [86, 122], [75, 127], [64, 122]], true), '#5a1626', { w: 4, lineW: 3, wob: .5 }); c.dot(75, 120, 6, C.pink, { sq: .6 }); }
}
const turned = (pts, cx, cy, a) => pts.map(([x, y]) => [cx + (x - cx) * Math.cos(a) - (y - cy) * Math.sin(a), cy + (x - cx) * Math.sin(a) + (y - cy) * Math.cos(a)]);
/* worn hats sit on the eyes; a popped one jumps off and tilts */
const bucketOn = (c, popped) => { const at = p => popped ? turned(p.map(([x, y]) => [75 + (x - 75) * .84, 8 + (y - 12) * .84]), 75, 30, .3) : p; c.fill(at([[52, 12], [98, 12], [110, 60], [40, 60]]), '#33a0d8', { angle: -1.3 }); c.fill(at(rect(34, 54, 82, 12)), C.sun, { w: 5 }); };
const crownOn = (c, popped) => { const at = p => popped ? turned(p.map(([x, y]) => [75 + (x - 75) * .86, 6 + (y - 12) * .86]), 75, 28, -.28) : p; c.fill(at([[46, 64], [40, 22], [58, 42], [75, 12], [92, 42], [110, 22], [104, 64]]), C.sun, { w: 6 }); for (const [x, col] of [[58, C.crab], [75, '#33a0d8'], [92, C.crab]]) c.dot(...at([[x, 54]])[0], 4, col); };
const CRAB = { crab: null, bucket_crab: bucketOn, king_crab: crownOn };
const crabOf = (kind, mood) => [150, 156, 75, 144, c => { crabBody(c, mood); CRAB[kind]?.(c, mood === 'popped'); }];

/* ---- cosmetics ---- */
const HATS = [
  c => { c.fill([[75, 8], [100, 62], [50, 62]], C.violet, { w: 5, angle: .5 }); for (const [x, y, x2, y2] of [[66, 32, 86, 36], [58, 48, 92, 54]]) c.line([[x, y], [x2, y2]], C.sun, { w: 6 }); c.fill(oval(75, 10, 8), C.pink, { w: 4, lineW: 3 }); },
  c => { c.fill(curve([[50, 56], [54, 26], [75, 18], [96, 26], [100, 56]], true), '#ffe08a', { w: 5 }); c.fill(rect(50, 44, 50, 11), C.coral, { w: 5, lineW: 3 }); c.fill(oval(75, 60, 52, 9), '#ffe08a', { w: 5, angle: 0 }); c.fill(oval(94, 48, 7), '#ffffff', { w: 3, lineW: 2.6 }); c.dot(94, 48, 3, C.sun); },
  c => { c.fill(curve([[26, 58], [36, 34], [58, 30], [75, 12], [92, 30], [114, 34], [124, 58], [75, 64]], true), '#3d3560', { w: 6 }); c.line(curve([[32, 55], [75, 60], [118, 55]]), C.sun, { w: 4.5 }); c.fill(curve([[64, 40], [67, 30], [75, 27], [83, 30], [86, 40], [78, 49], [72, 49]], true), '#ffe9d6', { w: 4, lineW: 3 }); for (const x of [70, 75, 80]) c.line([[75 + (x - 75) * .4, 46], [x, 33]], '#8a5a3c', { w: 2 }); },
];
const hatOf = i => [150, 156, 75, 144, c => HATS[i](c)];
const FORK = [[82, 240], [84, 150], [40, 96], [24, 34], [44, 28], [60, 82], [96, 122], [128, 80], [138, 26], [158, 32], [148, 94], [108, 152], [106, 240]];
/* points along the middle of the stem and arms, with the angle across the stick */
const RUNGS = [[94, 226, 0], [94, 204, 0], [94, 182, 0], [95, 160, 0], [73, 122, .85], [55, 100, .75], [46, 80, .35], [112, 126, -.85], [131, 102, -.7], [140, 78, -.3]];
const wraps = (c, col) => { for (const [x, y] of [[36, 48], [146, 46]]) for (let i = 0; i < 3; i++) c.line([[x - 14, y + i * 7], [x + 14, y + i * 7 - 2]], col, { w: 6 }); };
const across = (x, y, a, r) => [[x - Math.cos(a) * r, y + Math.sin(a) * r], [x + Math.cos(a) * r, y - Math.sin(a) * r]];
const star5 = (x, y, r) => Array.from({ length: 10 }, (_, i) => { const a = -Math.PI / 2 + i * Math.PI / 5, q = i % 2 ? r * .48 : r; return [x + Math.cos(a) * q, y + Math.sin(a) * q]; });
const SLINGS = [
  c => { c.fill(FORK, '#33a0d8', { angle: 1.4 }); for (const [x, y] of RUNGS) c.dot(x, y, 5, '#ffffff', { pressure: 1.3 }); wraps(c, C.sun); },
  c => { c.fill(FORK, '#fff3ee', { angle: 1.4 }); for (const [x, y, a] of RUNGS) c.line(across(x, y, a + .45, 9.5), C.crab, { w: 9 }); wraps(c, C.leaf); },
  c => { c.fill(FORK, '#8fcb57', { angle: 1.4 }); for (const [x, y, a] of RUNGS.filter((_, i) => i % 2 === 0)) c.line(across(x, y, a, 11), '#3c6b2c', { w: 5 }); c.fill(curve([[106, 196], [124, 178], [148, 176], [132, 194]], true), C.leaf, { w: 5, lineW: 3 }); wraps(c, C.coral); },
  c => { c.fill(FORK, '#ffc928', { angle: 1.4 }); c.line([[90, 226], [91, 176]], '#fff3b0', { w: 5 }); c.fill(star5(95, 140, 24), '#fff3b0', { w: 5, lineW: 3.4, lineColor: '#7a4a12' }); wraps(c, C.violet); },
];
const slingOf = i => [180, 250, 90, 240, c => SLINGS[i](c)];

/* ---- water ---- */
const WATER = '#5cc3ea', WATER_LINE = '#1f5f86';
const splashOf = i => [28, 28, 14, 14, c => { c.fill(curve([[[14, 4], [22, 16], [14, 24], [6, 16]], [[8, 8], [20, 6], [23, 18], [11, 23]], [[14, 6], [21, 14], [14, 21], [7, 14]]][i], true), WATER, { w: 4, wob: .4, lineW: 2.6, lineColor: WATER_LINE }); c.dot(11 + i, 15 - i, 2, '#ffffff', { pressure: 1.3 }); }];
const splashBig = [320, 320, 160, 160, c => {
  const p = [], r = rng(5), n = 9; for (let i = 0; i < n * 2; i++) { const a = i / (n * 2) * Math.PI * 2, q = i % 2 ? 84 + r() * 8 : 106 + r() * 18; p.push([160 + Math.cos(a) * q, 160 + Math.sin(a) * q]); }
  c.fill(curve(p, true), WATER, { w: 9, lineW: 5, lineColor: WATER_LINE }); c.fill(curve(p.map(([x, y]) => [160 + (x - 160) * .52, 160 + (y - 160) * .52]), true), '#d8f4ff', { w: 8, line: false });
  for (let i = 0; i < 9; i++) { const a = i / 9 * Math.PI * 2 + .2, q = 132 + (i % 3) * 6; c.fill(oval(160 + Math.cos(a) * q, 160 + Math.sin(a) * q, 6 + i % 3 * 2), WATER, { w: 4, lineW: 3, lineColor: WATER_LINE, wob: .5 }); }
}];

/* ---- scenery: soft strokes, thin pale outlines, nothing as strong as a castle ---- */
class Scene {
  constructor(k, seed) { this.k = k; this.c = new Crayon(1600, 1000, k, 'waxy', seed); this.c.paper(); this.c.s = { ...this.c.s, under: x => mix(x, '#fffdf6', .62), line: x => mix(x, '#2a1836', .3), lineW: .8, pressure: .72 }; }
  wash(p, col, o = {}) { this.c.fill(p, mix(col, '#ffffff', .16), { line: false, w: 17, pressure: .58, over: 7, soft: .75, vary: .16, ...o }); return this; }
  put(d, x, y, sc = 1, rot = 0, op) { this.c.stamp(make(d, this.k, this.c.s, 5, op), x, y, rot, sc); return this; }
  cloud(x, y, s) { this.c.fill(curve([[-110, 34], [-100, -6], [-52, -14], [-20, -52], [36, -38], [58, -8], [104, -2], [110, 34]].map(([a, b]) => [x + a * s, y + b * s]), true), '#ffffff', { line: false, under: '#ffffff', pressure: 1, angle: .1 }); this.c.line(curve([[x - 104 * s, y + 36 * s], [x, y + 38 * s], [x + 104 * s, y + 35 * s]]), '#8bbcd6', { w: 6, pressure: .75 }); return this; }
  waves(n, y0, y1, seed) { const r = rng(seed); for (let i = 0; i < n; i++) { const x = r() * 1560, y = y0 + r() * (y1 - y0); this.c.line(curve([[x, y], [x + 16, y - 7], [x + 32, y], [x + 48, y - 7], [x + 64, y]]), '#ffffff', { w: 4, pressure: .8 }); } return this; }
  rock(x, y, w, h, col = '#a9a6b8') { const p = curve([[x - w / 2, y], [x - w * .46, y - h * .55], [x - w * .2, y - h * .95], [x + w * .14, y - h], [x + w * .4, y - h * .62], [x + w / 2, y]], true); this.c.fill(p, col, { w: 9 }); this.c.line(curve([[x - w * .26, y - h * .68], [x - w * .1, y - h * .8], [x + w * .06, y - h * .8]]), '#ffffff', { w: 5, pressure: .6 }); return this; }
  pool(x, y, rx, ry) { const r = rng(x + y), n = 12, blob = (kx, ky) => curve(Array.from({ length: n }, (_, i) => { const a = i / n * Math.PI * 2, q = .92 + Math.sin(i * 2.4 + x) * .08; return [x + Math.cos(a) * rx * kx * q, y + Math.sin(a) * ry * ky * q]; }), true);
    this.c.fill(blob(1.1, 1.2), '#c79a5c', { w: 8, line: false }); this.c.fill(blob(1, 1), '#6cc7dc', { w: 9, angle: .1 }); this.c.line(curve([[x - rx * .5, y - ry * .3], [x - rx * .2, y - ry * .48], [x + rx * .15, y - ry * .42]]), '#ffffff', { w: 5, pressure: .85 });
    if (rx > 60) { this.c.fill(curve(star5(x + rx * .3, y + ry * .12, Math.min(16, ry * .4)), true), C.coral, { w: 4, lineW: 2.6 }); for (const d of [-1, 0, 1]) this.c.line(curve([[x - rx * .42 + d * 9, y + ry * .42], [x - rx * .45 + d * 12, y + ry * .16], [x - rx * .4 + d * 15, y - ry * .08]]), C.leaf, { w: 5 }); } return this; }
  lighthouse(x, y, s = 1) { const q = p => p.map(([a, b]) => [x + a * s, y + b * s]); this.c.fill(q([[-34, 0], [-22, -190], [22, -190], [34, 0]]), '#fff6ea', { w: 8 }); for (const t of [30, 100]) { const e = v => 34 - 12 * v / 190; this.c.fill(q([[-e(t), -t], [-e(t + 34), -t - 34], [e(t + 34), -t - 34], [e(t), -t]]), '#f0766a', { w: 7 }); } this.c.fill(q(rect(-28, -200, 56, 12)), '#8d93a8', { w: 5 }); this.c.fill(q(rect(-17, -232, 34, 32)), '#ffe27a', { w: 6 }); this.c.fill(q([[-24, -232], [0, -260], [24, -232]]), '#f0766a', { w: 5 }); return this; }
}
const shoreline = (y, amp, f) => { const p = []; for (let x = -10; x <= 1650; x += 40) p.push([x, y + Math.sin(x / f) * amp]); return p; };
const under = p => [...p, [1650, 1010], [-10, 1010]];

function rockPools(k) {
  const s = new Scene(k, 21), c = s.c;
  s.wash(rect(-10, -10, 1620, 450), '#a5dfe6', { angle: -.12 });
  c.fill(oval(720, 132, 56), C.sun, { line: false, pressure: .92, w: 9 }); for (let i = 0; i < 12; i++) { const a = i / 12 * Math.PI * 2, r = i % 2 ? 96 : 108; c.line([[720 + Math.cos(a) * 74, 132 + Math.sin(a) * 74], [720 + Math.cos(a) * r, 132 + Math.sin(a) * r]], C.sun, { w: 9 }); }
  s.cloud(420, 190, .85).cloud(1120, 120, .8).cloud(1440, 220, .55);
  s.wash(rect(-10, 430, 1620, 200), '#2fa3a8', { angle: .03, pressure: .68 }).wash(rect(-10, 430, 1620, 46), '#1f7c92', { angle: 0, pressure: .5, under: null }).waves(16, 486, 566, 41);
  c.fill(curve([[-30, 470], [-20, 352], [70, 322], [170, 330], [236, 380], [262, 440], [330, 470], [150, 492]], true), '#b9b3bd', { w: 12 }); c.line(curve([[10, 352], [90, 336], [160, 346]]), '#9ccf86', { w: 13, pressure: .8 });
  s.lighthouse(98, 338, .82); s.rock(560, 500, 120, 66, '#b9b5c4').rock(650, 508, 70, 36, '#b9b5c4'); s.put(S.gull, 600, 300, .7).put(S.gull, 900, 250, .5);
  const sh = shoreline(604, 12, 150); s.wash(under(sh), '#f3e2bd', { angle: -.25, pressure: .62 }); c.line(sh.map(([x, y]) => [x, y - 3]), '#ffffff', { w: 15, pressure: .95 });
  s.pool(560, 700, 96, 26).pool(420, 652, 52, 13);
  const d = shoreline(836, 4, 210); s.wash(under(d), '#d8b27c', { angle: -.12, pressure: .72 }); c.line(d, '#9a7146', { w: 6, pressure: .85 });
  s.pool(620, 928, 120, 34).pool(1010, 940, 84, 25).pool(1390, 922, 112, 32).rock(792, 968, 90, 46).rock(1196, 936, 64, 34).rock(1540, 976, 96, 52).rock(470, 978, 62, 32);
  const r = rng(77); for (let i = 0; i < 40; i++) c.dot(r() * 1600, 858 + r() * 130, 2 + r() * 2.5, '#8a6640', { pressure: .8 });
  return c;
}

/* ---- maps: a bird's-eye beach with 12 blank stones on a path, in playing order ---- */
const stones = phase => Array.from({ length: 12 }, (_, i) => [Math.round(140 + i * 120), Math.round(520 + Math.sin(i * .95 + phase) * 165)]);
const MAPS = { map_1: stones(.6), map_2: stones(3.4) };
/* the path and its stones, over a finished map scene */
function stonePath(c, at, look) {
  const path = curve([[-20, at[0][1] + 30], ...at]); c.line(path, look.edge, { w: 34, pressure: .5 }); c.line(path, look.path, { w: 22, pressure: .9 });
  const st = new Crayon(1600, 1000, c.k, 'waxy', 4);
  for (const [x, y] of at) { const p = curve(Array.from({ length: 9 }, (_, i) => { const a = i / 9 * Math.PI * 2, q = 54 + Math.sin(i * 3.1 + x) * 3; return [x + Math.cos(a) * q, y + Math.sin(a) * q * .84]; }), true); st.fill(p.map(([a, b]) => [a, b + 9]), '#8f8798', { w: 7 }); st.fill(p, look.stone, { w: 8, lineW: 5, lineColor: '#5b4660' }); }
  c.x.drawImage(st.c, 0, 0); return c;
}
function beachMap(k, name) {
  const two = name === 'map_2', s = new Scene(k, two ? 33 : 31), c = s.c, at = MAPS[name];
  s.wash(rect(-10, -10, 1620, 260), two ? '#2fa3a8' : C.sea, { angle: .03, pressure: .68 }).waves(18, 30, 160, two ? 52 : 51);
  const sh = shoreline(214, 16, 120); s.wash(under(sh), two ? '#ecd6ab' : '#f8dc9c', { angle: -.25, pressure: .62 }); c.line(sh, '#ffffff', { w: 18, pressure: .95 });
  const r = rng(two ? 9 : 8); for (let i = 0; i < 70; i++) c.dot(r() * 1600, 260 + r() * 730, 2 + r() * 2.4, '#b98a4c', { pressure: .7 });
  const low = shoreline(888, 14, 170); s.wash(under(low), two ? '#c9a06c' : '#e9b659', { angle: -.12, pressure: .7 }); c.line(low, '#a8773a', { w: 6, pressure: .8 });
  s.put(S.boat, two ? 1040 : 520, 150, .8).put(S.boat, two ? 420 : 1180, 120, .5);
  const castle = (x, y) => { for (const [d, dx, dy, z] of [[block(104, 88, 'dry', 0, 'turret'), -62, 0, .6], [block(104, 88, 'dry', 0, 'turret'), 62, 0, .6], [block(120, 120), 0, 0, .62], [block(96, 104, 'dry', 0, 'cone'), 0, -74, .55], [S.flag, 0, -128, .45]]) s.put(d, x + dx, y + dy, z); };
  if (two) { s.rock(120, 250, 150, 74).lighthouse(140, 200, .62).rock(700, 236, 100, 50).pool(250, 610, 100, 38).pool(740, 450, 92, 36).pool(1120, 580, 104, 40).pool(960, 810, 84, 30).pool(400, 812, 70, 24).rock(180, 800, 120, 66).rock(850, 338, 88, 48).rock(1270, 800, 110, 60).rock(560, 352, 70, 40).put(S.bucket, 600, 846, .75).put(S.star, 1330, 330, .55, .3); castle(1470, 540); }
  else { s.put(S.palm, 110, 402, .52).put(S.umbrella, 320, 480, .62, -.1).put(S.umbrella, 480, 850, .55, .1).put(S.bucket, 800, 800, .8).put(S.spade, 876, 812, .7, .2).put(S.ball, 1100, 400, .8, .3).put(S.palm, 1250, 860, .5, -.03).put(S.star, 1240, 320, .55, .3); for (const [x, y, a, col] of [[970, 350, -.12, '#8fc9ee'], [730, 620, .1, '#ffb3a8']]) { c.fill(turned(rect(x - 65, y - 31, 130, 62), x, y, a), col, { w: 8 }); for (const dx of [-38, 0, 38]) c.line(turned([[x + dx, y - 27], [x + dx, y + 29]], x, y, a), '#ffffff', { w: 7 }); } castle(1470, 600); }
  return stonePath(c, at, two ? { edge: '#a77f50', path: '#fff1cc', stone: '#dfe3ea' } : { edge: '#c9924a', path: '#fff1cc', stone: '#fff3d8' });
}
