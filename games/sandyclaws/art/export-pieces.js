// Draws the building blocks, throws and Sandy Shore beach. Needs Node and Playwright: node export-pieces.js <output folder>
// Sizes match Shape in Level.kt: 100 units to a metre, 1.5 px to a unit, 8 units of margin round each block.
const { chromium } = require('playwright'), fs = require('fs'), path = require('path');
const out = path.resolve(process.argv[2]);
(async () => {
  const browser = await chromium.launch(), page = await browser.newPage();
  await page.goto('file://' + path.join(__dirname, 'render.html'));
  const files = await page.evaluate(() => {
    const K = 1.5, M = 8, res = {};
    const save = (name, sprite) => { res[`${name}.png`] = sprite.c.toDataURL('image/png'); };
    const blockSprite = (name, w, h, tone, dmg, kind) => {
      const d = block(w, h, tone, dmg, kind), c = new Crayon(w + 2 * M, h + 2 * M, K, 'waxy', 3);
      c.stamp(make(d, K, 'waxy', 1 + dmg), d[2] - 10 + M, d[3] - 10 + M);
      save(name, c);
    };
    const shapes = [['block', 110, 96], ['pillar', 40, 130], ['slab', 240, 34], ['turret', 110, 80]];
    for (const [n, w, h] of shapes) for (const dmg of [0, 1, 2]) {
      blockSprite(`sand_${n}_${dmg}`, w, h, 'dry', dmg, n === 'turret' ? 'turret' : 'box');
      if (dmg < 2) blockSprite(`soggy_${n}_${dmg}`, w, h, 'wet', dmg);
      if (n !== 'turret') for (const tone of ['wood', 'glass', 'stone']) blockSprite(`${tone}_${n}_${dmg}`, w, h, tone, dmg);
    }
    for (const [name, tone] of [['sand', 'dry'], ['soggy', 'wet'], ['wood', 'wood'], ['glass', 'glass'], ['stone', 'stone']]) for (let i = 0; i < 3; i++) save(`crumb_${name}_${i}`, make(crumb(7 + i * 3, tone), K, 'waxy', i + 1));
    const crown = [80, 64, 40, 32, c => c.fill([[13, 58], [7.4, 16], [24, 36], [40, 6], [56, 36], [72.5, 16], [67, 58]], C.sun, { w: 6 })];
    for (const [name, d] of Object.entries({ cockle: S.cockle, scallop: S.scallop, whelk: S.whelk, balloon: S.balloon, coconut: S.coconut, conch: S.conch, bucket: S.bucket, slingshot: S.slingBack, starfish: S.star, crown })) save(name, make(d, K, 'waxy', 1));
    const ball = new Crayon(116, 116, K, 'waxy', 3); // 100 across, plus the same margin as the blocks
    ball.stamp(make(S.ball, K * 1.19, 'waxy', 1), 58, 58, 0, 100 / 84);
    save('ball', ball);
    res['beach_1.jpg'] = beachScene(1.2, 'waxy', { bare: true, hud: false }).c.toDataURL('image/jpeg', .88);
    return res;
  });
  fs.mkdirSync(out, { recursive: true });
  for (const [file, url] of Object.entries(files)) fs.writeFileSync(path.join(out, file), Buffer.from(url.split(',')[1], 'base64'));
  await browser.close();
})();
