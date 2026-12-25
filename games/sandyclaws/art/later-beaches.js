/* Sandy Claws beaches 3 to 5: Windy Dunes, The Boardwalk and Tide's Edge. Needs crayon.js, beach.js and sandyclaws.js. */

/* ---- scenery pieces, drawn on a Scene ---- */
const at2 = (x, y, s, pts) => pts.map(([a, b]) => [x + a * s, y + b * s]);
/* marram grass, blown to the right */
const grass = (s, x, y, h, n = 7, col = '#7fae5a') => { const r = rng(x * 3 + y); for (let i = 0; i < n; i++) { const g = h * (.6 + r() * .5), x0 = x + (i - n / 2) * h * .13; s.c.line(curve([[x0, y], [x0 + g * .12, y - g * .6], [x0 + g * .55, y - g * .92]]), i % 3 ? col : '#a8bf62', { w: Math.max(3.5, h * .07), pressure: .85 }); } };
const gust = (s, x, y, z, col = '#ffffff') => { s.c.line(curve([[-120, 6], [-50, -6], [20, 4], [74, -4], [96, -28], [76, -46], [56, -32], [66, -18]].map(([a, b]) => [x + a * z, y + b * z])), col, { w: 8 * z, pressure: .95 }); s.c.line(curve(at2(x, y, z, [[-90, 26], [-30, 18], [40, 26]])), col, { w: 7 * z, pressure: .9 }); };
const kite = (s, x, y, z) => { const c = s.c; c.line(curve(at2(x, y, z, [[0, 46], [-22, 90], [6, 128], [-26, 176]])), '#8a6a7c', { w: 3.4 }); c.fill(at2(x, y, z, [[0, -52], [34, 0], [0, 48], [-34, 0]]), '#ffd23e', { w: 6 }); c.fill(at2(x, y, z, [[0, -52], [34, 0], [0, 0]]), C.coral, { w: 6 }); c.fill(at2(x, y, z, [[0, 48], [-34, 0], [0, 0]]), '#5fb8e8', { w: 6 }); for (const [a, b] of [[-14, 78], [2, 116], [-14, 152]]) c.fill(at2(x + a * z, y + b * z, z, [[-12, -7], [12, 7], [12, -7], [-12, 7]]), C.coral, { w: 4, lineW: 2.4 }); };
const pinwheel = (s, x, y, z) => { const c = s.c; c.line([[x, y], [x, y - 92 * z]], '#9a6a4f', { w: 6 * z }); const cols = [C.coral, '#ffd23e', '#5fb8e8', '#7cc46a']; for (let i = 0; i < 4; i++) { const a = i * Math.PI / 2 + .35; c.fill([[0, 0], [38, -8], [30, 20]].map(([p, q]) => [x + (p * Math.cos(a) - q * Math.sin(a)) * z, y - 92 * z + (p * Math.sin(a) + q * Math.cos(a)) * z]), cols[i], { w: 5, lineW: 3 }); } c.dot(x, y - 92 * z, 5 * z, '#ffffff'); };
const ferrisWheel = (s, x, y, R) => {
  const c = s.c, n = 10, P = i => [x + Math.cos(i / n * Math.PI * 2) * R, y + Math.sin(i / n * Math.PI * 2) * R], cols = [C.coral, '#ffd23e', '#5fb8e8', '#9d83d6', '#7cc46a'], metal = '#8f93b0';
  c.line([[x, y], [x - R * .55, y + R * 1.32]], metal, { w: 9 }); c.line([[x, y], [x + R * .55, y + R * 1.32]], metal, { w: 9 });
  for (let i = 0; i < n / 2; i++) c.line([P(i), P(i + n / 2)], metal, { w: 3.4 }); const ring = r => [...oval(x, y, r), [x + r, y]];
  c.line(ring(R), metal, { w: 7 }); c.line(ring(R * .82), metal, { w: 3.6 });
  for (let i = 0; i < n; i++) { const [a, b] = P(i), g = R * .13; c.fill([[a - g, b], [a + g, b], [a + g * .75, b + g * 1.3], [a - g * .75, b + g * 1.3]], cols[i % 5], { w: 5, lineW: 3 }); }
  c.fill(oval(x, y, R * .12), '#ffd23e', { w: 5 });
};
const tent = (s, x, y, w, h, col) => { const c = s.c, L = x - w / 2, n = 6; for (let i = 0; i < n; i++) c.fill(rect(L + i * w / n, y - h * .52, w / n, h * .52), i % 2 ? '#fff6ea' : col, { w: 6, lineW: 2.6, angle: 1.4 }); for (let i = 0; i < n; i++) c.fill([[x, y - h], [L - w * .06 + i * w * 1.12 / n, y - h * .5], [L - w * .06 + (i + 1) * w * 1.12 / n, y - h * .5]], i % 2 ? '#fff6ea' : col, { w: 6, lineW: 2.6 }); c.line([[x, y - h], [x, y - h - 26]], '#8a6a7c', { w: 4 }); c.fill([[x, y - h - 26], [x + 24, y - h - 18], [x, y - h - 10]], '#ffd23e', { w: 4, lineW: 2.6 }); };
const bunting = (s, x0, y0, x1, y1, sag, n) => { const p = t => [x0 + (x1 - x0) * t, y0 + (y1 - y0) * t + Math.sin(t * Math.PI) * sag], cols = [C.coral, '#ffd23e', '#5fb8e8', '#7cc46a']; s.c.line(Array.from({ length: 21 }, (_, i) => p(i / 20)), '#8a6a7c', { w: 4 }); for (let i = 0; i < n; i++) { const [x, y] = p((i + .5) / n); s.c.fill([[x - 13, y], [x + 13, y], [x, y + 27]], cols[i % 4], { w: 5, lineW: 2.6 }); } };
const shell = (s, x, y, z, col, rot = 0) => { s.c.fill(turned(curve(at2(x, y, z, [[-6, 12], [-20, -2], [-13, -17], [0, -21], [13, -17], [20, -2], [6, 12]]), true), x, y, rot), col, { w: 5, lineW: 3 }); for (const d of [-.45, 0, .45]) s.c.line(turned([[x + d * 6 * z, y + 6 * z], [x + d * 26 * z, y - 13 * z]], x, y, rot), mix(col, '#5a1a30', .35), { w: 2.6 }); };
const sunRays = (s, x, y, r, n, a0 = 0, a1 = Math.PI * 2) => { for (let i = 0; i < n; i++) { const a = a0 + (a1 - a0) * i / (a1 - a0 > 6 ? n : n - 1), q = r * (i % 2 ? 1.7 : 1.92); s.c.line([[x + Math.cos(a) * r * 1.32, y + Math.sin(a) * r * 1.32], [x + Math.cos(a) * q, y + Math.sin(a) * q]], C.sun, { w: 9 }); } };
const sand = (s, y, amp, f, col, edge, o) => { const p = shoreline(y, amp, f); s.wash(under(p), col, { angle: -.2, pressure: .64, ...o }); if (edge) s.c.line(p.map(([a, b]) => [a, b - 2]), ...edge); return p; };

