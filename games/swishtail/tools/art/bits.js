// The small parts: seals, buttons, brush strokes, splashes.
/** A red paw seal, 160 px. won: stamped, or only its dry outline. */
function seal(g, won) {
  const c = won ? '#d6301f' : '#9a917e', p = smooth([[18, 24], [44, 14], [80, 16], [118, 13], [144, 22], [147, 60], [144, 100], [147, 138], [118, 147], [80, 144], [40, 148], [16, 138], [14, 100], [17, 60]], 4)
  if (won) { g.fillStyle = c; poly(g, p); g.fill(); g.save(); poly(g, p); g.clip(); g.globalCompositeOperation = 'destination-out'; for (let i = 0; i < 70; i++) { g.fillStyle = `rgba(0,0,0,${rnd(.2, .8)})`; g.beginPath(); g.arc(rnd(160), rnd(160), rnd(.6, 2.2), 0, TAU); g.fill() } g.restore() }
  else { g.fillStyle = '#fffaf0'; poly(g, p); g.fill() }
  if (!won) stroke(g, [...p.filter((_, i) => i % 5 === 0), p[0]], 8, { color: c, dry: .6, shape: 'flat' })
  g.fillStyle = won ? '#fff6e6' : rgba(c, .55)
  poly(g, smooth([[80, 74], [106, 88], [116, 112], [98, 124], [80, 118], [62, 124], [44, 112], [54, 88]], 3)); g.fill()
  for (const [x, y] of [[44, 72], [66, 48], [94, 48], [116, 72]]) { g.beginPath(); g.ellipse(x, y, 11.5, 15, (x - 80) * .008, 0, TAU); g.fill() }
}
/** The stroke the finger leaves: 1024 by 128, dry at the left (old) end, wet at the right. White, to be tinted. */
function trailTexture() { const g = sheet(1024, 128), r = 58; for (let b = 0; b < 46; b++) { const o = (b + .5) / 46 * 2 - 1, y = 64 + o * r, m = noise1(rnd(1e9)), ink = rnd(.8, 1.3); g.strokeStyle = `rgba(255,255,255,${rnd(.75, 1)})`; g.lineWidth = rnd(2.4, 4.6); let on = false; g.beginPath(); for (let x = 0; x <= 1024; x += 6) { const old = 1 - x / 1024, wet = ink - old * 1.05 - m(x * .02) * (.1 + old * .9) - Math.abs(o) ** 5 * .2; if (wet > 0) { on ? g.lineTo(x, y + Math.sin(x * .01 + b) * .8) : g.moveTo(x, y); on = true } else on = false } g.stroke() } return g.canvas }
/** Soft-edged wet blooms for letting colour in, 256 px, only alpha matters. */
function bloom(g) { const q = smooth(ring(128, 128, 88, 88, 12, .2), 4); g.filter = 'blur(13px)'; g.fillStyle = '#fff'; poly(g, q); g.fill(); g.filter = 'none' }
/** A button's dab of paint, 480 by 160, white. */
function dab(g, w = 480, h = 160) { const y = h / 2; for (const [o, k, d] of [[-.2, .74, .1], [.2, .74, .15], [0, .8, 0]]) stroke(g, [[h * .16, y + o * h], [w * .35, y + o * h - 5], [w * .7, y + o * h + 4], [w - h * .16, y + o * h - 2]], h * k * .8, { color: '#ffffff', a: 1, dry: d, shape: t => Math.min(1, .62 + t * 6) * Math.min(1, .55 + (1 - t) * 7), wob: .05 }) }
function square(g) { const p = smooth([[14, 22], [40, 12], [80, 15], [122, 12], [146, 20], [149, 60], [146, 102], [149, 138], [122, 149], [80, 146], [38, 149], [13, 140], [10, 100], [14, 60]], 4); g.fillStyle = '#ffffff'; poly(g, p); g.fill() }
function sprite(w, h, draw, seed = 1) { R = rng(seed); const g = sheet(w, h); draw(g); return g.canvas }
