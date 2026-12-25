// Paints every picture in the game. Needs Playwright with Chromium: node tools/art/export.mjs
import { createRequire } from 'node:module'
import fs from 'node:fs'
import path from 'node:path'
const { chromium } = createRequire(import.meta.url)('playwright')
const here = import.meta.dirname, main = path.join(here, '../../app/src/main'), art = path.join(main, 'assets/art')
const only = process.argv[2] // a group name, to redo just that

const browser = await chromium.launch()
async function studio() {
  const page = await browser.newPage()
  page.on('pageerror', e => { throw e })
  await page.setContent('<body></body>')
  for (const f of ['brush', 'things', 'scene', 'pictures', 'smudge', 'bits']) await page.addScriptTag({ content: fs.readFileSync(path.join(here, `${f}.js`), 'utf8') })
  const font = fs.readFileSync(path.join(main, 'assets/fonts/CaveatBrush.ttf')).toString('base64')
  await page.evaluate(async font => { const f = new FontFace('Caveat Brush', `url(data:font/ttf;base64,${font})`); await f.load(); document.fonts.add(f) }, font)
  return page
}
const page = await studio()
/** Runs `paint` in the page and saves the canvas it returns. */
async function save(file, paint, arg, { type = 'webp', q = .86 } = {}, on = page) {
  const url = await on.evaluate(`(async()=>{const c=await(${paint})(${JSON.stringify(arg)});return c.toDataURL('image/${type}',${q})})()`)
  fs.mkdirSync(path.dirname(file), { recursive: true }); fs.writeFileSync(file, Buffer.from(url.split(',')[1], 'base64'))
}
const jobs = {
  async things() {
    const names = await page.evaluate(() => Object.keys(THINGS))
    for (const [i, n] of names.entries()) for (const side of ['outside', 'inside']) await save(`${art}/things/${n}-${side}.webp`, `([n,side,seed])=>{R=rng(seed);return halo(THINGS[n][side])}`, [n, side, i * 14 + (side === 'inside' ? 12 : 5)])
    await save(`${art}/things/blot.webp`, `()=>{R=rng(4);return halo(g=>blot(g,.92))}`)
  },
  async bigblot() { await save(`${art}/things/bigblot.webp`, `()=>{R=rng(9);const g=sheet(512,512);g.scale(2,2);blot(g,1);return g.canvas}`) },
  async pictures() { // four at a time
    const next = Array.from({ length: 30 }, (_, i) => i)
    await Promise.all([1, 2, 3, 4].map(async () => {
      const p = await studio()
      for (let i; (i = next.shift()) !== undefined;) {
        await p.evaluate(i => { window.pair = paintPicture(i) }, i)
        for (const k of [0, 1]) {
          const name = `${i + 1}-${k ? 'colour' : 'ink'}.webp`
          await save(`${art}/pictures/${name}`, `k=>pair[k]`, k, { q: .74 }, p)
          await save(`${art}/thumbs/${name}`, `k=>{const g=sheet(360,180);g.imageSmoothingQuality='high';g.drawImage(pair[k],0,0,360,180);return g.canvas}`, k, { q: .8 }, p)
        }
      }
    }))
  },
  async smudge() { for (const [i, m] of ['calm', 'happy', 'wow', 'shy'].entries()) await save(`${art}/ui/smudge-${m}.webp`, `([m,s])=>sprite(512,512,g=>{g.save();smudge(g,m);g.restore()},s)`, [m, i + 3], { q: .9 }) },
  async ui() {
    await save(`${art}/ui/seal-on.webp`, `()=>sprite(160,160,g=>seal(g,true),2)`)
    await save(`${art}/ui/seal-off.webp`, `()=>sprite(160,160,g=>seal(g,false),2)`)
    await save(`${art}/ui/trail.webp`, `()=>{R=rng(3);return trailTexture()}`)
    await save(`${art}/ui/bloom.webp`, `()=>sprite(256,256,bloom,2)`)
    await save(`${art}/ui/dab.webp`, `()=>sprite(480,160,g=>dab(g),2)`)
    await save(`${art}/ui/square.webp`, `()=>sprite(160,160,square,2)`)
    for (let i = 0; i < 3; i++) await save(`${art}/ui/splash-${i}.webp`, `i=>sprite(256,256,g=>splat(g,128,128,66,'#ffffff',1,14),i+20)`, i)
    await save(`${art}/ui/paper.webp`, `()=>paper(800,500).canvas`, 0, { q: .8 })
    await save(`${art}/ui/logo.webp`, `()=>sprite(1100,400,g=>{stroke(g,[[70,330],[380,300],[760,322],[1000,250],[1046,130]],46,{color:'#d6301f',a:.95,dry:.55,shape:'out'});g.font='270px "Caveat Brush"';g.textAlign='center';g.lineJoin='round';g.strokeStyle='#fffaf0';g.lineWidth=26;g.strokeText('Swishtail',535,262);g.fillStyle=INK;g.fillText('Swishtail',535,262)},6)`, 0, { q: .9 })
  },
  async icon() {
    // The dry brush of the water rubs holes in the paper, so more paper goes under it: icons can't be see-through.
    const back = `g=>{g.drawImage(paper(432,432).canvas,0,0);wash(g,smooth(ring(216,206,150,150,18,.012),6),'#f0673a',{a:1.3,amount:.05});stroke(g,[[-20,372],[140,330],[300,352],[460,300]],74,{color:'#3f9fb8',dry:.45,shape:'flat'});g.globalCompositeOperation='destination-over';g.fillStyle='#f7f0df';g.fillRect(0,0,432,432)}`
    const front = `g=>{const k=432/512*.56;g.translate(216-250*k,216-262*k);g.scale(k,k);smudge(g,'wow')}`
    const res = `${main}/res/drawable-nodpi`
    await save(`${res}/ic_launcher_background.webp`, `()=>sprite(432,432,${back},5)`, 0, { q: .9 })
    await save(`${res}/ic_launcher_foreground.webp`, `()=>sprite(432,432,${front},5)`, 0, { q: .9 })
    await save(`${res}/ic_launcher_monochrome.webp`, `()=>{const c=sprite(432,432,${front},5),g=c.getContext('2d'),d=g.getImageData(0,0,432,432),p=d.data;for(let i=0;i<p.length;i+=4){const l=(p[i]+p[i+1]+p[i+2])/3;if(l>90)p[i+3]=0;p[i]=p[i+1]=p[i+2]=0}g.putImageData(d,0,0);return c}`, 0, { q: .9 })
    await save(path.join(here, '../../fastlane/metadata/android/en-US/images/icon.png'), `()=>{const g=sheet(512,512),k=512/288;for(const c of [sprite(432,432,${back},5),sprite(432,432,${front},5)])g.drawImage(c,72,72,288,288,0,0,512,512);return g.canvas}`, 0, { type: 'png' })
  },
}
for (const [name, job] of Object.entries(jobs)) if (!only || only === name) await job()
await browser.close()