/* ---- backgrounds: the sand line is at 836, and right of x = 760 stays quiet behind castles ---- */
function windyDunes(k) {
  const s = new Scene(k, 61), c = s.c;
  s.wash(rect(-10, -10, 1620, 460), '#93cdf2', { angle: -.08 });
  c.fill(oval(1330, 128, 54), C.sun, { line: false, pressure: .92, w: 9 }); sunRays(s, 1330, 128, 54, 12);
  s.cloud(700, 130, .8).cloud(1080, 210, .55); gust(s, 930, 100, .8); gust(s, 270, 230, .8); gust(s, 1470, 300, .6);
  s.wash(rect(-10, 440, 1620, 130), '#3aa2cf', { angle: .03, pressure: .68 }).wash(rect(-10, 440, 1620, 34), C.deep, { angle: 0, pressure: .45, under: null }).waves(8, 490, 520, 62);
  const hill = (pts, col, a) => c.fill(curve([...pts, [1640, 700], [-60, 700]], true), col, { w: 15, angle: a, lineW: 3, pressure: .62, soft: .6 });
  hill([[-60, 420], [60, 372], [200, 392], [330, 468], [470, 520], [700, 546], [1000, 538], [1300, 520], [1640, 470]], '#f0cf8c', .35);
  grass(s, 70, 384, 62); grass(s, 190, 400, 46); grass(s, 330, 478, 40); grass(s, 1560, 494, 44, 6);
  hill([[-60, 560], [120, 520], [330, 566], [560, 610], [820, 600], [1100, 606], [1360, 590], [1640, 560]], '#f6dda2', -.2);
  grass(s, 96, 534, 56); grass(s, 520, 612, 40);
  s.wash(under(shoreline(640, 8, 170)), '#fae6b4', { angle: -.25, pressure: .6 });
  for (const [x, y, w] of [[430, 700, 150], [600, 760, 190], [900, 700, 170], [1220, 762, 210], [1400, 690, 130]]) c.line(curve([[x - w / 2, y + 4], [x - w / 4, y - 5], [x, y + 3], [x + w / 4, y - 5], [x + w / 2, y + 3]]), '#e3bd76', { w: 5, pressure: .55 });
  kite(s, 560, 190, .95);
  sand(s, 836, 5, 190, '#e6b35c', ['#a8742f', { w: 6, pressure: .85 }], { pressure: .72, angle: -.12 });
  for (const [x, y, h] of [[470, 902, 58], [690, 978, 76], [980, 900, 50], [1290, 968, 78], [1550, 914, 60]]) grass(s, x, y, h, 8); pinwheel(s, 840, 966, .72); shell(s, 1120, 940, 1, C.pink, .3); shell(s, 560, 960, .9, '#ffd9a0', -.4);
  return c;
}
function boardwalk(k) {
  const s = new Scene(k, 71), c = s.c;
  s.wash(rect(-10, -10, 1620, 460), '#9fdcf2', { angle: -.12 });
  c.fill(oval(980, 118, 52), C.sun, { line: false, pressure: .92, w: 9 }); sunRays(s, 980, 118, 52, 12);
  s.cloud(640, 210, .7).cloud(1300, 170, .85); s.put(S.gull, 780, 300, .7).put(S.gull, 1120, 270, .5);
  s.wash(rect(-10, 430, 1620, 200), '#38a4cc', { angle: .03, pressure: .68 }).wash(rect(-10, 430, 1620, 42), C.deep, { angle: 0, pressure: .5, under: null }).waves(14, 500, 566, 72);
  ferrisWheel(s, 236, 282, 112); tent(s, 440, 432, 132, 128, C.coral); tent(s, 578, 432, 96, 92, '#5fb8e8'); tent(s, 74, 432, 108, 104, '#ffd23e');
  for (let x = 24; x < 690; x += 74) c.line([[x, 450], [x, 566]], '#a5806a', { w: 11, pressure: .9 }); for (let x = 24; x < 616; x += 148) c.line([[x, 548], [x + 74, 468]], '#a5806a', { w: 5 });
  c.fill(rect(-20, 430, 716, 24), '#c39a78', { w: 7, angle: .03 });
  const sh = sand(s, 604, 13, 140, '#fbe5b4', null, {}); c.line(sh.map(([x, y]) => [x, y - 3]), '#ffffff', { w: 15, pressure: .95 });
  s.put(S.umbrella, 560, 786, .62, .1); c.fill(turned(rect(640, 756, 120, 34), 700, 773, -.05), '#ffb3a8', { w: 7 });
  // the walk itself: planks seen from the side, then from above
  s.wash(rect(-10, 836, 1620, 180), '#c9a07c', { angle: .02, pressure: .74 });
  for (const y of [878, 926, 978]) c.line([[-10, y], [400, y + 3], [900, y - 2], [1610, y + 2]], '#8a6048', { w: 5, pressure: .75 });
  const r = rng(73); [836, 878, 926, 978].forEach((y, row) => { for (let x = 90 + row * 97 % 260; x < 1600; x += 290) { const h = [42, 48, 52, 30][row]; c.line([[x, y + 2], [x + 2, y + h]], '#8a6048', { w: 5, pressure: .75 }); for (const d of [-13, 15]) c.dot(x + d, y + h * .5, 3.2, '#6d4a3a'); } });
  c.line([[-10, 838], [500, 835], [1100, 838], [1610, 836]], '#6d4a3a', { w: 8, pressure: .9 });
  return c;
}
function tidesEdge(k) {
  const s = new Scene(k, 81), c = s.c;
  s.wash(rect(-10, -10, 1620, 170), '#a9c3f0', { angle: -.05 }).wash(rect(-10, 140, 1620, 120), '#ffc9cf', { angle: -.05 }).wash(rect(-10, 238, 1620, 120), '#ffc79a', { angle: -.05 }).wash(rect(-10, 336, 1620, 110), '#ffdf94', { angle: -.05 });
  const X = 560, Y = 424; c.fill(oval(X, Y, 104, 104, Math.PI, Math.PI * 2), '#ffb52e', { line: false, pressure: .95, w: 10 }); for (let i = 0; i < 9; i++) { const a = Math.PI * (1 + (i + .5) / 9), q = i % 2 ? 158 : 178; c.line([[X + Math.cos(a) * 126, Y + Math.sin(a) * 126], [X + Math.cos(a) * q, Y + Math.sin(a) * q]], '#ffb52e', { w: 11 }); }
  s.cloud(1010, 150, .8).cloud(1370, 236, .6).cloud(230, 190, .7);
  s.wash(rect(-10, 426, 1620, 250), '#4aa9c9', { angle: .03, pressure: .68 }).wash(rect(-10, 426, 1620, 40), '#2f86ae', { angle: 0, pressure: .5, under: null });
  for (let i = 0; i < 7; i++) { const w = 92 - i * 7 + (i % 2) * 22, y = 446 + i * 25; c.line(curve([[X - w, y], [X - w * .3, y - 5], [X + w * .3, y + 4], [X + w, y]]), i % 2 ? '#ffe2a0' : '#ffc45a', { w: 9, pressure: .9 }); }
  s.waves(16, 490, 626, 82); s.put(S.boat, 330, 470, .62); s.put(S.gull, 760, 290, .6).put(S.gull, 850, 330, .42);
  const sh = sand(s, 668, 13, 125, '#ffe6c4', null, {}); c.line(sh.map(([x, y]) => [x, y - 3]), '#ffffff', { w: 17, pressure: .95 }); c.line(sh.map(([x, y]) => [x + 40, y + 28]), '#9fd6e2', { w: 9, pressure: .55 });
  sand(s, 836, 4, 210, '#e3ab74', ['#a06a3c', { w: 6, pressure: .85 }], { pressure: .72, angle: -.12 });
  for (const [x, y, w] of [[620, 900, 170], [1000, 960, 210], [1380, 896, 180], [420, 972, 150]]) { c.line(curve([[x - w / 2, y], [x - w / 4, y - 9], [x, y], [x + w / 4, y - 9], [x + w / 2, y]]), '#bfe6ec', { w: 13, pressure: .75 }); c.line(curve([[x - w / 2, y - 9], [x - w / 4, y - 18], [x, y - 9], [x + w / 4, y - 18], [x + w / 2, y - 9]]), '#ffffff', { w: 5, pressure: .9 }); }
  shell(s, 780, 930, 1.1, C.pink, .3); shell(s, 1180, 912, .9, '#ffd9a0', -.5); shell(s, 1530, 958, 1.1, '#c3a8ee', .2); s.put(S.star, 520, 936, .5, .4);
  return c;
}

