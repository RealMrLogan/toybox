/* Beach vocabulary: palette, sprites and the sample scenes. */
const C = { sky: '#8fd3f0', sea: '#2f9ec4', deep: '#1f78a8', foam: '#ffffff', sun: '#ffc928', sand: '#f3cf7f', dry: '#eeb04a', wet: '#b9763a', wood: '#9a6a4f', stone: '#8d93a8', coral: '#ff6f61', crab: '#e8402f', pink: '#ff9fb4', violet: '#8f6fd1', leaf: '#4fae5b', glass: '#5cc7a8', ink: '#2b2140', white: '#ffffff' };
const face = (c, x, y, s = 1, mood = 'happy') => {
  for (const d of [-1, 1]) { c.dot(x + d * 9 * s, y, 8 * s, '#ffffff', { pressure: 1.3 }); c.line(oval(x + d * 9 * s, y, 8 * s), C.ink, { w: 2.2 * s, wob: .3 }); c.dot(x + d * 9 * s + 2.4 * s, y + 1, 3.6 * s, C.ink, { pressure: 1.3 }); }
  if (mood !== 'oh') c.line(curve([[x - 7 * s, y + 13 * s], [x, y + 18 * s], [x + 7 * s, y + 13 * s]]), C.ink, { w: 3 * s, wob: .3 });
  if (mood === 'brave') c.line(curve([[x + 3 * s, y - 14 * s], [x + 10 * s, y - 17 * s], [x + 17 * s, y - 13 * s]]), C.ink, { w: 3 * s, wob: .2 }); // one raised brow: cheeky, not angry
  if (mood === 'oh') c.line(oval(x, y + 16 * s, 4 * s, 5 * s), C.ink, { w: 3 * s, wob: .2 });
};
const S = {
  scallop: [100, 96, 50, 50, c => { const e = [], n = 5; for (let i = 0; i <= n * 8; i++) { const a = Math.PI * (1.06 + .88 * 0) - .18 + (Math.PI + .3) * i / (n * 8), r = 37 + Math.abs(Math.sin(i / 8 * Math.PI)) * 5; e.push([50 + Math.cos(a) * r, 47 + Math.sin(a) * r]); }
    c.fill([[36, 74], [64, 74], [70, 87], [30, 87]], C.coral, { w: 5 }); c.fill([...e, [60, 80], [40, 80]], C.coral, { angle: -1.4 }); for (const a of [-1.02, -.5, 0, .5, 1.02]) c.line([[50 + Math.sin(a) * 27, 78 - Math.cos(a) * 40 + 0], [50 + Math.sin(a) * 36, 48 - Math.cos(a) * 36]].map(([x, y]) => [x, Math.min(y, 40)]), '#b8323f', { w: 3 }); face(c, 50, 52, 1.05, 'brave'); }],
  cockle: [100, 92, 50, 48, c => { const e = [], n = 8; for (let i = 0; i <= n * 6; i++) { const a = Math.PI * .86 + Math.PI * 1.28 * i / (n * 6), r = 36 + Math.abs(Math.sin(i / 6 * Math.PI)) * 3; e.push([50 + Math.cos(a) * r * 1.08, 46 + Math.sin(a) * r]); } c.fill([...e, [62, 78], [50, 83], [38, 78]], C.pink, { angle: -1.3 }); for (const r of [31, 24]) c.line(oval(50, 46, r * 1.08, r, Math.PI * 1.08, Math.PI * 1.92), '#d2577a', { w: 3 }); face(c, 50, 50, 1.05, 'brave'); }],
  whelk: [130, 84, 62, 44, c => { c.fill(curve([[124, 44], [96, 20], [58, 8], [24, 16], [8, 42], [22, 68], [58, 78], [96, 66]], true), C.violet, { angle: 1.2 }); for (const [x, t, b] of [[108, 30, 56], [92, 20, 66], [76, 14, 73]]) c.line(curve([[x, t], [x - 9, 44], [x, b]]), '#4c2f8f', { w: 4 }); face(c, 40, 38, 1.05, 'brave'); }],
  balloon: [96, 116, 48, 54, c => { c.fill([[48, 88], [36, 108], [60, 108]], C.sea, { w: 5 }); c.fill(curve([[48, 8], [80, 24], [86, 56], [66, 86], [48, 92], [30, 86], [10, 56], [16, 24]], true), '#3fb4e0', { angle: -.7 }); c.line(curve([[24, 44], [26, 30], [38, 20]]), '#ffffff', { w: 6 }); face(c, 48, 52, 1.05); c.line([[38, 91], [58, 91]], '#1f5f86', { w: 4 }); }],
  coconut: [100, 96, 50, 48, c => { c.fill(oval(50, 48, 40, 37), '#8a5a3c', { angle: -1.1 }); for (const [x, y, a] of [[22, 30, 1], [40, 17, .4], [72, 24, -.8], [80, 60, 1.3], [26, 70, -.7]]) c.line([[x, y], [x + Math.cos(a) * 11, y + Math.sin(a) * 11]], '#4e2f20', { w: 3 }); face(c, 50, 47, 1.05, 'brave'); }],
  conch: [136, 104, 66, 54, c => { c.fill(curve([[10, 40], [30, 34], [40, 16], [54, 26], [68, 8], [80, 24], [98, 18], [110, 42], [128, 66], [104, 90], [62, 94], [34, 74]], true), '#ffb56b', { angle: -.3 }); c.fill(curve([[70, 82], [96, 58], [122, 66], [102, 86]], true), C.pink, { w: 5, lineW: 3 }); c.line(curve([[40, 18], [36, 40], [44, 66]]), '#b9622c', { w: 3.4 }); face(c, 72, 44, 1); }],
  ball: [104, 104, 52, 52, c => { const cols = [C.coral, '#ffffff', C.sun, '#ffffff', '#33a0d8', '#ffffff']; cols.forEach((col, i) => c.fill([[52, 52], ...oval(52, 52, 42, 42, i * Math.PI / 3, (i + 1) * Math.PI / 3)], col, { angle: i, w: 6, lineW: 3 })); c.fill(oval(52, 52, 9), '#ffffff', { w: 4, lineW: 3 }); }],
  star: [104, 104, 52, 54, c => { const p = []; for (let i = 0; i < 10; i++) { const a = -Math.PI / 2 + i * Math.PI / 5, r = i % 2 ? 25 : 45; p.push([52 + Math.cos(a) * r, 54 + Math.sin(a) * r]); } c.fill(curve(p, true), C.sun, { angle: .3 }); for (let i = 0; i < 5; i++) { const a = -Math.PI / 2 + i * Math.PI * .4; c.dot(52 + Math.cos(a) * 32, 54 + Math.sin(a) * 32, 3.2, '#c98a12'); } face(c, 52, 52, .9); }],
  crab: [150, 112, 75, 100, (c, o) => { for (const d of [-1, 1]) { const X = x => 75 + d * x; for (const [a, b] of [[34, 48], [26, 38], [16, 26]]) c.line(curve([[X(a), 78], [X(b + 4), 82], [X(b + 2), 99]]), '#a82218', { w: 6, solid: true });
      c.line(curve([[X(36), 66], [X(52), 58], [X(54), 44]]), C.crab, { w: 9, solid: true }); c.fill(curve([[X(44), 42], [X(40), 22], [X(50), 10], [X(54), 24], [X(62), 10], [X(68), 26], [X(60), 44]], true), C.crab, { w: 5 }); c.line([[X(15), 48], [X(14), 34]], '#a82218', { w: 5, solid: true }); }
    c.fill(curve([[31, 66], [42, 48], [75, 41], [108, 48], [119, 66], [104, 86], [75, 92], [46, 86]], true), C.crab, { angle: -.3 });
    for (const d of [-1, 1]) { const x = 75 + d * 14, y = 32; c.fill(oval(x, y, 12), '#ffffff', { w: 4, pressure: 1.3, wob: .4, lineW: 3, lineColor: '#5a2530' }); c.dot(x - 3, y + 1, 5, C.ink, { pressure: 1.3 }); }
    if (o?.oh) c.line(oval(75, 70, 7, 8), C.ink, { w: 4, wob: .3 }); else c.line(curve([[60, 66], [75, 75], [90, 66]]), C.ink, { w: 4, wob: .4 }); }],
  bucketCrab: [150, 156, 75, 144, (c, o) => { c.shifted(0, 44, () => S.crab[4](c, o)); c.fill([[52, 12], [98, 12], [110, 60], [40, 60]], '#33a0d8', { angle: -1.3 }); c.fill(rect(34, 54, 82, 12), C.sun, { w: 5 }); }],
  kingCrab: [150, 156, 75, 144, (c, o) => { c.shifted(0, 44, () => S.crab[4](c, o)); c.fill([[46, 64], [40, 22], [58, 42], [75, 12], [92, 42], [110, 22], [104, 64]], C.sun, { w: 6 }); }],
  bucket: [120, 130, 60, 118, c => { c.line(curve([[22, 34], [30, 8], [60, 2], [90, 8], [98, 34]]), '#666b80', { w: 5, solid: true }); c.fill([[18, 34], [102, 34], [88, 118], [32, 118]], '#33a0d8', { angle: -1.3 }); c.fill(rect(13, 28, 94, 15), '#ffd23e', { w: 5 }); c.fill(curve(oval(60, 78, 14), true), '#ffd23e', { w: 5, lineW: 3 }); }],
  spade: [60, 170, 30, 160, c => { c.fill(rect(24, 30, 12, 70), '#ffd23e', { w: 5 }); c.fill(curve([[8, 24], [30, 8], [52, 24], [30, 34]], true), '#ffd23e', { w: 5 }); c.fill(curve([[8, 96], [52, 96], [50, 134], [30, 160], [10, 134]], true), C.coral, { angle: -1.2 }); }],
  slingBack: [180, 250, 90, 240, c => { c.fill([[82, 240], [84, 150], [40, 96], [24, 34], [44, 28], [60, 82], [96, 122], [128, 80], [138, 26], [158, 32], [148, 94], [108, 152], [106, 240]], C.wood, { angle: 1.4 }); c.line(curve([[92, 222], [94, 180], [96, 156]]), '#5d3a2c', { w: 3 }); c.line([[36, 50], [48, 84]], '#5d3a2c', { w: 3 }); for (const [x, y] of [[36, 48], [146, 46]]) for (let i = 0; i < 3; i++) c.line([[x - 14, y + i * 7], [x + 14, y + i * 7 - 2]], C.coral, { w: 6 }); }],
  flag: [70, 90, 12, 86, c => { c.line([[12, 86], [12, 6]], '#6a4632', { w: 6, solid: true }); c.fill(curve([[14, 8], [40, 14], [64, 24], [40, 32], [14, 40]], true), C.coral, { w: 5 }); }],
  gull: [120, 50, 60, 30, c => { c.line(curve([[6, 24], [28, 8], [58, 28], [88, 6], [114, 20]]), '#4d5570', { w: 6 }); }],
  boat: [130, 130, 65, 118, c => { c.line([[62, 88], [62, 8]], '#6a4632', { w: 5 }); c.fill([[68, 14], [112, 80], [68, 80]], '#fff3d6', { w: 6 }); c.fill([[56, 24], [56, 80], [22, 80]], C.coral, { w: 6 }); c.fill(curve([[10, 90], [120, 90], [100, 116], [30, 116]], true), '#d9534a', { w: 6 }); }],
  umbrella: [260, 260, 130, 250, c => { c.line([[130, 30], [134, 252]], '#6a4632', { w: 9, solid: true }); const n = 5, X = i => 14 + 232 * i / n; for (let i = 0; i < n; i++) { const side = t => { const o = []; for (let j = 0; j <= 10; j++) { const v = j / 10 * Math.PI / 2; o.push([130 + (X(t) - 130) * Math.sin(v), 124 - 100 * Math.cos(v)]); } return o; }, a = side(i), b = side(i + 1).reverse(), m = (X(i) + X(i + 1)) / 2; c.fill([...a, [m, 110], ...b], i % 2 ? '#fff6e0' : C.coral, { angle: 1.2 + (i - 2) * -.25 }); } }],
  palm: [300, 420, 150, 410, c => { c.fill(curve([[136, 410], [146, 280], [168, 150], [186, 152], [172, 290], [178, 410]], true), C.wood, { angle: .1 }); for (let i = 0; i < 6; i++) c.line([[146 + i * 5, 380 - i * 40], [172 + i * 1.5, 376 - i * 40]], '#5d3a2c', { w: 4 }); for (const [x, y, lift] of [[24, 176, 74], [66, 66, 34], [150, 20, 8], [252, 50, 34], [292, 168, 78]]) { const mx = (176 + x) / 2, my = (150 + y) / 2 - lift; c.fill(curve([[176, 156], [mx + (y - 150) * .16, my - 14], [x, y], [mx - (y - 150) * .16, my + 26]], true), C.leaf, { angle: Math.atan2(y - 150, x - 176) + .9 }); c.line(curve([[176, 152], [mx, my + 6], [x, y]]), '#2f7a43', { w: 3 }); } c.fill(oval(168, 158, 14), '#7a4b2e', { w: 5 }); c.fill(oval(192, 162, 14), '#7a4b2e', { w: 5 }); }],
};
/* Building blocks. dmg 0 whole, 1 cracked, 2 crumbling. tone: dry (packed) | wet (soggy) | glass | wood | stone (pebble) */
const block = (w, h, tone = 'dry', dmg = 0, kind = tone === 'wet' ? 'slump' : 'box') => [w + 20, h + 24, 10 + w / 2, 10 + h, c => {
  const col = C[tone], dk = mix(col, '#3a1a2c', .5), L = 10, T = 10, R = L + w, B = T + h; let p;
  if (kind === 'turret') { const m = w / 5, t = T + h * .28; p = [[L, T], [L + m, T], [L + m, t], [L + 2 * m, t], [L + 2 * m, T], [L + 3 * m, T], [L + 3 * m, t], [L + 4 * m, t], [L + 4 * m, T], [R, T], [R - 5, B], [L + 5, B]]; }
  else if (kind === 'cone') p = curve([[L + 4, B - 2], [L + w * .28, T + h * .55], [L + w * .5, T], [L + w * .72, T + h * .55], [R - 4, B - 2]]);
  else if (kind === 'arch') p = [[L, T], [R, T], [R, B], [L + w * .76, B], ...oval(L + w / 2, T + h * .62, w * .26, h * .32, 0, -Math.PI).map(q => q), [L + w * .24, B], [L, B]];
  else if (kind === 'slump') { const q = [.06, .2, .5][dmg]; p = curve([[L - 6, B - 4], [L + 4, T + h * (.4 + q * .5)], [L + w * .12, T + h * (.12 + q)], [L + w * .38, T + h * (.04 + q)], [L + w * .62, T + h * (.12 + q)], [L + w * .86, T + h * (.1 + q)], [R - 3, T + h * (.42 + q * .5)], [R + 6, B - 4], [L + w * .5, B]], true); }
  else p = rect(L, T, w, h);
  if (dmg === 2) p = kind === 'box' ? [[L, T + h * .3], [L + w * .14, T + h * .12], [L + w * .3, T], [L + w * .62, T], [L + w * .7, T + h * .2], [L + w * .88, T + h * .24], [R, T + h * .5], [R - 3, B], [L + w * .3, B], [L + w * .22, B - h * .16], [L, B - h * .2]] : p;
  c.fill(p, col, { angle: tone === 'wood' ? .04 : -.9, wob: tone === 'wood' ? 2 : 1.8 });
  const r = rng(w * 7 + h + dmg);
  if (tone === 'wet') { const y0 = T + h * [.3, .42, .68][dmg]; for (const [x, n] of [[.2, .34], [.42, .22], [.62, .4], [.8, .2]]) { const y1 = Math.min(B - 10, y0 + h * n); c.line([[L + w * x, y0], [L + w * x + 1, y1]], dk, { w: 4 }); c.dot(L + w * x + 1, y1, 4, dk); } c.line(curve([[L + w * .2, y0 - 8], [L + w * .36, y0 - 14], [L + w * .5, y0 - 10]]), '#ffffff', { w: 4, pressure: .85 }); return; }
  if (tone === 'glass') for (const [a, b] of [[.12, .36], [.26, .62]]) c.line([[L + w * a, T + h * b + 8], [L + w * b, T + h * a]], '#ffffff', { w: 6, pressure: .8 });
  if (tone === 'dry') { if (kind === 'box') { c.line([[L + 8, T + h * .52], [L + w * .5, T + h * .5], [R - 9, T + h * .53]], mix(col, '#3a1a2c', .28), { w: 3 }); } for (let i = 0; i < w * h / 700; i++) { const x = L + 10 + r() * (w - 20), y = T + h * .4 + r() * (h * .5); if (kind !== 'arch') c.dot(x, y, 1.5 + r() * 1.3, dk, { pressure: .95 }); } }
  if (tone === 'wood') { for (let i = 1; i < 3; i++) c.line(curve([[L + 8, T + h * i / 3], [L + w * .4, T + h * i / 3 + 3], [R - 8, T + h * i / 3 - 1]]), dk, { w: 2.6 }); c.line(oval(L + w * .7, T + h * .5, 7, 4), dk, { w: 2.4 }); }
  if (tone === 'stone') { c.line(curve([[L + 9, T + 12], [L + w * .4, T + 9]]), '#ffffff', { w: 4, pressure: .8 }); }
  if (dmg) { const cr = tone === 'wood' ? '#3a2018' : mix(col, '#2a1026', .72); c.line([[L + w * .55, T + 2], [L + w * .46, T + h * .22], [L + w * .6, T + h * .4], [L + w * .5, T + h * .62]], cr, { w: 5 }); c.line([[L + w * .6, T + h * .4], [L + w * .78, T + h * .5]], cr, { w: 4 }); }
  if (dmg === 2) { c.line([[L + w * .5, T + h * .62], [L + w * .3, T + h * .74], [L + w * .34, B - 4]], cr2(col), { w: 5 }); c.line([[L + 5, T + h * .5], [L + w * .22, T + h * .46]], cr2(col), { w: 4 }); }
}];
const cr2 = col => mix(col, '#2a1026', .72);
const crumb = (r, tone = 'dry') => [r * 2 + 16, r * 2 + 16, r + 8, r + 8, c => c.fill([[8, r + 6], [r, 8], [r * 2 + 4, r], [r * 2, r * 2 + 6], [r - 2, r * 2 + 4]], C[tone], { w: 5, lineW: 3 })];
const make = (d, k, st, seed, o) => sprite(d[0], d[1], d[2], d[3], c => d[4](c, o), k, st, seed);

