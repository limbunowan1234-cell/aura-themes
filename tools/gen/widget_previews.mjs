// Renders the widget-picker preview PNGs (assets/widgets/*.png) with headless Chromium.
// Usage: node --experimental-strip-types tools/gen/widget_previews.mjs
import { createRequire } from 'node:module';
const { chromium } = createRequire(import.meta.url)('playwright');
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const D = await import(path.join(root, 'src/widgets/design.ts'));

const now = new Date(2026, 11, 19, 15, 20);
const c = D.toneColors('cream');
const [g1, g2] = D.greeting(now);
const [day, date] = D.dateLines(now);
const q = D.quoteFor(now);
const css = `body{margin:0;font-family:Inter,sans-serif;background:transparent}
.card{background:#0c0c0d;border-radius:28px;display:flex;align-items:center;box-sizing:border-box;padding:0 32px;color:${c.fg}}`;
const pages = {
  AuraGreeting: [500, 200, `<div class="card" style="width:500px;height:200px;justify-content:flex-end">
    <div style="text-align:right;margin-right:20px;font-size:22px"><div style="color:${c.muted}">${day}</div><div style="font-weight:700">${date}</div></div>
    <div style="text-align:right;font-weight:800;font-size:56px;line-height:60px;letter-spacing:-1px">${g1}<br>${g2}</div></div>`],
  AuraQuote: [500, 240, `<div class="card" style="width:500px;height:240px">
    <div style="flex:1"><div style="display:flex;align-items:center;margin-bottom:14px"><div style="width:44px;height:4px;background:${c.fg}"></div>
    <span style="font-size:18px;color:${c.accent};font-weight:700;letter-spacing:3px;margin-left:12px">TODAY</span></div>
    <div style="font-size:30px;font-weight:700;line-height:38px">${q.text.replace('\n', '<br>')}</div>
    <div style="margin-top:10px;width:240px">${D.flourishSvg(c.fg).replace('width="160" height="22"', 'width="240" height="33"')}</div>
    <div style="font-family:serif;font-style:italic;color:${c.muted};font-size:24px">— ${q.sign}</div></div>
    <div style="margin-left:16px">${D.wordmarkSvg(c.fg).replace('width="18" height="100"', 'width="36" height="200"')}</div></div>`],
  AuraDial: [240, 260, `<div class="card" style="width:240px;height:260px;flex-direction:column;justify-content:center;padding:0">
    ${D.dialSvg(now, c.fg, c.accent, 180)}<div style="font-size:18px;font-weight:700;letter-spacing:2px;margin-top:10px">${D.shortDate(now)}</div></div>`],
  AuraSearch: [500, 100, `<div style="width:500px;height:100px;background:${D.PALETTE.cream};border-radius:50px;display:flex;align-items:center;justify-content:space-between;padding:0 10px 0 40px;box-sizing:border-box">
    <span style="font-size:28px;color:${D.PALETTE.ink};font-weight:500">Search the web</span>${D.arrowSvg(D.PALETTE.ink, D.PALETTE.cream, 80).replace('width="80" height="80"', 'width="80" height="80"')}</div>`],
};
const browser = await chromium.launch();
const page = await browser.newPage({ deviceScaleFactor: 1 });
for (const [name, [w, h, html]] of Object.entries(pages)) {
  await page.setViewportSize({ width: w, height: h });
  await page.setContent(`<style>${css}</style>${html}`);
  await page.screenshot({ path: path.join(root, 'assets/widgets', `${name}.png`), omitBackground: true });
  console.log('wrote', name);
}
await browser.close();