/* ---- maps ---- */
Object.assign(MAPS, { map_3: stones(4.6), map_4: stones(1.7), map_5: stones(5.5) });
const smallCastle = (s, x, y) => { for (const [d, dx, dy, z] of [[block(104, 88, 'dry', 0, 'turret'), -62, 0, .6], [block(104, 88, 'dry', 0, 'turret'), 62, 0, .6], [block(120, 120), 0, 0, .62], [block(96, 104, 'dry', 0, 'cone'), 0, -74, .55], [S.flag, 0, -128, .45]]) s.put(d, x + dx, y + dy, z); };
/* Puts each prop in the emptiest spot left, clear of the path, the buttons and the parts wide phones crop. draw(x, y) gets the prop's middle. */
function scatterProps(at, props, seed, taken) {
  const r = rng(seed), path = resample(at, 20, false);
  for (const [w, h, draw] of props) {
    let best = null;
    for (let i = 0; i < 500; i++) {
      const x = 40 + w / 2 + r() * (1520 - w), y = 262 + h / 2 + r() * (600 - h);
      const gap = Math.min(...path.map(([a, b]) => Math.max(Math.abs(a - x) - w / 2, Math.abs(b - y) - h / 2) - 66), ...taken.map(t => Math.max(Math.abs(t[0] - x) - (w + t[2]) / 2, Math.abs(t[1] - y) - (h + t[3]) / 2) * .8));
      if (!best || gap > best[2]) best = [x, y, gap];
    }
    if (best[2] < 4) continue; // no room: leave it out rather than crowd a stone
    taken.push([best[0], best[1], w, h]); draw(best[0], best[1]);
  }
}
const LATER = {
  map_3: { castle: [1480, 410], seed: 63, sea: '#3aa2cf', sand: '#fae0a4', low: '#e6b35c', look: { edge: '#c9924a', path: '#fff4d6', stone: '#ffe9bd' }, props: s => [
    [100, 230, (x, y) => kite(s, x, y - 50, .8)], [220, 90, (x, y) => gust(s, x, y + 14, .85, '#ffffff')], [110, 130, (x, y) => pinwheel(s, x, y + 60, 1)],
    ...[84, 70, 78, 66, 72, 60].map(h => [h * 1.6, h, (x, y) => grass(s, x - h * .2, y + h / 2, h, 9)]), [220, 90, (x, y) => gust(s, x, y + 14, .8, '#ffffff')], [60, 50, (x, y) => shell(s, x, y, 1.2, C.pink, .3)], [60, 50, (x, y) => shell(s, x, y, 1.1, '#c3a8ee', -.3)]] },
  map_4: { castle: [1470, 690], seed: 74, sea: '#38a4cc', sand: '#fbe0a8', low: '#c9a07c', look: { edge: '#a5806a', path: '#d8b08c', stone: '#fff0e0' }, props: s => [
    [210, 230, (x, y) => ferrisWheel(s, x, y - 20, 82)], [140, 160, (x, y) => tent(s, x, y + 72, 120, 122, C.coral)], [120, 135, (x, y) => tent(s, x, y + 62, 100, 100, '#5fb8e8')], [190, 70, (x, y) => bunting(s, x - 90, y - 24, x + 90, y - 24, 22, 6)],
    [90, 90, (x, y) => s.put(S.ball, x, y, .85, .3)], [160, 160, (x, y) => s.put(S.umbrella, x, y + 74, .6, .08)], [80, 90, (x, y) => s.put(S.ball, x, y, .62, 1)], [190, 70, (x, y) => bunting(s, x - 90, y - 24, x + 90, y - 24, 22, 6)], [90, 100, (x, y) => s.put(S.bucket, x, y + 44, .75)]] },
  map_5: { castle: [1492, 740], seed: 88, sea: '#4aa9c9', sand: '#ffe0bb', low: '#e3ab74', look: { edge: '#b98058', path: '#fff3dc', stone: '#e6dcf2' }, props: s => { const water = (x, y, w) => { const p = curve([[x - w / 2, y], [x - w / 4, y - 26], [x + w * .1, y - 20], [x + w / 2, y - 4], [x + w * .28, y + 24], [x - w * .2, y + 22]], true); s.c.fill(p, '#6fc4da', { w: 9, angle: .1 }); s.c.line(curve([[x - w * .3, y - 4], [x - w * .1, y - 12], [x + w * .1, y - 4], [x + w * .26, y - 10]]), '#ffffff', { w: 5 }); }; return [
    [230, 76, (x, y) => water(x, y, 210)], [200, 76, (x, y) => water(x, y, 180)], [90, 90, (x, y) => s.put(S.star, x, y, .8, .3)], [80, 70, (x, y) => shell(s, x, y, 1.7, C.pink, .3)], [80, 70, (x, y) => shell(s, x, y, 1.6, '#ffd9a0', -.4)], [180, 76, (x, y) => water(x, y, 160)],
    [120, 170, (x, y) => s.put(S.palm, x, y + 82, .4)], [80, 70, (x, y) => shell(s, x, y, 1.6, '#c3a8ee', .1)], [130, 76, (x, y) => s.rock(x, y + 34, 116, 62)], [150, 76, (x, y) => water(x, y, 130)], [70, 60, (x, y) => s.put(S.star, x, y, .5, -.3)]]; } },
};
function laterMap(k, name) {
  const m = LATER[name], s = new Scene(k, m.seed), c = s.c, at = MAPS[name], r = rng(m.seed + 1);
  s.wash(rect(-10, -10, 1620, 250), m.sea, { angle: .03, pressure: .68 }).waves(7, 176, 196, m.seed);
  const sh = sand(s, 222, 14, 120, m.sand, null, { angle: -.25 }); c.line(sh, '#ffffff', { w: 18, pressure: .95 });
  for (let i = 0; i < 60; i++) c.dot(r() * 1600, 260 + r() * 640, 2 + r() * 2.4, '#b98a4c', { pressure: .7 });
  sand(s, 892, 12, 170, m.low, ['#a06a3c', { w: 6, pressure: .8 }], { pressure: .7, angle: name === 'map_4' ? .02 : -.12 });
  const [x, y] = m.castle; smallCastle(s, x, y); // by the last stone
  scatterProps(at, m.props(s), m.seed, [[x, y - 65, 200, 170]]);
  return stonePath(c, at, m.look);
}

