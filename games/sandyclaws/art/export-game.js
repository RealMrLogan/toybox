// Redraws every file in ../game. Needs Node and Playwright: node export-game.js [output folder]
const { chromium } = require('playwright'), fs = require('fs'), path = require('path');
const out = path.resolve(process.argv[2] ?? path.join(__dirname, '../game'));
const jobs = {};
for (const kind of ['crab', 'bucket_crab', 'king_crab']) for (const [mood, end] of [['happy', ''], ['worried', '_worried'], ['popped', '_popped']]) jobs[`${kind}${end}.png`] = `make(crabOf('${kind}', '${mood}'), 1.5, 'waxy', 1)`;
for (let i = 0; i < 3; i++) { jobs[`crab_hat_${i + 1}.png`] = `make(hatOf(${i}), 1.5, 'waxy', ${i + 3})`; jobs[`splash_${i}.png`] = `make(splashOf(${i}), 1.5, 'waxy', ${i + 2})`; }
for (let i = 0; i < 4; i++) jobs[`slingshot_${i + 1}.png`] = `make(slingOf(${i}), 1.5, 'waxy', 2)`;
jobs['splash_big.png'] = `make(splashBig, 1.5, 'waxy', 2)`;
jobs['beach_2.jpg'] = 'rockPools(1.2)';
for (const m of ['map_1', 'map_2']) jobs[`${m}.jpg`] = `beachMap(1.2, '${m}')`;
jobs['beach_3.jpg'] = 'windyDunes(1.2)'; jobs['beach_4.jpg'] = 'boardwalk(1.2)'; jobs['beach_5.jpg'] = 'tidesEdge(1.2)';
for (const m of ['map_3', 'map_4', 'map_5']) jobs[`${m}.jpg`] = `laterMap(1.2, '${m}')`;
for (const [mood, end] of [['happy', ''], ['worried', '_worried'], ['popped', '_popped']]) jobs[`hermit_crab${end}.png`] = `make(hermitOf('${mood}'), 1.5, 'waxy', 1)`;
for (let i = 3; i < 7; i++) jobs[`crab_hat_${i + 1}.png`] = `make(hatOf(${i}), 1.5, 'waxy', ${i + 3})`;
for (let i = 4; i < 7; i++) jobs[`slingshot_${i + 1}.png`] = `make(slingOf(${i}), 1.5, 'waxy', 2)`;
for (let i = 0; i < 4; i++) jobs[`trail_${i + 1}.png`] = `make(trailOf(${i}), 1.5, 'waxy', 2)`;
for (let i = 0; i < 3; i++) { jobs[`flag_${i}.png`] = `make(flagOf(${i}), 1.5, 'waxy', 4)`; jobs[`sign_${i}.png`] = `make(signOf(${i}), 1.5, 'waxy', 3)`; }
jobs['flagpole.png'] = `make(flagpole, 1.5, 'waxy', 2)`; jobs['signpost.png'] = `make(signpost, 1.5, 'waxy', 2)`; jobs['tide.png'] = 'tide(1.5)';
(async () => {
  const browser = await chromium.launch(), page = await browser.newPage();
  await page.goto('file://' + path.join(__dirname, 'render.html'));
  fs.mkdirSync(out, { recursive: true });
  for (const [file, draw] of Object.entries(jobs)) {
    const url = await page.evaluate(`${draw}.c.toDataURL('${file.endsWith('png') ? 'image/png' : 'image/jpeg'}', .86)`);
    fs.writeFileSync(path.join(out, file), Buffer.from(url.split(',')[1], 'base64'));
  }
  const maps = await page.evaluate('MAPS');
  fs.writeFileSync(path.join(out, 'map.json'), JSON.stringify({ units: '1600 x 1000 scene, origin top left; multiply by 1.2 for pixels', ...maps }));
  await browser.close();
})();
