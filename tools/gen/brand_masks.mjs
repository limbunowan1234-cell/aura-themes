// Renders Simple Icons (CC0) app glyphs into 256px alpha masks: tools/gen/brand-masks/<id>.png
// Usage: node tools/gen/brand_masks.mjs
import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, '../..');
const brands = JSON.parse(fs.readFileSync(path.join(here, 'brands.json'), 'utf8'));
const out = path.join(here, 'brand-masks');
fs.mkdirSync(out, { recursive: true });
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 256, height: 256 }, deviceScaleFactor: 1 });
for (const b of brands) {
  const svg = fs.readFileSync(path.join(root, 'node_modules/simple-icons/icons', `${b.icon}.svg`), 'utf8')
    .replace('<svg ', '<svg width="128" height="128" fill="#fff" ');
  await page.setContent(`<body style="margin:0;background:#000;width:256px;height:256px;display:flex;align-items:center;justify-content:center">${svg}</body>`);
  await page.screenshot({ path: path.join(out, `${b.id}.png`) });
}
await browser.close();
console.log('masks:', brands.length);