/* ---- hermit crab: same canvas and feet as the other crabs ---- */
const SHELL_COL = '#4fb3ad', SHELL_LINE = '#1f5f62';
/* a whorled shell, r units from middle to lip, turned by a */
const whorl = (c, x, y, r, a = 0) => {
  const p = v => turned(v.map(([m, n]) => [x + m * r, y + n * r]), x, y, a), swirl = [];
  c.fill(p(curve([[-1, .3], [-.92, -.36], [-.42, -.9], [.24, -1], [.84, -.6], [1.04, .04], [.86, .62], [.3, .84], [-.5, .84]], true)), SHELL_COL, { w: 6, angle: -.5 });
  for (let t = .4; t < 11.4; t += .25) swirl.push([.14 + Math.cos(t) * (.03 + t * .062), -.12 + Math.sin(t) * (.03 + t * .058)]);
  c.line(p(swirl), SHELL_LINE, { w: 4.4, wob: .6 });
  for (const t of [3.5, 4.2, 4.9, 5.6]) c.dot(...p([[.14 + Math.cos(t) * .84, -.1 + Math.sin(t) * .76]])[0], 3.4, '#ffe08a', { pressure: 1.2 });
};
const eyeOn = (c, x, y, r, pupil, dx = -2.5) => { c.fill(oval(x, y, r), '#ffffff', { w: 4, pressure: 1.3, wob: .4, lineW: 3, lineColor: '#5a2530' }); c.dot(x + dx, y + 1, pupil, C.ink, { pressure: 1.3 }); };
const claw = (c, x, y, z, a) => c.fill(turned(curve([[-8, 14], [-13, -4], [-4, -17], [0, -4], [7, -17], [13, -2], [8, 14]].map(([m, n]) => [x + m * z, y + n * z]), true), x, y, a), C.crab, { w: 5 });
const HERMIT = {
  happy: c => {
    for (const [x, d] of [[44, -8], [62, -3], [98, 5], [116, 9]]) c.line(curve([[x, 124], [x + d, 130], [x + d, 143]]), CRAB_LEG, { w: 6 });
    whorl(c, 90, 84, 50);
    c.fill(curve([[20, 116], [24, 98], [44, 90], [66, 98], [72, 116], [60, 132], [34, 133]], true), C.crab, { angle: -.3 });
    c.line([[36, 96], [32, 78]], CRAB_LEG, { w: 5 }); c.line([[54, 95], [56, 77]], CRAB_LEG, { w: 5 }); eyeOn(c, 31, 72, 11.5, 4.8); eyeOn(c, 56, 71, 11.5, 4.8);
    c.line(curve([[34, 112], [45, 119], [56, 112]]), C.ink, { w: 4, wob: .4 }); claw(c, 17, 126, .82, -.5); claw(c, 76, 126, .82, .4);
  },
  worried: c => { // tucked in: only the eyes and one claw show
    for (const [x, d] of [[56, -4], [110, 6]]) c.line(curve([[x, 126], [x + d, 133], [x + d, 143]]), CRAB_LEG, { w: 6 });
    whorl(c, 82, 90, 54);
    c.fill(curve([[24, 118], [28, 98], [48, 90], [68, 100], [70, 120], [54, 134], [34, 132]], true), '#3a1f3a', { w: 6 });
    eyeOn(c, 38, 110, 10.5, 4); eyeOn(c, 59, 110, 10.5, 4); claw(c, 17, 129, .72, -.6);
    c.fill(curve([[20, 78], [27, 91], [20, 98], [13, 91]], true), '#bfeaff', { w: 4, lineW: 2.6, lineColor: '#1f5f86', wob: .3 });
  },
  popped: c => { crabBody(c, 'popped'); whorl(c, 76, 31, 27, -.35); },
};
const hermitOf = mood => [150, 156, 75, 144, c => HERMIT[mood](c)];