const PAUSE = [92, 92, 46, 46, c => { c.fill(oval(46, 46, 34), C.sun, {}); c.line([[37, 32], [37, 60]], C.ink, { w: 9 }); c.line([[55, 32], [55, 60]], C.ink, { w: 9 }); }];
const crayonStick = (col, seed) => [70, 230, 35, 220, c => { c.fill([[28, 10], [42, 10], [52, 46], [18, 46]], col, { w: 5, angle: 1.3 }); c.fill(rect(13, 46, 44, 172), col, { w: 7, angle: 1.45 }); const d = mix(col, '#2a1836', .5); for (const y of [64, 76, 196, 206]) c.line([[14, y], [56, y]], d, { w: 3.4 }); c.line(curve([[24, 136], [30, 122], [36, 150], [44, 130]]), d, { w: 3.4 }); }];
/* 1600x1000 gameplay sample. gx.. let callers crop. */
function beachScene(k, style, o = {}) {
  const W = o.w ?? 1600, H = 1000, c = new Crayon(W, H, k, style, 3), night = style === 'night'; c.paper();
  const bgS = { ...c.s, border: 0, under: style === 'loose' ? () => null : style === 'night' ? c.s.under : x => mix(x, '#fffdf6', .62) }, keep = c.s; c.s = bgS;
  const soft = style === 'loose' ? .52 : .58, far = x => night ? mix(x, '#262347', .35) : style === 'loose' ? x : mix(x, '#ffffff', .16), bg = (p, col, a = {}) => c.fill(p, far(col), { line: false, w: 17, passes: style === 'loose' ? 1 : 2, pressure: soft, over: 7, soft: style === 'loose' ? .4 : .75, vary: .16, ...a });
  const st = (d, x, y, rot = 0, sc = 1, seed = 1, op) => { c.s = keep; c.stamp(make(d, k, style, seed, op), x, y, rot, sc); c.s = bgS; };
  const flat = (d, x, y, rot = 0, sc = 1) => { const sp = make(d, k, { ...bgS, ...(style === 'waxy' && { line: x => mix(x, '#2a1836', .3), lineW: .8, pressure: .72 }) }, 5); c.stamp(sp, x, y, rot, sc); };
  bg(rect(-10, -10, W + 20, 450), night ? '#4b5bb0' : C.sky, { angle: -.12 });
  if (night) { for (let i = 0; i < 26; i++) { const r = rng(i + 90); r(); c.dot(r() * W, r() * 380, 2 + r() * 3, '#fff3b8'); } c.fill(oval(W - 230, 150, 62), '#ffe9a8', { line: false, pressure: .9 }); }
  else { c.fill(oval(W - 230, 150, 66), C.sun, { line: false, pressure: .92, w: 9 }); for (let i = 0; i < 14; i++) { const a = i / 14 * Math.PI * 2; c.line([[W - 230 + Math.cos(a) * 86, 150 + Math.sin(a) * 86], [W - 230 + Math.cos(a) * (i % 2 ? 112 : 126), 150 + Math.sin(a) * (i % 2 ? 112 : 126)]], C.sun, { w: 10 }); } }
  for (const [x, y, s] of [[560, 150, 1], [960, 90, .7]]) if (x < W) c.fill(curve([[x - 110 * s, y + 34 * s], [x - 100 * s, y - 6 * s], [x - 52 * s, y - 14 * s], [x - 20 * s, y - 52 * s], [x + 36 * s, y - 38 * s], [x + 58 * s, y - 8 * s], [x + 104 * s, y - 2 * s], [x + 110 * s, y + 34 * s]], true), night ? '#7f86cc' : '#ffffff', { line: false, under: night ? undefined : '#ffffff', pressure: 1, angle: .1 }).line(curve([[x - 104 * s, y + 36 * s], [x, y + 38 * s], [x + 104 * s, y + 35 * s]]), night ? '#b9c0f5' : '#8bbcd6', { w: 6, pressure: .75 });
  bg(rect(-10, 430, W + 20, 200), C.sea, { angle: .03, pressure: soft + .1 }); bg(rect(-10, 430, W + 20, 46), C.deep, { angle: 0, pressure: .5, under: null });
  for (let i = 0; i < 16; i++) { const r = rng(i + 400); r(); const x = r() * W, y = 484 + r() * 80; c.line(curve([[x, y], [x + 16, y - 7], [x + 32, y], [x + 48, y - 7], [x + 64, y]]), night ? '#a5d9f0' : '#ffffff', { w: 4, pressure: .8 }); }
  if (!o.bare) flat(S.boat, 700, 478, 0, .8); flat(S.gull, 420, 240, 0, .8); flat(S.gull, 330, 290, .1, .5);
  const shore = []; for (let x = -10; x <= W + 50; x += 40) shore.push([x, 600 + Math.sin(x / 130) * 14]);
  bg([...shore, [W + 10, H + 10], [-10, H + 10]], night ? '#d98f86' : style === 'waxy' ? '#fae3ab' : C.sand, { angle: -.25, pressure: soft + .06 }); c.line(shore.map(([x, y]) => [x, y - 3]), night ? '#d6ecff' : '#ffffff', { w: 15, pressure: .95 });
  const dune = []; for (let x = -10; x <= W + 50; x += 40) dune.push([x, 836 + Math.sin(x / 210) * 4]);
  bg([...dune, [W + 10, H + 10], [-10, H + 10]], night ? '#e0a050' : '#e9b659', { angle: -.12, pressure: .72 }); c.line(dune, night ? '#ffe0a0' : '#b9803a', { w: 6, pressure: .85 });
  for (let i = 0; i < 60; i++) { const r = rng(i + 700); r(); c.dot(r() * W, 860 + r() * 130, 2 + r() * 2.5, '#a8702f', { pressure: .8 }); }
  if (o.bare) return c;
  flat(S.palm, 130, 846, -.03, 1.2); flat(S.umbrella, 690, 760, -.12, .8);
  st(S.bucket, 470, 850, -.06, .95); st(S.spade, 548, 862, .16, .8);
  // slingshot, pulled back
  st(S.slingBack, 280, 846, 0, 1); 
  // trail and shell in flight
  for (let i = 0; i < 13; i++) { const t = i / 14, x = 330 + t * 560, y = 610 - Math.sin(t * 2.35) * 300 + t * 40; c.dot(x, y, 5 + (i % 2) * 3, night ? '#ffffff' : '#ffffff', { pressure: 1.3 }); if (!night) c.line(oval(x, y, 6 + (i % 2) * 3), '#6d8fa5', { w: 2.4, wob: .4 }); }
  st(S.scallop, 902, 446, .5, 1.05); st(S.whelk, 62, 906, 0, .8); st(S.balloon, 160, 906, 0, .72); st(S.scallop, 278, 636, -.15, .95); c.line(curve([[240, 654], [262, 672], [294, 674], [322, 648]]), '#ff6f61', { w: 9 });
  // castle
  const g = 838;
  st(block(104, 88, 'stone'), 1000, g, 0, 1, 2); st(block(104, 88, 'stone', 1), 1384, g, 0, 1, 3); st(block(104, 88, 'dry'), 1000, g - 88, 0, 1, 4); st(block(104, 88, 'dry'), 1384, g - 88, 0, 1, 5);
  st(block(150, 104, 'stone', 0, 'arch'), 1192, g, 0, 1, 6);
  st(block(500, 34, 'wood'), 1192, g - 176, 0, 1, 7); st(S.crab, 1192, g - 103, 0, .66, 4, { oh: 1 });
  st(block(108, 76, 'dry', 0, 'turret'), 1000, g - 210, 0, 1, 8); st(block(108, 76, 'dry', 0, 'turret'), 1384, g - 210, 0, 1, 9);
  st(block(120, 96, 'glass', 0), 1192, g - 210, 0, 1, 10); st(block(96, 104, 'dry', 0, 'cone'), 1192, g - 306, 0, 1, 11); st(S.flag, 1192, g - 398, 0, .9);
  st(S.crab, 1093, g - 206, 0, .56, 4, { oh: 1 }); st(S.bucketCrab, 1510, g + 4, 0, .85, 5);
  // HUD
  if (o.hud !== false) { c.s = keep; c.stamp(make(PAUSE, k, style, 9), 62, 62); for (let i = 0; i < 3; i++) c.stamp(make(S.star, k, style, 9 + i), 150 + i * 76, 62, i * .1 - .1, .72);  }
  return c;
}
/* Sprite sheet helper: list of [spriteDef, x, y, rot, scale, opts] on plain paper or a colour. */
function sheet(w, h, k, style, items, ground) { const c = new Crayon(w, h, k, style, 8); if (ground) { c.paper(); if (ground !== true) c.fill(rect(-10, -10, w + 20, h + 20), ground, { line: false, w: 17, under: mix(ground, '#fffdf6', .6), soft: .75, pressure: .58, vary: .16 }); } for (const [d, x, y, rot = 0, sc = 1, op, seed = 1] of items) c.stamp(make(d, k * Math.max(1, sc), style, seed, op), x, y, rot, sc); return c; }
const crop = (src, x, y, w, h) => { const k = src.k, c = document.createElement('canvas'); c.width = w * k; c.height = h * k; c.getContext('2d').drawImage(src.c, -x * k, -y * k); return c; };
/* n redraws of one sprite side by side, for the line-boil test */
const boil = (d, k, style, n = 3) => { const w = d[0] + 24, c = new Crayon(w * n, d[1] + 24, k, style); for (let i = 0; i < n; i++) c.stamp(make(d, k, style, i + 1), w * i + d[2] + 10, d[3] + 10); return c; };
