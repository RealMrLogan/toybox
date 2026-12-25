// Everything that leaps up: ink outside, colour inside. 256 px squares, the thing about 200 px across.
const INK = '#15131a', S = 256, M = S / 2
function thing(outside, inside) { return { outside, inside } }
const body = (sx = 1, sy = 1, n = 14, w = .02) => smooth(ring(M, M, 92 * sx, 92 * sy, n, w), 5)
function outline(g, pts, w = 9, o = {}) { // two or three strokes round, never a perfect loop
  const n = pts.length, k = Math.floor(rnd(n)), turn = [...pts.slice(k), ...pts.slice(0, k)]
  const pick = (a, b) => { const o = []; for (let t = a; t <= b; t += .06) o.push(turn[Math.floor(t * n) % n]); return o }
  stroke(g, pick(0, .56), w, { dry: .3, shape: 'taper', ...o }); stroke(g, pick(.5, 1.04), w * .85, { dry: .45, shape: 'taper', ...o })
}
function shade(g, pts, color, side = 1) { g.save(); poly(g, pts); g.clip(); wash(g, ring(M + 40 * side, M + 46, 78, 70, 12, .1), color, { a: .34, rim: 0 }); g.restore() }
/** Solid paper body so that the picture doesn't show through, with a hint of its colour. */
function skin(g, pts, tint, amount = .3) { g.fillStyle = '#fffaf0'; poly(g, pts); g.fill(); g.save(); poly(g, pts); g.clip(); wash(g, ring(M + 22, M + 30, 80, 76, 12, .12), tint, { a: amount, rim: 0 }); g.restore(); shade(g, pts, '#4a4658') }
function flesh(g, pts, rind, meat, core) {
  g.fillStyle = rind; poly(g, pts); g.fill(); wash(g, pts, rind, { a: .5, amount: .06, rim: .6 })
  const inner = pts.map(p => [lerp(M, p[0], .88), lerp(M, p[1], .88)]); g.fillStyle = meat; poly(g, inner); g.fill()
  g.save(); poly(g, inner); g.clip(); wash(g, ring(M + 30, M + 34, 62, 60, 12, .15), mix(meat, rind, .4), { a: .28, rim: 0 })
  wash(g, ring(M - 34, M - 38, 30, 26, 10, .15), '#ffffff', { a: .4, rim: 0 }); if (core) core(g); g.restore()
}
function seeds(g, n, r0, r1, rx, ry, color = '#2a1a1a', turn = .3) { for (let i = 0; i < n; i++) { const t = i / n * TAU + turn, r = rnd(r0, r1); g.fillStyle = color; g.beginPath(); g.ellipse(M + Math.cos(t) * r, M + Math.sin(t) * r, rx, ry, t, 0, TAU); g.fill() } }
const stem = (g, x = M, y = 40, h = 26) => stroke(g, [[x, y + 14], [x + 3, y - h * .3], [x + 12, y - h]], 9, { dry: .1, shape: 'flat' })
function leafAt(g, x, y, l, t, w = 20, c = INK) { stroke(g, [[x, y], [x + Math.cos(t - .2) * l * .5, y + Math.sin(t - .2) * l * .5], [x + Math.cos(t) * l, y + Math.sin(t) * l]], w, { color: c, dry: .35, shape: 'leaf' }) }
function heart(sx = 1, sy = 1) { return smooth([[M, 58], [M + 40, 42], [M + 84 * sx, 74], [M + 88 * sx, 130], [M + 56 * sx, 196 * sy], [M + 20, 214 * sy], [M, 208 * sy], [M - 20, 214 * sy], [M - 56 * sx, 196 * sy], [M - 88 * sx, 130], [M - 84 * sx, 74], [M - 40, 42]], 5) }
const pearShape = () => smooth([[M, 30], [M + 32, 44], [M + 42, 92], [M + 74, 138], [M + 72, 194], [M + 32, 226], [M, 229], [M - 32, 226], [M - 72, 194], [M - 74, 138], [M - 42, 92], [M - 32, 44]], 5)
const pumpkinShape = () => smooth(ring(M, M + 14, 106, 82, 16, .015), 5)
const starShape = (r = 104, k = .52) => { const p = []; for (let i = 0; i < 10; i++) { const t = i / 10 * TAU - Math.PI / 2, q = i % 2 ? r * k : r; p.push([M + Math.cos(t) * q, M + 6 + Math.sin(t) * q]) } return smooth(p, 4) }
const nutShape = () => smooth([[M, 34], [M + 30, 62], [M + 80, 96], [M + 92, 150], [M + 62, 196], [M, 208], [M - 62, 196], [M - 92, 150], [M - 80, 96], [M - 30, 62]], 5)
const dragonShape = () => smooth(ring(M, M + 6, 80, 96, 14, .02), 5)
const figShape = () => smooth([[M, 28], [M + 16, 52], [M + 46, 88], [M + 84, 140], [M + 72, 200], [M + 30, 224], [M - 30, 224], [M - 72, 200], [M - 84, 140], [M - 46, 88], [M - 16, 52]], 5)
const THINGS = {
  apple: thing(g => { const p = heart(); skin(g, p, '#d8362f', .5); outline(g, p, 11); stem(g, M, 52, 34); leafAt(g, M + 10, 34, 54, -.35, 22) },
    g => { const p = heart(); flesh(g, p, '#d42f2a', '#fff0c4', g => { stroke(g, [[M, 62], [M - 3, 120], [M, 200]], 4, { color: '#c58a3a', a: .6 }); wash(g, ring(M, 128, 26, 36), '#f0cf7e', { a: .6 }); for (const s of [-1, 1]) leafAt(g, M + 10 * s, 112, 32, Math.PI / 2 - .12 * s, 13, '#4a2618') }) }),
  orange: thing(g => { const p = body(); skin(g, p, '#f58a1f', .55); outline(g, p, 11); for (let i = 0; i < 16; i++) { const t = rnd(TAU), r = rnd(20, 72); g.fillStyle = rgba(INK, .5); g.beginPath(); g.arc(M + Math.cos(t) * r, M + Math.sin(t) * r, rnd(1.5, 3), 0, TAU); g.fill() } leafAt(g, M, 42, 50, -.5, 20); leafAt(g, M, 42, 34, -2.5, 16) },
    g => { const p = body(); flesh(g, p, '#f58a1f', '#ffe3a8', g => { for (let i = 0; i < 9; i++) { const t = i / 9 * TAU, a = [Math.cos(t), Math.sin(t)], b = t + TAU / 18; const q = [[M + Math.cos(b) * 10, M + Math.sin(b) * 10], [M + Math.cos(t + .09) * 70, M + Math.sin(t + .09) * 70], [M + Math.cos(b) * 78, M + Math.sin(b) * 78], [M + Math.cos(t + TAU / 9 - .09) * 70, M + Math.sin(t + TAU / 9 - .09) * 70]]; g.fillStyle = '#ff9a26'; poly(g, q); g.fill(); wash(g, q, '#f27512', { a: .5, amount: .08 }) } }) }),
  pear: thing(g => { const p = pearShape(); skin(g, p, '#b4c43a', .6); outline(g, p, 11); stem(g, M, 32, 24) },
    g => { const p = pearShape(); flesh(g, p, '#9db52c', '#fbf6cf', g => { wash(g, ring(M, 166, 24, 32), '#e9dc8a', { a: .7 }); for (const s of [-1, 1]) leafAt(g, M + 8 * s, 154, 28, Math.PI / 2 - .1 * s, 12, '#4a2618') }) }),
  melon: thing(g => { const p = smooth(ring(M, M, 112, 100, 16, .01), 5); skin(g, p, '#2f8f4e', .55); g.save(); poly(g, p); g.clip(); for (let i = -3; i <= 3; i++) stroke(g, [[M + i * 14, 22], [M + i * 38 + rnd(-6, 6), 80], [M + i * 44 + rnd(-6, 6), 140], [M + i * 14, 236]], 13, { dry: .5, shape: 'flat', wob: .5 }); g.restore(); outline(g, p, 12) },
    g => { const p = smooth(ring(M, M, 112, 100, 16, .01), 5); flesh(g, p, '#2f8f4e', '#fdf3d2', g => { const q = p.map(z => [lerp(M, z[0], .78), lerp(M, z[1], .78)]); g.fillStyle = '#ef3e4a'; poly(g, q); g.fill(); wash(g, q, '#e02840', { a: .5, amount: .1 }); seeds(g, 10, 40, 62, 8, 4.5); seeds(g, 5, 16, 30, 7, 4, '#2a1a1a', 1) }) }),
  plum: thing(g => { const p = body(.86, .86); skin(g, p, '#7b3fa0', .7); outline(g, p, 11); stroke(g, [[M, 52], [M - 22, 110], [M - 6, 190]], 8, { dry: .6 }); stem(g, M, 54, 26) },
    g => { const p = body(.86, .86); flesh(g, p, '#6b2f94', '#f3a13c', g => { g.fillStyle = '#7a3c1c'; poly(g, smooth(ring(M, M, 24, 32), 4)); g.fill(); stroke(g, [[M - 6, 102], [M - 10, 128], [M - 4, 152]], 5, { color: '#c98a4a' }) }) }),
  kiwi: thing(g => { const p = body(1, .84); skin(g, p, '#8a6a3a', .8); outline(g, p, 10, { dry: .5 }); for (let i = 0; i < 60; i++) { const t = rnd(TAU), r = Math.sqrt(R()) * 84, x = M + Math.cos(t) * r, y = M + Math.sin(t) * r * .82; stroke(g, [[x, y], [x + 4, y + 9]], 2.6, { a: .6 }) } },
    g => { const p = body(1, .84); flesh(g, p, '#8a6a3a', '#7cc230', g => { wash(g, ring(M, M, 30, 24), '#fbfbd8', { a: 1.3 }); for (let i = 0; i < 22; i++) { const t = i / 22 * TAU; stroke(g, [[M + Math.cos(t) * 26, M + Math.sin(t) * 22], [M + Math.cos(t) * 76, M + Math.sin(t) * 62]], 4, { color: '#c8e87a', a: .5 }) } seeds(g, 20, 34, 46, 6, 3) }) }),
  bamboo: thing(g => { const p = [[M - 26, 14], [M + 26, 14], [M + 24, 242], [M - 24, 242]]; skin(g, p, '#5fae4a', .8); for (const s of [-1, 1]) stroke(g, [[M + 25 * s, 12], [M + 22 * s, 90], [M + 24 * s, 170], [M + 24 * s, 244]], 9, { shape: 'flat', dry: .4 }); for (const y of [14, 88, 166, 242]) { stroke(g, [[M - 33, y - 3], [M, y + 5], [M + 33, y - 3]], 10, { shape: 'flat', dry: .2 }) } leafAt(g, M + 24, 86, 74, -.7, 18); leafAt(g, M + 24, 88, 60, -.1, 15); leafAt(g, M - 24, 164, 66, -2.5, 17) },
    g => { const p = [[M - 26, 14], [M + 26, 14], [M + 24, 242], [M - 24, 242]]; g.fillStyle = '#6dbb4c'; poly(g, p); g.fill(); wash(g, p, '#4d9c3a', { a: .5, amount: .04 }); g.fillStyle = '#e8f3b8'; poly(g, [[M - 15, 18], [M + 15, 18], [M + 14, 240], [M - 14, 240]]); g.fill(); for (const y of [14, 88, 166, 242]) stroke(g, [[M - 32, y - 3], [M, y + 5], [M + 32, y - 3]], 10, { color: '#2f7a34', shape: 'flat' }) }),
  peach: thing(g => { const p = heart(.98, 1.02); skin(g, p, '#ff8f86', .6); outline(g, p, 11); stroke(g, [[M, 58], [M + 26, 120], [M + 8, 196]], 9, { dry: .5 }); leafAt(g, M, 50, 62, -.3, 24); leafAt(g, M, 50, 50, -2.7, 20) },
    g => { const p = heart(.98, 1.02); flesh(g, p, '#ff7d78', '#ffd27a', g => { wash(g, ring(M, 134, 44, 48), '#ef4b4b', { a: .6 }); g.fillStyle = '#8a3a22'; poly(g, smooth(ring(M, 134, 24, 32), 4)); g.fill(); for (let i = 0; i < 4; i++) stroke(g, [[M - 12 + i * 8, 112], [M - 14 + i * 9, 134], [M - 10 + i * 7, 156]], 3, { color: '#d08050' }) }) }),
  fig: thing(g => { const p = figShape(); skin(g, p, '#5a3a86', .8); g.save(); poly(g, p); g.clip(); for (const s of [-2, -1, 0, 1, 2]) stroke(g, [[M, 34], [M + s * 26, 110], [M + s * 32, 220]], 8, { dry: .6 }); g.restore(); outline(g, p, 11) },
    g => { const p = figShape(); flesh(g, p, '#52327c', '#f7e3c0', g => { const q = smooth(ring(M, 154, 50, 56, 12, .05), 4); g.fillStyle = '#e0425e'; poly(g, q); g.fill(); wash(g, q, '#c22a52', { a: .6 }); for (let i = 0; i < 46; i++) { const t = rnd(TAU), r = Math.sqrt(R()) * 44; g.fillStyle = '#ffe6a0'; g.beginPath(); g.ellipse(M + Math.cos(t) * r, 154 + Math.sin(t) * r * 1.1, 3.6, 2.4, t, 0, TAU); g.fill() } }) }),
  pumpkin: thing(g => { const p = pumpkinShape(); skin(g, p, '#f0801a', .65); g.save(); poly(g, p); g.clip(); for (const s of [-62, -30, 0, 30, 62]) stroke(g, [[M + s * .3, 60], [M + s * 1.15, 140], [M + s * .4, 228]], 9, { dry: .4 }); g.restore(); outline(g, p, 13); stroke(g, [[M, 66], [M + 2, 42], [M + 20, 24]], 19, { dry: .2, shape: 'flat' }); stroke(g, [[M + 8, 50], [M + 50, 28], [M + 76, 46], [M + 66, 62]], 6) },
    g => { const p = pumpkinShape(); flesh(g, p, '#e8701a', '#ffb347', g => { const q = smooth(ring(M, M + 16, 62, 46, 14, .05), 4); g.fillStyle = '#f28a1c'; poly(g, q); g.fill(); wash(g, q, '#d9600c', { a: .5 }); for (let i = 0; i < 14; i++) { const t = i / 14 * TAU; g.fillStyle = '#fff3cf'; g.beginPath(); g.ellipse(M + Math.cos(t) * 42, M + 16 + Math.sin(t) * 29, 9, 5, t, 0, TAU); g.fill() } }) }),
  chestnut: thing(g => { const p = nutShape(); skin(g, p, '#8a4a24', .95); g.save(); poly(g, p); g.clip(); for (let i = -3; i <= 3; i++) stroke(g, [[M, 40], [M + i * 24, 100], [M + i * 28, 170]], 7, { dry: .55 }); g.restore(); outline(g, p, 13); stroke(g, [[M - 78, 176], [M, 192], [M + 78, 176]], 8, { dry: .5 }) },
    g => { const p = nutShape(); flesh(g, p, '#7a3c1c', '#ffe9a6', g => { wash(g, ring(M, M + 10, 50, 40), '#ffd263', { a: .7 }); stroke(g, [[M - 30, 104], [M, 132], [M + 6, 180]], 5, { color: '#d9a43e' }) }) }),
  pomegranate: thing(g => { const p = smooth(ring(M, M + 10, 92, 90, 12, .02), 5); skin(g, p, '#c8283c', .75); outline(g, p, 12); for (const s of [-1, 0, 1]) stroke(g, [[M + s * 10, 48], [M + s * 18, 32], [M + s * 26, 14]], 14, { shape: 'out', dry: .2 }); stroke(g, [[M - 50, 90], [M - 62, 130], [M - 48, 174]], 9, { dry: .7 }) },
    g => { const p = smooth(ring(M, M + 10, 92, 90, 12, .02), 5); flesh(g, p, '#b8203a', '#fdeab8', g => { for (let k = 0; k < 6; k++) { const t = k / 6 * TAU + .3; for (let i = 0; i < 9; i++) { const a = t + rnd(-.34, .34), r = rnd(22, 68); g.fillStyle = mix('#e01f3d', '#ff6a70', R()); g.beginPath(); g.ellipse(M + Math.cos(a) * r, M + 10 + Math.sin(a) * r, 9, 7, a, 0, TAU); g.fill(); g.fillStyle = 'rgba(255,255,255,.7)'; g.beginPath(); g.arc(M + Math.cos(a) * r - 2, M + 8 + Math.sin(a) * r, 2, 0, TAU); g.fill() } } }) }),
  dragonfruit: thing(g => { const p = dragonShape(); skin(g, p, '#ea3d8c', .75); outline(g, p, 11); for (const [x, y, t] of [[M - 70, 100, -2.4], [M + 70, 100, -.7], [M - 40, 60, -2.1], [M + 40, 60, -1], [M, 44, -1.5], [M - 74, 156, -2.7], [M + 74, 156, -.4], [M - 20, 110, -1.9], [M + 24, 130, -1.2], [M - 24, 172, -1.9], [M + 30, 186, -1.1]]) leafAt(g, x, y, 42, t, 17) },
    g => { const p = dragonShape(); flesh(g, p, '#e22f86', '#ffffff', g => { for (let i = 0; i < 90; i++) { const t = rnd(TAU), r = Math.sqrt(R()) * 74; g.fillStyle = '#1c1420'; g.beginPath(); g.ellipse(M + Math.cos(t) * r * .9, M + 6 + Math.sin(t) * r * 1.08, 3, 2, t, 0, TAU); g.fill() } }) }),
  starfruit: thing(g => { const p = starShape(); skin(g, p, '#f2c51f', .75); outline(g, p, 11); for (let i = 0; i < 5; i++) { const t = i / 5 * TAU - Math.PI / 2; stroke(g, [[M, M + 6], [M + Math.cos(t) * 50, M + 6 + Math.sin(t) * 50], [M + Math.cos(t) * 88, M + 6 + Math.sin(t) * 88]], 7, { dry: .55 }) } },
    g => { const p = starShape(); flesh(g, p, '#e8b012', '#ffe867', g => { for (let i = 0; i < 5; i++) { const t = i / 5 * TAU - Math.PI / 2; wash(g, ring(M + Math.cos(t) * 44, M + 6 + Math.sin(t) * 44, 20, 10, 10, .05, t), '#fff8bd', { a: 1 }); leafAt(g, M + Math.cos(t) * 22, M + 6 + Math.sin(t) * 22, 24, t, 9, '#7a4a12') } }) }),
  peapod: thing(g => { const p = smooth([[14, M + 10], [50, M - 26], [M, M - 38], [206, M - 26], [244, M - 6], [214, M + 26], [M, M + 36], [50, M + 28]], 5); skin(g, p, '#58b848', .85); outline(g, p, 11); for (let i = 0; i < 5; i++) { const x = 58 + i * 35; stroke(g, [[x - 13, M + 12], [x, M - 16], [x + 14, M + 10]], 6, { dry: .4 }) } stroke(g, [[20, M + 6], [8, M - 8], [6, M - 24]], 8) },
    g => { const p = smooth([[14, M + 10], [50, M - 26], [M, M - 38], [206, M - 26], [244, M - 6], [214, M + 26], [M, M + 36], [50, M + 28]], 5); g.fillStyle = '#58b848'; poly(g, p); g.fill(); wash(g, p, '#3f9a38', { a: .5, amount: .05 }); g.fillStyle = '#c9ec8a'; poly(g, p.map(q => [lerp(M, q[0], .88), lerp(M, q[1], .66)])); g.fill() }),
  pea: thing(g => { const p = body(.9, .9); skin(g, p, '#58b848', 1.1); outline(g, p, 16); stroke(g, [[M - 40, M - 34], [M - 14, M - 52], [M + 14, M - 54]], 12, { color: '#ffffff', a: .9 }) },
    g => { const p = body(.9, .9); flesh(g, p, '#4aa63c', '#b8e86a', g => wash(g, ring(M, M, 40, 40), '#e2fba2', { a: .8 })) }),
  lantern: thing(g => { const p = smooth(ring(M, M + 4, 84, 78, 16, .01), 5); g.fillStyle = '#ffd34a'; poly(g, p); g.fill(); g.save(); poly(g, p); g.clip(); wash(g, ring(M, M + 4, 50, 48), '#fffbd2', { a: 1.4, rim: 0 }); wash(g, ring(M, 200, 90, 40), '#f7931e', { a: .8, rim: 0 }); for (const y of [-46, -16, 16, 46]) stroke(g, [[40, M + y - 4], [M, M + y + 8], [216, M + y - 4]], 5, { dry: .4, shape: 'flat' }); g.restore(); outline(g, p, 11); for (const y of [46, 214]) stroke(g, [[M - 38, y], [M, y + 2], [M + 38, y]], 17, { shape: 'flat', dry: .1 }); stroke(g, [[M, 38], [M + 2, 22], [M, 6]], 6); stroke(g, [[M, 222], [M - 3, 238], [M + 2, 254]], 10, { color: '#d63a2a', shape: 'flat' }) },
    g => { const p = smooth(ring(M, M + 4, 84, 78, 16, .01), 5); g.fillStyle = '#fff3a8'; poly(g, p); g.fill(); wash(g, p, '#ffc72e', { a: .8, amount: .06 }); for (let i = 0; i < 9; i++) { const x = M + gauss() * 60, y = M + gauss() * 56; g.fillStyle = 'rgba(255,255,255,.9)'; g.beginPath(); g.arc(x, y, 6, 0, TAU); g.fill() } }),
}
/** A blot, for all the frames it wobbles through. mood: calm, burst. */
function blot(g, k = 1, eyes = true, light = true) {
  const n = 18, p = []; for (let i = 0; i < n; i++) { const t = i / n * TAU, b = i % 2 ? 72 : rnd(86, 108); p.push([M + Math.cos(t) * b * k, M + Math.sin(t) * b * k]) }
  const q = smooth(p, 3)
  if (light) { g.save(); g.shadowColor = 'rgba(255,250,236,1)'; g.shadowBlur = 14; g.fillStyle = '#fffaf0'; for (let i = 0; i < 3; i++) { poly(g, q); g.fill() } g.restore() }
  g.fillStyle = '#0d0b12'; poly(g, q); g.fill()
  for (let i = 0; i < 7; i++) { const t = rnd(TAU); g.beginPath(); g.arc(M + Math.cos(t) * 112 * k, M + Math.sin(t) * 112 * k, rnd(3, 7), 0, TAU); g.fill() }
  stroke(g, [[M - 52, M - 34], [M - 28, M - 58], [M + 4, M - 64]], 9, { color: '#5b5870', dry: .5 })
  if (eyes) blotFace(g)
}
function blotFace(g) {
  for (const s of [-1, 1]) {
    g.fillStyle = '#fffaf0'; g.beginPath(); g.ellipse(M + s * 28, M - 2, 20, 22, 0, 0, TAU); g.fill()
    g.fillStyle = '#d6301f'; g.beginPath(); g.arc(M + s * 24, M + 3, 9, 0, TAU); g.fill()
    g.fillStyle = '#0d0b12'; g.beginPath(); g.arc(M + s * 24, M + 3, 4.5, 0, TAU); g.fill()
    stroke(g, [[M + s * 54, M - 34], [M + s * 30, M - 24], [M + s * 8, M - 10]], 15, { color: '#0d0b12', shape: 'flat', dry: 0 })
  }
  stroke(g, [[M - 24, M + 42], [M - 8, M + 34], [M + 8, M + 42], [M + 24, M + 34]], 7, { color: '#fffaf0', shape: 'flat', dry: 0 })
}
/** A soft edge of bare paper round a thing, so its ink stands out on any picture. */
function halo(draw) {
  const a = sheet(S, S), g = sheet(S, S); draw(a)
  g.filter = 'blur(3px)'; for (const [x, y] of [[-4, 0], [4, 0], [0, -4], [0, 4], [-3, -3], [3, 3], [-3, 3], [3, -3]]) g.drawImage(a.canvas, x, y)
  g.filter = 'none'; g.globalCompositeOperation = 'source-in'; g.fillStyle = '#fffaf0'; g.fillRect(0, 0, S, S)
  g.globalCompositeOperation = 'source-over'; g.drawImage(a.canvas, 0, 0); return g.canvas
}