/* ---- cosmetics, in the same order as the game unlocks them ---- */
HATS.push(
  c => { c.line(curve([[36, 66], [54, 57], [75, 54], [96, 57], [114, 66]]), C.leaf, { w: 9 }); for (const [x, y, col, r] of [[40, 62, C.pink, 8], [57, 53, '#ffffff', 9], [75, 48, C.violet, 10.5], [93, 53, '#ffffff', 9], [110, 62, C.pink, 8]]) { for (let i = 0; i < 5; i++) { const a = i / 5 * Math.PI * 2 - Math.PI / 2; c.fill(oval(x + Math.cos(a) * r * .72, y + Math.sin(a) * r * .72, r * .56), col, { w: 3.5, lineW: 2.4, wob: .5 }); } c.dot(x, y, r * .42, C.sun, { pressure: 1.3 }); } },
  c => { const cols = [C.coral, C.sun, '#33a0d8', C.leaf]; for (let i = 0; i < 4; i++) { const q = t => curve([[75, 28], [75 + (t - 2) * 9.5, 34], [75 + (t - 2) * 17, 50], [75 + (t - 2) * 18.5, 63]]); c.fill([...q(i), ...q(i + 1).reverse()], cols[i], { w: 5, lineW: 3 }); } c.line([[75, 28], [75, 15]], C.ink, { w: 4 }); for (const d of [-1, 1]) c.fill(curve([[75, 15], [75 + d * 16, 7], [75 + d * 34, 11], [75 + d * 30, 19], [75 + d * 12, 18]], true), d < 0 ? C.coral : C.sun, { w: 4, lineW: 3 }); c.dot(75, 15, 4, C.ink); },
  c => { c.fill(curve([[50, 48], [38, 38], [42, 20], [58, 19], [66, 7], [86, 7], [93, 19], [109, 21], [112, 38], [100, 48]], true), '#ffffff', { w: 7, lineColor: '#5a5474' }); for (const [x, y, z] of [[61, 27, 42], [75, 21, 42], [90, 27, 42]]) c.line([[x, y], [x + (75 - x) * .15, z]], '#c9c6d8', { w: 3 }); c.fill(rect(49, 45, 52, 18), '#ffffff', { w: 6, lineColor: '#5a5474' }); },
  c => { c.fill([[75, 6], [97, 48], [53, 48]], '#eeb04a', { w: 5, angle: .6 }); for (const [a, b] of [[[66, 24], [92, 40]], [[60, 36], [76, 47]], [[84, 24], [58, 40]], [[90, 36], [74, 47]]]) c.line([a, b], '#a8702f', { w: 2.8 }); c.fill(curve([[42, 58], [46, 45], [60, 42], [75, 45], [90, 42], [104, 45], [108, 58], [100, 68], [92, 61], [80, 69], [68, 61], [56, 70], [48, 64]], true), C.pink, { w: 6 }); for (const [x, y, col] of [[56, 53, '#33a0d8'], [70, 55, C.sun], [84, 53, C.leaf], [97, 54, '#33a0d8']]) c.line([[x - 3, y - 2], [x + 3, y + 2]], col, { w: 3.6, wob: .2 }); },
);
SLINGS.push(
  c => { // rainbow: bands between the two edges of each stick
    const cols = [C.coral, '#ff9a3c', C.sun, C.leaf, '#33a0d8', C.violet], on = (e, t) => { const q = resample(e, 1, false); return q[Math.round(t * (q.length - 1))]; };
    const bands = (a, b, n, first) => { for (let i = 0; i < n; i++) c.fill([on(a, i / n), on(a, (i + 1) / n), on(b, (i + 1) / n), on(b, i / n)], cols[(first + i) % 6], { w: 6, line: false, wob: .3, over: 1 }); };
    c.fill([[84, 150], [96, 122], [108, 152]], cols[4], { w: 6, line: false, wob: .3, over: 1 }); bands([[82, 240], [84, 150]], [[106, 240], [108, 152]], 4, 0);
    bands([[84, 150], [40, 96], [24, 34]], [[96, 122], [60, 82], [44, 28]], 5, 5); bands([[108, 152], [148, 94], [158, 32]], [[96, 122], [128, 80], [138, 26]], 5, 5);
    c.line([...FORK, FORK[0], FORK[1]], C.ink, { w: 5, wob: .5 }); wraps(c, '#ffffff');
  },
  c => { c.fill(FORK, '#4a3f94', { angle: 1.4 }); for (const [x, y] of RUNGS.filter((_, i) => i % 2 === 0)) c.fill(star5(x, y, 8.5), '#ffe27a', { w: 3, line: false, pressure: 1.2 }); for (const [x, y] of RUNGS.filter((_, i) => i % 2)) c.dot(x + 2, y, 2.6, '#ffffff', { pressure: 1.3 }); wraps(c, '#5fd0e8'); },
  c => { c.fill(FORK, '#ff6f7d', { angle: 1.4 }); c.fill([[82, 240], [83, 208], [106.5, 208], [106, 240]], '#6cc04f', { w: 6 }); c.line([[84, 206], [105, 206]], '#fff6ea', { w: 6 }); RUNGS.slice(2).forEach(([x, y], i) => c.dot(x + (i % 2 ? 3 : -3), y, 3, C.ink, { sq: 1.5, pressure: 1.3 })); wraps(c, '#6cc04f'); },
);
/* elastic colour for each slingshot, 1 to 7 */
const ELASTICS = ['#ffc928', '#4fae5b', '#ff6f61', '#8f6fd1', '#e8402f', '#5fd0e8', '#6cc04f'];

