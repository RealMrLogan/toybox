// Brush, wash and paper. Everything is drawn twice: ink on one sheet, colour on another.
const TAU = Math.PI * 2
function rng(seed) { let a = seed >>> 0; return () => { a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296 } }
let R = rng(1)
const rnd = (a = 1, b) => b === undefined ? R() * a : a + R() * (b - a)
const gauss = () => (R() + R() + R() - 1.5) / 1.5
const lerp = (a, b, t) => a + (b - a) * t
const clamp = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x))
function noise1(seed) { const r = rng(seed), v = Array.from({ length: 257 }, r); return x => { const i = Math.floor(x), f = x - i, u = f * f * (3 - 2 * f); return lerp(v[((i % 256) + 256) % 256], v[(((i + 1) % 256) + 256) % 256], u) } }
function hex(c) { const n = parseInt(c.slice(1), 16); return [n >> 16, n >> 8 & 255, n & 255] }
const rgba = (c, a) => { const [r, g, b] = hex(c); return `rgba(${r},${g},${b},${a})` }
function mix(a, b, t) { const x = hex(a), y = hex(b); return '#' + x.map((v, i) => Math.round(lerp(v, y[i], t)).toString(16).padStart(2, '0')).join('') }
function sheet(w, h) { const c = document.createElement('canvas'); c.width = w; c.height = h; return c.getContext('2d') }

