// "Crimson Drift": an original matte, editorial theme — a human profile dissolving into
// crimson wind on warm paper. Designed as layered SVG, rendered with headless Chromium.
// Usage: node tools/gen/premium/crimson.mjs [--preview DIR]
import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const here = path.dirname(fileURLToPath(import.meta.url));
const W = 1179, H = 2556;
function rng(seed) { let s = seed >>> 0; return () => ((s = (s * 1664525 + 1013904223) >>> 0) / 4294967296); }
const f1 = (v) => v.toFixed(1);

// Catmull-Rom → cubic Bézier through points.
function smooth(pts, close = true) {
  const p = close ? [pts[pts.length - 1], ...pts, pts[0], pts[1]] : [pts[0], ...pts, pts[pts.length - 1]];
  let d = `M${f1(p[1][0])} ${f1(p[1][1])}`;
  for (let i = 1; i < p.length - 2; i++) {
    const [p0, p1, p2, p3] = [p[i - 1], p[i], p[i + 1], p[i + 2]];
    d += ` C${f1(p1[0] + (p2[0] - p0[0]) / 6)} ${f1(p1[1] + (p2[1] - p0[1]) / 6)} ${f1(p2[0] - (p3[0] - p1[0]) / 6)} ${f1(p2[1] - (p3[1] - p1[1]) / 6)} ${f1(p2[0])} ${f1(p2[1])}`;
  }
  return d + (close ? ' Z' : '');
}

// Original stylised profile, facing left: crown, brow, nose, lips, chin, throat, chest, shoulder.
const PROFILE = [
  [760, 430], [950, 470], [1060, 600], [1085, 780], [1055, 935], [985, 1060], [990, 1180],
  [1080, 1260], [1240, 1330], [1240, 1900], [620, 1900], [560, 1600], [590, 1420], [640, 1300],
  [650, 1180], [620, 1125], [565, 1102], [540, 1072], [548, 1038], [534, 1016], [550, 996],
  [544, 976], [519, 957], [488, 928], [512, 880], [530, 830], [540, 790], [534, 755],
  [545, 680], [590, 560], [662, 470],
];

