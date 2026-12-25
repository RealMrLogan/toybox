// Smudge, the ink cat whose tail is a loaded brush. Drawn 512 px square, facing right.
// mood: calm, happy, wow, shy
function smudge(g, mood = 'calm', { tail = '#d6301f', tailUp = false } = {}) {
  const st = (p, w, o = {}) => stroke(g, p, w, { a: 1, dry: .12, ...o }), low = mood === 'shy' ? 26 : 0
  // Tail: a brush handle's curve, ending in wet hair.
  const t = tailUp ? [[330, 430], [430, 400], [452, 300], [400, 210], [424, 110]] : [[330, 440], [440, 440], [478, 350], [430, 270], [452, 176]]
  st(t, 34, { shape: 'flat', dry: .3 })
  const e = t[t.length - 1], tip = [[e[0] - 4, e[1] + 34], [e[0] + 24, e[1] - 6], [e[0] + 6, e[1] - 50], [e[0] + 34, e[1] - 96]]
  st([[e[0] - 18, e[1] + 26], [e[0] + 18, e[1] + 34]], 15, { color: '#f0b52e', shape: 'flat' })
  st(tip, 62, { shape: t => Math.sin(Math.PI * Math.pow(clamp(t * .96 + .03), .75)), dry: .1 }); st(tip.slice(1), 44, { color: tail, shape: t => Math.sin(Math.PI * Math.pow(clamp(t * .96 + .03), .8)), dry: .15 })
  // Body and head, one round blob each.
  const body = smooth([[160, 470], [130, 400], [150, 310], [210, 260], [290, 262], [350, 320], [372, 410], [340, 474], [250, 486]], 5), y = 190 + low
  const head = smooth([[96, y + 16], [104, y - 52], [160, y - 92], [246, y - 98], [330, y - 82], [380, y - 30], [380, y + 40], [326, y + 100], [238, y + 116], [146, y + 92]], 5)
  const ear = (x, d) => { const lift = mood === 'shy' ? 36 : 0; return smooth([[x - 46, y - 56], [x + d * 22 - 6, y - 172 + lift], [x + d * 22 + 10, y - 166 + lift], [x + 46, y - 56]], 5) }
  g.fillStyle = INK
  for (const p of [body, ear(150, -1), ear(326, 1), head]) { poly(g, p); g.fill(); st([...p.filter((_, i) => i % 6 === 0), p[0]], 11, { shape: 'flat', dry: .5 }) }
  for (const [x, d] of [[150, -1], [326, 1]]) st([[x + d * 6, y - 72], [x + d * 16, y - 118 + (mood === 'shy' ? 30 : 0)]], 20, { color: '#e98a96', shape: 'in', dry: .2 })
  // Paws and a dry-brush chest.
  for (const x of [196, 288]) { const p = smooth(ring(x, 470, 40, 24, 10, .02), 4); g.fillStyle = INK; poly(g, p); g.fill(); st([[x - 36, 466], [x - 8, 448], [x + 34, 462]], 6, { color: '#6d6a80', dry: .4 }) }
  st([[222, 330], [214, 372], [226, 420]], 26, { color: '#6d6a80', dry: .85, a: .8 }); st([[268, 334], [276, 380], [262, 424]], 22, { color: '#6d6a80', dry: .9, a: .7 })
  st([[140, y - 40], [180, y - 74], [230, y - 82]], 14, { color: '#6d6a80', dry: .7 })
  // Face.
  for (const s of [-1, 1]) {
    const x = 240 + s * 66
    if (mood === 'happy') { st([[x - 36, y + 18], [x, y - 24], [x + 36, y + 18]], 17, { color: '#ffd23e', shape: 'flat', dry: 0 }); continue }
    if (mood === 'shy') { st([[x - s * 34, y - 14], [x + s * 20, y + 8], [x - s * 34, y + 30]], 15, { color: '#ffd23e', shape: 'flat', dry: 0 }); continue }
    const r = mood === 'wow' ? 46 : 40
    g.fillStyle = '#ffd23e'; g.beginPath(); g.ellipse(x, y + 2, r, r * 1.04, 0, 0, TAU); g.fill()
    g.fillStyle = '#0d0b12'; g.beginPath(); g.ellipse(x + 5, y + 3, mood === 'wow' ? 27 : 17, mood === 'wow' ? 30 : 28, 0, 0, TAU); g.fill()
    g.fillStyle = '#ffffff'; g.beginPath(); g.arc(x - 5, y - 11, 9, 0, TAU); g.fill()
  }
  g.fillStyle = '#e98a96'; g.beginPath(); g.moveTo(226, y + 44); g.quadraticCurveTo(240, y + 38, 254, y + 44); g.quadraticCurveTo(248, y + 58, 240, y + 60); g.quadraticCurveTo(232, y + 58, 226, y + 44); g.fill()
  const m = '#f7efe0'
  if (mood === 'happy' || mood === 'wow') { const p = smooth([[212, y + 66], [240, y + 70], [268, y + 66], [260, y + 94], [240, y + 102], [220, y + 94]], 3); g.fillStyle = '#e0505a'; poly(g, p); g.fill(); st([[210, y + 66], [240, y + 70], [270, y + 66]], 6, { color: m, shape: 'flat', dry: 0 }) }
  else st([[212, y + 66], [226, y + 76], [240, y + 62], [254, y + 76], [268, y + 66]], 7, { color: m, shape: 'flat', dry: 0 })
  for (const s of [-1, 1]) for (const k of [-10, 14]) st([[240 + s * 104, y + 46 + k * .6], [240 + s * 156, y + 40 + k * 1.2], [240 + s * 190, y + 46 + k * 2]], 6, { color: INK, shape: 'out' })
}