/* ---- shell trails, 26 units ---- */
const TRAILS = [
  c => { c.fill(oval(13, 13, 8.5), '#c9efff', { w: 4, lineW: 2.6, lineColor: '#2f86ae', wob: .4 }); c.line(curve([[8.5, 12], [10, 9], [13, 8]]), '#ffffff', { w: 2.6, wob: .2 }); },
  c => c.fill(star5(13, 13.8, 11), C.sun, { w: 4, lineW: 1.7, wob: .2 }),
  c => c.fill(curve([[13, 22], [4.5, 13], [5, 6.5], [10, 5], [13, 9], [16, 5], [21, 6.5], [21.5, 13]], true), '#ff7d92', { w: 4, lineW: 2.6, wob: .4 }),
  c => [C.coral, C.sun, C.leaf, '#33a0d8'].forEach((col, i) => c.line(curve([[3, 21 - i * .4], [7 + i * .7, 9 + i * 3.4], [13, 5 + i * 4], [19 - i * .7, 9 + i * 3.4], [23, 21 - i * .4]]), col, { w: 4, wob: .3, pressure: 1.1 })),
];
const trailOf = i => [26, 26, 13, 13, c => TRAILS[i](c)];

/* ---- wind flag: the cloth's pole edge is the left side of its canvas, halfway up ---- */
const flagpole = [24, 260, 12, 260, c => { c.fill([[8.5, 16], [15.5, 16], [16.5, 258], [7.5, 258]], C.wood, { w: 5, lineW: 3, wob: .5, angle: 1.5 }); c.fill(oval(12, 10, 6.5), C.sun, { w: 4, lineW: 3, wob: .4 }); }];
const flagOf = i => [110, 70, 0, 35, c => {
  const wave = x => Math.sin(x / 104 * Math.PI * 2 - i * Math.PI * 2 / 3) * 7.5 * Math.min(1, x / 45), row = (y0, y1) => Array.from({ length: 11 }, (_, j) => { const x = 3 + j * 10; return [x, y0 + (y1 - y0) * j / 10 + wave(x)]; });
  c.fill([...row(12, 21), ...row(58, 49).reverse()], C.coral, { w: 6, wob: .6 }); c.line(row(28, 30.6).slice(0, 11), '#fff3ee', { w: 6 }); c.line(row(43, 40.4).slice(0, 11), '#fff3ee', { w: 6 });
  c.line([...row(12, 21), ...row(58, 49).reverse(), row(12, 21)[0]], STYLES.waxy.line(C.coral), { w: 4.6, wob: .3 });
}];