function svg({ lock }) {
  const r = rng(lock ? 23 : 7);
  const paper = '#f2e9e6', ink = '#1a0d10', crimson = '#7d1022', blood = '#a3182f', rose = '#c9576a';
  const dx = lock ? -60 : 0, dy = lock ? 380 : 0, sc = lock ? 0.82 : 1;
  const g = `transform="translate(${dx + (1 - sc) * W / 2} ${dy}) scale(${sc})"`;
  // Wind streaks peeling off the back of the head and the shoulder, sweeping right.
  let streaks = '';
  for (let i = 0; i < 340; i++) {
    const t = r();
    const y0 = 450 + t * 1150 + (r() - 0.5) * 30;
    const x0 = 820 + r() * 240;
    const len = 300 + r() * 700, bend = (r() - 0.2) * 220;
    const w = 0.8 + Math.pow(r(), 3) * 12;
    const c = r() < 0.55 ? crimson : r() < 0.6 ? blood : rose;
    streaks += `<path d="M${f1(x0)} ${f1(y0)} C ${f1(x0 + len * 0.3)} ${f1(y0 - bend * 0.2)}, ${f1(x0 + len * 0.7)} ${f1(y0 + bend)}, ${f1(x0 + len)} ${f1(y0 + bend * 1.4)}"
      fill="none" stroke="${c}" stroke-width="${f1(w)}" stroke-linecap="round" opacity="${f1(0.25 + r() * 0.6)}"/>`;
  }
  // A lower sweep crossing the bottom-left, like a scarf of smoke.
  let sweep = '';
  for (let i = 0; i < 120; i++) {
    const t = r(), y0 = 1980 + t * 260, x0 = -60 + r() * 200, len = 700 + r() * 700;
    sweep += `<path d="M${f1(x0)} ${f1(y0)} C ${f1(x0 + len * 0.35)} ${f1(y0 - 160 - r() * 120)}, ${f1(x0 + len * 0.7)} ${f1(y0 - 260)}, ${f1(x0 + len)} ${f1(y0 - 420 - r() * 160)}"
      fill="none" stroke="${r() < 0.6 ? crimson : rose}" stroke-width="${f1(0.8 + r() * 4)}" opacity="${f1(0.15 + r() * 0.5)}"/>`;
  }
  // Matte water droplets on the figure.
  let drops = '';
  for (let i = 0; i < 70; i++) {
    const x = 600 + r() * 420, y = 520 + r() * 1200, s = 3 + Math.pow(r(), 2) * 12;
    drops += `<ellipse cx="${f1(x)}" cy="${f1(y)}" rx="${f1(s * 0.8)}" ry="${f1(s)}" fill="${ink}" opacity="0.55"/><ellipse cx="${f1(x - s * 0.25)}" cy="${f1(y - s * 0.3)}" rx="${f1(s * 0.22)}" ry="${f1(s * 0.3)}" fill="#e8c9cd" opacity="0.35"/>`;
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">
<defs>
  <filter id="grain" x="0" y="0" width="100%" height="100%">
    <feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="3" seed="2"/><feColorMatrix type="saturate" values="0"/>
    <feComponentTransfer><feFuncA type="table" tableValues="0 0.1"/></feComponentTransfer>
  </filter>
  <filter id="smoke" x="-20%" y="-10%" width="160%" height="120%">
    <feTurbulence type="fractalNoise" baseFrequency="0.0025 0.006" numOctaves="3" seed="9" result="t"/>
    <feDisplacementMap in="SourceGraphic" in2="t" scale="40" xChannelSelector="R" yChannelSelector="G"/>
    <feGaussianBlur stdDeviation="1.2"/>
  </filter>
  <filter id="edge" x="-10%" y="-10%" width="130%" height="120%">
    <feTurbulence type="fractalNoise" baseFrequency="0.02 0.05" numOctaves="4" seed="4" result="t"/>
    <feDisplacementMap in="SourceGraphic" in2="t" scale="22"/>
  </filter>
  <filter id="soft"><feGaussianBlur stdDeviation="2"/></filter>
  <filter id="big" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="60"/></filter>
  <linearGradient id="body" x1="0" y1="0" x2="1" y2="0.4">
    <stop offset="0" stop-color="${ink}"/><stop offset="0.45" stop-color="#3a0d16"/><stop offset="0.8" stop-color="${crimson}"/><stop offset="1" stop-color="${blood}"/>
  </linearGradient>
  <linearGradient id="fadeR" x1="0" y1="0" x2="1" y2="0">
    <stop offset="0.72" stop-color="#fff"/><stop offset="0.98" stop-color="#fff" stop-opacity="0"/>
  </linearGradient>
  <linearGradient id="fadeB" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0.52" stop-color="#fff"/><stop offset="0.74" stop-color="#fff" stop-opacity="0"/>
  </linearGradient>
  <mask id="dissolve"><rect width="${W}" height="${H}" fill="url(#fadeR)"/></mask>
  <mask id="dissolveB"><rect width="${W}" height="${H}" fill="url(#fadeB)"/></mask>
  <radialGradient id="vig" cx="0.4" cy="0.45" r="0.8"><stop offset="0.6" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#3a0d16" stop-opacity="0.18"/></radialGradient>
</defs>
<rect width="${W}" height="${H}" fill="${paper}"/>
<g ${g}>
  <ellipse cx="900" cy="1100" rx="420" ry="620" fill="${blood}" opacity="0.12" filter="url(#big)"/>
  <g filter="url(#smoke)" opacity="0.9">${streaks}</g>
  <g mask="url(#dissolveB)"><g mask="url(#dissolve)"><path d="${smooth(PROFILE)}" fill="url(#body)" filter="url(#edge)"/></g></g>
  <path d="${smooth(PROFILE.slice(13, 31), false)}" transform="translate(-4 0)" fill="none" stroke="${rose}" stroke-width="3" opacity="0.45" filter="url(#soft)"/>
  <g filter="url(#soft)">${drops}</g>
  
</g>
<g filter="url(#smoke)">${sweep}</g>
<rect width="${W}" height="${H}" fill="url(#vig)"/>
<rect width="${W}" height="${H}" filter="url(#grain)"/>
</svg>`;
}

const args = process.argv.slice(2), pi = args.indexOf('--preview');
const out = pi >= 0 ? args[pi + 1] : path.join(here, 'out');
fs.mkdirSync(out, { recursive: true });
const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: W, height: H }, deviceScaleFactor: 1 });
for (const lock of [false, true]) {
  await page.setContent(`<body style="margin:0">${svg({ lock })}</body>`);
  const file = path.join(out, `crimson-drift-${lock ? 'lock' : 'home'}.png`);
  await page.screenshot({ path: file, clip: { x: 0, y: 0, width: W, height: H } });
  console.log('wrote', file);
}
await browser.close();
