// Draws the shapes in <folder>/jobs.json as see-through pictures beside it. Used by press.py.
import { createRequire } from "node:module";
import { readFileSync } from "node:fs";
const { chromium } = createRequire(import.meta.url)("playwright");
const dir = process.argv[2], jobs = JSON.parse(readFileSync(`${dir}/jobs.json`));
const browser = await chromium.launch(), page = await browser.newPage({ deviceScaleFactor: 1 });
for (const j of jobs) {
  await page.setViewportSize({ width: j.w, height: j.h });
  await page.setContent(`<style>*{margin:0}svg{display:block;width:${j.w}px;height:${j.h}px}</style>${j.svg}`);
  await page.screenshot({ path: `${dir}/${j.name}.png`, omitBackground: true });
}
await browser.close();