/* ---- swinging sign: board 120 x 80 with 8 units of margin, hung by two eyelets ---- */
const signOf = dmg => [136, 96, 68, 48, c => {
  const L = 8, T = 8, W = 120, H = 80, wood = '#c08a5c', dk = '#5d3a2c';
  c.fill(dmg < 2 ? rect(L, T, W, H) : [[L, T], [L + 74, T], [L + 80, T + 10], [L + 92, T], [L + W, T], [L + W, T + 46], [L + 104, T + 54], [L + 108, T + 70], [L + 88, T + H], [L + 34, T + H], [L + 28, T + 66], [L + 12, T + 70], [L, T + 52]], wood, { angle: .04, wob: 1.2 });
  for (const y of [T + 27, T + 53]) c.line([[L + 6, y], [L + 60, y + 1.5], [L + W - 7, y]], dk, { w: 2.8 });
  c.fill(curve([[42, 58], [36, 44], [46, 31], [60, 28], [74, 31], [84, 44], [78, 58]].map(([x, y]) => [x + 8, y]), true), '#fff3d6', { w: 5, lineW: 3.4 }); for (const x of [-15, -5, 5, 15]) c.line([[68 + x * .5, 57], [68 + x, 36]], '#c98a6a', { w: 3 }); c.line([[54, 63], [82, 63]], '#fff3d6', { w: 6 });
  if (dmg) { c.line([[L + 30, T + 3], [L + 24, T + 18], [L + 34, T + 32], [L + 25, T + 46]], '#3a2018', { w: 5 }); c.line([[L + 34, T + 32], [L + 44, T + 38]], '#3a2018', { w: 4 }); }
  if (dmg === 2) { c.line([[L + 84, T + 12], [L + 78, T + 30], [L + 90, T + 46], [L + 80, T + 64], [L + 86, T + 76]], '#3a2018', { w: 5 }); c.line([[L + 90, T + 46], [L + 104, T + 44]], '#3a2018', { w: 4 }); }
  for (const x of [L + 16, L + W - 16]) c.line([...oval(x, T, 5), [x + 5, T]], '#5b5f78', { w: 3.6, wob: .2 });
}];
const signpost = [150, 380, 20, 380, c => {
  c.fill([[27, 76], [80, 26], [95, 26], [27, 93]], C.wood, { w: 5, lineW: 3.4, angle: -.8 }); c.fill(rect(10, 10, 130, 18), C.wood, { w: 6, angle: .04 }); c.fill(rect(10, 6, 20, 372), C.wood, { w: 7, angle: 1.5 });
  for (const [y0, y1] of [[60, 140], [190, 250], [290, 350]]) c.line(curve([[18, y0], [21, (y0 + y1) / 2], [18, y1]]), '#5d3a2c', { w: 2.8 }); c.line([[46, 19], [84, 20]], '#5d3a2c', { w: 2.6 }); for (const y of [16, 26]) c.dot(20, y, 2.6, '#3a2018'); c.dot(130, 20, 4, '#3a2018');
}];

