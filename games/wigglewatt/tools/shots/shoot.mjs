// Finishes the pictures that ScreensTest starts: draws what the graphics chip would have, with the game's own shaders, and puts the flat layer on top.
// Run the test first, then: node tools/shots/shoot.mjs [names...]. Needs Playwright with Chromium. Pictures go to app/build/shots.
import { createRequire } from 'module'; import fs from 'fs'; import path from 'path'; import { fileURLToPath } from 'url'
const { chromium } = createRequire(import.meta.url)('playwright')
const app = path.join(path.dirname(fileURLToPath(import.meta.url)), '../../app'), art = app + '/src/main/assets/art', chip = app + '/build/chip', out = app + '/build/shots'
const DISTRICTS = ['noodle', 'arcade', 'harbour', 'fair', 'station', 'tower'], b64 = f => fs.readFileSync(f).toString('base64')

/** In the browser: the same steps as scene/Renderer.kt. */
async function draw({ bin, hud, shaders, sheets, floor }) {
  const raw = Uint8Array.from(atob(bin), c => c.charCodeAt(0)), d = new DataView(raw.buffer); let at = 0
  const int = () => (at += 4, d.getInt32(at - 4)), num = () => (at += 4, d.getFloat32(at - 4)), w = int(), h = int(); int()
  const [x, y, hw, hh, size, dark] = Array.from({ length: 6 }, num), dusk = int()
  const batches = [0, 1].map(() => { const n = int(), m = int(), r = int(), runs = Array.from({ length: r }, () => [int(), int()]), c = Int32Array.from({ length: n * 4 }, int), o = Uint16Array.from({ length: m }, int); return { runs, c, o } })
  const cv = document.createElement('canvas'); cv.width = w; cv.height = h; const g = cv.getContext('webgl2', { alpha: false, antialias: false, preserveDrawingBuffer: true })
  const image = async s => { const i = new Image(); i.src = 'data:image/webp;base64,' + s; await i.decode(); return i }
  const program = (v, f) => { const p = g.createProgram(); for (const [k, s] of [[g.VERTEX_SHADER, v], [g.FRAGMENT_SHADER, f]]) { const q = g.createShader(k); g.shaderSource(q, s.trim()); g.compileShader(q); if (!g.getShaderParameter(q, g.COMPILE_STATUS)) throw Error(g.getShaderInfoLog(q)); g.attachShader(p, q) } g.linkProgram(p); if (!g.getProgramParameter(p, g.LINK_STATUS)) throw Error(g.getProgramInfoLog(p)); return p }
  const load = (i, again) => { const t = g.createTexture(); g.bindTexture(g.TEXTURE_2D, t); g.pixelStorei(g.UNPACK_PREMULTIPLY_ALPHA_WEBGL, !again); g.pixelStorei(g.UNPACK_COLORSPACE_CONVERSION_WEBGL, g.NONE); g.texImage2D(g.TEXTURE_2D, 0, g.RGBA, g.RGBA, g.UNSIGNED_BYTE, i); g.generateMipmap(g.TEXTURE_2D); g.texParameteri(g.TEXTURE_2D, g.TEXTURE_MIN_FILTER, g.LINEAR_MIPMAP_NEAREST); if (!again) g.texParameteri(g.TEXTURE_2D, g.TEXTURE_MAX_LEVEL, 2); for (const k of [g.TEXTURE_WRAP_S, g.TEXTURE_WRAP_T]) g.texParameteri(g.TEXTURE_2D, k, again ? g.REPEAT : g.CLAMP_TO_EDGE); return t }
  const glass = program(shaders[0], shaders[1]), ground = program(shaders[2], shaders[3]), pages = [load(await image(sheets[0])), load(await image(sheets[1]))], tile = load(await image(floor), true)
  const lw = Math.floor(w / 6), lh = Math.floor(h / 6), light = g.createTexture(); g.bindTexture(g.TEXTURE_2D, light); g.texImage2D(g.TEXTURE_2D, 0, g.RGBA, lw, lh, 0, g.RGBA, g.UNSIGNED_BYTE, null); g.texParameteri(g.TEXTURE_2D, g.TEXTURE_MIN_FILTER, g.LINEAR); for (const k of [g.TEXTURE_WRAP_S, g.TEXTURE_WRAP_T]) g.texParameteri(g.TEXTURE_2D, k, g.CLAMP_TO_EDGE)
  const frame = g.createFramebuffer(); g.bindFramebuffer(g.FRAMEBUFFER, frame); g.framebufferTexture2D(g.FRAMEBUFFER, g.COLOR_ATTACHMENT0, g.TEXTURE_2D, light, 0)
  const view = p => g.uniform4f(g.getUniformLocation(p, 'view'), x, y, 1 / hw, 1 / hh), empty = g.createVertexArray()
  const batch = b => {
    g.enable(g.BLEND); g.blendFunc(g.ONE, g.ONE_MINUS_SRC_ALPHA); g.useProgram(glass); view(glass); g.uniform1i(g.getUniformLocation(glass, 'sheet'), 0); g.activeTexture(g.TEXTURE0); g.bindVertexArray(g.createVertexArray())
    g.bindBuffer(g.ARRAY_BUFFER, g.createBuffer()); g.bufferData(g.ARRAY_BUFFER, b.c, g.STATIC_DRAW); g.bindBuffer(g.ELEMENT_ARRAY_BUFFER, g.createBuffer()); g.bufferData(g.ELEMENT_ARRAY_BUFFER, b.o, g.STATIC_DRAW)
    g.vertexAttribPointer(0, 2, g.FLOAT, false, 16, 0); g.vertexAttribPointer(1, 2, g.UNSIGNED_SHORT, true, 16, 8); g.vertexAttribPointer(2, 4, g.UNSIGNED_BYTE, true, 16, 12); for (const i of [0, 1, 2]) g.enableVertexAttribArray(i)
    let from = 0; for (const [s, e] of b.runs) { if (e > from) { g.bindTexture(g.TEXTURE_2D, pages[s]); g.drawElements(g.TRIANGLES, e - from, g.UNSIGNED_SHORT, from * 2) } from = e }
  }
  g.viewport(0, 0, lw, lh); g.clearColor(0, 0, 0, 1); g.clear(g.COLOR_BUFFER_BIT); batch(batches[0])
  g.bindFramebuffer(g.FRAMEBUFFER, null); g.viewport(0, 0, w, h); g.disable(g.BLEND); g.useProgram(ground); g.activeTexture(g.TEXTURE1); g.bindTexture(g.TEXTURE_2D, light); g.activeTexture(g.TEXTURE0); g.bindTexture(g.TEXTURE_2D, tile)
  const u = n => g.getUniformLocation(ground, n), k = (1 - .8 * dark) / 255; g.uniform1i(u('ground'), 0); g.uniform1i(u('light'), 1); view(ground); g.uniform1f(u('size'), size); g.uniform3f(u('dusk'), (dusk >> 16 & 255) * k, (dusk >> 8 & 255) * k, (dusk & 255) * k)
  g.bindVertexArray(empty); g.drawArrays(g.TRIANGLES, 0, 3); batch(batches[1]); const wrong = g.getError()
  const all = document.createElement('canvas'); all.width = w; all.height = h; const c = all.getContext('2d'); c.drawImage(cv, 0, 0); const top = new Image(); top.src = 'data:image/png;base64,' + hud; await top.decode(); c.drawImage(top, 0, 0)
  g.getExtension('WEBGL_lose_context').loseContext()
  return { wrong, png: all.toDataURL('image/png').split(',')[1] }
}

fs.mkdirSync(out, { recursive: true })
const shaders = fs.readFileSync(chip + '/shaders.txt', 'utf8').split('\n====\n'), wanted = process.argv.slice(2), browser = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader'] }), page = await browser.newPage()
for (const f of fs.readdirSync(chip).filter(f => f.endsWith('.bin'))) {
  const name = f.slice(0, -4); if (wanted.length && !wanted.some(w => name.startsWith(w))) continue
  const bin = fs.readFileSync(`${chip}/${f}`), district = DISTRICTS[bin.readInt32BE(8)]
  const r = await page.evaluate(draw, { bin: bin.toString('base64'), hud: b64(`${app}/build/screens/${name}.png`), shaders, sheets: [b64(art + '/common.webp'), b64(`${art}/${district}.webp`)], floor: b64(`${art}/ground-${district}.webp`) })
  if (r.wrong) console.log(name, 'GL error', r.wrong); fs.writeFileSync(`${out}/${name}.png`, Buffer.from(r.png, 'base64'))
}
await browser.close()