/** A smooth line through points, sampled every `step` px: [x, y, how far along 0..1, nx, ny]. */
function along(pts, step = 2) {
  if (pts.length === 2) pts = [pts[0], [(pts[0][0] + pts[1][0]) / 2, (pts[0][1] + pts[1][1]) / 2], pts[1]]
  const out = [], P = i => pts[clamp(i, 0, pts.length - 1)]
  for (let i = 0; i < pts.length - 1; i++) {
    const [a, b, c, d] = [P(i - 1), P(i), P(i + 1), P(i + 2)], n = Math.max(2, Math.ceil(Math.hypot(c[0] - b[0], c[1] - b[1]) / step))
    for (let k = 0; k < n; k++) { const t = k / n, f = j => .5 * (2 * b[j] + (c[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * t * t + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * t * t * t); out.push([f(0), f(1)]) }
  }
  out.push(pts[pts.length - 1].slice(0, 2))
  return out.map((p, i) => { const q = out[Math.min(i + 1, out.length - 1)], o = out[Math.max(i - 1, 0)], dx = q[0] - o[0], dy = q[1] - o[1], l = Math.hypot(dx, dy) || 1; return [p[0], p[1], i / (out.length - 1), -dy / l, dx / l] })
}
const press = { taper: t => Math.pow(Math.sin(Math.PI * clamp(t * .94 + .04)), .6), out: t => Math.pow(1 - t, .6) * clamp(t * 12 + .35), in: t => Math.pow(t, .6), flat: t => clamp(t * 14 + .4) * clamp((1 - t) * 14 + .4), leaf: t => Math.sin(Math.PI * Math.pow(t, .7)) }

/** One stroke. dry: 0 wet to 1 scratchy. */
function stroke(g, pts, w, { color = '#15131a', a = .92, dry = .25, shape = 'taper', wob = .12 } = {}) {
  const line = along(pts, Math.max(1.2, w / 9)), f = press[shape] || shape, n = noise1(rnd(1e9)), n2 = noise1(rnd(1e9))
  const half = line.map((p, i) => w / 2 * f(p[2]) * (1 + wob * (n(i * .13) - .5) * 2))
  g.save(); g.fillStyle = rgba(color, a * (1 - dry * .55))
  g.beginPath()
  line.forEach((p, i) => { const h = half[i] * (1 - dry * .22) + (n2(i * .5) - .5) * w * .05; g[i ? 'lineTo' : 'moveTo'](p[0] + p[3] * h, p[1] + p[4] * h) })
  for (let i = line.length - 1; i >= 0; i--) { const p = line[i], h = half[i] * (1 - dry * .22) + (n(i * .5 + 90) - .5) * w * .05; g.lineTo(p[0] - p[3] * h, p[1] - p[4] * h) }
  g.closePath(); g.fill()
  // Bristles: darker streaks, and gaps where the brush runs dry.
  const count = Math.max(2, Math.min(26, Math.round(w / 1.6)))
  g.lineCap = 'round'
  if (w > 3) for (let b = 0; b < count; b++) {
    const o = (b + .5) / count * 2 - 1 + gauss() * .06, m = noise1(rnd(1e9)), ink = rnd(.55, 1.15)
    g.lineWidth = w / count * rnd(.7, 1.5); g.strokeStyle = rgba(color, a * .5)
    let on = false
    g.beginPath()
    for (let i = 0; i < line.length; i += 2) {
      const p = line[i], wet = ink - dry * p[2] * 1.15 - m(i * .09) * (.25 + dry * .8)
      if (wet > 0) { const x = p[0] + p[3] * half[i] * o, y = p[1] + p[4] * half[i] * o; on ? g.lineTo(x, y) : g.moveTo(x, y); on = true } else on = false
    }
    g.stroke()
  }
  if (dry > .35 && w > 6) { // scratch paper back through
    g.globalCompositeOperation = 'destination-out'
    for (let b = 0; b < count * dry * 1.1; b++) {
      const o = rnd(-1, 1), m = noise1(rnd(1e9)); let on = false
      g.lineWidth = w / count * rnd(.3, .9); g.strokeStyle = `rgba(0,0,0,${rnd(.4, .9)})`; g.beginPath()
      for (let i = 0; i < line.length; i += 2) { const p = line[i]; if (m(i * .07) < p[2] * dry * .95) { const x = p[0] + p[3] * half[i] * o, y = p[1] + p[4] * half[i] * o; on ? g.lineTo(x, y) : g.moveTo(x, y); on = true } else on = false }
      g.stroke()
    }
  }
  g.restore()
}

function bleed(pts, amount, depth) {
  for (let d = 0; d < depth; d++) { const o = []; for (let i = 0; i < pts.length; i++) { const a = pts[i], b = pts[(i + 1) % pts.length], l = Math.hypot(b[0] - a[0], b[1] - a[1]); o.push(a, [(a[0] + b[0]) / 2 + gauss() * l * amount, (a[1] + b[1]) / 2 + gauss() * l * amount]) } pts = o }
  return pts
}
const poly = (g, pts) => { g.beginPath(); pts.forEach((p, i) => g[i ? 'lineTo' : 'moveTo'](p[0], p[1])); g.closePath() }
/** Watercolour: many see-through layers whose edges wander, with a darker rim. */
function wash(g, pts, color, { a = .8, layers = 9, amount = .22, fade = null, rim = .25 } = {}) {
  const base = bleed(pts, amount * .5, 2), box = bounds(pts)
  g.save()
  for (let i = 0; i < layers; i++) {
    let c = color
    if (i % 3 === 1) c = mix(color, '#ffffff', .12); if (i % 3 === 2) c = mix(color, '#402060', .06)
    if (fade) { const l = g.createLinearGradient(0, box[1], 0, box[3]); l.addColorStop(0, rgba(c, a * 1.9 / layers * fade[0])); l.addColorStop(1, rgba(c, a * 1.9 / layers * fade[1])); g.fillStyle = l } else g.fillStyle = rgba(c, a * 1.7 / layers)
    poly(g, bleed(base, amount, 2)); g.fill()
  }
  if (rim) { g.strokeStyle = rgba(mix(color, '#301838', .25), rim * a); g.lineWidth = 1.6; poly(g, bleed(base, amount * .4, 1)); if (!fade) g.stroke() }
  g.restore()
}
function bounds(p) { return [Math.min(...p.map(q => q[0])), Math.min(...p.map(q => q[1])), Math.max(...p.map(q => q[0])), Math.max(...p.map(q => q[1]))] }
function ring(x, y, rx, ry = rx, n = 16, wob = .03, turn = 0) { return Array.from({ length: n }, (_, i) => { const t = i / n * TAU, k = 1 + gauss() * wob, c = Math.cos(t) * rx * k, s = Math.sin(t) * ry * k; return [x + c * Math.cos(turn) - s * Math.sin(turn), y + c * Math.sin(turn) + s * Math.cos(turn)] }) }
function smooth(pts, step = 6) { const n = pts.length, l = along([pts[n - 1], ...pts, pts[0], pts[1]], step); return l.filter(p => p[2] > 1 / (n + 2) && p[2] < (n + 1) / (n + 2)).map(p => [p[0], p[1]]) }

function paper(w, h, tint = '#f7f0df', dark = false) {
  const g = sheet(w, h), r = rng(77); g.fillStyle = tint; g.fillRect(0, 0, w, h)
  for (let i = 0; i < w * h / 2600; i++) { const x = r() * w, y = r() * h, a = r() * TAU, l = 6 + r() * 26; g.strokeStyle = dark ? `rgba(150,170,220,${.03 + r() * .06})` : `rgba(${r() < .5 ? '150,120,70' : '255,255,250'},${.05 + r() * .13})`; g.lineWidth = .6 + r(); g.beginPath(); g.moveTo(x, y); g.quadraticCurveTo(x + Math.cos(a) * l * .5 + r() * 6, y + Math.sin(a) * l * .5, x + Math.cos(a) * l, y + Math.sin(a) * l); g.stroke() }
  return g
}
function splat(g, x, y, r, color, a = 1, drops = 9) {
  g.save(); g.fillStyle = rgba(color, a)
  const n = 26, p = []; for (let i = 0; i < n; i++) { const t = i / n * TAU, k = i % 2 ? rnd(.55, .72) : rnd(.7, 1.15); p.push([x + Math.cos(t) * r * k, y + Math.sin(t) * r * k]) }
  poly(g, smooth(p, 3)); g.fill()
  for (let i = 0; i < drops; i++) { const t = rnd(TAU), d = r * rnd(1.05, 1.7), s = r * rnd(.03, .12); g.beginPath(); g.ellipse(x + Math.cos(t) * d, y + Math.sin(t) * d, s * rnd(1, 2.2), s, t, 0, TAU); g.fill() }
  g.restore()
}