/* ---- rising tide: a crest that repeats every 400 units, ending in flat TIDE_COL ---- */
const TIDE_COL = '#4aa9c9';
function tide(k) {
  const W = 400, H = 50, lap = 40, y = x => 17 + Math.sin(x / W * Math.PI * 8) * 6 + Math.sin(x / W * Math.PI * 4 + 1) * 2.5, line = dy => Array.from({ length: 153 }, (_, i) => [-80 + i * 5, y(-80 + i * 5) + dy]);
  const c = new Crayon(W + lap, H, k, 'waxy', 6); c.fill([...line(5), [700, 80], [-90, 80]], TIDE_COL, { line: false, under: TIDE_COL, wob: 0, w: 9, angle: .06, pressure: .8 }); c.line(line(12), '#8fd4e6', { w: 5, wob: 0, pressure: .7 }); c.line(line(1), '#ffffff', { w: 9, wob: 0, pressure: 1 });
  // blend the last stretch into the start so the seam disappears, then settle to the flat colour
  const w = W * k, n = lap * k, h = H * k, out = document.createElement('canvas'); out.width = w; out.height = h; const g = out.getContext('2d'), a = c.x.getImageData(0, 0, w + n, h), o = g.createImageData(w, h), flat = rgb(TIDE_COL);
  for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) { const p = (j * (w + n) + i) * 4, q = p + w * 4, t = i < n ? i / n : 1, d = (j * w + i) * 4, A = a.data, f = Math.max(0, Math.min(1, (j - h * .7) / (h * .24)));
    const al = A[p + 3] * t + (t < 1 ? A[q + 3] * (1 - t) : 0); for (let m = 0; m < 3; m++) { const v = al ? (A[p + m] * A[p + 3] * t + (t < 1 ? A[q + m] * A[q + 3] * (1 - t) : 0)) / al : 0; o.data[d + m] = v * (1 - f) + flat[m] * f; } o.data[d + 3] = al * (1 - f) + 255 * f; }
  g.putImageData(o, 0, 0); return { c: out };
}
